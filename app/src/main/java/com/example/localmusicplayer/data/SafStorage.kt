package com.example.localmusicplayer.data

import android.content.ContentResolver
import android.content.Context
import android.content.Intent
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.os.Build
import android.provider.DocumentsContract
import android.provider.OpenableColumns
import com.example.localmusicplayer.model.AudioTrack
import com.example.localmusicplayer.model.FolderAccessMode
import com.example.localmusicplayer.model.ImportSummary
import com.example.localmusicplayer.model.SafScanResult
import com.example.localmusicplayer.model.formatTrackTitle
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileNotFoundException
import java.security.MessageDigest

object SafStorage {

    private const val EXTERNAL_STORAGE_AUTHORITY = "com.android.externalstorage.documents"
    private const val PRIMARY_MUSIC_DOCUMENT_ID = "primary:Music"
    private const val MAX_TRAVERSAL_DEPTH = 12
    private const val CACHE_FILE_NAME = "saf_meta_cache.json"
    private const val COPY_BUFFER_SIZE = 16 * 1024

    private val DOCUMENT_PROJECTION = arrayOf(
        DocumentsContract.Document.COLUMN_DOCUMENT_ID,
        DocumentsContract.Document.COLUMN_DISPLAY_NAME,
        DocumentsContract.Document.COLUMN_MIME_TYPE,
        DocumentsContract.Document.COLUMN_SIZE,
        DocumentsContract.Document.COLUMN_LAST_MODIFIED,
    )

    private val FALLBACK_AUDIO_EXTENSIONS = setOf(
        "mp3", "m4a", "aac", "flac", "ogg", "oga", "opus", "wav", "wma", "amr", "mka", "weba",
    )

    fun initialMusicFolderHint(): Uri? =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            DocumentsContract.buildDocumentUri(
                EXTERNAL_STORAGE_AUTHORITY,
                PRIMARY_MUSIC_DOCUMENT_ID,
            )
        } else {
            null
        }

    fun takePersistablePermission(contentResolver: ContentResolver, treeUri: Uri): FolderAccessMode {
        val rwFlags = Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
        return try {
            contentResolver.takePersistableUriPermission(treeUri, rwFlags)
            FolderAccessMode.PERSISTENT_READ_WRITE
        } catch (_: SecurityException) {
            try {
                contentResolver.takePersistableUriPermission(
                    treeUri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION,
                )
                FolderAccessMode.PERSISTENT_READ_ONLY
            } catch (_: SecurityException) {
                FolderAccessMode.TEMPORARY_SESSION_ONLY
            }
        }
    }

    fun releasePersistablePermissionIfHeld(contentResolver: ContentResolver, oldTreeUri: Uri) {
        val held = contentResolver.persistedUriPermissions.firstOrNull { it.uri == oldTreeUri }
            ?: return
        var flags = 0
        if (held.isReadPermission) flags = flags or Intent.FLAG_GRANT_READ_URI_PERMISSION
        if (held.isWritePermission) flags = flags or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
        if (flags == 0) return
        try {
            contentResolver.releasePersistableUriPermission(oldTreeUri, flags)
        } catch (_: SecurityException) {
            // Permission may already be revoked.
        }
    }

    suspend fun scanFolder(
        context: Context,
        treeUri: Uri,
        allowTemporarySessionGrant: Boolean,
        unknownArtist: String,
    ): SafScanResult = withContext(Dispatchers.IO) {
        val appContext = context.applicationContext
        val resolver = appContext.contentResolver
        val persisted = resolver.persistedUriPermissions.firstOrNull { it.uri == treeUri }

        val accessMode = when {
            persisted != null && persisted.isReadPermission && persisted.isWritePermission ->
                FolderAccessMode.PERSISTENT_READ_WRITE

            persisted != null && persisted.isReadPermission ->
                FolderAccessMode.PERSISTENT_READ_ONLY

            allowTemporarySessionGrant ->
                FolderAccessMode.TEMPORARY_SESSION_ONLY

            else ->
                return@withContext SafScanResult.PermissionLost
        }

        val rootDocumentId = try {
            DocumentsContract.getTreeDocumentId(treeUri)
        } catch (_: IllegalArgumentException) {
            return@withContext SafScanResult.FolderUnavailable
        }

        val rootDisplayName = try {
            queryFolderDisplayName(resolver, treeUri, rootDocumentId)
                ?: return@withContext SafScanResult.FolderUnavailable
        } catch (_: SecurityException) {
            return@withContext SafScanResult.PermissionLost
        } catch (_: FileNotFoundException) {
            return@withContext SafScanResult.FolderUnavailable
        } catch (_: IllegalArgumentException) {
            return@withContext SafScanResult.FolderUnavailable
        }

        val rawTracks = mutableListOf<AudioTrack>()
        val visitedFolders = mutableSetOf<String>()
        val queue = ArrayDeque<FolderVisit>()
        queue.add(FolderVisit(rootDocumentId, "", 0))

        try {
            while (queue.isNotEmpty()) {
                currentCoroutineContext().ensureActive()
                val current = queue.removeFirst()
                if (!visitedFolders.add(current.documentId)) continue

                val childrenUri = DocumentsContract.buildChildDocumentsUriUsingTree(
                    treeUri,
                    current.documentId,
                )
                val cursor = resolver.query(childrenUri, DOCUMENT_PROJECTION, null, null, null)
                    ?: return@withContext SafScanResult.FolderUnavailable

                cursor.use { c ->
                    val idIdx = c.getColumnIndex(DocumentsContract.Document.COLUMN_DOCUMENT_ID)
                    val nameIdx = c.getColumnIndex(DocumentsContract.Document.COLUMN_DISPLAY_NAME)
                    val mimeIdx = c.getColumnIndex(DocumentsContract.Document.COLUMN_MIME_TYPE)
                    val sizeIdx = c.getColumnIndex(DocumentsContract.Document.COLUMN_SIZE)
                    val modIdx = c.getColumnIndex(DocumentsContract.Document.COLUMN_LAST_MODIFIED)

                    while (c.moveToNext()) {
                        currentCoroutineContext().ensureActive()
                        if (idIdx < 0) continue

                        val docId = c.getString(idIdx) ?: continue
                        val displayName = if (nameIdx >= 0) c.getString(nameIdx).orEmpty() else ""
                        val mimeType = if (mimeIdx >= 0) c.getString(mimeIdx) else null
                        val sizeBytes = if (sizeIdx >= 0 && !c.isNull(sizeIdx)) c.getLong(sizeIdx) else null
                        val lastMod = if (modIdx >= 0 && !c.isNull(modIdx)) c.getLong(modIdx) else null

                        if (mimeType == DocumentsContract.Document.MIME_TYPE_DIR) {
                            if (current.depth < MAX_TRAVERSAL_DEPTH) {
                                val nextRel = if (current.relativePath.isEmpty()) {
                                    displayName
                                } else {
                                    "${current.relativePath}/$displayName"
                                }
                                queue.add(FolderVisit(docId, nextRel, current.depth + 1))
                            }
                        } else if (isAudioCandidate(displayName, mimeType)) {
                            val fileUri = DocumentsContract.buildDocumentUriUsingTree(treeUri, docId)
                            val fallbackTitle = formatTrackTitle(null, displayName, docId)
                            rawTracks.add(
                                AudioTrack(
                                    id = "saf:$docId",
                                    uri = fileUri,
                                    title = fallbackTitle,
                                    artist = unknownArtist,
                                    displayName = displayName.ifBlank { docId },
                                    relativeFolder = current.relativePath,
                                    durationMs = 0L,
                                    sizeBytes = sizeBytes,
                                    dateAddedSec = (lastMod ?: 0L) / 1000L,
                                    mimeType = mimeType,
                                    documentId = docId,
                                    lastModifiedMillis = lastMod,
                                    isFromSaf = true,
                                ),
                            )
                        }
                    }
                }
            }

            val cache = loadMetadataCache(appContext)
            var cacheUpdated = false
            val enrichedTracks = rawTracks.map { track ->
                currentCoroutineContext().ensureActive()
                val cacheKey = "${track.uri}|${track.sizeBytes ?: -1}|${track.lastModifiedMillis ?: -1}"
                val meta = cache[cacheKey] ?: extractMetadata(appContext, track.uri).also {
                    cache[cacheKey] = it
                    cacheUpdated = true
                }
                val formattedTitle = formatTrackTitle(meta.title, track.displayName, track.title)
                val (artist, title) = splitArtistAndTitle(
                    rawTitle = formattedTitle,
                    rawArtist = meta.artist,
                    unknownArtist = unknownArtist,
                )
                track.copy(
                    title = title,
                    artist = artist,
                    album = meta.album.orEmpty(),
                    durationMs = meta.durationMs,
                )
            }
            if (cacheUpdated) saveMetadataCache(appContext, cache)

            SafScanResult.Success(
                folderDisplayName = rootDisplayName,
                accessMode = accessMode,
                tracks = enrichedTracks,
            )
        } catch (e: CancellationException) {
            throw e
        } catch (_: SecurityException) {
            SafScanResult.PermissionLost
        } catch (_: FileNotFoundException) {
            SafScanResult.FolderUnavailable
        } catch (_: IllegalArgumentException) {
            SafScanResult.FolderUnavailable
        } catch (e: Exception) {
            SafScanResult.Error(e.message ?: e::class.java.simpleName)
        }
    }

    suspend fun importFiles(
        context: Context,
        treeUri: Uri,
        sourceUris: List<Uri>,
        existingTracks: List<AudioTrack>,
    ): ImportSummary = withContext(Dispatchers.IO) {
        val resolver = context.applicationContext.contentResolver
        val rootDocId = try {
            DocumentsContract.getTreeDocumentId(treeUri)
        } catch (_: Exception) {
            return@withContext ImportSummary(0, 0, sourceUris.size)
        }
        val parentDocUri = DocumentsContract.buildDocumentUriUsingTree(treeUri, rootDocId)

        val existingBySize = existingTracks
            .filter { it.sizeBytes != null && it.sizeBytes > 0L }
            .groupBy { it.sizeBytes!! }
            .toMutableMap()
        val existingNames = existingTracks.map { it.displayName.lowercase() }.toMutableSet()
        val existingUris = existingTracks.map { it.uri }.toMutableSet()
        val hashCache = mutableMapOf<Uri, String>()

        var copied = 0
        var skipped = 0
        var errors = 0

        for (sourceUri in sourceUris) {
            currentCoroutineContext().ensureActive()
            try {
                if (sourceUri in existingUris) {
                    skipped++
                    continue
                }

                val info = queryOpenableInfo(resolver, sourceUri)
                val sourceSize = info.sizeBytes
                val rawName = info.displayName.ifBlank { "track_${System.currentTimeMillis()}.mp3" }
                val mimeType = info.mimeType ?: "audio/mpeg"

                if (sourceSize != null && sourceSize > 0L) {
                    val sameSizeCandidates = existingBySize[sourceSize].orEmpty()
                    if (sameSizeCandidates.isNotEmpty()) {
                        val sourceHash = sha256Of(resolver, sourceUri)
                        val isDup = sameSizeCandidates.any { existing ->
                            val existingHash = hashCache.getOrPut(existing.uri) {
                                sha256Of(resolver, existing.uri)
                            }
                            existingHash.isNotEmpty() && existingHash == sourceHash
                        }
                        if (isDup) {
                            skipped++
                            continue
                        }
                    }
                }

                val uniqueName = makeUniqueFileName(rawName, existingNames)
                val createdUri = DocumentsContract.createDocument(
                    resolver,
                    parentDocUri,
                    mimeType,
                    uniqueName,
                ) ?: run {
                    errors++
                    continue
                }

                try {
                    resolver.openInputStream(sourceUri)?.use { input ->
                        resolver.openOutputStream(createdUri)?.use { output ->
                            val buffer = ByteArray(COPY_BUFFER_SIZE)
                            while (true) {
                                val read = input.read(buffer)
                                if (read <= 0) break
                                output.write(buffer, 0, read)
                            }
                            output.flush()
                        } ?: error("Output stream is null")
                    } ?: error("Input stream is null")

                    existingNames.add(uniqueName.lowercase())
                    existingUris.add(createdUri)
                    if (sourceSize != null && sourceSize > 0L) {
                        val createdEntry = AudioTrack(
                            id = "saf:$createdUri",
                            uri = createdUri,
                            title = uniqueName,
                            artist = "",
                            displayName = uniqueName,
                            sizeBytes = sourceSize,
                            isFromSaf = true,
                        )
                        existingBySize.getOrPut(sourceSize) { emptyList() }
                            .let { existingBySize[sourceSize] = it + createdEntry }
                    }
                    copied++
                } catch (e: Exception) {
                    runCatching { DocumentsContract.deleteDocument(resolver, createdUri) }
                    if (e is CancellationException) throw e
                    errors++
                }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                errors++
            }
        }

        ImportSummary(copiedCount = copied, skippedDuplicates = skipped, errorCount = errors)
    }

    private fun queryFolderDisplayName(
        resolver: ContentResolver,
        treeUri: Uri,
        rootDocId: String,
    ): String? {
        val rootDocUri = DocumentsContract.buildDocumentUriUsingTree(treeUri, rootDocId)
        val projection = arrayOf(
            DocumentsContract.Document.COLUMN_DISPLAY_NAME,
            DocumentsContract.Document.COLUMN_MIME_TYPE,
        )
        resolver.query(rootDocUri, projection, null, null, null)?.use { cursor ->
            if (!cursor.moveToFirst()) return null
            val mimeIdx = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_MIME_TYPE)
            val mime = if (mimeIdx >= 0) cursor.getString(mimeIdx) else null
            if (mime != null && mime != DocumentsContract.Document.MIME_TYPE_DIR) return null
            val nameIdx = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_DISPLAY_NAME)
            return if (nameIdx >= 0) cursor.getString(nameIdx) else ""
        }
        return null
    }

    private fun queryOpenableInfo(resolver: ContentResolver, uri: Uri): OpenableInfo {
        var name = ""
        var size: Long? = null
        resolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE), null, null, null)
            ?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val nameIdx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    val sizeIdx = cursor.getColumnIndex(OpenableColumns.SIZE)
                    if (nameIdx >= 0 && !cursor.isNull(nameIdx)) name = cursor.getString(nameIdx).orEmpty()
                    if (sizeIdx >= 0 && !cursor.isNull(sizeIdx)) size = cursor.getLong(sizeIdx)
                }
            }
        return OpenableInfo(
            displayName = name,
            sizeBytes = size,
            mimeType = resolver.getType(uri),
        )
    }

    private fun splitArtistAndTitle(
        rawTitle: String,
        rawArtist: String?,
        unknownArtist: String,
    ): Pair<String, String> {
        val cleanArtist = rawArtist?.trim()?.takeIf {
            it.isNotEmpty() && it != "<unknown>"
        }
        if (cleanArtist != null) return cleanArtist to rawTitle

        val dashIdx = rawTitle.indexOf(" - ")
        if (dashIdx > 0 && dashIdx + 3 < rawTitle.length) {
            val parsedArtist = rawTitle.substring(0, dashIdx).trim()
            val parsedTitle = rawTitle.substring(dashIdx + 3).trim()
            if (parsedArtist.isNotEmpty() && parsedTitle.isNotEmpty()) {
                return parsedArtist to parsedTitle
            }
        }
        return unknownArtist to rawTitle
    }

    private fun extractMetadata(context: Context, uri: Uri): CachedMeta {
        val retriever = MediaMetadataRetriever()
        return try {
            retriever.setDataSource(context, uri)
            val title = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_TITLE)?.trim()
            val artist = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ARTIST)?.trim()
            val album = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ALBUM)?.trim()
            val duration = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)
                ?.toLongOrNull()
                ?.coerceAtLeast(0L)
                ?: 0L
            CachedMeta(title, artist, album, duration)
        } catch (_: Exception) {
            CachedMeta(null, null, null, 0L)
        } finally {
            runCatching { retriever.release() }
        }
    }

    private fun loadMetadataCache(context: Context): MutableMap<String, CachedMeta> {
        val file = File(context.filesDir, CACHE_FILE_NAME)
        if (!file.exists()) return mutableMapOf()
        return try {
            val array = JSONArray(file.readText())
            val map = mutableMapOf<String, CachedMeta>()
            for (i in 0 until array.length()) {
                val obj = array.optJSONObject(i) ?: continue
                val key = obj.optString("k")
                if (key.isEmpty()) continue
                map[key] = CachedMeta(
                    title = obj.optString("t").takeIf { it.isNotEmpty() },
                    artist = obj.optString("a").takeIf { it.isNotEmpty() },
                    album = obj.optString("b").takeIf { it.isNotEmpty() },
                    durationMs = obj.optLong("d", 0L),
                )
            }
            map
        } catch (_: Exception) {
            mutableMapOf()
        }
    }

    private fun saveMetadataCache(context: Context, cache: Map<String, CachedMeta>) {
        runCatching {
            val array = JSONArray()
            cache.entries.take(5000).forEach { (key, meta) ->
                array.put(
                    JSONObject().apply {
                        put("k", key)
                        meta.title?.let { put("t", it) }
                        meta.artist?.let { put("a", it) }
                        meta.album?.let { put("b", it) }
                        put("d", meta.durationMs)
                    },
                )
            }
            File(context.filesDir, CACHE_FILE_NAME).writeText(array.toString())
        }
    }

    private fun sha256Of(resolver: ContentResolver, uri: Uri): String {
        return try {
            val digest = MessageDigest.getInstance("SHA-256")
            resolver.openInputStream(uri)?.use { input ->
                val buffer = ByteArray(COPY_BUFFER_SIZE)
                while (true) {
                    val read = input.read(buffer)
                    if (read <= 0) break
                    digest.update(buffer, 0, read)
                }
            } ?: return ""
            digest.digest().joinToString("") { "%02x".format(it) }
        } catch (_: Exception) {
            ""
        }
    }

    private fun makeUniqueFileName(desired: String, existingLower: Set<String>): String {
        if (desired.lowercase() !in existingLower) return desired
        val dot = desired.lastIndexOf('.')
        val base = if (dot > 0) desired.substring(0, dot) else desired
        val ext = if (dot > 0) desired.substring(dot) else ""
        var counter = 1
        while (true) {
            val candidate = "$base ($counter)$ext"
            if (candidate.lowercase() !in existingLower) return candidate
            counter++
        }
    }

    private fun isAudioCandidate(displayName: String, mimeType: String?): Boolean {
        val norm = mimeType?.lowercase()
        if (norm != null) {
            if (norm.startsWith("audio/")) return true
            if (norm == "application/ogg") return true
            if (norm != "application/octet-stream" && norm.isNotBlank()) return false
        }
        val ext = displayName.substringAfterLast('.', missingDelimiterValue = "").lowercase()
        return ext in FALLBACK_AUDIO_EXTENSIONS
    }

    private data class FolderVisit(val documentId: String, val relativePath: String, val depth: Int)
    private data class OpenableInfo(val displayName: String, val sizeBytes: Long?, val mimeType: String?)
    private data class CachedMeta(val title: String?, val artist: String?, val album: String?, val durationMs: Long)
}

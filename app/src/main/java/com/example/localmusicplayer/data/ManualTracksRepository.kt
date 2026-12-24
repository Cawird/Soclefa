package com.example.localmusicplayer.data

import android.content.Context
import android.content.Intent
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.provider.OpenableColumns
import androidx.core.net.toUri
import com.example.localmusicplayer.model.AudioTrack
import com.example.localmusicplayer.model.formatTrackTitle
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.Locale

class ManualTracksRepository(context: Context) {
    private val appContext = context.applicationContext
    private val file = File(appContext.filesDir, FILE_NAME)
    private val mutex = AtomicFileStore.mutexFor(FILE_NAME)

    suspend fun loadAll(unknownArtist: String): List<AudioTrack> = withContext(Dispatchers.IO) {
        mutex.withLock { readLocked(unknownArtist) }
    }

    suspend fun addUris(
        uris: List<Uri>,
        existingTracks: List<AudioTrack>,
        unknownArtist: String,
    ): Triple<List<AudioTrack>, Int, Int> = withContext(Dispatchers.IO) {
        mutex.withLock {
            val resolver = appContext.contentResolver
            val current = readLocked(unknownArtist).toMutableList()
            val knownUris = (current.map { it.uri.toString() } + existingTracks.map { it.uri.toString() }).toMutableSet()
            val knownSignatures = existingTracks.mapNotNull { signatureOf(it.displayName, it.sizeBytes) }.toMutableSet()
            current.mapNotNull { signatureOf(it.displayName, it.sizeBytes) }.forEach { knownSignatures.add(it) }
            var added = 0
            var skipped = 0

            for (uri in uris) {
                try {
                    if (uri.toString() in knownUris) {
                        skipped++
                        continue
                    }
                    runCatching {
                        resolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    }
                    val info = queryInfo(uri)
                    val signature = signatureOf(info.displayName, info.sizeBytes)
                    if (signature != null && signature in knownSignatures) {
                        skipped++
                        continue
                    }
                    val meta = readMetadata(uri)
                    val displayName = info.displayName.ifBlank {
                        uri.lastPathSegment.orEmpty().ifBlank { "audio" }
                    }
                    val title = formatTrackTitle(meta.title, displayName, displayName)
                    val artist = meta.artist?.takeIf { it.isNotBlank() && it != "<unknown>" } ?: unknownArtist
                    val track = AudioTrack(
                        id = "ext:${uri.toString().hashCode().toUInt()}:${info.sizeBytes ?: 0L}",
                        uri = uri,
                        title = title,
                        artist = artist,
                        album = meta.album.orEmpty(),
                        displayName = displayName,
                        durationMs = meta.durationMs,
                        sizeBytes = info.sizeBytes,
                        dateAddedSec = System.currentTimeMillis() / 1000L,
                        mimeType = info.mimeType,
                        isFromSaf = true,
                    )
                    current.add(track)
                    knownUris.add(uri.toString())
                    signature?.let { knownSignatures.add(it) }
                    added++
                } catch (e: CancellationException) {
                    throw e
                } catch (_: Exception) {
                    skipped++
                }
            }
            if (added > 0) writeLocked(current)
            Triple(current, added, skipped)
        }
    }

    private fun readLocked(unknownArtist: String): List<AudioTrack> {
        if (!file.exists()) return emptyList()
        return runCatching {
            val arr = JSONArray(file.readText(Charsets.UTF_8))
            buildList(arr.length()) {
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    val uri = o.optString("u")
                    if (uri.isEmpty()) continue
                    add(
                        AudioTrack(
                            id = o.optString("id"),
                            uri = uri.toUri(),
                            title = o.optString("t"),
                            artist = o.optString("a").ifBlank { unknownArtist },
                            album = o.optString("al"),
                            displayName = o.optString("dn"),
                            durationMs = o.optLong("d", 0L),
                            sizeBytes = if (o.has("s")) o.optLong("s") else null,
                            dateAddedSec = o.optLong("da", 0L),
                            mimeType = o.optString("m").takeIf { it.isNotEmpty() },
                            isFromSaf = true,
                        ),
                    )
                }
            }
        }.onFailure {
            AtomicFileStore.backupCorruptFile(file)
        }.getOrDefault(emptyList())
    }

    private fun writeLocked(tracks: List<AudioTrack>) {
        val arr = JSONArray()
        tracks.forEach { track ->
            arr.put(
                JSONObject().apply {
                    put("id", track.id)
                    put("u", track.uri.toString())
                    put("t", track.title)
                    put("a", track.artist)
                    put("al", track.album)
                    put("dn", track.displayName)
                    put("d", track.durationMs)
                    track.sizeBytes?.let { put("s", it) }
                    put("da", track.dateAddedSec)
                    track.mimeType?.let { put("m", it) }
                },
            )
        }
        AtomicFileStore.writeTextAtomic(file, arr.toString())
    }

    private fun queryInfo(uri: Uri): FileInfo {
        var name = ""
        var size: Long? = null
        runCatching {
            appContext.contentResolver.query(
                uri,
                arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE),
                null,
                null,
                null,
            )?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val nameIndex = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    val sizeIndex = cursor.getColumnIndex(OpenableColumns.SIZE)
                    if (nameIndex >= 0 && !cursor.isNull(nameIndex)) name = cursor.getString(nameIndex).orEmpty()
                    if (sizeIndex >= 0 && !cursor.isNull(sizeIndex)) size = cursor.getLong(sizeIndex)
                }
            }
        }
        val mime = runCatching { appContext.contentResolver.getType(uri) }.getOrNull()
        return FileInfo(name, size, mime)
    }

    private fun readMetadata(uri: Uri): MetaInfo {
        val retriever = MediaMetadataRetriever()
        return try {
            retriever.setDataSource(appContext, uri)
            MetaInfo(
                retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_TITLE)?.trim(),
                retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ARTIST)?.trim(),
                retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ALBUM)?.trim(),
                retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)
                    ?.toLongOrNull()
                    ?.coerceAtLeast(0L)
                    ?: 0L,
            )
        } catch (_: Exception) {
            MetaInfo(null, null, null, 0L)
        } finally {
            runCatching { retriever.release() }
        }
    }

    private fun signatureOf(displayName: String, sizeBytes: Long?): String? {
        if (displayName.isBlank() || sizeBytes == null || sizeBytes <= 0L) return null
        return "${displayName.lowercase(Locale.ROOT)}|$sizeBytes"
    }

    private data class FileInfo(val displayName: String, val sizeBytes: Long?, val mimeType: String?)
    private data class MetaInfo(val title: String?, val artist: String?, val album: String?, val durationMs: Long)

    private companion object {
        const val FILE_NAME = "manual_tracks.json"
    }
}
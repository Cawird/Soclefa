package com.example.localmusicplayer.data

import android.content.Context
import android.net.Uri
import com.example.localmusicplayer.model.AppAccentColor
import com.example.localmusicplayer.model.AppThemeMode
import com.example.localmusicplayer.model.PlayerSettings
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedInputStream
import java.io.BufferedOutputStream
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.IOException
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

data class BackupMetaPayload(
    val favoriteTrackIds: List<String>,
    val themeMode: AppThemeMode,
    val accentColor: AppAccentColor,
    val includeNonMusicAudio: Boolean,
    val dynamicCoverAccent: Boolean,
)

object BackupManager {
    private const val MAX_ENTRY_BYTES = 10L * 1024L * 1024L
    private const val MAX_META_BYTES = 1L * 1024L * 1024L
    private const val MAX_TOTAL_BYTES = 64L * 1024L * 1024L
    private const val MAX_ENTRY_COUNT = 512
    private const val META_ENTRY_NAME = "app_meta.json"
    private const val LYRICS_LOCK = "lyrics_store"

    private val ROOT_JSON_ARRAY_FILES = setOf(
        "playlists.json",
        "manual_tracks.json",
    )
    private val ROOT_JSON_OBJECT_FILES = setOf(
        "track_overrides.json",
        "equalizer.json",
    )
    private val ROOT_JSON_FILES = ROOT_JSON_ARRAY_FILES + ROOT_JSON_OBJECT_FILES
    private val SAFE_SUBDIRS = setOf("custom_covers", "lyrics")
    private val SAFE_FILE_REGEX = Regex("""^[a-zA-Z0-9_-]+\.(jpg|lrc)$""")

    fun suggestedFileName(): String {
        val date = SimpleDateFormat("yyyy-MM-dd", Locale.ROOT).format(Date())
        return "music_backup_$date.zip"
    }

    suspend fun exportZip(
        context: Context,
        targetUri: Uri,
        settings: PlayerSettings,
    ): Boolean = withContext(Dispatchers.IO) {
        val appContext = context.applicationContext
        try {
            val rootSnapshots = linkedMapOf<String, ByteArray>()
            for (name in ROOT_JSON_FILES) {
                val file = File(appContext.filesDir, name)
                val bytes = AtomicFileStore.mutexFor(name).withLock {
                    if (file.isFile) file.readBytes() else null
                }
                if (bytes != null) rootSnapshots[name] = bytes
            }

            val rawOut = appContext.contentResolver.openOutputStream(targetUri, "w")
                ?: throw IOException("Unable to open backup destination")
            ZipOutputStream(BufferedOutputStream(rawOut)).use { zip ->
                val metaJson = JSONObject().apply {
                    put("version", 1)
                    put("favorites", JSONArray(settings.favoriteTrackIds))
                    put("themeMode", settings.themeMode.name)
                    put("accentColor", settings.accentColor.name)
                    put("includeNonMusic", settings.includeNonMusicAudio)
                    put("dynamicCoverAccent", settings.dynamicCoverAccent)
                }
                zip.putNextEntry(ZipEntry(META_ENTRY_NAME))
                zip.write(metaJson.toString().toByteArray(Charsets.UTF_8))
                zip.closeEntry()

                for ((name, bytes) in rootSnapshots) {
                    zip.putNextEntry(ZipEntry(name))
                    zip.write(bytes)
                    zip.closeEntry()
                }

                for (dirName in SAFE_SUBDIRS) {
                    val directory = File(appContext.filesDir, dirName)
                    directory.listFiles()?.forEach { child ->
                        if (child.isFile && SAFE_FILE_REGEX.matches(child.name)) {
                            addFileToZip(zip, child, "$dirName/${child.name}")
                        }
                    }
                }
            }
            true
        } catch (error: CancellationException) {
            throw error
        } catch (_: Exception) {
            false
        }
    }

    suspend fun importZip(
        context: Context,
        sourceUri: Uri,
    ): Pair<Int, BackupMetaPayload?>? = withContext(Dispatchers.IO) {
        val appContext = context.applicationContext
        val stagingDir = File(appContext.cacheDir, "backup_restore_${UUID.randomUUID()}")
        val stagedMoves = mutableListOf<Pair<File, File>>()
        val seenEntries = mutableSetOf<String>()
        var metaPayload: BackupMetaPayload? = null
        var restoredCount = 0
        var totalBytes = 0L

        try {
            if (!stagingDir.mkdirs()) throw IOException("Unable to create staging directory")
            val rawIn = appContext.contentResolver.openInputStream(sourceUri)
                ?: throw IOException("Unable to open backup")

            ZipInputStream(BufferedInputStream(rawIn)).use { zip ->
                var entryCount = 0
                while (true) {
                    val entry = zip.nextEntry ?: break
                    entryCount++
                    if (entryCount > MAX_ENTRY_COUNT || entry.isDirectory) {
                        throw IOException("Invalid backup archive")
                    }

                    val name = entry.name.replace('\\', '/')
                    if (!seenEntries.add(name)) throw IOException("Duplicate backup entry")

                    if (name == META_ENTRY_NAME) {
                        val stagedMeta = File(stagingDir, META_ENTRY_NAME)
                        val written = copyBoundedToFile(
                            zip = zip,
                            target = stagedMeta,
                            entryLimit = MAX_META_BYTES,
                            totalRemaining = MAX_TOTAL_BYTES - totalBytes,
                        )
                        totalBytes += written
                        metaPayload = parseMeta(stagedMeta.readText(Charsets.UTF_8))
                            ?: throw IOException("Invalid backup metadata")
                        restoredCount++
                    } else {
                        val target = targetForEntry(appContext.filesDir, name)
                            ?: throw IOException("Unexpected backup entry")
                        val stagedTarget = targetForEntry(stagingDir, name)
                            ?: throw IOException("Unexpected staging target")
                        val written = copyBoundedToFile(
                            zip = zip,
                            target = stagedTarget,
                            entryLimit = MAX_ENTRY_BYTES,
                            totalRemaining = MAX_TOTAL_BYTES - totalBytes,
                        )
                        totalBytes += written
                        if (name in ROOT_JSON_FILES) {
                            validateRootJson(name, stagedTarget)
                        }
                        stagedMoves.add(stagedTarget to target)
                        restoredCount++
                    }
                    zip.closeEntry()
                }
            }

            if (restoredCount == 0) return@withContext null

            val locks = ROOT_JSON_FILES + LYRICS_LOCK
            AtomicFileStore.withLocks(locks) {
                for ((staged, target) in stagedMoves) {
                    AtomicFileStore.moveFileAtomic(staged, target)
                }
            }
            restoredCount to metaPayload
        } catch (error: CancellationException) {
            throw error
        } catch (_: Exception) {
            null
        } finally {
            runCatching { stagingDir.deleteRecursively() }
        }
    }

    private fun validateRootJson(name: String, file: File) {
        val raw = file.readText(Charsets.UTF_8)
        when (name) {
            in ROOT_JSON_ARRAY_FILES -> JSONArray(raw)
            in ROOT_JSON_OBJECT_FILES -> JSONObject(raw)
        }
    }

    private fun targetForEntry(baseDir: File, name: String): File? {
        val candidate = when {
            name in ROOT_JSON_FILES -> File(baseDir, name)
            '/' in name && !name.startsWith('/') -> {
                val directory = name.substringBefore('/')
                val fileName = name.substringAfter('/')
                if (
                    directory !in SAFE_SUBDIRS ||
                    fileName.contains('/') ||
                    fileName == "." ||
                    fileName == ".." ||
                    !SAFE_FILE_REGEX.matches(fileName)
                ) {
                    return null
                }
                File(File(baseDir, directory), fileName)
            }
            else -> return null
        }
        val baseCanonical = baseDir.canonicalPath + File.separator
        return candidate.takeIf { it.canonicalPath.startsWith(baseCanonical) }
    }

    private fun addFileToZip(zip: ZipOutputStream, file: File, entryName: String) {
        zip.putNextEntry(ZipEntry(entryName))
        FileInputStream(file).use { input -> input.copyTo(zip) }
        zip.closeEntry()
    }

    private fun copyBoundedToFile(
        zip: ZipInputStream,
        target: File,
        entryLimit: Long,
        totalRemaining: Long,
    ): Long {
        val parent = target.parentFile ?: throw IOException("Invalid staging target")
        if (!parent.isDirectory && !parent.mkdirs()) {
            throw IOException("Unable to create staging subdirectory")
        }
        val buffer = ByteArray(8 * 1024)
        var entryBytes = 0L
        FileOutputStream(target).use { output ->
            while (true) {
                val read = zip.read(buffer)
                if (read < 0) break
                entryBytes += read
                if (entryBytes > entryLimit || entryBytes > totalRemaining) {
                    throw IOException("Backup entry exceeds size limit")
                }
                output.write(buffer, 0, read)
            }
            output.flush()
        }
        return entryBytes
    }

    private fun parseMeta(raw: String): BackupMetaPayload? = runCatching {
        val obj = JSONObject(raw)
        val favorites = obj.optJSONArray("favorites") ?: JSONArray()
        BackupMetaPayload(
            favoriteTrackIds = buildList(favorites.length()) {
                for (index in 0 until favorites.length()) {
                    favorites.optString(index).takeIf { it.isNotEmpty() }?.let(::add)
                }
            },
            themeMode = runCatching {
                AppThemeMode.valueOf(obj.optString("themeMode"))
            }.getOrDefault(AppThemeMode.SYSTEM),
            accentColor = runCatching {
                AppAccentColor.valueOf(obj.optString("accentColor"))
            }.getOrDefault(AppAccentColor.WHITE),
            includeNonMusicAudio = obj.optBoolean("includeNonMusic", true),
            dynamicCoverAccent = obj.optBoolean("dynamicCoverAccent", false),
        )
    }.getOrNull()
}
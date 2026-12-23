package com.example.localmusicplayer.data

import android.content.Context
import android.net.Uri
import com.example.localmusicplayer.model.AppAccentColor
import com.example.localmusicplayer.model.AppThemeMode
import com.example.localmusicplayer.model.PlayerSettings
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedInputStream
import java.io.BufferedOutputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.IOException
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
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
    private const val MAX_TOTAL_BYTES = 64L * 1024L * 1024L
    private const val MAX_ENTRY_COUNT = 512
    private const val META_ENTRY_NAME = "app_meta.json"
    private val ROOT_JSON_FILES = setOf(
        "playlists.json",
        "track_overrides.json",
        "equalizer.json",
        "manual_tracks.json",
    )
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

                for (name in ROOT_JSON_FILES) {
                    val file = File(appContext.filesDir, name)
                    if (file.isFile) addFileToZip(zip, file, name)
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
        val stagedFiles = linkedMapOf<File, ByteArray>()
        val seenEntries = mutableSetOf<String>()
        var metaPayload: BackupMetaPayload? = null
        var restoredCount = 0
        var totalBytes = 0L

        try {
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
                        val bytes = readBounded(zip, MAX_ENTRY_BYTES, MAX_TOTAL_BYTES - totalBytes)
                        totalBytes += bytes.size
                        metaPayload = parseMeta(bytes.toString(Charsets.UTF_8))
                        if (metaPayload == null) throw IOException("Invalid backup metadata")
                        restoredCount++
                    } else {
                        val target = targetForEntry(appContext.filesDir, name)
                            ?: throw IOException("Unexpected backup entry")
                        val bytes = readBounded(zip, MAX_ENTRY_BYTES, MAX_TOTAL_BYTES - totalBytes)
                        totalBytes += bytes.size
                        stagedFiles[target] = bytes
                        restoredCount++
                    }
                    zip.closeEntry()
                }
            }

            if (restoredCount == 0) return@withContext null
            stagedFiles.forEach { (target, bytes) -> writeFileAtomic(target, bytes) }
            restoredCount to metaPayload
        } catch (error: CancellationException) {
            throw error
        } catch (_: Exception) {
            null
        }
    }

    private fun targetForEntry(filesDir: File, name: String): File? {
        if (name in ROOT_JSON_FILES) return File(filesDir, name)
        if ('/' !in name || name.startsWith('/')) return null
        val directory = name.substringBefore('/')
        val fileName = name.substringAfter('/')
        if (directory !in SAFE_SUBDIRS ||
            fileName.contains('/') ||
            fileName == "." ||
            fileName == ".." ||
            !SAFE_FILE_REGEX.matches(fileName)
        ) {
            return null
        }
        return File(File(filesDir, directory), fileName)
    }

    private fun addFileToZip(zip: ZipOutputStream, file: File, entryName: String) {
        zip.putNextEntry(ZipEntry(entryName))
        FileInputStream(file).use { input -> input.copyTo(zip) }
        zip.closeEntry()
    }

    private fun readBounded(zip: ZipInputStream, entryLimit: Long, totalRemaining: Long): ByteArray {
        val output = ByteArrayOutputStream()
        val buffer = ByteArray(8192)
        var entryBytes = 0L
        while (true) {
            val read = zip.read(buffer)
            if (read < 0) break
            entryBytes += read
            if (entryBytes > entryLimit || entryBytes > totalRemaining) {
                throw IOException("Backup entry exceeds size limit")
            }
            output.write(buffer, 0, read)
        }
        return output.toByteArray()
    }

    private fun writeFileAtomic(target: File, bytes: ByteArray) {
        val parent = target.parentFile ?: throw IOException("Invalid backup target")
        if (!parent.isDirectory && !parent.mkdirs()) {
            throw IOException("Unable to create backup directory")
        }
        val temporary = File(parent, "${target.name}.tmp")
        FileOutputStream(temporary).use { output ->
            output.write(bytes)
            output.fd.sync()
        }
        if (!temporary.renameTo(target)) {
            temporary.copyTo(target, overwrite = true)
            if (!temporary.delete()) throw IOException("Unable to clean temporary backup file")
        }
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

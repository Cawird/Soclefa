package com.example.localmusicplayer.data

import android.content.Context
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileInputStream
import java.io.IOException
import java.util.Locale

data class LyricLine(
    val timeMs: Long?,
    val text: String,
)

object LyricsLoader {
    private const val MAX_LYRICS_BYTES = 2L * 1024L * 1024L
    private const val LYRICS_LOCK = "lyrics_store"

    private val TIMESTAMP_REGEX = Regex("""\[(\d{1,3}):(\d{2})(?:[.:](\d{1,3}))?]""")
    private val LRC_META_TAG_REGEX = Regex(
        pattern = """^\[(?:ar|ti|al|au|by|offset|length|re|ve|id|la|tool|#):.*]$""",
        option = RegexOption.IGNORE_CASE,
    )
    private val OFFSET_TAG_REGEX = Regex(
        pattern = """^\[offset:\s*([+-]?\d+)\s*]$""",
        option = RegexOption.IGNORE_CASE,
    )
    private val mutex = AtomicFileStore.mutexFor(LYRICS_LOCK)

    private fun lyricsDir(context: Context): File =
        File(context.applicationContext.filesDir, "lyrics")

    private fun hashedLyricsFile(context: Context, trackId: String): File =
        File(lyricsDir(context), "${AtomicFileStore.sha256Hex(trackId)}.lrc")

    private fun legacyLyricsFile(context: Context, trackId: String): File {
        val safeName = trackId.hashCode().toUInt().toString(16) + "_" + trackId.length
        return File(lyricsDir(context), "$safeName.lrc")
    }

    private fun existingLyricsFile(context: Context, trackId: String): File? {
        val primary = hashedLyricsFile(context, trackId)
        if (primary.isFile) return primary
        val legacy = legacyLyricsFile(context, trackId)
        return legacy.takeIf { it.isFile }
    }

    private fun deleteLegacyIfExists(context: Context, trackId: String) {
        val legacy = legacyLyricsFile(context, trackId)
        if (legacy.exists()) {
            runCatching { legacy.delete() }
        }
    }

    suspend fun loadForTrack(context: Context, trackId: String): List<LyricLine> =
        withContext(Dispatchers.IO) {
            mutex.withLock {
                val file = existingLyricsFile(context, trackId) ?: return@withLock emptyList()
                runCatching {
                    val raw = FileInputStream(file).use {
                        AtomicFileStore.readBoundedUtf8(it, MAX_LYRICS_BYTES)
                    }
                    parseLrc(raw)
                }.getOrDefault(emptyList())
            }
        }

    suspend fun loadRawForTrack(context: Context, trackId: String): String =
        withContext(Dispatchers.IO) {
            mutex.withLock {
                val file = existingLyricsFile(context, trackId) ?: return@withLock ""
                FileInputStream(file).use {
                    AtomicFileStore.readBoundedUtf8(it, MAX_LYRICS_BYTES)
                }
            }
        }

    suspend fun saveRawForTrack(
        context: Context,
        trackId: String,
        rawText: String,
    ): List<LyricLine> = withContext(Dispatchers.IO) {
        mutex.withLock {
            val file = hashedLyricsFile(context, trackId)
            val trimmed = rawText.trim()
            if (trimmed.isEmpty()) {
                if (file.exists() && !file.delete()) {
                    throw IOException("Unable to delete lyrics file")
                }
                deleteLegacyIfExists(context, trackId)
                emptyList()
            } else {
                if (trimmed.toByteArray(Charsets.UTF_8).size > MAX_LYRICS_BYTES) {
                    throw IOException("Lyrics file exceeds size limit")
                }
                AtomicFileStore.writeTextAtomic(file, trimmed)
                deleteLegacyIfExists(context, trackId)
                parseLrc(trimmed)
            }
        }
    }

    suspend fun attachFromUri(context: Context, trackId: String, uri: Uri): List<LyricLine> =
        withContext(Dispatchers.IO) {
            val raw = context.applicationContext.contentResolver.openInputStream(uri)?.use { input ->
                AtomicFileStore.readBoundedUtf8(input, MAX_LYRICS_BYTES)
            } ?: throw IOException("Unable to read lyrics document")
            mutex.withLock {
                AtomicFileStore.writeTextAtomic(hashedLyricsFile(context, trackId), raw)
                deleteLegacyIfExists(context, trackId)
            }
            parseLrc(raw)
        }

    suspend fun removeForTrack(context: Context, trackId: String) = withContext(Dispatchers.IO) {
        mutex.withLock {
            val file = hashedLyricsFile(context, trackId)
            if (file.exists() && !file.delete()) throw IOException("Unable to delete lyrics file")
            val legacy = legacyLyricsFile(context, trackId)
            if (legacy.exists() && !legacy.delete()) throw IOException("Unable to delete lyrics file")
        }
    }

    fun parseLrc(rawText: String): List<LyricLine> {
        val synced = mutableListOf<LyricLine>()
        val plain = mutableListOf<LyricLine>()
        var offsetMs = 0L
        for (raw in rawText.removePrefix("\uFEFF").lineSequence()) {
            val line = raw.trim()
            if (line.isEmpty()) continue
            val offsetMatch = OFFSET_TAG_REGEX.find(line)
            if (offsetMatch != null) {
                offsetMs = offsetMatch.groupValues.getOrNull(1)?.toLongOrNull()
                    ?.coerceIn(-60_000L, 60_000L)
                    ?: offsetMs
                continue
            }
            val matches = TIMESTAMP_REGEX.findAll(line).toList()
            if (matches.isEmpty()) {
                if (!LRC_META_TAG_REGEX.matches(line)) {
                    plain.add(LyricLine(null, line))
                }
                continue
            }
            val lyricText = line.replace(TIMESTAMP_REGEX, "").trim()
            if (lyricText.isEmpty()) continue
            for (match in matches) {
                parseTimestampMs(match)?.let { ms ->
                    synced.add(LyricLine(ms, lyricText))
                }
            }
        }
        return if (synced.isNotEmpty()) {
            synced
                .map { it.copy(timeMs = ((it.timeMs ?: 0L) - offsetMs).coerceAtLeast(0L)) }
                .sortedBy { it.timeMs ?: 0L }
        } else {
            plain
        }
    }

    fun parseForSync(rawText: String): List<LyricLine> {
        val result = mutableListOf<LyricLine>()
        for (raw in rawText.removePrefix("\uFEFF").lineSequence()) {
            val line = raw.trim()
            if (line.isEmpty()) continue
            val matches = TIMESTAMP_REGEX.findAll(line).toList()
            val cleanText = line.replace(TIMESTAMP_REGEX, "").trim()
            if (cleanText.isEmpty()) continue
            if (matches.isEmpty()) {
                if (!LRC_META_TAG_REGEX.matches(cleanText)) {
                    result.add(LyricLine(null, cleanText))
                }
            } else {
                for (match in matches) {
                    parseTimestampMs(match)?.let { ms ->
                        result.add(LyricLine(ms, cleanText))
                    }
                }
            }
        }
        return result
    }

    fun formatTimestampMs(milliseconds: Long): String {
        val safe = milliseconds.coerceAtLeast(0L)
        val totalSeconds = safe / 1000L
        val minutes = totalSeconds / 60L
        val seconds = totalSeconds % 60L
        val centiseconds = (safe % 1000L) / 10L
        return String.format(Locale.ROOT, "%02d:%02d.%02d", minutes, seconds, centiseconds)
    }

    fun activeLineIndex(lines: List<LyricLine>, positionMs: Long): Int {
        if (lines.isEmpty() || lines.first().timeMs == null) return -1
        var index = -1
        for (i in lines.indices) {
            val timeMs = lines[i].timeMs ?: continue
            if (timeMs <= positionMs) index = i else break
        }
        return index
    }

    private fun parseTimestampMs(match: MatchResult): Long? {
        val minutes = match.groupValues[1].toLongOrNull() ?: return null
        val seconds = match.groupValues[2].toLongOrNull() ?: return null
        val fraction = match.groupValues.getOrNull(3).orEmpty()
        val fractionMs = when (fraction.length) {
            1 -> (fraction.toLongOrNull() ?: 0L) * 100L
            2 -> (fraction.toLongOrNull() ?: 0L) * 10L
            3 -> fraction.toLongOrNull() ?: 0L
            else -> 0L
        }
        return minutes * 60_000L + seconds * 1_000L + fractionMs
    }
}
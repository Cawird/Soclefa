package com.example.localmusicplayer.data

import android.content.Context
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.IOException

data class LyricLine(
    val timeMs: Long?,
    val text: String,
)

object LyricsLoader {
    private val TIMESTAMP_REGEX = Regex("""\[(\d{1,2}):(\d{2})(?:[.:](\d{1,3}))?]""")

    private fun lyricsFile(context: Context, trackId: String): File {
        val dir = File(context.applicationContext.filesDir, "lyrics")
        if (!dir.exists()) dir.mkdirs()
        val safeName = trackId.hashCode().toUInt().toString(16) + "_" + trackId.length
        return File(dir, "$safeName.lrc")
    }

    suspend fun loadForTrack(context: Context, trackId: String): List<LyricLine> =
        withContext(Dispatchers.IO) {
            val file = lyricsFile(context, trackId)
            if (!file.exists()) return@withContext emptyList()
            runCatching { parseLrc(file.readText(Charsets.UTF_8)) }.getOrDefault(emptyList())
        }

    suspend fun loadRawForTrack(context: Context, trackId: String): String =
        withContext(Dispatchers.IO) {
            val file = lyricsFile(context, trackId)
            if (!file.exists()) "" else file.readText(Charsets.UTF_8)
        }

    suspend fun saveRawForTrack(
        context: Context,
        trackId: String,
        rawText: String,
    ): List<LyricLine> = withContext(Dispatchers.IO) {
        val file = lyricsFile(context, trackId)
        val trimmed = rawText.trim()
        if (trimmed.isEmpty()) {
            if (file.exists() && !file.delete()) {
                throw IOException("Unable to delete lyrics file")
            }
            emptyList()
        } else {
            file.writeText(trimmed, Charsets.UTF_8)
            parseLrc(trimmed)
        }
    }

    suspend fun attachFromUri(context: Context, trackId: String, uri: Uri): List<LyricLine> =
        withContext(Dispatchers.IO) {
            val raw = context.applicationContext.contentResolver.openInputStream(uri)?.use { input ->
                input.bufferedReader(Charsets.UTF_8).readText()
            } ?: throw IOException("Unable to read lyrics document")
            lyricsFile(context, trackId).writeText(raw, Charsets.UTF_8)
            parseLrc(raw)
        }

    suspend fun removeForTrack(context: Context, trackId: String) = withContext(Dispatchers.IO) {
        val file = lyricsFile(context, trackId)
        if (file.exists() && !file.delete()) throw IOException("Unable to delete lyrics file")
    }

    fun parseLrc(rawText: String): List<LyricLine> {
        val synced = mutableListOf<LyricLine>()
        val plain = mutableListOf<LyricLine>()
        for (raw in rawText.removePrefix("\uFEFF").lineSequence()) {
            val line = raw.trim()
            if (line.isEmpty()) continue
            val matches = TIMESTAMP_REGEX.findAll(line).toList()
            if (matches.isEmpty()) {
                if (!line.startsWith("[")) plain.add(LyricLine(null, line))
                continue
            }
            val lyricText = line.replace(TIMESTAMP_REGEX, "").trim()
            if (lyricText.isEmpty()) continue
            for (match in matches) {
                val minutes = match.groupValues[1].toLongOrNull() ?: continue
                val seconds = match.groupValues[2].toLongOrNull() ?: continue
                val fraction = match.groupValues.getOrNull(3).orEmpty()
                val fractionMs = when (fraction.length) {
                    1 -> (fraction.toLongOrNull() ?: 0L) * 100L
                    2 -> (fraction.toLongOrNull() ?: 0L) * 10L
                    3 -> fraction.toLongOrNull() ?: 0L
                    else -> 0L
                }
                synced.add(LyricLine(minutes * 60_000L + seconds * 1_000L + fractionMs, lyricText))
            }
        }
        return if (synced.isNotEmpty()) synced.sortedBy { it.timeMs ?: 0L } else plain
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
}

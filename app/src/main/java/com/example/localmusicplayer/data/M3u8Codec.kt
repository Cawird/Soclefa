package com.example.localmusicplayer.data

import android.content.Context
import android.net.Uri
import com.example.localmusicplayer.model.AudioTrack
import com.example.localmusicplayer.model.Playlist
import com.example.localmusicplayer.model.PlaylistTrackRef
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.BufferedReader
import java.io.InputStreamReader

data class M3uImportResult(
    val playlistName: String,
    val matchedRefs: List<PlaylistTrackRef>,
    val unmatchedCount: Int,
)

object M3u8Codec {
    private const val EXT_LOCAL_ID = "#EXT-LOCAL-ID:"
    private val EXTINF_REGEX = Regex("""^#EXTINF:\s*(-?\d+)\s*,\s*(.*)$""")

    suspend fun exportToUri(
        context: Context,
        targetUri: Uri,
        playlist: Playlist,
        libraryById: Map<String, AudioTrack>,
    ): Boolean = withContext(Dispatchers.IO) {
        val text = buildString {
            appendLine("#EXTM3U")
            appendLine("#PLAYLIST:${playlist.name}")
            for (ref in playlist.items) {
                val track = libraryById[ref.trackId]
                val seconds = ((track?.durationMs ?: ref.durationMs) / 1000L).coerceAtLeast(0L)
                val artist = track?.artist ?: ref.artist
                val title = track?.title ?: ref.title
                val path = when {
                    track == null -> ref.title
                    track.relativeFolder.isNotBlank() -> "${track.relativeFolder}/${track.displayName}"
                    else -> track.displayName
                }
                appendLine("#EXTINF:$seconds,$artist - $title")
                appendLine("$EXT_LOCAL_ID${ref.trackId}")
                appendLine(path)
            }
        }
        runCatching {
            context.applicationContext.contentResolver.openOutputStream(targetUri, "wt")?.use { out ->
                out.write(text.toByteArray(Charsets.UTF_8))
                out.flush()
            } ?: error("Null output stream")
            true
        }.getOrDefault(false)
    }

    suspend fun importFromUri(
        context: Context,
        sourceUri: Uri,
        fallbackName: String,
        libraryTracks: List<AudioTrack>,
    ): M3uImportResult? = withContext(Dispatchers.IO) {
        val lines = runCatching {
            context.applicationContext.contentResolver.openInputStream(sourceUri)?.use { input ->
                BufferedReader(InputStreamReader(input, Charsets.UTF_8)).readLines()
            }
        }.getOrNull() ?: return@withContext null

        val byId = libraryTracks.associateBy { it.id }
        val byRelPath = libraryTracks.associateBy {
            (if (it.relativeFolder.isNotBlank()) "${it.relativeFolder}/${it.displayName}" else it.displayName)
                .replace('\\', '/').lowercase()
        }
        val byFileName = libraryTracks.associateBy { it.displayName.lowercase() }
        val byArtistTitle = libraryTracks.associateBy { "${it.artist}|${it.title}".lowercase() }

        var playlistName = fallbackName.removeSuffix(".m3u8").removeSuffix(".m3u").ifBlank { "Импорт" }
        var pendingId: String? = null
        var pendingTitle: String? = null
        var pendingArtist: String? = null
        val matched = mutableListOf<PlaylistTrackRef>()
        val seenIds = mutableSetOf<String>()
        var unmatched = 0

        for (raw in lines) {
            val line = raw.removePrefix("\uFEFF").trim()
            if (line.isEmpty()) continue
            when {
                line.startsWith("#PLAYLIST:") -> {
                    line.removePrefix("#PLAYLIST:").trim().takeIf { it.isNotEmpty() }?.let {
                        playlistName = it
                    }
                }
                line.startsWith(EXT_LOCAL_ID) -> {
                    pendingId = line.removePrefix(EXT_LOCAL_ID).trim().ifEmpty { null }
                }
                line.startsWith("#EXTINF:") -> {
                    val info = EXTINF_REGEX.find(line)?.groupValues?.getOrNull(2).orEmpty().trim()
                    if (" - " in info) {
                        pendingArtist = info.substringBefore(" - ").trim()
                        pendingTitle = info.substringAfter(" - ").trim()
                    } else {
                        pendingArtist = null
                        pendingTitle = info
                    }
                }
                line.startsWith("#") -> Unit
                else -> {
                    val normalizedPath = line.replace('\\', '/').lowercase()
                    val fileName = normalizedPath.substringAfterLast('/')
                    val track = pendingId?.let { byId[it] }
                        ?: byRelPath[normalizedPath]
                        ?: byFileName[fileName]
                        ?: if (!pendingArtist.isNullOrBlank() && !pendingTitle.isNullOrBlank()) {
                            byArtistTitle["${pendingArtist}|${pendingTitle}".lowercase()]
                        } else null
                    if (track != null) {
                        if (seenIds.add(track.id)) {
                            matched.add(
                                PlaylistTrackRef(track.id, track.title, track.artist, track.durationMs),
                            )
                        }
                    } else {
                        unmatched++
                    }
                    pendingId = null
                    pendingTitle = null
                    pendingArtist = null
                }
            }
        }
        M3uImportResult(playlistName, matched, unmatched)
    }
}

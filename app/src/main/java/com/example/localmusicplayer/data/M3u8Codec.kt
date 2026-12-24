package com.example.localmusicplayer.data

import android.content.Context
import android.net.Uri
import com.example.localmusicplayer.model.AudioTrack
import com.example.localmusicplayer.model.Playlist
import com.example.localmusicplayer.model.PlaylistTrackRef
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.Locale

data class M3uImportResult(
    val playlistName: String,
    val matchedRefs: List<PlaylistTrackRef>,
    val unmatchedCount: Int,
)

object M3u8Codec {
    private const val EXT_LOCAL_ID = "#EXT-LOCAL-ID:"
    private const val MAX_M3U_BYTES = 5L * 1024L * 1024L
    private val EXTINF_REGEX = Regex("""^#EXTINF:\s*(-?\d+)\s*,\s*(.*)$""")
    private val LINE_BREAK_REGEX = Regex("""[\r\n]+""")

    suspend fun exportToUri(
        context: Context,
        targetUri: Uri,
        playlist: Playlist,
        libraryById: Map<String, AudioTrack>,
    ): Boolean = withContext(Dispatchers.IO) {
        val safePlaylistName = playlist.name.replace(LINE_BREAK_REGEX, " ").trim()
        val text = buildString {
            appendLine("#EXTM3U")
            appendLine("#PLAYLIST:$safePlaylistName")
            for (ref in playlist.items) {
                val track = libraryById[ref.trackId]
                val seconds = ((track?.durationMs ?: ref.durationMs) / 1000L).coerceAtLeast(0L)
                val artist = (track?.artist ?: ref.artist).replace(LINE_BREAK_REGEX, " ").trim()
                val title = (track?.title ?: ref.title).replace(LINE_BREAK_REGEX, " ").trim()
                val path = when {
                    track == null -> title
                    track.relativeFolder.isNotBlank() -> "${track.relativeFolder}/${track.displayName}"
                    else -> track.displayName
                }.replace(LINE_BREAK_REGEX, " ").trim()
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
        val rawText = runCatching {
            context.applicationContext.contentResolver.openInputStream(sourceUri)?.use { input ->
                AtomicFileStore.readBoundedUtf8(input, MAX_M3U_BYTES)
            }
        }.getOrNull() ?: return@withContext null

        val byId = HashMap<String, AudioTrack>(libraryTracks.size)
        val byRelPath = HashMap<String, AudioTrack>(libraryTracks.size)
        val byFileName = HashMap<String, AudioTrack>(libraryTracks.size)
        val byArtistTitle = HashMap<String, AudioTrack>(libraryTracks.size)
        for (track in libraryTracks) {
            byId.putIfAbsent(track.id, track)
            val rel = (if (track.relativeFolder.isNotBlank()) "${track.relativeFolder}/${track.displayName}" else track.displayName)
                .replace('\\', '/')
                .lowercase(Locale.ROOT)
            byRelPath.putIfAbsent(rel, track)
            byFileName.putIfAbsent(track.displayName.lowercase(Locale.ROOT), track)
            byArtistTitle.putIfAbsent("${track.artist}|${track.title}".lowercase(Locale.ROOT), track)
        }

        var playlistName = fallbackName
            .removeSuffix(".m3u8")
            .removeSuffix(".m3u")
            .replace(LINE_BREAK_REGEX, " ")
            .trim()
            .ifBlank { "Импорт" }
        var pendingId: String? = null
        var pendingTitle: String? = null
        var pendingArtist: String? = null
        val matched = mutableListOf<PlaylistTrackRef>()
        val seenIds = mutableSetOf<String>()
        var unmatched = 0

        for (raw in rawText.lineSequence()) {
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
                    val normalizedPath = line.replace('\\', '/').lowercase(Locale.ROOT)
                    val fileName = normalizedPath.substringAfterLast('/')
                    val track = pendingId?.let { byId[it] }
                        ?: byRelPath[normalizedPath]
                        ?: byFileName[fileName]
                        ?: if (!pendingArtist.isNullOrBlank() && !pendingTitle.isNullOrBlank()) {
                            byArtistTitle["${pendingArtist}|${pendingTitle}".lowercase(Locale.ROOT)]
                        } else {
                            null
                        }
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
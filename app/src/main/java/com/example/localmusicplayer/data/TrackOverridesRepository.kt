package com.example.localmusicplayer.data

import android.content.Context
import androidx.compose.runtime.Immutable
import com.example.localmusicplayer.model.AudioTrack
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File

@Immutable
data class TrackOverride(
    val title: String? = null,
    val artist: String? = null,
    val hasCustomCover: Boolean = false,
    val coverVersion: Long = 0L,
    val lyricsOffsetMs: Int? = null,
    val lyricsScrollMs: Int? = null,
    val lyricsHighlightMs: Int? = null,
) {
    val isEmpty: Boolean
        get() = title == null &&
            artist == null &&
            !hasCustomCover &&
            lyricsOffsetMs == null &&
            lyricsScrollMs == null &&
            lyricsHighlightMs == null
}

fun AudioTrack.applyOverride(override: TrackOverride?): AudioTrack =
    if (override == null) {
        this
    } else {
        copy(
            title = override.title?.takeIf { it.isNotBlank() } ?: title,
            artist = override.artist?.takeIf { it.isNotBlank() } ?: artist,
        )
    }

class TrackOverridesRepository(context: Context) {
    private val file = File(context.applicationContext.filesDir, FILE_NAME)
    private val mutex = AtomicFileStore.mutexFor(FILE_NAME)

    suspend fun loadAll(): Map<String, TrackOverride> = withContext(Dispatchers.IO) {
        mutex.withLock { readLocked() }
    }

    suspend fun save(
        trackId: String,
        title: String?,
        artist: String?,
        hasCustomCover: Boolean,
        bumpCoverVersion: Boolean,
    ): Map<String, TrackOverride> = withContext(Dispatchers.IO) {
        mutex.withLock {
            val map = readLocked().toMutableMap()
            val prev = map[trackId]
            val cleanTitle = title?.trim()?.takeIf { it.isNotEmpty() }
            val cleanArtist = artist?.trim()?.takeIf { it.isNotEmpty() }
            val nextVersion = if (bumpCoverVersion) {
                (prev?.coverVersion ?: 0L) + 1L
            } else {
                prev?.coverVersion ?: 0L
            }

            val updated = TrackOverride(
                title = cleanTitle,
                artist = cleanArtist,
                hasCustomCover = hasCustomCover,
                coverVersion = nextVersion,
                lyricsOffsetMs = prev?.lyricsOffsetMs,
                lyricsScrollMs = prev?.lyricsScrollMs,
                lyricsHighlightMs = prev?.lyricsHighlightMs,
            )
            if (updated.isEmpty) {
                map.remove(trackId)
            } else {
                map[trackId] = updated
            }
            writeLocked(map)
            map
        }
    }

    suspend fun saveLyricsTiming(
        trackId: String,
        offsetMs: Int?,
        scrollMs: Int?,
        highlightMs: Int?,
    ): Map<String, TrackOverride> = withContext(Dispatchers.IO) {
        mutex.withLock {
            val map = readLocked().toMutableMap()
            val prev = map[trackId] ?: TrackOverride()
            val updated = prev.copy(
                lyricsOffsetMs = offsetMs?.coerceIn(-1_000, 1_000),
                lyricsScrollMs = scrollMs?.coerceIn(0, 700),
                lyricsHighlightMs = highlightMs?.coerceIn(0, 500),
            )
            if (updated.isEmpty) {
                map.remove(trackId)
            } else {
                map[trackId] = updated
            }
            writeLocked(map)
            map
        }
    }

    suspend fun clear(trackId: String): Map<String, TrackOverride> = withContext(Dispatchers.IO) {
        mutex.withLock {
            val map = readLocked().toMutableMap()
            map.remove(trackId)
            writeLocked(map)
            map
        }
    }

    private fun readLocked(): Map<String, TrackOverride> {
        if (!file.exists()) return emptyMap()
        return runCatching {
            val root = JSONObject(file.readText(Charsets.UTF_8))
            buildMap {
                val keys = root.keys()
                while (keys.hasNext()) {
                    val key = keys.next()
                    val obj = root.optJSONObject(key) ?: continue
                    put(
                        key,
                        TrackOverride(
                            title = obj.optString("t").takeIf { it.isNotEmpty() },
                            artist = obj.optString("a").takeIf { it.isNotEmpty() },
                            hasCustomCover = obj.optBoolean("c", false),
                            coverVersion = obj.optLong("v", 0L),
                            lyricsOffsetMs = if (obj.has("lo")) obj.optInt("lo") else null,
                            lyricsScrollMs = if (obj.has("ls")) obj.optInt("ls") else null,
                            lyricsHighlightMs = if (obj.has("lh")) obj.optInt("lh") else null,
                        ),
                    )
                }
            }
        }.onFailure {
            AtomicFileStore.backupCorruptFile(file)
        }.getOrDefault(emptyMap())
    }

    private fun writeLocked(map: Map<String, TrackOverride>) {
        val root = JSONObject()
        for ((id, ov) in map) {
            root.put(
                id,
                JSONObject().apply {
                    ov.title?.let { put("t", it) }
                    ov.artist?.let { put("a", it) }
                    put("c", ov.hasCustomCover)
                    put("v", ov.coverVersion)
                    ov.lyricsOffsetMs?.let { put("lo", it) }
                    ov.lyricsScrollMs?.let { put("ls", it) }
                    ov.lyricsHighlightMs?.let { put("lh", it) }
                },
            )
        }
        AtomicFileStore.writeTextAtomic(file, root.toString())
    }

    private companion object {
        const val FILE_NAME = "track_overrides.json"
    }
}
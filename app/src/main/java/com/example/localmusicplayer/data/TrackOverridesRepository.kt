package com.example.localmusicplayer.data

import android.content.Context
import androidx.compose.runtime.Immutable
import com.example.localmusicplayer.model.AudioTrack
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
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
)

fun AudioTrack.applyOverride(override: TrackOverride?): AudioTrack =
    if (override == null) this
    else copy(
        title = override.title?.takeIf { it.isNotBlank() } ?: title,
        artist = override.artist?.takeIf { it.isNotBlank() } ?: artist,
    )

class TrackOverridesRepository(context: Context) {
    private val appContext = context.applicationContext
    private val file = File(appContext.filesDir, "track_overrides.json")
    private val tmpFile = File(appContext.filesDir, "track_overrides.json.tmp")
    private val mutex = Mutex()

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

            if (cleanTitle == null && cleanArtist == null && !hasCustomCover) {
                map.remove(trackId)
            } else {
                map[trackId] = TrackOverride(
                    title = cleanTitle,
                    artist = cleanArtist,
                    hasCustomCover = hasCustomCover,
                    coverVersion = nextVersion,
                )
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
                        ),
                    )
                }
            }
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
                },
            )
        }
        tmpFile.writeText(root.toString(), Charsets.UTF_8)
        if (!tmpFile.renameTo(file)) {
            tmpFile.copyTo(file, overwrite = true)
            tmpFile.delete()
        }
    }
}

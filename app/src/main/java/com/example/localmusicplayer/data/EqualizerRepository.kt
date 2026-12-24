package com.example.localmusicplayer.data

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

data class EqualizerConfig(
    val enabled: Boolean = false,
    val applyToAll: Boolean = false,
    val globalBandsMb: List<Int> = emptyList(),
    val perTrackBandsMb: Map<String, List<Int>> = emptyMap(),
)

class EqualizerRepository(context: Context) {
    private val file = File(context.applicationContext.filesDir, FILE_NAME)
    private val mutex = AtomicFileStore.mutexFor(FILE_NAME)

    suspend fun load(): EqualizerConfig = withContext(Dispatchers.IO) {
        mutex.withLock { readLocked() }
    }

    suspend fun save(config: EqualizerConfig) = withContext(Dispatchers.IO) {
        mutex.withLock { writeLocked(config) }
    }

    private fun readLocked(): EqualizerConfig {
        if (!file.exists()) return EqualizerConfig()
        return runCatching {
            val root = JSONObject(file.readText(Charsets.UTF_8))
            val globalArray = root.optJSONArray("global") ?: JSONArray()
            val global = List(globalArray.length()) { globalArray.optInt(it, 0) }
            val tracksObject = root.optJSONObject("tracks") ?: JSONObject()
            val perTrack = buildMap {
                val keys = tracksObject.keys()
                while (keys.hasNext()) {
                    val key = keys.next()
                    val array = tracksObject.optJSONArray(key) ?: continue
                    put(key, List(array.length()) { array.optInt(it, 0) })
                }
            }
            EqualizerConfig(
                enabled = root.optBoolean("enabled", false),
                applyToAll = root.optBoolean("applyAll", false),
                globalBandsMb = global,
                perTrackBandsMb = perTrack,
            )
        }.onFailure {
            AtomicFileStore.backupCorruptFile(file)
        }.getOrDefault(EqualizerConfig())
    }

    private fun writeLocked(config: EqualizerConfig) {
        val root = JSONObject().apply {
            put("enabled", config.enabled)
            put("applyAll", config.applyToAll)
            put("global", JSONArray(config.globalBandsMb))
            val tracksObject = JSONObject()
            for ((id, bands) in config.perTrackBandsMb) {
                tracksObject.put(id, JSONArray(bands))
            }
            put("tracks", tracksObject)
        }
        AtomicFileStore.writeTextAtomic(file, root.toString())
    }

    private companion object {
        const val FILE_NAME = "equalizer.json"
    }
}
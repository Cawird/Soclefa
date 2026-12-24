package com.example.localmusicplayer.data

import android.content.Context
import com.example.localmusicplayer.model.Playlist
import com.example.localmusicplayer.model.PlaylistTrackRef
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.UUID

class PlaylistRepository(context: Context) {
    private val file = File(context.applicationContext.filesDir, FILE_NAME)
    private val mutex = AtomicFileStore.mutexFor(FILE_NAME)

    suspend fun loadAll(): List<Playlist> = withContext(Dispatchers.IO) {
        mutex.withLock { readLocked() }
    }

    suspend fun create(name: String): List<Playlist> = createAndReturn(name).first

    suspend fun createAndReturn(name: String): Pair<List<Playlist>, Playlist?> =
        withContext(Dispatchers.IO) {
            val clean = name.trim()
            mutex.withLock {
                val current = readLocked().toMutableList()
                if (clean.isEmpty()) return@withLock current to null
                val created = Playlist(
                    id = UUID.randomUUID().toString(),
                    name = clean,
                    items = emptyList(),
                    createdAtMillis = System.currentTimeMillis(),
                )
                current.add(created)
                writeLocked(current)
                current to created
            }
        }

    suspend fun createWithItems(
        name: String,
        items: List<PlaylistTrackRef>,
    ): List<Playlist> = withContext(Dispatchers.IO) {
        val clean = name.trim()
        mutex.withLock {
            val current = readLocked().toMutableList()
            if (clean.isEmpty()) return@withLock current
            val created = Playlist(
                id = UUID.randomUUID().toString(),
                name = clean,
                items = items.distinctBy { it.trackId },
                createdAtMillis = System.currentTimeMillis(),
            )
            current.add(created)
            writeLocked(current)
            current
        }
    }

    suspend fun rename(playlistId: String, newName: String): List<Playlist> =
        withContext(Dispatchers.IO) {
            val clean = newName.trim()
            mutex.withLock {
                val updated = readLocked().map {
                    if (it.id == playlistId && clean.isNotEmpty()) it.copy(name = clean) else it
                }
                writeLocked(updated)
                updated
            }
        }

    suspend fun delete(playlistId: String): List<Playlist> = withContext(Dispatchers.IO) {
        mutex.withLock {
            val updated = readLocked().filterNot { it.id == playlistId }
            writeLocked(updated)
            updated
        }
    }

    suspend fun addTrack(playlistId: String, ref: PlaylistTrackRef): Pair<List<Playlist>, Boolean> =
        withContext(Dispatchers.IO) {
            mutex.withLock {
                var added = false
                val updated = readLocked().map { playlist ->
                    if (playlist.id != playlistId || playlist.items.any { it.trackId == ref.trackId }) {
                        playlist
                    } else {
                        added = true
                        playlist.copy(items = playlist.items + ref)
                    }
                }
                if (added) writeLocked(updated)
                updated to added
            }
        }

    suspend fun removeTrack(playlistId: String, trackId: String): List<Playlist> =
        withContext(Dispatchers.IO) {
            mutex.withLock {
                val updated = readLocked().map { playlist ->
                    if (playlist.id == playlistId) {
                        playlist.copy(items = playlist.items.filterNot { it.trackId == trackId })
                    } else {
                        playlist
                    }
                }
                writeLocked(updated)
                updated
            }
        }

    suspend fun replaceItems(
        playlistId: String,
        newItems: List<PlaylistTrackRef>,
    ): List<Playlist> = withContext(Dispatchers.IO) {
        mutex.withLock {
            val distinct = newItems.distinctBy { it.trackId }
            val updated = readLocked().map { playlist ->
                if (playlist.id == playlistId) playlist.copy(items = distinct) else playlist
            }
            writeLocked(updated)
            updated
        }
    }

    private fun readLocked(): List<Playlist> {
        if (!file.exists()) return emptyList()
        return runCatching {
            val root = JSONArray(file.readText(Charsets.UTF_8))
            buildList(root.length()) {
                for (i in 0 until root.length()) {
                    val obj = root.optJSONObject(i) ?: continue
                    val id = obj.optString("id")
                    val name = obj.optString("name")
                    if (id.isEmpty() || name.isEmpty()) continue
                    val itemsArr = obj.optJSONArray("items") ?: JSONArray()
                    val refs = buildList(itemsArr.length()) {
                        for (j in 0 until itemsArr.length()) {
                            val item = itemsArr.optJSONObject(j) ?: continue
                            val trackId = item.optString("tid")
                            if (trackId.isNotEmpty()) {
                                add(
                                    PlaylistTrackRef(
                                        trackId,
                                        item.optString("t"),
                                        item.optString("a"),
                                        item.optLong("d", 0L),
                                    ),
                                )
                            }
                        }
                    }
                    add(Playlist(id, name, refs, obj.optLong("c", 0L)))
                }
            }
        }.onFailure {
            AtomicFileStore.backupCorruptFile(file)
        }.getOrDefault(emptyList())
    }

    private fun writeLocked(playlists: List<Playlist>) {
        val root = JSONArray()
        for (playlist in playlists) {
            val items = JSONArray()
            for (ref in playlist.items) {
                items.put(
                    JSONObject()
                        .put("tid", ref.trackId)
                        .put("t", ref.title)
                        .put("a", ref.artist)
                        .put("d", ref.durationMs),
                )
            }
            root.put(
                JSONObject()
                    .put("id", playlist.id)
                    .put("name", playlist.name)
                    .put("c", playlist.createdAtMillis)
                    .put("items", items),
            )
        }
        AtomicFileStore.writeTextAtomic(file, root.toString())
    }

    private companion object {
        const val FILE_NAME = "playlists.json"
    }
}
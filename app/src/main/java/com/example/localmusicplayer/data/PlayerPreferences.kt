package com.example.localmusicplayer.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.localmusicplayer.model.LibrarySource
import com.example.localmusicplayer.model.AppAccentColor
import com.example.localmusicplayer.model.AppThemeMode
import com.example.localmusicplayer.model.PlaybackMode
import com.example.localmusicplayer.model.PlayerSettings
import com.example.localmusicplayer.model.SortOrder
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import java.io.IOException

private val Context.playerDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "player_settings",
)

class PlayerPreferences(context: Context) {
    private val dataStore = context.applicationContext.playerDataStore

    val settings: Flow<PlayerSettings> = dataStore.data
        .catch { error ->
            if (error is IOException) emit(emptyPreferences()) else throw error
        }
        .map { prefs ->
            PlayerSettings(
                isLoaded = true,
                librarySource = enumOrDefault(prefs[KEY_LIBRARY_SOURCE], LibrarySource.DEVICE),
                sortOrder = enumOrDefault(prefs[KEY_SORT_ORDER], SortOrder.TITLE),
                includeNonMusicAudio = prefs[KEY_INCLUDE_NON_MUSIC] ?: true,
                safFolderUri = prefs[KEY_FOLDER_URI]?.takeIf { it.isNotBlank() },
                safFolderName = prefs[KEY_FOLDER_NAME]?.takeIf { it.isNotBlank() },
                playbackMode = enumOrDefault(prefs[KEY_PLAYBACK_MODE], PlaybackMode.REPEAT_QUEUE),
                lastTrackId = prefs[KEY_LAST_TRACK_ID]?.takeIf { it.isNotBlank() },
                lastPositionMs = prefs[KEY_LAST_POSITION_MS] ?: 0L,
                favoriteTrackIds = parseFavorites(prefs[KEY_FAVORITES]),
                dynamicCoverAccent = prefs[KEY_DYNAMIC_COVER_ACCENT] ?: false,
                themeMode = enumOrDefault(prefs[KEY_THEME_MODE], AppThemeMode.SYSTEM),
                accentColor = enumOrDefault(prefs[KEY_ACCENT_COLOR], AppAccentColor.WHITE),
            )
        }

    suspend fun setLibrarySource(source: LibrarySource) {
        dataStore.edit { it[KEY_LIBRARY_SOURCE] = source.name }
    }

    suspend fun setSortOrder(order: SortOrder) {
        dataStore.edit { it[KEY_SORT_ORDER] = order.name }
    }

    suspend fun setIncludeNonMusicAudio(enabled: Boolean) {
        dataStore.edit { it[KEY_INCLUDE_NON_MUSIC] = enabled }
    }

    suspend fun saveSafFolder(uriString: String, displayName: String?) {
        dataStore.edit { prefs ->
            prefs[KEY_FOLDER_URI] = uriString
            if (displayName.isNullOrBlank()) {
                prefs.remove(KEY_FOLDER_NAME)
            } else {
                prefs[KEY_FOLDER_NAME] = displayName
            }
        }
    }

    suspend fun updateSafFolderName(uriString: String, displayName: String?) {
        dataStore.edit { prefs ->
            if (prefs[KEY_FOLDER_URI] == uriString && !displayName.isNullOrBlank()) {
                prefs[KEY_FOLDER_NAME] = displayName
            }
        }
    }

    suspend fun setPlaybackMode(mode: PlaybackMode) {
        dataStore.edit { it[KEY_PLAYBACK_MODE] = mode.name }
    }

    suspend fun saveLastPlayback(trackId: String?, positionMs: Long) {
        dataStore.edit { prefs ->
            if (trackId.isNullOrBlank()) {
                prefs.remove(KEY_LAST_TRACK_ID)
                prefs[KEY_LAST_POSITION_MS] = 0L
            } else {
                prefs[KEY_LAST_TRACK_ID] = trackId
                prefs[KEY_LAST_POSITION_MS] = positionMs.coerceAtLeast(0L)
            }
        }
    }

    suspend fun toggleFavorite(trackId: String) {
        dataStore.edit { prefs ->
            val current = parseFavorites(prefs[KEY_FAVORITES]).toMutableList()
            if (!current.remove(trackId)) {
                current.add(0, trackId)
            }
            prefs[KEY_FAVORITES] = JSONArray(current).toString()
        }
    }

    suspend fun addFavorites(trackIds: List<String>) {
        if (trackIds.isEmpty()) return
        dataStore.edit { prefs ->
            val current = parseFavorites(prefs[KEY_FAVORITES]).toMutableList()
            val existing = current.toMutableSet()
            for (id in trackIds) {
                if (existing.add(id)) current.add(0, id)
            }
            prefs[KEY_FAVORITES] = JSONArray(current).toString()
        }
    }

    suspend fun applyBackupMeta(meta: BackupMetaPayload) {
        dataStore.edit { prefs ->
            prefs[KEY_FAVORITES] = JSONArray(meta.favoriteTrackIds).toString()
            prefs[KEY_THEME_MODE] = meta.themeMode.name
            prefs[KEY_ACCENT_COLOR] = meta.accentColor.name
            prefs[KEY_INCLUDE_NON_MUSIC] = meta.includeNonMusicAudio
            prefs[KEY_DYNAMIC_COVER_ACCENT] = meta.dynamicCoverAccent
        }
    }

    suspend fun setDynamicCoverAccent(enabled: Boolean) {
        dataStore.edit { it[KEY_DYNAMIC_COVER_ACCENT] = enabled }
    }

    suspend fun setThemeMode(mode: AppThemeMode) {
        dataStore.edit { it[KEY_THEME_MODE] = mode.name }
    }

    suspend fun setAccentColor(color: AppAccentColor) {
        dataStore.edit { it[KEY_ACCENT_COLOR] = color.name }
    }

    private fun parseFavorites(raw: String?): List<String> {
        if (raw.isNullOrBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList(arr.length()) {
                for (i in 0 until arr.length()) {
                    val id = arr.optString(i)
                    if (id.isNotEmpty()) add(id)
                }
            }
        }.getOrDefault(emptyList())
    }

    private inline fun <reified T : Enum<T>> enumOrDefault(raw: String?, default: T): T {
        if (raw.isNullOrBlank()) return default
        return runCatching { enumValueOf<T>(raw) }.getOrDefault(default)
    }

    private companion object {
        val KEY_LIBRARY_SOURCE = stringPreferencesKey("library_source")
        val KEY_SORT_ORDER = stringPreferencesKey("sort_order")
        val KEY_INCLUDE_NON_MUSIC = booleanPreferencesKey("include_non_music_audio")
        val KEY_FOLDER_URI = stringPreferencesKey("music_folder_uri")
        val KEY_FOLDER_NAME = stringPreferencesKey("music_folder_name")
        val KEY_PLAYBACK_MODE = stringPreferencesKey("playback_mode")
        val KEY_LAST_TRACK_ID = stringPreferencesKey("last_track_id")
        val KEY_LAST_POSITION_MS = longPreferencesKey("last_position_ms")
        val KEY_FAVORITES = stringPreferencesKey("favorite_track_ids")
        val KEY_DYNAMIC_COVER_ACCENT = booleanPreferencesKey("dynamic_cover_accent")
        val KEY_THEME_MODE = stringPreferencesKey("theme_mode")
        val KEY_ACCENT_COLOR = stringPreferencesKey("accent_color")
    }
}

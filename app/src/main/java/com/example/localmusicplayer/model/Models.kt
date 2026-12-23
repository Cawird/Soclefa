package com.example.localmusicplayer.model

import android.net.Uri
import androidx.compose.runtime.Immutable

enum class LibrarySource {
    DEVICE,
    SAF_FOLDER,
    FAVORITES,
}

enum class SortOrder {
    TITLE,
    ARTIST,
    DURATION,
    DATE_ADDED,
}

enum class UiTabContext {
    ALL_MUSIC,
    PLAYLISTS_LIST,
    PLAYLIST_DETAIL,
    FAVORITES,
}

enum class SortDirection {
    ASC,
    DESC;

    fun toggle(): SortDirection = if (this == ASC) DESC else ASC
}

enum class SortField {
    NONE,
    TITLE,
    ARTIST,
    DURATION,
    DATE_ADDED,
    TRACK_COUNT;

    fun defaultDirection(): SortDirection = when (this) {
        TITLE, ARTIST, NONE -> SortDirection.ASC
        DURATION, DATE_ADDED, TRACK_COUNT -> SortDirection.DESC
    }
}

@Immutable
data class SortSpec(
    val field: SortField = SortField.NONE,
    val direction: SortDirection = SortDirection.ASC,
) {
    fun toggleOrSelect(target: SortField): SortSpec = when {
        target == SortField.NONE -> SortSpec()
        field == target -> copy(direction = direction.toggle())
        else -> SortSpec(field = target, direction = target.defaultDirection())
    }
}

enum class PlaybackMode {
    REPEAT_QUEUE,
    REPEAT_ONE,
    SHUFFLE_ONCE,
    QUEUE_ONCE;

    fun next(): PlaybackMode {
        val all = entries
        return all[(ordinal + 1) % all.size]
    }
}

enum class FolderAccessMode {
    PERSISTENT_READ_WRITE,
    PERSISTENT_READ_ONLY,
    TEMPORARY_SESSION_ONLY,
}

enum class AppThemeMode {
    SYSTEM,
    DARK,
    LIGHT,
}

enum class AppAccentColor(val darkHex: Long, val lightHex: Long) {
    WHITE(darkHex = 0xFFFFFFFF, lightHex = 0xFF111111),
    ORANGE(darkHex = 0xFFE09145, lightHex = 0xFFB86B22),
    GREEN(darkHex = 0xFF6BBF8A, lightHex = 0xFF2E7D4E),
    PURPLE(darkHex = 0xFFA792E8, lightHex = 0xFF644BB0),
    BLUE(darkHex = 0xFF6BA5E7, lightHex = 0xFF2C6AB0),
}

@Immutable
data class AudioTrack(
    val id: String,
    val uri: Uri,
    val title: String,
    val artist: String,
    val album: String = "",
    val displayName: String,
    val relativeFolder: String = "",
    val durationMs: Long = 0L,
    val sizeBytes: Long? = null,
    val dateAddedSec: Long = 0L,
    val mimeType: String? = null,
    val documentId: String? = null,
    val lastModifiedMillis: Long? = null,
    val isFromSaf: Boolean = false,
)

@Immutable
data class PlayerSettings(
    val isLoaded: Boolean = false,
    val librarySource: LibrarySource = LibrarySource.DEVICE,
    val sortOrder: SortOrder = SortOrder.TITLE,
    val includeNonMusicAudio: Boolean = true,
    val safFolderUri: String? = null,
    val safFolderName: String? = null,
    val playbackMode: PlaybackMode = PlaybackMode.REPEAT_QUEUE,
    val lastTrackId: String? = null,
    val lastPositionMs: Long = 0L,
    val favoriteTrackIds: List<String> = emptyList(),
    val dynamicCoverAccent: Boolean = false,
    val themeMode: AppThemeMode = AppThemeMode.SYSTEM,
    val accentColor: AppAccentColor = AppAccentColor.WHITE,
)

sealed interface SafScanResult {
    data class Success(
        val folderDisplayName: String,
        val accessMode: FolderAccessMode,
        val tracks: List<AudioTrack>,
    ) : SafScanResult

    data object PermissionLost : SafScanResult
    data object FolderUnavailable : SafScanResult
    data class Error(val detail: String) : SafScanResult
}

@Immutable
data class PlaylistTrackRef(
    val trackId: String,
    val title: String,
    val artist: String,
    val durationMs: Long = 0L,
)

@Immutable
data class Playlist(
    val id: String,
    val name: String,
    val items: List<PlaylistTrackRef>,
    val createdAtMillis: Long,
)

data class ImportSummary(
    val copiedCount: Int,
    val skippedDuplicates: Int,
    val errorCount: Int,
)

@Immutable
data class PlaybackUiState(
    val isConnected: Boolean = false,
    val currentTrackId: String? = null,
    val currentTitle: String = "",
    val currentArtist: String = "",
    val isPlaying: Boolean = false,
    val isEnded: Boolean = false,
    val durationMs: Long = 0L,
    val playbackMode: PlaybackMode = PlaybackMode.REPEAT_QUEUE,
    val errorMessage: String? = null,
    val unavailableTrackIds: Set<String> = emptySet(),
)

private val AUDIO_EXT_REGEX = Regex(
    pattern = """(?:\.(mp3|m4a|aac|flac|ogg|oga|opus|wav|wma|amr|mka|weba|mp4))+\.*$""",
    option = RegexOption.IGNORE_CASE,
)
private val MULTI_SPACE_REGEX = Regex("""\s+""")
private val COMMON_TITLE_TAG_REGEX = Regex(
    pattern = """(?:\s*[\[(](?:official\s+(?:music\s+)?(?:video|audio)|official|lyrics?|lyric\s+video|music\s+video|visualizer|audio|hq|4k|remastered)[\])])+?\s*$""",
    option = RegexOption.IGNORE_CASE,
)

fun formatTrackTitle(rawTitle: String?, displayName: String, fallback: String): String {
    val cleanRaw = rawTitle?.trim()?.takeIf { it.isNotEmpty() && (it != "<unknown>") }
    val trimmedDisplay = displayName.trim()
    val fileBase = trimmedDisplay.replace(AUDIO_EXT_REGEX, "").trim()

    val candidate = (cleanRaw ?: fileBase).replace(AUDIO_EXT_REGEX, "").trim()
    val cleanedCandidate = candidate
        .replace(COMMON_TITLE_TAG_REGEX, "")
        .replace('_', ' ')
        .replace(MULTI_SPACE_REGEX, " ")
        .trim()
    if (cleanedCandidate.isEmpty() || cleanedCandidate.equals("<unknown>", ignoreCase = true)) return fallback

    val looksLikeFileName = cleanRaw == null ||
        candidate.equals(fileBase, ignoreCase = true) ||
        candidate.equals(trimmedDisplay, ignoreCase = true) ||
        (!candidate.contains(' ') && candidate.contains('_'))

    return if (looksLikeFileName) {
        cleanedCandidate.ifEmpty { fallback }
    } else {
        cleanedCandidate
    }
}

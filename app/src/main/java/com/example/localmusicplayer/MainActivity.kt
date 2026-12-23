package com.example.localmusicplayer

import android.Manifest
import android.content.ActivityNotFoundException
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.SystemBarStyle
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.core.content.ContextCompat
import androidx.core.net.toUri
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import java.io.IOException
import com.example.localmusicplayer.data.MediaStoreAudioScanner
import com.example.localmusicplayer.data.AlbumArtLoader
import com.example.localmusicplayer.data.BackupManager
import com.example.localmusicplayer.data.LyricsLoader
import com.example.localmusicplayer.data.ManualTracksRepository
import com.example.localmusicplayer.data.M3u8Codec
import com.example.localmusicplayer.data.PlayerPreferences
import com.example.localmusicplayer.data.PlaylistRepository
import com.example.localmusicplayer.data.SafStorage
import com.example.localmusicplayer.data.TrackOverride
import com.example.localmusicplayer.data.TrackOverridesRepository
import com.example.localmusicplayer.data.applyOverride
import com.example.localmusicplayer.model.AudioTrack
import com.example.localmusicplayer.model.AppThemeMode
import com.example.localmusicplayer.model.FolderAccessMode
import com.example.localmusicplayer.model.LibrarySource
import com.example.localmusicplayer.model.PlayerSettings
import com.example.localmusicplayer.model.Playlist
import com.example.localmusicplayer.model.PlaylistTrackRef
import com.example.localmusicplayer.model.SafScanResult
import com.example.localmusicplayer.model.SortOrder
import com.example.localmusicplayer.playback.PlaybackController
import com.example.localmusicplayer.ui.LibraryStatsInfo
import com.example.localmusicplayer.ui.MusicPlayerApp
import com.example.localmusicplayer.ui.theme.LocalMusicPlayerTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val preferences = PlayerPreferences(applicationContext)

        setContent {
            val context = LocalContext.current
            val resources = LocalResources.current
            val scope = rememberCoroutineScope()
            val lifecycleOwner = LocalLifecycleOwner.current

            val settings by preferences.settings.collectAsStateWithLifecycle(
                initialValue = PlayerSettings(),
            )
            val isDarkTheme = when (settings.themeMode) {
                AppThemeMode.SYSTEM -> isSystemInDarkTheme()
                AppThemeMode.DARK -> true
                AppThemeMode.LIGHT -> false
            }
            LaunchedEffect(isDarkTheme) {
                enableEdgeToEdge(
                    statusBarStyle = if (isDarkTheme) {
                        SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
                    } else {
                        SystemBarStyle.light(
                            android.graphics.Color.TRANSPARENT,
                            android.graphics.Color.TRANSPARENT,
                        )
                    },
                    navigationBarStyle = if (isDarkTheme) {
                        SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
                    } else {
                        SystemBarStyle.light(
                            android.graphics.Color.TRANSPARENT,
                            android.graphics.Color.TRANSPARENT,
                        )
                    },
                )
            }
            var activeTab by rememberSaveable { mutableStateOf<LibrarySource?>(null) }
            val currentSource = activeTab ?: settings.librarySource

            val audioPermission = remember {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    Manifest.permission.READ_MEDIA_AUDIO
                } else {
                    Manifest.permission.READ_EXTERNAL_STORAGE
                }
            }

            fun checkAudioPerm(): Boolean =
                ContextCompat.checkSelfPermission(context, audioPermission) ==
                    PackageManager.PERMISSION_GRANTED

            var hasAudioPermission by remember { mutableStateOf(checkAudioPerm()) }
            var askedNotificationsOnce by rememberSaveable { mutableStateOf(false) }

            // Separate caches so switching between DEVICE and SAF is instant (0 ms reload!)
            var deviceTracks by remember { mutableStateOf<List<AudioTrack>>(emptyList()) }
            var deviceLoaded by remember { mutableStateOf(false) }
            var loadedIncludeNonMusic by remember { mutableStateOf<Boolean?>(null) }
            var deviceRefreshTrigger by remember { mutableIntStateOf(0) }
            var lastScannedDeviceTrigger by remember { mutableIntStateOf(-1) }

            var safScanResult by remember { mutableStateOf<SafScanResult?>(null) }
            var safLoadedUri by remember { mutableStateOf<String?>(null) }
            var safRefreshTrigger by remember { mutableIntStateOf(0) }
            var lastScannedSafTrigger by remember { mutableIntStateOf(-1) }

            var hiddenTrackIds by remember { mutableStateOf<Set<String>>(emptySet()) }
            var temporarySessionUri by rememberSaveable { mutableStateOf<String?>(null) }
            var isScanning by remember { mutableStateOf(false) }
            var isImporting by remember { mutableStateOf(false) }
            var searchQuery by rememberSaveable { mutableStateOf("") }
            var noticeMessage by remember { mutableStateOf<String?>(null) }
            var pendingPlaylistExport by remember { mutableStateOf<Playlist?>(null) }
            var pendingLyricsTrackId by remember { mutableStateOf<String?>(null) }
            var pendingCoverTrackId by remember { mutableStateOf<String?>(null) }
            var lyricsRefreshTrigger by remember { mutableIntStateOf(0) }
            val playlistRepository = remember { PlaylistRepository(applicationContext) }
            val overridesRepo = remember { TrackOverridesRepository(applicationContext) }
            var trackOverrides by remember { mutableStateOf<Map<String, TrackOverride>>(emptyMap()) }
            LaunchedEffect(Unit) {
                trackOverrides = overridesRepo.loadAll()
            }
            var playlists by remember { mutableStateOf<List<Playlist>>(emptyList()) }
            var selectedPlaylistId by rememberSaveable { mutableStateOf<String?>(null) }
            LaunchedEffect(Unit) {
                playlists = playlistRepository.loadAll()
            }

            val unknownArtist = stringResource(R.string.unknown_artist)
            var manualTracks by remember { mutableStateOf<List<AudioTrack>>(emptyList()) }
            val manualTracksRepo = remember { ManualTracksRepository(applicationContext) }
            LaunchedEffect(unknownArtist) {
                manualTracks = manualTracksRepo.loadAll(unknownArtist)
            }
            val combinedDeviceTracks = remember(deviceTracks, manualTracks, trackOverrides) {
                val uris = deviceTracks.map { it.uri.toString() }.toSet()
                (deviceTracks + manualTracks.filter { it.uri.toString() !in uris })
                    .map { track -> track.applyOverride(trackOverrides[track.id]) }
            }
            val deviceLabel = stringResource(R.string.source_device_label)
            val folderFallbackLabel = stringResource(R.string.source_folder_fallback)
            val folderPickerUnavailable = stringResource(R.string.folder_picker_unavailable)
            val filePickerUnavailable = stringResource(R.string.file_picker_unavailable)

            val playbackController = remember {
                PlaybackController(
                    context = context.applicationContext,
                    onModeChanged = { mode ->
                        scope.launch { preferences.setPlaybackMode(mode) }
                    },
                    onSavePosition = { trackId, posMs ->
                        scope.launch { preferences.saveLastPlayback(trackId, posMs) }
                    },
                )
            }
            val playbackState by playbackController.state.collectAsStateWithLifecycle()

            LaunchedEffect(settings.isLoaded) {
                if (settings.isLoaded) {
                    playbackController.connect(settings.playbackMode)
                }
            }

            DisposableEffect(lifecycleOwner) {
                val observer = LifecycleEventObserver { _, event ->
                    when (event) {
                        Lifecycle.Event.ON_RESUME -> {
                            val granted = checkAudioPerm()
                            if (hasAudioPermission && !granted) {
                                deviceTracks = emptyList()
                                deviceLoaded = false
                            }
                            hasAudioPermission = granted
                        }
                        Lifecycle.Event.ON_STOP -> {
                            playbackController.saveSnapshot()
                        }
                        else -> Unit
                    }
                }
                lifecycleOwner.lifecycle.addObserver(observer)
                onDispose {
                    lifecycleOwner.lifecycle.removeObserver(observer)
                    playbackController.release()
                }
            }

            val notificationPermLauncher = rememberLauncherForActivityResult(
                ActivityResultContracts.RequestPermission(),
            ) { /* Playback works even if declined. */ }

            val audioPermLauncher = rememberLauncherForActivityResult(
                ActivityResultContracts.RequestPermission(),
            ) { granted ->
                hasAudioPermission = granted
                if (granted) {
                    deviceLoaded = false
                    deviceRefreshTrigger++
                }
            }

            val folderPickerLauncher = rememberLauncherForActivityResult(
                ActivityResultContracts.OpenDocumentTree(),
            ) { pickedUri ->
                if (pickedUri == null) return@rememberLauncherForActivityResult
                val previous = settings.safFolderUri
                if (previous != null && previous != pickedUri.toString()) {
                    SafStorage.releasePersistablePermissionIfHeld(
                        context.contentResolver,
                        previous.toUri(),
                    )
                }
                val mode = SafStorage.takePersistablePermission(context.contentResolver, pickedUri)
                temporarySessionUri = if (mode == FolderAccessMode.TEMPORARY_SESSION_ONLY) {
                    pickedUri.toString()
                } else {
                    null
                }
                scope.launch {
                    preferences.saveSafFolder(pickedUri.toString(), displayName = null)
                    preferences.setLibrarySource(LibrarySource.SAF_FOLDER)
                    safLoadedUri = null
                    safRefreshTrigger++
                }
            }

            val addManualAudioLauncher = rememberLauncherForActivityResult(
                ActivityResultContracts.OpenMultipleDocuments(),
            ) { uris ->
                if (uris.isEmpty()) return@rememberLauncherForActivityResult
                scope.launch {
                    isImporting = true
                    val (updated, added, skipped) = manualTracksRepo.addUris(
                        uris = uris,
                        existingTracks = deviceTracks,
                        unknownArtist = unknownArtist,
                    )
                    manualTracks = updated
                    isImporting = false
                    noticeMessage = resources.getString(
                        R.string.manual_import_summary,
                        added,
                        skipped,
                    )
                }
            }

            val exportPlaylistLauncher = rememberLauncherForActivityResult(
                ActivityResultContracts.CreateDocument("audio/x-mpegurl"),
            ) { uri ->
                val playlist = pendingPlaylistExport
                pendingPlaylistExport = null
                if (uri == null || playlist == null) return@rememberLauncherForActivityResult
                scope.launch {
                    val exported = M3u8Codec.exportToUri(
                        context = context,
                        targetUri = uri,
                        playlist = playlist,
                        libraryById = (
                            combinedDeviceTracks +
                                (safScanResult as? SafScanResult.Success)?.tracks.orEmpty()
                            ).associateBy { it.id },
                    )
                    noticeMessage = resources.getString(
                        if (exported) R.string.playlist_export_ok else R.string.playlist_export_err,
                    )
                }
            }

            val importPlaylistLauncher = rememberLauncherForActivityResult(
                ActivityResultContracts.OpenDocument(),
            ) { uri ->
                if (uri == null) return@rememberLauncherForActivityResult
                scope.launch {
                    val fallbackName = Uri.decode(uri.lastPathSegment.orEmpty().substringAfterLast('/'))
                    val result = M3u8Codec.importFromUri(
                        context = context,
                        sourceUri = uri,
                        fallbackName = fallbackName,
                        libraryTracks = (
                            combinedDeviceTracks +
                                (safScanResult as? SafScanResult.Success)?.tracks.orEmpty()
                            ).distinctBy { it.id },
                    )
                    if (result == null) {
                        noticeMessage = resources.getString(R.string.playlist_import_err)
                        return@launch
                    }
                    val createdPlaylists = playlistRepository.create(result.playlistName)
                    val created = createdPlaylists.lastOrNull()
                    playlists = if (created == null) {
                        createdPlaylists
                    } else {
                        playlistRepository.replaceItems(created.id, result.matchedRefs)
                    }
                    noticeMessage = resources.getString(
                        R.string.playlist_import_summary,
                        result.playlistName,
                        result.matchedRefs.size,
                        result.unmatchedCount,
                    )
                }
            }

            val exportBackupLauncher = rememberLauncherForActivityResult(
                ActivityResultContracts.CreateDocument("application/zip"),
            ) { uri ->
                if (uri == null) return@rememberLauncherForActivityResult
                scope.launch {
                    val exported = BackupManager.exportZip(context, uri, settings)
                    noticeMessage = resources.getString(
                        if (exported) R.string.backup_export_ok else R.string.backup_export_err,
                    )
                }
            }

            val importBackupLauncher = rememberLauncherForActivityResult(
                ActivityResultContracts.OpenDocument(),
            ) { uri ->
                if (uri == null) return@rememberLauncherForActivityResult
                scope.launch {
                    val restored = BackupManager.importZip(context, uri)
                    if (restored == null) {
                        noticeMessage = resources.getString(R.string.backup_import_err)
                        return@launch
                    }

                    try {
                        val (restoredCount, meta) = restored
                        meta?.let { preferences.applyBackupMeta(it) }
                        playlists = playlistRepository.loadAll()
                        trackOverrides = overridesRepo.loadAll().mapValues { (_, override) ->
                            override.copy(coverVersion = override.coverVersion + 1L)
                        }
                        manualTracks = manualTracksRepo.loadAll(unknownArtist)
                        AlbumArtLoader.clearAllCaches(context)
                        lyricsRefreshTrigger++
                        deviceLoaded = false
                        deviceRefreshTrigger++
                        playbackController.reloadEqualizer()
                        noticeMessage = resources.getString(
                            R.string.backup_import_ok,
                            restoredCount,
                        )
                    } catch (error: CancellationException) {
                        throw error
                    } catch (_: Exception) {
                        noticeMessage = resources.getString(R.string.backup_import_err)
                    }
                }
            }

            val attachLyricsLauncher = rememberLauncherForActivityResult(
                ActivityResultContracts.OpenDocument(),
            ) { uri ->
                val trackId = pendingLyricsTrackId
                pendingLyricsTrackId = null
                if (uri == null || trackId == null) return@rememberLauncherForActivityResult
                scope.launch {
                    try {
                        LyricsLoader.attachFromUri(context, trackId, uri)
                        lyricsRefreshTrigger++
                    } catch (error: CancellationException) {
                        throw error
                    } catch (_: Exception) {
                        noticeMessage = resources.getString(R.string.lyrics_load_error)
                    }
                }
            }

            val editCoverLauncher = rememberLauncherForActivityResult(
                ActivityResultContracts.OpenDocument(),
            ) { uri ->
                val trackId = pendingCoverTrackId
                pendingCoverTrackId = null
                if (uri == null || trackId == null) return@rememberLauncherForActivityResult
                scope.launch {
                    val saved = AlbumArtLoader.saveCustomCover(context, trackId, uri)
                    if (!saved) {
                        noticeMessage = filePickerUnavailable
                        return@launch
                    }
                    val previous = trackOverrides[trackId]
                    trackOverrides = overridesRepo.save(
                        trackId = trackId,
                        title = previous?.title,
                        artist = previous?.artist,
                        hasCustomCover = true,
                        bumpCoverVersion = true,
                    )
                }
            }

            // Cached MediaStore scan: skips re-query when returning from SAF tab
            LaunchedEffect(
                settings.isLoaded,
                currentSource,
                settings.includeNonMusicAudio,
                hasAudioPermission,
                deviceRefreshTrigger,
            ) {
                if (!settings.isLoaded || currentSource != LibrarySource.DEVICE) return@LaunchedEffect
                if (!hasAudioPermission) {
                    deviceTracks = emptyList()
                    deviceLoaded = false
                    return@LaunchedEffect
                }
                val needsScan = !deviceLoaded ||
                    loadedIncludeNonMusic != settings.includeNonMusicAudio ||
                    lastScannedDeviceTrigger != deviceRefreshTrigger
                if (!needsScan) return@LaunchedEffect

                isScanning = true
                deviceTracks = MediaStoreAudioScanner.scanDeviceAudio(
                    context = context,
                    includeNonMusicAudio = settings.includeNonMusicAudio,
                    unknownArtist = unknownArtist,
                )
                deviceLoaded = true
                loadedIncludeNonMusic = settings.includeNonMusicAudio
                lastScannedDeviceTrigger = deviceRefreshTrigger
                isScanning = false
            }

            // Cached SAF scan: skips re-query when returning from Device tab
            LaunchedEffect(
                settings.isLoaded,
                currentSource,
                settings.safFolderUri,
                safRefreshTrigger,
            ) {
                if (!settings.isLoaded || currentSource != LibrarySource.SAF_FOLDER) return@LaunchedEffect
                val uriStr = settings.safFolderUri ?: run {
                    safScanResult = null
                    safLoadedUri = null
                    return@LaunchedEffect
                }
                val needsScan = safLoadedUri != uriStr || lastScannedSafTrigger != safRefreshTrigger
                if (!needsScan) return@LaunchedEffect

                isScanning = true
                val result = SafStorage.scanFolder(
                    context = context,
                    treeUri = uriStr.toUri(),
                    allowTemporarySessionGrant = temporarySessionUri == uriStr,
                    unknownArtist = unknownArtist,
                )
                safScanResult = result
                safLoadedUri = uriStr
                lastScannedSafTrigger = safRefreshTrigger
                isScanning = false
                if (result is SafScanResult.Success && result.folderDisplayName.isNotBlank()) {
                    preferences.updateSafFolderName(uriStr, result.folderDisplayName)
                }
            }

            val safRaw = remember(safScanResult, trackOverrides) {
                (safScanResult as? SafScanResult.Success)?.tracks.orEmpty()
                    .map { track -> track.applyOverride(trackOverrides[track.id]) }
            }
            val deviceVisible by produceState(
                initialValue = emptyList(),
                combinedDeviceTracks,
                settings.sortOrder,
                searchQuery,
                hiddenTrackIds,
            ) {
                value = withContext(Dispatchers.Default) {
                    filterAndSort(combinedDeviceTracks, settings.sortOrder, searchQuery, hiddenTrackIds)
                }
            }
            val safVisible by produceState(
                initialValue = emptyList(),
                safRaw,
                settings.sortOrder,
                searchQuery,
                hiddenTrackIds,
            ) {
                value = withContext(Dispatchers.Default) {
                    filterAndSort(safRaw, settings.sortOrder, searchQuery, hiddenTrackIds)
                }
            }
            val favoriteTracksRaw = remember(combinedDeviceTracks, settings.favoriteTrackIds) {
                val byId = combinedDeviceTracks.associateBy { it.id }
                settings.favoriteTrackIds.mapNotNull { byId[it] }
            }
            val favoriteVisible by produceState(
                initialValue = emptyList(),
                favoriteTracksRaw,
                searchQuery,
                hiddenTrackIds,
            ) {
                val query = searchQuery.trim().lowercase(Locale.ROOT)
                value = favoriteTracksRaw.filter { track ->
                    track.id !in hiddenTrackIds &&
                        (query.isEmpty() ||
                            track.title.lowercase(Locale.ROOT).contains(query) ||
                            track.artist.lowercase(Locale.ROOT).contains(query) ||
                            track.displayName.lowercase(Locale.ROOT).contains(query))
                }
            }
            val visibleTracks = when (currentSource) {
                LibrarySource.DEVICE -> deviceVisible
                LibrarySource.SAF_FOLDER -> safVisible
                LibrarySource.FAVORITES -> favoriteVisible
            }

            val deviceStats = remember(combinedDeviceTracks, deviceLoaded, hiddenTrackIds, deviceLabel) {
                val active = combinedDeviceTracks.filter { it.id !in hiddenTrackIds }
                LibraryStatsInfo(
                    title = deviceLabel,
                    isLoaded = deviceLoaded,
                    trackCount = active.size,
                    totalDurationMs = active.sumOf { it.durationMs },
                )
            }

            val safStats = remember(safScanResult, safLoadedUri, hiddenTrackIds, settings.safFolderName, folderFallbackLabel) {
                val tracks = (safScanResult as? SafScanResult.Success)?.tracks.orEmpty()
                    .filter { it.id !in hiddenTrackIds }
                LibraryStatsInfo(
                    title = settings.safFolderName ?: folderFallbackLabel,
                    isLoaded = safLoadedUri != null && safScanResult is SafScanResult.Success,
                    trackCount = tracks.size,
                    totalDurationMs = tracks.sumOf { it.durationMs },
                )
            }

            // Stable lambdas so TrackRow skips unnecessary recompositions
            val stableOnPlayTrack = remember {
                { queue: List<AudioTrack>, track: AudioTrack ->
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                        !askedNotificationsOnce &&
                        ContextCompat.checkSelfPermission(
                            context,
                            Manifest.permission.POST_NOTIFICATIONS,
                        ) != PackageManager.PERMISSION_GRANTED
                    ) {
                        askedNotificationsOnce = true
                        notificationPermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                    }
                    playbackController.playFromQueue(queue, track)
                }
            }
            val stableOnRemove = remember {
                { track: AudioTrack ->
                    hiddenTrackIds = hiddenTrackIds + track.id
                }
            }

            val launchSafPicker: () -> Unit = {
                try {
                    folderPickerLauncher.launch(SafStorage.initialMusicFolderHint())
                } catch (_: ActivityNotFoundException) {
                    noticeMessage = folderPickerUnavailable
                }
            }

            val launchManualAudioPicker: () -> Unit = {
                try {
                    addManualAudioLauncher.launch(arrayOf("audio/*"))
                } catch (_: ActivityNotFoundException) {
                    noticeMessage = filePickerUnavailable
                }
            }

            LocalMusicPlayerTheme(
                themeMode = settings.themeMode,
                accentColor = settings.accentColor,
            ) {
                MusicPlayerApp(
                    settings = settings.copy(librarySource = currentSource),
                    hasAudioPermission = hasAudioPermission,
                    tracks = visibleTracks,
                    deviceStats = deviceStats,
                    safStats = safStats,
                    isScanning = isScanning,
                    isImporting = isImporting,
                    safScanResult = safScanResult,
                    playback = playbackState,
                    positionMsFlow = playbackController.positionMs,
                    noticeMessage = noticeMessage,
                    searchQuery = searchQuery,
                    onSearchQueryChange = { searchQuery = it },
                    onDismissNotice = { noticeMessage = null },
                    onDismissPlaybackError = { playbackController.clearError() },
                    onSelectSource = { source ->
                        activeTab = source
                        scope.launch { preferences.setLibrarySource(source) }
                    },
                    onToggleIncludeNonMusic = { enabled ->
                        scope.launch { preferences.setIncludeNonMusicAudio(enabled) }
                    },
                    onToggleDynamicCoverAccent = { enabled ->
                        scope.launch { preferences.setDynamicCoverAccent(enabled) }
                    },
                    onSelectThemeMode = { mode ->
                        scope.launch { preferences.setThemeMode(mode) }
                    },
                    onSelectAccentColor = { color ->
                        scope.launch { preferences.setAccentColor(color) }
                    },
                    onRequestAudioPermission = { audioPermLauncher.launch(audioPermission) },
                    onPickSafFolder = launchSafPicker,
                    onAddManualAudio = launchManualAudioPicker,
                    onExportBackup = {
                        try {
                            exportBackupLauncher.launch(BackupManager.suggestedFileName())
                        } catch (_: ActivityNotFoundException) {
                            noticeMessage = filePickerUnavailable
                        }
                    },
                    onImportBackup = {
                        try {
                            importBackupLauncher.launch(arrayOf("application/zip", "*/*"))
                        } catch (_: ActivityNotFoundException) {
                            noticeMessage = filePickerUnavailable
                        }
                    },
                    onImportPlaylist = {
                        try {
                            importPlaylistLauncher.launch(arrayOf("*/*"))
                        } catch (_: ActivityNotFoundException) {
                            noticeMessage = filePickerUnavailable
                        }
                    },
                    onExportPlaylist = { playlist ->
                        pendingPlaylistExport = playlist
                        val fileName = playlist.name
                            .replace(Regex("""[\\/:*?"<>|]"""), "_")
                            .plus(".m3u8")
                        try {
                            exportPlaylistLauncher.launch(fileName)
                        } catch (_: ActivityNotFoundException) {
                            pendingPlaylistExport = null
                            noticeMessage = filePickerUnavailable
                        }
                    },
                    lyricsRefreshTrigger = lyricsRefreshTrigger,
                    trackOverrides = trackOverrides,
                    onPickTrackCover = { trackId ->
                        pendingCoverTrackId = trackId
                        try {
                            editCoverLauncher.launch(arrayOf("image/*"))
                        } catch (_: ActivityNotFoundException) {
                            pendingCoverTrackId = null
                            noticeMessage = filePickerUnavailable
                        }
                    },
                    onResetTrackCover = { trackId ->
                        scope.launch {
                            AlbumArtLoader.removeCustomCover(context, trackId)
                            val previous = trackOverrides[trackId]
                            trackOverrides = overridesRepo.save(
                                trackId = trackId,
                                title = previous?.title,
                                artist = previous?.artist,
                                hasCustomCover = false,
                                bumpCoverVersion = true,
                            )
                        }
                    },
                    onSaveTrackMetadata = { original, title, artist, lyricsText ->
                        scope.launch {
                            try {
                                LyricsLoader.saveRawForTrack(context, original.id, lyricsText)
                                trackOverrides = overridesRepo.save(
                                    trackId = original.id,
                                    title = title,
                                    artist = artist,
                                    hasCustomCover = trackOverrides[original.id]?.hasCustomCover ?: false,
                                    bumpCoverVersion = false,
                                )
                                val updated = original.copy(
                                    title = title.trim().takeIf { it.isNotEmpty() } ?: original.title,
                                    artist = artist.trim().takeIf { it.isNotEmpty() } ?: original.artist,
                                )
                                playbackController.updateActiveTrackMetadata(updated)
                                lyricsRefreshTrigger++
                            } catch (error: CancellationException) {
                                throw error
                            } catch (_: IOException) {
                                noticeMessage = resources.getString(R.string.lyrics_load_error)
                            }
                        }
                    },
                    onResetTrackOverrides = { track ->
                        scope.launch {
                            AlbumArtLoader.removeCustomCover(context, track.id)
                            trackOverrides = overridesRepo.clear(track.id)
                            val originalTrack = (
                                deviceTracks +
                                    manualTracks +
                                    (safScanResult as? SafScanResult.Success)?.tracks.orEmpty()
                                ).distinctBy { it.id }.firstOrNull { it.id == track.id }
                            if (originalTrack != null) {
                                playbackController.updateActiveTrackMetadata(originalTrack)
                            }
                        }
                    },
                    onAttachLyrics = { trackId ->
                        pendingLyricsTrackId = trackId
                        try {
                            attachLyricsLauncher.launch(arrayOf("*/*"))
                        } catch (_: ActivityNotFoundException) {
                            pendingLyricsTrackId = null
                            noticeMessage = filePickerUnavailable
                        }
                    },
                    onRemoveLyrics = { trackId ->
                        scope.launch {
                            try {
                                LyricsLoader.removeForTrack(context, trackId)
                                lyricsRefreshTrigger++
                            } catch (error: CancellationException) {
                                throw error
                            } catch (_: Exception) {
                                noticeMessage = resources.getString(R.string.lyrics_load_error)
                            }
                        }
                    },
                    onLyricsLoadError = {
                        noticeMessage = resources.getString(R.string.lyrics_load_error)
                    },
                    onRefresh = {
                        hiddenTrackIds = emptySet()
                        AlbumArtLoader.clearNegativeCache()
                        when (currentSource) {
                            LibrarySource.DEVICE -> deviceRefreshTrigger++
                            LibrarySource.SAF_FOLDER -> safRefreshTrigger++
                            LibrarySource.FAVORITES -> Unit
                        }
                    },
                    onPlayTrack = stableOnPlayTrack,
                    onRemoveFromList = stableOnRemove,
                    playlists = playlists,
                    selectedPlaylistId = selectedPlaylistId,
                    allLibraryTracks = combinedDeviceTracks,
                    onSelectPlaylist = { selectedPlaylistId = it },
                    onCreatePlaylist = { name ->
                        scope.launch { playlists = playlistRepository.create(name) }
                    },
                    onRenamePlaylist = { playlistId, name ->
                        scope.launch { playlists = playlistRepository.rename(playlistId, name) }
                    },
                    onDeletePlaylist = { playlistId ->
                        scope.launch { playlists = playlistRepository.delete(playlistId) }
                    },
                    onSavePlaylistItems = { playlistId, refs ->
                        scope.launch { playlists = playlistRepository.replaceItems(playlistId, refs) }
                    },
                    onRemoveTrackFromPlaylist = { playlistId, trackId ->
                        scope.launch { playlists = playlistRepository.removeTrack(playlistId, trackId) }
                    },
                    onPlayFromPlaylist = { queue, track ->
                        playbackController.playFromQueue(queue, track)
                    },
                    onAddTrackToPlaylist = { track, playlist ->
                        scope.launch {
                            val ref = PlaylistTrackRef(track.id, track.title, track.artist, track.durationMs)
                            val (updated, added) = playlistRepository.addTrack(playlist.id, ref)
                            playlists = updated
                            noticeMessage = resources.getString(
                                if (added) R.string.playlist_added_notice else R.string.playlist_exists_notice,
                                playlist.name,
                            )
                        }
                    },
                    onCreatePlaylistAndAddTrack = { name, track ->
                        scope.launch {
                            val updatedAfterCreate = playlistRepository.create(name)
                            playlists = updatedAfterCreate
                            val created = updatedAfterCreate.lastOrNull { it.name == name } ?: return@launch
                            val ref = PlaylistTrackRef(track.id, track.title, track.artist, track.durationMs)
                            val (updated, _) = playlistRepository.addTrack(created.id, ref)
                            playlists = updated
                            noticeMessage = resources.getString(R.string.playlist_added_notice, created.name)
                        }
                    },
                    onTogglePlayPause = { playbackController.togglePlayPause() },
                    onSkipNext = { playbackController.skipNext() },
                    onSkipPrevious = { playbackController.skipPrevious() },
                    onSeekTo = { playbackController.seekTo(it) },
                    onCyclePlaybackMode = { playbackController.cyclePlaybackMode() },
                    onCyclePlaybackSpeed = { playbackController.cyclePlaybackSpeed() },
                    onSetSleepTimer = { playbackController.setSleepTimer(it) },
                    onSetEqEnabled = { playbackController.setEqEnabled(it) },
                    onSetEqApplyToAll = { playbackController.setEqApplyToAll(it) },
                    onSetEqBandLevel = { bandIndex, levelMb ->
                        playbackController.setEqBandLevel(bandIndex, levelMb)
                    },
                    onApplyEqLevels = { playbackController.applyEqLevels(it) },
                    onResetEq = { playbackController.resetEq() },
                    onToggleFavorite = { trackId ->
                        scope.launch { preferences.toggleFavorite(trackId) }
                    },
                    onAddFavorites = { trackIds ->
                        scope.launch { preferences.addFavorites(trackIds) }
                    },
                )
            }
        }
    }
}

private fun filterAndSort(
    tracks: List<AudioTrack>,
    sortOrder: SortOrder,
    searchQuery: String,
    hiddenTrackIds: Set<String>,
): List<AudioTrack> {
    val query = searchQuery.trim().lowercase()
    val filtered = tracks.asSequence()
        .filter { it.id !in hiddenTrackIds }
        .filter { track ->
            query.isEmpty() ||
                track.title.lowercase().contains(query) ||
                track.artist.lowercase().contains(query) ||
                track.displayName.lowercase().contains(query)
        }

    return when (sortOrder) {
        SortOrder.TITLE -> filtered.sortedBy { it.title.lowercase() }
        SortOrder.ARTIST -> filtered.sortedWith(
            compareBy({ it.artist.lowercase() }, { it.title.lowercase() }),
        )
        SortOrder.DURATION -> filtered.sortedByDescending { it.durationMs }
        SortOrder.DATE_ADDED -> filtered.sortedByDescending { it.dateAddedSec }
    }.toList()
}

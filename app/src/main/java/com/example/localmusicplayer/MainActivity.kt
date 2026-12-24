package com.example.localmusicplayer

import android.Manifest
import android.content.ActivityNotFoundException
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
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
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.localmusicplayer.data.AlbumArtLoader
import com.example.localmusicplayer.data.BackupManager
import com.example.localmusicplayer.data.LyricsLoader
import com.example.localmusicplayer.data.M3u8Codec
import com.example.localmusicplayer.data.ManualTracksRepository
import com.example.localmusicplayer.data.MediaStoreAudioScanner
import com.example.localmusicplayer.data.PlayerPreferences
import com.example.localmusicplayer.data.PlaylistRepository
import com.example.localmusicplayer.data.TrackOverride
import com.example.localmusicplayer.data.TrackOverridesRepository
import com.example.localmusicplayer.data.applyOverride
import com.example.localmusicplayer.model.AppThemeMode
import com.example.localmusicplayer.model.AudioTrack
import com.example.localmusicplayer.model.LibrarySource
import com.example.localmusicplayer.model.PlayerSettings
import com.example.localmusicplayer.model.Playlist
import com.example.localmusicplayer.model.PlaylistTrackRef
import com.example.localmusicplayer.playback.PlaybackController
import com.example.localmusicplayer.ui.LibraryStatsInfo
import com.example.localmusicplayer.ui.MusicPlayerApp
import com.example.localmusicplayer.ui.theme.LocalMusicPlayerTheme
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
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

            var deviceTracks by remember { mutableStateOf<List<AudioTrack>>(emptyList()) }
            var deviceLoaded by remember { mutableStateOf(false) }
            var loadedIncludeNonMusic by remember { mutableStateOf<Boolean?>(null) }
            var deviceRefreshTrigger by remember { mutableIntStateOf(0) }
            var lastScannedDeviceTrigger by remember { mutableIntStateOf(-1) }

            var hiddenTrackIds by remember { mutableStateOf<Set<String>>(emptySet()) }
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
                val uris = deviceTracks.mapTo(HashSet(deviceTracks.size)) { it.uri.toString() }
                (deviceTracks + manualTracks.filter { it.uri.toString() !in uris })
                    .map { track -> track.applyOverride(trackOverrides[track.id]) }
            }
            val deviceLabel = stringResource(R.string.source_device_label)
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
                        libraryById = combinedDeviceTracks.associateBy { it.id },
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
                        libraryTracks = combinedDeviceTracks,
                    )
                    if (result == null) {
                        noticeMessage = resources.getString(R.string.playlist_import_err)
                        return@launch
                    }
                    playlists = playlistRepository.createWithItems(
                        name = result.playlistName,
                        items = result.matchedRefs,
                    )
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
                        withContext(Dispatchers.IO) {
                            AlbumArtLoader.clearAllCaches(context)
                        }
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

            LaunchedEffect(
                settings.isLoaded,
                settings.includeNonMusicAudio,
                hasAudioPermission,
                deviceRefreshTrigger,
            ) {
                if (!settings.isLoaded) return@LaunchedEffect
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

            val deviceVisible by produceState(
                initialValue = emptyList(),
                combinedDeviceTracks,
                searchQuery,
                hiddenTrackIds,
            ) {
                value = withContext(Dispatchers.Default) {
                    filterTracks(combinedDeviceTracks, searchQuery, hiddenTrackIds)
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
                value = withContext(Dispatchers.Default) {
                    filterTracks(favoriteTracksRaw, searchQuery, hiddenTrackIds)
                }
            }
            val visibleTracks = when (currentSource) {
                LibrarySource.DEVICE -> deviceVisible
                LibrarySource.PLAYLISTS -> emptyList()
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

            val playlistsStats = remember(playlists) {
                LibraryStatsInfo(
                    title = "Плейлисты",
                    isLoaded = true,
                    trackCount = playlists.sumOf { it.items.size },
                    totalDurationMs = playlists.sumOf { playlist ->
                        playlist.items.sumOf { it.durationMs }
                    },
                )
            }

            val stableOnPlayTrack = remember {
                { queue: List<AudioTrack>, track: AudioTrack ->
                    if (
                        Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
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
                    playlistsStats = playlistsStats,
                    isScanning = isScanning,
                    isImporting = isImporting,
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
                                val baseTrack = (deviceTracks + manualTracks)
                                    .firstOrNull { it.id == original.id }
                                    ?: original
                                val cleanTitle = title.trim()
                                val cleanArtist = artist.trim()
                                val updated = baseTrack.copy(
                                    title = cleanTitle.ifEmpty { baseTrack.title },
                                    artist = cleanArtist.ifEmpty { baseTrack.artist },
                                )
                                playbackController.updateActiveTrackMetadata(updated)
                                lyricsRefreshTrigger++
                            } catch (error: CancellationException) {
                                throw error
                            } catch (_: Exception) {
                                noticeMessage = resources.getString(R.string.lyrics_load_error)
                            }
                        }
                    },
                    onResetTrackOverrides = { track ->
                        scope.launch {
                            AlbumArtLoader.removeCustomCover(context, track.id)
                            trackOverrides = overridesRepo.clear(track.id)
                            val originalTrack = (deviceTracks + manualTracks)
                                .firstOrNull { it.id == track.id }
                            if (originalTrack != null) {
                                playbackController.updateActiveTrackMetadata(originalTrack)
                            }
                        }
                    },
                    onSaveLyricsTiming = { trackId, offsetMs, scrollMs, highlightMs ->
                        scope.launch {
                            trackOverrides = overridesRepo.saveLyricsTiming(
                                trackId = trackId,
                                offsetMs = offsetMs,
                                scrollMs = scrollMs,
                                highlightMs = highlightMs,
                            )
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
                        if (currentSource == LibrarySource.DEVICE) {
                            deviceRefreshTrigger++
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
                            val (updatedAfterCreate, created) = playlistRepository.createAndReturn(name)
                            playlists = updatedAfterCreate
                            if (created == null) return@launch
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
                    onSetHighPrecisionProgress = { playbackController.setHighPrecisionProgress(it) },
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

private fun filterTracks(
    tracks: List<AudioTrack>,
    searchQuery: String,
    hiddenTrackIds: Set<String>,
): List<AudioTrack> {
    val query = searchQuery.trim().lowercase(Locale.ROOT)
    return tracks.filter { track ->
        track.id !in hiddenTrackIds &&
            (
                query.isEmpty() ||
                    track.title.lowercase(Locale.ROOT).contains(query) ||
                    track.artist.lowercase(Locale.ROOT).contains(query) ||
                    track.displayName.lowercase(Locale.ROOT).contains(query)
                )
    }
}
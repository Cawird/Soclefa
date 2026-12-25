package com.example.localmusicplayer.ui

import android.graphics.Bitmap
import android.text.format.Formatter
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.MarqueeSpacing
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsDraggedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.GenericShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.localmusicplayer.R
import com.example.localmusicplayer.data.AlbumArtLoader
import com.example.localmusicplayer.data.LyricLine
import com.example.localmusicplayer.data.LyricsLoader
import com.example.localmusicplayer.data.TrackOverride
import com.example.localmusicplayer.model.AppAccentColor
import com.example.localmusicplayer.model.AppThemeMode
import com.example.localmusicplayer.model.AudioTrack
import com.example.localmusicplayer.model.LibrarySource
import com.example.localmusicplayer.model.PlaybackMode
import com.example.localmusicplayer.model.PlaybackUiState
import com.example.localmusicplayer.model.PlayerSettings
import com.example.localmusicplayer.model.Playlist
import com.example.localmusicplayer.model.PlaylistTrackRef
import com.example.localmusicplayer.model.SortDirection
import com.example.localmusicplayer.model.SortField
import com.example.localmusicplayer.model.SortSpec
import com.example.localmusicplayer.model.UiTabContext
import com.example.localmusicplayer.playback.PlaybackRuntime
import com.example.localmusicplayer.playback.SleepTimerPreset
import com.example.localmusicplayer.ui.icons.AppIcons
import com.example.localmusicplayer.ui.icons.DotsMenuGlyph
import com.example.localmusicplayer.ui.icons.PlusGlyph
import com.example.localmusicplayer.ui.icons.SortDirectionArrow
import com.example.localmusicplayer.ui.theme.LocalAppSurfaces
import com.example.localmusicplayer.ui.theme.LocalIsDarkTheme
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import java.io.IOException
import java.util.Locale
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.roundToInt
import kotlin.math.roundToLong

private val SearchPillShape = RoundedCornerShape(23.dp)
private val ActionButtonShape = RoundedCornerShape(12.dp)
private val MenuShape = RoundedCornerShape(14.dp)
private val CardShape = RoundedCornerShape(16.dp)
private val BannerShape = RoundedCornerShape(12.dp)

private const val DEFAULT_LYRICS_OFFSET_MS = 0
private const val DEFAULT_LYRICS_SCROLL_MS = 260
private const val DEFAULT_LYRICS_HIGHLIGHT_MS = 180

@Composable
private fun TonalActionButton(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    leadingIcon: (@Composable () -> Unit)? = null,
) {
    val surfaces = LocalAppSurfaces.current
    Row(
        modifier = modifier
            .height(44.dp)
            .clip(ActionButtonShape)
            .background(surfaces.surface1)
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 14.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (leadingIcon != null) {
            leadingIcon()
            Spacer(modifier = Modifier.width(8.dp))
        }
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = if (enabled) MaterialTheme.colorScheme.onBackground
            else surfaces.textSecondary.copy(alpha = 0.5f),
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun PlaybackModeIcon(
    mode: PlaybackMode,
    activeTint: Color,
    inactiveTint: Color,
    modifier: Modifier = Modifier,
) {
    val tint = if (mode == PlaybackMode.QUEUE_ONCE) inactiveTint else activeTint
    when (mode) {
        PlaybackMode.QUEUE_ONCE -> Icon(AppIcons.QueueOnce, contentDescription = null, tint = tint, modifier = modifier)
        PlaybackMode.REPEAT_QUEUE -> Icon(painterResource(R.drawable.ic_repeat), contentDescription = null, tint = tint, modifier = modifier)
        PlaybackMode.REPEAT_ONE -> Icon(painterResource(R.drawable.ic_repeat_one), contentDescription = null, tint = tint, modifier = modifier)
        PlaybackMode.SHUFFLE_ONCE -> Icon(painterResource(R.drawable.ic_shuffle), contentDescription = null, tint = tint, modifier = modifier)
    }
}

@Composable
private fun FadingMarqueeText(
    text: String,
    style: TextStyle,
    color: Color,
    modifier: Modifier = Modifier,
    fadeWidth: Dp = 14.dp,
    initialDelayMillis: Int = 2000,
) {
    val mergedStyle = LocalTextStyle.current.merge(style)
    val textMeasurer = rememberTextMeasurer()
    val density = LocalDensity.current
    val fadePx = with(density) { fadeWidth.toPx() }

    BoxWithConstraints(
        modifier = modifier.fillMaxWidth(),
        contentAlignment = Alignment.Center,
    ) {
        val maxWidthPx = if (constraints.hasBoundedWidth) constraints.maxWidth else Int.MAX_VALUE
        val textWidthPx = remember(text, mergedStyle, maxWidthPx) {
            textMeasurer.measure(
                text = text,
                style = mergedStyle,
                maxLines = 1,
                softWrap = false,
            ).size.width
        }
        val needsScroll = textWidthPx > maxWidthPx + 2

        if (needsScroll) {
            Text(
                text = text,
                style = mergedStyle,
                color = color,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Clip,
                textAlign = TextAlign.Start,
                modifier = Modifier
                    .fillMaxWidth()
                    .graphicsLayer(compositingStrategy = CompositingStrategy.Offscreen)
                    .drawWithContent {
                        drawContent()
                        val rightEdge = (fadePx / size.width.coerceAtLeast(1f)).coerceIn(0f, 0.22f)
                        val leftEdge = (rightEdge * 0.45f).coerceIn(0f, 0.10f)
                        drawRect(
                            brush = Brush.horizontalGradient(
                                0f to Color.Transparent,
                                leftEdge to Color.Black,
                                (1f - rightEdge) to Color.Black,
                                1f to Color.Transparent,
                            ),
                            blendMode = BlendMode.DstIn,
                        )
                    }
                    .basicMarquee(
                        iterations = Int.MAX_VALUE,
                        initialDelayMillis = initialDelayMillis,
                        repeatDelayMillis = 2000,
                        spacing = MarqueeSpacing(44.dp),
                        velocity = 30.dp,
                    ),
            )
        } else {
            Text(
                text = text,
                style = mergedStyle,
                color = color,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
            )
        }
    }
}

@Composable
private fun appSwitchColors() = SwitchDefaults.colors(
    checkedThumbColor = MaterialTheme.colorScheme.onPrimary,
    checkedTrackColor = MaterialTheme.colorScheme.primary,
    checkedBorderColor = Color.Transparent,
    uncheckedThumbColor = LocalAppSurfaces.current.textSecondary,
    uncheckedTrackColor = LocalAppSurfaces.current.surface1,
    uncheckedBorderColor = LocalAppSurfaces.current.fieldOutline,
)

@Composable
private fun appFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedBorderColor = MaterialTheme.colorScheme.primary,
    unfocusedBorderColor = LocalAppSurfaces.current.fieldOutline,
    focusedLabelColor = MaterialTheme.colorScheme.primary,
    unfocusedLabelColor = LocalAppSurfaces.current.textSecondary,
    focusedTextColor = MaterialTheme.colorScheme.onBackground,
    unfocusedTextColor = MaterialTheme.colorScheme.onBackground,
    cursorColor = MaterialTheme.colorScheme.primary,
    focusedContainerColor = Color.Transparent,
    unfocusedContainerColor = Color.Transparent,
)

data class LibraryStatsInfo(
    val title: String,
    val isLoaded: Boolean,
    val trackCount: Int,
    val totalDurationMs: Long,
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MusicPlayerApp(
    settings: PlayerSettings,
    hasAudioPermission: Boolean,
    tracks: List<AudioTrack>,
    deviceStats: LibraryStatsInfo,
    playlistsStats: LibraryStatsInfo,
    isScanning: Boolean,
    isImporting: Boolean,
    playback: PlaybackUiState,
    positionMsFlow: StateFlow<Long>,
    noticeMessage: String?,
    searchQuery: String,
    onSearchQueryChange: (String) -> Unit,
    onDismissNotice: () -> Unit,
    onDismissPlaybackError: () -> Unit,
    onSelectSource: (LibrarySource) -> Unit,
    onToggleIncludeNonMusic: (Boolean) -> Unit,
    onToggleDynamicCoverAccent: (Boolean) -> Unit,
    onSelectThemeMode: (AppThemeMode) -> Unit,
    onSelectAccentColor: (AppAccentColor) -> Unit,
    onRequestAudioPermission: () -> Unit,
    onAddManualAudio: () -> Unit,
    onImportPlaylist: () -> Unit,
    onExportPlaylist: (Playlist) -> Unit,
    lyricsRefreshTrigger: Int,
    trackOverrides: Map<String, TrackOverride>,
    onPickTrackCover: (String) -> Unit,
    onResetTrackCover: (String) -> Unit,
    onSaveTrackMetadata: (AudioTrack, String, String, String) -> Unit,
    onResetTrackOverrides: (AudioTrack) -> Unit,
    onSaveLyricsTiming: (String, Int?, Int?, Int?) -> Unit,
    onAttachLyrics: (String) -> Unit,
    onRemoveLyrics: (String) -> Unit,
    onLyricsLoadError: () -> Unit,
    onRefresh: () -> Unit,
    onPlayTrack: (List<AudioTrack>, AudioTrack) -> Unit,
    onRemoveFromList: (AudioTrack) -> Unit,
    playlists: List<Playlist>,
    selectedPlaylistId: String?,
    allLibraryTracks: List<AudioTrack>,
    onSelectPlaylist: (String?) -> Unit,
    onCreatePlaylist: (String) -> Unit,
    onRenamePlaylist: (String, String) -> Unit,
    onDeletePlaylist: (String) -> Unit,
    onSavePlaylistItems: (String, List<PlaylistTrackRef>) -> Unit,
    onRemoveTrackFromPlaylist: (String, String) -> Unit,
    onPlayFromPlaylist: (List<AudioTrack>, AudioTrack) -> Unit,
    onAddTrackToPlaylist: (AudioTrack, Playlist) -> Unit,
    onCreatePlaylistAndAddTrack: (String, AudioTrack) -> Unit,
    onTogglePlayPause: () -> Unit,
    onSkipNext: () -> Unit,
    onSkipPrevious: () -> Unit,
    onSeekTo: (Long) -> Unit,
    onSetHighPrecisionProgress: (Boolean) -> Unit,
    onCyclePlaybackMode: () -> Unit,
    onCyclePlaybackSpeed: () -> Unit,
    onSetSleepTimer: (SleepTimerPreset) -> Unit,
    onExportBackup: () -> Unit,
    onImportBackup: () -> Unit,
    onSetEqEnabled: (Boolean) -> Unit,
    onSetEqApplyToAll: (Boolean) -> Unit,
    onSetEqBandLevel: (Int, Int) -> Unit,
    onApplyEqLevels: (IntArray) -> Unit,
    onResetEq: () -> Unit,
    onToggleFavorite: (String) -> Unit,
    onAddFavorites: (List<String>) -> Unit,
) {
    var showSortMenu by remember { mutableStateOf(false) }
    var showSettingsSheet by remember { mutableStateOf(false) }
    var showPlayerSheet by remember { mutableStateOf(false) }
    var trackForDetails by remember { mutableStateOf<AudioTrack?>(null) }
    var trackForPlaylist by remember { mutableStateOf<AudioTrack?>(null) }
    var statsDialogSource by remember { mutableStateOf<LibrarySource?>(null) }
    var allMusicSort by remember { mutableStateOf(SortSpec()) }
    var playlistListSort by remember { mutableStateOf(SortSpec()) }
    var playlistDetailSort by remember { mutableStateOf(SortSpec()) }
    var favoritesSortSpec by remember { mutableStateOf(SortSpec()) }
    var showInlinePlaylistCreate by remember { mutableStateOf(false) }
    var playlistPickerRequestId by remember { mutableStateOf<String?>(null) }
    var showFavoritesPicker by remember { mutableStateOf(false) }
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val settingsSpin = remember { Animatable(0f) }
    val sortBounce = remember { Animatable(1f) }
    var cachedDeviceTracks by remember { mutableStateOf<List<AudioTrack>>(emptyList()) }
    var cachedFavoriteTracks by remember { mutableStateOf<List<AudioTrack>>(emptyList()) }
    var showModeToast by remember { mutableStateOf(false) }
    var modeToastTrigger by remember { mutableIntStateOf(0) }
    LaunchedEffect(modeToastTrigger) {
        if (modeToastTrigger == 0) return@LaunchedEffect
        showModeToast = true
        delay(1_300L)
        showModeToast = false
    }
    val cycleModeWithFeedback = {
        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        modeToastTrigger++
        onCyclePlaybackMode()
    }
    var favoritesStatsOverride by remember { mutableStateOf<LibraryStatsInfo?>(null) }
    val favoritesTitle = stringResource(R.string.favorites_title)
    val unknownArtist = stringResource(R.string.unknown_artist)

    val listState = rememberLazyListState()
    val favoriteIdsSet = remember(settings.favoriteTrackIds) { settings.favoriteTrackIds.toSet() }
    val currentTrack = remember(allLibraryTracks, playback.currentTrackId) {
        playback.currentTrackId?.let { id -> allLibraryTracks.firstOrNull { it.id == id } }
    }
    val currentIsFavorite = playback.currentTrackId != null && playback.currentTrackId in favoriteIdsSet

    val uiContext = when {
        settings.librarySource == LibrarySource.DEVICE -> UiTabContext.ALL_MUSIC
        settings.librarySource == LibrarySource.FAVORITES -> UiTabContext.FAVORITES
        selectedPlaylistId == null -> UiTabContext.PLAYLISTS_LIST
        else -> UiTabContext.PLAYLIST_DETAIL
    }
    val activeSort = when (uiContext) {
        UiTabContext.ALL_MUSIC -> allMusicSort
        UiTabContext.PLAYLISTS_LIST -> playlistListSort
        UiTabContext.PLAYLIST_DETAIL -> playlistDetailSort
        UiTabContext.FAVORITES -> favoritesSortSpec
    }
    val sortedTracks = remember(tracks, activeSort) {
        when (activeSort.field) {
            SortField.NONE -> tracks
            SortField.TITLE -> tracks.sortedBy { it.title.lowercase(Locale.ROOT) }
            SortField.ARTIST -> tracks.sortedWith(
                compareBy<AudioTrack> { it.artist.lowercase(Locale.ROOT) }
                    .thenBy { it.title.lowercase(Locale.ROOT) },
            )
            SortField.DURATION -> tracks.sortedBy { it.durationMs }
            SortField.DATE_ADDED -> tracks.sortedBy { it.dateAddedSec }
            SortField.TRACK_COUNT -> tracks
        }.let { sorted ->
            if (activeSort.direction == SortDirection.DESC && activeSort.field != SortField.NONE) {
                sorted.reversed()
            } else {
                sorted
            }
        }
    }
    SideEffect {
        when (settings.librarySource) {
            LibrarySource.DEVICE -> cachedDeviceTracks = sortedTracks
            LibrarySource.FAVORITES -> cachedFavoriteTracks = sortedTracks
            LibrarySource.PLAYLISTS -> Unit
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Scaffold(
            containerColor = MaterialTheme.colorScheme.background,
        ) { innerPadding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
            ) {
                Spacer(modifier = Modifier.height(10.dp))

                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    SearchBarPill(
                        query = searchQuery,
                        onQueryChange = onSearchQueryChange,
                        modifier = Modifier.weight(1f),
                    )
                    IconButton(
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            scope.launch {
                                settingsSpin.snapTo(0f)
                                settingsSpin.animateTo(
                                    90f,
                                    spring(dampingRatio = 0.62f, stiffness = Spring.StiffnessMediumLow),
                                )
                            }
                            showSettingsSheet = true
                        },
                        modifier = Modifier.size(46.dp),
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.ic_settings),
                            contentDescription = stringResource(R.string.cd_settings),
                            tint = MaterialTheme.colorScheme.onBackground,
                            modifier = Modifier
                                .size(24.dp)
                                .graphicsLayer { rotationZ = settingsSpin.value },
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp).graphicsLayer(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    AnimatedLibraryTabBar(
                        selectedSource = settings.librarySource,
                        deviceDescription = stringResource(R.string.cd_source_device),
                        playlistsDescription = stringResource(R.string.cd_source_folder),
                        favoritesDescription = stringResource(R.string.cd_source_favorites),
                        longPressLabel = stringResource(R.string.cd_source_hint_stats),
                        onSelect = onSelectSource,
                        onLongClick = { source ->
                            if (source == LibrarySource.FAVORITES) {
                                val favoriteTracks = allLibraryTracks.filter { it.id in favoriteIdsSet }
                                favoritesStatsOverride = LibraryStatsInfo(
                                    title = favoritesTitle,
                                    isLoaded = true,
                                    trackCount = favoriteTracks.size,
                                    totalDurationMs = favoriteTracks.sumOf { it.durationMs },
                                )
                            }
                            statsDialogSource = source
                        },
                        modifier = Modifier.weight(1f),
                    )

                    Box(
                        modifier = Modifier
                            .padding(horizontal = 2.dp)
                            .width(1.dp)
                            .height(22.dp)
                            .background(LocalAppSurfaces.current.hairline),
                    )

                    Box {
                        ActionSquareButton(
                            icon = R.drawable.ic_sort,
                            contentDescription = stringResource(R.string.cd_sort),
                            modifier = Modifier.size(44.dp).graphicsLayer {
                                scaleX = sortBounce.value
                                scaleY = sortBounce.value
                            },
                            onClick = {
                                showSortMenu = !showSortMenu
                                scope.launch {
                                    sortBounce.snapTo(0.88f)
                                    sortBounce.animateTo(
                                        1f,
                                        spring(dampingRatio = 0.62f, stiffness = Spring.StiffnessMediumLow),
                                    )
                                }
                            },
                            highlighted = activeSort.field != SortField.NONE,
                        )
                        if (showSortMenu) {
                            val density = LocalDensity.current
                            val sortGapPx = with(density) { 52.dp.roundToPx() }
                            val sortShiftXPx = with(density) { 52.dp.roundToPx() }
                            Popup(
                                alignment = Alignment.TopEnd,
                                offset = IntOffset(sortShiftXPx, sortGapPx),
                                onDismissRequest = { showSortMenu = false },
                                properties = PopupProperties(
                                    focusable = true,
                                    dismissOnClickOutside = true,
                                    dismissOnBackPress = true,
                                ),
                            ) {
                                Surface(
                                    shape = MenuShape,
                                    color = LocalAppSurfaces.current.surface2,
                                    border = BorderStroke(1.dp, LocalAppSurfaces.current.hairline),
                                    shadowElevation = if (LocalIsDarkTheme.current) 0.dp else 8.dp,
                                    modifier = Modifier.width(248.dp),
                                ) {
                                    Column(modifier = Modifier.padding(vertical = 6.dp)) {
                                        if (activeSort.field != SortField.NONE) {
                                            DropdownMenuItem(
                                                modifier = Modifier.clip(RoundedCornerShape(10.dp))
                                                    .background(
                                                        if (LocalIsDarkTheme.current) {
                                                            Color.White.copy(alpha = 0.08f)
                                                        } else {
                                                            Color.Black.copy(alpha = 0.06f)
                                                        },
                                                    ),
                                                text = { Text(stringResource(R.string.sort_reset)) },
                                                onClick = {
                                                    when (uiContext) {
                                                        UiTabContext.ALL_MUSIC -> allMusicSort = SortSpec()
                                                        UiTabContext.PLAYLISTS_LIST -> playlistListSort = SortSpec()
                                                        UiTabContext.PLAYLIST_DETAIL -> playlistDetailSort = SortSpec()
                                                        UiTabContext.FAVORITES -> favoritesSortSpec = SortSpec()
                                                    }
                                                },
                                            )
                                        }
                                        val fields = if (uiContext == UiTabContext.PLAYLISTS_LIST) {
                                            listOf(
                                                SortField.TITLE,
                                                SortField.TRACK_COUNT,
                                                SortField.DURATION,
                                                SortField.DATE_ADDED,
                                            )
                                        } else {
                                            listOf(
                                                SortField.TITLE,
                                                SortField.ARTIST,
                                                SortField.DURATION,
                                                SortField.DATE_ADDED,
                                            )
                                        }
                                        fields.forEach { field ->
                                            val isSelected = field == activeSort.field
                                            val activeRowBg = if (isSelected) {
                                                if (LocalIsDarkTheme.current) {
                                                    Color.White.copy(alpha = 0.08f)
                                                } else {
                                                    Color.Black.copy(alpha = 0.06f)
                                                }
                                            } else {
                                                Color.Transparent
                                            }
                                            DropdownMenuItem(
                                                modifier = Modifier.clip(RoundedCornerShape(10.dp))
                                                    .background(activeRowBg),
                                                text = { Text(sortFieldLabel(field)) },
                                                trailingIcon = if (isSelected) {
                                                    {
                                                        SortDirectionArrow(
                                                            ascending = activeSort.direction == SortDirection.ASC,
                                                            color = MaterialTheme.colorScheme.primary,
                                                            modifier = Modifier.size(18.dp),
                                                        )
                                                    }
                                                } else {
                                                    null
                                                },
                                                onClick = {
                                                    val next = activeSort.toggleOrSelect(field)
                                                    when (uiContext) {
                                                        UiTabContext.ALL_MUSIC -> allMusicSort = next
                                                        UiTabContext.PLAYLISTS_LIST -> playlistListSort = next
                                                        UiTabContext.PLAYLIST_DETAIL -> playlistDetailSort = next
                                                        UiTabContext.FAVORITES -> favoritesSortSpec = next
                                                    }
                                                },
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    ContextActionSquareButton(
                        uiContext = uiContext,
                        contentDescription = when (uiContext) {
                            UiTabContext.ALL_MUSIC -> stringResource(R.string.cd_add_audio_file)
                            UiTabContext.PLAYLISTS_LIST -> stringResource(R.string.cd_add_playlist)
                            UiTabContext.PLAYLIST_DETAIL -> stringResource(R.string.cd_add_track_to_playlist)
                            UiTabContext.FAVORITES -> stringResource(R.string.cd_add_favorite_tracks)
                        },
                        enabled = !isScanning && !isImporting,
                        onClick = {
                            when (uiContext) {
                                UiTabContext.ALL_MUSIC -> onAddManualAudio()
                                UiTabContext.PLAYLISTS_LIST -> showInlinePlaylistCreate = true
                                UiTabContext.PLAYLIST_DETAIL -> playlistPickerRequestId = selectedPlaylistId
                                UiTabContext.FAVORITES -> showFavoritesPicker = true
                            }
                        },
                    )
                }

                AnimatedVisibility(
                    visible = isScanning || isImporting,
                    enter = expandVertically(tween(200)) + fadeIn(tween(180)),
                    exit = shrinkVertically(tween(180)) + fadeOut(tween(140)),
                ) {
                    Column {
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(
                            modifier = Modifier.padding(horizontal = 16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(14.dp),
                                strokeWidth = 1.6.dp,
                                color = MaterialTheme.colorScheme.primary,
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = stringResource(
                                    if (isImporting) R.string.importing else R.string.scanning,
                                ),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
                AnimatedVisibility(
                    visible = noticeMessage != null,
                    enter = expandVertically(tween(220)) + fadeIn(tween(180)),
                    exit = shrinkVertically(tween(180)) + fadeOut(tween(140)),
                ) {
                    noticeMessage?.let { msg ->
                        Column {
                            Spacer(modifier = Modifier.height(8.dp))
                            CompactBanner(text = msg, isError = false, onDismiss = onDismissNotice)
                        }
                    }
                }
                AnimatedVisibility(
                    visible = playback.errorMessage != null,
                    enter = expandVertically(tween(220)) + fadeIn(tween(180)),
                    exit = shrinkVertically(tween(180)) + fadeOut(tween(140)),
                ) {
                    playback.errorMessage?.let { err ->
                        Column {
                            Spacer(modifier = Modifier.height(8.dp))
                            CompactBanner(text = err, isError = true, onDismiss = onDismissPlaybackError)
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                val hasMiniPlayer = playback.currentTrackId != null
                val listBottomPadding = if (hasMiniPlayer) 176.dp else 14.dp
                Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                    if (!settings.isLoaded) {
                        CenterLoading()
                    } else {
                        AnimatedContent(
                            targetState = settings.librarySource,
                            transitionSpec = {
                                val forward = targetState.ordinal >= initialState.ordinal
                                (fadeIn(tween(210, easing = FastOutSlowInEasing)) +
                                    slideInHorizontally(
                                        animationSpec = tween(240, easing = FastOutSlowInEasing),
                                        initialOffsetX = { w -> if (forward) w / 12 else -w / 12 },
                                    )) togetherWith
                                    (fadeOut(tween(140, easing = FastOutSlowInEasing)) +
                                        slideOutHorizontally(
                                            animationSpec = tween(200, easing = FastOutSlowInEasing),
                                            targetOffsetX = { w -> if (forward) -w / 14 else w / 14 },
                                        ))
                            },
                            modifier = Modifier.fillMaxSize(),
                            label = "libraryTabSwitch",
                        ) { targetSource ->
                            val tabTracks = when (targetSource) {
                                settings.librarySource -> sortedTracks
                                LibrarySource.DEVICE -> cachedDeviceTracks
                                LibrarySource.FAVORITES -> cachedFavoriteTracks
                                LibrarySource.PLAYLISTS -> emptyList()
                            }
                            when {
                                targetSource == LibrarySource.DEVICE && !hasAudioPermission -> {
                                    EmptyActionCard(
                                        title = stringResource(R.string.grant_audio_title),
                                        body = stringResource(R.string.grant_audio_body),
                                        primaryLabel = stringResource(R.string.grant_audio_button),
                                        onPrimaryClick = onRequestAudioPermission,
                                    )
                                }

                                targetSource == LibrarySource.PLAYLISTS -> {
                                    PlaylistsTabContent(
                                        playlists = playlists,
                                        selectedPlaylistId = selectedPlaylistId,
                                        allLibraryTracks = allLibraryTracks,
                                        trackOverrides = trackOverrides,
                                        activeTrackId = playback.currentTrackId,
                                        isPlaying = playback.isPlaying,
                                        hasMiniPlayer = hasMiniPlayer,
                                        bottomContentPadding = PaddingValues(top = 6.dp, bottom = listBottomPadding),
                                        searchQuery = searchQuery,
                                        showCreateRequest = showInlinePlaylistCreate,
                                        pickerRequestId = playlistPickerRequestId,
                                        listSort = playlistListSort,
                                        detailSort = playlistDetailSort,
                                        favoriteTrackIds = favoriteIdsSet,
                                        onCreateRequestHandled = { showInlinePlaylistCreate = false },
                                        onPickerRequestHandled = { playlistPickerRequestId = null },
                                        onSelectPlaylist = onSelectPlaylist,
                                        onCreatePlaylist = onCreatePlaylist,
                                        onRenamePlaylist = onRenamePlaylist,
                                        onDeletePlaylist = onDeletePlaylist,
                                        onSavePlaylistItems = onSavePlaylistItems,
                                        onRemoveTrackFromPlaylist = onRemoveTrackFromPlaylist,
                                        onPlayFromPlaylist = onPlayFromPlaylist,
                                        onToggleFavorite = onToggleFavorite,
                                        onExportPlaylist = onExportPlaylist,
                                    )
                                }

                                targetSource == LibrarySource.FAVORITES && tabTracks.isEmpty() -> {
                                    EmptyStateCard(
                                        title = stringResource(R.string.favorites_empty_title),
                                        body = stringResource(R.string.favorites_empty_hint),
                                        iconRes = R.drawable.ic_heart,
                                    )
                                }

                                tabTracks.isEmpty() && isScanning -> CenterLoading()

                                tabTracks.isEmpty() -> {
                                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                        Text(
                                            text = stringResource(
                                                if (searchQuery.isNotBlank()) R.string.empty_search else R.string.empty_tracks,
                                            ),
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                }

                                else -> {
                                    val onDetailsCallback = remember { { t: AudioTrack -> trackForDetails = t } }
                                    val onAddToPlaylistCallback = remember { { t: AudioTrack -> trackForPlaylist = t } }
                                    val onPlayCallback = remember(tabTracks, onPlayTrack) {
                                        { t: AudioTrack -> onPlayTrack(tabTracks, t) }
                                    }
                                    val trackNotePainter = painterResource(R.drawable.ic_tracks)
                                    Box(modifier = Modifier.fillMaxSize()) {
                                        LazyColumn(
                                            state = listState,
                                            modifier = Modifier.fillMaxSize().padding(horizontal = 8.dp),
                                            contentPadding = PaddingValues(top = 6.dp, bottom = listBottomPadding),
                                        ) {
                                            items(
                                                items = tabTracks,
                                                key = { it.id },
                                                contentType = { "track" },
                                            ) { track ->
                                                Box(
                                                    modifier = Modifier.animateItem(
                                                        fadeInSpec = tween(180),
                                                        placementSpec = spring(stiffness = Spring.StiffnessMediumLow),
                                                        fadeOutSpec = tween(140),
                                                    ),
                                                ) {
                                                    TrackRow(
                                                        track = track,
                                                        unknownArtist = unknownArtist,
                                                        isActive = track.id == playback.currentTrackId,
                                                        isPlaying = playback.isPlaying,
                                                        isUnavailable = track.id in playback.unavailableTrackIds,
                                                        mutedColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                                        coverVersion = trackOverrides[track.id]?.coverVersion ?: 0L,
                                                        trackNotePainter = trackNotePainter,
                                                        onPlay = onPlayCallback,
                                                        onShowDetails = onDetailsCallback,
                                                        onRemove = onRemoveFromList,
                                                        onAddToPlaylist = onAddToPlaylistCallback,
                                                        isFavorite = track.id in favoriteIdsSet,
                                                        onToggleFavorite = onToggleFavorite,
                                                    )
                                                }
                                            }
                                        }
                                        TopScrollFade(
                                            listState = listState,
                                            modifier = Modifier.align(Alignment.TopCenter),
                                        )
                                    }
                                }
                            }
                        }
                    }

                    this@Column.AnimatedVisibility(
                        visible = hasMiniPlayer,
                        modifier = Modifier.align(Alignment.BottomCenter),
                        enter = fadeIn(tween(220)) + slideInVertically(initialOffsetY = { it / 5 }),
                        exit = fadeOut(tween(160)) + slideOutVertically(targetOffsetY = { it / 5 }),
                    ) {
                        val bg = MaterialTheme.colorScheme.background
                        val fadeBrush = remember(bg) {
                            Brush.verticalGradient(
                                colorStops = arrayOf(
                                    0.00f to Color.Transparent,
                                    0.28f to bg.copy(alpha = 0.55f),
                                    0.46f to bg.copy(alpha = 0.94f),
                                    0.56f to bg,
                                    1.0f to bg,
                                ),
                            )
                        }
                        Box(
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .fillMaxWidth()
                                .height(176.dp)
                                .background(fadeBrush),
                        )
                        Box(
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .padding(horizontal = 16.dp)
                                .padding(bottom = 2.dp),
                        ) {
                            MiniPlayerBar(
                                playback = playback,
                                currentTrack = currentTrack,
                                coverVersion = playback.currentTrackId
                                    ?.let { trackOverrides[it]?.coverVersion }
                                    ?: 0L,
                                positionMsFlow = positionMsFlow,
                                onOpenPlayer = { showPlayerSheet = true },
                                onTogglePlayPause = onTogglePlayPause,
                                onSkipNext = onSkipNext,
                                onSkipPrevious = onSkipPrevious,
                                onCycleMode = cycleModeWithFeedback,
                                onSeekTo = onSeekTo,
                                isFavorite = currentIsFavorite,
                                onToggleFavorite = onToggleFavorite,
                            )
                        }
                    }
                    this@Column.AnimatedVisibility(
                        visible = showModeToast && hasMiniPlayer,
                        modifier = Modifier.align(Alignment.BottomCenter)
                            .padding(bottom = if (hasMiniPlayer) 168.dp else 18.dp),
                        enter = fadeIn(tween(160)) + scaleIn(initialScale = 0.92f, animationSpec = tween(160)),
                        exit = fadeOut(tween(180)),
                    ) {
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = LocalAppSurfaces.current.surface2,
                            border = BorderStroke(1.dp, LocalAppSurfaces.current.hairline),
                        ) {
                            Text(
                                text = playbackModeLabel(playback.playbackMode),
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onBackground,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                            )
                        }
                    }
                }
            }

            FullScreenPlayerOverlay(
                visible = showPlayerSheet,
                showModeToast = showModeToast,
                playback = playback,
                currentTrack = currentTrack,
                trackOverrides = trackOverrides,
                positionMsFlow = positionMsFlow,
                lyricsRefreshTrigger = lyricsRefreshTrigger,
                dynamicCoverAccent = settings.dynamicCoverAccent,
                onClose = { showPlayerSheet = false },
                onTogglePlayPause = onTogglePlayPause,
                onSkipNext = onSkipNext,
                onSkipPrevious = onSkipPrevious,
                onSeekTo = onSeekTo,
                onSetHighPrecisionProgress = onSetHighPrecisionProgress,
                onCycleMode = cycleModeWithFeedback,
                onCyclePlaybackSpeed = onCyclePlaybackSpeed,
                onSetSleepTimer = onSetSleepTimer,
                onSetEqEnabled = onSetEqEnabled,
                onSetEqApplyToAll = onSetEqApplyToAll,
                onSetEqBandLevel = onSetEqBandLevel,
                onApplyEqLevels = onApplyEqLevels,
                onResetEq = onResetEq,
                onToggleFavorite = onToggleFavorite,
                isFavorite = currentIsFavorite,
                onPickTrackCover = onPickTrackCover,
                onResetTrackCover = onResetTrackCover,
                onSaveTrackMetadata = onSaveTrackMetadata,
                onResetTrackOverrides = onResetTrackOverrides,
                onSaveLyricsTiming = onSaveLyricsTiming,
                onAttachLyrics = onAttachLyrics,
                onRemoveLyrics = onRemoveLyrics,
                onLyricsLoadError = onLyricsLoadError,
            )
        }

        statsDialogSource?.let { source ->
            val stats = when (source) {
                LibrarySource.DEVICE -> deviceStats
                LibrarySource.PLAYLISTS -> playlistsStats
                LibrarySource.FAVORITES -> favoritesStatsOverride ?: LibraryStatsInfo(
                    favoritesTitle,
                    true,
                    favoriteIdsSet.size,
                    allLibraryTracks.filter { it.id in favoriteIdsSet }.sumOf { it.durationMs },
                )
            }
            AlertDialog(
                onDismissRequest = { statsDialogSource = null },
                containerColor = MaterialTheme.colorScheme.surfaceVariant,
                title = { Text(text = stats.title) },
                text = {
                    if (!stats.isLoaded) {
                        Text(
                            text = stringResource(R.string.stats_not_loaded),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = "${stringResource(R.string.stats_tracks_label)}: ${stats.trackCount}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Text(
                                text = "${stringResource(R.string.stats_duration_label)}: ${formatTotalDuration(stats.totalDurationMs)}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                        }
                    }
                },
                confirmButton = {
                    TextButton(onClick = { statsDialogSource = null }) {
                        Text(text = stringResource(R.string.dialog_close))
                    }
                },
            )
        }

        if (showSettingsSheet) {
            val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
            ModalBottomSheet(
                onDismissRequest = { showSettingsSheet = false },
                sheetState = sheetState,
                dragHandle = { MinimalSheetHandle() },
                containerColor = LocalAppSurfaces.current.surface2,
                contentColor = MaterialTheme.colorScheme.onBackground,
            ) {
                SettingsSheetContent(
                    settings = settings,
                    hasActiveTrack = playback.currentTrackId != null,
                    onSetSleepTimer = onSetSleepTimer,
                    onExportBackup = onExportBackup,
                    onImportBackup = onImportBackup,
                    onRefresh = {
                        showSettingsSheet = false
                        onRefresh()
                    },
                    onToggleIncludeNonMusic = onToggleIncludeNonMusic,
                    onToggleDynamicCoverAccent = onToggleDynamicCoverAccent,
                    onSelectThemeMode = onSelectThemeMode,
                    onSelectAccentColor = onSelectAccentColor,
                    onImportPlaylist = onImportPlaylist,
                )
            }
        }

        if (showFavoritesPicker) {
            val availableForFavorites = remember(allLibraryTracks, favoriteIdsSet) {
                allLibraryTracks.filter { it.id !in favoriteIdsSet }
            }
            FavoritesPickerSheet(
                availableTracks = availableForFavorites,
                trackOverrides = trackOverrides,
                onDismiss = { showFavoritesPicker = false },
                onAdd = { selectedIds ->
                    onAddFavorites(selectedIds)
                    showFavoritesPicker = false
                },
            )
        }

        trackForDetails?.let { track ->
            val context = LocalContext.current
            val sizeText = track.sizeBytes?.let { Formatter.formatShortFileSize(context, it) } ?: "—"
            AlertDialog(
                onDismissRequest = { trackForDetails = null },
                containerColor = MaterialTheme.colorScheme.surfaceVariant,
                title = { Text(text = stringResource(R.string.details_title)) },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(text = track.title, style = MaterialTheme.typography.titleMedium)
                        Text(
                            text = "${track.artist}${if (track.album.isNotBlank()) " • ${track.album}" else ""}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Text(
                            text = "Файл: ${track.displayName}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        if (track.relativeFolder.isNotBlank()) {
                            Text(
                                text = "Папка: ${track.relativeFolder}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Text(
                            text = "Размер: $sizeText • ${formatDuration(track.durationMs)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        if (!track.mimeType.isNullOrBlank()) {
                            Text(
                                text = "Тип: ${track.mimeType}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                },
                confirmButton = {
                    TextButton(onClick = { trackForDetails = null }) {
                        Text(text = stringResource(R.string.dialog_close))
                    }
                },
            )
        }

        trackForPlaylist?.let { track ->
            AddTrackToPlaylistDialog(
                track = track,
                playlists = playlists,
                onDismiss = { trackForPlaylist = null },
                onSelectPlaylist = { playlist ->
                    trackForPlaylist = null
                    onAddTrackToPlaylist(track, playlist)
                },
                onCreateAndAdd = { name ->
                    trackForPlaylist = null
                    onCreatePlaylistAndAddTrack(name, track)
                },
            )
        }
    }
}

@Composable
internal fun MinimalSheetHandle() {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 12.dp, bottom = 10.dp),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .size(width = 36.dp, height = 4.dp)
                .background(MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(2.dp)),
        )
    }
}

@Composable
internal fun TopScrollFade(
    listState: LazyListState,
    modifier: Modifier = Modifier,
) {
    val bg = MaterialTheme.colorScheme.background
    val fadeBrush = remember(bg) {
        Brush.verticalGradient(
            colorStops = arrayOf(
                0.00f to bg,
                0.35f to bg.copy(alpha = 0.85f),
                0.70f to bg.copy(alpha = 0.35f),
                1.00f to Color.Transparent,
            ),
        )
    }
    val showFade by remember(listState) {
        derivedStateOf {
            listState.firstVisibleItemIndex > 0 || listState.firstVisibleItemScrollOffset > 4
        }
    }
    val alpha by animateFloatAsState(
        targetValue = if (showFade) 1f else 0f,
        animationSpec = tween(durationMillis = 150),
        label = "topScrollFade",
    )
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(28.dp)
            .graphicsLayer { this.alpha = alpha }
            .background(fadeBrush),
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun FavoritesPickerSheet(
    availableTracks: List<AudioTrack>,
    trackOverrides: Map<String, TrackOverride>,
    onDismiss: () -> Unit,
    onAdd: (List<String>) -> Unit,
) {
    var filter by remember { mutableStateOf("") }
    var selectedIds by remember { mutableStateOf(emptySet<String>()) }
    val filteredTracks = remember(availableTracks, filter) {
        val query = filter.trim().lowercase(Locale.ROOT)
        if (query.isEmpty()) {
            availableTracks
        } else {
            availableTracks.filter {
                it.title.lowercase(Locale.ROOT).contains(query) ||
                    it.artist.lowercase(Locale.ROOT).contains(query) ||
                    it.displayName.lowercase(Locale.ROOT).contains(query)
            }
        }
    }
    val availableIds = remember(availableTracks) { availableTracks.map { it.id }.toSet() }
    val selectedCount = selectedIds.count { it in availableIds }
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val searchShape = RoundedCornerShape(10.dp)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        dragHandle = { MinimalSheetHandle() },
        containerColor = LocalAppSurfaces.current.surface2,
        contentColor = MaterialTheme.colorScheme.onBackground,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .padding(bottom = 24.dp),
        ) {
            Text(
                text = stringResource(R.string.favorites_add_title),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onBackground,
            )
            Spacer(Modifier.height(12.dp))
            BasicTextField(
                value = filter,
                onValueChange = { filter = it },
                singleLine = true,
                textStyle = MaterialTheme.typography.bodyMedium.copy(
                    color = MaterialTheme.colorScheme.onBackground,
                ),
                cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                modifier = Modifier.fillMaxWidth().height(48.dp),
                decorationBox = { innerTextField ->
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, searchShape)
                            .clip(searchShape)
                            .padding(horizontal = 12.dp),
                        contentAlignment = Alignment.CenterStart,
                    ) {
                        if (filter.isEmpty()) {
                            Text(
                                stringResource(R.string.search_placeholder),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        innerTextField()
                    }
                },
            )
            Spacer(Modifier.height(8.dp))
            if (availableTracks.isEmpty()) {
                Text(
                    stringResource(R.string.favorites_all_added),
                    modifier = Modifier.fillMaxWidth().padding(vertical = 20.dp),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            } else if (filteredTracks.isEmpty()) {
                Text(
                    stringResource(R.string.empty_search),
                    modifier = Modifier.fillMaxWidth().padding(vertical = 20.dp),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            } else {
                LazyColumn(Modifier.heightIn(max = 360.dp)) {
                    items(filteredTracks, key = { it.id }) { track ->
                        val selected = track.id in selectedIds
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .height(56.dp)
                                .clip(CardShape)
                                .clickable {
                                    selectedIds = if (selected) {
                                        selectedIds - track.id
                                    } else {
                                        selectedIds + track.id
                                    }
                                },
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Checkbox(
                                checked = selected,
                                onCheckedChange = {
                                    selectedIds = if (selected) {
                                        selectedIds - track.id
                                    } else {
                                        selectedIds + track.id
                                    }
                                },
                                colors = CheckboxDefaults.colors(
                                    checkedColor = MaterialTheme.colorScheme.primary,
                                    checkmarkColor = MaterialTheme.colorScheme.onPrimary,
                                    uncheckedColor = MaterialTheme.colorScheme.outlineVariant,
                                ),
                            )
                            Spacer(Modifier.width(8.dp))
                            TrackArtworkBox(
                                trackId = track.id,
                                uri = track.uri,
                                isFromSaf = track.isFromSaf,
                                isActive = false,
                                coverVersion = trackOverrides[track.id]?.coverVersion ?: 0L,
                                size = 40.dp,
                            )
                            Spacer(Modifier.width(10.dp))
                            Column(Modifier.weight(1f)) {
                                Text(
                                    track.title,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    color = MaterialTheme.colorScheme.onBackground,
                                )
                                Text(
                                    track.artist,
                                    style = MaterialTheme.typography.bodySmall,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.height(12.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                TextButton(
                    onClick = onDismiss,
                    colors = ButtonDefaults.textButtonColors(
                        contentColor = MaterialTheme.colorScheme.onBackground,
                    ),
                ) {
                    Text(stringResource(R.string.playlist_cancel))
                }
                Spacer(Modifier.width(8.dp))
                TextButton(
                    enabled = selectedCount > 0,
                    colors = ButtonDefaults.textButtonColors(
                        contentColor = MaterialTheme.colorScheme.primary,
                        disabledContentColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                    ),
                    onClick = {
                        onAdd(availableTracks.filter { it.id in selectedIds }.map { it.id })
                    },
                ) {
                    Text(stringResource(R.string.playlist_add_selected, selectedCount))
                }
            }
        }
    }
}

@Composable
private fun SearchBarPill(
    query: String,
    onQueryChange: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .height(46.dp)
            .background(LocalAppSurfaces.current.surface1, SearchPillShape)
            .padding(horizontal = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = AppIcons.Search,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(20.dp),
        )
        Spacer(modifier = Modifier.width(10.dp))
        Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
            if (query.isEmpty()) {
                Text(
                    text = stringResource(R.string.search_placeholder),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            BasicTextField(
                value = query,
                onValueChange = onQueryChange,
                singleLine = true,
                textStyle = MaterialTheme.typography.bodyMedium.copy(
                    color = MaterialTheme.colorScheme.onBackground,
                ),
                cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                modifier = Modifier.fillMaxWidth(),
            )
        }
        AnimatedVisibility(
            visible = query.isNotEmpty(),
            enter = fadeIn(tween(150)) + scaleIn(initialScale = 0.6f),
            exit = fadeOut(tween(120)) + scaleOut(targetScale = 0.6f),
        ) {
            IconButton(
                onClick = { onQueryChange("") },
                modifier = Modifier.size(28.dp),
            ) {
                Icon(
                    imageVector = AppIcons.Close,
                    contentDescription = stringResource(R.string.cd_clear_search),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(16.dp),
                )
            }
        }
    }
}

@Composable
private fun ActionToggleButton(
    icon: Int,
    contentDescription: String,
    selected: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val surfaces = LocalAppSurfaces.current
    val haptic = LocalHapticFeedback.current
    val longPressLabel = stringResource(R.string.cd_source_hint_stats)
    val bgColor = if (selected) MaterialTheme.colorScheme.primary else surfaces.surface1

    Box(
        modifier = modifier
            .height(44.dp)
            .background(bgColor, ActionButtonShape)
            .clip(ActionButtonShape)
            .combinedClickable(
                onClick = onClick,
                onLongClickLabel = longPressLabel,
                onLongClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    onLongClick()
                },
            ),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            painter = painterResource(icon),
            contentDescription = contentDescription,
            tint = if (selected) {
                MaterialTheme.colorScheme.onPrimary
            } else {
                MaterialTheme.colorScheme.onSurfaceVariant
            },
            modifier = Modifier.size(22.dp),
        )
    }
}

@Composable
private fun ActionSquareButton(
    icon: Int,
    contentDescription: String,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    highlighted: Boolean = false,
    customIcon: (@Composable () -> Unit)? = null,
    onLongClick: (() -> Unit)? = null,
    showDot: Boolean = true,
    onClick: () -> Unit,
) {
    val interaction = remember { MutableInteractionSource() }
    val scale = rememberPressScale(interaction, pressedScale = 0.88f)
    Box(
        modifier = modifier
            .graphicsLayer { scaleX = scale; scaleY = scale }
            .background(
                if (highlighted) MaterialTheme.colorScheme.primary
                else LocalAppSurfaces.current.surface1,
                ActionButtonShape,
            )
            .then(
                if (highlighted) Modifier else Modifier.border(1.dp, LocalAppSurfaces.current.hairline, ActionButtonShape),
            )
            .clip(ActionButtonShape)
            .combinedClickable(
                enabled = enabled,
                interactionSource = interaction,
                indication = LocalIndication.current,
                onClick = onClick,
                onLongClick = onLongClick,
            ),
        contentAlignment = Alignment.Center,
    ) {
        if (customIcon != null) {
            customIcon()
        } else {
            Icon(
                painter = painterResource(icon),
                contentDescription = contentDescription,
                tint = when {
                    highlighted -> MaterialTheme.colorScheme.onPrimary
                    enabled -> MaterialTheme.colorScheme.onBackground
                    else -> MaterialTheme.colorScheme.onSurfaceVariant
                },
                modifier = Modifier.size(21.dp),
            )
        }
        if (highlighted && showDot) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = 7.dp, end = 7.dp)
                    .size(4.5.dp)
                    .background(MaterialTheme.colorScheme.primary, CircleShape),
            )
        }
    }
}

@Composable
private fun ContextActionSquareButton(
    uiContext: UiTabContext,
    contentDescription: String,
    enabled: Boolean = true,
    onClick: () -> Unit,
) {
    val bg = LocalAppSurfaces.current.surface1
    val interaction = remember { MutableInteractionSource() }
    val scale = rememberPressScale(interaction, pressedScale = 0.88f)
    Box(
        modifier = Modifier
            .size(44.dp)
            .graphicsLayer { scaleX = scale; scaleY = scale }
            .background(bg, ActionButtonShape)
            .border(1.dp, LocalAppSurfaces.current.hairline, ActionButtonShape)
            .clip(ActionButtonShape)
            .clickable(
                enabled = enabled,
                role = Role.Button,
                interactionSource = interaction,
                indication = LocalIndication.current,
                onClick = onClick,
            )
            .semantics { this.contentDescription = contentDescription },
        contentAlignment = Alignment.Center,
    ) {
        val color = if (enabled) MaterialTheme.colorScheme.onBackground else MaterialTheme.colorScheme.onSurfaceVariant
        when (uiContext) {
            UiTabContext.ALL_MUSIC -> Icon(painterResource(R.drawable.ic_add_track), null, tint = color, modifier = Modifier.size(24.dp))
            UiTabContext.PLAYLISTS_LIST -> Icon(painterResource(R.drawable.ic_playlist_add), null, tint = color, modifier = Modifier.size(24.dp))
            UiTabContext.PLAYLIST_DETAIL -> Icon(painterResource(R.drawable.ic_add_track), null, tint = color, modifier = Modifier.size(24.dp))
            UiTabContext.FAVORITES -> PlusGlyph(color, Modifier.size(24.dp))
        }
    }
}

@Composable
private fun TrackRow(
    track: AudioTrack,
    unknownArtist: String,
    isActive: Boolean,
    isPlaying: Boolean,
    isUnavailable: Boolean,
    mutedColor: Color,
    coverVersion: Long,
    trackNotePainter: Painter,
    onPlay: (AudioTrack) -> Unit,
    onShowDetails: (AudioTrack) -> Unit,
    onRemove: (AudioTrack) -> Unit,
    onAddToPlaylist: (AudioTrack) -> Unit,
    isFavorite: Boolean,
    onToggleFavorite: (String) -> Unit,
) {
    var menuExpanded by remember { mutableStateOf(false) }
    val rowInteraction = remember { MutableInteractionSource() }
    val rowScale = rememberPressScale(rowInteraction, pressedScale = 0.98f)
    val rowBg by animateColorAsState(
        targetValue = if (isActive && !isUnavailable) {
            MaterialTheme.colorScheme.primary.copy(alpha = 0.08f)
        } else {
            Color.Transparent
        },
        animationSpec = tween(220),
        label = "trackRowBg",
    )

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(66.dp)
            .graphicsLayer { scaleX = rowScale; scaleY = rowScale }
            .clip(RoundedCornerShape(18.dp))
            .background(rowBg)
            .combinedClickable(
                interactionSource = rowInteraction,
                indication = LocalIndication.current,
                onClick = { onPlay(track) },
                onLongClick = { menuExpanded = true },
            )
            .padding(horizontal = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        TrackArtworkBox(
            trackId = track.id,
            uri = track.uri,
            isFromSaf = track.isFromSaf,
            isActive = isActive,
            isPlaying = isPlaying,
            isUnavailable = isUnavailable,
            coverVersion = coverVersion,
            fallbackPainter = trackNotePainter,
            highlightFallback = isActive && !isUnavailable,
            showActiveOverlay = true,
        )

        Spacer(modifier = Modifier.width(14.dp))

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = track.title,
                style = MaterialTheme.typography.bodyLarge.copy(
                    fontWeight = if (isActive) FontWeight.SemiBold else FontWeight.Normal,
                ),
                color = when {
                    isUnavailable -> MaterialTheme.colorScheme.error
                    isActive -> MaterialTheme.colorScheme.primary
                    else -> MaterialTheme.colorScheme.onBackground
                },
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = when {
                    isUnavailable -> stringResource(R.string.unavailable_tag)
                    track.artist == unknownArtist -> ""
                    else -> track.artist
                },
                style = MaterialTheme.typography.bodySmall,
                color = if (isUnavailable) {
                    MaterialTheme.colorScheme.error
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(top = 2.dp),
            )
        }

        Spacer(modifier = Modifier.width(8.dp))

        if (isFavorite) {
            Icon(
                painter = painterResource(R.drawable.ic_heart_filled),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(12.dp),
            )
            Spacer(modifier = Modifier.width(6.dp))
        }

        if (track.durationMs > 0L) {
            Text(
                text = formatDuration(track.durationMs),
                style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        Box {
            val menuDescription = stringResource(R.string.cd_track_menu)
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .semantics { contentDescription = menuDescription }
                    .clickable(
                        onClickLabel = menuDescription,
                        role = Role.Button,
                    ) { menuExpanded = true },
                contentAlignment = Alignment.Center,
            ) {
                DotsMenuGlyph(mutedColor, Modifier.size(20.dp))
            }
            if (menuExpanded) {
                DropdownMenu(
                    expanded = true,
                    onDismissRequest = { menuExpanded = false },
                    shape = MenuShape,
                    containerColor = MaterialTheme.colorScheme.surfaceVariant,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                ) {
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.menu_play)) },
                        onClick = {
                            menuExpanded = false
                            onPlay(track)
                        },
                    )
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.menu_details)) },
                        onClick = {
                            menuExpanded = false
                            onShowDetails(track)
                        },
                    )
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.playlist_add_to_menu)) },
                        onClick = {
                            menuExpanded = false
                            onAddToPlaylist(track)
                        },
                    )
                    DropdownMenuItem(
                        text = {
                            Text(
                                stringResource(
                                    if (isFavorite) R.string.menu_favorite_remove
                                    else R.string.menu_favorite_add,
                                ),
                            )
                        },
                        onClick = {
                            menuExpanded = false
                            onToggleFavorite(track.id)
                        },
                    )
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.menu_remove)) },
                        onClick = {
                            menuExpanded = false
                            onRemove(track)
                        },
                    )
                }
            }
        }
    }
}

private fun buildTabbedMiniPlayerPath(
    width: Float,
    height: Float,
    tabW: Float,
    tabH: Float,
    slantW: Float,
    bodyR: Float,
    tabR: Float,
    notchR: Float,
    inset: Float = 0f,
): Path {
    val r = width - inset
    val b = height - inset
    val bodyTop = tabH + inset
    val slopeBottomX = (width - tabW) + inset
    val safeSlant = slantW.coerceIn(0f, (tabW * 0.45f).coerceAtLeast(0f))
    val slopeTopX = slopeBottomX + safeSlant

    val dy = bodyTop - inset
    val slopeLen = hypot(safeSlant, dy).coerceAtLeast(1f)
    val ux = safeSlant / slopeLen
    val uy = -dy / slopeLen

    val clampedBodyR = bodyR.coerceAtMost(((b - bodyTop) / 2f).coerceAtLeast(0f))
    val clampedNotchR = notchR.coerceAtMost(
        minOf(slopeLen * 0.42f, slopeBottomX - inset - clampedBodyR).coerceAtLeast(0f),
    )
    val clampedTabR = tabR.coerceAtMost(
        minOf(slopeLen * 0.42f, (r - slopeTopX) * 0.45f, dy * 0.48f).coerceAtLeast(0f),
    )

    return Path().apply {
        moveTo(inset, bodyTop + clampedBodyR)
        quadraticTo(inset, bodyTop, inset + clampedBodyR, bodyTop)
        lineTo(slopeBottomX - clampedNotchR, bodyTop)
        quadraticTo(
            slopeBottomX, bodyTop,
            slopeBottomX + ux * clampedNotchR, bodyTop + uy * clampedNotchR,
        )
        lineTo(slopeTopX - ux * clampedTabR, inset - uy * clampedTabR)
        quadraticTo(slopeTopX, inset, slopeTopX + clampedTabR, inset)
        lineTo(r - clampedTabR, inset)
        quadraticTo(r, inset, r, inset + clampedTabR)
        lineTo(r, b - clampedBodyR)
        quadraticTo(r, b, r - clampedBodyR, b)
        lineTo(inset + clampedBodyR, b)
        quadraticTo(inset, b, inset, b - clampedBodyR)
        close()
    }
}

@Composable
private fun MiniPlayerBar(
    playback: PlaybackUiState,
    currentTrack: AudioTrack?,
    coverVersion: Long,
    positionMsFlow: StateFlow<Long>,
    onOpenPlayer: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onSkipNext: () -> Unit,
    onSkipPrevious: () -> Unit,
    onCycleMode: () -> Unit,
    onSeekTo: (Long) -> Unit,
    isFavorite: Boolean,
    onToggleFavorite: (String) -> Unit,
) {
    val modeLabel = playbackModeLabel(playback.playbackMode)
    val modeDescription = stringResource(R.string.cd_playback_mode, modeLabel)
    val haptic = LocalHapticFeedback.current
    val modeInteraction = remember { MutableInteractionSource() }
    val modeScale = rememberPressScale(modeInteraction, pressedScale = 0.86f)
    val playInteraction = remember { MutableInteractionSource() }
    val playScale = rememberPressScale(playInteraction, pressedScale = 0.88f)
    var rawDragX by remember { mutableFloatStateOf(0f) }
    var rawDragY by remember { mutableFloatStateOf(0f) }
    var isDraggingCard by remember { mutableStateOf(false) }
    var crossedThreshold by remember { mutableStateOf(false) }
    val animatedShiftX by animateFloatAsState(
        targetValue = if (isDraggingCard) (rawDragX * 0.28f).coerceIn(-48f, 48f) else 0f,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "miniPlayerSwipe",
    )
    val density = LocalDensity.current
    val swipeXThresholdPx = remember(density) { with(density) { 56.dp.toPx() } }
    val swipeUpThresholdPx = remember(density) { with(density) { 42.dp.toPx() } }
    val tabWidth = 130.dp
    val slantWidth = 22.dp
    val tabHeight = 36.dp
    val bodyRadius = 18.dp
    val tabRadius = 14.dp
    val notchRadius = 10.dp
    val unifiedShape = remember(density) {
        GenericShape { size, _ ->
            addPath(
                with(density) {
                    buildTabbedMiniPlayerPath(
                        width = size.width,
                        height = size.height,
                        tabW = tabWidth.toPx().coerceAtMost(size.width * 0.55f),
                        tabH = tabHeight.toPx(),
                        slantW = slantWidth.toPx(),
                        bodyR = bodyRadius.toPx(),
                        tabR = tabRadius.toPx(),
                        notchR = notchRadius.toPx(),
                    )
                },
            )
        }
    }
    val surfaces = LocalAppSurfaces.current
    val surfaceColor = surfaces.surface2
    val borderColor = surfaces.hairline
    val isDark = LocalIsDarkTheme.current

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .then(
                if (isDark) Modifier
                else Modifier.shadow(
                    elevation = 10.dp,
                    shape = unifiedShape,
                    ambientColor = Color.Black.copy(alpha = 0.08f),
                    spotColor = Color.Black.copy(alpha = 0.10f),
                ),
            )
            .graphicsLayer {
                translationX = animatedShiftX
                rotationZ = (animatedShiftX * 0.032f).coerceIn(-1.6f, 1.6f)
            }
            .pointerInput(onSkipNext, onSkipPrevious, onOpenPlayer) {
                detectDragGestures(
                    onDragStart = {
                        isDraggingCard = true
                        rawDragX = 0f
                        rawDragY = 0f
                        crossedThreshold = false
                    },
                    onDragCancel = {
                        isDraggingCard = false
                        rawDragX = 0f
                        rawDragY = 0f
                        crossedThreshold = false
                    },
                    onDragEnd = {
                        val dx = rawDragX
                        val dy = rawDragY
                        isDraggingCard = false
                        rawDragX = 0f
                        rawDragY = 0f
                        crossedThreshold = false
                        when {
                            abs(dx) >= abs(dy) && dx < -swipeXThresholdPx -> onSkipNext()
                            abs(dx) >= abs(dy) && dx > swipeXThresholdPx -> onSkipPrevious()
                            abs(dy) > abs(dx) && dy < -swipeUpThresholdPx -> onOpenPlayer()
                        }
                    },
                    onDrag = { change, dragAmount ->
                        if (abs(dragAmount.x) > abs(dragAmount.y) || abs(rawDragX) > abs(rawDragY)) {
                            change.consume()
                            rawDragX += dragAmount.x
                        } else {
                            change.consume()
                            rawDragY += dragAmount.y
                        }
                        val nowCrossed = abs(rawDragX) > swipeXThresholdPx || rawDragY < -swipeUpThresholdPx
                        if (nowCrossed && !crossedThreshold) {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        }
                        crossedThreshold = nowCrossed
                    },
                )
            }
            .drawWithCache {
                val strokePx = 1.dp.toPx()
                val clampedTabWidth = tabWidth.toPx().coerceAtMost(size.width * 0.55f)
                val fillPath = buildTabbedMiniPlayerPath(
                    size.width,
                    size.height,
                    clampedTabWidth,
                    tabHeight.toPx(),
                    slantWidth.toPx(),
                    bodyRadius.toPx(),
                    tabRadius.toPx(),
                    notchRadius.toPx(),
                )
                val strokePath = buildTabbedMiniPlayerPath(
                    size.width,
                    size.height,
                    clampedTabWidth,
                    tabHeight.toPx(),
                    slantWidth.toPx(),
                    bodyRadius.toPx(),
                    tabRadius.toPx(),
                    notchRadius.toPx(),
                    inset = strokePx / 2f,
                )
                onDrawBehind {
                    drawPath(fillPath, color = surfaceColor)
                    drawPath(strokePath, color = borderColor, style = Stroke(width = strokePx))
                }
            }
            .clip(unifiedShape)
            .clickable(onClick = onOpenPlayer),
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(tabHeight),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    modifier = Modifier
                        .width(tabWidth - slantWidth)
                        .fillMaxHeight()
                        .padding(start = 2.dp, end = 6.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    AnimatedHeartButton(
                        isFavorite = isFavorite,
                        onClick = { playback.currentTrackId?.let(onToggleFavorite) },
                        contentDescription = null,
                        iconSize = 18.dp,
                        modifier = Modifier.size(34.dp),
                    )
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .graphicsLayer { scaleX = modeScale; scaleY = modeScale }
                            .clip(CircleShape)
                            .clickable(
                                interactionSource = modeInteraction,
                                indication = LocalIndication.current,
                                onClick = onCycleMode,
                            )
                            .semantics { contentDescription = modeDescription },
                        contentAlignment = Alignment.Center,
                    ) {
                        PlaybackModeIcon(
                            mode = playback.playbackMode,
                            activeTint = MaterialTheme.colorScheme.primary,
                            inactiveTint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(19.dp),
                        )
                    }
                    AnimatedSkipButton(
                        isNext = true,
                        onClick = onSkipNext,
                        contentDescription = stringResource(R.string.cd_next),
                        iconSize = 21.dp,
                        modifier = Modifier.size(34.dp),
                    )
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 12.dp, end = 12.dp, top = 12.dp, bottom = 10.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    TrackArtworkBox(
                        trackId = playback.currentTrackId,
                        uri = currentTrack?.uri,
                        isFromSaf = currentTrack?.isFromSaf ?: false,
                        isActive = playback.currentTrackId != null,
                        isPlaying = playback.isPlaying,
                        showActiveOverlay = false,
                        coverVersion = coverVersion,
                        size = 48.dp,
                        shape = RoundedCornerShape(12.dp),
                    )

                    Spacer(modifier = Modifier.width(8.dp))

                    AnimatedContent(
                        targetState = playback.currentTitle to playback.currentArtist,
                        transitionSpec = { fadeIn(tween(200)) togetherWith fadeOut(tween(150)) },
                        modifier = Modifier.weight(1f),
                        label = "miniTitle",
                    ) { (title, artist) ->
                        Column {
                            Text(
                                text = title,
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onBackground,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = artist,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(top = 2.dp),
                            )
                        }
                    }

                    Spacer(modifier = Modifier.width(10.dp))

                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .graphicsLayer { scaleX = playScale; scaleY = playScale }
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primary)
                            .clickable(
                                interactionSource = playInteraction,
                                indication = LocalIndication.current,
                            ) {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onTogglePlayPause()
                            },
                        contentAlignment = Alignment.Center,
                    ) {
                        AnimatedPlayPauseIcon(
                            isPlaying = playback.isPlaying,
                            contentDescription = stringResource(
                                if (playback.isPlaying) R.string.cd_pause else R.string.cd_play,
                            ),
                            tint = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.size(25.dp),
                        )
                    }

                    Spacer(modifier = Modifier.width(8.dp))
                }

                Spacer(modifier = Modifier.height(10.dp))

                MiniPlayerProgressRow(
                    positionMsFlow = positionMsFlow,
                    durationMs = playback.durationMs,
                    onSeekTo = onSeekTo,
                )
            }
        }
    }
}

@Composable
internal fun MiniPlayerProgressRow(
    positionMsFlow: StateFlow<Long>,
    durationMs: Long,
    onSeekTo: (Long) -> Unit,
) {
    val positionMs by positionMsFlow.collectAsStateWithLifecycle()
    var isDragging by remember { mutableStateOf(false) }
    var dragFraction by remember { mutableFloatStateOf(0f) }

    val displayedFraction = when {
        isDragging -> dragFraction
        durationMs > 0L -> (positionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f)
        else -> 0f
    }
    val displayedPosMs = if (isDragging && durationMs > 0L) {
        (dragFraction * durationMs).roundToLong()
    } else {
        positionMs
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 2.dp)
            .padding(end = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        ExpressiveProgressBar(
            fraction = displayedFraction,
            durationMs = durationMs,
            isDragging = isDragging,
            showThumb = false,
            onDragFractionChange = { f ->
                isDragging = true
                dragFraction = f
            },
            onDragFinished = { targetMs ->
                isDragging = false
                onSeekTo(targetMs)
            },
            modifier = Modifier.weight(1f),
        )
        Spacer(modifier = Modifier.width(10.dp))
        Text(
            text = "${formatDuration(displayedPosMs)} / ${formatDuration(durationMs)}",
            style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
        )
    }
}

@Composable
private fun ExpressiveProgressBar(
    fraction: Float,
    durationMs: Long,
    isDragging: Boolean,
    showThumb: Boolean = true,
    onDragFractionChange: (Float) -> Unit,
    onDragFinished: (Long) -> Unit,
    modifier: Modifier = Modifier,
    inactiveTrackColor: Color = MaterialTheme.colorScheme.outlineVariant,
) {
    val enabled = durationMs > 0L
    val currentDuration by rememberUpdatedState(durationMs)
    val currentOnDragChange by rememberUpdatedState(onDragFractionChange)
    val currentOnDragFinished by rememberUpdatedState(onDragFinished)

    val activeColor = MaterialTheme.colorScheme.primary
    val inactiveColor = inactiveTrackColor
    val thumbColor = if (enabled) activeColor else inactiveColor
    val animTrackH by animateDpAsState(
        targetValue = if (isDragging) 5.5.dp else 3.dp,
        animationSpec = AppMotion.slideSpring,
        label = "progressTrackH",
    )
    val animThumbR by animateDpAsState(
        targetValue = if (isDragging) 7.5.dp else 5.dp,
        animationSpec = AppMotion.slideSpring,
        label = "progressThumbR",
    )

    Box(
        modifier = modifier
            .height(28.dp)
            .semantics {
                progressBarRangeInfo = ProgressBarRangeInfo(current = fraction, range = 0f..1f)
                if (enabled) {
                    setProgress { target ->
                        val clamped = target.coerceIn(0f, 1f)
                        currentOnDragFinished((clamped * currentDuration).roundToLong())
                        true
                    }
                }
            }
            .pointerInput(enabled) {
                if (!enabled) return@pointerInput
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    down.consume()
                    val thumbR = 5.dp.toPx()
                    val usableWidth = (size.width - thumbR * 2f).coerceAtLeast(1f)
                    fun positionToFraction(x: Float) =
                        ((x - thumbR) / usableWidth).coerceIn(0f, 1f)
                    var lastFraction = positionToFraction(down.position.x)
                    currentOnDragChange(lastFraction)
                    while (true) {
                        val event = awaitPointerEvent()
                        val change = event.changes.firstOrNull { it.id == down.id } ?: break
                        if (change.pressed) {
                            change.consume()
                            lastFraction = positionToFraction(change.position.x)
                            currentOnDragChange(lastFraction)
                        } else {
                            change.consume()
                            break
                        }
                    }
                    val d = currentDuration
                    currentOnDragFinished(if (d > 0L) (lastFraction * d).roundToLong() else 0L)
                }
            },
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val trackH = animTrackH.toPx()
            val trackR = CornerRadius(trackH / 2f, trackH / 2f)
            val thumbR = animThumbR.toPx()
            val centerY = size.height / 2f
            val usableW = (size.width - thumbR * 2f).coerceAtLeast(1f)
            val thumbX = thumbR + fraction.coerceIn(0f, 1f) * usableW

            drawRoundRect(
                color = inactiveColor,
                topLeft = Offset(thumbR, centerY - trackH / 2f),
                size = Size(usableW, trackH),
                cornerRadius = trackR,
            )
            val activeW = (thumbX - thumbR).coerceAtLeast(0f)
            if (activeW > 0.5f) {
                drawRoundRect(
                    color = activeColor,
                    topLeft = Offset(thumbR, centerY - trackH / 2f),
                    size = Size(activeW, trackH),
                    cornerRadius = trackR,
                )
            }
            if (showThumb) {
                drawCircle(
                    color = thumbColor,
                    radius = thumbR,
                    center = Offset(thumbX, centerY),
                )
            }
        }
    }
}

@Composable
private fun ChevronDownGlyph(color: Color, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val stroke = 2f * density
        val cx = size.width / 2f
        drawLine(
            color,
            Offset(size.width * 0.22f, size.height * 0.38f),
            Offset(cx, size.height * 0.66f),
            stroke,
            StrokeCap.Round,
        )
        drawLine(
            color,
            Offset(size.width * 0.78f, size.height * 0.38f),
            Offset(cx, size.height * 0.66f),
            stroke,
            StrokeCap.Round,
        )
    }
}

@Composable
private fun LyricLineItem(
    text: String,
    isSynced: Boolean,
    distance: Int,
    highlightDurationMs: Int,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val targetAlpha = when {
        !isSynced -> 0.92f
        distance == 0 -> 1.0f
        distance == 1 -> 0.58f
        distance == 2 -> 0.38f
        else -> 0.24f
    }
    val targetScale = when {
        !isSynced -> 1.0f
        distance == 0 -> 1.0f
        distance == 1 -> 0.95f
        distance == 2 -> 0.93f
        else -> 0.91f
    }
    val animSpec = tween<Float>(
        durationMillis = highlightDurationMs.coerceIn(0, 500),
        easing = FastOutSlowInEasing,
    )
    val lineAlpha by animateFloatAsState(
        targetValue = targetAlpha,
        animationSpec = animSpec,
        label = "lyricAlpha",
    )
    val lineScale by animateFloatAsState(
        targetValue = targetScale,
        animationSpec = animSpec,
        label = "lyricScale",
    )

    Text(
        text = text,
        style = MaterialTheme.typography.headlineSmall.copy(
            fontSize = if (isSynced) 25.sp else 20.sp,
            lineHeight = if (isSynced) 32.sp else 28.sp,
            fontWeight = if (isSynced) FontWeight.Bold else FontWeight.Medium,
            letterSpacing = (-0.3).sp,
        ),
        color = MaterialTheme.colorScheme.onBackground,
        textAlign = TextAlign.Start,
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable(enabled = enabled, onClick = onClick)
            .graphicsLayer {
                alpha = lineAlpha
                scaleX = lineScale
                scaleY = lineScale
                transformOrigin = TransformOrigin(0f, 0.5f)
            }
            .padding(horizontal = 6.dp, vertical = 4.dp),
    )
}

@Composable
private fun SyncedLyricsView(
    lyricLines: List<LyricLine>,
    isSyncedLyrics: Boolean,
    positionMsFlow: StateFlow<Long>,
    offsetMs: Int,
    scrollDurationMs: Int,
    highlightDurationMs: Int,
    onSeekTo: (Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    val activeLyricLine by remember(lyricLines, positionMsFlow, offsetMs) {
        positionMsFlow
            .map { pos -> LyricsLoader.activeLineIndex(lyricLines, pos + offsetMs) }
            .distinctUntilChanged()
    }.collectAsStateWithLifecycle(
        initialValue = LyricsLoader.activeLineIndex(lyricLines, positionMsFlow.value + offsetMs),
    )

    val scrollState = rememberScrollState()
    val isUserDragging by scrollState.interactionSource.collectIsDraggedAsState()
    var userPausedAutoScroll by remember { mutableStateOf(false) }
    var forceNextSmooth by remember { mutableStateOf(false) }
    var hasInitialScrolled by remember(lyricLines) { mutableStateOf(false) }
    var lastAnimatedLine by remember(lyricLines) { mutableIntStateOf(-2) }
    var viewportHeightPx by remember { mutableIntStateOf(0) }
    var layoutReadyTick by remember(lyricLines) { mutableIntStateOf(0) }
    val lineBounds = remember(lyricLines) { HashMap<Int, Pair<Float, Float>>(lyricLines.size) }

    LaunchedEffect(isUserDragging) {
        if (isUserDragging) {
            userPausedAutoScroll = true
            forceNextSmooth = true
        } else if (userPausedAutoScroll) {
            delay(3_000L)
            userPausedAutoScroll = false
        }
    }

    LaunchedEffect(activeLyricLine, lyricLines, userPausedAutoScroll, viewportHeightPx, layoutReadyTick) {
        if (!isSyncedLyrics || userPausedAutoScroll || viewportHeightPx <= 0) return@LaunchedEffect
        val targetIndex = if (activeLyricLine >= 0) activeLyricLine else 0
        val bounds = lineBounds[targetIndex] ?: return@LaunchedEffect
        val lineCenterY = bounds.first + bounds.second / 2f
        val targetScrollY = (lineCenterY - viewportHeightPx / 2f)
            .roundToInt()
            .coerceIn(0, scrollState.maxValue)

        if (!hasInitialScrolled) {
            scrollState.scrollTo(targetScrollY)
            lastAnimatedLine = targetIndex
            forceNextSmooth = false
            hasInitialScrolled = true
        } else if (lastAnimatedLine != targetIndex || forceNextSmooth) {
            lastAnimatedLine = targetIndex
            forceNextSmooth = false
            if (abs(scrollState.value - targetScrollY) > 1) {
                scrollState.animateScrollTo(
                    value = targetScrollY,
                    animationSpec = tween(
                        durationMillis = scrollDurationMs.coerceIn(0, 700),
                        easing = FastOutSlowInEasing,
                    ),
                )
            }
        } else if (abs(scrollState.value - targetScrollY) > 1) {
            scrollState.scrollTo(targetScrollY)
        }
    }

    val edgeMaskBrush = remember {
        Brush.verticalGradient(
            0.00f to Color.Transparent,
            0.16f to Color.Black,
            0.84f to Color.Black,
            1.00f to Color.Transparent,
        )
    }

    val density = LocalDensity.current
    val verticalSpacerHeight = if (isSyncedLyrics) {
        with(density) { (viewportHeightPx / 2f).toDp() }
    } else {
        24.dp
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .onSizeChanged { size ->
                if (size.height > 0 && size.height != viewportHeightPx) {
                    viewportHeightPx = size.height
                }
            }
            .graphicsLayer(compositingStrategy = CompositingStrategy.Offscreen)
            .drawWithContent {
                drawContent()
                drawRect(
                    brush = edgeMaskBrush,
                    blendMode = BlendMode.DstIn,
                )
            },
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(scrollState),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Spacer(modifier = Modifier.height(verticalSpacerHeight))
            lyricLines.forEachIndexed { index, line ->
                LyricLineItem(
                    text = line.text,
                    isSynced = isSyncedLyrics,
                    distance = abs(index - activeLyricLine),
                    highlightDurationMs = highlightDurationMs,
                    enabled = line.timeMs != null,
                    onClick = {
                        userPausedAutoScroll = false
                        forceNextSmooth = true
                        line.timeMs?.let { rawTime ->
                            onSeekTo((rawTime - offsetMs).coerceAtLeast(0L))
                        }
                    },
                    modifier = Modifier.onPlaced { coords ->
                        val top = coords.positionInParent().y
                        val height = coords.size.height.toFloat()
                        val prev = lineBounds[index]
                        if (prev == null || abs(prev.first - top) > 1f || abs(prev.second - height) > 1f) {
                            lineBounds[index] = top to height
                            layoutReadyTick++
                        }
                    },
                )
            }
            Spacer(modifier = Modifier.height(verticalSpacerHeight))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun FullScreenPlayerOverlay(
    visible: Boolean,
    showModeToast: Boolean = false,
    playback: PlaybackUiState,
    currentTrack: AudioTrack?,
    trackOverrides: Map<String, TrackOverride>,
    positionMsFlow: StateFlow<Long>,
    lyricsRefreshTrigger: Int,
    dynamicCoverAccent: Boolean,
    onClose: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onSkipNext: () -> Unit,
    onSkipPrevious: () -> Unit,
    onSeekTo: (Long) -> Unit,
    onSetHighPrecisionProgress: (Boolean) -> Unit,
    onCycleMode: () -> Unit,
    onCyclePlaybackSpeed: () -> Unit,
    onSetSleepTimer: (SleepTimerPreset) -> Unit,
    onSetEqEnabled: (Boolean) -> Unit,
    onSetEqApplyToAll: (Boolean) -> Unit,
    onSetEqBandLevel: (Int, Int) -> Unit,
    onApplyEqLevels: (IntArray) -> Unit,
    onResetEq: () -> Unit,
    onToggleFavorite: (String) -> Unit,
    isFavorite: Boolean,
    onPickTrackCover: (String) -> Unit,
    onResetTrackCover: (String) -> Unit,
    onSaveTrackMetadata: (AudioTrack, String, String, String) -> Unit,
    onResetTrackOverrides: (AudioTrack) -> Unit,
    onSaveLyricsTiming: (String, Int?, Int?, Int?) -> Unit,
    onAttachLyrics: (String) -> Unit,
    onRemoveLyrics: (String) -> Unit,
    onLyricsLoadError: () -> Unit,
) {
    val trackId = playback.currentTrackId
    var showEditTrackSheet by remember(trackId) { mutableStateOf(false) }
    var showEqualizerSheet by remember(trackId) { mutableStateOf(false) }
    var showLyricsTimingSheet by remember(trackId) { mutableStateOf(false) }
    var showLyrics by remember(trackId) { mutableStateOf(false) }
    LaunchedEffect(visible) {
        if (!visible) {
            showEqualizerSheet = false
            showLyricsTimingSheet = false
            showEditTrackSheet = false
            showLyrics = false
        }
    }
    DisposableEffect(visible, showLyrics) {
        val active = visible && showLyrics
        onSetHighPrecisionProgress(active)
        onDispose {
            if (active) onSetHighPrecisionProgress(false)
        }
    }
    BackHandler(
        enabled = visible && trackId != null && !showEqualizerSheet && !showLyricsTimingSheet,
    ) {
        if (showLyrics) showLyrics = false else onClose()
    }
    AnimatedVisibility(
        visible = visible && trackId != null,
        modifier = Modifier.fillMaxSize(),
        enter = slideInVertically(initialOffsetY = { it / 2 }) + fadeIn(),
        exit = slideOutVertically(targetOffsetY = { it / 2 }) + fadeOut(),
    ) {
        val context = LocalContext.current
        val playbackSpeed by PlaybackRuntime.playbackSpeed.collectAsStateWithLifecycle()
        val sleepTimer by PlaybackRuntime.sleepTimer.collectAsStateWithLifecycle()
        val equalizerState by PlaybackRuntime.equalizerState.collectAsStateWithLifecycle()
        var lyricLines by remember(trackId, lyricsRefreshTrigger) {
            mutableStateOf<List<LyricLine>>(emptyList())
        }
        val coverVersion = trackId?.let { trackOverrides[it]?.coverVersion } ?: 0L
        var fullBitmap by remember(trackId, coverVersion) {
            mutableStateOf(trackId?.let(AlbumArtLoader::getCached))
        }
        var showPlayerMenu by remember(trackId) { mutableStateOf(false) }

        LaunchedEffect(trackId, lyricsRefreshTrigger) {
            lyricLines = trackId?.let { LyricsLoader.loadForTrack(context, it) }.orEmpty()
        }
        LaunchedEffect(lyricLines) {
            if (lyricLines.isEmpty()) showLyrics = false
        }
        LaunchedEffect(trackId, currentTrack?.uri, currentTrack?.isFromSaf, coverVersion) {
            val uri = currentTrack?.uri
            fullBitmap = if (trackId != null && uri != null) {
                AlbumArtLoader.loadFull(context, trackId, uri, currentTrack.isFromSaf)
            } else {
                null
            }
        }
        val lyricsMode = showLyrics && lyricLines.isNotEmpty()
        val isSyncedLyrics = remember(lyricLines) { lyricLines.any { it.timeMs != null } }
        val savedOverride = trackId?.let { trackOverrides[it] }
        var lyricsOffsetMs by remember(trackId, savedOverride?.lyricsOffsetMs) {
            mutableIntStateOf(savedOverride?.lyricsOffsetMs ?: DEFAULT_LYRICS_OFFSET_MS)
        }
        var lyricsScrollMs by remember(trackId, savedOverride?.lyricsScrollMs) {
            mutableIntStateOf(savedOverride?.lyricsScrollMs ?: DEFAULT_LYRICS_SCROLL_MS)
        }
        var lyricsHighlightMs by remember(trackId, savedOverride?.lyricsHighlightMs) {
            mutableIntStateOf(savedOverride?.lyricsHighlightMs ?: DEFAULT_LYRICS_HIGHLIGHT_MS)
        }
        fun persistLyricsTiming(
            offset: Int = lyricsOffsetMs,
            scroll: Int = lyricsScrollMs,
            highlight: Int = lyricsHighlightMs,
        ) {
            val id = trackId ?: return
            onSaveLyricsTiming(
                id,
                offset.takeIf { it != DEFAULT_LYRICS_OFFSET_MS },
                scroll.takeIf { it != DEFAULT_LYRICS_SCROLL_MS },
                highlight.takeIf { it != DEFAULT_LYRICS_HIGHLIGHT_MS },
            )
        }
        val isDark = LocalIsDarkTheme.current
        val extractedAccent = remember(fullBitmap, dynamicCoverAccent, isDark) {
            if (dynamicCoverAccent) fullBitmap?.let { AlbumArtLoader.extractAccentColor(it, isDark) } else null
        }
        val glowColor by animateColorAsState(
            targetValue = extractedAccent ?: Color.Transparent,
            animationSpec = tween(420),
            label = "playerAccent",
        )
        val coverPlayScale by animateFloatAsState(
            targetValue = if (playback.isPlaying) 1f else 0.93f,
            animationSpec = AppMotion.coverSpring,
            label = "coverPlayScale",
        )
        val glowAlphaScale by animateFloatAsState(
            targetValue = if (playback.isPlaying) 1f else 0.55f,
            animationSpec = tween(420, easing = FastOutSlowInEasing),
            label = "glowPlayAlpha",
        )
        val baseBackground = if (isDark) Color.Black else Color.White
        val secondaryOnBg = (if (isDark) Color.White else Color.Black).copy(alpha = 0.72f)
        val topGrad = if (glowColor.alpha > 0.01f) {
            glowColor.copy(alpha = if (isDark) 0.58f else 0.34f)
        } else baseBackground
        val midGrad = if (glowColor.alpha > 0.01f) {
            glowColor.copy(alpha = if (isDark) 0.20f else 0.12f)
        } else baseBackground
        val botGrad = baseBackground
        val closeDescription = stringResource(R.string.dialog_close)
        val trackMenuDescription = stringResource(R.string.cd_track_menu)
        val menuGapPx = with(LocalDensity.current) { 52.dp.roundToPx() }
        val speedLabel = formatPlaybackSpeed(playbackSpeed)
        val modeDescription = stringResource(
            R.string.cd_playback_mode,
            playbackModeLabel(playback.playbackMode),
        )
        val favoriteDescription = stringResource(
            if (isFavorite) R.string.cd_unfavorite else R.string.cd_favorite,
        )
        val haptic = LocalHapticFeedback.current
        val modeInteraction = remember { MutableInteractionSource() }
        val modeScale = rememberPressScale(modeInteraction, pressedScale = 0.86f)
        val modeActive = playback.playbackMode != PlaybackMode.QUEUE_ONCE
        val modeBg by animateColorAsState(
            targetValue = if (modeActive) {
                MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)
            } else {
                MaterialTheme.colorScheme.onBackground.copy(alpha = 0.08f)
            },
            animationSpec = tween(200),
            label = "modeBtnBg",
        )
        val playInteraction = remember { MutableInteractionSource() }
        val playScale = rememberPressScale(playInteraction, 0.88f)


        val morphSpec = tween<Dp>(
            durationMillis = 320,
            easing = FastOutSlowInEasing,
        )
        val sideControlsAlpha by animateFloatAsState(
            targetValue = if (lyricsMode) 0f else 1f,
            animationSpec = tween(durationMillis = if (lyricsMode) 150 else 280),
            label = "sideControlsAlpha",
        )
        val sideControlsShiftY by animateDpAsState(
            targetValue = if (lyricsMode) 24.dp else 0.dp,
            animationSpec = morphSpec,
            label = "sideControlsShiftY",
        )
        val panelHeight by animateDpAsState(
            targetValue = if (lyricsMode) 66.dp else 148.dp,
            animationSpec = morphSpec,
            label = "controlsPanelHeight",
        )
        val playSize by animateDpAsState(
            targetValue = if (lyricsMode) 54.dp else 72.dp,
            animationSpec = morphSpec,
            label = "playButtonSize",
        )
        val playIconSize by animateDpAsState(
            targetValue = if (lyricsMode) 26.dp else 36.dp,
            animationSpec = morphSpec,
            label = "playIconSize",
        )
        val playY by animateDpAsState(
            targetValue = if (lyricsMode) 6.dp else 68.dp,
            animationSpec = morphSpec,
            label = "playButtonY",
        )
        val progressY by animateDpAsState(
            targetValue = if (lyricsMode) 12.dp else 0.dp,
            animationSpec = morphSpec,
            label = "progressY",
        )

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(baseBackground)
                .background(Brush.verticalGradient(0f to topGrad, 0.54f to midGrad, 1f to botGrad))
                .pointerInput(Unit) {
                    awaitPointerEventScope {
                        while (true) {
                            val event = awaitPointerEvent(PointerEventPass.Main)
                            event.changes.forEach { it.consume() }
                        }
                    }
                }
                .statusBarsPadding()
                .navigationBarsPadding(),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 24.dp, vertical = 12.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(
                                if (isDark) Color.White.copy(alpha = 0.08f)
                                else Color.Black.copy(alpha = 0.05f),
                            )
                            .clickable {
                                if (lyricsMode) showLyrics = false else onClose()
                            }
                            .semantics { contentDescription = closeDescription },
                        contentAlignment = Alignment.Center,
                    ) {
                        ChevronDownGlyph(
                            MaterialTheme.colorScheme.onBackground,
                            Modifier.size(20.dp),
                        )
                    }

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .padding(horizontal = 16.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        if (lyricsMode) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable { showLyrics = false }
                                    .padding(horizontal = 4.dp, vertical = 2.dp),
                            ) {
                                FadingMarqueeText(
                                    text = playback.currentTitle,
                                    style = MaterialTheme.typography.titleMedium.copy(
                                        fontWeight = FontWeight.SemiBold,
                                    ),
                                    color = MaterialTheme.colorScheme.onBackground,
                                    modifier = Modifier.fillMaxWidth(),
                                )
                                Text(
                                    text = playback.currentArtist,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = secondaryOnBg,
                                    textAlign = TextAlign.Center,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.fillMaxWidth(),
                                )
                            }
                        }
                    }

                    Box {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(CircleShape)
                                .background(
                                    if (isDark) Color.White.copy(alpha = 0.08f)
                                    else Color.Black.copy(alpha = 0.05f),
                                )
                                .clickable { showPlayerMenu = !showPlayerMenu }
                                .semantics { contentDescription = trackMenuDescription },
                            contentAlignment = Alignment.Center,
                        ) {
                            DotsMenuGlyph(
                                MaterialTheme.colorScheme.onBackground,
                                Modifier.size(20.dp),
                            )
                        }

                        if (showPlayerMenu) {
                            Popup(
                                alignment = Alignment.TopEnd,
                                offset = IntOffset(0, menuGapPx),
                                onDismissRequest = { showPlayerMenu = false },
                                properties = PopupProperties(focusable = true),
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(16.dp),
                                    color = LocalAppSurfaces.current.surface2,
                                    border = BorderStroke(
                                        1.dp,
                                        LocalAppSurfaces.current.hairline,
                                    ),
                                    shadowElevation = if (LocalIsDarkTheme.current) 0.dp else 8.dp,
                                    modifier = Modifier.width(256.dp),
                                ) {
                                    Column(modifier = Modifier.padding(vertical = 6.dp)) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 6.dp)
                                                .clip(RoundedCornerShape(10.dp))
                                                .clickable(onClick = onCyclePlaybackSpeed)
                                                .padding(horizontal = 12.dp, vertical = 12.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            Text(
                                                text = stringResource(R.string.player_menu_speed),
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = MaterialTheme.colorScheme.onBackground,
                                            )
                                            Text(
                                                text = speedLabel,
                                                style = MaterialTheme.typography.labelMedium,
                                                color = MaterialTheme.colorScheme.primary,
                                            )
                                        }

                                        HorizontalDivider(
                                            color = LocalAppSurfaces.current.hairline,
                                            modifier = Modifier.padding(
                                                horizontal = 12.dp,
                                                vertical = 2.dp,
                                            ),
                                        )

                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 6.dp)
                                                .clip(RoundedCornerShape(10.dp))
                                                .clickable {
                                                    showPlayerMenu = false
                                                    showEqualizerSheet = true
                                                }
                                                .padding(horizontal = 12.dp, vertical = 12.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            Text(
                                                text = stringResource(R.string.player_menu_eq),
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = MaterialTheme.colorScheme.onBackground,
                                            )
                                        }

                                        HorizontalDivider(
                                            color = LocalAppSurfaces.current.hairline,
                                            modifier = Modifier.padding(
                                                horizontal = 12.dp,
                                                vertical = 2.dp,
                                            ),
                                        )

                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 6.dp)
                                                .clip(RoundedCornerShape(10.dp))
                                                .clickable {
                                                    showPlayerMenu = false
                                                    showEditTrackSheet = true
                                                }
                                                .padding(horizontal = 12.dp, vertical = 12.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            Text(
                                                text = stringResource(R.string.player_menu_edit_track),
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = MaterialTheme.colorScheme.onBackground,
                                            )
                                        }

                                        if (lyricLines.isNotEmpty() && isSyncedLyrics) {
                                            HorizontalDivider(
                                                color = LocalAppSurfaces.current.hairline,
                                                modifier = Modifier.padding(
                                                    horizontal = 12.dp,
                                                    vertical = 2.dp,
                                                ),
                                            )

                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(horizontal = 6.dp)
                                                    .clip(RoundedCornerShape(10.dp))
                                                    .clickable {
                                                        showPlayerMenu = false
                                                        showLyricsTimingSheet = true
                                                    }
                                                    .padding(horizontal = 12.dp, vertical = 12.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                            ) {
                                                Text(
                                                    text = "Тайминг лирики",
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    color = MaterialTheme.colorScheme.onBackground,
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(if (lyricsMode) 20.dp else 12.dp))

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentAlignment = Alignment.Center,
                ) {
                    AnimatedContent(
                        targetState = lyricsMode,
                        transitionSpec = {
                            (fadeIn(tween(240)) + scaleIn(initialScale = 0.96f, animationSpec = tween(240))) togetherWith
                                (fadeOut(tween(180)) + scaleOut(targetScale = 0.96f, animationSpec = tween(180)))
                        },
                        modifier = Modifier.fillMaxSize(),
                        label = "coverLyricsSwitch",
                    ) { showLyricsContent ->
                        if (showLyricsContent) {
                            SyncedLyricsView(
                                lyricLines = lyricLines,
                                isSyncedLyrics = isSyncedLyrics,
                                positionMsFlow = positionMsFlow,
                                offsetMs = lyricsOffsetMs,
                                scrollDurationMs = lyricsScrollMs,
                                highlightDurationMs = lyricsHighlightMs,
                                onSeekTo = onSeekTo,
                            )
                        } else {
                            Box(
                                modifier = Modifier.fillMaxSize(),
                                contentAlignment = Alignment.Center,
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .aspectRatio(1f)
                                        .graphicsLayer {
                                            scaleX = coverPlayScale
                                            scaleY = coverPlayScale
                                        }
                                        .clickable(enabled = lyricLines.isNotEmpty()) {
                                            showLyrics = true
                                        }
                                        .drawBehind {
                                            if (glowColor.alpha > 0.01f) {
                                                val glowRadius = size.maxDimension * 0.72f
                                                drawCircle(
                                                    brush = Brush.radialGradient(
                                                        colors = listOf(
                                                            glowColor.copy(alpha = (if (isDark) 0.52f else 0.32f) * glowAlphaScale),
                                                            glowColor.copy(alpha = (if (isDark) 0.22f else 0.14f) * glowAlphaScale),
                                                            Color.Transparent,
                                                        ),
                                                        center = center,
                                                        radius = glowRadius,
                                                    ),
                                                    radius = glowRadius,
                                                    center = center,
                                                )
                                            }
                                        },
                                    contentAlignment = Alignment.Center,
                                ) {
                                    AnimatedContent(
                                        targetState = Triple(trackId, coverVersion, fullBitmap),
                                        contentKey = { "${it.first}:${it.second}" },
                                        transitionSpec = {
                                            fadeIn(
                                                animationSpec = tween(240, easing = FastOutSlowInEasing),
                                            ) togetherWith fadeOut(
                                                animationSpec = tween(180, delayMillis = 120, easing = FastOutSlowInEasing),
                                            )
                                        },
                                        modifier = Modifier.fillMaxSize(),
                                        label = "playerCover",
                                    ) { (_, _, bitmap) ->
                                        Box(
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .clip(RoundedCornerShape(24.dp))
                                                .background(MaterialTheme.colorScheme.surfaceVariant),
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            if (bitmap != null) {
                                                Image(
                                                    bitmap = bitmap.asImageBitmap(),
                                                    contentDescription = null,
                                                    contentScale = ContentScale.Crop,
                                                    modifier = Modifier.fillMaxSize(),
                                                )
                                            } else {
                                                TrackNoteGlyph(
                                                    color = MaterialTheme.colorScheme.onBackground,
                                                    modifier = Modifier.size(88.dp),
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                AnimatedVisibility(
                    visible = !lyricsMode,
                    enter = fadeIn(tween(240)) + expandVertically(tween(280)),
                    exit = fadeOut(tween(150)) + shrinkVertically(tween(280)),
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(top = 18.dp, bottom = 18.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Text(
                            text = playback.currentTitle,
                            style = MaterialTheme.typography.headlineSmall.copy(
                                fontWeight = FontWeight.SemiBold,
                                letterSpacing = (-0.3).sp,
                            ),
                            color = MaterialTheme.colorScheme.onBackground,
                            textAlign = TextAlign.Center,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        Text(
                            text = playback.currentArtist,
                            style = MaterialTheme.typography.bodyMedium,
                            color = secondaryOnBg,
                            textAlign = TextAlign.Center,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(top = 4.dp),
                        )
                    }
                }

                BoxWithConstraints(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(panelHeight),
                ) {
                    val containerWidth = maxWidth
                    val progressWidth by animateDpAsState(
                        targetValue = if (lyricsMode) {
                            (containerWidth - 54.dp - 14.dp).coerceAtLeast(120.dp)
                        } else {
                            containerWidth
                        },
                        animationSpec = morphSpec,
                        label = "progressWidth",
                    )
                    val playX by animateDpAsState(
                        targetValue = if (lyricsMode) {
                            (containerWidth - 54.dp).coerceAtLeast(0.dp)
                        } else {
                            ((containerWidth - 72.dp) / 2f).coerceAtLeast(0.dp)
                        },
                        animationSpec = morphSpec,
                        label = "playButtonX",
                    )

                    Box(
                        modifier = Modifier
                            .offset(x = 0.dp, y = progressY)
                            .width(progressWidth),
                    ) {
                        SheetProgressSection(
                            positionMsFlow = positionMsFlow,
                            durationMs = playback.durationMs,
                            onSeekTo = onSeekTo,
                            secondaryColor = secondaryOnBg,
                            inactiveTrackColor = if (isDark) Color.White.copy(alpha = 0.18f) else Color.Black.copy(alpha = 0.14f),
                        )
                    }

                    if (sideControlsAlpha > 0.01f) {
                        Row(
                            modifier = Modifier
                                .offset(y = 68.dp + sideControlsShiftY)
                                .fillMaxWidth()
                                .height(72.dp)
                                .graphicsLayer { alpha = sideControlsAlpha },
                            horizontalArrangement = Arrangement.SpaceEvenly,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(46.dp)
                                    .graphicsLayer { scaleX = modeScale; scaleY = modeScale }
                                    .clip(CircleShape)
                                    .background(modeBg)
                                    .clickable(
                                        interactionSource = modeInteraction,
                                        indication = LocalIndication.current,
                                        onClick = onCycleMode,
                                    )
                                    .semantics { contentDescription = modeDescription },
                                contentAlignment = Alignment.Center,
                            ) {
                                PlaybackModeIcon(
                                    mode = playback.playbackMode,
                                    activeTint = MaterialTheme.colorScheme.primary,
                                    inactiveTint = secondaryOnBg,
                                    modifier = Modifier.size(22.dp),
                                )
                            }

                            AnimatedSkipButton(
                                isNext = false,
                                onClick = onSkipPrevious,
                                contentDescription = stringResource(R.string.cd_previous),
                                iconSize = 32.dp,
                                modifier = Modifier.size(52.dp),
                            )

                            Spacer(modifier = Modifier.width(72.dp))

                            AnimatedSkipButton(
                                isNext = true,
                                onClick = onSkipNext,
                                contentDescription = stringResource(R.string.cd_next),
                                iconSize = 32.dp,
                                modifier = Modifier.size(52.dp),
                            )

                            AnimatedHeartButton(
                                isFavorite = isFavorite,
                                onClick = { trackId?.let(onToggleFavorite) },
                                contentDescription = favoriteDescription,
                                iconSize = 22.dp,
                                modifier = Modifier.size(46.dp),
                            )
                        }
                    }

                    Box(
                        modifier = Modifier
                            .offset(x = playX, y = playY)
                            .size(playSize)
                            .graphicsLayer { scaleX = playScale; scaleY = playScale }
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primary)
                            .clickable(
                                interactionSource = playInteraction,
                                indication = LocalIndication.current,
                            ) {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onTogglePlayPause()
                            },
                        contentAlignment = Alignment.Center,
                    ) {
                        AnimatedPlayPauseIcon(
                            isPlaying = playback.isPlaying,
                            contentDescription = stringResource(
                                if (playback.isPlaying) R.string.cd_pause else R.string.cd_play,
                            ),
                            tint = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.size(playIconSize),
                        )
                    }
                }

                AnimatedVisibility(
                    visible = !lyricsMode && sleepTimer.isActive,
                ) {
                    val sleepText = if (sleepTimer.preset == SleepTimerPreset.END_OF_TRACK) {
                        stringResource(R.string.sleep_timer_end_of_track)
                    } else {
                        formatDuration(sleepTimer.remainingMs)
                    }
                    TextButton(onClick = { onSetSleepTimer(SleepTimerPreset.OFF) }) {
                        Text(stringResource(R.string.sleep_timer_active_format, sleepText))
                    }
                }
            }

        AnimatedVisibility(
            visible = showModeToast,
            enter = fadeIn(tween(150)) + slideInVertically(initialOffsetY = { -it / 2 }),
            exit = fadeOut(tween(180)) + slideOutVertically(targetOffsetY = { -it / 2 }),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 64.dp),
        ) {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = LocalAppSurfaces.current.surface2,
                border = BorderStroke(1.dp, LocalAppSurfaces.current.hairline),
                shadowElevation = if (isDark) 0.dp else 6.dp,
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    PlaybackModeIcon(
                        mode = playback.playbackMode,
                        activeTint = MaterialTheme.colorScheme.primary,
                        inactiveTint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(16.dp),
                    )
                    Text(
                        text = playbackModeLabel(playback.playbackMode),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                }
            }
        }

        }

        if (showEditTrackSheet && currentTrack != null) {
            EditTrackSheet(
                track = currentTrack,
                hasCustomCover = trackOverrides[currentTrack.id]?.hasCustomCover ?: false,
                hasLyrics = lyricLines.isNotEmpty(),
                coverBitmap = fullBitmap,
                onDismiss = { showEditTrackSheet = false },
                onPickCover = { onPickTrackCover(currentTrack.id) },
                onResetCover = { onResetTrackCover(currentTrack.id) },
                onAttachLyrics = { onAttachLyrics(currentTrack.id) },
                onRemoveLyrics = { onRemoveLyrics(currentTrack.id) },
                onLyricsLoadError = onLyricsLoadError,
                lyricsRefreshTrigger = lyricsRefreshTrigger,
                positionMsFlow = positionMsFlow,
                durationMs = playback.durationMs,
                isPlaying = playback.isPlaying,
                onTogglePlayPause = onTogglePlayPause,
                onSeekTo = onSeekTo,
                onLyricsSynchronized = { formattedLrc ->
                    lyricLines = LyricsLoader.parseLrc(formattedLrc)
                },
                onSave = { title, artist, lyricsText ->
                    onSaveTrackMetadata(currentTrack, title, artist, lyricsText)
                    showEditTrackSheet = false
                },
                onResetAll = {
                    onResetTrackOverrides(currentTrack)
                    showEditTrackSheet = false
                },
            )
        }

        if (showEqualizerSheet) {
            val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
            ModalBottomSheet(
                onDismissRequest = { showEqualizerSheet = false },
                sheetState = sheetState,
                dragHandle = { MinimalSheetHandle() },
                containerColor = LocalAppSurfaces.current.surface2,
                contentColor = MaterialTheme.colorScheme.onBackground,
                scrimColor = Color.Black.copy(alpha = 0.65f),
            ) {
                EqualizerSheetContent(
                    state = equalizerState,
                    currentTrackTitle = currentTrack?.title ?: playback.currentTitle,
                    onToggleEnabled = onSetEqEnabled,
                    onToggleApplyAll = onSetEqApplyToAll,
                    onBandChange = onSetEqBandLevel,
                    onApplyPreset = onApplyEqLevels,
                    onReset = onResetEq,
                    onDismiss = { showEqualizerSheet = false },
                )
            }
        }

        if (showLyricsTimingSheet && trackId != null) {
            val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
            ModalBottomSheet(
                onDismissRequest = { showLyricsTimingSheet = false },
                sheetState = sheetState,
                dragHandle = { MinimalSheetHandle() },
                containerColor = LocalAppSurfaces.current.surface2,
                contentColor = MaterialTheme.colorScheme.onBackground,
                scrimColor = Color.Black.copy(alpha = 0.65f),
            ) {
                LyricsTimingSheetContent(
                    trackTitle = currentTrack?.title ?: playback.currentTitle,
                    offsetMs = lyricsOffsetMs,
                    scrollMs = lyricsScrollMs,
                    highlightMs = lyricsHighlightMs,
                    onOffsetChange = { lyricsOffsetMs = it },
                    onOffsetCommit = { persistLyricsTiming(offset = it) },
                    onScrollChange = { lyricsScrollMs = it },
                    onScrollCommit = { persistLyricsTiming(scroll = it) },
                    onHighlightChange = { lyricsHighlightMs = it },
                    onHighlightCommit = { persistLyricsTiming(highlight = it) },
                    onReset = {
                        lyricsOffsetMs = DEFAULT_LYRICS_OFFSET_MS
                        lyricsScrollMs = DEFAULT_LYRICS_SCROLL_MS
                        lyricsHighlightMs = DEFAULT_LYRICS_HIGHLIGHT_MS
                        persistLyricsTiming(
                            offset = DEFAULT_LYRICS_OFFSET_MS,
                            scroll = DEFAULT_LYRICS_SCROLL_MS,
                            highlight = DEFAULT_LYRICS_HIGHLIGHT_MS,
                        )
                    },
                    onDismiss = { showLyricsTimingSheet = false },
                )
            }
        }
    }
}

@Composable
private fun LyricsTimingSheetContent(
    trackTitle: String,
    offsetMs: Int,
    scrollMs: Int,
    highlightMs: Int,
    onOffsetChange: (Int) -> Unit,
    onOffsetCommit: (Int) -> Unit,
    onScrollChange: (Int) -> Unit,
    onScrollCommit: (Int) -> Unit,
    onHighlightChange: (Int) -> Unit,
    onHighlightCommit: (Int) -> Unit,
    onReset: () -> Unit,
    onDismiss: () -> Unit,
) {
    val sliderColors = SliderDefaults.colors(
        thumbColor = MaterialTheme.colorScheme.primary,
        activeTrackColor = MaterialTheme.colorScheme.primary,
        inactiveTrackColor = MaterialTheme.colorScheme.outlineVariant,
    )
    val offsetLabel = when {
        offsetMs > 0 -> "+$offsetMs мс (раньше)"
        offsetMs < 0 -> "$offsetMs мс (позже)"
        else -> "0 мс"
    }
    val bipolarInactiveColor = MaterialTheme.colorScheme.outlineVariant
    val bipolarActiveColor = MaterialTheme.colorScheme.primary

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 20.dp)
            .padding(bottom = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Column {
            Text(
                text = "Тайминг лирики",
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onBackground,
            )
            Text(
                text = trackTitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = "Сдвиг задаёт момент появления строки относительно таймкода.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "Сдвиг текста",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onBackground,
                )
                Text(
                    text = offsetLabel,
                    style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                    color = MaterialTheme.colorScheme.primary,
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(LocalAppSurfaces.current.surface1)
                        .clickable {
                            val next = (offsetMs - 50).coerceIn(-1_000, 1_000)
                            onOffsetChange(next)
                            onOffsetCommit(next)
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = "−",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                }
                Box(
                    modifier = Modifier.weight(1f).height(48.dp),
                ) {
                    Canvas(Modifier.fillMaxSize()) {
                        val trackHeight = 4.dp.toPx()
                        val start = 12.dp.toPx()
                        val end = size.width - start
                        val centerX = (start + end) / 2f
                        val valueX = start + ((offsetMs + 1_000f) / 2_000f).coerceIn(0f, 1f) * (end - start)
                        val top = (size.height - trackHeight) / 2f
                        drawRoundRect(
                            color = bipolarInactiveColor,
                            topLeft = Offset(start, top),
                            size = Size(end - start, trackHeight),
                            cornerRadius = CornerRadius(trackHeight / 2f, trackHeight / 2f),
                        )
                        drawRoundRect(
                            color = bipolarActiveColor,
                            topLeft = Offset(minOf(centerX, valueX), top),
                            size = Size(abs(valueX - centerX), trackHeight),
                            cornerRadius = CornerRadius(trackHeight / 2f, trackHeight / 2f),
                        )
                    }
                    Slider(
                        value = offsetMs.toFloat(),
                        onValueChange = { raw ->
                            onOffsetChange(((raw / 25f).roundToInt() * 25).coerceIn(-1_000, 1_000))
                        },
                        onValueChangeFinished = { onOffsetCommit(offsetMs) },
                        valueRange = -1_000f..1_000f,
                        colors = SliderDefaults.colors(
                            thumbColor = MaterialTheme.colorScheme.primary,
                            activeTrackColor = Color.Transparent,
                            inactiveTrackColor = Color.Transparent,
                        ),
                        modifier = Modifier.fillMaxSize(),
                    )
                }
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(LocalAppSurfaces.current.surface1)
                        .clickable {
                            val next = (offsetMs + 50).coerceIn(-1_000, 1_000)
                            onOffsetChange(next)
                            onOffsetCommit(next)
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = "+",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                }
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "Скорость скролла",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onBackground,
                )
                Text(
                    text = if (scrollMs == 0) "мгновенно" else "$scrollMs мс",
                    style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                    color = MaterialTheme.colorScheme.primary,
                )
            }
            Slider(
                value = scrollMs.toFloat(),
                onValueChange = { raw ->
                    onScrollChange(((raw / 20f).roundToInt() * 20).coerceIn(0, 700))
                },
                onValueChangeFinished = { onScrollCommit(scrollMs) },
                valueRange = 0f..700f,
                colors = sliderColors,
                modifier = Modifier.fillMaxWidth(),
            )
        }

        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "Скорость подсветки",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onBackground,
                )
                Text(
                    text = if (highlightMs == 0) "мгновенно" else "$highlightMs мс",
                    style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                    color = MaterialTheme.colorScheme.primary,
                )
            }
            Slider(
                value = highlightMs.toFloat(),
                onValueChange = { raw ->
                    onHighlightChange(((raw / 20f).roundToInt() * 20).coerceIn(0, 500))
                },
                onValueChangeFinished = { onHighlightCommit(highlightMs) },
                valueRange = 0f..500f,
                colors = sliderColors,
                modifier = Modifier.fillMaxWidth(),
            )
        }

        HorizontalDivider(color = LocalAppSurfaces.current.hairline)
        Spacer(modifier = Modifier.height(2.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            TextButton(
                onClick = onReset,
                contentPadding = PaddingValues(horizontal = 8.dp),
            ) {
                Text(
                    text = stringResource(R.string.eq_reset),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Button(
                onClick = onDismiss,
                shape = RoundedCornerShape(20.dp),
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 8.dp),
            ) {
                Text(text = stringResource(R.string.eq_done))
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun EditTrackSheet(
    track: AudioTrack,
    hasCustomCover: Boolean,
    hasLyrics: Boolean,
    coverBitmap: Bitmap?,
    onDismiss: () -> Unit,
    onPickCover: () -> Unit,
    onResetCover: () -> Unit,
    onAttachLyrics: () -> Unit,
    onRemoveLyrics: () -> Unit,
    onLyricsLoadError: () -> Unit,
    lyricsRefreshTrigger: Int,
    positionMsFlow: StateFlow<Long>,
    durationMs: Long,
    isPlaying: Boolean,
    onTogglePlayPause: () -> Unit,
    onSeekTo: (Long) -> Unit,
    onLyricsSynchronized: (String) -> Unit,
    onSave: (String, String, String) -> Unit,
    onResetAll: () -> Unit,
) {
    var title by remember(track.id) { mutableStateOf(track.title) }
    var artist by remember(track.id) { mutableStateOf(track.artist) }
    var lyricsText by remember(track.id) { mutableStateOf("") }
    val context = LocalContext.current
    LaunchedEffect(track.id, lyricsRefreshTrigger) {
        try {
            lyricsText = LyricsLoader.loadRawForTrack(context, track.id)
        } catch (error: CancellationException) {
            throw error
        } catch (_: IOException) {
            onLyricsLoadError()
        }
    }
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val surfaces = LocalAppSurfaces.current
    val scope = rememberCoroutineScope()
    var showLyricsSyncOverlay by remember(track.id) { mutableStateOf(false) }
    var showExpandedLyrics by remember(track.id) { mutableStateOf(false) }

    if (showLyricsSyncOverlay) {
        LyricsSyncOverlay(
            initialRawText = lyricsText,
            positionMsFlow = positionMsFlow,
            durationMs = durationMs,
            isPlaying = isPlaying,
            onTogglePlayPause = onTogglePlayPause,
            onSeekTo = onSeekTo,
            onCancel = { showLyricsSyncOverlay = false },
            onSave = { formattedLrc ->
                lyricsText = formattedLrc
                scope.launch {
                    try {
                        LyricsLoader.saveRawForTrack(context, track.id, formattedLrc)
                        onLyricsSynchronized(formattedLrc)
                        showLyricsSyncOverlay = false
                    } catch (error: CancellationException) {
                        throw error
                    } catch (_: Exception) {
                        onLyricsLoadError()
                    }
                }
            },
        )
    } else {
        ModalBottomSheet(
            onDismissRequest = onDismiss,
            sheetState = sheetState,
            dragHandle = { MinimalSheetHandle() },
            containerColor = surfaces.surface2,
            contentColor = MaterialTheme.colorScheme.onBackground,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .imePadding()
                    .navigationBarsPadding()
                    .padding(bottom = 12.dp),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp)
                        .padding(bottom = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = stringResource(R.string.edit_track_title),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                }
                Column(
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 20.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(104.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .background(MaterialTheme.colorScheme.surfaceVariant),
                            contentAlignment = Alignment.Center,
                        ) {
                            if (coverBitmap != null) {
                                Image(
                                    bitmap = coverBitmap.asImageBitmap(),
                                    contentDescription = null,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize(),
                                )
                            } else {
                                TrackNoteGlyph(
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(44.dp),
                                )
                            }
                        }
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            TonalActionButton(
                                label = stringResource(R.string.edit_track_cover_pick),
                                onClick = onPickCover,
                                modifier = Modifier.fillMaxWidth(),
                            )
                            if (hasCustomCover) {
                                TonalActionButton(
                                    label = stringResource(R.string.edit_track_cover_reset),
                                    onClick = onResetCover,
                                    modifier = Modifier.fillMaxWidth(),
                                )
                            }
                        }
                    }
                    Spacer(Modifier.height(16.dp))
                    OutlinedTextField(
                        value = title,
                        onValueChange = { title = it },
                        label = { Text(stringResource(R.string.edit_track_name_label)) },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        colors = appFieldColors(),
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Spacer(Modifier.height(10.dp))
                    OutlinedTextField(
                        value = artist,
                        onValueChange = { artist = it },
                        label = { Text(stringResource(R.string.edit_track_artist_label)) },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        colors = appFieldColors(),
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Spacer(Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(top = 4.dp, bottom = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = stringResource(R.string.edit_track_lyrics_label),
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        TextButton(onClick = { showExpandedLyrics = true }) {
                            Icon(AppIcons.Expand, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Развернуть")
                        }
                    }
                    OutlinedTextField(
                        value = lyricsText,
                        onValueChange = { lyricsText = it },
                        placeholder = { Text(stringResource(R.string.edit_track_lyrics_hint)) },
                        singleLine = false,
                        minLines = 3,
                        maxLines = 6,
                        shape = RoundedCornerShape(14.dp),
                        colors = appFieldColors(),
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        TonalActionButton(
                            label = stringResource(R.string.lyrics_attach),
                            onClick = onAttachLyrics,
                            modifier = Modifier.weight(1f).height(40.dp),
                        )
                        TonalActionButton(
                            label = stringResource(R.string.lyrics_sync_button),
                            onClick = { showLyricsSyncOverlay = true },
                            enabled = lyricsText.isNotBlank(),
                            modifier = Modifier.weight(1f).height(40.dp),
                        )
                    }
                    if (hasLyrics || lyricsText.isNotBlank()) {
                        Box(
                            modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            TextButton(onClick = onRemoveLyrics) {
                                Text(
                                    text = stringResource(R.string.lyrics_remove),
                                    color = MaterialTheme.colorScheme.error.copy(alpha = 0.88f),
                                )
                            }
                        }
                    }
                }
                HorizontalDivider(color = surfaces.hairline)
                Surface(
                    color = surfaces.surface2,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        TextButton(
                            onClick = onResetAll,
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp),
                        ) {
                            Text(
                                stringResource(R.string.edit_track_reset_short),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                softWrap = false,
                            )
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                        TextButton(
                            onClick = onDismiss,
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                        ) {
                            Text(
                                stringResource(R.string.edit_track_cancel),
                                maxLines = 1,
                                softWrap = false,
                            )
                        }
                        Spacer(modifier = Modifier.width(6.dp))
                        Button(
                            onClick = { onSave(title, artist, lyricsText) },
                            shape = RoundedCornerShape(20.dp),
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                        ) {
                            Text(
                                stringResource(R.string.edit_track_save),
                                maxLines = 1,
                                softWrap = false,
                            )
                        }
                    }
                }
            }
        }
    }

    if (showExpandedLyrics) {
        Dialog(
            onDismissRequest = { showExpandedLyrics = false },
            properties = DialogProperties(usePlatformDefaultWidth = false),
        ) {
            Surface(
                modifier = Modifier.fillMaxSize().padding(12.dp),
                shape = RoundedCornerShape(24.dp),
                color = surfaces.surface2,
            ) {
                Column(
                    modifier = Modifier.fillMaxSize().imePadding().padding(20.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            stringResource(R.string.edit_track_lyrics_label),
                            style = MaterialTheme.typography.titleLarge,
                        )
                        TextButton(onClick = { showExpandedLyrics = false }) {
                            Text(stringResource(R.string.dialog_close))
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    OutlinedTextField(
                        value = lyricsText,
                        onValueChange = { lyricsText = it },
                        placeholder = { Text(stringResource(R.string.edit_track_lyrics_hint)) },
                        modifier = Modifier.fillMaxWidth().weight(1f),
                        shape = RoundedCornerShape(14.dp),
                        colors = appFieldColors(),
                    )
                    Spacer(Modifier.height(12.dp))
                    Button(
                        onClick = { showExpandedLyrics = false },
                        modifier = Modifier.align(Alignment.End),
                        shape = RoundedCornerShape(20.dp),
                    ) {
                        Text(stringResource(R.string.edit_track_save))
                    }
                }
            }
        }
    }
}

}

@Composable
private fun SheetProgressSection(
    positionMsFlow: StateFlow<Long>,
    durationMs: Long,
    onSeekTo: (Long) -> Unit,
    secondaryColor: Color = MaterialTheme.colorScheme.onSurfaceVariant,
    inactiveTrackColor: Color = MaterialTheme.colorScheme.outlineVariant,
) {
    val positionMs by positionMsFlow.collectAsStateWithLifecycle()
    var isDragging by remember { mutableStateOf(false) }
    var dragFraction by remember { mutableFloatStateOf(0f) }

    val displayedFraction = when {
        isDragging -> dragFraction
        durationMs > 0L -> (positionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f)
        else -> 0f
    }
    val displayedPosMs = if (isDragging && durationMs > 0L) {
        (dragFraction * durationMs).roundToLong()
    } else {
        positionMs
    }

    Column(modifier = Modifier.fillMaxWidth()) {
        ExpressiveProgressBar(
            fraction = displayedFraction,
            durationMs = durationMs,
            isDragging = isDragging,
            onDragFractionChange = { f ->
                isDragging = true
                dragFraction = f
            },
            onDragFinished = { targetMs ->
                isDragging = false
                onSeekTo(targetMs)
            },
            modifier = Modifier.fillMaxWidth(),
            inactiveTrackColor = inactiveTrackColor,
        )
        Spacer(modifier = Modifier.height(4.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = formatDuration(displayedPosMs),
                style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                color = secondaryColor,
            )
            Text(
                text = formatDuration(durationMs),
                style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                color = secondaryColor,
            )
        }
    }
}

@Composable
private fun SettingsSheetContent(
    settings: PlayerSettings,
    hasActiveTrack: Boolean,
    onSetSleepTimer: (SleepTimerPreset) -> Unit,
    onRefresh: () -> Unit,
    onExportBackup: () -> Unit,
    onImportBackup: () -> Unit,
    onToggleIncludeNonMusic: (Boolean) -> Unit,
    onToggleDynamicCoverAccent: (Boolean) -> Unit,
    onSelectThemeMode: (AppThemeMode) -> Unit,
    onSelectAccentColor: (AppAccentColor) -> Unit,
    onImportPlaylist: () -> Unit,
) {
    val sleepTimer by PlaybackRuntime.sleepTimer.collectAsStateWithLifecycle()
    val surfaces = LocalAppSurfaces.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp)
            .padding(bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Text(
            text = stringResource(R.string.settings_title),
            style = MaterialTheme.typography.titleLarge,
        )

        Text(
            text = stringResource(R.string.settings_section_appearance),
            style = MaterialTheme.typography.labelMedium,
            color = surfaces.textSecondary,
        )
        Text(
            text = stringResource(R.string.settings_theme_title),
            style = MaterialTheme.typography.bodySmall,
            color = surfaces.textSecondary,
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            SleepChip(
                stringResource(R.string.theme_system),
                settings.themeMode == AppThemeMode.SYSTEM,
                true,
                Modifier.weight(1f),
            ) { onSelectThemeMode(AppThemeMode.SYSTEM) }
            SleepChip(
                stringResource(R.string.theme_dark),
                settings.themeMode == AppThemeMode.DARK,
                true,
                Modifier.weight(1f),
            ) { onSelectThemeMode(AppThemeMode.DARK) }
            SleepChip(
                stringResource(R.string.theme_light),
                settings.themeMode == AppThemeMode.LIGHT,
                true,
                Modifier.weight(1f),
            ) { onSelectThemeMode(AppThemeMode.LIGHT) }
        }

        Text(
            text = stringResource(R.string.settings_accent_title),
            style = MaterialTheme.typography.labelMedium,
            color = surfaces.textSecondary,
        )
        val isDark = LocalIsDarkTheme.current
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            AppAccentColor.entries.forEach { accent ->
                val swatch = Color(if (isDark) accent.darkHex else accent.lightHex)
                val selected = settings.accentColor == accent
                val cdRes = when (accent) {
                    AppAccentColor.WHITE -> R.string.cd_accent_white
                    AppAccentColor.ORANGE -> R.string.cd_accent_orange
                    AppAccentColor.GREEN -> R.string.cd_accent_green
                    AppAccentColor.PURPLE -> R.string.cd_accent_purple
                    AppAccentColor.BLUE -> R.string.cd_accent_blue
                }
                val cd = stringResource(cdRes)
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .clip(CircleShape)
                        .padding(4.dp)
                        .clip(CircleShape)
                        .background(swatch)
                        .then(
                            if (selected) {
                                Modifier.border(
                                    width = 2.dp,
                                    color = MaterialTheme.colorScheme.onBackground,
                                    shape = CircleShape,
                                )
                            } else {
                                Modifier
                            },
                        )
                        .semantics { contentDescription = cd }
                        .clickable { onSelectAccentColor(accent) },
                    contentAlignment = Alignment.Center,
                ) {
                    if (selected) {
                        Icon(
                            imageVector = AppIcons.Check,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onBackground,
                            modifier = Modifier.size(16.dp),
                        )
                    }
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                Text(
                    text = stringResource(R.string.settings_cover_accent),
                    style = MaterialTheme.typography.bodyMedium,
                )
                Text(
                    text = stringResource(R.string.settings_cover_accent_hint),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Switch(
                checked = settings.dynamicCoverAccent,
                onCheckedChange = onToggleDynamicCoverAccent,
                colors = appSwitchColors(),
            )
        }

        HorizontalDivider(color = surfaces.hairline)

        Text(
            text = stringResource(R.string.settings_section_library),
            style = MaterialTheme.typography.labelMedium,
            color = surfaces.textSecondary,
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                Text(
                    text = stringResource(R.string.settings_include_non_music),
                    style = MaterialTheme.typography.bodyMedium,
                )
                Text(
                    text = stringResource(R.string.settings_include_non_music_hint),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Switch(
                checked = settings.includeNonMusicAudio,
                onCheckedChange = onToggleIncludeNonMusic,
                colors = appSwitchColors(),
            )
        }
        TonalActionButton(
            label = stringResource(R.string.settings_refresh_library),
            onClick = onRefresh,
            modifier = Modifier.fillMaxWidth().height(46.dp),
            leadingIcon = {
                Icon(
                    AppIcons.Refresh,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onBackground,
                    modifier = Modifier.size(18.dp),
                )
            },
        )
        TonalActionButton(
            label = stringResource(R.string.playlist_import_m3u8),
            onClick = onImportPlaylist,
            modifier = Modifier.fillMaxWidth().height(46.dp),
            leadingIcon = {
                Icon(
                    imageVector = AppIcons.Import,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onBackground,
                    modifier = Modifier.size(18.dp),
                )
            },
        )

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = stringResource(R.string.settings_backup_section),
                style = MaterialTheme.typography.bodySmall,
                color = surfaces.textSecondary,
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                TonalActionButton(
                    label = stringResource(R.string.backup_export_short),
                    onClick = onExportBackup,
                    modifier = Modifier.weight(1f),
                )
                TonalActionButton(
                    label = stringResource(R.string.backup_import_short),
                    onClick = onImportBackup,
                    modifier = Modifier.weight(1f),
                )
            }
        }

        HorizontalDivider(color = surfaces.hairline)

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = stringResource(R.string.sleep_timer_title),
                style = MaterialTheme.typography.labelMedium,
                color = surfaces.textSecondary,
            )
            if (!hasActiveTrack) {
                Text(
                    text = stringResource(R.string.sleep_timer_need_track),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    SleepChip(
                        label = stringResource(R.string.sleep_timer_off),
                        selected = sleepTimer.preset == SleepTimerPreset.OFF,
                        enabled = true,
                        modifier = Modifier.weight(1f),
                    ) { onSetSleepTimer(SleepTimerPreset.OFF) }
                    SleepChip(
                        label = stringResource(R.string.sleep_timer_15),
                        selected = sleepTimer.preset == SleepTimerPreset.MIN_15,
                        enabled = hasActiveTrack,
                        modifier = Modifier.weight(1f),
                    ) { onSetSleepTimer(SleepTimerPreset.MIN_15) }
                    SleepChip(
                        label = stringResource(R.string.sleep_timer_30),
                        selected = sleepTimer.preset == SleepTimerPreset.MIN_30,
                        enabled = hasActiveTrack,
                        modifier = Modifier.weight(1f),
                    ) { onSetSleepTimer(SleepTimerPreset.MIN_30) }
                    SleepChip(
                        label = stringResource(R.string.sleep_timer_45),
                        selected = sleepTimer.preset == SleepTimerPreset.MIN_45,
                        enabled = hasActiveTrack,
                        modifier = Modifier.weight(1f),
                    ) { onSetSleepTimer(SleepTimerPreset.MIN_45) }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    SleepChip(
                        label = stringResource(R.string.sleep_timer_60),
                        selected = sleepTimer.preset == SleepTimerPreset.MIN_60,
                        enabled = hasActiveTrack,
                        modifier = Modifier.weight(1f),
                    ) { onSetSleepTimer(SleepTimerPreset.MIN_60) }
                    SleepChip(
                        label = stringResource(R.string.sleep_timer_end_of_track),
                        selected = sleepTimer.preset == SleepTimerPreset.END_OF_TRACK,
                        enabled = hasActiveTrack,
                        modifier = Modifier.weight(1.6f),
                    ) { onSetSleepTimer(SleepTimerPreset.END_OF_TRACK) }
                }
            }
        }
    }
}

@Composable
private fun SleepChip(
    label: String,
    selected: Boolean,
    enabled: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val surfaces = LocalAppSurfaces.current
    val haptic = LocalHapticFeedback.current
    val interaction = remember { MutableInteractionSource() }
    val scale = rememberPressScale(interaction, pressedScale = 0.93f)
    val bg by animateColorAsState(
        targetValue = if (selected) MaterialTheme.colorScheme.primary else surfaces.surface1,
        animationSpec = tween(200),
        label = "chipBg",
    )
    val fg by animateColorAsState(
        targetValue = when {
            selected -> MaterialTheme.colorScheme.onPrimary
            enabled -> MaterialTheme.colorScheme.onBackground
            else -> surfaces.textSecondary.copy(alpha = 0.5f)
        },
        animationSpec = tween(200),
        label = "chipFg",
    )
    val shape = RoundedCornerShape(12.dp)

    Box(
        modifier = modifier
            .height(38.dp)
            .graphicsLayer { scaleX = scale; scaleY = scale }
            .clip(shape)
            .background(bg)
            .clickable(
                enabled = enabled,
                interactionSource = interaction,
                indication = LocalIndication.current,
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onClick()
                },
            )
            .padding(horizontal = 6.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = fg,
            maxLines = 1,
            softWrap = false,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun EmptyActionCard(
    title: String,
    body: String,
    primaryLabel: String? = null,
    onPrimaryClick: (() -> Unit)? = null,
    secondaryLabel: String? = null,
    onSecondaryClick: (() -> Unit)? = null,
    iconRes: Int = R.drawable.ic_tracks,
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(start = 24.dp, end = 24.dp, top = 12.dp, bottom = 120.dp),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Icon(
                painter = painterResource(iconRes),
                contentDescription = null,
                tint = LocalAppSurfaces.current.textSecondary,
                modifier = Modifier.size(48.dp),
            )
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onBackground,
                textAlign = TextAlign.Center,
            )
            Text(
                text = body,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
            if ((primaryLabel != null && onPrimaryClick != null) || (secondaryLabel != null && onSecondaryClick != null)) {
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (primaryLabel != null && onPrimaryClick != null) {
                        Button(onClick = onPrimaryClick, shape = ActionButtonShape) {
                            Text(primaryLabel)
                        }
                    }
                    if (secondaryLabel != null && onSecondaryClick != null) {
                        OutlinedButton(
                            onClick = onSecondaryClick,
                            shape = ActionButtonShape,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        ) {
                            Text(secondaryLabel)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun EmptyStateCard(
    title: String,
    body: String,
    modifier: Modifier = Modifier,
    iconRes: Int = R.drawable.ic_playlists,
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .padding(start = 24.dp, end = 24.dp, top = 12.dp, bottom = 120.dp),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Icon(
                painter = painterResource(iconRes),
                contentDescription = null,
                tint = LocalAppSurfaces.current.textSecondary,
                modifier = Modifier.size(48.dp),
            )
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onBackground,
                textAlign = TextAlign.Center,
            )
            Text(
                text = body,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
        }
    }
}

@Composable
private fun CompactBanner(text: String, isError: Boolean, onDismiss: (() -> Unit)?) {
    Surface(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
        shape = BannerShape,
        color = MaterialTheme.colorScheme.surfaceVariant,
        border = BorderStroke(
            1.dp,
            if (isError) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.outlineVariant,
        ),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = text,
                style = MaterialTheme.typography.bodySmall,
                color = if (isError) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.weight(1f),
            )
            if (onDismiss != null) {
                IconButton(onClick = onDismiss, modifier = Modifier.size(24.dp)) {
                    Icon(
                        imageVector = AppIcons.Close,
                        contentDescription = stringResource(R.string.dialog_close),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(14.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun CenterLoading() {
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        CircularProgressIndicator(
            modifier = Modifier.size(28.dp),
            strokeWidth = 2.dp,
            color = MaterialTheme.colorScheme.primary,
        )
    }
}

@Composable
private fun playbackModeLabel(mode: PlaybackMode): String = when (mode) {
    PlaybackMode.REPEAT_QUEUE -> stringResource(R.string.mode_repeat_queue)
    PlaybackMode.REPEAT_ONE -> stringResource(R.string.mode_repeat_one)
    PlaybackMode.SHUFFLE_ONCE -> stringResource(R.string.mode_shuffle_once)
    PlaybackMode.QUEUE_ONCE -> stringResource(R.string.mode_queue_once)
}

@Composable
private fun sortFieldLabel(field: SortField): String = when (field) {
    SortField.NONE -> stringResource(R.string.sort_reset)
    SortField.TITLE -> stringResource(R.string.sort_title)
    SortField.ARTIST -> stringResource(R.string.sort_artist)
    SortField.DURATION -> stringResource(R.string.sort_duration)
    SortField.DATE_ADDED -> stringResource(R.string.sort_date)
    SortField.TRACK_COUNT -> stringResource(R.string.sort_track_count)
}

private fun formatDuration(ms: Long): String {
    if (ms <= 0L) return "0:00"
    val totalSeconds = ms / 1000L
    val hours = totalSeconds / 3600L
    val minutes = (totalSeconds % 3600L) / 60L
    val seconds = totalSeconds % 60L
    return if (hours > 0L) {
        String.format(Locale.ROOT, "%d:%02d:%02d", hours, minutes, seconds)
    } else {
        String.format(Locale.ROOT, "%d:%02d", minutes, seconds)
    }
}

private fun formatPlaybackSpeed(speed: Float): String =
    "${speed.toString().removeSuffix(".0")}×"

private fun formatTotalDuration(ms: Long): String {
    if (ms <= 0L) return "0 сек"
    if (ms < 60_000L) return "< 1 мин"
    val totalSeconds = ms / 1000L
    val hours = totalSeconds / 3600L
    val minutes = (totalSeconds % 3600L) / 60L
    val seconds = totalSeconds % 60L
    return when {
        hours > 0L -> "$hours ч $minutes мин"
        minutes > 0L -> "$minutes мин $seconds сек"
        else -> "$seconds сек"
    }
}
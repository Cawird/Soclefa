package com.example.localmusicplayer.ui

import androidx.activity.compose.BackHandler
import android.graphics.Bitmap
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.PointerInputChange
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.example.localmusicplayer.R
import com.example.localmusicplayer.data.AlbumArtLoader
import com.example.localmusicplayer.data.TrackOverride
import com.example.localmusicplayer.model.AudioTrack
import com.example.localmusicplayer.model.Playlist
import com.example.localmusicplayer.model.PlaylistTrackRef
import com.example.localmusicplayer.model.SortDirection
import com.example.localmusicplayer.model.SortField
import com.example.localmusicplayer.model.SortSpec
import com.example.localmusicplayer.ui.icons.AppIcons
import com.example.localmusicplayer.ui.icons.DotsMenuGlyph
import com.example.localmusicplayer.ui.theme.LocalAppSurfaces
import java.util.Locale

private val PlaylistShape = RoundedCornerShape(12.dp)

@Composable
fun PlaylistsTabContent(
    playlists: List<Playlist>,
    selectedPlaylistId: String?,
    allLibraryTracks: List<AudioTrack>,
    trackOverrides: Map<String, TrackOverride>,
    activeTrackId: String?,
    isPlaying: Boolean,
    hasMiniPlayer: Boolean,
    bottomContentPadding: PaddingValues,
    searchQuery: String,
    showCreateRequest: Boolean,
    pickerRequestId: String?,
    listSort: SortSpec,
    detailSort: SortSpec,
    favoriteTrackIds: Set<String>,
    onCreateRequestHandled: () -> Unit,
    onPickerRequestHandled: () -> Unit,
    onSelectPlaylist: (String?) -> Unit,
    onCreatePlaylist: (String) -> Unit,
    onRenamePlaylist: (String, String) -> Unit,
    onDeletePlaylist: (String) -> Unit,
    onSavePlaylistItems: (String, List<PlaylistTrackRef>) -> Unit,
    onRemoveTrackFromPlaylist: (String, String) -> Unit,
    onPlayFromPlaylist: (List<AudioTrack>, AudioTrack) -> Unit,
    onToggleFavorite: (String) -> Unit,
    onExportPlaylist: (Playlist) -> Unit,
) {
    val selected = playlists.firstOrNull { it.id == selectedPlaylistId }
    var showCreate by remember { mutableStateOf(false) }
    var renameTarget by remember { mutableStateOf<Playlist?>(null) }
    var deleteTarget by remember { mutableStateOf<Playlist?>(null) }
    var pickerTarget by remember { mutableStateOf<Playlist?>(null) }
    val trackNotePainter = painterResource(R.drawable.ic_tracks)
    var selectedForDelete by remember(selectedPlaylistId) { mutableStateOf<Set<String>>(emptySet()) }
    val playlistsListState = rememberLazyListState()
    val playlistDetailListState = rememberLazyListState()
    LaunchedEffect(selectedPlaylistId) {
        if (selectedPlaylistId != null) playlistDetailListState.scrollToItem(0)
    }
    val libraryById = remember(allLibraryTracks) { allLibraryTracks.associateBy { it.id } }

    LaunchedEffect(showCreateRequest) {
        if (showCreateRequest) {
            renameTarget = null
            showCreate = true
            onCreateRequestHandled()
        }
    }
    LaunchedEffect(pickerRequestId) {
        if (pickerRequestId != null) {
            pickerTarget = playlists.firstOrNull { it.id == pickerRequestId }
            onPickerRequestHandled()
        }
    }

    val selectionMode = selectedForDelete.isNotEmpty()
    var reorderedItems by remember(selected?.id, selected?.items) {
        mutableStateOf(selected?.items.orEmpty())
    }
    var draggedTrackId by remember { mutableStateOf<String?>(null) }
    var dragOffsetY by remember { mutableFloatStateOf(0f) }
    val rowHeightPx = with(LocalDensity.current) { 66.dp.toPx() }
    val haptic = LocalHapticFeedback.current
    val canReorder = selected != null &&
        !selectionMode &&
        detailSort.field == SortField.NONE &&
        searchQuery.isBlank()

    BackHandler(enabled = selectionMode) { selectedForDelete = emptySet() }
    BackHandler(enabled = selected != null && !selectionMode) { onSelectPlaylist(null) }

    AnimatedContent(
        targetState = selected,
        contentKey = { it?.id ?: "__list__" },
        transitionSpec = {
            val openingDetail = targetState != null && initialState == null
            (fadeIn(tween(210, easing = FastOutSlowInEasing)) +
                slideInHorizontally(
                    animationSpec = tween(250, easing = FastOutSlowInEasing),
                    initialOffsetX = { w -> if (openingDetail) w / 10 else -w / 10 },
                )) togetherWith
                (fadeOut(tween(150, easing = FastOutSlowInEasing)) +
                    slideOutHorizontally(
                        animationSpec = tween(210, easing = FastOutSlowInEasing),
                        targetOffsetX = { w -> if (openingDetail) -w / 12 else w / 12 },
                    ))
        },
        modifier = Modifier.fillMaxSize(),
        label = "playlistListDetail",
    ) { targetSelected ->
        if (targetSelected == null) {
        val query = searchQuery.trim().lowercase(Locale.ROOT)
        val visible = remember(playlists, query, listSort) {
            val filtered = if (query.isEmpty()) {
                playlists
            } else {
                playlists.filter { it.name.lowercase(Locale.ROOT).contains(query) }
            }
            val sorted = when (listSort.field) {
                SortField.NONE -> filtered
                SortField.TITLE -> filtered.sortedBy { it.name.lowercase(Locale.ROOT) }
                SortField.TRACK_COUNT -> filtered.sortedBy { it.items.size }
                SortField.DURATION -> filtered.sortedBy { playlist -> playlist.items.sumOf { it.durationMs } }
                SortField.DATE_ADDED -> filtered.sortedBy { it.createdAtMillis }
                else -> filtered
            }
            if (listSort.direction == SortDirection.DESC && listSort.field != SortField.NONE) {
                sorted.reversed()
            } else {
                sorted
            }
        }
        Column(modifier = Modifier.fillMaxSize()) {
            AnimatedVisibility(visible = showCreate) {
                Column {
                    InlinePlaylistInputBar(
                        initialText = "",
                        placeholder = stringResource(R.string.playlist_name_hint),
                        onConfirm = {
                            showCreate = false
                            onCreatePlaylist(it)
                        },
                        onCancel = { showCreate = false },
                    )
                    Spacer(Modifier.height(10.dp))
                }
            }
            renameTarget?.let { target ->
                Column {
                    InlinePlaylistInputBar(
                        initialText = target.name,
                        placeholder = stringResource(R.string.playlist_name_hint),
                        onConfirm = {
                            renameTarget = null
                            onRenamePlaylist(target.id, it)
                        },
                        onCancel = { renameTarget = null },
                    )
                    Spacer(Modifier.height(10.dp))
                }
            }
            if (visible.isEmpty()) {
                EmptyStateCard(
                    title = stringResource(R.string.playlist_empty_title),
                    body = stringResource(R.string.playlist_empty_hint),
                )
            } else {
                Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                    LazyColumn(
                        state = playlistsListState,
                        modifier = Modifier.fillMaxSize().padding(horizontal = 8.dp),
                        contentPadding = bottomContentPadding,
                    ) {
                        items(
                            items = visible,
                            key = { it.id },
                            contentType = { "playlist" },
                        ) { playlist ->
                            Box(
                                modifier = Modifier.animateItem(
                                    placementSpec = spring(stiffness = Spring.StiffnessMediumLow),
                                ),
                            ) {
                                PlaylistRow(
                                    playlist = playlist,
                                    libraryById = libraryById,
                                    trackOverrides = trackOverrides,
                                    onOpen = { onSelectPlaylist(playlist.id) },
                                    onAdd = { pickerTarget = playlist },
                                    onRename = {
                                        showCreate = false
                                        renameTarget = playlist
                                    },
                                    onDelete = { deleteTarget = playlist },
                                    onExport = { onExportPlaylist(playlist) },
                                )
                            }
                        }
                    }
                    TopScrollFade(
                        listState = playlistsListState,
                        modifier = Modifier.align(Alignment.TopCenter),
                    )
                }
            }
        }
    } else {
        val query = searchQuery.trim().lowercase(Locale.ROOT)
        val sourceItems = if (canReorder) reorderedItems else targetSelected.items
        val entries = remember(sourceItems, libraryById, query, detailSort) {
            val base = sourceItems.mapNotNull { ref ->
                val track = libraryById[ref.trackId]
                val title = track?.title ?: ref.title
                val artist = track?.artist ?: ref.artist
                if (
                    query.isEmpty() ||
                    title.lowercase(Locale.ROOT).contains(query) ||
                    artist.lowercase(Locale.ROOT).contains(query)
                ) {
                    ref to track
                } else {
                    null
                }
            }
            val sorted = when (detailSort.field) {
                SortField.NONE -> base
                SortField.TITLE -> base.sortedBy { (it.second?.title ?: it.first.title).lowercase(Locale.ROOT) }
                SortField.ARTIST -> base.sortedBy { (it.second?.artist ?: it.first.artist).lowercase(Locale.ROOT) }
                SortField.DURATION -> base.sortedBy { it.second?.durationMs ?: it.first.durationMs }
                SortField.DATE_ADDED -> base.sortedBy { it.second?.dateAddedSec ?: 0L }
                else -> base
            }
            if (detailSort.direction == SortDirection.DESC && detailSort.field != SortField.NONE) {
                sorted.reversed()
            } else {
                sorted
            }
        }
        val queue = remember(entries) { entries.mapNotNull { it.second } }

        Column(modifier = Modifier.fillMaxSize()) {
            Spacer(Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth().height(44.dp).padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (selectionMode) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .clickable { selectedForDelete = emptySet() },
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = AppIcons.Close,
                            contentDescription = stringResource(R.string.dialog_close),
                            tint = MaterialTheme.colorScheme.onBackground,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                    Spacer(Modifier.width(4.dp))
                    Text(
                        stringResource(R.string.playlist_selected_count, selectedForDelete.size),
                        modifier = Modifier.weight(1f),
                        style = MaterialTheme.typography.bodySmall,
                    )
                    TextButton(
                        onClick = {
                            selectedForDelete = if (selectedForDelete.size == entries.size) {
                                emptySet()
                            } else {
                                entries.map { it.first.trackId }.toSet()
                            }
                        },
                    ) { Text(stringResource(R.string.playlist_select_all)) }
                    TextButton(
                        onClick = {
                            val remaining = targetSelected.items.filterNot { it.trackId in selectedForDelete }
                            onSavePlaylistItems(targetSelected.id, remaining)
                            selectedForDelete = emptySet()
                        },
                    ) {
                        Text(
                            stringResource(R.string.playlist_delete_selected, selectedForDelete.size),
                            color = MaterialTheme.colorScheme.error,
                        )
                    }
                } else {
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(PlaylistShape)
                            .background(LocalAppSurfaces.current.surface1, PlaylistShape)
                            .clickable { onSelectPlaylist(null) },
                        contentAlignment = Alignment.Center,
                    ) {
                        BackArrowGlyph(MaterialTheme.colorScheme.onBackground, Modifier.size(22.dp))
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(
                            targetSelected.name,
                            style = MaterialTheme.typography.titleMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        val count = targetSelected.items.size
                        Text(
                            pluralStringResource(R.plurals.tracks_count, count, count),
                            style = MaterialTheme.typography.bodySmall,
                        )
                    }
                }
            }
            Spacer(Modifier.height(8.dp))
            if (entries.isEmpty()) {
                Box(
                    Modifier
                        .fillMaxSize()
                        .padding(horizontal = 16.dp)
                        .padding(bottom = if (hasMiniPlayer) 96.dp else 0.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            stringResource(R.string.playlist_no_tracks),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                        )
                        Spacer(Modifier.height(12.dp))
                        OutlinedButton(onClick = { pickerTarget = targetSelected }) {
                            Text(stringResource(R.string.playlist_add_tracks))
                        }
                    }
                }
            } else {
                Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                    LazyColumn(
                        state = playlistDetailListState,
                        modifier = Modifier.fillMaxSize().padding(horizontal = 8.dp),
                        contentPadding = bottomContentPadding,
                    ) {
                        items(
                            items = entries,
                            key = { it.first.trackId },
                            contentType = { "playlist_track" },
                        ) { (ref, track) ->
                            PlaylistTrackRow(
                                ref = ref,
                                track = track,
                                coverVersion = trackOverrides[track?.id ?: ref.trackId]?.coverVersion ?: 0L,
                                trackNotePainter = trackNotePainter,
                                isActive = track?.id == activeTrackId,
                                isPlaying = isPlaying,
                                selectionMode = selectionMode,
                                selected = ref.trackId in selectedForDelete,
                                onPlay = { track?.let { onPlayFromPlaylist(queue, it) } },
                                onRemove = { onRemoveTrackFromPlaylist(targetSelected.id, ref.trackId) },
                                onToggleSelection = {
                                    selectedForDelete = if (ref.trackId in selectedForDelete) {
                                        selectedForDelete - ref.trackId
                                    } else {
                                        selectedForDelete + ref.trackId
                                    }
                                },
                                isFavorite = ref.trackId in favoriteTrackIds,
                                onToggleFavorite = onToggleFavorite,
                                canReorder = canReorder,
                                isDragged = draggedTrackId == ref.trackId,
                                dragOffsetY = dragOffsetY,
                                onDragStart = {
                                    draggedTrackId = ref.trackId
                                    dragOffsetY = 0f
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                },
                                onDragCancel = {
                                    reorderedItems = targetSelected.items
                                    draggedTrackId = null
                                    dragOffsetY = 0f
                                },
                                onDragEnd = {
                                    if (draggedTrackId != null && reorderedItems != targetSelected.items) {
                                        onSavePlaylistItems(targetSelected.id, reorderedItems)
                                    }
                                    draggedTrackId = null
                                    dragOffsetY = 0f
                                },
                                onDrag = { change, amount ->
                                    change.consume()
                                    dragOffsetY += amount.y
                                    val currentIndex = reorderedItems.indexOfFirst {
                                        it.trackId == draggedTrackId
                                    }
                                    if (currentIndex >= 0) {
                                        val targetIndex = when {
                                            dragOffsetY >= rowHeightPx && currentIndex < reorderedItems.lastIndex ->
                                                currentIndex + 1
                                            dragOffsetY <= -rowHeightPx && currentIndex > 0 ->
                                                currentIndex - 1
                                            else -> currentIndex
                                        }
                                        if (targetIndex != currentIndex) {
                                            reorderedItems = reorderedItems.toMutableList().apply {
                                                add(targetIndex, removeAt(currentIndex))
                                            }
                                            dragOffsetY -= (targetIndex - currentIndex) * rowHeightPx
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        }
                                    }
                                },
                            )
                        }
                    }
                    TopScrollFade(
                        listState = playlistDetailListState,
                        modifier = Modifier.align(Alignment.TopCenter),
                    )
                }
            }
        }
        }
    }

    deleteTarget?.let { target ->
        AlertDialog(
            onDismissRequest = { deleteTarget = null },
            title = { Text(stringResource(R.string.playlist_delete)) },
            text = { Text(stringResource(R.string.playlist_delete_confirm, target.name)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        deleteTarget = null
                        if (selectedPlaylistId == target.id) onSelectPlaylist(null)
                        onDeletePlaylist(target.id)
                    },
                ) { Text(stringResource(R.string.playlist_delete)) }
            },
            dismissButton = {
                TextButton(onClick = { deleteTarget = null }) {
                    Text(stringResource(R.string.playlist_cancel))
                }
            },
        )
    }

    pickerTarget?.let { target ->
        PlaylistPickerDialog(
            playlist = target,
            tracks = allLibraryTracks,
            trackOverrides = trackOverrides,
            onDismiss = { pickerTarget = null },
            onSave = { refs ->
                onSavePlaylistItems(target.id, refs)
                pickerTarget = null
            },
        )
    }
}

@Composable
fun AddTrackToPlaylistDialog(
    track: AudioTrack,
    playlists: List<Playlist>,
    onDismiss: () -> Unit,
    onSelectPlaylist: (Playlist) -> Unit,
    onCreateAndAdd: (String) -> Unit,
) {
    var creating by remember { mutableStateOf(false) }
    var name by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(track.title, maxLines = 1, overflow = TextOverflow.Ellipsis) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (creating) {
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        label = { Text(stringResource(R.string.playlist_name_hint)) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                } else {
                    LazyColumn(Modifier.heightIn(max = 260.dp)) {
                        items(playlists, key = { it.id }) { playlist ->
                            Row(
                                Modifier
                                    .fillMaxWidth()
                                    .clickable { onSelectPlaylist(playlist) }
                                    .padding(vertical = 12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text(playlist.name, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                val count = playlist.items.size
                                Text(
                                    pluralStringResource(R.plurals.tracks_count, count, count),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            HorizontalDivider()
                        }
                    }
                    OutlinedButton(onClick = { creating = true }, modifier = Modifier.fillMaxWidth()) {
                        Icon(
                            painter = painterResource(R.drawable.ic_playlist_add),
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onBackground,
                            modifier = Modifier.size(14.dp),
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(stringResource(R.string.playlist_new))
                    }
                }
            }
        },
        confirmButton = {
            if (creating) {
                TextButton(enabled = name.isNotBlank(), onClick = { onCreateAndAdd(name.trim()) }) {
                    Text(stringResource(R.string.playlist_create))
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.playlist_cancel))
            }
        },
    )
}

@Composable
private fun PlaylistRow(
    playlist: Playlist,
    libraryById: Map<String, AudioTrack>,
    trackOverrides: Map<String, TrackOverride>,
    onOpen: () -> Unit,
    onAdd: () -> Unit,
    onRename: () -> Unit,
    onDelete: () -> Unit,
    onExport: () -> Unit,
) {
    var menu by remember { mutableStateOf(false) }
    Row(
        Modifier
            .fillMaxWidth()
            .height(76.dp)
            .clip(RoundedCornerShape(18.dp))
            .combinedClickable(onClick = onOpen)
            .padding(horizontal = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        PlaylistCoverBox(
            playlist = playlist,
            libraryById = libraryById,
            trackOverrides = trackOverrides,
        )
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(
                playlist.name,
                style = MaterialTheme.typography.titleMedium,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            val count = playlist.items.size
            Text(
                pluralStringResource(R.plurals.tracks_count, count, count),
                style = MaterialTheme.typography.bodySmall,
            )
        }
        Box {
            Box(
                Modifier.size(40.dp).clickable { menu = true },
                contentAlignment = Alignment.Center,
            ) {
                DotsMenuGlyph(MaterialTheme.colorScheme.onSurfaceVariant, Modifier.size(20.dp))
            }
            DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.playlist_add_tracks)) },
                    onClick = { menu = false; onAdd() },
                )
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.playlist_export_m3u8)) },
                    onClick = { menu = false; onExport() },
                )
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.playlist_rename)) },
                    onClick = { menu = false; onRename() },
                )
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.playlist_delete)) },
                    onClick = { menu = false; onDelete() },
                )
            }
        }
    }
}

@Composable
private fun PlaylistCoverBox(
    playlist: Playlist,
    libraryById: Map<String, AudioTrack>,
    trackOverrides: Map<String, TrackOverride>,
) {
    val context = LocalContext.current
    val tracks = remember(playlist.items, libraryById) {
        playlist.items.take(4).mapNotNull { libraryById[it.trackId] }
    }
    var bitmaps by remember(playlist.id, playlist.items, trackOverrides) {
        mutableStateOf<Map<String, Bitmap?>>(tracks.associate { track ->
            track.id to AlbumArtLoader.getCached(track.id)
        })
    }
    LaunchedEffect(playlist.id, tracks, trackOverrides) {
        tracks.forEach { track ->
            if (bitmaps[track.id] == null && !AlbumArtLoader.hasNoArt(track.id)) {
                val bitmap = AlbumArtLoader.load(context, track.id, track.uri, track.isFromSaf)
                if (bitmap != null) bitmaps = bitmaps + (track.id to bitmap)
            }
        }
    }
    Box(
        Modifier.size(48.dp).clip(PlaylistShape).background(MaterialTheme.colorScheme.surfaceVariant),
        contentAlignment = Alignment.Center,
    ) {
        if (tracks.isEmpty() || tracks.none { bitmaps[it.id] != null }) {
            Icon(
                painter = painterResource(R.drawable.ic_playlists),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(24.dp),
            )
        } else {
            Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(1.dp)) {
                tracks.chunked(2).forEach { rowTracks ->
                    Row(Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(1.dp)) {
                        rowTracks.forEach { track ->
                            Box(Modifier.weight(1f).fillMaxHeight()) {
                                bitmaps[track.id]?.let { bitmap ->
                                    Image(
                                        bitmap = bitmap.asImageBitmap(),
                                        contentDescription = null,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize(),
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun BackArrowGlyph(color: Color, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val stroke = 2.1f * density
        val cy = size.height / 2f
        val left = size.width * 0.18f
        val right = size.width * 0.82f
        val wingX = size.width * 0.44f
        val wingOffset = size.height * 0.26f
        drawLine(color, Offset(left, cy), Offset(right, cy), stroke, StrokeCap.Round)
        drawLine(color, Offset(wingX, cy - wingOffset), Offset(left, cy), stroke, StrokeCap.Round)
        drawLine(color, Offset(wingX, cy + wingOffset), Offset(left, cy), stroke, StrokeCap.Round)
    }
}

@Composable
private fun PlaylistTrackRow(
    ref: PlaylistTrackRef,
    track: AudioTrack?,
    coverVersion: Long,
    trackNotePainter: Painter,
    isActive: Boolean,
    isPlaying: Boolean,
    selectionMode: Boolean,
    selected: Boolean,
    onPlay: () -> Unit,
    onRemove: () -> Unit,
    onToggleSelection: () -> Unit,
    isFavorite: Boolean,
    onToggleFavorite: (String) -> Unit,
    canReorder: Boolean,
    isDragged: Boolean,
    dragOffsetY: Float,
    onDragStart: () -> Unit,
    onDragCancel: () -> Unit,
    onDragEnd: () -> Unit,
    onDrag: (PointerInputChange, Offset) -> Unit,
) {
    var menu by remember { mutableStateOf(false) }
    val missing = track == null
    val dragDescription = stringResource(R.string.cd_drag_reorder)
    val haptic = LocalHapticFeedback.current
    val surfaces = LocalAppSurfaces.current
    val rowBackground by animateColorAsState(
        targetValue = when {
            isDragged -> surfaces.surface2
            isActive && !missing -> MaterialTheme.colorScheme.primary.copy(alpha = 0.08f)
            else -> Color.Transparent
        },
        label = "playlistRowBg",
    )
    val durationMs = track?.durationMs ?: ref.durationMs

    Row(
        Modifier
            .fillMaxWidth()
            .height(66.dp)
            .zIndex(if (isDragged) 1f else 0f)
            .graphicsLayer {
                translationY = if (isDragged) dragOffsetY else 0f
                val scale = if (isDragged) 1.02f else 1f
                scaleX = scale
                scaleY = scale
            }
            .clip(RoundedCornerShape(18.dp))
            .background(rowBackground)
            .combinedClickable(
                enabled = !missing || selectionMode,
                onClick = { if (selectionMode) onToggleSelection() else onPlay() },
                onLongClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    onToggleSelection()
                },
            )
            .padding(horizontal = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (selectionMode) {
            Checkbox(
                checked = selected,
                onCheckedChange = { onToggleSelection() },
                colors = CheckboxDefaults.colors(
                    checkedColor = MaterialTheme.colorScheme.primary,
                    checkmarkColor = MaterialTheme.colorScheme.onPrimary,
                    uncheckedColor = MaterialTheme.colorScheme.outlineVariant,
                ),
            )
            Spacer(Modifier.width(8.dp))
        }
        Box(
            Modifier
                .size(48.dp)
                .semantics {
                    if (canReorder) contentDescription = dragDescription
                }
                .pointerInput(ref.trackId, canReorder) {
                    if (!canReorder) return@pointerInput
                    detectDragGesturesAfterLongPress(
                        onDragStart = { onDragStart() },
                        onDragCancel = onDragCancel,
                        onDragEnd = onDragEnd,
                        onDrag = onDrag,
                    )
                },
        ) {
            TrackArtworkBox(
                trackId = track?.id,
                uri = track?.uri,
                isFromSaf = track?.isFromSaf ?: false,
                isActive = isActive,
                isPlaying = isPlaying,
                isUnavailable = missing,
                coverVersion = coverVersion,
                size = 48.dp,
                fallbackPainter = trackNotePainter,
                showActiveOverlay = true,
            )
        }
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(
                track?.title ?: ref.title,
                style = MaterialTheme.typography.bodyLarge.copy(
                    fontWeight = if (isActive && !missing) FontWeight.SemiBold else FontWeight.Normal,
                ),
                color = when {
                    missing -> MaterialTheme.colorScheme.error
                    isActive -> MaterialTheme.colorScheme.primary
                    else -> MaterialTheme.colorScheme.onBackground
                },
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                track?.artist ?: stringResource(R.string.playlist_missing_track),
                style = MaterialTheme.typography.bodySmall,
                color = if (missing) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        if (isFavorite) {
            Icon(
                painter = painterResource(R.drawable.ic_heart_filled),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(12.dp),
            )
            Spacer(Modifier.width(6.dp))
        }
        Text(
            text = if (durationMs > 0L) formatTrackDuration(durationMs) else "—",
            style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(start = 8.dp, end = 2.dp),
        )
        Box {
            Box(
                Modifier.size(32.dp).clickable { menu = true },
                contentAlignment = Alignment.Center,
            ) {
                DotsMenuGlyph(MaterialTheme.colorScheme.onSurfaceVariant, Modifier.size(20.dp))
            }
            DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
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
                        menu = false
                        onToggleFavorite(ref.trackId)
                    },
                )
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.playlist_remove_track)) },
                    onClick = { menu = false; onRemove() },
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PlaylistPickerDialog(
    playlist: Playlist,
    tracks: List<AudioTrack>,
    trackOverrides: Map<String, TrackOverride>,
    onDismiss: () -> Unit,
    onSave: (List<PlaylistTrackRef>) -> Unit,
) {
    var filter by remember { mutableStateOf("") }
    var checked by remember(playlist.id) { mutableStateOf(emptySet<String>()) }
    val existingIds = remember(playlist.items) { playlist.items.map { it.trackId }.toSet() }
    val availableTracks = remember(tracks, existingIds) {
        tracks.filter { it.id !in existingIds }
    }
    val filtered = remember(availableTracks, filter) {
        val q = filter.trim().lowercase(Locale.ROOT)
        if (q.isEmpty()) {
            availableTracks
        } else {
            availableTracks.filter {
                it.title.lowercase(Locale.ROOT).contains(q) ||
                    it.artist.lowercase(Locale.ROOT).contains(q)
            }
        }
    }
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val sheetColor = LocalAppSurfaces.current.surface2

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        dragHandle = { MinimalSheetHandle() },
        containerColor = sheetColor,
        contentColor = MaterialTheme.colorScheme.onBackground,
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
                Text(
                    playlist.name,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onBackground,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(12.dp))
                val searchShape = RoundedCornerShape(10.dp)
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
                        stringResource(R.string.playlist_all_added),
                        modifier = Modifier.fillMaxWidth().padding(vertical = 20.dp),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f, fill = false)
                            .heightIn(max = 380.dp)
                            .padding(horizontal = 8.dp),
                        contentPadding = PaddingValues(bottom = 8.dp),
                    ) {
                        items(filtered, key = { it.id }) { track ->
                            val selected = track.id in checked
                            Row(
                                Modifier
                                    .fillMaxWidth()
                                    .height(60.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable {
                                        checked = if (selected) checked - track.id else checked + track.id
                                    }
                                    .padding(horizontal = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Checkbox(
                                    checked = selected,
                                    onCheckedChange = {
                                        checked = if (selected) checked - track.id else checked + track.id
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
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
            Surface(
                color = sheetColor,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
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
                        enabled = checked.isNotEmpty(),
                        colors = ButtonDefaults.textButtonColors(
                            contentColor = MaterialTheme.colorScheme.primary,
                            disabledContentColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                        ),
                        onClick = {
                            val added = availableTracks.filter { it.id in checked }.map {
                                PlaylistTrackRef(it.id, it.title, it.artist, it.durationMs)
                            }
                            onSave(playlist.items + added)
                        },
                    ) { Text(stringResource(R.string.playlist_add_selected, checked.size)) }
                }
            }
        }
    }
}

@Composable
fun InlinePlaylistInputBar(
    initialText: String,
    placeholder: String,
    onConfirm: (String) -> Unit,
    onCancel: () -> Unit,
) {
    var text by remember(initialText) { mutableStateOf(initialText) }
    val focusRequester = remember { FocusRequester() }
    val bg = LocalAppSurfaces.current.surface1
    val canSave = text.isNotBlank()

    LaunchedEffect(Unit) { focusRequester.requestFocus() }
    BackHandler(onBack = onCancel)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .height(48.dp)
            .background(bg, PlaylistShape)
            .border(1.dp, MaterialTheme.colorScheme.outline, PlaylistShape)
            .padding(start = 14.dp, end = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
            if (text.isEmpty()) {
                Text(
                    text = placeholder,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                )
            }
            BasicTextField(
                value = text,
                onValueChange = { text = it },
                singleLine = true,
                textStyle = MaterialTheme.typography.bodyMedium.copy(
                    color = MaterialTheme.colorScheme.onBackground,
                ),
                cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(
                    onDone = { if (canSave) onConfirm(text.trim()) },
                ),
                modifier = Modifier.fillMaxWidth().focusRequester(focusRequester),
            )
        }
        Spacer(Modifier.width(6.dp))
        Box(
            Modifier.size(34.dp).clip(CircleShape).clickable(onClick = onCancel),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = AppIcons.Close,
                contentDescription = stringResource(R.string.playlist_cancel),
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(16.dp),
            )
        }
        Spacer(Modifier.width(4.dp))
        Box(
            Modifier
                .size(34.dp)
                .clip(CircleShape)
                .background(
                    if (canSave) MaterialTheme.colorScheme.primary
                    else MaterialTheme.colorScheme.outlineVariant,
                )
                .clickable(enabled = canSave) { onConfirm(text.trim()) },
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = AppIcons.Check,
                contentDescription = stringResource(R.string.playlist_save),
                tint = if (canSave) MaterialTheme.colorScheme.onPrimary
                else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(16.dp),
            )
        }
    }
}

private fun formatTrackDuration(ms: Long): String {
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
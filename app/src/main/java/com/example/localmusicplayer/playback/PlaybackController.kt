package com.example.localmusicplayer.playback

import android.content.ComponentName
import android.content.Context
import android.os.Bundle
import androidx.core.content.ContextCompat
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import androidx.media3.session.SessionCommand
import com.example.localmusicplayer.model.AudioTrack
import com.example.localmusicplayer.model.PlaybackMode
import com.example.localmusicplayer.model.PlaybackUiState
import com.google.common.util.concurrent.ListenableFuture
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

class PlaybackController(
    context: Context,
    private val onModeChanged: (PlaybackMode) -> Unit,
    private val onSavePosition: (trackId: String?, positionMs: Long) -> Unit,
) {
    private val appContext = context.applicationContext
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private var controllerFuture: ListenableFuture<MediaController>? = null
    private var controller: MediaController? = null
    private var progressJob: Job? = null
    private var currentBaseQueue: List<AudioTrack> = emptyList()

    private val _state = MutableStateFlow(PlaybackUiState())
    val state: StateFlow<PlaybackUiState> = _state.asStateFlow()

    private val _positionMs = MutableStateFlow(0L)
    val positionMs: StateFlow<Long> = _positionMs.asStateFlow()

    private val listener = object : Player.Listener {
        override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
            syncFromController()
            saveSnapshot()
        }

        override fun onIsPlayingChanged(isPlaying: Boolean) {
            syncFromController()
            updateProgressTicker()
            if (!isPlaying) saveSnapshot()
        }

        override fun onPlaybackStateChanged(playbackState: Int) {
            syncFromController()
            updateProgressTicker()
            if (playbackState == Player.STATE_ENDED) {
                saveSnapshot()
            }
        }

        override fun onPlayerError(error: PlaybackException) {
            val failedId = controller?.currentMediaItem?.mediaId
            val message = when (error.errorCode) {
                PlaybackException.ERROR_CODE_IO_FILE_NOT_FOUND,
                PlaybackException.ERROR_CODE_IO_NO_PERMISSION,
                PlaybackException.ERROR_CODE_IO_UNSPECIFIED ->
                    "Файл недоступен или доступ к нему отозван."

                else ->
                    "Не удалось декодировать файл (${error.errorCodeName})."
            }
            _state.update { current ->
                current.copy(
                    errorMessage = message,
                    unavailableTrackIds = if (failedId != null) {
                        current.unavailableTrackIds + failedId
                    } else {
                        current.unavailableTrackIds
                    },
                )
            }
        }
    }

    fun connect(initialMode: PlaybackMode) {
        if (controllerFuture != null) return
        _state.update { it.copy(playbackMode = initialMode) }
        PlaybackRuntime.setMode(initialMode)
        scope.launch {
            PlaybackRuntime.playbackMode.collect { mode ->
                _state.update { it.copy(playbackMode = mode) }
            }
        }

        val token = SessionToken(appContext, ComponentName(appContext, PlaybackService::class.java))
        val future = MediaController.Builder(appContext, token).buildAsync()
        controllerFuture = future

        future.addListener(
            {
                runCatching { future.get() }
                    .onSuccess { mediaController ->
                        controller = mediaController
                        mediaController.addListener(listener)
                        applyRepeatMode(mediaController, _state.value.playbackMode)
                        syncFromController()
                        updateProgressTicker()
                    }
            },
            ContextCompat.getMainExecutor(appContext),
        )
    }

    fun setInitialModeIfDisconnected(mode: PlaybackMode) {
        if (controller?.mediaItemCount == 0 || controller == null) {
            _state.update { it.copy(playbackMode = mode) }
        }
    }

    fun playFromQueue(queue: List<AudioTrack>, startTrack: AudioTrack) {
        val player = controller ?: return
        if (queue.isEmpty()) return

        currentBaseQueue = queue
        PlaybackRuntime.baseQueue = queue
        val mode = _state.value.playbackMode

        val orderedQueue = if (mode == PlaybackMode.SHUFFLE_ONCE) {
            val remaining = queue.filter { it.id != startTrack.id }.shuffled()
            listOf(startTrack) + remaining
        } else {
            queue
        }

        val startIndex = orderedQueue.indexOfFirst { it.id == startTrack.id }.coerceAtLeast(0)
        val items = orderedQueue.map(::toMediaItem)

        _state.update { it.copy(errorMessage = null) }
        player.setMediaItems(items, startIndex, 0L)
        applyRepeatMode(player, mode)
        player.shuffleModeEnabled = false
        player.prepare()
        player.play()
        syncFromController()
        saveSnapshot()
    }

    fun togglePlayPause() {
        controller?.sendCustomCommand(
            SessionCommand(PlaybackRuntime.ACTION_TOGGLE_PLAY_PAUSE, Bundle.EMPTY),
            Bundle.EMPTY,
        )
    }

    fun reloadEqualizer() {
        controller?.sendCustomCommand(
            SessionCommand(PlaybackRuntime.ACTION_EQ_RELOAD, Bundle.EMPTY),
            Bundle.EMPTY,
        )
    }

    fun skipNext() {
        val player = controller ?: return
        if (player.mediaItemCount == 0) return
        _state.update { it.copy(errorMessage = null) }
        if (player.hasNextMediaItem()) {
            player.seekToNextMediaItem()
            player.play()
        } else if (_state.value.playbackMode == PlaybackMode.REPEAT_QUEUE) {
            player.seekTo(0, 0L)
            player.play()
        }
        syncFromController()
    }

    fun skipPrevious() {
        val player = controller ?: return
        if (player.mediaItemCount == 0) return
        _state.update { it.copy(errorMessage = null) }
        if (player.currentPosition > 3_000L) {
            player.seekTo(0L)
        } else if (player.hasPreviousMediaItem()) {
            player.seekToPreviousMediaItem()
            player.play()
        } else if (_state.value.playbackMode == PlaybackMode.REPEAT_QUEUE) {
            player.seekTo(player.mediaItemCount - 1, 0L)
            player.play()
        } else {
            player.seekTo(0L)
        }
        syncFromController()
    }

    fun seekTo(positionMs: Long) {
        val player = controller ?: return
        if (player.mediaItemCount == 0) return
        val clamped = positionMs.coerceIn(0L, safeDuration(player).coerceAtLeast(0L))
        player.seekTo(clamped)
        _positionMs.value = clamped
    }

    fun cyclePlaybackMode() {
        controller?.sendCustomCommand(
            SessionCommand(PlaybackRuntime.ACTION_CYCLE_MODE, Bundle.EMPTY),
            Bundle.EMPTY,
        )
    }

    fun setSleepTimer(preset: SleepTimerPreset) {
        val args = Bundle().apply {
            putString(PlaybackRuntime.EXTRA_SLEEP_PRESET, preset.name)
        }
        controller?.sendCustomCommand(
            SessionCommand(PlaybackRuntime.ACTION_SET_SLEEP_TIMER, Bundle.EMPTY),
            args,
        )
    }

    fun cyclePlaybackSpeed() {
        val current = PlaybackRuntime.playbackSpeed.value
        val idx = PlaybackRuntime.SPEED_STEPS.indexOf(current).coerceAtLeast(0)
        val next = PlaybackRuntime.SPEED_STEPS[(idx + 1) % PlaybackRuntime.SPEED_STEPS.size]
        val args = Bundle().apply { putFloat(PlaybackRuntime.EXTRA_SPEED, next) }
        controller?.sendCustomCommand(
            SessionCommand(PlaybackRuntime.ACTION_SET_SPEED, Bundle.EMPTY),
            args,
        )
    }

    fun setEqEnabled(enabled: Boolean) {
        val args = Bundle().apply { putBoolean(PlaybackRuntime.EXTRA_EQ_BOOL, enabled) }
        sendEqualizerCommand(PlaybackRuntime.ACTION_EQ_SET_ENABLED, args)
    }

    fun setEqApplyToAll(applyToAll: Boolean) {
        val args = Bundle().apply { putBoolean(PlaybackRuntime.EXTRA_EQ_BOOL, applyToAll) }
        sendEqualizerCommand(PlaybackRuntime.ACTION_EQ_SET_APPLY_ALL, args)
    }

    fun setEqBandLevel(bandIndex: Int, levelMb: Int) {
        val args = Bundle().apply {
            putInt(PlaybackRuntime.EXTRA_EQ_BAND, bandIndex)
            putInt(PlaybackRuntime.EXTRA_EQ_LEVEL, levelMb)
        }
        sendEqualizerCommand(PlaybackRuntime.ACTION_EQ_SET_BAND, args)
    }

    fun applyEqLevels(levels: IntArray) {
        val args = Bundle().apply { putIntArray(PlaybackRuntime.EXTRA_EQ_LEVELS, levels) }
        sendEqualizerCommand(PlaybackRuntime.ACTION_EQ_APPLY_LEVELS, args)
    }

    fun resetEq() {
        sendEqualizerCommand(PlaybackRuntime.ACTION_EQ_RESET)
    }

    private fun sendEqualizerCommand(action: String, args: Bundle = Bundle.EMPTY) {
        controller?.sendCustomCommand(SessionCommand(action, Bundle.EMPTY), args)
    }

    fun clearError() {
        _state.update { it.copy(errorMessage = null) }
    }

    fun updateActiveTrackMetadata(track: AudioTrack) {
        val player = controller ?: return
        if (player.currentMediaItem?.mediaId != track.id) return
        val idx = player.currentMediaItemIndex
        player.replaceMediaItem(idx, toMediaItem(track))
        _state.update {
            it.copy(
                currentTitle = track.title,
                currentArtist = track.artist,
            )
        }
    }

    fun saveSnapshot() {
        val player = controller ?: return
        val trackId = player.currentMediaItem?.mediaId
        val pos = player.currentPosition.coerceAtLeast(0L)
        onSavePosition(trackId, pos)
    }

    fun release() {
        saveSnapshot()
        progressJob?.cancel()
        controller?.removeListener(listener)
        controllerFuture?.let { MediaController.releaseFuture(it) }
        controllerFuture = null
        controller = null
        scope.cancel()
    }

    private fun rebuildAroundCurrentItem(player: MediaController, mode: PlaybackMode) {
        val currentId = player.currentMediaItem?.mediaId ?: return
        val currentIndex = player.currentMediaItemIndex
        val total = player.mediaItemCount

        // Remove tail first, then head, so the active track stays playing seamlessly at index 0.
        if (currentIndex + 1 < total) {
            player.removeMediaItems(currentIndex + 1, total)
        }
        if (currentIndex > 0) {
            player.removeMediaItems(0, currentIndex)
        }

        if (mode == PlaybackMode.SHUFFLE_ONCE) {
            val remaining = currentBaseQueue.filter { it.id != currentId }.shuffled()
            if (remaining.isNotEmpty()) {
                player.addMediaItems(1, remaining.map(::toMediaItem))
            }
        } else {
            val posInBase = currentBaseQueue.indexOfFirst { it.id == currentId }
            if (posInBase >= 0) {
                if (posInBase > 0) {
                    val before = currentBaseQueue.subList(0, posInBase).map(::toMediaItem)
                    player.addMediaItems(0, before)
                }
                if (posInBase + 1 < currentBaseQueue.size) {
                    val after = currentBaseQueue.subList(posInBase + 1, currentBaseQueue.size)
                        .map(::toMediaItem)
                    player.addMediaItems(posInBase + 1, after)
                }
            }
        }
    }

    private fun applyRepeatMode(player: MediaController, mode: PlaybackMode) {
        player.repeatMode = when (mode) {
            PlaybackMode.REPEAT_QUEUE -> Player.REPEAT_MODE_ALL
            PlaybackMode.REPEAT_ONE -> Player.REPEAT_MODE_ONE
            PlaybackMode.SHUFFLE_ONCE -> Player.REPEAT_MODE_OFF
            PlaybackMode.QUEUE_ONCE -> Player.REPEAT_MODE_OFF
        }
    }

    private fun syncFromController() {
        val player = controller
        if (player == null) {
            _state.update { it.copy(isConnected = false) }
            return
        }
        val item = player.currentMediaItem
        val meta = item?.mediaMetadata
        _positionMs.value = player.currentPosition.coerceAtLeast(0L)
        _state.update { prev ->
            prev.copy(
                isConnected = true,
                currentTrackId = item?.mediaId,
                currentTitle = meta?.title?.toString().orEmpty(),
                currentArtist = meta?.artist?.toString().orEmpty(),
                isPlaying = player.isPlaying,
                isEnded = player.playbackState == Player.STATE_ENDED,
                durationMs = safeDuration(player),
            )
        }
    }

    private fun updateProgressTicker() {
        progressJob?.cancel()
        val player = controller ?: return
        if (!player.isPlaying) return
        progressJob = scope.launch {
            while (isActive && controller?.isPlaying == true) {
                val p = controller ?: break
                _positionMs.value = p.currentPosition.coerceAtLeast(0L)
                val duration = safeDuration(p)
                if (duration != _state.value.durationMs) {
                    _state.update { it.copy(durationMs = duration) }
                }
                delay(250L)
            }
        }
    }

    private fun safeDuration(player: MediaController): Long {
        val raw = player.duration
        return if (raw == C.TIME_UNSET || raw < 0L) 0L else raw
    }

    private fun toMediaItem(track: AudioTrack): MediaItem {
        val metadata = MediaMetadata.Builder()
            .setTitle(track.title)
            .setArtist(track.artist)
            .setAlbumTitle(track.album)
            .build()
        return MediaItem.Builder()
            .setMediaId(track.id)
            .setUri(track.uri)
            .setMediaMetadata(metadata)
            .build()
    }
}

package com.example.localmusicplayer.playback

import android.app.PendingIntent
import android.content.Intent
import android.media.audiofx.Equalizer
import android.os.Bundle
import androidx.annotation.OptIn
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.analytics.AnalyticsListener
import androidx.media3.session.CommandButton
import androidx.media3.session.DefaultMediaNotificationProvider
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService
import androidx.media3.session.SessionCommand
import androidx.media3.session.SessionResult
import com.example.localmusicplayer.MainActivity
import com.example.localmusicplayer.R
import com.example.localmusicplayer.data.EqualizerConfig
import com.example.localmusicplayer.data.EqualizerRepository
import com.example.localmusicplayer.data.PlayerPreferences
import com.example.localmusicplayer.model.AudioTrack
import com.example.localmusicplayer.model.PlaybackMode
import com.google.common.util.concurrent.Futures
import com.google.common.util.concurrent.ListenableFuture
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

class PlaybackService : MediaSessionService() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private lateinit var preferences: PlayerPreferences
    private lateinit var eqRepository: EqualizerRepository

    private var mediaSession: MediaSession? = null
    private var exoPlayer: ExoPlayer? = null
    private var sleepJob: Job? = null
    private var fadeJob: Job? = null
    private var eqSaveJob: Job? = null
    private var isFadingOut = false
    private var isInternalPlaybackChange = false
    private val isPlayingFlow = MutableStateFlow(false)

    private val eqLoaded = CompletableDeferred<Unit>()
    private var eqConfig = EqualizerConfig()
    private var equalizer: Equalizer? = null
    private var currentSessionId = C.AUDIO_SESSION_ID_UNSET
    private var eqSupported = true

    private val playerListener = object : Player.Listener {
        override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
            cancelFadeAndRestoreVolume()
            applyEffectiveEqualizer(mediaItem?.mediaId)
            if (
                PlaybackRuntime.sleepTimer.value.preset == SleepTimerPreset.END_OF_TRACK &&
                (
                    reason == Player.MEDIA_ITEM_TRANSITION_REASON_AUTO ||
                        reason == Player.MEDIA_ITEM_TRANSITION_REASON_REPEAT
                    )
            ) {
                finishSleepTimer()
            }
        }

        override fun onIsPlayingChanged(isPlaying: Boolean) {
            isPlayingFlow.value = isPlaying
        }

        override fun onPlayWhenReadyChanged(playWhenReady: Boolean, reason: Int) {
            if (!isInternalPlaybackChange && (isFadingOut || fadeJob?.isActive == true)) {
                cancelFadeAndRestoreVolume()
            }
        }

        override fun onPlaybackStateChanged(playbackState: Int) {
            if (playbackState == Player.STATE_ENDED) {
                cancelFadeAndRestoreVolume()
                if (PlaybackRuntime.sleepTimer.value.preset == SleepTimerPreset.END_OF_TRACK) {
                    finishSleepTimer()
                }
            }
        }
    }

    @OptIn(UnstableApi::class)
    private val sessionCallback = object : MediaSession.Callback {
        @OptIn(UnstableApi::class)
        override fun onConnect(
            session: MediaSession,
            controller: MediaSession.ControllerInfo,
        ): MediaSession.ConnectionResult {
            val sessionCommands = MediaSession.ConnectionResult.DEFAULT_SESSION_COMMANDS
                .buildUpon()
                .add(SessionCommand(PlaybackRuntime.ACTION_CYCLE_MODE, Bundle.EMPTY))
                .add(SessionCommand(PlaybackRuntime.ACTION_TOGGLE_PLAY_PAUSE, Bundle.EMPTY))
                .add(SessionCommand(PlaybackRuntime.ACTION_SET_SLEEP_TIMER, Bundle.EMPTY))
                .add(SessionCommand(PlaybackRuntime.ACTION_SET_SPEED, Bundle.EMPTY))
                .add(SessionCommand(PlaybackRuntime.ACTION_EQ_SET_ENABLED, Bundle.EMPTY))
                .add(SessionCommand(PlaybackRuntime.ACTION_EQ_SET_APPLY_ALL, Bundle.EMPTY))
                .add(SessionCommand(PlaybackRuntime.ACTION_EQ_SET_BAND, Bundle.EMPTY))
                .add(SessionCommand(PlaybackRuntime.ACTION_EQ_APPLY_LEVELS, Bundle.EMPTY))
                .add(SessionCommand(PlaybackRuntime.ACTION_EQ_RESET, Bundle.EMPTY))
                .add(SessionCommand(PlaybackRuntime.ACTION_EQ_RELOAD, Bundle.EMPTY))
                .build()
            return MediaSession.ConnectionResult.AcceptedResultBuilder(session)
                .setAvailableSessionCommands(sessionCommands)
                .build()
        }

        override fun onPostConnect(session: MediaSession, controller: MediaSession.ControllerInfo) {
            session.setCustomLayout(
                controller,
                listOf(buildModeButton(PlaybackRuntime.playbackMode.value)),
            )
        }

        override fun onCustomCommand(
            session: MediaSession,
            controller: MediaSession.ControllerInfo,
            customCommand: SessionCommand,
            args: Bundle,
        ): ListenableFuture<SessionResult> {
            return when (customCommand.customAction) {
                PlaybackRuntime.ACTION_TOGGLE_PLAY_PAUSE -> {
                    toggleWithFade(session.player)
                    Futures.immediateFuture(SessionResult(SessionResult.RESULT_SUCCESS))
                }
                PlaybackRuntime.ACTION_CYCLE_MODE -> {
                    cyclePlaybackMode()
                    Futures.immediateFuture(SessionResult(SessionResult.RESULT_SUCCESS))
                }
                PlaybackRuntime.ACTION_SET_SLEEP_TIMER -> {
                    val presetName = args.getString(PlaybackRuntime.EXTRA_SLEEP_PRESET)
                    val preset = runCatching {
                        SleepTimerPreset.valueOf(presetName.orEmpty())
                    }.getOrDefault(SleepTimerPreset.OFF)
                    applySleepTimer(preset)
                    Futures.immediateFuture(SessionResult(SessionResult.RESULT_SUCCESS))
                }
                PlaybackRuntime.ACTION_SET_SPEED -> {
                    val speed = args.getFloat(PlaybackRuntime.EXTRA_SPEED, 1.0f).coerceIn(0.5f, 2.5f)
                    session.player.setPlaybackSpeed(speed)
                    PlaybackRuntime.setSpeed(speed)
                    Futures.immediateFuture(SessionResult(SessionResult.RESULT_SUCCESS))
                }
                PlaybackRuntime.ACTION_EQ_SET_ENABLED -> {
                    val enabled = args.getBoolean(PlaybackRuntime.EXTRA_EQ_BOOL, false)
                    runAfterEqLoaded {
                        eqConfig = eqConfig.copy(enabled = enabled)
                        applyEffectiveEqualizer(session.player.currentMediaItem?.mediaId)
                        persistEqConfigSoon()
                    }
                    Futures.immediateFuture(SessionResult(SessionResult.RESULT_SUCCESS))
                }
                PlaybackRuntime.ACTION_EQ_SET_APPLY_ALL -> {
                    val applyAll = args.getBoolean(PlaybackRuntime.EXTRA_EQ_BOOL, false)
                    runAfterEqLoaded {
                        val trackId = session.player.currentMediaItem?.mediaId
                        val seededGlobal = if (
                            applyAll && eqConfig.globalBandsMb.all { it == 0 } && trackId != null
                        ) {
                            eqConfig.perTrackBandsMb[trackId] ?: eqConfig.globalBandsMb
                        } else {
                            eqConfig.globalBandsMb
                        }
                        eqConfig = eqConfig.copy(applyToAll = applyAll, globalBandsMb = seededGlobal)
                        applyEffectiveEqualizer(trackId)
                        persistEqConfigSoon()
                    }
                    Futures.immediateFuture(SessionResult(SessionResult.RESULT_SUCCESS))
                }
                PlaybackRuntime.ACTION_EQ_SET_BAND -> {
                    val bandIndex = args.getInt(PlaybackRuntime.EXTRA_EQ_BAND, -1)
                    val levelMb = args.getInt(PlaybackRuntime.EXTRA_EQ_LEVEL, 0)
                    runAfterEqLoaded {
                        val eq = equalizer ?: return@runAfterEqLoaded
                        val count = eq.numberOfBands.toInt()
                        if (bandIndex !in 0 until count) return@runAfterEqLoaded
                        val trackId = session.player.currentMediaItem?.mediaId
                        val base = if (eqConfig.applyToAll) {
                            eqConfig.globalBandsMb
                        } else {
                            trackId?.let { eqConfig.perTrackBandsMb[it] }.orEmpty()
                        }
                        val range = eq.bandLevelRange
                        val minMb = range.getOrElse(0) { -1500 }.toInt()
                        val maxMb = range.getOrElse(1) { 1500 }.toInt()
                        val updated = List(count) { index ->
                            if (index == bandIndex) {
                                levelMb.coerceIn(minMb, maxMb)
                            } else {
                                base.getOrElse(index) { 0 }.coerceIn(minMb, maxMb)
                            }
                        }
                        eqConfig = if (eqConfig.applyToAll) {
                            eqConfig.copy(enabled = true, globalBandsMb = updated)
                        } else if (trackId != null) {
                            eqConfig.copy(
                                enabled = true,
                                perTrackBandsMb = eqConfig.perTrackBandsMb + (trackId to updated),
                            )
                        } else {
                            eqConfig
                        }
                        applyEffectiveEqualizer(trackId)
                        persistEqConfigSoon()
                    }
                    Futures.immediateFuture(SessionResult(SessionResult.RESULT_SUCCESS))
                }
                PlaybackRuntime.ACTION_EQ_APPLY_LEVELS -> {
                    val levels = args.getIntArray(PlaybackRuntime.EXTRA_EQ_LEVELS)?.toList().orEmpty()
                    if (levels.isNotEmpty()) {
                        runAfterEqLoaded {
                            val trackId = session.player.currentMediaItem?.mediaId
                            val range = equalizer?.bandLevelRange
                            val minMb = range?.getOrElse(0) { -1500 }?.toInt() ?: -1500
                            val maxMb = range?.getOrElse(1) { 1500 }?.toInt() ?: 1500
                            val normalized = levels.map { it.coerceIn(minMb, maxMb) }
                            eqConfig = if (eqConfig.applyToAll) {
                                eqConfig.copy(enabled = true, globalBandsMb = normalized)
                            } else if (trackId != null) {
                                eqConfig.copy(
                                    enabled = true,
                                    perTrackBandsMb = eqConfig.perTrackBandsMb + (trackId to normalized),
                                )
                            } else {
                                eqConfig
                            }
                            applyEffectiveEqualizer(trackId)
                            persistEqConfigSoon()
                        }
                    }
                    Futures.immediateFuture(SessionResult(SessionResult.RESULT_SUCCESS))
                }
                PlaybackRuntime.ACTION_EQ_RESET -> {
                    runAfterEqLoaded {
                        val trackId = session.player.currentMediaItem?.mediaId
                        eqConfig = if (eqConfig.applyToAll) {
                            eqConfig.copy(globalBandsMb = emptyList())
                        } else if (trackId != null) {
                            eqConfig.copy(perTrackBandsMb = eqConfig.perTrackBandsMb - trackId)
                        } else {
                            eqConfig
                        }
                        applyEffectiveEqualizer(trackId)
                        persistEqConfigSoon()
                    }
                    Futures.immediateFuture(SessionResult(SessionResult.RESULT_SUCCESS))
                }
                PlaybackRuntime.ACTION_EQ_RELOAD -> {
                    eqSaveJob?.cancel()
                    serviceScope.launch {
                        eqConfig = eqRepository.load()
                        eqLoaded.complete(Unit)
                        applyEffectiveEqualizer(session.player.currentMediaItem?.mediaId)
                    }
                    Futures.immediateFuture(SessionResult(SessionResult.RESULT_SUCCESS))
                }
                else -> super.onCustomCommand(session, controller, customCommand, args)
            }
        }
    }

    @OptIn(UnstableApi::class)
    private val analyticsListener = object : AnalyticsListener {
        @OptIn(UnstableApi::class)
        override fun onAudioSessionIdChanged(
            eventTime: AnalyticsListener.EventTime,
            audioSessionId: Int,
        ) {
            attachEqualizer(audioSessionId)
        }
    }

    @OptIn(UnstableApi::class)
    override fun onCreate() {
        super.onCreate()
        preferences = PlayerPreferences(applicationContext)
        eqRepository = EqualizerRepository(applicationContext)

        val notificationProvider = DefaultMediaNotificationProvider.Builder(this).build().apply {
            setSmallIcon(R.drawable.ic_notification_clef)
        }
        setMediaNotificationProvider(notificationProvider)

        val audioAttributes = AudioAttributes.Builder()
            .setUsage(C.USAGE_MEDIA)
            .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC)
            .build()

        val player = ExoPlayer.Builder(this)
            .setAudioAttributes(audioAttributes, true)
            .setHandleAudioBecomingNoisy(true)
            .setMaxSeekToPreviousPositionMs(Long.MAX_VALUE)
            .build()
            .apply {
                addListener(playerListener)
                addAnalyticsListener(analyticsListener)
            }

        val launchIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val sessionActivity = PendingIntent.getActivity(
            this,
            0,
            launchIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val session = MediaSession.Builder(this, player)
            .setSessionActivity(sessionActivity)
            .setCallback(sessionCallback)
            .build()
        mediaSession = session
        exoPlayer = player
        session.setCustomLayout(listOf(buildModeButton(PlaybackRuntime.playbackMode.value)))

        serviceScope.launch {
            try {
                eqConfig = eqRepository.load()
            } finally {
                eqLoaded.complete(Unit)
            }
            applyEffectiveEqualizer(session.player.currentMediaItem?.mediaId)
        }

        serviceScope.launch {
            val savedMode = preferences.settings.first().playbackMode
            if (!PlaybackRuntime.hasLoadedMode) {
                PlaybackRuntime.setMode(savedMode, fromService = true)
                applyRepeatMode(player, savedMode)
                session.setCustomLayout(listOf(buildModeButton(savedMode)))
            }
        }
    }

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaSession? = mediaSession

    override fun onTaskRemoved(rootIntent: Intent?) {
        val player = mediaSession?.player
        if (
            player == null ||
            !player.playWhenReady ||
            player.mediaItemCount == 0 ||
            player.playbackState == Player.STATE_ENDED
        ) {
            stopSelf()
        }
    }

    override fun onDestroy() {
        sleepJob?.cancel()
        fadeJob?.cancel()
        isFadingOut = false

        val shouldFlushEq = eqSaveJob?.isActive == true
        eqSaveJob?.cancel()
        eqSaveJob = null
        if (shouldFlushEq && ::eqRepository.isInitialized && eqLoaded.isCompleted) {
            val snapshot = eqConfig
            val repo = eqRepository
            CoroutineScope(Dispatchers.IO).launch {
                runCatching { repo.save(snapshot) }
            }
        }

        PlaybackRuntime.setSleepTimer(SleepTimerState())
        PlaybackRuntime.baseQueue = emptyList()
        PlaybackRuntime.hasLoadedMode = false
        exoPlayer?.removeAnalyticsListener(analyticsListener)
        mediaSession?.run {
            player.volume = 1f
            player.removeListener(playerListener)
            player.release()
            release()
        }
        mediaSession = null
        exoPlayer = null
        runCatching { equalizer?.release() }
        equalizer = null
        currentSessionId = C.AUDIO_SESSION_ID_UNSET
        PlaybackRuntime.setEqualizerState(EqualizerUiState())
        serviceScope.cancel()
        super.onDestroy()
    }

    private fun runAfterEqLoaded(block: () -> Unit) {
        if (eqLoaded.isCompleted) {
            block()
        } else {
            serviceScope.launch {
                eqLoaded.await()
                block()
            }
        }
    }

    @OptIn(UnstableApi::class)
    private fun attachEqualizer(sessionId: Int) {
        if (sessionId <= 0 || sessionId == C.AUDIO_SESSION_ID_UNSET) {
            runCatching { equalizer?.release() }
            equalizer = null
            currentSessionId = C.AUDIO_SESSION_ID_UNSET
            applyEffectiveEqualizer(mediaSession?.player?.currentMediaItem?.mediaId)
            return
        }
        if (sessionId == currentSessionId && equalizer != null) return

        runCatching { equalizer?.release() }
        equalizer = null
        currentSessionId = sessionId

        try {
            equalizer = Equalizer(0, sessionId)
            eqSupported = true
        } catch (_: Exception) {
            eqSupported = false
            equalizer = null
        }
        applyEffectiveEqualizer(mediaSession?.player?.currentMediaItem?.mediaId)
    }

    private fun applyEffectiveEqualizer(trackId: String?) {
        val eq = equalizer
        if (eq == null) {
            PlaybackRuntime.setEqualizerState(
                EqualizerUiState(
                    isSupported = eqSupported,
                    isReady = false,
                    enabled = eqConfig.enabled,
                    applyToAll = eqConfig.applyToAll,
                    activeTrackId = trackId,
                ),
            )
            return
        }

        val stateResult = runCatching {
            val bandCount = eq.numberOfBands.toInt()
            val range = eq.bandLevelRange
            val minMb = range.getOrElse(0) { -1500 }.toInt()
            val maxMb = range.getOrElse(1) { 1500 }.toInt()
            val targetLevels = when {
                eqConfig.applyToAll -> eqConfig.globalBandsMb
                trackId != null -> eqConfig.perTrackBandsMb[trackId].orEmpty()
                else -> emptyList()
            }
            val levels = List(bandCount) { index ->
                targetLevels.getOrElse(index) { 0 }.coerceIn(minMb, maxMb)
            }

            eq.enabled = eqConfig.enabled
            for (index in 0 until bandCount) {
                eq.setBandLevel(index.toShort(), levels[index].toShort())
            }

            val bands = List(bandCount) { index ->
                EqualizerBandUi(
                    index = index,
                    centerFreqHz = eq.getCenterFreq(index.toShort()) / 1000,
                    levelMb = levels[index],
                )
            }
            EqualizerUiState(
                isSupported = true,
                isReady = true,
                enabled = eqConfig.enabled,
                applyToAll = eqConfig.applyToAll,
                minLevelMb = minMb,
                maxLevelMb = maxMb,
                bands = bands,
                activeTrackId = trackId,
            )
        }

        stateResult.onSuccess(PlaybackRuntime::setEqualizerState)
            .onFailure {
                // Release broken effect instance, but keep eqSupported so next session can retry.
                runCatching { eq.release() }
                equalizer = null
                currentSessionId = C.AUDIO_SESSION_ID_UNSET
                PlaybackRuntime.setEqualizerState(
                    EqualizerUiState(
                        isSupported = eqSupported,
                        isReady = false,
                        enabled = eqConfig.enabled,
                        applyToAll = eqConfig.applyToAll,
                        activeTrackId = trackId,
                    ),
                )
            }
    }

    private fun persistEqConfigSoon() {
        eqSaveJob?.cancel()
        val snapshot = eqConfig
        eqSaveJob = serviceScope.launch {
            delay(250L)
            eqRepository.save(snapshot)
        }
    }

    private fun currentTargetVolume(): Float {
        val sleep = PlaybackRuntime.sleepTimer.value
        return if (
            sleep.isActive &&
            sleep.preset != SleepTimerPreset.END_OF_TRACK &&
            sleep.remainingMs in 1L..SLEEP_FADE_WINDOW_MS
        ) {
            (sleep.remainingMs.toFloat() / SLEEP_FADE_WINDOW_MS).coerceIn(0f, 1f)
        } else {
            1f
        }
    }

    private fun cancelFadeAndRestoreVolume() {
        val hadFade = fadeJob?.isActive == true || isFadingOut
        fadeJob?.cancel()
        fadeJob = null
        isFadingOut = false
        if (hadFade) {
            mediaSession?.player?.volume = currentTargetVolume()
        }
    }

    private inline fun performInternalPlaybackChange(block: () -> Unit) {
        isInternalPlaybackChange = true
        try {
            block()
        } finally {
            isInternalPlaybackChange = false
        }
    }

    private fun toggleWithFade(player: Player) {
        if (player.mediaItemCount == 0) return
        fadeJob?.cancel()
        isFadingOut = false

        val inSleepFade = PlaybackRuntime.sleepTimer.value.let {
            it.isActive &&
                it.preset != SleepTimerPreset.END_OF_TRACK &&
                it.remainingMs in 1L..SLEEP_FADE_WINDOW_MS
        }
        if (inSleepFade) {
            performInternalPlaybackChange {
                if (player.isPlaying || (player.playWhenReady && player.playbackState != Player.STATE_ENDED)) {
                    player.pause()
                } else {
                    player.play()
                }
            }
            return
        }

        val steps = 6
        val stepDelayMs = 30L
        if (player.isPlaying) {
            val startVol = player.volume.coerceIn(0f, 1f)
            isFadingOut = true
            fadeJob = serviceScope.launch {
                try {
                    for (i in 1..steps) {
                        delay(stepDelayMs)
                        player.volume = startVol * (1f - i.toFloat() / steps)
                    }
                    isFadingOut = false
                    performInternalPlaybackChange { player.pause() }
                    player.volume = currentTargetVolume()
                } finally {
                    isFadingOut = false
                }
            }
        } else if (player.playWhenReady && player.playbackState != Player.STATE_ENDED) {
            performInternalPlaybackChange { player.pause() }
            player.volume = currentTargetVolume()
        } else {
            if (player.playbackState == Player.STATE_ENDED) {
                val index = when (PlaybackRuntime.playbackMode.value) {
                    PlaybackMode.QUEUE_ONCE, PlaybackMode.SHUFFLE_ONCE -> 0
                    else -> player.currentMediaItemIndex
                }
                player.seekTo(index, 0L)
            }
            player.volume = 0f
            performInternalPlaybackChange { player.play() }
            fadeJob = serviceScope.launch {
                for (i in 1..steps) {
                    delay(stepDelayMs)
                    player.volume = currentTargetVolume() * (i.toFloat() / steps).coerceIn(0f, 1f)
                }
                player.volume = currentTargetVolume()
            }
        }
    }

    private fun cyclePlaybackMode() {
        val session = mediaSession ?: return
        val player = session.player
        val nextMode = PlaybackRuntime.playbackMode.value.next()
        PlaybackRuntime.setMode(nextMode, fromService = true)
        applyRepeatMode(player, nextMode)
        player.shuffleModeEnabled = false

        if (player.mediaItemCount > 0 && PlaybackRuntime.baseQueue.isNotEmpty()) {
            rebuildAroundCurrent(player, PlaybackRuntime.baseQueue, nextMode)
        }
        session.setCustomLayout(listOf(buildModeButton(nextMode)))
        serviceScope.launch { preferences.setPlaybackMode(nextMode) }
    }

    private fun applySleepTimer(preset: SleepTimerPreset) {
        sleepJob?.cancel()
        fadeJob?.cancel()
        isFadingOut = false
        mediaSession?.player?.volume = 1f

        when (preset) {
            SleepTimerPreset.OFF -> PlaybackRuntime.setSleepTimer(SleepTimerState())
            SleepTimerPreset.END_OF_TRACK ->
                PlaybackRuntime.setSleepTimer(SleepTimerState(preset = preset))
            else -> {
                val totalMs = (preset.minutes ?: 0) * 60_000L
                PlaybackRuntime.setSleepTimer(SleepTimerState(preset = preset, remainingMs = totalMs))
                sleepJob = serviceScope.launch {
                    var remaining = totalMs
                    while (isActive && remaining > 0L) {
                        if (!isPlayingFlow.value) {
                            isPlayingFlow.first { it }
                            continue
                        }
                        val step = minOf(1_000L, remaining)
                        delay(step)
                        if (!isPlayingFlow.value) continue
                        remaining = (remaining - step).coerceAtLeast(0L)
                        PlaybackRuntime.setSleepTimer(
                            SleepTimerState(preset = preset, remainingMs = remaining),
                        )
                        if (remaining in 1L..SLEEP_FADE_WINDOW_MS) {
                            fadeJob?.cancel()
                            isFadingOut = false
                            mediaSession?.player?.volume =
                                (remaining.toFloat() / SLEEP_FADE_WINDOW_MS).coerceIn(0f, 1f)
                        }
                    }
                    if (isActive && remaining <= 0L) finishSleepTimer()
                }
            }
        }
    }

    private fun finishSleepTimer() {
        sleepJob?.cancel()
        fadeJob?.cancel()
        isFadingOut = false
        mediaSession?.player?.let {
            performInternalPlaybackChange { it.pause() }
            it.volume = 1f
        }
        PlaybackRuntime.setSleepTimer(SleepTimerState())
    }

    private fun applyRepeatMode(player: Player, mode: PlaybackMode) {
        player.repeatMode = when (mode) {
            PlaybackMode.REPEAT_QUEUE -> Player.REPEAT_MODE_ALL
            PlaybackMode.REPEAT_ONE -> Player.REPEAT_MODE_ONE
            PlaybackMode.SHUFFLE_ONCE -> Player.REPEAT_MODE_OFF
            PlaybackMode.QUEUE_ONCE -> Player.REPEAT_MODE_OFF
        }
    }

    private fun rebuildAroundCurrent(player: Player, base: List<AudioTrack>, mode: PlaybackMode) {
        val currentId = player.currentMediaItem?.mediaId ?: return
        val currentIndex = player.currentMediaItemIndex
        val total = player.mediaItemCount
        if (currentIndex + 1 < total) player.removeMediaItems(currentIndex + 1, total)
        if (currentIndex > 0) player.removeMediaItems(0, currentIndex)

        if (mode == PlaybackMode.SHUFFLE_ONCE) {
            val rest = base.filter { it.id != currentId }.shuffled()
            if (rest.isNotEmpty()) player.addMediaItems(1, rest.map(::toMediaItem))
        } else {
            val pos = base.indexOfFirst { it.id == currentId }
            if (pos >= 0) {
                if (pos > 0) player.addMediaItems(0, base.subList(0, pos).map(::toMediaItem))
                if (pos + 1 < base.size) {
                    player.addMediaItems(pos + 1, base.subList(pos + 1, base.size).map(::toMediaItem))
                }
            }
        }
    }

    private fun buildModeButton(mode: PlaybackMode): CommandButton {
        val (icon, labelRes) = when (mode) {
            PlaybackMode.REPEAT_QUEUE -> CommandButton.ICON_REPEAT_ALL to R.string.mode_repeat_queue
            PlaybackMode.REPEAT_ONE -> CommandButton.ICON_REPEAT_ONE to R.string.mode_repeat_one
            PlaybackMode.SHUFFLE_ONCE -> CommandButton.ICON_SHUFFLE_ON to R.string.mode_shuffle_once
            PlaybackMode.QUEUE_ONCE -> CommandButton.ICON_REPEAT_OFF to R.string.mode_queue_once
        }
        return CommandButton.Builder(icon)
            .setDisplayName(getString(labelRes))
            .setSessionCommand(SessionCommand(PlaybackRuntime.ACTION_CYCLE_MODE, Bundle.EMPTY))
            .build()
    }

    private fun toMediaItem(track: AudioTrack): MediaItem {
        val meta = MediaMetadata.Builder()
            .setTitle(track.title)
            .setArtist(track.artist)
            .setAlbumTitle(track.album)
            .build()
        return MediaItem.Builder()
            .setMediaId(track.id)
            .setUri(track.uri)
            .setMediaMetadata(meta)
            .build()
    }

    private companion object {
        const val SLEEP_FADE_WINDOW_MS = 8_000L
    }
}
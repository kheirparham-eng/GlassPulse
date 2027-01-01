package com.example.player

import android.content.Context
import android.database.ContentObserver
import android.media.AudioAttributes as PlatformAudioAttributes
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioTrack as AndroidAudioTrack
import android.media.audiofx.BassBoost
import android.media.audiofx.Equalizer
import android.media.audiofx.Virtualizer
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import androidx.annotation.OptIn
import androidx.media3.common.AudioAttributes as Media3AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.PlaybackParameters
import androidx.media3.common.Player
import androidx.media3.common.TrackSelectionParameters
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import com.example.model.Album
import com.example.model.AudioTrack
import com.example.model.EqualizerSettings
import com.example.model.PlayMode
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicLong
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.math.sin

@OptIn(UnstableApi::class)
class AudioEngine(context: Context) {

    private val context = context.applicationContext
    private val mainHandler = Handler(Looper.getMainLooper())
    private val mainScope = CoroutineScope(Dispatchers.Main.immediate + SupervisorJob())
    private val bgScope = CoroutineScope(Dispatchers.Default + SupervisorJob())
    private val audioManager = this.context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager

    companion object {
        @Volatile
        private var instance: AudioEngine? = null

        fun getInstance(context: Context): AudioEngine {
            return instance ?: synchronized(this) {
                instance ?: AudioEngine(context.applicationContext).also { instance = it }
            }
        }
    }

    private var exoPlayer: ExoPlayer? = null
    private var fadingOutPlayer: ExoPlayer? = null
    private var activeAudioSessionId: Int = C.AUDIO_SESSION_ID_UNSET
    private var appliedPlaybackSpeed: Float = 1.0f
    private val playbackGeneration = AtomicLong(0L)
    private var pendingFadeInGeneration: Long = -1L
    private var pendingFadeInDurationMs: Long = 150L
    private var crossfadeTriggeredForGeneration: Long = -1L
    private var volumeRampJob: Job? = null
    private var crossfadeOutJob: Job? = null

    private val _crossfadeSeconds = MutableStateFlow(2)
    val crossfadeSeconds: StateFlow<Int> = _crossfadeSeconds.asStateFlow()

    private var pcmAudioTrack: AndroidAudioTrack? = null
    private var pcmSynthesizerJob: Job? = null
    private val isPcmRunning = AtomicBoolean(false)

    private var equalizer: Equalizer? = null
    private var bassBoost: BassBoost? = null
    @Suppress("DEPRECATION")
    private var virtualizer: Virtualizer? = null

    // Album & Playlist State Flows (owned by singleton so background & reopen stay 100% in sync)
    private val _activeAlbum = MutableStateFlow<Album?>(null)
    val activeAlbum: StateFlow<Album?> = _activeAlbum.asStateFlow()

    private val _activeTrackIndex = MutableStateFlow(0)
    val activeTrackIndex: StateFlow<Int> = _activeTrackIndex.asStateFlow()

    private val _playMode = MutableStateFlow(PlayMode.SEQUENCE)
    val playMode: StateFlow<PlayMode> = _playMode.asStateFlow()

    private val _queue = MutableStateFlow<List<AudioTrack>>(emptyList())
    val queue: StateFlow<List<AudioTrack>> = _queue.asStateFlow()

    // Player State Flows
    private val _currentTrack = MutableStateFlow<AudioTrack?>(null)
    val currentTrack: StateFlow<AudioTrack?> = _currentTrack.asStateFlow()

    private val _isPlaying = MutableStateFlow(false)
    val isPlaying: StateFlow<Boolean> = _isPlaying.asStateFlow()

    private val _currentPositionMs = MutableStateFlow(0L)
    val currentPositionMs: StateFlow<Long> = _currentPositionMs.asStateFlow()

    private val _durationMs = MutableStateFlow(0L)
    val durationMs: StateFlow<Long> = _durationMs.asStateFlow()

    // Synced directly with device STREAM_MUSIC volume so slider & hardware buttons never diverge or blast
    private val _volume = MutableStateFlow(readSystemMusicVolumeFraction())
    val volume: StateFlow<Float> = _volume.asStateFlow()

    private val _waveformMagnitudes = MutableStateFlow(List(32) { 0.14f })
    val waveformMagnitudes: StateFlow<List<Float>> = _waveformMagnitudes.asStateFlow()

    private val _sleepTimerRemainingSeconds = MutableStateFlow<Int?>(null)
    val sleepTimerRemainingSeconds: StateFlow<Int?> = _sleepTimerRemainingSeconds.asStateFlow()

    private val _stopAfterCurrentTrack = MutableStateFlow(false)
    val stopAfterCurrentTrack: StateFlow<Boolean> = _stopAfterCurrentTrack.asStateFlow()

    // Incremented on seek / prepared / state events so MediaSession updates immediately
    private val _playbackStateVersion = MutableStateFlow(0L)
    val playbackStateVersion: StateFlow<Long> = _playbackStateVersion.asStateFlow()

    private var progressTrackingJob: Job? = null
    private var sleepTimerJob: Job? = null
    private var onAlbumCompletedListener: ((Album) -> Unit)? = null

    private var activePlaylist: List<AudioTrack> = emptyList()

    var currentEqualizerSettings: EqualizerSettings = EqualizerSettings()
        private set

    private val systemVolumeObserver = object : ContentObserver(mainHandler) {
        override fun onChange(selfChange: Boolean) {
            super.onChange(selfChange)
            val sysFrac = readSystemMusicVolumeFraction()
            if (abs(sysFrac - _volume.value) > 0.01f) {
                _volume.value = sysFrac
            }
        }
    }

    init {
        MusicPlaybackService.audioEngineInstance = this
        try {
            this.context.contentResolver.registerContentObserver(
                Settings.System.CONTENT_URI,
                true,
                systemVolumeObserver
            )
        } catch (_: Exception) {}
        ensureProgressLoopRunning()
    }

    private fun runOnMain(block: () -> Unit) {
        if (Looper.myLooper() == Looper.getMainLooper()) {
            block()
        } else {
            mainHandler.post(block)
        }
    }

    private fun readSystemMusicVolumeFraction(): Float {
        val am = audioManager ?: return 0.5f
        return try {
            val max = am.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
            val cur = am.getStreamVolume(AudioManager.STREAM_MUSIC).coerceIn(0, max)
            (cur.toFloat() / max.toFloat()).coerceIn(0f, 1f)
        } catch (_: Exception) {
            0.5f
        }
    }

    private fun bumpStateVersion() {
        _playbackStateVersion.value = _playbackStateVersion.value + 1L
    }

    private fun ensureExoPlayer(): ExoPlayer {
        val existing = exoPlayer
        if (existing != null) return existing

        val audioAttrs = Media3AudioAttributes.Builder()
            .setUsage(C.USAGE_MEDIA)
            .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC)
            .build()

        val player = ExoPlayer.Builder(context)
            .setAudioAttributes(audioAttrs, /* handleAudioFocus = */ true)
            .setHandleAudioBecomingNoisy(true)
            .setWakeMode(C.WAKE_MODE_LOCAL)
            .build()

        // Explicitly disable compressed hardware offload so AudioTrack PCM volume is applied
        // synchronously from the very first sample — completely eliminating startup loudness bursts.
        player.trackSelectionParameters = player.trackSelectionParameters
            .buildUpon()
            .setAudioOffloadPreferences(
                TrackSelectionParameters.AudioOffloadPreferences.Builder()
                    .setAudioOffloadMode(TrackSelectionParameters.AudioOffloadPreferences.AUDIO_OFFLOAD_MODE_DISABLED)
                    .build()
            )
            .build()

        player.volume = 0f
        activeAudioSessionId = player.audioSessionId

        player.addListener(object : Player.Listener {
            override fun onAudioSessionIdChanged(audioSessionId: Int) {
                activeAudioSessionId = audioSessionId
                if (hasActiveAudioFx(currentEqualizerSettings)) {
                    setupAudioFx(audioSessionId)
                } else {
                    releaseAudioFx()
                }
            }

            override fun onIsPlayingChanged(isPlaying: Boolean) {
                if (exoPlayer !== player) return
                if (!isPcmRunning.get()) {
                    _isPlaying.value = isPlaying
                    if (isPlaying) {
                        val gen = playbackGeneration.get()
                        if (pendingFadeInGeneration == gen) {
                            pendingFadeInGeneration = -1L
                            startVolumeFadeIn(player, gen, rampDurationMs = pendingFadeInDurationMs)
                        }
                    }
                    bumpStateVersion()
                }
            }

            override fun onPlaybackStateChanged(playbackState: Int) {
                if (exoPlayer !== player || isPcmRunning.get()) return
                when (playbackState) {
                    Player.STATE_READY -> {
                        val actualDur = player.duration
                        if (actualDur != C.TIME_UNSET && actualDur > 0L) {
                            _durationMs.value = actualDur
                        }
                        if (player.playWhenReady) {
                            val gen = playbackGeneration.get()
                            if (pendingFadeInGeneration == gen) {
                                pendingFadeInGeneration = -1L
                                startVolumeFadeIn(player, gen, rampDurationMs = pendingFadeInDurationMs)
                            }
                        }
                        bumpStateVersion()
                    }
                    Player.STATE_ENDED -> {
                        _isPlaying.value = false
                        handleTrackCompleted()
                    }
                    Player.STATE_IDLE, Player.STATE_BUFFERING -> Unit
                }
            }

            override fun onPlayerError(error: PlaybackException) {
                error.printStackTrace()
                _isPlaying.value = false
                bumpStateVersion()
            }
        })

        exoPlayer = player
        return player
    }

    fun setOnAlbumCompletedListener(listener: ((Album) -> Unit)?) {
        onAlbumCompletedListener = listener
    }

    fun setPlayMode(mode: PlayMode) {
        _playMode.value = mode
    }

    fun setCrossfadeSeconds(seconds: Int) {
        _crossfadeSeconds.value = seconds.coerceIn(0, 8)
    }

    private fun resolveNextAutoAdvanceIndex(): Int? {
        if (activePlaylist.isEmpty() || _stopAfterCurrentTrack.value) return null
        val currentIdx = _activeTrackIndex.value
        return when (_playMode.value) {
            PlayMode.REPEAT_ONE -> null
            PlayMode.REPEAT_ALL -> (currentIdx + 1) % activePlaylist.size
            PlayMode.SEQUENCE, PlayMode.SHUFFLE -> {
                if (currentIdx + 1 < activePlaylist.size) currentIdx + 1 else null
            }
        }
    }

    private fun cancelAndReleaseFadingOutPlayer() {
        crossfadeOutJob?.cancel()
        crossfadeOutJob = null
        val outgoing = fadingOutPlayer
        fadingOutPlayer = null
        if (outgoing != null) {
            runOnMain {
                try {
                    outgoing.volume = 0f
                    outgoing.stop()
                    outgoing.release()
                } catch (_: Exception) {}
            }
        }
    }

    private fun beginCrossfadeToNextTrack(nextIndex: Int, crossfadeMs: Long) {
        if (nextIndex !in activePlaylist.indices) return
        val nextTrack = activePlaylist[nextIndex]
        if (nextTrack.uriString.startsWith("sample://")) return

        runOnMain {
            val outgoing = exoPlayer ?: return@runOnMain
            cancelAndReleaseFadingOutPlayer()

            // Detach current player so it smoothly fades out while a fresh player takes audio focus
            fadingOutPlayer = outgoing
            exoPlayer = null
            releaseAudioFx()
            activeAudioSessionId = C.AUDIO_SESSION_ID_UNSET

            val startVol = outgoing.volume.coerceIn(0f, 1f)
            try {
                val passiveAttrs = Media3AudioAttributes.Builder()
                    .setUsage(C.USAGE_MEDIA)
                    .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC)
                    .build()
                outgoing.setAudioAttributes(passiveAttrs, /* handleAudioFocus = */ false)
            } catch (_: Exception) {}

            crossfadeOutJob = mainScope.launch {
                val steps = 20
                val stepDelay = (crossfadeMs / steps).coerceAtLeast(35L)
                for (step in 1..steps) {
                    if (!isActive || fadingOutPlayer !== outgoing) break
                    val remaining = 1f - (step.toFloat() / steps.toFloat())
                    try {
                        outgoing.volume = (startVol * remaining * remaining).coerceIn(0f, 1f)
                    } catch (_: Exception) {
                        break
                    }
                    delay(stepDelay)
                }
                try {
                    outgoing.volume = 0f
                    outgoing.stop()
                    outgoing.release()
                } catch (_: Exception) {}
                if (fadingOutPlayer === outgoing) {
                    fadingOutPlayer = null
                }
            }

            _activeTrackIndex.value = nextIndex
            playTrack(nextTrack, startPositionMs = 0L, fadeInDurationMs = crossfadeMs, preserveCrossfadeOut = true)
        }
    }

    fun playAlbum(album: Album, startTrackIndex: Int = 0, startPositionMs: Long = 0L) {
        if (album.tracks.isEmpty()) return
        val boundedIndex = startTrackIndex.coerceIn(0, album.tracks.size - 1)
        _activeAlbum.value = album
        activePlaylist = album.tracks
        _queue.value = album.tracks
        _activeTrackIndex.value = boundedIndex
        val trackToPlay = album.tracks[boundedIndex]
        playTrack(trackToPlay, startPositionMs)
    }

    fun clearActiveAlbum() {
        stopPlayback()
        _activeAlbum.value = null
        activePlaylist = emptyList()
        _queue.value = emptyList()
        _activeTrackIndex.value = 0
        _currentTrack.value = null
        _currentPositionMs.value = 0L
        _durationMs.value = 0L
        bumpStateVersion()
    }

    fun playTrackAt(index: Int) {
        if (index !in activePlaylist.indices) return
        _activeTrackIndex.value = index
        playTrack(activePlaylist[index], 0L)
    }

    fun playNext(track: AudioTrack) {
        if (activePlaylist.isEmpty()) {
            val singleAlbum = Album(
                id = "queue_${track.id}",
                name = track.album.ifBlank { "Now Playing Queue" },
                artist = track.artist.ifBlank { "Unknown Artist" },
                year = track.year,
                albumArtUri = track.albumArtUri,
                tracks = listOf(track)
            )
            playAlbum(singleAlbum, 0)
            return
        }
        val currentIdx = _activeTrackIndex.value.coerceIn(0, activePlaylist.lastIndex)
        val mutable = activePlaylist.toMutableList()
        val insertIdx = (currentIdx + 1).coerceAtMost(mutable.size)
        mutable.add(insertIdx, track)
        activePlaylist = mutable
        _queue.value = mutable
        _activeAlbum.value = _activeAlbum.value?.copy(tracks = mutable)
    }

    fun addToQueue(track: AudioTrack) {
        if (activePlaylist.isEmpty()) {
            playNext(track)
            return
        }
        val mutable = activePlaylist.toMutableList()
        mutable.add(track)
        activePlaylist = mutable
        _queue.value = mutable
        _activeAlbum.value = _activeAlbum.value?.copy(tracks = mutable)
    }

    fun removeFromQueue(index: Int) {
        if (index !in activePlaylist.indices) return
        val mutable = activePlaylist.toMutableList()
        mutable.removeAt(index)
        if (mutable.isEmpty()) {
            clearActiveAlbum()
            return
        }
        val currentIdx = _activeTrackIndex.value
        activePlaylist = mutable
        _queue.value = mutable
        _activeAlbum.value = _activeAlbum.value?.copy(tracks = mutable)

        when {
            index == currentIdx -> {
                val nextIdx = currentIdx.coerceIn(0, mutable.lastIndex)
                _activeTrackIndex.value = nextIdx
                playTrack(mutable[nextIdx], 0L)
            }
            index < currentIdx -> {
                _activeTrackIndex.value = (currentIdx - 1).coerceAtLeast(0)
            }
        }
    }

    fun moveQueueItem(fromIndex: Int, toIndex: Int) {
        if (fromIndex !in activePlaylist.indices || toIndex !in activePlaylist.indices || fromIndex == toIndex) return
        val mutable = activePlaylist.toMutableList()
        val item = mutable.removeAt(fromIndex)
        mutable.add(toIndex, item)

        val currentIdx = _activeTrackIndex.value
        val newCurrentIdx = when {
            currentIdx == fromIndex -> toIndex
            fromIndex < currentIdx && toIndex >= currentIdx -> currentIdx - 1
            fromIndex > currentIdx && toIndex <= currentIdx -> currentIdx + 1
            else -> currentIdx
        }

        activePlaylist = mutable
        _queue.value = mutable
        _activeTrackIndex.value = newCurrentIdx.coerceIn(0, mutable.lastIndex)
        _activeAlbum.value = _activeAlbum.value?.copy(tracks = mutable)
    }

    fun shuffleUpcomingQueue() {
        val currentIdx = _activeTrackIndex.value
        if (activePlaylist.size <= currentIdx + 2) return
        val head = activePlaylist.subList(0, currentIdx + 1)
        val tail = activePlaylist.subList(currentIdx + 1, activePlaylist.size).shuffled()
        val updated = head + tail
        activePlaylist = updated
        _queue.value = updated
        _activeAlbum.value = _activeAlbum.value?.copy(tracks = updated)
    }

    fun clearUpcomingQueue() {
        val currentIdx = _activeTrackIndex.value
        if (activePlaylist.isEmpty() || currentIdx !in activePlaylist.indices) return
        val updated = activePlaylist.subList(0, currentIdx + 1).toList()
        activePlaylist = updated
        _queue.value = updated
        _activeAlbum.value = _activeAlbum.value?.copy(tracks = updated)
    }

    fun removeTrackFromActivePlaylist(trackId: Long) {
        removeTracksFromActivePlaylist(setOf(trackId))
    }

    fun removeTracksFromActivePlaylist(trackIds: Set<Long>) {
        if (trackIds.isEmpty()) return
        val currentAlbum = _activeAlbum.value ?: return
        val updatedTracks = currentAlbum.tracks.filterNot { it.id in trackIds }
        if (updatedTracks.size == currentAlbum.tracks.size) return
        if (updatedTracks.isEmpty()) {
            clearActiveAlbum()
            return
        }
        val updatedAlbum = currentAlbum.copy(tracks = updatedTracks)
        _activeAlbum.value = updatedAlbum
        activePlaylist = updatedTracks
        _queue.value = updatedTracks

        val currentPlayingId = _currentTrack.value?.id
        if (currentPlayingId != null && currentPlayingId in trackIds) {
            val nextIdx = _activeTrackIndex.value.coerceIn(0, updatedTracks.size - 1)
            _activeTrackIndex.value = nextIdx
            playTrack(updatedTracks[nextIdx])
        } else {
            val newIdx = updatedTracks.indexOfFirst { it.id == currentPlayingId }
            if (newIdx >= 0) {
                _activeTrackIndex.value = newIdx
            }
        }
    }

    fun skipToNextTrack(): Boolean {
        if (activePlaylist.isEmpty()) return false
        val currentIdx = _activeTrackIndex.value
        val mode = _playMode.value
        val nextIdx = when {
            currentIdx + 1 < activePlaylist.size -> currentIdx + 1
            mode == PlayMode.REPEAT_ALL -> 0
            else -> return false
        }
        _activeTrackIndex.value = nextIdx
        playTrack(activePlaylist[nextIdx])
        return true
    }

    fun skipToPreviousTrack(): Boolean {
        if (activePlaylist.isEmpty()) return false
        if (_currentPositionMs.value > 3000L) {
            seekTo(0L)
            return true
        }
        val currentIdx = _activeTrackIndex.value
        val mode = _playMode.value
        val prevIdx = when {
            currentIdx > 0 -> currentIdx - 1
            mode == PlayMode.REPEAT_ALL -> activePlaylist.size - 1
            else -> 0
        }
        _activeTrackIndex.value = prevIdx
        playTrack(activePlaylist[prevIdx])
        return true
    }

    private fun handleTrackCompleted() {
        if (_stopAfterCurrentTrack.value) {
            _stopAfterCurrentTrack.value = false
            pause()
            seekTo(0L)
            return
        }

        val currentIdx = _activeTrackIndex.value
        when (_playMode.value) {
            PlayMode.REPEAT_ONE -> {
                val track = activePlaylist.getOrNull(currentIdx) ?: _currentTrack.value
                if (track != null) {
                    playTrack(track, 0L)
                }
            }
            PlayMode.REPEAT_ALL -> {
                if (activePlaylist.isNotEmpty()) {
                    val nextIdx = (currentIdx + 1) % activePlaylist.size
                    _activeTrackIndex.value = nextIdx
                    playTrack(activePlaylist[nextIdx], 0L)
                }
            }
            PlayMode.SEQUENCE, PlayMode.SHUFFLE -> {
                if (currentIdx + 1 < activePlaylist.size) {
                    val nextIdx = currentIdx + 1
                    _activeTrackIndex.value = nextIdx
                    playTrack(activePlaylist[nextIdx], 0L)
                } else {
                    stopPlayback()
                    _currentPositionMs.value = _durationMs.value
                    bumpStateVersion()
                    _activeAlbum.value?.let { completedAlbum ->
                        onAlbumCompletedListener?.invoke(completedAlbum)
                    }
                }
            }
        }
    }

    fun playTrack(
        track: AudioTrack,
        startPositionMs: Long = 0L,
        fadeInDurationMs: Long = 150L,
        preserveCrossfadeOut: Boolean = false
    ) {
        ensureProgressLoopRunning()
        if (!preserveCrossfadeOut) {
            cancelAndReleaseFadingOutPlayer()
        }
        _volume.value = readSystemMusicVolumeFraction()

        _currentTrack.value = track
        _durationMs.value = track.durationMs.coerceAtLeast(0L)
        _currentPositionMs.value = startPositionMs.coerceAtLeast(0L)
        bumpStateVersion()

        MusicPlaybackService.start(context)

        if (track.uriString.startsWith("sample://")) {
            stopExoPlayerOnly()
            startSynthesizedPlayback(track, startPositionMs)
        } else {
            stopPcmSynthOnly()
            startExoPlayerPlayback(track, startPositionMs, fadeInDurationMs)
        }
    }

    /**
     * Syncs the Now Playing volume slider directly with the device's STREAM_MUSIC media volume
     * so volume stays completely consistent across songs, hardware buttons, and app restarts.
     */
    fun setVolume(vol: Float) {
        val clamped = vol.coerceIn(0f, 1f)
        _volume.value = clamped
        audioManager?.let { am ->
            try {
                val max = am.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
                val targetStep = (clamped * max).roundToInt().coerceIn(0, max)
                val currentStep = am.getStreamVolume(AudioManager.STREAM_MUSIC)
                if (targetStep != currentStep) {
                    am.setStreamVolume(AudioManager.STREAM_MUSIC, targetStep, 0)
                }
            } catch (_: Exception) {}
        }

        val effectiveGain = computeEffectivePlayerGain()
        volumeRampJob?.cancel()
        runOnMain {
            try {
                exoPlayer?.volume = effectiveGain
            } catch (_: Exception) {}
        }
        try {
            pcmAudioTrack?.setVolume(effectiveGain)
        } catch (_: Exception) {}
    }

    private fun computeHeadroomFactor(settings: EqualizerSettings): Float {
        if (!hasActiveAudioFx(settings)) return 1.0f
        val maxBandBoost = settings.bandLevels.maxOrNull()?.coerceAtLeast(0f) ?: 0f
        val eqAttenuation = (maxBandBoost / 10f) * 0.24f
        val bassAttenuation = settings.bassBoost.coerceIn(0f, 1f) * 0.20f
        return (1.0f - eqAttenuation - bassAttenuation).coerceIn(0.60f, 1.0f)
    }

    private fun computeEffectivePlayerGain(): Float {
        if (_volume.value <= 0.001f) return 0f
        return computeHeadroomFactor(currentEqualizerSettings).coerceIn(0f, 1f)
    }

    private fun hasActiveAudioFx(settings: EqualizerSettings): Boolean {
        if (!settings.isEnabled) return false
        val hasBands = settings.bandLevels.any { abs(it) > 0.05f }
        return hasBands || settings.bassBoost > 0.01f || settings.virtualizer > 0.01f
    }

    private fun startVolumeFadeIn(player: ExoPlayer, generation: Long, rampDurationMs: Long = 150L) {
        volumeRampJob?.cancel()
        volumeRampJob = mainScope.launch {
            val steps = 10
            val stepDelay = (rampDurationMs / steps).coerceAtLeast(10L)
            for (step in 1..steps) {
                if (!isActive || playbackGeneration.get() != generation || exoPlayer !== player) {
                    return@launch
                }
                val t = step.toFloat() / steps.toFloat()
                // Smooth quadratic ease-in prevents any audible click, pop, or startup loudness spike
                val gain = computeEffectivePlayerGain() * (t * t)
                try {
                    player.volume = gain
                } catch (_: Exception) {
                    return@launch
                }
                if (step < steps) {
                    delay(stepDelay)
                }
            }
        }
    }

    private fun startExoPlayerPlayback(
        track: AudioTrack,
        startPositionMs: Long,
        fadeInDurationMs: Long = 150L
    ) {
        val generation = playbackGeneration.incrementAndGet()
        crossfadeTriggeredForGeneration = -1L
        runOnMain {
            if (playbackGeneration.get() != generation) return@runOnMain
            volumeRampJob?.cancel()
            try {
                val player = ensureExoPlayer()
                // Mute synchronously BEFORE preparing the new track so frame 0 is guaranteed silent
                player.volume = 0f
                pendingFadeInGeneration = generation
                pendingFadeInDurationMs = fadeInDurationMs.coerceIn(120L, 6000L)

                val targetSpeed = currentEqualizerSettings.playbackSpeed.coerceIn(0.5f, 2.0f)
                if (abs(targetSpeed - appliedPlaybackSpeed) > 0.01f) {
                    player.playbackParameters = PlaybackParameters(targetSpeed)
                    appliedPlaybackSpeed = targetSpeed
                }

                if (hasActiveAudioFx(currentEqualizerSettings)) {
                    if (activeAudioSessionId != C.AUDIO_SESSION_ID_UNSET && activeAudioSessionId != 0) {
                        syncAudioFxForSession(activeAudioSessionId, currentEqualizerSettings)
                    }
                } else {
                    releaseAudioFx()
                }

                val mediaItem = MediaItem.fromUri(Uri.parse(track.uriString))
                player.setMediaItem(mediaItem, startPositionMs.coerceAtLeast(0L))
                player.prepare()
                player.playWhenReady = true
            } catch (e: Exception) {
                e.printStackTrace()
                _isPlaying.value = false
                bumpStateVersion()
            }
        }
    }

    private fun startSynthesizedPlayback(track: AudioTrack, startPositionMs: Long) {
        stopPcmSynthOnly()
        isPcmRunning.set(true)
        _isPlaying.value = true
        _durationMs.value = track.durationMs.coerceAtLeast(1000L)
        _currentPositionMs.value = startPositionMs
        bumpStateVersion()

        val sampleRate = 44100
        val bufferSize = AndroidAudioTrack.getMinBufferSize(
            sampleRate,
            AudioFormat.CHANNEL_OUT_STEREO,
            AudioFormat.ENCODING_PCM_16BIT
        ).coerceAtLeast(4096)

        try {
            val audioTrack = AndroidAudioTrack.Builder()
                .setAudioAttributes(
                    PlatformAudioAttributes.Builder()
                        .setUsage(PlatformAudioAttributes.USAGE_MEDIA)
                        .setContentType(PlatformAudioAttributes.CONTENT_TYPE_MUSIC)
                        .build()
                )
                .setAudioFormat(
                    AudioFormat.Builder()
                        .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                        .setSampleRate(sampleRate)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_STEREO)
                        .build()
                )
                .setBufferSizeInBytes(bufferSize)
                .setTransferMode(AndroidAudioTrack.MODE_STREAM)
                .build()

            pcmAudioTrack = audioTrack
            audioTrack.setVolume(computeEffectivePlayerGain())
            if (hasActiveAudioFx(currentEqualizerSettings)) {
                setupAudioFx(audioTrack.audioSessionId)
            }
            audioTrack.play()

            pcmSynthesizerJob = bgScope.launch {
                val baseFreq = when {
                    track.title.contains("Midnight", true) -> 528f
                    track.title.contains("Obsidian", true) -> 396f
                    track.title.contains("Aurora", true) -> 639f
                    track.title.contains("Elysian", true) -> 440f
                    else -> 432f
                }
                var phase1 = 0.0
                var phase2 = 0.0
                var phase3 = 0.0
                var phaseLfo = 0.0
                val buffer = ShortArray(bufferSize / 2)

                while (isActive && isPcmRunning.get()) {
                    if (!_isPlaying.value) {
                        delay(50)
                        continue
                    }

                    val samplesCount = buffer.size / 2
                    val speed = currentEqualizerSettings.playbackSpeed
                    val freq1 = baseFreq * speed
                    val freq2 = baseFreq * 1.5f * speed
                    val freq3 = baseFreq * 0.5f * speed

                    for (i in 0 until samplesCount) {
                        val lfo = (sin(phaseLfo) * 0.35 + 0.65).toFloat()
                        val osc1 = sin(phase1) * 0.45
                        val osc2 = sin(phase2) * 0.25
                        val osc3 = sin(phase3) * 0.30
                        val sampleValue = ((osc1 + osc2 + osc3) * lfo * 14000)
                            .toInt()
                            .coerceIn(-32767, 32767)
                            .toShort()

                        buffer[i * 2] = sampleValue
                        buffer[i * 2 + 1] = sampleValue

                        phase1 += 2 * PI * freq1 / sampleRate
                        phase2 += 2 * PI * freq2 / sampleRate
                        phase3 += 2 * PI * freq3 / sampleRate
                        phaseLfo += 2 * PI * 0.2 / sampleRate
                    }

                    audioTrack.write(buffer, 0, buffer.size)

                    val nextMs = _currentPositionMs.value + ((samplesCount.toFloat() / sampleRate) * 1000).toLong()
                    _currentPositionMs.value = nextMs

                    if (nextMs >= _durationMs.value) {
                        _isPlaying.value = false
                        handleTrackCompleted()
                        break
                    }
                }
            }
        } catch (e: Exception) {
            e.printStackTrace()
            _isPlaying.value = false
        }
    }

    fun togglePlayPause() {
        if (_isPlaying.value) {
            pause()
        } else {
            resume()
        }
    }

    fun pause() {
        volumeRampJob?.cancel()
        _isPlaying.value = false
        runOnMain {
            try {
                exoPlayer?.pause()
            } catch (_: Exception) {}
        }
        cancelAndReleaseFadingOutPlayer()
        try {
            pcmAudioTrack?.let {
                if (it.playState == AndroidAudioTrack.PLAYSTATE_PLAYING) {
                    it.pause()
                }
            }
        } catch (_: Exception) {}
        bumpStateVersion()
    }

    fun resume() {
        val track = _currentTrack.value ?: return
        ensureProgressLoopRunning()
        _volume.value = readSystemMusicVolumeFraction()
        MusicPlaybackService.start(context)

        if (pcmAudioTrack != null && isPcmRunning.get()) {
            try {
                pcmAudioTrack?.setVolume(computeEffectivePlayerGain())
                pcmAudioTrack?.play()
                _isPlaying.value = true
                bumpStateVersion()
                return
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }

        runOnMain {
            val player = exoPlayer
            if (player != null && (player.playbackState == Player.STATE_READY || player.playbackState == Player.STATE_BUFFERING)) {
                val gen = playbackGeneration.get()
                player.volume = 0f
                pendingFadeInGeneration = gen
                player.play()
                _isPlaying.value = true
                bumpStateVersion()
                startVolumeFadeIn(player, gen, rampDurationMs = 90L)
            } else {
                val resumePos = if (_durationMs.value > 0L && _currentPositionMs.value >= _durationMs.value - 500L) {
                    0L
                } else {
                    _currentPositionMs.value
                }
                playTrack(track, resumePos)
            }
        }
    }

    fun seekTo(positionMs: Long) {
        val maxDur = _durationMs.value.coerceAtLeast(1000L)
        val bounded = positionMs.coerceIn(0L, maxDur)
        _currentPositionMs.value = bounded
        runOnMain {
            try {
                exoPlayer?.seekTo(bounded)
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
        bumpStateVersion()
    }

    fun seekRelative(deltaSeconds: Int) {
        val target = _currentPositionMs.value + (deltaSeconds * 1000L)
        seekTo(target)
    }

    private fun stopPcmSynthOnly() {
        isPcmRunning.set(false)
        pcmSynthesizerJob?.cancel()
        pcmSynthesizerJob = null
        try {
            pcmAudioTrack?.stop()
        } catch (_: Exception) {}
        try {
            pcmAudioTrack?.release()
        } catch (_: Exception) {}
        pcmAudioTrack = null
    }

    private fun stopExoPlayerOnly() {
        playbackGeneration.incrementAndGet()
        pendingFadeInGeneration = -1L
        volumeRampJob?.cancel()
        volumeRampJob = null
        runOnMain {
            try {
                exoPlayer?.volume = 0f
                exoPlayer?.stop()
                exoPlayer?.clearMediaItems()
            } catch (_: Exception) {}
        }
    }

    fun stopPlayback() {
        _isPlaying.value = false
        cancelAndReleaseFadingOutPlayer()
        stopPcmSynthOnly()
        stopExoPlayerOnly()
    }

    fun applyEqualizerSettings(settings: EqualizerSettings) {
        currentEqualizerSettings = settings
        runOnMain {
            val targetSpeed = settings.playbackSpeed.coerceIn(0.5f, 2.0f)
            if (abs(targetSpeed - appliedPlaybackSpeed) > 0.01f) {
                try {
                    exoPlayer?.playbackParameters = PlaybackParameters(targetSpeed)
                    appliedPlaybackSpeed = targetSpeed
                } catch (e: Exception) {
                    e.printStackTrace()
                }
            }

            val effectiveGain = computeEffectivePlayerGain()
            if (volumeRampJob?.isActive != true && pendingFadeInGeneration != playbackGeneration.get()) {
                try {
                    exoPlayer?.volume = effectiveGain
                } catch (_: Exception) {}
            }
            try {
                pcmAudioTrack?.setVolume(effectiveGain)
            } catch (_: Exception) {}

            if (!hasActiveAudioFx(settings)) {
                releaseAudioFx()
                return@runOnMain
            }

            if (activeAudioSessionId != C.AUDIO_SESSION_ID_UNSET && activeAudioSessionId != 0) {
                syncAudioFxForSession(activeAudioSessionId, settings)
            }
        }
    }

    @Suppress("DEPRECATION")
    private fun syncAudioFxForSession(sessionId: Int, settings: EqualizerSettings) {
        val needsEq = settings.bandLevels.any { abs(it) > 0.05f }
        val needsBass = settings.bassBoost > 0.01f
        val needsVirt = settings.virtualizer > 0.01f
        try {
            if (needsEq && equalizer == null) {
                equalizer = Equalizer(0, sessionId)
            } else if (!needsEq && equalizer != null) {
                try { equalizer?.release() } catch (_: Exception) {}
                equalizer = null
            }
            if (needsBass && bassBoost == null) {
                bassBoost = BassBoost(0, sessionId)
            } else if (!needsBass && bassBoost != null) {
                try { bassBoost?.release() } catch (_: Exception) {}
                bassBoost = null
            }
            if (needsVirt && virtualizer == null) {
                virtualizer = Virtualizer(0, sessionId)
            } else if (!needsVirt && virtualizer != null) {
                try { virtualizer?.release() } catch (_: Exception) {}
                virtualizer = null
            }
            applyAudioFxParams(settings)
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    @Suppress("DEPRECATION")
    private fun applyAudioFxParams(settings: EqualizerSettings) {
        equalizer?.let { eq ->
            try {
                val hasBands = settings.isEnabled && settings.bandLevels.any { abs(it) > 0.05f }
                eq.enabled = hasBands
                if (hasBands) {
                    val numBands = eq.numberOfBands.toInt()
                    val minRange = eq.bandLevelRange[0]
                    val maxRange = eq.bandLevelRange[1]
                    for (i in 0 until numBands.coerceAtMost(settings.bandLevels.size)) {
                        val normalized = (settings.bandLevels[i] / 10f).coerceIn(-1f, 1f)
                        val level = if (normalized >= 0f) {
                            (normalized * maxRange * 0.65f).toInt().toShort()
                        } else {
                            (-normalized * minRange * 0.85f).toInt().toShort()
                        }
                        eq.setBandLevel(i.toShort(), level)
                    }
                }
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }

        bassBoost?.let { bb ->
            try {
                val enableBass = settings.isEnabled && settings.bassBoost > 0.01f
                bb.enabled = enableBass
                if (enableBass && bb.strengthSupported) {
                    bb.setStrength((settings.bassBoost * 700).toInt().coerceIn(0, 700).toShort())
                }
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }

        virtualizer?.let { virt ->
            try {
                val enableVirt = settings.isEnabled && settings.virtualizer > 0.01f
                virt.enabled = enableVirt
                if (enableVirt && virt.strengthSupported) {
                    virt.setStrength((settings.virtualizer * 750).toInt().coerceIn(0, 750).toShort())
                }
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    private fun setupAudioFx(audioSessionId: Int) {
        releaseAudioFx()
        if (!hasActiveAudioFx(currentEqualizerSettings) || audioSessionId == C.AUDIO_SESSION_ID_UNSET || audioSessionId == 0) {
            return
        }
        syncAudioFxForSession(audioSessionId, currentEqualizerSettings)
    }

    private fun releaseAudioFx() {
        try {
            equalizer?.release()
        } catch (_: Exception) {}
        try {
            bassBoost?.release()
        } catch (_: Exception) {}
        try {
            virtualizer?.release()
        } catch (_: Exception) {}
        equalizer = null
        bassBoost = null
        virtualizer = null
    }

    fun startSleepTimer(minutes: Int) {
        sleepTimerJob?.cancel()
        _stopAfterCurrentTrack.value = false
        if (minutes <= 0) {
            _sleepTimerRemainingSeconds.value = null
            return
        }

        var remainingSecs = minutes * 60
        _sleepTimerRemainingSeconds.value = remainingSecs

        sleepTimerJob = mainScope.launch {
            while (remainingSecs > 0 && isActive) {
                delay(1000)
                remainingSecs--
                _sleepTimerRemainingSeconds.value = remainingSecs
            }
            if (remainingSecs <= 0 && isActive) {
                fadeAndPause()
                _sleepTimerRemainingSeconds.value = null
            }
        }
    }

    fun setStopAfterCurrentTrack(enabled: Boolean) {
        sleepTimerJob?.cancel()
        sleepTimerJob = null
        _sleepTimerRemainingSeconds.value = null
        _stopAfterCurrentTrack.value = enabled
    }

    fun cancelSleepTimer() {
        sleepTimerJob?.cancel()
        sleepTimerJob = null
        _sleepTimerRemainingSeconds.value = null
        _stopAfterCurrentTrack.value = false
    }

    private suspend fun fadeAndPause() {
        val originalGain = computeEffectivePlayerGain()
        for (i in 10 downTo 0) {
            val gain = (originalGain * (i / 10f)).coerceIn(0f, 1f)
            try {
                exoPlayer?.volume = gain
                pcmAudioTrack?.setVolume(gain)
            } catch (_: Exception) {}
            delay(100)
        }
        pause()
        try {
            exoPlayer?.volume = originalGain
            pcmAudioTrack?.setVolume(originalGain)
        } catch (_: Exception) {}
    }

    private fun ensureProgressLoopRunning() {
        if (progressTrackingJob?.isActive == true) return
        progressTrackingJob = mainScope.launch {
            var timeStep = 0f
            while (isActive) {
                delay(120)
                if (_isPlaying.value) {
                    exoPlayer?.let { player ->
                        if (!isPcmRunning.get() && player.isPlaying) {
                            val pos = player.currentPosition
                            val dur = player.duration
                            if (pos >= 0L) _currentPositionMs.value = pos
                            if (dur != C.TIME_UNSET && dur > 0L) _durationMs.value = dur

                            val cfSeconds = _crossfadeSeconds.value
                            if (cfSeconds > 0 && dur != C.TIME_UNSET && dur > 0L) {
                                val crossfadeMs = cfSeconds * 1000L
                                val remainingMs = dur - pos
                                val currentGen = playbackGeneration.get()
                                if (dur > crossfadeMs * 2 + 2000L &&
                                    remainingMs in 150L..crossfadeMs &&
                                    crossfadeTriggeredForGeneration != currentGen
                                ) {
                                    val nextIdx = resolveNextAutoAdvanceIndex()
                                    if (nextIdx != null) {
                                        crossfadeTriggeredForGeneration = currentGen
                                        beginCrossfadeToNextTrack(nextIdx, crossfadeMs)
                                    }
                                }
                            }
                        }
                    }

                    timeStep += 0.22f
                    val bassBoostMod = if (currentEqualizerSettings.isEnabled) currentEqualizerSettings.bassBoost * 0.3f else 0f
                    val mags = List(32) { index ->
                        val wave1 = sin(timeStep * 1.8f + index * 0.35f) * 0.4f + 0.5f
                        val wave2 = sin(timeStep * 3.2f - index * 0.2f) * 0.3f + 0.3f
                        val freqFactor = if (index < 8) (wave1 + bassBoostMod) else wave2
                        freqFactor.toFloat().coerceIn(0.08f, 1.0f)
                    }
                    _waveformMagnitudes.value = mags
                } else {
                    if (_waveformMagnitudes.value.firstOrNull() != 0.12f) {
                        _waveformMagnitudes.value = List(32) { 0.12f }
                    }
                }
            }
        }
    }

    fun release() {
        stopPlayback()
        releaseAudioFx()
        runOnMain {
            try {
                exoPlayer?.release()
            } catch (_: Exception) {}
            exoPlayer = null
            activeAudioSessionId = C.AUDIO_SESSION_ID_UNSET
        }
        try {
            context.contentResolver.unregisterContentObserver(systemVolumeObserver)
        } catch (_: Exception) {}
        sleepTimerJob?.cancel()
        sleepTimerJob = null
        _sleepTimerRemainingSeconds.value = null
        _stopAfterCurrentTrack.value = false
    }
}

package com.example.player

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioTrack as AndroidAudioTrack
import android.media.MediaPlayer
import android.media.PlaybackParams
import android.media.audiofx.BassBoost
import android.media.audiofx.Equalizer
import android.media.audiofx.Virtualizer
import android.net.Uri
import android.os.Build
import android.os.PowerManager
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
import kotlin.math.PI
import kotlin.math.sin

class AudioEngine(context: Context) {

    private val context = context.applicationContext
    private val engineScope = CoroutineScope(Dispatchers.Default + SupervisorJob())
    private val audioManager = this.context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
    private var audioFocusRequest: AudioFocusRequest? = null
    private var wasPlayingBeforeFocusLoss = false

    companion object {
        @Volatile
        private var instance: AudioEngine? = null

        fun getInstance(context: Context): AudioEngine {
            return instance ?: synchronized(this) {
                instance ?: AudioEngine(context.applicationContext).also { instance = it }
            }
        }
    }

    private var mediaPlayer: MediaPlayer? = null
    private var isMediaPlayerPrepared = false
    private var pcmAudioTrack: AndroidAudioTrack? = null
    private var pcmSynthesizerJob: Job? = null
    private val isPcmRunning = AtomicBoolean(false)

    private var equalizer: Equalizer? = null
    private var bassBoost: BassBoost? = null
    private var virtualizer: Virtualizer? = null

    // Album & Playlist State Flows (owned by singleton so background & reopen stay 100% in sync)
    private val _activeAlbum = MutableStateFlow<Album?>(null)
    val activeAlbum: StateFlow<Album?> = _activeAlbum.asStateFlow()

    private val _activeTrackIndex = MutableStateFlow(0)
    val activeTrackIndex: StateFlow<Int> = _activeTrackIndex.asStateFlow()

    private val _playMode = MutableStateFlow(PlayMode.SEQUENCE)
    val playMode: StateFlow<PlayMode> = _playMode.asStateFlow()

    // Player State Flows
    private val _currentTrack = MutableStateFlow<AudioTrack?>(null)
    val currentTrack: StateFlow<AudioTrack?> = _currentTrack.asStateFlow()

    private val _isPlaying = MutableStateFlow(false)
    val isPlaying: StateFlow<Boolean> = _isPlaying.asStateFlow()

    private val _currentPositionMs = MutableStateFlow(0L)
    val currentPositionMs: StateFlow<Long> = _currentPositionMs.asStateFlow()

    private val _durationMs = MutableStateFlow(0L)
    val durationMs: StateFlow<Long> = _durationMs.asStateFlow()

    private val _volume = MutableStateFlow(1.0f)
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

    init {
        MusicPlaybackService.audioEngineInstance = this
        ensureProgressLoopRunning()
    }

    private fun bumpStateVersion() {
        _playbackStateVersion.value = _playbackStateVersion.value + 1L
    }

    fun setOnAlbumCompletedListener(listener: ((Album) -> Unit)?) {
        onAlbumCompletedListener = listener
    }

    fun setPlayMode(mode: PlayMode) {
        _playMode.value = mode
    }

    fun playAlbum(album: Album, startTrackIndex: Int = 0, startPositionMs: Long = 0L) {
        if (album.tracks.isEmpty()) return
        val boundedIndex = startTrackIndex.coerceIn(0, album.tracks.size - 1)
        _activeAlbum.value = album
        activePlaylist = album.tracks
        _activeTrackIndex.value = boundedIndex
        val trackToPlay = album.tracks[boundedIndex]
        playTrack(trackToPlay, startPositionMs)
    }

    fun clearActiveAlbum() {
        stopPlayback()
        _activeAlbum.value = null
        activePlaylist = emptyList()
        _activeTrackIndex.value = 0
        _currentTrack.value = null
        _currentPositionMs.value = 0L
        _durationMs.value = 0L
        bumpStateVersion()
    }

    fun removeTrackFromActivePlaylist(trackId: Long) {
        val currentAlbum = _activeAlbum.value ?: return
        val updatedTracks = currentAlbum.tracks.filter { it.id != trackId }
        if (updatedTracks.isEmpty()) {
            clearActiveAlbum()
            return
        }
        val updatedAlbum = currentAlbum.copy(tracks = updatedTracks)
        _activeAlbum.value = updatedAlbum
        activePlaylist = updatedTracks

        val currentPlayingId = _currentTrack.value?.id
        if (currentPlayingId == trackId) {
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

    private val focusChangeListener = AudioManager.OnAudioFocusChangeListener { focusChange ->
        when (focusChange) {
            AudioManager.AUDIOFOCUS_LOSS -> {
                wasPlayingBeforeFocusLoss = false
                pause()
            }
            AudioManager.AUDIOFOCUS_LOSS_TRANSIENT -> {
                wasPlayingBeforeFocusLoss = _isPlaying.value
                pause()
            }
            AudioManager.AUDIOFOCUS_LOSS_TRANSIENT_CAN_DUCK -> {
                val ducked = (_volume.value * 0.25f).coerceIn(0.05f, 1f)
                try {
                    mediaPlayer?.setVolume(ducked, ducked)
                    pcmAudioTrack?.setVolume(ducked)
                } catch (_: Exception) {}
            }
            AudioManager.AUDIOFOCUS_GAIN -> {
                val vol = _volume.value
                try {
                    mediaPlayer?.setVolume(vol, vol)
                    pcmAudioTrack?.setVolume(vol)
                } catch (_: Exception) {}
                if (wasPlayingBeforeFocusLoss) {
                    wasPlayingBeforeFocusLoss = false
                    resume()
                }
            }
        }
    }

    private fun requestAudioFocus(): Boolean {
        if (audioManager == null) return true
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val audioAttributes = AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_MEDIA)
                .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                .build()
            val request = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN)
                .setAudioAttributes(audioAttributes)
                .setAcceptsDelayedFocusGain(true)
                .setOnAudioFocusChangeListener(focusChangeListener)
                .build()
            audioFocusRequest = request
            audioManager.requestAudioFocus(request) == AudioManager.AUDIOFOCUS_REQUEST_GRANTED
        } else {
            @Suppress("DEPRECATION")
            audioManager.requestAudioFocus(
                focusChangeListener,
                AudioManager.STREAM_MUSIC,
                AudioManager.AUDIOFOCUS_GAIN
            ) == AudioManager.AUDIOFOCUS_REQUEST_GRANTED
        }
    }

    private fun abandonAudioFocus() {
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                audioFocusRequest?.let { audioManager?.abandonAudioFocusRequest(it) }
            } else {
                @Suppress("DEPRECATION")
                audioManager?.abandonAudioFocus(focusChangeListener)
            }
        } catch (_: Exception) {}
    }

    fun playTrack(track: AudioTrack, startPositionMs: Long = 0L) {
        ensureProgressLoopRunning()
        stopPlayback()
        requestAudioFocus()

        _currentTrack.value = track
        _durationMs.value = track.durationMs.coerceAtLeast(0L)
        _currentPositionMs.value = startPositionMs.coerceAtLeast(0L)
        bumpStateVersion()

        MusicPlaybackService.start(context)

        if (track.uriString.startsWith("sample://")) {
            startSynthesizedPlayback(track, startPositionMs)
        } else {
            startMediaPlayerPlayback(track, startPositionMs)
        }
    }

    fun setVolume(vol: Float) {
        val clamped = vol.coerceIn(0f, 1f)
        _volume.value = clamped
        try {
            mediaPlayer?.setVolume(clamped, clamped)
            pcmAudioTrack?.setVolume(clamped)
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    private fun startMediaPlayerPlayback(track: AudioTrack, startPositionMs: Long) {
        isMediaPlayerPrepared = false
        try {
            val mp = MediaPlayer().apply {
                setWakeMode(context, PowerManager.PARTIAL_WAKE_LOCK)
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .build()
                )
                setDataSource(context, Uri.parse(track.uriString))
                val vol = _volume.value
                setVolume(vol, vol)
                setOnPreparedListener { player ->
                    if (mediaPlayer !== player) return@setOnPreparedListener
                    isMediaPlayerPrepared = true
                    val actualDur = player.duration.toLong()
                    if (actualDur > 0L) {
                        _durationMs.value = actualDur
                    }
                    if (startPositionMs > 0L && (actualDur <= 0L || startPositionMs < actualDur)) {
                        try {
                            player.seekTo(startPositionMs.toInt())
                        } catch (_: Exception) {}
                    }
                    setupAudioFx(player.audioSessionId)
                    player.start()
                    applySpeed(currentEqualizerSettings.playbackSpeed)
                    _isPlaying.value = true
                    bumpStateVersion()
                }
                setOnCompletionListener { player ->
                    if (mediaPlayer !== player) return@setOnCompletionListener
                    _isPlaying.value = false
                    handleTrackCompleted()
                }
                setOnErrorListener { player, _, _ ->
                    if (mediaPlayer !== player) return@setOnErrorListener true
                    isMediaPlayerPrepared = false
                    _isPlaying.value = false
                    bumpStateVersion()
                    true
                }
                prepareAsync()
            }
            mediaPlayer = mp
        } catch (e: Exception) {
            e.printStackTrace()
            _isPlaying.value = false
            bumpStateVersion()
        }
    }

    private fun startSynthesizedPlayback(track: AudioTrack, startPositionMs: Long) {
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
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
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
            audioTrack.setVolume(_volume.value)
            setupAudioFx(audioTrack.audioSessionId)
            audioTrack.play()

            pcmSynthesizerJob = engineScope.launch {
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
        _isPlaying.value = false
        try {
            mediaPlayer?.let {
                if (isMediaPlayerPrepared && it.isPlaying) {
                    it.pause()
                }
            }
        } catch (_: Exception) {}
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
        requestAudioFocus()
        MusicPlaybackService.start(context)

        val mp = mediaPlayer
        val pcm = pcmAudioTrack
        if (mp != null && isMediaPlayerPrepared) {
            try {
                mp.setVolume(_volume.value, _volume.value)
                mp.start()
                applySpeed(currentEqualizerSettings.playbackSpeed)
                _isPlaying.value = true
                bumpStateVersion()
                return
            } catch (e: Exception) {
                e.printStackTrace()
            }
        } else if (pcm != null && isPcmRunning.get()) {
            try {
                pcm.setVolume(_volume.value)
                pcm.play()
                _isPlaying.value = true
                bumpStateVersion()
                return
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }

        // Player was stopped/released (e.g. after album finished) — restart from current position or 0
        val resumePos = if (_durationMs.value > 0L && _currentPositionMs.value >= _durationMs.value - 500L) {
            0L
        } else {
            _currentPositionMs.value
        }
        playTrack(track, resumePos)
    }

    fun seekTo(positionMs: Long) {
        val maxDur = _durationMs.value.coerceAtLeast(1000L)
        val bounded = positionMs.coerceIn(0L, maxDur)
        _currentPositionMs.value = bounded
        mediaPlayer?.let { mp ->
            if (isMediaPlayerPrepared) {
                try {
                    mp.seekTo(bounded.toInt())
                } catch (e: Exception) {
                    e.printStackTrace()
                }
            }
        }
        bumpStateVersion()
    }

    fun seekRelative(deltaSeconds: Int) {
        val target = _currentPositionMs.value + (deltaSeconds * 1000L)
        seekTo(target)
    }

    fun stopPlayback() {
        _isPlaying.value = false
        isMediaPlayerPrepared = false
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

        val oldMp = mediaPlayer
        mediaPlayer = null
        try {
            oldMp?.stop()
        } catch (_: Exception) {}
        try {
            oldMp?.release()
        } catch (_: Exception) {}

        releaseAudioFx()
    }

    fun applyEqualizerSettings(settings: EqualizerSettings) {
        currentEqualizerSettings = settings
        applySpeed(settings.playbackSpeed)

        equalizer?.let { eq ->
            try {
                eq.enabled = settings.isEnabled
                val numBands = eq.numberOfBands.toInt()
                val minRange = eq.bandLevelRange[0]
                val maxRange = eq.bandLevelRange[1]
                for (i in 0 until numBands.coerceAtMost(settings.bandLevels.size)) {
                    val normalized = (settings.bandLevels[i] / 10f).coerceIn(-1f, 1f)
                    val level = if (normalized >= 0f) {
                        (normalized * maxRange).toInt().toShort()
                    } else {
                        (-normalized * minRange).toInt().toShort()
                    }
                    eq.setBandLevel(i.toShort(), level)
                }
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }

        bassBoost?.let { bb ->
            try {
                bb.enabled = settings.isEnabled && settings.bassBoost > 0f
                if (bb.strengthSupported) {
                    bb.setStrength((settings.bassBoost * 1000).toInt().coerceIn(0, 1000).toShort())
                }
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }

        virtualizer?.let { virt ->
            try {
                virt.enabled = settings.isEnabled && settings.virtualizer > 0f
                if (virt.strengthSupported) {
                    virt.setStrength((settings.virtualizer * 1000).toInt().coerceIn(0, 1000).toShort())
                }
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    private fun applySpeed(speed: Float) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            mediaPlayer?.let { mp ->
                if (!isMediaPlayerPrepared) return
                try {
                    val clamped = speed.coerceIn(0.5f, 2.0f)
                    if (mp.isPlaying) {
                        val params = mp.playbackParams ?: PlaybackParams()
                        params.speed = clamped
                        mp.playbackParams = params
                    }
                } catch (e: Exception) {
                    e.printStackTrace()
                }
            }
        }
    }

    private fun setupAudioFx(audioSessionId: Int) {
        releaseAudioFx()
        try {
            if (audioSessionId != 0) {
                equalizer = Equalizer(0, audioSessionId)
                bassBoost = BassBoost(0, audioSessionId)
                virtualizer = Virtualizer(0, audioSessionId)
                // Immediately apply saved bands, bass boost, and virtualizer levels
                applyEqualizerSettings(currentEqualizerSettings)
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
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

        sleepTimerJob = engineScope.launch {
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
        val originalVol = _volume.value
        for (i in 10 downTo 0) {
            val vol = (originalVol * (i / 10f)).coerceIn(0f, 1f)
            try {
                mediaPlayer?.setVolume(vol, vol)
                pcmAudioTrack?.setVolume(vol)
            } catch (_: Exception) {}
            delay(100)
        }
        pause()
        try {
            mediaPlayer?.setVolume(originalVol, originalVol)
            pcmAudioTrack?.setVolume(originalVol)
        } catch (_: Exception) {}
    }

    private fun ensureProgressLoopRunning() {
        if (progressTrackingJob?.isActive == true) return
        progressTrackingJob = engineScope.launch {
            var timeStep = 0f
            while (isActive) {
                delay(120)
                if (_isPlaying.value) {
                    mediaPlayer?.let { mp ->
                        if (isMediaPlayerPrepared) {
                            try {
                                if (mp.isPlaying) {
                                    val pos = mp.currentPosition.toLong()
                                    val dur = mp.duration.toLong()
                                    if (pos >= 0L) _currentPositionMs.value = pos
                                    if (dur > 0L) _durationMs.value = dur
                                }
                            } catch (_: Exception) {}
                        }
                    }

                    timeStep += 0.22f
                    val bassBoostMod = currentEqualizerSettings.bassBoost * 0.3f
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
        abandonAudioFocus()
        sleepTimerJob?.cancel()
        sleepTimerJob = null
        _sleepTimerRemainingSeconds.value = null
        _stopAfterCurrentTrack.value = false
    }
}

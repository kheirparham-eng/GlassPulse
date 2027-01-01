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
import java.util.concurrent.atomic.AtomicLong
import kotlin.math.PI
import kotlin.math.abs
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
    private var activeAudioSessionId: Int = 0
    private var appliedPlaybackSpeed: Float = 1.0f
    private val playbackGeneration = AtomicLong(0L)
    private var volumeRampJob: Job? = null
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
                volumeRampJob?.cancel()
                val ducked = (computeEffectiveVolume() * 0.25f).coerceIn(0.05f, 1f)
                try {
                    mediaPlayer?.setVolume(ducked, ducked)
                    pcmAudioTrack?.setVolume(ducked)
                } catch (_: Exception) {}
            }
            AudioManager.AUDIOFOCUS_GAIN -> {
                val vol = computeEffectiveVolume()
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
        volumeRampJob?.cancel()
        val effective = computeEffectiveVolume()
        try {
            mediaPlayer?.setVolume(effective, effective)
            pcmAudioTrack?.setVolume(effective)
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    private fun computeHeadroomFactor(settings: EqualizerSettings): Float {
        if (!hasActiveAudioFx(settings)) return 1.0f
        val maxBandBoost = settings.bandLevels.maxOrNull()?.coerceAtLeast(0f) ?: 0f
        val eqAttenuation = (maxBandBoost / 10f) * 0.24f
        val bassAttenuation = settings.bassBoost.coerceIn(0f, 1f) * 0.20f
        return (1.0f - eqAttenuation - bassAttenuation).coerceIn(0.60f, 1.0f)
    }

    private fun computeEffectiveVolume(): Float {
        return (_volume.value * computeHeadroomFactor(currentEqualizerSettings)).coerceIn(0f, 1f)
    }

    private fun hasActiveAudioFx(settings: EqualizerSettings): Boolean {
        if (!settings.isEnabled) return false
        val hasBands = settings.bandLevels.any { abs(it) > 0.05f }
        return hasBands || settings.bassBoost > 0.01f || settings.virtualizer > 0.01f
    }

    private fun startVolumeFadeIn(player: MediaPlayer, generation: Long, settleDelayMs: Long = 40L, rampDurationMs: Long = 150L) {
        volumeRampJob?.cancel()
        volumeRampJob = engineScope.launch {
            if (settleDelayMs > 0L) {
                delay(settleDelayMs)
            }
            val steps = 10
            val stepDelay = (rampDurationMs / steps).coerceAtLeast(10L)
            for (step in 1..steps) {
                if (!isActive || playbackGeneration.get() != generation || mediaPlayer !== player || !_isPlaying.value) {
                    return@launch
                }
                val t = step.toFloat() / steps.toFloat()
                // Smooth quadratic ease-in prevents any audible click or initial volume spike
                val vol = computeEffectiveVolume() * (t * t)
                try {
                    player.setVolume(vol, vol)
                } catch (_: Exception) {
                    return@launch
                }
                if (step < steps) {
                    delay(stepDelay)
                }
            }
        }
    }

    private fun startMediaPlayerPlayback(track: AudioTrack, startPositionMs: Long) {
        isMediaPlayerPrepared = false
        appliedPlaybackSpeed = 1.0f
        val generation = playbackGeneration.incrementAndGet()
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
                // Start muted so codec priming & optional DSP attachment never cause an initial loud pop or noise burst
                setVolume(0f, 0f)
                setOnPreparedListener { player ->
                    if (mediaPlayer !== player || playbackGeneration.get() != generation) {
                        try {
                            player.release()
                        } catch (_: Exception) {}
                        return@setOnPreparedListener
                    }
                    isMediaPlayerPrepared = true
                    activeAudioSessionId = player.audioSessionId
                    val actualDur = player.duration.toLong()
                    if (actualDur > 0L) {
                        _durationMs.value = actualDur
                    }
                    if (startPositionMs > 0L && (actualDur <= 0L || startPositionMs < actualDur)) {
                        try {
                            player.seekTo(startPositionMs.toInt())
                        } catch (_: Exception) {}
                    }
                    // Only attach native DSP effects if the user actually enabled non-flat EQ/Bass/Spatial
                    if (hasActiveAudioFx(currentEqualizerSettings)) {
                        setupAudioFx(player.audioSessionId)
                    } else {
                        releaseAudioFx()
                    }
                    player.setVolume(0f, 0f)
                    player.start()
                    // Only invoke PlaybackParams when speed actually differs from 1.0x (avoids AudioTrack mid-stream glitch)
                    if (abs(currentEqualizerSettings.playbackSpeed - 1.0f) > 0.01f) {
                        applySpeed(currentEqualizerSettings.playbackSpeed)
                    }
                    _isPlaying.value = true
                    bumpStateVersion()
                    startVolumeFadeIn(player, generation)
                }
                setOnCompletionListener { player ->
                    if (mediaPlayer !== player || playbackGeneration.get() != generation) return@setOnCompletionListener
                    _isPlaying.value = false
                    handleTrackCompleted()
                }
                setOnErrorListener { player, _, _ ->
                    if (mediaPlayer !== player || playbackGeneration.get() != generation) return@setOnErrorListener true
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
        volumeRampJob?.cancel()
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
                val gen = playbackGeneration.get()
                mp.setVolume(0f, 0f)
                mp.start()
                if (abs(currentEqualizerSettings.playbackSpeed - appliedPlaybackSpeed) > 0.01f) {
                    applySpeed(currentEqualizerSettings.playbackSpeed)
                }
                _isPlaying.value = true
                bumpStateVersion()
                startVolumeFadeIn(mp, gen, settleDelayMs = 15L, rampDurationMs = 90L)
                return
            } catch (e: Exception) {
                e.printStackTrace()
            }
        } else if (pcm != null && isPcmRunning.get()) {
            try {
                pcm.setVolume(computeEffectiveVolume())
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
        playbackGeneration.incrementAndGet()
        volumeRampJob?.cancel()
        volumeRampJob = null
        _isPlaying.value = false
        isMediaPlayerPrepared = false
        activeAudioSessionId = 0
        appliedPlaybackSpeed = 1.0f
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
            oldMp?.setVolume(0f, 0f)
        } catch (_: Exception) {}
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
        if (abs(settings.playbackSpeed - appliedPlaybackSpeed) > 0.01f) {
            applySpeed(settings.playbackSpeed)
        }

        val effectiveVol = computeEffectiveVolume()
        if (volumeRampJob?.isActive != true) {
            try {
                mediaPlayer?.setVolume(effectiveVol, effectiveVol)
                pcmAudioTrack?.setVolume(effectiveVol)
            } catch (_: Exception) {}
        }

        if (!hasActiveAudioFx(settings)) {
            releaseAudioFx()
            return
        }

        if (activeAudioSessionId != 0 && isMediaPlayerPrepared) {
            val needsEq = settings.bandLevels.any { abs(it) > 0.05f }
            val needsBass = settings.bassBoost > 0.01f
            val needsVirt = settings.virtualizer > 0.01f
            try {
                if (needsEq && equalizer == null) {
                    equalizer = Equalizer(0, activeAudioSessionId)
                } else if (!needsEq && equalizer != null) {
                    try { equalizer?.release() } catch (_: Exception) {}
                    equalizer = null
                }
                if (needsBass && bassBoost == null) {
                    bassBoost = BassBoost(0, activeAudioSessionId)
                } else if (!needsBass && bassBoost != null) {
                    try { bassBoost?.release() } catch (_: Exception) {}
                    bassBoost = null
                }
                @Suppress("DEPRECATION")
                if (needsVirt && virtualizer == null) {
                    virtualizer = Virtualizer(0, activeAudioSessionId)
                } else if (!needsVirt && virtualizer != null) {
                    try { virtualizer?.release() } catch (_: Exception) {}
                    virtualizer = null
                }
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }

        applyAudioFxParams(settings)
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
                        // Limit positive boost to 65% of hardware range to avoid digital clipping & distortion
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
                    // Cap strength at 700/1000 so low frequencies stay punchy without harsh clipping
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

    private fun applySpeed(speed: Float) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            mediaPlayer?.let { mp ->
                if (!isMediaPlayerPrepared) return
                try {
                    val clamped = speed.coerceIn(0.5f, 2.0f)
                    if (abs(clamped - appliedPlaybackSpeed) < 0.01f) return
                    if (mp.isPlaying) {
                        val params = mp.playbackParams ?: PlaybackParams()
                        params.speed = clamped
                        mp.playbackParams = params
                        appliedPlaybackSpeed = clamped
                    }
                } catch (e: Exception) {
                    e.printStackTrace()
                }
            }
        }
    }

    @Suppress("DEPRECATION")
    private fun setupAudioFx(audioSessionId: Int) {
        releaseAudioFx()
        if (!hasActiveAudioFx(currentEqualizerSettings) || audioSessionId == 0) return
        try {
            if (currentEqualizerSettings.bandLevels.any { abs(it) > 0.05f }) {
                equalizer = Equalizer(0, audioSessionId)
            }
            if (currentEqualizerSettings.bassBoost > 0.01f) {
                bassBoost = BassBoost(0, audioSessionId)
            }
            if (currentEqualizerSettings.virtualizer > 0.01f) {
                virtualizer = Virtualizer(0, audioSessionId)
            }
            applyAudioFxParams(currentEqualizerSettings)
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

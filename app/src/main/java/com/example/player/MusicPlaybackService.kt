package com.example.player

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ServiceInfo
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.drawable.BitmapDrawable
import android.media.AudioManager
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import android.os.SystemClock
import android.support.v4.media.MediaMetadataCompat
import android.support.v4.media.session.MediaSessionCompat
import android.support.v4.media.session.PlaybackStateCompat
import android.util.Size
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import androidx.media.app.NotificationCompat.MediaStyle
import coil.imageLoader
import coil.request.ImageRequest
import coil.request.SuccessResult
import com.example.MainActivity
import com.example.R
import com.example.model.AudioTrack
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class MusicPlaybackService : Service() {

    private val serviceJob = SupervisorJob()
    private val serviceScope = CoroutineScope(Dispatchers.Main + serviceJob)
    private var wakeLock: PowerManager.WakeLock? = null
    private var notificationManager: NotificationManager? = null
    private var mediaSession: MediaSessionCompat? = null
    private var notificationUpdateJob: Job? = null

    private var cachedArtTrackId: Long? = null
    private var cachedArtBitmap: Bitmap? = null
    private var isNoisyReceiverRegistered = false

    private val becomingNoisyReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            if (intent?.action == AudioManager.ACTION_AUDIO_BECOMING_NOISY) {
                audioEngineInstance?.pause()
            }
        }
    }

    companion object {
        const val NOTIFICATION_ID = 2001
        const val CHANNEL_ID = "glasspulse_playback_channel"
        const val ACTION_PLAY = "com.example.ACTION_PLAY"
        const val ACTION_PAUSE = "com.example.ACTION_PAUSE"
        const val ACTION_TOGGLE = "com.example.ACTION_TOGGLE"
        const val ACTION_NEXT = "com.example.ACTION_NEXT"
        const val ACTION_PREVIOUS = "com.example.ACTION_PREVIOUS"
        const val ACTION_STOP = "com.example.ACTION_STOP"
        const val ACTION_CLOSE = "com.example.ACTION_CLOSE"
        const val EXTRA_OPEN_NOW_PLAYING = "extra_open_now_playing"

        @Volatile
        var audioEngineInstance: AudioEngine? = null

        fun start(context: Context) {
            val intent = Intent(context, MusicPlaybackService::class.java)
            try {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    context.startForegroundService(intent)
                } else {
                    context.startService(intent)
                }
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }

        fun stop(context: Context) {
            val intent = Intent(context, MusicPlaybackService::class.java)
            context.stopService(intent)
        }
    }

    override fun onCreate() {
        super.onCreate()
        if (audioEngineInstance == null) {
            audioEngineInstance = AudioEngine.getInstance(applicationContext)
        }
        notificationManager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        createNotificationChannel()
        initMediaSession()
        registerNoisyReceiver()

        // Immediately promote to foreground to satisfy Android 8+ / 14+ foreground service contracts
        val engine = audioEngineInstance
        val initialTrack = engine?.currentTrack?.value
        val initialPlaying = engine?.isPlaying?.value ?: false
        val initialNotification = buildNotification(initialTrack, initialPlaying, null)
        startForegroundSafe(initialNotification)

        observeAudioEngine()
    }

    private fun registerNoisyReceiver() {
        if (isNoisyReceiverRegistered) return
        try {
            val filter = IntentFilter(AudioManager.ACTION_AUDIO_BECOMING_NOISY)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                registerReceiver(becomingNoisyReceiver, filter, Context.RECEIVER_NOT_EXPORTED)
            } else {
                registerReceiver(becomingNoisyReceiver, filter)
            }
            isNoisyReceiverRegistered = true
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    private fun unregisterNoisyReceiver() {
        if (!isNoisyReceiverRegistered) return
        try {
            unregisterReceiver(becomingNoisyReceiver)
            isNoisyReceiverRegistered = false
        } catch (_: Exception) {}
    }

    private fun startForegroundSafe(notification: Notification) {
        try {
            val serviceType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK
            } else {
                0
            }
            ServiceCompat.startForeground(this, NOTIFICATION_ID, notification, serviceType)
        } catch (e: Exception) {
            e.printStackTrace()
            try {
                notificationManager?.notify(NOTIFICATION_ID, notification)
            } catch (_: Exception) {}
        }
    }

    private fun initMediaSession() {
        mediaSession = MediaSessionCompat(this, "GlassPulseMediaSession").apply {
            setCallback(object : MediaSessionCompat.Callback() {
                override fun onPlay() {
                    audioEngineInstance?.resume()
                }

                override fun onPause() {
                    audioEngineInstance?.pause()
                }

                override fun onSkipToNext() {
                    audioEngineInstance?.skipToNextTrack()
                }

                override fun onSkipToPrevious() {
                    audioEngineInstance?.skipToPreviousTrack()
                }

                override fun onSeekTo(pos: Long) {
                    audioEngineInstance?.seekTo(pos)
                }

                override fun onStop() {
                    stopAndDismissService()
                }
            })
            isActive = true
        }
    }

    private fun updateMediaSessionState(
        track: AudioTrack?,
        isPlaying: Boolean,
        currentPositionMs: Long,
        durationMs: Long,
        albumArt: Bitmap?
    ) {
        val session = mediaSession ?: return

        val state = when {
            track == null -> PlaybackStateCompat.STATE_NONE
            isPlaying -> PlaybackStateCompat.STATE_PLAYING
            else -> PlaybackStateCompat.STATE_PAUSED
        }
        val speed = if (isPlaying) {
            audioEngineInstance?.currentEqualizerSettings?.playbackSpeed ?: 1.0f
        } else {
            0.0f
        }
        val actions = PlaybackStateCompat.ACTION_PLAY or
                PlaybackStateCompat.ACTION_PAUSE or
                PlaybackStateCompat.ACTION_PLAY_PAUSE or
                PlaybackStateCompat.ACTION_SKIP_TO_NEXT or
                PlaybackStateCompat.ACTION_SKIP_TO_PREVIOUS or
                PlaybackStateCompat.ACTION_SEEK_TO or
                PlaybackStateCompat.ACTION_STOP

        val playbackState = PlaybackStateCompat.Builder()
            .setActions(actions)
            .setState(state, currentPositionMs.coerceAtLeast(0L), speed, SystemClock.elapsedRealtime())
            .build()
        session.setPlaybackState(playbackState)

        val effectiveDuration = if (durationMs > 0L) durationMs else (track?.durationMs ?: 0L)
        val metadataBuilder = MediaMetadataCompat.Builder()
            .putString(MediaMetadataCompat.METADATA_KEY_TITLE, track?.title ?: "GlassPulse Audio")
            .putString(MediaMetadataCompat.METADATA_KEY_ARTIST, track?.artist ?: "Ready to play")
            .putString(MediaMetadataCompat.METADATA_KEY_ALBUM, track?.album ?: "")
            .putLong(MediaMetadataCompat.METADATA_KEY_DURATION, effectiveDuration)

        if (albumArt != null) {
            metadataBuilder.putBitmap(MediaMetadataCompat.METADATA_KEY_ALBUM_ART, albumArt)
            metadataBuilder.putBitmap(MediaMetadataCompat.METADATA_KEY_ART, albumArt)
            metadataBuilder.putBitmap(MediaMetadataCompat.METADATA_KEY_DISPLAY_ICON, albumArt)
        }

        session.setMetadata(metadataBuilder.build())
    }

    private fun updateWakeLock(isPlaying: Boolean) {
        if (isPlaying) {
            acquireWakeLock()
        } else {
            releaseWakeLock()
        }
    }

    private fun acquireWakeLock() {
        try {
            if (wakeLock == null) {
                val powerManager = getSystemService(Context.POWER_SERVICE) as PowerManager
                wakeLock = powerManager.newWakeLock(
                    PowerManager.PARTIAL_WAKE_LOCK,
                    "GlassPulse:PlaybackWakeLock"
                ).apply {
                    setReferenceCounted(false)
                }
            }
            if (wakeLock?.isHeld != true) {
                wakeLock?.acquire(12 * 60 * 60 * 1000L)
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    private fun releaseWakeLock() {
        try {
            if (wakeLock?.isHeld == true) {
                wakeLock?.release()
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    private fun observeAudioEngine() {
        val engine = audioEngineInstance ?: return
        serviceScope.launch {
            combine(
                engine.currentTrack,
                engine.isPlaying,
                engine.durationMs,
                engine.playbackStateVersion
            ) { track, isPlaying, durationMs, _ ->
                NotificationSnapshot(track, isPlaying, durationMs)
            }.collectLatest { snapshot ->
                updateWakeLock(snapshot.isPlaying)
                scheduleNotificationUpdate(snapshot.track, snapshot.isPlaying, snapshot.durationMs)
            }
        }
    }

    private data class NotificationSnapshot(
        val track: AudioTrack?,
        val isPlaying: Boolean,
        val durationMs: Long
    )

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val engine = audioEngineInstance ?: AudioEngine.getInstance(applicationContext).also {
            audioEngineInstance = it
        }

        when (intent?.action) {
            ACTION_STOP, ACTION_CLOSE -> {
                stopAndDismissService()
                return START_NOT_STICKY
            }
            ACTION_PLAY -> {
                // Ensure foreground is satisfied immediately if started via startForegroundService
                startForegroundSafe(
                    buildNotification(
                        engine.currentTrack.value,
                        true,
                        if (cachedArtTrackId == engine.currentTrack.value?.id) cachedArtBitmap else null
                    )
                )
                engine.resume()
            }
            ACTION_PAUSE -> {
                engine.pause()
            }
            ACTION_TOGGLE -> {
                val willPlay = !engine.isPlaying.value
                if (willPlay) {
                    startForegroundSafe(
                        buildNotification(
                            engine.currentTrack.value,
                            true,
                            if (cachedArtTrackId == engine.currentTrack.value?.id) cachedArtBitmap else null
                        )
                    )
                }
                engine.togglePlayPause()
            }
            ACTION_NEXT -> {
                startForegroundSafe(
                    buildNotification(
                        engine.currentTrack.value,
                        true,
                        if (cachedArtTrackId == engine.currentTrack.value?.id) cachedArtBitmap else null
                    )
                )
                engine.skipToNextTrack()
            }
            ACTION_PREVIOUS -> {
                startForegroundSafe(
                    buildNotification(
                        engine.currentTrack.value,
                        true,
                        if (cachedArtTrackId == engine.currentTrack.value?.id) cachedArtBitmap else null
                    )
                )
                engine.skipToPreviousTrack()
            }
            else -> {
                val track = engine.currentTrack.value
                val playing = engine.isPlaying.value
                val art = if (track != null && cachedArtTrackId == track.id) cachedArtBitmap else null
                startForegroundSafe(buildNotification(track, playing, art))
            }
        }

        return START_STICKY
    }

    private fun stopAndDismissService() {
        try {
            audioEngineInstance?.pause()
        } catch (_: Exception) {}
        releaseWakeLock()
        try {
            ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
        } catch (_: Exception) {}
        try {
            notificationManager?.cancel(NOTIFICATION_ID)
        } catch (_: Exception) {}
        stopSelf()
    }

    override fun onTaskRemoved(rootIntent: Intent?) {
        super.onTaskRemoved(rootIntent)
        val engine = audioEngineInstance
        if (engine?.isPlaying?.value == true) {
            // Keep music running smoothly in foreground service when user swipes away recents card
            val track = engine.currentTrack.value
            val art = if (track != null && cachedArtTrackId == track.id) cachedArtBitmap else null
            startForegroundSafe(buildNotification(track, true, art))
        } else {
            // If paused when app is dismissed, cleanly stop the service so no ghost notification remains
            stopAndDismissService()
        }
    }

    private fun scheduleNotificationUpdate(track: AudioTrack?, isPlaying: Boolean, durationMs: Long) {
        notificationUpdateJob?.cancel()
        notificationUpdateJob = serviceScope.launch {
            val pos = audioEngineInstance?.currentPositionMs?.value ?: 0L

            if (track == null) {
                updateMediaSessionState(null, false, 0L, 0L, null)
                stopAndDismissService()
                return@launch
            }

            // Use cached art if same track, otherwise immediately post notification then fetch art asynchronously
            val existingArt = if (cachedArtTrackId == track.id) cachedArtBitmap else null
            updateMediaSessionState(track, isPlaying, pos, durationMs, existingArt)
            postNotification(track, isPlaying, existingArt)

            if (cachedArtTrackId != track.id) {
                val loadedArt = loadAlbumArtBitmap(track)
                // Only apply if track hasn't changed while loading
                if (audioEngineInstance?.currentTrack?.value?.id == track.id) {
                    cachedArtTrackId = track.id
                    cachedArtBitmap = loadedArt
                    val latestPlaying = audioEngineInstance?.isPlaying?.value ?: isPlaying
                    val latestPos = audioEngineInstance?.currentPositionMs?.value ?: pos
                    val latestDur = audioEngineInstance?.durationMs?.value ?: durationMs
                    updateMediaSessionState(track, latestPlaying, latestPos, latestDur, loadedArt)
                    postNotification(track, latestPlaying, loadedArt)
                }
            }
        }
    }

    private fun postNotification(track: AudioTrack?, isPlaying: Boolean, albumArt: Bitmap?) {
        val notification = buildNotification(track, isPlaying, albumArt)
        try {
            if (isPlaying) {
                startForegroundSafe(notification)
            } else {
                ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_DETACH)
                notificationManager?.notify(NOTIFICATION_ID, notification)
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    private suspend fun loadAlbumArtBitmap(track: AudioTrack): Bitmap? = withContext(Dispatchers.IO) {
        // 1. Try albumArtUri via Coil
        val artUri = track.albumArtUri
        if (!artUri.isNullOrBlank() && !artUri.startsWith("sample://")) {
            try {
                val req = ImageRequest.Builder(this@MusicPlaybackService)
                    .data(artUri)
                    .size(512, 512)
                    .allowHardware(false)
                    .build()
                val result = this@MusicPlaybackService.imageLoader.execute(req)
                if (result is SuccessResult) {
                    val bmp = (result.drawable as? BitmapDrawable)?.bitmap
                    if (bmp != null) return@withContext bmp
                }
            } catch (_: Exception) {}
        }

        // 2. Fallback on Android 10+: ContentResolver.loadThumbnail on the track's own content URI
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q && track.uriString.startsWith("content://")) {
            try {
                val bmp = contentResolver.loadThumbnail(Uri.parse(track.uriString), Size(512, 512), null)
                if (bmp != null) return@withContext bmp
            } catch (_: Exception) {}
        }

        // 3. Fallback: Embedded ID3 artwork via MediaMetadataRetriever
        if (!track.uriString.startsWith("sample://")) {
            val retriever = MediaMetadataRetriever()
            try {
                retriever.setDataSource(this@MusicPlaybackService, Uri.parse(track.uriString))
                val bytes = retriever.embeddedPicture
                if (bytes != null && bytes.isNotEmpty()) {
                    return@withContext BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
                }
            } catch (_: Exception) {
            } finally {
                try {
                    retriever.release()
                } catch (_: Exception) {}
            }
        }

        null
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Music Playback",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Controls and status for active music playback"
                setShowBadge(false)
                setSound(null, null)
                enableVibration(false)
                lockscreenVisibility = Notification.VISIBILITY_PUBLIC
            }
            notificationManager?.createNotificationChannel(channel)
        }
    }

    private fun createServicePendingIntent(action: String, requestCode: Int, foreground: Boolean): PendingIntent {
        val intent = Intent(this, MusicPlaybackService::class.java).apply {
            this.action = action
        }
        val flags = PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        return if (foreground && Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            PendingIntent.getForegroundService(this, requestCode, intent, flags)
        } else {
            PendingIntent.getService(this, requestCode, intent, flags)
        }
    }

    private fun buildNotification(
        track: AudioTrack?,
        isPlaying: Boolean,
        albumArt: Bitmap?
    ): Notification {
        val openAppIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(EXTRA_OPEN_NOW_PLAYING, true)
        }
        val pendingOpenApp = PendingIntent.getActivity(
            this,
            0,
            openAppIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val pendingPrev = createServicePendingIntent(ACTION_PREVIOUS, 1, foreground = true)
        val pendingToggle = createServicePendingIntent(ACTION_TOGGLE, 2, foreground = !isPlaying)
        val pendingNext = createServicePendingIntent(ACTION_NEXT, 3, foreground = true)
        val pendingClose = createServicePendingIntent(ACTION_CLOSE, 4, foreground = false)

        val title = track?.title ?: "GlassPulse Audio"
        val subtitle = track?.artist ?: "Ready to play"
        val playPauseIcon = if (isPlaying) android.R.drawable.ic_media_pause else android.R.drawable.ic_media_play

        val mediaStyle = MediaStyle()
            .setShowActionsInCompactView(0, 1, 2)
            .setShowCancelButton(true)
            .setCancelButtonIntent(pendingClose)

        mediaSession?.let {
            mediaStyle.setMediaSession(it.sessionToken)
        }

        val builder = NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle(title)
            .setContentText(subtitle)
            .setSubText(track?.album?.takeIf { it.isNotBlank() })
            .setSmallIcon(R.drawable.ic_notification_music)
            .setContentIntent(pendingOpenApp)
            .setDeleteIntent(pendingClose)
            .setCategory(NotificationCompat.CATEGORY_TRANSPORT)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setOngoing(isPlaying)
            .setSilent(true)
            .setOnlyAlertOnce(true)
            .setShowWhen(false)
            .setStyle(mediaStyle)
            .addAction(android.R.drawable.ic_media_previous, "Previous", pendingPrev)
            .addAction(playPauseIcon, if (isPlaying) "Pause" else "Play", pendingToggle)
            .addAction(android.R.drawable.ic_media_next, "Next", pendingNext)
            .addAction(android.R.drawable.ic_menu_close_clear_cancel, "Close", pendingClose)

        if (albumArt != null) {
            builder.setLargeIcon(albumArt)
        }

        return builder.build()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onDestroy() {
        super.onDestroy()
        notificationUpdateJob?.cancel()
        serviceJob.cancel()
        unregisterNoisyReceiver()
        releaseWakeLock()
        mediaSession?.let {
            it.isActive = false
            it.release()
        }
        mediaSession = null
    }
}

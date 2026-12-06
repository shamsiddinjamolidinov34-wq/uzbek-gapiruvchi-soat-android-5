package uz.gapiruvchisoat.app

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioTrack
import android.media.session.MediaSession
import android.media.session.PlaybackState
import android.os.Build
import android.os.IBinder
import android.os.PowerManager

class ScreenOffVolumeService : Service() {

    companion object {
        private const val CHANNEL_ID = "gapiruvchi_soat_fg_channel"
        private const val NOTIF_ID = 2001
        private const val VOLUME_CHANGED_ACTION = "android.media.VOLUME_CHANGED_ACTION"

        fun start(context: Context) {
            val intent = Intent(context, ScreenOffVolumeService::class.java)
            context.startForegroundService(intent)
        }

        fun stop(context: Context) {
            val intent = Intent(context, ScreenOffVolumeService::class.java)
            context.stopService(intent)
        }
    }

    private var mediaSession: MediaSession? = null
    private var silentTrack: AudioTrack? = null
    private var lastRaiseTime = 0L
    private var raiseCount = 0

    private val volumeReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent?) {
            if (intent?.action != VOLUME_CHANGED_ACTION) return
            if (!PrefsManager.isVolumeButtonEnabled(context)) return

            val streamType = intent.getIntExtra("android.media.EXTRA_VOLUME_STREAM_TYPE", -1)
            val newVol = intent.getIntExtra("android.media.EXTRA_VOLUME_STREAM_VALUE", -1)
            val prevVol = intent.getIntExtra("android.media.EXTRA_VOLUME_STREAM_PREV_VALUE", -1)

            if ((streamType == AudioManager.STREAM_MUSIC || streamType == AudioManager.STREAM_RING)
                && newVol > prevVol && prevVol >= 0
            ) {
                val now = System.currentTimeMillis()
                if (now - lastRaiseTime <= 700L) {
                    raiseCount++
                } else {
                    raiseCount = 1
                }
                lastRaiseTime = now

                if (raiseCount >= 2) {
                    raiseCount = 0
                    triggerSpeakWithWakeLock()
                }
            }
        }
    }

    override fun onCreate() {
        super.onCreate()
        createNotificationChannel()
        startForeground(NOTIF_ID, buildNotification())
        setupSilentTrack()
        setupLocalMediaSession()
        val filter = IntentFilter(VOLUME_CHANGED_ACTION)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            registerReceiver(volumeReceiver, filter, Context.RECEIVER_EXPORTED)
        } else {
            @Suppress("UnspecifiedRegisterReceiverFlag")
            registerReceiver(volumeReceiver, filter)
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        return START_STICKY
    }

    override fun onDestroy() {
        try {
            unregisterReceiver(volumeReceiver)
        } catch (_: Exception) {
        }
        mediaSession?.isActive = false
        mediaSession?.release()
        mediaSession = null
        try {
            silentTrack?.stop()
        } catch (_: Exception) {
        }
        silentTrack?.release()
        silentTrack = null
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    private fun setupSilentTrack() {
        val sampleRate = 8000
        val bufferSize = sampleRate
        val silence = ByteArray(bufferSize * 2)
        val track = AudioTrack.Builder()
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
                    .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                    .build()
            )
            .setBufferSizeInBytes(silence.size)
            .setTransferMode(AudioTrack.MODE_STATIC)
            .build()
        track.write(silence, 0, silence.size)
        track.setLoopPoints(0, bufferSize, -1)
        track.setVolume(0f)
        track.play()
        silentTrack = track
    }

    private fun setupLocalMediaSession() {
        val session = MediaSession(this, "GapiruvchiSoatSession")
        val state = PlaybackState.Builder()
            .setActions(PlaybackState.ACTION_PLAY or PlaybackState.ACTION_PAUSE)
            .setState(PlaybackState.STATE_PLAYING, 0L, 1.0f)
            .build()
        session.setPlaybackState(state)
        session.isActive = true
        mediaSession = session
    }

    private fun triggerSpeakWithWakeLock() {
        val pm = getSystemService(Context.POWER_SERVICE) as PowerManager
        val wl = pm.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "GapiruvchiSoat::SpeakWakeLock")
        wl.acquire(8000L)
        ClockSpeaker.speakCurrentTime(
            context = this,
            withVibration = true,
            introSound = IntroSound.GUITAR
        )
    }

    private fun createNotificationChannel() {
        val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val channel = NotificationChannel(
            CHANNEL_ID,
            "Gapiruvchi Soat Fon Xizmati",
            NotificationManager.IMPORTANCE_LOW
        ).apply {
            description = "Ekran o'chiq paytda ovoz tugmasi orqali soat aytish uchun"
        }
        nm.createNotificationChannel(channel)
    }

    private fun buildNotification(): Notification {
        val openIntent = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE
        )
        return Notification.Builder(this, CHANNEL_ID)
            .setContentTitle("Gapiruvchi Soat faol")
            .setContentText("Ovozni ko'tarish tugmasini bosib turing")
            .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
            .setContentIntent(openIntent)
            .setOngoing(true)
            .build()
    }
}

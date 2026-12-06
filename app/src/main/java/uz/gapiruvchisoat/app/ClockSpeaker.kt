package uz.gapiruvchisoat.app

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.media.MediaPlayer
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import java.util.Calendar

enum class IntroSound {
    NONE,
    GUITAR,
    BONG
}

object ClockSpeaker {

    private var activePlayer: MediaPlayer? = null
    private var focusRequest: AudioFocusRequest? = null
    private var lastTriggerMs: Long = 0L

    fun vibrate(context: Context, durationMs: Long = 140L) {
        if (!PrefsManager.isVibrationEnabled(context)) return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val vm = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as VibratorManager
            vm.defaultVibrator.vibrate(
                VibrationEffect.createOneShot(durationMs, VibrationEffect.DEFAULT_AMPLITUDE)
            )
        } else {
            @Suppress("DEPRECATION")
            val v = context.getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
            v.vibrate(VibrationEffect.createOneShot(durationMs, VibrationEffect.DEFAULT_AMPLITUDE))
        }
    }

    @Synchronized
    fun speakCurrentTime(
        context: Context,
        withVibration: Boolean = false,
        introSound: IntroSound = IntroSound.NONE,
        debounce: Boolean = true
    ) {
        val now = System.currentTimeMillis()
        if (debounce && now - lastTriggerMs < 1500L) {
            return
        }
        lastTriggerMs = now

        val cal = Calendar.getInstance()
        val hour = cal.get(Calendar.HOUR_OF_DAY)
        val minute = cal.get(Calendar.MINUTE)
        if (withVibration) {
            vibrate(context)
        }
        speakTime(context.applicationContext, hour, minute, introSound)
    }

    @Synchronized
    fun speakTime(
        context: Context,
        hour: Int,
        minute: Int,
        introSound: IntroSound = IntroSound.NONE
    ) {
        stop()
        val queue = buildClipQueue(hour, minute, introSound)
        if (queue.isEmpty()) return

        val speechSpeed = PrefsManager.getSpeechSpeed(context)
        val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
        val attrs = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_ASSISTANCE_ACCESSIBILITY)
            .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
            .build()

        val req = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK)
            .setAudioAttributes(attrs)
            .build()
        focusRequest = req
        audioManager.requestAudioFocus(req)

        playIndex(context, queue, 0, speechSpeed, attrs, audioManager)
    }

    private fun playIndex(
        context: Context,
        queue: List<Int>,
        index: Int,
        speechSpeed: Float,
        attrs: AudioAttributes,
        audioManager: AudioManager
    ) {
        if (index >= queue.size) {
            abandonFocus(audioManager)
            return
        }
        val resId = queue[index]
        val isSfx = (resId == R.raw.sfx_guitar || resId == R.raw.sfx_bong)
        val mp = MediaPlayer()
        activePlayer = mp
        try {
            val afd = context.resources.openRawResourceFd(resId)
            mp.setAudioAttributes(attrs)
            mp.setDataSource(afd.fileDescriptor, afd.startOffset, afd.length)
            afd.close()
            mp.setOnCompletionListener { player ->
                player.release()
                if (activePlayer === player) activePlayer = null
                playIndex(context, queue, index + 1, speechSpeed, attrs, audioManager)
            }
            mp.setOnErrorListener { player, _, _ ->
                player.release()
                if (activePlayer === player) activePlayer = null
                abandonFocus(audioManager)
                true
            }
            mp.prepare()
            if (!isSfx && speechSpeed != 1.0f) {
                mp.playbackParams = mp.playbackParams.setSpeed(speechSpeed)
            }
            mp.start()
        } catch (e: Exception) {
            mp.release()
            activePlayer = null
            abandonFocus(audioManager)
        }
    }

    @Synchronized
    fun stop() {
        activePlayer?.let {
            try {
                if (it.isPlaying) it.stop()
            } catch (_: Exception) {
            }
            it.release()
        }
        activePlayer = null
    }

    private fun abandonFocus(audioManager: AudioManager) {
        focusRequest?.let {
            audioManager.abandonAudioFocusRequest(it)
        }
        focusRequest = null
    }

    /**
     * Format:
     * - minute == 0 -> "soat [hour]" (e.g., "soat o'n yetti")
     * - minute > 0  -> "soat [hour] dan [minute] daqiqa o'tdi"
     *   (e.g., 17:23 -> "soat o'n yetti dan yigirma uch daqiqa o'tdi")
     */
    fun buildClipQueue(
        hour: Int,
        minute: Int,
        introSound: IntroSound = IntroSound.NONE
    ): List<Int> {
        val list = mutableListOf<Int>()
        when (introSound) {
            IntroSound.GUITAR -> list.add(R.raw.sfx_guitar)
            IntroSound.BONG -> list.add(R.raw.sfx_bong)
            IntroSound.NONE -> Unit
        }
        list.add(R.raw.soat)

        // Hour 0..23
        when (hour) {
            0 -> list.add(R.raw.h_00)
            in 1..10 -> list.add(plainNumberRes(hour))
            in 11..19 -> {
                list.add(R.raw.n_10)
                list.add(plainNumberRes(hour - 10))
            }
            20 -> list.add(R.raw.n_20)
            in 21..23 -> {
                list.add(R.raw.n_20)
                list.add(plainNumberRes(hour - 20))
            }
        }

        if (minute == 0) {
            return list
        }

        list.add(R.raw.dan)

        val tens = (minute / 10) * 10
        val units = minute % 10
        if (tens > 0) {
            list.add(plainNumberRes(tens))
        }
        if (units > 0) {
            list.add(plainNumberRes(units))
        }

        list.add(R.raw.daqiqa)
        list.add(R.raw.otdi)
        return list
    }

    private fun plainNumberRes(n: Int): Int = when (n) {
        1 -> R.raw.n_01
        2 -> R.raw.n_02
        3 -> R.raw.n_03
        4 -> R.raw.n_04
        5 -> R.raw.n_05
        6 -> R.raw.n_06
        7 -> R.raw.n_07
        8 -> R.raw.n_08
        9 -> R.raw.n_09
        10 -> R.raw.n_10
        20 -> R.raw.n_20
        30 -> R.raw.n_30
        40 -> R.raw.n_40
        50 -> R.raw.n_50
        else -> R.raw.n_01
    }
}

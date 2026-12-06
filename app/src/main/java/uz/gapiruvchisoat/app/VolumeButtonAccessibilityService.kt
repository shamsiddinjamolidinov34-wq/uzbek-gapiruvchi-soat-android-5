package uz.gapiruvchisoat.app

import android.accessibilityservice.AccessibilityService
import android.content.Context
import android.os.Handler
import android.os.Looper
import android.os.PowerManager
import android.view.KeyEvent
import android.view.accessibility.AccessibilityEvent

class VolumeButtonAccessibilityService : AccessibilityService() {

    private val handler = Handler(Looper.getMainLooper())
    private var longPressTriggered = false
    private val longPressDelayMs = 450L

    private val longPressRunnable = Runnable {
        triggerTimeSpeech()
    }

    private fun triggerTimeSpeech() {
        if (longPressTriggered) return
        longPressTriggered = true
        val pm = getSystemService(Context.POWER_SERVICE) as PowerManager
        val wl = pm.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "GapiruvchiSoat::KeyWakeLock")
        wl.acquire(8000L)
        ClockSpeaker.speakCurrentTime(
            context = this,
            withVibration = true,
            introSound = IntroSound.GUITAR
        )
    }

    override fun onKeyEvent(event: KeyEvent): Boolean {
        if (!PrefsManager.isVolumeButtonEnabled(this)) {
            return super.onKeyEvent(event)
        }

        if (event.keyCode == KeyEvent.KEYCODE_VOLUME_UP) {
            when (event.action) {
                KeyEvent.ACTION_DOWN -> {
                    if (event.repeatCount == 0) {
                        longPressTriggered = false
                        handler.removeCallbacks(longPressRunnable)
                        handler.postDelayed(longPressRunnable, longPressDelayMs)
                    } else if ((event.flags and KeyEvent.FLAG_LONG_PRESS) != 0 || event.repeatCount >= 4) {
                        handler.removeCallbacks(longPressRunnable)
                        triggerTimeSpeech()
                        return true
                    }
                    return false
                }
                KeyEvent.ACTION_UP -> {
                    handler.removeCallbacks(longPressRunnable)
                    if (longPressTriggered) {
                        longPressTriggered = false
                        return true
                    }
                }
            }
        }
        return super.onKeyEvent(event)
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        // Key events only
    }

    override fun onInterrupt() {
        handler.removeCallbacks(longPressRunnable)
    }
}

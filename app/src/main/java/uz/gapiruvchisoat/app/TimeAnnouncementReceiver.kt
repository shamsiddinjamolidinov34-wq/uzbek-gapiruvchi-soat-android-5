package uz.gapiruvchisoat.app

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import java.util.Calendar

class TimeAnnouncementReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        val cal = Calendar.getInstance()
        val minute = cal.get(Calendar.MINUTE)

        val shouldSpeak = when {
            PrefsManager.isHalfHourlyEnabled(context) && (minute == 0 || minute == 30) -> true
            PrefsManager.isHourlyEnabled(context) && minute == 0 -> true
            else -> false
        }

        if (shouldSpeak) {
            val intro = if (minute == 0) IntroSound.BONG else IntroSound.GUITAR
            ClockSpeaker.speakCurrentTime(
                context = context,
                withVibration = false,
                introSound = intro
            )
        }
        AlarmScheduler.scheduleNext(context)
    }
}

package uz.gapiruvchisoat.app

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import java.util.Calendar

object AlarmScheduler {

    private const val REQUEST_CODE = 1001

    fun scheduleNext(context: Context) {
        val hourly = PrefsManager.isHourlyEnabled(context)
        val halfHourly = PrefsManager.isHalfHourlyEnabled(context)

        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val intent = Intent(context, TimeAnnouncementReceiver::class.java)
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            REQUEST_CODE,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        if (!hourly && !halfHourly) {
            alarmManager.cancel(pendingIntent)
            return
        }

        val nextTriggerMs = computeNextTriggerMillis(hourly, halfHourly)
        val canExact = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            alarmManager.canScheduleExactAlarms()
        } else {
            true
        }

        if (canExact) {
            alarmManager.setExactAndAllowWhileIdle(
                AlarmManager.RTC_WAKEUP,
                nextTriggerMs,
                pendingIntent
            )
        } else {
            alarmManager.setAndAllowWhileIdle(
                AlarmManager.RTC_WAKEUP,
                nextTriggerMs,
                pendingIntent
            )
        }
    }

    private fun computeNextTriggerMillis(hourly: Boolean, halfHourly: Boolean): Long {
        val now = Calendar.getInstance()
        val next = Calendar.getInstance().apply {
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }

        val currentMin = now.get(Calendar.MINUTE)
        if (halfHourly) {
            if (currentMin < 30) {
                next.set(Calendar.MINUTE, 30)
            } else {
                next.add(Calendar.HOUR_OF_DAY, 1)
                next.set(Calendar.MINUTE, 0)
            }
        } else if (hourly) {
            next.add(Calendar.HOUR_OF_DAY, 1)
            next.set(Calendar.MINUTE, 0)
        }
        return next.timeInMillis
    }
}

package uz.gapiruvchisoat.app

import android.content.Context

object PrefsManager {
    private const val PREF_NAME = "gapiruvchi_soat_prefs"
    private const val KEY_VOLUME_BTN = "volume_btn_enabled"
    private const val KEY_SCREEN_OFF = "screen_off_enabled"
    private const val KEY_VIBRATION = "vibration_enabled"
    private const val KEY_HOURLY = "hourly_enabled"
    private const val KEY_HALF_HOURLY = "half_hourly_enabled"
    private const val KEY_SPEECH_SPEED = "speech_speed"

    private fun prefs(context: Context) =
        context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)

    fun isVolumeButtonEnabled(context: Context): Boolean =
        prefs(context).getBoolean(KEY_VOLUME_BTN, true)

    fun setVolumeButtonEnabled(context: Context, enabled: Boolean) {
        prefs(context).edit().putBoolean(KEY_VOLUME_BTN, enabled).apply()
    }

    fun isScreenOffModeEnabled(context: Context): Boolean =
        prefs(context).getBoolean(KEY_SCREEN_OFF, false)

    fun setScreenOffModeEnabled(context: Context, enabled: Boolean) {
        prefs(context).edit().putBoolean(KEY_SCREEN_OFF, enabled).apply()
    }

    fun isVibrationEnabled(context: Context): Boolean =
        prefs(context).getBoolean(KEY_VIBRATION, true)

    fun setVibrationEnabled(context: Context, enabled: Boolean) {
        prefs(context).edit().putBoolean(KEY_VIBRATION, enabled).apply()
    }

    fun isHourlyEnabled(context: Context): Boolean =
        prefs(context).getBoolean(KEY_HOURLY, false)

    fun setHourlyEnabled(context: Context, enabled: Boolean) {
        prefs(context).edit().putBoolean(KEY_HOURLY, enabled).apply()
    }

    fun isHalfHourlyEnabled(context: Context): Boolean =
        prefs(context).getBoolean(KEY_HALF_HOURLY, false)

    fun setHalfHourlyEnabled(context: Context, enabled: Boolean) {
        prefs(context).edit().putBoolean(KEY_HALF_HOURLY, enabled).apply()
    }

    fun getSpeechSpeed(context: Context): Float =
        prefs(context).getFloat(KEY_SPEECH_SPEED, 1.0f).coerceIn(0.7f, 1.8f)

    fun setSpeechSpeed(context: Context, speed: Float) {
        prefs(context).edit().putFloat(KEY_SPEECH_SPEED, speed.coerceIn(0.7f, 1.8f)).apply()
    }
}

package uz.gapiruvchisoat.app

import android.Manifest
import android.content.ComponentName
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.text.TextUtils
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import com.google.android.material.button.MaterialButton
import com.google.android.material.materialswitch.MaterialSwitch
import com.google.android.material.slider.Slider
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class MainActivity : AppCompatActivity() {

    private lateinit var tvCurrentTime: TextView
    private lateinit var tvAccessibilityStatus: TextView
    private lateinit var tvSpeechSpeed: TextView
    private lateinit var switchVolumeButton: MaterialSwitch
    private lateinit var switchScreenOffMode: MaterialSwitch
    private lateinit var switchVibration: MaterialSwitch
    private lateinit var switchHourly: MaterialSwitch
    private lateinit var switchHalfHourly: MaterialSwitch
    private lateinit var sliderSpeechSpeed: Slider

    private val clockHandler = Handler(Looper.getMainLooper())
    private val timeFormat = SimpleDateFormat("HH:mm:ss", Locale.getDefault())

    private val clockTicker = object : Runnable {
        override fun run() {
            tvCurrentTime.text = timeFormat.format(Date())
            clockHandler.postDelayed(this, 1000L)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        tvCurrentTime = findViewById(R.id.tvCurrentTime)
        tvAccessibilityStatus = findViewById(R.id.tvAccessibilityStatus)
        tvSpeechSpeed = findViewById(R.id.tvSpeechSpeed)
        switchVolumeButton = findViewById(R.id.switchVolumeButton)
        switchScreenOffMode = findViewById(R.id.switchScreenOffMode)
        switchVibration = findViewById(R.id.switchVibration)
        switchHourly = findViewById(R.id.switchHourly)
        switchHalfHourly = findViewById(R.id.switchHalfHourly)
        sliderSpeechSpeed = findViewById(R.id.sliderSpeechSpeed)

        findViewById<MaterialButton>(R.id.btnSpeakNow).setOnClickListener {
            ClockSpeaker.speakCurrentTime(this, withVibration = true, introSound = IntroSound.GUITAR)
        }

        findViewById<MaterialButton>(R.id.btnOpenAccessibility).setOnClickListener {
            startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
        }

        switchVolumeButton.isChecked = PrefsManager.isVolumeButtonEnabled(this)
        switchScreenOffMode.isChecked = PrefsManager.isScreenOffModeEnabled(this)
        switchVibration.isChecked = PrefsManager.isVibrationEnabled(this)
        switchHourly.isChecked = PrefsManager.isHourlyEnabled(this)
        switchHalfHourly.isChecked = PrefsManager.isHalfHourlyEnabled(this)

        val savedSpeed = PrefsManager.getSpeechSpeed(this)
        sliderSpeechSpeed.value = savedSpeed
        tvSpeechSpeed.text = String.format(Locale.US, "Gapirish tezligi: %.1fx", savedSpeed)

        sliderSpeechSpeed.addOnChangeListener { _, value, _ ->
            val rounded = Math.round(value * 10f) / 10f
            PrefsManager.setSpeechSpeed(this, rounded)
            tvSpeechSpeed.text = String.format(Locale.US, "Gapirish tezligi: %.1fx", rounded)
        }

        switchVolumeButton.setOnCheckedChangeListener { _, isChecked ->
            PrefsManager.setVolumeButtonEnabled(this, isChecked)
        }

        switchScreenOffMode.setOnCheckedChangeListener { _, isChecked ->
            PrefsManager.setScreenOffModeEnabled(this, isChecked)
            if (isChecked) {
                requestNotificationPermissionIfNeeded()
                ScreenOffVolumeService.start(this)
            } else {
                ScreenOffVolumeService.stop(this)
            }
        }

        switchVibration.setOnCheckedChangeListener { _, isChecked ->
            PrefsManager.setVibrationEnabled(this, isChecked)
        }

        switchHourly.setOnCheckedChangeListener { _, isChecked ->
            PrefsManager.setHourlyEnabled(this, isChecked)
            AlarmScheduler.scheduleNext(this)
        }

        switchHalfHourly.setOnCheckedChangeListener { _, isChecked ->
            PrefsManager.setHalfHourlyEnabled(this, isChecked)
            AlarmScheduler.scheduleNext(this)
        }

        if (PrefsManager.isScreenOffModeEnabled(this)) {
            ScreenOffVolumeService.start(this)
        }
        AlarmScheduler.scheduleNext(this)
    }

    private fun requestNotificationPermissionIfNeeded() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS)
                != PackageManager.PERMISSION_GRANTED
            ) {
                ActivityCompat.requestPermissions(
                    this,
                    arrayOf(Manifest.permission.POST_NOTIFICATIONS),
                    100
                )
            }
        }
    }

    override fun onResume() {
        super.onResume()
        clockHandler.post(clockTicker)
        updateAccessibilityStatus()
    }

    override fun onPause() {
        super.onPause()
        clockHandler.removeCallbacks(clockTicker)
    }

    private fun updateAccessibilityStatus() {
        val enabled = isAccessibilityServiceEnabled()
        tvAccessibilityStatus.text = if (enabled) {
            "Xizmat holati: Yoqilgan (Ovoz tugmasi ishlaydi)"
        } else {
            "Xizmat holati: O'chirilgan (Tugma ishlashi uchun yoqing)"
        }
    }

    private fun isAccessibilityServiceEnabled(): Boolean {
        val expected = ComponentName(this, VolumeButtonAccessibilityService::class.java)
        val enabledServices = Settings.Secure.getString(
            contentResolver,
            Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES
        ) ?: return false
        val splitter = TextUtils.SimpleStringSplitter(':')
        splitter.setString(enabledServices)
        while (splitter.hasNext()) {
            val comp = ComponentName.unflattenFromString(splitter.next())
            if (comp == expected) return true
        }
        return false
    }
}

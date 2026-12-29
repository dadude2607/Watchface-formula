package de.andre.tagheuerwatchface

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.SystemClock
import android.provider.Settings
import androidx.core.content.ContextCompat
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

class StepCounterRepository(
    context: Context,
    private val onStepsChanged: (Long?) -> Unit
) : SensorEventListener {
    private val appContext = context.applicationContext
    private val preferences = appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val accumulator = StepCounterAccumulator(loadSnapshot())
    private val sensorManager = appContext.getSystemService(Context.SENSOR_SERVICE) as SensorManager
    private val stepSensor = sensorManager.getDefaultSensor(Sensor.TYPE_STEP_COUNTER)
    private var started = false
    private var nextRegistrationAttemptElapsedRealtime = 0L
    private var currentDateKey: String = LocalDate.now().toString()
    private var currentZoneId: ZoneId = ZoneId.systemDefault()

    var stepsToday: Long? = currentStepsForToday()
        private set

    fun start() {
        if (started) return
        if (stepSensor == null || !hasActivityRecognitionPermission()) {
            updateSteps(null)
            return
        }

        val registered = try {
            sensorManager.registerListener(this, stepSensor, SensorManager.SENSOR_DELAY_NORMAL)
        } catch (_: SecurityException) {
            false
        }
        if (!registered) {
            nextRegistrationAttemptElapsedRealtime =
                SystemClock.elapsedRealtime() + REGISTRATION_BACKOFF_MS
            updateSteps(null)
            return
        }

        started = true
        nextRegistrationAttemptElapsedRealtime = 0L
        updateSteps(currentStepsForToday())
    }

    fun ensureStartedIfPermitted() {
        if (stepSensor == null || !hasActivityRecognitionPermission()) {
            if (started) stop()
            updateSteps(null)
            return
        }
        if (!started && SystemClock.elapsedRealtime() >= nextRegistrationAttemptElapsedRealtime) {
            start()
        }
    }

    fun updateDate(dateKey: String, zoneId: ZoneId) {
        if (currentDateKey == dateKey && currentZoneId == zoneId) return
        currentDateKey = dateKey
        currentZoneId = zoneId
        if (!accumulator.snapshot().initialized) return

        val snapshot = accumulator.snapshot()
        val value = if (snapshot.lastDateKey == dateKey) snapshot.dailySteps else 0L
        if (started || hasActivityRecognitionPermission()) updateSteps(value)
    }

    fun stop() {
        if (started) {
            sensorManager.unregisterListener(this)
            started = false
        }
    }

    override fun onSensorChanged(event: SensorEvent) {
        if (!started || !hasActivityRecognitionPermission()) return
        if (event.sensor.type != Sensor.TYPE_STEP_COUNTER) return

        val nowElapsedRealtimeNanos = SystemClock.elapsedRealtimeNanos()
        val nowWallClockMillis = System.currentTimeMillis()
        val eventWallClockMillis = sensorEventWallClockMillis(
            eventTimestampNanos = event.timestamp,
            nowElapsedRealtimeNanos = nowElapsedRealtimeNanos,
            nowWallClockMillis = nowWallClockMillis
        )
        val eventZone = ZoneId.systemDefault()
        currentZoneId = eventZone
        val eventDateKey = Instant.ofEpochMilli(eventWallClockMillis)
            .atZone(eventZone)
            .toLocalDate()
            .toString()
        currentDateKey = eventDateKey
        val steps = accumulator.onEvent(
            rawSteps = event.values[0],
            dateKey = eventDateKey,
            bootCount = currentBootCount(),
            bootId = BootIdProvider.getBootId(appContext),
            elapsedRealtime = nowElapsedRealtimeNanos / 1_000_000L
        )
        saveSnapshot(accumulator.snapshot())
        updateSteps(steps)
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit

    private fun currentStepsForToday(): Long? {
        val snapshot = accumulator.snapshot()
        if (!snapshot.initialized) return null
        return if (snapshot.lastDateKey == currentDateKey) {
            snapshot.dailySteps
        } else {
            0L
        }
    }

    private fun updateSteps(value: Long?) {
        if (stepsToday == value) return
        stepsToday = value
        onStepsChanged(value)
    }

    private fun hasActivityRecognitionPermission(): Boolean = try {
        ContextCompat.checkSelfPermission(
            appContext,
            Manifest.permission.ACTIVITY_RECOGNITION
        ) == PackageManager.PERMISSION_GRANTED
    } catch (_: SecurityException) {
        false
    }

    private fun currentBootCount(): Int = Settings.Global.getInt(
        appContext.contentResolver,
        Settings.Global.BOOT_COUNT,
        -1
    )

    private fun loadSnapshot(): StepCounterSnapshot = StepCounterSnapshot(
        initialized = preferences.getBoolean(KEY_INITIALIZED, false),
        lastRawSteps = preferences.getFloat(KEY_LAST_RAW, 0f),
        lastDateKey = preferences.getString(KEY_LAST_DATE, null),
        lastBootCount = preferences.getInt(KEY_LAST_BOOT_COUNT, 0),
        lastBootId = preferences.getString(KEY_LAST_BOOT_ID, "") ?: "",
        lastElapsedRealtime = preferences.getLong(KEY_LAST_ELAPSED_REALTIME, 0L),
        dailySteps = preferences.getLong(KEY_DAILY_STEPS, 0L)
    )

    private fun saveSnapshot(snapshot: StepCounterSnapshot) {
        preferences.edit()
            .putBoolean(KEY_INITIALIZED, snapshot.initialized)
            .putFloat(KEY_LAST_RAW, snapshot.lastRawSteps)
            .putString(KEY_LAST_DATE, snapshot.lastDateKey)
            .putInt(KEY_LAST_BOOT_COUNT, snapshot.lastBootCount)
            .putString(KEY_LAST_BOOT_ID, snapshot.lastBootId)
            .putLong(KEY_LAST_ELAPSED_REALTIME, snapshot.lastElapsedRealtime)
            .putLong(KEY_DAILY_STEPS, snapshot.dailySteps)
            .apply()
    }

    private companion object {
        const val PREFS_NAME = "tag_heuer_steps"
        const val KEY_INITIALIZED = "initialized"
        const val KEY_LAST_RAW = "last_raw"
        const val KEY_LAST_DATE = "last_date"
        const val KEY_LAST_BOOT_COUNT = "last_boot_count"
        const val KEY_LAST_BOOT_ID = "last_boot_id"
        const val KEY_LAST_ELAPSED_REALTIME = "last_elapsed_realtime"
        const val KEY_DAILY_STEPS = "daily_steps"
        const val REGISTRATION_BACKOFF_MS = 5_000L
    }
}

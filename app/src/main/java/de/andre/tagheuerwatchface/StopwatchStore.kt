package de.andre.tagheuerwatchface

import android.content.Context
import android.os.SystemClock
import android.provider.Settings

class StopwatchStore(context: Context) {
    private val appContext = context.applicationContext
    private val preferences = appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val currentBootCount: Int
        get() = Settings.Global.getInt(
            appContext.contentResolver,
            Settings.Global.BOOT_COUNT,
            -1
        )

    private val currentBootId: String
        get() = BootIdProvider.getBootId(appContext)

    fun load(): StopwatchState {
        if (!preferences.contains(KEY_RUNNING)) return StopwatchState()
        val state = StopwatchState(
            running = preferences.getBoolean(KEY_RUNNING, false),
            accumulatedMillis = preferences.getLong(KEY_ACCUMULATED_MILLIS, 0L),
            startedAtElapsedRealtime = preferences.getLong(KEY_STARTED_AT_ELAPSED, 0L)
        )
        val snapshot = StopwatchSnapshot(
            state = state,
            bootCount = preferences.getInt(KEY_BOOT_COUNT, -1),
            bootId = preferences.getString(KEY_BOOT_ID, currentBootId) ?: currentBootId
        )
        val restored = restoreStopwatch(
            snapshot = snapshot,
            currentBootCount = currentBootCount,
            nowElapsedRealtime = SystemClock.elapsedRealtime(),
            currentBootId = currentBootId
        )
        if (restored != state) save(restored)
        return restored
    }

    fun save(state: StopwatchState) {
        preferences.edit()
            .putBoolean(KEY_RUNNING, state.running)
            .putLong(KEY_ACCUMULATED_MILLIS, state.accumulatedMillis)
            .putLong(KEY_STARTED_AT_ELAPSED, state.startedAtElapsedRealtime)
            .putInt(KEY_BOOT_COUNT, currentBootCount)
            .putString(KEY_BOOT_ID, currentBootId)
            .apply()
    }

    private companion object {
        const val PREFS_NAME = "tag_heuer_stopwatch"
        const val KEY_RUNNING = "running"
        const val KEY_ACCUMULATED_MILLIS = "accumulated_millis"
        const val KEY_STARTED_AT_ELAPSED = "started_at_elapsed"
        const val KEY_BOOT_COUNT = "boot_count"
        const val KEY_BOOT_ID = "boot_id"
    }
}

package de.andre.tagheuerwatchface

data class StepCounterSnapshot(
    val initialized: Boolean = false,
    val lastRawSteps: Float = 0f,
    val lastDateKey: String? = null,
    val lastBootCount: Int = 0,
    val lastBootId: String = "",
    val lastElapsedRealtime: Long = 0L,
    val dailySteps: Long = 0L
)

class StepCounterAccumulator(
    snapshot: StepCounterSnapshot = StepCounterSnapshot()
) {
    private var initialized = snapshot.initialized
    private var lastRawSteps = snapshot.lastRawSteps
    private var lastDateKey = snapshot.lastDateKey
    private var lastBootCount = snapshot.lastBootCount
    private var lastBootId = snapshot.lastBootId
    private var lastElapsedRealtime = snapshot.lastElapsedRealtime
    private var dailySteps = snapshot.dailySteps

    val currentSteps: Long
        get() = dailySteps

    fun snapshot(): StepCounterSnapshot = StepCounterSnapshot(
        initialized = initialized,
        lastRawSteps = lastRawSteps,
        lastDateKey = lastDateKey,
        lastBootCount = lastBootCount,
        lastBootId = lastBootId,
        lastElapsedRealtime = lastElapsedRealtime,
        dailySteps = dailySteps
    )

    fun onEvent(
        rawSteps: Float,
        dateKey: String,
        bootCount: Int,
        bootId: String = bootCount.toString(),
        elapsedRealtime: Long = 0L
    ): Long {
        val raw = rawSteps.coerceAtLeast(0f)
        if (!initialized) {
            // Without a previous snapshot there is no trustworthy midnight baseline.
            // Start at the first raw value instead of inventing steps from wall-clock boot time.
            initialized = true
            lastRawSteps = raw
            lastDateKey = dateKey
            lastBootCount = bootCount
            lastBootId = bootId
            lastElapsedRealtime = elapsedRealtime
            dailySteps = 0L
            return dailySteps
        }

        val dateChanged = dateKey != lastDateKey
        val bootCountChanged = lastBootCount > 0 && bootCount > 0 && bootCount != lastBootCount
        val bootIdChanged = isUsableBootId(lastBootId) &&
            isUsableBootId(bootId) &&
            bootId != lastBootId
        val elapsedRebooted = elapsedRealtime > 0L &&
            lastElapsedRealtime > 0L &&
            elapsedRealtime < lastElapsedRealtime
        val rebooted = bootCountChanged || bootIdChanged || raw < lastRawSteps || elapsedRebooted

        if (dateChanged) {
            // The raw delta may contain steps from the previous day. Start a safe baseline
            // instead of assigning ambiguous steps to the new day.
            dailySteps = 0L
            updateBootState(raw, dateKey, bootCount, bootId, elapsedRealtime)
            return dailySteps
        }

        if (rebooted) {
            // The counter reset during the same day; raw is the number of steps since reboot.
            dailySteps += raw.toLong()
            updateBootState(raw, dateKey, bootCount, bootId, elapsedRealtime)
            return dailySteps
        }

        if (raw >= lastRawSteps) {
            dailySteps += (raw - lastRawSteps).toLong()
            lastRawSteps = raw
        }
        lastBootCount = bootCount
        lastBootId = bootId
        lastElapsedRealtime = elapsedRealtime
        return dailySteps
    }

    private fun updateBootState(
        raw: Float,
        dateKey: String,
        bootCount: Int,
        bootId: String,
        elapsedRealtime: Long
    ) {
        lastRawSteps = raw
        lastDateKey = dateKey
        lastBootCount = bootCount
        lastBootId = bootId
        lastElapsedRealtime = elapsedRealtime
    }

    private fun isUsableBootId(bootId: String): Boolean =
        bootId.isNotEmpty() && bootId != "unknown"
}

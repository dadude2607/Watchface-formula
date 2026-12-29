package de.andre.tagheuerwatchface

data class StopwatchSnapshot(
    val state: StopwatchState,
    val bootCount: Int,
    val bootId: String = bootCount.toString()
)

fun restoreStopwatch(
    snapshot: StopwatchSnapshot?,
    currentBootCount: Int,
    nowElapsedRealtime: Long,
    currentBootId: String = currentBootCount.toString()
): StopwatchState {
    if (snapshot == null) return StopwatchState()
    val state = snapshot.state
    if (!state.running) return state

    val bootCountChanged = snapshot.bootCount > 0 &&
        currentBootCount > 0 &&
        snapshot.bootCount != currentBootCount
    val bootIdChanged = isUsableBootId(snapshot.bootId) &&
        isUsableBootId(currentBootId) &&
        snapshot.bootId != currentBootId
    val elapsedRebooted = state.startedAtElapsedRealtime > 0L &&
        nowElapsedRealtime < state.startedAtElapsedRealtime

    if (!bootCountChanged && !bootIdChanged && !elapsedRebooted) return state

    // A reboot invalidates elapsedRealtime. Preserve the accumulated value and pause
    // instead of estimating the reboot interval with a changeable wall clock.
    return state.copy(running = false, startedAtElapsedRealtime = 0L)
}

private fun isUsableBootId(bootId: String): Boolean =
    bootId.isNotEmpty() && bootId != "unknown"

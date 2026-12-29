package de.andre.tagheuerwatchface

data class StopwatchState(
    val running: Boolean = false,
    val accumulatedMillis: Long = 0L,
    val startedAtElapsedRealtime: Long = 0L
) {
    fun start(nowElapsedRealtime: Long): StopwatchState {
        if (running) return this
        return copy(running = true, startedAtElapsedRealtime = nowElapsedRealtime)
    }

    fun pause(nowElapsedRealtime: Long): StopwatchState {
        if (!running) return this
        return copy(
            running = false,
            accumulatedMillis = elapsed(nowElapsedRealtime),
            startedAtElapsedRealtime = 0L
        )
    }

    fun reset(): StopwatchState = StopwatchState()

    fun toggle(nowElapsedRealtime: Long): StopwatchState =
        if (running) pause(nowElapsedRealtime) else start(nowElapsedRealtime)

    fun elapsed(nowElapsedRealtime: Long): Long {
        if (!running) return accumulatedMillis
        val delta = (nowElapsedRealtime - startedAtElapsedRealtime).coerceAtLeast(0L)
        return accumulatedMillis + delta
    }
}

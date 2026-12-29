package de.andre.tagheuerwatchface

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

class StopwatchRestoreTest {
    @Test
    fun `missing snapshot resets the stopwatch`() {
        val restored = restoreStopwatch(null, 1, 1_000)

        assertFalse(restored.running)
        assertEquals(0L, restored.elapsed(2_000))
    }

    @Test
    fun `same boot keeps the monotonic state`() {
        val state = runningState()
        val snapshot = StopwatchSnapshot(state, bootCount = 7)

        val restored = restoreStopwatch(snapshot, 7, 2_000)

        assertEquals(state, restored)
    }

    @Test
    fun `reboot pauses the stopwatch without estimating wall clock time`() {
        val state = runningState()
        val snapshot = StopwatchSnapshot(state, bootCount = 7)

        val restored = restoreStopwatch(snapshot, 8, 2_000)

        assertFalse(restored.running)
        assertEquals(500L, restored.elapsed(2_000))
        assertEquals(0L, restored.startedAtElapsedRealtime)
    }

    @Test
    fun `changed boot id pauses even when boot count is unavailable`() {
        val state = runningState()
        val snapshot = StopwatchSnapshot(state, bootCount = -1, bootId = "boot-a")

        val restored = restoreStopwatch(
            snapshot = snapshot,
            currentBootCount = -1,
            nowElapsedRealtime = 2_000,
            currentBootId = "boot-b"
        )

        assertFalse(restored.running)
        assertEquals(500L, restored.elapsed(2_000))
    }

    @Test
    fun `elapsedRealtime decrease pauses even with unchanged boot count`() {
        val state = runningState()
        val snapshot = StopwatchSnapshot(state, bootCount = 7, bootId = "boot-a")

        val restored = restoreStopwatch(
            snapshot = snapshot,
            currentBootCount = 7,
            nowElapsedRealtime = 500,
            currentBootId = "boot-a"
        )

        assertFalse(restored.running)
        assertEquals(500L, restored.elapsed(500))
    }

    private fun runningState() = StopwatchState(
        running = true,
        accumulatedMillis = 500,
        startedAtElapsedRealtime = 1_000
    )
}

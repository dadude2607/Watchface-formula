package de.andre.tagheuerwatchface

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class StopwatchStateTest {
    @Test
    fun `start and elapsed use monotonic time`() {
        val state = StopwatchState().start(1_000)

        assertTrue(state.running)
        assertEquals(0L, state.elapsed(1_000))
        assertEquals(1_500L, state.elapsed(2_500))
    }

    @Test
    fun `pause stops elapsed time`() {
        val state = StopwatchState().start(1_000).pause(4_000)

        assertFalse(state.running)
        assertEquals(3_000L, state.elapsed(4_000))
        assertEquals(3_000L, state.elapsed(9_000))
    }

    @Test
    fun `resume continues from accumulated time`() {
        val state = StopwatchState().start(1_000).pause(4_000).start(6_000)

        assertTrue(state.running)
        assertEquals(4_000L, state.elapsed(7_000))
    }

    @Test
    fun `reset stops and clears the stopwatch`() {
        val state = StopwatchState().start(1_000).reset()

        assertFalse(state.running)
        assertEquals(0L, state.elapsed(9_000))
    }

    @Test
    fun `starting an already running stopwatch does not reset it`() {
        val initial = StopwatchState().start(1_000)
        val state = initial.start(2_000)

        assertEquals(2_000L, state.elapsed(3_000))
    }

    @Test
    fun `pausing an already paused stopwatch is a no-op`() {
        val initial = StopwatchState().start(1_000).pause(4_000)
        val state = initial.pause(8_000)

        assertEquals(initial, state)
        assertEquals(3_000L, state.elapsed(9_000))
    }
}

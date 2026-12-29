package de.andre.tagheuerwatchface

import org.junit.Assert.assertEquals
import org.junit.Test

class StepCounterAccumulatorTest {
    @Test
    fun `accumulates steps within one day and boot`() {
        val accumulator = StepCounterAccumulator()

        assertEquals(0L, accumulator.onEvent(100f, "2026-12-29", 1))
        assertEquals(25L, accumulator.onEvent(125f, "2026-12-29", 1))
        assertEquals(35L, accumulator.onEvent(135f, "2026-12-29", 1))
    }

    @Test
    fun `reboot counts steps since the counter reset`() {
        val accumulator = StepCounterAccumulator()

        accumulator.onEvent(100f, "2026-12-29", 1)
        assertEquals(50L, accumulator.onEvent(150f, "2026-12-29", 1))
        assertEquals(60L, accumulator.onEvent(10f, "2026-12-29", 2))
        assertEquals(75L, accumulator.onEvent(25f, "2026-12-29", 2))
    }

    @Test
    fun `raw decrease without boot count change counts as reboot`() {
        val accumulator = StepCounterAccumulator()

        accumulator.onEvent(100f, "2026-12-29", 1)
        assertEquals(50L, accumulator.onEvent(150f, "2026-12-29", 1))
        assertEquals(70L, accumulator.onEvent(20f, "2026-12-29", 1))
        assertEquals(80L, accumulator.onEvent(30f, "2026-12-29", 1))
    }

    @Test
    fun `date change uses a safe baseline`() {
        val accumulator = StepCounterAccumulator()

        accumulator.onEvent(100f, "2026-12-29", 1)
        assertEquals(50L, accumulator.onEvent(150f, "2026-12-29", 1))
        assertEquals(0L, accumulator.onEvent(160f, "2026-12-30", 1))
        assertEquals(10L, accumulator.onEvent(170f, "2026-12-30", 1))
    }

    @Test
    fun `multi-day gap uses a safe baseline`() {
        val accumulator = StepCounterAccumulator()
        accumulator.onEvent(100f, "2026-12-29", 1)
        accumulator.onEvent(150f, "2026-12-29", 1)

        assertEquals(0L, accumulator.onEvent(150f, "2026-12-31", 1))
        assertEquals(10L, accumulator.onEvent(160f, "2026-12-31", 1))
    }

    @Test
    fun `reboot with different boot id counts raw steps without boot count`() {
        val accumulator = StepCounterAccumulator(
            StepCounterSnapshot(
                initialized = true,
                lastRawSteps = 100f,
                lastDateKey = "2026-12-29",
                lastBootCount = -1,
                lastBootId = "boot-a",
                dailySteps = 50L
            )
        )

        assertEquals(
            200L,
            accumulator.onEvent(
                rawSteps = 150f,
                dateKey = "2026-12-29",
                bootCount = -1,
                bootId = "boot-b",
                elapsedRealtime = 2_000L
            )
        )
    }

    @Test
    fun `date change plus reboot uses a safe baseline`() {
        val accumulator = StepCounterAccumulator()
        accumulator.onEvent(100f, "2026-12-29", 1)
        accumulator.onEvent(150f, "2026-12-29", 1)

        assertEquals(0L, accumulator.onEvent(10f, "2026-12-30", 2))
        assertEquals(10L, accumulator.onEvent(20f, "2026-12-30", 2))
    }

    @Test
    fun `elapsedRealtime decrease detects reboot without boot count`() {
        val accumulator = StepCounterAccumulator(
            StepCounterSnapshot(
                initialized = true,
                lastRawSteps = 100f,
                lastDateKey = "2026-12-29",
                lastBootCount = -1,
                lastBootId = "boot-a",
                lastElapsedRealtime = 1_000L,
                dailySteps = 50L
            )
        )

        assertEquals(
            200L,
            accumulator.onEvent(
                rawSteps = 150f,
                dateKey = "2026-12-29",
                bootCount = -1,
                bootId = "boot-a",
                elapsedRealtime = 500L
            )
        )
    }

    @Test
    fun `snapshot restores the accumulator`() {
        val accumulator = StepCounterAccumulator()
        accumulator.onEvent(100f, "2026-12-29", 1)
        accumulator.onEvent(150f, "2026-12-29", 1)

        val restored = StepCounterAccumulator(accumulator.snapshot())

        assertEquals(65L, restored.onEvent(165f, "2026-12-29", 1))
    }
}

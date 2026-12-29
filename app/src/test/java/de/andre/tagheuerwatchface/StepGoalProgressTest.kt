package de.andre.tagheuerwatchface

import de.andre.tagheuerwatchface.StepCycleColor.ORANGE
import de.andre.tagheuerwatchface.StepCycleColor.TURQUOISE
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class StepGoalProgressTest {
    @Test
    fun `before the goal the first cycle is orange`() {
        val progress = StepGoalProgress(steps = 8_542, goal = 10_000)

        assertEquals(0, progress.completedCycles)
        assertEquals(0.8542f, progress.progressInCycle, 0.0001f)
        assertEquals(ORANGE, progress.currentColor)
        assertFalse(progress.showPreviousFullRing)
    }

    @Test
    fun `exactly at the goal the first cycle is complete`() {
        val progress = StepGoalProgress(steps = 10_000, goal = 10_000)

        assertEquals(1, progress.completedCycles)
        assertEquals(0f, progress.progressInCycle, 0f)
        assertEquals(TURQUOISE, progress.currentColor)
        assertEquals(ORANGE, progress.previousColor)
        assertTrue(progress.showPreviousFullRing)
    }

    @Test
    fun `after the goal the next cycle uses a different color`() {
        val progress = StepGoalProgress(steps = 10_240, goal = 10_000)

        assertEquals(1, progress.completedCycles)
        assertEquals(0.024f, progress.progressInCycle, 0.0001f)
        assertEquals(TURQUOISE, progress.currentColor)
        assertEquals(ORANGE, progress.previousColor)
        assertTrue(progress.showPreviousFullRing)
    }

    @Test
    fun `colors alternate on later cycles`() {
        val progress = StepGoalProgress(steps = 20_000, goal = 10_000)

        assertEquals(2, progress.completedCycles)
        assertEquals(ORANGE, progress.currentColor)
        assertEquals(TURQUOISE, progress.previousColor)
        assertTrue(progress.showPreviousFullRing)
    }

    @Test(expected = IllegalArgumentException::class)
    fun `goal must be positive`() {
        StepGoalProgress(steps = 1, goal = 0)
    }
}

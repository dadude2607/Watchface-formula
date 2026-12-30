package de.andre.tagheuerwatchface

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class DailyStepsSelectionTest {
    @Test
    fun `a newly started platform counter does not replace existing steps`() {
        assertEquals(123L as Long?, selectDailySteps(null, 0L, 123L))
        assertEquals(123L as Long?, selectDailySteps(null, 28L, 123L))
    }

    @Test
    fun `uses the most complete count without adding data sources`() {
        assertEquals(500L as Long?, selectDailySteps(500L, 490L, 123L))
        assertEquals(490L as Long?, selectDailySteps(null, 490L, 123L))
    }

    @Test
    fun `distinguishes no reading from zero steps`() {
        assertNull(selectDailySteps(null, null, null))
        assertEquals(0L as Long?, selectDailySteps(null, 0L, null))
    }
}

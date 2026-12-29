package de.andre.tagheuerwatchface

import org.junit.Assert.assertEquals
import org.junit.Test

class StopwatchFormatterTest {
    @Test
    fun `formats zero`() {
        assertEquals("00:00.00", formatStopwatch(0))
    }

    @Test
    fun `formats minutes seconds and hundredths`() {
        assertEquals("01:01.23", formatStopwatch(61_234))
    }

    @Test
    fun `minutes do not wrap after one hour`() {
        assertEquals("60:00.00", formatStopwatch(3_600_000))
    }

    @Test
    fun `negative values are clamped to zero`() {
        assertEquals("00:00.00", formatStopwatch(-1))
    }
}

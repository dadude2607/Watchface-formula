package de.andre.tagheuerwatchface

import org.junit.Assert.assertEquals
import org.junit.Test

class BatteryPercentTest {
    @Test
    fun `converts level and scale to percent`() {
        assertEquals(87, batteryPercent(87, 100))
        assertEquals(50, batteryPercent(1, 2))
    }

    @Test
    fun `invalid scale returns zero`() {
        assertEquals(0, batteryPercent(1, 0))
    }

    @Test
    fun `percent is clamped to the valid range`() {
        assertEquals(100, batteryPercent(120, 100))
        assertEquals(0, batteryPercent(-5, 100))
    }
}

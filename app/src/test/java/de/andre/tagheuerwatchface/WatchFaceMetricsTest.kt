package de.andre.tagheuerwatchface

import de.andre.tagheuerwatchface.WatchFaceRegion.DATE
import de.andre.tagheuerwatchface.WatchFaceRegion.NONE
import de.andre.tagheuerwatchface.WatchFaceRegion.STEPS
import de.andre.tagheuerwatchface.WatchFaceRegion.STOPWATCH
import org.junit.Assert.assertEquals
import org.junit.Test

class WatchFaceMetricsTest {
    private val metrics = WatchFaceMetrics(432f, 432f)

    @Test
    fun `regions match the drawn complications`() {
        assertEquals(
            STOPWATCH,
            metrics.regionAt(metrics.topSubdialCenter.x, metrics.topSubdialCenter.y)
        )
        assertEquals(
            STEPS,
            metrics.regionAt(metrics.leftSubdialCenter.x, metrics.leftSubdialCenter.y)
        )
        assertEquals(
            DATE,
            metrics.regionAt(metrics.dateRect.centerX(), metrics.dateRect.centerY())
        )
    }

    @Test
    fun `center and outside are inactive`() {
        assertEquals(NONE, metrics.regionAt(metrics.centerX, metrics.centerY))
        assertEquals(NONE, metrics.regionAt(-10f, -10f))
        assertEquals(NONE, metrics.regionAt(1_000f, 1_000f))
    }
}

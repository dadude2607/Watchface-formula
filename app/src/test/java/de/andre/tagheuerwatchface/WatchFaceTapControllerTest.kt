package de.andre.tagheuerwatchface

import de.andre.tagheuerwatchface.WatchFaceAction.OPEN_CALENDAR
import de.andre.tagheuerwatchface.WatchFaceAction.OPEN_STEPS
import de.andre.tagheuerwatchface.WatchFaceAction.RESET_STOPWATCH
import de.andre.tagheuerwatchface.WatchFaceAction.TOGGLE_STOPWATCH
import de.andre.tagheuerwatchface.WatchFaceRegion.DATE
import de.andre.tagheuerwatchface.WatchFaceRegion.NONE
import de.andre.tagheuerwatchface.WatchFaceRegion.STEPS
import de.andre.tagheuerwatchface.WatchFaceRegion.STOPWATCH
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class WatchFaceTapControllerTest {
    @Test
    fun `single stopwatch tap toggles after timeout`() {
        val controller = WatchFaceTapController()

        assertTrue(controller.onTap(STOPWATCH, 0).isEmpty())
        assertEquals(listOf(TOGGLE_STOPWATCH), controller.onTimeout())
        assertTrue(controller.onTimeout().isEmpty())
    }

    @Test
    fun `double stopwatch tap resets without a toggle`() {
        val controller = WatchFaceTapController()

        assertTrue(controller.onTap(STOPWATCH, 0).isEmpty())
        assertEquals(listOf(RESET_STOPWATCH), controller.onTap(STOPWATCH, 200))
        assertTrue(controller.onTimeout().isEmpty())
    }

    @Test
    fun `taps outside the double tap window are separate singles`() {
        val controller = WatchFaceTapController()

        assertTrue(controller.onTap(STOPWATCH, 0).isEmpty())
        assertEquals(listOf(TOGGLE_STOPWATCH), controller.onTimeout())
        assertTrue(controller.onTap(STOPWATCH, 400).isEmpty())
        assertEquals(listOf(TOGGLE_STOPWATCH), controller.onTimeout())
    }

    @Test
    fun `steps and date open their native targets`() {
        val controller = WatchFaceTapController()

        assertEquals(listOf(OPEN_STEPS), controller.onTap(STEPS, 0))
        assertEquals(listOf(OPEN_CALENDAR), controller.onTap(DATE, 1))
        assertTrue(controller.onTap(NONE, 2).isEmpty())
    }

    @Test
    fun `another region executes the pending stopwatch toggle first`() {
        val controller = WatchFaceTapController()

        assertTrue(controller.onTap(STOPWATCH, 0).isEmpty())
        assertEquals(
            listOf(TOGGLE_STOPWATCH, OPEN_STEPS),
            controller.onTap(STEPS, 100)
        )
        assertTrue(controller.onTimeout().isEmpty())
    }

    @Test
    fun `none region executes a pending stopwatch toggle`() {
        val controller = WatchFaceTapController()

        assertTrue(controller.onTap(STOPWATCH, 0).isEmpty())
        assertEquals(listOf(TOGGLE_STOPWATCH), controller.onTap(NONE, 100))
        assertTrue(controller.onTimeout().isEmpty())
    }

    @Test
    fun `cancel executes a pending stopwatch toggle`() {
        val controller = WatchFaceTapController()

        assertTrue(controller.onTap(STOPWATCH, 0).isEmpty())
        assertEquals(listOf(TOGGLE_STOPWATCH), controller.onCancel())
        assertTrue(controller.onTimeout().isEmpty())
    }

    @Test
    fun `late second tap preserves the first single tap`() {
        val controller = WatchFaceTapController()

        assertTrue(controller.onTap(STOPWATCH, 0).isEmpty())
        assertEquals(listOf(TOGGLE_STOPWATCH), controller.onTap(STOPWATCH, 400))
        assertEquals(listOf(TOGGLE_STOPWATCH), controller.onTimeout())
    }
}

package de.andre.tagheuerwatchface

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Rect
import java.io.File
import java.io.FileOutputStream
import java.time.ZoneId
import java.time.ZonedDateTime
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RuntimeEnvironment
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class WatchFacePainterPreviewTest {
    @Test
    fun `render interactive and ambient design previews`() {
        renderPreview("painter-preview.png", ambient = false)
        val ambient = renderPreview("painter-ambient-preview.png", ambient = true)
        val dialColor = ambient.getPixel(110, 125)
        assertTrue("The ambient dial retains its blue artwork", Color.blue(dialColor) > 25)
        assertTrue("The ambient dial retains its blue artwork", Color.blue(dialColor) > Color.red(dialColor) + 10)
    }

    private fun renderPreview(fileName: String, ambient: Boolean): Bitmap {
        val bitmap = Bitmap.createBitmap(432, 432, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val dateTime = ZonedDateTime.of(
            2026,
            12,
            8,
            10,
            10,
            37,
            0,
            ZoneId.of("Europe/Berlin")
        )
        val state = WatchFaceRenderState(
            stopwatch = StopwatchState(),
            stopwatchElapsedMillis = 0L,
            batteryPercent = 87,
            stepsToday = 10_240L,
            ambient = ambient
        )

        val dial = BitmapFactory.decodeResource(RuntimeEnvironment.getApplication().resources, R.drawable.formula_dial)
        WatchFacePainter(dial).draw(
            canvas = canvas,
            bounds = Rect(0, 0, 432, 432),
            dateTime = dateTime,
            state = state,
            metrics = WatchFaceMetrics(432f, 432f)
        )

        val output = File("build/reports/$fileName")
        output.parentFile?.mkdirs()
        FileOutputStream(output).use { stream ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, stream)
        }
        assertTrue(output.exists())
        return bitmap
    }
}

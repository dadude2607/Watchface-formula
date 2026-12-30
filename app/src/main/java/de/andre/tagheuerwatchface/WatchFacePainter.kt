package de.andre.tagheuerwatchface

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import java.time.ZonedDateTime
import java.util.Locale

data class WatchFaceRenderState(
    val stopwatch: StopwatchState,
    val stopwatchElapsedMillis: Long,
    val batteryPercent: Int,
    val stepsToday: Long?,
    val stepGoal: Long = 10_000L,
    val ambient: Boolean,
    val stepsPermissionRequired: Boolean = false
)

class WatchFacePainter(private val dial: Bitmap) {
    private val dialPaint = Paint(Paint.FILTER_BITMAP_FLAG)
    private val handMetal = LinearGradient(
        -0.5f, 0f, 0.5f, 0f,
        intArrayOf(0xFF6D747D.toInt(), Color.WHITE, 0xFF9FA6AA.toInt(), 0xFF515960.toInt()),
        floatArrayOf(0f, 0.22f, 0.74f, 1f), Shader.TileMode.CLAMP
    )
    private val handOutline = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0xFF333B45.toInt()
        style = Paint.Style.STROKE
        strokeWidth = 0.035f
    }
    private val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
    }
    private val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textAlign = Paint.Align.CENTER
        typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
    }
    private val inlayPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val path = Path()

    fun draw(
        canvas: Canvas,
        bounds: Rect,
        dateTime: ZonedDateTime,
        state: WatchFaceRenderState,
        metrics: WatchFaceMetrics
    ) {
        val ambient = state.ambient
        val primary = if (ambient) AMBIENT_TEXT else Color.WHITE
        val accent = if (ambient) AMBIENT_ORANGE else ORANGE
        val size = metrics.size
        val left = bounds.exactCenterX() - size / 2f
        val top = bounds.exactCenterY() - size / 2f

        canvas.drawColor(Color.BLACK)
        dialPaint.alpha = if (ambient) AMBIENT_DIAL_ALPHA else 255
        canvas.drawBitmap(dial, null, RectF(left, top, left + size, top + size), dialPaint)

        drawStopwatchContent(canvas, metrics, state, primary, accent)
        drawStepsContent(canvas, metrics, state, primary)
        drawBatteryContent(canvas, metrics, state, primary, accent)
        drawDate(canvas, metrics, dateTime)
        drawHands(canvas, metrics, dateTime, ambient)
    }

    private fun drawHands(
        canvas: Canvas,
        metrics: WatchFaceMetrics,
        dateTime: ZonedDateTime,
        ambient: Boolean
    ) {
        val size = metrics.size
        val second = dateTime.second + dateTime.nano / 1_000_000_000f
        val minute = dateTime.minute + second / 60f
        val hour = (dateTime.hour % 12) + minute / 60f
        val hourAngle = hour * 30f
        val minuteAngle = minute * 6f
        val secondAngle = second * 6f
        drawHand(canvas, metrics, hourAngle, size * 0.310f, size * 0.065f, ambient)
        drawHand(canvas, metrics, minuteAngle, size * 0.435f, size * 0.050f, ambient)
        fillPaint.style = Paint.Style.FILL
        fillPaint.color = 0xFF818588.toInt()
        canvas.drawCircle(metrics.centerX, metrics.centerY, size * 0.035f, fillPaint)
        if (!ambient) drawSecondsHand(canvas, metrics, secondAngle)
        fillPaint.color = if (ambient) AMBIENT_ORANGE else ORANGE
        canvas.drawCircle(metrics.centerX, metrics.centerY, size * 0.021f, fillPaint)
    }

    private fun drawHand(
        canvas: Canvas,
        metrics: WatchFaceMetrics,
        angle: Float,
        length: Float,
        width: Float,
        ambient: Boolean
    ) {
        canvas.save()
        canvas.translate(metrics.centerX, metrics.centerY)
        canvas.rotate(angle)
        canvas.scale(width, width)
        val tip = -length / width
        path.reset()
        path.moveTo(0f, tip)
        path.lineTo(0.39f, tip + 0.54f)
        path.lineTo(0.5f, -0.1f)
        path.lineTo(0.22f, 0.3f)
        path.lineTo(-0.22f, 0.3f)
        path.lineTo(-0.5f, -0.1f)
        path.lineTo(-0.39f, tip + 0.54f)
        path.close()
        fillPaint.style = Paint.Style.FILL
        fillPaint.color = Color.WHITE
        fillPaint.alpha = if (ambient) AMBIENT_DIAL_ALPHA else 255
        fillPaint.shader = handMetal
        canvas.drawPath(path, fillPaint)
        fillPaint.shader = null
        fillPaint.alpha = 255
        canvas.drawPath(path, handOutline)
        path.reset()
        path.moveTo(0f, tip + 0.48f)
        path.lineTo(0.27f, tip + 0.77f)
        path.lineTo(0.30f, -0.82f)
        path.lineTo(-0.30f, -0.82f)
        path.lineTo(-0.27f, tip + 0.77f)
        path.close()
        inlayPaint.color = if (ambient) AMBIENT_TEXT else 0xFFF9F8F3.toInt()
        canvas.drawPath(path, inlayPaint)
        canvas.drawPath(path, handOutline)
        canvas.restore()
    }

    private fun drawSecondsHand(canvas: Canvas, metrics: WatchFaceMetrics, angle: Float) {
        val size = metrics.size
        canvas.save()
        canvas.translate(metrics.centerX, metrics.centerY)
        canvas.rotate(angle)
        fillPaint.style = Paint.Style.FILL
        fillPaint.color = ORANGE_RED
        path.reset()
        path.moveTo(0f, -size * 0.449f)
        path.lineTo(size * 0.0045f, size * 0.073f)
        path.lineTo(-size * 0.0045f, size * 0.073f)
        path.close()
        canvas.drawPath(path, fillPaint)
        strokePaint.style = Paint.Style.STROKE
        strokePaint.color = ORANGE_RED
        strokePaint.strokeWidth = size * 0.006f
        canvas.drawCircle(0f, size * 0.081f, size * 0.016f, strokePaint)
        canvas.restore()
    }

    private fun drawStopwatchContent(
        canvas: Canvas,
        metrics: WatchFaceMetrics,
        state: WatchFaceRenderState,
        primary: Int,
        accent: Int
    ) {
        val center = metrics.topSubdialCenter
        val radius = metrics.subdialRadius
        drawTextFit(
            canvas,
            formatStopwatch(state.stopwatchElapsedMillis),
            center.x,
            center.y - radius * 0.055f,
            radius * 1.55f,
            radius * 0.35f,
            primary,
            textPaint
        )
        val buttonY = center.y + radius * 0.42f
        strokePaint.color = accent
        strokePaint.strokeWidth = radius * 0.026f
        canvas.drawCircle(center.x, buttonY, radius * 0.12f, strokePaint)
        drawPlayTriangle(canvas, center.x, buttonY, radius * 0.085f, accent)
    }

    private fun drawPlayTriangle(canvas: Canvas, x: Float, y: Float, size: Float, color: Int) {
        path.reset()
        path.moveTo(x - size * 0.35f, y - size * 0.50f)
        path.lineTo(x + size * 0.55f, y)
        path.lineTo(x - size * 0.35f, y + size * 0.50f)
        path.close()
        fillPaint.style = Paint.Style.FILL
        fillPaint.color = color
        canvas.drawPath(path, fillPaint)
    }

    private fun drawStepsContent(
        canvas: Canvas,
        metrics: WatchFaceMetrics,
        state: WatchFaceRenderState,
        primary: Int
    ) {
        val center = metrics.leftSubdialCenter
        val radius = metrics.subdialRadius
        val steps = state.stepsToday
        val progress = StepGoalProgress(steps ?: 0L, state.stepGoal)
        drawStepProgressRing(canvas, center, radius * 0.905f, radius * 0.065f, progress, state.ambient)
        val text = when {
            steps != null -> String.format(Locale.GERMANY, "%,d", steps)
            state.stepsPermissionRequired && !state.ambient -> "Antippen"
            else -> "–"
        }
        drawTextFit(
            canvas,
            text,
            center.x,
            center.y - radius * 0.05f,
            radius * 1.45f,
            radius * 0.34f,
            primary,
            textPaint
        )
    }

    private fun drawStepProgressRing(
        canvas: Canvas,
        center: Point,
        radius: Float,
        width: Float,
        progress: StepGoalProgress,
        ambient: Boolean
    ) {
        val rect = RectF(center.x - radius, center.y - radius, center.x + radius, center.y + radius)
        strokePaint.style = Paint.Style.STROKE
        strokePaint.strokeWidth = width
        strokePaint.color = if (ambient) AMBIENT_RING_TRACK else GRAY
        canvas.drawArc(rect, 0f, 360f, false, strokePaint)
        if (progress.showPreviousFullRing) {
            strokePaint.color = cycleColor(progress.previousColor, ambient)
            canvas.drawArc(rect, 0f, 360f, false, strokePaint)
        }
        if (progress.progressInCycle > 0f) {
            strokePaint.color = cycleColor(progress.currentColor, ambient)
            canvas.drawArc(rect, -90f, 360f * progress.progressInCycle, false, strokePaint)
        }
    }

    private fun cycleColor(color: StepCycleColor, ambient: Boolean): Int =
        when (color) {
            StepCycleColor.ORANGE -> if (ambient) AMBIENT_ORANGE else ORANGE
            StepCycleColor.TURQUOISE -> if (ambient) AMBIENT_TURQUOISE else TURQUOISE
        }

    private fun drawBatteryContent(
        canvas: Canvas,
        metrics: WatchFaceMetrics,
        state: WatchFaceRenderState,
        primary: Int,
        accent: Int
    ) {
        val center = metrics.bottomSubdialCenter
        val radius = metrics.subdialRadius
        val ringRadius = radius * 0.905f
        val rect = RectF(center.x - ringRadius, center.y - ringRadius, center.x + ringRadius, center.y + ringRadius)
        strokePaint.style = Paint.Style.STROKE
        strokePaint.strokeWidth = radius * 0.065f
        strokePaint.color = if (state.ambient) AMBIENT_RING_TRACK else GRAY
        canvas.drawArc(rect, 0f, 360f, false, strokePaint)
        strokePaint.color = accent
        canvas.drawArc(rect, -90f, state.batteryPercent * 3.6f, false, strokePaint)

        drawTextFit(
            canvas,
            "${state.batteryPercent} %",
            center.x,
            center.y - radius * 0.05f,
            radius * 1.35f,
            radius * 0.34f,
            primary,
            textPaint
        )
        drawBatteryIcon(canvas, center.x, center.y + radius * 0.34f, radius * 0.34f, primary, accent)
    }

    private fun drawBatteryIcon(canvas: Canvas, x: Float, y: Float, size: Float, color: Int, accent: Int) {
        val width = size * 1.35f
        val height = size * 0.70f
        strokePaint.style = Paint.Style.STROKE
        strokePaint.color = color
        strokePaint.strokeWidth = kotlin.math.max(1f, size * 0.10f)
        canvas.drawRoundRect(
            RectF(x - width / 2f, y - height / 2f, x + width / 2f, y + height / 2f),
            size * 0.10f,
            size * 0.10f,
            strokePaint
        )
        canvas.drawLine(x + width / 2f, y - height * 0.20f, x + width * 0.65f, y - height * 0.20f, strokePaint)
        canvas.drawLine(x + width * 0.65f, y - height * 0.20f, x + width * 0.65f, y + height * 0.20f, strokePaint)
        canvas.drawLine(x + width * 0.65f, y + height * 0.20f, x + width / 2f, y + height * 0.20f, strokePaint)

        path.reset()
        path.moveTo(x + size * 0.10f, y - height * 0.35f)
        path.lineTo(x - size * 0.20f, y + size * 0.05f)
        path.lineTo(x + size * 0.05f, y + size * 0.05f)
        path.lineTo(x - size * 0.10f, y + height * 0.35f)
        path.lineTo(x + size * 0.25f, y - size * 0.05f)
        path.lineTo(x, y - size * 0.05f)
        path.close()
        fillPaint.style = Paint.Style.FILL
        fillPaint.color = accent
        canvas.drawPath(path, fillPaint)
    }

    private fun drawDate(
        canvas: Canvas,
        metrics: WatchFaceMetrics,
        dateTime: ZonedDateTime
    ) {
        val rect = metrics.dateRect
        drawTextFit(
            canvas,
            dateTime.dayOfMonth.toString(),
            rect.centerX(),
            rect.centerY(),
            (rect.right - rect.left) * 0.72f,
            (rect.bottom - rect.top) * 0.68f,
            Color.BLACK,
            textPaint
        )
    }

    private fun drawTextFit(
        canvas: Canvas,
        text: String,
        centerX: Float,
        centerY: Float,
        maxWidth: Float,
        initialTextSize: Float,
        color: Int,
        paint: Paint
    ) {
        if (text.isEmpty()) return
        var textSize = initialTextSize
        paint.textSize = textSize
        paint.color = color
        while (paint.measureText(text) > maxWidth && textSize > 6f) {
            textSize -= 1f
            paint.textSize = textSize
        }
        val bounds = Rect()
        paint.getTextBounds(text, 0, text.length, bounds)
        val baseline = centerY - (bounds.top + bounds.bottom) / 2f
        canvas.drawText(text, centerX, baseline, paint)
    }

    private companion object {
        val GRAY = 0xFF6E7D8C.toInt()
        val ORANGE = 0xFFFF7A18.toInt()
        val ORANGE_RED = 0xFFFF5214.toInt()
        val TURQUOISE = 0xFF28D2C8.toInt()
        const val AMBIENT_DIAL_ALPHA = 200
        val AMBIENT_TEXT = 0xFFE0E4E8.toInt()
        val AMBIENT_ORANGE = 0xFFD97226.toInt()
        val AMBIENT_TURQUOISE = 0xFF22ABA3.toInt()
        val AMBIENT_RING_TRACK = 0xFF55616D.toInt()
    }
}

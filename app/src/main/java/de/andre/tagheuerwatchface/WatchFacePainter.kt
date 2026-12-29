package de.andre.tagheuerwatchface

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Typeface
import java.time.ZonedDateTime
import java.util.Locale
import kotlin.math.cos
import kotlin.math.sin

data class WatchFaceRenderState(
    val stopwatch: StopwatchState,
    val stopwatchElapsedMillis: Long,
    val batteryPercent: Int,
    val stepsToday: Long?,
    val stepGoal: Long = 10_000L,
    val ambient: Boolean
)

class WatchFacePainter {
    private val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
    }
    private val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textAlign = Paint.Align.CENTER
        typeface = Typeface.create("monospace", Typeface.BOLD)
    }
    private val brandPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textAlign = Paint.Align.LEFT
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
        val primary = if (ambient) AMBIENT_WHITE else SILVER
        val secondary = if (ambient) AMBIENT_GRAY else GRAY
        val accent = if (ambient) AMBIENT_WHITE else ORANGE
        val dialColor = if (ambient) Color.BLACK else DIAL_BLUE
        val subdialColor = if (ambient) Color.rgb(18, 18, 18) else SUBDIAL_BLUE
        val size = metrics.size
        val centerX = metrics.centerX
        val centerY = metrics.centerY
        val dialRadius = size * 0.485f

        fillPaint.style = Paint.Style.FILL
        fillPaint.color = Color.BLACK
        canvas.drawRect(bounds, fillPaint)
        fillPaint.color = dialColor
        canvas.drawCircle(centerX, centerY, dialRadius, fillPaint)
        strokePaint.style = Paint.Style.STROKE
        strokePaint.color = primary
        strokePaint.strokeWidth = size * 0.006f
        canvas.drawCircle(centerX, centerY, dialRadius, strokePaint)

        drawMinuteTrack(canvas, metrics, dialRadius, primary, secondary)
        drawHourIndices(canvas, metrics, dialRadius, primary, accent, ambient)

        drawSubdialBase(canvas, metrics.topSubdialCenter, metrics.subdialRadius, size, subdialColor, primary, secondary)
        drawSubdialBase(canvas, metrics.leftSubdialCenter, metrics.subdialRadius, size, subdialColor, primary, secondary)
        drawSubdialBase(canvas, metrics.bottomSubdialCenter, metrics.subdialRadius, size, subdialColor, primary, secondary)

        drawHands(canvas, metrics, dateTime, primary, ambient)

        drawStopwatchContent(canvas, metrics, state, primary, accent)
        drawStepsContent(canvas, metrics, state, primary, ambient)
        drawBatteryContent(canvas, metrics, state, primary, accent, ambient)
        drawBrand(canvas, metrics, primary, secondary, ambient)
        drawDate(canvas, metrics, dateTime, dialColor, primary)
        drawSwissMade(canvas, metrics, primary, secondary, ambient)
    }

    private fun drawMinuteTrack(
        canvas: Canvas,
        metrics: WatchFaceMetrics,
        radius: Float,
        primary: Int,
        secondary: Int
    ) {
        val size = metrics.size
        for (index in 0 until 60) {
            val angle = Math.toRadians((index * 6).toDouble())
            val outer = radius * 0.97f
            val inner = if (index % 5 == 0) radius * 0.91f else radius * 0.94f
            val dx = sin(angle).toFloat()
            val dy = -cos(angle).toFloat()
            strokePaint.color = if (index % 5 == 0) primary else secondary
            strokePaint.strokeWidth = if (index % 5 == 0) size * 0.004f else size * 0.002f
            canvas.drawLine(
                metrics.centerX + dx * inner,
                metrics.centerY + dy * inner,
                metrics.centerX + dx * outer,
                metrics.centerY + dy * outer,
                strokePaint
            )
        }
    }

    private fun drawHourIndices(
        canvas: Canvas,
        metrics: WatchFaceMetrics,
        radius: Float,
        primary: Int,
        accent: Int,
        ambient: Boolean
    ) {
        val size = metrics.size
        val width = size * 0.025f
        val height = size * 0.065f
        for (index in 0 until 12) {
            canvas.save()
            canvas.rotate(index * 30f, metrics.centerX, metrics.centerY)
            fillPaint.style = Paint.Style.FILL
            fillPaint.color = if (!ambient && index % 3 == 0) accent else primary
            val rect = RectF(
                metrics.centerX - width / 2f,
                metrics.centerY - radius * 0.86f,
                metrics.centerX + width / 2f,
                metrics.centerY - radius * 0.86f + height
            )
            canvas.drawRoundRect(rect, width / 2f, width / 2f, fillPaint)
            canvas.restore()
        }
    }

    private fun drawSubdialBase(
        canvas: Canvas,
        center: Point,
        radius: Float,
        size: Float,
        subdialColor: Int,
        primary: Int,
        secondary: Int
    ) {
        fillPaint.style = Paint.Style.FILL
        fillPaint.color = subdialColor
        canvas.drawCircle(center.x, center.y, radius, fillPaint)
        strokePaint.style = Paint.Style.STROKE
        strokePaint.color = primary
        strokePaint.strokeWidth = size * 0.004f
        canvas.drawCircle(center.x, center.y, radius, strokePaint)
        strokePaint.color = secondary
        strokePaint.strokeWidth = size * 0.002f
        canvas.drawCircle(center.x, center.y, radius * 0.82f, strokePaint)

        for (index in 0 until 60) {
            val angle = Math.toRadians((index * 6).toDouble())
            val inner = radius * 0.88f
            val outer = radius * 0.96f
            val dx = sin(angle).toFloat()
            val dy = -cos(angle).toFloat()
            strokePaint.color = secondary
            strokePaint.strokeWidth = kotlin.math.max(1f, size * 0.0015f)
            canvas.drawLine(
                center.x + dx * inner,
                center.y + dy * inner,
                center.x + dx * outer,
                center.y + dy * outer,
                strokePaint
            )
        }
    }

    private fun drawBrand(
        canvas: Canvas,
        metrics: WatchFaceMetrics,
        primary: Int,
        secondary: Int,
        ambient: Boolean
    ) {
        val size = metrics.size
        val brandLeft = metrics.centerX + size * 0.15f
        val brandTop = metrics.centerY - size * 0.215f
        val brandRight = metrics.centerX + size * 0.43f
        val brandBottom = metrics.centerY - size * 0.09f
        fillPaint.style = Paint.Style.FILL
        fillPaint.color = if (ambient) Color.BLACK else DIAL_BLUE
        canvas.drawRoundRect(
            RectF(brandLeft, brandTop, brandRight, brandBottom),
            size * 0.012f,
            size * 0.012f,
            fillPaint
        )
        brandPaint.color = primary
        brandPaint.textSize = size * 0.028f
        canvas.drawText(
            "TAG HEUER",
            metrics.centerX + size * 0.17f,
            metrics.centerY - size * 0.19f,
            brandPaint
        )
        brandPaint.textSize = size * 0.024f
        canvas.drawText(
            "FORMULA 1",
            metrics.centerX + size * 0.17f,
            metrics.centerY - size * 0.15f,
            brandPaint
        )
        brandPaint.color = if (ambient) primary else secondary
        brandPaint.textSize = size * 0.020f
        canvas.drawText(
            "CALIBRE 16",
            metrics.centerX + size * 0.17f,
            metrics.centerY - size * 0.115f,
            brandPaint
        )
    }

    private fun drawHands(
        canvas: Canvas,
        metrics: WatchFaceMetrics,
        dateTime: ZonedDateTime,
        primary: Int,
        ambient: Boolean
    ) {
        val size = metrics.size
        val second = dateTime.second + dateTime.nano / 1_000_000_000f
        val minute = dateTime.minute + second / 60f
        val hour = (dateTime.hour % 12) + minute / 60f
        val hourAngle = hour * 30f
        val minuteAngle = minute * 6f
        val secondAngle = second * 6f
        val inlay = if (ambient) AMBIENT_GRAY else Color.WHITE

        drawHand(canvas, metrics, hourAngle, size * 0.27f, size * 0.035f, primary, inlay)
        drawHand(canvas, metrics, minuteAngle, size * 0.36f, size * 0.025f, primary, inlay)
        if (!ambient) {
            drawSecondsHand(canvas, metrics, secondAngle)
        } else {
            fillPaint.style = Paint.Style.FILL
            fillPaint.color = AMBIENT_GRAY
            canvas.drawCircle(metrics.centerX, metrics.centerY, size * 0.018f, fillPaint)
        }
    }

    private fun drawHand(
        canvas: Canvas,
        metrics: WatchFaceMetrics,
        angle: Float,
        length: Float,
        width: Float,
        color: Int,
        inlayColor: Int
    ) {
        val size = metrics.size
        canvas.save()
        canvas.rotate(angle, metrics.centerX, metrics.centerY)
        fillPaint.style = Paint.Style.FILL
        fillPaint.color = color
        val rect = RectF(
            metrics.centerX - width / 2f,
            metrics.centerY - length,
            metrics.centerX + width / 2f,
            metrics.centerY + size * 0.025f
        )
        canvas.drawRoundRect(rect, width / 2f, width / 2f, fillPaint)

        inlayPaint.style = Paint.Style.FILL
        inlayPaint.color = inlayColor
        val inlay = RectF(
            metrics.centerX - width * 0.18f,
            metrics.centerY - length * 0.82f,
            metrics.centerX + width * 0.18f,
            metrics.centerY - length * 0.15f
        )
        canvas.drawRoundRect(inlay, width * 0.18f, width * 0.18f, inlayPaint)
        canvas.restore()
    }

    private fun drawSecondsHand(canvas: Canvas, metrics: WatchFaceMetrics, angle: Float) {
        val size = metrics.size
        val radians = Math.toRadians(angle.toDouble())
        val dx = sin(radians).toFloat()
        val dy = -cos(radians).toFloat()
        val tipX = metrics.centerX + dx * size * 0.43f
        val tipY = metrics.centerY + dy * size * 0.43f
        val counterX = metrics.centerX - dx * size * 0.07f
        val counterY = metrics.centerY - dy * size * 0.07f

        strokePaint.style = Paint.Style.STROKE
        strokePaint.color = ORANGE_RED
        strokePaint.strokeWidth = size * 0.006f
        canvas.drawLine(counterX, counterY, tipX, tipY, strokePaint)
        canvas.drawCircle(counterX, counterY, size * 0.022f, strokePaint)

        fillPaint.style = Paint.Style.FILL
        fillPaint.color = ORANGE_RED
        canvas.drawCircle(metrics.centerX, metrics.centerY, size * 0.018f, fillPaint)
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
        drawStopwatchIcon(canvas, center.x, center.y - radius * 0.48f, radius * 0.22f, primary)
        drawTextFit(
            canvas,
            formatStopwatch(state.stopwatchElapsedMillis),
            center.x,
            center.y + radius * 0.05f,
            radius * 1.55f,
            radius * 0.30f,
            primary,
            textPaint
        )
        drawPlayTriangle(canvas, center.x, center.y + radius * 0.48f, radius * 0.16f, accent)
    }

    private fun drawStopwatchIcon(canvas: Canvas, x: Float, y: Float, size: Float, color: Int) {
        strokePaint.style = Paint.Style.STROKE
        strokePaint.color = color
        strokePaint.strokeWidth = kotlin.math.max(1.5f, size * 0.10f)
        canvas.drawCircle(x, y, size * 0.55f, strokePaint)

        fillPaint.style = Paint.Style.FILL
        fillPaint.color = color
        val buttonWidth = size * 0.55f
        canvas.drawRoundRect(
            RectF(
                x - buttonWidth / 2f,
                y - size * 0.88f,
                x + buttonWidth / 2f,
                y - size * 0.68f
            ),
            size * 0.05f,
            size * 0.05f,
            fillPaint
        )
        strokePaint.color = color
        canvas.drawLine(
            x + size * 0.45f,
            y - size * 0.35f,
            x + size * 0.75f,
            y - size * 0.55f,
            strokePaint
        )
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
        primary: Int,
        ambient: Boolean
    ) {
        val center = metrics.leftSubdialCenter
        val radius = metrics.subdialRadius
        val steps = state.stepsToday
        val progress = StepGoalProgress(steps ?: 0L, state.stepGoal)
        drawStepProgressRing(canvas, center, radius * 0.72f, radius * 0.10f, progress, ambient)
        val text = steps?.let { String.format(Locale.GERMANY, "%,d", it) } ?: "--"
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
        drawStepsIcon(canvas, center.x, center.y + radius * 0.40f, radius * 0.32f, primary)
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
        strokePaint.color = if (ambient) AMBIENT_GRAY else GRAY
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

    private fun cycleColor(color: StepCycleColor, ambient: Boolean): Int {
        if (ambient) return AMBIENT_WHITE
        return when (color) {
            StepCycleColor.ORANGE -> ORANGE
            StepCycleColor.TURQUOISE -> TURQUOISE
        }
    }

    private fun drawStepsIcon(canvas: Canvas, x: Float, y: Float, size: Float, color: Int) {
        strokePaint.style = Paint.Style.STROKE
        strokePaint.color = color
        strokePaint.strokeWidth = kotlin.math.max(1.5f, size * 0.12f)
        fillPaint.style = Paint.Style.FILL
        fillPaint.color = color

        canvas.drawCircle(x, y - size * 0.55f, size * 0.18f, fillPaint)
        canvas.drawLine(x, y - size * 0.30f, x, y + size * 0.25f, strokePaint)
        canvas.drawLine(
            x - size * 0.35f,
            y - size * 0.05f,
            x + size * 0.35f,
            y - size * 0.20f,
            strokePaint
        )
        canvas.drawLine(
            x,
            y + size * 0.25f,
            x - size * 0.30f,
            y + size * 0.70f,
            strokePaint
        )
        canvas.drawLine(
            x,
            y + size * 0.25f,
            x + size * 0.30f,
            y + size * 0.70f,
            strokePaint
        )
    }

    private fun drawBatteryContent(
        canvas: Canvas,
        metrics: WatchFaceMetrics,
        state: WatchFaceRenderState,
        primary: Int,
        accent: Int,
        ambient: Boolean
    ) {
        val center = metrics.bottomSubdialCenter
        val radius = metrics.subdialRadius
        val ringRadius = radius * 0.72f
        val rect = RectF(center.x - ringRadius, center.y - ringRadius, center.x + ringRadius, center.y + ringRadius)
        strokePaint.style = Paint.Style.STROKE
        strokePaint.strokeWidth = radius * 0.10f
        strokePaint.color = if (ambient) AMBIENT_GRAY else GRAY
        canvas.drawArc(rect, 0f, 360f, false, strokePaint)
        strokePaint.color = if (ambient) AMBIENT_WHITE else accent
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
        drawBatteryIcon(canvas, center.x, center.y + radius * 0.42f, radius * 0.22f, primary, accent)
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
        dateTime: ZonedDateTime,
        dialColor: Int,
        primary: Int
    ) {
        val rect = metrics.dateRect
        val androidRect = RectF(rect.left, rect.top, rect.right, rect.bottom)
        fillPaint.style = Paint.Style.FILL
        fillPaint.color = dialColor
        canvas.drawRoundRect(androidRect, metrics.size * 0.012f, metrics.size * 0.012f, fillPaint)
        strokePaint.style = Paint.Style.STROKE
        strokePaint.color = primary
        strokePaint.strokeWidth = metrics.size * 0.003f
        canvas.drawRoundRect(androidRect, metrics.size * 0.012f, metrics.size * 0.012f, strokePaint)
        drawTextFit(
            canvas,
            dateTime.dayOfMonth.toString(),
            rect.centerX(),
            rect.centerY(),
            (rect.right - rect.left) * 0.65f,
            (rect.bottom - rect.top) * 0.65f,
            primary,
            textPaint
        )
    }

    private fun drawSwissMade(
        canvas: Canvas,
        metrics: WatchFaceMetrics,
        primary: Int,
        secondary: Int,
        ambient: Boolean
    ) {
        brandPaint.color = if (ambient) primary else secondary
        brandPaint.textAlign = Paint.Align.CENTER
        brandPaint.textSize = metrics.size * 0.020f
        canvas.drawText(
            "SWISS MADE",
            metrics.centerX,
            metrics.centerY + metrics.size * 0.43f,
            brandPaint
        )
        brandPaint.textAlign = Paint.Align.LEFT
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
        val DIAL_BLUE = 0xFF051830.toInt()
        val SUBDIAL_BLUE = 0xFF08223E.toInt()
        val SILVER = 0xFFCDD7E1.toInt()
        val GRAY = 0xFF6E7D8C.toInt()
        val ORANGE = 0xFFFF7A18.toInt()
        val ORANGE_RED = 0xFFFF5214.toInt()
        val TURQUOISE = 0xFF28D2C8.toInt()
        val AMBIENT_WHITE = 0xFFFFFFFF.toInt()
        val AMBIENT_GRAY = 0xFFAAAAAA.toInt()
    }
}

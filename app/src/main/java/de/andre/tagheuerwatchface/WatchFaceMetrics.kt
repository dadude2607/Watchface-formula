package de.andre.tagheuerwatchface

import kotlin.math.min

data class Point(val x: Float, val y: Float)

data class WatchFaceRect(
    val left: Float,
    val top: Float,
    val right: Float,
    val bottom: Float
) {
    fun centerX(): Float = (left + right) / 2f
    fun centerY(): Float = (top + bottom) / 2f

    fun contains(x: Float, y: Float): Boolean =
        x >= left && x <= right && y >= top && y <= bottom
}

data class WatchFaceMetrics(val width: Float, val height: Float) {
    val size: Float get() = min(width, height)
    val centerX: Float get() = width / 2f
    val centerY: Float get() = height / 2f

    val topSubdialCenter: Point
        get() = Point(centerX, centerY - size * 0.238f)

    val leftSubdialCenter: Point
        get() = Point(centerX - size * 0.271f, centerY - size * 0.009f)

    val bottomSubdialCenter: Point
        get() = Point(centerX, centerY + size * 0.221f)

    val subdialRadius: Float get() = size * 0.117f

    val dateRect: WatchFaceRect
        get() {
            val width = size * 0.083f
            val height = size * 0.083f
            val centerX = centerX + size * 0.386f
            val centerY = centerY + size * 0.004f
            return WatchFaceRect(
                left = centerX - width / 2f,
                top = centerY - height / 2f,
                right = centerX + width / 2f,
                bottom = centerY + height / 2f
            )
        }

    fun regionAt(x: Float, y: Float): WatchFaceRegion {
        if (dateRect.contains(x, y)) return WatchFaceRegion.DATE
        if (distanceTo(leftSubdialCenter, x, y) <= subdialRadius) {
            return WatchFaceRegion.STEPS
        }
        if (distanceTo(topSubdialCenter, x, y) <= subdialRadius) {
            return WatchFaceRegion.STOPWATCH
        }
        return WatchFaceRegion.NONE
    }

    private fun distanceTo(point: Point, x: Float, y: Float): Float {
        val dx = x - point.x
        val dy = y - point.y
        return kotlin.math.sqrt(dx * dx + dy * dy)
    }
}

package de.andre.tagheuerwatchface

import android.content.ComponentName
import android.content.res.Resources
import android.graphics.Canvas
import android.graphics.Rect
import android.graphics.RectF
import androidx.wear.watchface.CanvasComplication
import androidx.wear.watchface.CanvasComplicationFactory
import androidx.wear.watchface.ComplicationSlot
import androidx.wear.watchface.RenderParameters
import androidx.wear.watchface.complications.ComplicationSlotBounds
import androidx.wear.watchface.complications.DefaultComplicationDataSourcePolicy
import androidx.wear.watchface.complications.SystemDataSources
import androidx.wear.watchface.complications.data.ComplicationData
import androidx.wear.watchface.complications.data.ComplicationType
import androidx.wear.watchface.complications.data.GoalProgressComplicationData
import androidx.wear.watchface.complications.data.NoDataComplicationData
import androidx.wear.watchface.complications.data.RangedValueComplicationData
import androidx.wear.watchface.complications.data.ShortTextComplicationData
import java.time.Instant
import java.time.ZonedDateTime

internal object SamsungStepsComplication {
    const val ID = 1

    private val source = ComponentName(
        "com.samsung.android.wear.shealth",
        "com.samsung.android.wear.shealth.complications.steps.StepsComplicationProviderService"
    )

    fun createSlot(): ComplicationSlot {
        val metrics = WatchFaceMetrics(1f, 1f)
        val center = metrics.leftSubdialCenter
        val radius = metrics.subdialRadius
        return ComplicationSlot.createRoundRectComplicationSlotBuilder(
            ID,
            CanvasComplicationFactory { _, _ -> DataOnlyComplication() },
            listOf(
                ComplicationType.GOAL_PROGRESS,
                ComplicationType.RANGED_VALUE,
                ComplicationType.SHORT_TEXT
            ),
            DefaultComplicationDataSourcePolicy(
                source,
                ComplicationType.GOAL_PROGRESS,
                SystemDataSources.NO_DATA_SOURCE,
                ComplicationType.GOAL_PROGRESS
            ),
            ComplicationSlotBounds(
                RectF(center.x - radius, center.y - radius, center.x + radius, center.y + radius)
            )
        ).setFixedComplicationDataSource(true).build()
    }

    fun count(data: ComplicationData?, resources: Resources, time: Instant): Long? {
        if (data == null || !data.validTimeRange.contains(time)) return null
        if (data.dataSource != null && data.dataSource != source) return null
        return when (data) {
            is GoalProgressComplicationData -> countFromValue(data.value)
            is RangedValueComplicationData -> countFromValue(data.value)
            is ShortTextComplicationData -> countFromText(data.text.getTextAt(resources, time))
            else -> null
        }
    }

    private fun countFromValue(value: Float): Long? =
        value.takeIf { it.isFinite() && it >= 0f && it < Float.MAX_VALUE }?.toLong()

    private fun countFromText(text: CharSequence): Long? = text
        .filterNot { it == '.' || it == ',' || it.isWhitespace() || it == '\u202f' }
        .map { it.digitToIntOrNull() ?: return null }
        .joinToString("")
        .toLongOrNull()

    // The painter already draws this dial, so the slot only supplies complication data.
    private class DataOnlyComplication : CanvasComplication {
        private var data: ComplicationData = NoDataComplicationData()

        override fun getData(): ComplicationData = data

        override fun loadData(complicationData: ComplicationData, loadDrawablesAsynchronous: Boolean) {
            data = complicationData
        }

        override fun render(
            canvas: Canvas,
            bounds: Rect,
            zonedDateTime: ZonedDateTime,
            renderParameters: RenderParameters,
            slotId: Int
        ) = Unit

        override fun drawHighlight(
            canvas: Canvas,
            bounds: Rect,
            boundsType: Int,
            zonedDateTime: ZonedDateTime,
            color: Int
        ) = Unit
    }
}

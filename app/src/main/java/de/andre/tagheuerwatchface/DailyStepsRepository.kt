package de.andre.tagheuerwatchface

import android.content.Context
import android.os.SystemClock
import androidx.core.content.ContextCompat
import androidx.health.services.client.HealthServices
import androidx.health.services.client.PassiveListenerCallback
import androidx.health.services.client.data.DataPointContainer
import androidx.health.services.client.data.DataType
import androidx.health.services.client.data.IntervalDataPoint
import androidx.health.services.client.data.PassiveListenerConfig
import java.time.Instant
import java.time.ZonedDateTime

class DailyStepsRepository(
    context: Context,
    private val onStepsChanged: () -> Unit
) : PassiveListenerCallback {
    private val client = HealthServices.getClient(context).passiveMonitoringClient
    private val executor = ContextCompat.getMainExecutor(context)
    private var subscribed = false
    private var registered = false
    private var nextRegistrationTime = 0L
    private var nextFlushTime = 0L
    private var latestReading: IntervalDataPoint<Long>? = null

    fun ensureStarted() {
        val now = SystemClock.elapsedRealtime()
        if (subscribed || now < nextRegistrationTime) return

        nextRegistrationTime = now + RETRY_MS
        val config = PassiveListenerConfig.builder()
            .setDataTypes(setOf(DataType.STEPS_DAILY))
            .build()
        subscribed = true
        try {
            client.setPassiveListenerCallback(config, executor, this)
        } catch (_: RuntimeException) {
            subscribed = false
        }
    }

    override fun onRegistered() {
        if (!subscribed) return
        registered = true
        requestPendingUpdates()
    }

    override fun onRegistrationFailed(throwable: Throwable) {
        registered = false
        subscribed = false
    }

    override fun onPermissionLost() = stop()

    override fun onNewDataPointsReceived(dataPoints: DataPointContainer) {
        if (!subscribed) return
        val reading = dataPoints.getData(DataType.STEPS_DAILY)
            .maxByOrNull { it.endDurationFromBoot } ?: return
        val previous = latestReading
        if (previous != null && previous.endDurationFromBoot >= reading.endDurationFromBoot) return
        latestReading = reading
        onStepsChanged()
    }

    fun stepsToday(dateTime: ZonedDateTime): Long? {
        val reading = latestReading ?: return null
        val bootInstant = Instant.ofEpochMilli(
            System.currentTimeMillis() - SystemClock.elapsedRealtime()
        )
        val readingDate = reading.getEndInstant(bootInstant)
            .atZone(dateTime.zone)
            .toLocalDate()
        return reading.value.takeIf { readingDate == dateTime.toLocalDate() }
    }

    fun requestPendingUpdates() {
        val now = SystemClock.elapsedRealtime()
        if (!registered || now < nextFlushTime) return
        nextFlushTime = now + RETRY_MS
        client.flushAsync()
    }

    fun stop() {
        val wasSubscribed = subscribed
        subscribed = false
        registered = false
        latestReading = null
        if (wasSubscribed) client.clearPassiveListenerCallbackAsync()
    }

    private companion object {
        const val RETRY_MS = 60_000L
    }
}


// Each source describes the same day. A delayed or newly initialized source
// may report fewer steps, so choose the largest count without summing them.
internal fun selectDailySteps(
    healthConnectSteps: Long?,
    platformSteps: Long?,
    sensorSteps: Long?
): Long? = maxOf(
    healthConnectSteps ?: -1L,
    platformSteps ?: -1L,
    sensorSteps ?: -1L
).takeIf { it >= 0L }

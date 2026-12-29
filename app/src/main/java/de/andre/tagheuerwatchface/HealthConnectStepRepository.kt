package de.andre.tagheuerwatchface

import android.content.Context
import android.os.Build
import android.os.SystemClock
import androidx.health.connect.client.HealthConnectClient
import androidx.health.connect.client.permission.HealthPermission
import androidx.health.connect.client.records.StepsRecord
import androidx.health.connect.client.request.AggregateRequest
import androidx.health.connect.client.time.TimeRangeFilter
import java.time.ZonedDateTime
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking

interface HealthConnectStepSource {
    suspend fun readStepsToday(dateTime: ZonedDateTime): Long?
}

class HealthConnectStepSourceImpl(
    private val context: Context
) : HealthConnectStepSource {
    override suspend fun readStepsToday(dateTime: ZonedDateTime): Long? {
        val client = getClientOrNull(context) ?: return null
        if (!hasReadStepsPermission(client)) return null

        val start = dateTime.toLocalDate()
            .atStartOfDay(dateTime.zone)
            .toInstant()
        return try {
            val response = client.aggregate(
                AggregateRequest(
                    metrics = setOf(StepsRecord.COUNT_TOTAL),
                    timeRangeFilter = TimeRangeFilter.between(start, dateTime.toInstant())
                )
            )
            response[StepsRecord.COUNT_TOTAL] ?: 0L
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            null
        }
    }

    companion object {
        fun isAvailable(context: Context): Boolean = getClientOrNull(context) != null

        fun hasReadStepsPermission(context: Context): Boolean = runBlocking {
            val client = getClientOrNull(context) ?: return@runBlocking false
            hasReadStepsPermission(client)
        }

        private fun getClientOrNull(context: Context): HealthConnectClient? {
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.UPSIDE_DOWN_CAKE) return null
            return runCatching {
                HealthConnectClient.getOrCreate(context.applicationContext)
            }.getOrNull()
        }

        private suspend fun hasReadStepsPermission(client: HealthConnectClient): Boolean = try {
            HealthPermission.getReadPermission(StepsRecord::class) in
                client.permissionController.getGrantedPermissions()
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            false
        }
    }
}

class HealthConnectStepRepository(
    context: Context,
    private val scope: CoroutineScope,
    private val onStepsChanged: (Long?) -> Unit,
    private val source: HealthConnectStepSource = HealthConnectStepSourceImpl(context),
    private val nowElapsedRealtime: () -> Long = { SystemClock.elapsedRealtime() }
) {
    private var lastRefreshElapsedRealtime = 0L
    private var currentDateKey: String? = null
    private var refreshInFlight = false
    private var requestGeneration = 0L
    private var lastValue: Long? = null

    fun refreshIfDue(dateTime: ZonedDateTime) {
        val now = nowElapsedRealtime()
        val dateKey = dateTime.toLocalDate().toString()
        val dateChanged = currentDateKey != dateKey
        if (!dateChanged && refreshInFlight) return
        if (!dateChanged && lastRefreshElapsedRealtime != 0L &&
            now - lastRefreshElapsedRealtime < REFRESH_INTERVAL_MS
        ) {
            return
        }

        if (dateChanged) {
            currentDateKey = dateKey
            // Never keep a previous day's value while the new day is loading.
            updateSteps(null)
        }

        val generation = ++requestGeneration
        lastRefreshElapsedRealtime = now
        currentDateKey = dateKey
        refreshInFlight = true
        scope.launch {
            try {
                val value = source.readStepsToday(dateTime)
                if (isCurrent(generation, dateKey)) updateSteps(value)
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                if (isCurrent(generation, dateKey)) updateSteps(null)
            } finally {
                if (generation == requestGeneration) refreshInFlight = false
            }
        }
    }

    private fun isCurrent(generation: Long, dateKey: String): Boolean =
        generation == requestGeneration && currentDateKey == dateKey

    private fun updateSteps(value: Long?) {
        if (lastValue == value) return
        lastValue = value
        onStepsChanged(value)
    }

    companion object {
        private const val REFRESH_INTERVAL_MS = 60_000L

        fun isAvailable(context: Context): Boolean = HealthConnectStepSourceImpl.isAvailable(context)

        fun hasReadStepsPermission(context: Context): Boolean =
            HealthConnectStepSourceImpl.hasReadStepsPermission(context)
    }
}

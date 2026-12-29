package de.andre.tagheuerwatchface

import java.time.ZoneId
import java.time.ZonedDateTime
import org.junit.Assert.assertEquals
import org.junit.Test

class SensorEventTimeTest {
    @Test
    fun `nanosecond sensor timestamp is converted using elapsed nanos`() {
        val zone = ZoneId.of("Europe/Berlin")
        val now = ZonedDateTime.of(2026, 12, 30, 0, 0, 10, 0, zone)
        val nowWallClockMillis = now.toInstant().toEpochMilli()
        val nowElapsedRealtimeNanos = 1_000_000_000_000L
        val eventTimestampNanos = nowElapsedRealtimeNanos - 20_000_000_000L

        val eventWallClockMillis = sensorEventWallClockMillis(
            eventTimestampNanos = eventTimestampNanos,
            nowElapsedRealtimeNanos = nowElapsedRealtimeNanos,
            nowWallClockMillis = nowWallClockMillis
        )

        val expected = ZonedDateTime.of(2026, 12, 29, 23, 59, 50, 0, zone)
        assertEquals(expected.toInstant().toEpochMilli(), eventWallClockMillis)
    }

    @Test
    fun `zero sensor timestamp falls back to delivery time`() {
        assertEquals(
            1_000L,
            sensorEventWallClockMillis(0L, 2_000L, 1_000L)
        )
    }
}

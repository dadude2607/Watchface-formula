package de.andre.tagheuerwatchface

fun sensorEventWallClockMillis(
    eventTimestampNanos: Long,
    nowElapsedRealtimeNanos: Long,
    nowWallClockMillis: Long
): Long {
    if (eventTimestampNanos <= 0L) return nowWallClockMillis
    val ageNanos = (nowElapsedRealtimeNanos - eventTimestampNanos).coerceAtLeast(0L)
    return nowWallClockMillis - ageNanos / 1_000_000L
}

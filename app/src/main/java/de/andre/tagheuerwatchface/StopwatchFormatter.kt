package de.andre.tagheuerwatchface

import java.util.Locale

fun formatStopwatch(elapsedMillis: Long): String {
    val totalMillis = elapsedMillis.coerceAtLeast(0L)
    val minutes = totalMillis / 60_000L
    val seconds = (totalMillis % 60_000L) / 1_000L
    val hundredths = (totalMillis % 1_000L) / 10L
    return String.format(Locale.US, "%02d:%02d.%02d", minutes, seconds, hundredths)
}

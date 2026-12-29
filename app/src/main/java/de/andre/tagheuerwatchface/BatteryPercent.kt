package de.andre.tagheuerwatchface

fun batteryPercent(level: Int, scale: Int): Int {
    if (scale <= 0) return 0
    val percent = (level.toLong() * 100L / scale.toLong()).toInt()
    return percent.coerceIn(0, 100)
}

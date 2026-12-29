package de.andre.tagheuerwatchface

import android.content.Context
import android.provider.Settings
import java.io.File

object BootIdProvider {
    private const val BOOT_ID_PATH = "/proc/sys/kernel/random/boot_id"
    private const val UNKNOWN = "unknown"
    private var cachedBootId: String? = null

    fun getBootId(context: Context): String {
        cachedBootId?.let { return it }

        val procBootId = try {
            File(BOOT_ID_PATH).readText().trim().takeIf { it.isNotEmpty() }
        } catch (_: Exception) {
            null
        }

        val bootId = procBootId ?: Settings.Global.getString(
            context.applicationContext.contentResolver,
            Settings.Global.BOOT_COUNT
        )?.let { count ->
            if (count.isNotEmpty()) "boot-$count" else null
        } ?: UNKNOWN

        cachedBootId = bootId
        return bootId
    }
}

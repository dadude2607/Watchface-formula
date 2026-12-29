package de.andre.tagheuerwatchface

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import androidx.core.content.ContextCompat

class BatteryRepository(
    context: Context,
    private val onBatteryChanged: (Int) -> Unit
) {
    private val appContext = context.applicationContext
    private var started = false

    private val receiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            handleIntent(intent)
        }
    }

    fun start() {
        if (started) return
        started = true
        val sticky = ContextCompat.registerReceiver(
            appContext,
            receiver,
            IntentFilter(Intent.ACTION_BATTERY_CHANGED),
            ContextCompat.RECEIVER_NOT_EXPORTED
        )
        sticky?.let(::handleIntent)
    }

    fun stop() {
        if (!started) return
        appContext.unregisterReceiver(receiver)
        started = false
    }

    private fun handleIntent(intent: Intent) {
        val level = intent.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
        val scale = intent.getIntExtra(BatteryManager.EXTRA_SCALE, -1)
        onBatteryChanged(batteryPercent(level, scale))
    }
}

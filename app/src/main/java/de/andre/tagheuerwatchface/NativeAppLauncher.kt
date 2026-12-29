package de.andre.tagheuerwatchface

import android.Manifest
import android.app.PendingIntent
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.widget.Toast
import androidx.core.content.ContextCompat

object NativeAppLauncher {
    private const val SAMSUNG_HEALTH_PACKAGE = "com.samsung.android.wear.shealth"
    private const val GOOGLE_CALENDAR_PACKAGE = "com.google.android.calendar"
    private const val SAMSUNG_CALENDAR_PACKAGE = "com.sec.android.app.calendar"

    private const val PERMISSION_REQUEST_CODE = 4_100
    private const val STEPS_REQUEST_CODE = 4_200
    private const val CALENDAR_REQUEST_CODE = 4_300

    fun openSteps(context: Context) {
        val hasPermission = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACTIVITY_RECOGNITION
        ) == PackageManager.PERMISSION_GRANTED

        if (!hasPermission) {
            val permissionIntent = Intent(context, PermissionActivity::class.java)
            if (!sendIfResolved(context, PERMISSION_REQUEST_CODE, permissionIntent)) {
                Toast.makeText(context, R.string.error_activity_recognition, Toast.LENGTH_SHORT).show()
            }
            return
        }
        openNativeSteps(context)
    }

    fun openNativeSteps(context: Context) {
        val stepsIntent = Intent(Intent.ACTION_VIEW, Uri.parse("health://steps"))
            .setPackage(SAMSUNG_HEALTH_PACKAGE)
        if (sendIfResolved(context, STEPS_REQUEST_CODE, stepsIntent)) return
        if (openPackageMain(context, STEPS_REQUEST_CODE + 1, SAMSUNG_HEALTH_PACKAGE)) return
        showNoNativeApp(context)
    }

    fun openCalendar(context: Context) {
        val packages = listOf(GOOGLE_CALENDAR_PACKAGE, SAMSUNG_CALENDAR_PACKAGE)
        for ((index, packageName) in packages.withIndex()) {
            if (openPackageMain(context, CALENDAR_REQUEST_CODE + index, packageName)) return
        }
        showNoNativeApp(context)
    }

    private fun openPackageMain(
        context: Context,
        requestCode: Int,
        packageName: String
    ): Boolean {
        val intent = context.packageManager.getLaunchIntentForPackage(packageName) ?: return false
        return sendIfResolved(context, requestCode, intent)
    }

    private fun showNoNativeApp(context: Context) {
        Toast.makeText(context, R.string.error_no_native_app, Toast.LENGTH_SHORT).show()
    }

    private fun sendIfResolved(
        context: Context,
        requestCode: Int,
        intent: Intent
    ): Boolean {
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        if (context.packageManager.resolveActivity(intent, 0) == null) return false
        return try {
            val pendingIntent = PendingIntent.getActivity(
                context,
                requestCode,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            pendingIntent.send()
            true
        } catch (_: PendingIntent.CanceledException) {
            false
        } catch (_: ActivityNotFoundException) {
            false
        } catch (_: SecurityException) {
            false
        }
    }
}

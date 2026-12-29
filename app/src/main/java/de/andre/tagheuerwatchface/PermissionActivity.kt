package de.andre.tagheuerwatchface

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.health.connect.client.PermissionController
import androidx.health.connect.client.permission.HealthPermission
import androidx.health.connect.client.records.StepsRecord

class PermissionActivity : ComponentActivity() {
    private val healthPermissionLauncher = registerForActivityResult(
        PermissionController.createRequestPermissionResultContract()
    ) {
        // The renderer checks the actual grant state before using Health Connect.
        requestActivityRecognitionIfNeeded()
    }

    private val activityRecognitionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            openNativeStepsAndFinish()
        } else {
            Toast.makeText(this, R.string.error_activity_recognition, Toast.LENGTH_SHORT).show()
            finish()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (HealthConnectStepRepository.isAvailable(this) &&
            !HealthConnectStepRepository.hasReadStepsPermission(this)
        ) {
            try {
                healthPermissionLauncher.launch(
                    setOf(HealthPermission.getReadPermission(StepsRecord::class))
                )
            } catch (_: Exception) {
                requestActivityRecognitionIfNeeded()
            }
        } else {
            requestActivityRecognitionIfNeeded()
        }
    }

    private fun requestActivityRecognitionIfNeeded() {
        if (hasActivityRecognitionPermission()) {
            openNativeStepsAndFinish()
        } else {
            activityRecognitionLauncher.launch(Manifest.permission.ACTIVITY_RECOGNITION)
        }
    }

    private fun hasActivityRecognitionPermission(): Boolean =
        ContextCompat.checkSelfPermission(
            this,
            Manifest.permission.ACTIVITY_RECOGNITION
        ) == PackageManager.PERMISSION_GRANTED

    private fun openNativeStepsAndFinish() {
        NativeAppLauncher.openNativeSteps(this)
        finish()
    }

    companion object {
        fun requiresPermissionRequest(context: Context): Boolean {
            val activityRecognitionMissing = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.ACTIVITY_RECOGNITION
            ) != PackageManager.PERMISSION_GRANTED
            val healthConnectMissing = HealthConnectStepRepository.isAvailable(context) &&
                !HealthConnectStepRepository.hasReadStepsPermission(context)
            return activityRecognitionMissing || healthConnectMissing
        }
    }
}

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
        openNativeStepsAndFinish()
    }

    private val activityRecognitionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (!granted) {
            Toast.makeText(this, R.string.error_activity_recognition, Toast.LENGTH_SHORT).show()
        }
        finish()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (savedInstanceState != null) return
        if (!hasActivityRecognitionPermission()) {
            activityRecognitionLauncher.launch(Manifest.permission.ACTIVITY_RECOGNITION)
        } else if (HealthConnectStepRepository.isAvailable(this) &&
            !HealthConnectStepRepository.hasReadStepsPermission(this)
        ) {
            try {
                healthPermissionLauncher.launch(
                    setOf(HealthPermission.getReadPermission(StepsRecord::class))
                )
            } catch (_: Exception) {
                openNativeStepsAndFinish()
            }
        } else {
            openNativeStepsAndFinish()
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
            return activityRecognitionMissing ||
                (HealthConnectStepRepository.isAvailable(context) &&
                    !HealthConnectStepRepository.hasReadStepsPermission(context))
        }
    }
}

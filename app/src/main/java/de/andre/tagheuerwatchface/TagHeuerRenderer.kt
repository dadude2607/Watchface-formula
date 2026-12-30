package de.andre.tagheuerwatchface

import android.content.Context
import android.content.Intent
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.PorterDuff
import android.graphics.Rect
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.view.SurfaceHolder
import androidx.wear.watchface.CanvasType
import androidx.wear.watchface.ComplicationSlot
import androidx.wear.watchface.DrawMode
import androidx.wear.watchface.Renderer
import androidx.wear.watchface.TapEvent
import androidx.wear.watchface.TapType
import androidx.wear.watchface.WatchState
import androidx.wear.watchface.style.CurrentUserStyleRepository
import java.time.ZoneId
import java.time.ZonedDateTime
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch

class TagHeuerRenderer(
    private val context: Context,
    surfaceHolder: SurfaceHolder,
    private val watchState: WatchState,
    currentUserStyleRepository: CurrentUserStyleRepository,
    private val samsungStepsSlot: ComplicationSlot?
) : Renderer.CanvasRenderer2<TagHeuerRenderer.SharedAssets>(
    surfaceHolder,
    currentUserStyleRepository,
    watchState,
    CanvasType.HARDWARE,
    IDLE_INTERACTIVE_DELAY_MS,
    clearWithBackgroundTintBeforeRenderingHighlightLayer = false
) {
    class SharedAssets : Renderer.SharedAssets {
        override fun onDestroy() = Unit
    }

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val handler = Handler(Looper.getMainLooper())
    private val painter = WatchFacePainter(
        BitmapFactory.decodeResource(context.resources, R.drawable.formula_dial)
    )
    private val tapController = WatchFaceTapController()
    private val stopwatchStore = StopwatchStore(context)
    private var stopwatchState = stopwatchStore.load()
    private var batteryPercent = 100
    private var healthStepsToday: Long? = null
    private var lastRenderDateKey: String? = null
    private var metrics = WatchFaceMetrics(0f, 0f)
    private var stopwatchJob: Job? = null
    private var stepInvalidationPending = false

    private val batteryRepository = BatteryRepository(context) { level ->
        batteryPercent = level
        if (isInteractiveVisible()) postInvalidate()
    }

    private val stepCounterRepository = StepCounterRepository(context) {
        if (isInteractiveVisible()) scheduleStepInvalidation()
    }

    private val dailyStepsRepository = DailyStepsRepository(context) {
        if (isInteractiveVisible()) scheduleStepInvalidation()
    }

    private val healthConnectStepRepository = HealthConnectStepRepository(
        context = context,
        scope = scope,
        onStepsChanged = { steps ->
            healthStepsToday = steps
            if (isInteractiveVisible()) postInvalidate()
        }
    )

    private val singleTapRunnable = Runnable {
        handleActions(tapController.onTimeout())
    }

    private val stepInvalidationRunnable = Runnable {
        stepInvalidationPending = false
        if (isInteractiveVisible()) postInvalidate()
    }

    override suspend fun init() {
        super.init()
        batteryRepository.start()
        scope.launch {
            watchState.isVisible.collect { visible ->
                if (visible == true) dailyStepsRepository.requestPendingUpdates()
            }
        }
        updateStopwatchRendering()
    }

    override suspend fun createSharedAssets(): SharedAssets = SharedAssets()

    override fun render(
        canvas: Canvas,
        bounds: Rect,
        zonedDateTime: ZonedDateTime,
        sharedAssets: SharedAssets
    ) {
        if (bounds.width() <= 0 || bounds.height() <= 0) return
        metrics = WatchFaceMetrics(bounds.width().toFloat(), bounds.height().toFloat())
        val isScreenshot = renderParameters.isForScreenshot
        val displayDateTime = if (isScreenshot) {
            zonedDateTime
        } else {
            zonedDateTime.withZoneSameInstant(ZoneId.systemDefault())
        }
        val samsungSteps = SamsungStepsComplication.count(
            samsungStepsSlot?.complicationData?.value,
            context.resources,
            displayDateTime.toInstant()
        )
        val stepsPermissionGranted = stepCounterRepository.hasActivityRecognitionPermission()
        val platformSteps = if (stepsPermissionGranted) {
            dailyStepsRepository.stepsToday(displayDateTime)
        } else {
            null
        }
        if (!isScreenshot) {
            val dateKey = displayDateTime.toLocalDate().toString()
            if (lastRenderDateKey != dateKey) {
                lastRenderDateKey = dateKey
                healthStepsToday = null
            }
            stepCounterRepository.updateDate(
                dateKey,
                displayDateTime.zone
            )
            if (stepsPermissionGranted && watchState.isVisible.value == true) {
                dailyStepsRepository.ensureStarted()
            } else if (!stepsPermissionGranted) {
                dailyStepsRepository.stop()
            }
            if (watchState.isVisible.value == true || !stepsPermissionGranted) {
                stepCounterRepository.ensureStartedIfPermitted()
            }
            if (isInteractiveVisible()) healthConnectStepRepository.refreshIfDue(displayDateTime)
        }
        painter.draw(
            canvas = canvas,
            bounds = bounds,
            dateTime = displayDateTime,
            state = WatchFaceRenderState(
                stopwatch = stopwatchState,
                stopwatchElapsedMillis = stopwatchState.elapsed(SystemClock.elapsedRealtime()),
                batteryPercent = batteryPercent,
                stepsToday = samsungSteps ?: selectDailySteps(
                    healthConnectSteps = healthStepsToday,
                    platformSteps = platformSteps,
                    sensorSteps = stepCounterRepository.stepsToday.takeIf { stepsPermissionGranted }
                ),
                ambient = renderParameters.drawMode == DrawMode.AMBIENT,
                stepsPermissionRequired = !stepsPermissionGranted
            ),
            metrics = metrics
        )
    }

    override fun renderHighlightLayer(
        canvas: Canvas,
        bounds: Rect,
        zonedDateTime: ZonedDateTime,
        sharedAssets: SharedAssets
    ) {
        canvas.drawColor(Color.TRANSPARENT, PorterDuff.Mode.CLEAR)
    }

    override fun shouldAnimate(): Boolean = isInteractiveVisible()

    fun onTapEvent(tapType: Int, tapEvent: TapEvent) {
        if (tapType == TapType.CANCEL) {
            handler.removeCallbacks(singleTapRunnable)
            handleActions(tapController.onCancel())
            return
        }
        if (tapType != TapType.UP) return

        val region = metrics.regionAt(tapEvent.xPos.toFloat(), tapEvent.yPos.toFloat())
        val actions = tapController.onTap(region, SystemClock.uptimeMillis())
        handler.removeCallbacks(singleTapRunnable)
        handleActions(actions)
        if (region == WatchFaceRegion.STOPWATCH && tapController.hasPendingStopwatchTap) {
            handler.postDelayed(singleTapRunnable, DOUBLE_TAP_TIMEOUT_MS)
        }
    }

    override fun onDestroy() {
        stopwatchJob?.cancel()
        scope.cancel()
        handler.removeCallbacksAndMessages(null)
        batteryRepository.stop()
        dailyStepsRepository.stop()
        stepCounterRepository.stop()
        super.onDestroy()
    }

    private fun handleActions(actions: List<WatchFaceAction>) {
        for (action in actions) {
            when (action) {
                WatchFaceAction.TOGGLE_STOPWATCH -> {
                    updateStopwatch(stopwatchState.toggle(SystemClock.elapsedRealtime()))
                }

                WatchFaceAction.RESET_STOPWATCH -> {
                    updateStopwatch(stopwatchState.reset())
                }

                WatchFaceAction.OPEN_STEPS -> openNativeStepsWithPermissions()
                WatchFaceAction.OPEN_CALENDAR -> NativeAppLauncher.openCalendar(context)
                WatchFaceAction.NONE -> Unit
            }
        }
        postInvalidate()
    }

    private fun openNativeStepsWithPermissions() {
        if (PermissionActivity.requiresPermissionRequest(context)) {
            val intent = Intent(context, PermissionActivity::class.java)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(intent)
        } else {
            NativeAppLauncher.openNativeSteps(context)
        }
    }

    private fun updateStopwatch(state: StopwatchState) {
        stopwatchState = state
        stopwatchStore.save(state)
        updateStopwatchRendering()
    }

    private fun updateStopwatchRendering() {
        stopwatchJob?.cancel()
        interactiveDrawModeUpdateDelayMillis = if (stopwatchState.running) {
            RUNNING_INTERACTIVE_DELAY_MS
        } else {
            IDLE_INTERACTIVE_DELAY_MS
        }

        if (stopwatchState.running) {
            stopwatchJob = scope.launch {
                watchState.isAmbient.combine(watchState.isVisible) { ambient, visible ->
                    ambient != true && visible != false
                }.collect { shouldRender ->
                    interactiveDrawModeUpdateDelayMillis = if (shouldRender && stopwatchState.running) {
                        RUNNING_INTERACTIVE_DELAY_MS
                    } else {
                        IDLE_INTERACTIVE_DELAY_MS
                    }
                }
            }
        }
        postInvalidate()
    }

    private fun isInteractiveVisible(): Boolean =
        watchState.isVisible.value == true && watchState.isAmbient.value != true

    private fun scheduleStepInvalidation() {
        if (stepInvalidationPending) return
        stepInvalidationPending = true
        handler.postDelayed(stepInvalidationRunnable, STEP_INVALIDATE_DELAY_MS)
    }

    private companion object {
        const val IDLE_INTERACTIVE_DELAY_MS = 1_000L
        const val RUNNING_INTERACTIVE_DELAY_MS = 100L
        const val DOUBLE_TAP_TIMEOUT_MS = 300L
        const val STEP_INVALIDATE_DELAY_MS = 1_000L
    }
}

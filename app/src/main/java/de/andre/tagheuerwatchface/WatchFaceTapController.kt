package de.andre.tagheuerwatchface

enum class WatchFaceRegion {
    STOPWATCH,
    STEPS,
    DATE,
    NONE
}

enum class WatchFaceAction {
    TOGGLE_STOPWATCH,
    RESET_STOPWATCH,
    OPEN_STEPS,
    OPEN_CALENDAR,
    NONE
}

class WatchFaceTapController(
    private val doubleTapTimeoutMillis: Long = 300L
) {
    private var pendingStopwatchTapAt: Long? = null

    fun onTap(region: WatchFaceRegion, timeMillis: Long): List<WatchFaceAction> {
        return when (region) {
            WatchFaceRegion.STOPWATCH -> {
                val pending = pendingStopwatchTapAt
                if (pending != null &&
                    timeMillis >= pending &&
                    timeMillis - pending <= doubleTapTimeoutMillis
                ) {
                    pendingStopwatchTapAt = null
                    listOf(WatchFaceAction.RESET_STOPWATCH)
                } else {
                    val actions = if (pending != null) {
                        listOf(WatchFaceAction.TOGGLE_STOPWATCH)
                    } else {
                        emptyList()
                    }
                    pendingStopwatchTapAt = timeMillis
                    actions
                }
            }

            WatchFaceRegion.STEPS -> {
                consumePendingToggle() + listOf(WatchFaceAction.OPEN_STEPS)
            }

            WatchFaceRegion.DATE -> {
                consumePendingToggle() + listOf(WatchFaceAction.OPEN_CALENDAR)
            }

            WatchFaceRegion.NONE -> consumePendingToggle()
        }
    }

    val hasPendingStopwatchTap: Boolean
        get() = pendingStopwatchTapAt != null

    fun onTimeout(): List<WatchFaceAction> = consumePendingToggle()

    private fun consumePendingToggle(): List<WatchFaceAction> {
        if (pendingStopwatchTapAt == null) return emptyList()
        pendingStopwatchTapAt = null
        return listOf(WatchFaceAction.TOGGLE_STOPWATCH)
    }

    fun onCancel(): List<WatchFaceAction> = consumePendingToggle()
}

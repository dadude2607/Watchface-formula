package de.andre.tagheuerwatchface

enum class StepCycleColor {
    ORANGE,
    TURQUOISE
}

data class StepGoalProgress(
    val steps: Long,
    val goal: Long
) {
    init {
        require(goal > 0L) { "goal must be positive" }
    }

    val completedCycles: Long
        get() = steps.coerceAtLeast(0L) / goal

    val progressInCycle: Float
        get() {
            val remaining = steps.coerceAtLeast(0L) % goal
            return remaining.toFloat() / goal.toFloat()
        }

    val currentColor: StepCycleColor
        get() = if (completedCycles % 2L == 0L) StepCycleColor.ORANGE else StepCycleColor.TURQUOISE

    val previousColor: StepCycleColor
        get() {
            if (completedCycles == 0L) return currentColor
            val previousCycle = completedCycles - 1L
            return if (previousCycle % 2L == 0L) StepCycleColor.ORANGE else StepCycleColor.TURQUOISE
        }

    val showPreviousFullRing: Boolean
        get() = completedCycles > 0L
}

package com.umaimafawad711.fitnessposecoach.analysis

object Motivation {

    data class Message(val achieved: Boolean, val headline: String, val body: String)

    private val achievedBodies = listOf(
        "Be proud of that effort. Stretch, drink some water and rest well.",
        "That is real discipline. See you tomorrow!",
        "Goal smashed! Cool down and stay hydrated."
    )

    private val tips = listOf(
        "Rest for 30 seconds, then do one more set.",
        "A short extra set now gets you there.",
        "Small steps every day build big results.",
        "Consistency beats intensity: come back stronger tomorrow."
    )

    fun forSummary(name: String, todayTotal: Int, target: Int, unit: String = "reps"): Message {
        val safeTarget = target.coerceAtLeast(1)
        if (todayTotal >= safeTarget) {
            return Message(
                achieved = true,
                headline = "Perfect $name! You achieved your daily target!",
                body = achievedBodies[todayTotal % achievedBodies.size]
            )
        }
        val remaining = safeTarget - todayTotal
        val percent = todayTotal * 100 / safeTarget
        val headline = when {
            percent >= 75 -> "Almost there, $name!"
            percent >= 40 -> "Good progress, $name!"
            else -> "Every rep counts, $name!"
        }
        val unitText = if (remaining == 1 && unit.endsWith("s")) unit.dropLast(1) else unit
        return Message(
            achieved = false,
            headline = headline,
            body = "$remaining more $unitText to reach today's target. ${tips[remaining % tips.size]}"
        )
    }
}
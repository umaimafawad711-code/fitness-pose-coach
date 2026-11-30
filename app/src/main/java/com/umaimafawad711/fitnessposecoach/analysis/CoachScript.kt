package com.umaimafawad711.fitnessposecoach.analysis

enum class CoachCue { START, GOING_DOWN, BOTTOM, GOING_UP }

/** Everything the coach can say. Kept deliberately tiny: one short start line, one-word cues, short corrections. */
object CoachScript {

    private val start: Map<ExerciseType, String> = mapOf(
        ExerciseType.SQUAT to "Feet shoulder-width apart. Squat when ready.",
        ExerciseType.PUSHUP to "Hands under shoulders, body straight.",
        ExerciseType.LUNGE to "Stand tall. Lunge, alternating legs.",
        ExerciseType.HIGH_KNEES to "Run in place, knees to hip height.",
        ExerciseType.ARM_RAISES to "Arms at your sides. Raise overhead.",
        ExerciseType.PLANK to "Elbows under shoulders, body straight.",
        ExerciseType.JUMPING_JACK to "Feet together. Jump wide, arms overhead."
    )

    private val cues: Map<ExerciseType, Map<CoachCue, String>> = mapOf(
        ExerciseType.SQUAT to mapOf(
            CoachCue.GOING_DOWN to "Down", CoachCue.BOTTOM to "Hold", CoachCue.GOING_UP to "Up"
        ),
        ExerciseType.PUSHUP to mapOf(
            CoachCue.GOING_DOWN to "Down", CoachCue.BOTTOM to "Hold", CoachCue.GOING_UP to "Push"
        ),
        ExerciseType.LUNGE to mapOf(
            CoachCue.GOING_DOWN to "Down", CoachCue.BOTTOM to "Hold", CoachCue.GOING_UP to "Up"
        ),
        ExerciseType.ARM_RAISES to mapOf(
            CoachCue.GOING_DOWN to "Raise", CoachCue.BOTTOM to "Hold", CoachCue.GOING_UP to "Lower"
        )
    )

    /** Null means "say nothing": no line for this cue (rhythmic exercises and plank have no phase cues). */
    fun line(exercise: ExerciseType, cue: CoachCue): String? =
        if (cue == CoachCue.START) start[exercise] else cues[exercise]?.get(cue)

    /** Plank: spoken every 10 seconds of good-form hold. */
    fun holdLine(seconds: Int): String? =
        if (seconds > 0 && seconds % 10 == 0) "$seconds seconds" else null

    /** Short spoken form of a correction. Unknown messages fall back to the on-screen text. */
    fun correction(feedback: Feedback): String = when (feedback.message) {
        FormValidator.MSG_KNEES_OUT -> "Knees out"
        FormValidator.MSG_CHEST_UP -> "Chest up"
        FormValidator.MSG_HIPS_SAG -> "Hips up"
        FormValidator.MSG_HIPS_HIGH -> "Hips down"
        FormValidator.MSG_TORSO_UPRIGHT -> "Stand tall"
        FormValidator.MSG_STAND_TALL -> "Stay tall"
        FormValidator.MSG_ARMS_EVEN -> "Arms even"
        FormValidator.MSG_ARMS_STRAIGHT -> "Arms straight"
        FormValidator.MSG_FEET_WIDER -> "Feet wider"
        FormValidator.MSG_GO_DEEPER -> "Go lower"
        FormValidator.MSG_NO_PERSON -> "Step back"
        else -> feedback.message
    }
}
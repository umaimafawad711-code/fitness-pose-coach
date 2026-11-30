package com.umaimafawad711.fitnessposecoach.analysis

enum class ExerciseKind {
    /** Counted when an angle goes down and back up. */
    CYCLE,
    /** Counted when the raised knee alternates between legs. */
    ALTERNATING,
    /** Counted in seconds of good-form hold. */
    HOLD
}

enum class ExerciseType(
    val displayName: String,
    val kind: ExerciseKind,
    /** Phone goes on the floor and the user needs time to get into position. */
    val isLying: Boolean = false,
    /** Too fast for per-rep voice cues; they would be spoken too late to help. */
    val isRhythmic: Boolean = false,
    val unitLabel: String = "reps"
) {
    SQUAT("Squat", ExerciseKind.CYCLE),
    PUSHUP("Push-up", ExerciseKind.CYCLE, isLying = true),
    LUNGE("Lunge", ExerciseKind.CYCLE),
    HIGH_KNEES("High knees", ExerciseKind.ALTERNATING, isRhythmic = true),
    ARM_RAISES("Arm raises", ExerciseKind.CYCLE),
    PLANK("Plank", ExerciseKind.HOLD, isLying = true, unitLabel = "sec"),
    JUMPING_JACK("Jumping jacks", ExerciseKind.CYCLE, isRhythmic = true)
}
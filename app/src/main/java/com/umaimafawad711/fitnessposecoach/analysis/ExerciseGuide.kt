package com.umaimafawad711.fitnessposecoach.analysis

data class HowTo(val steps: List<String>, val mistakes: List<String>)

object ExerciseGuide {

    /** Time between pressing Start and counting for lying exercises, to get into position. */
    const val SETUP_DELAY_SECONDS = 15

    fun summary(type: ExerciseType): String = when (type) {
        ExerciseType.SQUAT -> "Legs and glutes"
        ExerciseType.PUSHUP -> "Chest, arms and core"
        ExerciseType.LUNGE -> "Legs and balance"
        ExerciseType.HIGH_KNEES -> "Cardio and hip flexors"
        ExerciseType.ARM_RAISES -> "Shoulders"
        ExerciseType.PLANK -> "Core, timed hold"
        ExerciseType.JUMPING_JACK -> "Full-body cardio"
    }

    fun howTo(type: ExerciseType): HowTo = when (type) {
        ExerciseType.SQUAT -> HowTo(
            steps = listOf(
                "Stand with your feet shoulder-width apart, toes turned out slightly.",
                "Push your hips back and bend your knees as if sitting on a chair.",
                "Lower until your thighs are about parallel to the floor, chest up.",
                "Press through your heels to stand up straight."
            ),
            mistakes = listOf("Knees caving inward", "Heels lifting off the floor", "Leaning too far forward")
        )
        ExerciseType.PUSHUP -> HowTo(
            steps = listOf(
                "Hands slightly wider than your shoulders, body in one straight line from head to heels.",
                "Lower your chest until your elbows are about 90 degrees.",
                "Keep your elbows about 45 degrees away from your body.",
                "Push back up until your arms are straight."
            ),
            mistakes = listOf("Hips sagging or piking up", "Elbows flaring out wide", "Only going halfway down")
        )
        ExerciseType.LUNGE -> HowTo(
            steps = listOf(
                "Stand tall with your feet together.",
                "Step forward and lower until both knees bend to about 90 degrees.",
                "Keep your torso upright and your front knee above your ankle.",
                "Push through the front heel to return, then alternate legs."
            ),
            mistakes = listOf("Leaning your torso forward", "Front knee drifting past your toes", "Taking short steps")
        )
        ExerciseType.HIGH_KNEES -> HowTo(
            steps = listOf(
                "Stand tall on the balls of your feet.",
                "Run in place, driving one knee up to hip height.",
                "Alternate legs quickly and pump your arms.",
                "Keep your chest up and land softly."
            ),
            mistakes = listOf("Leaning back", "Knees only half-raised", "Landing heavily on your heels")
        )
        ExerciseType.ARM_RAISES -> HowTo(
            steps = listOf(
                "Stand straight with your arms by your sides.",
                "Raise both arms out to the sides, elbows straight.",
                "Continue until your arms are overhead.",
                "Lower slowly with control."
            ),
            mistakes = listOf("Bending your elbows", "Raising one arm higher than the other", "Shrugging your shoulders")
        )
        ExerciseType.PLANK -> HowTo(
            steps = listOf(
                "Place your forearms on the floor, elbows directly under your shoulders.",
                "Extend your legs back and balance on your toes.",
                "Squeeze your belly and glutes so your body is one straight line.",
                "Hold and breathe steadily. The timer runs only while your form is good."
            ),
            mistakes = listOf("Hips sagging toward the floor", "Hips raised too high", "Holding your breath")
        )
        ExerciseType.JUMPING_JACK -> HowTo(
            steps = listOf(
                "Stand with your feet together and arms at your sides.",
                "Jump your feet wide while raising your arms overhead.",
                "Jump back to the starting position.",
                "Keep a steady rhythm and land softly."
            ),
            mistakes = listOf("Feet not wide enough", "Arms not reaching overhead", "Landing stiff-legged")
        )
    }

    /** Shown as an overlay at the top of the camera screen before the workout starts. */
    fun placement(type: ExerciseType): String = when (type) {
        ExerciseType.SQUAT ->
            "Phone placement\n" +
                    "• Prop the phone upright at hip height, about 2 m away.\n" +
                    "• Face the camera, or stand sideways for the best depth check.\n" +
                    "• Your whole body, head to feet, must be inside the frame."
        ExerciseType.PUSHUP ->
            "Phone placement (important)\n" +
                    "• Lean the phone upright against a wall or bottle on the floor, 1.5 to 2 m to your SIDE, lens about 30 cm high.\n" +
                    "• Use the back camera (tap Flip). Your whole body from head to heels must be visible from the side.\n" +
                    "• After you press Start you get $SETUP_DELAY_SECONDS seconds to get into position."
        ExerciseType.LUNGE ->
            "Phone placement\n" +
                    "• Prop the phone at hip height, about 2 m away.\n" +
                    "• Stand sideways so both legs and your torso are visible.\n" +
                    "• Leave about 1 m of free space in front of you to step."
        ExerciseType.HIGH_KNEES ->
            "Phone placement\n" +
                    "• Prop the phone at hip height, about 2 m away, SIDE view so your knee lift is visible.\n" +
                    "• Keep your whole body in the frame while you move."
        ExerciseType.ARM_RAISES ->
            "Phone placement\n" +
                    "• Prop the phone at chest height, 2 to 2.5 m away, FRONT view.\n" +
                    "• Both arms must stay inside the frame when raised overhead.\n" +
                    "• Stand in front of a plain wall for better tracking."
        ExerciseType.PLANK ->
            "Phone placement (important)\n" +
                    "• Put the phone on the floor against a wall or bottle, about 2 m to your SIDE, lens about 30 cm high.\n" +
                    "• Use the back camera (tap Flip). Your whole body from head to heels must be visible from the side.\n" +
                    "• After you press Start you get $SETUP_DELAY_SECONDS seconds to get into position."
        ExerciseType.JUMPING_JACK ->
            "Phone placement\n" +
                    "• Prop the phone at chest height, about 2.5 m away, FRONT view.\n" +
                    "• Your arms must fit in the frame when overhead.\n" +
                    "• Clear the space around you and check the ceiling height."
    }

    /** Spoken when Start is pressed for a lying exercise; empty for the others. */
    fun placementSpoken(type: ExerciseType): String = when (type) {
        ExerciseType.PUSHUP, ExerciseType.PLANK ->
            "Place the phone on the floor about two meters to your side, so your whole body is visible from the side. " +
                    "Get into position now. I'll count you in."
        else -> ""
    }

    /** Spoken three seconds before counting starts. */
    fun goLine(type: ExerciseType): String = when (type) {
        ExerciseType.PLANK -> "Three, two, one, go! Hold your body in one straight line."
        ExerciseType.PUSHUP -> "Three, two, one, go! Keep your body in one straight line as you lower."
        else -> "Three, two, one, go!"
    }
    /** Short chip shown on the exercise card, so the user knows where to put the phone before tapping. */
    fun viewHint(type: ExerciseType): String = when (type) {
        ExerciseType.SQUAT -> "Front or side view"
        ExerciseType.PUSHUP -> "Floor, side view"
        ExerciseType.LUNGE -> "Side view"
        ExerciseType.HIGH_KNEES -> "Side view"
        ExerciseType.ARM_RAISES -> "Front view"
        ExerciseType.PLANK -> "Floor, side view"
        ExerciseType.JUMPING_JACK -> "Front view"
    }
}
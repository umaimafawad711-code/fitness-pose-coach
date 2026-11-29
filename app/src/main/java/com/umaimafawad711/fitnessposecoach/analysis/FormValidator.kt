package com.umaimafawad711.fitnessposecoach.analysis

import com.umaimafawad711.fitnessposecoach.pose.BodyPart
import com.umaimafawad711.fitnessposecoach.pose.PoseResult
import kotlin.math.abs
import kotlin.math.atan2

class FormValidator(private val exercise: ExerciseType) {

    /** Live, per-frame check. Always returns something; INFO means "no problem". */
    fun validate(pose: PoseResult): Feedback {
        if (pose.visibleCount < MIN_VISIBLE_KEYPOINTS) {
            return Feedback(MSG_NO_PERSON, Severity.WARNING, spoken = SPOKEN_NO_PERSON)
        }
        val issue = when (exercise) {
            ExerciseType.SQUAT -> checkSquat(pose)
            ExerciseType.PUSHUP, ExerciseType.PLANK -> checkBodyLine(pose)
            ExerciseType.LUNGE ->
                checkTorso(pose, MAX_LUNGE_LEAN, MSG_TORSO_UPRIGHT, SPOKEN_TORSO_UPRIGHT)
            ExerciseType.HIGH_KNEES ->
                checkTorso(pose, MAX_HIGH_KNEES_LEAN, MSG_STAND_TALL, SPOKEN_STAND_TALL)
            ExerciseType.ARM_RAISES -> checkArmRaises(pose)
            ExerciseType.JUMPING_JACK -> checkJumpingJack(pose)
        }
        return issue ?: Feedback(MSG_GOOD, Severity.INFO)
    }

    /** Rep-level check, called once per completed rep. Null means depth was fine or not applicable. */
    fun evaluateRep(minAngle: Float?): Feedback? {
        if (minAngle == null) return null
        val target = when (exercise) {
            ExerciseType.SQUAT -> 95f
            ExerciseType.PUSHUP -> 95f
            ExerciseType.LUNGE -> 100f
            else -> return null
        }
        return if (minAngle > target) {
            Feedback(MSG_GO_DEEPER, Severity.WARNING, spoken = SPOKEN_GO_DEEPER)
        } else null
    }

    private fun checkSquat(pose: PoseResult): Feedback? {
        val knee = AngleCalculator.averageJointAngle(pose, Joints.LEFT_KNEE, Joints.RIGHT_KNEE)
            ?: return null
        if (knee >= BENT_KNEE_ANGLE) return null // standing: nothing to judge yet

        if (kneesCavingIn(pose)) {
            return Feedback(
                MSG_KNEES_OUT, Severity.WARNING,
                setOf(BodyPart.LEFT_KNEE, BodyPart.RIGHT_KNEE), SPOKEN_KNEES_OUT
            )
        }
        val hip = AngleCalculator.averageJointAngle(pose, Joints.LEFT_HIP, Joints.RIGHT_HIP)
        if (hip != null && hip < MIN_SQUAT_HIP_ANGLE) {
            return Feedback(
                MSG_CHEST_UP, Severity.ERROR,
                setOf(
                    BodyPart.LEFT_SHOULDER, BodyPart.RIGHT_SHOULDER,
                    BodyPart.LEFT_HIP, BodyPart.RIGHT_HIP
                ),
                SPOKEN_CHEST_UP
            )
        }
        return null
    }

    private fun checkBodyLine(pose: PoseResult): Feedback? {
        val line = BodyLine.evaluate(pose) ?: return null
        val hips = setOf(BodyPart.LEFT_HIP, BodyPart.RIGHT_HIP)
        return when (line.quality) {
            BodyLine.Quality.STRAIGHT -> null
            BodyLine.Quality.SAGGING -> Feedback(MSG_HIPS_SAG, Severity.ERROR, hips, SPOKEN_HIPS_SAG)
            BodyLine.Quality.PIKED -> Feedback(MSG_HIPS_HIGH, Severity.ERROR, hips, SPOKEN_HIPS_HIGH)
        }
    }

    private fun checkTorso(pose: PoseResult, maxLean: Float, message: String, spoken: String): Feedback? {
        val lean = torsoLeanDegrees(pose) ?: return null
        if (lean <= maxLean) return null
        return Feedback(
            message, Severity.WARNING,
            setOf(
                BodyPart.LEFT_SHOULDER, BodyPart.RIGHT_SHOULDER,
                BodyPart.LEFT_HIP, BodyPart.RIGHT_HIP
            ),
            spoken
        )
    }

    private fun checkArmRaises(pose: PoseResult): Feedback? {
        val left = AngleCalculator.jointAngle(pose, Joints.LEFT_ARM_RAISE)
        val right = AngleCalculator.jointAngle(pose, Joints.RIGHT_ARM_RAISE)
        if (left != null && right != null &&
            minOf(left, right) > RAISED_ARM_ANGLE && abs(left - right) > UNEVEN_ARM_DIFF
        ) {
            return Feedback(
                MSG_ARMS_EVEN, Severity.WARNING,
                setOf(BodyPart.LEFT_WRIST, BodyPart.RIGHT_WRIST), SPOKEN_ARMS_EVEN
            )
        }
        val shoulder = AngleCalculator.averageJointAngle(pose, Joints.LEFT_ARM_RAISE, Joints.RIGHT_ARM_RAISE)
        val elbow = AngleCalculator.averageJointAngle(pose, Joints.LEFT_ELBOW, Joints.RIGHT_ELBOW)
        if (shoulder != null && elbow != null && shoulder > RAISED_ARM_ANGLE && elbow < BENT_ELBOW_ANGLE) {
            return Feedback(
                MSG_ARMS_STRAIGHT, Severity.WARNING,
                setOf(BodyPart.LEFT_ELBOW, BodyPart.RIGHT_ELBOW), SPOKEN_ARMS_STRAIGHT
            )
        }
        return null
    }

    private fun checkJumpingJack(pose: PoseResult): Feedback? {
        val arms = AngleCalculator.averageJointAngle(pose, Joints.LEFT_ARM_RAISE, Joints.RIGHT_ARM_RAISE)
            ?: return null
        if (arms < ARMS_UP_ANGLE) return null

        val lh = pose[BodyPart.LEFT_HIP]
        val rh = pose[BodyPart.RIGHT_HIP]
        val la = pose[BodyPart.LEFT_ANKLE]
        val ra = pose[BodyPart.RIGHT_ANKLE]
        if (minOf(lh.score, rh.score, la.score, ra.score) < PoseResult.MIN_SCORE) return null

        val hipGap = abs(lh.x - rh.x)
        val ankleGap = abs(la.x - ra.x)
        if (hipGap < MIN_HIP_GAP) return null // side view: a width check is meaningless
        return if (ankleGap < FEET_HIP_RATIO * hipGap) {
            Feedback(
                MSG_FEET_WIDER, Severity.WARNING,
                setOf(BodyPart.LEFT_ANKLE, BodyPart.RIGHT_ANKLE), SPOKEN_FEET_WIDER
            )
        } else null
    }

    private fun kneesCavingIn(pose: PoseResult): Boolean {
        val lk = pose[BodyPart.LEFT_KNEE]
        val rk = pose[BodyPart.RIGHT_KNEE]
        val la = pose[BodyPart.LEFT_ANKLE]
        val ra = pose[BodyPart.RIGHT_ANKLE]
        if (minOf(lk.score, rk.score, la.score, ra.score) < PoseResult.MIN_SCORE) return false

        val kneeGap = abs(lk.x - rk.x)
        val ankleGap = abs(la.x - ra.x)
        // Near-zero ankle gap means a side view, where a knee-width check is meaningless.
        return ankleGap > MIN_ANKLE_GAP && kneeGap < KNEE_ANKLE_RATIO * ankleGap
    }

    /** Angle of the shoulder-hip line from vertical, averaged over visible sides. */
    private fun torsoLeanDegrees(pose: PoseResult): Float? {
        val w = pose.frameWidth.toFloat()
        val h = pose.frameHeight.toFloat()
        val leans = listOf(
            BodyPart.LEFT_SHOULDER to BodyPart.LEFT_HIP,
            BodyPart.RIGHT_SHOULDER to BodyPart.RIGHT_HIP
        ).mapNotNull { (shoulder, hip) ->
            val s = pose[shoulder]
            val p = pose[hip]
            if (minOf(s.score, p.score) < PoseResult.MIN_SCORE) {
                null
            } else {
                val dx = abs(s.x - p.x) * w
                val dy = abs(s.y - p.y) * h
                Math.toDegrees(atan2(dx, dy).toDouble()).toFloat()
            }
        }
        return if (leans.isEmpty()) null else leans.average().toFloat()
    }

    companion object {
        const val MSG_NO_PERSON = "Step into the camera view"
        const val MSG_GOOD = "Good form"
        const val MSG_KNEES_OUT = "Push your knees outward"
        const val MSG_CHEST_UP = "Keep your chest up"
        const val MSG_HIPS_SAG = "Lift your hips"
        const val MSG_HIPS_HIGH = "Lower your hips"
        const val MSG_TORSO_UPRIGHT = "Keep your torso upright"
        const val MSG_STAND_TALL = "Stay tall"
        const val MSG_ARMS_EVEN = "Raise both arms evenly"
        const val MSG_ARMS_STRAIGHT = "Keep your arms straight"
        const val MSG_FEET_WIDER = "Jump your feet wider"
        const val MSG_GO_DEEPER = "Go deeper next rep"

        private const val SPOKEN_NO_PERSON = "I can't see you. Step back so your whole body is in the camera view."
        private const val SPOKEN_KNEES_OUT = "Your knees are caving in. Push them out over your toes."
        private const val SPOKEN_CHEST_UP = "You're leaning too far forward. Lift your chest and look ahead."
        private const val SPOKEN_HIPS_SAG = "Your hips are sagging. Squeeze your belly and glutes, and lift your hips."
        private const val SPOKEN_HIPS_HIGH = "Your hips are too high. Lower them until your body is one straight line."
        private const val SPOKEN_TORSO_UPRIGHT = "Don't lean forward. Stand tall through your chest."
        private const val SPOKEN_STAND_TALL = "Stay tall. Keep your chest up and your back straight."
        private const val SPOKEN_ARMS_EVEN = "One arm is higher than the other. Raise both arms evenly."
        private const val SPOKEN_ARMS_STRAIGHT = "Straighten your elbows and lift your whole arm."
        private const val SPOKEN_FEET_WIDER = "Jump your feet wider as your arms go up."
        private const val SPOKEN_GO_DEEPER = "Try to go a little lower on the next one."

        private const val MIN_VISIBLE_KEYPOINTS = 3
        private const val BENT_KNEE_ANGLE = 150f
        private const val MIN_SQUAT_HIP_ANGLE = 45f
        private const val MAX_LUNGE_LEAN = 30f
        private const val MAX_HIGH_KNEES_LEAN = 25f
        private const val MIN_ANKLE_GAP = 0.08f
        private const val KNEE_ANKLE_RATIO = 0.8f
        private const val RAISED_ARM_ANGLE = 60f
        private const val UNEVEN_ARM_DIFF = 35f
        private const val BENT_ELBOW_ANGLE = 150f
        private const val ARMS_UP_ANGLE = 120f
        private const val MIN_HIP_GAP = 0.04f
        private const val FEET_HIP_RATIO = 1.4f
    }
}
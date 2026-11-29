package com.umaimafawad711.fitnessposecoach.analysis

import com.umaimafawad711.fitnessposecoach.pose.BodyPart.LEFT_ANKLE
import com.umaimafawad711.fitnessposecoach.pose.BodyPart.LEFT_ELBOW
import com.umaimafawad711.fitnessposecoach.pose.BodyPart.LEFT_HIP
import com.umaimafawad711.fitnessposecoach.pose.BodyPart.LEFT_SHOULDER
import com.umaimafawad711.fitnessposecoach.pose.BodyPart.LEFT_WRIST
import com.umaimafawad711.fitnessposecoach.pose.BodyPart.RIGHT_ANKLE
import com.umaimafawad711.fitnessposecoach.pose.BodyPart.RIGHT_ELBOW
import com.umaimafawad711.fitnessposecoach.pose.BodyPart.RIGHT_HIP
import com.umaimafawad711.fitnessposecoach.pose.BodyPart.RIGHT_SHOULDER
import com.umaimafawad711.fitnessposecoach.pose.BodyPart.RIGHT_WRIST
import org.junit.Assert.assertEquals
import org.junit.Test

class FormValidatorNewExercisesTest {

    private val pushUp = FormValidator(ExerciseType.PUSHUP)
    private val plank = FormValidator(ExerciseType.PLANK)
    private val armRaises = FormValidator(ExerciseType.ARM_RAISES)
    private val jack = FormValidator(ExerciseType.JUMPING_JACK)
    private val highKnees = FormValidator(ExerciseType.HIGH_KNEES)

    @Test
    fun pushUp_hipsTooHigh_isError() {
        val pike = testPose(
            Triple(LEFT_SHOULDER, 0.20f, 0.50f), Triple(LEFT_HIP, 0.50f, 0.30f), Triple(LEFT_ANKLE, 0.80f, 0.50f)
        )
        assertEquals(FormValidator.MSG_HIPS_HIGH, pushUp.validate(pike).message)
    }

    @Test
    fun plank_sagging_isErrorWithSpokenCoaching() {
        val sag = testPose(
            Triple(LEFT_SHOULDER, 0.20f, 0.50f), Triple(LEFT_HIP, 0.50f, 0.70f), Triple(LEFT_ANKLE, 0.80f, 0.50f)
        )
        val fb = plank.validate(sag)
        assertEquals(Severity.ERROR, fb.severity)
        assertEquals(FormValidator.MSG_HIPS_SAG, fb.message)
        assertEquals(true, fb.spoken.length > fb.message.length)
    }

    @Test
    fun armRaises_unevenArms_warns() {
        val uneven = testPose(
            Triple(LEFT_HIP, 0.40f, 0.50f), Triple(LEFT_SHOULDER, 0.40f, 0.30f), Triple(LEFT_WRIST, 0.60f, 0.30f),
            Triple(RIGHT_HIP, 0.60f, 0.50f), Triple(RIGHT_SHOULDER, 0.60f, 0.30f), Triple(RIGHT_WRIST, 0.60f, 0.10f)
        )
        assertEquals(FormValidator.MSG_ARMS_EVEN, armRaises.validate(uneven).message)
    }

    @Test
    fun armRaises_bentElbows_warns() {
        val bent = testPose(
            Triple(LEFT_HIP, 0.40f, 0.50f), Triple(LEFT_SHOULDER, 0.40f, 0.30f),
            Triple(LEFT_ELBOW, 0.50f, 0.30f), Triple(LEFT_WRIST, 0.50f, 0.20f),
            Triple(RIGHT_HIP, 0.60f, 0.50f), Triple(RIGHT_SHOULDER, 0.60f, 0.30f),
            Triple(RIGHT_ELBOW, 0.70f, 0.30f), Triple(RIGHT_WRIST, 0.70f, 0.20f)
        )
        assertEquals(FormValidator.MSG_ARMS_STRAIGHT, armRaises.validate(bent).message)
    }

    private fun jackPose(leftAnkleX: Float, rightAnkleX: Float) = testPose(
        Triple(LEFT_HIP, 0.45f, 0.50f), Triple(LEFT_SHOULDER, 0.45f, 0.30f), Triple(LEFT_WRIST, 0.40f, 0.10f),
        Triple(RIGHT_HIP, 0.55f, 0.50f), Triple(RIGHT_SHOULDER, 0.55f, 0.30f), Triple(RIGHT_WRIST, 0.60f, 0.10f),
        Triple(LEFT_ANKLE, leftAnkleX, 0.90f), Triple(RIGHT_ANKLE, rightAnkleX, 0.90f)
    )

    @Test
    fun jumpingJack_armsUpFeetNarrow_warns() {
        assertEquals(FormValidator.MSG_FEET_WIDER, jack.validate(jackPose(0.46f, 0.54f)).message)
    }

    @Test
    fun jumpingJack_armsUpFeetWide_isInfo() {
        assertEquals(Severity.INFO, jack.validate(jackPose(0.30f, 0.70f)).severity)
    }

    @Test
    fun highKnees_leaningTorso_warns() {
        val leaning = testPose(
            Triple(LEFT_SHOULDER, 0.70f, 0.20f), Triple(RIGHT_SHOULDER, 0.70f, 0.20f),
            Triple(LEFT_HIP, 0.40f, 0.50f), Triple(RIGHT_HIP, 0.40f, 0.50f)
        )
        assertEquals(FormValidator.MSG_STAND_TALL, highKnees.validate(leaning).message)
    }

    @Test
    fun highKnees_uprightTorso_isInfo() {
        val upright = testPose(
            Triple(LEFT_SHOULDER, 0.42f, 0.20f), Triple(RIGHT_SHOULDER, 0.42f, 0.20f),
            Triple(LEFT_HIP, 0.40f, 0.50f), Triple(RIGHT_HIP, 0.40f, 0.50f)
        )
        assertEquals(Severity.INFO, highKnees.validate(upright).severity)
    }

    @Test
    fun wholeSessionScore_isShareOfGoodFrames() {
        val tracker = FormScoreTracker()
        repeat(3) { tracker.onFrame(Feedback("ok", Severity.INFO)) }
        tracker.onFrame(Feedback("bad", Severity.ERROR))
        assertEquals(75, tracker.wholeSessionScore)
    }
}
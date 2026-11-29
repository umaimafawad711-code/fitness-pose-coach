package com.umaimafawad711.fitnessposecoach.analysis

import com.umaimafawad711.fitnessposecoach.pose.BodyPart.LEFT_ANKLE
import com.umaimafawad711.fitnessposecoach.pose.BodyPart.LEFT_HIP
import com.umaimafawad711.fitnessposecoach.pose.BodyPart.LEFT_KNEE
import com.umaimafawad711.fitnessposecoach.pose.BodyPart.LEFT_SHOULDER
import com.umaimafawad711.fitnessposecoach.pose.BodyPart.RIGHT_HIP
import com.umaimafawad711.fitnessposecoach.pose.BodyPart.RIGHT_KNEE
import com.umaimafawad711.fitnessposecoach.pose.BodyPart.RIGHT_SHOULDER
import com.umaimafawad711.fitnessposecoach.pose.PoseResult
import org.junit.Assert.assertEquals
import org.junit.Test

class ExerciseKindsTest {

    private var t = 0L

    private fun hold(sm: ExerciseStateMachine, angle: Float, frames: Int = ExerciseStateMachine.CONFIRM_FRAMES) {
        repeat(frames) {
            sm.updateAngle(angle, t)
            t += 50
        }
    }

    private fun feed(sm: ExerciseStateMachine, pose: PoseResult, frames: Int, stepMs: Long = 150) {
        repeat(frames) {
            sm.update(pose, t)
            t += stepMs
        }
    }

    // ---- phases ----

    @Test
    fun squatPhases_followTheMovement() {
        val sm = ExerciseStateMachine(ExerciseType.SQUAT)
        hold(sm, 170f)
        assertEquals(MovementPhase.TOP, sm.phase)
        hold(sm, 135f)
        assertEquals(MovementPhase.GOING_DOWN, sm.phase)
        hold(sm, 90f, frames = 3)
        assertEquals(MovementPhase.BOTTOM, sm.phase)
        hold(sm, 130f)
        assertEquals(MovementPhase.GOING_UP, sm.phase)
        hold(sm, 170f, frames = 3)
        assertEquals(MovementPhase.TOP, sm.phase)
        assertEquals(1, sm.reps)
    }

    // ---- arm raises / jumping jacks (inverted angle) ----

    @Test
    fun armRaises_fullRaiseAndLower_countsOne() {
        val sm = ExerciseStateMachine(ExerciseType.ARM_RAISES)
        hold(sm, 20f)
        hold(sm, 160f)
        assertEquals(RepState.DOWN, sm.state)
        hold(sm, 20f)
        assertEquals(1, sm.reps)
    }

    @Test
    fun armRaises_halfwayRaise_isNotCounted() {
        val sm = ExerciseStateMachine(ExerciseType.ARM_RAISES)
        hold(sm, 20f)
        hold(sm, 100f)
        hold(sm, 20f)
        assertEquals(0, sm.reps)
    }

    @Test
    fun jumpingJacks_fasterThanMinInterval_areIgnored() {
        val sm = ExerciseStateMachine(ExerciseType.JUMPING_JACK)
        hold(sm, 160f)
        hold(sm, 20f)
        hold(sm, 160f)
        hold(sm, 20f)
        assertEquals(1, sm.reps)
    }

    // ---- plank ----

    private val straightPlank = testPose(
        Triple(LEFT_SHOULDER, 0.20f, 0.50f), Triple(LEFT_HIP, 0.50f, 0.50f), Triple(LEFT_ANKLE, 0.80f, 0.50f)
    )
    private val saggingPlank = testPose(
        Triple(LEFT_SHOULDER, 0.20f, 0.50f), Triple(LEFT_HIP, 0.50f, 0.70f), Triple(LEFT_ANKLE, 0.80f, 0.50f)
    )

    @Test
    fun plank_countsSecondsOfGoodFormOnly() {
        val sm = ExerciseStateMachine(ExerciseType.PLANK)
        feed(sm, straightPlank, frames = 25, stepMs = 100) // first frame starts the clock: 24 * 100 ms
        assertEquals(2, sm.reps)
    }

    @Test
    fun plank_timerPausesWhileHipsSag() {
        val sm = ExerciseStateMachine(ExerciseType.PLANK)
        feed(sm, straightPlank, frames = 25, stepMs = 100)
        feed(sm, saggingPlank, frames = 30, stepMs = 100)
        assertEquals(2, sm.reps)
        assertEquals(RepState.UP, sm.state)
    }

    // ---- high knees ----

    // Torso is 30 px; knee at y=45 is 5 px above the hip (lift +0.17), knee at y=80 is far below.
    private fun knees(leftY: Float, rightY: Float) = testPose(
        Triple(LEFT_SHOULDER, 0.50f, 0.20f), Triple(RIGHT_SHOULDER, 0.50f, 0.20f),
        Triple(LEFT_HIP, 0.50f, 0.50f), Triple(RIGHT_HIP, 0.50f, 0.50f),
        Triple(LEFT_KNEE, 0.60f, leftY), Triple(RIGHT_KNEE, 0.40f, rightY)
    )

    private val leftUp = knees(0.45f, 0.80f)
    private val rightUp = knees(0.80f, 0.45f)
    private val bothDown = knees(0.80f, 0.80f)

    @Test
    fun highKnees_alternatingLegs_eachLiftCounts() {
        val sm = ExerciseStateMachine(ExerciseType.HIGH_KNEES)
        feed(sm, leftUp, 2)
        feed(sm, bothDown, 2)
        feed(sm, rightUp, 2)
        feed(sm, leftUp, 2)
        assertEquals(3, sm.reps)
    }

    @Test
    fun highKnees_sameLegTwice_countsOnce() {
        val sm = ExerciseStateMachine(ExerciseType.HIGH_KNEES)
        feed(sm, leftUp, 2)
        feed(sm, bothDown, 2)
        feed(sm, leftUp, 2)
        assertEquals(1, sm.reps)
    }

    @Test
    fun highKnees_kneesStayLow_countsNothing() {
        val sm = ExerciseStateMachine(ExerciseType.HIGH_KNEES)
        feed(sm, bothDown, 20)
        assertEquals(0, sm.reps)
    }
}
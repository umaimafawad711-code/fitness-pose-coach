package com.umaimafawad711.fitnessposecoach.analysis

import com.umaimafawad711.fitnessposecoach.pose.BodyPart
import com.umaimafawad711.fitnessposecoach.pose.PoseResult
import kotlin.math.hypot
import kotlin.math.min

enum class RepState { UP, DOWN }

/**
 * Names follow the machine's UP/DOWN state, not body direction:
 * for arm raises GOING_DOWN means "arms are being raised".
 */
enum class MovementPhase { TOP, GOING_DOWN, BOTTOM, GOING_UP }

data class RepSnapshot(
    val state: RepState,
    /** Reps, or seconds held for the plank. */
    val reps: Int,
    val angle: Float?,
    /** True only on the single frame where a rep was just counted. */
    val repCompleted: Boolean,
    val lastRepMinAngle: Float?,
    val phase: MovementPhase,
    /** True only on the frame where [phase] just changed; drives the voice cues. */
    val phaseChanged: Boolean
)

class ExerciseStateMachine(val exercise: ExerciseType) {

    // Thresholds in degrees. The gap between them is the hysteresis band: no state change inside it.
    private class Cycle(
        val downBelow: Float,
        val upAbove: Float,
        val invert: Boolean = false,
        val minRepMs: Long = MIN_REP_INTERVAL_MS,
        val metric: (PoseResult) -> Float?
    )

    private enum class Side { NONE, LEFT, RIGHT }

    private val cycle: Cycle? = when (exercise) {
        ExerciseType.SQUAT -> Cycle(100f, 160f) {
            AngleCalculator.averageJointAngle(it, Joints.LEFT_KNEE, Joints.RIGHT_KNEE)
        }
        ExerciseType.PUSHUP -> Cycle(100f, 150f) {
            AngleCalculator.averageJointAngle(it, Joints.LEFT_ELBOW, Joints.RIGHT_ELBOW)
        }
        ExerciseType.LUNGE -> Cycle(105f, 160f) {
            AngleCalculator.minJointAngle(it, Joints.LEFT_KNEE, Joints.RIGHT_KNEE)
        }
        // Inverted: arms down is the rest ("UP") state, arms overhead is the effort ("DOWN") state.
        ExerciseType.ARM_RAISES -> Cycle(40f, 140f, invert = true, minRepMs = 700L) {
            AngleCalculator.averageJointAngle(it, Joints.LEFT_ARM_RAISE, Joints.RIGHT_ARM_RAISE)
        }
        ExerciseType.JUMPING_JACK -> Cycle(40f, 140f, invert = true, minRepMs = 400L) {
            AngleCalculator.averageJointAngle(it, Joints.LEFT_ARM_RAISE, Joints.RIGHT_ARM_RAISE)
        }
        ExerciseType.HIGH_KNEES, ExerciseType.PLANK -> null
    }

    var state: RepState = RepState.UP
        private set
    var reps: Int = 0
        private set
    var lastRepMinAngle: Float? = null
        private set
    var phase: MovementPhase = MovementPhase.TOP
        private set

    private var pendingState: RepState? = null
    private var pendingFrames = 0
    private var pendingPhase: MovementPhase? = null
    private var pendingPhaseFrames = 0
    private var lastRepMs = -1L
    private var minValueInRep = Float.MAX_VALUE

    private var lastCountedSide = Side.NONE
    private var pendingSide = Side.NONE
    private var pendingSideFrames = 0
    private var lastRaisedMs = -1L

    private var holdMs = 0L
    private var lastHoldTickMs = -1L

    fun update(pose: PoseResult, nowMs: Long): RepSnapshot = when (exercise.kind) {
        ExerciseKind.CYCLE -> updateAngle(checkNotNull(cycle).metric(pose), nowMs)
        ExerciseKind.ALTERNATING -> updateAlternating(pose, nowMs)
        ExerciseKind.HOLD -> updateHold(pose, nowMs)
    }

    /** Separate from [update] so unit tests can drive cycle exercises without building poses. */
    fun updateAngle(angle: Float?, nowMs: Long): RepSnapshot {
        val c = checkNotNull(cycle) { "updateAngle only applies to CYCLE exercises" }
        val value = angle?.let { if (c.invert) 180f - it else it }
        var completed = false
        var phaseChanged = false

        if (value == null) {
            clearPending()
        } else {
            minValueInRep = min(minValueInRep, value)

            val target = when {
                state == RepState.UP && value < c.downBelow -> RepState.DOWN
                state == RepState.DOWN && value > c.upAbove -> RepState.UP
                else -> null
            }

            if (target == null) {
                clearPending()
            } else {
                // Debounce: the new zone must hold for several consecutive frames to filter keypoint jitter.
                if (pendingState == target) pendingFrames++ else {
                    pendingState = target
                    pendingFrames = 1
                }
                if (pendingFrames >= CONFIRM_FRAMES) completed = commit(target, nowMs, c)
            }
            phaseChanged = updatePhase(computePhase(value, c))
        }
        return snapshot(angle, completed, phaseChanged)
    }

    fun reset() {
        state = RepState.UP
        reps = 0
        lastRepMinAngle = null
        phase = MovementPhase.TOP
        lastRepMs = -1L
        minValueInRep = Float.MAX_VALUE
        lastCountedSide = Side.NONE
        lastRaisedMs = -1L
        holdMs = 0L
        lastHoldTickMs = -1L
        clearPending()
        clearSidePending()
        pendingPhase = null
        pendingPhaseFrames = 0
    }

    // ---- CYCLE ----

    private fun commit(target: RepState, nowMs: Long, c: Cycle): Boolean {
        clearPending()
        state = target
        if (target != RepState.UP) return false

        // A rep is counted on DOWN -> UP, so partial reps (never reaching DOWN) are never counted.
        lastRepMinAngle = minValueInRep
        minValueInRep = Float.MAX_VALUE
        val tooSoon = lastRepMs >= 0 && nowMs - lastRepMs < c.minRepMs
        if (tooSoon) return false

        reps++
        lastRepMs = nowMs
        return true
    }

    private fun computePhase(value: Float, c: Cycle): MovementPhase =
        if (state == RepState.UP) {
            if (value >= c.upAbove - START_MOVE_MARGIN) MovementPhase.TOP else MovementPhase.GOING_DOWN
        } else {
            if (value <= c.downBelow + END_MOVE_MARGIN) MovementPhase.BOTTOM else MovementPhase.GOING_UP
        }

    private fun updatePhase(candidate: MovementPhase): Boolean {
        if (candidate == phase) {
            pendingPhase = null
            pendingPhaseFrames = 0
            return false
        }
        if (pendingPhase == candidate) pendingPhaseFrames++ else {
            pendingPhase = candidate
            pendingPhaseFrames = 1
        }
        if (pendingPhaseFrames < PHASE_CONFIRM_FRAMES) return false
        phase = candidate
        pendingPhase = null
        pendingPhaseFrames = 0
        return true
    }

    // ---- ALTERNATING (high knees) ----

    private fun updateAlternating(pose: PoseResult, nowMs: Long): RepSnapshot {
        val side = raisedKnee(pose)
        var completed = false

        if (side == null) {
            clearSidePending()
        } else {
            state = if (side == Side.NONE) RepState.UP else RepState.DOWN

            if (side == Side.NONE) {
                clearSidePending()
                // Paused long enough: the same leg may count again.
                if (lastRaisedMs >= 0 && nowMs - lastRaisedMs > SAME_LEG_RESET_MS) lastCountedSide = Side.NONE
            } else {
                lastRaisedMs = nowMs
                if (side == lastCountedSide) {
                    clearSidePending()
                } else {
                    if (pendingSide == side) pendingSideFrames++ else {
                        pendingSide = side
                        pendingSideFrames = 1
                    }
                    if (pendingSideFrames >= CONFIRM_FRAMES) {
                        lastCountedSide = side
                        clearSidePending()
                        if (lastRepMs < 0 || nowMs - lastRepMs >= MIN_KNEE_INTERVAL_MS) {
                            reps++
                            lastRepMs = nowMs
                            completed = true
                        }
                    }
                }
            }
        }
        return snapshot(null, completed, false)
    }

    private fun raisedKnee(pose: PoseResult): Side? {
        val left = kneeLift(pose, BodyPart.LEFT_SHOULDER, BodyPart.LEFT_HIP, BodyPart.LEFT_KNEE)
        val right = kneeLift(pose, BodyPart.RIGHT_SHOULDER, BodyPart.RIGHT_HIP, BodyPart.RIGHT_KNEE)
        if (left == null && right == null) return null
        val l = left ?: -Float.MAX_VALUE
        val r = right ?: -Float.MAX_VALUE
        return when {
            l >= MIN_KNEE_LIFT && l >= r -> Side.LEFT
            r >= MIN_KNEE_LIFT && r > l -> Side.RIGHT
            else -> Side.NONE
        }
    }

    /** Knee height above the hip in torso lengths (0 = hip height, negative = below). Scale-independent. */
    private fun kneeLift(pose: PoseResult, shoulder: BodyPart, hip: BodyPart, knee: BodyPart): Float? {
        val s = pose[shoulder]
        val h = pose[hip]
        val k = pose[knee]
        if (minOf(s.score, h.score, k.score) < PoseResult.MIN_SCORE) return null
        val w = pose.frameWidth.toFloat()
        val ht = pose.frameHeight.toFloat()
        val torso = hypot((s.x - h.x) * w, (s.y - h.y) * ht)
        if (torso < 1f) return null
        return (h.y - k.y) * ht / torso
    }

    // ---- HOLD (plank) ----

    private fun updateHold(pose: PoseResult, nowMs: Long): RepSnapshot {
        val line = BodyLine.evaluate(pose)
        if (line != null && line.quality == BodyLine.Quality.STRAIGHT) {
            // The timer only runs while the body is straight; gaps (lost person) are not counted.
            if (lastHoldTickMs >= 0) holdMs += min(nowMs - lastHoldTickMs, MAX_HOLD_GAP_MS)
            lastHoldTickMs = nowMs
            state = RepState.DOWN
        } else {
            lastHoldTickMs = -1L
            state = RepState.UP
        }
        reps = (holdMs / 1000).toInt()
        return snapshot(line?.angle, false, false)
    }

    private fun snapshot(angle: Float?, completed: Boolean, phaseChanged: Boolean) =
        RepSnapshot(state, reps, angle, completed, lastRepMinAngle, phase, phaseChanged)

    private fun clearPending() {
        pendingState = null
        pendingFrames = 0
    }

    private fun clearSidePending() {
        pendingSide = Side.NONE
        pendingSideFrames = 0
    }

    companion object {
        const val CONFIRM_FRAMES = 2
        const val MIN_REP_INTERVAL_MS = 500L
        const val PHASE_CONFIRM_FRAMES = 2
        const val START_MOVE_MARGIN = 12f
        const val END_MOVE_MARGIN = 12f
        const val MIN_KNEE_LIFT = -0.25f
        const val MIN_KNEE_INTERVAL_MS = 250L
        const val SAME_LEG_RESET_MS = 800L
        const val MAX_HOLD_GAP_MS = 500L
    }
}
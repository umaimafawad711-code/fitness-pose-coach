package com.umaimafawad711.fitnessposecoach.analysis

import com.umaimafawad711.fitnessposecoach.pose.BodyPart
import com.umaimafawad711.fitnessposecoach.pose.PoseResult
import kotlin.math.abs

/** Shoulder-hip-ankle check shared by push-up form feedback and plank hold timing. */
object BodyLine {

    const val STRAIGHT_ANGLE = 155f

    enum class Quality { STRAIGHT, SAGGING, PIKED }

    data class Result(val angle: Float, val quality: Quality)

    /** Null when keypoints are not visible or the body is steeper than 45 degrees (not lying down). */
    fun evaluate(pose: PoseResult): Result? {
        val sides = listOf(
            Triple(BodyPart.LEFT_SHOULDER, BodyPart.LEFT_HIP, BodyPart.LEFT_ANKLE),
            Triple(BodyPart.RIGHT_SHOULDER, BodyPart.RIGHT_HIP, BodyPart.RIGHT_ANKLE)
        ).map { (s, h, a) -> Triple(pose[s], pose[h], pose[a]) }
            .filter { (s, h, a) -> minOf(s.score, h.score, a.score) >= PoseResult.MIN_SCORE }

        // Side view: use whichever side the camera sees best.
        val (s, h, a) = sides.maxByOrNull { (s, h, a) -> minOf(s.score, h.score, a.score) }
            ?: return null

        val w = pose.frameWidth.toFloat()
        val ht = pose.frameHeight.toFloat()
        val dx = (a.x - s.x) * w
        val dy = (a.y - s.y) * ht
        if (abs(dx) < abs(dy)) return null

        val angle = AngleCalculator.calculateAngle(
            Point2D(s.x * w, s.y * ht),
            Point2D(h.x * w, h.y * ht),
            Point2D(a.x * w, a.y * ht)
        )

        // Hip height versus the straight shoulder-ankle line (screen Y grows downward).
        val t = (h.x - s.x) * w / dx
        val expectedHipY = s.y * ht + dy * t
        val offset = h.y * ht - expectedHipY

        val quality = when {
            angle >= STRAIGHT_ANGLE -> Quality.STRAIGHT
            offset > 0f -> Quality.SAGGING
            else -> Quality.PIKED
        }
        return Result(angle, quality)
    }
}
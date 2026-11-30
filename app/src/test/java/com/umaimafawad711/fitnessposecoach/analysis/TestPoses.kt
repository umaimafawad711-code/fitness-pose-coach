package com.umaimafawad711.fitnessposecoach.analysis

import com.umaimafawad711.fitnessposecoach.pose.BodyPart
import com.umaimafawad711.fitnessposecoach.pose.Keypoint
import com.umaimafawad711.fitnessposecoach.pose.PoseResult

/** Unlisted keypoints get score 0 (not visible). Default frame is 100x100, so pixels == normalized * 100. */
internal fun testPose(
    vararg points: Triple<BodyPart, Float, Float>,
    width: Int = 100,
    height: Int = 100
): PoseResult {
    val byPart = points.associateBy { it.first }
    val keypoints = BodyPart.entries.map { part ->
        byPart[part]?.let { Keypoint(part, it.second, it.third, 0.9f) } ?: Keypoint(part, 0f, 0f, 0f)
    }
    return PoseResult(keypoints, width, height, 0L)
}
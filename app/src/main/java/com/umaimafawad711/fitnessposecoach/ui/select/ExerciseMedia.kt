package com.umaimafawad711.fitnessposecoach.ui.select

import android.content.Context
import androidx.annotation.DrawableRes
import androidx.annotation.RawRes
import com.umaimafawad711.fitnessposecoach.R
import com.umaimafawad711.fitnessposecoach.analysis.ExerciseType

/**
 * Looks media up by name (img_squat, gif_squat, ...) so dropping files into res/ is enough:
 * no code change and no compile error while a file is still missing.
 */
object ExerciseMedia {

    @DrawableRes
    fun imageRes(context: Context, type: ExerciseType): Int {
        val id = context.resources.getIdentifier(
            "img_${type.name.lowercase()}", "drawable", context.packageName
        )
        return if (id != 0) id else R.drawable.ic_exercise_placeholder
    }

    /** 0 when no GIF was added for this exercise. */
    @RawRes
    fun gifRes(context: Context, type: ExerciseType): Int =
        context.resources.getIdentifier("gif_${type.name.lowercase()}", "raw", context.packageName)
}
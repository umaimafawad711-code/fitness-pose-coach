package com.umaimafawad711.fitnessposecoach.ui.select

import android.content.Context
import android.view.LayoutInflater
import com.bumptech.glide.Glide
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.umaimafawad711.fitnessposecoach.analysis.ExerciseGuide
import com.umaimafawad711.fitnessposecoach.analysis.ExerciseType
import com.umaimafawad711.fitnessposecoach.databinding.DialogHowToBinding

object HowToDialog {

    fun show(context: Context, type: ExerciseType) {
        val binding = DialogHowToBinding.inflate(LayoutInflater.from(context))
        val howTo = ExerciseGuide.howTo(type)

        binding.tvSteps.text = "HOW TO DO IT\n" +
                howTo.steps.mapIndexed { index, step -> "${index + 1}. $step" }.joinToString("\n")
        binding.tvMistakes.text = "COMMON MISTAKES\n" +
                howTo.mistakes.joinToString("\n") { "• $it" }
        binding.tvPlacement.text = ExerciseGuide.placement(type)

        val gif = ExerciseMedia.gifRes(context, type)
        if (gif != 0) {
            Glide.with(binding.ivMedia).asGif().load(gif).into(binding.ivMedia)
        } else {
            binding.ivMedia.setImageResource(ExerciseMedia.imageRes(context, type))
        }

        MaterialAlertDialogBuilder(context)
            .setTitle(type.displayName)
            .setView(binding.root)
            .setPositiveButton("Got it", null)
            .show()
    }
}
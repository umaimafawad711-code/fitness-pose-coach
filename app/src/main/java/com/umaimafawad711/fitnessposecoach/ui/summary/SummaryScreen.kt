package com.umaimafawad711.fitnessposecoach.ui.summary

import android.os.Bundle
import android.view.View
import android.view.animation.OvershootInterpolator
import androidx.core.content.ContextCompat
import androidx.core.view.isVisible
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.navigation.fragment.findNavController
import com.google.android.material.color.MaterialColors
import com.umaimafawad711.fitnessposecoach.R
import com.umaimafawad711.fitnessposecoach.analysis.ExerciseKind
import com.umaimafawad711.fitnessposecoach.analysis.Motivation
import com.umaimafawad711.fitnessposecoach.data.SessionResult
import com.umaimafawad711.fitnessposecoach.databinding.FragmentSummaryBinding
import com.umaimafawad711.fitnessposecoach.ui.WorkoutViewModel
import com.umaimafawad711.fitnessposecoach.util.formatDuration
import kotlinx.coroutines.launch

class SummaryScreen : Fragment(R.layout.fragment_summary) {

    private val viewModel: WorkoutViewModel by activityViewModels()

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        val binding = FragmentSummaryBinding.bind(view)

        binding.btnDone.setOnClickListener {
            findNavController().popBackStack(R.id.exerciseSelectScreen, false)
        }

        val result = viewModel.lastSession.value
        if (result == null) {
            findNavController().popBackStack(R.id.exerciseSelectScreen, false)
            return
        }

        binding.tvExercise.text = result.exercise.displayName
        binding.tvReps.text = result.reps.toString()
        binding.tvRepsLabel.text = result.exercise.unitLabel
        binding.tvDuration.text = "Duration ${formatDuration(result.durationSec)}"
        binding.tvScore.text = if (result.reps == 0) "Form score —" else "Form score ${result.formScore}/100"
        binding.tvNote.text = formNote(result)

        val name = viewModel.prefs.displayName
        val isHold = result.exercise.kind == ExerciseKind.HOLD
        val target = if (isHold) viewModel.prefs.plankTargetSeconds else viewModel.prefs.dailyTarget
        val unit = if (isHold) "secs" else "reps"

        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.sessionTodayTotal.collect { total ->
                    if (total != null) showTarget(binding, name, total, target, unit)
                }
            }
        }
    }

    private fun formNote(result: SessionResult): String = when {
        result.reps == 0 -> "No reps were counted, so this session was not saved."
        result.formScore >= 85 -> "Excellent form. Keep it up!"
        result.formScore >= 70 -> "Good work. A few details to polish."
        else -> "Slow down and watch the red joints on screen."
    }

    private fun showTarget(binding: FragmentSummaryBinding, name: String, total: Int, target: Int, unit: String) {
        val message = Motivation.forSummary(name, total, target, unit)
        val firstShow = !binding.targetGroup.isVisible

        binding.targetGroup.isVisible = true
        binding.tvHeadline.text = message.headline
        binding.tvBody.text = message.body
        binding.tvHeadline.setTextColor(
            if (message.achieved) {
                ContextCompat.getColor(requireContext(), R.color.trophy_gold)
            } else {
                MaterialColors.getColor(binding.root, com.google.android.material.R.attr.colorOnSurface)
            }
        )

        binding.progressTarget.max = target
        binding.progressTarget.setProgressCompat(minOf(total, target), true)


        binding.tvProgress.text = "Today: $total / $target $unit"

        binding.tvTrophy.isVisible = message.achieved
        if (message.achieved && firstShow) {
            binding.tvTrophy.scaleX = 0f
            binding.tvTrophy.scaleY = 0f
            binding.tvTrophy.animate()
                .scaleX(1f).scaleY(1f)
                .setDuration(600)
                .setInterpolator(OvershootInterpolator())
                .start()
        }
    }
}
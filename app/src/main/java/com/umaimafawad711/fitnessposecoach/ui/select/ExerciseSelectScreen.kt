package com.umaimafawad711.fitnessposecoach.ui.select

import android.os.Bundle
import android.view.View
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.navigation.fragment.findNavController
import androidx.recyclerview.widget.LinearLayoutManager
import com.umaimafawad711.fitnessposecoach.R
import com.umaimafawad711.fitnessposecoach.analysis.ExerciseType
import com.umaimafawad711.fitnessposecoach.databinding.FragmentExerciseSelectBinding
import com.umaimafawad711.fitnessposecoach.ui.WorkoutViewModel
import kotlinx.coroutines.launch

/** Home tab: greeting, today's progress (reps and plank seconds) and the exercise list. */
class ExerciseSelectScreen : Fragment(R.layout.fragment_exercise_select) {

    private val viewModel: WorkoutViewModel by activityViewModels()
    private val prefs get() = viewModel.prefs

    private var _binding: FragmentExerciseSelectBinding? = null
    private val binding get() = checkNotNull(_binding)

    private var todayReps = 0
    private var todayPlankSeconds = 0

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        _binding = FragmentExerciseSelectBinding.bind(view)

        binding.rvExercises.layoutManager = LinearLayoutManager(requireContext())
        binding.rvExercises.adapter = ExerciseAdapter(
            items = ExerciseType.entries,
            onStart = { start(it) },
            onHowTo = { HowToDialog.show(requireContext(), it) }
        )

        refreshHeader()

        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                launch {
                    viewModel.todayReps.collect {
                        todayReps = it
                        refreshHeader()
                    }
                }
                launch {
                    viewModel.todayPlankSeconds.collect {
                        todayPlankSeconds = it
                        refreshHeader()
                    }
                }
            }
        }
    }

    private fun refreshHeader() {
        val b = _binding ?: return
        val repsTarget = prefs.dailyTarget
        val plankTarget = prefs.plankTargetSeconds

        b.tvGreeting.text = "Hi ${prefs.displayName}, ready to workout?"

        b.tvToday.text = "Reps today: $todayReps / $repsTarget"
        b.progressToday.max = repsTarget
        b.progressToday.setProgressCompat(minOf(todayReps, repsTarget), true)

        b.tvPlankToday.text = "Plank today: $todayPlankSeconds / $plankTarget secs"
        b.progressPlank.max = plankTarget
        b.progressPlank.setProgressCompat(minOf(todayPlankSeconds, plankTarget), true)
    }

    private fun start(type: ExerciseType) {
        viewModel.selectedExercise = type
        // Destination id, not an action id: works whatever the Home to Camera action is called in the graph.
        findNavController().navigate(R.id.cameraScreen)
    }

    override fun onDestroyView() {
        _binding = null
        super.onDestroyView()
    }
}
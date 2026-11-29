package com.umaimafawad711.fitnessposecoach.ui.onboarding

import android.os.Bundle
import android.view.View
import android.view.inputmethod.EditorInfo
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.widget.doAfterTextChanged
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.navigation.fragment.findNavController
import androidx.navigation.navOptions
import com.umaimafawad711.fitnessposecoach.R
import com.umaimafawad711.fitnessposecoach.databinding.FragmentOnboardingBinding
import com.umaimafawad711.fitnessposecoach.ui.WorkoutViewModel

class OnboardingScreen : Fragment(R.layout.fragment_onboarding) {

    private val viewModel: WorkoutViewModel by activityViewModels()

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        val binding = FragmentOnboardingBinding.bind(view)

        binding.etName.doAfterTextChanged { binding.tilName.error = null }
        binding.etName.setOnEditorActionListener { _, actionId, _ ->
            if (actionId == EditorInfo.IME_ACTION_DONE) {
                submit(binding)
                true
            } else {
                false
            }
        }
        binding.btnContinue.setOnClickListener { submit(binding) }

    }

    private fun submit(binding: FragmentOnboardingBinding) {
        val name = binding.etName.text?.toString().orEmpty().trim()
        if (name.isEmpty()) {
            binding.tilName.error = "Please enter your name"
            return
        }
        viewModel.prefs.userName = name
        WindowCompat.getInsetsController(requireActivity().window, binding.root)
            .hide(WindowInsetsCompat.Type.ime())


        findNavController().navigate(
            R.id.exerciseSelectScreen,
            null,
            navOptions { popUpTo(R.id.onboardingScreen) { inclusive = true } }
        )
    }
}
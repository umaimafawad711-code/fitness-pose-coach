package com.umaimafawad711.fitnessposecoach.ui.settings

import android.os.Bundle
import android.text.InputType
import android.view.View
import androidx.annotation.DrawableRes
import androidx.appcompat.app.AppCompatDelegate
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.umaimafawad711.fitnessposecoach.R
import com.umaimafawad711.fitnessposecoach.data.UserPreferences
import com.umaimafawad711.fitnessposecoach.databinding.FragmentSettingsBinding
import com.umaimafawad711.fitnessposecoach.databinding.ItemSettingRowBinding
import com.umaimafawad711.fitnessposecoach.ui.WorkoutViewModel
import com.umaimafawad711.fitnessposecoach.ui.common.InputDialog

class SettingsScreen : Fragment(R.layout.fragment_settings) {

    private val viewModel: WorkoutViewModel by activityViewModels()
    private val prefs get() = viewModel.prefs

    private var _binding: FragmentSettingsBinding? = null
    private val binding get() = checkNotNull(_binding)

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        _binding = FragmentSettingsBinding.bind(view)

        setupRow(binding.rowName, R.drawable.ic_setting_name, "Name") { editName() }
        setupRow(binding.rowTarget, R.drawable.ic_setting_target, "Daily target") {
            askNumber(
                title = "Set daily target",
                hint = "Reps per day",
                initial = prefs.dailyTarget,
                min = UserPreferences.MIN_TARGET,
                max = UserPreferences.MAX_TARGET,
                maxDigits = 4
            ) { prefs.dailyTarget = it }
        }
        setupRow(binding.rowPlank, R.drawable.ic_setting_plank, "Plank target") {
            askNumber(
                title = "Set plank target",
                hint = "Seconds per day",
                initial = prefs.plankTargetSeconds,
                min = UserPreferences.MIN_PLANK_TARGET,
                max = UserPreferences.MAX_PLANK_TARGET,
                maxDigits = 3
            ) { prefs.plankTargetSeconds = it }
        }
        setupRow(binding.rowTheme, R.drawable.ic_setting_theme, "Theme") { chooseTheme() }

        binding.switchVoice.isChecked = prefs.voiceEnabled
        binding.switchVoice.setOnCheckedChangeListener { _, checked -> prefs.voiceEnabled = checked }
        // The whole row toggles the switch, not just the small thumb.
        binding.rowVoice.setOnClickListener { binding.switchVoice.toggle() }

        refreshValues()
    }

    private fun setupRow(row: ItemSettingRowBinding, @DrawableRes icon: Int, label: String, onClick: () -> Unit) {
        row.ivIcon.setImageResource(icon)
        row.tvLabel.text = label
        row.root.setOnClickListener { onClick() }
    }

    private fun refreshValues() {
        val b = _binding ?: return
        b.rowName.tvValue.text = prefs.displayName
        b.rowTarget.tvValue.text = "${prefs.dailyTarget} reps"
        b.rowPlank.tvValue.text = "${prefs.plankTargetSeconds} sec"
        b.rowTheme.tvValue.text = themeLabel(prefs.themeMode)
    }

    private fun editName() {
        InputDialog.show(
            context = requireContext(),
            title = "Edit name",
            hint = "Your name",
            initial = prefs.userName.orEmpty(),
            inputType = InputType.TYPE_CLASS_TEXT or
                    InputType.TYPE_TEXT_FLAG_CAP_WORDS or
                    InputType.TYPE_TEXT_VARIATION_PERSON_NAME,
            maxLength = UserPreferences.MAX_NAME_LENGTH,
            cancelable = true,
            positiveLabel = "Save",
            negativeLabel = "Cancel",
            validate = { if (it.isBlank()) "Please enter a name" else null },
            onSave = {
                prefs.userName = it
                refreshValues()
            }
        )
    }

    /** One dialog for both targets: validates the range, saves, refreshes the row values. */
    private fun askNumber(
        title: String,
        hint: String,
        initial: Int,
        min: Int,
        max: Int,
        maxDigits: Int,
        onSave: (Int) -> Unit
    ) {
        InputDialog.show(
            context = requireContext(),
            title = title,
            hint = hint,
            initial = initial.toString(),
            inputType = InputType.TYPE_CLASS_NUMBER,
            maxLength = maxDigits,
            cancelable = true,
            positiveLabel = "Save",
            negativeLabel = "Cancel",
            validate = {
                val value = it.toIntOrNull()
                if (value == null || value !in min..max) "Enter a number from $min to $max" else null
            },
            onSave = {
                onSave(it.toInt())
                refreshValues()
            }
        )
    }

    private fun chooseTheme() {
        val modes = intArrayOf(
            AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM,
            AppCompatDelegate.MODE_NIGHT_NO,
            AppCompatDelegate.MODE_NIGHT_YES
        )
        val labels = arrayOf("System default", "Light", "Dark")
        MaterialAlertDialogBuilder(requireContext())
            .setTitle("Theme")
            .setSingleChoiceItems(labels, modes.indexOf(prefs.themeMode).coerceAtLeast(0)) { dialog, which ->
                prefs.themeMode = modes[which]
                refreshValues()
                dialog.dismiss()
                // Recreates the activity with the new colors; navigation state and ViewModel survive.
                AppCompatDelegate.setDefaultNightMode(modes[which])
            }
            .show()
    }

    private fun themeLabel(mode: Int): String = when (mode) {
        AppCompatDelegate.MODE_NIGHT_NO -> "Light"
        AppCompatDelegate.MODE_NIGHT_YES -> "Dark"
        else -> "System default"
    }

    override fun onDestroyView() {
        _binding = null
        super.onDestroyView()
    }
}
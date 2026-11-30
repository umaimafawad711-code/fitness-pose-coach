package com.umaimafawad711.fitnessposecoach.ui.common

import android.content.Context
import android.text.InputFilter
import android.view.LayoutInflater
import android.view.WindowManager
import androidx.appcompat.app.AlertDialog
import androidx.core.widget.doAfterTextChanged
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.umaimafawad711.fitnessposecoach.databinding.DialogInputBinding

object InputDialog {

    /**
     * Material dialog with one text field. Pressing the positive button validates first and keeps
     * the dialog open (showing the error) until the input is valid.
     */
    fun show(
        context: Context,
        title: String,
        hint: String,
        initial: String,
        inputType: Int,
        maxLength: Int,
        cancelable: Boolean,
        positiveLabel: String,
        negativeLabel: String,
        onNegative: () -> Unit = {},
        validate: (String) -> String?,
        onSave: (String) -> Unit
    ) {
        val binding = DialogInputBinding.inflate(LayoutInflater.from(context))
        binding.til.hint = hint
        binding.et.inputType = inputType
        binding.et.filters = arrayOf(InputFilter.LengthFilter(maxLength))
        binding.et.setText(initial)
        binding.et.setSelection(initial.length)
        binding.et.doAfterTextChanged { binding.til.error = null }

        val dialog: AlertDialog = MaterialAlertDialogBuilder(context)
            .setTitle(title)
            .setView(binding.root)
            .setCancelable(cancelable)
            .setPositiveButton(positiveLabel, null) // real listener set below, so it can refuse to close
            .setNegativeButton(negativeLabel) { _, _ -> onNegative() }
            .create()

        dialog.setOnShowListener {
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
                val text = binding.et.text?.toString().orEmpty().trim()
                val error = validate(text)
                if (error != null) {
                    binding.til.error = error
                } else {
                    onSave(text)
                    dialog.dismiss()
                }
            }
            binding.et.requestFocus()
        }
        dialog.window?.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_STATE_VISIBLE)
        dialog.show()
    }
}
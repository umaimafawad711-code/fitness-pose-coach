package com.umaimafawad711.fitnessposecoach.ui.select

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.umaimafawad711.fitnessposecoach.analysis.ExerciseGuide
import com.umaimafawad711.fitnessposecoach.analysis.ExerciseType
import com.umaimafawad711.fitnessposecoach.databinding.ItemExerciseCardBinding

class ExerciseAdapter(
    private val items: List<ExerciseType>,
    private val onStart: (ExerciseType) -> Unit,
    private val onHowTo: (ExerciseType) -> Unit
) : RecyclerView.Adapter<ExerciseAdapter.ViewHolder>() {

    class ViewHolder(val binding: ItemExerciseCardBinding) : RecyclerView.ViewHolder(binding.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder =
        ViewHolder(ItemExerciseCardBinding.inflate(LayoutInflater.from(parent.context), parent, false))

    override fun getItemCount(): Int = items.size

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val type = items[position]
        val b = holder.binding
        b.ivExercise.setImageResource(ExerciseMedia.imageRes(b.root.context, type))
        b.ivExercise.contentDescription = type.displayName
        b.tvName.text = type.displayName
        b.tvMuscles.text = ExerciseGuide.summary(type)
        b.tvView.text = ExerciseGuide.viewHint(type)
        b.root.setOnClickListener { onStart(type) }
        b.btnStart.setOnClickListener { onStart(type) }
        b.btnHowTo.setOnClickListener { onHowTo(type) }

    }
}
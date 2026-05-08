package com.maha.zeedonutz.Adapter

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.maha.zeedonutz.R
import com.maha.zeedonutz.databinding.ItemAiSuggestionBinding

import com.maha.zeedonutz.Model.AISuggestionModel  // <- fix
class AISuggestionAdapter (
    private val suggestions: List<AISuggestionModel>,
    private val onApplyClick: (AISuggestionModel) -> Unit
) : RecyclerView.Adapter<AISuggestionAdapter.SuggestionViewHolder>() {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): SuggestionViewHolder {
        val binding = ItemAiSuggestionBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return SuggestionViewHolder(binding)
    }

    override fun onBindViewHolder(holder: SuggestionViewHolder, position: Int) {
        holder.bind(suggestions[position], onApplyClick)
    }

    override fun getItemCount() = suggestions.size

    class SuggestionViewHolder(private val binding: ItemAiSuggestionBinding) :
        RecyclerView.ViewHolder(binding.root) {
        fun bind(suggestion: AISuggestionModel, onApplyClick: (AISuggestionModel) -> Unit) {
            binding.tvSuggestionTitle.text = suggestion.title
            binding.tvSuggestionDesc.text = suggestion.description
            binding.btnApplySuggestion.setOnClickListener {
                onApplyClick(suggestion)
            }
        }
    }
}
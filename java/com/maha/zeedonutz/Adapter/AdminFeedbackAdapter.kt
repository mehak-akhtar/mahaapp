package com.maha.zeedonutz.Adapter

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.maha.zeedonutz.Model.FeedbackModel
import com.maha.zeedonutz.databinding.ItemFeedbackBinding


class AdminFeedbackAdapter(
    private val feedbackList: List<FeedbackModel>,
    private val onReplyClick: (FeedbackModel) -> Unit // ✅ NEW: Click listener
) : RecyclerView.Adapter<AdminFeedbackAdapter.FeedbackViewHolder>() {

    inner class FeedbackViewHolder(val binding: ItemFeedbackBinding) : RecyclerView.ViewHolder(binding.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): FeedbackViewHolder {
        val binding = ItemFeedbackBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return FeedbackViewHolder(binding)
    }

    override fun onBindViewHolder(holder: FeedbackViewHolder, position: Int) {
        val feedback = feedbackList[position]
        holder.binding.tvUserName.text = feedback.userName
        holder.binding.tvComment.text = feedback.comment
        holder.binding.ratingBarItem.rating = feedback.rating

        // ✅ Show the Admin Reply box if a reply exists
        if (feedback.adminReply.isNotEmpty()) {
            holder.binding.llAdminReply.visibility = View.VISIBLE
            holder.binding.tvAdminReplyText.text = feedback.adminReply
            holder.binding.btnReply.text = "Edit Reply" // Let them edit it!
        } else {
            holder.binding.llAdminReply.visibility = View.GONE
            holder.binding.btnReply.text = "Reply to Customer"
        }

        // Trigger the dialog in the Activity
        holder.binding.btnReply.setOnClickListener {
            onReplyClick(feedback)
        }
    }

    override fun getItemCount(): Int = feedbackList.size
}
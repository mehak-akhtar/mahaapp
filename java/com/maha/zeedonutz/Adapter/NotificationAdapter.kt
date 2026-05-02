package com.maha.zeedonutz.Adapter

import android.graphics.Color
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.maha.zeedonutz.Model.NotificationModel
import com.maha.zeedonutz.databinding.ItemNotificationBinding
class NotificationAdapter (
    private val notifList: List<NotificationModel>
) : RecyclerView.Adapter<NotificationAdapter.NotifViewHolder>() {

    inner class NotifViewHolder(val binding: ItemNotificationBinding) : RecyclerView.ViewHolder(binding.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): NotifViewHolder {
        val binding = ItemNotificationBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return NotifViewHolder(binding)
    }

    override fun onBindViewHolder(holder: NotifViewHolder, position: Int) {
        val notif = notifList[position]
        holder.binding.tvNotifTitle.text = notif.title
        holder.binding.tvNotifMessage.text = notif.message

        // If it's unread, make the background slightly tinted!
        if (!notif.isRead) {
            holder.binding.root.setCardBackgroundColor(Color.parseColor("#FFF8E1")) // Light orange tint
        } else {
            holder.binding.root.setCardBackgroundColor(Color.WHITE)
        }
    }

    override fun getItemCount(): Int = notifList.size
}
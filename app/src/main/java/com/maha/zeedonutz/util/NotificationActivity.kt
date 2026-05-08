package com.maha.zeedonutz.util

import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import com.google.firebase.firestore.FirebaseFirestore
import com.maha.zeedonutz.Adapter.NotificationAdapter
import com.maha.zeedonutz.Model.NotificationModel
import com.maha.zeedonutz.databinding.ActivityNotificationBinding
import com.maha.zeedonutz.sharedpref.SharedPrefManager

class NotificationActivity : AppCompatActivity() {

    private lateinit var binding: ActivityNotificationBinding
    private val db = FirebaseFirestore.getInstance()
    private lateinit var sharedPref: SharedPrefManager
    private val notifList = mutableListOf<NotificationModel>()
    private lateinit var adapter: NotificationAdapter

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityNotificationBinding.inflate(layoutInflater)
        setContentView(binding.root)

        sharedPref = SharedPrefManager(this)

        binding.btnBack.setOnClickListener { finish() }

        setupRecyclerView()
        fetchNotifications()
    }

    private fun setupRecyclerView() {
        adapter = NotificationAdapter(notifList)
        binding.rvNotifications.layoutManager = LinearLayoutManager(this)
        binding.rvNotifications.adapter = adapter
    }

    private fun fetchNotifications() {
        val currentUserId = sharedPref.getUserId() ?: ""

        // ✅ Get ALL notifications, and filter them locally so Firebase doesn't block it!
        db.collection("Notifications").get().addOnSuccessListener { documents ->
            notifList.clear()

            for (doc in documents) {
                val targetUserId = doc.getString("userId") ?: ""

                // Keep it only if it's for this user OR for everyone ("all")
                if (targetUserId == currentUserId || targetUserId == "all") {
                    val notif = doc.toObject(NotificationModel::class.java)
                    notifList.add(notif)

                    // Only mark PERSONAL notifications as read in the database
                    // (We don't want to mark global ones read for everyone else!)
                    if (targetUserId == currentUserId && !notif.isRead) {
                        db.collection("Notifications").document(doc.id).update("read", true)
                    }
                }
            }

            // Sort newest first
            notifList.sortByDescending { it.timestamp }

            if (notifList.isEmpty()) {
                binding.tvEmptyState.visibility = View.VISIBLE
            } else {
                binding.tvEmptyState.visibility = View.GONE
            }

            adapter.notifyDataSetChanged()

        }.addOnFailureListener {
            Toast.makeText(this, "Failed to load notifications", Toast.LENGTH_SHORT).show()
        }
    }
}
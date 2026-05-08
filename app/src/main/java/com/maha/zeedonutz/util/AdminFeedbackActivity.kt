package com.maha.zeedonutz.util

import android.os.Bundle
import android.view.View
import android.widget.EditText
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import com.maha.zeedonutz.Adapter.AdminFeedbackAdapter
import com.maha.zeedonutz.Model.FeedbackModel
import com.maha.zeedonutz.databinding.ActivityAdminFeedbackBinding

class AdminFeedbackActivity : AppCompatActivity() {
    private lateinit var binding: ActivityAdminFeedbackBinding
    private val db = FirebaseFirestore.getInstance() // Use DB directly for easy updates

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityAdminFeedbackBinding.inflate(layoutInflater)
        setContentView(binding.root)

        binding.btnBack.setOnClickListener { finish() }

        fetchCustomerFeedback()
    }

    private fun fetchCustomerFeedback() {
        binding.progressBar.visibility = View.VISIBLE

        db.collection("Feedbacks")
            .orderBy("timestamp", Query.Direction.DESCENDING)
            .get()
            .addOnSuccessListener { documents ->
                binding.progressBar.visibility = View.GONE

                val list = documents.toObjects(FeedbackModel::class.java)

                if (list.isEmpty()) {
                    binding.tvEmpty.visibility = View.VISIBLE
                } else {
                    binding.tvEmpty.visibility = View.GONE

                    // ✅ Pass the onReplyClick function to the Adapter
                    val adapter = AdminFeedbackAdapter(list) { selectedFeedback ->
                        showReplyDialog(selectedFeedback)
                    }
                    binding.rvFeedback.layoutManager = LinearLayoutManager(this)
                    binding.rvFeedback.adapter = adapter
                }
            }
            .addOnFailureListener { e ->
                binding.progressBar.visibility = View.GONE
                Toast.makeText(this, "Error: ${e.message}", Toast.LENGTH_SHORT).show()
            }
    }

    private fun showReplyDialog(feedback: FeedbackModel) {
        val input = EditText(this)
        input.hint = "Type your reply to ${feedback.userName}..."
        input.setText(feedback.adminReply) // Fill it if they are editing
        input.setPadding(40, 40, 40, 40)

        MaterialAlertDialogBuilder(this)
            .setTitle("Reply to Feedback")
            .setView(input)
            .setPositiveButton("Send Reply") { _, _ ->
                val replyText = input.text.toString().trim()
                if (replyText.isNotEmpty()) {
                    saveReplyToDatabase(feedback, replyText)
                }
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun saveReplyToDatabase(feedback: FeedbackModel, replyText: String) {
        // 1. Update the Feedback document with the new reply
        db.collection("Feedbacks").document(feedback.feedbackId)
            .update("adminReply", replyText)
            .addOnSuccessListener {
                Toast.makeText(this, "Reply sent successfully!", Toast.LENGTH_SHORT).show()

                // 2. Send a personal notification to the customer!
                val notifId = db.collection("Notifications").document().id
                val notifMap = hashMapOf(
                    "notificationId" to notifId,
                    "userId" to feedback.userId, // Target ONLY the customer who left the review
                    "title" to "Admin replied to your feedback! \uD83D\uDCAC",
                    "message" to "ZeeDonutz replied: \"$replyText\"",
                    "read" to false,
                    "timestamp" to System.currentTimeMillis()
                )
                db.collection("Notifications").document(notifId).set(notifMap)

                // 3. Refresh the list to show the new reply on screen
                fetchCustomerFeedback()
            }
            .addOnFailureListener {
                Toast.makeText(this, "Failed to send reply.", Toast.LENGTH_SHORT).show()
            }
    }
}
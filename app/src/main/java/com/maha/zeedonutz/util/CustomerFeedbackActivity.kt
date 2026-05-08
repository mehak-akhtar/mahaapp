package com.maha.zeedonutz.util

import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.google.firebase.firestore.FirebaseFirestore
import com.maha.zeedonutz.Model.FeedbackModel
import com.maha.zeedonutz.databinding.ActivityCustomerFeedbackBinding
import com.maha.zeedonutz.sharedpref.SharedPrefManager

class CustomerFeedbackActivity : AppCompatActivity() {

    private lateinit var binding: ActivityCustomerFeedbackBinding
    private val db = FirebaseFirestore.getInstance()
    private lateinit var sharedPref: SharedPrefManager

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityCustomerFeedbackBinding.inflate(layoutInflater)
        setContentView(binding.root)

        sharedPref = SharedPrefManager(this)

        binding.btnBack.setOnClickListener { finish() }

        binding.btnSubmitFeedback.setOnClickListener {
            submitFeedback()
        }
    }

    private fun submitFeedback() {
        val rating = binding.ratingBar.rating
        val comment = binding.etComment.text.toString().trim()
        val userId = sharedPref.getUserId() ?: return

        if (rating == 0f) {
            Toast.makeText(this, "Please select a star rating", Toast.LENGTH_SHORT).show()
            return
        }

        if (comment.isEmpty()) {
            Toast.makeText(this, "Please leave a short comment", Toast.LENGTH_SHORT).show()
            return
        }

        // Show loading state
        binding.btnSubmitFeedback.isEnabled = false
        binding.btnSubmitFeedback.text = "Submitting..."

        // ✅ FIXED: Grab the actual name straight from the Users database!
        db.collection("Users").document(userId).get()
            .addOnSuccessListener { userDoc ->
                // Get the real name, or fallback to "Customer" if the name field is literally empty
                val actualName = userDoc.getString("name") ?: "Customer"

                val feedbackId = db.collection("Feedbacks").document().id
                val feedback = FeedbackModel(
                    feedbackId = feedbackId,
                    userId = userId,
                    userName = actualName, // ✅ Save the real name!
                    rating = rating,
                    comment = comment
                )

                db.collection("Feedbacks").document(feedbackId).set(feedback)
                    .addOnSuccessListener {
                        Toast.makeText(this, "Thank you for your feedback! \uD83D\uDC96", Toast.LENGTH_LONG).show()
                        finish() // Close the screen successfully
                    }
                    .addOnFailureListener { e ->
                        binding.btnSubmitFeedback.isEnabled = true
                        binding.btnSubmitFeedback.text = "Submit Feedback"
                        Toast.makeText(this, "Failed to submit: ${e.message}", Toast.LENGTH_SHORT).show()
                    }
            }
            .addOnFailureListener { e ->
                binding.btnSubmitFeedback.isEnabled = true
                binding.btnSubmitFeedback.text = "Submit Feedback"
                Toast.makeText(this, "Failed to get user info: ${e.message}", Toast.LENGTH_SHORT).show()
            }
    }
}
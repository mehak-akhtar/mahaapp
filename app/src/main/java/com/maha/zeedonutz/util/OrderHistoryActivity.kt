package com.maha.zeedonutz.util

import android.os.Bundle
import android.view.View
import android.widget.RatingBar
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import com.google.android.material.bottomsheet.BottomSheetDialog
import com.google.android.material.button.MaterialButton
import com.google.android.material.textfield.TextInputEditText
import com.google.firebase.firestore.FirebaseFirestore
import com.maha.zeedonutz.Adapter.CustomerOrderAdapter
import com.maha.zeedonutz.Model.FeedbackModel
import com.maha.zeedonutz.Model.OrderModel
import com.maha.zeedonutz.R
import com.maha.zeedonutz.databinding.ActivityOrderHistoryBinding
import com.maha.zeedonutz.repository.FeedbackRepository
import com.maha.zeedonutz.repository.OrderRepository
import com.maha.zeedonutz.sharedpref.SharedPrefManager
import java.util.UUID

class OrderHistoryActivity : AppCompatActivity() {
    private lateinit var binding: ActivityOrderHistoryBinding
    private lateinit var sharedPref: SharedPrefManager
    private val orderRepo = OrderRepository()
    private val feedbackRepo = FeedbackRepository()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityOrderHistoryBinding.inflate(layoutInflater)
        setContentView(binding.root)

        sharedPref = SharedPrefManager(this)

        binding.btnBack.setOnClickListener { finish() }

        fetchMyOrders()
    }

    private fun fetchMyOrders() {
        val userId = sharedPref.getUserId() ?: return

        binding.progressBar.visibility = View.VISIBLE

        orderRepo.getCustomerOrders(userId) { isSuccess, list, errorMsg ->
            binding.progressBar.visibility = View.GONE

            if (isSuccess && list != null) {
                if (list.isEmpty()) {
                    binding.tvEmpty.visibility = View.VISIBLE
                } else {
                    val adapter = CustomerOrderAdapter(list) { order ->
                        // 🔴 Professional Logic: Only rate Delivered & Unreviewed orders!
                        if (order.status != "Delivered") {
                            Toast.makeText(this, "You can review this order after it's delivered!", Toast.LENGTH_SHORT).show()
                        } else if (order.isReviewed) {
                            Toast.makeText(this, "You have already reviewed this order.", Toast.LENGTH_SHORT).show()
                        } else {
                            showFeedbackDialog(order)
                        }
                    }
                    binding.rvOrders.layoutManager = LinearLayoutManager(this)
                    binding.rvOrders.adapter = adapter
                }
            } else {
                Toast.makeText(this, "Error: $errorMsg", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun showFeedbackDialog(order: OrderModel) {
        val dialogView = layoutInflater.inflate(R.layout.dialog_leave_feedback, null)
        val dialog = BottomSheetDialog(this)
        dialog.setContentView(dialogView)

        val ratingBar = dialogView.findViewById<RatingBar>(R.id.ratingBar)
        val etReview = dialogView.findViewById<TextInputEditText>(R.id.etReview)
        val btnSubmit = dialogView.findViewById<MaterialButton>(R.id.btnSubmitFeedback)

        btnSubmit?.setOnClickListener {
            val rating = ratingBar?.rating ?: 5f
            val reviewText = etReview?.text.toString().trim()
            val userId = sharedPref.getUserId() ?: return@setOnClickListener

            if (rating == 0f) {
                Toast.makeText(this, "Please select a star rating", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            btnSubmit.isEnabled = false
            btnSubmit.text = "Submitting..."

            FirebaseFirestore.getInstance().collection("Users").document(userId).get()
                .addOnSuccessListener { userDoc ->
                    val actualName = userDoc.getString("name") ?: "Customer"

                    val feedback = FeedbackModel(
                        feedbackId = "fb_${UUID.randomUUID()}",
                        orderId = order.orderId,
                        userId = userId,
                        userName = actualName,
                        rating = rating,
                        comment = reviewText
                    )

                    feedbackRepo.addFeedback(feedback) { success, error ->
                        if (success) {
                            // 🔴 CRITICAL: Mark the order as reviewed in the database so they can't spam it!
                            orderRepo.markOrderAsReviewed(order.orderId) { markedSuccess, _ ->
                                if (markedSuccess) {
                                    Toast.makeText(this@OrderHistoryActivity, "Thank you for your feedback! ⭐", Toast.LENGTH_SHORT).show()
                                    dialog.dismiss()

                                    // Refresh the list so the "Leave Feedback" button hides/updates visually
                                    fetchMyOrders()
                                }
                            }
                        } else {
                            btnSubmit.isEnabled = true
                            btnSubmit.text = "Submit Feedback"
                            Toast.makeText(this@OrderHistoryActivity, "Error: $error", Toast.LENGTH_SHORT).show()
                        }
                    }
                }
        }

        dialog.show()
    }
}
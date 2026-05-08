package com.maha.zeedonutz.util

import android.os.Bundle
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.maha.zeedonutz.R

import android.content.Intent

import com.maha.zeedonutz.databinding.ActivityOrderConfirmationBinding

import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
class OrderConfirmationActivity : AppCompatActivity() {

    private lateinit var binding: ActivityOrderConfirmationBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityOrderConfirmationBinding.inflate(layoutInflater)
        setContentView(binding.root)

        val orderId = intent.getStringExtra("ORDER_ID") ?: "UNKNOWN"
        val totalAmount = intent.getDoubleExtra("TOTAL_AMOUNT", 0.0)
        val email = intent.getStringExtra("CUSTOMER_EMAIL") ?: ""

        binding.tvOrderId.text = "Order ID: #$orderId"
        binding.tvTotalPaid.text = "Total Amount: Rs. $totalAmount"

        if (email.isNotEmpty()) {
            binding.tvEmailNote.text = "An order confirmation has been sent to $email with your receipt."

            // ✅ Send the email silently in a background thread!
            lifecycleScope.launch(Dispatchers.IO) {
                EmailSender.sendOrderConfirmation(email, orderId, totalAmount)
            }
        }

        binding.btnBackToHome.setOnClickListener {
            val intent = Intent(this, CustomerHomeActivity::class.java)
            intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
            startActivity(intent)
            finish()
        }
    }
}
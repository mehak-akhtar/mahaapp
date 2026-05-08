package com.maha.zeedonutz.util

import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.maha.zeedonutz.Model.OrderModel
import com.maha.zeedonutz.databinding.ActivityCheckoutBinding
import com.maha.zeedonutz.repository.CartRepository
import com.maha.zeedonutz.repository.OrderRepository
import com.maha.zeedonutz.repository.UserRepository
import com.maha.zeedonutz.sharedpref.SharedPrefManager

class CheckoutActivity : AppCompatActivity() {
    private lateinit var binding: ActivityCheckoutBinding
    private lateinit var sharedPref: SharedPrefManager

    private val cartRepo = CartRepository()
    private val orderRepo = OrderRepository()
    private val userRepo = UserRepository()

    private var totalAmount = 0.0

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityCheckoutBinding.inflate(layoutInflater)
        setContentView(binding.root)

        sharedPref = SharedPrefManager(this)

        totalAmount = intent.getDoubleExtra("TOTAL_AMOUNT", 0.0)
        binding.tvSubtotal.text = String.format("Rs. %.2f", totalAmount)

        binding.btnBack.setOnClickListener { finish() }

        binding.cardAddress.setOnClickListener {
            startActivity(Intent(this, CheckoutMapActivity::class.java))
        }

        binding.btnConfirmOrder.setOnClickListener {
            placeOrder()
        }

        autoFillUserDetails()
    }

    override fun onResume() {
        super.onResume()
        val exactAddress = sharedPref.getExactAddress()
        if (exactAddress.isNotEmpty()) {
            binding.tvAddressSubtitle.text = exactAddress
            binding.tvAddressSubtitle.setTextColor(resources.getColor(android.R.color.black, null))
        }
    }

    private fun autoFillUserDetails() {
        val userId = sharedPref.getUserId() ?: return

        userRepo.getUserProfile(userId) { isSuccess, data ->
            if (isSuccess && data != null) {
                binding.etName.setText(data["name"]?.toString() ?: "")
                binding.etPhone.setText(data["phone"]?.toString() ?: "")
                binding.etEmail.setText(data["email"]?.toString() ?: "")
            }
        }
    }

    private fun placeOrder() {
        val name = binding.etName.text.toString().trim()
        val phone = binding.etPhone.text.toString().trim()
        val email = binding.etEmail.text.toString().trim()
        val instructions = binding.etInstructions.text.toString().trim()

        val finalAddress = sharedPref.getExactAddress()
        val userId = sharedPref.getUserId() ?: return

        if (name.isEmpty() || phone.isEmpty() || email.isEmpty()) {
            Toast.makeText(this, "Please fill in your personal details", Toast.LENGTH_SHORT).show()
            return
        }

        if (phone.length != 11) {
            Toast.makeText(this, "Phone number must be exactly 11 digits", Toast.LENGTH_LONG).show()
            binding.etPhone.error = "Enter 11 digits"
            binding.etPhone.requestFocus()
            return
        } else {
            binding.etPhone.error = null
        }

        if (finalAddress.isEmpty()) {
            Toast.makeText(this, "Please tap to select a delivery address", Toast.LENGTH_SHORT).show()
            return
        }

        binding.btnConfirmOrder.isEnabled = false
        binding.btnConfirmOrder.text = "Processing..."

        cartRepo.getCartItems(userId) { isSuccess, cartItems, _ ->
            if (isSuccess && cartItems != null && cartItems.isNotEmpty()) {

                // ✅ FIXED: Include the items in the OrderModel
                val order = OrderModel(
                    userId = userId,
                    customerName = name,
                    customerPhone = phone,
                    customerEmail = email,
                    deliveryAddress = finalAddress,
                    instructions = instructions,
                    totalAmount = totalAmount,
                    status = "Pending",
                    items = cartItems   // <-- This was missing!
                )

                orderRepo.placeOrder(order, cartItems) { orderSuccess, orderId ->
                    if (orderSuccess) {
                        val intent = Intent(this, OrderConfirmationActivity::class.java)
                        intent.putExtra("ORDER_ID", orderId ?: "ID_PENDING")
                        intent.putExtra("CUSTOMER_EMAIL", email)
                        intent.putExtra("TOTAL_AMOUNT", totalAmount)
                        startActivity(intent)
                        finish()
                    } else {
                        binding.btnConfirmOrder.isEnabled = true
                        binding.btnConfirmOrder.text = "Confirm Order"
                        Toast.makeText(this, "Order failed to place", Toast.LENGTH_SHORT).show()
                    }
                }
            } else {
                binding.btnConfirmOrder.isEnabled = true
                binding.btnConfirmOrder.text = "Confirm Order"
                Toast.makeText(this, "Cart is empty!", Toast.LENGTH_SHORT).show()
            }
        }
    }
}
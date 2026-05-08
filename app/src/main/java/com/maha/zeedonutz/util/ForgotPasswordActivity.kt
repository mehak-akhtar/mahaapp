package com.maha.zeedonutz.util

import android.os.Bundle
import android.util.Patterns
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.google.firebase.auth.FirebaseAuth
import com.maha.zeedonutz.databinding.ActivityForgotPasswordBinding

class ForgotPasswordActivity : AppCompatActivity() {

    private lateinit var binding: ActivityForgotPasswordBinding
    private val auth = FirebaseAuth.getInstance()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityForgotPasswordBinding.inflate(layoutInflater)
        setContentView(binding.root)

        // Handle Back Button
        binding.btnBack.setOnClickListener {
            finish() // Closes this screen and goes back to Login
        }

        // Handle Reset Button Click
        binding.btnResetPassword.setOnClickListener {
            val email = binding.etResetEmail.text.toString().trim()

            // 1. Professional Validation
            if (email.isEmpty()) {
                binding.tilEmail.error = "Email is required"
                binding.etResetEmail.requestFocus()
                return@setOnClickListener
            }

            if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
                binding.tilEmail.error = "Please enter a valid email format"
                binding.etResetEmail.requestFocus()
                return@setOnClickListener
            }

            // Clear errors
            binding.tilEmail.error = null

            // 2. UI Loading State
            binding.btnResetPassword.isEnabled = false
            binding.btnResetPassword.text = "Sending Link..."

            // 3. Send Firebase Reset Email
            auth.sendPasswordResetEmail(email)
                .addOnCompleteListener { task ->
                    // Reset Button UI
                    binding.btnResetPassword.isEnabled = true
                    binding.btnResetPassword.text = "Send Reset Link"

                    if (task.isSuccessful) {
                        Toast.makeText(
                            this,
                            "Success! Check your email to reset your password.",
                            Toast.LENGTH_LONG
                        ).show()
                        finish() // Send them back to Login screen automatically
                    } else {
                        Toast.makeText(
                            this,
                            "Failed: ${task.exception?.message}",
                            Toast.LENGTH_LONG
                        ).show()
                    }
                }
        }
    }
}
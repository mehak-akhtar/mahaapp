package com.maha.zeedonutz.util

import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.google.firebase.auth.FirebaseAuth
import com.maha.zeedonutz.databinding.ActivitySignUpBinding
import com.maha.zeedonutz.repository.AuthRepository
import com.maha.zeedonutz.sharedpref.SharedPrefManager

class SignUpActivity : AppCompatActivity() {
    private lateinit var binding: ActivitySignUpBinding
    private val repo = AuthRepository()
    private lateinit var sharedPref: SharedPrefManager

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivitySignUpBinding.inflate(layoutInflater)
        setContentView(binding.root)

        sharedPref = SharedPrefManager(this)

        binding.btnSignUp.setOnClickListener {
            val name = binding.etName.text.toString().trim()
            val email = binding.etEmail.text.toString().trim()
            val pass = binding.etPassword.text.toString().trim()
            val confirmPass = binding.etConfirmPassword.text.toString().trim()

            // Validations
            if (name.isEmpty() || email.isEmpty() || pass.isEmpty() || confirmPass.isEmpty()) {
                Toast.makeText(this, "Please fill all fields", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            if (pass.length < 6) {
                Toast.makeText(this, "Password must be at least 6 characters", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            if (pass != confirmPass) {
                Toast.makeText(this, "Passwords do not match", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            // UI Loading state
            binding.btnSignUp.isEnabled = false
            binding.btnSignUp.text = "Creating Account..."

            repo.signUpUser(name, email, pass) { isSuccess, errorMsg ->
                binding.btnSignUp.isEnabled = true
                binding.btnSignUp.text = "Sign Up"

                if (isSuccess) {
                    Toast.makeText(this, "Account Created! Please log in.", Toast.LENGTH_LONG).show()

                    // ✅ FIXED: Sign them out and clear memory so they don't get trapped
                    FirebaseAuth.getInstance().signOut()
                    sharedPref.clearSession()

                    // ✅ FIXED: Route them to Login Activity to verify their true role
                    startActivity(Intent(this, LoginActivity::class.java))
                    finishAffinity() // Clears the back stack
                } else {
                    Toast.makeText(this, errorMsg ?: "Sign Up failed", Toast.LENGTH_SHORT).show()
                }
            }
        }

        // Navigate back to Login
        binding.tvLogin.setOnClickListener {
            finish()
        }
    }
}
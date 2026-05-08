package com.maha.zeedonutz.util

import android.content.Intent
import android.os.Bundle
import android.os.CountDownTimer
import android.text.Editable
import android.text.InputType
import android.text.TextWatcher
import android.view.LayoutInflater
import android.view.View
import android.widget.EditText
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.google.android.material.bottomsheet.BottomSheetDialog
import com.google.android.material.button.MaterialButton
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.textfield.TextInputEditText
import com.google.android.material.textfield.TextInputLayout
import com.google.android.material.textview.MaterialTextView
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.maha.zeedonutz.R
import com.maha.zeedonutz.databinding.ActivityLoginBinding
import com.maha.zeedonutz.sharedpref.SharedPrefManager
import kotlinx.coroutines.launch

class LoginActivity : AppCompatActivity() {

    private lateinit var binding: ActivityLoginBinding
    private lateinit var sharedPref: SharedPrefManager
    private val db = FirebaseFirestore.getInstance()

    private var generatedOtp: String = ""
    private var countdownTimer: CountDownTimer? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityLoginBinding.inflate(layoutInflater)
        setContentView(binding.root)

        sharedPref = SharedPrefManager(this)

        // Forgot Password Click
        binding.tvForgotPassword.setOnClickListener {
            startActivity(Intent(this, ForgotPasswordActivity::class.java))
        }

        // Sign Up Click
        binding.tvSignUp.setOnClickListener {
            startActivity(Intent(this, SignUpActivity::class.java))
        }

        // Passwordless Login Click
        binding.btnLogin.setOnClickListener {
            val email = binding.etEmail.text.toString().trim()

            if (email.isEmpty()) {
                Toast.makeText(this, "Please enter your email", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            binding.btnLogin.isEnabled = false
            binding.btnLogin.text = "Checking Email..."

            // Verify if email exists in Firestore
            db.collection("Users").whereEqualTo("email", email).get()
                .addOnSuccessListener { documents ->
                    binding.btnLogin.isEnabled = true
                    binding.btnLogin.text = "Login"

                    if (documents.isEmpty) {
                        Toast.makeText(this, "Account not found. Please Sign Up.", Toast.LENGTH_LONG).show()
                    } else {
                        // Email exists! Get their details and show OTP sheet
                        val userDoc = documents.documents[0]
                        val userId = userDoc.id // The unique Firestore ID

                        // We no longer rely on the database role here! We will check the email strictly.
                        showOtpBottomSheet(email, userId)
                    }
                }
                .addOnFailureListener { e ->
                    binding.btnLogin.isEnabled = true
                    binding.btnLogin.text = "Login"
                    Toast.makeText(this, "Error: ${e.message}", Toast.LENGTH_SHORT).show()
                }
        }
    }

    private fun showOtpBottomSheet(email: String, userId: String) {
        val bottomSheetDialog = BottomSheetDialog(this)

        // Inflate the view
        val view: View = LayoutInflater.from(this).inflate(R.layout.dialog_verify_otp, null)
        bottomSheetDialog.setContentView(view)

        // Find Views
        val tvSubtitle = view.findViewById<MaterialTextView>(R.id.tvOtpSubtitle)!!
        val btnConfirm = view.findViewById<MaterialButton>(R.id.btnConfirmOtp)!!
        val tvTimer = view.findViewById<MaterialTextView>(R.id.tvTimer)!!

        // Find all 6 OTP boxes
        val otpBoxes = listOf(
            view.findViewById<EditText>(R.id.otp1)!!,
            view.findViewById<EditText>(R.id.otp2)!!,
            view.findViewById<EditText>(R.id.otp3)!!,
            view.findViewById<EditText>(R.id.otp4)!!,
            view.findViewById<EditText>(R.id.otp5)!!,
            view.findViewById<EditText>(R.id.otp6)!!
        )

        // Auto-advance cursor to the next box when typing
        for (i in otpBoxes.indices) {
            otpBoxes[i].addTextChangedListener(object : TextWatcher {
                override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
                override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}

                override fun afterTextChanged(s: Editable?) {
                    if (s?.length == 1 && i < otpBoxes.size - 1) {
                        otpBoxes[i + 1].requestFocus() // Jump to next box
                    } else if (s?.length == 0 && i > 0) {
                        otpBoxes[i - 1].requestFocus() // Go back if deleted
                    }
                }
            })
        }

        tvSubtitle.text = "We've sent an OTP to your email\n$email"

        // Send the OTP via Email and start the timer
        sendOtpToEmail(email, btnConfirm)
        startTimer(tvTimer, email, btnConfirm)

        // Confirm Button Click
        btnConfirm.setOnClickListener {
            // Combine the 6 boxes into one string
            val enteredOtp = otpBoxes.joinToString("") { it.text.toString() }

            if (enteredOtp.length < 6) {
                Toast.makeText(this, "Please enter all 6 digits", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            if (enteredOtp == generatedOtp) {
                // OTP is correct! Complete the login and pass the exact email typed
                countdownTimer?.cancel()
                bottomSheetDialog.dismiss()
                completeLoginFlow(email, userId)
            } else {
                Toast.makeText(this, "Invalid OTP! Please try again.", Toast.LENGTH_SHORT).show()
            }
        }

        bottomSheetDialog.setOnDismissListener {
            countdownTimer?.cancel()
        }

        bottomSheetDialog.show()
    }

    private fun sendOtpToEmail(email: String, btnConfirm: MaterialButton) {
        // Generate a secure random 6-digit OTP
        generatedOtp = (100000..999999).random().toString()

        btnConfirm.isEnabled = false
        Toast.makeText(this, "Sending OTP to email...", Toast.LENGTH_SHORT).show()

        lifecycleScope.launch {
            val success = EmailSender.sendOtpEmail(email, generatedOtp)
            if (success) {
                Toast.makeText(this@LoginActivity, "OTP sent successfully! Check your inbox.", Toast.LENGTH_LONG).show()
                btnConfirm.isEnabled = true
            } else {
                Toast.makeText(this@LoginActivity, "Failed to send email. Check your internet connection.", Toast.LENGTH_LONG).show()
            }
        }
    }

    private fun startTimer(tvTimer: MaterialTextView, email: String, btnConfirm: MaterialButton) {
        countdownTimer?.cancel()

        countdownTimer = object : CountDownTimer(60000, 1000) {
            override fun onTick(millisUntilFinished: Long) {
                val seconds = millisUntilFinished / 1000
                tvTimer.text = "Resend OTP in $seconds sec(s)"
                tvTimer.isEnabled = false
            }

            override fun onFinish() {
                tvTimer.text = "Resend OTP"
                tvTimer.isEnabled = true
                tvTimer.setOnClickListener {
                    sendOtpToEmail(email, btnConfirm)
                    startTimer(tvTimer, email, btnConfirm) // Restart the timer
                }
            }
        }.start()
    }

    private fun completeLoginFlow(email: String, userId: String) {
        // 1. Check if the typed email is exactly the Admin email (ignoring case)
        val isAdminEmail = email.equals("Zeedonutz9@gmail.com", ignoreCase = true)

        // 2. Force the role based ONLY on the email address
        val finalRole = if (isAdminEmail) "admin" else "customer"

        // Save the session with the forced role
        sharedPref.saveUserSession(userId, finalRole)

        // 3. Route them based on the strict email check
        if (finalRole == "admin") {
            showAdminPinDialog()
        } else {
            routeToCustomerHome()
        }
    }

    private fun showAdminPinDialog() {
        val input = TextInputEditText(this).apply {
            inputType = InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_VARIATION_PASSWORD
            hint = "Enter 4-digit PIN"
        }
        val layout = TextInputLayout(this).apply {
            setPadding(48, 24, 48, 0)
            addView(input)
        }

        MaterialAlertDialogBuilder(this)
            .setTitle("Admin Security Check")
            .setMessage("Please enter the Admin PIN to continue.")
            .setView(layout)
            .setCancelable(false)
            .setPositiveButton("Verify") { _, _ ->
                if (input.text.toString() == "0000") {
                    Toast.makeText(this, "Admin Verified", Toast.LENGTH_SHORT).show()
                    routeToAdminDashboard()
                } else {
                    Toast.makeText(this, "Incorrect PIN", Toast.LENGTH_SHORT).show()
                    sharedPref.clearSession()
                }
            }
            .setNegativeButton("Cancel") { dialog, _ ->
                sharedPref.clearSession()
                dialog.dismiss()
            }
            .show()
    }

    private fun routeToCustomerHome() {
        Toast.makeText(this, "Welcome to ZEE Donutz!", Toast.LENGTH_SHORT).show()
        startActivity(Intent(this, CustomerHomeActivity::class.java))
        finish()
    }

    private fun routeToAdminDashboard() {
        startActivity(Intent(this, AdminDashboardActivity::class.java))
        finish()
    }
}
package com.maha.zeedonutz.repository

import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore

class AuthRepository {
    private val auth = FirebaseAuth.getInstance()
    private val db = FirebaseFirestore.getInstance()

    // Login user and fetch their role
    fun loginUser(email: String, pass: String, onResult: (Boolean, String?, String?) -> Unit) {
        auth.signInWithEmailAndPassword(email, pass)
            .addOnCompleteListener { task ->
                if (task.isSuccessful) {
                    val userId = auth.currentUser?.uid
                    if (userId != null) {
                        checkUserRole(userId, onResult)
                    } else {
                        onResult(false, "User ID not found", null)
                    }
                } else {
                    onResult(false, task.exception?.message, null)
                }
            }
    }

    // Create new user and save to Firestore
    fun signUpUser(name: String, email: String, pass: String, onResult: (Boolean, String?) -> Unit) {
        auth.createUserWithEmailAndPassword(email, pass)
            .addOnCompleteListener { task ->
                if (task.isSuccessful) {
                    val userId = auth.currentUser?.uid
                    if (userId != null) {

                        // ✅ FIXED: Magic check for Admin Email!
                        val assignedRole = if (email.lowercase() == "admin@zeedonutzzz.com") "admin" else "customer"

                        // Prepare user data
                        val userMap = hashMapOf(
                            "name" to name,
                            "email" to email,
                            "role" to assignedRole, // ✅ FIXED: Uses the assigned role instead of hardcoding "customer"
                            "profileImageUrl" to "", // Will be updated later via Supabase
                            "phone" to "",
                            "address" to ""
                        )

                        // Save to Firestore
                        db.collection("Users").document(userId).set(userMap)
                            .addOnSuccessListener {
                                onResult(true, null)
                            }
                            .addOnFailureListener { e ->
                                onResult(false, e.message)
                            }
                    }
                } else {
                    onResult(false, task.exception?.message)
                }
            }
    }

    // Securely check the role in Firestore
    private fun checkUserRole(userId: String, onResult: (Boolean, String?, String?) -> Unit) {
        db.collection("Users").document(userId).get()
            .addOnSuccessListener { document ->
                if (document.exists()) {
                    val role = document.getString("role") ?: "customer"
                    onResult(true, null, role)
                } else {
                    // If user document doesn't exist, default to customer
                    onResult(true, null, "customer")
                }
            }
            .addOnFailureListener { e ->
                onResult(false, e.message, null)
            }
    }
}
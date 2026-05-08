package com.maha.zeedonutz.repository



import com.google.firebase.firestore.FirebaseFirestore

class UserRepository {
    private val db = FirebaseFirestore.getInstance()

    // Fetch user details from Firestore
    fun getUserProfile(userId: String, onResult: (Boolean, Map<String, Any>?) -> Unit) {
        db.collection("Users").document(userId).get()
            .addOnSuccessListener { document ->
                if (document.exists()) {
                    onResult(true, document.data)
                } else {
                    onResult(false, null)
                }
            }
            .addOnFailureListener { onResult(false, null) }
    }

    // Update user details in Firestore
    fun updateUserProfile(userId: String, data: Map<String, Any>, onResult: (Boolean, String?) -> Unit) {
        db.collection("Users").document(userId).update(data)
            .addOnSuccessListener { onResult(true, null) }
            .addOnFailureListener { e -> onResult(false, e.message) }
    }
}
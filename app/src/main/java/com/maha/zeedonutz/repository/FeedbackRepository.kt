package com.maha.zeedonutz.repository

import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import com.maha.zeedonutz.Model.FeedbackModel

class FeedbackRepository {
    private val db = FirebaseFirestore.getInstance()

    // Customer adds feedback
    fun addFeedback(feedback: FeedbackModel, onResult: (Boolean, String?) -> Unit) {
        // ✅ FIXED: Changed feedback.id to feedback.feedbackId
        // ✅ FIXED: Changed "Feedback" to "Feedbacks" to match the Activity
        db.collection("Feedbacks").document(feedback.feedbackId)
            .set(feedback)
            .addOnSuccessListener { onResult(true, null) }
            .addOnFailureListener { e -> onResult(false, e.message) }
    }

    // Admin views all feedback
    fun getAllFeedback(onResult: (Boolean, List<FeedbackModel>?, String?) -> Unit) {
        // ✅ FIXED: Changed "Feedback" to "Feedbacks"
        db.collection("Feedbacks")
            .orderBy("timestamp", Query.Direction.DESCENDING)
            .get()
            .addOnSuccessListener { result ->
                val list = mutableListOf<FeedbackModel>()
                for (doc in result) {
                    list.add(doc.toObject(FeedbackModel::class.java))
                }
                onResult(true, list, null)
            }
            .addOnFailureListener { e ->
                onResult(false, null, e.message)
            }
    }
}
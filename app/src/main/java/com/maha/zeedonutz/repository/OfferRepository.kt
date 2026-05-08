package com.maha.zeedonutz.repository

import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.QuerySnapshot
import com.maha.zeedonutz.Model.OfferModel

class OfferRepository {

    private val db = FirebaseFirestore.getInstance()

    /**
     * Get all active (not expired) offers – used for the banner.
     */
    fun getAllActiveOffers(onResult: (List<OfferModel>) -> Unit) {
        val now = System.currentTimeMillis()
        db.collection("Offers")
            .whereEqualTo("offerActive", true)
            .get()
            .addOnSuccessListener { snap ->
                val active = snap.documents.mapNotNull { it.toObject(OfferModel::class.java) }
                    .filter { it.endTime > now }
                onResult(active)
            }
            .addOnFailureListener {
                onResult(emptyList())
            }
    }

    /**
     * Get the first active offer (single or combo) that applies to a given product.
     * Checks both single productId field and productIds array.
     */
    fun getOfferForProduct(productId: String, onResult: (OfferModel?) -> Unit) {
        val now = System.currentTimeMillis()

        // Query 1: single product offers (old field)
        val singleQuery = db.collection("Offers")
            .whereEqualTo("offerActive", true)
            .whereEqualTo("productId", productId)

        // Query 2: combo offers where productIds array contains this productId
        val comboQuery = db.collection("Offers")
            .whereEqualTo("offerActive", true)
            .whereArrayContains("productIds", productId)

        // Combine both queries
        com.google.android.gms.tasks.Tasks.whenAllSuccess<QuerySnapshot>(
            singleQuery.get(),
            comboQuery.get()
        ).addOnSuccessListener { snapshots ->
            val allOffers = mutableListOf<OfferModel>()
            snapshots.forEach { snapshot ->
                allOffers.addAll(snapshot.documents.mapNotNull { it.toObject(OfferModel::class.java) })
            }
            val validOffer = allOffers.firstOrNull { it.endTime > now }
            onResult(validOffer)
        }.addOnFailureListener {
            onResult(null)
        }
    }

    /**
     * Get all offers (active or expired) – for admin management.
     */
    fun getAllOffers(onResult: (List<OfferModel>) -> Unit) {
        db.collection("Offers")
            .get()
            .addOnSuccessListener { snap ->
                val list = snap.documents.mapNotNull { it.toObject(OfferModel::class.java) }
                onResult(list)
            }
            .addOnFailureListener {
                onResult(emptyList())
            }
    }

    /**
     * Mark an offer as ended (set active = false).
     */
    fun endSpecificOffer(offerId: String, onResult: (Boolean, String?) -> Unit) {
        db.collection("Offers").document(offerId)
            .update("offerActive", false)
            .addOnSuccessListener { onResult(true, null) }
            .addOnFailureListener { e -> onResult(false, e.message) }
    }

    /**
     * Permanently delete an offer from Firestore.
     */
    fun deleteSpecificOffer(offerId: String, onResult: (Boolean, String?) -> Unit) {
        db.collection("Offers").document(offerId)
            .delete()
            .addOnSuccessListener { onResult(true, null) }
            .addOnFailureListener { e -> onResult(false, e.message) }
    }
}
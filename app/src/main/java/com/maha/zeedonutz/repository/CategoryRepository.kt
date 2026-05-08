package com.maha.zeedonutz.repository

import com.google.firebase.firestore.FirebaseFirestore
import com.maha.zeedonutz.Model.CategoryModel

class CategoryRepository {
    private val db = FirebaseFirestore.getInstance()

    fun addCategory(category: CategoryModel, onResult: (Boolean, String?) -> Unit) {
        db.collection("Categories").document(category.id)
            .set(category)
            .addOnSuccessListener { onResult(true, null) }
            .addOnFailureListener { e -> onResult(false, e.message) }
    }

    fun getAllCategories(onResult: (Boolean, List<CategoryModel>?, String?) -> Unit) {
        db.collection("Categories")
            .get()
            .addOnSuccessListener { result ->
                val list = mutableListOf<CategoryModel>()
                for (doc in result) {
                    list.add(doc.toObject(CategoryModel::class.java))
                }
                onResult(true, list, null)
            }
            .addOnFailureListener { e -> onResult(false, null, e.message) }
    }

    // NEW: Update category (name + imageUrl)
    fun updateCategory(categoryId: String, data: Map<String, Any>, onResult: (Boolean, String?) -> Unit) {
        db.collection("Categories").document(categoryId)
            .update(data)
            .addOnSuccessListener { onResult(true, null) }
            .addOnFailureListener { e -> onResult(false, e.message) }
    }

    fun deleteCategory(categoryId: String, onResult: (Boolean, String?) -> Unit) {
        db.collection("Categories").document(categoryId)
            .delete()
            .addOnSuccessListener { onResult(true, null) }
            .addOnFailureListener { e -> onResult(false, e.message) }
    }
}
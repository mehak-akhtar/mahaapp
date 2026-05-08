package com.maha.zeedonutz.util

import android.net.Uri
import android.os.Bundle
import android.view.View
import android.widget.EditText
import android.widget.ImageView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import com.bumptech.glide.Glide
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.maha.zeedonutz.Adapter.AdminCategoryAdapter
import com.maha.zeedonutz.Model.CategoryModel
import com.maha.zeedonutz.R
import com.maha.zeedonutz.databinding.ActivityManageCategoriesBinding
import com.maha.zeedonutz.repository.CategoryRepository
import com.maha.zeedonutz.repository.SupabaseStorageManager
import kotlinx.coroutines.launch
import java.util.UUID

class ManageCategoriesActivity : AppCompatActivity() {
    private lateinit var binding: ActivityManageCategoriesBinding
    private val categoryRepo = CategoryRepository()
    private lateinit var supabaseManager: SupabaseStorageManager

    private var categoryImageUri: Uri? = null
    private var dialogImageView: ImageView? = null
    private var dialogCameraIcon: ImageView? = null
    private var currentEditCategory: CategoryModel? = null

    private val pickImageLauncher =
        registerForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
            if (uri != null) {
                categoryImageUri = uri
                dialogImageView?.let {
                    Glide.with(this).load(uri).into(it)
                }
                dialogCameraIcon?.visibility = View.GONE
            }
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityManageCategoriesBinding.inflate(layoutInflater)
        setContentView(binding.root)

        supabaseManager = SupabaseStorageManager(this)

        binding.btnBack.setOnClickListener { finish() }

        binding.fabAddCategory.setOnClickListener {
            currentEditCategory = null
            categoryImageUri = null
            showCategoryDialog(null)
        }

        fetchCategories()
    }

    private fun fetchCategories() {
        categoryRepo.getAllCategories { isSuccess, list, errorMsg ->
            if (isSuccess && list != null) {
                val adapter = AdminCategoryAdapter(
                    categoryList = list,
                    onEditClick = { category -> showCategoryDialog(category) },
                    onDeleteClick = { category -> deleteCategory(category) }
                )
                binding.rvCategories.layoutManager = LinearLayoutManager(this)
                binding.rvCategories.adapter = adapter
            } else {
                Toast.makeText(this, "Error: $errorMsg", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun showCategoryDialog(category: CategoryModel?) {
        currentEditCategory = category
        categoryImageUri = null

        val dialogView = layoutInflater.inflate(R.layout.dialog_add_category, null)
        dialogImageView = dialogView.findViewById(R.id.ivCategoryImage)
        dialogCameraIcon = dialogView.findViewById(R.id.ivCameraIcon)
        val etCategoryName = dialogView.findViewById<EditText>(R.id.etCategoryName)

        if (category != null) {
            etCategoryName.setText(category.name)
            if (category.imageUrl.isNotEmpty()) {
                Glide.with(this).load(category.imageUrl).into(dialogImageView!!)
                dialogCameraIcon?.visibility = View.GONE
            }
        }

        dialogView.findViewById<View>(R.id.cardImagePicker).setOnClickListener {
            pickImageLauncher.launch("image/*")
        }

        val dialogTitle = if (category == null) "Add New Category" else "Edit Category"
        val positiveButtonText = if (category == null) "Add" else "Update"

        MaterialAlertDialogBuilder(this)
            .setTitle(dialogTitle)
            .setView(dialogView)
            .setPositiveButton(positiveButtonText) { _, _ ->
                val categoryName = etCategoryName.text.toString().trim()
                if (categoryName.isNotEmpty()) {
                    if (category == null) {
                        uploadAndSaveCategory(categoryName, categoryImageUri)
                    } else {
                        updateCategory(category.id, categoryName, categoryImageUri)
                    }
                } else {
                    Toast.makeText(this, "Name cannot be empty", Toast.LENGTH_SHORT).show()
                }
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun uploadAndSaveCategory(name: String, imageUri: Uri?) {
        if (imageUri == null) {
            Toast.makeText(this, "Please select an image", Toast.LENGTH_SHORT).show()
            return
        }

        val progressDialog = MaterialAlertDialogBuilder(this)
            .setTitle("Uploading...")
            .setMessage("Please wait while the category is being added.")
            .setCancelable(false)
            .show()

        lifecycleScope.launch {
            // ✅ Fixed bucket name: "category_image" (singular) – matches your Supabase bucket
            val imageUrl = supabaseManager.uploadImage(imageUri, "category_image")
            if (imageUrl != null) {
                val newCategory = CategoryModel(
                    id = UUID.randomUUID().toString(),
                    name = name,
                    imageUrl = imageUrl
                )
                categoryRepo.addCategory(newCategory) { success, error ->
                    progressDialog.dismiss()
                    if (success) {
                        Toast.makeText(this@ManageCategoriesActivity, "Category Added!", Toast.LENGTH_SHORT).show()
                        fetchCategories()
                    } else {
                        Toast.makeText(this@ManageCategoriesActivity, "Error: $error", Toast.LENGTH_SHORT).show()
                    }
                }
            } else {
                progressDialog.dismiss()
                Toast.makeText(this@ManageCategoriesActivity, "Image upload failed", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun updateCategory(categoryId: String, newName: String, newImageUri: Uri?) {
        val progressDialog = MaterialAlertDialogBuilder(this)
            .setTitle("Updating...")
            .setMessage("Please wait")
            .setCancelable(false)
            .show()

        lifecycleScope.launch {
            var finalImageUrl = currentEditCategory?.imageUrl ?: ""

            if (newImageUri != null) {
                val uploadedUrl = supabaseManager.uploadImage(newImageUri, "category_image")
                if (uploadedUrl != null) {
                    finalImageUrl = uploadedUrl
                } else {
                    progressDialog.dismiss()
                    Toast.makeText(this@ManageCategoriesActivity, "Image upload failed", Toast.LENGTH_SHORT).show()
                    return@launch
                }
            }

            val updateData = mapOf("name" to newName, "imageUrl" to finalImageUrl)
            categoryRepo.updateCategory(categoryId, updateData) { success, error ->
                progressDialog.dismiss()
                if (success) {
                    Toast.makeText(this@ManageCategoriesActivity, "Category Updated!", Toast.LENGTH_SHORT).show()
                    fetchCategories()
                } else {
                    Toast.makeText(this@ManageCategoriesActivity, "Error: $error", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    private fun deleteCategory(category: CategoryModel) {
        MaterialAlertDialogBuilder(this)
            .setTitle("Delete Category")
            .setMessage("Are you sure you want to delete '${category.name}'?")
            .setPositiveButton("Delete") { _, _ ->
                categoryRepo.deleteCategory(category.id) { success, error ->
                    if (success) {
                        Toast.makeText(this, "Deleted successfully", Toast.LENGTH_SHORT).show()
                        fetchCategories()
                    } else {
                        Toast.makeText(this, "Error: $error", Toast.LENGTH_SHORT).show()
                    }
                }
            }
            .setNegativeButton("Cancel", null)
            .show()
    }
}
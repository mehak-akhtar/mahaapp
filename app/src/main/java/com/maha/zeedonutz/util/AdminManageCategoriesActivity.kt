package com.maha.zeedonutz.util

import android.app.AlertDialog
import android.net.Uri
import android.os.Bundle
import android.widget.Button
import android.widget.ImageView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import com.bumptech.glide.Glide
import com.google.android.material.textfield.TextInputEditText
import com.maha.zeedonutz.Adapter.AdminCategoryAdapter
import com.maha.zeedonutz.Model.CategoryModel
import com.maha.zeedonutz.R
import com.maha.zeedonutz.databinding.ActivityAdminManageCategoriesBinding
import com.maha.zeedonutz.repository.CategoryRepository
import com.maha.zeedonutz.repository.SupabaseStorageManager
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking

class AdminManageCategoriesActivity : AppCompatActivity() {

    private lateinit var binding: ActivityAdminManageCategoriesBinding
    private lateinit var categoryRepo: CategoryRepository
    private lateinit var supabaseManager: SupabaseStorageManager
    private lateinit var adapter: AdminCategoryAdapter
    private var categories = mutableListOf<CategoryModel>()

    // For edit dialog
    private var currentEditCategory: CategoryModel? = null
    private var selectedImageUri: Uri? = null
    private val pickImageLauncher = registerForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        selectedImageUri = uri
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityAdminManageCategoriesBinding.inflate(layoutInflater)
        setContentView(binding.root)

        categoryRepo = CategoryRepository()
        supabaseManager = SupabaseStorageManager(this)

        setupRecyclerView()
        loadCategories()

        binding.fabAddCategory.setOnClickListener {
            showAddEditDialog(null)
        }
        binding.btnBack.setOnClickListener { finish() }
    }

    private fun setupRecyclerView() {
        adapter = AdminCategoryAdapter(
            categoryList = categories,
            onEditClick = { category -> showAddEditDialog(category) },
            onDeleteClick = { category -> deleteCategory(category) }
        )
        binding.rvCategories.layoutManager = LinearLayoutManager(this)
        binding.rvCategories.adapter = adapter
    }

    private fun loadCategories() {
        binding.progressBar.visibility = android.view.View.VISIBLE
        categoryRepo.getAllCategories { isSuccess, list, errorMsg ->
            binding.progressBar.visibility = android.view.View.GONE
            if (isSuccess && list != null) {
                categories.clear()
                categories.addAll(list)
                adapter.updateList(categories)
                binding.tvEmpty.visibility = if (categories.isEmpty()) android.view.View.VISIBLE else android.view.View.GONE
            } else {
                Toast.makeText(this, "Error: $errorMsg", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun showAddEditDialog(category: CategoryModel?) {
        currentEditCategory = category
        selectedImageUri = null

        val dialogView = layoutInflater.inflate(R.layout.dialog_edit_category, null)
        val etName = dialogView.findViewById<TextInputEditText>(R.id.etCategoryName)
        val ivImage = dialogView.findViewById<ImageView>(R.id.ivCategoryImage)
        val btnPickImage = dialogView.findViewById<Button>(R.id.btnPickImage)

        if (category != null) {
            etName.setText(category.name)
            if (category.imageUrl.isNotEmpty()) {
                Glide.with(this).load(category.imageUrl).into(ivImage)
            }
        }

        btnPickImage.setOnClickListener {
            pickImageLauncher.launch("image/*")
            // Preview will be updated after selection in the launcher callback below
        }

        // Update image preview when image is picked
        registerForActivityResult(ActivityResultContracts.GetContent()) { uri ->
            if (uri != null) {
                selectedImageUri = uri
                ivImage.setImageURI(uri)
            }
        }

        val dialog = AlertDialog.Builder(this)
            .setTitle(if (category == null) "Add Category" else "Edit Category")
            .setView(dialogView)
            .setNegativeButton("Cancel", null)
            .setPositiveButton("Save", null)
            .create()

        dialog.setOnShowListener {
            val positiveButton = dialog.getButton(AlertDialog.BUTTON_POSITIVE)
            positiveButton.setOnClickListener {
                val name = etName.text.toString().trim()
                if (name.isEmpty()) {
                    etName.error = "Name required"
                    return@setOnClickListener
                }
                saveCategory(name, dialog)
            }
        }

        dialog.show()
    }

    private fun saveCategory(name: String, dialog: AlertDialog) {
        dialog.getButton(AlertDialog.BUTTON_POSITIVE).isEnabled = false
        val isEdit = currentEditCategory != null
        val categoryId = currentEditCategory?.id ?: ""

        lifecycleScope.launch {
            var finalImageUrl = currentEditCategory?.imageUrl ?: ""
            if (selectedImageUri != null) {
                val uploadedUrl = supabaseManager.uploadImage(selectedImageUri!!, "category_images")
                if (uploadedUrl != null) {
                    finalImageUrl = uploadedUrl
                } else {
                    Toast.makeText(this@AdminManageCategoriesActivity, "Image upload failed", Toast.LENGTH_SHORT).show()
                    dialog.getButton(AlertDialog.BUTTON_POSITIVE).isEnabled = true
                    return@launch
                }
            }

            if (isEdit) {
                categoryRepo.updateCategory(categoryId, mapOf("name" to name, "imageUrl" to finalImageUrl)) { success, msg ->
                    dialog.dismiss()
                    if (success) {
                        Toast.makeText(this@AdminManageCategoriesActivity, "Category updated", Toast.LENGTH_SHORT).show()
                        loadCategories()
                    } else {
                        Toast.makeText(this@AdminManageCategoriesActivity, "Error: $msg", Toast.LENGTH_SHORT).show()
                    }
                    dialog.getButton(AlertDialog.BUTTON_POSITIVE).isEnabled = true
                }
            } else {
                val newCategory = CategoryModel(
                    id = "",
                    name = name,
                    imageUrl = finalImageUrl
                )
                categoryRepo.addCategory(newCategory) { success, msg ->
                    dialog.dismiss()
                    if (success) {
                        Toast.makeText(this@AdminManageCategoriesActivity, "Category added", Toast.LENGTH_SHORT).show()
                        loadCategories()
                    } else {
                        Toast.makeText(this@AdminManageCategoriesActivity, "Error: $msg", Toast.LENGTH_SHORT).show()
                    }
                    dialog.getButton(AlertDialog.BUTTON_POSITIVE).isEnabled = true
                }
            }
        }
    }

    private fun deleteCategory(category: CategoryModel) {
        AlertDialog.Builder(this)
            .setTitle("Delete Category")
            .setMessage("Delete '${category.name}'?")
            .setPositiveButton("Delete") { _, _ ->
                categoryRepo.deleteCategory(category.id) { success, msg ->
                    if (success) {
                        Toast.makeText(this, "Deleted", Toast.LENGTH_SHORT).show()
                        loadCategories()
                    } else {
                        Toast.makeText(this, "Error: $msg", Toast.LENGTH_SHORT).show()
                    }
                }
            }
            .setNegativeButton("Cancel", null)
            .show()
    }
}
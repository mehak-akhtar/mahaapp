package com.maha.zeedonutz.util

import android.app.AlertDialog
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ArrayAdapter
import android.widget.AutoCompleteTextView
import android.widget.ImageView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import com.bumptech.glide.Glide
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.textfield.TextInputEditText
import com.google.firebase.firestore.FirebaseFirestore
import com.maha.zeedonutz.Adapter.AdminInventoryAdapter
import com.maha.zeedonutz.Model.CategoryModel
import com.maha.zeedonutz.Model.ProductModel
import com.maha.zeedonutz.R
import com.maha.zeedonutz.databinding.FragmentInventoryBinding
import com.maha.zeedonutz.repository.CategoryRepository
import com.maha.zeedonutz.repository.ProductRepository
import com.maha.zeedonutz.repository.SupabaseStorageManager
import kotlinx.coroutines.launch

class InventoryFragment : Fragment() {

    private var _binding: FragmentInventoryBinding? = null
    private val binding get() = _binding!!

    private val productRepo = ProductRepository()
    private val categoryRepo = CategoryRepository()
    private lateinit var supabaseManager: SupabaseStorageManager
    private val db = FirebaseFirestore.getInstance()

    private var currentEditProduct: ProductModel? = null
    private var selectedImageUri: Uri? = null
    private var categories: List<CategoryModel> = emptyList()

    // Single image picker launcher – declared at class level (correct)
    private val imagePickerLauncher = registerForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) {
            selectedImageUri = uri
            // Update the ImageView preview if the dialog is currently open
            currentDialogImageView?.let { imageView ->
                Glide.with(this).load(uri).into(imageView)
                currentDialogCameraIcon?.visibility = View.GONE
            }
        }
    }

    // References to the currently open dialog's views (to update preview)
    private var currentDialogImageView: ImageView? = null
    private var currentDialogCameraIcon: ImageView? = null

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?
    ): View {
        _binding = FragmentInventoryBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        supabaseManager = SupabaseStorageManager(requireContext())

        binding.fabAddProduct.setOnClickListener {
            startActivity(Intent(requireContext(), AddProductActivity::class.java))
        }

        fetchCategoriesAndProducts()
    }

    private fun fetchCategoriesAndProducts() {
        categoryRepo.getAllCategories { isSuccess, list, errorMsg ->
            if (isSuccess && list != null) {
                categories = list
                fetchInventory()
            } else {
                Toast.makeText(requireContext(), "Failed to load categories", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun fetchInventory() {
        binding.progressBar.visibility = View.VISIBLE
        productRepo.getAllProducts { isSuccess, list, errorMsg ->
            binding.progressBar.visibility = View.GONE
            if (isSuccess && list != null) {
                val adapter = AdminInventoryAdapter(
                    productList = list,
                    onStatusChange = { product, isAvailable ->
                        updateStatus(product.id, isAvailable)
                    },
                    onEditClick = { product -> showEditProductDialog(product) },
                    onDeleteClick = { product -> confirmDelete(product.id, product.name) }
                )
                binding.rvInventory.layoutManager = LinearLayoutManager(requireContext())
                binding.rvInventory.adapter = adapter
            } else {
                Toast.makeText(requireContext(), "Failed: $errorMsg", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun updateStatus(productId: String, isAvailable: Boolean) {
        val updates = mapOf<String, Any>("isAvailable" to isAvailable, "available" to isAvailable)
        db.collection("Products").document(productId)
            .update(updates)
            .addOnFailureListener { e ->
                Toast.makeText(requireContext(), "Error: ${e.message}", Toast.LENGTH_SHORT).show()
            }
    }

    private fun showEditProductDialog(product: ProductModel) {
        // Inflate the dialog layout
        val dialogView = layoutInflater.inflate(R.layout.dialog_edit_product, null)

        val etProductName = dialogView.findViewById<TextInputEditText>(R.id.etProductName)
        val etPrice = dialogView.findViewById<TextInputEditText>(R.id.etPrice)
        val etDescription = dialogView.findViewById<TextInputEditText>(R.id.etDescription)
        val actvCategory = dialogView.findViewById<AutoCompleteTextView>(R.id.actvCategory)
        val ivProductImage = dialogView.findViewById<ImageView>(R.id.ivProductImage)
        val ivCameraIcon = dialogView.findViewById<ImageView>(R.id.ivCameraIcon)
        val cardImagePicker = dialogView.findViewById<View>(R.id.cardImagePicker)

        // Save references for preview update
        currentDialogImageView = ivProductImage
        currentDialogCameraIcon = ivCameraIcon

        // Pre-fill fields
        etProductName.setText(product.name)
        etPrice.setText(product.price.toString())
        etDescription.setText(product.description)

        // Load current image
        if (product.imageUrl.isNotEmpty()) {
            Glide.with(this).load(product.imageUrl).into(ivProductImage)
        }

        // Setup category spinner
        if (categories.isNotEmpty()) {
            val categoryNames = categories.map { it.name }
            val adapter = ArrayAdapter(requireContext(), android.R.layout.simple_dropdown_item_1line, categoryNames)
            actvCategory.setAdapter(adapter)
            val currentCategory = categories.find { it.id == product.categoryId }?.name ?: ""
            actvCategory.setText(currentCategory, false)
        } else {
            actvCategory.setText("No categories loaded", false)
            actvCategory.isEnabled = false
        }

        // Image picker: use the class-level launcher
        cardImagePicker.setOnClickListener {
            imagePickerLauncher.launch("image/*")
        }

        val dialog = AlertDialog.Builder(requireContext())
            .setTitle("Edit Product")
            .setView(dialogView)
            .setPositiveButton("Save", null)
            .setNegativeButton("Cancel", null)
            .create()

        dialog.setOnShowListener {
            val positiveButton = dialog.getButton(AlertDialog.BUTTON_POSITIVE)
            positiveButton.setOnClickListener {
                val name = etProductName.text.toString().trim()
                val priceText = etPrice.text.toString().trim()
                val description = etDescription.text.toString().trim()
                val selectedCategoryName = actvCategory.text.toString()
                val selectedCategory = categories.find { it.name == selectedCategoryName }

                if (name.isEmpty() || priceText.isEmpty()) {
                    Toast.makeText(requireContext(), "Name and price required", Toast.LENGTH_SHORT).show()
                    return@setOnClickListener
                }
                if (selectedCategory == null && categories.isNotEmpty()) {
                    Toast.makeText(requireContext(), "Select a valid category", Toast.LENGTH_SHORT).show()
                    return@setOnClickListener
                }

                val price = priceText.toDoubleOrNull()
                if (price == null) {
                    Toast.makeText(requireContext(), "Invalid price", Toast.LENGTH_SHORT).show()
                    return@setOnClickListener
                }

                val finalCategoryId = selectedCategory?.id ?: categories.firstOrNull()?.id ?: ""
                currentEditProduct = product
                updateProduct(product.id, name, price, description, finalCategoryId, selectedImageUri, dialog)
            }
        }

        dialog.setOnDismissListener {
            // Clear references when dialog closes
            currentDialogImageView = null
            currentDialogCameraIcon = null
            selectedImageUri = null
        }

        dialog.show()
    }

    private fun updateProduct(
        productId: String,
        name: String,
        price: Double,
        description: String,
        categoryId: String,
        newImageUri: Uri?,
        dialog: AlertDialog
    ) {
        val progressDialog = MaterialAlertDialogBuilder(requireContext())
            .setTitle("Updating...")
            .setMessage("Please wait")
            .setCancelable(false)
            .show()

        lifecycleScope.launch {
            try {
                var finalImageUrl = currentEditProduct?.imageUrl ?: ""

                if (newImageUri != null) {
                    val uploadedUrl = supabaseManager.uploadImage(newImageUri, "product_images")
                    if (uploadedUrl != null) {
                        finalImageUrl = uploadedUrl
                    } else {
                        progressDialog.dismiss()
                        Toast.makeText(requireContext(), "Image upload failed", Toast.LENGTH_SHORT).show()
                        return@launch
                    }
                }

                val updates = mapOf(
                    "name" to name,
                    "price" to price,
                    "description" to description,
                    "categoryId" to categoryId,
                    "imageUrl" to finalImageUrl
                )

                productRepo.updateProduct(productId, updates) { success, error ->
                    progressDialog.dismiss()
                    if (success) {
                        Toast.makeText(requireContext(), "Product updated", Toast.LENGTH_SHORT).show()
                        dialog.dismiss()
                        fetchInventory()
                    } else {
                        Toast.makeText(requireContext(), "Error: $error", Toast.LENGTH_SHORT).show()
                    }
                }
            } catch (e: Exception) {
                progressDialog.dismiss()
                Toast.makeText(requireContext(), "Update failed: ${e.message}", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun confirmDelete(productId: String, productName: String) {
        MaterialAlertDialogBuilder(requireContext())
            .setTitle("Delete Product")
            .setMessage("Delete '$productName'?")
            .setPositiveButton("Delete") { _, _ ->
                binding.progressBar.visibility = View.VISIBLE
                productRepo.deleteProduct(productId) { success, errorMsg ->
                    if (success) {
                        Toast.makeText(requireContext(), "Product deleted", Toast.LENGTH_SHORT).show()
                        fetchInventory()
                    } else {
                        binding.progressBar.visibility = View.GONE
                        Toast.makeText(requireContext(), "Error: $errorMsg", Toast.LENGTH_SHORT).show()
                    }
                }
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    override fun onResume() {
        super.onResume()
        fetchCategoriesAndProducts()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
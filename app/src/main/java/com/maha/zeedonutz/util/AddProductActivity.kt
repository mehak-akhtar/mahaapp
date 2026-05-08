package com.maha.zeedonutz.util

import android.net.Uri
import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.bumptech.glide.Glide
import android.widget.ArrayAdapter
import android.widget.EditText
import android.widget.LinearLayout
import com.maha.zeedonutz.Model.ProductAddOn
import com.maha.zeedonutz.Model.ProductModel
import com.maha.zeedonutz.Model.ProductVariation
import com.maha.zeedonutz.R
import com.maha.zeedonutz.databinding.ActivityAddProductBinding
import com.maha.zeedonutz.repository.CategoryRepository
import com.maha.zeedonutz.repository.ProductRepository
import com.maha.zeedonutz.repository.SupabaseStorageManager
import kotlinx.coroutines.launch
import java.util.UUID

class AddProductActivity : AppCompatActivity() {

    private lateinit var binding: ActivityAddProductBinding
    private val productRepo = ProductRepository()
    private val categoryRepo = CategoryRepository()
    private lateinit var supabaseManager: SupabaseStorageManager

    private var imageUri: Uri? = null
    private var categoryMap = mutableMapOf<String, String>()

    // Image Picker
    private val pickImageLauncher =
        registerForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
            if (uri != null) {
                imageUri = uri

                // Show image
                binding.llUploadPrompt.visibility = View.GONE
                Glide.with(this).load(uri).into(binding.ivProductImage)
            }
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityAddProductBinding.inflate(layoutInflater)
        setContentView(binding.root)

        supabaseManager = SupabaseStorageManager(this)

        // Pick Image
        binding.cardImagePicker.setOnClickListener {
            pickImageLauncher.launch("image/*")
        }

        // Load Categories
        loadCategories()

        // Dynamic fields
        binding.btnAddVariation.setOnClickListener {
            addFieldRow(binding.llVariationsContainer)
        }

        binding.btnAddAddOn.setOnClickListener {
            addFieldRow(binding.llAddOnsContainer)
        }

        // Upload Product
        binding.btnUploadProduct.setOnClickListener {
            uploadAndSaveProduct()
        }
    }

    private fun loadCategories() {
        categoryRepo.getAllCategories { success, categories, error ->
            if (success && categories != null) {
                val categoryNames = categories.map { it.name }
                categories.forEach { categoryMap[it.name] = it.id }

                val adapter = ArrayAdapter(this, android.R.layout.simple_dropdown_item_1line, categoryNames)
                binding.etCategory.setAdapter(adapter)
            } else {
                Toast.makeText(this, "Failed to load categories: $error", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun addFieldRow(container: LinearLayout) {
        val view = layoutInflater.inflate(R.layout.item_dynamic_field, container, false)
        val btnRemove = view.findViewById<View>(R.id.btnRemove)

        btnRemove.setOnClickListener {
            container.removeView(view)
        }

        container.addView(view)
    }

    private fun uploadAndSaveProduct() {

        val name = binding.etProductName.text.toString().trim()
        val priceStr = binding.etProductPrice.text.toString().trim()
        val categoryName = binding.etCategory.text.toString().trim()
        val description = binding.etProductDesc.text.toString().trim()

        // Validation
        if (name.isEmpty() || priceStr.isEmpty() || categoryName.isEmpty()) {
            Toast.makeText(this, "Please fill all required fields", Toast.LENGTH_SHORT).show()
            return
        }

        val categoryId = categoryMap[categoryName] ?: categoryName

        if (imageUri == null) {
            Toast.makeText(this, "Please select an image", Toast.LENGTH_SHORT).show()
            return
        }

        val price = priceStr.toDoubleOrNull()
        if (price == null) {
            Toast.makeText(this, "Invalid price", Toast.LENGTH_SHORT).show()
            return
        }

        // Loading State
        binding.btnUploadProduct.isEnabled = false
        binding.btnUploadProduct.text = "Uploading..."

        val variations = mutableListOf<ProductVariation>()
        for (i in 0 until binding.llVariationsContainer.childCount) {
            val view = binding.llVariationsContainer.getChildAt(i)
            val vName = view.findViewById<EditText>(R.id.etName).text.toString().trim()
            val vPriceStr = view.findViewById<EditText>(R.id.etPrice).text.toString().trim()
            if (vName.isNotEmpty() && vPriceStr.isNotEmpty()) {
                val p = vPriceStr.toDoubleOrNull() ?: 0.0
                variations.add(ProductVariation(vName, p))
            }
        }

        val addOns = mutableListOf<ProductAddOn>()
        for (i in 0 until binding.llAddOnsContainer.childCount) {
            val view = binding.llAddOnsContainer.getChildAt(i)
            val aName = view.findViewById<EditText>(R.id.etName).text.toString().trim()
            val aPriceStr = view.findViewById<EditText>(R.id.etPrice).text.toString().trim()
            if (aName.isNotEmpty() && aPriceStr.isNotEmpty()) {
                val p = aPriceStr.toDoubleOrNull() ?: 0.0
                addOns.add(ProductAddOn(aName, p))
            }
        }

        lifecycleScope.launch {

            val imageUrl = supabaseManager.uploadImage(imageUri!!, "product_images")

            if (imageUrl != null) {

                val productId = UUID.randomUUID().toString()

                val product = ProductModel(
                    id = productId,
                    name = name,
                    price = price,
                    imageUrl = imageUrl,
                    categoryId = categoryId,
                    description = description,   // ✅ added
                    variations = variations,
                    addOns = addOns
                )

                productRepo.addProduct(product) { success, error ->

                    if (success) {
                        Toast.makeText(
                            this@AddProductActivity,
                            "Product Added Successfully!",
                            Toast.LENGTH_LONG
                        ).show()

                        finish()
                    } else {
                        binding.btnUploadProduct.isEnabled = true
                        binding.btnUploadProduct.text = "Upload Product to Store"

                        Toast.makeText(
                            this@AddProductActivity,
                            "Error: $error",
                            Toast.LENGTH_LONG
                        ).show()
                    }
                }

            } else {
                binding.btnUploadProduct.isEnabled = true
                binding.btnUploadProduct.text = "Upload Product to Store"

                Toast.makeText(
                    this@AddProductActivity,
                    "Image upload failed",
                    Toast.LENGTH_LONG
                ).show()
            }
        }
    }
}
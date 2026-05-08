package com.maha.zeedonutz.util

import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.os.Bundle
import android.text.InputType
import android.util.TypedValue
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ArrayAdapter
import android.widget.EditText
import android.widget.ImageButton
import android.widget.LinearLayout
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import com.bumptech.glide.Glide
import com.google.firebase.firestore.FirebaseFirestore
import com.maha.zeedonutz.Model.ProductAddOn
import com.maha.zeedonutz.Model.ProductModel
import com.maha.zeedonutz.Model.ProductVariation
import com.maha.zeedonutz.databinding.FragmentAdminAddProductBinding
import com.maha.zeedonutz.repository.ProductRepository
import com.maha.zeedonutz.repository.SupabaseStorageManager
import kotlinx.coroutines.launch

class AdminAddProductFragment : Fragment() {

    private var _binding: FragmentAdminAddProductBinding? = null
    private val binding get() = _binding!!

    private lateinit var supabaseManager: SupabaseStorageManager
    private val productRepo = ProductRepository()

    private var imageUri: Uri? = null

    private val pickImageLauncher = registerForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
        if (uri != null) {
            imageUri = uri
            binding.llUploadPrompt.visibility = View.GONE
            Glide.with(this).load(uri).into(binding.ivProductImage)
        }
    }

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?
    ): View {
        _binding = FragmentAdminAddProductBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        supabaseManager = SupabaseStorageManager(requireContext())
        setupCategoryDropdown()

        binding.cardImagePicker.setOnClickListener { pickImageLauncher.launch("image/*") }
        binding.btnUploadProduct.setOnClickListener { validateAndUpload() }

        // Dynamic Add Buttons
        binding.btnAddVariation.setOnClickListener { addDynamicRow(binding.llVariationsContainer, "Name (e.g. Large)") }
        binding.btnAddAddOn.setOnClickListener { addDynamicRow(binding.llAddOnsContainer, "Name (e.g. Mayo)") }
    }

    private fun setupCategoryDropdown() {
        val categories = arrayOf("Cupcakes", "Cakes", "Coffee", "Donuts", "Biscuits", "Dipping Balls", "Juices")
        val adapter = ArrayAdapter(requireContext(), android.R.layout.simple_list_item_1, categories)
        binding.etCategory.setAdapter(adapter)
    }

    // Programmatically generates a beautifully styled row!
    private fun addDynamicRow(container: LinearLayout, hintText: String) {
        val row = LinearLayout(requireContext()).apply {
            orientation = LinearLayout.HORIZONTAL
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { setMargins(0, 16, 0, 16) }
        }

        // Custom beautiful rounded background for the inputs
        val bgShape = GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = 24f // Rounded corners
            setStroke(2, Color.parseColor("#BCAAA4")) // Subtle brown stroke
            setColor(Color.parseColor("#F9F9F9")) // Very light grey bg
        }

        val etName = EditText(requireContext()).apply {
            hint = hintText
            background = bgShape
            setPadding(40, 32, 40, 32)
            textSize = 14f
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 2f).apply {
                setMargins(0, 0, 16, 0)
            }
        }

        val etPrice = EditText(requireContext()).apply {
            hint = "Price"
            inputType = InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_FLAG_DECIMAL
            background = bgShape
            setPadding(40, 32, 40, 32)
            textSize = 14f
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply {
                setMargins(0, 0, 16, 0)
            }
        }

        val btnDelete = ImageButton(requireContext()).apply {
            setImageResource(android.R.drawable.ic_menu_delete)
            setBackgroundColor(Color.TRANSPARENT)
            setColorFilter(Color.parseColor("#D32F2F")) // Red trash can

            // Size of the button
            val size = TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, 48f, resources.displayMetrics).toInt()
            layoutParams = LinearLayout.LayoutParams(size, size)

            setOnClickListener { container.removeView(row) } // Deletes the row
        }

        row.addView(etName)
        row.addView(etPrice)
        row.addView(btnDelete)

        container.addView(row)
    }

    private fun validateAndUpload() {
        val name = binding.etProductName.text.toString().trim()
        val desc = binding.etProductDesc.text.toString().trim()
        val priceStr = binding.etProductPrice.text.toString().trim()
        val category = binding.etCategory.text.toString().trim()

        if (imageUri == null) {
            Toast.makeText(requireContext(), "Please select a product image", Toast.LENGTH_SHORT).show()
            return
        }
        if (name.isEmpty() || priceStr.isEmpty() || category.isEmpty()) {
            Toast.makeText(requireContext(), "Please fill all required fields", Toast.LENGTH_SHORT).show()
            return
        }

        val price = priceStr.toDoubleOrNull() ?: 0.0

        // Extract Variations
        val variationsList = mutableListOf<ProductVariation>()
        for (i in 0 until binding.llVariationsContainer.childCount) {
            val row = binding.llVariationsContainer.getChildAt(i) as LinearLayout
            val vName = (row.getChildAt(0) as EditText).text.toString().trim()
            val vPrice = (row.getChildAt(1) as EditText).text.toString().trim().toDoubleOrNull() ?: 0.0
            if (vName.isNotEmpty()) variationsList.add(ProductVariation(vName, vPrice))
        }

        // Extract Add-Ons
        val addOnsList = mutableListOf<ProductAddOn>()
        for (i in 0 until binding.llAddOnsContainer.childCount) {
            val row = binding.llAddOnsContainer.getChildAt(i) as LinearLayout
            val aName = (row.getChildAt(0) as EditText).text.toString().trim()
            val aPrice = (row.getChildAt(1) as EditText).text.toString().trim().toDoubleOrNull() ?: 0.0
            if (aName.isNotEmpty()) addOnsList.add(ProductAddOn(aName, aPrice))
        }

        binding.btnUploadProduct.isEnabled = false
        binding.btnUploadProduct.text = "Uploading..."

        lifecycleScope.launch {
            val imageUrl = supabaseManager.uploadImage(imageUri!!, "product_images")

            if (imageUrl != null) {
                val newProduct = ProductModel(
                    name = name,
                    description = desc,
                    price = price,
                    imageUrl = imageUrl,
                    categoryId = category,
                    isAvailable = true,
                    variations = variationsList, // Sent to Firebase
                    addOns = addOnsList          // Sent to Firebase
                )

                productRepo.addProduct(newProduct) { isSuccess, errorMsg ->
                    binding.btnUploadProduct.isEnabled = true
                    binding.btnUploadProduct.text = "Upload Product to Store"

                    if (isSuccess) {
                        Toast.makeText(requireContext(), "Product added!", Toast.LENGTH_SHORT).show()
                        clearForm()
                    } else {
                        Toast.makeText(requireContext(), "Error: $errorMsg", Toast.LENGTH_SHORT).show()
                    }
                }
            } else {
                binding.btnUploadProduct.isEnabled = true
                binding.btnUploadProduct.text = "Upload Product to Store"
                Toast.makeText(requireContext(), "Failed to upload image", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun clearForm() {
        imageUri = null
        binding.ivProductImage.setImageDrawable(null)
        binding.llUploadPrompt.visibility = View.VISIBLE
        binding.etProductName.text?.clear()
        binding.etProductDesc.text?.clear()
        binding.etProductPrice.text?.clear()
        binding.etCategory.text?.clear()
        binding.etCategory.clearFocus()
        binding.llVariationsContainer.removeAllViews()
        binding.llAddOnsContainer.removeAllViews()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
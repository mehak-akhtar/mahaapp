package com.maha.zeedonutz.util

import android.os.Bundle
import androidx.fragment.app.Fragment
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import com.google.firebase.firestore.FirebaseFirestore
import com.maha.zeedonutz.R
import com.maha.zeedonutz.databinding.FragmentAdminProfileBinding
import com.maha.zeedonutz.sharedpref.SharedPrefManager

import android.content.Intent
import android.net.Uri

import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts

import androidx.lifecycle.lifecycleScope
import com.bumptech.glide.Glide

import com.maha.zeedonutz.databinding.FragmentProfileBinding
import com.maha.zeedonutz.repository.SupabaseStorageManager

import kotlinx.coroutines.launch

class AdminProfileFragment : Fragment() {
    private var _binding: FragmentAdminProfileBinding? = null
    private val binding get() = _binding!!

    private lateinit var sharedPref: SharedPrefManager
    private val db = FirebaseFirestore.getInstance()
    private lateinit var supabaseManager: SupabaseStorageManager

    private var imageUri: Uri? = null

    // Launcher to pick an image from the gallery
    private val pickImageLauncher = registerForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
        if (uri != null) {
            imageUri = uri
            Glide.with(this).load(uri).into(binding.ivProfileImage)
        }
    }

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?
    ): View {
        _binding = FragmentAdminProfileBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        sharedPref = SharedPrefManager(requireContext())
        supabaseManager = SupabaseStorageManager(requireContext())

        loadUserData()
        setupClickListeners()
    }

    private fun loadUserData() {
        val userId = sharedPref.getUserId() ?: return

        // Load existing data from Firebase
        db.collection("Users").document(userId).get()
            .addOnSuccessListener { document ->
                if (document.exists()) {
                    val name = document.getString("name") ?: ""
                    val profileImageUrl = document.getString("profileImageUrl") ?: ""

                    binding.etName.setText(name)

                    if (profileImageUrl.isNotEmpty()) {
                        Glide.with(this)
                            .load(profileImageUrl)
                            .placeholder(android.R.drawable.ic_menu_camera)
                            .into(binding.ivProfileImage)
                    }
                }
            }
            .addOnFailureListener {
                Toast.makeText(requireContext(), "Failed to load profile", Toast.LENGTH_SHORT).show()
            }
    }

    private fun setupClickListeners() {
        // Edit Image Click
        binding.btnEditImage.setOnClickListener {
            pickImageLauncher.launch("image/*")
        }

        binding.ivProfileImage.setOnClickListener {
            pickImageLauncher.launch("image/*")
        }

        // Save Profile Click
        binding.btnSaveProfile.setOnClickListener {
            saveProfile()
        }

        // Logout Click
        binding.btnLogout.setOnClickListener {
            logoutUser()
        }
    }

    private fun saveProfile() {
        val name = binding.etName.text.toString().trim()
        val userId = sharedPref.getUserId() ?: return

        if (name.isEmpty()) {
            Toast.makeText(requireContext(), "Name cannot be empty", Toast.LENGTH_SHORT).show()
            return
        }

        binding.btnSaveProfile.isEnabled = false
        binding.btnSaveProfile.text = "Saving..."

        if (imageUri != null) {
            // Upload new image first, then save to Firestore
            lifecycleScope.launch {
                val imageUrl = supabaseManager.uploadImage(imageUri!!, "profile_images")
                if (imageUrl != null) {
                    updateFirestore(userId, name, imageUrl)
                } else {
                    binding.btnSaveProfile.isEnabled = true
                    binding.btnSaveProfile.text = "Save Profile"
                    Toast.makeText(requireContext(), "Failed to upload image", Toast.LENGTH_SHORT).show()
                }
            }
        } else {
            // Only update name
            updateFirestore(userId, name, null)
        }
    }

    private fun updateFirestore(userId: String, name: String, imageUrl: String?) {
        val updates = mutableMapOf<String, Any>("name" to name)

        if (imageUrl != null) {
            updates["profileImageUrl"] = imageUrl
        }

        db.collection("Users").document(userId).update(updates)
            .addOnSuccessListener {
                binding.btnSaveProfile.isEnabled = true
                binding.btnSaveProfile.text = "Save Profile"

                // Update local shared preferences
                sharedPref.saveUserName(name)

                Toast.makeText(requireContext(), "Profile updated successfully!", Toast.LENGTH_SHORT).show()
            }
            .addOnFailureListener { e ->
                binding.btnSaveProfile.isEnabled = true
                binding.btnSaveProfile.text = "Save Profile"
                Toast.makeText(requireContext(), "Error updating profile: ${e.message}", Toast.LENGTH_SHORT).show()
            }
    }

    private fun logoutUser() {
        // ✅ FIXED: Calls the correct function from your SharedPrefManager!
        sharedPref.clearSession()

        // Send user back to Login Screen
        val intent = Intent(requireContext(), LoginActivity::class.java)
        intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        startActivity(intent)
        requireActivity().finish()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}


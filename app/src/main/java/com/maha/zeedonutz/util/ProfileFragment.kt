package com.maha.zeedonutz.util

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import com.bumptech.glide.Glide
import com.google.firebase.auth.FirebaseAuth
import com.maha.zeedonutz.databinding.FragmentProfileBinding
import com.maha.zeedonutz.repository.SupabaseStorageManager
import com.maha.zeedonutz.repository.UserRepository
import com.maha.zeedonutz.sharedpref.SharedPrefManager
import kotlinx.coroutines.launch

class ProfileFragment : Fragment() {

    private var _binding: FragmentProfileBinding? = null
    private val binding get() = _binding!!

    private lateinit var sharedPref: SharedPrefManager
    private val userRepo = UserRepository()
    private lateinit var supabaseManager: SupabaseStorageManager

    private var imageUri: Uri? = null
    private var existingImageUrl: String = "" // current image URL from Firestore

    // Launcher to pick image from gallery
    private val pickImageLauncher = registerForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
        if (uri != null) {
            imageUri = uri
            Glide.with(this).load(uri).into(binding.ivProfileImage)
        }
    }

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?
    ): View {
        _binding = FragmentProfileBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        sharedPref = SharedPrefManager(requireContext())
        supabaseManager = SupabaseStorageManager(requireContext())

        loadUserProfile()
        setupClickListeners()
    }

    private fun setupClickListeners() {
        // Image picker
        binding.ivProfileImage.setOnClickListener { pickImageLauncher.launch("image/*") }
        binding.fabEditImage.setOnClickListener { pickImageLauncher.launch("image/*") }

        // Navigate to feedback screen
        binding.btnLeaveFeedback.setOnClickListener {
            startActivity(Intent(requireContext(), CustomerFeedbackActivity::class.java))
        }

        // Navigate to order history
        binding.btnMyOrders.setOnClickListener {
            startActivity(Intent(requireContext(), OrderHistoryActivity::class.java))
        }

        // Save & logout
        binding.btnSaveProfile.setOnClickListener { saveProfile() }
        binding.btnLogout.setOnClickListener { logout() }
    }

    private fun loadUserProfile() {
        val userId = sharedPref.getUserId() ?: return

        userRepo.getUserProfile(userId) { isSuccess, data ->
            if (isSuccess && data != null) {
                binding.etName.setText(data["name"]?.toString() ?: "")
                binding.etPhone.setText(data["phone"]?.toString() ?: "")
                binding.etAddress.setText(data["address"]?.toString() ?: "")

                existingImageUrl = data["profileImageUrl"]?.toString() ?: ""
                if (existingImageUrl.isNotEmpty()) {
                    Glide.with(this).load(existingImageUrl).into(binding.ivProfileImage)
                }
            }
        }
    }

    private fun saveProfile() {
        val userId = sharedPref.getUserId() ?: return
        val name = binding.etName.text.toString().trim()
        val phone = binding.etPhone.text.toString().trim()
        val address = binding.etAddress.text.toString().trim()

        if (name.isEmpty()) {
            Toast.makeText(requireContext(), "Name cannot be empty", Toast.LENGTH_SHORT).show()
            return
        }

        binding.btnSaveProfile.isEnabled = false
        binding.btnSaveProfile.text = "Uploading & Saving..."

        lifecycleScope.launch {
            var finalImageUrl = existingImageUrl

            // Upload new image if selected
            if (imageUri != null) {
                val uploadedUrl = supabaseManager.uploadImage(imageUri!!, "profile_images")
                if (uploadedUrl != null) {
                    finalImageUrl = uploadedUrl
                } else {
                    Toast.makeText(requireContext(), "Image upload failed", Toast.LENGTH_SHORT).show()
                    resetSaveButton()
                    return@launch
                }
            }

            val updateData = mapOf(
                "name" to name,
                "phone" to phone,
                "address" to address,
                "profileImageUrl" to finalImageUrl
            )

            userRepo.updateUserProfile(userId, updateData) { isSuccess, errorMsg ->
                resetSaveButton()

                if (isSuccess) {
                    // Update SharedPref with latest data
                    sharedPref.saveUserName(name)
                    sharedPref.saveUserPhone(phone)
                    sharedPref.saveUserAddress(address)
                    sharedPref.saveUserImage(finalImageUrl)

                    // 🔥 Refresh navigation drawer header immediately
                    (requireActivity() as? CustomerHomeActivity)?.refreshDrawerHeader()

                    Toast.makeText(requireContext(), "Profile Updated!", Toast.LENGTH_SHORT).show()
                } else {
                    Toast.makeText(requireContext(), "Error: $errorMsg", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    private fun resetSaveButton() {
        binding.btnSaveProfile.isEnabled = true
        binding.btnSaveProfile.text = "Save Profile"
    }

    private fun logout() {
        FirebaseAuth.getInstance().signOut()
        sharedPref.clearSession()

        // Clear activity stack and go to login
        val intent = Intent(requireActivity(), LoginActivity::class.java)
        intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        startActivity(intent)
        requireActivity().finish()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
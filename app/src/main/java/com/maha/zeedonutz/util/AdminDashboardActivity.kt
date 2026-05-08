package com.maha.zeedonutz.util

import com.maha.zeedonutz.R
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.fragment.app.Fragment
import com.maha.zeedonutz.databinding.ActivityAdminDashboardBinding

class AdminDashboardActivity : AppCompatActivity() {

    private lateinit var binding: ActivityAdminDashboardBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityAdminDashboardBinding.inflate(layoutInflater)
        setContentView(binding.root)

        // Load the Dashboard (Insights) Fragment by default when the activity starts
        if (savedInstanceState == null) {
            replaceFragment(AdminDashboardFragment())
        }

        // Handle Bottom Navigation Clicks
        binding.adminBottomNavigation.setOnItemSelectedListener { item ->
            when (item.itemId) {
                R.id.nav_admin_home -> {
                    replaceFragment(AdminDashboardFragment())
                    true
                }
                R.id.nav_admin_orders -> {
                    replaceFragment(AdminOrdersFragment())
                    true
                }
                R.id.nav_admin_inventory -> {
                    replaceFragment(InventoryFragment())
                    true
                }
                R.id.nav_admin_profile -> {
                    // We reuse the Customer ProfileFragment because it handles image uploads,
                    // name changes, and most importantly, the Logout button!
                    replaceFragment(AdminProfileFragment())
                    true
                }
                else -> false
            }
        }
    }

    // Helper function to swap out the fragments in the FrameLayout
    private fun replaceFragment(fragment: Fragment) {
        supportFragmentManager.beginTransaction()
            .replace(R.id.adminFragmentContainer, fragment)
            .commit()
    }
}
package com.maha.zeedonutz

import android.os.Bundle
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat

import android.content.Intent
import android.os.Handler
import android.os.Looper
import android.widget.Toast

import com.maha.zeedonutz.sharedpref.SharedPrefManager

import android.Manifest
import android.annotation.SuppressLint

import android.content.pm.PackageManager

import androidx.activity.result.contract.ActivityResultContracts

import androidx.core.app.ActivityCompat
import com.google.android.gms.location.*
import com.maha.zeedonutz.databinding.ActivitySplashBinding
import com.maha.zeedonutz.util.AdminDashboardActivity
import com.maha.zeedonutz.util.CustomerHomeActivity
import com.maha.zeedonutz.util.LoginActivity
import com.maha.zeedonutz.util.OnboardingActivity


class SplashActivity : AppCompatActivity() {

    private lateinit var sharedPref: SharedPrefManager

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val binding = ActivitySplashBinding.inflate(layoutInflater)
        setContentView(binding.root)

        sharedPref = SharedPrefManager(this)

        Handler(Looper.getMainLooper()).postDelayed({
            routeUser()
        }, 1500)
    }

    private fun routeUser() {
        if (sharedPref.isFirstTimeLaunch()) {
            startActivity(Intent(this, OnboardingActivity::class.java))
        } else {
            val userId = sharedPref.getUserId()
            val role = sharedPref.getUserRole()

            if (userId != null) {
                if (role == "admin") {
                    startActivity(Intent(this, AdminDashboardActivity::class.java))
                } else {
                    startActivity(Intent(this, CustomerHomeActivity::class.java))
                }
            } else {
                startActivity(Intent(this, LoginActivity::class.java))
            }
        }
        finish()
    }
}
package com.maha.zeedonutz.util

import android.os.Bundle
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.maha.zeedonutz.R

import android.content.Intent

import androidx.viewpager2.widget.ViewPager2
import com.maha.zeedonutz.Adapter.OnboardingAdapter
import com.maha.zeedonutz.Model.OnboardingItem

import com.maha.zeedonutz.databinding.ActivityOnboardingBinding

import com.maha.zeedonutz.sharedpref.SharedPrefManager
class OnboardingActivity : AppCompatActivity() {
    private lateinit var binding: ActivityOnboardingBinding
    private lateinit var sharedPref: SharedPrefManager

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityOnboardingBinding.inflate(layoutInflater)
        setContentView(binding.root)

        sharedPref = SharedPrefManager(this)

        val onboardingItems = listOf(
            OnboardingItem(
                android.R.drawable.ic_btn_speak_now,
                "AI Voice Ordering",
                "Simply tap the mic and tell us what you're craving. Our AI will find it instantly!"
            ),
            OnboardingItem(android.R.drawable.star_on, "AI Recommendations", "We learn what you love and suggest the perfect treats baked just for your taste."),
            OnboardingItem(android.R.drawable.ic_menu_edit, "Build Your Own", "Customize your dream donut with your favorite base, glazes, and toppings!")
        )

        val adapter = OnboardingAdapter(onboardingItems)
        binding.viewPager.adapter = adapter

        binding.viewPager.registerOnPageChangeCallback(object : ViewPager2.OnPageChangeCallback() {
            override fun onPageSelected(position: Int) {
                super.onPageSelected(position)
                if (position == onboardingItems.size - 1) {
                    binding.btnNext.text = "Get Started"
                } else {
                    binding.btnNext.text = "Next"
                }
            }
        })

        binding.btnNext.setOnClickListener {
            if (binding.viewPager.currentItem + 1 < onboardingItems.size) {
                binding.viewPager.currentItem += 1
            } else {
                finishOnboarding()
            }
        }

        binding.btnSkip.setOnClickListener {
            finishOnboarding()
        }
    }

    private fun finishOnboarding() {
        sharedPref.setFirstTimeLaunch(false)
        startActivity(Intent(this, LoginActivity::class.java))
        finish()
    }
}
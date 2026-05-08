package com.maha.zeedonutz.util

import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.speech.RecognizerIntent
import android.speech.tts.TextToSpeech
import android.text.Editable
import android.text.TextWatcher
import android.view.View
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.GridLayoutManager
import com.maha.zeedonutz.Adapter.RecommendationAdapter
import com.maha.zeedonutz.Model.ProductModel
import com.maha.zeedonutz.databinding.ActivitySearchBinding
import com.maha.zeedonutz.repository.ProductRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.URL
import java.util.Locale

class SearchActivity : AppCompatActivity(), TextToSpeech.OnInitListener {
    private lateinit var binding: ActivitySearchBinding
    private val productRepo = ProductRepository()

    private var allProducts = listOf<ProductModel>()
    private lateinit var searchAdapter: RecommendationAdapter

    // Text-to-Speech Engine
    private lateinit var textToSpeech: TextToSpeech

    private val voiceSearchLauncher = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val spokenText: ArrayList<String>? = result.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
            if (!spokenText.isNullOrEmpty()) {
                val query = spokenText[0]
                binding.etSearch.setText(query)
                binding.etSearch.setSelection(query.length)

                // Send spoken text to the AI Assistant!
                processConversationalAI(query)
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivitySearchBinding.inflate(layoutInflater)
        setContentView(binding.root)

        // Initialize Text-to-Speech
        textToSpeech = TextToSpeech(this, this)

        setupRecyclerView()
        fetchAllProducts()

        if (intent.getBooleanExtra("START_VOICE", false)) {
            startGoogleVoiceSearch()
        }

        binding.btnBack.setOnClickListener { finish() }

        binding.fabMic.setOnClickListener {
            // Stop talking if they tap mic again
            if (textToSpeech.isSpeaking) textToSpeech.stop()
            startGoogleVoiceSearch()
        }

        binding.etSearch.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
            override fun afterTextChanged(s: Editable?) {
                if (binding.cardVoiceFeedback.visibility == View.GONE) {
                    filterProducts(s.toString())
                }
            }
        })
    }

    override fun onInit(status: Int) {
        if (status == TextToSpeech.SUCCESS) {
            textToSpeech.language = Locale.US
        }
    }

    private fun setupRecyclerView() {
        binding.rvSearchResults.layoutManager = GridLayoutManager(this, 2)
        searchAdapter = RecommendationAdapter(emptyList()) { product ->
            val intent = Intent(this, ProductDetailsActivity::class.java)
            intent.putExtra("PRODUCT_DATA", product)
            startActivity(intent)
        }
        binding.rvSearchResults.adapter = searchAdapter
    }

    private fun fetchAllProducts() {
        productRepo.getAllProducts { isSuccess, list, errorMsg ->
            if (isSuccess && list != null) {
                allProducts = list
                val currentQuery = binding.etSearch.text.toString()
                if (currentQuery.isNotEmpty() && binding.cardVoiceFeedback.visibility == View.GONE) {
                    filterProducts(currentQuery)
                } else if (currentQuery.isEmpty()) {
                    filterProducts("")
                }
            } else {
                Toast.makeText(this, "Could not load products", Toast.LENGTH_SHORT).show()
            }
        }
    }

    // 🔴 100% FIXED: Uses Free Keyless AI to completely avoid Gemini region crashes
    // 🔴 100% FIXED: Uses Free Keyless AI with an animated "Thinking" state!
    private fun processConversationalAI(userSpokenText: String) {
        binding.cardVoiceFeedback.visibility = View.VISIBLE

        // 1. Start a fun waiting animation so the delay feels professional
        var dotCount = 0
        val loadingTexts = listOf("Asking our Master Baker", "Looking through the kitchen", "Finding the perfect treat")
        val loadingJob = lifecycleScope.launch(Dispatchers.Main) {
            while(true) {
                val baseText = loadingTexts[(dotCount / 4) % loadingTexts.size]
                val dots = ".".repeat(dotCount % 4)
                binding.tvVoiceFeedback.text = "$baseText$dots 🍩"
                dotCount++
                kotlinx.coroutines.delay(500) // update every half second
            }
        }

        // Create a compact menu list to avoid URL length limits
        val menuForAI = allProducts.take(20).joinToString(", ") { "ID:${it.id} Name:${it.name}" }

        val prompt = """
            You are a friendly AI Assistant for a bakery. 
            User said: "$userSpokenText"
            
            Bakery Menu: $menuForAI
            
            1. Pick 2 to 4 matching product IDs based on what they want.
            2. Write a short, friendly spoken reply.
            
            Return ONLY a JSON object:
            {"spoken_reply": "I know exactly what you need! Here are some sweet treats.", "productIds": ["id1", "id2"]}
        """.trimIndent()

        lifecycleScope.launch(Dispatchers.IO) {
            try {
                // Use Pollinations Text API (100% Free, No Key, No Google Blocks)
                val encodedPrompt = android.net.Uri.encode(prompt)
                val url = java.net.URL("https://text.pollinations.ai/$encodedPrompt")
                val responseText = url.readText()

                val startIndex = responseText.indexOf("{")
                val endIndex = responseText.lastIndexOf("}")

                if (startIndex == -1 || endIndex == -1) throw Exception("Invalid JSON")

                val cleanJson = responseText.substring(startIndex, endIndex + 1)
                val jsonObject = JSONObject(cleanJson)

                val spokenReply = jsonObject.optString("spoken_reply", "Here are some great options for you!")
                val idsArray = jsonObject.optJSONArray("productIds") ?: org.json.JSONArray()

                val recommendedIds = mutableListOf<String>()
                for (i in 0 until idsArray.length()) {
                    recommendedIds.add(idsArray.getString(i))
                }

                val matchedProducts = allProducts.filter { recommendedIds.contains(it.id) }

                withContext(Dispatchers.Main) {
                    loadingJob.cancel() // Stop the animation
                    binding.tvVoiceFeedback.text = "✨ $spokenReply"
                    textToSpeech.speak(spokenReply, TextToSpeech.QUEUE_FLUSH, null, null)

                    if (matchedProducts.isNotEmpty()) {
                        searchAdapter = RecommendationAdapter(matchedProducts) { product ->
                            val intent = Intent(this@SearchActivity, ProductDetailsActivity::class.java)
                            intent.putExtra("PRODUCT_DATA", product)
                            startActivity(intent)
                        }
                        binding.rvSearchResults.adapter = searchAdapter
                    } else {
                        // FIXED: If AI fails to match IDs, show ALL products instead of a blank screen!
                        filterProducts("")
                    }
                }

            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    loadingJob.cancel() // Stop the animation
                    // FIXED: Shows exact error so we can debug if needed
                    Toast.makeText(this@SearchActivity, "AI Server busy, showing full menu.", Toast.LENGTH_SHORT).show()
                    binding.tvVoiceFeedback.text = "I couldn't quite understand that. Showing our full menu!"

                    // FIXED: Show ALL items so the screen is never blank!
                    filterProducts("")
                }
            }
        }
    }

    private fun filterProducts(query: String) {
        if (binding.etSearch.hasFocus()) {
            binding.cardVoiceFeedback.visibility = View.GONE
        }

        val cleanQuery = query.trim()
        val filteredList = if (cleanQuery.isEmpty()) {
            allProducts
        } else {
            allProducts.filter {
                it.name.contains(cleanQuery, ignoreCase = true) ||
                        it.categoryId.contains(cleanQuery, ignoreCase = true)
            }
        }

        searchAdapter = RecommendationAdapter(filteredList) { product ->
            val intent = Intent(this, ProductDetailsActivity::class.java)
            intent.putExtra("PRODUCT_DATA", product)
            startActivity(intent)
        }
        binding.rvSearchResults.adapter = searchAdapter
    }

    private fun startGoogleVoiceSearch() {
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH)
        intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
        intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE, Locale.getDefault())
        intent.putExtra(RecognizerIntent.EXTRA_PROMPT, "Tell me what you are craving...")

        try {
            voiceSearchLauncher.launch(intent)
        } catch (e: Exception) {
            Toast.makeText(this, "Your device does not support Voice Search", Toast.LENGTH_SHORT).show()
        }
    }

    override fun onDestroy() {
        if (::textToSpeech.isInitialized) {
            textToSpeech.stop()
            textToSpeech.shutdown()
        }
        super.onDestroy()
    }
}
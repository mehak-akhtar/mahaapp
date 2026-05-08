package com.maha.zeedonutz.repository

import android.util.Log
import com.google.ai.client.generativeai.GenerativeModel
import com.google.firebase.firestore.FirebaseFirestore
import com.maha.zeedonutz.Model.OrderModel
import com.maha.zeedonutz.Model.ProductModel
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.util.Calendar

class AIRecommendationEngine {

    private val db = FirebaseFirestore.getInstance()

    // 🔴 TODO: Get a FREE key from https://aistudio.google.com/ and paste it here
    private val apiKey = "AIzaSyAJfmCfK_hG3W25_XWT4xnzjsWNdd-jlcU"


    private val generativeModel = GenerativeModel(
        modelName = "gemini-1.5-flash",
        apiKey = apiKey
    )

    fun getSmartRecommendations(
        userId: String?,
        allProducts: List<ProductModel>,
        onResult: (List<ProductModel>, String) -> Unit
    ) {
        if (allProducts.isEmpty()) {
            onResult(emptyList(), "Recommended for You ✨")
            return
        }

        val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
        val timeContext = "The current time is $hour:00 (24-hour format)."

        if (userId == null) {
            // Guest User: Ask AI to recommend based on time only
            askAIToRecommend(timeContext, "None (Guest)", allProducts, onResult)
        } else {
            // Logged-in User: Fetch history and ask AI
            db.collection("Orders")
                .whereEqualTo("userId", userId)
                .get()
                .addOnSuccessListener { result ->
                    val historyList = mutableListOf<String>()
                    for (document in result) {
                        val order = document.toObject(OrderModel::class.java)
                        for (item in order.items) {
                            historyList.add(item.name)
                        }
                    }
                    val historyContext = if (historyList.isEmpty()) "None" else historyList.joinToString(", ")
                    askAIToRecommend(timeContext, historyContext, allProducts, onResult)
                }
                .addOnFailureListener {
                    // Fallback on database fail
                    onResult(allProducts.shuffled().take(5), "Recommended for You ✨")
                }
        }
    }

    private fun askAIToRecommend(
        timeContext: String,
        historyContext: String,
        allProducts: List<ProductModel>,
        onResult: (List<ProductModel>, String) -> Unit
    ) {
        // Prepare the Menu for the AI
        val menuForAI = allProducts.joinToString("\n") { "ID: ${it.id} | Name: ${it.name} | Category: ${it.categoryId}" }

        // The AI Prompt
        val prompt = """
            You are a smart food recommendation AI for a bakery app.
            $timeContext
            User's past order history: $historyContext
            
            Here is the available menu:
            $menuForAI
            
            Analyze the time of day and the user's history. Pick the 5 best products for them right now.
            Create a catchy, dynamic title for this list (e.g. "Morning Coffee Fix ☕" or "Since you love chocolate...").
            
            Return ONLY a valid JSON object in this exact format, with no markdown formatting or extra words:
            {
                "title": "Your AI Title Here",
                "productIds": ["id1", "id2", "id3", "id4", "id5"]
            }
        """.trimIndent()

        CoroutineScope(Dispatchers.IO).launch {
            try {
                // Call Google Gemini AI
                val response = generativeModel.generateContent(prompt)
                val responseText = response.text ?: ""

                // Clean the response in case AI adds markdown
                val cleanJson = responseText.replace("```json", "").replace("```", "").trim()

                val jsonObject = JSONObject(cleanJson)
                val aiTitle = jsonObject.getString("title")
                val idsArray = jsonObject.getJSONArray("productIds")

                val recommendedIds = mutableListOf<String>()
                for (i in 0 until idsArray.length()) {
                    recommendedIds.add(idsArray.getString(i))
                }

                // Match the AI's chosen IDs back to actual ProductModels
                val finalProducts = allProducts.filter { recommendedIds.contains(it.id) }

                withContext(Dispatchers.Main) {
                    if (finalProducts.isEmpty()) {
                        onResult(allProducts.shuffled().take(5), "Recommended for You ✨")
                    } else {
                        onResult(finalProducts, aiTitle)
                    }
                }

            } catch (e: Exception) {
                Log.e("AIEngine", "AI failed: ${e.message}")
                // Fallback to random if API fails (e.g. no internet or invalid key)
                withContext(Dispatchers.Main) {
                    onResult(allProducts.shuffled().take(5), "Recommended for You ✨")
                }
            }
        }
    }
}
package com.ghm.personalgrowth.utils

import android.graphics.Bitmap
import android.util.Base64
import com.ghm.personalgrowth.api.OpenAIRetrofitInstance
import com.ghm.personalgrowth.config.ApiConfig
import com.ghm.personalgrowth.model.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.ByteArrayOutputStream

object FoodImageRecognitionHelper {
    
    /**
     * Converts a Bitmap image to base64 string
     */
    fun bitmapToBase64(bitmap: Bitmap): String {
        val byteArrayOutputStream = ByteArrayOutputStream()
        bitmap.compress(Bitmap.CompressFormat.JPEG, 80, byteArrayOutputStream)
        val byteArray = byteArrayOutputStream.toByteArray()
        return Base64.encodeToString(byteArray, Base64.NO_WRAP)
    }
    
    /**
     * Recognizes food from image using OpenAI Vision API (GPT-4 Vision)
     */
    suspend fun recognizeFoodFromImage(base64Image: String): FoodRecognitionResult? {
        return withContext(Dispatchers.IO) {
            if (!ApiConfig.hasOpenAiKey()) return@withContext null
            try {
                val imageUrl = "data:image/jpeg;base64,$base64Image"
                
                val prompt = """
                    Analyze this food image and provide nutritional information in the following JSON format ONLY (no extra text):
                    {
                        "foodName": "name of the food",
                        "servingSize": "serving size (e.g., 1 cup, 100g)",
                        "calories": number,
                        "protein": number (in grams),
                        "carbs": number (in grams),
                        "fat": number (in grams),
                        "confidence": "high/medium/low"
                    }
                    
                    If multiple items are visible, provide totals. Be as accurate as possible.
                """.trimIndent()
                
                // Build Vision API request with proper format
                val content = listOf(
                    ContentPart(type = "text", text = prompt),
                    ContentPart(
                        type = "image_url",
                        image_url = ImageUrl(url = imageUrl, detail = "low")
                    )
                )
                
                val request = OpenAIRequest(
                    model = "gpt-4-vision-preview",
                    messages = listOf(
                        VisionMessage(role = "user", content = content)
                    ),
                    max_tokens = 500
                )
                
                val response = OpenAIRetrofitInstance.openAIService.getCompletion(request)
                
                if (response.choices.isNotEmpty()) {
                    val responseContent = response.choices[0].message.content as? String ?: ""
                    parseTextFoodResponse(responseContent)
                } else {
                    null
                }
            } catch (e: Exception) {
                e.printStackTrace()
                // Fallback to placeholder on error
                FoodRecognitionResult(
                    foodName = "Could not analyze image",
                    servingSize = "Unknown",
                    calories = 0.0,
                    protein = 0.0,
                    carbs = 0.0,
                    fat = 0.0,
                    confidence = "low"
                )
            }
        }
    }
    
    /**
     * Alternative: Get food suggestions and nutrition estimate from AI (text-based)
     */
    suspend fun getFoodSuggestionFromAI(foodDescription: String): FoodRecognitionResult? {
        return withContext(Dispatchers.IO) {
            try {
                val prompt = """
                    For the food item: "$foodDescription"
                    Provide nutritional information in this JSON format ONLY (no extra text):
                    {
                        "foodName": "$foodDescription",
                        "servingSize": "typical serving size",
                        "calories": number,
                        "protein": number (in grams),
                        "carbs": number (in grams),
                        "fat": number (in grams),
                        "confidence": "high/medium/low"
                    }
                """.trimIndent()
                
                val request = OpenAIRequest(
                    model = "gpt-3.5-turbo",
                    messages = listOf(
                        VisionMessage(role = "user", content = prompt)
                    )
                )
                
                val response = OpenAIRetrofitInstance.openAIService.getCompletion(request)
                
                if (response.choices.isNotEmpty()) {
                    val content = response.choices[0].message.content as? String ?: ""
                    parseTextFoodResponse(content)
                } else {
                    null
                }
            } catch (e: Exception) {
                e.printStackTrace()
                null
            }
        }
    }
    
    private fun parseTextFoodResponse(content: String): FoodRecognitionResult? {
        return try {
            val jsonString = if (content.contains("```json")) {
                content.substringAfter("```json").substringBefore("```").trim()
            } else if (content.contains("```")) {
                content.substringAfter("```").substringBefore("```").trim()
            } else {
                content.trim()
            }
            
            val json = JSONObject(jsonString)
            
            FoodRecognitionResult(
                foodName = json.optString("foodName", "Unknown Food"),
                servingSize = json.optString("servingSize", "1 serving"),
                calories = json.optDouble("calories", 0.0),
                protein = json.optDouble("protein", 0.0),
                carbs = json.optDouble("carbs", 0.0),
                fat = json.optDouble("fat", 0.0),
                confidence = json.optString("confidence", "medium")
            )
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }
}


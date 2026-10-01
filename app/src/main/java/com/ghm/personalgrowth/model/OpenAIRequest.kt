package com.ghm.personalgrowth.model

import com.google.gson.annotations.SerializedName

data class OpenAIRequest(
    @SerializedName("model") val model: String = "gpt-3.5-turbo",
    @SerializedName("messages") val messages: List<VisionMessage>,
    @SerializedName("temperature") val temperature: Double = 0.7,
    @SerializedName("max_tokens") val max_tokens: Int = 500
)

// For text-only messages
data class ChatMessage(
    @SerializedName("role") val role: String,
    @SerializedName("content") val content: String
)

// For Vision API with image support
data class VisionMessage(
    @SerializedName("role") val role: String,
    @SerializedName("content") val content: Any // String for text-only, List<ContentPart> for vision
)

// Vision API content parts
data class ContentPart(
    @SerializedName("type") val type: String, // "text" or "image_url"
    @SerializedName("text") val text: String? = null,
    @SerializedName("image_url") val image_url: ImageUrl? = null
)

data class ImageUrl(
    @SerializedName("url") val url: String,
    @SerializedName("detail") val detail: String = "auto" // "auto", "low", or "high"
)

data class OpenAIResponse(
    @SerializedName("id") val id: String?,
    @SerializedName("choices") val choices: List<Choice>
)

data class Choice(
    @SerializedName("message") val message: ResponseMessage,
    @SerializedName("finish_reason") val finish_reason: String?
)

data class ResponseMessage(
    @SerializedName("role") val role: String,
    @SerializedName("content") val content: Any // Can be String or List<ContentPart>
)


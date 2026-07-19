package com.langcoach.call.llm

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * Wire models for the OpenAI-compatible /chat/completions endpoint.
 * NewAPI, OpenAI, Deepseek, Ollama, LM Studio, etc. all speak this shape,
 * so a single set of DTOs covers every provider we care about.
 */

@Serializable
data class ChatMessage(
    val role: String,   // "system" | "user" | "assistant"
    val content: String,
)

@Serializable
data class ChatCompletionRequest(
    val model: String,
    val messages: List<ChatMessage>,
    val stream: Boolean = false,
    val temperature: Double = 0.7,
)

// ---- Streaming response ("stream": true) ----

@Serializable
data class ChatCompletionChunk(
    val choices: List<ChunkChoice> = emptyList(),
)

@Serializable
data class ChunkChoice(
    val delta: Delta = Delta(),
    @SerialName("finish_reason") val finishReason: String? = null,
)

@Serializable
data class Delta(
    val content: String? = null,
)

// ---- Non-streaming response ("stream": false) ----

@Serializable
data class ChatCompletionResponse(
    val choices: List<RespChoice> = emptyList(),
)

@Serializable
data class RespChoice(
    val message: ChatMessage,
)

/**
 * Everything needed to reach one endpoint. Filled from the settings screen.
 *
 * [baseUrl] should include the API version segment, e.g.
 *   https://your-newapi.example.com/v1
 * We append "/chat/completions" to it.
 */
data class LlmConfig(
    val baseUrl: String,
    val apiKey: String,
    val model: String,
    val temperature: Double = 0.7,
) {
    fun chatUrl(): String = baseUrl.trimEnd('/') + "/chat/completions"

    val isComplete: Boolean
        get() = baseUrl.isNotBlank() && apiKey.isNotBlank() && model.isNotBlank()
}

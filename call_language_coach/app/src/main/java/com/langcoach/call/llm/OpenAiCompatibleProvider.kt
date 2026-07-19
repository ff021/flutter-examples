package com.langcoach.call.llm

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.Response
import okhttp3.sse.EventSource
import okhttp3.sse.EventSourceListener
import okhttp3.sse.EventSources
import java.io.IOException
import java.util.concurrent.TimeUnit

/**
 * [LlmProvider] backed by any OpenAI-compatible endpoint — in our case a
 * NewAPI gateway. [configProvider] is read fresh on every call so that
 * changes made in the settings screen take effect immediately.
 */
class OpenAiCompatibleProvider(
    private val configProvider: () -> LlmConfig,
    private val client: OkHttpClient = defaultClient(),
) : LlmProvider {

    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    override fun chatStream(messages: List<ChatMessage>): Flow<String> = callbackFlow {
        val config = configProvider()
        require(config.isComplete) { "LLM 未配置：请先在设置里填写 Base URL / API Key / Model" }

        val payload = ChatCompletionRequest(
            model = config.model,
            messages = messages,
            stream = true,
            temperature = config.temperature,
        )
        val request = Request.Builder()
            .url(config.chatUrl())
            .addHeader("Authorization", "Bearer ${config.apiKey}")
            .addHeader("Accept", "text/event-stream")
            .post(json.encodeToString(ChatCompletionRequest.serializer(), payload).toRequestBody(JSON_MEDIA))
            .build()

        val listener = object : EventSourceListener() {
            override fun onEvent(eventSource: EventSource, id: String?, type: String?, data: String) {
                if (data == "[DONE]") {
                    close()
                    return
                }
                try {
                    val chunk = json.decodeFromString(ChatCompletionChunk.serializer(), data)
                    chunk.choices.firstOrNull()?.delta?.content?.let { trySend(it) }
                } catch (_: Exception) {
                    // Keep-alive comments or partial frames — ignore.
                }
            }

            override fun onClosed(eventSource: EventSource) = close()

            override fun onFailure(eventSource: EventSource, t: Throwable?, response: Response?) {
                val detail = response?.let { "HTTP ${it.code}" } ?: t?.message ?: "unknown error"
                close(IOException("流式请求失败: $detail", t))
            }
        }

        val source = EventSources.createFactory(client).newEventSource(request, listener)
        awaitClose { source.cancel() }
    }.flowOn(Dispatchers.IO)

    override suspend fun chatComplete(messages: List<ChatMessage>): String = withContext(Dispatchers.IO) {
        val config = configProvider()
        require(config.isComplete) { "LLM 未配置：请先在设置里填写 Base URL / API Key / Model" }

        val payload = ChatCompletionRequest(
            model = config.model,
            messages = messages,
            stream = false,
            temperature = config.temperature,
        )
        val request = Request.Builder()
            .url(config.chatUrl())
            .addHeader("Authorization", "Bearer ${config.apiKey}")
            .post(json.encodeToString(ChatCompletionRequest.serializer(), payload).toRequestBody(JSON_MEDIA))
            .build()

        client.newCall(request).execute().use { response ->
            val body = response.body?.string().orEmpty()
            if (!response.isSuccessful) {
                throw IOException("HTTP ${response.code}: $body")
            }
            val parsed = json.decodeFromString(ChatCompletionResponse.serializer(), body)
            parsed.choices.firstOrNull()?.message?.content?.trim().orEmpty()
        }
    }

    companion object {
        private val JSON_MEDIA = "application/json; charset=utf-8".toMediaType()

        fun defaultClient(): OkHttpClient = OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(60, TimeUnit.SECONDS)   // streaming responses stay open a while
            .writeTimeout(30, TimeUnit.SECONDS)
            .build()
    }
}

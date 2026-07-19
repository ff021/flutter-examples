package com.langcoach.call.llm

import kotlinx.coroutines.flow.Flow

/**
 * Transport-level abstraction over a chat LLM.
 *
 * This is the seam that makes "设置里选用哪个大模型" possible: swap the
 * implementation (OpenAI-compatible / NewAPI / a future native Anthropic
 * adapter) without touching product logic. Product logic lives in
 * [ConversationCoach], which only depends on this interface.
 */
interface LlmProvider {

    /** Streams assistant content deltas as they arrive. Emits nothing on empty response. */
    fun chatStream(messages: List<ChatMessage>): Flow<String>

    /** Runs a single non-streaming completion and returns the full assistant text. */
    suspend fun chatComplete(messages: List<ChatMessage>): String
}

package com.langcoach.call.llm

import kotlinx.coroutines.flow.Flow
import kotlinx.serialization.json.Json

/** One line of the ongoing call. */
data class Turn(
    val speaker: Speaker,
    val text: String,
)

enum class Speaker { OTHER, ME }

/**
 * Product logic for the two learner-facing features, built on top of a
 * transport-only [LlmProvider]:
 *
 *  1. [translateStream] — turn what the other party said into the learner's
 *     own language (listening practice).
 *  2. [suggestReplies] — given the conversation so far, propose a few natural
 *     things the learner could say next, in the language being practiced,
 *     so they can read them aloud (speaking practice).
 */
class ConversationCoach(private val llm: LlmProvider) {

    private val json = Json { ignoreUnknownKeys = true }

    /** Stream a translation of [text] from [sourceLang] into [targetLang]. */
    fun translateStream(text: String, sourceLang: String, targetLang: String): Flow<String> {
        val system = """
            You are a translation engine embedded in a live phone-call assistant.
            Translate the user's message from $sourceLang to $targetLang.
            Output ONLY the translation — no quotes, no notes, no romanization.
            Keep it natural and conversational, matching spoken register.
        """.trimIndent()
        return llm.chatStream(
            listOf(
                ChatMessage("system", system),
                ChatMessage("user", text),
            )
        )
    }

    /**
     * Suggest [count] short replies the learner could say next, phrased in
     * [replyLang]. Returns plain strings ready to read aloud.
     */
    suspend fun suggestReplies(
        history: List<Turn>,
        replyLang: String,
        count: Int = 3,
    ): List<String> {
        val transcript = history.joinToString("\n") { turn ->
            val who = if (turn.speaker == Speaker.ME) "Me" else "Them"
            "$who: ${turn.text}"
        }
        val system = """
            You help a language learner keep a phone conversation going in $replyLang.
            Based on the conversation so far, propose exactly $count natural replies the
            learner ("Me") could say next, written in $replyLang.
            Rules:
            - Keep each reply short and easy to say aloud (one or two sentences).
            - Vary them: e.g. one asks a question, one agrees, one moves the topic on.
            - Use everyday spoken phrasing, not textbook formality.
            - Return ONLY a JSON array of strings. No numbering, no extra text.
        """.trimIndent()

        val raw = llm.chatComplete(
            listOf(
                ChatMessage("system", system),
                ChatMessage("user", "Conversation so far:\n$transcript"),
            )
        )
        return parseReplies(raw, count)
    }

    private fun parseReplies(raw: String, count: Int): List<String> {
        val cleaned = raw.trim()
            .removePrefix("```json")
            .removePrefix("```")
            .removeSuffix("```")
            .trim()

        val start = cleaned.indexOf('[')
        val end = cleaned.lastIndexOf(']')
        if (start in 0 until end) {
            runCatching {
                json.decodeFromString<List<String>>(cleaned.substring(start, end + 1))
            }.getOrNull()?.let { return it.take(count) }
        }

        // Fallback: model returned lines instead of JSON. Strip bullets/numbering.
        return cleaned.lines()
            .map { it.trim().removePrefix("-").trim().replaceFirst(Regex("^\\d+[.)]\\s*"), "") }
            .filter { it.isNotBlank() }
            .take(count)
    }
}

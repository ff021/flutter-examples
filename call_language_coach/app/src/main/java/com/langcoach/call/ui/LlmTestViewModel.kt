package com.langcoach.call.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.langcoach.call.data.AppSettings
import com.langcoach.call.data.SettingsRepository
import com.langcoach.call.llm.ChatMessage
import com.langcoach.call.llm.ConversationCoach
import com.langcoach.call.llm.LlmConfig
import com.langcoach.call.llm.OpenAiCompatibleProvider
import com.langcoach.call.llm.Speaker
import com.langcoach.call.llm.Turn
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** UI state for the manual LLM test screen. */
data class LlmTestUiState(
    val inputText: String = "Hello, how has your day been so far?",
    val translation: String = "",
    val replies: List<String> = emptyList(),
    val busy: Boolean = false,
    val error: String? = null,
)

/**
 * Drives the LLM smoke-test screen: reads settings, builds a provider whose
 * config is always the latest saved values, and exercises both coach features.
 */
class LlmTestViewModel(
    private val settingsRepo: SettingsRepository,
) : ViewModel() {

    val settings: StateFlow<AppSettings> = settingsRepo.settings
        .stateIn(viewModelScope, SharingStarted.Eagerly, AppSettings())

    private val _ui = MutableStateFlow(LlmTestUiState())
    val ui: StateFlow<LlmTestUiState> = _ui

    // Provider reads config lazily, so edits in the settings sheet apply at once.
    private val provider = OpenAiCompatibleProvider(configProvider = {
        settings.value.let { LlmConfig(it.baseUrl, it.apiKey, it.model) }
    })
    private val coach = ConversationCoach(provider)

    fun onInputChange(text: String) {
        _ui.update { it.copy(inputText = text) }
    }

    fun saveSettings(updated: AppSettings) {
        viewModelScope.launch { settingsRepo.save(updated) }
    }

    /** Verify streaming works and see the other party's line translated into your language. */
    fun testTranslate() {
        val s = settings.value
        if (!s.isReady()) return
        _ui.update { it.copy(busy = true, error = null, translation = "") }
        viewModelScope.launch {
            runCatching {
                coach.translateStream(
                    text = _ui.value.inputText,
                    sourceLang = s.targetLang,
                    targetLang = s.myLang,
                ).collect { delta ->
                    _ui.update { it.copy(translation = it.translation + delta) }
                }
            }.onFailure { e ->
                _ui.update { it.copy(error = e.message ?: e.toString()) }
            }
            _ui.update { it.copy(busy = false) }
        }
    }

    /** Verify the reply-suggestion feature end to end. */
    fun testSuggestReplies() {
        val s = settings.value
        if (!s.isReady()) return
        _ui.update { it.copy(busy = true, error = null, replies = emptyList()) }
        viewModelScope.launch {
            runCatching {
                val history = listOf(Turn(Speaker.OTHER, _ui.value.inputText))
                coach.suggestReplies(history, replyLang = s.targetLang, count = 3)
            }.onSuccess { replies ->
                _ui.update { it.copy(replies = replies) }
            }.onFailure { e ->
                _ui.update { it.copy(error = e.message ?: e.toString()) }
            }
            _ui.update { it.copy(busy = false) }
        }
    }

    private fun AppSettings.isReady(): Boolean {
        if (baseUrl.isBlank() || apiKey.isBlank() || model.isBlank()) {
            _ui.update { it.copy(error = "请先在设置里填写 Base URL / API Key / Model") }
            return false
        }
        return true
    }

    class Factory(private val settingsRepo: SettingsRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T =
            LlmTestViewModel(settingsRepo) as T
    }
}

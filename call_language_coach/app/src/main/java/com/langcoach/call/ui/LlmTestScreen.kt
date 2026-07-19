package com.langcoach.call.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.langcoach.call.data.AppSettings

/**
 * Minimal smoke-test screen for the LLM stage. Not the final call UI — it only
 * exists to prove your NewAPI endpoint works: fill in settings, then translate
 * a line and generate reply suggestions.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LlmTestScreen(viewModel: LlmTestViewModel) {
    val ui by viewModel.ui.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()

    Scaffold(
        topBar = { TopAppBar(title = { Text("Call Coach · LLM 测试") }) }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(16.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            SettingsCard(settings = settings, onSave = viewModel::saveSettings)

            OutlinedTextField(
                value = ui.inputText,
                onValueChange = viewModel::onInputChange,
                label = { Text("对方说的话（${settings.targetLang}）") },
                modifier = Modifier.fillMaxWidth(),
            )

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = viewModel::testTranslate,
                    enabled = !ui.busy,
                    modifier = Modifier.weight(1f),
                ) { Text("翻译（练听力）") }
                Button(
                    onClick = viewModel::testSuggestReplies,
                    enabled = !ui.busy,
                    modifier = Modifier.weight(1f),
                ) { Text("给回复建议（练口语）") }
            }

            if (ui.busy) CircularProgressIndicator()

            ui.error?.let { err ->
                Card(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        "错误：$err",
                        color = MaterialTheme.colorScheme.error,
                        modifier = Modifier.padding(12.dp),
                    )
                }
            }

            if (ui.translation.isNotBlank()) {
                LabeledCard(title = "翻译（${settings.myLang}）", body = ui.translation)
            }

            if (ui.replies.isNotEmpty()) {
                Text("回复建议（照着念）", fontWeight = FontWeight.Bold)
                ui.replies.forEachIndexed { i, reply ->
                    LabeledCard(title = "建议 ${i + 1}", body = reply)
                }
            }
        }
    }
}

@Composable
private fun SettingsCard(settings: AppSettings, onSave: (AppSettings) -> Unit) {
    var baseUrl by remember(settings.baseUrl) { mutableStateOf(settings.baseUrl) }
    var apiKey by remember(settings.apiKey) { mutableStateOf(settings.apiKey) }
    var model by remember(settings.model) { mutableStateOf(settings.model) }
    var targetLang by remember(settings.targetLang) { mutableStateOf(settings.targetLang) }
    var myLang by remember(settings.myLang) { mutableStateOf(settings.myLang) }

    Card(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text("LLM 设置（NewAPI）", fontWeight = FontWeight.Bold)
            OutlinedTextField(
                value = baseUrl, onValueChange = { baseUrl = it },
                label = { Text("Base URL，如 https://xxx/v1") },
                modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
                value = apiKey, onValueChange = { apiKey = it },
                label = { Text("API Key") },
                modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
                value = model, onValueChange = { model = it },
                label = { Text("Model，如 gpt-4o-mini") },
                modifier = Modifier.fillMaxWidth(),
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = targetLang, onValueChange = { targetLang = it },
                    label = { Text("对方语言") },
                    modifier = Modifier.weight(1f),
                )
                OutlinedTextField(
                    value = myLang, onValueChange = { myLang = it },
                    label = { Text("我的语言") },
                    modifier = Modifier.weight(1f),
                )
            }
            OutlinedButton(
                onClick = { onSave(AppSettings(baseUrl.trim(), apiKey.trim(), model.trim(), targetLang.trim(), myLang.trim())) },
                modifier = Modifier.fillMaxWidth(),
            ) { Text("保存设置") }
        }
    }
}

@Composable
private fun LabeledCard(title: String, body: String) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(12.dp)) {
            Text(title, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelLarge)
            Spacer(Modifier.height(4.dp))
            Text(body, style = MaterialTheme.typography.bodyLarge)
        }
    }
}

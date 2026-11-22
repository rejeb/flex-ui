/*
 * Copyright 2026 rbenrejeb
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package io.github.rejeb.flexui.privacy

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import io.github.rejeb.flexui.R
import io.github.rejeb.flexui.core.privacy.AssistantStatus
import io.github.rejeb.flexui.core.privacy.AssistantStatus.State
import io.github.rejeb.flexui.core.settings.AssistantStep
import io.github.rejeb.flexui.core.settings.FlexSettings
import io.github.rejeb.flexui.home.HomeUiState
import io.github.rejeb.flexui.panel.Glyphs
import io.github.rejeb.flexui.panel.system.startFirst
import io.github.rejeb.flexui.settings.NavRow
import io.github.rejeb.flexui.settings.SettingsGroup
import io.github.rejeb.flexui.settings.SwitchRow

/**
 * Privacy: the "No assistant" switch, its status and steps, and Gemini inside Google's apps (an account setting).
 * Flex UI can't change these itself: Android asks the user, so each step opens the screen that does it.
 */
@Composable
internal fun PrivacyScreen(state: HomeUiState, onChange: ((FlexSettings) -> FlexSettings) -> Unit, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    Column(modifier.verticalScroll(rememberScrollState())) {
        NoAssistantGroup(state, onChange)
        Text(
            stringResource(R.string.privacy_never), Modifier.padding(horizontal = 20.dp, vertical = 8.dp),
            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        SettingsGroup(stringResource(R.string.privacy_google_title)) {
            NavRow(stringResource(R.string.privacy_google_row), stringResource(R.string.privacy_google_sub), false) {
                context.startFirst(listOf(AssistantIntents.googleAccount()))
            }
        }
        Text(
            stringResource(R.string.privacy_google_note), Modifier.padding(horizontal = 20.dp, vertical = 8.dp),
            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

/** The "No assistant" switch, then while it's on, the status and the checklist. Also the walkthrough's Privacy step. */
@Composable
internal fun NoAssistantGroup(state: HomeUiState, onChange: ((FlexSettings) -> FlexSettings) -> Unit) {
    val s = state.settings
    SettingsGroup(null) {
        SwitchRow(stringResource(R.string.privacy_no_assistant), stringResource(R.string.privacy_no_assistant_sub), s.noAssistant) { on ->
            // Switched on again: what was done before counts afresh (a Gemini turned back on by choice isn't a warning).
            onChange { it.copy(noAssistant = on, assistantSeenDone = if (on) emptySet() else it.assistantSeenDone) }
        }
    }
    val status = state.assistant
    if (s.noAssistant && status != null) {
        StatusCard(status)
        AssistantChecklist(status, state.geminiInstalled, onConfirm = { step -> onChange { it.copy(assistantConfirmed = it.assistantConfirmed + step) } })
    }
}

/** "No assistant is active", "N steps left", or what came back. */
@Composable
private fun StatusCard(status: AssistantStatus) {
    if (status.state == State.OFF) return
    val colours = MaterialTheme.colorScheme
    val (container, content) = when (status.state) {
        State.BROKEN -> colours.errorContainer to colours.onErrorContainer
        State.DONE -> colours.primaryContainer to colours.onPrimaryContainer
        else -> colours.surfaceContainerHigh to colours.onSurface
    }
    val left = status.steps.count { !it.done }
    val (title, body) = when (status.state) {
        State.DONE -> stringResource(R.string.privacy_done) to stringResource(R.string.privacy_done_body)
        State.BROKEN -> if (status.geminiBack) stringResource(R.string.privacy_gemini_back) to stringResource(R.string.privacy_gemini_back_body)
        else stringResource(R.string.privacy_assistant_back) to stringResource(R.string.privacy_assistant_back_body)
        else -> pluralStringResource(R.plurals.privacy_steps_left, left, left) to stringResource(R.string.privacy_pending_body)
    }
    Card(
        Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp).testTag("assistantStatus"),
        colors = CardDefaults.cardColors(containerColor = container, contentColor = content),
    ) {
        Row(Modifier.padding(16.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Icon(when (status.state) { State.DONE -> Glyphs.shield; State.BROKEN -> Glyphs.warn; else -> Glyphs.info }, null, Modifier.size(24.dp))
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(title, style = MaterialTheme.typography.titleMedium)
                Text(body, style = MaterialTheme.typography.bodyMedium)
            }
        }
    }
}

/** The warning names Gemini when it came back; otherwise an assistant app did. */
internal val AssistantStatus.geminiBack: Boolean get() = steps.any { it.step == AssistantStep.GEMINI_OFF && it.undone }

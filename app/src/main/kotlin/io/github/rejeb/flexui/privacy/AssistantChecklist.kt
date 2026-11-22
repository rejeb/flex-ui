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

import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import io.github.rejeb.flexui.R
import io.github.rejeb.flexui.core.privacy.AssistantStatus
import io.github.rejeb.flexui.core.privacy.PowerButtonHelp
import io.github.rejeb.flexui.core.privacy.StepStatus
import io.github.rejeb.flexui.core.privacy.brandOf
import io.github.rejeb.flexui.core.settings.AssistantStep
import io.github.rejeb.flexui.panel.Glyphs
import io.github.rejeb.flexui.panel.system.startFirst

/**
 * The three steps, each opening Android's screen for it. Done steps say so; a step Android won't report asks the user
 * ([onConfirm] keeps the answer). Flex UI checks again whenever the user comes back.
 */
@Composable
internal fun AssistantChecklist(status: AssistantStatus, geminiInstalled: Boolean, onConfirm: (AssistantStep) -> Unit, modifier: Modifier = Modifier) {
    Column(modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        status.steps.forEachIndexed { i, st -> StepRow(i + 1, st, geminiInstalled, onConfirm) }
    }
}

@Composable
private fun StepRow(n: Int, st: StepStatus, geminiInstalled: Boolean, onConfirm: (AssistantStep) -> Unit) {
    val context = LocalContext.current
    val brand = remember { brandOf(Build.MANUFACTURER.orEmpty()) }
    val text = when (st.step) {
        AssistantStep.NONE -> StepText(R.string.step_none_title, stringResource(R.string.step_none_path), R.string.step_none_open, R.string.step_none_ask, R.string.step_none_yes)
        AssistantStep.GEMINI_OFF -> StepText(
            R.string.step_gemini_title, stringResource(if (geminiInstalled) R.string.step_gemini_path else R.string.step_gemini_missing), R.string.step_gemini_open, null, null,
        )
        AssistantStep.POWER_BUTTON -> StepText(R.string.step_power_title, PowerButtonHelp.pathFor(brand), R.string.step_power_open, R.string.step_power_ask, R.string.step_power_yes)
    }
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        val colours = MaterialTheme.colorScheme
        Box(
            Modifier.size(28.dp).background(if (st.done) colours.primary else colours.surfaceContainerHighest, CircleShape).clearAndSetSemantics { },
            contentAlignment = Alignment.Center,
        ) {
            if (st.done) Icon(Glyphs.tick, null, Modifier.size(18.dp), tint = colours.onPrimary)
            else Text("$n", style = MaterialTheme.typography.labelLarge)
        }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(stringResource(text.title), style = MaterialTheme.typography.titleSmall)
            Text(text.path, style = MaterialTheme.typography.bodySmall, color = colours.onSurfaceVariant)
            if (st.done) {
                Text(stringResource(R.string.step_done), style = MaterialTheme.typography.labelLarge, color = colours.primary, fontWeight = FontWeight.SemiBold)
            } else {
                Button(onClick = { context.startFirst(AssistantIntents.all(st.step)) }, Modifier.padding(top = 4.dp)) {
                    Icon(Glyphs.external, null, Modifier.size(18.dp).padding(end = 6.dp)); Text(stringResource(text.open))
                }
                if (st.needsConfirm && text.ask != null && text.yes != null) {
                    Text(stringResource(text.ask), Modifier.padding(top = 4.dp), style = MaterialTheme.typography.bodyMedium)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = { onConfirm(st.step) }) { Text(stringResource(text.yes)) }
                        if (st.step == AssistantStep.POWER_BUTTON) TextButton(onClick = { onConfirm(st.step) }) { Text(stringResource(R.string.step_power_missing)) }
                    }
                }
            }
        }
    }
}

private class StepText(val title: Int, val path: String, val open: Int, val ask: Int?, val yes: Int?)

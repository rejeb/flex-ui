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

package io.github.rejeb.flexui.home

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import io.github.rejeb.flexui.R
import io.github.rejeb.flexui.core.privacy.AssistantStatus
import io.github.rejeb.flexui.panel.Glyphs
import io.github.rejeb.flexui.privacy.geminiBack

/** On the home screen when a "No assistant" step came undone (Flex UI checks whenever you come home): Fix opens Privacy. */
@Composable
internal fun AssistantChip(state: HomeUiState, onFix: () -> Unit, modifier: Modifier = Modifier) {
    val a = state.assistant ?: return
    if (a.state != AssistantStatus.State.BROKEN) return
    val colours = MaterialTheme.colorScheme
    val shape = if (state.tokens.squareCorners) RectangleShape else RoundedCornerShape(16.dp)
    Row(
        modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 6.dp).heightIn(min = 48.dp)
            .background(colours.errorContainer, shape)
            .clickable(role = Role.Button, onClickLabel = stringResource(R.string.assistant_chip_fix_label), onClick = onFix)
            .padding(horizontal = 14.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Icon(Glyphs.warn, null, Modifier.size(20.dp), tint = colours.onErrorContainer)
        Text(
            stringResource(if (a.geminiBack) R.string.privacy_gemini_back else R.string.privacy_assistant_back), Modifier.weight(1f),
            style = MaterialTheme.typography.bodyMedium, color = colours.onErrorContainer,
        )
        Text(stringResource(R.string.assistant_chip_fix), style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold, color = colours.onErrorContainer)
    }
}

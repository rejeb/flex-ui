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

package io.github.rejeb.flexui.settings

import io.github.rejeb.flexui.theme.flexSwitchColors
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.text
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import io.github.rejeb.flexui.R

/** A screen's title; with [onBack], a back arrow before it that does what Back does, read as [backLabel]. */
@Composable
internal fun ScreenTitle(title: String, onBack: (() -> Unit)? = null, backLabel: String = stringResource(R.string.settings_back)) {
    Row(
        Modifier.padding(start = if (onBack != null) 4.dp else 16.dp, end = 16.dp, top = 12.dp, bottom = 12.dp).heightIn(min = 48.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (onBack != null) BackButton(onBack, backLabel)
        Text(title, Modifier.padding(start = if (onBack != null) 4.dp else 0.dp).semantics { heading() }, style = MaterialTheme.typography.headlineSmall)
    }
}

/** A 48 dp ← read as [label]; drawn here, as the app has no icon library. */
@Composable
private fun BackButton(onClick: () -> Unit, label: String) {
    IconButton(onClick = onClick, modifier = Modifier.testTag("settingsBack").semantics { contentDescription = label }) {
        val colour = LocalContentColor.current
        Canvas(Modifier.size(18.dp)) {
            val stroke = 2.dp.toPx()
            backArrowLines(size.width, size.height, layoutDirection == LayoutDirection.Rtl).forEach { (from, to) ->
                drawLine(colour, from, to, stroke, StrokeCap.Round)
            }
        }
    }
}

/** A 48 dp × read as "Close settings": the settings list's way out. Drawn, like the ←. */
@Composable
internal fun CloseButton(onClick: () -> Unit) {
    val label = stringResource(R.string.settings_close)
    IconButton(onClick = onClick, modifier = Modifier.testTag("settingsClose").semantics { contentDescription = label }) {
        val colour = LocalContentColor.current
        Canvas(Modifier.size(16.dp)) {
            val stroke = 2.dp.toPx()
            drawLine(colour, Offset.Zero, Offset(size.width, size.height), stroke, StrokeCap.Round)
            drawLine(colour, Offset(size.width, 0f), Offset(0f, size.height), stroke, StrokeCap.Round)
        }
    }
}

/**
 * The ←'s three strokes in a [width] × [height] box, each starting at the tip: the shaft and the two sides of the head.
 * The tip is on the left, or on the right for right-to-left languages, where "back" points the other way.
 */
internal fun backArrowLines(width: Float, height: Float, rtl: Boolean): List<Pair<Offset, Offset>> {
    val tip = Offset(if (rtl) width else 0f, height / 2)
    val head = if (rtl) width - height / 2 else height / 2
    return listOf(
        tip to Offset(if (rtl) 0f else width, height / 2),
        tip to Offset(head, 0f),
        tip to Offset(head, height),
    )
}

/** A row's › at its end: the screen it opens. Drawn, like the ←, and pointing the other way in right-to-left languages. */
@Composable
internal fun Chevron() {
    val colour = MaterialTheme.colorScheme.onSurfaceVariant
    Canvas(Modifier.size(width = 7.dp, height = 12.dp)) {
        val stroke = 2.dp.toPx()
        chevronLines(size.width, size.height, layoutDirection == LayoutDirection.Rtl).forEach { (from, to) -> drawLine(colour, from, to, stroke, StrokeCap.Round) }
    }
}

/** The ›'s two strokes in a [width] × [height] box, each ending at the tip: on the right, or on the left in right-to-left. */
internal fun chevronLines(width: Float, height: Float, rtl: Boolean): List<Pair<Offset, Offset>> {
    val tip = Offset(if (rtl) 0f else width, height / 2)
    val back = if (rtl) width else 0f
    return listOf(Offset(back, 0f) to tip, Offset(back, height) to tip)
}

/** A titled block of rows on one card, like the prototype's groups. */
@Composable
internal fun SettingsGroup(title: String?, content: @Composable ColumnScope.() -> Unit) {
    Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp)) {
        if (title != null) {
            Text(title, Modifier.padding(start = 4.dp, bottom = 6.dp).semantics { heading() }, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
        }
        Surface(shape = MaterialTheme.shapes.large, color = MaterialTheme.colorScheme.surfaceContainer) { Column(content = content) }
    }
}

private val rowColours @Composable get() = ListItemDefaults.colors(containerColor = Color.Transparent)

/** A row that opens a screen. */
@Composable
internal fun NavRow(title: String, sub: String?, selected: Boolean, trailing: (@Composable () -> Unit)? = null, onClick: () -> Unit) {
    ListItem(
        headlineContent = { Text(title) },
        supportingContent = sub?.let { { Text(it) } },
        trailingContent = trailing,
        modifier = Modifier.selectable(selected, role = Role.Button, onClick = onClick)
            .then(if (selected) Modifier.background(MaterialTheme.colorScheme.secondaryContainer) else Modifier),
        colors = rowColours,
    )
}

/** A row with a switch; the whole row toggles it. */
@Composable
internal fun SwitchRow(title: String, sub: String?, checked: Boolean, onChange: (Boolean) -> Unit) {
    ListItem(
        headlineContent = { Text(title) },
        supportingContent = sub?.let { { Text(it) } },
        trailingContent = { Switch(checked, onCheckedChange = null, colors = flexSwitchColors()) },
        modifier = Modifier.toggleable(checked, role = Role.Switch, onValueChange = onChange),
        colors = rowColours,
    )
}

/** One of several choices (a radio button), with an optional [trailing] picture of it at the end. */
@Composable
internal fun ChoiceRow(title: String, note: String?, selected: Boolean, trailing: (@Composable () -> Unit)? = null, onClick: () -> Unit) {
    ListItem(
        headlineContent = { Text(title) },
        supportingContent = note?.let { { Text(it) } },
        leadingContent = { RadioButton(selected, onClick = null) },
        trailingContent = trailing,
        modifier = Modifier.selectable(selected, role = Role.RadioButton, onClick = onClick),
        colors = rowColours,
    )
}

/**
 * A label and a row of segments, like the prototype's "Columns [4][5][6]". Each segment shows [shown] and is read
 * (and found) as [spoken]: "4" is "4 columns".
 */
@Composable
internal fun <T> Segments(label: String, options: List<T>, selected: T, shown: (T) -> String, spoken: @Composable (T) -> String, onPick: (T) -> Unit) {
    Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(label, Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
        val shape = RoundedCornerShape(50)
        Row(Modifier.selectableGroup().clip(shape).border(1.dp, MaterialTheme.colorScheme.outline, shape), horizontalArrangement = Arrangement.Center) {
            options.forEach { o ->
                val on = o == selected
                val said = spoken(o)
                Box(
                    Modifier.selectable(on, role = Role.RadioButton, onClick = { onPick(o) })
                        .background(if (on) MaterialTheme.colorScheme.secondaryContainer else Color.Transparent)
                        .heightIn(min = 48.dp).widthIn(min = 44.dp).padding(horizontal = 10.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        shown(o), Modifier.clearAndSetSemantics { text = AnnotatedString(said) },
                        color = if (on) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.onSurface,
                        style = MaterialTheme.typography.labelLarge,
                    )
                }
            }
        }
    }
}

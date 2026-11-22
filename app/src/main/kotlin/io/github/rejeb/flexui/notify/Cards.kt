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

package io.github.rejeb.flexui.notify

import androidx.compose.ui.graphics.Color
import io.github.rejeb.flexui.theme.inkShadow
import io.github.rejeb.flexui.theme.inkEdge
import io.github.rejeb.flexui.theme.LocalFlexTokens
import io.github.rejeb.flexui.core.settings.Style
import androidx.compose.ui.graphics.Shape
import androidx.compose.animation.core.animate
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import io.github.rejeb.flexui.R
import io.github.rejeb.flexui.core.notify.AppGroup
import io.github.rejeb.flexui.core.notify.NotificationItem
import io.github.rejeb.flexui.core.notify.NotificationRules
import io.github.rejeb.flexui.core.notify.stacks
import io.github.rejeb.flexui.core.settings.CardStyle
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.math.sign

/** How long ago [postedAt] was, read against [now] ("now", "5m ago", ...). */
internal fun agoText(postedAt: Long, now: Long): String = NotificationRules.ago((now - postedAt) / 60_000)

/**
 * The notification cards in one of the five styles, as the prototype draws them, newest first:
 * - Compact: one row each, like Android.
 * - Bubbles: a conversation bubble with the sender's initial.
 * - By app (STACKED): one card per app with its newest notification and "+N more"; a tap spreads the app's
 *   notifications under its name and "Show less" folds them, as Stacks does.
 * - Minimal: one line each, no icons.
 * - Stacks: one stack per app, the newest card in front with up to two peeking behind; a tap fans it out and
 *   "Show less" folds it; each stack has a clear ×.
 *
 * A tap opens a notification; × or a sideways swipe dismisses it (a group's × or swipe dismisses the group).
 * [appName] and [icon] say whose notification it is; lists of one app leave them out.
 */
@Composable
fun Cards(
    style: CardStyle,
    items: List<NotificationItem>,
    onOpen: (String) -> Unit,
    onDismiss: (List<String>) -> Unit,
    modifier: Modifier = Modifier,
    appName: (NotificationItem) -> String? = { null },
    icon: @Composable (NotificationItem, Dp) -> Unit = { _, _ -> },
) {
    val listed = remember(items) { NotificationRules.listable(items).sortedByDescending { it.postedAt } }
    val now = remember(items) { System.currentTimeMillis() }
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        if (listed.isEmpty()) {
            Text(stringResource(R.string.notify_none), Modifier.padding(16.dp), style = MaterialTheme.typography.bodyMedium)
            return@Column
        }
        val one = @Composable { n: NotificationItem, content: @Composable () -> Unit ->
            key(n.key) { SwipeToDismiss({ onDismiss(listOf(n.key)) }, Modifier.testTag("card-${n.key}")) { content() } }
        }
        when (style) {
            CardStyle.COMPACT -> listed.forEach { n ->
                one(n) { CompactCard(n, now, onOpen, onDismiss, Modifier.cardSurface(), appName(n)) { icon(n, 32.dp) } }
            }
            CardStyle.BUBBLES -> listed.forEach { n -> one(n) { BubbleCard(n, now, appName(n), onOpen, onDismiss) } }
            CardStyle.MINIMAL -> listed.forEach { n -> one(n) { MinimalRow(n, now, onOpen) } }
            CardStyle.STACKED -> GroupList(listed, now, appName, onOpen, onDismiss, icon)
            CardStyle.STACKS -> StackList(listed, now, appName, onOpen, onDismiss, icon)
        }
    }
}

/** Notification cards are rounded in every theme, Big Board's too (owner, 2026-11-22); Material's medium corner. */
internal val NotificationCardShape = RoundedCornerShape(12.dp)

/**
 * A card's own surface: a step above the section it sits in; clipped, so a tap's ripple keeps the corners. Ink: no
 * fill, a black outline.
 */
@Composable
private fun Modifier.cardSurface(): Modifier = cardFill(NotificationCardShape)

/**
 * A stacked card's surface. Ink's are filled (the prototype's `.st-card` and `.peek`), not only outlined: the cards
 * peeking behind must not show through the front one, which also gets a small hard shadow.
 */
@Composable
private fun Modifier.stackSurface(front: Boolean): Modifier {
    val t = LocalFlexTokens.current
    if (t.style != Style.INK) return cardSurface()
    val shape = NotificationCardShape
    return (if (front) inkShadow(t, shape, 3.dp) else this).clip(shape).background(Color(if (front) t.surface else t.surface2)).inkEdge(t, shape)
}

@Composable
private fun Modifier.cardFill(shape: Shape): Modifier {
    val t = LocalFlexTokens.current
    return if (t.style == Style.INK) clip(shape).inkEdge(t, shape) else clip(shape).background(MaterialTheme.colorScheme.surfaceContainerHighest)
}

/**
 * The Compact card: its title and time (and app, when given) over its text, and a × that dismisses it. A tap
 * opens it. [leading] is the app's icon in lists that mix apps; a popup leaves it out.
 */
@Composable
internal fun CompactCard(
    item: NotificationItem,
    now: Long,
    onOpen: (String) -> Unit,
    onDismiss: (List<String>) -> Unit,
    modifier: Modifier = Modifier,
    appName: String? = null,
    leading: (@Composable () -> Unit)? = null,
) {
    Row(
        modifier.fillMaxWidth().heightIn(min = 56.dp).clickable { onOpen(item.key) }.padding(start = 16.dp, top = 8.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        leading?.invoke()
        Column(Modifier.weight(1f)) {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(item.title, Modifier.weight(1f, fill = false), style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(listOfNotNull(appName, agoText(item.postedAt, now)).joinToString(" · "), style = MaterialTheme.typography.bodySmall, maxLines = 1)
            }
            if (item.text.isNotBlank()) Text(item.text, style = MaterialTheme.typography.bodyMedium, maxLines = 2, overflow = TextOverflow.Ellipsis)
        }
        DismissButton { onDismiss(listOf(item.key)) }
    }
}

/** Bubbles: the sender's initial in a circle, and the message in a bubble. */
@Composable
private fun BubbleCard(item: NotificationItem, now: Long, appName: String?, onOpen: (String) -> Unit, onDismiss: (List<String>) -> Unit) {
    Row(Modifier.fillMaxWidth().clickable { onOpen(item.key) }.padding(start = 8.dp, top = 4.dp, bottom = 4.dp), verticalAlignment = Alignment.Top, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        val initial = item.title.trimStart('@', '#').firstOrNull()?.uppercaseChar()?.toString().orEmpty()
        Box(Modifier.size(36.dp).background(MaterialTheme.colorScheme.primaryContainer, CircleShape), contentAlignment = Alignment.Center) {
            Text(initial, color = MaterialTheme.colorScheme.onPrimaryContainer, style = MaterialTheme.typography.titleSmall)
        }
        Column(
            Modifier.weight(1f).cardFill(RoundedCornerShape(4.dp, 18.dp, 18.dp, 18.dp)).padding(horizontal = 12.dp, vertical = 8.dp),
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(item.title, Modifier.weight(1f, fill = false), style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(listOfNotNull(appName, agoText(item.postedAt, now)).joinToString(" · "), style = MaterialTheme.typography.bodySmall, maxLines = 1)
            }
            if (item.text.isNotBlank()) Text(item.text, style = MaterialTheme.typography.bodyMedium, maxLines = 3, overflow = TextOverflow.Ellipsis)
        }
        DismissButton { onDismiss(listOf(item.key)) }
    }
}

/** Minimal: who, what and when on one line; dismissed by a swipe (or TalkBack's Dismiss action). */
@Composable
private fun MinimalRow(item: NotificationItem, now: Long, onOpen: (String) -> Unit) {
    Row(Modifier.fillMaxWidth().heightIn(min = 48.dp).clickable { onOpen(item.key) }.padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(item.title, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Text(item.text, Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Text(agoText(item.postedAt, now), style = MaterialTheme.typography.bodySmall, maxLines = 1)
    }
}

/**
 * By app: each app's card, folded (its newest notification and "+N more") or spread (every notification under the
 * app's name). A tap on a folded card spreads it, or opens the notification when it's the app's only one.
 */
@Composable
private fun GroupList(
    listed: List<NotificationItem>, now: Long, appName: (NotificationItem) -> String?,
    onOpen: (String) -> Unit, onDismiss: (List<String>) -> Unit, icon: @Composable (NotificationItem, Dp) -> Unit,
) {
    var expanded by remember { mutableStateOf(emptySet<String>()) }
    stacks(listed, expanded).forEach { stack ->
        key(stack.key) {
            val g = stack.group
            val name = appName(g.items.first())
            val clear = { onDismiss(g.items.map { it.key }) }
            if (stack.expanded) {
                Column(Modifier.fillMaxWidth().testTag("group-${stack.key}"), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    SpreadHeader(name, stack.key, onLess = { expanded = expanded - stack.key }, onClear = clear)
                    g.items.forEach { n ->
                        key(n.key) {
                            SwipeToDismiss({ onDismiss(listOf(n.key)) }, Modifier.testTag("card-${n.key}")) {
                                CompactCard(n, now, onOpen, onDismiss, Modifier.cardSurface()) { icon(n, 32.dp) }
                            }
                        }
                    }
                }
            } else {
                val many = g.items.size > 1
                SwipeToDismiss(clear) {
                    GroupCard(
                        g, now, name, onDismiss, icon, Modifier.testTag("group-${stack.key}"),
                        tapLabel = if (many) stringResource(R.string.notify_show_all) else null,
                    ) { if (many) expanded = expanded + stack.key else onOpen(g.items.first().key) }
                }
            }
        }
    }
}

/** A spread app's name, "Show less" and a × that clears the app (tagged `clear-<key>`). */
@Composable
private fun SpreadHeader(name: String?, key: String, onLess: () -> Unit, onClear: () -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(name.orEmpty(), Modifier.weight(1f).padding(start = 8.dp), style = MaterialTheme.typography.titleSmall, maxLines = 1)
        TextButton(onClick = onLess) { Text(stringResource(R.string.notify_show_less)) }
        DismissButton(Modifier.testTag("clear-$key"), clearLabel(name), onClear)
    }
}

/** By app, folded: the app's newest notification, how many more there are, and a × for the whole app. */
@Composable
private fun GroupCard(
    g: AppGroup, now: Long, appName: String?, onDismiss: (List<String>) -> Unit, icon: @Composable (NotificationItem, Dp) -> Unit,
    modifier: Modifier = Modifier, tapLabel: String? = null, onTap: () -> Unit,
) {
    val newest = g.items.first()
    Column(modifier.fillMaxWidth().cardSurface().clickable(onClickLabel = tapLabel, onClick = onTap).padding(start = 16.dp, bottom = 12.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            icon(newest, 20.dp)
            if (appName != null) Text(appName, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold, maxLines = 1)
            Text(agoText(newest.postedAt, now), Modifier.weight(1f), style = MaterialTheme.typography.bodySmall, maxLines = 1)
            DismissButton(label = clearLabel(appName)) { onDismiss(g.items.map { it.key }) }
        }
        Text(newest.title, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
        if (newest.text.isNotBlank()) Text(newest.text, style = MaterialTheme.typography.bodyMedium, maxLines = 2, overflow = TextOverflow.Ellipsis)
        if (g.items.size > 1) Text(pluralStringResource(R.plurals.notify_more, g.items.size - 1, g.items.size - 1), Modifier.padding(top = 4.dp), style = MaterialTheme.typography.labelMedium)
    }
}

/** Stacks: each app's stack, folded (newest in front, two peeking) or fanned out. */
@Composable
private fun StackList(
    listed: List<NotificationItem>, now: Long, appName: (NotificationItem) -> String?,
    onOpen: (String) -> Unit, onDismiss: (List<String>) -> Unit, icon: @Composable (NotificationItem, Dp) -> Unit,
) {
    var expanded by remember { mutableStateOf(emptySet<String>()) }
    stacks(listed, expanded).forEach { stack ->
        key(stack.key) {
            val items = stack.group.items
            val name = appName(items.first())
            val clear = { onDismiss(items.map { it.key }) }
            if (stack.expanded) {
                Column(Modifier.fillMaxWidth().testTag("stack-${stack.key}"), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    SpreadHeader(name, stack.key, onLess = { expanded = expanded - stack.key }, onClear = clear)
                    items.forEach { n ->
                        key(n.key) {
                            SwipeToDismiss({ onDismiss(listOf(n.key)) }, Modifier.testTag("card-${n.key}")) {
                                StackCard(n, now, name, Modifier.cardSurface().clickable { onOpen(n.key) }, icon)
                            }
                        }
                    }
                }
            } else {
                val many = items.size > 1
                val spoken = if (many) {
                    if (name != null) pluralStringResource(R.plurals.notify_stack_from, items.size, items.size, name)
                    else pluralStringResource(R.plurals.notify_stack, items.size, items.size)
                } else null
                SwipeToDismiss(clear) {
                    Box(Modifier.fillMaxWidth().padding(bottom = 6.dp * stack.peeks)) {
                        Box(
                            Modifier.matchParentSize().testTag("stack-${stack.key}")
                                .semantics { if (spoken != null) contentDescription = spoken }
                                .clickable { if (many) expanded = expanded + stack.key else onOpen(items.first().key) },
                        )
                        // The cards peeking behind: narrower and lower, fading.
                        for (i in stack.peeks downTo 1) {
                            Box(
                                Modifier.matchParentSize().padding(horizontal = 10.dp * i).offset(y = 6.dp * i).testTag("peek")
                                    .graphicsLayer { alpha = 1f - 0.3f * i }.stackSurface(front = false),
                            )
                        }
                        StackCard(items.first(), now, name, Modifier.stackSurface(front = true), icon)
                        DismissButton(Modifier.align(Alignment.TopEnd).testTag("clear-${stack.key}"), clearLabel(name), clear)
                    }
                }
            }
        }
    }
}

/** One card of a stack: the app and time over the title and text. */
@Composable
private fun StackCard(n: NotificationItem, now: Long, appName: String?, modifier: Modifier, icon: @Composable (NotificationItem, Dp) -> Unit) {
    Column(modifier.fillMaxWidth().padding(start = 16.dp, end = 48.dp, top = 12.dp, bottom = 12.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            icon(n, 18.dp)
            Text(listOfNotNull(appName, agoText(n.postedAt, now)).joinToString(" · "), style = MaterialTheme.typography.bodySmall, maxLines = 1)
        }
        Text(n.title, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
        if (n.text.isNotBlank()) Text(n.text, style = MaterialTheme.typography.bodyMedium, maxLines = 2, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
private fun clearLabel(appName: String?): String = if (appName != null) stringResource(R.string.notify_clear_app, appName) else stringResource(R.string.notify_clear)

/**
 * [content] follows a sideways drag; let go past about a third of its width (or flung that way) and it slides out
 * and [onDismiss] runs, otherwise it springs back. TalkBack gets a Dismiss action instead.
 */
@Composable
internal fun SwipeToDismiss(onDismiss: () -> Unit, modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    // One value, moved by the finger and then by the slide-out or spring-back.
    var dragged by remember { mutableFloatStateOf(0f) }
    var width by remember { mutableIntStateOf(0) }
    val label = stringResource(R.string.notify_dismiss)
    Box(
        modifier.onSizeChanged { width = it.width }
            .semantics { customActions = listOf(CustomAccessibilityAction(label) { onDismiss(); true }) }
            .draggable(
                rememberDraggableState { d -> dragged += d },
                Orientation.Horizontal,
                onDragStopped = { velocity ->
                    val flung = abs(velocity) > FLING && sign(velocity) == sign(dragged)
                    val out = width > 0 && dragged != 0f && (abs(dragged) > width * 0.35f || flung)
                    animate(dragged, if (out) sign(dragged) * width else 0f) { v, _ -> dragged = v }
                    if (out) onDismiss()
                },
            )
            .offset { IntOffset(dragged.roundToInt(), 0) }
            .graphicsLayer { alpha = if (width > 0) 1f - (abs(dragged) / width).coerceAtMost(1f) * 0.7f else 1f },
    ) { content() }
}

/** A fling at least this fast (px/s) dismisses even a short swipe. */
private const val FLING = 1500f

/** A × of 48 dp, read by TalkBack as [label]. */
@Composable
internal fun DismissButton(modifier: Modifier = Modifier, label: String = stringResource(R.string.notify_dismiss), onClick: () -> Unit) {
    IconButton(onClick = onClick, modifier = modifier.semantics { contentDescription = label }) {
        val colour = LocalContentColor.current
        Canvas(Modifier.size(14.dp)) {
            val w = 1.8.dp.toPx()
            drawLine(colour, Offset.Zero, Offset(size.width, size.height), w, StrokeCap.Round)
            drawLine(colour, Offset(size.width, 0f), Offset(0f, size.height), w, StrokeCap.Round)
        }
    }
}

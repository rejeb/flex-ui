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

package io.github.rejeb.flexui.setup

import androidx.compose.runtime.LaunchedEffect
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import io.github.rejeb.flexui.R
import io.github.rejeb.flexui.core.settings.FlexSettings
import io.github.rejeb.flexui.core.setup.Need
import io.github.rejeb.flexui.core.setup.SetupRules
import io.github.rejeb.flexui.core.setup.SetupStep
import io.github.rejeb.flexui.core.setup.SetupWalk
import io.github.rejeb.flexui.core.setup.WalkMode
import io.github.rejeb.flexui.home.HomeUiState
import io.github.rejeb.flexui.panel.Glyphs
import io.github.rejeb.flexui.settings.ScreenTitle

/** What the walkthrough's buttons do; the activity wires them to [SetupViewModel] and Android's screens. */
data class SetupActions(
    val next: () -> Unit = {},
    val back: () -> Unit = {},
    val allow: () -> Unit = {},
    val notNow: () -> Unit = {},
    val keepOff: () -> Unit = {},
    val dismiss: () -> Unit = {},
    val askOne: (Need) -> Unit = {},
    /** Opens Android's screen or dialog for the walk's `opening`. */
    val open: (Need) -> Unit = {},
    val appInfo: () -> Unit = {},
    val done: () -> Unit = {},
    /** The ← beside the title: back to the settings, as Back does. */
    val leave: () -> Unit = {},
)

/**
 * The walkthrough's buttons on this view model. [launch] opens Android's screen or dialog and says whether anything
 * opened; when nothing did, the popup says so. Shared by the activity and the tests.
 *
 * Next opens Android's screens and dialogs at once (owner, 2026-12-06: one tap, not Next then Allow), through the
 * walk's `opening`. [viaAppInfo]: Android would only open Flex UI's App info (a permission refused for good), so the
 * popup explains first.
 */
internal fun SetupViewModel.actions(launch: (Need) -> Boolean, viaAppInfo: (Need) -> Boolean = { false }, appInfo: () -> Unit): SetupActions = SetupActions(
    next = this::next,
    back = this::back,
    allow = this::allow,
    open = { need ->
        if (walk.value?.quiet == true && viaAppInfo(need)) {
            loud()
        } else {
            opened()
            if (!launch(need)) unopened()
        }
    },
    notNow = this::notNow, keepOff = this::keepOff, dismiss = this::dismiss, askOne = this::askOne, appInfo = appInfo, done = this::done,
    leave = this::leave,
)

/** The walkthrough's widest column: on tablets and unfolded phones it stays one centred column. */
private val MAX_WIDTH = 560.dp

/**
 * The walkthrough over the settings: one step at a time (or the fix), with a popup per permission over it.
 * Settings changed here are saved as they change, through [onChange].
 */
@Composable
internal fun SetupScreen(
    walk: SetupWalk,
    state: HomeUiState,
    on: Set<Need>,
    asksPost: Boolean,
    postDialog: Boolean,
    actions: SetupActions,
    onChange: ((FlexSettings) -> FlexSettings) -> Unit,
    modifier: Modifier = Modifier,
) {
    BackHandler(walk.sheet != null) { actions.dismiss() }
    // The walk asks for Android's screen or dialog: opened once, then the walk waits for the return.
    LaunchedEffect(walk.opening) { walk.opening?.let(actions.open) }
    Box(modifier.fillMaxSize()) {
        // Under an open popup the step is out of TalkBack's reach, as under a dialog.
        val modal = if (walk.sheet != null) Modifier.clearAndSetSemantics {} else Modifier
        Column(Modifier.align(Alignment.TopCenter).widthIn(max = MAX_WIDTH).fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing).then(modal)) {
            // Opened by mistake: a way back besides the Back gesture (owner).
            ScreenTitle(stringResource(walk.mode.title), actions.leave, stringResource(R.string.setup_leave))
            if (walk.mode == WalkMode.FIX) FixBody(walk, state, on, actions) else StepFrame(StepContext(walk, state, on, asksPost, postDialog, actions, onChange))
        }
        walk.sheet?.let { SetupPopup(walk, it, state, postDialog, actions) }
    }
}

private val WalkMode.title: Int
    get() = when (this) {
        WalkMode.SETUP -> R.string.setup_title_setup
        WalkMode.REVIEW -> R.string.setup_title_review
        WalkMode.FIX -> R.string.setup_title_fix
    }

/** What a step's body needs. [putOff]: answered "Not now" (or "Don't allow"), still used and still off. */
internal class StepContext(
    val walk: SetupWalk,
    val state: HomeUiState,
    val on: Set<Need>,
    val asksPost: Boolean,
    val postDialog: Boolean,
    val actions: SetupActions,
    val onChange: ((FlexSettings) -> FlexSettings) -> Unit,
) {
    val s: FlexSettings get() = state.settings
    val step: SetupStep = walk.step ?: SetupStep.HOME
    private val asks = walk.asks(s, on, asksPost)
    fun putOff(need: Need) = need in walk.later && need in asks
}

/** The lines for [needs] put off with "Not now", right under the choice that uses them. */
@Composable
internal fun StepContext.Later(vararg needs: Need) {
    needs.filter(::putOff).forEach { LaterLine(it, actions.askOne) }
}

@Composable
private fun ColumnScope.StepFrame(c: StepContext) {
    val walk = c.walk
    val last = c.step == SetupStep.DONE
    Progress(walk.index, walk.steps.size)
    // A scroll state per step: each step opens at its top, not where the step before was scrolled to.
    val scroll = key(walk.index) { rememberScrollState() }
    Column(Modifier.weight(1f).verticalScroll(scroll).padding(bottom = 12.dp)) {
        if (walk.index == 0 && walk.mode == WalkMode.SETUP) {
            Text(
                pluralStringResource(R.plurals.setup_welcome, walk.steps.size, walk.steps.size), Modifier.padding(horizontal = 20.dp),
                style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary,
            )
        }
        Text(
            stringResource(c.step.text.title), Modifier.padding(horizontal = 20.dp, vertical = 4.dp).semantics { heading() },
            style = MaterialTheme.typography.headlineMedium,
        )
        c.step.text.intro?.let {
            Text(stringResource(it), Modifier.padding(horizontal = 20.dp), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Spacer(Modifier.height(8.dp))
        StepBody(c)
        val pending = walk.pending(c.s, c.on, c.asksPost)
        if (pending.isNotEmpty()) NextLines(pending, c.postDialog, c.state.tokens.squareCorners)
    }
    NavBar {
        if (walk.index > 0) OutlinedButton(c.actions.back, Modifier.testTag("setupBack")) { Text(stringResource(R.string.setup_back)) }
        Spacer(Modifier.weight(1f))
        if (last) {
            Button(c.actions.next, Modifier.testTag("setupClose")) { Text(stringResource(R.string.setup_close)) }
        } else {
            Button(c.actions.next, Modifier.testTag("setupNext")) { Text(stringResource(R.string.setup_next)) }
        }
    }
}

/**
 * What Next opens, before it (owner, 2026-12-06: Next goes straight to Android): each permission, what it's for and
 * what to do in Android. "Open from any app" keeps its full notice for its popup. Port of `js/setup.js` (`nextLine`).
 */
@Composable
private fun NextLines(needs: List<Need>, postDialog: Boolean, square: Boolean) {
    val colours = MaterialTheme.colorScheme
    Column(Modifier.padding(horizontal = 16.dp, vertical = 12.dp).testTag("setupHint"), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            stringResource(R.string.setup_next_opens), Modifier.padding(horizontal = 4.dp),
            style = MaterialTheme.typography.labelLarge, color = colours.primary,
        )
        needs.forEach { need ->
            val why = if (need == Need.ANY_APP) null else stringResource(need.text.why)
            val how = stringResource(need.how(postDialog))
            NeedRow(
                need, listOfNotNull(why, how).joinToString("\n"),
                Modifier.testTag("setupHint-$need").background(colours.surfaceContainer, if (square) RectangleShape else RoundedCornerShape(12.dp))
                    .padding(horizontal = 12.dp),
            ) {}
        }
    }
}

/** "Step n of N" and a bar of N segments, the done and current ones filled. */
@Composable
private fun Progress(index: Int, count: Int) {
    val colours = MaterialTheme.colorScheme
    Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 4.dp).testTag("setupProgress").semantics(mergeDescendants = true) {}) {
        Text(stringResource(R.string.setup_progress, index + 1, count), style = MaterialTheme.typography.labelMedium, color = colours.onSurfaceVariant)
        Row(Modifier.fillMaxWidth().padding(top = 6.dp, bottom = 8.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            repeat(count) { i ->
                Box(Modifier.weight(1f).height(4.dp).background(if (i <= index) colours.primary else colours.surfaceVariant, RoundedCornerShape(2.dp)))
            }
        }
    }
}

/** The fixed bar at the bottom: Back and Next (Close on the last step), or the fix's Done. */
@Composable
private fun NavBar(content: @Composable () -> Unit) {
    Surface(color = MaterialTheme.colorScheme.surface, tonalElevation = 3.dp, shadowElevation = 6.dp) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) { content() }
    }
}

/** The fix: only what was on and is off now, each with its state. Its popups open by themselves. */
@Composable
private fun ColumnScope.FixBody(walk: SetupWalk, state: HomeUiState, on: Set<Need>, actions: SetupActions) {
    val left = walk.fixLeft(on)
    val kept = walk.fix.filter { it in walk.kept && it !in on }.map { stringResource(it.text.name) }
    Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 16.dp)) {
        if (left.isNotEmpty()) {
            Text(stringResource(R.string.setup_fix_intro), Modifier.padding(4.dp, 4.dp, 4.dp, 12.dp), style = MaterialTheme.typography.bodyLarge)
        } else {
            DoneMark(stringResource(R.string.setup_fixed), MaterialTheme.typography.headlineSmall)
            Text(
                if (kept.isEmpty()) stringResource(R.string.setup_all_back) else pluralStringResource(R.plurals.setup_kept_off, kept.size, kept.joinToString(", ")),
                Modifier.padding(4.dp, 0.dp, 4.dp, 12.dp), style = MaterialTheme.typography.bodyMedium,
            )
        }
        walk.fix.forEach { need ->
            val stepName = stringResource(SetupRules.askStep(need, state.settings).text.name)
            NeedRow(need, stepName, Modifier.testTag("fixRow-$need")) {
                when {
                    need in on -> Chip(stringResource(R.string.setup_back_on), on = true)
                    need in walk.kept -> Chip(stringResource(R.string.setup_kept), on = false)
                    else -> Button({ actions.askOne(need) }) { Text(stringResource(R.string.setup_allow)) }
                }
            }
        }
    }
    NavBar {
        Spacer(Modifier.weight(1f))
        Button(actions.done, Modifier.testTag("fixDone")) { Text(stringResource(R.string.setup_done)) }
    }
}

/** A tick in a circle and [text]: a finished setup or fix. */
@Composable
internal fun DoneMark(text: String, style: TextStyle) {
    Row(Modifier.padding(4.dp, 8.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(36.dp).background(MaterialTheme.colorScheme.primary, RoundedCornerShape(18.dp)), contentAlignment = Alignment.Center) {
            Icon(Glyphs.tick, null, Modifier.size(22.dp), tint = MaterialTheme.colorScheme.onPrimary)
        }
        Text(text, Modifier.padding(start = 12.dp), style = style)
    }
}

@Composable
private fun Chip(text: String, on: Boolean) {
    val colours = MaterialTheme.colorScheme
    Text(
        text, Modifier.background(if (on) colours.primaryContainer else colours.surfaceVariant, RoundedCornerShape(8.dp)).padding(horizontal = 10.dp, vertical = 4.dp),
        style = MaterialTheme.typography.labelMedium, color = if (on) colours.onPrimaryContainer else colours.onSurfaceVariant,
    )
}

/** A need's glyph, its name and [sub], then [trailing]; read as one item. */
@Composable
private fun NeedRow(need: Need, sub: String, modifier: Modifier = Modifier, trailing: @Composable () -> Unit) {
    Row(
        modifier.fillMaxWidth().padding(vertical = 6.dp).semantics(mergeDescendants = true) {},
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(need.glyph, null, Modifier.size(22.dp), tint = MaterialTheme.colorScheme.primary)
        Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
            Text(stringResource(need.text.name), style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
            Text(sub, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        trailing()
    }
}

/** A permission put off with "Not now": a dashed line under the choice that uses it, asking again. */
@Composable
internal fun LaterLine(need: Need, askOne: (Need) -> Unit) {
    val colour = MaterialTheme.colorScheme.outline
    val wallpaper = need.isWallpaper
    Box(
        Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp)
            .drawBehind {
                drawRoundRect(colour, cornerRadius = CornerRadius(12.dp.toPx()), style = Stroke(1.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 6f))))
            }
            .padding(horizontal = 12.dp),
    ) {
        NeedRow(need, stringResource(if (wallpaper) R.string.setup_not_set else R.string.setup_not_allowed), Modifier.testTag("setupLater-$need")) {
            TextButton({ askOne(need) }) { Text(stringResource(if (wallpaper) R.string.setup_set else R.string.setup_allow)) }
        }
    }
}

/**
 * One permission's popup: a sheet over the step, in Flex UI's look, before Android's own screen or dialog. A tap
 * outside or Back closes it and the walkthrough stays on the step.
 */
@Composable
private fun SetupPopup(walk: SetupWalk, need: Need, state: HomeUiState, postDialog: Boolean, actions: SetupActions) {
    val colours = MaterialTheme.colorScheme
    val fix = walk.mode == WalkMode.FIX
    val still = need in walk.stillOff
    val noScreen = need in walk.noScreen
    val dismiss by rememberUpdatedState(actions.dismiss)
    Box(Modifier.fillMaxSize()) {
        // A tap outside closes it. No click semantics: TalkBack users close it with Back, as a dialog.
        Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.45f)).testTag("setupScrim").pointerInput(Unit) { detectTapGestures { dismiss() } })
        Surface(
            Modifier.align(Alignment.BottomCenter).widthIn(max = MAX_WIDTH).fillMaxWidth().testTag("setupPopup-$need"),
            shape = if (state.tokens.squareCorners) RectangleShape else RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
            color = colours.surfaceContainerHigh,
        ) {
            Column(Modifier.windowInsetsPadding(WindowInsets.navigationBars).padding(start = 24.dp, end = 24.dp, top = 24.dp, bottom = 12.dp)) {
                Column(Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(need.glyph, null, Modifier.size(28.dp), tint = colours.primary)
                        Text(stringResource(need.text.ask), Modifier.padding(start = 12.dp).semantics { heading() }, style = MaterialTheme.typography.titleLarge)
                    }
                    val label = when {
                        fix -> stringResource(SetupRules.askStep(need, state.settings).text.name)
                        need.isWallpaper -> stringResource(R.string.setup_needs_action)
                        else -> stringResource(R.string.setup_needs_permission)
                    }
                    Text(
                        if (walk.queue.size > 1) stringResource(R.string.setup_popup_count, label, walk.queue.indexOf(need) + 1, walk.queue.size) else label,
                        style = MaterialTheme.typography.labelLarge, color = colours.primary,
                    )
                    if (fix) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Glyphs.warn, null, Modifier.size(18.dp), tint = colours.error)
                            Text(stringResource(R.string.setup_was_on), Modifier.padding(start = 8.dp), style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                    Text(stringResource(need.text.why), style = MaterialTheme.typography.bodyMedium)
                    Row(
                        Modifier.fillMaxWidth().background(colours.secondaryContainer, if (state.tokens.squareCorners) RectangleShape else RoundedCornerShape(12.dp)).padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(Glyphs.external, null, Modifier.size(18.dp), tint = colours.onSecondaryContainer)
                        Text(stringResource(need.how(postDialog)), Modifier.padding(start = 10.dp), style = MaterialTheme.typography.bodyMedium, color = colours.onSecondaryContainer)
                    }
                    if (noScreen) {
                        Text(stringResource(R.string.setup_no_screen), Modifier.testTag("setupNoScreen"), style = MaterialTheme.typography.bodyMedium, color = colours.error)
                    } else if (still) {
                        val text = when {
                            need == Need.HOME -> R.string.setup_still_off_home
                            fix -> R.string.setup_still_off_fix
                            else -> R.string.setup_still_off
                        }
                        Text(stringResource(text), Modifier.testTag("setupStillOff"), style = MaterialTheme.typography.bodyMedium, color = colours.error)
                        // No install-source check: the help shows whenever one of these two stays off on Android 13+.
                        if (need.restricted && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            Column(Modifier.testTag("setupRestrictedHelp")) {
                                Text(stringResource(R.string.setup_restricted), style = MaterialTheme.typography.bodySmall, color = colours.onSurfaceVariant)
                                TextButton(actions.appInfo) { Text(stringResource(R.string.setup_open_app_info)) }
                            }
                        }
                    }
                }
                Row(Modifier.fillMaxWidth().padding(top = 12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End)) {
                    when {
                        need == Need.HOME && !fix -> TextButton(actions.dismiss, Modifier.testTag("popupCancel")) { Text(stringResource(R.string.setup_cancel)) }
                        need == Need.HOME -> TextButton(actions.dismiss, Modifier.testTag("popupNotNow")) { Text(stringResource(R.string.setup_not_now)) }
                        fix -> TextButton(actions.keepOff, Modifier.testTag("popupKeepOff")) { Text(stringResource(R.string.setup_keep_off)) }
                        else -> TextButton(actions.notNow, Modifier.testTag("popupNotNow")) { Text(stringResource(R.string.setup_not_now)) }
                    }
                    Button(actions.allow, Modifier.testTag("popupAllow")) {
                        Text(stringResource(if (still || noScreen) R.string.setup_try_again else need.text.allow))
                    }
                }
            }
        }
    }
}

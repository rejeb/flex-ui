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

package io.github.rejeb.flexui.core.setup

import io.github.rejeb.flexui.core.settings.FlexSettings

/** SETUP: the first setup. REVIEW: the Setup row, once set up. FIX: only the broken permissions (the notification, or the Setup row). */
enum class WalkMode { SETUP, REVIEW, FIX }

/** What answering the last popup leads to: the next step, the end, or staying. */
enum class After { NEXT, FINISH, STAY }

/**
 * The walkthrough's state: the step, and its asks (one per permission, one after the other). Pure, so it survives
 * rotation in a view model and is tested without a screen. Port of the prototype's walk (`js/setup.js`).
 *
 * Each ask opens Android's screen or dialog at once (owner, 2026-12-06: no Flex UI popup, then Allow): [quiet], with
 * [opening] for the activity to open (it calls [opened]). Flex UI's popup ([sheet]) shows first only for "Open from
 * any app" (Play: its notice and an explicit Allow) and in the fix; otherwise once Android's screen comes back still
 * off, when nothing opened, or when Android would only open App info ([loud]).
 *
 * [later]: answered "Not now" (or "Don't allow" in Android's dialog), never asked again on Next. [kept]: "Keep it
 * off" in the fix. [stillOff]: back from Android and still off. [noScreen]: nothing opened on this phone. [queue]:
 * the asks the last button opened, [popup] the current one. [asking]: the need whose Android screen or dialog is open.
 */
data class SetupWalk(
    val mode: WalkMode,
    val steps: List<SetupStep>,
    val fix: List<Need> = emptyList(),
    val index: Int = 0,
    val later: Set<Need> = emptySet(),
    val kept: Set<Need> = emptySet(),
    val stillOff: Set<Need> = emptySet(),
    val noScreen: Set<Need> = emptySet(),
    val queue: List<Need> = emptyList(),
    val popup: Need? = null,
    val after: After = After.STAY,
    val asking: Need? = null,
    val finished: Boolean = false,
    val quiet: Boolean = false,
    val opening: Need? = null,
) {
    /** Flex UI's popup showing: [popup], unless it is asked straight in Android. */
    val sheet: Need? get() = popup.takeIf { !quiet }
    /** The step showing; none in the fix. */
    val step: SetupStep? get() = steps.getOrNull(index)

    /** Next (Close on the last step, which asks for nothing): each need the step's choices use that is still off, else on. */
    fun next(s: FlexSettings, on: Set<Need>, asksPost: Boolean): SetupWalk {
        val step = step ?: return this
        val asks = pending(s, on, asksPost)
        val after = if (step == SetupStep.DONE) After.FINISH else After.NEXT
        return if (asks.isEmpty()) then(after) else open(asks, after)
    }

    fun back(): SetupWalk = closed().copy(index = (index - 1).coerceAtLeast(0))

    /** One need asked on its own (a put-off need's line, a fix row). */
    fun askOne(need: Need): SetupWalk = open(listOf(need), After.STAY)

    /** Allow or Try again on the popup: Android's screen or dialog opens for its need. */
    fun allow(): SetupWalk = popup?.let { copy(opening = it) } ?: this

    /** The activity opened [opening]: Flex UI waits for the return. */
    fun opened(): SetupWalk = opening?.let { copy(asking = it, opening = null, noScreen = noScreen - it) } ?: this

    /** Android would only open App info (a permission refused for good): the popup explains first. */
    fun loud(): SetupWalk = copy(quiet = false, opening = null)

    /** Nothing opened on this phone: the popup shows and says so. */
    fun unopened(): SetupWalk = asking?.let { copy(asking = null, noScreen = noScreen + it, quiet = false) } ?: this

    /**
     * Back from Android ([dialog]: the answer of Android's permission dialog). On: the next need, or the button goes
     * on. "Don't allow" is the user's answer: as Not now, the walk goes on (never for the home app, which Flex UI can't
     * do without, nor in the fix). Still off otherwise: the popup shows and says so.
     */
    fun returned(on: Set<Need>, dialog: Boolean = false): SetupWalk {
        val need = asking ?: return this
        val w = copy(asking = null)
        if (need in on) {
            val back = w.copy(stillOff = stillOff - need)
            return if (popup == need) back.popNext(on) else back
        }
        if (dialog && need != Need.HOME && mode != WalkMode.FIX && popup == need) return w.copy(later = later + need).popNext(on)
        return w.copy(stillOff = stillOff + need, quiet = false)
    }

    fun notNow(on: Set<Need>): SetupWalk = popup?.let { copy(later = later + it).popNext(on) } ?: this

    /** The fix's "Keep it off" (the caller makes Flex UI forget it was allowed). */
    fun keepOff(on: Set<Need>): SetupWalk = popup?.let { copy(kept = kept + it).popNext(on) } ?: this

    /** Back or a tap outside the popup: it closes, and the walkthrough stays on the step. */
    fun dismiss(): SetupWalk = closed()

    /** The step's asks for its current choices (Flex UI's notifications on Look when the home app step isn't shown). */
    fun asks(s: FlexSettings, on: Set<Need>, asksPost: Boolean): List<Need> =
        step?.let { SetupRules.asks(it, s, on, asksPost, homeShown = SetupStep.HOME in steps) }.orEmpty()

    /** What Next will ask for, for the lines above it: the step's asks, without the put-off ones. */
    fun pending(s: FlexSettings, on: Set<Need>, asksPost: Boolean): List<Need> = asks(s, on, asksPost).filter { it !in later }

    /** The fix's needs still to answer: neither back on nor kept off. */
    fun fixLeft(on: Set<Need>): List<Need> = fix.filter { it !in on && it !in kept }

    private fun open(needs: List<Need>, after: After) = copy(queue = needs, after = after, asking = null).ask(needs.first())

    /** Asks for [need]: straight in Android, except "Open from any app" (Play) and in the fix ("Keep it off"). */
    private fun ask(need: Need): SetupWalk {
        val direct = mode != WalkMode.FIX && need != Need.ANY_APP
        return copy(popup = need, quiet = direct, opening = need.takeIf { direct })
    }

    private fun closed() = copy(queue = emptyList(), popup = null, after = After.STAY, asking = null, quiet = false, opening = null)

    private fun popNext(on: Set<Need>): SetupWalk {
        val rest = queue.drop(queue.indexOf(popup) + 1).filter { it !in on }
        if (rest.isNotEmpty()) return ask(rest.first())
        return closed().then(after)
    }

    private fun then(after: After): SetupWalk = when (after) {
        After.NEXT -> copy(index = (index + 1).coerceAtMost(steps.lastIndex))
        After.FINISH -> copy(finished = true)
        After.STAY -> this
    }

    companion object {
        fun start(mode: WalkMode, homeIsDefault: Boolean, on: Set<Need>, allowed: Set<Need>): SetupWalk {
            if (mode != WalkMode.FIX) return SetupWalk(mode, SetupRules.walkSteps(homeIsDefault))
            val fix = SetupRules.fixNeeds(on, allowed)
            val w = SetupWalk(mode, emptyList(), fix)
            return if (fix.isEmpty()) w else w.open(fix, After.STAY)
        }

        /**
         * The Setup row: the first setup from its start while it isn't done. Once done (owner, 2026-11-28), straight
         * to the fix when a permission that was allowed is off, skipping every step; else the last page, which names
         * what is still off, with Back to the other steps.
         */
        fun fromRow(setupDone: Boolean, homeIsDefault: Boolean, on: Set<Need>, allowed: Set<Need>): SetupWalk = when {
            !setupDone -> start(WalkMode.SETUP, homeIsDefault, on, allowed)
            SetupRules.fixNeeds(on, allowed).isNotEmpty() -> start(WalkMode.FIX, homeIsDefault, on, allowed)
            else -> start(WalkMode.REVIEW, homeIsDefault, on, allowed).let { it.copy(index = it.steps.lastIndex) }
        }
    }
}

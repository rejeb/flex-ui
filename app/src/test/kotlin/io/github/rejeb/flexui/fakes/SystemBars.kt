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

package io.github.rejeb.flexui.fakes

import android.app.Activity
import androidx.compose.ui.test.junit4.ComposeTestRule
import androidx.core.view.WindowCompat
import androidx.test.core.app.ActivityScenario

/**
 * Whether [sc]'s status bar asks for dark icons ("light status bar"), once it is [expected] or after 3 s: the saved
 * theme reaches the bars a frame or two after the activity starts. [compose] (an empty rule) runs those frames: without
 * one, Compose's frames stop after an earlier test's rule.
 */
fun <A : Activity> darkBarIcons(compose: ComposeTestRule, sc: ActivityScenario<A>, expected: Boolean): Boolean {
    fun now(): Boolean {
        var dark = false
        sc.onActivity { dark = WindowCompat.getInsetsController(it.window, it.window.decorView).isAppearanceLightStatusBars }
        return dark
    }
    runCatching { compose.waitUntil(3_000) { now() == expected } }
    return now()
}

/** A configuration change [sc]'s activity handles itself (here: turned to landscape), dispatched as Android does. */
fun <A : Activity> rotate(sc: ActivityScenario<A>) = sc.onActivity {
    val c = android.content.res.Configuration(it.resources.configuration).apply { orientation = android.content.res.Configuration.ORIENTATION_LANDSCAPE }
    it.window.decorView.dispatchConfigurationChanged(c)
}

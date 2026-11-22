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

package io.github.rejeb.flexui.panel.everywhere

/**
 * The panel over other apps hides the system bars, so the first swipe from the bottom only brings them back
 * instead of sending the app away. [onBars] says when that happened (bars seen hidden, then shown): close the panel.
 */
internal class RevealWatch {
    private var hidden = false
    private var fired = false

    fun onBars(visible: Boolean): Boolean {
        if (!visible) { hidden = true; return false }
        if (!hidden || fired) return false
        fired = true
        return true
    }
}

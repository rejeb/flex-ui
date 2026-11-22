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

package io.github.rejeb.flexui.core.privacy

/**
 * Where each maker keeps "press and hold the power button", written out because Android has no screen to open for
 * it. Help text only: Flex UI opens Settings on every phone. Names follow each maker's current English settings.
 */
object PowerButtonHelp {
    fun pathFor(brand: Brand): String = when (brand) {
        Brand.GOOGLE -> "Settings › System › Gestures › Press & hold power button › Power menu"
        Brand.SAMSUNG -> "Settings › Advanced features › Side button › Press and hold › Power off menu"
        Brand.XIAOMI -> "Settings › Additional settings › Gesture shortcuts › Launch Gemini (or Google Assistant) › None"
        Brand.OPPO_ONEPLUS_REALME -> "Settings › Additional settings › Power button › Press and hold power button › Power menu"
        Brand.VIVO -> "Settings › Shortcuts & accessibility › Power button › Press and hold › Power menu"
        Brand.MOTOROLA -> "Settings › System › Gestures › Press & hold power button › Power menu"
        Brand.HONOR -> "Settings › System & updates › Power button › Press and hold › Power menu"
        Brand.OTHER -> "In Settings, search for “power button” or “side button”, then set press and hold to the power menu"
    }
}

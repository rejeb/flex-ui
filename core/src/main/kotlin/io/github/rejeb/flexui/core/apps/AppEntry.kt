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

package io.github.rejeb.flexui.core.apps

import io.github.rejeb.flexui.core.settings.AppKey

/**
 * One app on the home screen.
 * @param installedAt first install time, ms since the epoch (the Recent sort).
 * @param hue the icon's main hue in degrees (the Colour sort), null for grey or unknown icons.
 */
data class AppEntry(
    val key: AppKey,
    val label: String,
    val category: AppCategory,
    val installedAt: Long,
    val hue: Float?,
)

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

import android.content.res.Configuration
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalConfiguration
import io.github.rejeb.flexui.core.home.ScreenLayout
import io.github.rejeb.flexui.core.home.SizeClass
import io.github.rejeb.flexui.core.home.WindowDp

/** The window as Android sizes it now: changes on rotation, folding, unfolding and split screen. */
fun Configuration.toWindowDp(): WindowDp = WindowDp(screenWidthDp, screenHeightDp, smallestScreenWidthDp)

/** The phone's dark theme is on. */
val Configuration.isNight: Boolean get() = uiMode and Configuration.UI_MODE_NIGHT_MASK == Configuration.UI_MODE_NIGHT_YES

/** A tablet or an unfolded foldable (600 dp or more on the smallest side). */
@Composable
fun isLargeScreen(): Boolean = ScreenLayout.sizeClass(LocalConfiguration.current.toWindowDp()) == SizeClass.LARGE

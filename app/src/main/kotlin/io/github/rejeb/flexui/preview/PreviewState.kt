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

package io.github.rejeb.flexui.preview

import io.github.rejeb.flexui.wallpaper.seed
import io.github.rejeb.flexui.home.readDefaults
import io.github.rejeb.flexui.AppGraph
import io.github.rejeb.flexui.core.home.WindowDp
import io.github.rejeb.flexui.core.style.Styles
import io.github.rejeb.flexui.home.HomeUiState
import io.github.rejeb.flexui.home.buildHome
import io.github.rejeb.flexui.info.InfoSource
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withTimeoutOrNull

/**
 * What the phone's wallpaper settings preview shows: the home screen's first page as it is now, read once (battery
 * first: no listening). [dark] is the Phone theme's darkness the picker asks for. The line under the time is one
 * snapshot; if it isn't there within [infoTimeoutMs], the preview shows the date only.
 */
internal suspend fun buildPreviewState(
    graph: AppGraph,
    window: WindowDp,
    dark: Boolean,
    infoTimeoutMs: Long = 1_000,
    info: InfoSource = graph.info,
): HomeUiState {
    val s = graph.settings.settings.first()
    val apps = graph.apps.apps.value
    val built = buildHome(s, apps, Styles.tokens(s.style, dark, graph.wallpaper.seed()), window, readDefaults(graph))
    val line = if (s.info.isEmpty()) emptyList() else withTimeoutOrNull(infoTimeoutMs) { info.values(s.info, s).first() }
    return built.copy(info = line ?: emptyList())
}

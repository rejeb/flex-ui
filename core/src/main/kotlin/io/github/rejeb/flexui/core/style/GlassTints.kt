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

package io.github.rejeb.flexui.core.style

/**
 * Glass's tints (ARGB), the prototype's deep violet ink: over the wallpaper where Android blurs it behind a layer
 * ([LAYER], rgba(20,12,45,.55)), and stronger where it can't, so text stays readable ([LAYER_SOLID], .92). Settings
 * sit on [SETTINGS], never see-through; the panel's card is [LAYER] with an [EDGE] line.
 */
object GlassTints {
    const val LAYER: Int = 0x8C140C2D.toInt()
    const val LAYER_SOLID: Int = 0xEB140C2D.toInt()
    const val SETTINGS: Int = 0xFF1A1033.toInt()
    const val EDGE: Int = 0x38FFFFFF
}

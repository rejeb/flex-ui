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
 * Ink's paper wallpaper (the prototype's `radial-gradient(120% 60% at 50% 0%, #fbf9f4 0%, transparent 70%), #f4f1ea`):
 * the paper, and a lighter glow in an ellipse centred at the top middle, [GLOW_WIDTH] of the width and [GLOW_HEIGHT] of
 * the height across, fading into the paper at [GLOW_END] of its radii. ARGB, like [BoardGridGeometry]'s colours.
 */
object InkPaper {
    const val PAPER: Long = 0xFFF4F1EA
    const val GLOW: Long = 0xFFFBF9F4
    const val GLOW_WIDTH = 1.2f
    const val GLOW_HEIGHT = 0.6f
    const val GLOW_END = 0.7f
}

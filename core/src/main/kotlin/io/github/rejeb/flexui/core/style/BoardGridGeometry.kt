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
 * Big Board's backdrop, the prototype's grid: [LINE] lines 1 dp wide, every [ACROSS_DP] across and [DOWN_DP] down,
 * from the top-left corner, on [BACKGROUND]. Drawn by the live wallpaper and by Flex UI's own full screens.
 */
object BoardGridGeometry {
    const val BACKGROUND: Long = 0xFF00040C
    /** Tiling Blue at 45 % (the prototype's 7 % vanished on a phone, above all on a dim screen). */
    const val LINE: Long = 0x732F8CFF
    /** Tiling Blue's blue, the colour Android 12+ themes the phone with. */
    const val BLUE: Long = 0xFF2F8CFF
    const val ACROSS_DP = 64f
    const val DOWN_DP = 40f
    const val LINE_DP = 1f

    /** Where lines start along a side [lengthPx] long, one every [stepPx]: 0, step, 2·step … below the length. */
    fun lines(lengthPx: Float, stepPx: Float): List<Float> {
        if (lengthPx <= 0f || stepPx <= 0f) return emptyList()
        return generateSequence(0f) { it + stepPx }.takeWhile { it < lengthPx }.toList()
    }
}

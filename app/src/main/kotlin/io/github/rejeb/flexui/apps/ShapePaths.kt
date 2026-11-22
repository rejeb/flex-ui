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

package io.github.rejeb.flexui.apps

import android.graphics.Path
import android.graphics.drawable.AdaptiveIconDrawable
import android.graphics.drawable.ColorDrawable
import io.github.rejeb.flexui.core.settings.IconShape

/** Icon outlines at a size in pixels. Squircle's corners are the prototype's 32 %. */
object ShapePaths {
    fun path(shape: IconShape, size: Float): Path = when (shape) {
        IconShape.CIRCLE -> Path().apply { addOval(0f, 0f, size, size, Path.Direction.CW) }
        IconShape.SQUIRCLE -> roundRect(size, 0.32f)
        IconShape.SQUARE -> Path().apply { addRect(0f, 0f, size, size, Path.Direction.CW) }
        // None never clips (IconRepository draws it): its outline is the phone's own mask, the shape an icon None
        // can't lift is drawn in.
        IconShape.NONE -> phoneMask(size)
    }

    private fun roundRect(size: Float, radius: Float) =
        Path().apply { addRoundRect(0f, 0f, size, size, size * radius, size * radius, Path.Direction.CW) }

    /** The phone's own adaptive-icon shape, as its launcher draws it. */
    private fun phoneMask(size: Float): Path {
        val d = AdaptiveIconDrawable(ColorDrawable(), ColorDrawable())
        d.setBounds(0, 0, size.toInt(), size.toInt())
        return Path(d.iconMask)
    }
}

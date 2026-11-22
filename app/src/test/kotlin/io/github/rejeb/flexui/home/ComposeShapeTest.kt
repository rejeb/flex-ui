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

import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import io.github.rejeb.flexui.core.settings.IconShape
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** The Compose outlines of each icon shape, at 100 × 100, match the prototype's radii. */
class ComposeShapeTest {
    private fun outline(shape: IconShape) = composeShape(shape).createOutline(Size(100f, 100f), LayoutDirection.Ltr, Density(1f))
    private fun cornerOf(shape: IconShape): Float {
        val o = outline(shape); assertTrue("$shape is $o", o is Outline.Rounded)
        return (o as Outline.Rounded).roundRect.topLeftCornerRadius.x
    }

    @Test fun circleIsRound() = assertEquals(50f, cornerOf(IconShape.CIRCLE), 0.01f)
    @Test fun squircleIs32Percent() = assertEquals(32f, cornerOf(IconShape.SQUIRCLE), 0.01f)
    // A None icon has no border; the ring badge and the badge preview go round it in a circle.
    @Test fun noneIsACircleForBadges() = assertEquals(50f, cornerOf(IconShape.NONE), 0.01f)
    @Test fun squareIsARectangle() = assertTrue(outline(IconShape.SQUARE) is Outline.Rectangle)
}

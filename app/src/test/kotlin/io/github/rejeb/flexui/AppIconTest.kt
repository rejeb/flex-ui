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

package io.github.rejeb.flexui

import android.graphics.drawable.AdaptiveIconDrawable
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.w3c.dom.Element
import java.io.File
import javax.xml.parsers.DocumentBuilderFactory
import kotlin.math.hypot

/** A source file of the app module (tests run from the module, or from the project root). */
internal fun moduleFile(path: String): File = File(path).takeIf { it.exists() } ?: File("app", path)

/** A vector path: its fill, its stroke, and the box its end points span (paths use absolute M/H/V/A only). */
internal data class VectorPath(val fill: String?, val stroke: String?, val strokeWidth: Float?, val box: List<Float>)

internal fun vectorPaths(path: String): List<VectorPath> {
    val doc = DocumentBuilderFactory.newInstance().apply { isNamespaceAware = true }.newDocumentBuilder().parse(moduleFile(path))
    val nodes = doc.getElementsByTagName("path")
    val android = "http://schemas.android.com/apk/res/android"
    return (0 until nodes.length).map { i ->
        val e = nodes.item(i) as Element
        fun attr(n: String) = e.getAttributeNS(android, n).ifEmpty { null }
        VectorPath(attr("fillColor"), attr("strokeColor"), attr("strokeWidth")?.toFloat(), endPointBox(attr("pathData")!!))
    }
}

/** [left, top, right, bottom] of a path's end points: M x,y; H x; V y; A rx ry rot large sweep x,y; Z. */
private fun endPointBox(d: String): List<Float> {
    val tokens = Regex("[MHVAZ]|-?[0-9.]+").findAll(d).map { it.value }.toList()
    val xs = mutableListOf<Float>(); val ys = mutableListOf<Float>()
    var x = 0f; var y = 0f; var i = 0
    while (i < tokens.size) {
        when (tokens[i++]) {
            "M" -> { x = tokens[i++].toFloat(); y = tokens[i++].toFloat() }
            "H" -> x = tokens[i++].toFloat()
            "V" -> y = tokens[i++].toFloat()
            "A" -> { i += 5; x = tokens[i++].toFloat(); y = tokens[i++].toFloat() }
            "Z" -> continue
            else -> error("unexpected path command in $d")
        }
        xs += x; ys += y
    }
    return listOf(xs.min(), ys.min(), xs.max(), ys.max())
}

private fun assertBox(expected: List<Float>, actual: List<Float>) = expected.zip(actual).forEach { (e, a) -> assertEquals(e, a, 0.01f) }

@RunWith(RobolectricTestRunner::class)
class AppIconTest {
    private val context get() = RuntimeEnvironment.getApplication()

    // The icon the manifest names (Robolectric's getApplicationIcon only knows icons a test registers).
    @Config(sdk = [33]) @Test fun adaptiveWithMonochrome() {
        val icon = context.packageManager.getApplicationInfo(context.packageName, 0).icon
        val d = context.getDrawable(icon) as AdaptiveIconDrawable; assertNotNull(d.monochrome)
    }
    // Both launcher icons use Flex UI's own layers: the site's dark tile, logo 26, and its one-colour version.
    @Test fun bothIconsUseTheLogoLayers() = listOf(R.mipmap.ic_launcher, R.mipmap.ic_launcher_round).forEach { id ->
        val layers = mutableMapOf<String, Int>()
        context.resources.getXml(id).use { x ->
            while (x.next() != org.xmlpull.v1.XmlPullParser.END_DOCUMENT) {
                if (x.eventType == org.xmlpull.v1.XmlPullParser.START_TAG && x.name in setOf("background", "foreground", "monochrome")) {
                    layers[x.name] = x.getAttributeResourceValue("http://schemas.android.com/apk/res/android", "drawable", 0)
                }
            }
        }
        assertEquals(mapOf("background" to R.color.ic_launcher_background, "foreground" to R.drawable.ic_launcher_foreground, "monochrome" to R.drawable.ic_launcher_monochrome), layers)
    }
    @Test fun backgroundIsTheSiteTile() = assertEquals(0xFF020A18.toInt(), context.getColor(R.color.ic_launcher_background))

    // Logo 26 (owner, 2026-11-22), "Blocks, site colours": app shapes and a switch, geometry from docs/ui-prototype/js/logos.js.
    @Test fun foregroundIsLogo26() {
        val p = vectorPaths("src/main/res/drawable/ic_launcher_foreground.xml")
        assertEquals(listOf("#FFFF3B3B", "#FF9FD0FF", "#FF2F8CFF", "#FFE8F1FF"), p.map { it.fill })
        assertBox(listOf(34f, 34f, 52f, 52f), p[0].box) // square, corner 6
        assertBox(listOf(56f, 34f, 74f, 52f), p[1].box) // circle, r 9 at 65, 43
        assertBox(listOf(34f, 56f, 74f, 74f), p[2].box) // switch track, corner 9
        assertBox(listOf(59f, 59f, 71f, 71f), p[3].box) // knob, r 6 at 65, 65
    }
    @Test fun monochromeIsLogo26WithTheKnobCutOut() {
        val p = vectorPaths("src/main/res/drawable/ic_launcher_monochrome.xml")
        assertEquals(3, p.size)
        assertBox(listOf(34f, 34f, 52f, 52f), p[0].box); assertBox(listOf(56f, 34f, 74f, 52f), p[1].box); assertBox(listOf(34f, 56f, 74f, 74f), p[2].box)
        // The knob is a hole in the track (r 5.5), as the prototype's mask.
        assertTrue(moduleFile("src/main/res/drawable/ic_launcher_monochrome.xml").readText().contains("android:fillType=\"evenOdd\""))
        // One colour: Android tints it from the wallpaper.
        assertEquals(setOf("#FFFFFFFF"), p.flatMap { listOfNotNull(it.fill, it.stroke) }.toSet())
    }
    // Every phone's mask keeps the middle 66 dp circle (r 33 around 54, 54): the mark stays inside it.
    @Test fun theMarkStaysInTheSafeCircle() = vectorPaths("src/main/res/drawable/ic_launcher_foreground.xml").forEach { p ->
        val (l, t, r, b) = p.box
        listOf(l to t, r to t, l to b, r to b).forEach { (x, y) -> assertTrue("$x,$y", hypot(x - 54, y - 54) <= 33f) }
    }
}

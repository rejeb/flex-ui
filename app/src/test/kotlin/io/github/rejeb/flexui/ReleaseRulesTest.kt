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

import android.content.Intent
import android.content.pm.PackageManager
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.w3c.dom.Element
import javax.imageio.ImageIO
import javax.xml.parsers.DocumentBuilderFactory

/** What the Play Store listing and the spec promise: no internet, no app-list snooping, no accessibility service. */
@RunWith(RobolectricTestRunner::class)
class ReleaseRulesTest {
    private val context get() = RuntimeEnvironment.getApplication()

    @Test fun noInternetNoQueryAllPackages() {
        val p = context.packageManager.getPackageInfo(context.packageName, PackageManager.GET_PERMISSIONS).requestedPermissions.orEmpty().toList()
        assertFalse("android.permission.INTERNET" in p); assertFalse("android.permission.QUERY_ALL_PACKAGES" in p)
    }
    // Accessibility only for the optional "Open from any app" panel (owner, 2026-11-22), asking for no screen content
    // and no events: one service, nothing more.
    @Test fun onlyThePanelAccessibilityService() {
        val found = context.packageManager.queryIntentServices(Intent("android.accessibilityservice.AccessibilityService").setPackage(context.packageName), 0)
        assertEquals(listOf("io.github.rejeb.flexui.panel.everywhere.PanelAccessibilityService"), found.map { it.serviceInfo.name })
        val xml = moduleFile("src/main/res/xml/panel_accessibility.xml").readText()
        assertTrue(xml.contains("android:canRetrieveWindowContent=\"false\"")); assertFalse(xml.contains("accessibilityEventTypes"))
        assertFalse(xml.contains("canPerformGestures")); assertFalse(xml.contains("canRequestFilterKeyEvents"))
    }
    // The Play Store icon: logo 26 full-bleed on its tile, 512 × 512 (Google rounds the corners itself).
    @Test fun playStoreIconIs512() {
        val img = ImageIO.read(moduleFile("src/main/ic_launcher-playstore.png"))
        assertEquals(512, img.width); assertEquals(512, img.height)
        val at = { x: Float, y: Float -> img.getRGB((x * 512 / 108).toInt(), (y * 512 / 108).toInt()) and 0xFFFFFF }
        assertEquals(0x020A18, at(5f, 5f)); assertEquals(0xFF3B3B, at(43f, 43f)); assertEquals(0x9FD0FF, at(65f, 43f))
        assertEquals(0x2F8CFF, at(45f, 65f)); assertEquals(0xE8F1FF, at(65f, 65f)); assertEquals(0x020A18, at(54f, 54f))
    }
    @Test fun aboutCarriesTheRootLicence() = assertEquals(
        moduleFile("../LICENSE").takeIf { it.exists() }?.readText() ?: java.io.File("LICENSE").readText(),
        context.assets.open("LICENSE").bufferedReader().use { it.readText() },
    )
    // Copy rule: the notification style is "Stacks", never named after Apple's phone.
    @Test fun noAppleNames() {
        val text = moduleFile("src/main/res/values/strings.xml").readText()
        listOf("iPhone", "iOS").forEach { assertFalse(it, Regex("\\b$it\\b").containsMatchIn(text)) }
    }
}

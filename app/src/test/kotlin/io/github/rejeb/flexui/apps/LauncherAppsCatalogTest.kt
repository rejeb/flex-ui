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

import android.content.pm.ApplicationInfo
import android.graphics.Color
import android.graphics.drawable.AdaptiveIconDrawable
import android.graphics.drawable.ColorDrawable
import io.github.rejeb.flexui.core.apps.AppCategory
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.test.runTest
import io.github.rejeb.flexui.core.settings.IconShape
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class LauncherAppsCatalogTest {
    // Unconfined: the catalogue's background work runs straight away, so tests read the result directly.
    private fun catalog(icon: Int = Color.GREEN) = LauncherAppsCatalog(
        context, CoroutineScope(Dispatchers.Unconfined),
        icons = IconRepository(context, source = { AdaptiveIconDrawable(ColorDrawable(icon), ColorDrawable(icon)) }, worker = Dispatchers.Unconfined),
        worker = Dispatchers.Unconfined,
    )

    @Test fun listsLauncherActivities() { addApp("com.maps", "Maps"); assertEquals(listOf("Maps"), catalog().apps.value.map { it.label }) }

    @Test fun followsInstallAndUninstall() {
        val c = catalog(); addApp("com.new", "New"); notifyAdded("com.new"); assertTrue(c.apps.value.any { it.label == "New" })
        removeApp("com.new"); notifyRemoved("com.new"); assertFalse(c.apps.value.any { it.label == "New" })
    }

    @Test fun workProfileAppIsSeparateEntry() {
        addApp("com.mail", "Mail", user = 0); addApp("com.mail", "Mail", user = 10)
        val keys = catalog().apps.value.filter { it.label == "Mail" }.map { it.key.userId }.toSet()
        assertEquals(setOf(serial(0), serial(10)), keys); assertEquals(2, keys.size)
    }

    // The 48 px render an app's hue is read from isn't kept in the icon cache: nothing shows it.
    @Test fun hueRenderIsNotKept() = runTest {
        addApp("com.chat", "Chat"); var loads = 0
        val icons = IconRepository(context, source = { loads++; AdaptiveIconDrawable(ColorDrawable(Color.BLUE), ColorDrawable(Color.BLUE)) }, worker = Dispatchers.Unconfined)
        val key = LauncherAppsCatalog(context, CoroutineScope(Dispatchers.Unconfined), icons, Dispatchers.Unconfined).apps.value.single().key
        assertEquals(1, loads); icons.icon(key, IconShape.SQUARE, 48); assertEquals(2, loads)
    }

    @Test fun keyCategoryAndHueComeFromAndroid() {
        addApp("com.chat", "Chat", category = ApplicationInfo.CATEGORY_SOCIAL)
        val e = catalog(icon = Color.BLUE).apps.value.single()
        assertEquals("com.chat/com.chat.Main#${serial(0)}", e.key.value); assertEquals(AppCategory.SOCIAL, e.category); assertEquals(240f, e.hue!!, 2f)
    }
}

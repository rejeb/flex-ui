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

package io.github.rejeb.flexui.wallpaper

import android.app.WallpaperManager
import android.content.ComponentName
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ActivityInfo
import android.content.pm.ApplicationInfo
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf

/** Opening Android's live-wallpaper preview for Flex UI's grid, with the chooser as the fallback. */
@RunWith(RobolectricTestRunner::class)
class FlexWallpaperTest {
    private val app = RuntimeEnvironment.getApplication()
    private val wallpaper = AndroidFlexWallpaper(app)

    // Starting an activity no app answers throws, as on a phone.
    @Before fun realActivityChecks() = shadowOf(app).checkActivities(true)

    /** Makes an activity answer [action], as a phone with that screen would. */
    private fun answers(action: String) {
        val component = ComponentName("android.wallpaper", "Picker")
        val pm = shadowOf(app.packageManager)
        pm.addOrUpdateActivity(ActivityInfo().apply {
            packageName = component.packageName; name = component.className; exported = true
            applicationInfo = ApplicationInfo().apply { packageName = component.packageName }
        })
        pm.addIntentFilterForActivity(component, IntentFilter(action).apply { addCategory(Intent.CATEGORY_DEFAULT) })
    }

    private fun started(): Intent? = shadowOf(app).nextStartedActivity

    // The home menu's Wallpaper: Android's own picker (the phone's wallpapers, the gallery, live ones).
    @Test fun pickOpensAndroidsWallpaperPicker() {
        answers(Intent.ACTION_SET_WALLPAPER)
        wallpaper.pick()
        assertEquals(Intent.ACTION_SET_WALLPAPER, started()!!.action)
    }

    @Test fun pickWithNoPickerDoesNothing() {
        wallpaper.pick()
        assertNull(started())
    }

    @Test fun opensThePreviewForTheGrid() {
        answers(WallpaperManager.ACTION_CHANGE_LIVE_WALLPAPER)
        assertTrue(wallpaper.offer(FlexWall.BOARD))
        val i = started()!!
        assertEquals(WallpaperManager.ACTION_CHANGE_LIVE_WALLPAPER, i.action)
        @Suppress("DEPRECATION")
        assertEquals(ComponentName(app, BoardWallpaperService::class.java), i.getParcelableExtra(WallpaperManager.EXTRA_LIVE_WALLPAPER_COMPONENT))
    }

    @Test fun opensThePreviewForThePaper() {
        answers(WallpaperManager.ACTION_CHANGE_LIVE_WALLPAPER)
        assertTrue(wallpaper.offer(FlexWall.INK))
        @Suppress("DEPRECATION")
        assertEquals(ComponentName(app, InkWallpaperService::class.java), started()!!.getParcelableExtra(WallpaperManager.EXTRA_LIVE_WALLPAPER_COMPONENT))
    }

    // Big Board's grid is Flex UI's, but it isn't the paper.
    @Test fun theGridIsNotThePaper() {
        // setWallpaperComponent is a system API: reached as Android's own settings would, with its permission.
        shadowOf(app).grantPermissions("android.permission.SET_WALLPAPER_COMPONENT")
        WallpaperManager::class.java.getMethod("setWallpaperComponent", ComponentName::class.java)
            .invoke(WallpaperManager.getInstance(app), ComponentName(app, BoardWallpaperService::class.java))
        assertTrue(wallpaper.isActive(FlexWall.BOARD)); assertFalse(wallpaper.isActive(FlexWall.INK))
    }

    @Test fun fallsBackToChooser() {
        answers(WallpaperManager.ACTION_LIVE_WALLPAPER_CHOOSER)
        assertTrue(wallpaper.offer(FlexWall.BOARD))
        assertEquals(WallpaperManager.ACTION_LIVE_WALLPAPER_CHOOSER, started()!!.action)
    }

    @Test fun nothingToOpenReturnsFalse() {
        assertFalse(wallpaper.offer(FlexWall.BOARD))
        assertNull(started())
    }

    @Test fun notActiveByDefault() = assertFalse(wallpaper.isActive(FlexWall.BOARD))

    // ---- The wallpaper's main colours, for the panel's background ----
    private fun wc(vararg c: Int) = android.app.WallpaperColors(
        android.graphics.Color.valueOf(c[0]), c.getOrNull(1)?.let { android.graphics.Color.valueOf(it) }, c.getOrNull(2)?.let { android.graphics.Color.valueOf(it) },
    )
    private val red = 0xFFD03030.toInt(); private val green = 0xFF30A050.toInt(); private val blue = 0xFF3050C0.toInt()

    @Test fun colorsOfThePhonesWallpaper() {
        val w = AndroidFlexWallpaper(app) { which -> if (which == WallpaperManager.FLAG_SYSTEM) wc(red, green, blue) else null }
        assertEquals(listOf(red, green, blue), w.colors(lock = false))
    }

    @Test fun lockScreenUsesItsOwnWallpaper() {
        val w = AndroidFlexWallpaper(app) { which -> if (which == WallpaperManager.FLAG_LOCK) wc(blue) else wc(red, green) }
        assertEquals(listOf(blue), w.colors(lock = true))
    }

    // Same picture on both (Android keeps no separate lock wallpaper): the phone's wallpaper.
    @Test fun lockScreenWithoutItsOwnWallpaperUsesThePhones() {
        val w = AndroidFlexWallpaper(app) { which -> if (which == WallpaperManager.FLAG_SYSTEM) wc(red, green) else null }
        assertEquals(listOf(red, green), w.colors(lock = true))
    }

    @Test fun colorsUnknownWhenAndroidRefuses() {
        assertNull(AndroidFlexWallpaper(app) { throw SecurityException("no") }.colors(lock = false))
        assertNull(AndroidFlexWallpaper(app) { null }.colors(lock = false))
    }
}

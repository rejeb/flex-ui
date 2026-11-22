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

import io.github.rejeb.flexui.core.settings.Style
import android.app.WallpaperColors
import android.app.WallpaperManager
import android.content.ActivityNotFoundException
import android.content.ComponentName
import android.content.Context
import android.content.Intent

/** Flex UI's own live wallpapers: Big Board's grid and Ink's paper. */
enum class FlexWall { BOARD, INK }

/** The wallpaper [this] theme draws its background as, if any: the others leave the wallpaper to Android. */
fun Style.wall(): FlexWall? = when (this) {
    Style.BOARD -> FlexWall.BOARD
    Style.INK -> FlexWall.INK
    Style.PHONE, Style.TONAL, Style.GLASS -> null
}

/** Flex UI's own wallpapers ([FlexWall]) among the phone's wallpapers. */
interface FlexWallpaper {
    /** Whether the phone's wallpaper is [wall] now. */
    fun isActive(wall: FlexWall): Boolean
    /** Opens Android's preview to set [wall] (one tap there); false when this phone has no screen for it. */
    fun offer(wall: FlexWall): Boolean
    /**
     * The main colours (ARGB) of the phone's wallpaper, or of the lock screen's when [lock] and it has its own; null when
     * unknown. Android gives them to any app; the picture itself it keeps (Android 13+).
     */
    fun colors(lock: Boolean): List<Int>?
    /** Opens Android's own wallpaper picker (the home menu's Wallpaper); nothing when the phone has none. */
    fun pick()
}

/** The home wallpaper's main colour, Tonal's seed; null when Android gives none. Read on each return, never listened to. */
fun FlexWallpaper.seed(): Int? = colors(lock = false)?.firstOrNull()

/** Android's live-wallpaper preview, else its live-wallpaper list. Never sets an image: the user's wallpapers stay. */
class AndroidFlexWallpaper(
    context: Context,
    private val colorsOf: (which: Int) -> WallpaperColors? = { WallpaperManager.getInstance(context.applicationContext).getWallpaperColors(it) },
) : FlexWallpaper {
    private val app = context.applicationContext
    private fun component(wall: FlexWall) = ComponentName(
        app,
        when (wall) {
            FlexWall.BOARD -> BoardWallpaperService::class.java
            FlexWall.INK -> InkWallpaperService::class.java
        },
    )

    override fun isActive(wall: FlexWall): Boolean = WallpaperManager.getInstance(app).wallpaperInfo?.component == component(wall)

    override fun offer(wall: FlexWall): Boolean {
        val preview = Intent(WallpaperManager.ACTION_CHANGE_LIVE_WALLPAPER).putExtra(WallpaperManager.EXTRA_LIVE_WALLPAPER_COMPONENT, component(wall))
        return open(preview) || open(Intent(WallpaperManager.ACTION_LIVE_WALLPAPER_CHOOSER))
    }

    override fun pick() {
        open(Intent(Intent.ACTION_SET_WALLPAPER))
    }

    override fun colors(lock: Boolean): List<Int>? = try {
        val c = (if (lock) colorsOf(WallpaperManager.FLAG_LOCK) else null) ?: colorsOf(WallpaperManager.FLAG_SYSTEM)
        c?.let { listOfNotNull(it.primaryColor, it.secondaryColor, it.tertiaryColor).map { col -> col.toArgb() } }
    } catch (_: Exception) {
        null
    }

    private fun open(intent: Intent): Boolean = try {
        app.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)); true
    } catch (_: ActivityNotFoundException) {
        false
    }
}

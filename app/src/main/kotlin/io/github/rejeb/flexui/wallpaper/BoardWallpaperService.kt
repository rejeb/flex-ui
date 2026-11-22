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

import android.app.WallpaperColors
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.os.Build
import android.service.wallpaper.WallpaperService
import android.view.SurfaceHolder
import io.github.rejeb.flexui.core.style.BoardGridGeometry

/**
 * Big Board's grid as the phone's real wallpaper, so the home screen, the app switcher and the lock screen show one
 * background. Static: drawn when the surface appears or changes size, nothing in between.
 */
class BoardWallpaperService : WallpaperService() {
    override fun onCreateEngine(): Engine = BoardEngine()

    private inner class BoardEngine : Engine() {
        override fun onCreate(surfaceHolder: SurfaceHolder) {
            super.onCreate(surfaceHolder)
            // Static: no need to hear about every home page swipe, nor about touches (off by default).
            setOffsetNotificationsEnabled(false)
        }

        override fun onSurfaceChanged(holder: SurfaceHolder, format: Int, width: Int, height: Int) {
            super.onSurfaceChanged(holder, format, width, height)
            draw(holder)
        }

        override fun onSurfaceRedrawNeeded(holder: SurfaceHolder) {
            super.onSurfaceRedrawNeeded(holder)
            draw(holder)
        }

        override fun onComputeColors(): WallpaperColors = colors()

        private fun draw(holder: SurfaceHolder) {
            val canvas = try { holder.lockCanvas() } catch (_: IllegalStateException) { null } ?: return
            try {
                drawGrid(canvas, resources.displayMetrics.density)
            } finally {
                holder.unlockCanvasAndPost(canvas)
            }
        }
    }

    companion object {
        /** Tiling Blue on near-black; on Android 9+ also "suits a dark theme". */
        fun colors(): WallpaperColors {
            val blue = Color.valueOf(BoardGridGeometry.BLUE.toInt())
            val dark = Color.valueOf(BoardGridGeometry.BACKGROUND.toInt())
            return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                WallpaperColors(blue, dark, null, WallpaperColors.HINT_SUPPORTS_DARK_THEME)
            } else {
                WallpaperColors(blue, dark, null)
            }
        }

        /** The background and the grid on [canvas], at [density] px per dp. */
        fun drawGrid(canvas: Canvas, density: Float) {
            canvas.drawColor(BoardGridGeometry.BACKGROUND.toInt())
            val paint = Paint().apply { color = BoardGridGeometry.LINE.toInt() }
            val line = BoardGridGeometry.LINE_DP * density
            val w = canvas.width.toFloat()
            val h = canvas.height.toFloat()
            BoardGridGeometry.lines(w, BoardGridGeometry.ACROSS_DP * density).forEach { canvas.drawRect(it, 0f, it + line, h, paint) }
            BoardGridGeometry.lines(h, BoardGridGeometry.DOWN_DP * density).forEach { canvas.drawRect(0f, it, w, it + line, paint) }
        }
    }
}

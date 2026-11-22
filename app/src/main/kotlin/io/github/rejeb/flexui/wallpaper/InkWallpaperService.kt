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
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.Shader
import android.os.Build
import android.service.wallpaper.WallpaperService
import android.view.SurfaceHolder
import androidx.core.graphics.createBitmap
import io.github.rejeb.flexui.core.style.InkPaper

/**
 * Ink's light paper as the phone's real wallpaper, like Big Board's grid: one background for the home screen, the app
 * switcher and the lock screen. Static: drawn when the surface appears or changes size, nothing in between.
 */
class InkWallpaperService : WallpaperService() {
    override fun onCreateEngine(): Engine = PaperEngine()

    private inner class PaperEngine : Engine() {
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
                drawPaper(canvas)
            } finally {
                holder.unlockCanvasAndPost(canvas)
            }
        }
    }

    companion object {
        /**
         * The paper and its glow, and "suits dark text", so the bars and the lock screen use dark icons and text. Before
         * Android 12 the hint can't be given by hand: Android works the colours and hints out from a small paper.
         */
        fun colors(): WallpaperColors {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val paper = Color.valueOf(InkPaper.PAPER.toInt())
                val glow = Color.valueOf(InkPaper.GLOW.toInt())
                return WallpaperColors(paper, glow, null, WallpaperColors.HINT_SUPPORTS_DARK_TEXT)
            }
            val small = createBitmap(64, 128).also { drawPaper(Canvas(it)) }
            return WallpaperColors.fromBitmap(small).also { small.recycle() }
        }

        /**
         * The paper on [canvas]: [InkPaper.PAPER] with a lighter glow at the top centre, the prototype's
         * `radial-gradient(120% 60% at 50% 0%, glow 0%, transparent 70%)`: an ellipse [InkPaper.GLOW_WIDTH] of the width
         * across and [InkPaper.GLOW_HEIGHT] of the height down, fading out at [InkPaper.GLOW_END].
         */
        fun drawPaper(canvas: Canvas) {
            val w = canvas.width.toFloat()
            val h = canvas.height.toFloat()
            canvas.drawColor(InkPaper.PAPER.toInt())
            canvas.drawRect(0f, 0f, w, h, glowPaint(w, h))
        }

        /** The glow over a [w] × [h] paper: [InkPaper.GLOW]'s ellipse, fading into the paper. */
        internal fun glowPaint(w: Float, h: Float): Paint {
            val radius = InkPaper.GLOW_WIDTH * w
            val glow = RadialGradient(
                w / 2, 0f, radius, intArrayOf(InkPaper.GLOW.toInt(), InkPaper.PAPER.toInt()), floatArrayOf(0f, InkPaper.GLOW_END), Shader.TileMode.CLAMP,
            )
            glow.setLocalMatrix(Matrix().apply { setScale(1f, InkPaper.GLOW_HEIGHT * h / radius, w / 2, 0f) })
            // The glow spreads 7–10 levels per channel over a screen: dithered, so it doesn't band.
            return Paint().apply { shader = glow; isDither = true }
        }
    }
}

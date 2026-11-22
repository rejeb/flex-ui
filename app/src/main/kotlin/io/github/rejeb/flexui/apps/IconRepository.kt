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

import android.content.res.Configuration
import android.content.ComponentCallbacks2
import io.github.rejeb.flexui.core.style.ThemedKey
import kotlin.math.sin
import kotlin.math.cos
import kotlin.math.abs
import android.graphics.Shader
import android.graphics.LinearGradient
import io.github.rejeb.flexui.core.style.ThemedIcons
import io.github.rejeb.flexui.core.apps.GlyphMask
import android.graphics.RectF
import android.app.ActivityManager
import kotlin.math.roundToInt
import io.github.rejeb.flexui.core.apps.IconColour
import android.os.Build
import android.graphics.PorterDuffColorFilter
import android.graphics.Bitmap
import android.content.Context
import android.content.pm.LauncherApps
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PixelFormat
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.drawable.AdaptiveIconDrawable
import android.graphics.drawable.Drawable
import android.os.Process
import android.os.UserManager
import android.util.LruCache
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.core.graphics.createBitmap
import io.github.rejeb.flexui.core.settings.AppKey
import io.github.rejeb.flexui.core.settings.IconShape
import io.github.rejeb.flexui.core.style.StyleTokens
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Where app icons come from. Tests give drawables directly. */
fun interface IconSource {
    fun icon(key: AppKey): Drawable?

    /** Android's work-profile badge for [key] at [sizePx], drawn over the shaped icon; null in the personal profile. */
    fun badge(key: AppKey, sizePx: Int): Drawable? = null
}

/** Real icons, through LauncherApps, with Android's work badge. */
class LauncherIconSource(context: Context) : IconSource {
    private val app = context.applicationContext
    private val launcherApps = app.getSystemService(LauncherApps::class.java)
    private val users = app.getSystemService(UserManager::class.java)
    private val density = app.getSystemService(ActivityManager::class.java).launcherLargeIconDensity

    override fun icon(key: AppKey): Drawable? {
        val user = users.getUserForSerialNumber(key.userId.toLong()) ?: return null
        return launcherApps.getActivityList(key.packageName, user)
            .firstOrNull { it.componentName.className == key.className }
            ?.getIcon(density)
    }

    override fun badge(key: AppKey, sizePx: Int): Drawable? {
        val user = users.getUserForSerialNumber(key.userId.toLong()) ?: return null
        if (user == Process.myUserHandle()) return null
        // Badging an empty drawable of the icon's size gives the badge alone, in the right corner.
        return app.packageManager.getUserBadgedIcon(EmptyDrawable(sizePx), user)
    }

    private class EmptyDrawable(private val size: Int) : Drawable() {
        override fun getIntrinsicWidth() = size
        override fun getIntrinsicHeight() = size
        override fun draw(canvas: Canvas) = Unit
        override fun setAlpha(alpha: Int) = Unit
        override fun setColorFilter(colorFilter: android.graphics.ColorFilter?) = Unit
        @Deprecated("Deprecated in Java")
        override fun getOpacity() = PixelFormat.TRANSPARENT
    }
}

/**
 * App icons drawn in Flex UI's shapes, at the size they are shown, so the cache never holds full-size bitmaps.
 * - Adaptive icons: both layers clipped to the shape.
 * - Legacy icons: on a white tile of the shape.
 * - Big Board's tile (drawn under it by AppIcon): the app's single-colour glyph in its [IconColour.boardTint]
 *   (Android 13+, apps with a monochrome layer); else the app's drawing lifted off its background ([GlyphMask]) in
 *   the same tint; else (nothing to lift) the app's own icon at [TILE_CONTENT] of the size, centred.
 * - [IconShape.NONE], no border: the app's drawing lifted off its background in its own colours ([GlyphMask.lift]),
 *   else its own icon at [TILE_CONTENT] in the phone's shape. Big Board's glyph steps stay, unclipped.
 * - A theme's icon style ([ThemedIcons], any theme, any Android version): the same glyph steps on a tile in that
 *   theme's look; under None, the glyph alone in the style's own colour, made to read where it sits ([IconColour.bareGlyph]).
 * - Under None, the names' colour where the icon sits, when that place is known (a layer, Big Board's grid, Ink's
 *   paper), keeps every style readable there; on the wallpaper (unknown) it's white.
 */
class IconRepository(
    context: Context,
    private val source: IconSource = LauncherIconSource(context),
    private val worker: CoroutineDispatcher = Dispatchers.Default,
) {
    /**
     * [themed]: the look of the theme whose tile this is: only what it reads from the theme ([ThemedKey]), so changes
     * it doesn't read keep the bitmap.
     * [names]: under None, the names' colour where the icon sits, when known (null otherwise).
     */
    private data class Key(val key: AppKey, val shape: IconShape, val sizePx: Int, val tile: Boolean, val themed: ThemedKey?, val names: Int?)

    private val cache = object : LruCache<Key, ImageBitmap>(cacheBytes(context)) {
        override fun sizeOf(key: Key, value: ImageBitmap) = value.width * value.height * 4
    }

    init {
        // Android asks for memory back: holding less keeps the launcher from being the process it ends.
        context.applicationContext.registerComponentCallbacks(object : ComponentCallbacks2 {
            override fun onTrimMemory(level: Int) = trim(level)
            override fun onConfigurationChanged(newConfig: Configuration) = Unit
            @Deprecated("Android sends onTrimMemory too")
            override fun onLowMemory() = cache.evictAll()
        })
    }

    /**
     * Flex UI leaving the screen ([ComponentCallbacks2.TRIM_MEMORY_UI_HIDDEN]) keeps every icon, so going home draws
     * nothing again. In the background with memory getting short, the least recently drawn half goes; memory running
     * out (or short while on screen), all of it: what shows keeps its bitmap, the rest is drawn again when needed.
     */
    @Suppress("DEPRECATION")
    private fun trim(level: Int) = when {
        level >= ComponentCallbacks2.TRIM_MEMORY_MODERATE || level == ComponentCallbacks2.TRIM_MEMORY_RUNNING_CRITICAL -> cache.evictAll()
        level >= ComponentCallbacks2.TRIM_MEMORY_BACKGROUND || level == ComponentCallbacks2.TRIM_MEMORY_RUNNING_LOW -> cache.trimToSize(cache.size() / 2)
        else -> Unit
    }

    /**
     * [tile]: what goes on Big Board's icon tile, transparent around it. [themed]: a glyph on a tile in that theme's
     * look. [names]: the colour of the names where the icon sits, when that place is known (a layer, Big Board's grid,
     * Ink's paper); null on the wallpaper. Only None reads it: a style's bare glyph reads against it, Big Board's tint and
     * Normal's lifted drawing stay readable against it.
     */
    /** [keep] false: drawn for a one-off look (an app's hue), not kept; nothing shows it. */
    suspend fun icon(key: AppKey, shape: IconShape, sizePx: Int, tile: Boolean = false, themed: StyleTokens? = null, names: Int? = null, keep: Boolean = true): ImageBitmap {
        val k = Key(key, shape, sizePx, tile, themed?.let(ThemedIcons::keyOf), if (shape == IconShape.NONE) names else null)
        cache.get(k)?.let { return it }
        return withContext(worker) { render(k).also { if (keep) cache.put(k, it) } }
    }

    /** Forget a package's icons, e.g. after it was updated. */
    fun invalidate(packageName: String) {
        cache.snapshot().keys.filter { it.key.packageName == packageName }.forEach { cache.remove(it) }
    }

    private fun render(k: Key): ImageBitmap {
        val size = k.sizePx
        val bitmap = createBitmap(size, size)
        val drawable = source.icon(k.key) ?: return bitmap.asImageBitmap()
        val canvas = Canvas(bitmap)
        // None draws no outline: drawings are lifted off a full square, and an icon that can't be lifted keeps the phone's shape.
        val none = k.shape == IconShape.NONE
        when {
            k.themed != null -> drawThemed(canvas, drawable, k.shape, size, k.themed, k.names)
            k.tile -> drawGlyph(canvas, drawable, k.shape, size, plain = false) { hue -> IconColour.boardTint(hue(), k.names) }
            none -> {
                val px = IntArray(size * size).also { plain(drawable, IconShape.SQUARE, size).getPixels(it, 0, size, 0, 0, size, size) }
                val lifted = GlyphMask.lift(px, size, onDark = k.names?.takeIf(IconColour::isLight))
                if (lifted != null) bitmap.setPixels(lifted, 0, size, 0, 0, size, size) else drawSmaller(canvas, drawable, IconShape.NONE, size)
            }
            else -> canvas.drawBitmap(plain(drawable, k.shape, size), 0f, 0f, null)
        }
        source.badge(k.key, size)?.let { it.setBounds(0, 0, size, size); it.draw(canvas) }
        return bitmap.asImageBitmap()
    }

    /**
     * A glyph in [tint] of the app's main hue, as Big Board's tiles show it: the app's single-colour layer (Android
     * 13+); else its drawing lifted off its background ([GlyphMask]); else its own icon at [TILE_CONTENT], centred.
     * [IconShape.NONE]: nothing clipped, the drawing lifted off a full square, the fallback in the phone's shape.
     * [plain]: lift only off a plain background (themed icons: a gradient or photo icon shows at 62 %, as None does);
     * Big Board's tile lifts off any. [tint] gets the app's main hue on demand (themed looks don't read it).
     * The single-colour glyph is drawn on its own and clipped there, so the tile under it keeps its smooth edge; one
     * that draws nothing counts as none.
     */
    private fun drawGlyph(canvas: Canvas, drawable: Drawable, shape: IconShape, size: Int, plain: Boolean, tint: (hue: () -> Float?) -> Int) {
        val none = shape == IconShape.NONE
        val glyph = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) (drawable as? AdaptiveIconDrawable)?.monochrome else null
        if (glyph != null) {
            val own = createBitmap(size, size)
            val ownCanvas = Canvas(own)
            glyph.mutate().colorFilter = PorterDuffColorFilter(tint { hueOf(drawable as AdaptiveIconDrawable) }, PorterDuff.Mode.SRC_IN)
            glyph.drawLayer(ownCanvas, size)
            if (!none) clearOutside(ownCanvas, ShapePaths.path(shape, size.toFloat()))
            val px = IntArray(size * size).also { own.getPixels(it, 0, size, 0, 0, size, size) }
            if (px.any { it ushr 24 != 0 }) {
                canvas.drawBitmap(own, 0f, 0f, null)
                return
            }
        }
        val full = plain(drawable, if (none) IconShape.SQUARE else shape, size)
        val px = IntArray(size * size).also { full.getPixels(it, 0, size, 0, 0, size, size) }
        val mask = GlyphMask.alpha(px, size, plain)
        if (mask != null) {
            // No glyph from the app: its drawing, lifted off its background, tinted like one.
            val colour = tint { IconColour.dominantHue(px) } and 0xFFFFFF
            val lifted = createBitmap(size, size).apply { setPixels(IntArray(size * size) { (mask[it] shl 24) or colour }, 0, size, 0, 0, size, size) }
            val inner = (size * LIFTED_CONTENT).roundToInt()
            val off = ((size - inner) / 2).toFloat()
            canvas.drawBitmap(lifted, null, RectF(off, off, off + inner, off + inner), Paint(Paint.FILTER_BITMAP_FLAG))
        } else {
            drawSmaller(canvas, drawable, shape, size)
        }
    }

    /**
     * A themed icon in the look [t] ([ThemedIcons.look]): the tile's fill (none, solid, or the 155° gradient), its
     * outline inside the shape, then the glyph in the look's colour. None: the glyph alone in the look's colour, moved
     * towards the [names]' colour just enough to read there (white names on the wallpaper; owner, 2026-11-29).
     */
    private fun drawThemed(canvas: Canvas, drawable: Drawable, shape: IconShape, size: Int, t: ThemedKey, names: Int?) {
        val hue = if (drawable is AdaptiveIconDrawable) hueOf(drawable)
        else IntArray(size * size).also { plain(drawable, IconShape.SQUARE, size).getPixels(it, 0, size, 0, 0, size, size) }.let(IconColour::dominantHue)
        val look = ThemedIcons.look(t, hue)
        if (shape == IconShape.NONE) {
            val colour = IconColour.bareGlyph(look.glyph, names)
            drawGlyph(canvas, drawable, shape, size, plain = true) { colour }
            return
        }
        val s = size.toFloat()
        val path = ShapePaths.path(shape, s)
        val fill = Paint(Paint.ANTI_ALIAS_FLAG)
        when (look.fill.size) {
            0 -> Unit
            1 -> canvas.drawPath(path, fill.apply { color = look.fill[0] })
            else -> {
                // CSS's 155°: towards (sin, −cos) of the angle, along a line as long as the square's extent that way.
                val a = Math.toRadians(GRADIENT_DEGREES)
                val dx = sin(a).toFloat(); val dy = (-cos(a)).toFloat()
                val half = (abs(dx) + abs(dy)) * s / 2
                val c = s / 2
                fill.shader = LinearGradient(c - dx * half, c - dy * half, c + dx * half, c + dy * half, look.fill[0], look.fill[1], Shader.TileMode.CLAMP)
                canvas.drawPath(path, fill)
            }
        }
        look.outline?.let { colour ->
            // Twice the width on the edge, then what's outside cleared: the outline lies inside the shape.
            canvas.drawPath(path, Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeWidth = 2 * OUTLINE * s; color = colour })
            clearOutside(canvas, path)
        }
        drawGlyph(canvas, drawable, shape, size, plain = true) { look.glyph }
    }

    /** The app's own icon in [shape] at [TILE_CONTENT] of [size], centred: what shows when there's nothing to lift. */
    private fun drawSmaller(canvas: Canvas, drawable: Drawable, shape: IconShape, size: Int) {
        val inner = (size * TILE_CONTENT).roundToInt()
        val off = ((size - inner) / 2).toFloat()
        canvas.drawBitmap(plain(drawable, shape, inner), off, off, null)
    }

    /** The app's own icon in [shape] at [size] pixels. */
    private fun plain(drawable: Drawable, shape: IconShape, size: Int): Bitmap {
        val bitmap = createBitmap(size, size)
        val canvas = Canvas(bitmap)
        val path = ShapePaths.path(shape, size.toFloat())
        if (drawable is AdaptiveIconDrawable) {
            drawable.background?.drawLayer(canvas, size)
            drawable.foreground?.drawLayer(canvas, size)
        } else {
            canvas.drawPath(path, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE })
            val inner = (size * 0.7f).toInt()
            val off = (size - inner) / 2
            drawable.setBounds(off, off, off + inner, off + inner)
            drawable.draw(canvas)
        }
        clearOutside(canvas, path)
        return bitmap
    }

    /** The main hue of the app's colour layers, drawn square: the glyph's tint follows the app's colour. */
    private fun hueOf(drawable: AdaptiveIconDrawable): Float? {
        val bitmap = createBitmap(HUE_SAMPLE, HUE_SAMPLE)
        val canvas = Canvas(bitmap)
        drawable.background?.drawLayer(canvas, HUE_SAMPLE)
        drawable.foreground?.drawLayer(canvas, HUE_SAMPLE)
        val px = IntArray(HUE_SAMPLE * HUE_SAMPLE).also { bitmap.getPixels(it, 0, HUE_SAMPLE, 0, 0, HUE_SAMPLE, HUE_SAMPLE) }
        return IconColour.dominantHue(px)
    }

    /** An adaptive layer is 1.5× the visible icon: a quarter of the size sticks out on every side. */
    private fun Drawable.drawLayer(canvas: Canvas, size: Int) {
        val q = size / 4
        setBounds(-q, -q, size + q, size + q); draw(canvas)
    }

    /**
     * Clears everything outside [shape], with smooth (anti-aliased) edges. The shape is added to a new path, not
     * copied: Android 10–13 draw a copied rectangles-only path (the square) as a region, ignoring its inverse fill, and
     * cleared the whole icon.
     */
    private fun clearOutside(canvas: Canvas, shape: Path) {
        val outside = Path().apply { addPath(shape); fillType = Path.FillType.INVERSE_WINDING }
        canvas.drawPath(outside, Paint(Paint.ANTI_ALIAS_FLAG).apply { xfermode = PorterDuffXfermode(PorterDuff.Mode.CLEAR) })
    }

    private companion object {
        /** How much of Big Board's tile an app's own icon fills when it has no single-colour glyph. */
        const val TILE_CONTENT = 0.62f

        /** How much of the tile a lifted drawing (from a whole icon, not a glyph layer) fills. */
        const val LIFTED_CONTENT = 0.8f

        /** Ink's themed outline: 1.5 dp on the prototype's 52 dp icon. */
        const val OUTLINE = 1.5f / 52f

        /** Glass's themed tile: the prototype's `linear-gradient(155deg, …)`. */
        const val GRADIENT_DEGREES = 155.0

        /** The size the colour layers are drawn at to find their hue. */
        const val HUE_SAMPLE = 48

        /** An eighth of the app's memory class, as Android suggests for bitmap caches. */
        fun cacheBytes(context: Context): Int =
            context.getSystemService(ActivityManager::class.java).memoryClass * 1024 * 1024 / 8
    }
}

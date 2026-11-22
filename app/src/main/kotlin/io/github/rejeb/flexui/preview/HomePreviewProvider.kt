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

package io.github.rejeb.flexui.preview

import android.content.ContentProvider
import android.content.ContentValues
import android.content.Context
import android.content.pm.PackageManager
import android.database.Cursor
import android.database.MatrixCursor
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.Message
import android.os.Messenger
import android.os.Parcelable

/** Draws the home preview for the picker's [extras]; returns the surface to hand back and what holds it, or null. */
fun interface PreviewRenderer { fun render(context: Context, extras: Bundle): Pair<Parcelable, PreviewHost>? }

/**
 * Answers the phone's wallpaper settings (Pixel's Wallpaper & style) the way Launcher3 does: `get_preview` returns
 * a still drawing of the home screen. Found through HomeActivity's `com.android.launcher3.grid.control` meta-data.
 * Only callers holding BIND_WALLPAPER (the system picker) get anything; the picker's grid and shape messages are ignored.
 */
class HomePreviewProvider : ContentProvider() {
    internal var renderer: PreviewRenderer = PreviewRenderer { c, e ->
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) ComposePreviewRenderer.render(c, e) else null
    }
    internal val sessions by lazy { PreviewSessions() }

    override fun onCreate() = true

    override fun call(method: String, arg: String?, extras: Bundle?): Bundle? {
        val context = context ?: return null
        if (context.checkCallingPermission(BIND_WALLPAPER) != PackageManager.PERMISSION_GRANTED) return null
        if (method != GET_PREVIEW || extras == null || Build.VERSION.SDK_INT < Build.VERSION_CODES.R) return null
        val (surface, host) = renderer.render(context, extras) ?: return null
        sessions.open(host, extras.getBinder(KEY_HOST_TOKEN))
        val callback = Message.obtain().apply { replyTo = Messenger(Handler(Looper.getMainLooper()) { true }) }
        return Bundle().apply { putParcelable(KEY_SURFACE_PACKAGE, surface); putParcelable(KEY_CALLBACK, callback) }
    }

    override fun query(uri: Uri, projection: Array<out String>?, selection: String?, args: Array<out String>?, sort: String?): Cursor =
        MatrixCursor(arrayOf("name"))
    override fun getType(uri: Uri): String? = null
    override fun insert(uri: Uri, values: ContentValues?): Uri? = null
    override fun delete(uri: Uri, selection: String?, args: Array<out String>?) = 0
    override fun update(uri: Uri, values: ContentValues?, selection: String?, args: Array<out String>?) = 0

    internal companion object {
        const val BIND_WALLPAPER = "android.permission.BIND_WALLPAPER"
        const val GET_PREVIEW = "get_preview"
        const val KEY_HOST_TOKEN = "host_token"
        const val KEY_SURFACE_PACKAGE = "surface_package"
        const val KEY_CALLBACK = "callback"
    }
}

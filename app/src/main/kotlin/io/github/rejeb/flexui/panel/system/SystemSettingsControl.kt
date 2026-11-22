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

package io.github.rejeb.flexui.panel.system

import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.content.res.Resources
import android.provider.Settings
import androidx.core.net.toUri

/** Brightness and auto-rotate, which Android lets an app change once "Modify system settings" is granted. */
interface SystemSettingsControl {
    fun canWrite(): Boolean
    /** Android's "Modify system settings" screen for Flex UI. */
    fun requestIntent(): Intent
    /** The phone's top brightness: 255 on most phones, more on some makers' (up to 4095). */
    val maxBrightness: Int
    fun brightness(): Int
    /** [v] in 0..[maxBrightness]. */
    fun setBrightness(v: Int)
    fun autoBrightness(): Boolean
    fun setAutoBrightness(on: Boolean)
    fun autoRotate(): Boolean
    fun setAutoRotate(on: Boolean)
}

class SystemSettings(context: Context) : SystemSettingsControl {
    private val app = context.applicationContext
    private val cr get() = app.contentResolver

    override fun canWrite(): Boolean = Settings.System.canWrite(app)

    override fun requestIntent(): Intent = Intent(Settings.ACTION_MANAGE_WRITE_SETTINGS, "package:${app.packageName}".toUri())

    // Android's own maximum has no public constant; makers that raise it (Xiaomi's 2047, for one) set this resource.
    @delegate:SuppressLint("DiscouragedApi")
    override val maxBrightness: Int by lazy {
        val res = Resources.getSystem()
        val id = res.getIdentifier("config_screenBrightnessSettingMaximum", "integer", "android")
        (if (id != 0) runCatching { res.getInteger(id) }.getOrNull() else null)?.takeIf { it > 0 } ?: 255
    }

    override fun brightness(): Int = Settings.System.getInt(cr, Settings.System.SCREEN_BRIGHTNESS, maxBrightness / 2)
    override fun setBrightness(v: Int) = write { Settings.System.putInt(cr, Settings.System.SCREEN_BRIGHTNESS, v.coerceIn(0, maxBrightness)) }

    override fun autoBrightness(): Boolean =
        Settings.System.getInt(cr, Settings.System.SCREEN_BRIGHTNESS_MODE, 0) == Settings.System.SCREEN_BRIGHTNESS_MODE_AUTOMATIC
    override fun setAutoBrightness(on: Boolean) = write {
        Settings.System.putInt(
            cr, Settings.System.SCREEN_BRIGHTNESS_MODE,
            if (on) Settings.System.SCREEN_BRIGHTNESS_MODE_AUTOMATIC else Settings.System.SCREEN_BRIGHTNESS_MODE_MANUAL,
        )
    }

    override fun autoRotate(): Boolean = Settings.System.getInt(cr, Settings.System.ACCELEROMETER_ROTATION, 0) == 1
    override fun setAutoRotate(on: Boolean) = write { Settings.System.putInt(cr, Settings.System.ACCELEROMETER_ROTATION, if (on) 1 else 0) }

    /** Writes only with access; Android refuses (SecurityException) otherwise. */
    private inline fun write(block: () -> Unit) {
        if (!canWrite()) return
        try { block() } catch (_: SecurityException) { }
    }
}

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

import android.content.Context
import android.content.res.Configuration
import android.location.LocationManager
import android.net.ConnectivityManager
import android.os.PowerManager

/** Modes Android switches and lets any app read, with no permission: the tiles light up from them. */
class PhoneModes(context: Context) {
    private val app = context.applicationContext

    fun batterySaver(): Boolean = app.getSystemService(PowerManager::class.java)?.isPowerSaveMode == true

    fun location(): Boolean = app.getSystemService(LocationManager::class.java)?.isLocationEnabled == true

    /** Android's dark theme, as the configuration says (Flex UI's own styles don't change it). */
    fun darkTheme(): Boolean =
        app.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK == Configuration.UI_MODE_NIGHT_YES

    /** On: Android restricts background data, whether or not the user let Flex UI through. */
    fun dataSaver(): Boolean =
        app.getSystemService(ConnectivityManager::class.java)?.restrictBackgroundStatus.let {
            it != null && it != ConnectivityManager.RESTRICT_BACKGROUND_STATUS_DISABLED
        }
}

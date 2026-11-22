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

package io.github.rejeb.flexui.home

import android.app.role.RoleManager
import android.content.Context
import android.content.Intent
import android.provider.Settings

/** Whether Android uses Flex UI as the home app, and how to ask for it. */
class HomeRole(context: Context) {
    private val roles: RoleManager? = context.applicationContext.getSystemService(RoleManager::class.java)

    fun isDefault(): Boolean = roles?.isRoleHeld(RoleManager.ROLE_HOME) == true

    /** Android's "Set as home app" dialog when the phone offers it, otherwise Android's home-app screen. */
    fun requestIntent(): Intent =
        roles?.takeIf { it.isRoleAvailable(RoleManager.ROLE_HOME) }?.createRequestRoleIntent(RoleManager.ROLE_HOME)
            ?: settingsIntent()

    /** Android's own "Default home app" screen; every phone has one. */
    fun settingsIntent(): Intent = Intent(Settings.ACTION_HOME_SETTINGS)
}

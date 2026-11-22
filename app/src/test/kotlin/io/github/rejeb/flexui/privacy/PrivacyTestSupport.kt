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

package io.github.rejeb.flexui.privacy

import android.content.pm.ApplicationInfo
import android.content.pm.PackageInfo
import android.content.pm.PackageManager
import android.provider.Settings
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf

internal val app get() = RuntimeEnvironment.getApplication()
internal const val GEMINI = "com.google.android.apps.bard"

fun installGemini() = shadowOf(app.packageManager).installPackage(
    PackageInfo().apply { packageName = GEMINI; applicationInfo = ApplicationInfo().apply { packageName = GEMINI; enabled = true; nonLocalizedLabel = "Gemini" } },
)
fun disableGemini() = app.packageManager.setApplicationEnabledSetting(GEMINI, PackageManager.COMPONENT_ENABLED_STATE_DISABLED_USER, 0)
fun enableGemini() = app.packageManager.setApplicationEnabledSetting(GEMINI, PackageManager.COMPONENT_ENABLED_STATE_ENABLED, 0)
/** Android's digital assistant setting: "" is None, a component is an assistant app. */
fun setAssistant(value: String) { Settings.Secure.putString(app.contentResolver, "assistant", value) }

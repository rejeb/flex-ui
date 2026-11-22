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

import android.content.Context
import android.content.pm.PackageManager
import android.provider.Settings
import io.github.rejeb.flexui.core.privacy.Check

/**
 * Reads what Android shares about the "No assistant" steps. Gemini's state is public (with Gemini in the manifest's
 * queries); the digital assistant setting may be refused to apps, so [readAssistant] can throw.
 */
class AssistantProbe(
    context: Context,
    private val readAssistant: () -> String? = { Settings.Secure.getString(context.applicationContext.contentResolver, ASSISTANT_SETTING) },
) {
    private val pm = context.applicationContext.packageManager

    fun geminiInstalled(): Boolean = try {
        pm.getApplicationInfo(AssistantIntents.GEMINI, PackageManager.MATCH_DISABLED_COMPONENTS)
        true
    } catch (_: PackageManager.NameNotFoundException) {
        false
    }

    /** Not installed or disabled: done. */
    fun geminiOff(): Check {
        val info = try {
            pm.getApplicationInfo(AssistantIntents.GEMINI, PackageManager.MATCH_DISABLED_COMPONENTS)
        } catch (_: PackageManager.NameNotFoundException) {
            return Check.DONE
        }
        val setting = try { pm.getApplicationEnabledSetting(AssistantIntents.GEMINI) } catch (_: IllegalArgumentException) { return Check.DONE }
        return when (setting) {
            PackageManager.COMPONENT_ENABLED_STATE_ENABLED -> Check.NOT_DONE
            PackageManager.COMPONENT_ENABLED_STATE_DEFAULT -> if (info.enabled) Check.NOT_DONE else Check.DONE
            else -> Check.DONE // disabled by the user, by the maker, or until used
        }
    }

    /** "" is None; a component is an assistant app; no value, or a refusal, and only the user can say. */
    fun assistantNone(): Check {
        val value = try {
            readAssistant()
        } catch (_: SecurityException) {
            return Check.UNKNOWN
        } catch (_: IllegalArgumentException) {
            return Check.UNKNOWN
        }
        return when {
            value == null -> Check.UNKNOWN
            value.isEmpty() -> Check.DONE
            else -> Check.NOT_DONE
        }
    }

    private companion object {
        /** Settings.Secure.ASSISTANT, hidden from the SDK. */
        const val ASSISTANT_SETTING = "assistant"
    }
}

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

import android.content.Intent
import android.provider.Settings
import androidx.core.net.toUri
import io.github.rejeb.flexui.core.settings.AssistantStep

/** The Android screens the "No assistant" steps open: Android asks the user to make each change. */
object AssistantIntents {
    const val GEMINI = "com.google.android.apps.bard"

    /**
     * Gemini in Gmail, Messages and Chrome is switched in each app's "Google Workspace smart features"; Google has no
     * single page for it, so this opens Google's help on those controls.
     */
    const val GOOGLE_SMART_FEATURES = "https://support.google.com/mail/answer/15604322"

    fun forStep(step: AssistantStep): Intent = all(step).first()

    /** The step's screen, then what to try on phones that lack it. */
    fun all(step: AssistantStep): List<Intent> = when (step) {
        AssistantStep.NONE -> listOf(Intent(Settings.ACTION_VOICE_INPUT_SETTINGS), Intent(Settings.ACTION_MANAGE_DEFAULT_APPS_SETTINGS), Intent(Settings.ACTION_SETTINGS))
        AssistantStep.GEMINI_OFF -> listOf(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, "package:$GEMINI".toUri()), Intent(Settings.ACTION_APPLICATION_SETTINGS))
        // No standard screen: Settings, with the path written out above the button.
        AssistantStep.POWER_BUTTON -> listOf(Intent(Settings.ACTION_SETTINGS))
    }

    fun googleAccount(): Intent = Intent(Intent.ACTION_VIEW, GOOGLE_SMART_FEATURES.toUri()).addCategory(Intent.CATEGORY_BROWSABLE)
}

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

import io.github.rejeb.flexui.core.privacy.Check
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class AssistantProbeTest {
    @Test fun geminiNotInstalledIsDone() = assertEquals(Check.DONE, AssistantProbe(app).geminiOff())
    @Test fun geminiDisabledIsDoneEnabledIsNot() {
        installGemini(); assertEquals(Check.NOT_DONE, AssistantProbe(app).geminiOff())
        disableGemini(); assertEquals(Check.DONE, AssistantProbe(app).geminiOff())
        enableGemini(); assertEquals(Check.NOT_DONE, AssistantProbe(app).geminiOff())
    }
    @Test fun geminiInstalledIsReported() {
        assertFalse(AssistantProbe(app).geminiInstalled())
        installGemini(); disableGemini(); assertTrue(AssistantProbe(app).geminiInstalled())
    }
    @Test fun assistantSetToNoneIsDone() { setAssistant(""); assertEquals(Check.DONE, AssistantProbe(app).assistantNone()) }
    @Test fun anAssistantAppIsNotDone() {
        setAssistant("com.google.android.googlequicksearchbox/com.google.android.voiceinteraction.GsaVoiceInteractionService")
        assertEquals(Check.NOT_DONE, AssistantProbe(app).assistantNone())
    }
    @Test fun noValueIsUnknown() = assertEquals(Check.UNKNOWN, AssistantProbe(app).assistantNone())
    // Android 12+ may refuse to share the setting with apps.
    @Test fun refusedIsUnknown() = assertEquals(Check.UNKNOWN, AssistantProbe(app, readAssistant = { throw SecurityException() }).assistantNone())
}

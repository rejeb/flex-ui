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

package io.github.rejeb.flexui.settings

import androidx.datastore.core.DataStoreFactory
import io.github.rejeb.flexui.appGraph
import io.github.rejeb.flexui.core.settings.AppKey
import io.github.rejeb.flexui.core.settings.FlexSettings
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import java.io.File

@RunWith(RobolectricTestRunner::class)
class SettingsRepositoryTest {
    @get:Rule val tmp = TemporaryFolder()

    private fun repo(scope: CoroutineScope, file: File) =
        SettingsRepository(DataStoreFactory.create(FlexSettingsSerializer, scope = scope, produceFile = { file }))

    @Test fun freshStoreGivesDefaults() = runTest {
        assertEquals(FlexSettings(), repo(backgroundScope, tmp.newFile("a.json").also { it.delete() }).settings.first())
    }

    @Test fun updatesPersist() = runTest {
        val f = tmp.newFile("b.json").also { it.delete() }
        val scope1 = CoroutineScope(coroutineContext + Job())
        repo(scope1, f).update { it.copy(cols = 4) }; scope1.cancel()
        assertEquals(4, repo(backgroundScope, f).settings.first().cols)
    }

    // An update, Android closing Flex UI, or a trip to another launcher: the next start reads the same layout,
    // empty cells included.
    @Test fun layoutSurvivesARestart() = runTest {
        val f = tmp.newFile("l.json").also { it.delete() }
        val layout = listOf(AppKey.of("a", "a.M", 0), null, AppKey.of("b", "b.M", 0))
        val scope1 = CoroutineScope(coroutineContext + Job())
        repo(scope1, f).update { it.copy(layout = layout) }; scope1.cancel()
        assertEquals(layout, repo(backgroundScope, f).settings.first().layout)
    }

    // Changing another setting (theme, grid) after a restart keeps the layout.
    @Test fun otherChangesKeepTheLayout() = runTest {
        val f = tmp.newFile("m.json").also { it.delete() }
        val layout = listOf(null, AppKey.of("a", "a.M", 0))
        val scope1 = CoroutineScope(coroutineContext + Job())
        repo(scope1, f).update { it.copy(layout = layout) }; scope1.cancel()
        val scope2 = CoroutineScope(coroutineContext + Job())
        repo(scope2, f).update { it.copy(cols = 4) }; scope2.cancel()
        assertEquals(layout, repo(backgroundScope, f).settings.first().layout)
    }

    @Test fun corruptFileGivesDefaults() = runTest {
        val f = tmp.newFile("c.json").apply { writeText("{\"cols\": ") }
        assertEquals(FlexSettings(), repo(backgroundScope, f).settings.first())
    }

    // A file that exists but can't be read (here: a folder in its place) must not crash the home screen.
    @Test fun unreadableFileGivesDefaults() = runTest {
        val f = tmp.newFolder("d.json")
        assertEquals(FlexSettings(), repo(backgroundScope, f).settings.first())
    }

    @Test fun appGraphComesFromTheApplication() = runTest {
        assertEquals(FlexSettings(), RuntimeEnvironment.getApplication().appGraph.settings.settings.first())
    }
}

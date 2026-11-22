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

package io.github.rejeb.flexui.core.apps

import io.github.rejeb.flexui.core.settings.AppKey
import org.junit.Assert.assertEquals
import org.junit.Test

class AppSearchTest {
    private fun apps(vararg labels: String) = labels.mapIndexed { i, l -> AppEntry(AppKey.of("p$i", "p$i.Main", 0), l, AppCategory.OTHER, 0, null) }
    private fun labels(found: List<AppEntry>) = found.map { it.label }

    @Test fun accentsAndCaseIgnored() = assertEquals(listOf("Émeraude"), labels(AppSearch.search(apps("Émeraude", "Maps"), "EME")))
    @Test fun prefixBeforeContains() = assertEquals(listOf("Maps", "Google Maps"), labels(AppSearch.search(apps("Google Maps", "Maps"), "ma")))
    @Test fun emptyQueryGivesNothing() = assertEquals(emptyList<AppEntry>(), AppSearch.search(apps("Maps"), " "))
    @Test fun prefixThenWordStartThenContainsEachAToZ() = assertEquals(
        listOf("Maps", "Mastodon", "Google Maps", "Gmail"),
        labels(AppSearch.search(apps("Gmail", "Google Maps", "Mastodon", "Maps", "Clock"), "ma")),
    )
    @Test fun accentedQueryFindsPlainName() = assertEquals(listOf("Cafe"), labels(AppSearch.search(apps("Cafe"), "café")))
    @Test fun normalise() = assertEquals("emeraude", AppSearch.normalise("ÉMERAUDE"))
}

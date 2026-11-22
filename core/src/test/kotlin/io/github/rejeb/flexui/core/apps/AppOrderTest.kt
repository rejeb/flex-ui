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
import java.text.Collator
import java.util.Locale

class AppOrderTest {
    private val byName = Collator.getInstance(Locale.ENGLISH)
    private fun key(l: String) = AppKey.of("p.${l.lowercase()}", "p.${l.lowercase()}.Main", 0)
    private fun keys(vararg l: String) = l.map(::key)
    private fun app(l: String, cat: AppCategory = AppCategory.OTHER, installedAt: Long = 0, hue: Float? = null) = AppEntry(key(l), l, cat, installedAt, hue)
    private fun apps(vararg l: String) = l.map { app(it) }
    private fun labels(list: List<AppEntry>) = list.map { it.label }

    @Test fun nameIsCaseInsensitive() = assertEquals(listOf("apple", "Banana", "cherry"), labels(AppOrder.byName(apps("Banana", "cherry", "apple"), byName)))

    @Test fun paginateFullPagesThenRest() {
        assertEquals(listOf(listOf(1, 2), listOf(3)), AppOrder.paginate(listOf(1, 2, 3), 2))
        assertEquals(listOf(emptyList<Int>()), AppOrder.paginate(emptyList<Int>(), 4))
    }
}

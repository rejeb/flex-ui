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

import java.text.Normalizer
import java.util.Locale

/** App search: names only, on the phone, ignoring accents and case. */
object AppSearch {
    private val marks = Regex("\\p{Mn}+")
    private val wordBreak = Regex("[^\\p{L}\\p{N}]+")

    /** "Émeraude" → "emeraude": decomposed, accents dropped, lower case. */
    fun normalise(s: String): String = marks.replace(Normalizer.normalize(s, Normalizer.Form.NFD), "").lowercase(Locale.ROOT)

    /**
     * Apps whose name starts with [query], then those with a word that starts with it, then those containing it;
     * A–Z inside each group. A blank query finds nothing.
     */
    fun search(apps: List<AppEntry>, query: String): List<AppEntry> {
        val q = normalise(query.trim())
        if (q.isEmpty()) return emptyList()
        return apps.mapNotNull { app ->
            val name = normalise(app.label)
            val rank = when {
                name.startsWith(q) -> 0
                name.split(wordBreak).any { it.startsWith(q) } -> 1
                q in name -> 2
                else -> return@mapNotNull null
            }
            Triple(rank, name, app)
        }.sortedWith(compareBy({ it.first }, { it.second }, { it.third.label })).map { it.third }
    }
}

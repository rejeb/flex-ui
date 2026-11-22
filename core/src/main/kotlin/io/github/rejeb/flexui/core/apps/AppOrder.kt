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

/**
 * Lists of apps: by name (search and lists), and cut into pages. Where apps sit on the home screen is the user's
 * layout ([HomeLayout]). [byName] is the phone's collator, from the caller, so names sort the way the user's
 * language does.
 */
object AppOrder {
    fun byName(apps: List<AppEntry>, byName: Comparator<in String>): List<AppEntry> = apps.sortedWith(compareBy(byName) { it.label })

    /** Full pages, then the rest. An empty list is one empty page, so there is always a page to show. */
    fun <T> paginate(list: List<T>, perPage: Int): List<List<T>> = if (list.isEmpty()) listOf(emptyList()) else list.chunked(perPage)
}

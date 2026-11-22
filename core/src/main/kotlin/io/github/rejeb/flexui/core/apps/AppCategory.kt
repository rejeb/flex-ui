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

/** Flex UI's groups for the Category sort, from the category an app declares to Android. */
enum class AppCategory {
    SOCIAL, MEDIA, WORK, TOOLS, GAMES, SYSTEM, OTHER;

    companion object {
        /** [androidCategory] is `ApplicationInfo.category`: -1 when the app declares none. */
        fun from(androidCategory: Int, isSystem: Boolean): AppCategory = when (androidCategory) {
            4 -> SOCIAL
            1, 2, 3, 5 -> MEDIA
            7 -> WORK
            6, 8 -> TOOLS
            0 -> GAMES
            else -> if (isSystem) SYSTEM else OTHER
        }
    }
}

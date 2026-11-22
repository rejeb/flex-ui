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

import org.junit.Assert.assertEquals
import org.junit.Test

class AppCategoryTest {
    @Test fun mapping() {
        assertEquals(AppCategory.GAMES, AppCategory.from(0, false)); assertEquals(AppCategory.MEDIA, AppCategory.from(3, false))
        assertEquals(AppCategory.SYSTEM, AppCategory.from(-1, true)); assertEquals(AppCategory.OTHER, AppCategory.from(-1, false))
    }

    // ApplicationInfo.CATEGORY_*: 0 game, 1 audio, 2 video, 3 image, 4 social, 5 news, 6 maps, 7 productivity, 8 accessibility.
    @Test fun everyAndroidCategory() = assertEquals(
        listOf(AppCategory.GAMES, AppCategory.MEDIA, AppCategory.MEDIA, AppCategory.MEDIA, AppCategory.SOCIAL,
            AppCategory.MEDIA, AppCategory.TOOLS, AppCategory.WORK, AppCategory.TOOLS),
        (0..8).map { AppCategory.from(it, true) },
    )
}

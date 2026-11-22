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

package io.github.rejeb.flexui.core.settings

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class AppKeyTest {
    @Test fun parseAndFormat() {
        val k = AppKey.parse("com.x/com.x.Main#10")!!
        assertEquals("com.x", k.packageName); assertEquals("com.x.Main", k.className); assertEquals(10, k.userId)
        assertEquals(k, AppKey.of("com.x", "com.x.Main", 10))
        listOf("", "com.x", "com.x/Main", "com.x/Main#u").forEach { assertNull(it, AppKey.parse(it)) }
    }
}

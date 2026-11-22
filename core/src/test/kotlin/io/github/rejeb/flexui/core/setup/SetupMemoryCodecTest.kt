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

package io.github.rejeb.flexui.core.setup

import org.junit.Assert.assertEquals
import org.junit.Test

class SetupMemoryCodecTest {
    @Test fun roundTrip() {
        val m = SetupMemory(true, true, setOf(Need.HOME), setOf(Need.ANY_APP))
        assertEquals(m, SetupMemoryCodec.decode(SetupMemoryCodec.encode(m)))
    }

    @Test fun corruptOrMissingGivesDefaults() {
        assertEquals(SetupMemory(), SetupMemoryCodec.decode("{oops"))
        assertEquals(SetupMemory(), SetupMemoryCodec.decode(null))
        assertEquals(SetupMemory(), SetupMemoryCodec.decode(""))
        assertEquals(SetupMemory(), SetupMemoryCodec.decode("[1]"))
    }

    @Test fun unknownNamesAndWrongTypesFallBackKeyByKey() = assertEquals(
        SetupMemory(allowed = setOf(Need.HOME)),
        SetupMemoryCodec.decode("""{"allowed":["HOME","USAGE"],"notified":"x","setupDone":"yes"}"""),
    )

    @Test fun keysAreSavedByName() = assertEquals(
        SetupMemory(setupDone = true, setupOffered = false, notified = setOf(Need.DND)),
        SetupMemoryCodec.decode("""{"setupDone":true,"setupOffered":false,"notified":["DND"]}"""),
    )
}

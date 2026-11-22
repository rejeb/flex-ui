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

package io.github.rejeb.flexui.setup

import io.github.rejeb.flexui.core.setup.Need
import io.github.rejeb.flexui.core.setup.SetupMemory
import io.github.rejeb.flexui.fakes.FakeSetupStore
import java.io.File
import javax.xml.parsers.DocumentBuilderFactory
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.w3c.dom.Element

/** The setup memory never leaves the phone: a restore would report permissions as broken that were never on there. */
class BackupRulesTest {
    private fun excludes(file: String, section: String?): List<Pair<String, String>> {
        val doc = DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(File("src/main/res/xml/$file"))
        val root = if (section == null) doc.documentElement else doc.getElementsByTagName(section).item(0) as Element
        val list = root.getElementsByTagName("exclude")
        return (0 until list.length).map { (list.item(it) as Element).let { e -> e.getAttribute("domain") to e.getAttribute("path") } }
    }

    @Test fun cloudBackupLeavesTheSetupMemoryOut() =
        assertTrue(("file" to "datastore/setup.json") in excludes("data_extraction_rules.xml", "cloud-backup"))

    @Test fun deviceTransferLeavesTheSetupMemoryOut() =
        assertTrue(("file" to "datastore/setup.json") in excludes("data_extraction_rules.xml", "device-transfer"))

    @Test fun olderAndroidBackupLeavesTheSetupMemoryOut() =
        assertTrue(("file" to "datastore/setup.json") in excludes("backup_rules.xml", null))

    // A corrupt or missing file (first run, the boot receiver): the defaults, never a crash.
    @Test fun aCorruptFileGivesTheDefaults() = runTest {
        assertEquals(SetupMemory(), SetupMemorySerializer.readFrom("{garbage".byteInputStream()))
        assertEquals(SetupMemory(), SetupMemorySerializer.readFrom("".byteInputStream()))
    }

    @Test fun theStoreSavesChanges() = runTest {
        val store = SetupStore(FakeSetupStore())
        store.update { it.copy(allowed = setOf(Need.HOME)) }
        assertEquals(setOf(Need.HOME), store.memory.first().allowed)
    }
}

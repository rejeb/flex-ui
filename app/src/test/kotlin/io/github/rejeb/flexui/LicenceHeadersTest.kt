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

package io.github.rejeb.flexui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/** Flex UI is under the Apache License 2.0: the LICENSE at the root, and its header at the top of every source file. */
class LicenceHeadersTest {
    // Unit tests run from the app module; the project is its parent.
    private val root = File("").absoluteFile.let { if (File(it, "settings.gradle.kts").exists()) it else it.parentFile }

    @Test fun theLicenceIsApache2() {
        val text = File(root, "LICENSE").readText()
        assertTrue(text.contains("Apache License") && text.contains("Version 2.0, January 2004"))
    }

    @Test fun everySourceFileCarriesTheApacheHeader() {
        val missing = sources().filterNot { file ->
            val top = file.useLines { it.take(HEAD_LINES).joinToString("\n") }
            COPYRIGHT.containsMatchIn(top) && LICENSED in top && LICENCE_URL in top
        }.map { it.relativeTo(root).path }
        assertEquals("Files without the Apache 2.0 header", emptyList<String>(), missing)
    }

    @Test fun theCheckSeesTheWholeProject() {
        val names = sources().map { it.relativeTo(root).path }.toSet()
        listOf(
            "settings.gradle.kts", "app/build.gradle.kts", "app/src/main/AndroidManifest.xml",
            "app/src/main/res/values/strings.xml", "gradle/libs.versions.toml", ".github/workflows/release.yml",
            "core/src/main/kotlin/io/github/rejeb/flexui/core/setup/SetupRules.kt",
            "app/src/test/kotlin/io/github/rejeb/flexui/LicenceHeadersTest.kt",
        ).forEach { assertTrue(it, it in names) }
        assertTrue(names.none { it.startsWith("app/build/") || it == "local.properties" || it.endsWith("gradle-wrapper.properties") })
    }

    /** The project's own text sources: generated, local and third-party files (Gradle's wrapper, the font licences) are left out. */
    private fun sources(): List<File> = root.walkTopDown()
        .onEnter { it == root || it.name !in SKIPPED_DIRS }
        .filter { it.isFile && it.extension in EXTENSIONS && it.name !in SKIPPED_FILES }
        .toList()

    private companion object {
        const val HEAD_LINES = 25
        val COPYRIGHT = Regex("""Copyright \d{4}(-\d{4})? rbenrejeb""")
        const val LICENSED = "Licensed under the Apache License, Version 2.0"
        const val LICENCE_URL = "http://www.apache.org/licenses/LICENSE-2.0"
        val EXTENSIONS = setOf("kt", "kts", "xml", "toml", "properties", "keep", "yml", "yaml")
        val SKIPPED_DIRS = setOf("build", ".gradle", ".kotlin", ".idea", ".git", "docs", ".superpowers", ".claude", ".remember", "wrapper")
        val SKIPPED_FILES = setOf("local.properties", "keystore.properties")
    }
}

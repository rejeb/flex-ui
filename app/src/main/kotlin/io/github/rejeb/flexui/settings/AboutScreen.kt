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

package io.github.rejeb.flexui.settings

import android.content.Context
import android.content.pm.PackageManager
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.colorResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import io.github.rejeb.flexui.R
import io.github.rejeb.flexui.core.style.FontId
import io.github.rejeb.flexui.theme.licenceFile

/**
 * About: the icon, the version, the Setup row (the walkthrough again; [setupSub] says what is off or broken), Flex UI's
 * Apache License 2.0 (the project's LICENSE, shipped in the app) and the licence of each bundled font, which opens in
 * full. Setup is here rather than on the list (owner), out of the way of a stray tap.
 */
@Composable
internal fun AboutScreen(modifier: Modifier = Modifier, setupSub: String? = null, onSetup: () -> Unit = {}) {
    val context = LocalContext.current
    // A few kilobytes from the APK's assets: read once.
    val licence = remember { context.asset("LICENSE") }
    val version = remember { context.versionName() }
    Column(modifier.verticalScroll(rememberScrollState())) {
        Column(Modifier.fillMaxWidth().padding(vertical = 16.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
            // The launcher icon as a phone shows it: the middle 72 of its 108 dp.
            Box(Modifier.size(88.dp).clip(RoundedCornerShape(22.dp)).background(colorResource(R.color.ic_launcher_background)), contentAlignment = Alignment.Center) {
                Image(painterResource(R.drawable.ic_launcher_foreground), null, Modifier.requiredSize(132.dp))
            }
            Text(stringResource(R.string.app_name), style = MaterialTheme.typography.headlineSmall)
            Text(stringResource(R.string.about_version, version), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        if (setupSub != null) {
            SettingsGroup(null) { NavRow(stringResource(R.string.settings_setup), setupSub, selected = false, onClick = onSetup) }
        }
        SettingsGroup(stringResource(R.string.about_licence)) {
            Text(licence, Modifier.padding(16.dp), style = MaterialTheme.typography.bodySmall)
        }
        SettingsGroup(stringResource(R.string.about_fonts)) {
            FONTS.forEach { (name, id) -> FontLicence(name, licenceFile(id)!!) }
        }
        Text(
            stringResource(R.string.about_third_party), Modifier.padding(horizontal = 20.dp, vertical = 8.dp),
            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

/** A font and its copyright line; tapping shows its whole licence. */
@Composable
private fun FontLicence(name: String, file: String) {
    val context = LocalContext.current
    val text = remember(file) { context.asset("licences/$file") }
    var open by rememberSaveable(file) { mutableStateOf(false) }
    NavRow(name, text.lineSequence().first().trim(), selected = false) { open = !open }
    if (open) Text(text, Modifier.padding(horizontal = 16.dp, vertical = 8.dp), style = MaterialTheme.typography.bodySmall)
}

/** The bundled fonts, by their own names: Big Board's, Tonal's, Ink's and Glass's (Phone uses the phone's font). */
private val FONTS = listOf(
    "IBM Plex Mono" to FontId.PLEX_MONO, "Roboto Flex" to FontId.ROBOTO_FLEX, "Space Grotesk" to FontId.SPACE_GROTESK, "Manrope" to FontId.MANROPE,
)

private fun Context.asset(path: String): String = assets.open(path).bufferedReader().use { it.readText() }

private fun Context.versionName(): String = try {
    packageManager.getPackageInfo(packageName, 0).versionName.orEmpty()
} catch (_: PackageManager.NameNotFoundException) {
    ""
}

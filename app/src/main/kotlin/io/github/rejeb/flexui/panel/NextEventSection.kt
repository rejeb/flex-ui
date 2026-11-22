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

package io.github.rejeb.flexui.panel

import io.github.rejeb.flexui.theme.inkCorners
import androidx.compose.ui.semantics.testTag
import android.Manifest
import android.content.Intent
import android.provider.Settings
import android.text.format.DateUtils
import androidx.activity.compose.LocalActivityResultRegistryOwner
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.net.toUri
import androidx.lifecycle.compose.LifecycleResumeEffect
import io.github.rejeb.flexui.R
import io.github.rejeb.flexui.appGraph
import io.github.rejeb.flexui.core.settings.Style
import io.github.rejeb.flexui.core.style.StyleTokens
import io.github.rejeb.flexui.panel.system.NextEvent
import io.github.rejeb.flexui.panel.system.startFirst
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date

/**
 * Next event: the date, and the next event within 24 hours (read off the main thread). Without the calendar
 * permission it asks for it; once Android stops asking (refused twice), the button opens Flex UI's app info instead.
 */
@Composable
internal fun NextEventSection(t: StyleTokens, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val calendar = context.appGraph.calendar
    var granted by remember(calendar) { mutableStateOf(calendar.granted()) }
    var reads by remember { mutableIntStateOf(0) }
    LifecycleResumeEffect(calendar) {
        granted = calendar.granted(); reads++
        onPauseOrDispose { }
    }
    var refused by rememberSaveable { mutableStateOf(false) }
    // Over another app (the panel from any app) there is no activity to show Android's permission prompt: "Allow"
    // then opens Flex UI's page in Android's settings, as after a refusal.
    val ask = if (LocalActivityResultRegistryOwner.current == null) null else {
        rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { ok ->
            granted = calendar.granted(); reads++
            if (!ok) refused = true
        }
    }
    // Loading, then the event (or nothing soon).
    val event by produceState<Loaded?>(null, granted, reads) {
        value = if (!granted) null else Loaded(withContext(Dispatchers.IO) { calendar.next(System.currentTimeMillis()) })
    }
    Row(modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        DateBadge(t, event?.event?.startsAt ?: System.currentTimeMillis())
        Column(Modifier.weight(1f)) {
            when {
                !granted -> {
                    Text(stringResource(R.string.calendar_needs), style = MaterialTheme.typography.bodyMedium, color = Color(t.fg))
                    TextButton(onClick = {
                        if (refused || ask == null) context.startFirst(listOf(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, "package:${context.packageName}".toUri())))
                        else ask.launch(Manifest.permission.READ_CALENDAR)
                    }) { Text(stringResource(R.string.calendar_allow)) }
                }
                event == null -> Unit
                event?.event == null -> Text(stringResource(R.string.calendar_nothing), style = MaterialTheme.typography.bodyMedium, color = Color(t.dim))
                else -> {
                    val e = event!!.event!!
                    Text(e.title.ifBlank { stringResource(R.string.calendar_no_title) }, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis, color = Color(t.fg))
                    Text(whenText(e), style = MaterialTheme.typography.bodySmall, color = Color(t.dim))
                }
            }
        }
    }
}

private class Loaded(val event: NextEvent?)

/** "All day", "14:30" (the phone's 12/24-hour format), or "Tomorrow, 09:00". */
@Composable
private fun whenText(e: NextEvent): String {
    if (e.allDay) return stringResource(R.string.calendar_all_day)
    val time = android.text.format.DateFormat.getTimeFormat(LocalContext.current).format(Date(e.startsAt))
    return if (DateUtils.isToday(e.startsAt)) time else stringResource(R.string.calendar_tomorrow, time)
}

/** The day and month on the style's accent, as in the prototype. */
@Composable
internal fun DateBadge(t: StyleTokens, at: Long) {
    val locale = LocalConfiguration.current.locales[0]
    val day = SimpleDateFormat("d", locale).format(Date(at))
    val month = SimpleDateFormat("MMM", locale).format(Date(at)).uppercase(locale).trimEnd('.')
    Column(
        Modifier.size(46.dp).background(Color(t.accent), if (t.style == Style.BOARD) RectangleShape else inkCorners(t, large = false, RoundedCornerShape(12.dp))).clearAndSetSemantics { testTag = "dateBadge" },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Text(day, fontSize = 19.sp, fontWeight = FontWeight.Bold, color = Color(t.accentInk), lineHeight = 19.sp)
        Text(month, fontSize = 9.sp, fontWeight = FontWeight.Bold, color = Color(t.accentInk), lineHeight = 10.sp)
    }
}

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

import androidx.annotation.StringRes
import androidx.compose.ui.graphics.vector.ImageVector
import io.github.rejeb.flexui.R
import io.github.rejeb.flexui.core.setup.Need
import io.github.rejeb.flexui.core.setup.SetupStep
import io.github.rejeb.flexui.panel.Glyphs

/** A need's words: its [name] in lists, the popup's title ([ask]), what it's for ([why]) and Allow's label. */
internal data class NeedText(@StringRes val name: Int, @StringRes val ask: Int, @StringRes val why: Int, @StringRes val allow: Int)

internal val Need.text: NeedText
    get() = when (this) {
        Need.HOME -> NeedText(R.string.need_home, R.string.set_as_home_title, R.string.why_home, R.string.setup_allow_home)
        Need.BOARD_WALLPAPER -> NeedText(R.string.need_board_wallpaper, R.string.ask_board_wallpaper, R.string.why_board_wallpaper, R.string.setup_allow_wallpaper)
        Need.INK_WALLPAPER -> NeedText(R.string.need_ink_wallpaper, R.string.ask_ink_wallpaper, R.string.why_ink_wallpaper, R.string.setup_allow_wallpaper)
        Need.CALENDAR -> NeedText(R.string.need_calendar, R.string.ask_calendar, R.string.why_calendar, R.string.setup_allow)
        Need.NOTIFICATIONS -> NeedText(R.string.need_notifications, R.string.ask_notifications, R.string.why_notifications, R.string.setup_allow)
        Need.WRITE_SETTINGS -> NeedText(R.string.need_write_settings, R.string.ask_write_settings, R.string.why_write_settings, R.string.setup_allow)
        Need.DND -> NeedText(R.string.need_dnd, R.string.ask_dnd, R.string.why_dnd, R.string.setup_allow)
        // The Play prominent disclosure, in full.
        Need.ANY_APP -> NeedText(R.string.panel_everywhere_title, R.string.ask_any_app, R.string.panel_everywhere_disclosure, R.string.setup_allow)
        Need.POST -> NeedText(R.string.need_post, R.string.ask_post, R.string.why_post, R.string.setup_allow)
    }

/** A background set as the phone's wallpaper (Big Board's grid, Ink's paper): "set", not "allowed". */
internal val Need.isWallpaper: Boolean get() = this == Need.BOARD_WALLPAPER || this == Need.INK_WALLPAPER

/** What Android shows after Allow. Flex UI's notifications get a dialog only while [postDialog] (see AccessReader). */
@StringRes
internal fun Need.how(postDialog: Boolean): Int = when (this) {
    Need.HOME -> R.string.how_home
    Need.BOARD_WALLPAPER -> R.string.how_board_wallpaper
    Need.INK_WALLPAPER -> R.string.how_ink_wallpaper
    Need.CALENDAR -> R.string.how_dialog
    Need.NOTIFICATIONS -> R.string.how_notifications
    Need.WRITE_SETTINGS -> R.string.how_write_settings
    Need.DND -> R.string.how_dnd
    Need.ANY_APP -> R.string.how_any_app
    Need.POST -> if (postDialog) R.string.how_dialog else R.string.how_post_settings
}

internal val Need.glyph: ImageVector
    get() = when (this) {
        Need.WRITE_SETTINGS -> Glyphs.sun
        Need.DND -> Glyphs.dnd
        else -> Glyphs.shield
    }

/** Android 13+ greys out these two switches for an app installed from a downloaded file ("restricted settings"). */
internal val Need.restricted: Boolean get() = this == Need.NOTIFICATIONS || this == Need.ANY_APP

internal data class StepText(@StringRes val name: Int, @StringRes val title: Int, @StringRes val intro: Int?)

internal val SetupStep.text: StepText
    get() = when (this) {
        SetupStep.HOME -> StepText(R.string.setup_home_name, R.string.setup_home_title, R.string.setup_home_intro)
        SetupStep.LOOK -> StepText(R.string.setup_look_name, R.string.setup_look_title, R.string.setup_look_intro)
        SetupStep.HOME_SCREEN -> StepText(R.string.setup_home_screen_name, R.string.setup_home_screen_title, R.string.setup_home_screen_intro)
        SetupStep.NOTIFICATIONS -> StepText(R.string.setup_notifications_name, R.string.setup_notifications_title, R.string.setup_notifications_intro)
        SetupStep.PANEL -> StepText(R.string.setup_panel_name, R.string.setup_panel_title, R.string.setup_panel_intro)
        SetupStep.PRIVACY -> StepText(R.string.setup_privacy_name, R.string.setup_privacy_title, R.string.setup_privacy_intro)
        SetupStep.DONE -> StepText(R.string.setup_done_name, R.string.setup_done_title, null)
    }

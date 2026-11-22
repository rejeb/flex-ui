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

import io.github.rejeb.flexui.core.info.InfoItem
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SettingsCodecTest {
    @Test fun nullEmptyOrCorruptGiveDefaults() {
        listOf(null, "", "{not json", "[]", "42").forEach { assertEquals(FlexSettings(), SettingsCodec.decode(it)) }
    }

    @Test fun defaultsMatchTheSpec() = with(FlexSettings()) {
        assertEquals(Style.PHONE, style); assertEquals(5, cols); assertEquals(6, rows)
        assertEquals(6, largeCols); assertEquals(5, largeRows); assertEquals(false, rotateOnPhone)
        assertEquals(CardStyle.COMPACT, cards); assertEquals(PanelSection.entries.map { SectionSetting(it, true) }, panelSections)
        assertEquals(emptyList<AppKey?>(), layout)
        // Owner, 2026-11-29: the search bar starts hidden, "Open from any app" starts on.
        assertEquals(false, searchBar); assertEquals(true, anyApp)
    }

    @Test fun largeGridRangesAreChecked() {
        val s = SettingsCodec.decode("""{"largeCols":11,"largeRows":4}""")
        assertEquals(6, s.largeCols); assertEquals(4, s.largeRows)
    }

    @Test fun savedKeysWinOthersStayDefault() {
        val s = SettingsCodec.decode("""{"cols":4,"style":"BOARD"}""")
        assertEquals(4, s.cols); assertEquals(Style.BOARD, s.style); assertEquals(6, s.rows)
    }

    @Test fun wrongTypeOutOfRangeAndUnknownAreDropped() {
        val s = SettingsCodec.decode("""{"cols":9,"rows":"7","sort":"SIDEWAYS","searchBar":"yes","dockSlots":3,"wallpaper":"dusk"}""")
        assertEquals(FlexSettings(), s)
    }

    // A bad entry becomes an empty cell, so the cells after it keep their place.
    @Test fun badAppKeysBecomeEmptyCells() {
        val s = SettingsCodec.decode("""{"layout":["a.b/a.b.Main#0","garbage",7,null]}""")
        assertEquals(listOf(AppKey.of("a.b", "a.b.Main", 0), null, null, null), s.layout)
    }

    @Test fun layoutRoundTripsWithEmptyCells() {
        val s = FlexSettings(layout = listOf(AppKey.of("a", "a.M", 0), null, AppKey.of("b", "b.M", 10)))
        assertEquals(s, SettingsCodec.decode(SettingsCodec.encode(s)))
    }

    // Sorting and the app drawer are gone: a file from before keeps its other settings and starts a new layout.
    @Test fun oldSortAndDrawerKeysAreIgnored() = assertEquals(
        FlexSettings(cols = 4),
        SettingsCodec.decode("""{"cols":4,"sort":"NAME","drawer":true,"home":["a/a.M#0"],"manualOrder":["a/a.M#0"]}"""),
    )

    // Owner, 2026-12-06: no "Open Android's menu"; a saved one goes, the rest keep their order.
    @Test fun savedAndroidMenuIsDropped() {
        val s = SettingsCodec.decode(
            """{"panelSections":[{"section":"TOGGLES","on":true},{"section":"ANDROID_MENU","on":true},{"section":"MEDIA","on":false}]}""",
        )
        assertEquals(
            listOf(PanelSection.TOGGLES, PanelSection.MEDIA, PanelSection.BRIGHTNESS, PanelSection.NOTIFICATIONS, PanelSection.NEXT_EVENT),
            s.panelSections.map { it.section },
        )
        assertTrue(PanelSection.entries.none { it.name == "ANDROID_MENU" })
    }
    @Test fun panelSectionsRepairMissingDuplicateAndUnknown() {
        val s = SettingsCodec.decode("""{"panelSections":[{"section":"MEDIA","on":false},{"section":"MEDIA","on":true},{"section":"WEATHER","on":true}]}""")
        assertEquals(SectionSetting(PanelSection.MEDIA, false), s.panelSections.first())
        assertEquals(PanelSection.entries.toSet(), s.panelSections.map { it.section }.toSet())
        assertEquals(PanelSection.entries.size, s.panelSections.size)
    }

    @Test fun roundTrip() {
        val s = FlexSettings(
            style = Style.BOARD, cols = 6, layout = listOf(AppKey.of("p", "p.A", 10), null),
            assistantConfirmed = setOf(AssistantStep.POWER_BUTTON), panelLayout = PanelLayout.SIDES, largeCols = 8, rotateOnPhone = true,
        )
        assertEquals(s, SettingsCodec.decode(SettingsCodec.encode(s)))
    }

    @Test fun roundTripEveryFieldChanged() {
        val k = AppKey.of("a", "a.M", 0)
        val s = FlexSettings(
            style = Style.BOARD, iconShapes = mapOf(Style.BOARD to IconShape.SQUIRCLE), iconStyles = mapOf(Style.PHONE to IconStyle.GLASS),
            cols = 4, rows = 7, largeCols = 10, largeRows = 8, rotateOnPhone = true, searchBar = true, anyApp = false,
            layout = listOf(null, k),
            badge = BadgeStyle.PREVIEW, cards = CardStyle.STACKS, panelLayout = PanelLayout.SPLIT,
            panelSections = PanelSection.entries.reversed().map { SectionSetting(it, it.ordinal % 2 == 0) },
            noAssistant = true, assistantConfirmed = setOf(AssistantStep.NONE), assistantSeenDone = setOf(AssistantStep.GEMINI_OFF),
        )
        assertEquals(s, SettingsCodec.decode(SettingsCodec.encode(s)))
    }

    // A build with the top widget saved its id; the widget is gone, the other settings stay.
    @Test fun oldTopWidgetKeyIsIgnored() {
        val s = SettingsCodec.decode("""{"style":"BOARD","topWidget":42,"cols":4}""")
        assertEquals(Style.BOARD, s.style); assertEquals(4, s.cols)
        assertFalse(SettingsCodec.encode(s.copy(cols = 4)).contains("topWidget"))
    }

    // A build with a bottom row to set up saved its slots and apps; the row is fixed now, the other settings stay.
    @Test fun oldBottomRowKeysAreIgnored() {
        val s = SettingsCodec.decode("""{"dockSlots":4,"dock":["a.b/a.b.Main#0"],"firstRunDone":true,"cols":4}""")
        assertEquals(FlexSettings(cols = 4), s)
        listOf("dockSlots", "\"dock\"", "firstRunDone").forEach { assertFalse(it, SettingsCodec.encode(s).contains(it)) }
    }

    // A build with five looks saved these; all five themes are back.
    @Test fun tonalDecodes() = assertEquals(Style.TONAL, SettingsCodec.decode("""{"style":"TONAL"}""").style)

    @Test fun tonalShapeRoundTrips() {
        val s = FlexSettings(style = Style.TONAL, iconShapes = mapOf(Style.TONAL to IconShape.NONE))
        assertEquals(s, SettingsCodec.decode(SettingsCodec.encode(s)))
    }

    @Test fun inkDecodes() = assertEquals(Style.INK, SettingsCodec.decode("""{"style":"INK"}""").style)

    @Test fun glassDecodes() = assertEquals(Style.GLASS, SettingsCodec.decode("""{"style":"GLASS"}""").style)

    // Every old look is back; the old build's other keys are dropped quietly.
    @Test fun oldKeysAreIgnored() = assertEquals(FlexSettings(cols = 4), SettingsCodec.decode("""{"scanlines":false,"iconShape":"CIRCLE","cols":4}"""))

    // ---- icon shape, one per theme (owner, 2026-11-28) ----

    // Phone's shape is gone (owner, 2026-11-28): a theme saved on it is back on its own shape.
    @Test fun phonesShapeIsDropped() =
        assertEquals(mapOf(Style.TONAL to IconShape.SQUARE), SettingsCodec.decode("""{"iconShapes":{"PHONE":"PHONE","TONAL":"SQUARE"}}""").iconShapes)
    // Icon styles (owner, 2026-11-28): one per theme, like the shapes; the switch they replace was never published.
    @Test fun noStylePickedByDefault() = assertEquals(emptyMap<Style, IconStyle>(), SettingsCodec.decode("{}").iconStyles)
    @Test fun iconStylesRoundTrip() {
        val s = FlexSettings(iconStyles = mapOf(Style.PHONE to IconStyle.BOARD, Style.BOARD to IconStyle.NORMAL))
        assertEquals(s, SettingsCodec.decode(SettingsCodec.encode(s)))
    }
    @Test fun unknownIconStyleEntriesAreDropped() {
        val s = SettingsCodec.decode("""{"iconStyles":{"PHONE":"GLASS","NOPE":"INK","TONAL":"SPARKLE","INK":3},"cols":4}""")
        assertEquals(mapOf(Style.PHONE to IconStyle.GLASS), s.iconStyles); assertEquals(4, s.cols)
    }
    @Test fun themedIconsKeyIsIgnored() = assertEquals(FlexSettings(), SettingsCodec.decode("""{"themedIcons":true}"""))
    @Test fun noShapePickedByDefault() = assertEquals(emptyMap<Style, IconShape>(), SettingsCodec.decode("{}").iconShapes)

    @Test fun iconShapesRoundTrip() {
        val m = mapOf(Style.PHONE to IconShape.NONE, Style.BOARD to IconShape.CIRCLE)
        assertEquals(m, SettingsCodec.decode(SettingsCodec.encode(FlexSettings(iconShapes = m))).iconShapes)
    }

    // Rounded is gone, "NEON" is no theme, 3 is no shape: each entry dropped on its own, the rest kept.
    @Test fun unknownShapesAreDropped() {
        val s = SettingsCodec.decode("""{"iconShapes":{"BOARD":"SQUARE","PHONE":"ROUNDED","NEON":"CIRCLE","X":3},"cols":4}""")
        assertEquals(mapOf(Style.BOARD to IconShape.SQUARE), s.iconShapes); assertEquals(4, s.cols)
    }

    // Plan 1's build saved one shape for every theme; the app isn't published, so it is simply ignored.
    @Test fun oldSingleShapeIsIgnored() {
        val s = SettingsCodec.decode("""{"iconShape":"CIRCLE","cols":4}""")
        assertEquals(emptyMap<Style, IconShape>(), s.iconShapes); assertEquals(4, s.cols)
    }

    // ---- the line under the time ----

    @Test fun infoDefaultsToBatteryAndAlarm() = assertEquals(listOf(InfoItem.BATTERY, InfoItem.ALARM), SettingsCodec.decode("{}").info)

    @Test fun infoRoundTrip() {
        val s = FlexSettings(
            info = listOf(InfoItem.WEEK, InfoItem.ZONE, InfoItem.COUNTDOWN), infoZone = "America/New_York", infoZoneLabel = "NYC",
            infoCountdownLabel = "Holiday", infoCountdownDate = "2026-12-04",
        )
        assertEquals(s, SettingsCodec.decode(SettingsCodec.encode(s)))
    }

    @Test fun infoKeepsOrderDropsUnknownAndDuplicates() =
        assertEquals(listOf(InfoItem.ALARM, InfoItem.BATTERY), SettingsCodec.decode("""{"info":["ALARM","NOPE","ALARM","BATTERY"]}""").info)

    @Test fun noInfoItemsIsAChoice() = assertEquals(emptyList<InfoItem>(), SettingsCodec.decode("""{"info":[]}""").info)

    @Test fun badZoneAndDateAreNone() {
        val s = SettingsCodec.decode("""{"infoZone":"Mars/Base","infoCountdownDate":"2026-13-40"}""")
        assertNull(s.infoZone); assertNull(s.infoCountdownDate)
    }

    @Test fun labelsTrimmedTo24() =
        assertEquals("x".repeat(24), SettingsCodec.decode("""{"infoZoneLabel":"  ${"x".repeat(30)} "}""").infoZoneLabel)

    @Test fun savedFavouriteAppsSectionIsDropped() {
        val s = SettingsCodec.decode("""{"panelSections":[{"section":"FAVOURITES","on":true},{"section":"MEDIA","on":false}]}""")
        assertEquals(SectionSetting(PanelSection.MEDIA, false), s.panelSections.first())
        assertEquals(PanelSection.entries.size, s.panelSections.size)
        assertTrue(s.panelSections.none { it.section.name == "FAVOURITES" })
    }

    @Test fun savedScreenTimeIsDropped() =
        assertEquals(listOf(InfoItem.BATTERY), SettingsCodec.decode("""{"info":["SCREEN_TIME","BATTERY"]}""").info)

    @Test fun savedSunriseIsDropped() =
        assertEquals(listOf(InfoItem.ALARM), SettingsCodec.decode("""{"info":["SUN","ALARM"]}""").info)
}

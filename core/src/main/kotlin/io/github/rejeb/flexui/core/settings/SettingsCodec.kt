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
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonArray
import kotlinx.serialization.json.putJsonObject

/**
 * Settings to and from JSON. Decoding keeps a key only when its type and value are allowed; anything else
 * (corrupt JSON, unknown keys, wrong types, out-of-range values) takes the default, key by key.
 */
object SettingsCodec {
    private val json = Json { isLenient = false }

    fun decode(text: String?): FlexSettings {
        if (text.isNullOrBlank()) return FlexSettings()
        val o = try {
            json.parseToJsonElement(text) as? JsonObject
        } catch (e: Exception) {
            null
        } ?: return FlexSettings()
        val d = FlexSettings()
        return FlexSettings(
            style = o.enum("style", Style.entries) ?: d.style,
            iconShapes = o.byTheme("iconShapes", IconShape.entries),
            iconStyles = o.byTheme("iconStyles", IconStyle.entries),
            cols = o.int("cols") { it in FlexSettings.COLS } ?: d.cols,
            rows = o.int("rows") { it in FlexSettings.ROWS } ?: d.rows,
            largeCols = o.int("largeCols") { it in FlexSettings.LARGE_COLS } ?: d.largeCols,
            largeRows = o.int("largeRows") { it in FlexSettings.LARGE_ROWS } ?: d.largeRows,
            rotateOnPhone = o.bool("rotateOnPhone") ?: d.rotateOnPhone,
            searchBar = o.bool("searchBar") ?: d.searchBar,
            info = o.infoItems("info") ?: d.info,
            infoZone = o.string("infoZone")?.takeIf(::isZone) ?: d.infoZone,
            infoZoneLabel = o.string("infoZoneLabel")?.label() ?: d.infoZoneLabel,
            infoCountdownLabel = o.string("infoCountdownLabel")?.label() ?: d.infoCountdownLabel,
            infoCountdownDate = o.string("infoCountdownDate")?.takeIf(::isDate) ?: d.infoCountdownDate,
            layout = o.cells("layout") ?: d.layout,
            badge = o.enum("badge", BadgeStyle.entries) ?: d.badge,
            cards = o.enum("cards", CardStyle.entries) ?: d.cards,
            panelLayout = o.enum("panelLayout", PanelLayout.entries) ?: d.panelLayout,
            panelSections = o.sections("panelSections") ?: d.panelSections,
            anyApp = o.bool("anyApp") ?: d.anyApp,
            noAssistant = o.bool("noAssistant") ?: d.noAssistant,
            assistantConfirmed = o.steps("assistantConfirmed") ?: d.assistantConfirmed,
            assistantSeenDone = o.steps("assistantSeenDone") ?: d.assistantSeenDone,
        )
    }

    fun encode(s: FlexSettings): String = buildJsonObject {
        put("style", s.style.name)
        putJsonObject("iconShapes") { s.iconShapes.forEach { (style, shape) -> put(style.name, shape.name) } }
        putJsonObject("iconStyles") { s.iconStyles.forEach { (style, look) -> put(style.name, look.name) } }
        put("cols", s.cols)
        put("rows", s.rows)
        put("largeCols", s.largeCols)
        put("largeRows", s.largeRows)
        put("rotateOnPhone", s.rotateOnPhone)
        put("searchBar", s.searchBar)
        putJsonArray("info") { s.info.forEach { add(JsonPrimitive(it.name)) } }
        s.infoZone?.let { put("infoZone", it) }
        put("infoZoneLabel", s.infoZoneLabel)
        put("infoCountdownLabel", s.infoCountdownLabel)
        s.infoCountdownDate?.let { put("infoCountdownDate", it) }
        putJsonArray("layout") { s.layout.forEach { add(it?.let { k -> JsonPrimitive(k.value) } ?: JsonNull) } }
        put("badge", s.badge.name)
        put("cards", s.cards.name)
        put("panelLayout", s.panelLayout.name)
        putJsonArray("panelSections") {
            s.panelSections.forEach { add(buildJsonObject { put("section", it.section.name); put("on", it.on) }) }
        }
        put("anyApp", s.anyApp)
        put("noAssistant", s.noAssistant)
        putJsonArray("assistantConfirmed") { s.assistantConfirmed.forEach { add(JsonPrimitive(it.name)) } }
        putJsonArray("assistantSeenDone") { s.assistantSeenDone.forEach { add(JsonPrimitive(it.name)) } }
    }.toString()

    // ---- typed reads: null means "absent or not allowed", so the caller keeps the default ----

    private fun JsonObject.primitive(key: String): JsonPrimitive? = this[key] as? JsonPrimitive

    /** Theme name → a value's name ([key]: the shapes or the styles); an entry with an unknown theme or value is dropped on its own. */
    private fun <E : Enum<E>> JsonObject.byTheme(key: String, entries: List<E>): Map<Style, E> {
        val o = this[key] as? JsonObject ?: return emptyMap()
        return o.keys.mapNotNull { name ->
            val style = Style.entries.firstOrNull { it.name == name } ?: return@mapNotNull null
            o.enum(name, entries)?.let { style to it }
        }.toMap()
    }

    private fun JsonObject.bool(key: String): Boolean? =
        primitive(key)?.takeIf { !it.isString }?.booleanOrNull

    private fun JsonObject.int(key: String, allowed: (Int) -> Boolean): Int? =
        primitive(key)?.takeIf { !it.isString }?.intOrNull?.takeIf(allowed)

    private fun <E : Enum<E>> JsonObject.enum(key: String, entries: List<E>): E? =
        primitive(key)?.takeIf { it.isString }?.content?.let { name -> entries.firstOrNull { it.name == name } }

    private fun JsonObject.string(key: String): String? = this[key]?.stringOrNull()

    private fun String.label(): String = trim().take(FlexSettings.INFO_LABEL_MAX)

    private fun isZone(id: String): Boolean = try { java.time.ZoneId.of(id); true } catch (_: Exception) { false }

    private fun isDate(text: String): Boolean = try { java.time.LocalDate.parse(text); true } catch (_: Exception) { false }

    /** Info items in stored order; unknown names and repeats dropped. */
    private fun JsonObject.infoItems(key: String): List<InfoItem>? =
        (this[key] as? JsonArray)?.mapNotNull { e -> e.stringOrNull()?.let { n -> InfoItem.entries.firstOrNull { it.name == n } } }?.distinct()

    private fun JsonElement.stringOrNull(): String? = (this as? JsonPrimitive)?.takeIf { it.isString }?.content

    /** The home cells; a null or malformed entry is an empty cell, so the cells after it keep their place. */
    private fun JsonObject.cells(key: String): List<AppKey?>? =
        (this[key] as? JsonArray)?.map { it.stringOrNull()?.let(AppKey::parse) }

    private fun JsonObject.steps(key: String): Set<AssistantStep>? =
        (this[key] as? JsonArray)?.mapNotNull { e -> e.stringOrNull()?.let { n -> AssistantStep.entries.firstOrNull { it.name == n } } }?.toSet()

    /** Stored order kept; duplicates and unknown sections dropped; missing sections appended, on. */
    private fun JsonObject.sections(key: String): List<SectionSetting>? {
        val array = this[key] as? JsonArray ?: return null
        val seen = LinkedHashMap<PanelSection, SectionSetting>()
        for (e in array) {
            val o = e as? JsonObject ?: continue
            val section = o.enum("section", PanelSection.entries) ?: continue
            val on = o.bool("on") ?: continue
            if (section !in seen) seen[section] = SectionSetting(section, on)
        }
        PanelSection.entries.filter { it !in seen }.forEach { seen[it] = SectionSetting(it, true) }
        return seen.values.toList()
    }
}

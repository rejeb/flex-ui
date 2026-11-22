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

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonArray

/** The setup memory to and from JSON, like the settings: any key missing, of the wrong type or unknown takes its default. */
object SetupMemoryCodec {
    private val json = Json { isLenient = false }

    fun decode(text: String?): SetupMemory {
        if (text.isNullOrBlank()) return SetupMemory()
        val o = try {
            json.parseToJsonElement(text) as? JsonObject
        } catch (e: Exception) {
            null
        } ?: return SetupMemory()
        val d = SetupMemory()
        return SetupMemory(
            setupDone = o.bool("setupDone") ?: d.setupDone,
            setupOffered = o.bool("setupOffered") ?: d.setupOffered,
            allowed = o.needs("allowed") ?: d.allowed,
            notified = o.needs("notified") ?: d.notified,
        )
    }

    fun encode(m: SetupMemory): String = buildJsonObject {
        put("setupDone", m.setupDone)
        put("setupOffered", m.setupOffered)
        putJsonArray("allowed") { m.allowed.forEach { add(JsonPrimitive(it.name)) } }
        putJsonArray("notified") { m.notified.forEach { add(JsonPrimitive(it.name)) } }
    }.toString()

    private fun JsonObject.bool(key: String): Boolean? = (this[key] as? JsonPrimitive)?.takeIf { !it.isString }?.booleanOrNull

    /** Known names only; anything else in the list is dropped. */
    private fun JsonObject.needs(key: String): Set<Need>? = (this[key] as? JsonArray)?.mapNotNullTo(LinkedHashSet()) { e ->
        (e as? JsonPrimitive)?.takeIf { it.isString }?.content?.let { name -> Need.entries.firstOrNull { it.name == name } }
    }
}

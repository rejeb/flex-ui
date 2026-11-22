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
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonArray

/**
 * The walkthrough to and from JSON, for the activity's saved state: it comes back after Android ends Flex UI in the
 * background (often while the user is in Android's settings). Nothing saved, corrupt or without a known mode is no
 * walk; unknown names are dropped, the index stays on a step and a popup outside its queue is dropped.
 */
object SetupWalkCodec {
    private val json = Json { isLenient = false }

    fun decode(text: String?): SetupWalk? {
        if (text.isNullOrBlank()) return null
        val o = try {
            json.parseToJsonElement(text) as? JsonObject
        } catch (e: Exception) {
            null
        } ?: return null
        val mode = o.name("mode", WalkMode.entries) ?: return null
        val steps = o.names("steps", SetupStep.entries)
        val queue = o.names("queue", Need.entries)
        val popup = o.name("popup", Need.entries)?.takeIf { it in queue }
        return SetupWalk(
            mode = mode,
            steps = steps,
            fix = o.names("fix", Need.entries),
            index = (o.int("index") ?: 0).coerceIn(0, (steps.size - 1).coerceAtLeast(0)),
            later = o.names("later", Need.entries).toSet(),
            kept = o.names("kept", Need.entries).toSet(),
            stillOff = o.names("stillOff", Need.entries).toSet(),
            noScreen = o.names("noScreen", Need.entries).toSet(),
            queue = if (popup == null) emptyList() else queue,
            popup = popup,
            after = o.name("after", After.entries) ?: After.STAY,
            asking = o.name("asking", Need.entries),
            finished = o.bool("finished") ?: false,
            quiet = o.bool("quiet") ?: false,
            opening = o.name("opening", Need.entries),
        )
    }

    fun encode(w: SetupWalk): String = buildJsonObject {
        put("mode", w.mode.name)
        putJsonArray("steps") { w.steps.forEach { add(JsonPrimitive(it.name)) } }
        putJsonArray("fix") { w.fix.forEach { add(JsonPrimitive(it.name)) } }
        put("index", w.index)
        putJsonArray("later") { w.later.forEach { add(JsonPrimitive(it.name)) } }
        putJsonArray("kept") { w.kept.forEach { add(JsonPrimitive(it.name)) } }
        putJsonArray("stillOff") { w.stillOff.forEach { add(JsonPrimitive(it.name)) } }
        putJsonArray("noScreen") { w.noScreen.forEach { add(JsonPrimitive(it.name)) } }
        putJsonArray("queue") { w.queue.forEach { add(JsonPrimitive(it.name)) } }
        w.popup?.let { put("popup", it.name) }
        put("after", w.after.name)
        w.asking?.let { put("asking", it.name) }
        put("finished", w.finished)
        put("quiet", w.quiet)
        w.opening?.let { put("opening", it.name) }
    }.toString()

    private fun JsonObject.string(key: String): String? = (this[key] as? JsonPrimitive)?.takeIf { it.isString }?.content

    private fun JsonObject.int(key: String): Int? = (this[key] as? JsonPrimitive)?.takeIf { !it.isString }?.intOrNull

    private fun JsonObject.bool(key: String): Boolean? = (this[key] as? JsonPrimitive)?.takeIf { !it.isString }?.booleanOrNull

    private fun <E : Enum<E>> JsonObject.name(key: String, entries: List<E>): E? = string(key)?.let { n -> entries.firstOrNull { it.name == n } }

    /** Known names only, in order. */
    private fun <E : Enum<E>> JsonObject.names(key: String, entries: List<E>): List<E> = (this[key] as? JsonArray).orEmpty().mapNotNull { e ->
        (e as? JsonPrimitive)?.takeIf { it.isString }?.content?.let { n -> entries.firstOrNull { it.name == n } }
    }
}

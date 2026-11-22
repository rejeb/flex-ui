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

import androidx.datastore.core.Serializer
import io.github.rejeb.flexui.core.settings.FlexSettings
import io.github.rejeb.flexui.core.settings.SettingsCodec
import java.io.IOException
import java.io.InputStream
import java.io.OutputStream

/** Settings stored as UTF-8 JSON. Anything unreadable becomes the defaults, key by key (see [SettingsCodec]). */
object FlexSettingsSerializer : Serializer<FlexSettings> {
    override val defaultValue: FlexSettings = FlexSettings()

    override suspend fun readFrom(input: InputStream): FlexSettings =
        try {
            SettingsCodec.decode(input.readBytes().toString(Charsets.UTF_8))
        } catch (e: IOException) {
            defaultValue
        }

    override suspend fun writeTo(t: FlexSettings, output: OutputStream) {
        output.write(SettingsCodec.encode(t).toByteArray(Charsets.UTF_8))
    }
}

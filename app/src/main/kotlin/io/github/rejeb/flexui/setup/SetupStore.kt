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

import androidx.datastore.core.DataStore
import androidx.datastore.core.Serializer
import io.github.rejeb.flexui.core.setup.SetupMemory
import io.github.rejeb.flexui.core.setup.SetupMemoryCodec
import java.io.IOException
import java.io.InputStream
import java.io.OutputStream
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch

/** The setup memory (`setup.json`), kept out of backups: a restored copy would report as broken what never was on here. */
class SetupStore(private val store: DataStore<SetupMemory>) {
    /** A file Android can't read gives the defaults. */
    val memory: Flow<SetupMemory> = store.data.catch { e -> if (e is IOException) emit(SetupMemory()) else throw e }

    suspend fun update(transform: (SetupMemory) -> SetupMemory) {
        store.updateData { transform(it) }
    }
}

/** The memory as UTF-8 JSON; anything unreadable becomes the defaults, key by key (see [SetupMemoryCodec]). */
object SetupMemorySerializer : Serializer<SetupMemory> {
    override val defaultValue: SetupMemory = SetupMemory()

    override suspend fun readFrom(input: InputStream): SetupMemory =
        try {
            SetupMemoryCodec.decode(input.readBytes().toString(Charsets.UTF_8))
        } catch (e: IOException) {
            defaultValue
        }

    override suspend fun writeTo(t: SetupMemory, output: OutputStream) {
        output.write(SetupMemoryCodec.encode(t).toByteArray(Charsets.UTF_8))
    }
}

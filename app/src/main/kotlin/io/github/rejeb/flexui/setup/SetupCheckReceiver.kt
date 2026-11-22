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

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import io.github.rejeb.flexui.AppGraph
import io.github.rejeb.flexui.appGraph
import io.github.rejeb.flexui.core.setup.CheckAction
import io.github.rejeb.flexui.core.setup.Trigger
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

/**
 * The setup check after a restart (OS updates always restart) and after a Flex UI update. A permission switched off
 * meanwhile gets the "needs a fix" notification, or waits for Home when Flex UI can't post one.
 */
class SetupCheckReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val graph = context.appGraph
        val pending = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                withTimeoutOrNull(TIMEOUT_MS) { check(graph, intent.action) }
            } finally {
                pending.finish()
            }
        }
    }

    companion object {
        /** Well inside the 10 s Android gives a receiver; the store read takes milliseconds. */
        private const val TIMEOUT_MS = 5_000L

        /** Runs the check for [action]; null for any broadcast this receiver isn't for. */
        internal suspend fun check(graph: AppGraph, action: String?): CheckAction? = when (action) {
            Intent.ACTION_BOOT_COMPLETED -> graph.setupChecker.run(Trigger.BOOT)
            Intent.ACTION_MY_PACKAGE_REPLACED -> graph.setupChecker.run(Trigger.UPDATE)
            else -> null
        }
    }
}

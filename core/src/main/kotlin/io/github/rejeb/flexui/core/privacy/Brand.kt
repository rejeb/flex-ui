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

package io.github.rejeb.flexui.core.privacy

/** Makers whose settings Flex UI can describe. The brand only picks help text, never what Flex UI does. */
enum class Brand { GOOGLE, SAMSUNG, XIAOMI, OPPO_ONEPLUS_REALME, VIVO, MOTOROLA, HONOR, OTHER }

/** From `Build.MANUFACTURER`, which makers write in any case. */
fun brandOf(manufacturer: String): Brand = when (manufacturer.trim().lowercase()) {
    "google" -> Brand.GOOGLE
    "samsung" -> Brand.SAMSUNG
    "xiaomi", "redmi", "poco" -> Brand.XIAOMI
    "oppo", "oneplus", "realme" -> Brand.OPPO_ONEPLUS_REALME
    "vivo", "iqoo" -> Brand.VIVO
    "motorola" -> Brand.MOTOROLA
    "honor" -> Brand.HONOR
    else -> Brand.OTHER
}

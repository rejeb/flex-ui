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

import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
}

// Upload key for Google Play, kept out of git: keystore.properties (next to settings.gradle.kts) holds storeFile and
// keyAlias; the password is never in a file but in the KEYSTORE_PWD environment variable (a repository secret in
// .github/workflows/release.yml; typed with `read -rs` for a local build). Without both, release builds come out unsigned.
val keystoreProps = Properties().apply {
    val file = rootProject.file("keystore.properties")
    if (file.exists()) file.inputStream().use(::load)
}
val keystorePassword: String? = providers.environmentVariable("KEYSTORE_PWD").orNull?.takeIf { it.isNotEmpty() }

android {
    namespace = "io.github.rejeb.flexui"
    compileSdk {
        version = release(36) {
            minorApiLevel = 1
        }
    }

    defaultConfig {
        applicationId = "io.github.rejeb.flexui"
        minSdk = 29
        targetSdk = 36
        // A release from a tag vX.Y.Z (.github/workflows/release.yml) passes its own; other builds are 1 / "1.0".
        versionCode = providers.gradleProperty("flexui.versionCode").orNull?.toInt() ?: 1
        versionName = providers.gradleProperty("flexui.versionName").orNull ?: "1.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    signingConfigs {
        if (!keystoreProps.isEmpty && keystorePassword != null) {
            create("release") {
                storeFile = rootProject.file(keystoreProps.getProperty("storeFile"))
                storePassword = keystorePassword
                keyAlias = keystoreProps.getProperty("keyAlias")
                // keytool's default (PKCS12) keystores use one password for the store and the key.
                keyPassword = keystorePassword
            }
        }
    }

    buildTypes {
        release {
            // R8: shrinks and optimises code and resources. Components in the manifest are kept automatically, and
            // Flex UI uses no reflection, so no keep rules are needed.
            optimization {
                enable = true
            }
            signingConfig = signingConfigs.findByName("release")
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
    buildFeatures {
        compose = true
    }
    testOptions {
        // Robolectric runs Compose UI tests on the computer, without a device.
        unitTests.isIncludeAndroidResources = true
        // Pixel tests run on several Android versions (10, 12, 13, 16), each its own Robolectric runtime: the default
        // 512 MB heap ran out once the suite passed ~1,300 tests.
        unitTests.all { it.maxHeapSize = "2g" }
    }
}

dependencies {
    implementation(project(":core"))
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.activity.compose)
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.datastore)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.kotlinx.coroutines.android)

    testImplementation(libs.junit)
    testImplementation(libs.robolectric)
    testImplementation(libs.kotlinx.coroutines.test)
    testImplementation(libs.androidx.test.core)
    testImplementation(platform(libs.androidx.compose.bom))
    testImplementation(libs.androidx.compose.ui.test.junit4)

    androidTestImplementation(libs.ext.junit)
    androidTestImplementation(libs.espresso.core)
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)

    debugImplementation(libs.androidx.compose.ui.tooling)
    debugImplementation(libs.androidx.compose.ui.test.manifest)
}

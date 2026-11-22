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

package io.github.rejeb.flexui.preview

import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import android.content.pm.ProviderInfo
import android.os.Binder
import android.os.Bundle
import android.os.Message
import android.os.Parcelable
import android.net.Uri
import io.github.rejeb.flexui.home.HomeActivity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

/** Answers Pixel's Wallpaper & style (the system picker only) with the home preview. */
@RunWith(RobolectricTestRunner::class)
class HomePreviewProviderTest {
    private val app = RuntimeEnvironment.getApplication()
    private val authority = "io.github.rejeb.flexui.grid_control"
    private var renders = 0
    private val host = object : PreviewHost { override fun release() {} }
    private val provider = HomePreviewProvider().apply {
        attachInfo(app, ProviderInfo().apply { this.authority = this@HomePreviewProviderTest.authority })
        renderer = PreviewRenderer { _: Context, _: Bundle -> renders++; (Bundle() as Parcelable) to host }
    }
    private val extras = Bundle().apply { putBinder("host_token", Binder()); putInt("width", 300); putInt("height", 600); putInt("display_id", 0) }

    // Any app can call an exported provider: only callers holding BIND_WALLPAPER (the system picker) get anything.
    @Test fun refusesCallersWithoutBindWallpaper() {
        assertNull(provider.call("get_preview", null, extras)); assertEquals(0, renders)
    }

    @Test fun answersThePicker() {
        shadowOf(app).grantPermissions("android.permission.BIND_WALLPAPER")
        val out = provider.call("get_preview", null, extras)!!
        assertNotNull(out.getParcelable<Parcelable>("surface_package"))
        assertNotNull(out.getParcelable<Message>("callback")?.replyTo)
        assertEquals(1, renders)
    }

    @Test fun otherMethodsGetNull() {
        shadowOf(app).grantPermissions("android.permission.BIND_WALLPAPER")
        assertNull(provider.call("/list_options", null, extras)); assertEquals(0, renders)
    }

    @Test fun queryIsEmpty() =
        assertEquals(0, provider.query(Uri.parse("content://$authority/list_options"), null, null, null, null).count)

    @Config(sdk = [29])
    @Test fun androidTenGetsNull() {
        shadowOf(app).grantPermissions("android.permission.BIND_WALLPAPER")
        assertNull(provider.call("get_preview", null, extras)); assertEquals(0, renders)
    }

    @Test fun manifestHasMetaDataAndProvider() {
        val home = app.packageManager.getActivityInfo(ComponentName(app, HomeActivity::class.java), PackageManager.GET_META_DATA)
        assertEquals(authority, home.metaData.getString("com.android.launcher3.grid.control"))
        val info = app.packageManager.resolveContentProvider(authority, 0)!!
        assertEquals(HomePreviewProvider::class.java.name, info.name); assertTrue(info.exported)
    }
}

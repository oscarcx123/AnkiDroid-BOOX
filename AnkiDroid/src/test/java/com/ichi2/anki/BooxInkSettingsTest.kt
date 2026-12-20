// SPDX-License-Identifier: GPL-3.0-or-later

package com.ichi2.anki

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.ichi2.anki.preferences.PreferenceTestUtils
import org.junit.Test
import org.junit.runner.RunWith
import kotlin.test.assertEquals
import kotlin.test.assertTrue

@RunWith(AndroidJUnit4::class)
class BooxInkSettingsTest {
    @Test
    fun booxSettingsKeepExistingKeysAndDefaultToSystemRefresh() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val keys = setOf("booxRawPen", "booxRefresh", "booxDebug")
        assertTrue(PreferenceTestUtils.getKeysFromXml(context, R.xml.preferences_boox).containsAll(keys))
        assertTrue(PreferenceTestUtils.getKeysFromXml(context, R.xml.preferences_reviewing).none { it in keys })
        val defaults = PreferenceTestUtils.getAttrFromXml(context, R.xml.preferences_boox, "defaultValue")
        assertEquals(listOf("true", "-1", "false"), defaults)
    }
}

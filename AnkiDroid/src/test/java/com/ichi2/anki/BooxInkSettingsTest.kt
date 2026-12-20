// SPDX-License-Identifier: GPL-3.0-or-later

package com.ichi2.anki

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.ichi2.anki.preferences.PreferenceTestUtils
import com.ichi2.anki.settings.PrefsRepository
import com.ichi2.anki.settings.enums.AppTheme
import com.ichi2.anki.settings.enums.DayTheme
import com.ichi2.anki.ui.windows.reviewer.whiteboard.WhiteboardRepository
import org.junit.Test
import org.junit.runner.RunWith
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

@RunWith(AndroidJUnit4::class)
class BooxInkSettingsTest {
    @Test
    fun disablingAccelerationHidesStylusModeWithoutForgettingTheChoice() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val prefs = context.getSharedPreferences("test-boox-mode", Context.MODE_PRIVATE)
        val repo = WhiteboardRepository(prefs)
        repo.stylusOnlyMode = true
        prefs.edit().putBoolean("booxRawPen", false).apply()
        assertFalse(repo.stylusModeAvailable)
        assertFalse(repo.stylusOnlyMode)
        prefs.edit().putBoolean("booxRawPen", true).apply()
        assertTrue(repo.stylusModeAvailable)
        assertTrue(repo.stylusOnlyMode)
    }

    @Test
    fun newInstallUsesEinkInDayMode() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val prefs = PrefsRepository(context)
        assertEquals(AppTheme.DAY, prefs.appTheme)
        assertEquals(DayTheme.EINK, prefs.dayTheme)
    }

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

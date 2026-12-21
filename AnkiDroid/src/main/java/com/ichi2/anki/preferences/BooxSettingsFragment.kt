// SPDX-License-Identifier: GPL-3.0-or-later

package com.ichi2.anki.preferences

import androidx.preference.Preference
import com.ichi2.anki.BuildConfig
import com.ichi2.anki.R

class BooxSettingsFragment : SettingsFragment() {
    override val preferenceResource: Int
        get() = R.xml.preferences_boox
    override val analyticsScreenNameConstant: String
        get() = "prefs.boox"

    override fun initSubscreen() {
        preferenceScreen.addPreference(
            Preference(requireContext()).apply {
                isSelectable = false
                isPersistent = false
                title = getString(R.string.boox_version, BuildConfig.VERSION_NAME.removeSuffix("-debug"), BOOX_REVISION)
            },
        )
    }

    private companion object {
        const val BOOX_REVISION = 9
    }
}

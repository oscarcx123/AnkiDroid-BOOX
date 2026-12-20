// SPDX-License-Identifier: GPL-3.0-or-later

package com.ichi2.anki.preferences

import com.ichi2.anki.R

class BooxSettingsFragment : SettingsFragment() {
    override val preferenceResource: Int
        get() = R.xml.preferences_boox
    override val analyticsScreenNameConstant: String
        get() = "prefs.boox"

    override fun initSubscreen() = Unit
}

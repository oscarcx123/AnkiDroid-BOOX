// SPDX-License-Identifier: GPL-3.0-or-later
package com.ichi2.anki

import android.content.res.ColorStateList
import android.graphics.Color
import android.widget.Button
import com.google.android.material.button.MaterialButton
import com.ichi2.anki.settings.enums.DayTheme
import com.ichi2.themes.Themes
import kotlin.math.roundToInt

internal fun MaterialButton.applyInkOutline() {
    if (Themes.currentTheme != DayTheme.EINK) return

    val ink = ColorStateList.valueOf(Color.BLACK)
    backgroundTintList = ColorStateList.valueOf(Color.WHITE)
    strokeColor = ink
    strokeWidth =
        resources.displayMetrics.density
            .roundToInt()
            .coerceAtLeast(1)
    iconTint = ink
    setTextColor(ink)
}

internal fun Button.applyInkActionButton() {
    if (Themes.currentTheme != DayTheme.EINK) return
    backgroundTintList = null
    setBackgroundResource(R.drawable.boox_study_button)
    backgroundTintList = null
    stateListAnimator = null
    elevation = 0f
    setTextColor(Color.BLACK)
}

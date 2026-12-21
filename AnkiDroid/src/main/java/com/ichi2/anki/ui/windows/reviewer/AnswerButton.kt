// SPDX-License-Identifier: GPL-3.0-or-later

package com.ichi2.anki.ui.windows.reviewer

import android.content.Context
import android.text.style.RelativeSizeSpan
import android.util.AttributeSet
import androidx.core.text.buildSpannedString
import androidx.core.text.inSpans
import com.google.android.material.button.MaterialButton
import com.ichi2.anki.R
import com.ichi2.anki.settings.enums.DayTheme
import com.ichi2.anki.utils.ext.usingStyledAttributes
import com.ichi2.themes.Themes

class AnswerButton : MaterialButton {
    private val easeName: String

    constructor(context: Context) : this(context, null)
    constructor(context: Context, attrs: AttributeSet?) : this(context, attrs, com.google.android.material.R.attr.materialButtonStyle)
    constructor(context: Context, attrs: AttributeSet?, defStyleAttr: Int) : super(context, attrs, defStyleAttr) {
        val label =
            context.usingStyledAttributes(attrs, R.styleable.AnswerButton) {
                requireNotNull(getString(R.styleable.AnswerButton_easeName)) {
                    "app:easeName value not set"
                }
            }

        val number =
            when (id) {
                R.id.again_button -> 1
                R.id.hard_button -> 2
                R.id.good_button -> 3
                R.id.easy_button -> 4
                else -> null
            }
        easeName =
            if (Themes.currentTheme == DayTheme.EINK && number != null) {
                strokeColor =
                    android.content.res.ColorStateList
                        .valueOf(android.graphics.Color.BLACK)
                strokeWidth = (2 * resources.displayMetrics.density).toInt()
                stateListAnimator = null
                paint.isFakeBoldText = true
                "$number  $label"
            } else {
                label
            }

        val nextTime =
            context.usingStyledAttributes(attrs, R.styleable.AnswerButton) {
                getString(R.styleable.AnswerButton_nextTime)
            }

        setNextTime(nextTime)
    }

    fun setNextTime(nextTime: String?) {
        text =
            if (nextTime != null) {
                buildSpannedString {
                    inSpans(RelativeSizeSpan(0.8F)) {
                        append(nextTime)
                    }
                    append("\n")
                    append(easeName)
                }
            } else {
                easeName
            }
    }
}

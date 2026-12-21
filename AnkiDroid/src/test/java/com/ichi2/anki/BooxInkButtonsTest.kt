// SPDX-License-Identifier: GPL-3.0-or-later
package com.ichi2.anki

import android.content.Context
import android.graphics.Color
import android.view.ContextThemeWrapper
import android.widget.LinearLayout
import android.widget.TextView
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import anki.scheduler.CardAnswer.Rating
import com.google.android.material.button.MaterialButton
import com.ichi2.anki.reviewer.EaseButton
import com.ichi2.anki.settings.enums.DayTheme
import com.ichi2.anki.ui.windows.reviewer.AnswerAreaView
import com.ichi2.anki.ui.windows.reviewer.AnswerButton
import com.ichi2.themes.Themes
import org.junit.Test
import org.junit.runner.RunWith
import kotlin.test.assertEquals
import kotlin.test.assertTrue

@RunWith(AndroidJUnit4::class)
class BooxInkButtonsTest {
    @Test
    fun bothReviewersKeepStableNumbersAndUniformInkColors() {
        val previous = Themes.currentTheme
        try {
            Themes.currentTheme = DayTheme.EINK
            val context = ContextThemeWrapper(ApplicationProvider.getApplicationContext<Context>(), R.style.Theme_Light_Eink)
            val area = AnswerAreaView(context)
            val show = area.findViewById<MaterialButton>(R.id.show_answer_button)
            show.isPressed = true
            assertEquals(Color.TRANSPARENT, show.rippleColor?.defaultColor)
            assertEquals(Color.WHITE, show.backgroundTintList?.defaultColor)
            assertEquals(Color.BLACK, show.currentTextColor)
            val ids = listOf(R.id.again_button, R.id.hard_button, R.id.good_button, R.id.easy_button)
            listOf(Rating.AGAIN, Rating.HARD, Rating.GOOD, Rating.EASY).forEachIndexed { i, rating ->
                val label = TextView(context).apply { text = "label" }
                val time = TextView(context)
                val button = EaseButton(rating, LinearLayout(context), label, time)
                val modern = area.findViewById<AnswerButton>(ids[i])
                repeat(2) {
                    button.setColor(R.drawable.footer_button_all_eink)
                    modern.setNextTime("1d")
                }
                assertEquals("${i + 1}  label", label.text.toString())
                assertTrue(modern.text.toString().startsWith("1d\n${i + 1}  "))
                modern.isPressed = true
                assertEquals(Color.TRANSPARENT, modern.rippleColor?.defaultColor)
                assertEquals(Color.WHITE, modern.backgroundTintList?.defaultColor)
                assertEquals(Color.BLACK, modern.strokeColor?.defaultColor)
                assertTrue(modern.strokeWidth > 0)
                assertEquals(Color.BLACK, label.currentTextColor)
                assertEquals(Color.BLACK, time.currentTextColor)
                assertEquals(Color.BLACK, modern.currentTextColor)
            }
        } finally {
            Themes.currentTheme = previous
        }
    }
}

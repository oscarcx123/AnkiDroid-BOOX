// SPDX-License-Identifier: GPL-3.0-or-later
package com.ichi2.anki

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.view.ContextThemeWrapper
import androidx.annotation.DrawableRes
import androidx.core.graphics.createBitmap
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.google.android.material.button.MaterialButton
import com.google.android.material.floatingactionbutton.ExtendedFloatingActionButton
import com.ichi2.anki.settings.enums.DayTheme
import com.ichi2.themes.Themes
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.GraphicsMode
import kotlin.test.assertEquals
import kotlin.test.assertTrue

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class BooxInkToolbarTest {
    @Test
    fun homeActionsHaveWhiteFillAndBlackOutlines() {
        val previous = Themes.currentTheme
        try {
            Themes.currentTheme = DayTheme.EINK
            val context = ContextThemeWrapper(ApplicationProvider.getApplicationContext<Context>(), R.style.Theme_Light_Eink)
            for (button in listOf(MaterialButton(context), ExtendedFloatingActionButton(context))) {
                button.applyInkOutline()
                assertEquals(Color.WHITE, button.backgroundTintList?.defaultColor)
                assertEquals(Color.BLACK, button.currentTextColor)
                assertEquals(Color.BLACK, button.iconTint?.defaultColor)
                assertEquals(Color.BLACK, button.strokeColor?.defaultColor)
                assertTrue(button.strokeWidth > 0)
            }
        } finally {
            Themes.currentTheme = previous
        }
    }

    private fun render(
        @DrawableRes id: Int,
    ): IntArray {
        val context = ContextThemeWrapper(ApplicationProvider.getApplicationContext<Context>(), R.style.Theme_Light_Eink)
        val bitmap = createBitmap(96, 96)
        bitmap.eraseColor(Color.WHITE)
        requireNotNull(context.getDrawable(id)).apply {
            setBounds(0, 0, bitmap.width, bitmap.height)
            draw(Canvas(bitmap))
        }
        return IntArray(96 * 96).also { bitmap.getPixels(it, 0, 96, 0, 0, 96, 96) }
    }

    @Test
    fun studyAndWhiteboardActionsHaveBlackInk() {
        for (id in listOf(
            R.drawable.ic_build_white,
            R.drawable.ic_gesture_white,
            R.drawable.ic_eraser,
            R.drawable.ic_color_lens_white_24dp,
        )) {
            assertTrue(render(id).count { it == Color.BLACK } > 100, "Expected visible ink for drawable $id")
        }
    }

    @Test
    fun homeToolbarHasFourBlackEdgesAndWhiteInterior() {
        val pixels = render(R.drawable.boox_ink_toolbar)
        for (index in listOf(48, 95 * 96 + 48, 48 * 96, 48 * 96 + 95)) {
            assertEquals(Color.BLACK, pixels[index])
        }
        assertEquals(Color.WHITE, pixels[48 * 96 + 48])
    }
}

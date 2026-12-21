// SPDX-License-Identifier: GPL-3.0-or-later
package com.ichi2.anki

import android.app.Activity
import android.content.Context
import android.content.DialogInterface
import android.graphics.Canvas
import android.graphics.Color
import android.view.ContextThemeWrapper
import android.view.LayoutInflater
import android.view.View
import android.widget.FrameLayout
import androidx.annotation.DrawableRes
import androidx.core.graphics.createBitmap
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.google.android.material.button.MaterialButton
import com.google.android.material.floatingactionbutton.ExtendedFloatingActionButton
import com.ichi2.anki.preferences.applyBooxSearchOutline
import com.ichi2.anki.settings.enums.DayTheme
import com.ichi2.themes.Themes
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.annotation.GraphicsMode
import kotlin.test.assertEquals
import kotlin.test.assertTrue

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class BooxInkToolbarTest {
    @Test
    @Suppress("DEPRECATION")
    fun syncCancelHasBlackTextOnWhiteAndStillCancels() {
        val previous = Themes.currentTheme
        try {
            Themes.currentTheme = DayTheme.EINK
            Robolectric.buildActivity(Activity::class.java).setup().use { controller ->
                val activity = controller.get()
                activity.setTheme(R.style.Theme_Light_Eink)
                val dialog = android.app.ProgressDialog(activity, R.style.AppCompatProgressDialogStyle)
                var cancelled = false
                dialog.setButton(DialogInterface.BUTTON_NEGATIVE, activity.getString(R.string.dialog_cancel)) { _, _ -> cancelled = true }
                dialog.show()
                try {
                    val button = dialog.getButton(DialogInterface.BUTTON_NEGATIVE)
                    val surface = createBitmap(320, 96)
                    button.measure(
                        View.MeasureSpec.makeMeasureSpec(320, View.MeasureSpec.EXACTLY),
                        View.MeasureSpec.makeMeasureSpec(96, View.MeasureSpec.EXACTLY),
                    )
                    button.layout(0, 0, 320, 96)
                    button.applyInkActionButton()
                    for (pressed in listOf(false, true)) {
                        button.isPressed = pressed
                        button.draw(Canvas(surface))
                        assertEquals(Color.WHITE, surface.getPixel(34, 48))
                        assertEquals(Color.BLACK, button.currentTextColor)
                        assertTrue((15..80).any { y -> (50..270).any { x -> surface.getPixel(x, y) == Color.BLACK } })
                    }
                    button.performClick()
                    org.robolectric.shadows.ShadowLooper
                        .idleMainLooper()
                    assertTrue(cancelled)
                } finally {
                    dialog.dismiss()
                }
            }
        } finally {
            Themes.currentTheme = previous
        }
    }

    @Test
    fun homeActionsHaveWhiteFillAndBlackOutlines() {
        val previous = Themes.currentTheme
        try {
            Themes.currentTheme = DayTheme.EINK
            val context = ContextThemeWrapper(ApplicationProvider.getApplicationContext<Context>(), R.style.Theme_Light_Eink)
            val study =
                LayoutInflater
                    .from(context)
                    .inflate(R.layout.fragment_study_options, FrameLayout(context), false)
                    .findViewById<MaterialButton>(R.id.studyoptions_start)
            study.applyInkActionButton()
            val surface = createBitmap(400, 96)
            study.measure(
                View.MeasureSpec.makeMeasureSpec(400, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(96, View.MeasureSpec.EXACTLY),
            )
            study.layout(0, 0, 400, 96)
            study.draw(Canvas(surface))
            assertEquals(Color.WHITE, surface.getPixel(60, 48))
            assertEquals(Color.BLACK, surface.getPixel(200, 0))
            assertEquals(Color.BLACK, study.currentTextColor)
            assertTrue((20..76).any { y -> (110..290).any { x -> surface.getPixel(x, y) == Color.BLACK } })
            for (button in listOf(ExtendedFloatingActionButton(context))) {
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

    @Test
    fun searchOutlineAndCountDividerAreBlack() {
        val previous = Themes.currentTheme
        try {
            Themes.currentTheme = DayTheme.EINK
            val context = ContextThemeWrapper(ApplicationProvider.getApplicationContext<Context>(), R.style.Theme_Light_Eink)
            val row =
                LayoutInflater
                    .from(
                        context,
                    ).inflate(com.bytehamster.lib.preferencesearch.R.layout.searchpreference_preference, FrameLayout(context), false)
            row.applyBooxSearchOutline()
            val card = row.findViewById<View>(com.bytehamster.lib.preferencesearch.R.id.search_card)
            val bitmap = createBitmap(480, 96)
            card.measure(
                View.MeasureSpec.makeMeasureSpec(480, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(96, View.MeasureSpec.EXACTLY),
            )
            card.layout(0, 0, 480, 96)
            card.draw(Canvas(bitmap))
            for ((x, y) in listOf(0 to 48, 479 to 48, 240 to 0, 240 to 95)) {
                assertEquals(Color.BLACK, bitmap.getPixel(x, y), "search border at $x, $y")
            }
            val counts = render(R.drawable.boox_counts_bar)
            assertEquals(Color.WHITE, counts[48])
            assertEquals(Color.BLACK, counts[95 * 96 + 48])
        } finally {
            Themes.currentTheme = previous
        }
    }

    private fun render(
        @DrawableRes id: Int,
        pressed: Boolean = false,
    ): IntArray {
        val context = ContextThemeWrapper(ApplicationProvider.getApplicationContext<Context>(), R.style.Theme_Light_Eink)
        val bitmap = createBitmap(96, 96)
        bitmap.eraseColor(Color.WHITE)
        requireNotNull(context.getDrawable(id)).apply {
            setBounds(0, 0, bitmap.width, bitmap.height)
            if (pressed) {
                state = intArrayOf(android.R.attr.state_enabled, android.R.attr.state_pressed)
                jumpToCurrentState()
            }
            draw(Canvas(bitmap))
        }
        return IntArray(96 * 96).also { bitmap.getPixels(it, 0, 96, 0, 0, 96, 96) }
    }

    @Test
    fun legacyReviewPressDoesNotChangePixels() {
        for (id in listOf(R.drawable.footer_button_all_eink, R.drawable.footer_button_all_eink_ripple)) {
            assertTrue(render(id).contentEquals(render(id, pressed = true)))
        }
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

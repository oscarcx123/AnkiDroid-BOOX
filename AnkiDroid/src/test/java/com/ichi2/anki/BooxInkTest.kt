// SPDX-License-Identifier: GPL-3.0-or-later
package com.ichi2.anki

import android.graphics.PathMeasure
import android.view.MotionEvent
import android.view.View
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.onyx.android.sdk.data.note.TouchPoint
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.GraphicsMode
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class BooxInkTest {
    @Test
    fun stylusModeSwitchControlsFingerInputImmediately() {
        val ink = BooxInk(View(ApplicationProvider.getApplicationContext()), { null }) {}
        val finger = MotionEvent.obtain(0, 0, MotionEvent.ACTION_DOWN, 1f, 1f, 0)
        try {
            ink.stylusOnly = true
            assertTrue(ink.blocksFinger(finger))
            ink.stylusOnly = false
            assertFalse(ink.blocksFinger(finger))
            assertFalse(ink.consumes(finger))
        } finally {
            finger.recycle()
        }
    }

    @Test
    fun emptyStrokeIsIgnored() {
        assertNull(booxStroke(emptyList()))
    }

    @Test
    fun tapAndRepeatedCoordinatesMakeVisibleDots() {
        val point = TouchPoint(10f, 20f)
        for (points in listOf(listOf(point), listOf(point, point))) {
            val length = PathMeasure(booxStroke(points), false).length
            assertTrue(length > 0f && length < 1f)
        }
    }

    @Test
    fun pathRetainsCornersAndLastSample() {
        val points = listOf(TouchPoint(1f, 1f), TouchPoint(4f, 1f), TouchPoint(4f, 5f))
        assertEquals(7f, PathMeasure(booxStroke(points), false).length)
    }
}

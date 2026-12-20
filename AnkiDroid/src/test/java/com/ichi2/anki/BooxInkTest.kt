// SPDX-License-Identifier: GPL-3.0-or-later
package com.ichi2.anki

import android.graphics.PathMeasure
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.onyx.android.sdk.data.note.TouchPoint
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.GraphicsMode
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class BooxInkTest {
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

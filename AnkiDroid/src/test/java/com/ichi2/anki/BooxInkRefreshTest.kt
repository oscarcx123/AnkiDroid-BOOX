// SPDX-License-Identifier: GPL-3.0-or-later
package com.ichi2.anki

import com.onyx.android.sdk.api.device.epd.UpdateMode
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class BooxInkRefreshTest {
    @Test
    fun answersDoNotAdvanceFullRefreshInterval() {
        val refresh = BooxRefresh()
        repeat(2) {
            assertEquals(UpdateMode.GU, refresh.nextMode(3, false))
            assertEquals(UpdateMode.GU, refresh.nextMode(3, true))
        }
        assertEquals(UpdateMode.GC, refresh.nextMode(3, false))
        assertEquals(UpdateMode.GU, refresh.nextMode(3, false))
    }

    @Test
    fun systemAndPartialModesNeverRequestFullRefresh() {
        val refresh = BooxRefresh()
        repeat(12) {
            assertNull(refresh.nextMode(-1, false))
            assertEquals(UpdateMode.GU, refresh.nextMode(0, false))
        }
        assertEquals(UpdateMode.GC, refresh.nextMode(1, false))
    }
}

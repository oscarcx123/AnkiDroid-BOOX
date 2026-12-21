// SPDX-License-Identifier: GPL-3.0-or-later
package com.ichi2.anki

import android.content.Context
import android.os.Build
import android.util.Log
import android.webkit.WebView
import com.ichi2.anki.common.preferences.sharedPrefs
import com.onyx.android.sdk.api.device.epd.EpdController
import com.onyx.android.sdk.api.device.epd.UpdateMode
import com.onyx.android.sdk.utils.ResManager
import org.lsposed.hiddenapibypass.HiddenApiBypass

internal object BooxDisplay {
    private const val TAG = "BooxInk"
    private var prepared = false

    @Volatile var penDown = false
    val supported =
        listOf(Build.BRAND, Build.MANUFACTURER).any {
            it.contains("onyx", true) || it.contains("boox", true)
        }

    fun prepare(context: Context) {
        if (prepared) return
        // Before the SDK caches reflective method lookups. Limit this process to the two
        // vendor classes needed on the Note X3S, unlike the demo's empty prefix.
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            check(
                HiddenApiBypass.addHiddenApiExemptions(
                    "Landroid/onyx/ViewUpdateHelper;",
                    "Landroid/onyx/hardware/DeviceController;",
                ),
            ) { "BOOX framework access unavailable" }
            Log.i(TAG, "BOOX vendor API compatibility enabled")
        }
        ResManager.init(context.applicationContext)
        prepared = true
    }
}

internal class BooxRefresh {
    private var generation = 0L
    private var failed = false
    private var turns = 0

    // Only count visible question pages. A flip to the answer uses a partial refresh.
    internal fun nextMode(
        interval: Int,
        answer: Boolean,
    ): UpdateMode? {
        if (interval < 0) return null
        if (!answer && interval > 0 && ++turns >= interval) {
            turns = 0
            return UpdateMode.GC
        }
        return UpdateMode.GU
    }

    fun onRendered(
        view: WebView,
        answer: Boolean,
    ) {
        if (!BooxDisplay.supported || failed) return
        val request = ++generation
        val interval =
            view.context
                .sharedPrefs()
                .getString("booxRefresh", "-1")
                ?.toIntOrNull() ?: return
        if (interval < 0) return
        view.postVisualStateCallback(
            request,
            object : WebView.VisualStateCallback() {
                override fun onComplete(requestId: Long) {
                    view.postOnAnimation {
                        if (requestId != generation || !view.isAttachedToWindow || !view.isShown ||
                            !view.hasWindowFocus() || BooxDisplay.penDown || failed
                        ) {
                            return@postOnAnimation
                        }
                        val mode = nextMode(interval, answer) ?: return@postOnAnimation
                        try {
                            BooxDisplay.prepare(view.context)
                            EpdController.refreshScreen(view.rootView, mode)
                            Log.d("BooxRefresh", "Requested $mode")
                        } catch (error: Exception) {
                            disable(error)
                        } catch (error: LinkageError) {
                            disable(error)
                        }
                    }
                }
            },
        )
    }

    private fun disable(error: Throwable) {
        failed = true
        Log.w("BooxRefresh", "Keeping system refresh", error)
    }
}

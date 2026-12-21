// SPDX-License-Identifier: GPL-3.0-or-later
package com.ichi2.anki

import android.graphics.Paint
import android.graphics.Path
import android.graphics.Rect
import android.util.Log
import android.view.MotionEvent
import android.view.View
import android.view.ViewTreeObserver
import android.webkit.WebView
import android.widget.Toast
import com.ichi2.anki.common.preferences.sharedPrefs
import com.onyx.android.sdk.data.note.TouchPoint
import com.onyx.android.sdk.pen.RawInputCallback
import com.onyx.android.sdk.pen.TouchHelper
import com.onyx.android.sdk.pen.data.TouchPointList

/** The firmware paints the preview. Only completed strokes enter Anki's normal history. */
internal class BooxInk(
    private val view: View,
    private val brush: () -> Paint?,
    private val overlayId: Int = View.NO_ID,
    private val commit: (Path) -> Unit,
) : View.OnAttachStateChangeListener,
    ViewTreeObserver.OnPreDrawListener,
    ViewTreeObserver.OnWindowFocusChangeListener {
    var stylusOnly = false
        set(value) {
            if (field == value) return
            field = value
            if (!value) {
                refreshWindow.cancel()
                stop()
                announced = false
            }
            view.invalidate()
        }

    private var helper: TouchHelper? = null
    private val refreshWindow = BooxRefreshWindow(view)
    private var failed = false

    @Volatile private var generation = 0
    private val bounds = Rect()
    private val location = IntArray(2)
    private val overlayBounds = Rect()
    private val excluded = Rect()
    private var overlay: View? = null
    private var left = 0
    private var top = 0
    private var color = 0
    private var width = 0f
    private var announced = false
    private var receivedStroke = false
    private var probe: Path? = null

    init {
        if (BooxDisplay.supported) {
            view.addOnAttachStateChangeListener(this)
        }
    }

    override fun onViewAttachedToWindow(v: View) {
        if (overlayId != View.NO_ID) overlay = (v.parent as? View)?.findViewById(overlayId)
        v.viewTreeObserver.addOnPreDrawListener(this)
        v.viewTreeObserver.addOnWindowFocusChangeListener(this)
    }

    override fun onViewDetachedFromWindow(v: View) {
        refreshWindow.cancel()
        overlay = null
        v.viewTreeObserver.removeOnPreDrawListener(this)
        v.viewTreeObserver.removeOnWindowFocusChangeListener(this)
        stop()
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        if (hasFocus) view.invalidate() else stop()
    }

    override fun onPreDraw(): Boolean {
        if (!stylusOnly || failed || refreshWindow.pending) return true
        if (helper == null && !view.context.sharedPrefs().getBoolean("booxRawPen", true)) return true
        val paint = brush()
        if (!view.isShown || !view.hasWindowFocus() || view.windowVisibility != View.VISIBLE ||
            paint == null || paint.strokeWidth <= 0 || !view.getLocalVisibleRect(bounds)
        ) {
            stop()
            return true
        }
        view.getLocationOnScreen(location)
        val x = location[0]
        val y = location[1]
        val toolbar = overlay
        if (toolbar != null && toolbar.isShown && toolbar.getLocalVisibleRect(overlayBounds)) {
            toolbar.getLocationOnScreen(location)
            overlayBounds.offset(location[0] - x, location[1] - y)
        } else {
            overlayBounds.setEmpty()
        }
        if (helper != null && left == x && top == y && region == bounds &&
            color == paint.color && width == paint.strokeWidth
        ) {
            if (excluded != overlayBounds) {
                runCatching { helper?.setExcludeRect(exclusions()) }.onFailure { fallback(it) }
            }
            return true
        }
        stop()
        left = x
        top = y
        region.set(bounds)
        width = paint.strokeWidth
        color = paint.color
        try {
            BooxDisplay.prepare(view.context)
            val h = TouchHelper.create(view, TouchHelper.FEATURE_SF_TOUCH_RENDER, Input(generation), false)
            helper = h
            h
                .setStrokeWidth(width)
                .setStrokeColor(color)
                .setLimitRect(Rect(region), exclusions())
                .openRawDrawing()
            h.setStrokeStyle(TouchHelper.STROKE_STYLE_PENCIL)
            h.setRawDrawingEnabled(true)
            Log.i(TAG, "Opened raw pen input, region=$region width=$width")
            if (!announced && view.context.sharedPrefs().getBoolean("booxDebug", false)) {
                announced = true
                Toast.makeText(view.context, "BOOX · Pen SDK", Toast.LENGTH_SHORT).show()
            }
        } catch (e: Exception) {
            fallback(e)
        } catch (e: LinkageError) {
            fallback(e)
        }
        return true
    }

    private val region = Rect()

    private fun exclusions(): ArrayList<Rect> {
        excluded.set(overlayBounds)
        return if (excluded.isEmpty) arrayListOf() else arrayListOf(Rect(excluded))
    }

    private fun fallback(error: Throwable) {
        failed = true
        stop()
        Log.w(TAG, "Using Android input", error)
        if (view.context.sharedPrefs().getBoolean("booxDebug", false)) {
            Toast.makeText(view.context, "BOOX · Android fallback", Toast.LENGTH_SHORT).show()
        }
    }

    // Raw drawing locks normal EPD updates. Close the old input session before
    // Anki updates the canvas, so queued points cannot cross card boundaries.
    fun pauseForCard() {
        if (!stylusOnly || failed || (helper == null && !refreshWindow.pending)) return
        stop()
        refreshWindow.begin()
    }

    val refreshEpoch get() = refreshWindow.epoch

    fun cardReady(webView: WebView) {
        if (!refreshWindow.pending || !webView.isAttachedToWindow) return
        val epoch = refreshWindow.epoch
        webView.postVisualStateCallback(
            epoch,
            object : WebView.VisualStateCallback() {
                override fun onComplete(requestId: Long) {
                    refreshWindow.afterVisualUpdate(requestId)
                }
            },
        )
    }

    private fun stop() {
        val h = helper ?: return
        helper = null
        generation++
        BooxDisplay.penDown = false
        probe = null
        receivedStroke = false
        runCatching { h.setRawDrawingEnabled(false) }.onFailure { Log.w(TAG, "pause", it) }
        runCatching { h.closeRawDrawing() }.onFailure { Log.w(TAG, "close", it) }
    }

    fun blocksFinger(event: MotionEvent): Boolean {
        if (!stylusOnly) return false
        val tool = event.getToolType(event.actionIndex)
        return tool != MotionEvent.TOOL_TYPE_STYLUS && tool != MotionEvent.TOOL_TYPE_ERASER
    }

    // Some firmware accepts openRawDrawing but only sends ordinary Android events.
    // Keep the first stroke until the native reader proves that it works.
    fun consumes(event: MotionEvent): Boolean {
        if (helper == null || event.getToolType(0) != MotionEvent.TOOL_TYPE_STYLUS) return false
        if (receivedStroke) return true
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> probe = Path().apply { moveTo(event.x, event.y) }
            MotionEvent.ACTION_MOVE ->
                probe?.let { path ->
                    for (i in 0 until event.historySize) path.lineTo(event.getHistoricalX(i), event.getHistoricalY(i))
                    path.lineTo(event.x, event.y)
                }
            MotionEvent.ACTION_CANCEL -> probe = null
            MotionEvent.ACTION_UP -> {
                val path = probe ?: return true
                probe = null
                path.lineTo(event.x + 0.2f, event.y)
                val session = generation
                view.postDelayed({
                    if (generation == session && !receivedStroke && view.isShown && brush() != null) {
                        fallback(IllegalStateException("No raw pen stroke received"))
                        commit(path)
                        view.invalidate()
                    }
                }, 350)
            }
        }
        return true
    }

    private inner class Input(
        private val session: Int,
    ) : RawInputCallback() {
        override fun onRawDrawingTouchPointListReceived(list: TouchPointList?) {
            val points = list?.points ?: return
            val path = booxStroke(points) ?: return
            view.post {
                if (session == generation && view.isShown && brush() != null) {
                    if (!receivedStroke) Log.i(TAG, "Raw stroke confirmed")
                    receivedStroke = true
                    probe = null
                    commit(path)
                    view.invalidate()
                    Log.d(TAG, "Committed pen stroke")
                }
            }
        }

        override fun onBeginRawDrawing(
            b: Boolean,
            p: TouchPoint?,
        ) {
            if (generation == session) BooxDisplay.penDown = true
        }

        override fun onEndRawDrawing(
            b: Boolean,
            p: TouchPoint?,
        ) {
            if (generation == session) BooxDisplay.penDown = false
        }

        override fun onRawDrawingTouchPointMoveReceived(p: TouchPoint?) = Unit

        override fun onBeginRawErasing(
            b: Boolean,
            p: TouchPoint?,
        ) = Unit

        override fun onEndRawErasing(
            b: Boolean,
            p: TouchPoint?,
        ) = Unit

        override fun onRawErasingTouchPointMoveReceived(p: TouchPoint?) = Unit

        override fun onRawErasingTouchPointListReceived(list: TouchPointList?) = Unit
    }

    private companion object {
        const val TAG = "BooxInk"
    }
}

internal fun booxStroke(points: List<TouchPoint>): Path? {
    if (points.isEmpty()) return null
    val path = Path()
    val first = points.first()
    path.moveTo(first.x, first.y)
    var dot = true
    for (i in 1 until points.size) {
        val p = points[i]
        if (p.x != first.x || p.y != first.y) dot = false
        path.lineTo(p.x, p.y)
    }
    if (dot) path.lineTo(first.x + 0.2f, first.y)
    return path
}

// A visual-state callback guarantees the next draw includes the updated DOM.
// Leave the panel unlocked through that draw, including the native answer row.
internal class BooxRefreshWindow(
    private val view: View,
) {
    var pending = false
        private set
    var epoch = 0L
        private set

    private val resume =
        Runnable {
            pending = false
            view.invalidate()
        }

    fun begin() {
        cancel()
        pending = true
        view.rootView.invalidate()
        // Recovery for aborted loads and lost WebView callbacks.
        view.postDelayed(resume, 1500L)
    }

    fun afterVisualUpdate(request: Long) {
        if (!pending || request != epoch) return
        view.rootView.invalidate()
        view.postOnAnimation {
            if (pending && request == epoch) {
                view.removeCallbacks(resume)
                view.postDelayed(resume, 120L)
            }
        }
    }

    fun cancel() {
        epoch++
        pending = false
        view.removeCallbacks(resume)
    }
}

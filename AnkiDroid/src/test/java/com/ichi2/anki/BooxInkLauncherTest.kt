// SPDX-License-Identifier: GPL-3.0-or-later
package com.ichi2.anki

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.drawable.AdaptiveIconDrawable
import androidx.core.graphics.createBitmap
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.GraphicsMode
import java.io.File
import kotlin.test.assertTrue

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class BooxInkLauncherTest {
    @Test
    fun launcherHasInkButSplashIsBlank() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val size = 240
        val bitmap = createBitmap(size, size)
        val canvas = Canvas(bitmap)
        for (id in listOf(R.mipmap.ic_launcher, R.mipmap.ic_launcher_round, R.drawable.launch_screen)) {
            val drawable = requireNotNull(context.getDrawable(id))
            bitmap.eraseColor(Color.WHITE)
            drawable.setBounds(0, 0, size, size)
            drawable.draw(canvas)
            val pixels = IntArray(size * size)
            bitmap.getPixels(pixels, 0, size, 0, 0, size, size)
            if (id == R.drawable.launch_screen) {
                assertTrue(pixels.all { it == Color.WHITE })
            } else {
                assertTrue(drawable is AdaptiveIconDrawable)
                assertTrue(pixels.count { it == Color.BLACK } > pixels.size / 10)
                assertTrue(pixels.all { Color.red(it) == Color.blue(it) && Color.red(it) == Color.green(it) })
                File("build/boox-icon.png").outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
            }
        }
    }
}

// SPDX-License-Identifier: GPL-3.0-or-later

// ಠ_ಠ This is required to override a package-private method to block animations
@file:Suppress("PackageDirectoryMismatch")

package androidx.drawerlayout.widget

import android.content.Context
import android.util.AttributeSet
import androidx.core.view.GravityCompat

class ClosableDrawerLayout : DrawerLayout {
    private var animationEnabled = true

    constructor(context: Context) : super(context)
    constructor(context: Context, attrs: AttributeSet?) : super(context, attrs)
    constructor(context: Context, attrs: AttributeSet?, defStyle: Int) : super(context, attrs, defStyle)

    fun setAnimationEnabled(useAnimation: Boolean) {
        animationEnabled = useAnimation
    }

    // This is called internally (onTouchEvent outside the control will close it), so we need it here
    public override fun closeDrawers(peekingOnly: Boolean) {
        // Leave partial edge peeks to DrawerLayout so its drag state is reset normally.
        if (!animationEnabled && !peekingOnly && isDrawerOpen(GravityCompat.START)) {
            closeDrawer(GravityCompat.START, false)
            return
        }
        super.closeDrawers(peekingOnly)
    }
}

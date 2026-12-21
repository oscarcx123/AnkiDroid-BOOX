// SPDX-License-Identifier: GPL-3.0-or-later
package com.ichi2.anki.preferences

import android.content.Context
import android.graphics.Color
import android.util.AttributeSet
import android.view.View
import androidx.cardview.widget.CardView
import androidx.preference.PreferenceViewHolder
import com.bytehamster.lib.preferencesearch.SearchPreference
import com.ichi2.anki.R
import com.ichi2.anki.settings.enums.DayTheme
import com.ichi2.themes.Themes

class BooxSearchPreference(
    context: Context,
    attrs: AttributeSet,
) : SearchPreference(context, attrs) {
    override fun onBindViewHolder(holder: PreferenceViewHolder) {
        super.onBindViewHolder(holder)
        holder.itemView.applyBooxSearchOutline()
    }
}

internal fun View.applyBooxSearchOutline() {
    if (Themes.currentTheme != DayTheme.EINK) return
    findViewById<CardView>(com.bytehamster.lib.preferencesearch.R.id.search_card)?.apply {
        cardElevation = 0f
        setCardBackgroundColor(Color.WHITE)
        // The library card centers foregrounds vertically. Draw on its full-size content instead.
        getChildAt(0)?.setBackgroundResource(R.drawable.boox_search_outline)
    }
}

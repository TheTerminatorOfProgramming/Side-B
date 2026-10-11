package com.ttop.audiodeck.libraries.fastscroll

import android.view.View

fun interface PopupTextProvider {
    fun getPopupText(view: View, position: Int): CharSequence
}

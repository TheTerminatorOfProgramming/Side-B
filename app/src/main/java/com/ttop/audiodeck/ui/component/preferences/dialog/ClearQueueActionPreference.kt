package com.ttop.audiodeck.ui.component.preferences.dialog

import android.content.Context
import android.util.AttributeSet
import androidx.preference.DialogPreference
import androidx.preference.R

class ClearQueueActionPreference @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = R.attr.dialogPreferenceStyle,
    defStyleRes: Int = 0
) : DialogPreference(context, attrs, defStyleAttr, defStyleRes)
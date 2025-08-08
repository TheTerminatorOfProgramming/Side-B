package com.ttop.audiodeck.viewmodels.about

import androidx.lifecycle.ViewModel
import com.ttop.audiodeck.BuildConfig

class AboutViewModel() : ViewModel() {

    val appVersion: String
        get() = BuildConfig.VERSION_NAME
}
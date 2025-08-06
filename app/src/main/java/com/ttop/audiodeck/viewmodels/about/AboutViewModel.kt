package com.ttop.audiodeck.viewmodels.about

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ttop.audiodeck.BuildConfig
import com.ttop.audiodeck.model.about.Contribution
import com.ttop.audiodeck.repository.Repository
import kotlinx.coroutines.Dispatchers.IO
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class AboutViewModel() : ViewModel() {

    val appVersion: String
        get() = BuildConfig.VERSION_NAME
}
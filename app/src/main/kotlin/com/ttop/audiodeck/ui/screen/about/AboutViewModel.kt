/*
 * Copyright (c) 2026 Christians Martínez Alvarado
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program.  If not, see <http://www.gnu.org/licenses/>.
 */

package com.ttop.audiodeck.ui.screen.about

import android.content.Context
import android.content.pm.PackageManager
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ttop.audiodeck.BuildConfig
import com.ttop.audiodeck.data.remote.about.TelegramLink
import com.ttop.audiodeck.data.remote.about.TelegramLinksParser
import com.ttop.audiodeck.data.remote.about.TelegramLinksService
import com.ttop.audiodeck.util.Preferences
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class AboutViewModel(
    private val telegramLinksService: TelegramLinksService
) : ViewModel() {

    private val _telegramLinks = MutableStateFlow(
        TelegramLinksParser.parsePayload(Preferences.cachedTelegramLinksJson)
    )
    val telegramLinks: StateFlow<List<TelegramLink>> = _telegramLinks.asStateFlow()

    init {
        refreshTelegramLinks()
    }

    val appVersion: String
        get() = BuildConfig.VERSION_NAME.replace("DEBUG", "ALPHA")

    fun refreshTelegramLinks() {
        viewModelScope.launch(Dispatchers.IO) {
            runCatching {
                val payload = telegramLinksService.fetchLinks()
                TelegramLinksParser.sanitizeLinks(payload.links)
            }.onSuccess { links ->
                _telegramLinks.value = links
                Preferences.cachedTelegramLinksJson = TelegramLinksParser.encodePayload(links)
            }.onFailure { error ->
                Log.w(TAG, "Failed to refresh dynamic Telegram links", error)
            }
        }
    }

    fun getInstallDate(context: Context): String {
        var date = "Updated on: "
        try {
            val packageInfo = context.packageManager.getPackageInfo(context.packageName, 0)
            val updateTimeMillis = packageInfo.lastUpdateTime

            val sdf = SimpleDateFormat("yyyy.MM.dd HH:mm", Locale.getDefault())
            val installDate = sdf.format(Date(updateTimeMillis))

            Log.d("AppInfo", "Updated on: $installDate")
            date = "Updated on: $installDate"
        } catch (e: PackageManager.NameNotFoundException) {
            e.printStackTrace()
        }
        return date
    }

    companion object {
        private const val TAG = "AboutViewModel"
    }
}

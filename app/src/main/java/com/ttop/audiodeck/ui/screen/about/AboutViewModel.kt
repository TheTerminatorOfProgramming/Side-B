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
import com.ttop.audiodeck.BuildConfig
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class AboutViewModel : ViewModel() {

    val appVersion: String
        get() = BuildConfig.VERSION_NAME.replace("DEBUG", "ALPHA")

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
}

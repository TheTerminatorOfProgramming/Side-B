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
        get() = if (BuildConfig.BUILD_TYPE == "alpha") {
            BuildConfig.VERSION_NAME.replace("DEBUG", "ALPHA")
        }else {
            BuildConfig.VERSION_NAME
        }


    fun getInstallDate(context: Context): String {
        var date = "Updated on: "
        try {
            val packageInfo = context.packageManager.getPackageInfo(context.packageName, 0)

            val updateTimeMillis = packageInfo.lastUpdateTime

            // Convert to a readable date format
            val sdf = SimpleDateFormat("yyyy.MM.dd HH:mm", Locale.getDefault())
            val installDate = sdf.format(Date(updateTimeMillis))

            Log.d("AppInfo", "Updated on: $installDate")

            date =  "Updated on: $installDate"
        } catch (e: PackageManager.NameNotFoundException) {
            e.printStackTrace()
        }
        return date
    }
}
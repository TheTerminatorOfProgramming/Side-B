package com.ttop.audiodeck.util.oem

import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.pm.ResolveInfo
import android.media.MediaRouter2
import android.os.Build
import androidx.annotation.RequiresApi

/**
 * Taken from [here](https://github.com/Moriafly/media-kit/blob/main/media-kit-core/src/main/java/com/moriafly/mediakit/core/oem/MiPlayAudioSupport.kt)
 * and [here](https://github.com/Yos-X/FlamingoSank/blob/master/app/src/main/java/yos/music/player/code/SystemMediaControlResolver.kt)
 */
object SystemMediaControlResolver {

    fun openMediaOutputSwitcher(context: Context): Boolean {
        return when {
            MiPlayAudioSupport.supportMiPlay(context) -> {
                val intent = Intent().apply {
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK
                    setClassName(
                        "miui.systemui.plugin",
                        "miui.systemui.miplay.MiPlayDetailActivity"
                    )
                }
                startIntent(context, intent) || startSystemMediaOutputSwitcher(context)
            }

            (getOneUIVersionReadable() != null) -> {
                val intent = Intent().apply {
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK
                    setClassName(
                        "com.samsung.android.mdx.quickboard",
                        "com.samsung.android.mdx.quickboard.view.MediaActivity"
                    )
                }
                startIntent(context, intent) || startSystemMediaOutputSwitcher(context)
            }

            else -> {
                startSystemMediaOutputSwitcher(context)
            }
        }
    }

    private fun startSystemMediaOutputSwitcher(context: Context): Boolean {
        return startNativeMediaDialogForAndroid14(context)
    }

    private fun startNativeMediaDialogForAndroid14(context: Context): Boolean {
        val mediaRouter2 = MediaRouter2.getInstance(context)
        return mediaRouter2.showSystemOutputSwitcher()
    }

    private fun startIntent(context: Context, intent: Intent): Boolean {
        return try {
            context.startActivity(intent)
            true
        } catch (_: Exception) {
            false
        }
    }

    @SuppressLint("PrivateApi")
    private fun getOneUIVersionReadable(): String? {
        return try {
            val systemProperties = Class.forName("android.os.SystemProperties")
            val get = systemProperties.getMethod("get", String::class.java)
            val value = (get.invoke(null, "ro.build.version.oneui") as String).trim()
            if (value.isEmpty()) return null
            val code = value.toIntOrNull() ?: return null
            val major = code / 10000
            val minor = (code / 100) % 100
            val patch = code % 100
            "$major.$minor.$patch"
        } catch (e: Exception) {
            null
        }
    }
}
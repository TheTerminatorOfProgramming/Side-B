package com.ttop.audiodeck.playback.cast

import android.content.Context
import android.content.res.ColorStateList
import android.graphics.drawable.Drawable
import androidx.core.graphics.drawable.DrawableCompat
import androidx.mediarouter.app.MediaRouteActionProvider
import androidx.mediarouter.app.MediaRouteButton
import com.ttop.audiodeck.extensions.resources.performHapticFeedback
import com.ttop.audiodeck.util.oem.SystemMediaControlResolver

/**
 * [MediaRouteActionProvider] subclass whose Cast button opens the system/OEM audio output switcher
 * box (Samsung Media Output, MIUI MiPlay, or Android's Output Switcher) first, falling back to
 * the standard MediaRouter Cast dialog if unavailable.
 */
class AudioOutputMediaRouteActionProvider(context: Context) : MediaRouteActionProvider(context) {

    override fun onCreateMediaRouteButton(): MediaRouteButton {
        return AudioOutputMediaRouteButton(context)
    }
}

class AudioOutputMediaRouteButton(context: Context) : MediaRouteButton(context) {

    private var iconTintColor: Int? = null

    fun setIconTint(color: Int) {
        iconTintColor = color
        applyIconTint(color)
    }

    override fun showDialog(): Boolean {
        performHapticFeedback()
        return SystemMediaControlResolver.openMediaOutputSwitcher(context) || super.showDialog()
    }

    override fun drawableStateChanged() {
        super.drawableStateChanged()
        iconTintColor?.let { applyCurrentDrawableTint(it) }
    }

    private fun applyIconTint(color: Int) {
        val tintList = ColorStateList.valueOf(color)
        try {
            val tintField = MediaRouteButton::class.java.getDeclaredField("mButtonTint")
            tintField.isAccessible = true
            tintField.set(this, tintList)
        } catch (_: Exception) {
        }
        applyCurrentDrawableTint(color)
    }

    private fun applyCurrentDrawableTint(color: Int) {
        val tintList = ColorStateList.valueOf(color)
        try {
            val indicatorField = MediaRouteButton::class.java.getDeclaredField("mRemoteIndicator")
            indicatorField.isAccessible = true
            val drawable = indicatorField.get(this) as? Drawable ?: return
            val wrapped = DrawableCompat.wrap(drawable.mutate())
            DrawableCompat.setTintList(wrapped, tintList)
            if (wrapped !== drawable) {
                indicatorField.set(this, wrapped)
            }
            invalidate()
        } catch (_: Exception) {
        }
    }
}

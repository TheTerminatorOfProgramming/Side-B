/*
 * Copyright (c) 2024 Christians Martínez Alvarado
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

package com.ttop.audiodeck.ui.component.base

import android.animation.Animator
import android.animation.AnimatorListenerAdapter
import android.app.Dialog
import android.graphics.Bitmap
import android.graphics.Color.TRANSPARENT
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.PixelCopy
import android.view.View
import android.view.ViewGroup
import android.view.Window
import android.widget.FrameLayout
import android.widget.ImageView
import androidx.activity.SystemBarStyle
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.graphics.createBitmap
import androidx.core.view.ViewGroupCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.core.view.drawToBitmap
import androidx.fragment.app.DialogFragment
import androidx.fragment.app.Fragment
import androidx.fragment.app.FragmentManager
import androidx.interpolator.view.animation.FastOutSlowInInterpolator
import com.google.android.material.bottomsheet.BottomSheetBehavior
import com.google.android.material.bottomsheet.BottomSheetDialog
import com.google.android.material.color.DynamicColors
import com.google.android.material.color.DynamicColorsOptions
import java.util.WeakHashMap
import com.ttop.audiodeck.R
import com.ttop.audiodeck.core.model.theme.AppTheme.Companion.createAppTheme
import com.ttop.audiodeck.core.model.theme.CustomThemeColorOverlay
import com.ttop.audiodeck.extensions.resources.isColorLight
import com.ttop.audiodeck.extensions.resources.surfaceColor
import com.ttop.audiodeck.util.GeneralTheme
import com.ttop.audiodeck.util.Preferences

/**
 * @author Christians M. A. (mardous)
 */
abstract class AbsThemeActivity : AppCompatActivity() {

    private var windowInsetsController: WindowInsetsControllerCompat? = null
    private var isRecreatingWithFade = false
    private var oldFreezeOverlay: ImageView? = null
    private var themeFadeOverlay: ImageView? = null
    private var isThemeFadeDeferred = false
    private var isThemeFadeAnimating = false
    private var themeFadeFallbackRunnable: Runnable? = null
    private val dialogBottomSheetCallbacks =
        WeakHashMap<BottomSheetDialog, BottomSheetBehavior.BottomSheetCallback>()

    var isLightStatusBarAppearance: Boolean = false
        private set
    var isLightNavigationBarAppearance: Boolean = false
        private set

    private val dialogSystemBarLifecycleCallbacks =
        object : FragmentManager.FragmentLifecycleCallbacks() {
            override fun onFragmentViewCreated(
                fm: FragmentManager,
                f: Fragment,
                v: View,
                savedInstanceState: Bundle?
            ) {
                if (f is DialogFragment) {
                    f.dialog?.let { syncDialogSystemBars(it, attachBottomSheetGuard = false) }
                }
            }

            override fun onFragmentStarted(fm: FragmentManager, f: Fragment) {
                if (f is DialogFragment) {
                    f.dialog?.let { syncDialogSystemBars(it, attachBottomSheetGuard = true) }
                }
            }

            override fun onFragmentStopped(fm: FragmentManager, f: Fragment) {
                if (f is DialogFragment) {
                    (f.dialog as? BottomSheetDialog)?.let { detachBottomSheetSystemBarGuard(it) }
                }
            }
        }

    val isThemeFadePending: Boolean
        get() = themeFadeOverlay != null

    override fun onCreate(savedInstanceState: Bundle?) {
        updateTheme()
        val initialSurfaceLight = surfaceColor().isColorLight
        isLightStatusBarAppearance = initialSurfaceLight
        isLightNavigationBarAppearance = initialSurfaceLight
        val systemBarStyle = if (initialSurfaceLight) {
            SystemBarStyle.light(TRANSPARENT, TRANSPARENT)
        } else {
            SystemBarStyle.dark(TRANSPARENT)
        }
        enableEdgeToEdge(
            statusBarStyle = systemBarStyle,
            navigationBarStyle = systemBarStyle
        )
        super.onCreate(savedInstanceState)
        supportFragmentManager.registerFragmentLifecycleCallbacks(
            dialogSystemBarLifecycleCallbacks,
            true
        )
        windowInsetsController = WindowCompat.getInsetsController(window, window.decorView)
        window.isNavigationBarContrastEnforced = false
        window.decorView.isForceDarkAllowed = false
        ViewGroupCompat.installCompatInsetsDispatch(window.decorView)
        applyAppThemeSystemBars()
        installPendingThemeFadeOverlay()
    }

    override fun onPostCreate(savedInstanceState: Bundle?) {
        super.onPostCreate(savedInstanceState)
        themeFadeOverlay?.bringToFront()
    }

    override fun onResume() {
        super.onResume()
        val overlay = themeFadeOverlay ?: return
        overlay.bringToFront()
        if (!isThemeFadeDeferred && !isThemeFadeAnimating) {
            val decorGroup = window?.decorView as? ViewGroup ?: return
            decorGroup.postOnAnimation {
                decorGroup.postOnAnimation {
                    if (!isThemeFadeDeferred) {
                        startThemeFadeOut()
                    }
                }
            }
        }
    }

    /**
     * Captures a GPU-composited snapshot of the current screen, freezes the old activity window
     * immediately so preference updates never flash half-recomposed UI before recreation, and
     * smoothly fades the snapshot out once the newly themed activity has drawn its first frame.
     */
    fun recreateWithFade(beforeRecreate: () -> Unit = {}) {
        if (isRecreatingWithFade || isFinishing || isDestroyed) return
        isRecreatingWithFade = true

        val currentWindow = window
        val decorGroup = currentWindow?.decorView as? ViewGroup
        if (decorGroup == null || !decorGroup.isLaidOut || decorGroup.width <= 0 || decorGroup.height <= 0) {
            beforeRecreate()
            recreate()
            return
        }

        captureDecorSnapshot(currentWindow, decorGroup) { snapshot ->
            if (isFinishing || isDestroyed) {
                isRecreatingWithFade = false
                return@captureDecorSnapshot
            }
            if (snapshot != null) {
                attachOldFreezeOverlay(decorGroup, snapshot)
                pendingThemeFadeBitmap = snapshot
            }
            beforeRecreate()
            recreate()
        }
    }

    /**
     * Called by a recreated screen (such as a Compose fragment) to hold the opaque theme-fade
     * snapshot until its first themed frame has finished composing and drawing.
     */
    fun deferThemeFadeReveal() {
        if (themeFadeOverlay != null && !isThemeFadeAnimating) {
            isThemeFadeDeferred = true
        }
    }

    /**
     * Signals that the newly themed content has been drawn and is ready to be revealed by fading
     * out the snapshot overlay.
     */
    fun notifyThemeFadeContentReady() {
        if (themeFadeOverlay != null && !isThemeFadeAnimating) {
            startThemeFadeOut()
        }
    }

    private fun captureDecorSnapshot(
        window: Window,
        decorGroup: ViewGroup,
        onCaptured: (Bitmap?) -> Unit
    ) {
        val width = decorGroup.width
        val height = decorGroup.height
        val bitmap = runCatching {
            createBitmap(width, height)
        }.getOrNull()
        if (bitmap == null) {
            onCaptured(null)
            return
        }

        val requested = runCatching {
            PixelCopy.request(
                window,
                bitmap,
                { result ->
                    if (result == PixelCopy.SUCCESS) {
                        onCaptured(bitmap)
                    } else {
                        val fallback = runCatching {
                            decorGroup.drawToBitmap(Bitmap.Config.ARGB_8888)
                        }.getOrNull()
                        onCaptured(fallback)
                    }
                },
                Handler(Looper.getMainLooper())
            )
        }.isSuccess

        if (!requested) {
            val fallback = runCatching {
                decorGroup.drawToBitmap(Bitmap.Config.ARGB_8888)
            }.getOrNull()
            onCaptured(fallback)
        }
    }

    private fun attachOldFreezeOverlay(decorGroup: ViewGroup, snapshot: Bitmap) {
        oldFreezeOverlay?.let { existing ->
            (existing.parent as? ViewGroup)?.removeView(existing)
            existing.setImageDrawable(null)
        }
        val freezeOverlay = createSnapshotOverlayView(snapshot)
        decorGroup.addView(freezeOverlay)
        freezeOverlay.bringToFront()
        oldFreezeOverlay = freezeOverlay
    }

    private fun installPendingThemeFadeOverlay() {
        val snapshot = pendingThemeFadeBitmap ?: return
        pendingThemeFadeBitmap = null
        if (snapshot.isRecycled) return

        val decorGroup = window?.decorView as? ViewGroup ?: return
        val overlay = createSnapshotOverlayView(snapshot)
        decorGroup.addView(overlay)
        overlay.bringToFront()
        themeFadeOverlay = overlay
        isThemeFadeDeferred = false
        isThemeFadeAnimating = false

        val fallback = Runnable { startThemeFadeOut() }
        themeFadeFallbackRunnable = fallback
        decorGroup.postDelayed(fallback, THEME_FADE_READY_TIMEOUT_MS)
    }

    private fun createSnapshotOverlayView(snapshot: Bitmap): ImageView {
        return ImageView(this).apply {
            setImageBitmap(snapshot)
            scaleType = ImageView.ScaleType.FIT_XY
            layoutParams = FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )
            alpha = 1f
            isClickable = true
            isFocusable = true
            importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
            elevation = Float.MAX_VALUE
        }
    }

    private fun startThemeFadeOut() {
        val overlay = themeFadeOverlay ?: return
        if (isThemeFadeAnimating) return
        isThemeFadeAnimating = true

        val decorGroup = window?.decorView as? ViewGroup
        themeFadeFallbackRunnable?.let { decorGroup?.removeCallbacks(it) }
        themeFadeFallbackRunnable = null

        overlay.bringToFront()
        overlay.isClickable = false
        overlay.isFocusable = false
        overlay.animate()
            .alpha(0f)
            .setDuration(THEME_FADE_DURATION_MS)
            .setInterpolator(FastOutSlowInInterpolator())
            .setListener(object : AnimatorListenerAdapter() {
                override fun onAnimationEnd(animation: Animator) {
                    clearThemeFadeOverlay()
                }

                override fun onAnimationCancel(animation: Animator) {
                    clearThemeFadeOverlay()
                }
            })
            .start()
    }

    private fun clearThemeFadeOverlay() {
        val decorGroup = window?.decorView as? ViewGroup
        themeFadeFallbackRunnable?.let { decorGroup?.removeCallbacks(it) }
        themeFadeFallbackRunnable = null

        themeFadeOverlay?.let { overlay ->
            overlay.animate().setListener(null)
            (overlay.parent as? ViewGroup)?.removeView(overlay)
            overlay.setImageDrawable(null)
        }
        themeFadeOverlay = null
        isThemeFadeDeferred = false
        isThemeFadeAnimating = false
    }

    private fun updateTheme() {
        val appTheme = createAppTheme()
        if (Preferences.generalTheme == GeneralTheme.CUSTOM || Preferences.generalTheme == GeneralTheme.ALBUM_ART) {
            CustomThemeColorOverlay.applyTo(this)
        }
        setTheme(appTheme.themeRes)
        if (appTheme.hasSeedColor) {
            DynamicColors.applyToActivityIfAvailable(
                this,
                DynamicColorsOptions.Builder()
                    .setContentBasedSource(appTheme.seedColor)
                    .build()
            )
        }
        if (Preferences.isCustomFont) {
            setTheme(R.style.CustomFontThemeOverlay)
        }
    }

    protected open fun shouldApplyAppThemeToSystemBars(): Boolean = true

    fun applyAppThemeSystemBars(surfaceColorInt: Int = surfaceColor()) {
        if (!shouldApplyAppThemeToSystemBars()) return
        val isLight = surfaceColorInt.isColorLight
        setLightStatusBar(isLight)
        setLightNavigationBar(isLight)
    }

    fun setLightStatusBar(lightStatusBar: Boolean = surfaceColor().isColorLight) {
        isLightStatusBarAppearance = lightStatusBar
        val controller = windowInsetsController
            ?: WindowCompat.getInsetsController(window, window.decorView).also {
                windowInsetsController = it
            }
        controller.isAppearanceLightStatusBars = lightStatusBar
        syncActiveDialogFragmentSystemBars()
    }

    fun setLightNavigationBar(lightNavigationBar: Boolean = surfaceColor().isColorLight) {
        isLightNavigationBarAppearance = lightNavigationBar
        val controller = windowInsetsController
            ?: WindowCompat.getInsetsController(window, window.decorView).also {
                windowInsetsController = it
            }
        controller.isAppearanceLightNavigationBars = lightNavigationBar
        syncActiveDialogFragmentSystemBars()
    }

    fun syncDialogWindowSystemBars(dialogWindow: Window) {
        val dialogController = WindowCompat.getInsetsController(dialogWindow, dialogWindow.decorView)
        if (dialogController.isAppearanceLightStatusBars != isLightStatusBarAppearance) {
            dialogController.isAppearanceLightStatusBars = isLightStatusBarAppearance
        }
        if (dialogController.isAppearanceLightNavigationBars != isLightNavigationBarAppearance) {
            dialogController.isAppearanceLightNavigationBars = isLightNavigationBarAppearance
        }
        if (dialogWindow.isNavigationBarContrastEnforced) {
            dialogWindow.isNavigationBarContrastEnforced = false
        }
    }

    private fun syncDialogSystemBars(dialog: Dialog, attachBottomSheetGuard: Boolean) {
        val dialogWindow = dialog.window ?: return
        syncDialogWindowSystemBars(dialogWindow)
        if (!attachBottomSheetGuard || dialog !is BottomSheetDialog) return

        dialogWindow.decorView.post {
            if (isFinishing || isDestroyed || !dialog.isShowing) return@post
            syncDialogWindowSystemBars(dialogWindow)
            detachBottomSheetSystemBarGuard(dialog)
            val callback = object : BottomSheetBehavior.BottomSheetCallback() {
                override fun onStateChanged(bottomSheet: View, newState: Int) {
                    if (dialog.isShowing) {
                        syncDialogWindowSystemBars(dialogWindow)
                    }
                }

                override fun onSlide(bottomSheet: View, slideOffset: Float) {
                    if (dialog.isShowing) {
                        syncDialogWindowSystemBars(dialogWindow)
                    }
                }
            }
            dialogBottomSheetCallbacks[dialog] = callback
            dialog.behavior.addBottomSheetCallback(callback)
        }
    }

    private fun detachBottomSheetSystemBarGuard(dialog: BottomSheetDialog) {
        dialogBottomSheetCallbacks.remove(dialog)?.let { existing ->
            runCatching { dialog.behavior.removeBottomSheetCallback(existing) }
        }
    }

    private fun syncActiveDialogFragmentSystemBars(fm: FragmentManager = supportFragmentManager) {
        for (fragment in fm.fragments) {
            if (fragment is DialogFragment) {
                fragment.dialog?.window?.let { syncDialogWindowSystemBars(it) }
            }
            if (fragment.isAdded) {
                syncActiveDialogFragmentSystemBars(fragment.childFragmentManager)
            }
        }
    }

    override fun onDestroy() {
        supportFragmentManager.unregisterFragmentLifecycleCallbacks(dialogSystemBarLifecycleCallbacks)
        dialogBottomSheetCallbacks.entries.forEach { entry ->
            runCatching { entry.key.behavior.removeBottomSheetCallback(entry.value) }
        }
        dialogBottomSheetCallbacks.clear()
        super.onDestroy()
        clearThemeFadeOverlay()
        oldFreezeOverlay?.let { overlay ->
            (overlay.parent as? ViewGroup)?.removeView(overlay)
            overlay.setImageDrawable(null)
        }
        oldFreezeOverlay = null
        windowInsetsController = null
    }

    companion object {
        private const val THEME_FADE_DURATION_MS = 320L
        private const val THEME_FADE_READY_TIMEOUT_MS = 1000L

        @Volatile
        private var pendingThemeFadeBitmap: Bitmap? = null
    }
}

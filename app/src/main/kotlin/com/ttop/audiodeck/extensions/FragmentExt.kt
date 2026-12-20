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

package com.ttop.audiodeck.extensions

import android.content.Context
import android.content.pm.PackageManager
import android.os.Bundle
import android.os.Parcelable
import android.view.View
import android.widget.Toast
import androidx.annotation.IdRes
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.Toolbar
import androidx.core.os.BundleCompat
import androidx.core.view.doOnPreDraw
import java.io.Serializable
import androidx.fragment.app.Fragment
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.navigation.fragment.NavHostFragment
import androidx.transition.Fade
import com.google.android.material.transition.MaterialSharedAxis
import com.ttop.audiodeck.R
import com.ttop.audiodeck.App.Companion.appContext
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

fun AlertDialog.Builder.create(onShow: (AlertDialog) -> Unit) =
    create().onShow(onShow)

fun AlertDialog.Builder.show(onShow: (AlertDialog) -> Unit) =
    show().onShow(onShow)

fun AlertDialog.onShow(onShow: (AlertDialog) -> Unit) = apply {
    setOnShowListener { onShow(this) }
}

fun Fragment.isLandscape() = resources.isLandscape

fun Context.isLandscape() = resources.isLandscape

fun Context.isTablet() = resources.isTablet

fun isDeviceFoldable(): Boolean {
    return runCatching {
        appContext.packageManager.hasSystemFeature(PackageManager.FEATURE_SENSOR_HINGE_ANGLE)
    }.getOrDefault(false)
}

fun isTablet(): Boolean {
    return appContext.resources.isTablet
}

fun Fragment.defaultGridColumns() = intRes(R.integer.default_grid_columns)

inline fun <R> Fragment.requestActivity(crossinline consumer: (AppCompatActivity) -> R) =
    (activity as? AppCompatActivity)?.let(consumer)

inline fun <R> Fragment.requestContext(crossinline consumer: (Context) -> R) =
    context?.let(consumer)

inline fun <T : Fragment> T.withArgs(argsBuilder: Bundle.() -> Unit): T =
    this.apply { arguments = Bundle().apply(argsBuilder) }

fun Fragment.plurals(resId: Int, quantity: Int) = requireContext().plurals(resId, quantity)

fun Fragment.showToast(textId: Int, duration: Int = Toast.LENGTH_SHORT) = context?.showToast(textId, duration)

fun Fragment.showToast(text: String?, duration: Int = Toast.LENGTH_SHORT) = context?.showToast(text, duration)

inline fun <reified T : Any> Fragment.extraNotNull(key: String, default: T? = null) = lazy {
    val args = arguments
    val value: Any? = when {
        args == null || !args.containsKey(key) -> null
        T::class == String::class -> args.getString(key)
        T::class == Int::class -> args.getInt(key)
        T::class == Long::class -> args.getLong(key)
        T::class == Boolean::class -> args.getBoolean(key)
        T::class == Float::class -> args.getFloat(key)
        T::class == Double::class -> args.getDouble(key)
        Parcelable::class.java.isAssignableFrom(T::class.java) -> {
            @Suppress("UNCHECKED_CAST")
            BundleCompat.getParcelable(args, key, T::class.java as Class<Parcelable>)
        }
        Serializable::class.java.isAssignableFrom(T::class.java) -> {
            @Suppress("UNCHECKED_CAST")
            BundleCompat.getSerializable(args, key, T::class.java as Class<Serializable>)
        }
        else -> null
    }
    requireNotNull(value as? T ?: default) { key }
}

inline fun <reified T : Parcelable> Fragment.parcelableListExtra(
    key: String,
    default: List<T>? = null
) = lazy {
    val value = arguments?.let { BundleCompat.getParcelableArrayList(it, key, T::class.java) }
    requireNotNull(value ?: default) { key }
}

fun NavHostFragment.currentFragment(): Fragment? =
    childFragmentManager.fragments.firstOrNull()

fun FragmentActivity.currentFragment(navHostId: Int): Fragment? {
    val navHostFragment: NavHostFragment = whichFragment(navHostId)
    return navHostFragment.currentFragment()
}

@Suppress("UNCHECKED_CAST")
fun <T : Fragment> FragmentActivity.whichFragment(@IdRes id: Int): T {
    return supportFragmentManager.findFragmentById(id) as T
}

fun Fragment.currentFragment(navHostId: Int): Fragment? {
    return activity?.currentFragment(navHostId)
}

@Suppress("UNCHECKED_CAST")
fun <T : Fragment> Fragment.whichFragment(@IdRes id: Int): T {
    return childFragmentManager.findFragmentById(id) as T
}

@Suppress("UNCHECKED_CAST")
fun <T : Fragment> Fragment.whichFragment(tag: String): T? {
    return childFragmentManager.findFragmentByTag(tag) as? T
}

fun LifecycleOwner.launchAndRepeatWithViewLifecycle(state: Lifecycle.State = Lifecycle.State.STARTED, block: suspend CoroutineScope.() -> Unit) {
    lifecycleScope.launch {
        lifecycle.repeatOnLifecycle(state, block)
    }
}

fun Fragment.setSupportActionBar(toolbar: Toolbar, title: CharSequence? = toolbar.title) {
    requestActivity {
        it.setSupportActionBar(toolbar)
        it.supportActionBar?.title = title
    }
}

fun Fragment.getOnBackPressedDispatcher() = requireActivity().onBackPressedDispatcher

fun Fragment.materialSharedAxis(
    view: View = requireView(),
    direction: Int = MaterialSharedAxis.X,
    prepareTransition: Boolean = true
) {
    MaterialSharedAxis(direction, true).let { enterTransition = it; exitTransition = it }
    MaterialSharedAxis(direction, false).let { returnTransition = it; reenterTransition = it }
    if (prepareTransition) {
        postponeEnterTransition()
        view.doOnPreDraw {
            startPostponedEnterTransition()
        }
    }
}

fun Fragment.topLevelTransition(view: View = requireView()) {
    Fade().let { enterTransition = it; reenterTransition = it }
    postponeEnterTransition()
    view.doOnPreDraw { startPostponedEnterTransition() }
}
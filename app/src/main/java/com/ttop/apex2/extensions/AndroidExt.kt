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

package com.ttop.apex2.extensions

import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.PackageManager.ResolveInfoFlags
import android.media.MediaPlayer
import android.os.Build
import androidx.core.text.HtmlCompat
import com.ttop.apex2.appContext

fun hasUpsideDownCake() = Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE

fun hasVanillaIceCream() = Build.VERSION.SDK_INT >= Build.VERSION_CODES.VANILLA_ICE_CREAM

fun hasBaklava() = Build.VERSION.SDK_INT >= Build.VERSION_CODES.BAKLAVA

fun PackageManager.packageInfo(packageName: String = appContext().packageName) =
    runCatching {
        getPackageInfo(packageName, PackageManager.PackageInfoFlags.of(0))
    }.getOrNull()

fun PackageManager.resolveActivity(intent: Intent) =
    resolveActivity(intent, ResolveInfoFlags.of(0))

fun CharSequence.toHtml() = HtmlCompat.fromHtml(this.toString(), HtmlCompat.FROM_HTML_MODE_COMPACT)

fun <R> MediaPlayer.execSafe(command: MediaPlayer.() -> R): R? {
    try {
        return command()
    } catch (e: IllegalStateException) {
        e.printStackTrace()
    } catch (e: IllegalArgumentException) {
        e.printStackTrace()
    }
    return null
}
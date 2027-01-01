/*
 * Copyright (c) 2026 Side-B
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

package com.ttop.audiodeck.core.shortcuts

import android.content.Context
import android.content.Intent
import androidx.core.content.pm.ShortcutInfoCompat
import androidx.core.content.pm.ShortcutManagerCompat
import androidx.core.graphics.drawable.IconCompat
import com.ttop.audiodeck.R
import com.ttop.audiodeck.data.repository.Repository
import com.ttop.audiodeck.ui.screen.MainActivity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Publishes dynamic launcher app shortcuts via [ShortcutManagerCompat]:
 * - Resume Playback
 * - Dashboard (Car / Desk)
 * - Top user playlist (or Favorites fallback)
 */
object AppShortcutsManager {

    const val SHORTCUT_ID_RESUME = "dynamic_resume"
    const val SHORTCUT_ID_DASHBOARD = "dynamic_dashboard"
    const val SHORTCUT_ID_TOP_PLAYLIST = "dynamic_top_playlist"
    const val SHORTCUT_ID_FAVORITES = "dynamic_favorites"

    const val ACTION_RESUME = "com.ttop.audiodeck.shortcut.RESUME"
    const val ACTION_DASHBOARD = "com.ttop.audiodeck.shortcut.DASHBOARD"
    const val ACTION_PLAYLIST = "com.ttop.audiodeck.shortcut.PLAYLIST"
    const val EXTRA_PLAYLIST_ID = "extra_shortcut_playlist_id"

    suspend fun refreshDynamicShortcuts(
        context: Context,
        repository: Repository
    ) = withContext(Dispatchers.IO) {
        runCatching {
            val appContext = context.applicationContext
            val shortcuts = mutableListOf<ShortcutInfoCompat>()

            // 1. Resume playback
            shortcuts += ShortcutInfoCompat.Builder(appContext, SHORTCUT_ID_RESUME)
                .setShortLabel(appContext.getString(R.string.app_shortcut_resume_short))
                .setLongLabel(appContext.getString(R.string.app_shortcut_resume_long))
                .setIcon(IconCompat.createWithResource(appContext, R.mipmap.ic_launcher_resume))
                .setIntent(
                    Intent(appContext, MainActivity::class.java).apply {
                        action = ACTION_RESUME
                        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
                    }
                )
                .setRank(0)
                .build()

            // 2. Dashboard (Car / Desk)
            shortcuts += ShortcutInfoCompat.Builder(appContext, SHORTCUT_ID_DASHBOARD)
                .setShortLabel(appContext.getString(R.string.app_shortcut_dashboard_short))
                .setLongLabel(appContext.getString(R.string.app_shortcut_dashboard_long))
                .setIcon(IconCompat.createWithResource(appContext, R.mipmap.ic_launcher_dashboard))
                .setIntent(
                    Intent(appContext, MainActivity::class.java).apply {
                        action = ACTION_DASHBOARD
                        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
                    }
                )
                .setRank(1)
                .build()

            // 3. Most populated user playlist (or Favorites fallback)
            val topPlaylist = runCatching {
                repository.playlistsWithSongs()
                    .filter { it.songs.isNotEmpty() }
                    .maxByOrNull { it.songs.size }
            }.getOrNull()

            if (topPlaylist != null) {
                val name = topPlaylist.playlistEntity.playlistName.ifBlank {
                    appContext.getString(R.string.playlists_label)
                }
                shortcuts += ShortcutInfoCompat.Builder(appContext, SHORTCUT_ID_TOP_PLAYLIST)
                    .setShortLabel(name.take(20))
                    .setLongLabel(appContext.getString(R.string.app_shortcut_playlist_long, name))
                    .setIcon(IconCompat.createWithResource(appContext, R.mipmap.ic_launcher_playlist))
                    .setIntent(
                        Intent(appContext, MainActivity::class.java).apply {
                            action = ACTION_PLAYLIST
                            putExtra(EXTRA_PLAYLIST_ID, topPlaylist.playlistEntity.playListId)
                            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
                        }
                    )
                    .setRank(2)
                    .build()
            } else {
                shortcuts += ShortcutInfoCompat.Builder(appContext, SHORTCUT_ID_FAVORITES)
                    .setShortLabel(appContext.getString(R.string.favorites_label))
                    .setLongLabel(appContext.getString(R.string.app_shortcut_favorites_short))
                    .setIcon(IconCompat.createWithResource(appContext, R.mipmap.ic_launcher_fav))
                    .setIntent(
                        Intent(appContext, MainActivity::class.java).apply {
                            action = "com.ttop.audiodeck.shortcut.FAVORITES"
                            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
                        }
                    )
                    .setRank(2)
                    .build()
            }

            val maxShortcuts = ShortcutManagerCompat.getMaxShortcutCountPerActivity(appContext)
                .coerceAtLeast(1)
            ShortcutManagerCompat.setDynamicShortcuts(
                appContext,
                shortcuts.take((maxShortcuts - 1).coerceAtLeast(1))
            )
        }
    }
}

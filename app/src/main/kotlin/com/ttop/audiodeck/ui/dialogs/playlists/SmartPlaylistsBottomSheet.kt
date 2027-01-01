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

package com.ttop.audiodeck.ui.dialogs.playlists

import android.app.Dialog
import android.os.Bundle
import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.livedata.observeAsState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.fragment.findNavController
import com.google.android.material.bottomsheet.BottomSheetBehavior
import com.google.android.material.bottomsheet.BottomSheetDialog
import com.google.android.material.bottomsheet.BottomSheetDialogFragment
import com.ttop.audiodeck.R
import com.ttop.audiodeck.core.model.player.PlayerColorScheme
import com.ttop.audiodeck.data.model.ContentType
import com.ttop.audiodeck.data.model.smartplaylist.SmartPlaylistDefinition
import com.ttop.audiodeck.data.repository.SmartPlaylistRepository
import com.ttop.audiodeck.extensions.navigation.detailArgs
import com.ttop.audiodeck.extensions.resources.primaryColor
import com.ttop.audiodeck.extensions.resources.surfaceColor
import com.ttop.audiodeck.ui.component.compose.BottomSheetDialogSurface
import com.ttop.audiodeck.ui.screen.library.LibraryViewModel
import com.ttop.audiodeck.ui.screen.library.playlists.SmartRulePlaylistDetailFragment
import com.ttop.audiodeck.ui.screen.player.PlayerViewModel
import com.ttop.audiodeck.ui.theme.SideBTheme
import kotlinx.coroutines.launch
import org.koin.android.ext.android.inject
import org.koin.androidx.viewmodel.ext.android.activityViewModel

private data class SmartPlaylistEntry(
    val type: ContentType,
    @param:StringRes val descriptionRes: Int,
    @param:DrawableRes val iconRes: Int
)

private val SMART_PLAYLIST_ENTRIES = listOf(
    SmartPlaylistEntry(
        type = ContentType.ForgottenFavorites,
        descriptionRes = R.string.smart_playlist_forgotten_favorites_desc,
        iconRes = R.drawable.ic_timer_24dp
    ),
    SmartPlaylistEntry(
        type = ContentType.NeverPlayed,
        descriptionRes = R.string.smart_playlist_never_played_desc,
        iconRes = R.drawable.ic_music_note_24dp
    ),
    SmartPlaylistEntry(
        type = ContentType.MostSkipped,
        descriptionRes = R.string.smart_playlist_most_skipped_desc,
        iconRes = R.drawable.ic_next_24dp
    ),
    SmartPlaylistEntry(
        type = ContentType.LosslessAudio,
        descriptionRes = R.string.smart_playlist_lossless_desc,
        iconRes = R.drawable.ic_sound_sampler_24dp
    ),
    SmartPlaylistEntry(
        type = ContentType.TopTracks,
        descriptionRes = R.string.smart_playlist_top_desc,
        iconRes = R.drawable.ic_trending_up_24dp
    ),
    SmartPlaylistEntry(
        type = ContentType.RecentSongs,
        descriptionRes = R.string.smart_playlist_recent_desc,
        iconRes = R.drawable.ic_library_add_24dp
    ),
    SmartPlaylistEntry(
        type = ContentType.Favorites,
        descriptionRes = R.string.smart_playlist_favorites_desc,
        iconRes = R.drawable.ic_favorite_24dp
    ),
    SmartPlaylistEntry(
        type = ContentType.NotRecentlyPlayed,
        descriptionRes = R.string.smart_playlist_not_recent_desc,
        iconRes = R.drawable.ic_shuffle_24dp
    ),
    SmartPlaylistEntry(
        type = ContentType.History,
        descriptionRes = R.string.smart_playlist_history_desc,
        iconRes = R.drawable.ic_timer_24dp
    )
)

class SmartPlaylistsBottomSheet : BottomSheetDialogFragment() {

    private val libraryViewModel: LibraryViewModel by activityViewModel()
    private val playerViewModel: PlayerViewModel by activityViewModel()
    private val smartPlaylistRepository: SmartPlaylistRepository by inject()

    override fun onCreateDialog(savedInstanceState: Bundle?): Dialog {
        val view = ComposeView(requireContext()).apply {
            setViewCompositionStrategy(
                ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed
            )
            setContent {
                val context = LocalContext.current
                val scope = rememberCoroutineScope()
                val playerColorScheme by playerViewModel.colorSchemeFlow.collectAsStateWithLifecycle(
                    initialValue = PlayerColorScheme.themeColorScheme(context)
                )
                val counts by libraryViewModel.smartPlaylistCounts().observeAsState(emptyMap())
                val customPlaylists by smartPlaylistRepository.observeAll()
                    .collectAsStateWithLifecycle(initialValue = emptyList())
                var customCounts by remember { mutableStateOf<Map<Long, Int>>(emptyMap()) }
                var editingPlaylist by remember { mutableStateOf<SmartPlaylistDefinition?>(null) }
                var showCreateEditor by remember { mutableStateOf(false) }

                LaunchedEffect(customPlaylists) {
                    customCounts = smartPlaylistRepository.evaluateCounts(customPlaylists)
                }

                SideBTheme {
                    val primaryColor = Color(context.primaryColor())
                    val surfaceColor = Color(context.surfaceColor())

                    if (showCreateEditor || editingPlaylist != null) {
                        SmartPlaylistEditorDialog(
                            initial = editingPlaylist,
                            primaryColor = primaryColor,
                            surfaceColor = surfaceColor,
                            onPreviewCount = { smartPlaylistRepository.countMatchingSongs(it) },
                            onSave = { def ->
                                scope.launch {
                                    smartPlaylistRepository.save(def)
                                    showCreateEditor = false
                                    editingPlaylist = null
                                }
                            },
                            onDismiss = {
                                showCreateEditor = false
                                editingPlaylist = null
                            }
                        )
                    }

                    SmartPlaylistsSheetContent(
                        playerColorScheme = playerColorScheme,
                        counts = counts,
                        customPlaylists = customPlaylists,
                        customCounts = customCounts,
                        onCreateCustom = { showCreateEditor = true },
                        onEditCustom = { editingPlaylist = it },
                        onDeleteCustom = { def ->
                            scope.launch { smartPlaylistRepository.delete(def.id) }
                        },
                        onSelectCustom = { def ->
                            dismiss()
                            parentFragment?.findNavController()?.navigate(
                                R.id.nav_smart_rule_playlist_detail,
                                Bundle().apply {
                                    putLong(SmartRulePlaylistDetailFragment.ARG_SMART_PLAYLIST_ID, def.id)
                                }
                            )
                        },
                        onSelect = { contentType ->
                            dismiss()
                            parentFragment?.findNavController()?.navigate(
                                R.id.nav_detail_list,
                                detailArgs(contentType)
                            )
                        }
                    )
                }
            }
        }

        return BottomSheetDialog(requireContext()).also { dialog ->
            dialog.setContentView(view)
            dialog.behavior.state = BottomSheetBehavior.STATE_EXPANDED
            dialog.behavior.skipCollapsed = true
        }
    }
}

@Composable
private fun SmartPlaylistsSheetContent(
    playerColorScheme: PlayerColorScheme,
    counts: Map<ContentType, Int>,
    customPlaylists: List<SmartPlaylistDefinition>,
    customCounts: Map<Long, Int>,
    onCreateCustom: () -> Unit,
    onEditCustom: (SmartPlaylistDefinition) -> Unit,
    onDeleteCustom: (SmartPlaylistDefinition) -> Unit,
    onSelectCustom: (SmartPlaylistDefinition) -> Unit,
    onSelect: (ContentType) -> Unit
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val primaryColor = Color(context.primaryColor())
    val surfaceColor = Color(context.surfaceColor())

    BottomSheetDialogSurface(
        isFromPlayer = false,
        playerColorScheme = playerColorScheme,
        columnGap = 8.dp,
        title = {
            Text(
                text = stringResource(R.string.smart_playlists_title),
                color = primaryColor
            )
        },
        titleStyle = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
    ) {
        Text(
            text = stringResource(R.string.smart_playlists_subtitle),
            style = MaterialTheme.typography.bodySmall,
            color = primaryColor.copy(alpha = 0.72f),
            modifier = Modifier.padding(horizontal = 20.dp)
        )

        Button(
            onClick = {
                haptic.performHapticFeedback(HapticFeedbackType.ContextClick)
                onCreateCustom()
            },
            colors = ButtonDefaults.buttonColors(
                containerColor = primaryColor,
                contentColor = surfaceColor
            ),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 4.dp)
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_add_24dp),
                contentDescription = null,
                modifier = Modifier.size(18.dp)
            )
            Spacer(Modifier.width(6.dp))
            Text(
                text = stringResource(R.string.smart_rule_create_title),
                fontWeight = FontWeight.SemiBold
            )
        }

        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 460.dp)
                .navigationBarsPadding(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (customPlaylists.isNotEmpty()) {
                item(key = "custom_header") {
                    Text(
                        text = stringResource(R.string.smart_rule_custom_section),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = primaryColor.copy(alpha = 0.75f),
                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
                    )
                }

                items(customPlaylists, key = { "custom_${it.id}" }) { def ->
                    val count = customCounts[def.id]
                    Surface(
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.ContextClick)
                            onSelectCustom(def)
                        },
                        shape = RoundedCornerShape(14.dp),
                        color = primaryColor.copy(alpha = 0.12f),
                        border = BorderStroke(1.dp, primaryColor.copy(alpha = 0.28f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = primaryColor.copy(alpha = 0.2f),
                                modifier = Modifier.size(40.dp)
                            ) {
                                Icon(
                                    painter = painterResource(R.drawable.ic_auto_awesome_24dp),
                                    contentDescription = null,
                                    tint = primaryColor,
                                    modifier = Modifier.padding(8.dp)
                                )
                            }

                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = def.name,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = primaryColor,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = stringResource(
                                        R.string.smart_rule_summary_rules_count,
                                        def.rules.size
                                    ),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = primaryColor.copy(alpha = 0.72f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            IconButton(
                                onClick = { onEditCustom(def) },
                                modifier = Modifier.size(32.dp)
                            ) {
                                Icon(
                                    painter = painterResource(R.drawable.ic_edit_24dp),
                                    contentDescription = stringResource(R.string.smart_rule_edit_title),
                                    tint = primaryColor,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            IconButton(
                                onClick = { onDeleteCustom(def) },
                                modifier = Modifier.size(32.dp)
                            ) {
                                Icon(
                                    painter = painterResource(R.drawable.ic_delete_24dp),
                                    contentDescription = stringResource(R.string.delete_action),
                                    tint = primaryColor.copy(alpha = 0.8f),
                                    modifier = Modifier.size(18.dp)
                                )
                            }

                            if (count != null) {
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = if (count > 0) primaryColor else primaryColor.copy(alpha = 0.2f)
                                ) {
                                    Text(
                                        text = count.toString(),
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = if (count > 0) surfaceColor else primaryColor.copy(alpha = 0.65f),
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                item(key = "builtin_header") {
                    Text(
                        text = stringResource(R.string.smart_rule_builtin_section),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = primaryColor.copy(alpha = 0.75f),
                        modifier = Modifier.padding(start = 4.dp, end = 4.dp, top = 8.dp, bottom = 2.dp)
                    )
                }
            }

            items(SMART_PLAYLIST_ENTRIES, key = { it.type.name }) { entry ->
                val count = counts[entry.type]
                Surface(
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.ContextClick)
                        onSelect(entry.type)
                    },
                    shape = RoundedCornerShape(14.dp),
                    color = primaryColor.copy(alpha = 0.08f),
                    border = BorderStroke(1.dp, primaryColor.copy(alpha = 0.16f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = primaryColor.copy(alpha = 0.16f),
                            modifier = Modifier.size(40.dp)
                        ) {
                            Icon(
                                painter = painterResource(entry.iconRes),
                                contentDescription = null,
                                tint = primaryColor,
                                modifier = Modifier.padding(8.dp)
                            )
                        }

                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(entry.type.titleRes),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = primaryColor,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = stringResource(entry.descriptionRes),
                                style = MaterialTheme.typography.bodySmall,
                                color = primaryColor.copy(alpha = 0.72f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        if (count != null) {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = if (count > 0) primaryColor else primaryColor.copy(alpha = 0.2f)
                            ) {
                                Text(
                                    text = count.toString(),
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = if (count > 0) surfaceColor else primaryColor.copy(alpha = 0.65f),
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

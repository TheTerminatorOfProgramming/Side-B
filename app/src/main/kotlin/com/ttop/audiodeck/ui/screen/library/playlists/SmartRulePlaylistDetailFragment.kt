package com.ttop.audiodeck.ui.screen.library.playlists

import android.os.Bundle
import android.view.LayoutInflater
import android.view.Menu
import android.view.MenuInflater
import android.view.MenuItem
import android.view.View
import android.view.ViewGroup
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.fragment.findNavController
import com.ttop.audiodeck.R
import com.ttop.audiodeck.data.model.Song
import com.ttop.audiodeck.data.model.smartplaylist.SmartPlaylistDefinition
import com.ttop.audiodeck.data.model.smartplaylist.SmartPlaylistMatchMode
import com.ttop.audiodeck.data.repository.SmartPlaylistRepository
import com.ttop.audiodeck.extensions.media.asNumberOfSongs
import com.ttop.audiodeck.extensions.media.asReadableDuration
import com.ttop.audiodeck.extensions.resources.primaryColor
import com.ttop.audiodeck.extensions.resources.surfaceColor
import com.ttop.audiodeck.core.model.shuffle.OpenShuffleMode
import com.ttop.audiodeck.ui.component.base.AbsMainActivityFragment
import com.ttop.audiodeck.ui.dialogs.playlists.SmartPlaylistEditorDialog
import com.ttop.audiodeck.ui.dialogs.playlists.fieldLabel
import com.ttop.audiodeck.ui.dialogs.playlists.operatorLabel
import com.ttop.audiodeck.ui.theme.SideBTheme
import kotlinx.coroutines.launch
import org.koin.android.ext.android.inject

class SmartRulePlaylistDetailFragment : AbsMainActivityFragment() {

    private val smartPlaylistRepository: SmartPlaylistRepository by inject()

    override fun onCreateMenu(menu: Menu, menuInflater: MenuInflater) = Unit

    override fun onMenuItemSelected(menuItem: MenuItem): Boolean = false

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        val smartPlaylistId = requireArguments().getLong(ARG_SMART_PLAYLIST_ID, -1L)
        return ComposeView(requireContext()).apply {
            setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
            setContent {
                SideBTheme {
                    val context = LocalContext.current
                    val scope = rememberCoroutineScope()
                    val primaryColor = Color(context.primaryColor())
                    val surfaceColor = Color(context.surfaceColor())

                    val definition by smartPlaylistRepository.observeById(smartPlaylistId)
                        .collectAsStateWithLifecycle(initialValue = null)
                    var songs by remember { mutableStateOf<List<Song>>(emptyList()) }
                    var isLoading by remember { mutableStateOf(true) }
                    var showEditor by remember { mutableStateOf(false) }
                    var reloadTick by remember { mutableIntStateOf(0) }

                    LaunchedEffect(definition, reloadTick) {
                        val def = definition
                        if (def == null) {
                            songs = emptyList()
                            isLoading = false
                        } else {
                            isLoading = true
                            songs = smartPlaylistRepository.evaluateSongs(def)
                            isLoading = false
                        }
                    }

                    if (showEditor && definition != null) {
                        SmartPlaylistEditorDialog(
                            initial = definition,
                            primaryColor = primaryColor,
                            surfaceColor = surfaceColor,
                            onPreviewCount = { smartPlaylistRepository.countMatchingSongs(it) },
                            onSave = { updated ->
                                scope.launch {
                                    smartPlaylistRepository.save(updated)
                                    showEditor = false
                                    reloadTick++
                                }
                            },
                            onDismiss = { showEditor = false }
                        )
                    }

                    SmartRulePlaylistDetailContent(
                        definition = definition,
                        songs = songs,
                        isLoading = isLoading,
                        primaryColor = primaryColor,
                        surfaceColor = surfaceColor,
                        onNavigateUp = { findNavController().navigateUp() },
                        onEdit = { showEditor = true },
                        onRefresh = { reloadTick++ },
                        onDelete = {
                            scope.launch {
                                smartPlaylistRepository.delete(smartPlaylistId)
                                findNavController().navigateUp()
                            }
                        },
                        onPlayAll = {
                            if (songs.isNotEmpty()) {
                                playerViewModel.openQueue(songs, shuffleMode = OpenShuffleMode.Off)
                            }
                        },
                        onShuffleAll = {
                            if (songs.isNotEmpty()) {
                                playerViewModel.openAndShuffleQueue(songs)
                            }
                        },
                        onSongClick = { index ->
                            if (songs.isNotEmpty()) {
                                playerViewModel.openQueue(
                                    songs,
                                    position = index,
                                    shuffleMode = OpenShuffleMode.Off
                                )
                            }
                        }
                    )
                }
            }
        }
    }

    companion object {
        const val ARG_SMART_PLAYLIST_ID = "smartPlaylistId"
    }
}

@Composable
private fun SmartRulePlaylistDetailContent(
    definition: SmartPlaylistDefinition?,
    songs: List<Song>,
    isLoading: Boolean,
    primaryColor: Color,
    surfaceColor: Color,
    onNavigateUp: () -> Unit,
    onEdit: () -> Unit,
    onRefresh: () -> Unit,
    onDelete: () -> Unit,
    onPlayAll: () -> Unit,
    onShuffleAll: () -> Unit,
    onSongClick: (Int) -> Unit
) {
    val context = LocalContext.current

    Surface(
        color = surfaceColor,
        modifier = Modifier.fillMaxSize()
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
            // Top bar
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 8.dp)
            ) {
                IconButton(onClick = onNavigateUp) {
                    Icon(
                        painter = painterResource(R.drawable.ic_back_24dp),
                        contentDescription = null,
                        tint = primaryColor
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = definition?.name ?: stringResource(R.string.smart_playlists_title),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = primaryColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = songs.size.asNumberOfSongs(context),
                        style = MaterialTheme.typography.bodySmall,
                        color = primaryColor.copy(alpha = 0.72f)
                    )
                }
                IconButton(onClick = onRefresh) {
                    Icon(
                        painter = painterResource(R.drawable.ic_refresh_24dp),
                        contentDescription = null,
                        tint = primaryColor
                    )
                }
                IconButton(onClick = onEdit) {
                    Icon(
                        painter = painterResource(R.drawable.ic_edit_24dp),
                        contentDescription = stringResource(R.string.smart_rule_edit_title),
                        tint = primaryColor
                    )
                }
                IconButton(onClick = onDelete) {
                    Icon(
                        painter = painterResource(R.drawable.ic_delete_24dp),
                        contentDescription = stringResource(R.string.delete_action),
                        tint = primaryColor
                    )
                }
            }

            // Active rules strip
            definition?.let { def ->
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp, vertical = 4.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = primaryColor.copy(alpha = 0.16f)
                    ) {
                        Text(
                            text = if (def.matchMode == SmartPlaylistMatchMode.ALL) {
                                stringResource(R.string.smart_rule_match_all)
                            } else {
                                stringResource(R.string.smart_rule_match_any)
                            },
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = primaryColor,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                    def.rules.forEach { rule ->
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = primaryColor.copy(alpha = 0.08f),
                            border = BorderStroke(1.dp, primaryColor.copy(alpha = 0.2f))
                        ) {
                            Text(
                                text = "${fieldLabel(rule.field)} ${operatorLabel(rule.operator)} ${rule.value}",
                                style = MaterialTheme.typography.labelSmall,
                                color = primaryColor,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
            }

            // Play / Shuffle buttons
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp)
            ) {
                Button(
                    onClick = onPlayAll,
                    enabled = songs.isNotEmpty(),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = primaryColor,
                        contentColor = surfaceColor
                    ),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_play_24dp),
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(stringResource(R.string.action_play))
                }
                OutlinedButton(
                    onClick = onShuffleAll,
                    enabled = songs.isNotEmpty(),
                    border = BorderStroke(1.dp, primaryColor),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = primaryColor),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_shuffle_24dp),
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(stringResource(R.string.shuffle_action))
                }
            }

            if (songs.isEmpty() && !isLoading) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .padding(32.dp)
                ) {
                    Text(
                        text = stringResource(R.string.smart_rule_no_matches),
                        style = MaterialTheme.typography.bodyMedium,
                        color = primaryColor.copy(alpha = 0.7f)
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    itemsIndexed(songs, key = { _, song -> song.id }) { index, song ->
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = primaryColor.copy(alpha = 0.06f),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onSongClick(index) }
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 10.dp)
                            ) {
                                Text(
                                    text = "${index + 1}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = primaryColor.copy(alpha = 0.55f),
                                    modifier = Modifier.width(24.dp)
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = song.title,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.Medium,
                                        color = primaryColor,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${song.artistName} • ${song.albumName}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = primaryColor.copy(alpha = 0.7f),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Text(
                                    text = song.duration.asReadableDuration(),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = primaryColor.copy(alpha = 0.65f)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

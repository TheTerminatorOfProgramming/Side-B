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

package com.ttop.audiodeck.ui.screen.tageditor

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.ImageDecoder
import android.net.Uri
import android.os.Bundle
import android.provider.MediaStore
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import com.ttop.audiodeck.ui.component.compose.DetailFloatingBottomControls
import com.ttop.audiodeck.util.Preferences
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.core.content.IntentCompat
import com.ttop.audiodeck.R
import com.ttop.audiodeck.core.MediaEventBus
import com.ttop.audiodeck.core.model.MediaEvent
import com.ttop.audiodeck.data.local.EditTarget
import com.ttop.audiodeck.data.local.MediaStoreUriResolver
import com.ttop.audiodeck.data.local.MetadataReader
import com.ttop.audiodeck.data.local.MetadataWriter
import com.ttop.audiodeck.data.model.Song
import com.ttop.audiodeck.data.repository.Repository
import com.ttop.audiodeck.extensions.showToast
import com.ttop.audiodeck.ui.component.base.AbsBaseActivity
import com.ttop.audiodeck.ui.theme.SideBTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.koin.android.ext.android.inject

private data class BatchFieldSpec(
    val key: String,
    val labelRes: Int,
    val initialValue: String,
    val isMixed: Boolean,
    val keyboardType: KeyboardType = KeyboardType.Text
)

class BatchTagEditorActivity : AbsBaseActivity() {

    private val repository: Repository by inject()
    private val mediaEventBus: MediaEventBus by inject()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val songs = IntentCompat.getParcelableArrayListExtra(intent, EXTRA_SONGS, Song::class.java)
            .orEmpty()
        if (songs.isEmpty()) {
            finish()
            return
        }

        val initialFields = buildInitialFields(songs)
        val target = EditTarget(
            type = EditTarget.Type.Song,
            name = getString(R.string.batch_tag_editor_title),
            id = songs.first().id,
            artworkId = songs.firstOrNull { it.albumId >= 0L }?.albumId ?: 0L,
            contents = songs.map { EditTarget.Content(it.id, it.uri, it.data) }
        )

        setContent {
            SideBTheme {
                BatchTagEditorScreen(
                    songCount = songs.size,
                    fieldSpecs = initialFields,
                    target = target,
                    onBack = { finish() },
                    onSaveComplete = { successCount ->
                        if (successCount > 0) {
                            showToast(getString(R.string.batch_tag_editor_success, successCount))
                            finish()
                        } else {
                            showToast(R.string.batch_tag_editor_failed)
                        }
                    },
                    onWriteRequested = { propertyMap, artworkBitmap ->
                        val writer = MetadataWriter()
                        writer.propertyMap(propertyMap)
                        if (artworkBitmap != null) {
                            writer.picture(artworkBitmap)
                        }
                        val writeResult = writer.write(this@BatchTagEditorActivity, target)
                        if (writeResult.successIds.isNotEmpty()) {
                            mediaEventBus.postEvent(MediaEvent.MediaContentChanged)
                            repository.updatePlaylistsContainingIds(writeResult.successIds)
                        }
                        writeResult.successIds.size
                    }
                )
            }
        }
    }

    private fun buildInitialFields(songs: List<Song>): List<BatchFieldSpec> {
        fun shared(selector: (Song) -> String?): Pair<String, Boolean> {
            val values = songs.map { selector(it)?.trim().orEmpty() }.distinct()
            return if (values.size == 1) values.first() to false else "" to true
        }

        val (artist, artistMixed) = shared { it.artistName }
        val (album, albumMixed) = shared { it.albumName }
        val (albumArtist, albumArtistMixed) = shared { it.albumArtistName }
        val (genre, genreMixed) = shared { it.genreName }
        val (year, yearMixed) = shared { it.year.takeIf { y -> y > 0 }?.toString() }

        return listOf(
            BatchFieldSpec(MetadataReader.ARTIST, R.string.artist, artist, artistMixed),
            BatchFieldSpec(MetadataReader.ALBUM, R.string.album, album, albumMixed),
            BatchFieldSpec(MetadataReader.ALBUM_ARTIST, R.string.album_artist, albumArtist, albumArtistMixed),
            BatchFieldSpec(MetadataReader.GENRE, R.string.genre, genre, genreMixed),
            BatchFieldSpec(MetadataReader.YEAR, R.string.year, year, yearMixed, KeyboardType.Number),
            BatchFieldSpec(MetadataReader.DISC_NUMBER, R.string.disc, "", true, KeyboardType.Number),
            BatchFieldSpec(MetadataReader.DISC_TOTAL, R.string.disc_total, "", true, KeyboardType.Number),
            BatchFieldSpec(MetadataReader.COMPOSER, R.string.composer, "", true),
            BatchFieldSpec(MetadataReader.COMMENT, R.string.comment, "", true)
        )
    }

    companion object {
        private const val EXTRA_SONGS = "extra_batch_songs"

        fun createIntent(context: Context, songs: List<Song>): Intent {
            return Intent(context, BatchTagEditorActivity::class.java).apply {
                putParcelableArrayListExtra(EXTRA_SONGS, ArrayList(songs))
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun BatchTagEditorScreen(
    songCount: Int,
    fieldSpecs: List<BatchFieldSpec>,
    target: EditTarget,
    onBack: () -> Unit,
    onSaveComplete: (Int) -> Unit,
    onWriteRequested: suspend (Map<String, String?>, Bitmap?) -> Int
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()

    val values = remember(fieldSpecs) {
        mutableStateMapOf<String, String>().apply {
            fieldSpecs.forEach { put(it.key, it.initialValue) }
        }
    }
    val enabledFields = remember(fieldSpecs) {
        mutableStateMapOf<String, Boolean>().apply {
            fieldSpecs.forEach { put(it.key, false) }
        }
    }

    var selectedArtwork by remember { mutableStateOf<Bitmap?>(null) }
    var updateArtwork by remember { mutableStateOf(false) }
    var isSaving by remember { mutableStateOf(false) }
    var pendingPropertyMap by remember { mutableStateOf<Map<String, String?>>(emptyMap()) }
    var pendingArtwork by remember { mutableStateOf<Bitmap?>(null) }

    val imagePickerLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            scope.launch(Dispatchers.IO) {
                val bitmap = runCatching {
                    val source = ImageDecoder.createSource(context.contentResolver, uri)
                    ImageDecoder.decodeBitmap(source) { decoder, _, _ ->
                        decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
                        decoder.isMutableRequired = false
                    }
                }.getOrNull()
                if (bitmap != null) {
                    withContext(Dispatchers.Main) {
                        selectedArtwork = bitmap
                        updateArtwork = true
                    }
                }
            }
        }
    }

    val writeRequestLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartIntentSenderForResult()
    ) { result ->
        if (result.resultCode == android.app.Activity.RESULT_OK) {
            isSaving = true
            scope.launch {
                val updated = withContext(Dispatchers.IO) {
                    onWriteRequested(pendingPropertyMap, pendingArtwork)
                }
                isSaving = false
                onSaveComplete(updated)
            }
        }
    }

    val hasAnySelectedChange = enabledFields.values.any { it } || (updateArtwork && selectedArtwork != null)

    val buttonsOnTop = Preferences.bottomButtonsOnTop
    val effectiveTopPadding = if (buttonsOnTop) 88.dp else 16.dp
    val effectiveBottomPadding = if (buttonsOnTop) 16.dp else 88.dp

    Scaffold(
        bottomBar = {
            Surface(
                tonalElevation = 3.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedButton(
                        onClick = onBack,
                        enabled = !isSaving,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(text = stringResource(android.R.string.cancel))
                    }
                    Button(
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.ContextClick)
                            if (!hasAnySelectedChange) {
                                context.showToast(R.string.batch_tag_editor_no_changes)
                                return@Button
                            }
                            val props = buildMap<String, String?> {
                                fieldSpecs.forEach { spec ->
                                    if (enabledFields[spec.key] == true) {
                                        put(spec.key, values[spec.key])
                                    }
                                }
                            }
                            pendingPropertyMap = props
                            pendingArtwork = if (updateArtwork) selectedArtwork else null

                            scope.launch {
                                val mediaStoreUris = withContext(Dispatchers.IO) {
                                    MediaStoreUriResolver.collectUrisNeedingWritePermission(
                                        context,
                                        target.contents
                                    )
                                }
                                if (mediaStoreUris.isEmpty()) {
                                    isSaving = true
                                    val updated = withContext(Dispatchers.IO) {
                                        onWriteRequested(props, pendingArtwork)
                                    }
                                    isSaving = false
                                    onSaveComplete(updated)
                                } else {
                                    runCatching {
                                        val pendingIntent = MediaStore.createWriteRequest(context.contentResolver, mediaStoreUris)
                                        writeRequestLauncher.launch(
                                            IntentSenderRequest.Builder(pendingIntent.intentSender).build()
                                        )
                                    }.onFailure {
                                        context.showToast(R.string.batch_tag_editor_failed)
                                    }
                                }
                            }
                        },
                        enabled = !isSaving && hasAnySelectedChange,
                        modifier = Modifier.weight(1.4f)
                    ) {
                        if (isSaving) {
                            CircularProgressIndicator(
                                strokeWidth = 2.dp,
                                color = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(text = stringResource(R.string.batch_tag_editor_saving, songCount))
                        } else {
                            Text(
                                text = stringResource(R.string.batch_tag_editor_apply_changes, songCount),
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(top = effectiveTopPadding),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item(key = "title_header") {
                    Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp)) {
                        Text(
                            text = stringResource(R.string.batch_tag_editor_title),
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = stringResource(R.string.batch_tag_editor_subtitle, songCount),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            // Optional Cover Art replacement card
            item(key = "artwork_card") {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    tonalElevation = 1.dp,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Checkbox(
                            checked = updateArtwork,
                            onCheckedChange = { checked ->
                                updateArtwork = checked
                                if (checked && selectedArtwork == null) {
                                    imagePickerLauncher.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                    )
                                }
                            }
                        )
                        val bmp = selectedArtwork
                        if (bmp != null) {
                            Image(
                                bitmap = bmp.asImageBitmap(),
                                contentDescription = null,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(RoundedCornerShape(8.dp))
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.batch_tag_editor_update_artwork),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                        OutlinedButton(
                            onClick = {
                                imagePickerLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            }
                        ) {
                            Text(text = stringResource(R.string.batch_tag_editor_pick_artwork))
                        }
                    }
                }
            }

            // Metadata fields
            items(fieldSpecs.size, key = { fieldSpecs[it].key }) { idx ->
                val spec = fieldSpecs[idx]
                val isChecked = enabledFields[spec.key] == true
                val currentText = values[spec.key].orEmpty()

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Checkbox(
                        checked = isChecked,
                        onCheckedChange = { enabledFields[spec.key] = it }
                    )
                    OutlinedTextField(
                        value = currentText,
                        onValueChange = { newText ->
                            values[spec.key] = newText
                            enabledFields[spec.key] = true
                        },
                        label = { Text(text = stringResource(spec.labelRes)) },
                        placeholder = if (spec.isMixed && !isChecked) {
                            { Text(text = stringResource(R.string.batch_tag_editor_keep_mixed)) }
                        } else null,
                        singleLine = spec.key != MetadataReader.COMMENT,
                        keyboardOptions = KeyboardOptions(keyboardType = spec.keyboardType),
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        DetailFloatingBottomControls(
            isEmbedded = false,
            selectedCount = 0,
            allSelected = false,
            surfaceColor = MaterialTheme.colorScheme.surface,
            primaryColor = MaterialTheme.colorScheme.primary,
            bottomClearance = 0.dp,
            onNavigateUp = { if (!isSaving) onBack() },
            onClearSelection = {},
            onToggleSelectAll = {},
            onSelectionOverflowClick = {}
        )
    }
}
}

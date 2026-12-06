package com.ttop.audiodeck.ui.component.base

import android.annotation.SuppressLint
import android.graphics.Bitmap
import android.net.Uri
import android.os.Bundle
import android.provider.MediaStore
import androidx.activity.compose.setContent
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.IntentCompat
import coil3.SingletonImageLoader
import coil3.request.CachePolicy
import coil3.request.ImageRequest
import coil3.request.allowHardware
import coil3.request.crossfade
import coil3.toBitmap
import com.ttop.audiodeck.R
import com.ttop.audiodeck.core.sort.sortedByName
import com.ttop.audiodeck.data.local.EditTarget
import com.ttop.audiodeck.extensions.hideSoftKeyboard
import com.ttop.audiodeck.extensions.resources.primaryColor
import com.ttop.audiodeck.extensions.resources.surfaceColor
import com.ttop.audiodeck.extensions.showToast
import com.ttop.audiodeck.ui.component.compose.rememberMediaPlaceholderPainter
import com.ttop.audiodeck.ui.screen.tageditor.TagEditorGenreDialog
import com.ttop.audiodeck.ui.screen.tageditor.TagEditorImageBottomSheet
import com.ttop.audiodeck.ui.screen.tageditor.TagEditorViewModel
import com.ttop.audiodeck.ui.theme.AudioDeckTheme
import org.jaudiotagger.tag.reference.GenreTypes

/**
 * @author Christians M. A. (mardous)
 */
abstract class AbsTagEditorActivity : AbsBaseActivity() {

    protected abstract val viewModel: TagEditorViewModel

    @get:DrawableRes
    protected abstract val placeholderIconRes: Int

    private lateinit var imagePickerLauncher: ActivityResultLauncher<PickVisualMediaRequest>
    private lateinit var writeRequestLauncher: ActivityResultLauncher<IntentSenderRequest>

    protected var artworkBitmap by mutableStateOf<Bitmap?>(null)
        private set

    protected var isSaving by mutableStateOf(false)
        private set

    private var showGenreSelector by mutableStateOf(false)

    private val defaultGenreTitles: List<String> by lazy {
        GenreTypes.getInstanceOf().idToValueMap.values.sortedByName { it }
    }

    protected fun getEditTarget() =
        IntentCompat.getParcelableExtra(intent, EXTRA_TARGET, EditTarget::class.java) ?: EditTarget.Empty

    @SuppressLint("InlinedApi")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        imagePickerLauncher =
            registerForActivityResult(ActivityResultContracts.PickVisualMedia()) { result ->
                if (result != null) {
                    loadImageFromFile(result)
                }
            }
        writeRequestLauncher =
            registerForActivityResult(ActivityResultContracts.StartIntentSenderForResult()) {
                if (it.resultCode == RESULT_OK) {
                    writeTags()
                }
            }

        setContent {
            AudioDeckTheme {
                TagEditorScreen()
            }
        }
    }

    @OptIn(ExperimentalMaterial3Api::class)
    @Composable
    private fun TagEditorScreen() {
        val surfaceColor = Color(surfaceColor())
        val primaryColor = Color(primaryColor())

        Scaffold(
            containerColor = surfaceColor,
            contentWindowInsets = WindowInsets.safeDrawing,
            topBar = {
                TopAppBar(
                    title = {
                        Text(
                            text = title?.toString().orEmpty().ifEmpty {
                                stringResource(R.string.action_tag_editor)
                            },
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    },
                    navigationIcon = {
                        IconButton(
                            onClick = { onBackPressedDispatcher.onBackPressed() },
                            enabled = !isSaving
                        ) {
                            Icon(
                                painter = painterResource(R.drawable.ic_back_24dp),
                                contentDescription = null
                            )
                        }
                    },
                    actions = {
                        TopBarActions(primaryColor = primaryColor)
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = surfaceColor,
                        navigationIconContentColor = primaryColor,
                        titleContentColor = primaryColor,
                        actionIconContentColor = primaryColor
                    )
                )
            },
            floatingActionButton = {
                FloatingActionButton(
                    onClick = { if (!isSaving) save() },
                    containerColor = primaryColor,
                    contentColor = surfaceColor
                ) {
                    if (isSaving) {
                        CircularProgressIndicator(
                            strokeWidth = 2.5.dp,
                            color = surfaceColor,
                            modifier = Modifier.size(24.dp)
                        )
                    } else {
                        Icon(
                            painter = painterResource(R.drawable.ic_save_24dp),
                            contentDescription = stringResource(R.string.action_save)
                        )
                    }
                }
            }
        ) { innerPadding ->
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                val isWideLayout = maxWidth >= 600.dp
                if (isWideLayout) {
                    Row(modifier = Modifier.fillMaxSize()) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .padding(32.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            TagEditorArtwork(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .aspectRatio(1f)
                            )
                        }
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .verticalScroll(rememberScrollState())
                                .imePadding()
                                .padding(start = 16.dp, top = 16.dp, end = 16.dp, bottom = 96.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            EditorFields(primaryColor = primaryColor)
                        }
                    }
                } else {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState())
                            .imePadding()
                            .padding(bottom = 96.dp)
                    ) {
                        TagEditorArtwork(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 48.dp, top = 24.dp, end = 48.dp, bottom = 24.dp)
                                .aspectRatio(1f)
                        )
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            EditorFields(primaryColor = primaryColor)
                        }
                    }
                }
            }
        }

        if (showGenreSelector) {
            TagEditorGenreDialog(
                genres = defaultGenreTitles,
                surfaceColor = surfaceColor,
                primaryColor = primaryColor,
                onSelect = { selected ->
                    showGenreSelector = false
                    onDefaultGenreSelection(selected)
                },
                onDismiss = { showGenreSelector = false }
            )
        }

        ExtraDialogs(surfaceColor = surfaceColor, primaryColor = primaryColor)
    }

    @Composable
    private fun TagEditorArtwork(modifier: Modifier = Modifier) {
        val currentBitmap = artworkBitmap
        val placeholderPainter = rememberMediaPlaceholderPainter(placeholderIconRes)

        Box(
            modifier = modifier
                .clip(CircleShape)
                .clickable(enabled = !isSaving) { selectImage() }
        ) {
            if (currentBitmap != null) {
                Image(
                    bitmap = currentBitmap.asImageBitmap(),
                    contentDescription = stringResource(R.string.update_image),
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                Image(
                    painter = placeholderPainter,
                    contentDescription = stringResource(R.string.update_image),
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }
        }
    }

    @Composable
    protected abstract fun EditorFields(primaryColor: Color)

    @Composable
    protected open fun RowScope.TopBarActions(primaryColor: Color) {}

    @Composable
    protected open fun ExtraDialogs(surfaceColor: Color, primaryColor: Color) {}

    protected open fun onDefaultGenreSelection(genre: String) {}

    protected abstract fun downloadOnlineImage()

    protected abstract fun searchOnlineImage()

    protected abstract fun restoreImage()

    protected fun startImagePicker() {
        imagePickerLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
    }

    protected open fun selectImage() {
        TagEditorImageBottomSheet.show(supportFragmentManager, isArtist = false) { which ->
            when (which) {
                0 -> downloadOnlineImage()
                1 -> startImagePicker()
                2 -> searchOnlineImage()
                3 -> restoreImage()
                4 -> deleteImage()
            }
        }
    }

    protected open fun deleteImage() {
        setImageBitmap(null)
        viewModel.setPictureDeleted(true)
    }

    protected open fun loadImageFromUrl(url: String?) {
        SingletonImageLoader.get(this).enqueue(
            ImageRequest.Builder(this)
                .data(url)
                .allowHardware(false)
                .crossfade(false)
                .target(
                    onError = { setImageBitmap(null) },
                    onSuccess = { result ->
                        val albumArtBitmap = result.toBitmap()
                        setImageBitmap(albumArtBitmap)
                        viewModel.setPictureBitmap(albumArtBitmap)
                    }
                )
                .build()
        )
    }

    protected open fun loadImageFromFile(selectedFileUri: Uri) {
        SingletonImageLoader.get(this).enqueue(
            ImageRequest.Builder(this)
                .data(selectedFileUri)
                .allowHardware(false)
                .crossfade(false)
                .memoryCachePolicy(CachePolicy.READ_ONLY)
                .target(
                    onError = { setImageBitmap(null) },
                    onSuccess = { result ->
                        val albumArtBitmap = result.toBitmap()
                        setImageBitmap(albumArtBitmap)
                        viewModel.setPictureBitmap(albumArtBitmap)
                    }
                )
                .build()
        )
    }

    protected fun setImageBitmap(bitmap: Bitmap?) {
        artworkBitmap = bitmap
    }

    protected open fun save() {
        hideSoftKeyboard()
        val pendingIntent = MediaStore.createWriteRequest(contentResolver, viewModel.uris)
        writeRequestLauncher.launch(IntentSenderRequest.Builder(pendingIntent).build())
    }

    private fun writeTags() {
        viewModel.write(this, propertyMap).observe(this) { result ->
            isSaving = result.isLoading
            if (result.isLoading) {
                showToast(R.string.saving_changes)
            } else {
                if (result.isSuccess) {
                    showToast(R.string.changes_saved_successfully)
                } else {
                    showToast(R.string.could_not_save_some_changes)
                }
            }
        }
    }

    protected abstract val propertyMap: Map<String, String?>

    protected fun selectDefaultGenre() {
        showGenreSelector = true
    }

    companion object {
        const val EXTRA_TARGET = "extra_target"
    }
}

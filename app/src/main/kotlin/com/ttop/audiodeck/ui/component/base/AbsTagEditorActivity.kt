package com.ttop.audiodeck.ui.component.base

import android.annotation.SuppressLint
import android.graphics.Bitmap
import android.net.Uri
import android.os.Bundle
import android.provider.MediaStore
import androidx.activity.compose.setContent
import androidx.lifecycle.lifecycleScope
import com.ttop.audiodeck.data.local.MediaStoreUriResolver
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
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
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.ui.platform.LocalContext
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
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
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SheetValue
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.ttop.audiodeck.extensions.isTablet
import com.ttop.audiodeck.ui.component.compose.ApplyDialogWindowUiEffect
import com.ttop.audiodeck.ui.component.compose.DetailFloatingBottomControls
import com.ttop.audiodeck.ui.component.compose.UiEffectSurface
import com.ttop.audiodeck.ui.component.compose.rememberHostModalBottomSheetProperties
import com.ttop.audiodeck.util.Preferences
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
import com.ttop.audiodeck.ui.theme.SideBTheme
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
    private var libraryGenreTitles by mutableStateOf<List<String>>(emptyList())

    private val defaultGenreTitles: List<String> by lazy {
        GenreTypes.getInstanceOf().idToValueMap.values.sortedByName { it }
    }

    open val hasMusicBrainzAction: Boolean = false
    open fun onMusicBrainzAction() {}

    open val hasDiscogsAction: Boolean = false
    open fun onDiscogsAction() {}

    open val hasDiscogsApiAction: Boolean get() = Preferences.discogsApiEnabled
    open fun onDiscogsApiAction() {}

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

        if (savedInstanceState != null) {
            showGenreSelector = savedInstanceState.getBoolean(STATE_SHOW_GENRE_SELECTOR, false)
        }

        viewModel.loadLibraryGenres().observe(this) { genres ->
            libraryGenreTitles = genres
        }

        setContent {
            SideBTheme {
                TagEditorScreen()
            }
        }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putBoolean(STATE_SHOW_GENRE_SELECTOR, showGenreSelector)
    }

    @Composable
    private fun TagEditorScreen() {
        val surfaceColor = Color(surfaceColor())
        val primaryColor = Color(primaryColor())
        val buttonsOnTop = Preferences.bottomButtonsOnTop
        val effectiveTopPadding = if (buttonsOnTop) 88.dp else 16.dp
        val effectiveBottomPadding = if (buttonsOnTop) 16.dp else 88.dp

        var showMenuBottomSheet by rememberSaveable { mutableStateOf(false) }

        Scaffold(
            containerColor = surfaceColor,
            contentWindowInsets = WindowInsets.safeDrawing
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                BoxWithConstraints(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(top = effectiveTopPadding)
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
                                    .padding(start = 16.dp, top = 16.dp, end = 16.dp, bottom = effectiveBottomPadding),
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
                                .padding(bottom = effectiveBottomPadding)
                        ) {
                            TagEditorArtwork(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = 48.dp, top = 8.dp, end = 48.dp, bottom = 24.dp)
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

                DetailFloatingBottomControls(
                    isEmbedded = false,
                    selectedCount = 0,
                    allSelected = false,
                    surfaceColor = surfaceColor,
                    primaryColor = primaryColor,
                    bottomClearance = 0.dp,
                    onNavigateUp = { if (!isSaving) onBackPressedDispatcher.onBackPressed() },
                    onClearSelection = {},
                    onToggleSelectAll = {},
                    onSelectionOverflowClick = {},
                    onOverflowClick = { showMenuBottomSheet = true },
                    overflowIconRes = R.drawable.ic_more_vert_24dp
                )
            }
        }

        if (showMenuBottomSheet) {
            TagEditorMenuBottomSheet(
                hasMusicBrainzAction = hasMusicBrainzAction,
                hasDiscogsAction = hasDiscogsAction,
                hasDiscogsApiAction = hasDiscogsApiAction,
                isSaving = isSaving,
                surfaceColor = surfaceColor,
                primaryColor = primaryColor,
                onSaveClick = { if (!isSaving) save() },
                onMusicBrainzClick = { onMusicBrainzAction() },
                onDiscogsClick = { onDiscogsAction() },
                onDiscogsApiClick = { onDiscogsApiAction() },
                onDismiss = { showMenuBottomSheet = false }
            )
        }

        if (showGenreSelector) {
            TagEditorGenreDialog(
                genres = defaultGenreTitles,
                libraryGenres = libraryGenreTitles,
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

    @OptIn(ExperimentalMaterial3Api::class)
    @Composable
    private fun TagEditorMenuBottomSheet(
        hasMusicBrainzAction: Boolean,
        hasDiscogsAction: Boolean,
        hasDiscogsApiAction: Boolean,
        isSaving: Boolean,
        surfaceColor: Color,
        primaryColor: Color,
        onSaveClick: () -> Unit,
        onMusicBrainzClick: () -> Unit,
        onDiscogsClick: () -> Unit,
        onDiscogsApiClick: () -> Unit,
        onDismiss: () -> Unit
    ) {
        val context = LocalContext.current
        val bottomCorner = if (context.isTablet()) 0.dp else Preferences.bottomSheetCornerRadius.dp
        val sheetState = rememberBottomSheetState(
            initialValue = SheetValue.Hidden,
            enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded)
        )

        ModalBottomSheet(
            onDismissRequest = onDismiss,
            sheetState = sheetState,
            containerColor = Color.Transparent,
            dragHandle = null,
            tonalElevation = 0.dp,
            properties = rememberHostModalBottomSheetProperties()
        ) {
            ApplyDialogWindowUiEffect()

            UiEffectSurface(
                modifier = Modifier.fillMaxWidth(),
                baseColor = surfaceColor,
                accentColor = primaryColor,
                defaultBorder = BorderStroke(4.dp, primaryColor),
                cornerRadiusHintDp = 28.dp,
                isBottomSheet = true,
                shape = RoundedCornerShape(
                    topStart = 28.dp,
                    topEnd = 28.dp,
                    bottomStart = bottomCorner,
                    bottomEnd = bottomCorner
                )
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 24.dp)
                ) {
                    BottomSheetDefaults.DragHandle(
                        modifier = Modifier.align(Alignment.CenterHorizontally),
                        color = primaryColor
                    )

                    Text(
                        text = stringResource(R.string.menu_label),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = primaryColor,
                        modifier = Modifier
                            .align(Alignment.CenterHorizontally)
                            .padding(bottom = 12.dp)
                    )

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable(enabled = !isSaving) {
                                    onSaveClick()
                                    onDismiss()
                                }
                                .padding(horizontal = 16.dp, vertical = 14.dp)
                        ) {
                            Icon(
                                painter = painterResource(R.drawable.ic_save_24dp),
                                contentDescription = null,
                                tint = primaryColor,
                                modifier = Modifier.size(24.dp)
                            )
                            Spacer(modifier = Modifier.width(16.dp))
                            Text(
                                text = stringResource(R.string.action_save),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = primaryColor
                            )
                        }

                        if (hasMusicBrainzAction) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable(enabled = !isSaving) {
                                        onMusicBrainzClick()
                                        onDismiss()
                                    }
                                    .padding(horizontal = 16.dp, vertical = 14.dp)
                            ) {
                                Icon(
                                    painter = painterResource(R.drawable.ic_auto_awesome_24dp),
                                    contentDescription = null,
                                    tint = primaryColor,
                                    modifier = Modifier.size(24.dp)
                                )
                                Spacer(modifier = Modifier.width(16.dp))
                                Text(
                                    text = stringResource(R.string.action_auto_fill_from_musicbrainz),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = primaryColor
                                )
                            }
                        }

                        if (hasDiscogsApiAction) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable(enabled = !isSaving) {
                                        onDiscogsApiClick()
                                        onDismiss()
                                    }
                                    .padding(horizontal = 16.dp, vertical = 14.dp)
                            ) {
                                Icon(
                                    painter = painterResource(R.drawable.ic_auto_awesome_24dp),
                                    contentDescription = null,
                                    tint = primaryColor,
                                    modifier = Modifier.size(24.dp)
                                )
                                Spacer(modifier = Modifier.width(16.dp))
                                Text(
                                    text = stringResource(R.string.action_auto_fill_from_discogs),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = primaryColor
                                )
                            }
                        }

                        if (hasDiscogsAction) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable {
                                        onDiscogsClick()
                                        onDismiss()
                                    }
                                    .padding(horizontal = 16.dp, vertical = 14.dp)
                            ) {
                                Icon(
                                    painter = painterResource(R.drawable.ic_open_in_new_24dp),
                                    contentDescription = null,
                                    tint = primaryColor,
                                    modifier = Modifier.size(24.dp)
                                )
                                Spacer(modifier = Modifier.width(16.dp))
                                Text(
                                    text = stringResource(R.string.search_discogs),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = primaryColor
                                )
                            }
                        }
                    }
                }
            }
        }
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
        lifecycleScope.launch {
            val mediaStoreUris = withContext(Dispatchers.IO) {
                MediaStoreUriResolver.collectUrisNeedingWritePermission(
                    this@AbsTagEditorActivity,
                    viewModel.contents
                )
            }
            if (mediaStoreUris.isEmpty()) {
                writeTags()
            } else {
                runCatching {
                    val pendingIntent = MediaStore.createWriteRequest(contentResolver, mediaStoreUris)
                    writeRequestLauncher.launch(IntentSenderRequest.Builder(pendingIntent).build())
                }.onFailure {
                    showToast(R.string.could_not_save_some_changes)
                }
            }
        }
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
        private const val STATE_SHOW_GENRE_SELECTOR = "state_show_genre_selector"
    }
}

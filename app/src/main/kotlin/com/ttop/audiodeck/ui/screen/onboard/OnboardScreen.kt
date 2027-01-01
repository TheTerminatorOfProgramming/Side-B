/*
 * Copyright (c) 2026 Christians Martínez Alvarado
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

package com.ttop.audiodeck.ui.screen.onboard

import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.provider.MediaStore
import androidx.activity.compose.BackHandler
import androidx.activity.compose.LocalActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.plus
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonColors
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.ListItemShapes
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedListItem
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.ToggleButtonDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.core.content.edit
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.preference.PreferenceManager
import com.ttop.audiodeck.BuildConfig
import com.ttop.audiodeck.R
import com.ttop.audiodeck.core.model.theme.AppExperienceMode
import com.ttop.audiodeck.data.local.library.CustomLibraryScanner
import com.ttop.audiodeck.data.local.library.LibraryIdGenerator
import com.ttop.audiodeck.extensions.MIME_TYPE_APPLICATION
import com.ttop.audiodeck.extensions.getNearbyDevicesPermissions
import com.ttop.audiodeck.extensions.getNotificationsPermission
import com.ttop.audiodeck.extensions.getRequiredOnboardPermissions
import com.ttop.audiodeck.extensions.getStoragePermissions
import com.ttop.audiodeck.extensions.isDeviceFoldable
import com.ttop.audiodeck.extensions.isLandscape
import com.ttop.audiodeck.extensions.isTablet
import com.ttop.audiodeck.extensions.observeKeyAsState
import com.ttop.audiodeck.extensions.openAppDetailsSettings
import com.ttop.audiodeck.extensions.resources.primaryColor
import com.ttop.audiodeck.extensions.resources.surfaceColor
import com.ttop.audiodeck.extensions.showToast
import androidx.fragment.app.FragmentActivity
import com.ttop.audiodeck.ui.component.compose.ButtonGroup
import com.ttop.audiodeck.ui.component.compose.ObserveAsEvent
import com.ttop.audiodeck.ui.component.preferences.dialog.DiscogsTokenDialogFragment
import com.ttop.audiodeck.ui.dialogs.library.LibrarySubfolderExcludeDialog
import com.ttop.audiodeck.ui.screen.whatsnew.WhatsNewChangelog
import com.ttop.audiodeck.ui.screen.whatsnew.whatsNewChangelogItems
import com.ttop.audiodeck.util.BOTTOM_BUTTONS_ON_TOP
import com.ttop.audiodeck.util.DISCOGS_API_ENABLED
import com.ttop.audiodeck.util.DISCOGS_API_KEY
import com.ttop.audiodeck.util.EXPERIENCE_MODE
import com.ttop.audiodeck.util.GENERAL_THEME
import com.ttop.audiodeck.util.GeneralTheme
import com.ttop.audiodeck.util.HIDE_NAV_LABELS
import com.ttop.audiodeck.util.IGNORE_ARTICLES_WHEN_SORTING
import com.ttop.audiodeck.util.LIBRARY_CATEGORIES
import com.ttop.audiodeck.util.Preferences
import com.ttop.audiodeck.util.USE_CUSTOM_FONT
import kotlinx.coroutines.launch
import org.koin.androidx.compose.koinViewModel
import org.koin.compose.koinInject

private const val PLACEHOLDER = "%s"

enum class OnboardStep {
    WELCOME,
    WHATS_NEW,
    PERMISSIONS,
    MUSIC_FOLDERS,
    EXPERIENCE,
    CONTROLS,
    CONFIGURATION
}

internal fun resolveOnboardSteps(
    isPermissionRequest: Boolean,
    isRerun: Boolean,
    hasAllRequiredPermissions: Boolean,
    hasAccessibleMusicFolders: Boolean = hasAllRequiredPermissions,
): List<OnboardStep> {
    if (isPermissionRequest) {
        return buildList {
            if (!hasAllRequiredPermissions) {
                add(OnboardStep.PERMISSIONS)
            }
            if (!hasAccessibleMusicFolders) {
                add(OnboardStep.MUSIC_FOLDERS)
            }
            if (isEmpty()) {
                add(OnboardStep.PERMISSIONS)
            }
        }
    }
    if (!isRerun) {
        return OnboardStep.entries
    }
    return buildList {
        add(OnboardStep.WELCOME)
        add(OnboardStep.WHATS_NEW)
        if (!hasAllRequiredPermissions) {
            add(OnboardStep.PERMISSIONS)
        }
        if (!hasAccessibleMusicFolders) {
            add(OnboardStep.MUSIC_FOLDERS)
        }
        add(OnboardStep.EXPERIENCE)
        add(OnboardStep.CONTROLS)
    }
}

internal fun nextOnboardStep(
    availableSteps: List<OnboardStep>,
    currentStep: OnboardStep
): OnboardStep? {
    val index = availableSteps.indexOf(currentStep)
    return if (index in 0 until availableSteps.lastIndex) availableSteps[index + 1] else null
}

internal fun previousOnboardStep(
    availableSteps: List<OnboardStep>,
    currentStep: OnboardStep
): OnboardStep? {
    val index = availableSteps.indexOf(currentStep)
    return if (index > 0) availableSteps[index - 1] else null
}

@Composable
fun OnboardScreen(
    onFinish: () -> Unit,
    onBackToExit: () -> Unit,
    onRestartRequired: () -> Unit,
    modifier: Modifier = Modifier,
    isFirstLaunch: Boolean = true,
    availableSteps: List<OnboardStep> = OnboardStep.entries
) {
    check(availableSteps.isNotEmpty()) { "OnboardScreen needs at least one step" }
    var currentStep by rememberSaveable { mutableStateOf(availableSteps.first()) }
    val activeStep = if (currentStep in availableSteps) currentStep else availableSteps.first()
    val canGoBack = previousOnboardStep(availableSteps, activeStep) != null

    val hapticFeedback = LocalHapticFeedback.current

    fun goNext() {
        val next = nextOnboardStep(availableSteps, activeStep)
        if (next != null) {
            currentStep = next
        } else {
            onFinish()
        }
    }

    fun goBack() {
        val prev = previousOnboardStep(availableSteps, activeStep)
        if (prev != null) {
            currentStep = prev
        } else {
            onBackToExit()
        }
    }

    BackHandler {
        goBack()
    }

    Surface(
        modifier = modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.surface
    ) {
        Box(modifier = Modifier.fillMaxSize()) {

            AnimatedContent(
                targetState = activeStep,
                transitionSpec = {
                    if (targetState.ordinal > initialState.ordinal) {
                        (slideInHorizontally { width -> width } + fadeIn(tween(400)))
                            .togetherWith(slideOutHorizontally { width -> -width } + fadeOut(
                                tween(
                                    400
                                )
                            ))
                    } else {
                        (slideInHorizontally { width -> -width } + fadeIn(tween(400)))
                            .togetherWith(slideOutHorizontally { width -> width } + fadeOut(
                                tween(
                                    400
                                )
                            ))
                    }
                },
                label = "welcome_step_transition",
                modifier = Modifier.fillMaxSize()
            ) { step ->
                when (step) {
                    OnboardStep.WELCOME -> {
                        WelcomeStepContent(
                            onNextClick = {
                                hapticFeedback.performHapticFeedback(
                                    HapticFeedbackType.LongPress
                                )
                                goNext()
                            }
                        )
                    }

                    OnboardStep.WHATS_NEW -> {
                        WhatsNewStepContent(
                            canGoBack = canGoBack,
                            onNextClick = {
                                hapticFeedback.performHapticFeedback(
                                    HapticFeedbackType.LongPress
                                )
                                goNext()
                            },
                            onBackClick = { goBack() }
                        )
                    }

                    OnboardStep.PERMISSIONS -> {
                        PermissionsStepContent(
                            canGoBack = canGoBack,
                            onNextClick = {
                                hapticFeedback.performHapticFeedback(
                                    HapticFeedbackType.LongPress
                                )
                                goNext()
                            },
                            onBackClick = { goBack() }
                        )
                    }

                    OnboardStep.MUSIC_FOLDERS -> {
                        MusicFoldersStepContent(
                            canGoBack = canGoBack,
                            onNextClick = {
                                hapticFeedback.performHapticFeedback(
                                    HapticFeedbackType.LongPress
                                )
                                goNext()
                            },
                            onBackClick = { goBack() }
                        )
                    }

                    OnboardStep.EXPERIENCE -> {
                        ExperienceStepContent(
                            canGoBack = canGoBack,
                            onNextClick = {
                                hapticFeedback.performHapticFeedback(
                                    HapticFeedbackType.LongPress
                                )
                                goNext()
                            },
                            onBackClick = { goBack() }
                        )
                    }

                    OnboardStep.CONTROLS -> {
                        ControlsStepContent(
                            canGoBack = canGoBack,
                            onNextClick = {
                                hapticFeedback.performHapticFeedback(
                                    HapticFeedbackType.LongPress
                                )
                                goNext()
                            },
                            onBackClick = { goBack() }
                        )
                    }

                    OnboardStep.CONFIGURATION -> {
                        ConfigurationStepContent(
                            canGoBack = canGoBack,
                            onFinish = { goNext() },
                            onBackClick = {
                                hapticFeedback.performHapticFeedback(
                                    HapticFeedbackType.LongPress
                                )
                                goBack()
                            },
                            onRestartRequired = onRestartRequired,
                            isFirstLaunch = isFirstLaunch
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun WhatsNewStepContent(
    canGoBack: Boolean,
    onNextClick: () -> Unit,
    onBackClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    var showPreviousVersions by rememberSaveable { mutableStateOf(false) }

    OnboardSurface(
        onBackClick = onBackClick,
        onContinueClick = onNextClick,
        canGoBack = canGoBack,
        title = stringResource(R.string.whats_new_title),
        description = stringResource(R.string.whats_new_description, BuildConfig.VERSION_NAME),
        modifier = modifier
    ) {
        whatsNewChangelogItems(
            releases = WhatsNewChangelog.releases,
            showPreviousVersions = showPreviousVersions,
            onTogglePreviousVersions = { showPreviousVersions = !showPreviousVersions }
        )
    }
}

@Composable
private fun WelcomeStepContent(
    onNextClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val animState = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        animState.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 800, easing = FastOutSlowInEasing)
        )
    }

    val progress = { animState.value }
    val isLandscape = LocalConfiguration.current.isLandscape

    val startButton: @Composable () -> Unit = {
        OnboardNavButton(
            onClick = onNextClick,
            iconRes = R.drawable.ic_arrow_forward_24dp,
            contentDescription = stringResource(R.string.get_started),
            modifier = Modifier.graphicsLayer {
                alpha = (progress() * 2f - 0.8f).coerceIn(0f, 1f)
                val offset = (1f - progress()) * 60f
                if (isLandscape) translationX = offset else translationY = offset
            }
        )
    }

    if (isLandscape) {
        Row(
            modifier = modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .padding(horizontal = 24.dp, vertical = 16.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            WelcomeAppContent(progress = progress, modifier = Modifier.weight(1f))
            startButton()
        }
    } else {
        Column(
            modifier = modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .padding(top = 32.dp, bottom = 16.dp)
                .padding(horizontal = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            WelcomeAppContent(progress = progress, modifier = Modifier.weight(1f))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End
            ) {
                startButton()
            }
        }
    }
}

@Composable
private fun WelcomeAppContent(
    progress: () -> Float,
    modifier: Modifier = Modifier
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.Center
    ) {
        Surface(
            shape = RoundedCornerShape(32.dp),
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier
                .size(100.dp)
                .graphicsLayer {
                    alpha = progress().coerceIn(0f, 1f)
                    scaleX = 0.6f + (0.4f * progress())
                    scaleY = 0.6f + (0.4f * progress())
                }
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier.fillMaxSize()
            ) {
                Icon(
                    painter = painterResource(R.drawable.icon_web),
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.surface,
                    modifier = Modifier.size(54.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(36.dp))

        val appName = stringResource(R.string.app_name_short)
        val parts = stringResource(R.string.welcome_to_x).split(PLACEHOLDER, limit = 2)
        val beforeName = parts[0].trim()
        val afterName = parts.getOrElse(1) { "" }.trim()

        if (beforeName.isNotEmpty()) {
            Text(
                text = beforeName,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.primary,
                textAlign = TextAlign.Center,
                modifier = Modifier.graphicsLayer {
                    alpha = (progress() * 1.3f - 0.2f).coerceIn(0f, 1f)
                    translationY = (1f - progress()) * 30f
                }
            )

            Spacer(modifier = Modifier.height(6.dp))
        }

        Text(
            text = appName,
            style = MaterialTheme.typography.displayMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary,
            textAlign = TextAlign.Center,
            modifier = Modifier.graphicsLayer {
                alpha = (progress() * 1.5f - 0.3f).coerceIn(0f, 1f)
                translationY = (1f - progress()) * 40f
            }
        )

        if (afterName.isNotEmpty()) {
            Spacer(modifier = Modifier.height(6.dp))

            Text(
                text = afterName,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.primary,
                textAlign = TextAlign.Center,
                modifier = Modifier.graphicsLayer {
                    alpha = (progress() * 1.5f - 0.3f).coerceIn(0f, 1f)
                    translationY = (1f - progress()) * 40f
                }
            )
        }

        Spacer(modifier = Modifier.height(16.dp))

        Text(
            text = stringResource(R.string.app_description),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.primary,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .padding(horizontal = 16.dp)
                .graphicsLayer {
                    alpha = (progress() * 1.8f - 0.5f).coerceIn(0f, 1f)
                    translationY = (1f - progress()) * 50f
                }
        )
    }
}

@Composable
private fun PermissionsStepContent(
    canGoBack: Boolean,
    onNextClick: () -> Unit,
    onBackClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val hapticFeedback = LocalHapticFeedback.current
    val context = LocalContext.current

    val storageItem = permissionItem(
        permissions = getStoragePermissions().toList(),
        title = R.string.permission_external_storage_title,
        description = R.string.permission_external_storage_description,
        icon = R.drawable.ic_library_music_24dp
    )

    val bluetoothItem = permissionItem(
        permissions = getNearbyDevicesPermissions().toList(),
        title = R.string.permission_bluetooth_title,
        description = R.string.permission_bluetooth_description,
        icon = R.drawable.ic_bluetooth_connected_24dp
    )

    val notificationItem = permissionItem(
        permissions = getNotificationsPermission().toList(),
        title = R.string.permission_notifications_title,
        description = R.string.permission_notifications_summary,
        icon = R.drawable.ic_notifications_24dp
    )

    val permissionItems = listOfNotNull(
        storageItem,
        bluetoothItem,
        notificationItem
    )

    val nonOptionalPermissions = remember {
        getRequiredOnboardPermissions()
    }
    val nonOptionalPermissionsState = rememberMultiplePermissionsState(nonOptionalPermissions)

    OnboardSurface(
        onBackClick = onBackClick,
        onContinueClick = onNextClick,
        canGoBack = canGoBack,
        canGoForward = permissionItems.all { it.isGranted },
        title = stringResource(R.string.permissions_needed),
        description = stringResource(R.string.permissions_subtitle),
        modifier = modifier
    ) {
        if (!nonOptionalPermissionsState.allPermissionsGranted) {
            item {
                Button(
                    onClick = {
                        hapticFeedback.performHapticFeedback(HapticFeedbackType.LongPress)
                        nonOptionalPermissions.forEach { Preferences.requestedPermissions += it }
                        nonOptionalPermissionsState.launchMultiplePermissionRequest()
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 8.dp),
                    colors = ButtonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.surface,
                        disabledContainerColor = MaterialTheme.colorScheme.primary.copy(0.5f),
                        disabledContentColor = MaterialTheme.colorScheme.surface.copy(0.5f)
                    ),
                    shape = RoundedCornerShape(18.dp),
                    contentPadding = PaddingValues(vertical = 12.dp)
                ) {
                    Text(
                        text = stringResource(R.string.grant_all_permissions),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        itemsIndexed(permissionItems) { index, item ->
            val onAction = {
                hapticFeedback.performHapticFeedback(HapticFeedbackType.LongPress)
                if (item.isDeniedForever) context.openAppDetailsSettings() else item.onRequest()
            }
            OnboardPreference(
                title = stringResource(item.title),
                summary = stringResource(item.description),
                shapes = ListItemDefaults.segmentedShapes(index, permissionItems.size),
                onClick = if (item.isGranted) null else onAction,
                leadingIcon = painterResource(item.icon),
                leadingIconTint = MaterialTheme.colorScheme.surface,
                trailingContent = {
                    if (item.isGranted) {
                        GrantedBadge()
                    } else {
                        Button(
                            onClick = onAction,
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                            colors = ButtonColors(
                                containerColor = MaterialTheme.colorScheme.surface,
                                contentColor = MaterialTheme.colorScheme.primary,
                                disabledContainerColor = MaterialTheme.colorScheme.surface.copy(0.5f),
                                disabledContentColor = MaterialTheme.colorScheme.primary.copy(0.5f)
                            ),
                            shape = RoundedCornerShape(18.dp)
                        ) {
                            Text(
                                text = if (item.isDeniedForever) {
                                    stringResource(R.string.settings_title)
                                } else {
                                    stringResource(R.string.grant_access_action)
                                        .replaceFirst(' ', '\n')
                                },
                                style = MaterialTheme.typography.labelLarge,
                                textAlign = TextAlign.Center,
                                maxLines = 2
                            )
                        }
                    }
                }
            )
        }
    }
}

@Composable
private fun MusicFoldersStepContent(
    canGoBack: Boolean,
    onNextClick: () -> Unit,
    onBackClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val hapticFeedback = LocalHapticFeedback.current
    val activity = LocalActivity.current as? FragmentActivity
    val coroutineScope = rememberCoroutineScope()
    val libraryScanner: CustomLibraryScanner = koinInject()
    val selectedFolders by libraryScanner.getFoldersFlow().collectAsStateWithLifecycle(initialValue = emptyList())
    val excludedFolders by libraryScanner.getExcludedFoldersFlow().collectAsStateWithLifecycle(initialValue = emptyList())
    val scanState by libraryScanner.scanState.collectAsStateWithLifecycle()

    val storagePermissionsState = rememberMultiplePermissionsState(
        remember { getStoragePermissions().toList() }
    )
    val hasStoragePermission = storagePermissionsState.allPermissionsGranted

    val folderPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree()
    ) { treeUri ->
        if (treeUri != null) {
            coroutineScope.launch {
                libraryScanner.addFolder(treeUri)
            }
        }
    }

    LaunchedEffect(Unit) {
        libraryScanner.ensureDefaultMusicFolder()
    }

    val hasDirectFileFolder = selectedFolders.any { CustomLibraryScanner.isDirectFileFolderUri(it.treeUri) }
    val hasSafFolder = selectedFolders.any { !CustomLibraryScanner.isDirectFileFolderUri(it.treeUri) }
    val hasMusicFolders = selectedFolders.isNotEmpty()
    val hasAccessibleMusicFolder = (hasDirectFileFolder && hasStoragePermission) || hasSafFolder
    val musicFoldersGroupCount = 1 + selectedFolders.size

    val musicFoldersSummary = when {
        scanState.isScanning && scanState.totalDiscovered > 0 -> {
            stringResource(
                R.string.scanning_library_progress,
                scanState.scannedCount,
                scanState.totalDiscovered
            )
        }
        else -> stringResource(R.string.choose_library_folders_summary)
    }

    OnboardSurface(
        onBackClick = onBackClick,
        onContinueClick = {
            if (hasAccessibleMusicFolder &&
                !scanState.isScanning &&
                scanState.lastScanCompletedAt == 0L
            ) {
                libraryScanner.triggerDebouncedIncrementalScan(minIntervalMs = 0L)
            }
            onNextClick()
        },
        canGoBack = canGoBack,
        canGoForward = hasAccessibleMusicFolder,
        title = stringResource(R.string.onboard_music_folders_title),
        description = stringResource(R.string.onboard_music_folders_description),
        modifier = modifier
    ) {
        item(key = "saf_music_folders") {
            val canAddFolder = !scanState.isScanning
            val onPickFolder = {
                hapticFeedback.performHapticFeedback(HapticFeedbackType.LongPress)
                folderPickerLauncher.launch(null)
            }
            OnboardPreference(
                title = stringResource(R.string.permission_music_folders_title),
                summary = musicFoldersSummary,
                shapes = ListItemDefaults.segmentedShapes(0, musicFoldersGroupCount),
                onClick = if (canAddFolder) onPickFolder else null,
                leadingIcon = painterResource(R.drawable.ic_folder_24dp),
                leadingIconTint = MaterialTheme.colorScheme.surface,
                trailingContent = {
                    Button(
                        onClick = onPickFolder,
                        enabled = canAddFolder,
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                        colors = ButtonColors(
                            containerColor = MaterialTheme.colorScheme.surface,
                            contentColor = MaterialTheme.colorScheme.primary,
                            disabledContainerColor = MaterialTheme.colorScheme.surface.copy(0.5f),
                            disabledContentColor = MaterialTheme.colorScheme.primary.copy(0.5f)
                        ),
                        shape = RoundedCornerShape(18.dp)
                    ) {
                        Text(
                            text = stringResource(
                                if (hasMusicFolders) R.string.add_folder_action else R.string.choose_folder_action
                            ),
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }
            )
        }

        itemsIndexed(
            items = selectedFolders,
            key = { _, folder -> "selected_folder_${folder.treeUri}" }
        ) { index, folder ->
            val canRemoveFolder = !scanState.isScanning
            OnboardPreference(
                title = folder.displayName,
                summary = folder.displayPath,
                shapes = ListItemDefaults.segmentedShapes(index + 1, musicFoldersGroupCount),
                leadingIcon = painterResource(R.drawable.ic_folder_24dp),
                leadingIconTint = MaterialTheme.colorScheme.surface,
                trailingContent = {
                    IconButton(
                        onClick = {
                            hapticFeedback.performHapticFeedback(HapticFeedbackType.LongPress)
                            coroutineScope.launch {
                                libraryScanner.removeFolder(folder.treeUri)
                            }
                        },
                        enabled = canRemoveFolder
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.ic_close_24dp),
                            contentDescription = stringResource(R.string.remove_action),
                            tint = if (canRemoveFolder) {
                                MaterialTheme.colorScheme.surface
                            } else {
                                MaterialTheme.colorScheme.surface.copy(alpha = 0.5f)
                            }
                        )
                    }
                }
            )
        }

        if (hasMusicFolders) {
            item(key = "exclude_subfolders_spacer") {
                Spacer(modifier = Modifier.height(8.dp))
            }

            item(key = "exclude_subfolders") {
                val canExcludeSubfolders = hasAccessibleMusicFolder && !scanState.isScanning
                val excludedSummary = if (excludedFolders.isNotEmpty()) {
                    excludedFolders.joinToString(", ") {
                        LibraryIdGenerator.resolveDisplayNameFromVirtualPath(it)
                    }
                } else {
                    stringResource(R.string.excluded_folders_empty_hint)
                }
                val onExcludeSubfolder = {
                    hapticFeedback.performHapticFeedback(HapticFeedbackType.LongPress)
                    activity?.supportFragmentManager?.let { fm ->
                        if (fm.findFragmentByTag("ONBOARD_EXCLUDE_SUBFOLDER_DIALOG") == null) {
                            LibrarySubfolderExcludeDialog
                                .newInstance(selectedFolders.singleOrNull()?.treeUri)
                                .show(fm, "ONBOARD_EXCLUDE_SUBFOLDER_DIALOG")
                        }
                    }
                    Unit
                }
                OnboardPreference(
                    title = stringResource(R.string.exclude_subfolders_title),
                    summary = excludedSummary,
                    shapes = ListItemDefaults.segmentedShapes(0, 1),
                    onClick = if (canExcludeSubfolders) onExcludeSubfolder else null,
                    leadingIcon = painterResource(R.drawable.ic_folder_off_24dp),
                    leadingIconTint = MaterialTheme.colorScheme.surface,
                    trailingContent = {
                        Button(
                            onClick = onExcludeSubfolder,
                            enabled = canExcludeSubfolders,
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                            colors = ButtonColors(
                                containerColor = MaterialTheme.colorScheme.surface,
                                contentColor = MaterialTheme.colorScheme.primary,
                                disabledContainerColor = MaterialTheme.colorScheme.surface.copy(0.5f),
                                disabledContentColor = MaterialTheme.colorScheme.primary.copy(0.5f)
                            ),
                            shape = RoundedCornerShape(18.dp)
                        ) {
                            Text(
                                text = stringResource(R.string.exclude_action),
                                style = MaterialTheme.typography.labelLarge
                            )
                        }
                    }
                )
            }
        }
    }
}

@Composable
private fun GrantedBadge() {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        contentColor = MaterialTheme.colorScheme.primary
    ) {
        Text(
            text = stringResource(R.string.granted),
            style = MaterialTheme.typography.labelMedium,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
        )
    }
}

private data class GuideItem(
    @param:StringRes val titleRes: Int,
    @param:StringRes val descRes: Int,
    @param:DrawableRes val iconRes: Int,
)

private data class GuideSection(
    @param:StringRes val headerRes: Int,
    val items: List<GuideItem>,
)

@Composable
private fun ExperienceStepContent(
    canGoBack: Boolean,
    onNextClick: () -> Unit,
    onBackClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val hapticFeedback = LocalHapticFeedback.current
    val preferences = remember { PreferenceManager.getDefaultSharedPreferences(context) }
    val selectedModeRaw by preferences.observeKeyAsState(
        EXPERIENCE_MODE,
        AppExperienceMode.Full.prefValue
    )
    val selectedMode = remember(selectedModeRaw) {
        AppExperienceMode.fromPrefValue(selectedModeRaw)
    }

    val selectMode: (AppExperienceMode) -> Unit = { mode ->
        if (selectedMode != mode) {
            hapticFeedback.performHapticFeedback(HapticFeedbackType.LongPress)
            preferences.edit { putString(EXPERIENCE_MODE, mode.prefValue) }
        }
    }

    OnboardSurface(
        onBackClick = onBackClick,
        onContinueClick = onNextClick,
        canGoBack = canGoBack,
        title = stringResource(R.string.onboard_experience_title),
        description = stringResource(R.string.onboard_experience_description),
        modifier = modifier
    ) {
        item(key = "experience_limited") {
            ExperienceOptionCard(
                title = stringResource(R.string.experience_mode_limited_title),
                badge = stringResource(R.string.experience_mode_limited_badge),
                summary = stringResource(R.string.experience_mode_limited_summary),
                bullets = listOf(
                    stringResource(R.string.experience_mode_limited_bullet_1),
                    stringResource(R.string.experience_mode_limited_bullet_2),
                    stringResource(R.string.experience_mode_limited_bullet_3)
                ),
                iconRes = R.drawable.ic_music_note_24dp,
                isSelected = selectedMode == AppExperienceMode.Limited,
                onClick = { selectMode(AppExperienceMode.Limited) }
            )
        }

        item(key = "experience_spacer") {
            Spacer(modifier = Modifier.height(12.dp))
        }

        item(key = "experience_full") {
            ExperienceOptionCard(
                title = stringResource(R.string.experience_mode_full_title),
                badge = stringResource(R.string.experience_mode_full_badge),
                summary = stringResource(R.string.experience_mode_full_summary),
                bullets = listOf(
                    stringResource(R.string.experience_mode_full_bullet_1),
                    stringResource(R.string.experience_mode_full_bullet_2),
                    stringResource(R.string.experience_mode_full_bullet_3)
                ),
                iconRes = R.drawable.ic_auto_awesome_24dp,
                isSelected = selectedMode == AppExperienceMode.Full,
                onClick = { selectMode(AppExperienceMode.Full) }
            )
        }
    }
}

@Composable
private fun ExperienceOptionCard(
    title: String,
    badge: String,
    summary: String,
    bullets: List<String>,
    @DrawableRes iconRes: Int,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val containerColor = if (isSelected) {
        MaterialTheme.colorScheme.primary
    } else {
        MaterialTheme.colorScheme.surface
    }
    val contentColor = if (isSelected) {
        MaterialTheme.colorScheme.surface
    } else {
        MaterialTheme.colorScheme.primary
    }
    val badgeBg = contentColor.copy(alpha = 0.16f)

    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(24.dp),
        color = containerColor,
        contentColor = contentColor,
        border = BorderStroke(2.dp, MaterialTheme.colorScheme.primary),
        modifier = modifier
            .fillMaxWidth()
            .semantics {
                role = Role.RadioButton
                selected = isSelected
            }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Surface(
                    shape = CircleShape,
                    color = badgeBg,
                    modifier = Modifier.size(40.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            painter = painterResource(iconRes),
                            contentDescription = null,
                            tint = contentColor,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = contentColor
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = badgeBg
                    ) {
                        Text(
                            text = badge,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = contentColor,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                        )
                    }
                }

                Surface(
                    shape = CircleShape,
                    color = if (isSelected) contentColor else Color.Transparent,
                    border = BorderStroke(2.dp, contentColor),
                    modifier = Modifier.size(26.dp)
                ) {
                    if (isSelected) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                painter = painterResource(R.drawable.ic_check_24dp),
                                contentDescription = null,
                                tint = containerColor,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }

            Text(
                text = summary,
                style = MaterialTheme.typography.bodyMedium,
                color = contentColor
            )

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                bullets.forEach { bullet ->
                    Row(
                        verticalAlignment = Alignment.Top,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "•",
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Bold,
                            color = contentColor
                        )
                        Text(
                            text = bullet,
                            style = MaterialTheme.typography.bodySmall,
                            color = contentColor.copy(alpha = 0.9f)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ControlsStepContent(
    canGoBack: Boolean,
    onNextClick: () -> Unit,
    onBackClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val preferences = remember { PreferenceManager.getDefaultSharedPreferences(context) }
    val experienceModeRaw by preferences.observeKeyAsState(
        EXPERIENCE_MODE,
        AppExperienceMode.Full.prefValue
    )
    val isLimitedExperience = remember(experienceModeRaw) {
        AppExperienceMode.fromPrefValue(experienceModeRaw).isLimited
    }
    val isLargeScreen = isTablet() || isDeviceFoldable()
    val sections = remember(isLargeScreen, isLimitedExperience) {
        if (isLimitedExperience) {
            listOf(
                GuideSection(
                    headerRes = R.string.guide_section_playback,
                    items = listOf(
                        GuideItem(
                            R.string.guide_item_miniplayer_title,
                            R.string.guide_item_miniplayer_desc,
                            R.drawable.ic_music_note_24dp
                        ),
                        GuideItem(
                            R.string.guide_item_queue_limited_title,
                            R.string.guide_item_queue_limited_desc,
                            R.drawable.ic_queue_music_24dp
                        ),
                        GuideItem(
                            R.string.guide_item_lyrics_limited_title,
                            R.string.guide_item_lyrics_limited_desc,
                            R.drawable.ic_lyrics_outline_24dp
                        )
                    )
                ),
                GuideSection(
                    headerRes = R.string.guide_section_library,
                    items = listOf(
                        GuideItem(
                            R.string.guide_item_music_folders_limited_title,
                            R.string.guide_item_music_folders_limited_desc,
                            R.drawable.ic_folder_24dp
                        ),
                        GuideItem(
                            R.string.guide_item_floating_nav_limited_title,
                            R.string.guide_item_floating_nav_limited_desc,
                            R.drawable.ic_sort_by_az_24dp
                        ),
                        GuideItem(
                            R.string.guide_item_search_title,
                            R.string.guide_item_search_desc,
                            R.drawable.ic_search_24dp
                        )
                    )
                )
            )
        } else buildList {
            add(
                GuideSection(
                    headerRes = R.string.guide_section_playback,
                    items = listOf(
                        GuideItem(
                            R.string.guide_item_miniplayer_title,
                            R.string.guide_item_miniplayer_desc,
                            R.drawable.ic_music_note_24dp
                        ),
                        GuideItem(
                            R.string.guide_item_queue_title,
                            R.string.guide_item_queue_desc,
                            R.drawable.ic_queue_music_24dp
                        ),
                        GuideItem(
                            R.string.guide_item_waveform_seekbar_title,
                            R.string.guide_item_waveform_seekbar_desc,
                            R.drawable.ic_squiggly_seekbar_24dp
                        ),
                        GuideItem(
                            R.string.guide_item_lyrics_gesture_title,
                            R.string.guide_item_lyrics_gesture_desc,
                            R.drawable.ic_lyrics_outline_24dp
                        ),
                        GuideItem(
                            R.string.guide_item_playback_tools_title,
                            R.string.guide_item_playback_tools_desc,
                            R.drawable.ic_timer_24dp
                        ),
                    )
                )
            )
            add(
                GuideSection(
                    headerRes = R.string.guide_section_library,
                    items = listOf(
                        GuideItem(
                            R.string.guide_item_music_folders_title,
                            R.string.guide_item_music_folders_desc,
                            R.drawable.ic_folder_24dp
                        ),
                        GuideItem(
                            R.string.guide_item_floating_nav_alphabet_title,
                            R.string.guide_item_floating_nav_alphabet_desc,
                            R.drawable.ic_sort_by_az_24dp
                        ),
                        GuideItem(
                            R.string.guide_item_smart_playlists_title,
                            R.string.guide_item_smart_playlists_desc,
                            R.drawable.ic_auto_awesome_24dp
                        ),
                        GuideItem(
                            R.string.guide_item_tag_editors_title,
                            R.string.guide_item_tag_editors_desc,
                            R.drawable.ic_edit_24dp
                        ),
                    )
                )
            )
            add(
                GuideSection(
                    headerRes = R.string.guide_section_personalization,
                    items = listOf(
                        GuideItem(
                            R.string.guide_item_player_styles_title,
                            R.string.guide_item_player_styles_desc,
                            R.drawable.ic_rounded_corner_24dp
                        ),
                        GuideItem(
                            R.string.guide_item_custom_colors_title,
                            R.string.guide_item_custom_colors_desc,
                            R.drawable.ic_palette_24dp
                        ),
                        GuideItem(
                            R.string.guide_item_device_eq_title,
                            R.string.guide_item_device_eq_desc,
                            R.drawable.ic_equalizer_24dp
                        ),
                        GuideItem(
                            R.string.guide_item_bit_perfect_title,
                            R.string.guide_item_bit_perfect_desc,
                            R.drawable.ic_usb_24dp
                        ),
                    )
                )
            )
            add(
                GuideSection(
                    headerRes = R.string.guide_section_experimental,
                    items = listOf(
                        GuideItem(
                            R.string.guide_item_ui_effects_title,
                            R.string.guide_item_ui_effects_desc,
                            R.drawable.ic_auto_awesome_24dp
                        ),
                        GuideItem(
                            R.string.guide_item_music_video_title,
                            R.string.guide_item_music_video_desc,
                            R.drawable.ic_music_video_24dp
                        ),
                        GuideItem(
                            R.string.guide_item_song_trivia_title,
                            R.string.guide_item_song_trivia_desc,
                            R.drawable.ic_lightbulb_24dp
                        ),
                    )
                )
            )
            add(
                GuideSection(
                    headerRes = R.string.guide_section_system,
                    items = buildList {
                        add(
                            GuideItem(
                                R.string.guide_item_dashboard_title,
                                R.string.guide_item_dashboard_desc,
                                R.drawable.ic_dashboard_24dp
                            )
                        )
                        add(
                            GuideItem(
                                R.string.guide_item_cast_title,
                                R.string.guide_item_cast_desc,
                                R.drawable.ic_media_output_24dp
                            )
                        )
                        add(
                            GuideItem(
                                R.string.guide_item_widgets_auto_title,
                                R.string.guide_item_widgets_auto_desc,
                                R.drawable.ic_grid_24dp
                            )
                        )
                        add(
                            GuideItem(
                                R.string.guide_item_backup_title,
                                R.string.guide_item_backup_desc,
                                R.drawable.ic_settings_backup_restore_24dp
                            )
                        )
                        if (!BuildConfig.BUILD_TYPE.equals("playRelease", ignoreCase = true)) {
                            add(
                                GuideItem(
                                    R.string.guide_item_updates_title,
                                    R.string.guide_item_updates_desc,
                                    R.drawable.ic_update_24dp
                                )
                            )
                        }
                        add(
                            GuideItem(
                                R.string.guide_item_help_changelog_title,
                                R.string.guide_item_help_changelog_desc,
                                R.drawable.ic_info_24dp
                            )
                        )
                    }
                )
            )
            if (isLargeScreen) {
                add(
                    GuideSection(
                        headerRes = R.string.guide_section_large_screens,
                        items = listOf(
                            GuideItem(
                                R.string.guide_item_two_pane_title,
                                R.string.guide_item_two_pane_desc,
                                R.drawable.ic_view_sidebar_24dp
                            ),
                            GuideItem(
                                R.string.guide_item_side_queue_title,
                                R.string.guide_item_side_queue_desc,
                                R.drawable.ic_queue_play_next_24dp
                            ),
                        )
                    )
                )
            }
        }
    }

    OnboardSurface(
        onBackClick = onBackClick,
        onContinueClick = onNextClick,
        canGoBack = canGoBack,
        title = stringResource(R.string.controls_guide_title),
        description = stringResource(R.string.controls_guide_subtitle),
        modifier = modifier
    ) {
        sections.forEachIndexed { sectionIndex, section ->
            if (sectionIndex > 0) {
                item(key = "section_spacer_${section.headerRes}") {
                    Spacer(modifier = Modifier.height(16.dp))
                }
            }
            sectionHeader(section.headerRes)
            itemsIndexed(
                items = section.items,
                key = { _, item -> item.titleRes }
            ) { index, item ->
                OnboardPreference(
                    title = stringResource(item.titleRes),
                    summary = stringResource(item.descRes),
                    shapes = ListItemDefaults.segmentedShapes(index, section.items.size),
                    leadingIcon = painterResource(item.iconRes),
                    leadingIconTint = MaterialTheme.colorScheme.surface
                )
            }
        }
    }
}

private class MultiplePermissionsState(
    val allPermissionsGranted: Boolean,
    val shouldShowRationale: Boolean,
    val launchMultiplePermissionRequest: () -> Unit
)

@Composable
private fun rememberMultiplePermissionsState(
    permissions: List<String>
): MultiplePermissionsState {
    val context = LocalContext.current
    val activity = LocalActivity.current

    fun checkGranted(): Boolean = permissions.all {
        ContextCompat.checkSelfPermission(context, it) == PackageManager.PERMISSION_GRANTED
    }

    fun checkRationale(): Boolean = activity != null && permissions.any {
        ActivityCompat.shouldShowRequestPermissionRationale(activity, it)
    }

    var allGranted by remember(permissions) { mutableStateOf(checkGranted()) }
    var shouldShowRationale by remember(permissions) { mutableStateOf(checkRationale()) }

    val launcher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) {
        allGranted = checkGranted()
        shouldShowRationale = checkRationale()
    }

    LifecycleResumeEffect(permissions) {
        allGranted = checkGranted()
        shouldShowRationale = checkRationale()
        onPauseOrDispose {}
    }

    return remember(allGranted, shouldShowRationale, permissions, launcher) {
        MultiplePermissionsState(
            allPermissionsGranted = allGranted,
            shouldShowRationale = shouldShowRationale,
            launchMultiplePermissionRequest = {
                launcher.launch(permissions.toTypedArray())
            }
        )
    }
}

@Composable
private fun permissionItem(
    permissions: List<String>,
    @StringRes title: Int,
    @StringRes description: Int,
    @DrawableRes icon: Int
): PermissionItemData? {
    if (permissions.isEmpty()) return null
    val state = rememberMultiplePermissionsState(permissions)
    val key = permissions.first()
    var requested by remember(key) { mutableStateOf(key in Preferences.requestedPermissions) }
    return PermissionItemData(
        title = title,
        description = description,
        icon = icon,
        isGranted = state.allPermissionsGranted,
        isDeniedForever = requested && !state.allPermissionsGranted && !state.shouldShowRationale,
        onRequest = {
            Preferences.requestedPermissions += key
            requested = true
            state.launchMultiplePermissionRequest()
        }
    )
}

private data class PermissionItemData(
    @param:StringRes val title: Int,
    @param:StringRes val description: Int,
    @param:DrawableRes val icon: Int,
    val isGranted: Boolean,
    val isDeniedForever: Boolean,
    val onRequest: () -> Unit
)

@Composable
private fun ConfigurationStepContent(
    canGoBack: Boolean,
    onFinish: () -> Unit,
    onBackClick: () -> Unit,
    onRestartRequired: () -> Unit,
    modifier: Modifier = Modifier,
    isFirstLaunch: Boolean = true,
    viewModel: OnboardViewModel = koinViewModel()
) {
    val context = LocalContext.current
    val hapticFeedback = LocalHapticFeedback.current
    val preferences = remember { PreferenceManager.getDefaultSharedPreferences(context) }

    val selectedTheme by preferences.observeKeyAsState(GENERAL_THEME, GeneralTheme.MD3)
    val experienceModeRaw by preferences.observeKeyAsState(
        EXPERIENCE_MODE,
        AppExperienceMode.Full.prefValue
    )
    val isLimitedExperience = remember(experienceModeRaw) {
        AppExperienceMode.fromPrefValue(experienceModeRaw).isLimited
    }
    val useCustomFont by preferences.observeKeyAsState(USE_CUSTOM_FONT, false)
    val ignoreArticles by preferences.observeKeyAsState(IGNORE_ARTICLES_WHEN_SORTING, false)
    val discogsApiEnabled by preferences.observeKeyAsState(DISCOGS_API_ENABLED, false)
    val discogsApiKey by preferences.observeKeyAsState(DISCOGS_API_KEY, "")
    val isDiscogsAuthorized = remember(discogsApiKey) { discogsApiKey.isNotBlank() }
    val isLargeDevice = LocalResources.current.isTablet
    val bottomButtonsOnTop by preferences.observeKeyAsState(BOTTOM_BUTTONS_ON_TOP, false)
    val hideNavLabels by preferences.observeKeyAsState(HIDE_NAV_LABELS, false)
    val libraryCategoriesRaw by preferences.observeKeyAsState(LIBRARY_CATEGORIES, "")
    val homeScreenEnabled = remember(libraryCategoriesRaw) { Preferences.isHomeScreenEnabled }
    val initialBackupDirectory = remember(preferences) {
        preferences.getString("backup_directory", "") ?: ""
    }
    val wasBackupFolderInitiallySet = remember { initialBackupDirectory.isNotEmpty() }
    val backupDirectory by preferences.observeKeyAsState("backup_directory", initialBackupDirectory)
    val isBackupFolderSelected = backupDirectory.isNotEmpty()
    val requiresBackupFolder = isFirstLaunch && !isBackupFolderSelected
    val showBackupRestoreSection = !wasBackupFolderInitiallySet

    val backupSelectorLauncher =
        rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
            uri?.let(viewModel::restoreBackup)
        }

    val folderSelectorLauncher =
        rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri ->
            uri?.let { treeUri ->
                try {
                    val flags =
                        Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
                    context.contentResolver.takePersistableUriPermission(treeUri, flags)
                    preferences.edit { putString("backup_directory", treeUri.toString()) }
                    context.showToast(R.string.backup_folder_selected_successfully)
                } catch (_: Exception) {
                    context.showToast(R.string.backup_failed)
                }
            }
        }

    ObserveAsEvent(viewModel.restoreFailedEvent) {
        context.showToast(R.string.could_not_restore_data)
    }

    val restoreState by viewModel.restoreState.collectAsStateWithLifecycle()
    RestoreDialog(state = restoreState, onRestart = onRestartRequired)

    val replayGainScanState by viewModel.replayGainScanState.collectAsStateWithLifecycle()
    val replayGainWriteLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartIntentSenderForResult()
    ) { result ->
        viewModel.onReplayGainWritePermissionResult(
            context = context,
            granted = result.resultCode == Activity.RESULT_OK
        )
    }

    LaunchedEffect(replayGainScanState.pendingWriteUris) {
        val uris = replayGainScanState.pendingWriteUris
            .filter { it.authority == MediaStore.AUTHORITY }
        if (uris.isNotEmpty()) {
            viewModel.consumeReplayGainPendingWriteUris()
            runCatching {
                val pendingIntent = MediaStore.createWriteRequest(context.contentResolver, uris)
                replayGainWriteLauncher.launch(
                    IntentSenderRequest.Builder(pendingIntent.intentSender).build()
                )
            }.onFailure {
                viewModel.onReplayGainWritePermissionResult(context, granted = false)
            }
        }
    }

    LaunchedEffect(Unit) {
        if (requiresBackupFolder) {
            context.showToast(R.string.select_backup_folder_required)
        }
    }

    OnboardSurface(
        onBackClick = onBackClick,
        onContinueClick = {
            if (!requiresBackupFolder) {
                onFinish()
            } else {
                context.showToast(R.string.select_backup_folder_required)
            }
        },
        canGoBack = canGoBack,
        canGoForward = !requiresBackupFolder,
        title = stringResource(R.string.initial_configuration_title),
        description = stringResource(R.string.initial_configuration_subtitle),
        modifier = modifier
    ) {
        sectionHeader(R.string.appearance)

        item {
            OnboardPreference(
                title = stringResource(R.string.general_theme_title),
                supportingContent = {
                    ButtonGroup(
                        onSelected = {
                            hapticFeedback.performHapticFeedback(
                                HapticFeedbackType.LongPress
                            )

                            preferences.edit { putString(GENERAL_THEME, it) }
                        },
                        buttonItems = listOf(
                            GeneralTheme.MD3,
                            GeneralTheme.AUTO,
                            GeneralTheme.CUSTOM,
                            GeneralTheme.ALBUM_ART
                        ),
                        buttonStateResolver = { selectedTheme == it },
                        buttonTextResolver = { theme ->
                            when (theme) {
                                GeneralTheme.MD3 -> stringResource(R.string.follow_system_md3)
                                GeneralTheme.CUSTOM -> stringResource(R.string.custom_theme)
                                GeneralTheme.ALBUM_ART -> stringResource(R.string.theme_album_art)
                                else -> stringResource(R.string.follow_system)
                            }
                        },
                        buttonContentPadding = PaddingValues(horizontal = 4.dp, vertical = 12.dp),
                        borderColor = MaterialTheme.colorScheme.surface,
                        buttonColors = ToggleButtonDefaults.colors(
                            containerColor = MaterialTheme.colorScheme.surface,
                            contentColor = MaterialTheme.colorScheme.primary,
                            disabledContainerColor = MaterialTheme.colorScheme.primary,
                            disabledContentColor = MaterialTheme.colorScheme.primary,
                            checkedContainerColor = MaterialTheme.colorScheme.primary,
                            checkedContentColor = MaterialTheme.colorScheme.surface
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 8.dp)
                    )
                },
                shapes = ListItemDefaults.segmentedShapes(0, if (isLimitedExperience) 1 else 2).let {
                    it.copy(
                        shape = it.shape,
                        selectedShape = it.shape,
                        pressedShape = it.shape,
                        focusedShape = it.shape,
                        hoveredShape = it.shape,
                        draggedShape = it.shape
                    )
                }
            )
        }

        if (!isLimitedExperience) {
            item { Spacer(modifier = Modifier.height(8.dp)) }

            item {
                OnboardPreference(
                    title = stringResource(R.string.custom_font_title),
                    summary = stringResource(R.string.custom_font_summary),
                    checked = useCustomFont,
                    onCheckedChange = { newValue ->
                        if (newValue) {
                            hapticFeedback.performHapticFeedback(
                                HapticFeedbackType.ToggleOn
                            )
                        } else {
                            hapticFeedback.performHapticFeedback(
                                HapticFeedbackType.ToggleOff
                            )
                        }

                        preferences.edit { putBoolean(USE_CUSTOM_FONT, newValue) }
                    },
                    shapes = ListItemDefaults.segmentedShapes(1, 2).copy(
                        shape = ListItemDefaults.segmentedShapes(1, 2).shape,
                        selectedShape = ListItemDefaults.segmentedShapes(1, 2).shape,
                        pressedShape = ListItemDefaults.segmentedShapes(1, 2).shape,
                        focusedShape = ListItemDefaults.segmentedShapes(1, 2).shape,
                        hoveredShape = ListItemDefaults.segmentedShapes(1, 2).shape,
                        draggedShape = ListItemDefaults.segmentedShapes(1, 2).shape
                    )
                )
            }
        }

        item { Spacer(modifier = Modifier.height(24.dp)) }

        sectionHeader(R.string.library_title)

        val libraryToggleCount = if (isLargeDevice) 2 else 3

        item {
            val shape = ListItemDefaults.segmentedShapes(0, libraryToggleCount).shape
            OnboardPreference(
                title = stringResource(R.string.onboard_home_screen_title),
                summary = stringResource(R.string.onboard_home_screen_summary),
                checked = homeScreenEnabled,
                onCheckedChange = { newValue ->
                    if (newValue) {
                        hapticFeedback.performHapticFeedback(
                            HapticFeedbackType.ToggleOn
                        )
                    } else {
                        hapticFeedback.performHapticFeedback(
                            HapticFeedbackType.ToggleOff
                        )
                    }

                    Preferences.isHomeScreenEnabled = newValue
                },
                shapes = ListItemDefaults.segmentedShapes(0, libraryToggleCount).copy(
                    shape = shape,
                    selectedShape = shape,
                    pressedShape = shape,
                    focusedShape = shape,
                    hoveredShape = shape,
                    draggedShape = shape
                )
            )
        }

        if (!isLargeDevice) {
            item { Spacer(modifier = Modifier.height(8.dp)) }

            item {
                val shape = ListItemDefaults.segmentedShapes(1, libraryToggleCount).shape
                OnboardPreference(
                    title = stringResource(R.string.hide_nav_labels_title),
                    summary = stringResource(R.string.hide_nav_labels_summary),
                    checked = hideNavLabels,
                    onCheckedChange = { newValue ->
                        if (newValue) {
                            hapticFeedback.performHapticFeedback(
                                HapticFeedbackType.ToggleOn
                            )
                        } else {
                            hapticFeedback.performHapticFeedback(
                                HapticFeedbackType.ToggleOff
                            )
                        }

                        preferences.edit { putBoolean(HIDE_NAV_LABELS, newValue) }
                    },
                    shapes = ListItemDefaults.segmentedShapes(1, libraryToggleCount).copy(
                        shape = shape,
                        selectedShape = shape,
                        pressedShape = shape,
                        focusedShape = shape,
                        hoveredShape = shape,
                        draggedShape = shape
                    )
                )
            }
        }

        item { Spacer(modifier = Modifier.height(8.dp)) }

        item {
            val bottomButtonsIndex = libraryToggleCount - 1
            val shape = ListItemDefaults.segmentedShapes(bottomButtonsIndex, libraryToggleCount).shape
            OnboardPreference(
                title = stringResource(R.string.bottom_buttons_on_top_title),
                summary = stringResource(R.string.bottom_buttons_on_top_summary),
                checked = bottomButtonsOnTop,
                onCheckedChange = { newValue ->
                    if (newValue) {
                        hapticFeedback.performHapticFeedback(
                            HapticFeedbackType.ToggleOn
                        )
                    } else {
                        hapticFeedback.performHapticFeedback(
                            HapticFeedbackType.ToggleOff
                        )
                    }

                    preferences.edit { putBoolean(BOTTOM_BUTTONS_ON_TOP, newValue) }
                },
                shapes = ListItemDefaults.segmentedShapes(bottomButtonsIndex, libraryToggleCount).copy(
                    shape = shape,
                    selectedShape = shape,
                    pressedShape = shape,
                    focusedShape = shape,
                    hoveredShape = shape,
                    draggedShape = shape
                )
            )
        }

        item { Spacer(modifier = Modifier.height(24.dp)) }

        sectionHeader(R.string.advanced_title)

        item {
            OnboardPreference(
                title = stringResource(R.string.ignore_articles_when_sorting_title),
                checked = ignoreArticles,
                onCheckedChange = { newValue ->
                    if (newValue) {
                        hapticFeedback.performHapticFeedback(
                            HapticFeedbackType.ToggleOn
                        )
                    } else {
                        hapticFeedback.performHapticFeedback(
                            HapticFeedbackType.ToggleOff
                        )
                    }

                    preferences.edit { putBoolean(IGNORE_ARTICLES_WHEN_SORTING, newValue) }
                },
                shapes = ListItemDefaults.segmentedShapes(0, 1).let {
                    it.copy(
                        shape = it.shape,
                        selectedShape = it.shape,
                        pressedShape = it.shape,
                        focusedShape = it.shape,
                        hoveredShape = it.shape,
                        draggedShape = it.shape
                    )
                }
            )
        }

        item { Spacer(modifier = Modifier.height(24.dp)) }

        sectionHeader(R.string.replay_gain)

        item {
            val isScanActive = replayGainScanState.isPreparing || replayGainScanState.isScanning
            val scanSummary = when {
                replayGainScanState.isPreparing -> stringResource(R.string.rg_scan_preparing)
                replayGainScanState.isScanning -> stringResource(
                    R.string.rg_scan_scanning,
                    replayGainScanState.currentIndex,
                    replayGainScanState.totalCount,
                    replayGainScanState.currentTitle
                )
                !replayGainScanState.statusMessage.isNullOrEmpty() -> replayGainScanState.statusMessage
                else -> stringResource(R.string.onboard_replay_gain_scan_summary)
            }
            val startScan = {
                hapticFeedback.performHapticFeedback(HapticFeedbackType.LongPress)
                viewModel.prepareReplayGainScan(context)
            }
            val cancelScan = {
                hapticFeedback.performHapticFeedback(HapticFeedbackType.LongPress)
                viewModel.cancelReplayGainScan(context)
            }

            OnboardPreference(
                title = stringResource(R.string.rg_scan_library),
                summary = scanSummary,
                leadingIcon = painterResource(R.drawable.ic_sound_sampler_24dp),
                leadingIconTint = MaterialTheme.colorScheme.surface,
                onClick = if (isScanActive) null else startScan,
                trailingContent = {
                    Button(
                        onClick = if (isScanActive) cancelScan else startScan,
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                        colors = ButtonColors(
                            containerColor = MaterialTheme.colorScheme.surface,
                            contentColor = MaterialTheme.colorScheme.primary,
                            disabledContainerColor = MaterialTheme.colorScheme.surface.copy(0.5f),
                            disabledContentColor = MaterialTheme.colorScheme.primary.copy(0.5f)
                        ),
                        shape = RoundedCornerShape(18.dp)
                    ) {
                        Text(
                            text = stringResource(
                                if (isScanActive) {
                                    R.string.rg_scan_cancel
                                } else {
                                    R.string.onboard_replay_gain_scan_action
                                }
                            ),
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                },
                supportingContent = if (isScanActive) {
                    {
                        if (replayGainScanState.isPreparing) {
                            LinearProgressIndicator(
                                color = MaterialTheme.colorScheme.surface,
                                trackColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.25f),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(bottom = 8.dp)
                            )
                        } else {
                            LinearProgressIndicator(
                                progress = { replayGainScanState.progress },
                                color = MaterialTheme.colorScheme.surface,
                                trackColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.25f),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(bottom = 8.dp)
                            )
                        }
                    }
                } else {
                    null
                },
                shapes = ListItemDefaults.segmentedShapes(0, 1).let {
                    it.copy(
                        shape = it.shape,
                        selectedShape = it.shape,
                        pressedShape = it.shape,
                        focusedShape = it.shape,
                        hoveredShape = it.shape,
                        draggedShape = it.shape
                    )
                }
            )
        }

        item { Spacer(modifier = Modifier.height(24.dp)) }

        sectionHeader(R.string.network_title)

        item {
            OnboardPreference(
                title = stringResource(R.string.enable_discogs_api_title),
                summary = if (discogsApiEnabled) {
                    if (isDiscogsAuthorized) {
                        stringResource(R.string.discogs_api_key_summary_configured)
                    } else {
                        stringResource(R.string.discogs_api_key_summary_unset)
                    }
                } else {
                    stringResource(R.string.enable_discogs_api_summary)
                },
                checked = discogsApiEnabled,
                onCheckedChange = { newValue ->
                    if (newValue) {
                        hapticFeedback.performHapticFeedback(HapticFeedbackType.ToggleOn)
                    } else {
                        hapticFeedback.performHapticFeedback(HapticFeedbackType.ToggleOff)
                    }
                    preferences.edit { putBoolean(DISCOGS_API_ENABLED, newValue) }
                },
                shapes = ListItemDefaults.segmentedShapes(0, if (discogsApiEnabled) 2 else 1).let {
                    it.copy(
                        shape = it.shape,
                        selectedShape = it.shape,
                        pressedShape = it.shape,
                        focusedShape = it.shape,
                        hoveredShape = it.shape,
                        draggedShape = it.shape
                    )
                }
            )
        }

        if (discogsApiEnabled) {
            item { Spacer(modifier = Modifier.height(8.dp)) }

            item {
                val activity = LocalActivity.current as? FragmentActivity
                OnboardPreference(
                    title = stringResource(R.string.discogs_api_key_title),
                    summary = if (isDiscogsAuthorized) {
                        stringResource(R.string.discogs_api_key_summary_configured)
                    } else {
                        stringResource(R.string.discogs_api_key_summary_unset)
                    },
                    onClick = {
                        hapticFeedback.performHapticFeedback(HapticFeedbackType.LongPress)
                        activity?.supportFragmentManager?.let { fm ->
                            DiscogsTokenDialogFragment().show(fm, DiscogsTokenDialogFragment.TAG)
                        }
                    },
                    shapes = ListItemDefaults.segmentedShapes(1, 2).let {
                        it.copy(
                            shape = it.shape,
                            selectedShape = it.shape,
                            pressedShape = it.shape,
                            focusedShape = it.shape,
                            hoveredShape = it.shape,
                            draggedShape = it.shape
                        )
                    }
                )
            }
        }

        if (showBackupRestoreSection) {
            item { Spacer(modifier = Modifier.height(24.dp)) }

            sectionHeader(R.string.backup_restore_title)
            if (!isTablet()) {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        SelectBackupFolderButton(
                            onClick = { folderSelectorLauncher.launch(null) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                item { Spacer(modifier = Modifier.height(8.dp)) }

                item {
                    Row(
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        RestoreBackupButton(
                            onClick = { backupSelectorLauncher.launch(MIME_TYPE_APPLICATION) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            } else {
                item {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        SelectBackupFolderButton(
                            onClick = { folderSelectorLauncher.launch(null) },
                            modifier = Modifier.weight(1f)
                        )
                        RestoreBackupButton(
                            onClick = { backupSelectorLauncher.launch(MIME_TYPE_APPLICATION) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(24.dp)) }
        item {
            Text(
                text = stringResource(R.string.initial_configuration_note),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.primary,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

private fun LazyListScope.sectionHeader(@StringRes text: Int) = item {
    Text(
        text = stringResource(text),
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp)
    )
}

@Composable
private fun RestoreBackupButton(onClick: () -> Unit, modifier: Modifier = Modifier) {
    FilledTonalButton(
        onClick = onClick,
        border = BorderStroke(2.dp, MaterialTheme.colorScheme.surface),
        colors = ButtonColors(
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.surface,
            disabledContainerColor = MaterialTheme.colorScheme.primary.copy(0.5f),
            disabledContentColor = MaterialTheme.colorScheme.surface.copy(0.5f)
        ),
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
    ) {
        Icon(
            painter = painterResource(R.drawable.ic_settings_backup_restore_24dp),
            contentDescription = null,
            modifier = Modifier.size(20.dp)
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(stringResource(R.string.restore_from_backup), maxLines = 1)
    }
}

@Composable
private fun SelectBackupFolderButton(onClick: () -> Unit, modifier: Modifier = Modifier) {
    FilledTonalButton(
        onClick = onClick,
        border = BorderStroke(2.dp, MaterialTheme.colorScheme.surface),
        colors = ButtonColors(
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.surface,
            disabledContainerColor = MaterialTheme.colorScheme.primary.copy(0.5f),
            disabledContentColor = MaterialTheme.colorScheme.surface.copy(0.5f)
        ),
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
    ) {
        Icon(
            painter = painterResource(R.drawable.ic_folder_24dp),
            contentDescription = null,
            modifier = Modifier.size(20.dp)
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(stringResource(R.string.select_backup_folder), maxLines = 1)
    }
}

@Composable
private fun RestoreDialog(state: RestoreState, onRestart: () -> Unit) {
    when (state) {
        RestoreState.Restoring -> AlertDialog(
            onDismissRequest = {},
            title = { Text(text = stringResource(R.string.restore_from_backup)) },
            text = {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    CircularProgressIndicator()
                    Text(text = stringResource(R.string.restoring_data))
                }
            },
            confirmButton = {}
        )

        RestoreState.Restored -> AlertDialog(
            containerColor = Color(LocalContext.current.surfaceColor()),
            onDismissRequest = {},
            title = {
                Text(
                    text = stringResource(R.string.data_restored_successfully),
                    color = Color(LocalContext.current.primaryColor())
                )
            },
            text = {
                Text(
                    text = stringResource(R.string.restart_app_message),
                    color = Color(LocalContext.current.primaryColor())
                )
            },
            confirmButton = {
                TextButton(
                    onClick = onRestart,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color(LocalContext.current.primaryColor()),
                        contentColor = Color(LocalContext.current.surfaceColor()),
                    ),
                ) {
                    Text(stringResource(android.R.string.ok))
                }
            }
        )

        RestoreState.Idle -> Unit
    }
}

@Composable
private fun OnboardSurface(
    onBackClick: () -> Unit,
    onContinueClick: () -> Unit,
    title: String,
    description: String,
    modifier: Modifier = Modifier,
    canGoBack: Boolean = true,
    canGoForward: Boolean = true,
    secondaryAction: @Composable () -> Unit = {},
    content: LazyListScope.() -> Unit
) {
    val context = LocalContext.current
    val preferences = remember { PreferenceManager.getDefaultSharedPreferences(context) }
    val buttonsOnTop by preferences.observeKeyAsState(BOTTOM_BUTTONS_ON_TOP, false)
    val isLandscape = LocalConfiguration.current.isLandscape

    val body: LazyListScope.() -> Unit = {
        item { OnboardHeader(title, description) }
        item { Spacer(modifier = Modifier.height(24.dp)) }
        content()
    }
    val actions: @Composable () -> Unit = {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth()
        ) {
            Box {
                if (canGoBack) {
                    OnboardNavButton(
                        onClick = onBackClick,
                        iconRes = R.drawable.ic_back_24dp,
                        contentDescription = stringResource(R.string.back_action)
                    )
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                secondaryAction()
                OnboardNavButton(
                    onClick = onContinueClick,
                    iconRes = R.drawable.ic_arrow_forward_24dp,
                    contentDescription = stringResource(R.string.continue_action),
                    enabled = canGoForward
                )
            }
        }
    }

    if (isLandscape) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(24.dp),
            verticalAlignment = Alignment.CenterVertically,
            modifier = modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .padding(horizontal = 24.dp, vertical = 16.dp)
        ) {
            LazyColumn(
                contentPadding = PaddingValues(vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap),
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                content = body
            )
            Column(
                horizontalAlignment = Alignment.End,
                verticalArrangement = if (buttonsOnTop) Arrangement.Top else Arrangement.Bottom,
                modifier = Modifier.width(IntrinsicSize.Max)
            ) {
                actions()
            }
        }
    } else {
        val density = LocalDensity.current
        val safeDrawingPadding = WindowInsets.safeDrawing.asPaddingValues(density)

        var buttonHeightInPx by remember { mutableIntStateOf(0) }
        val buttonHeightDp = with(density) { buttonHeightInPx.toDp() }
        val listPadding = remember(safeDrawingPadding, buttonsOnTop, buttonHeightDp) {
            val navPad = if (buttonHeightDp > 0.dp) buttonHeightDp + 16.dp else 72.dp
            val topPad = if (buttonsOnTop) navPad else 16.dp
            val bottomPad = if (buttonsOnTop) 32.dp else navPad
            safeDrawingPadding + PaddingValues(top = topPad, bottom = bottomPad)
        }

        Box(
            modifier = modifier
                .fillMaxSize()
                .padding(horizontal = 20.dp)
        ) {
            LazyColumn(
                contentPadding = listPadding,
                verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap),
                modifier = Modifier.fillMaxWidth(),
                content = body
            )
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .safeDrawingPadding()
                    .padding(vertical = 8.dp)
                    .onGloballyPositioned {
                        buttonHeightInPx = it.size.height
                    }
                    .align(if (buttonsOnTop) Alignment.TopCenter else Alignment.BottomCenter)
            ) {
                actions()
            }
        }
    }
}

@Composable
private fun OnboardNavButton(
    onClick: () -> Unit,
    @DrawableRes iconRes: Int,
    contentDescription: String,
    modifier: Modifier = Modifier,
    enabled: Boolean = true
) {
    Surface(
        onClick = onClick,
        enabled = enabled,
        shape = CircleShape,
        color = MaterialTheme.colorScheme.primary,
        contentColor = MaterialTheme.colorScheme.surface,
        border = BorderStroke(2.dp, MaterialTheme.colorScheme.surface),
        modifier = modifier
            .size(56.dp)
            .semantics {
                role = Role.Button
            }
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.fillMaxSize()
        ) {
            Icon(
                painter = painterResource(iconRes),
                contentDescription = contentDescription,
                tint = if (enabled) MaterialTheme.colorScheme.surface else MaterialTheme.colorScheme.surface.copy(alpha = 0.5f),
                modifier = Modifier.size(24.dp)
            )
        }
    }
}

@Composable
private fun OnboardPreference(
    title: String,
    shapes: ListItemShapes,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    checked: Boolean? = null,
    onCheckedChange: ((Boolean) -> Unit)? = null,
    leadingIcon: Painter? = null,
    leadingIconTint: Color = LocalContentColor.current,
    supportingContent: @Composable (() -> Unit)? = null,
    trailingContent: @Composable (() -> Unit)? = checked?.let {
        {
            Switch(
                checked = it,
                onCheckedChange = null,
                colors = SwitchDefaults.colors(
                    checkedIconColor = MaterialTheme.colorScheme.surface,
                    checkedThumbColor = MaterialTheme.colorScheme.primary,
                    checkedTrackColor = MaterialTheme.colorScheme.surface,
                    uncheckedIconColor = MaterialTheme.colorScheme.surface,
                    uncheckedThumbColor = MaterialTheme.colorScheme.primary,
                    uncheckedTrackColor = MaterialTheme.colorScheme.surface,
                    disabledCheckedIconColor = MaterialTheme.colorScheme.surface,
                    disabledCheckedThumbColor = MaterialTheme.colorScheme.primary.copy(0.5f),
                    disabledCheckedTrackColor = MaterialTheme.colorScheme.surface.copy(0.5f),
                    disabledUncheckedIconColor = MaterialTheme.colorScheme.surface,
                    disabledUncheckedThumbColor = MaterialTheme.colorScheme.primary.copy(0.5f),
                    disabledUncheckedTrackColor = MaterialTheme.colorScheme.surface.copy(0.5f),
                    checkedBorderColor = Color.Transparent,
                    uncheckedBorderColor = Color.Transparent,
                    disabledCheckedBorderColor = Color.Transparent,
                    disabledUncheckedBorderColor = Color.Transparent
                )
            )
        }
    },
    summary: String? = null
) {
    val colors = ListItemDefaults.segmentedColors(
        containerColor = MaterialTheme.colorScheme.primary,
        contentColor = MaterialTheme.colorScheme.surface,
        leadingContentColor = MaterialTheme.colorScheme.surface,
        trailingContentColor = MaterialTheme.colorScheme.surface,
        overlineContentColor = MaterialTheme.colorScheme.surface,
        supportingContentColor = MaterialTheme.colorScheme.surface,
        disabledContainerColor = MaterialTheme.colorScheme.primary.copy(0.5f),
        disabledContentColor = MaterialTheme.colorScheme.surface.copy(0.5f),
        disabledLeadingContentColor = MaterialTheme.colorScheme.surface.copy(0.5f),
        disabledTrailingContentColor = MaterialTheme.colorScheme.surface.copy(0.5f),
        disabledOverlineContentColor = MaterialTheme.colorScheme.surface.copy(0.5f),
        disabledSupportingContentColor = MaterialTheme.colorScheme.surface.copy(0.5f),
        selectedContainerColor = MaterialTheme.colorScheme.primary,
        selectedContentColor = MaterialTheme.colorScheme.surface,
        selectedLeadingContentColor = MaterialTheme.colorScheme.surface,
        selectedTrailingContentColor = MaterialTheme.colorScheme.surface,
        selectedOverlineContentColor = MaterialTheme.colorScheme.surface,
        selectedSupportingContentColor = MaterialTheme.colorScheme.surface,
        draggedContainerColor = MaterialTheme.colorScheme.primary,
        draggedContentColor = MaterialTheme.colorScheme.surface,
        draggedLeadingContentColor = MaterialTheme.colorScheme.surface,
        draggedTrailingContentColor = MaterialTheme.colorScheme.surface,
        draggedOverlineContentColor = MaterialTheme.colorScheme.surface,
        draggedSupportingContentColor = MaterialTheme.colorScheme.surface,
    )
    val leading: @Composable () -> Unit = {
        if (leadingIcon != null) {
            Icon(painter = leadingIcon, contentDescription = null, tint = leadingIconTint)
        }
    }
    val content: @Composable () -> Unit = {
        Column(modifier = Modifier.padding(vertical = 8.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold
            )
            if (!summary.isNullOrEmpty()) {
                Text(
                    text = summary,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.surface
                )
            }
        }
    }

    when {
        checked != null && onCheckedChange != null -> SegmentedListItem(
            checked = checked,
            onCheckedChange = onCheckedChange,
            shapes = shapes,
            colors = colors,
            leadingContent = leading,
            trailingContent = trailingContent,
            supportingContent = supportingContent,
            verticalAlignment = Alignment.CenterVertically,
            modifier = modifier,
            content = content
        )

        onClick != null -> SegmentedListItem(
            onClick = onClick,
            shapes = shapes,
            colors = colors,
            leadingContent = leading,
            trailingContent = trailingContent,
            supportingContent = supportingContent,
            verticalAlignment = Alignment.CenterVertically,
            modifier = modifier,
            content = content
        )

        else -> SegmentedListItem(
            shapes = shapes,
            colors = colors,
            leadingContent = leading,
            trailingContent = trailingContent,
            supportingContent = supportingContent,
            verticalAlignment = Alignment.CenterVertically,
            modifier = modifier,
            content = content
        )
    }
}

@Composable
private fun OnboardHeader(
    title: String,
    description: String,
    modifier: Modifier = Modifier
) {
    Column(
        verticalArrangement = if (!LocalConfiguration.current.isLandscape)
            Arrangement.spacedBy(8.dp)
        else Arrangement.Top,
        modifier = modifier
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.padding(horizontal = 8.dp)
        )

        Text(
            text = description,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.padding(horizontal = 8.dp)
        )
    }
}

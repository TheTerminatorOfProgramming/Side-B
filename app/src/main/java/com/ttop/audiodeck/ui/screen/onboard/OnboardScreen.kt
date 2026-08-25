@file:OptIn(ExperimentalPermissionsApi::class)

package com.ttop.audiodeck.ui.screen.onboard

import android.content.res.Configuration
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.plus
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonColors
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonColors
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.ListItemShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedListItem
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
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
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.content.edit
import androidx.preference.PreferenceManager
import com.google.accompanist.permissions.ExperimentalPermissionsApi
import com.google.accompanist.permissions.MultiplePermissionsState
import com.google.accompanist.permissions.PermissionState
import com.google.accompanist.permissions.isGranted
import com.google.accompanist.permissions.rememberMultiplePermissionsState
import com.google.accompanist.permissions.rememberPermissionState
import com.ttop.audiodeck.R
import com.ttop.audiodeck.extensions.MIME_TYPE_APPLICATION
import com.ttop.audiodeck.extensions.getImagesPermission
import com.ttop.audiodeck.extensions.getStoragePermissions
import com.ttop.audiodeck.extensions.observeKeyAsState
import com.ttop.audiodeck.extensions.resources.primaryColor
import com.ttop.audiodeck.extensions.resources.surfaceColor
import com.ttop.audiodeck.extensions.showToast
import com.ttop.audiodeck.ui.component.compose.ButtonGroup
import com.ttop.audiodeck.util.BackupContent
import com.ttop.audiodeck.util.BackupHelper
import com.ttop.audiodeck.util.COMPACT_SCROLLBAR
import com.ttop.audiodeck.util.GENERAL_THEME
import com.ttop.audiodeck.util.GeneralTheme
import com.ttop.audiodeck.util.IGNORE_ARTICLES_WHEN_SORTING
import com.ttop.audiodeck.util.ROUND_ARTWORK
import com.ttop.audiodeck.util.USE_CUSTOM_FONT
import kotlinx.coroutines.launch

enum class OnboardStep {
    WELCOME,
    PERMISSIONS,
    CONFIGURATION
}

private fun List<OnboardStep>.canGoBack(currentStep: OnboardStep) = any { it < currentStep }

@Composable
fun OnboardScreen(
    onFinish: () -> Unit,
    onBackToExit: () -> Unit,
    modifier: Modifier = Modifier,
    availableSteps: List<OnboardStep> = OnboardStep.entries
) {
    val hapticFeedback = LocalHapticFeedback.current

    check(availableSteps.isNotEmpty())
    var currentStep by rememberSaveable { mutableStateOf(availableSteps.first()) }

    fun goToStep(step: OnboardStep, onStepNotAvailable: () -> Unit = onFinish) {
        if (step in availableSteps) {
            currentStep = step
        } else {
            onStepNotAvailable()
        }
    }

    val storagePermission = remember { getStoragePermissions().toList() }
    val storagePermissionState = rememberMultiplePermissionsState(storagePermission)
    val readImagesPermissionState = rememberPermissionState(getImagesPermission().single())

    BackHandler {
        when (currentStep) {
            OnboardStep.CONFIGURATION -> goToStep(OnboardStep.PERMISSIONS) { onBackToExit() }
            OnboardStep.PERMISSIONS -> goToStep(OnboardStep.WELCOME) { onBackToExit() }
            OnboardStep.WELCOME -> onBackToExit()
        }
    }

    Surface(
        modifier = modifier.fillMaxSize(),
        color = Color(LocalContext.current.surfaceColor())
    ) {
        Box(modifier = Modifier.fillMaxSize()) {

            AnimatedContent(
                targetState = currentStep,
                transitionSpec = {
                    if (targetState.ordinal > initialState.ordinal) {
                        (slideInHorizontally { width -> width } + fadeIn(tween(400)))
                            .togetherWith(slideOutHorizontally { width -> -width } + fadeOut(tween(400)))
                    } else {
                        (slideInHorizontally { width -> -width } + fadeIn(tween(400)))
                            .togetherWith(slideOutHorizontally { width -> width } + fadeOut(tween(400)))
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
                                    HapticFeedbackType.ToggleOn
                                )
                                goToStep(OnboardStep.PERMISSIONS) }
                        )
                    }

                    OnboardStep.PERMISSIONS -> {
                        PermissionsStepContent(
                            availableSteps = availableSteps,
                            storagePermissionState = storagePermissionState,
                            readImagesPermissionState = readImagesPermissionState,
                            onNextClick = {
                                hapticFeedback.performHapticFeedback(
                                    HapticFeedbackType.ToggleOn
                                )
                                goToStep(OnboardStep.CONFIGURATION) },
                            onBackClick = {
                                hapticFeedback.performHapticFeedback(
                                    HapticFeedbackType.ToggleOn
                                )
                                goToStep(OnboardStep.WELCOME) { onBackToExit() } }
                        )
                    }

                    OnboardStep.CONFIGURATION -> {
                        ConfigurationStepContent(
                            onFinish = onFinish,
                            onBackClick = {
                                hapticFeedback.performHapticFeedback(
                                    HapticFeedbackType.ToggleOn
                                )
                                goToStep(OnboardStep.PERMISSIONS) { onBackToExit() } }
                        )
                    }
                }
            }
        }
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

    val progress = animState.value

    val configuration = LocalConfiguration.current
    if (configuration.orientation == Configuration.ORIENTATION_LANDSCAPE) {
        Row(
            modifier = modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .padding(horizontal = 24.dp, vertical = 16.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            WelcomeAppContent(
                progress = progress,
                modifier = Modifier.weight(1f)
            )

            ContinueButton(
                onClick = onNextClick,
                text = stringResource(R.string.get_started),
                modifier = Modifier.graphicsLayer {
                    alpha = (progress * 2f - 0.8f).coerceIn(0f, 1f)
                    translationX = (1f - progress) * 60f
                }
            )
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
            WelcomeAppContent(
                progress = progress,
                modifier = Modifier.weight(1f)
            )

            ContinueButton(
                onClick = onNextClick,
                text = stringResource(R.string.get_started),
                modifier = Modifier.graphicsLayer {
                    alpha = (progress * 2f - 0.8f).coerceIn(0f, 1f)
                    translationY = (1f - progress) * 60f
                }
            )
        }
    }
}

@Composable
private fun PermissionsStepContent(
    availableSteps: List<OnboardStep>,
    storagePermissionState: MultiplePermissionsState,
    readImagesPermissionState: PermissionState?,
    onNextClick: () -> Unit,
    onBackClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val permissionItems = remember(
        storagePermissionState.allPermissionsGranted,
        readImagesPermissionState?.status?.isGranted
    ) {
        buildList {
            add(
                PermissionItemData(
                    title = R.string.permission_external_storage_title,
                    description = R.string.permission_external_storage_description,
                    icon = R.drawable.ic_sd_card_24dp,
                    isGranted = storagePermissionState.allPermissionsGranted,
                    onRequest = { storagePermissionState.launchMultiplePermissionRequest()}
                )
            )
            if (readImagesPermissionState != null) {
                add(
                    PermissionItemData(
                        title = R.string.permission_read_images_title,
                        description = R.string.permission_read_images_summary,
                        icon = R.drawable.ic_image_24dp,
                        isGranted = readImagesPermissionState.status.isGranted,
                        onRequest = { readImagesPermissionState.launchPermissionRequest() }
                    )
                )
            }
        }
    }

    OnboardSurface(
        onBackClick = onBackClick,
        onContinueClick = onNextClick,
        canGoBack = availableSteps.canGoBack(OnboardStep.PERMISSIONS),
        canGoForward = storagePermissionState.allPermissionsGranted,
        title = stringResource(R.string.permissions_title),
        description = stringResource(R.string.permissions_subtitle),
        modifier = modifier
    ) {
        itemsIndexed(permissionItems) { index, item ->
            SegmentedListItem(
                onClick = {
                    if (!item.isGranted) {
                        item.onRequest()
                    }
                },
                shapes = ListItemDefaults.segmentedShapes(index, permissionItems.size),
                colors = ListItemDefaults.segmentedColors(
                    containerColor = Color(LocalContext.current.primaryColor()),
                    contentColor = Color(LocalContext.current.surfaceColor())
                ),
                verticalAlignment = Alignment.CenterVertically,
                leadingContent = {
                    Icon(
                        painter = painterResource(item.icon),
                        contentDescription = null,
                        tint = Color(LocalContext.current.primaryColor()),
                        modifier = Modifier.size(24.dp)
                    )
                },
                trailingContent = {
                    if (item.isGranted) {
                        FilterChip(
                            selected = true,
                            onClick = {},
                            label = {
                                Text(
                                    text = stringResource(R.string.granted),
                                    style = MaterialTheme.typography.labelMedium
                                )
                            },
                            leadingIcon = {
                                Icon(
                                    painter = painterResource(R.drawable.ic_check_24dp),
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                containerColor = Color(LocalContext.current.surfaceColor()),
                                labelColor = Color(LocalContext.current.primaryColor()),
                                selectedContainerColor = Color(LocalContext.current.surfaceColor()),
                                selectedLabelColor = Color(LocalContext.current.primaryColor()),
                                selectedLeadingIconColor = Color(LocalContext.current.primaryColor())
                            ),
                            border = null
                        )
                    } else {
                        Button(
                            onClick = item.onRequest,
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                            colors = ButtonColors(
                                containerColor = Color(LocalContext.current.surfaceColor()),
                                contentColor = Color(LocalContext.current.primaryColor()),
                                disabledContainerColor = Color(LocalContext.current.surfaceColor()).copy(0.5f),
                                disabledContentColor = Color(LocalContext.current.primaryColor()).copy(0.5f),
                            ),
                            shape = RoundedCornerShape(18.dp)
                        ) {
                            Text(
                                text = stringResource(R.string.grant_access_action),
                                style = MaterialTheme.typography.labelLarge
                            )
                        }
                    }
                }
            ) {
                Column(modifier = Modifier.padding(vertical = 6.dp)) {
                    Text(
                        text = stringResource(item.title),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = Color(LocalContext.current.surfaceColor())
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = stringResource(item.description),
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color(LocalContext.current.surfaceColor())
                    )
                }
            }
        }
    }
}

@Composable
private fun ConfigurationStepContent(
    onFinish: () -> Unit,
    onBackClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val configuration = LocalConfiguration.current
    val hapticFeedback = LocalHapticFeedback.current

    val coroutineScope = rememberCoroutineScope()
    val preferences = remember { PreferenceManager.getDefaultSharedPreferences(context) }

    val selectedTheme by preferences.observeKeyAsState(GENERAL_THEME, GeneralTheme.AUTO)
    val googleFont by preferences.observeKeyAsState(USE_CUSTOM_FONT, false)
    val roundArtwork by preferences.observeKeyAsState(ROUND_ARTWORK, false)
    val compactScrollbar by preferences.observeKeyAsState(COMPACT_SCROLLBAR, false)
    val ignoreArticles by preferences.observeKeyAsState(IGNORE_ARTICLES_WHEN_SORTING, false)

    val backupSelectorLauncher = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) {
        coroutineScope.launch {
            BackupHelper.restoreBackup(context, it, BackupContent.entries) { isSuccess ->
                if (isSuccess) {
                    context.showToast(R.string.data_restored_successfully)
                } else {
                    context.showToast(R.string.could_not_restore_data)
                }
            }
        }
    }

    OnboardSurface(
        onBackClick = onBackClick,
        onContinueClick = onFinish,
        title = stringResource(R.string.initial_configuration_title),
        description = stringResource(R.string.initial_configuration_subtitle),
        continueButton = {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (configuration.orientation == Configuration.ORIENTATION_LANDSCAPE) {
                    FilledTonalIconButton(
                        onClick = {
                            hapticFeedback.performHapticFeedback(
                                HapticFeedbackType.ToggleOn
                            )
                            backupSelectorLauncher.launch(MIME_TYPE_APPLICATION)
                        },
                        colors = IconButtonColors(
                            containerColor = Color(LocalContext.current.primaryColor()),
                            contentColor = Color(LocalContext.current.surfaceColor()),
                            disabledContainerColor = Color(LocalContext.current.primaryColor()).copy(0.5f),
                            disabledContentColor = Color(LocalContext.current.surfaceColor()).copy(0.5f),
                        ),
                        modifier = Modifier.size(IconButtonDefaults.mediumContainerSize())
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.ic_settings_backup_restore_24dp),
                            contentDescription = stringResource(R.string.restore_from_backup),
                            modifier = Modifier.size(IconButtonDefaults.mediumIconSize)
                        )
                    }
                } else {
                    FilledTonalButton(
                        onClick = {
                            hapticFeedback.performHapticFeedback(
                                HapticFeedbackType.ToggleOn
                            )
                            backupSelectorLauncher.launch(MIME_TYPE_APPLICATION)
                        },
                        border = BorderStroke(2.dp, Color(LocalContext.current.surfaceColor())),
                        colors = ButtonColors(
                            containerColor = Color(LocalContext.current.primaryColor()),
                            contentColor = Color(LocalContext.current.surfaceColor()),
                            disabledContainerColor = Color(LocalContext.current.primaryColor()).copy(0.5f),
                            disabledContentColor = Color(LocalContext.current.surfaceColor()).copy(0.5f),
                        )
                    ) {
                        Text(stringResource(R.string.restore_from_backup))
                    }
                }

                ContinueButton(
                    onClick = onFinish,
                    text = stringResource(R.string.continue_action)
                )
            }
        },
        modifier = modifier
    ) {
        item {
            Text(
                text = stringResource(R.string.appearance),
                style = MaterialTheme.typography.labelLarge,
                color = Color(LocalContext.current.primaryColor()),
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp)
            )
        }

        item {
            OnboardPreference(
                onClick = {},
                title = stringResource(R.string.general_theme_title),
                supportingContent = {
                    ButtonGroup(
                        onSelected = {
                            hapticFeedback.performHapticFeedback(
                                HapticFeedbackType.ToggleOn
                            )
                            preferences.edit { putString(GENERAL_THEME, it) } },
                        buttonItems = listOf(
                            GeneralTheme.MD3,
                            GeneralTheme.AUTO,
                            GeneralTheme.BLACK
                        ),
                        buttonStateResolver = { selectedTheme == it },
                        buttonTextResolver = { theme ->
                            when (theme) {
                                GeneralTheme.MD3 -> stringResource(R.string.follow_system_md3)
                                GeneralTheme.AUTO -> stringResource(R.string.follow_system)
                                GeneralTheme.BLACK -> stringResource(R.string.follow_system_black)
                                else -> stringResource(R.string.follow_system_black)
                            }
                        },
                        buttonContentPadding = PaddingValues(
                            horizontal = 4.dp,
                            vertical = 12.dp
                        ),
                        borderColor = Color(LocalContext.current.surfaceColor()),
                        buttonColors = ToggleButtonDefaults.toggleButtonColors(
                            containerColor = Color(context.surfaceColor()),
                            contentColor = Color(context.primaryColor()),
                            disabledContainerColor = Color(context.primaryColor()),
                            disabledContentColor = Color(context.primaryColor()),
                            checkedContainerColor = Color(context.primaryColor()),
                            checkedContentColor = Color(context.surfaceColor())
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 8.dp)
                    )
                },
                shapes = ListItemDefaults.segmentedShapes(0, 2)
            )
        }

        item {
            OnboardPreference(
                onClick = {
                    preferences.edit { putBoolean(USE_CUSTOM_FONT, !googleFont) }
                    hapticFeedback.performHapticFeedback(
                        HapticFeedbackType.ToggleOn
                    )
                },
                title = stringResource(R.string.custom_font_title),
                trailingContent = {
                    Switch(
                        checked = googleFont,
                        onCheckedChange = null,
                        colors = SwitchDefaults.colors(
                            checkedIconColor = Color(LocalContext.current.primaryColor()),
                            checkedThumbColor = Color(LocalContext.current.surfaceColor()),
                            checkedTrackColor = Color(LocalContext.current.primaryColor()),
                            uncheckedIconColor = Color(LocalContext.current.primaryColor()),
                            uncheckedThumbColor = Color(LocalContext.current.surfaceColor()),
                            uncheckedTrackColor = Color(LocalContext.current.primaryColor()),
                            disabledCheckedIconColor = Color(LocalContext.current.primaryColor()),
                            disabledCheckedThumbColor = Color(LocalContext.current.surfaceColor()).copy(0.5f),
                            disabledCheckedTrackColor = Color(LocalContext.current.primaryColor()).copy(0.5f),
                            disabledUncheckedIconColor = Color(LocalContext.current.primaryColor()),
                            disabledUncheckedThumbColor = Color(LocalContext.current.surfaceColor()).copy(0.5f),
                            disabledUncheckedTrackColor = Color(LocalContext.current.primaryColor()).copy(0.5f),
                            checkedBorderColor = Color(LocalContext.current.surfaceColor()),
                            uncheckedBorderColor = Color(LocalContext.current.surfaceColor()),
                            disabledCheckedBorderColor = Color.Transparent,
                            disabledUncheckedBorderColor = Color.Transparent
                        ),
                    )
                },
                shapes = ListItemDefaults.segmentedShapes(1, 2)
            )
        }

        item { Spacer(modifier = Modifier.height(24.dp)) }

        item {
            Text(
                text = stringResource(R.string.advanced_title),
                style = MaterialTheme.typography.labelLarge,
                color = Color(LocalContext.current.primaryColor()),
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp)
            )
        }

        item {
            OnboardPreference(
                onClick = {
                    preferences.edit { putBoolean(ROUND_ARTWORK, !roundArtwork) }
                    hapticFeedback.performHapticFeedback(
                        HapticFeedbackType.ToggleOn
                    )
                },
                title = stringResource(R.string.round_artwork_title),
                trailingContent = {
                    Switch(
                        checked = roundArtwork,
                        onCheckedChange = null,
                        colors = SwitchDefaults.colors(
                            checkedIconColor = Color(LocalContext.current.primaryColor()),
                            checkedThumbColor = Color(LocalContext.current.surfaceColor()),
                            checkedTrackColor = Color(LocalContext.current.primaryColor()),
                            uncheckedIconColor = Color(LocalContext.current.primaryColor()),
                            uncheckedThumbColor = Color(LocalContext.current.surfaceColor()),
                            uncheckedTrackColor = Color(LocalContext.current.primaryColor()),
                            disabledCheckedIconColor = Color(LocalContext.current.primaryColor()),
                            disabledCheckedThumbColor = Color(LocalContext.current.surfaceColor()).copy(0.5f),
                            disabledCheckedTrackColor = Color(LocalContext.current.primaryColor()).copy(0.5f),
                            disabledUncheckedIconColor = Color(LocalContext.current.primaryColor()),
                            disabledUncheckedThumbColor = Color(LocalContext.current.surfaceColor()).copy(0.5f),
                            disabledUncheckedTrackColor = Color(LocalContext.current.primaryColor()).copy(0.5f),
                            checkedBorderColor = Color(LocalContext.current.surfaceColor()),
                            uncheckedBorderColor = Color(LocalContext.current.surfaceColor()),
                            disabledCheckedBorderColor = Color.Transparent,
                            disabledUncheckedBorderColor = Color.Transparent
                        ),
                    )
                },
                shapes = ListItemDefaults.segmentedShapes(0, 3)
            )
        }

        item {
            OnboardPreference(
                onClick = {
                    preferences.edit { putBoolean(COMPACT_SCROLLBAR, !compactScrollbar) }
                    hapticFeedback.performHapticFeedback(
                        HapticFeedbackType.ToggleOn
                    )
                },
                title = stringResource(R.string.compact_scrollbar_title),
                trailingContent = {
                    Switch(
                        checked = compactScrollbar,
                        onCheckedChange = null,
                        colors = SwitchDefaults.colors(
                            checkedIconColor = Color(LocalContext.current.primaryColor()),
                            checkedThumbColor = Color(LocalContext.current.surfaceColor()),
                            checkedTrackColor = Color(LocalContext.current.primaryColor()),
                            uncheckedIconColor = Color(LocalContext.current.primaryColor()),
                            uncheckedThumbColor = Color(LocalContext.current.surfaceColor()),
                            uncheckedTrackColor = Color(LocalContext.current.primaryColor()),
                            disabledCheckedIconColor = Color(LocalContext.current.primaryColor()),
                            disabledCheckedThumbColor = Color(LocalContext.current.surfaceColor()).copy(0.5f),
                            disabledCheckedTrackColor = Color(LocalContext.current.primaryColor()).copy(0.5f),
                            disabledUncheckedIconColor = Color(LocalContext.current.primaryColor()),
                            disabledUncheckedThumbColor = Color(LocalContext.current.surfaceColor()).copy(0.5f),
                            disabledUncheckedTrackColor = Color(LocalContext.current.primaryColor()).copy(0.5f),
                            checkedBorderColor = Color(LocalContext.current.surfaceColor()),
                            uncheckedBorderColor = Color(LocalContext.current.surfaceColor()),
                            disabledCheckedBorderColor = Color.Transparent,
                            disabledUncheckedBorderColor = Color.Transparent
                        ),
                    )
                },
                shapes = ListItemDefaults.segmentedShapes(1, 3)
            )
        }

        item {
            OnboardPreference(
                onClick = {
                    preferences.edit { putBoolean(IGNORE_ARTICLES_WHEN_SORTING, !ignoreArticles) }
                    hapticFeedback.performHapticFeedback(
                        HapticFeedbackType.ToggleOn
                    )
                },
                title = stringResource(R.string.ignore_articles_when_sorting_title),
                trailingContent = {
                    Switch(
                        checked = ignoreArticles,
                        onCheckedChange = null,
                        colors = SwitchDefaults.colors(
                            checkedIconColor = Color(LocalContext.current.primaryColor()),
                            checkedThumbColor = Color(LocalContext.current.surfaceColor()),
                            checkedTrackColor = Color(LocalContext.current.primaryColor()),
                            uncheckedIconColor = Color(LocalContext.current.primaryColor()),
                            uncheckedThumbColor = Color(LocalContext.current.surfaceColor()),
                            uncheckedTrackColor = Color(LocalContext.current.primaryColor()),
                            disabledCheckedIconColor = Color(LocalContext.current.primaryColor()),
                            disabledCheckedThumbColor = Color(LocalContext.current.surfaceColor()).copy(0.5f),
                            disabledCheckedTrackColor = Color(LocalContext.current.primaryColor()).copy(0.5f),
                            disabledUncheckedIconColor = Color(LocalContext.current.primaryColor()),
                            disabledUncheckedThumbColor = Color(LocalContext.current.surfaceColor()).copy(0.5f),
                            disabledUncheckedTrackColor = Color(LocalContext.current.primaryColor()).copy(0.5f),
                            checkedBorderColor = Color(LocalContext.current.surfaceColor()),
                            uncheckedBorderColor = Color(LocalContext.current.surfaceColor()),
                            disabledCheckedBorderColor = Color.Transparent,
                            disabledUncheckedBorderColor = Color.Transparent
                        ),
                    )
                },
                shapes = ListItemDefaults.segmentedShapes(2, 3)
            )
        }

        item { Spacer(modifier = Modifier.height(24.dp)) }

        item {
            Box(Modifier.fillMaxWidth()) {
                Text(
                    text = stringResource(R.string.initial_configuration_note),
                    style = MaterialTheme.typography.bodySmall,
                    color = Color(LocalContext.current.primaryColor()),
                    modifier = Modifier.align(Alignment.Center)
                )
            }
        }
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
    backButton: @Composable () -> Unit = {
        if (canGoBack) {
            IconButton(
                onClick = onBackClick,
                colors = IconButtonColors(
                    containerColor = Color(LocalContext.current.primaryColor()),
                    contentColor = Color(LocalContext.current.surfaceColor()),
                    disabledContainerColor = Color(LocalContext.current.primaryColor()).copy(0.5f),
                    disabledContentColor = Color(LocalContext.current.surfaceColor()).copy(0.5f)
                ),
                modifier = modifier
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_back_24dp),
                    contentDescription = stringResource(R.string.back_action),
                    tint = Color(LocalContext.current.surfaceColor())
                )
            }
        }
    },
    continueButton: @Composable () -> Unit = {
        ContinueButton(
            onClick = onContinueClick,
            text = stringResource(R.string.continue_action),
            enabled = canGoForward
        )
    },
    content: LazyListScope.() -> Unit
) {
    val configuration = LocalConfiguration.current
    val isLandscape = configuration.orientation == Configuration.ORIENTATION_LANDSCAPE

    if (isLandscape) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(24.dp),
            verticalAlignment = Alignment.CenterVertically,
            modifier = modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .padding(horizontal = 24.dp, vertical = 16.dp)
        ) {
            backButton()
            LazyColumn(
                contentPadding = PaddingValues(vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap),
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            ) {
                item { OnboardHeader(title, description) }
                item { Spacer(modifier = Modifier.height(24.dp)) }
                content()
            }
            continueButton()
        }
    } else {
        val density = LocalDensity.current
        val safeDrawingPadding = WindowInsets.safeDrawing.asPaddingValues(density)

        var buttonHeightInPx by remember { mutableIntStateOf(0) }
        val listPaddingBottom = with(density) { buttonHeightInPx.toDp() } + 32.dp

        Box(
            modifier = modifier
                .fillMaxSize()
                .padding(horizontal = 20.dp)
        ) {
            LazyColumn(
                contentPadding = safeDrawingPadding + PaddingValues(top = 16.dp, bottom = listPaddingBottom),
                verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap),
                modifier = Modifier.fillMaxWidth()
            ) {
                item {
                    Box(Modifier.align(Alignment.CenterStart)) {
                        backButton()
                    }
                }
                item { Spacer(Modifier.height(12.dp)) }
                item { OnboardHeader(title, description) }
                item { Spacer(Modifier.height(24.dp)) }
                content()
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .safeDrawingPadding()
                    .padding(bottom = 16.dp)
                    .onGloballyPositioned {
                        if (buttonHeightInPx == 0) {
                            buttonHeightInPx = it.size.height
                        }
                    }
                    .align(Alignment.BottomCenter)
            ) {
                continueButton()
            }
        }
    }
}

@Composable
private fun ContinueButton(
    onClick: () -> Unit,
    text: String,
    modifier: Modifier = Modifier,
    enabled: Boolean = true
) {
    val configuration = LocalConfiguration.current
    val isLandscape = configuration.orientation == Configuration.ORIENTATION_LANDSCAPE
    if (isLandscape) {
        FilledIconButton(
            onClick = onClick,
            enabled = enabled,
            colors = IconButtonColors(
                containerColor = Color(LocalContext.current.primaryColor()),
                contentColor = Color(LocalContext.current.surfaceColor()),
                disabledContainerColor = Color(LocalContext.current.primaryColor()).copy(0.5f),
                disabledContentColor = Color(LocalContext.current.surfaceColor()).copy(0.5f),
            ),
            modifier = modifier.size(IconButtonDefaults.largeContainerSize())
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_arrow_forward_24dp),
                contentDescription = text,
                modifier = Modifier.size(IconButtonDefaults.largeIconSize)
            )
        }
    } else {
        Button(
            onClick = onClick,
            enabled = enabled,
            shape = RoundedCornerShape(50),
            border = BorderStroke(2.dp, Color(LocalContext.current.surfaceColor())),
            colors = ButtonColors(
                containerColor = Color(LocalContext.current.primaryColor()),
                contentColor = Color(LocalContext.current.surfaceColor()),
                disabledContainerColor = Color(LocalContext.current.primaryColor()).copy(0.5f),
                disabledContentColor = Color(LocalContext.current.surfaceColor()).copy(0.5f),
            ),
            contentPadding = PaddingValues(horizontal = 24.dp, vertical = 16.dp),
            modifier = modifier
                .fillMaxWidth()
                .height(56.dp)
        ) {
            Text(
                text = text,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold
            )
            Spacer(modifier = Modifier.width(8.dp))
            Icon(
                painter = painterResource(R.drawable.ic_arrow_forward_24dp),
                contentDescription = null,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

@Composable
private fun OnboardPreference(
    onClick: () -> Unit,
    title: String,
    shapes: ListItemShapes,
    modifier: Modifier = Modifier,
    leadingIcon: Painter? = null,
    supportingContent: @Composable (() -> Unit)? = null,
    trailingContent: @Composable (() -> Unit)? = null,
    summary: String? = null
) {
    SegmentedListItem(
        onClick = onClick,
        shapes = shapes,
        colors = ListItemDefaults.segmentedColors(
            containerColor = Color(LocalContext.current.primaryColor())
        ),
        leadingContent = {
            if (leadingIcon != null) {
                Icon(
                    painter = leadingIcon,
                    contentDescription = null
                )
            }
        },
        trailingContent = trailingContent,
        supportingContent = supportingContent,
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(vertical = 8.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = Color(LocalContext.current.surfaceColor()),
                fontWeight = FontWeight.SemiBold
            )
            if (!summary.isNullOrEmpty()) {
                Text(
                    text = summary,
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color(LocalContext.current.surfaceColor())
                )
            }
        }
    }
}

@Composable
private fun OnboardHeader(
    title: String,
    description: String,
    modifier: Modifier = Modifier
) {
    val configuration = LocalConfiguration.current
    Column(
        verticalArrangement = if (configuration.orientation == Configuration.ORIENTATION_PORTRAIT)
            Arrangement.spacedBy(8.dp)
        else Arrangement.Top,
        modifier = modifier
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold,
            color = Color(LocalContext.current.primaryColor()),
            modifier = Modifier.padding(horizontal = 8.dp)
        )

        Text(
            text = description,
            style = MaterialTheme.typography.bodyMedium,
            color = Color(LocalContext.current.primaryColor()),
            modifier = Modifier.padding(horizontal = 8.dp)
        )
    }
}

@Composable
private fun WelcomeAppContent(
    progress: Float,
    modifier: Modifier = Modifier
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.Center
    ) {
        Surface(
            shape = RoundedCornerShape(32.dp),
            color = Color(LocalContext.current.primaryColor()),
            modifier = Modifier
                .size(100.dp)
                .graphicsLayer {
                    alpha = progress.coerceIn(0f, 1f)
                    scaleX = 0.6f + (0.4f * progress)
                    scaleY = 0.6f + (0.4f * progress)
                }
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier.fillMaxSize()
            ) {
                Icon(
                    painter = painterResource(R.drawable.icon_web),
                    contentDescription = null,
                    tint = Color(LocalContext.current.surfaceColor()),
                    modifier = Modifier.size(54.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(36.dp))

        Text(
            text = stringResource(R.string.welcome_to),
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Medium,
            color = Color(LocalContext.current.primaryColor()),
            modifier = Modifier.graphicsLayer {
                alpha = (progress * 1.3f - 0.2f).coerceIn(0f, 1f)
                translationY = (1f - progress) * 30f
            }
        )

        Spacer(modifier = Modifier.height(6.dp))

        Text(
            text = stringResource(R.string.app_name),
            style = MaterialTheme.typography.displayMedium,
            fontWeight = FontWeight.Bold,
            color = Color(LocalContext.current.primaryColor()),
            textAlign = TextAlign.Center,
            modifier = Modifier.graphicsLayer {
                alpha = (progress * 1.5f - 0.3f).coerceIn(0f, 1f)
                translationY = (1f - progress) * 40f
            }
        )

        Spacer(modifier = Modifier.height(16.dp))
    }
}

private data class PermissionItemData(
    val title: Int,
    val description: Int,
    val icon: Int,
    val isGranted: Boolean,
    val onRequest: () -> Unit
)

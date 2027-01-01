package com.ttop.audiodeck.ui.component.compose

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.view.RoundedCorner
import android.view.View
import android.view.Window
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheetProperties
import androidx.compose.material3.ProvideTextStyle
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.rememberNestedScrollInteropConnection
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogWindowProvider
import androidx.compose.ui.window.SecureFlagPolicy
import androidx.coordinatorlayout.widget.CoordinatorLayout
import androidx.core.view.WindowCompat
import androidx.fragment.app.DialogFragment
import androidx.fragment.app.Fragment
import androidx.fragment.app.FragmentManager
import com.google.android.material.bottomsheet.BottomSheetBehavior
import com.ttop.audiodeck.core.model.player.PlayerColorScheme
import com.ttop.audiodeck.extensions.isTablet
import com.ttop.audiodeck.ui.component.base.AbsThemeActivity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

val LocalBottomSheetBehavior = compositionLocalOf<BottomSheetBehavior<*>?> { null }

/**
 * Automatically resolves the hardware bottom display corner radius for bottom sheets using
 * [android.view.WindowInsets.getRoundedCorner], adapting dynamically across devices and foldables.
 * Returns `0.dp` on tablets and in Compose previews.
 */
@Composable
fun rememberDeviceBottomCornerRadius(
    context: Context = LocalContext.current
): Dp {
    if (LocalInspectionMode.current || context.isTablet()) return 0.dp

    val view = LocalView.current
    val configuration = LocalConfiguration.current
    val density = LocalDensity.current

    var radiusPx by remember(view, configuration) {
        mutableIntStateOf(resolveBottomRoundedCornerRadiusPx(view, context))
    }

    DisposableEffect(view, configuration) {
        val current = resolveBottomRoundedCornerRadiusPx(view, context)
        if (current != radiusPx) {
            radiusPx = current
        }
        val listener = object : View.OnAttachStateChangeListener {
            override fun onViewAttachedToWindow(v: View) {
                radiusPx = resolveBottomRoundedCornerRadiusPx(v, context)
            }

            override fun onViewDetachedFromWindow(v: View) = Unit
        }
        view.addOnAttachStateChangeListener(listener)
        onDispose {
            view.removeOnAttachStateChangeListener(listener)
        }
    }

    return with(density) { radiusPx.toDp() }
}

private fun resolveBottomRoundedCornerRadiusPx(view: View, context: Context): Int {
    val insets = view.rootWindowInsets ?: context.unwrapActivity()?.window?.decorView?.rootWindowInsets
        ?: return 0
    val bottomLeft = insets.getRoundedCorner(RoundedCorner.POSITION_BOTTOM_LEFT)?.radius ?: 0
    val bottomRight = insets.getRoundedCorner(RoundedCorner.POSITION_BOTTOM_RIGHT)?.radius ?: 0
    return maxOf(bottomLeft, bottomRight)
}

private tailrec fun Context.unwrapActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.unwrapActivity()
    else -> null
}

/**
 * Builds [ModalBottomSheetProperties] whose status & navigation bar icon luminance matches
 * the host Activity's current system bar appearance so opening a Compose `ModalBottomSheet`
 * never flips status bar colors.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun rememberHostModalBottomSheetProperties(
    securePolicy: SecureFlagPolicy = SecureFlagPolicy.Inherit,
    shouldDismissOnBackPress: Boolean = true,
    shouldDismissOnClickOutside: Boolean = true
): ModalBottomSheetProperties {
    if (LocalInspectionMode.current) {
        return remember(securePolicy, shouldDismissOnBackPress, shouldDismissOnClickOutside) {
            ModalBottomSheetProperties(
                securePolicy = securePolicy,
                shouldDismissOnBackPress = shouldDismissOnBackPress,
                shouldDismissOnClickOutside = shouldDismissOnClickOutside
            )
        }
    }

    val context = LocalContext.current
    val fallbackLight = !isSystemInDarkTheme()
    val hostActivity = remember(context) { context.unwrapActivity() }
    val hostBarAppearance = resolveHostSystemBarAppearance(
        hostActivity = hostActivity,
        fallbackLight = fallbackLight
    )
    val isLightStatusBars = hostBarAppearance.first
    val isLightNavigationBars = hostBarAppearance.second

    return remember(
        isLightStatusBars,
        isLightNavigationBars,
        securePolicy,
        shouldDismissOnBackPress,
        shouldDismissOnClickOutside
    ) {
        ModalBottomSheetProperties(
            isAppearanceLightStatusBars = isLightStatusBars,
            isAppearanceLightNavigationBars = isLightNavigationBars,
            securePolicy = securePolicy,
            shouldDismissOnBackPress = shouldDismissOnBackPress,
            shouldDismissOnClickOutside = shouldDismissOnClickOutside
        )
    }
}

/**
 * Syncs a dialog / bottom sheet window's status and navigation bar appearance with the host
 * Activity so opening a dialog or bottom sheet never alters the system bar colors.
 */
@Composable
fun SyncDialogSystemBarsEffect() {
    if (LocalInspectionMode.current) return
    val view = LocalView.current
    val context = LocalContext.current
    val hostActivity = remember(context) { context.unwrapActivity() }

    SideEffect {
        val dialogWindow = findDialogWindow(view) ?: return@SideEffect
        syncDialogWindowWithHostActivity(dialogWindow, hostActivity)
    }
}

private fun resolveHostSystemBarAppearance(
    hostActivity: Activity?,
    fallbackLight: Boolean
): Pair<Boolean, Boolean> {
    if (hostActivity is AbsThemeActivity) {
        return hostActivity.isLightStatusBarAppearance to hostActivity.isLightNavigationBarAppearance
    }
    val hostWindow = hostActivity?.window ?: return fallbackLight to fallbackLight
    val hostController = WindowCompat.getInsetsController(hostWindow, hostWindow.decorView)
    return hostController.isAppearanceLightStatusBars to hostController.isAppearanceLightNavigationBars
}

private fun syncDialogWindowWithHostActivity(dialogWindow: Window, hostActivity: Activity?) {
    if (hostActivity is AbsThemeActivity) {
        hostActivity.syncDialogWindowSystemBars(dialogWindow)
        return
    }
    val hostWindow = hostActivity?.window ?: return
    val hostController = WindowCompat.getInsetsController(hostWindow, hostWindow.decorView)
    val dialogController = WindowCompat.getInsetsController(dialogWindow, dialogWindow.decorView)
    val lightStatus = hostController.isAppearanceLightStatusBars
    val lightNav = hostController.isAppearanceLightNavigationBars
    if (dialogController.isAppearanceLightStatusBars != lightStatus) {
        dialogController.isAppearanceLightStatusBars = lightStatus
    }
    if (dialogController.isAppearanceLightNavigationBars != lightNav) {
        dialogController.isAppearanceLightNavigationBars = lightNav
    }
    if (dialogWindow.isNavigationBarContrastEnforced) {
        dialogWindow.isNavigationBarContrastEnforced = false
    }
}

private fun findDialogWindow(view: View): Window? {
    var parent = view.parent
    while (parent != null) {
        if (parent is DialogWindowProvider) {
            return parent.window
        }
        parent = (parent as? View)?.parent
    }
    return runCatching {
        (FragmentManager.findFragment<Fragment>(view) as? DialogFragment)?.dialog?.window
    }.getOrNull()
}

interface BottomSheetDialogScope {
    val nestedScrollInteropConnection: NestedScrollConnection

    @Composable
    fun Modifier.bottomSheetScrollable(
        scope: CoroutineScope,
        nestedScrollConnection: NestedScrollConnection
    ): Modifier
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BottomSheetDialogSurface(
    playerColorScheme: PlayerColorScheme,
    isFromPlayer: Boolean,
    modifier: Modifier = Modifier,
    columnGap: Dp = 30.dp,
    dragHandle: @Composable ColumnScope.() -> Unit = {
        BottomSheetDefaults.DragHandle(
            Modifier.align(Alignment.CenterHorizontally),
            color = if (isFromPlayer) {
                playerColorScheme.primary
            } else {
                MaterialTheme.colorScheme.primary
            }
        )
    },
    title: @Composable (ColumnScope.() -> Unit)? = null,
    footer: @Composable (ColumnScope.() -> Unit)? = null,
    titleStyle: TextStyle = MaterialTheme.typography.headlineMediumEmphasized.copy(
        fontWeight = FontWeight.SemiBold
    ),
    bottomCornerRadiusOverride: Dp? = null,
    content: @Composable BottomSheetDialogScope.() -> Unit
) {
    val context = LocalContext.current
    val view = LocalView.current
    LaunchedEffect(view) {
        try {
            var current: View? = view
            while (current != null && current.parent is View) {
                val parent = current.parent as View
                if (parent is CoordinatorLayout) {
                    current.setBackgroundColor(android.graphics.Color.TRANSPARENT)
                    break
                }
                current = parent
            }
        } catch (_: Exception) {}
    }

    SyncDialogSystemBarsEffect()

    val resolvedBottomCorner = bottomCornerRadiusOverride ?: rememberDeviceBottomCornerRadius(context)
    val sheetSurfaceColor = if (isFromPlayer) playerColorScheme.surface else MaterialTheme.colorScheme.surface
    val sheetPrimaryColor = if (isFromPlayer) playerColorScheme.primary else MaterialTheme.colorScheme.primary

    Surface(
        modifier = modifier.fillMaxWidth(),
        color = sheetSurfaceColor,
        border = BorderStroke(4.dp, sheetPrimaryColor),
        shape = RoundedCornerShape(
            bottomStart = resolvedBottomCorner,
            bottomEnd = resolvedBottomCorner,
            topStart = 28.dp,
            topEnd = 28.dp
        ),
    ) {
        val bottomSheetBehavior = rememberBottomSheetBehavior()
        CompositionLocalProvider(LocalBottomSheetBehavior provides bottomSheetBehavior) {
            with(rememberBottomSheetDialogScope()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .wrapContentHeight()
                        .nestedScroll(nestedScrollInteropConnection)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = if (title != null || footer == null) columnGap else 0.dp)
                            .bottomSheetScrollable(
                                scope = rememberCoroutineScope(),
                                nestedScrollConnection = nestedScrollInteropConnection
                            ),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        dragHandle()
                        if (title != null) {
                            ProvideTextStyle(titleStyle) { title() }
                        }
                    }
                    if (footer != null) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f, fill = false)
                        ) {
                            content()
                        }
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .navigationBarsPadding()
                                .padding(top = columnGap, bottom = 12.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            ProvideTextStyle(titleStyle) { footer() }
                        }
                    } else {
                        content()
                    }
                }
            }
        }
    }
}

@Composable
private fun rememberBottomSheetBehavior(view: View = LocalView.current): BottomSheetBehavior<*>? {
    return remember(view) {
        try {
            var current: View? = view
            while (current != null && current.parent is View) {
                val parent = current.parent as View
                if (parent is CoordinatorLayout) {
                    return@remember BottomSheetBehavior.from(current)
                }
                current = parent
            }
            null
        } catch (_: IllegalArgumentException) {
            null
        }
    }
}

@Composable
private fun rememberBottomSheetDialogScope(): BottomSheetDialogScope {
    val nestedScrollInteropConnection = rememberNestedScrollInteropConnection()
    return remember { BottomSheetDialogScopeInstance(nestedScrollInteropConnection) }
}

private class BottomSheetDialogScopeInstance(
    override val nestedScrollInteropConnection: NestedScrollConnection
) : BottomSheetDialogScope {
    @Composable
    override fun Modifier.bottomSheetScrollable(
        scope: CoroutineScope,
        nestedScrollConnection: NestedScrollConnection
    ): Modifier {
        return pointerInput(Unit) {
            detectVerticalDragGestures(
                onDragEnd = {
                    scope.launch {
                        nestedScrollConnection.onPostFling(
                            consumed = Velocity.Zero,
                            available = Velocity.Zero
                        )
                    }
                }
            ) { _, dragAmount ->
                nestedScrollConnection.onPreScroll(
                    available = Offset(0f, dragAmount),
                    source = NestedScrollSource.UserInput
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ShuffleBottomSheetDialogSurface(
    modifier: Modifier = Modifier,
    context: Context = LocalContext.current,
    dragHandle: @Composable ColumnScope.() -> Unit = {
        BottomSheetDefaults.DragHandle(
            Modifier.align(Alignment.CenterHorizontally),
            color = MaterialTheme.colorScheme.primary
        )
    },
    title: @Composable (ColumnScope.() -> Unit)? = null,
    titleStyle: TextStyle = MaterialTheme.typography.headlineMediumEmphasized.copy(
        fontWeight = FontWeight.SemiBold
    ),
    content: @Composable BottomSheetDialogScope.() -> Unit
) {
    val view = LocalView.current
    LaunchedEffect(view) {
        try {
            var current: View? = view
            while (current != null && current.parent is View) {
                val parent = current.parent as View
                if (parent is CoordinatorLayout) {
                    current.setBackgroundColor(android.graphics.Color.TRANSPARENT)
                    break
                }
                current = parent
            }
        } catch (_: Exception) {}
    }

    SyncDialogSystemBarsEffect()

    val resolvedBottomCorner = rememberDeviceBottomCornerRadius(context)
    val sheetSurfaceColor = MaterialTheme.colorScheme.surface
    val sheetPrimaryColor = MaterialTheme.colorScheme.primary

    Surface(
        modifier = modifier.fillMaxWidth(),
        color = sheetSurfaceColor,
        border = BorderStroke(4.dp, sheetPrimaryColor),
        shape = RoundedCornerShape(
            bottomStart = resolvedBottomCorner,
            bottomEnd = resolvedBottomCorner,
            topStart = 28.dp,
            topEnd = 28.dp
        ),
    ) {
        val bottomSheetBehavior = rememberBottomSheetBehavior()
        CompositionLocalProvider(LocalBottomSheetBehavior provides bottomSheetBehavior) {
            with(rememberBottomSheetDialogScope()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .wrapContentHeight()
                        .nestedScroll(nestedScrollInteropConnection)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .bottomSheetScrollable(
                                scope = rememberCoroutineScope(),
                                nestedScrollConnection = nestedScrollInteropConnection
                            ),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        dragHandle()
                        if (title != null) {
                            ProvideTextStyle(titleStyle) { title() }
                        }
                    }
                    content()
                }
            }
        }
    }
}
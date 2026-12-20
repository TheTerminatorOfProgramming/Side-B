package com.ttop.audiodeck.ui.component.compose

import android.content.Context
import android.view.View
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.gestures.detectVerticalDragGestures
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
import androidx.compose.material3.ProvideTextStyle
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.rememberNestedScrollInteropConnection
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import androidx.coordinatorlayout.widget.CoordinatorLayout
import com.google.android.material.bottomsheet.BottomSheetBehavior
import com.ttop.audiodeck.core.model.player.PlayerColorScheme
import com.ttop.audiodeck.extensions.isTablet
import com.ttop.audiodeck.extensions.resources.primaryColor
import com.ttop.audiodeck.extensions.resources.surfaceColor
import com.ttop.audiodeck.util.Preferences
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

val LocalBottomSheetBehavior = compositionLocalOf<BottomSheetBehavior<*>?> { null }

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

    ApplyDialogWindowUiEffect()

    val resolvedBottomCorner = bottomCornerRadiusOverride
        ?: if (context.isTablet()) 0.dp else Preferences.bottomSheetCornerRadius.dp
    val sheetSurfaceColor = if (isFromPlayer) playerColorScheme.surface else MaterialTheme.colorScheme.surface
    val sheetPrimaryColor = if (isFromPlayer) playerColorScheme.primary else MaterialTheme.colorScheme.primary

    UiEffectSurface(
        modifier = modifier.fillMaxWidth(),
        baseColor = sheetSurfaceColor,
        accentColor = sheetPrimaryColor,
        defaultBorder = BorderStroke(4.dp, sheetPrimaryColor),
        cornerRadiusHintDp = 28.dp,
        isBottomSheet = true,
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

    ApplyDialogWindowUiEffect()

    val sheetSurfaceColor = Color(context.surfaceColor())
    val sheetPrimaryColor = Color(context.primaryColor())

    UiEffectSurface(
        modifier = modifier.fillMaxWidth(),
        baseColor = sheetSurfaceColor,
        accentColor = sheetPrimaryColor,
        defaultBorder = BorderStroke(4.dp, sheetPrimaryColor),
        cornerRadiusHintDp = 28.dp,
        isBottomSheet = true,
        shape = RoundedCornerShape(
            bottomStart = if (context.isTablet()) 0.dp else Preferences.bottomSheetCornerRadius.dp,
            bottomEnd = if (context.isTablet()) 0.dp else Preferences.bottomSheetCornerRadius.dp,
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
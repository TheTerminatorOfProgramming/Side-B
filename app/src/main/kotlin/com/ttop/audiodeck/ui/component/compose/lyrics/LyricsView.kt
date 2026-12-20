package com.ttop.audiodeck.ui.component.compose.lyrics

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.EaseInOut
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.StartOffset
import androidx.compose.animation.core.StartOffsetType
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.animateScrollBy
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculateCentroidSize
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.collectIsDraggedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.changedToDown
import androidx.compose.ui.input.pointer.changedToUp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChanged
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.rememberNestedScrollInteropConnection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ttop.audiodeck.R
import com.ttop.audiodeck.core.model.lyrics.LyricsViewSettings
import com.ttop.audiodeck.core.model.lyrics.LyricsViewState
import com.ttop.audiodeck.core.model.theme.NowPlayingScreen
import com.ttop.audiodeck.data.model.lyrics.SyncedLyrics
import com.ttop.audiodeck.ui.component.compose.decoration.FadingEdges
import com.ttop.audiodeck.ui.component.compose.decoration.fadingEdges
import com.ttop.audiodeck.util.Preferences
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.time.Duration.Companion.milliseconds

internal fun computeCenteredLyricTargetOffset(
    viewportStartOffset: Int,
    viewportEndOffset: Int,
    itemSize: Int
): Float {
    val viewportCenter = (viewportStartOffset + viewportEndOffset) / 2f
    return viewportCenter - itemSize / 2f
}

internal fun computePinchedLyricsFontSize(
    currentSizeSp: Float,
    zoomChange: Float,
    minSizeSp: Float = LyricsViewSettings.MIN_FONT_SIZE.toFloat(),
    maxSizeSp: Float = LyricsViewSettings.MAX_FONT_SIZE.toFloat()
): Float {
    if (!zoomChange.isFinite() || zoomChange <= 0f) {
        return currentSizeSp.coerceIn(minSizeSp, maxSizeSp)
    }
    return (currentSizeSp * zoomChange).coerceIn(minSizeSp, maxSizeSp)
}

/**
 * Intercepts two-finger pinch-in / pinch-out gestures in [PointerEventPass.Initial] to smoothly
 * scale lyrics font size while leaving all single-finger scrolling and tap gestures untouched.
 */
@Composable
fun Modifier.lyricsPinchToZoom(
    enabled: Boolean,
    currentFontSizeSp: Float,
    minFontSizeSp: Float = LyricsViewSettings.MIN_FONT_SIZE.toFloat(),
    maxFontSizeSp: Float = LyricsViewSettings.MAX_FONT_SIZE.toFloat(),
    onPinchStart: (initialSizeSp: Float) -> Unit = {},
    onFontSizeChange: (newSizeSp: Float) -> Unit,
    onPinchEnd: (finalSizeSp: Int) -> Unit
): Modifier {
    if (!enabled) return this

    val latestFontSizeSp by rememberUpdatedState(currentFontSizeSp)
    val latestOnStart by rememberUpdatedState(onPinchStart)
    val latestOnChange by rememberUpdatedState(onFontSizeChange)
    val latestOnEnd by rememberUpdatedState(onPinchEnd)

    return this.pointerInput(minFontSizeSp, maxFontSizeSp) {
        awaitEachGesture {
            awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
            var zoom = 1f
            var hadMultiTouch = false
            var pastTouchSlop = false
            var activeFontSize = latestFontSizeSp.coerceIn(minFontSizeSp, maxFontSizeSp)
            val touchSlop = viewConfiguration.touchSlop

            do {
                val event = awaitPointerEvent(pass = PointerEventPass.Initial)
                val pressedCount = event.changes.count { it.pressed }

                if (pressedCount >= 2) {
                    hadMultiTouch = true
                    val zoomChange = event.calculateZoom()
                    if (!pastTouchSlop) {
                        zoom *= zoomChange
                        val centroidSize = event.calculateCentroidSize(useCurrent = false)
                        val zoomMotion = abs(1f - zoom) * centroidSize
                        if (zoomMotion > touchSlop) {
                            pastTouchSlop = true
                            activeFontSize = latestFontSizeSp.coerceIn(minFontSizeSp, maxFontSizeSp)
                            latestOnStart(activeFontSize)
                            activeFontSize = computePinchedLyricsFontSize(
                                currentSizeSp = activeFontSize,
                                zoomChange = zoom,
                                minSizeSp = minFontSizeSp,
                                maxSizeSp = maxFontSizeSp
                            )
                            latestOnChange(activeFontSize)
                        }
                    } else if (zoomChange != 1f) {
                        activeFontSize = computePinchedLyricsFontSize(
                            currentSizeSp = activeFontSize,
                            zoomChange = zoomChange,
                            minSizeSp = minFontSizeSp,
                            maxSizeSp = maxFontSizeSp
                        )
                        latestOnChange(activeFontSize)
                    }

                    event.changes.forEach { change ->
                        if (change.positionChanged() || change.changedToDown() || change.changedToUp()) {
                            change.consume()
                        }
                    }
                } else if (hadMultiTouch) {
                    event.changes.forEach { change ->
                        change.consume()
                    }
                }
            } while (event.changes.any { it.pressed })

            if (pastTouchSlop) {
                latestOnEnd(
                    activeFontSize.roundToInt().coerceIn(
                        minFontSizeSp.roundToInt(),
                        maxFontSizeSp.roundToInt()
                    )
                )
            }
        }
    }
}

class LyricsPinchZoomHolder(
    val effectiveSettings: LyricsViewSettings,
    val showIndicator: Boolean,
    val indicatorSizeSp: Int,
    val modifier: Modifier
)

@Composable
fun rememberLyricsPinchZoom(
    enabled: Boolean,
    isSynced: Boolean,
    canPinch: Boolean,
    settings: LyricsViewSettings,
    onCommitFontSize: (isSynced: Boolean, sizeSp: Int) -> Unit
): LyricsPinchZoomHolder {
    val hapticFeedback = LocalHapticFeedback.current
    val baseFontSizeSp = if (isSynced) settings.syncedStyle.fontSize.value else settings.unsyncedStyle.fontSize.value
    var pinchPreviewSizeSp by remember(isSynced, canPinch) { mutableStateOf<Float?>(null) }
    var isPinching by remember(isSynced, canPinch) { mutableStateOf(false) }
    var showIndicator by remember(isSynced, canPinch) { mutableStateOf(false) }
    var indicatorSizeSp by remember(isSynced, canPinch) {
        mutableIntStateOf(
            baseFontSizeSp.roundToInt().coerceIn(
                LyricsViewSettings.MIN_FONT_SIZE,
                LyricsViewSettings.MAX_FONT_SIZE
            )
        )
    }

    LaunchedEffect(isPinching, indicatorSizeSp) {
        if (!isPinching && showIndicator) {
            delay(900L.milliseconds)
            showIndicator = false
        }
    }

    val effectiveSettings = remember(settings, pinchPreviewSizeSp, isSynced) {
        val preview = pinchPreviewSizeSp ?: return@remember settings
        if (isSynced) {
            settings.copy(syncedStyle = settings.syncedStyle.copy(fontSize = preview.sp))
        } else {
            settings.copy(unsyncedStyle = settings.unsyncedStyle.copy(fontSize = preview.sp))
        }
    }

    val pinchModifier = Modifier.lyricsPinchToZoom(
        enabled = enabled && canPinch,
        currentFontSizeSp = pinchPreviewSizeSp ?: baseFontSizeSp,
        onPinchStart = { initialSize ->
            isPinching = true
            pinchPreviewSizeSp = initialSize
            indicatorSizeSp = initialSize.roundToInt().coerceIn(
                LyricsViewSettings.MIN_FONT_SIZE,
                LyricsViewSettings.MAX_FONT_SIZE
            )
            showIndicator = true
        },
        onFontSizeChange = { newSize ->
            pinchPreviewSizeSp = newSize
            val rounded = newSize.roundToInt().coerceIn(
                LyricsViewSettings.MIN_FONT_SIZE,
                LyricsViewSettings.MAX_FONT_SIZE
            )
            if (rounded != indicatorSizeSp) {
                indicatorSizeSp = rounded
                hapticFeedback.performHapticFeedback(HapticFeedbackType.SegmentFrequentTick)
            }
            showIndicator = true
        },
        onPinchEnd = { finalSize ->
            indicatorSizeSp = finalSize
            onCommitFontSize(isSynced, finalSize)
            pinchPreviewSizeSp = null
            isPinching = false
        }
    )

    return LyricsPinchZoomHolder(
        effectiveSettings = effectiveSettings,
        showIndicator = showIndicator,
        indicatorSizeSp = indicatorSizeSp,
        modifier = pinchModifier
    )
}

@Composable
fun LyricsPinchSizeIndicator(
    visible: Boolean,
    sizeSp: Int,
    containerColor: Color,
    contentColor: Color,
    modifier: Modifier = Modifier
) {
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(tween(150)),
        exit = fadeOut(tween(250)),
        modifier = modifier
    ) {
        Box(
            modifier = Modifier
                .background(containerColor.copy(alpha = 0.92f), RoundedCornerShape(20.dp))
                .padding(horizontal = 14.dp, vertical = 6.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = stringResource(R.string.lyrics_font_size_sp_value, sizeSp),
                color = contentColor,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
fun LyricsView(
    state: LyricsViewState,
    settings: LyricsViewSettings,
    contentPadding: PaddingValues,
    fadingEdges: FadingEdges,
    contentColor: Color,
    modifier: Modifier = Modifier,
    onSeekTo: (Long) -> Unit,
    onDoubleTap: (() -> Unit)? = null,
    onLongPress: (() -> Unit)? = null
) {
    val textStyle = settings.syncedStyle

    val listState = rememberLazyListState()
    val isInDragGesture by listState.interactionSource.collectIsDraggedAsState()
    val viewportHeight by remember {
        derivedStateOf { listState.layoutInfo.viewportSize.height }
    }

    val lineSpacing = 50.dp

    LaunchedEffect(state.currentLineIndex, viewportHeight) {
        if (state.currentLineIndex >= 0 && viewportHeight > 0 && !isInDragGesture) {
            val layoutInfo = listState.layoutInfo
            val activeItem = layoutInfo.visibleItemsInfo.find { it.index == state.currentLineIndex }
            val durationMillis = run {
                (state.lyrics?.lines?.getOrNull(state.currentLineIndex + 1)?.start ?: 0) -
                    (state.lyrics?.lines?.getOrNull(state.currentLineIndex)?.start ?: 0)
            }.let {
                (it / 2).coerceIn(100, 1000).toInt()
            }
            if (activeItem != null) {
                val targetOffset = computeCenteredLyricTargetOffset(
                    viewportStartOffset = layoutInfo.viewportStartOffset,
                    viewportEndOffset = layoutInfo.viewportEndOffset,
                    itemSize = activeItem.size
                )
                listState.animateScrollBy(
                    value = activeItem.offset - targetOffset,
                    animationSpec = tween(
                        durationMillis = durationMillis,
                        easing = FastOutSlowInEasing
                    )
                )
            } else {
                val avgItemHeight = layoutInfo.visibleItemsInfo
                    .takeIf { it.isNotEmpty() }
                    ?.map { it.size }
                    ?.average()
                    ?.roundToInt()
                    ?: 0
                val targetOffset = computeCenteredLyricTargetOffset(
                    viewportStartOffset = layoutInfo.viewportStartOffset,
                    viewportEndOffset = layoutInfo.viewportEndOffset,
                    itemSize = avgItemHeight
                )
                listState.animateScrollToItem(
                    index = state.currentLineIndex,
                    scrollOffset = (-targetOffset).roundToInt()
                )
                val settledLayoutInfo = listState.layoutInfo
                val settledItem = settledLayoutInfo.visibleItemsInfo.find { it.index == state.currentLineIndex }
                if (settledItem != null) {
                    val settledTarget = computeCenteredLyricTargetOffset(
                        viewportStartOffset = settledLayoutInfo.viewportStartOffset,
                        viewportEndOffset = settledLayoutInfo.viewportEndOffset,
                        itemSize = settledItem.size
                    )
                    val residual = settledItem.offset - settledTarget
                    if (abs(residual) > 1f) {
                        listState.animateScrollBy(
                            value = residual,
                            animationSpec = tween(
                                durationMillis = 150,
                                easing = FastOutSlowInEasing
                            )
                        )
                    }
                }
            }
        }
    }

    val hapticFeedback = LocalHapticFeedback.current



    LazyColumn(
        state = listState,
        contentPadding = contentPadding,
        verticalArrangement = Arrangement.spacedBy(50.dp),
        modifier = modifier
            .pointerInput(Unit) {
                detectTapGestures(
                    onDoubleTap = if (onDoubleTap != null) {
                        { _ -> onDoubleTap() }
                    } else null,
                    onLongPress = if (onLongPress != null) {
                        { _ -> onLongPress() }
                    } else null
                )
            }
            .nestedScroll(rememberNestedScrollInteropConnection())
            .fadingEdges(edges = fadingEdges)
            .fillMaxSize()
    ) {
        val lines = state.lyrics?.lines ?: emptyList()
        itemsIndexed(lines, key = { _, line -> line.id }) { index, line ->
            LyricsLineView(
                selectedLine = index == state.currentLineIndex,
                contentColor = contentColor,
                progressMillis = state.position,
                line = line,
                textStyle = textStyle,
                lineSpacing = lineSpacing,
                modifier = Modifier
                    .animateItem(placementSpec = tween(durationMillis = 500)),
                onClick = {
                    hapticFeedback.performHapticFeedback(HapticFeedbackType.ContextClick)
                    onSeekTo(line.start - (state.lyrics?.offset ?: 0))
                },
                onDoubleTap = onDoubleTap,
                onLongPress = onLongPress
            )
        }
    }
}

@Composable
private fun LyricsLineView(
    selectedLine: Boolean,
    contentColor: Color,
    progressMillis: Long,
    line: SyncedLyrics.Line,
    textStyle: TextStyle,
    lineSpacing: Dp,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
    onDoubleTap: (() -> Unit)? = null,
    onLongPress: (() -> Unit)? = null
) {
    val scale by animateFloatAsState(
        targetValue = if (selectedLine) 1.1f else 1f,
        animationSpec = tween(durationMillis = 700),
        label = "current-line-scale-animation"
    )
    val textAlign = TextAlign.Center

    val transformOrigin = when (textAlign) {
        TextAlign.End -> TransformOrigin(1f, 1f)
        TextAlign.Start -> TransformOrigin(0f, 1f)
        else -> TransformOrigin.Center
    }

    val paddingValues = when (textAlign) {
        TextAlign.End -> PaddingValues(start = 32.dp, end = 8.dp)
        TextAlign.Start -> PaddingValues(start = 8.dp, end = 32.dp)
        else -> PaddingValues(horizontal = 32.dp)
    }

    val isFloatPlayer = Preferences.nowPlayingScreen == NowPlayingScreen.Card

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Box(
            modifier = modifier
                .fillMaxWidth()
                .pointerInput(Unit) {
                    detectTapGestures(
                        onTap = { onClick() },
                        onDoubleTap = if (onDoubleTap != null) {
                            { _ -> onDoubleTap() }
                        } else null,
                        onLongPress = if (onLongPress != null) {
                            { _ -> onLongPress() }
                        } else null
                    )
                }
                .padding(paddingValues)
        ) {
            if (line.isEmpty) {
                BubblesLine(
                    selectedLine = selectedLine,
                    color = contentColor,
                    fontSize = textStyle.fontSize,
                    progressMillis = progressMillis,
                    startMillis = line.start,
                    endMillis = line.end,
                    modifier = Modifier.align(
                        when (textAlign) {
                            TextAlign.End -> Alignment.CenterEnd
                            TextAlign.Center -> Alignment.Center
                            else -> Alignment.CenterStart
                        }
                    )
                )
            } else {
                Column(
                    horizontalAlignment = when (textAlign) {
                        TextAlign.End -> Alignment.End
                        TextAlign.Center -> Alignment.CenterHorizontally
                        else -> Alignment.Start
                    },
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .graphicsLayer {
                            this.transformOrigin = transformOrigin
                            scaleX = scale
                            scaleY = scale
                        }
                ) {
                    LyricsLineContentView(
                        content = line.content,
                        translatedContent = null,
                        transliterationContent = null,
                        backgroundContent = false,
                        selectedLine = selectedLine,
                        contentColor = contentColor,
                        progressMillis = progressMillis,
                        startMillis = line.start,
                        endMillis = line.end,
                        style = textStyle,
                        align = textAlign
                    )

                    if (line.content.hasBackgroundSyllables) {
                        if (line.translation?.isEmpty == false) {
                            Spacer(modifier = Modifier.height(lineSpacing))
                        }
                        LyricsLineContentView(
                            content = line.content,
                            translatedContent = null,
                            transliterationContent = null,
                            backgroundContent = true,
                            selectedLine = selectedLine,
                            contentColor = contentColor,
                            progressMillis = progressMillis,
                            startMillis = line.start,
                            endMillis = line.end,
                            style = textStyle.copy(
                                fontSize = textStyle.fontSize / 1.40f,
                                fontWeight = FontWeight.Normal
                            ),
                            align = textAlign
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun LyricsLineContentView(
    content: SyncedLyrics.TextContent,
    translatedContent: SyncedLyrics.TextContent?,
    transliterationContent: SyncedLyrics.TextContent?,
    backgroundContent: Boolean,
    selectedLine: Boolean,
    contentColor: Color,
    progressMillis: Long,
    startMillis: Long,
    endMillis: Long,
    style: TextStyle,
    align: TextAlign
) {
    val progressFraction = when {
        progressMillis < startMillis -> 0f
        progressMillis > endMillis -> 1f
        else -> ((progressMillis - startMillis).toFloat() / (endMillis - startMillis).toFloat()).coerceIn(0f, 1f)
    }

    val mainText = content.getText(backgroundContent)

    LineTextView(
        plainText = mainText,
        selectedLine = selectedLine,
        contentColor = contentColor,
        progressFraction = progressFraction,
        style = style,
        align = align
    )

    if (transliterationContent != null && !transliterationContent.isEmpty) {
        LineTextView(
            plainText = transliterationContent.getText(backgroundContent),
            selectedLine = selectedLine,
            contentColor = contentColor,
            progressFraction = progressFraction,
            style = style.copy(
                fontSize = style.fontSize / 1.40,
                fontWeight = FontWeight.Normal
            ),
            align = align
        )
    }

    if (translatedContent != null && !translatedContent.isEmpty) {
        val fontSizeDivider =
            if (transliterationContent != null && !transliterationContent.isEmpty) 1.60f else 1.40f

        LineTextView(
            plainText = translatedContent.getText(backgroundContent),
            selectedLine = selectedLine,
            contentColor = contentColor,
            progressFraction = progressFraction,
            style = style.copy(
                fontSize = style.fontSize / fontSizeDivider,
                fontWeight = FontWeight.Normal
            ),
            align = align
        )
    }
}

@Composable
private fun LineTextView(
    plainText: String,
    selectedLine: Boolean,
    contentColor: Color,
    progressFraction: Float,
    style: TextStyle,
    align: TextAlign,
    modifier: Modifier = Modifier
) {
    if (plainText.isNotBlank()) {
        LineSyncedView(
            selectedLine = selectedLine,
            progressFraction = progressFraction,
            content = plainText,
            color = contentColor,
            style = style,
            align = align,
            modifier = modifier
        )
    }
}

@Composable
private fun LineSyncedView(
    selectedLine: Boolean,
    progressFraction: Float,
    content: String,
    color: Color,
    style: TextStyle,
    align: TextAlign,
    modifier: Modifier = Modifier
) {
    var textHeight by remember { mutableFloatStateOf(0f) }

    val animatedAlpha by animateFloatAsState(
        targetValue = if (selectedLine) 1f else .4f,
        animationSpec = tween(400),
        label = "current-line-alpha-animation"
    )

    val animatedOrigin by animateFloatAsState(
        targetValue = if (selectedLine) progressFraction * textHeight else 0f,
        label = "line-gradient-origin"
    )

    val shadow = Shadow.None

    val textStyle by remember(style, color, selectedLine, animatedOrigin) {
        derivedStateOf {
            style.copy(color = color.copy(animatedAlpha))
        }
    }

    Text(
        text = content,
        style = textStyle.copy(shadow = shadow),
        textAlign = align,
        modifier = modifier
            .onGloballyPositioned {
                textHeight = it.size.height.toFloat()
            }
    )
}

/**
 * From [Lotus music player](https://github.com/dn0ne/lotus)
 */
@Composable
private fun BubblesLine(
    selectedLine: Boolean,
    color: Color,
    fontSize: TextUnit,
    progressMillis: Long,
    startMillis: Long,
    endMillis: Long,
    modifier: Modifier = Modifier
) {
    var bubblesContainerHeight by remember {
        mutableFloatStateOf(0f)
    }

    val progressFraction by remember(progressMillis) {
        derivedStateOf {
            ((progressMillis.toFloat() - startMillis) / (endMillis - startMillis))
                .coerceIn(0f, 1f)
        }
    }

    val density = LocalDensity.current
    val height = with(density) { (fontSize / 1.35).toDp() }

    val infiniteTransition = rememberInfiniteTransition(
        label = "bubbles-transition"
    )

    val firstBubbleProgress by remember(progressFraction) {
        derivedStateOf {
            (progressFraction / .33f).coerceIn(0f, 1f)
        }
    }

    val firstBubbleTranslationX by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 3f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2000, easing = EaseInOut),
            repeatMode = RepeatMode.Reverse
        ),
        label = "first-bubble-translation-x"
    )

    val secondBubbleProgress by remember(progressFraction) {
        derivedStateOf {
            ((progressFraction - .33f) / .33f).coerceIn(0f, 1f)
        }
    }

    val secondBubbleTranslationX by infiniteTransition.animateFloat(
        initialValue = -2f,
        targetValue = 2f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2000, easing = EaseInOut),
            repeatMode = RepeatMode.Reverse,
            initialStartOffset = StartOffset(
                offsetMillis = 500,
                offsetType = StartOffsetType.FastForward
            )
        ),
        label = "first-bubble-translation-x"
    )

    val thirdBubbleProgress by remember(progressFraction) {
        derivedStateOf {
            ((progressFraction - .33f * 2) / .33f).coerceIn(0f, 1f)
        }
    }

    val thirdBubbleTranslationX by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = -3f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2000, easing = EaseInOut),
            repeatMode = RepeatMode.Reverse,
            initialStartOffset = StartOffset(
                offsetMillis = 1000,
                offsetType = StartOffsetType.FastForward
            )
        ),
        label = "first-bubble-translation-x"
    )

    val scale by animateFloatAsState(
        targetValue = if (progressFraction < .97f) 1f else 1.2f,
        label = "bubbles-scale-before-next-line"
    )

    Box(
        modifier = modifier
            .padding(vertical = 4.dp)
            .height(height)
            .onGloballyPositioned {
                bubblesContainerHeight = it.size.height.toFloat()
            },
    ) {
        AnimatedVisibility(
            visible = selectedLine,
            enter = scaleIn(),
            exit = scaleOut(),
            modifier = Modifier
                .fillMaxHeight()
                .graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                }
        ) {
            Row(
                modifier = Modifier
                    .fillMaxHeight(),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.Bottom
            ) {
                Bubble(
                    bubbleHeight = height,
                    containerHeight = bubblesContainerHeight,
                    animationProgress = firstBubbleProgress,
                    translationX = firstBubbleTranslationX,
                    translationOffset = secondBubbleTranslationX,
                    color = color
                )

                Bubble(
                    bubbleHeight = height,
                    containerHeight = bubblesContainerHeight,
                    animationProgress = secondBubbleProgress,
                    translationX = secondBubbleTranslationX,
                    translationOffset = thirdBubbleTranslationX,
                    color = color
                )

                Bubble(
                    bubbleHeight = height,
                    containerHeight = bubblesContainerHeight,
                    animationProgress = thirdBubbleProgress,
                    translationX = thirdBubbleTranslationX,
                    translationOffset = firstBubbleTranslationX,
                    color = color
                )
            }
        }
    }
}

@Composable
private fun Bubble(
    bubbleHeight: Dp,
    containerHeight: Float,
    animationProgress: Float,
    translationX: Float,
    translationOffset: Float,
    color: Color,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .size(bubbleHeight * .7f)
            .graphicsLayer {
                this.translationY =
                    -containerHeight / 6 *
                            (sin(20 * (animationProgress - .25f) / PI.toFloat()) / 2 + .5f) +
                            translationX * translationOffset / 2

                this.translationX = translationX
                val scale = .5f + animationProgress / 2
                scaleX = scale
                scaleY = scale
            }
            .drawBehind {
                drawCircle(
                    radius = size.width,
                    brush = Brush.radialGradient(
                        0f to Color.Transparent,
                        .5f to Color.Transparent,
                        .5f to color.copy(animationProgress / 2 - .25f),
                        .6f to color.copy(animationProgress / 3 - .25f),
                        .8f to Color.Transparent,
                        radius = size.width
                    )
                )

                drawCircle(
                    color = color.copy(
                        alpha = .25f + animationProgress
                    )
                )
            }
    )
}
/*
 * Copyright (c) 2026 AudioDeck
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

package com.ttop.audiodeck.ui.component.views

import android.animation.ValueAnimator
import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Color
import android.graphics.Outline
import android.graphics.RectF
import android.util.AttributeSet
import androidx.core.graphics.drawable.toDrawable
import android.view.MotionEvent
import android.view.VelocityTracker
import android.view.View
import android.view.ViewConfiguration
import android.view.ViewOutlineProvider
import android.view.animation.PathInterpolator
import android.widget.FrameLayout
import androidx.core.animation.doOnEnd
import androidx.core.graphics.Insets
import androidx.core.view.NestedScrollingParent3
import androidx.core.view.NestedScrollingParentHelper
import androidx.core.view.ViewCompat
import androidx.core.view.isVisible
import com.google.android.material.bottomsheet.BottomSheetBehavior.STATE_COLLAPSED
import com.google.android.material.bottomsheet.BottomSheetBehavior.STATE_DRAGGING
import com.google.android.material.bottomsheet.BottomSheetBehavior.STATE_EXPANDED
import com.google.android.material.bottomsheet.BottomSheetBehavior.STATE_SETTLING
import com.ttop.audiodeck.R
import com.ttop.audiodeck.extensions.isTablet
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * Pure decision helper determining whether a released expand/collapse gesture
 * should snap to [STATE_EXPANDED] (`true`) or [STATE_COLLAPSED] (`false`).
 *
 * [velocityYPxPerSec] uses screen coordinates (negative = upward swipe, positive = downward swipe).
 */
internal fun resolveExpandTarget(
    progress: Float,
    velocityYPxPerSec: Float,
    flingThresholdPxPerSec: Float,
    startedExpanded: Boolean,
): Boolean {
    if (velocityYPxPerSec < -flingThresholdPxPerSec) return true
    if (velocityYPxPerSec > flingThresholdPxPerSec) return false
    val clamped = progress.coerceIn(0f, 1f)
    return if (startedExpanded) clamped >= 0.72f else clamped >= 0.28f
}

internal data class FloatingRect(
    val left: Float = 0f,
    val top: Float = 0f,
    val right: Float = 0f,
    val bottom: Float = 0f,
)

/**
 * Computes the floating mini player collapsed rectangle within a container of [parentWidth] x [parentHeight].
 */
internal fun computeFloatingMiniPlayerRect(
    parentWidth: Int,
    parentHeight: Int,
    isTablet: Boolean,
    leftInsetPx: Int,
    rightInsetPx: Int,
    bottomOffsetPx: Float,
    miniPlayerHeightPx: Float,
    phoneHorizontalMarginPx: Float,
    tabletHorizontalPaddingPx: Float,
    tabletMaxWidthPx: Float,
): FloatingRect {
    if (parentWidth <= 0 || parentHeight <= 0) return FloatingRect()
    val bottom = (parentHeight - bottomOffsetPx).coerceAtLeast(miniPlayerHeightPx)
    val top = (bottom - miniPlayerHeightPx).coerceAtLeast(0f)

    if (isTablet) {
        val screenLeft = leftInsetPx.toFloat()
        val screenRight = (parentWidth - rightInsetPx).toFloat()
        val availableWidth = (screenRight - screenLeft).coerceAtLeast(0f)
        val width = (availableWidth - tabletHorizontalPaddingPx * 2f)
            .coerceAtMost(tabletMaxWidthPx)
            .coerceAtLeast(availableWidth.coerceAtMost(280f))
        val left = screenLeft + (availableWidth - width) * 0.5f
        return FloatingRect(left, top, left + width, bottom)
    } else {
        val left = leftInsetPx + phoneHorizontalMarginPx
        val right = (parentWidth - rightInsetPx - phoneHorizontalMarginPx).coerceAtLeast(left + 1f)
        return FloatingRect(left, top, right, bottom)
    }
}

internal fun shouldConsumeNestedPreScroll(
    expandProgress: Float,
    dy: Int,
    isNestedDragging: Boolean,
    isMiniPlayerShown: Boolean
): Boolean {
    if (dy == 0) return false
    return when {
        isNestedDragging -> true
        expandProgress <= 0.001f && dy > 0 && isMiniPlayerShown -> true
        expandProgress in 0.001f..0.999f -> true
        else -> false
    }
}

internal fun shouldConsumeNestedPostScroll(
    expandProgress: Float,
    dyUnconsumed: Int,
    isNestedDragging: Boolean,
    isMiniPlayerShown: Boolean
): Boolean {
    if (dyUnconsumed == 0) return false
    return (expandProgress >= 0.999f && dyUnconsumed < 0) ||
        (expandProgress <= 0.001f && dyUnconsumed > 0 && isMiniPlayerShown) ||
        isNestedDragging
}

/**
 * Interactive floating-mini-player-to-full-screen-player container that replaces
 * `CoordinatorLayout` + `BottomSheetBehavior`.
 *
 * - When collapsed (`progress == 0f`), renders the mini player as a rounded floating pill card
 *   with hardware elevation and lets touches outside the pill pass straight through to the
 *   underlying library screens and floating navigation bar.
 * - Supports smooth 1:1 vertical swipe-up to expand and swipe-down to collapse via both direct
 *   touch interception (on the floating mini player) and [NestedScrollingParent3] (for Compose
 *   player screens and mini player content), while ignoring gestures inside tablet `side_queue_container`.
 * - Morphs via GPU `ViewOutlineProvider` clipping and `translationY`/`alpha` transforms without
 *   triggering `requestLayout()` per frame.
 */
class ExpandablePlayerLayout @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0,
) : FrameLayout(context, attrs, defStyleAttr), NestedScrollingParent3 {

    interface PanelListener {
        fun onStateChanged(newState: Int) {}
        fun onProgressChanged(progress: Float) {}
    }

    private val nestedParentHelper = NestedScrollingParentHelper(this)
    private val viewConfig = ViewConfiguration.get(context)
    private val touchSlop = viewConfig.scaledTouchSlop.toFloat()
    private val flingThresholdPxPerSec = (resources.displayMetrics.density * 420f)
        .coerceAtLeast(viewConfig.scaledMinimumFlingVelocity.toFloat())

    private val density = resources.displayMetrics.density
    private val isTabletLayout = resources.isTablet
    private val phoneHorizontalMarginPx = 12f * density
    private val tabletHorizontalPaddingPx = 24f * density
    private val tabletMaxWidthPx = 760f * density
    private val collapsedCornerRadiusPx = 16f * density
    private val floatingMiniPlayerHeightPx =
        resources.getDimension(R.dimen.floating_mini_player_height)

    private val emphasizedInterpolator = PathInterpolator(0.2f, 0f, 0f, 1f)
    private val scrimDrawable = Color.BLACK.toDrawable().apply { alpha = 0 }

    private var morphContainer: FrameLayout? = null
    private var miniPlayerContainer: View? = null
    private var playerContent: View? = null
    private var sideQueueContainer: View? = null

    private val collapsedRect = RectF()
    private val currentRect = RectF()
    private var currentCornerRadius = collapsedCornerRadiusPx

    private var systemInsets: Insets = Insets.NONE
    private var railWidthPx: Int = 0
    private var currentBottomOffsetPx: Float = 0f
    private var targetBottomOffsetPx: Float = 0f
    private var bottomOffsetAnimator: ValueAnimator? = null

    private var revealProgress: Float = 0f
    private var isMiniPlayerShown: Boolean = false
    private var revealAnimator: ValueAnimator? = null

    private var expandProgress: Float = 0f
    private var settleAnimator: ValueAnimator? = null

    private var _state: Int = STATE_COLLAPSED
    var state: Int
        get() = _state
        set(value) {
            when (value) {
                STATE_EXPANDED -> expand(animate = true)
                STATE_COLLAPSED -> collapse(animate = true)
            }
        }

    val progress: Float
        get() = expandProgress

    val isHidden: Boolean
        get() = !isMiniPlayerShown && expandProgress <= 0.001f

    private var listener: PanelListener? = null

    // Direct touch tracking
    private var velocityTracker: VelocityTracker? = null
    private var downX = 0f
    private var downY = 0f
    private var isDirectDragging = false
    private var dragStartProgress = 0f
    private var dragStartedExpanded = false
    private var touchStartedInSideQueue = false
    private var touchStartedInCollapsedPill = false

    // Nested scroll tracking
    private var isNestedDragging = false
    private var nestedDragStartedExpanded = false
    private var nestedDragSettledByFling = false

    private var lastMiniWidth = -1
    private var lastMiniHeight = -1

    init {
        background = scrimDrawable
        isClickable = false
        isFocusable = false
    }

    override fun onFinishInflate() {
        super.onFinishInflate()
        morphContainer = findViewById(R.id.player_morph_container)
        miniPlayerContainer = findViewById(R.id.mini_player_container)
        playerContent = findViewById<View?>(R.id.player_and_queue_container)
            ?: findViewById(R.id.player_container)
        sideQueueContainer = findViewById(R.id.side_queue_container)

        morphContainer?.apply {
            outlineProvider = object : ViewOutlineProvider() {
                override fun getOutline(view: View, outline: Outline) {
                    if (currentRect.width() <= 0f || currentRect.height() <= 0f) {
                        outline.setEmpty()
                        return
                    }
                    outline.setRoundRect(
                        currentRect.left.roundToInt(),
                        currentRect.top.roundToInt(),
                        currentRect.right.roundToInt(),
                        currentRect.bottom.roundToInt(),
                        currentCornerRadius
                    )
                }
            }
            clipToOutline = true
        }
        applyVisualState()
    }

    fun setPanelListener(panelListener: PanelListener?) {
        this.listener = panelListener
    }

    fun setPlayerSurfaceColor(colorInt: Int) {
        morphContainer?.setBackgroundColor(colorInt)
    }

    fun updateSystemInsets(insets: Insets) {
        if (systemInsets == insets) return
        systemInsets = insets
        recomputeGeometry()
    }

    fun setNavigationRailWidthPx(widthPx: Int) {
        val clamped = widthPx.coerceAtLeast(0)
        if (railWidthPx == clamped) return
        railWidthPx = clamped
        recomputeGeometry()
    }

    fun setBottomOffsetPx(offsetPx: Float, animate: Boolean) {
        val clamped = offsetPx.coerceAtLeast(0f)
        if (abs(targetBottomOffsetPx - clamped) < 0.5f && (animate || abs(currentBottomOffsetPx - clamped) < 0.5f)) {
            return
        }
        targetBottomOffsetPx = clamped
        bottomOffsetAnimator?.cancel()
        bottomOffsetAnimator = null

        if (!animate || !isLaidOut) {
            currentBottomOffsetPx = clamped
            recomputeGeometry()
            return
        }

        val start = currentBottomOffsetPx
        bottomOffsetAnimator = ValueAnimator.ofFloat(start, clamped).apply {
            duration = 220L
            interpolator = emphasizedInterpolator
            addUpdateListener { anim ->
                currentBottomOffsetPx = anim.animatedValue as Float
                recomputeGeometry()
            }
            doOnEnd {
                if (bottomOffsetAnimator === this) bottomOffsetAnimator = null
            }
            start()
        }
    }

    fun setMiniPlayerVisible(visible: Boolean, animate: Boolean = true) {
        if (isMiniPlayerShown == visible && (animate || revealProgress == if (visible) 1f else 0f)) {
            return
        }
        isMiniPlayerShown = visible
        revealAnimator?.cancel()
        revealAnimator = null

        val target = if (visible) 1f else 0f
        if (!animate || !isLaidOut) {
            revealProgress = target
            applyVisualState()
            return
        }

        val start = revealProgress
        revealAnimator = ValueAnimator.ofFloat(start, target).apply {
            duration = if (visible) 260L else 200L
            interpolator = emphasizedInterpolator
            addUpdateListener { anim ->
                revealProgress = anim.animatedValue as Float
                applyVisualState()
            }
            doOnEnd {
                if (revealAnimator === this) revealAnimator = null
            }
            start()
        }
    }

    fun expand(animate: Boolean = true) {
        if (!isMiniPlayerShown) {
            setMiniPlayerVisible(true, animate = false)
        }
        animateToProgress(target = 1f, animate = animate)
    }

    fun collapse(animate: Boolean = true) {
        animateToProgress(target = 0f, animate = animate)
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        recomputeGeometry()
    }

    private fun recomputeGeometry() {
        if (width <= 0 || height <= 0) return
        val rect = computeFloatingMiniPlayerRect(
            parentWidth = width,
            parentHeight = height,
            isTablet = isTabletLayout,
            leftInsetPx = systemInsets.left,
            rightInsetPx = systemInsets.right,
            bottomOffsetPx = currentBottomOffsetPx,
            miniPlayerHeightPx = floatingMiniPlayerHeightPx,
            phoneHorizontalMarginPx = phoneHorizontalMarginPx,
            tabletHorizontalPaddingPx = tabletHorizontalPaddingPx,
            tabletMaxWidthPx = tabletMaxWidthPx,
        )
        collapsedRect.set(rect.left, rect.top, rect.right, rect.bottom)
        syncMiniPlayerBoundsIfNeeded()
        applyVisualState()
    }

    private fun syncMiniPlayerBoundsIfNeeded() {
        val mini = miniPlayerContainer ?: return
        val targetW = collapsedRect.width().roundToInt().coerceAtLeast(0)
        val targetH = collapsedRect.height().roundToInt().coerceAtLeast(0)
        if (targetW <= 0 || targetH <= 0) return
        if (lastMiniWidth != targetW || lastMiniHeight != targetH) {
            lastMiniWidth = targetW
            lastMiniHeight = targetH
            val lp = mini.layoutParams ?: LayoutParams(targetW, targetH)
            if (lp.width != targetW || lp.height != targetH) {
                lp.width = targetW
                lp.height = targetH
                mini.layoutParams = lp
            }
        }
    }

    private fun applyVisualState() {
        val morph = morphContainer ?: return
        val mini = miniPlayerContainer
        val player = playerContent
        val p = expandProgress.coerceIn(0f, 1f)

        val fullyHidden = p <= 0.001f && revealProgress <= 0.001f
        if (fullyHidden) {
            morph.visibility = View.INVISIBLE
            scrimDrawable.alpha = 0
            return
        }
        morph.visibility = View.VISIBLE

        if (width > 0 && height > 0 && collapsedRect.width() > 0f) {
            currentRect.set(
                lerp(collapsedRect.left, 0f, p),
                lerp(collapsedRect.top, 0f, p),
                lerp(collapsedRect.right, width.toFloat(), p),
                lerp(collapsedRect.bottom, height.toFloat(), p)
            )
        } else {
            currentRect.set(0f, 0f, width.toFloat(), height.toFloat())
        }

        currentCornerRadius = lerp(collapsedCornerRadiusPx, 0f, p)
        morph.clipToOutline = p < 0.999f
        morph.invalidateOutline()
        morph.elevation = 0f

        // Reveal slide/fade only applies while collapsed
        val collapsedFactor = 1f - p
        val hideOffsetPx = (1f - revealProgress) * (floatingMiniPlayerHeightPx + 40f * density) * collapsedFactor
        morph.translationY = hideOffsetPx
        morph.alpha = lerp(revealProgress, 1f, p)

        // Dim scrim behind expanding card
        scrimDrawable.alpha = (p * 145f).roundToInt().coerceIn(0, 145)

        // Mini player cross-fade & position along the top of the morphing rect
        if (mini != null) {
            val miniAlpha = (1f - (p / 0.24f)).coerceIn(0f, 1f)
            mini.alpha = miniAlpha
            mini.isVisible = miniAlpha > 0.005f
            mini.translationX = currentRect.left
            mini.translationY = currentRect.top
            val baseW = collapsedRect.width().coerceAtLeast(1f)
            mini.pivotX = 0f
            mini.pivotY = 0f
            mini.scaleX = (currentRect.width() / baseW).coerceIn(1f, 1.08f)
        }

        // Full player cross-fade (keeps full-screen layout bounds with zero relayout)
        if (player != null) {
            if (p <= 0.001f) {
                player.alpha = 0f
                player.visibility = View.INVISIBLE
                player.translationY = 0f
            } else {
                player.visibility = View.VISIBLE
                player.alpha = ((p - 0.14f) / 0.30f).coerceIn(0f, 1f)
                player.translationY = (1f - p) * (collapsedRect.top * 0.14f)
            }
        }
    }

    private fun setExpandProgressInternal(newProgress: Float) {
        val clamped = newProgress.coerceIn(0f, 1f)
        if (abs(expandProgress - clamped) < 0.0001f) return
        expandProgress = clamped
        applyVisualState()
        listener?.onProgressChanged(clamped)
    }

    private fun updateState(newState: Int) {
        if (_state == newState) return
        _state = newState
        listener?.onStateChanged(newState)
    }

    private fun dragRangePx(): Float {
        return collapsedRect.top.coerceAtLeast(height * 0.45f).coerceAtLeast(1f)
    }

    private fun animateToProgress(target: Float, animate: Boolean) {
        val clampedTarget = target.coerceIn(0f, 1f)
        settleAnimator?.cancel()
        settleAnimator = null

        val targetState = if (clampedTarget >= 0.5f) STATE_EXPANDED else STATE_COLLAPSED

        if (!animate || !isLaidOut || abs(expandProgress - clampedTarget) < 0.001f) {
            setExpandProgressInternal(clampedTarget)
            updateState(targetState)
            return
        }

        updateState(STATE_SETTLING)
        val start = expandProgress
        val distance = abs(clampedTarget - start)
        val durationMs = (180L + (distance * 170L).toLong()).coerceIn(180L, 350L)

        settleAnimator = ValueAnimator.ofFloat(start, clampedTarget).apply {
            duration = durationMs
            interpolator = emphasizedInterpolator
            addUpdateListener { anim ->
                setExpandProgressInternal(anim.animatedValue as Float)
            }
            doOnEnd {
                if (settleAnimator === this) {
                    settleAnimator = null
                    setExpandProgressInternal(clampedTarget)
                    updateState(targetState)
                }
            }
            start()
        }
    }

    private fun settleFromDrag(velocityYPxPerSec: Float, startedExpanded: Boolean) {
        val shouldExpand = resolveExpandTarget(
            progress = expandProgress,
            velocityYPxPerSec = velocityYPxPerSec,
            flingThresholdPxPerSec = flingThresholdPxPerSec,
            startedExpanded = startedExpanded,
        )
        animateToProgress(if (shouldExpand) 1f else 0f, animate = true)
    }

    private fun isPointInCollapsedPill(x: Float, y: Float): Boolean {
        if (!isMiniPlayerShown || revealProgress < 0.25f) return false
        return collapsedRect.contains(x, y)
    }

    private fun isPointInSideQueue(event: MotionEvent): Boolean {
        if (_state != STATE_EXPANDED && expandProgress < 0.9f) return false
        val sideQueue = sideQueueContainer ?: return false
        if (!sideQueue.isVisible) return false
        val loc = IntArray(2)
        sideQueue.getLocationInWindow(loc)
        val selfLoc = IntArray(2)
        getLocationInWindow(selfLoc)
        val left = (loc[0] - selfLoc[0]).toFloat()
        val top = (loc[1] - selfLoc[1]).toFloat()
        val right = left + sideQueue.width
        val bottom = top + sideQueue.height
        return event.x in left..right && event.y in top..bottom
    }

    override fun dispatchTouchEvent(ev: MotionEvent): Boolean {
        if (
            ev.actionMasked == MotionEvent.ACTION_DOWN &&
            _state == STATE_COLLAPSED &&
            !isDirectDragging &&
            !isNestedDragging &&
            !isPointInCollapsedPill(ev.x, ev.y)
        ) {
            return false
        }
        return super.dispatchTouchEvent(ev)
    }

    override fun onInterceptTouchEvent(ev: MotionEvent): Boolean {
        when (ev.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                isDirectDragging = false
                touchStartedInSideQueue = isPointInSideQueue(ev)
                if (touchStartedInSideQueue) {
                    return false
                }

                downX = ev.x
                downY = ev.y

                if (_state == STATE_COLLAPSED) {
                    touchStartedInCollapsedPill = isPointInCollapsedPill(ev.x, ev.y)
                    if (!touchStartedInCollapsedPill) {
                        return false
                    }
                    resetVelocityTracker(ev)
                    return false
                }

                if (_state == STATE_SETTLING) {
                    settleAnimator?.cancel()
                    settleAnimator = null
                    dragStartProgress = expandProgress
                    dragStartedExpanded = expandProgress >= 0.5f
                    isDirectDragging = true
                    resetVelocityTracker(ev)
                    updateState(STATE_DRAGGING)
                    return true
                }

                // When expanded, let Compose NestedScroll handle vertical drags so inner
                // scrollables (like LyricsScreen) scroll cleanly before collapsing the player.
                touchStartedInCollapsedPill = false
                return false
            }

            MotionEvent.ACTION_MOVE -> {
                if (touchStartedInSideQueue) return false
                if (_state == STATE_COLLAPSED && touchStartedInCollapsedPill) {
                    velocityTracker?.addMovement(ev)
                    val dx = ev.x - downX
                    val dy = ev.y - downY
                    if (dy < -touchSlop && abs(dy) > abs(dx) * 1.15f) {
                        settleAnimator?.cancel()
                        settleAnimator = null
                        isDirectDragging = true
                        dragStartProgress = expandProgress
                        dragStartedExpanded = false
                        downY = ev.y
                        updateState(STATE_DRAGGING)
                        parent?.requestDisallowInterceptTouchEvent(true)
                        return true
                    }
                }
                return isDirectDragging
            }

            MotionEvent.ACTION_UP,
            MotionEvent.ACTION_CANCEL -> {
                touchStartedInSideQueue = false
                touchStartedInCollapsedPill = false
                if (!isDirectDragging) {
                    recycleVelocityTracker()
                }
                return false
            }
        }
        return false
    }

    @SuppressLint("ClickableViewAccessibility")
    override fun onTouchEvent(event: MotionEvent): Boolean {
        if (touchStartedInSideQueue) {
            if (event.actionMasked == MotionEvent.ACTION_UP || event.actionMasked == MotionEvent.ACTION_CANCEL) {
                touchStartedInSideQueue = false
            }
            return false
        }

        // Let touches outside the floating pill pass through when collapsed
        if (_state == STATE_COLLAPSED && !isDirectDragging && !touchStartedInCollapsedPill) {
            return false
        }

        // Consume background taps when expanded so touches don't leak into library screens behind
        if (_state == STATE_EXPANDED && !isDirectDragging) {
            return true
        }

        when (event.actionMasked) {
            MotionEvent.ACTION_MOVE -> {
                velocityTracker?.addMovement(event)
                if (isDirectDragging) {
                    val deltaUp = downY - event.y
                    val newProgress = dragStartProgress + (deltaUp / dragRangePx())
                    setExpandProgressInternal(newProgress)
                    return true
                }
            }

            MotionEvent.ACTION_UP,
            MotionEvent.ACTION_CANCEL -> {
                if (isDirectDragging) {
                    velocityTracker?.addMovement(event)
                    velocityTracker?.computeCurrentVelocity(1000)
                    val vy = velocityTracker?.yVelocity ?: 0f
                    isDirectDragging = false
                    touchStartedInCollapsedPill = false
                    recycleVelocityTracker()
                    settleFromDrag(velocityYPxPerSec = vy, startedExpanded = dragStartedExpanded)
                    return true
                }
                touchStartedInCollapsedPill = false
                recycleVelocityTracker()
            }
        }
        return isDirectDragging || _state != STATE_COLLAPSED
    }

    private fun resetVelocityTracker(event: MotionEvent) {
        velocityTracker?.clear() ?: run {
            velocityTracker = VelocityTracker.obtain()
        }
        velocityTracker?.addMovement(event)
    }

    private fun recycleVelocityTracker() {
        velocityTracker?.recycle()
        velocityTracker = null
    }

    // region NestedScrollingParent3 (seamless swipe up/down from Compose MiniPlayer & NowPlayingPlayer)

    override fun onStartNestedScroll(child: View, target: View, axes: Int, type: Int): Boolean {
        if (type != ViewCompat.TYPE_TOUCH) return false
        if (touchStartedInSideQueue) return false
        if ((axes and ViewCompat.SCROLL_AXIS_VERTICAL) == 0) return false
        return isMiniPlayerShown || expandProgress > 0.001f
    }

    override fun onNestedScrollAccepted(child: View, target: View, axes: Int, type: Int) {
        nestedParentHelper.onNestedScrollAccepted(child, target, axes, type)
        isNestedDragging = false
        nestedDragSettledByFling = false
        nestedDragStartedExpanded = expandProgress >= 0.5f
    }

    override fun onNestedPreScroll(target: View, dx: Int, dy: Int, consumed: IntArray, type: Int) {
        if (type != ViewCompat.TYPE_TOUCH || touchStartedInSideQueue || dy == 0) return

        // View nested-scroll sign: dy > 0 = finger moving UP (expand), dy < 0 = finger moving DOWN (collapse).
        // When fully expanded and not yet dragging the panel, do NOT consume dy < 0 in pre-scroll so
        // inner scrollables (such as LyricsView / LyricsScreen) can scroll up first.
        val shouldStartDragging = shouldConsumeNestedPreScroll(
            expandProgress = expandProgress,
            dy = dy,
            isNestedDragging = isNestedDragging,
            isMiniPlayerShown = isMiniPlayerShown
        )

        if (shouldStartDragging) {
            if (!isNestedDragging) {
                settleAnimator?.cancel()
                settleAnimator = null
                isNestedDragging = true
                nestedDragSettledByFling = false
                nestedDragStartedExpanded = expandProgress >= 0.5f
                updateState(STATE_DRAGGING)
            }
            val newProgress = expandProgress + (dy.toFloat() / dragRangePx())
            setExpandProgressInternal(newProgress)
            consumed[1] = dy
        }
    }

    override fun onNestedScroll(
        target: View,
        dxConsumed: Int,
        dyConsumed: Int,
        dxUnconsumed: Int,
        dyUnconsumed: Int,
        type: Int,
        consumed: IntArray
    ) {
        if (type != ViewCompat.TYPE_TOUCH || touchStartedInSideQueue || dyUnconsumed == 0) return
        val canConsume = shouldConsumeNestedPostScroll(
            expandProgress = expandProgress,
            dyUnconsumed = dyUnconsumed,
            isNestedDragging = isNestedDragging,
            isMiniPlayerShown = isMiniPlayerShown
        )
        if (canConsume) {
            if (!isNestedDragging) {
                settleAnimator?.cancel()
                settleAnimator = null
                isNestedDragging = true
                nestedDragSettledByFling = false
                nestedDragStartedExpanded = expandProgress >= 0.5f
                updateState(STATE_DRAGGING)
            }
            val newProgress = expandProgress + (dyUnconsumed.toFloat() / dragRangePx())
            setExpandProgressInternal(newProgress)
            consumed[1] += dyUnconsumed
        }
    }

    override fun onNestedScroll(
        target: View,
        dxConsumed: Int,
        dyConsumed: Int,
        dxUnconsumed: Int,
        dyUnconsumed: Int,
        type: Int
    ) {
        onNestedScroll(target, dxConsumed, dyConsumed, dxUnconsumed, dyUnconsumed, type, IntArray(2))
    }

    override fun onNestedPreFling(target: View, velocityX: Float, velocityY: Float): Boolean {
        if (!isNestedDragging || touchStartedInSideQueue) return false
        nestedDragSettledByFling = true
        isNestedDragging = false
        // Convert View nested-scroll velocity (UP > 0) to screen velocity (UP < 0)
        settleFromDrag(
            velocityYPxPerSec = -velocityY,
            startedExpanded = nestedDragStartedExpanded
        )
        return true
    }

    override fun onNestedFling(
        target: View,
        velocityX: Float,
        velocityY: Float,
        consumed: Boolean
    ): Boolean {
        if (!isNestedDragging || nestedDragSettledByFling || touchStartedInSideQueue) return false
        nestedDragSettledByFling = true
        isNestedDragging = false
        settleFromDrag(
            velocityYPxPerSec = -velocityY,
            startedExpanded = nestedDragStartedExpanded
        )
        return true
    }

    override fun onStopNestedScroll(target: View, type: Int) {
        nestedParentHelper.onStopNestedScroll(target, type)
        if (isNestedDragging && !nestedDragSettledByFling) {
            isNestedDragging = false
            settleFromDrag(
                velocityYPxPerSec = 0f,
                startedExpanded = nestedDragStartedExpanded
            )
        }
        nestedDragSettledByFling = false
    }

    override fun getNestedScrollAxes(): Int = nestedParentHelper.nestedScrollAxes

    // endregion

    override fun onDetachedFromWindow() {
        settleAnimator?.cancel()
        settleAnimator = null
        revealAnimator?.cancel()
        revealAnimator = null
        bottomOffsetAnimator?.cancel()
        bottomOffsetAnimator = null
        recycleVelocityTracker()
        super.onDetachedFromWindow()
    }

    private fun lerp(start: Float, end: Float, fraction: Float): Float {
        return start + (end - start) * fraction
    }
}

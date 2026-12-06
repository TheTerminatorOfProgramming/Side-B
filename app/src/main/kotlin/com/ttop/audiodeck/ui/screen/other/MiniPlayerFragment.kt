/*
 * Copyright (c) 2024 Christians Martínez Alvarado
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

package com.ttop.audiodeck.ui.screen.other

import android.annotation.SuppressLint
import android.content.SharedPreferences
import android.os.Bundle
import android.text.style.ForegroundColorSpan
import android.util.TypedValue
import android.view.GestureDetector
import android.view.MotionEvent
import android.view.View
import androidx.core.view.isVisible
import androidx.fragment.app.Fragment
import androidx.compose.runtime.*
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.compose.ui.unit.dp
import com.ttop.audiodeck.ui.component.compose.WaveformProgressIndicator
import com.ttop.audiodeck.ui.theme.AudioDeckTheme
import coil3.request.Disposable
import coil3.request.allowHardware
import coil3.request.crossfade
import com.google.android.material.bottomsheet.BottomSheetBehavior.STATE_COLLAPSED
import com.google.android.material.shape.CornerFamily
import com.google.android.material.shape.ShapeAppearanceModel
import com.ttop.audiodeck.R
import com.ttop.audiodeck.coil.songImage
import com.ttop.audiodeck.databinding.FragmentMiniPlayerBinding
import com.ttop.audiodeck.extensions.isTablet
import com.ttop.audiodeck.extensions.launchAndRepeatWithViewLifecycle
import com.ttop.audiodeck.extensions.media.displayArtistName
import com.ttop.audiodeck.extensions.media.durationStr
import com.ttop.audiodeck.extensions.requestContext
import com.ttop.audiodeck.extensions.resources.performHapticFeedback
import com.ttop.audiodeck.extensions.resources.primaryColor
import com.ttop.audiodeck.extensions.resources.textColorPrimary
import com.ttop.audiodeck.extensions.resources.textColorSecondary
import com.ttop.audiodeck.extensions.resources.toForegroundColorSpan
import com.ttop.audiodeck.ui.component.base.SkipButtonTouchHandler
import com.ttop.audiodeck.ui.component.base.SkipButtonTouchHandler.Companion.DIRECTION_NEXT
import com.ttop.audiodeck.ui.component.base.SkipButtonTouchHandler.Companion.DIRECTION_PREVIOUS
import com.ttop.audiodeck.ui.component.base.goToDestination
import com.ttop.audiodeck.ui.screen.MainActivity
import com.ttop.audiodeck.ui.screen.library.LibraryViewModel
import com.ttop.audiodeck.ui.screen.player.PlayerViewModel
import com.ttop.audiodeck.ui.screen.queue.QueueFragmentArgs
import android.content.res.ColorStateList
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import coil3.toBitmap
import com.ttop.audiodeck.core.model.PaletteColor
import com.ttop.audiodeck.core.palette.PaletteProcessor
import com.ttop.audiodeck.data.model.Song
import com.ttop.audiodeck.extensions.resources.surfaceColor
import com.ttop.audiodeck.util.BOTTOM_SHEET_CORNER_RADIUS
import com.ttop.audiodeck.util.BOTTOM_SHEET_CORNER_RADIUS_FOLDABLE
import com.ttop.audiodeck.util.MINI_PLAYER_ALBUM_COLORS
import com.ttop.audiodeck.util.Preferences
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.koin.androidx.viewmodel.ext.android.activityViewModel
import kotlin.time.Duration.Companion.milliseconds


open class MiniPlayerFragment: Fragment(R.layout.fragment_mini_player)
    , SkipButtonTouchHandler.Callback, SharedPreferences.OnSharedPreferenceChangeListener {

    private val playerViewModel: PlayerViewModel by activityViewModel()
    val libraryViewModel: LibraryViewModel by activityViewModel()

    protected val mainActivity: MainActivity
        get() = requireActivity() as MainActivity

    private var _binding: FragmentMiniPlayerBinding? = null
    private val binding get() = _binding!!

    private lateinit var primaryColorSpan: ForegroundColorSpan
    private lateinit var secondaryColorSpan: ForegroundColorSpan

    private var disposable: Disposable? = null
    private var paletteJob: Job? = null
    private var readyTimeoutJob: Job? = null

    private val useAlbumColorsFlow = MutableStateFlow(Preferences.miniPlayerAlbumColors)

    @SuppressLint("ClickableViewAccessibility")
    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        _binding = FragmentMiniPlayerBinding.bind(view)
        useAlbumColorsFlow.value = Preferences.miniPlayerAlbumColors
        applyInitialMiniPlayerColors()
        viewLifecycleOwner.launchAndRepeatWithViewLifecycle {
            combine(
                playerViewModel.miniPlayerPaletteFlow,
                useAlbumColorsFlow,
                playerViewModel.isMiniPlayerColorReadyFlow,
            ) { palette, useAlbumColors, isColorReady ->
                Triple(palette, useAlbumColors, isColorReady)
            }.collect { (palette, useAlbumColors, isColorReady) ->
                if (shouldApplyFallbackMiniPlayerColors(useAlbumColors, palette != null, isColorReady)) {
                    updateMiniPlayerColors(palette, useAlbumColors)
                }
            }
        }
        viewLifecycleOwner.launchAndRepeatWithViewLifecycle {
            playerViewModel.currentSongFlow.collect { currentSong ->
                disposable?.dispose()
                paletteJob?.cancel()
                readyTimeoutJob?.cancel()
                if (currentSong == Song.emptySong) {
                    if (playerViewModel.queue.isEmpty()) {
                        playerViewModel.setMiniPlayerPalette(-1L, null)
                        playerViewModel.setMiniPlayerColorReady(false)
                    }
                    disposable = binding.image.songImage(currentSong)
                } else {
                    binding.image.isVisible = true
                    val cachedPalette = if (playerViewModel.miniPlayerPaletteSongId == currentSong.id) {
                        playerViewModel.miniPlayerPaletteFlow.value
                    } else {
                        Preferences.getCachedMiniPlayerPalette(currentSong.id)
                    }
                    if (cachedPalette != null) {
                        playerViewModel.setMiniPlayerPalette(currentSong.id, cachedPalette)
                        if (useAlbumColorsFlow.value) {
                            updateMiniPlayerColors(cachedPalette, true)
                        }
                    }

                    val awaitingInitialReveal = !playerViewModel.isMiniPlayerColorReady
                    if (awaitingInitialReveal && useAlbumColorsFlow.value) {
                        readyTimeoutJob = viewLifecycleOwner.lifecycleScope.launch {
                            delay(MINI_PLAYER_COLOR_READY_TIMEOUT_MS.milliseconds)
                            if (isActive && !playerViewModel.isMiniPlayerColorReady) {
                                updateMiniPlayerColors(
                                    playerViewModel.miniPlayerPaletteFlow.value,
                                    useAlbumColorsFlow.value,
                                )
                                playerViewModel.setMiniPlayerColorReady(true)
                            }
                        }
                    }

                    disposable = binding.image.songImage(currentSong) {
                        allowHardware(false)
                        if (awaitingInitialReveal) {
                            crossfade(false)
                        }
                        listener(
                            onError = { _, _ ->
                                readyTimeoutJob?.cancel()
                                Preferences.saveCachedMiniPlayerPalette(currentSong.id, null)
                                playerViewModel.setMiniPlayerPalette(currentSong.id, null)
                                updateMiniPlayerColors(null, useAlbumColorsFlow.value)
                                markColorReadyIfNeeded()
                            },
                            onSuccess = { _, result ->
                                if (cachedPalette != null && awaitingInitialReveal) {
                                    readyTimeoutJob?.cancel()
                                    markColorReadyIfNeeded()
                                }
                                paletteJob?.cancel()
                                paletteJob = viewLifecycleOwner.lifecycleScope.launch {
                                    val palette = withContext(Dispatchers.Default) {
                                        context?.let { fragmentCtx ->
                                            PaletteProcessor.getPaletteColor(
                                                fragmentCtx,
                                                result.image.toBitmap()
                                            )
                                        }
                                    }
                                    if (isActive) {
                                        readyTimeoutJob?.cancel()
                                        Preferences.saveCachedMiniPlayerPalette(currentSong.id, palette)
                                        playerViewModel.setMiniPlayerPalette(currentSong.id, palette)
                                        updateMiniPlayerColors(palette, useAlbumColorsFlow.value)
                                        markColorReadyIfNeeded()
                                    }
                                }
                            }
                        )
                    }
                }
                binding.songTitle.isSelected = true
                binding.songTitle.text = currentSong.title
                binding.songArtist.isSelected = true
                binding.songArtist.text = currentSong.displayArtistName()
            }
        }

        viewLifecycleOwner.launchAndRepeatWithViewLifecycle {
            playerViewModel.progressFlow.collect { progress ->
                binding.songCurrentProgress.text = progress.durationStr()
                binding.songTotalTime.text = (playerViewModel.currentSong.duration - progress).coerceAtLeast(0L).durationStr()
            }
        }

        viewLifecycleOwner.launchAndRepeatWithViewLifecycle {
            playerViewModel.queueFlow.collect { queue ->
                if (queue.isEmpty()) {
                    binding.waveformProgressView.visibility = View.GONE
                    binding.songTotalTime.visibility = View.GONE
                    binding.songCurrentProgress.visibility = View.GONE
                    binding.emptyQueue.visibility = View.VISIBLE
                    binding.emptyQueue2.visibility = View.VISIBLE
                    binding.image.isVisible = false
                    binding.next.isVisible = false
                    binding.queue.isVisible = false
                    binding.previous.isVisible = false
                }else {
                    setupWaveformProgress()
                    binding.songTotalTime.visibility = View.VISIBLE
                    binding.songCurrentProgress.visibility = View.VISIBLE
                    binding.emptyQueue.visibility = View.GONE
                    binding.emptyQueue2.visibility = View.GONE
                    binding.image.isVisible = true
                    binding.next.isVisible = true
                    binding.queue.isVisible = true
                    binding.previous.isVisible = true
                }
            }
        }

        Preferences.registerOnSharedPreferenceChangeListener(this)

        checkRounded()
        setupWaveformProgress()

        primaryColorSpan = textColorPrimary().toForegroundColorSpan()
        secondaryColorSpan = textColorSecondary().toForegroundColorSpan()

        binding.queue.setOnClickListener {
            goToDestination(
                activity = requireActivity(),
                destinationId = R.id.nav_queue,
                args = QueueFragmentArgs.Builder()
                    .setFromPlayer(false)
                    .build()
                    .toBundle(),
                hidePlayer = false
            )
            view.performHapticFeedback()
        }

        binding.next.setOnTouchListener(getSkipButtonTouchHandler(DIRECTION_NEXT))
        binding.previous.setOnTouchListener(getSkipButtonTouchHandler(DIRECTION_PREVIOUS))

        val gestureDetector =
            GestureDetector(context, object : GestureDetector.SimpleOnGestureListener() {
                override fun onSingleTapUp(event: MotionEvent): Boolean {
                    if (playerViewModel.queue.isEmpty()) {
                        libraryViewModel.allSongs().observe(viewLifecycleOwner) {
                            playerViewModel.openAndShuffleQueue(it)
                        }
                    }else {
                        playerViewModel.togglePlayPause()
                    }

                    view.performHapticFeedback()
                    return true
                }
            })

        view.setOnTouchListener { _, event ->
            gestureDetector.onTouchEvent(event)
            true
        }

        setupImageStyle()
    }

    override fun onSkipButtonHold(direction: Int) {
        when (direction) {
            DIRECTION_NEXT -> {
                if (mainActivity.panelState == STATE_COLLAPSED) {
                    playerViewModel.seekForward()
                    requireView().performHapticFeedback()
                }
            }
            DIRECTION_PREVIOUS -> {
                if (mainActivity.panelState == STATE_COLLAPSED) {
                    playerViewModel.seekBack()
                    requireView().performHapticFeedback()
                }
            }
        }
    }

    override fun onSkipButtonTap(direction: Int) {
        when (direction) {
            DIRECTION_NEXT -> {
                if (mainActivity.panelState == STATE_COLLAPSED) {
                    playerViewModel.seekToNext()
                    requireView().performHapticFeedback()
                }
            }
            DIRECTION_PREVIOUS -> {
                if (mainActivity.panelState == STATE_COLLAPSED) {
                    playerViewModel.seekToPrevious()
                    requireView().performHapticFeedback()
                }
            }
        }
    }


    fun checkRounded() {
        if (requireActivity().resources.isTablet) {
            binding.miniPlayerView.shapeAppearanceModel = binding.miniPlayerView.shapeAppearanceModel
                .toBuilder()
                .setTopLeftCornerSize(0f)
                .setTopRightCornerSize(0f)
                .setBottomLeftCorner(CornerFamily.ROUNDED, Preferences.bottomSheetCornerRadius.toFloat())
                .setBottomRightCorner(CornerFamily.ROUNDED, Preferences.bottomSheetCornerRadius.toFloat())
                .build()
        }else {
            if (mainActivity.isBottomNavVisible) {
                binding.miniPlayerView.shapeAppearanceModel = binding.miniPlayerView.shapeAppearanceModel
                    .toBuilder()
                    .setTopLeftCornerSize(0f)
                    .setTopRightCornerSize(0f)
                    .setBottomLeftCorner(CornerFamily.ROUNDED,0f)
                    .setBottomRightCorner(CornerFamily.ROUNDED,0f)
                    .build()
            }else {
                binding.miniPlayerView.shapeAppearanceModel = binding.miniPlayerView.shapeAppearanceModel
                    .toBuilder()
                    .setTopLeftCornerSize(0f)
                    .setTopRightCornerSize(0f)
                    .setBottomLeftCorner(CornerFamily.ROUNDED, Preferences.bottomSheetCornerRadius.toFloat())
                    .setBottomRightCorner(CornerFamily.ROUNDED, Preferences.bottomSheetCornerRadius.toFloat())
                    .build()
            }
        }
    }

    private fun setupImageStyle() {
        val shapeModel = requestContext {
            val cornerRadiusPx = TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, 9f, resources.displayMetrics)
            ShapeAppearanceModel.builder()
                .setAllCorners(CornerFamily.ROUNDED, cornerRadiusPx)
                .build()
        } ?: return

        binding.image.shapeAppearanceModel = shapeModel
    }

    fun getSkipButtonTouchHandler(direction: Int): SkipButtonTouchHandler {
        return SkipButtonTouchHandler(direction, this)
    }

    override fun onResume() {
        super.onResume()
        useAlbumColorsFlow.value = Preferences.miniPlayerAlbumColors
        setupWaveformProgress()
    }

    private fun setupWaveformProgress() {
        binding.waveformProgressView.isVisible = true
        if (binding.waveformProgressView.getTag() != true) {
            binding.waveformProgressView.setTag(true)
            binding.waveformProgressView.setViewCompositionStrategy(
                ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed
            )
            binding.waveformProgressView.setContent {
                AudioDeckTheme {
                    val currentSong by playerViewModel.currentSongFlow.collectAsStateWithLifecycle(null)
                    val progress by playerViewModel.progressFlow.collectAsStateWithLifecycle(0L)
                    val duration by playerViewModel.durationFlow.collectAsStateWithLifecycle(playerViewModel.duration)
                    val albumPalette by playerViewModel.miniPlayerPaletteFlow.collectAsStateWithLifecycle()
                    val useAlbumColors by useAlbumColorsFlow.collectAsStateWithLifecycle()
                    val isColorReady by playerViewModel.isMiniPlayerColorReadyFlow.collectAsStateWithLifecycle()
                    val fraction = if (duration > 0L) (progress.toFloat() / duration.toFloat()).coerceIn(0f, 1f) else 0f
                    val context = LocalContext.current
                    val primaryColor = when {
                        useAlbumColors && albumPalette != null -> Color(albumPalette!!.primaryTextColor)
                        useAlbumColors && !isColorReady -> Color.Transparent
                        else -> Color(context.primaryColor())
                    }

                    WaveformProgressIndicator(
                        progress = fraction,
                        songId = currentSong?.id ?: 0L,
                        progressColor = primaryColor,
                        waveColor = primaryColor.copy(alpha = 0.35f),
                        barWidth = 2.5.dp,
                        barGap = 2.dp,
                        barRadius = 1.dp
                    )
                }
            }
        }
    }

    private fun applyInitialMiniPlayerColors() {
        val useAlbumColors = useAlbumColorsFlow.value
        if (!useAlbumColors) {
            updateMiniPlayerColors(null, false)
            return
        }
        val currentSong = playerViewModel.currentSong
        val initialPalette = playerViewModel.miniPlayerPaletteFlow.value
            ?: currentSong.takeIf { it != Song.emptySong }?.let { song ->
                Preferences.getCachedMiniPlayerPalette(song.id)?.also { cached ->
                    playerViewModel.setMiniPlayerPalette(song.id, cached)
                }
            }
        if (initialPalette != null) {
            updateMiniPlayerColors(initialPalette, true)
        }
    }

    private fun markColorReadyIfNeeded() {
        if (playerViewModel.isMiniPlayerColorReady) return
        _binding?.miniPlayerView?.post {
            if (_binding != null && !playerViewModel.isMiniPlayerColorReady) {
                playerViewModel.setMiniPlayerColorReady(true)
            }
        }
    }

    private fun updateMiniPlayerColors(palette: PaletteColor?, useAlbumColors: Boolean) {
        val context = context ?: return
        val binding = _binding ?: return
        val surface = resolveMiniPlayerSurfaceColor(
            palette = palette,
            useAlbumColors = useAlbumColors,
            defaultSurfaceColor = context.surfaceColor(),
        )
        val primary = if (useAlbumColors && palette != null) palette.primaryTextColor else context.primaryColor()

        binding.miniPlayerView.setCardBackgroundColor(surface)
        binding.miniPlayerView.strokeColor = primary

        binding.songTitle.setTextColor(primary)
        binding.songArtist.setTextColor(primary)
        binding.songCurrentProgress.setTextColor(primary)
        binding.songTotalTime.setTextColor(primary)
        binding.emptyQueue.setTextColor(primary)
        binding.emptyQueue2.setTextColor(primary)

        val primaryTint = ColorStateList.valueOf(primary)
        val surfaceTint = ColorStateList.valueOf(surface)
        binding.previous.backgroundTintList = primaryTint
        binding.previous.iconTint = surfaceTint
        binding.previous.rippleColor = surfaceTint
        binding.queue.backgroundTintList = primaryTint
        binding.queue.iconTint = surfaceTint
        binding.queue.rippleColor = surfaceTint
        binding.next.backgroundTintList = primaryTint
        binding.next.iconTint = surfaceTint
        binding.next.rippleColor = surfaceTint
    }

    override fun onDestroyView() {
        readyTimeoutJob?.cancel()
        paletteJob?.cancel()
        disposable?.dispose()
        Preferences.unregisterOnSharedPreferenceChangeListener(this)
        super.onDestroyView()
        _binding = null
    }

    override fun onSharedPreferenceChanged(preferences: SharedPreferences, key: String?) {
        when (key) {
            BOTTOM_SHEET_CORNER_RADIUS,
            BOTTOM_SHEET_CORNER_RADIUS_FOLDABLE -> checkRounded()
            MINI_PLAYER_ALBUM_COLORS -> {
                useAlbumColorsFlow.value = Preferences.miniPlayerAlbumColors
            }
        }
    }

    companion object {
        private const val MINI_PLAYER_COLOR_READY_TIMEOUT_MS = 600L
    }
}
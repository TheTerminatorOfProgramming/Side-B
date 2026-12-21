/*
 * Copyright (c) 2025 Christians Martínez Alvarado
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

package com.ttop.audiodeck.ui.component.compose.player

import androidx.media3.common.C
import androidx.media3.common.Player
import com.ttop.audiodeck.core.model.player.PlayerColorSchemeMode
import com.ttop.audiodeck.core.model.player.PlayerTransition
import com.ttop.audiodeck.core.model.player.SideQueuePosition
import com.ttop.audiodeck.core.model.theme.NowPlayingScreen
import com.ttop.audiodeck.ui.component.base.shouldUseCardFullBleedSideQueueOverlay
import com.ttop.audiodeck.ui.screen.player.shouldAutoPlayOnQueueSelection
import com.ttop.audiodeck.ui.screen.player.styles.CLASSIC_LARGE_SCREEN_ARTWORK_SIZE_FRACTION
import com.ttop.audiodeck.ui.screen.player.styles.computeCardSideQueueBlurBounds
import com.ttop.audiodeck.ui.screen.player.styles.computeCardSideQueueOverlayInsets
import com.ttop.audiodeck.ui.screen.player.styles.resolveClassicArtworkSizeFraction
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class NowPlayingPlayerHelpersTest {

    @Test
    fun `skip availability disables previous on first track within 5s when repeat off`() {
        val result = computeSkipButtonAvailability(
            queueSize = 5,
            currentPosition = 0,
            repeatMode = Player.REPEAT_MODE_OFF,
            progressMs = 3000L
        )
        assertFalse(result.canSkipPrevious)
        assertTrue(result.canSkipNext)
    }

    @Test
    fun `skip availability enables previous on first track past 5s threshold`() {
        val result = computeSkipButtonAvailability(
            queueSize = 5,
            currentPosition = 0,
            repeatMode = Player.REPEAT_MODE_OFF,
            progressMs = 5500L
        )
        assertTrue(result.canSkipPrevious)
        assertTrue(result.canSkipNext)
    }

    @Test
    fun `skip availability disables next on last track when repeat off`() {
        val result = computeSkipButtonAvailability(
            queueSize = 4,
            currentPosition = 3,
            repeatMode = Player.REPEAT_MODE_OFF,
            progressMs = 10_000L
        )
        assertTrue(result.canSkipPrevious)
        assertFalse(result.canSkipNext)
    }

    @Test
    fun `skip availability enables both buttons when repeat all is active`() {
        val firstTrack = computeSkipButtonAvailability(
            queueSize = 3,
            currentPosition = 0,
            repeatMode = Player.REPEAT_MODE_ALL,
            progressMs = 0L
        )
        val lastTrack = computeSkipButtonAvailability(
            queueSize = 3,
            currentPosition = 2,
            repeatMode = Player.REPEAT_MODE_ALL,
            progressMs = 0L
        )
        assertTrue(firstTrack.canSkipPrevious)
        assertTrue(firstTrack.canSkipNext)
        assertTrue(lastTrack.canSkipPrevious)
        assertTrue(lastTrack.canSkipNext)
    }

    @Test
    fun `skip availability handles TIME_UNSET and empty queue safely`() {
        val result = computeSkipButtonAvailability(
            queueSize = 0,
            currentPosition = 0,
            repeatMode = Player.REPEAT_MODE_OFF,
            progressMs = C.TIME_UNSET
        )
        assertFalse(result.canSkipPrevious)
        assertFalse(result.canSkipNext)
    }

    @Test
    fun `pager transform returns identity at center offset for every transition`() {
        for (transition in PlayerTransition.entries) {
            val params = computePagerPageTransform(transition, 0f)
            assertEquals("scaleX for $transition", 1f, params.scaleX, 0.001f)
            assertEquals("scaleY for $transition", 1f, params.scaleY, 0.001f)
            assertEquals("alpha for $transition", 1f, params.alpha, 0.001f)
            assertEquals("translationX for $transition", 0f, params.translationXFactor, 0.001f)
            assertEquals("rotationZ for $transition", 0f, params.rotationZ, 0.001f)
            assertEquals("rotationY for $transition", 0f, params.rotationY, 0.001f)
            assertEquals("rotationX for $transition", 0f, params.rotationX, 0.001f)
        }
    }

    @Test
    fun `pager transform produces distinct non-identity values off center`() {
        val carousel = computePagerPageTransform(PlayerTransition.Carousel, 0.5f)
        assertTrue(carousel.scaleX < 1f)
        assertTrue(carousel.alpha < 1f)

        val coverFlow = computePagerPageTransform(PlayerTransition.CoverFlow, 0.5f)
        assertTrue(coverFlow.rotationY != 0f)
        assertTrue(coverFlow.scaleX < 1f)

        val depth = computePagerPageTransform(PlayerTransition.Depth, 0.5f)
        assertTrue(depth.translationXFactor < 0f)
        assertTrue(depth.scaleX < 1f)

        val horizontalFlipFar = computePagerPageTransform(PlayerTransition.HorizontalFlip, 0.75f)
        assertEquals(0f, horizontalFlipFar.alpha, 0.001f)

        val verticalFlipFar = computePagerPageTransform(PlayerTransition.VerticalFlip, 0.75f)
        assertEquals(0f, verticalFlipFar.alpha, 0.001f)

        val gateLeft = computePagerPageTransform(PlayerTransition.Gate, -0.4f)
        assertEquals(1f, gateLeft.pivotX, 0.001f)

        val gateRight = computePagerPageTransform(PlayerTransition.Gate, 0.4f)
        assertEquals(0f, gateRight.pivotX, 0.001f)

        val hinge = computePagerPageTransform(PlayerTransition.Hinge, 0.5f)
        assertEquals(0f, hinge.pivotX, 0.001f)
        assertEquals(0f, hinge.pivotY, 0.001f)
        assertTrue(hinge.rotationZ != 0f)
    }

    @Test
    fun `formatTrackPositionLabel formats 1-based queue index and handles edge cases`() {
        assertEquals("1 / 10", formatTrackPositionLabel(0, 10))
        assertEquals("3 / 14", formatTrackPositionLabel(2, 14))
        assertEquals("5 / 5", formatTrackPositionLabel(99, 5))
        assertEquals("", formatTrackPositionLabel(0, 0))
        assertEquals("", formatTrackPositionLabel(-1, 5))
    }

    @Test
    fun `NowPlayingScreen defines 5 Compose styles with valid defaults and capabilities`() {
        assertEquals(
            listOf(
                NowPlayingScreen.Card,
                NowPlayingScreen.Classic,
                NowPlayingScreen.Fade,
                NowPlayingScreen.Bento,
                NowPlayingScreen.Dock
            ),
            NowPlayingScreen.entries
        )

        assertTrue(NowPlayingScreen.Card.isFullBleedArtwork)
        assertFalse(NowPlayingScreen.Classic.isFullBleedArtwork)
        assertTrue(NowPlayingScreen.Fade.isFullBleedArtwork)
        assertFalse(NowPlayingScreen.Bento.isFullBleedArtwork)
        assertFalse(NowPlayingScreen.Dock.isFullBleedArtwork)

        assertEquals(PlayerColorSchemeMode.VibrantColor, NowPlayingScreen.Card.defaultColorScheme)
        assertEquals(
            listOf(PlayerColorSchemeMode.VibrantColor),
            NowPlayingScreen.Card.supportedColorSchemes
        )
        assertEquals(PlayerColorSchemeMode.VibrantColor, NowPlayingScreen.Fade.defaultColorScheme)
        assertEquals(PlayerTransition.Parallax, NowPlayingScreen.Fade.defaultTransition)

        for (screen in NowPlayingScreen.entries) {
            assertTrue(
                "${screen.name} defaultColorScheme must be in supportedColorSchemes",
                screen.supportedColorSchemes.contains(screen.defaultColorScheme)
            )
            assertTrue(
                "${screen.name} defaultTransition must be in supportedTransitions",
                screen.supportedTransitions.contains(screen.defaultTransition)
            )
            assertTrue(
                "${screen.name} must support cover lyrics",
                screen.supportsCoverLyrics
            )
        }
    }

    @Test
    fun `shouldCommitAlbumCoverSwipe commits immediately once drag ends on a valid new queue index`() {
        assertTrue(
            shouldCommitAlbumCoverSwipe(
                currentPage = 2,
                currentTargetPage = 1,
                queueSize = 10,
                pendingUserSwipe = true,
                isUserDragging = false,
                isProgrammaticScroll = false
            )
        )

        // Still actively dragging (finger not lifted yet)
        assertFalse(
            shouldCommitAlbumCoverSwipe(
                currentPage = 2,
                currentTargetPage = 1,
                queueSize = 10,
                pendingUserSwipe = true,
                isUserDragging = true,
                isProgrammaticScroll = false
            )
        )

        // Same page (drag cancelled back to current song)
        assertFalse(
            shouldCommitAlbumCoverSwipe(
                currentPage = 1,
                currentTargetPage = 1,
                queueSize = 10,
                pendingUserSwipe = true,
                isUserDragging = false,
                isProgrammaticScroll = false
            )
        )

        // Programmatic scroll (Next/Previous button)
        assertFalse(
            shouldCommitAlbumCoverSwipe(
                currentPage = 2,
                currentTargetPage = 1,
                queueSize = 10,
                pendingUserSwipe = false,
                isUserDragging = false,
                isProgrammaticScroll = false
            )
        )
        assertFalse(
            shouldCommitAlbumCoverSwipe(
                currentPage = 2,
                currentTargetPage = 1,
                queueSize = 10,
                pendingUserSwipe = true,
                isUserDragging = false,
                isProgrammaticScroll = true
            )
        )

        // Out-of-bounds or empty queue
        assertFalse(
            shouldCommitAlbumCoverSwipe(
                currentPage = 10,
                currentTargetPage = 9,
                queueSize = 10,
                pendingUserSwipe = true,
                isUserDragging = false,
                isProgrammaticScroll = false
            )
        )
        assertFalse(
            shouldCommitAlbumCoverSwipe(
                currentPage = 0,
                currentTargetPage = 1,
                queueSize = 0,
                pendingUserSwipe = true,
                isUserDragging = false,
                isProgrammaticScroll = false
            )
        )
    }

    @Test
    fun `full bleed side queue blur overlay is enabled only for card and fade players on large devices`() {
        assertTrue(shouldUseCardFullBleedSideQueueOverlay(NowPlayingScreen.Card, hasSideQueue = true))
        assertFalse(shouldUseCardFullBleedSideQueueOverlay(NowPlayingScreen.Card, hasSideQueue = false))
        assertTrue(shouldUseCardFullBleedSideQueueOverlay(NowPlayingScreen.Fade, hasSideQueue = true))
        assertFalse(shouldUseCardFullBleedSideQueueOverlay(NowPlayingScreen.Fade, hasSideQueue = false))
        for (screen in NowPlayingScreen.entries) {
            if (screen != NowPlayingScreen.Card && screen != NowPlayingScreen.Fade) {
                assertFalse(
                    "Expected false for $screen with side queue",
                    shouldUseCardFullBleedSideQueueOverlay(screen, hasSideQueue = true)
                )
            }
        }
    }

    @Test
    fun `classic artwork size fraction shrinks slightly only on large devices`() {
        assertEquals(
            CLASSIC_LARGE_SCREEN_ARTWORK_SIZE_FRACTION,
            resolveClassicArtworkSizeFraction(isLargeDevice = true),
            0.001f
        )
        assertTrue(resolveClassicArtworkSizeFraction(isLargeDevice = true) < 1f)
        assertEquals(1f, resolveClassicArtworkSizeFraction(isLargeDevice = false), 0.001f)
    }

    @Test
    fun `card side queue overlay insets match dock position and progress`() {
        val hidden = computeCardSideQueueOverlayInsets(1000f, 800f, SideQueuePosition.Right, 0f)
        assertFalse(hidden.isActive)

        val rightFull = computeCardSideQueueOverlayInsets(1000f, 800f, SideQueuePosition.Right, 1f)
        assertTrue(rightFull.isActive)
        assertEquals(0f, rightFull.startDp, 0.001f)
        assertEquals(420f, rightFull.endDp, 0.001f)
        assertEquals(0f, rightFull.topDp, 0.001f)
        assertEquals(0f, rightFull.bottomDp, 0.001f)

        val leftHalf = computeCardSideQueueOverlayInsets(1000f, 800f, SideQueuePosition.Left, 0.5f)
        assertEquals(210f, leftHalf.startDp, 0.001f)
        assertEquals(0f, leftHalf.endDp, 0.001f)

        val topFull = computeCardSideQueueOverlayInsets(1000f, 800f, SideQueuePosition.Top, 1f)
        assertEquals(352f, topFull.topDp, 0.001f)
        assertEquals(0f, topFull.bottomDp, 0.001f)

        val bottomFull = computeCardSideQueueOverlayInsets(1000f, 800f, SideQueuePosition.Bottom, 1f)
        assertEquals(0f, bottomFull.topDp, 0.001f)
        assertEquals(352f, bottomFull.bottomDp, 0.001f)
    }

    @Test
    fun `card side queue blur bounds match exact queue area for all dock positions`() {
        assertNull(computeCardSideQueueBlurBounds(1000f, 800f, SideQueuePosition.Right, 0f))

        val right = computeCardSideQueueBlurBounds(1000f, 800f, SideQueuePosition.Right, 1f)
        assertNotNull(right)
        assertEquals(580f, right!!.leftPx, 0.01f)
        assertEquals(0f, right.topPx, 0.01f)
        assertEquals(420f, right.widthPx, 0.01f)
        assertEquals(800f, right.heightPx, 0.01f)

        val left = computeCardSideQueueBlurBounds(1000f, 800f, SideQueuePosition.Left, 1f)
        assertNotNull(left)
        assertEquals(0f, left!!.leftPx, 0.01f)
        assertEquals(420f, left.widthPx, 0.01f)

        val top = computeCardSideQueueBlurBounds(1000f, 800f, SideQueuePosition.Top, 1f)
        assertNotNull(top)
        assertEquals(0f, top!!.topPx, 0.01f)
        assertEquals(352f, top.heightPx, 0.01f)

        val bottom = computeCardSideQueueBlurBounds(1000f, 800f, SideQueuePosition.Bottom, 1f)
        assertNotNull(bottom)
        assertEquals(448f, bottom!!.topPx, 0.01f)
        assertEquals(352f, bottom.heightPx, 0.01f)
    }

    @Test
    fun `auto play on queue selection triggers only when enabled, paused, and selecting a different song`() {
        assertTrue(
            shouldAutoPlayOnQueueSelection(
                autoPlayWhenPaused = true,
                isCurrentMediaItemDifferent = true,
                isCurrentlyPlaying = false
            )
        )
        assertFalse(
            shouldAutoPlayOnQueueSelection(
                autoPlayWhenPaused = false,
                isCurrentMediaItemDifferent = true,
                isCurrentlyPlaying = false
            )
        )
        assertFalse(
            shouldAutoPlayOnQueueSelection(
                autoPlayWhenPaused = true,
                isCurrentMediaItemDifferent = false,
                isCurrentlyPlaying = false
            )
        )
        assertFalse(
            shouldAutoPlayOnQueueSelection(
                autoPlayWhenPaused = true,
                isCurrentMediaItemDifferent = true,
                isCurrentlyPlaying = true
            )
        )
    }
}

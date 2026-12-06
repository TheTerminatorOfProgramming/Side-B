package com.ttop.audiodeck.ui.screen.player.cover.page

import android.os.Bundle
import android.util.TypedValue
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import androidx.core.os.BundleCompat
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import coil3.dispose
import coil3.request.Disposable
import coil3.request.allowHardware
import coil3.request.crossfade
import coil3.toBitmap
import com.google.android.material.card.MaterialCardView
import com.google.android.material.imageview.ShapeableImageView
import com.google.android.material.shape.CornerFamily
import com.google.android.material.shape.RelativeCornerSize
import com.google.android.material.shape.ShapeAppearanceModel
import com.ttop.audiodeck.R
import com.ttop.audiodeck.coil.songImage
import com.ttop.audiodeck.core.model.PaletteColor
import com.ttop.audiodeck.core.model.theme.NowPlayingScreen
import com.ttop.audiodeck.core.palette.PaletteProcessor
import com.ttop.audiodeck.data.model.Song
import com.ttop.audiodeck.extensions.EXTRA_SONG
import com.ttop.audiodeck.extensions.requestContext
import com.ttop.audiodeck.extensions.withArgs
import com.ttop.audiodeck.ui.component.views.AudioDeckShapeableImageView
import com.ttop.audiodeck.util.Preferences
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class ImageFragment : Fragment() {

    private var isColorReady = false
    private lateinit var color: PaletteColor
    private lateinit var song: Song
    private var colorReceiver: ColorReceiver? = null
    private var request = 0

    private var disposable: Disposable? = null
    private var albumCover: ImageView? = null

    private var carouselImage: MaterialCardView? = null

    private val nowPlayingScreen: NowPlayingScreen
        get() = Preferences.nowPlayingScreen

    private fun getLayoutWithPlayerTheme(): Int {
        return nowPlayingScreen.albumCoverLayoutRes
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        song = BundleCompat.getParcelable(requireArguments(), EXTRA_SONG, Song::class.java)!!
    }

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        return inflater.inflate(getLayoutWithPlayerTheme(), container, false)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        albumCover = view.findViewById(R.id.player_image)
        if (nowPlayingScreen.albumCoverLayoutRes == R.layout.fragment_album_cover_carousel || nowPlayingScreen.albumCoverLayoutRes == R.layout.fragment_album_cover_cover_flow) {
            carouselImage = view.findViewById(R.id.player_image_card)
        }
        setupImageStyle()
        loadAlbumCover()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        albumCover?.dispose()
        colorReceiver = null
    }

    private fun setupImageStyle() {
        if (!nowPlayingScreen.supportsCustomCornerRadius)
            return

        val useCircularCover = Preferences.roundAlbumCover
        val shapeModel = if (useCircularCover) {
            ShapeAppearanceModel.builder()
                .setAllCorners(CornerFamily.ROUNDED, 0f)
                .setAllCornerSizes(RelativeCornerSize(0.5f))
                .build()
        } else {
            requestContext {
                val cornerRadiusPx = TypedValue.applyDimension(
                    TypedValue.COMPLEX_UNIT_DIP,
                    18f,
                    resources.displayMetrics
                )
                ShapeAppearanceModel.builder()
                    .setAllCorners(CornerFamily.ROUNDED, cornerRadiusPx)
                    .build()
            } ?: return
        }

        (albumCover as? AudioDeckShapeableImageView)?.isCircular = useCircularCover

        if (nowPlayingScreen.albumCoverLayoutRes == R.layout.fragment_album_cover_carousel ||
            nowPlayingScreen.albumCoverLayoutRes == R.layout.fragment_album_cover_cover_flow
        ) {
            carouselImage?.shapeAppearanceModel = shapeModel
        }
        (albumCover as? ShapeableImageView)?.shapeAppearanceModel = shapeModel
    }

    private fun loadAlbumCover() {
        disposable?.dispose()
        disposable = albumCover?.songImage(song) {
            allowHardware(false)
            crossfade(false)
            memoryCacheKey("nowplaying:song:${song.id}")
            listener(
                onError = { request, result ->
                    context?.let {
                        setPalette(PaletteColor.errorColor(it))
                    }
                },
                onSuccess = { request, result ->
                    viewLifecycleOwner.lifecycleScope.launch {
                        val color = withContext(Dispatchers.Default) {
                            context?.let { fragmentCtx ->
                                PaletteProcessor.getPaletteColor(fragmentCtx, result.image.toBitmap())
                            }
                        }
                        if (isActive && color != null) {
                            setPalette(color)
                        }
                    }
                }
            )
        }
    }

    private fun setPalette(color: PaletteColor) {
        this.color = color
        isColorReady = true
        if (colorReceiver != null) {
            colorReceiver!!.onColorReady(color, request)
            colorReceiver = null
        }
    }

    fun receivePalette(paletteReceiver: ColorReceiver, request: Int) {
        if (isColorReady) {
            paletteReceiver.onColorReady(color, request)
        } else {
            this.colorReceiver = paletteReceiver
            this.request = request
        }
    }

    interface ColorReceiver {
        fun onColorReady(color: PaletteColor, request: Int)
    }

    companion object {
        fun newInstance(song: Song) = ImageFragment().withArgs {
            putParcelable(EXTRA_SONG, song)
        }
    }
}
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
import coil3.request.crossfade
import coil3.toBitmap
import com.bumptech.glide.Glide
import com.google.android.material.card.MaterialCardView
import com.google.android.material.imageview.ShapeableImageView
import com.google.android.material.shape.CornerFamily
import com.google.android.material.shape.ShapeAppearanceModel
import com.ttop.audiodeck.R
import com.ttop.audiodeck.core.model.theme.NowPlayingScreen
import com.ttop.audiodeck.data.model.Song
import com.ttop.audiodeck.extensions.EXTRA_SONG
import com.ttop.audiodeck.extensions.glide.asBitmapPalette
import com.ttop.audiodeck.extensions.glide.getSongGlideModel
import com.ttop.audiodeck.extensions.glide.songOptions
import com.ttop.audiodeck.extensions.requestContext
import com.ttop.audiodeck.extensions.requestView
import com.ttop.audiodeck.extensions.withArgs
import com.ttop.audiodeck.glide.AudioDeckColoredTarget
import com.ttop.audiodeck.util.Preferences
import com.ttop.audiodeck.util.color.MediaNotificationProcessor
import com.bumptech.glide.request.target.Target
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class ImageFragment : Fragment() {

    private var isColorReady = false
    private lateinit var color: MediaNotificationProcessor
    private lateinit var song: Song
    private var colorReceiver: ColorReceiver? = null
    private var request = 0

    private var target: Target<*>? = null
    private var albumCover: ImageView? = null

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
        setupImageStyle()
        loadAlbumCover()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        Glide.with(this).clear(target)
        colorReceiver = null
    }

    private fun setupImageStyle() {
        if (!nowPlayingScreen.supportsCustomCornerRadius)
            return

        val shapeModel = requestContext {
            val cornerRadius = Preferences.getNowPlayingImageCornerRadius(requireContext())
            val cornerRadiusPx = TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, cornerRadius.toFloat(), resources.displayMetrics)
            ShapeAppearanceModel.builder()
                .setAllCorners(CornerFamily.ROUNDED, cornerRadiusPx)
                .build()
        } ?: return

        val image = albumCover as ShapeableImageView
        image.shapeAppearanceModel = shapeModel
    }

    private fun loadAlbumCover() {
        Glide.with(this).clear(target)

        if (albumCover != null) {
            target = Glide.with(this)
                .asBitmapPalette()
                .load(song.getSongGlideModel())
                .songOptions(song)
                .dontAnimate()
                .into(object : AudioDeckColoredTarget(albumCover!!) {
                    override fun onColorReady(colors: MediaNotificationProcessor) {
                        setPalette(colors)
                        }
                })
        }
    }

    private fun setPalette(color: MediaNotificationProcessor) {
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
        fun onColorReady(color: MediaNotificationProcessor, request: Int)
    }

    companion object {
        fun newInstance(song: Song) = ImageFragment().withArgs {
            putParcelable(EXTRA_SONG, song)
        }
    }
}
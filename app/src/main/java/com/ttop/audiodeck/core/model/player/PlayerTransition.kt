package com.ttop.audiodeck.core.model.player

import androidx.viewpager.widget.ViewPager
import com.ttop.audiodeck.R
import com.ttop.audiodeck.ui.component.transform.*

enum class PlayerTransition(val nameRes: Int) {
    Carousel(R.string.carousel),
    Cascading(R.string.cascading),
    CoverFlow(R.string.cover_flow),
    Depth(R.string.depth),
    Gate(R.string.gate),
    Hinge(R.string.hinge),
    HorizontalFlip(R.string.horizontal_flip),
    Parallax(R.string.parallax),
    Pop(R.string.pop),
    Simple(R.string.simple),
    Stack(R.string.stack),
    VerticalFlip(R.string.vertical_flip),
    ZoomOut(R.string.zoom_out);

    val transformerFactory: (Int) -> Pair<ViewPager.PageTransformer?, Boolean>
        get() = when (this) {
            Carousel -> { _ -> CarouselPagerTransformer() to true }
            Cascading -> { _ -> CascadingPageTransformer() to true }
            CoverFlow -> { _ -> CoverFlowPagerTransformer() to true }
            Depth -> { _ -> DepthTransformation() to true }
            Gate -> { _ -> GateTransformer() to true }
            Hinge -> { _ -> HingeTransformation() to true }
            HorizontalFlip -> { _ -> HorizontalFlipTransformation() to true }
            Parallax -> { id -> ParallaxPagerTransformer(id).apply { setSpeed(0.3f) } to false}
            Pop -> { _ -> PopTransformer() to true }
            Simple -> { _ -> Pair(null, true) }
            Stack -> { _ -> VerticalStackTransformer() to true }
            VerticalFlip -> { _ -> VerticalFlipTransformation() to true }
            ZoomOut -> { _ -> ZoomOutPageTransformer() to true }
        }
}
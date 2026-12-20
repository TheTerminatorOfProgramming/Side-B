package com.ttop.audiodeck.core.model.player

import androidx.annotation.StringRes
import com.ttop.audiodeck.R

enum class PlayerTransition(@param:StringRes val nameRes: Int) {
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
    ZoomOut(R.string.zoom_out)
}

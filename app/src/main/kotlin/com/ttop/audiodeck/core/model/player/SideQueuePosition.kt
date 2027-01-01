package com.ttop.audiodeck.core.model.player

enum class SideQueuePosition {
    Top,
    Bottom,
    Right,
    Left;

    val isHorizontalSplit: Boolean
        get() = (this == Left) || (this == Right)
}

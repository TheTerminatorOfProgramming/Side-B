package com.ttop.audiodeck.core.model.player

enum class SideQueuePosition {
    Top,
    Bottom,
    Left,
    Right;

    val isHorizontalSplit: Boolean
        get() = (this == Left) || (this == Right)
}

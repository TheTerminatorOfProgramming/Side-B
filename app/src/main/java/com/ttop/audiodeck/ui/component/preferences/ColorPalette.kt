package com.ttop.audiodeck.ui.component.preferences

import android.graphics.Color
import androidx.core.graphics.toColorInt

object ColorPalette {
    val sortedColorPairs = arrayOf(
        Pair("#DC143C".toColorInt(), "Crimson Blaze"),
        Pair("#CD5C5C".toColorInt(), "Indian Red"),
        Pair("#E0115F".toColorInt(), "Ruby Mirage"),
        Pair("#FF6F61".toColorInt(), "Sunset Coral"),
        Pair("#FF7F50".toColorInt(), "Coral Reef"),
        Pair("#FF4500".toColorInt(), "Orange Red"),
        Pair("#FFA500".toColorInt(), "Tangerine Dream"),
        Pair("#FFBF00".toColorInt(), "Electric Amber"),
        Pair("#FFD700".toColorInt(), "Golden Sunburst"),
        Pair("#CCFF00".toColorInt(), "Cyber Lime"),
        Pair("#32CD32".toColorInt(), "Lime Green"),
        Pair("#00FF7F".toColorInt(), "Spring Green"),
        Pair("#00FA9A".toColorInt(), "Medium Spring Green"),
        Pair("#50C878".toColorInt(), "Emerald Mist"),
        Pair("#01796F".toColorInt(), "Pine Needle"),
        Pair("#2E8B57".toColorInt(), "Sea Green"),
        Pair("#008B8B".toColorInt(), "Mystic Teal"),
        Pair("#00CED1".toColorInt(), "Dark Turquoise"),
        Pair("#48D1CC".toColorInt(), "Medium Turquoise"),
        Pair("#7FFFD4".toColorInt(), "Aqua Marine"),
        Pair("#A5F2F3".toColorInt(), "Arctic Frost"),
        Pair("#0F52BA".toColorInt(), "Ocean Sapphire"),
        Pair("#2A52BE".toColorInt(), "Sapphire Glow"),
        Pair("#6495ED".toColorInt(), "Cornflower Blue"),
        Pair("#1E90FF".toColorInt(), "Dodger Blue"),
        Pair("#4169E1".toColorInt(), "Royal Blue"),
        Pair("#191970".toColorInt(), "Midnight Blue"),
        Pair("#4B0082".toColorInt(), "Neon Indigo"),
        Pair("#8A2BE2".toColorInt(), "Electric Violet"),
        Pair("#7B68EE".toColorInt(), "Medium Slate Blue"),
        Pair("#9966CC".toColorInt(), "Slate Orchid"),
        Pair("#8B008B".toColorInt(), "Lavender Twilight"),
        Pair("#DA70D6".toColorInt(), "Neon Orchid"),
        Pair("#682860".toColorInt(), "Velvet Plum"),
        Pair("#C71585".toColorInt(), "Medium Violet Red"),
        Pair("#FF1493".toColorInt(), "Deep Pink"),
        Pair("#FF69B4".toColorInt(), "Hot Pink"),
        Pair("#DB7093".toColorInt(), "Pale Violet Red"),
        Pair("#FFDAB9".toColorInt(), "Honeyed Peach"),
        Pair("#FFF8E7".toColorInt(), "Cosmic Latte"),
        Pair("#800000".toColorInt(), "Maroon"),
        Pair("#A52A2A".toColorInt(), "Brown"),
        Pair("#D2691E".toColorInt(), "Chocolate"),
        Pair("#F4A460".toColorInt(), "Sandy Brown"),
        Pair("#B8860B".toColorInt(), "Dark Goldenrod"),
        Pair("#ADFF2F".toColorInt(), "Green Yellow"),
        Pair("#006400".toColorInt(), "Dark Green"),
        Pair("#228B22".toColorInt(), "Forest Green"),
        Pair("#66CDAA".toColorInt(), "Medium Aquamarine"),
        Pair("#20B2AA".toColorInt(), "Light Sea Green"),
        Pair("#5F9EA0".toColorInt(), "Cadet Blue"),
        Pair("#4682B4".toColorInt(), "Steel Blue"),
        Pair("#000080".toColorInt(), "Navy"),
        Pair("#483D8B".toColorInt(), "Dark Slate Blue"),
        Pair("#9370DB".toColorInt(), "Medium Purple"),
        Pair("#41006F".toColorInt(), "Deep Indigo"),
        Pair("#BA55D3".toColorInt(), "Medium Orchid"),
        Pair("#FFC0CB".toColorInt(), "Pink"),
        Pair("#FFE4E1".toColorInt(), "Misty Rose"),
        Pair("#DCDCDC".toColorInt(), "Gainsboro")
    ).sortedWith(Comparator { p1, p2 ->
        val hsv1 = FloatArray(3)
        val hsv2 = FloatArray(3)
        Color.colorToHSV(p1.first, hsv1)
        Color.colorToHSV(p2.first, hsv2)
        when {
            hsv1[0] != hsv2[0] -> hsv1[0].compareTo(hsv2[0])
            hsv1[1] != hsv2[1] -> hsv1[1].compareTo(hsv2[1])
            else -> hsv1[2].compareTo(hsv2[2])
        }
    })

    val colorChoices = sortedColorPairs.map { it.first }.toIntArray()
    val colorNames = sortedColorPairs.map { it.second }.toTypedArray()
}

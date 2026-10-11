package com.ttop.audiodeck.util.color

import android.graphics.Color
import android.util.Log
import androidx.annotation.ColorInt
import androidx.annotation.FloatRange
import androidx.annotation.IntRange

object NotificationColorUtil {

    private const val TAG = "NotificationColorUtil"

    fun findContrastColor(color: Int, other: Int, findFg: Boolean, minRatio: Double): Int {
        var fg = if (findFg) color else other
        var bg = if (!findFg) color else other
        if (ColorUtilsFromCompat.calculateContrast(fg, bg) >= minRatio) {
            return color
        }

        val lab = doubleArrayOf(0.0, 0.0, 0.0)
        ColorUtilsFromCompat.colorToLAB(if (findFg) fg else bg, lab)

        var low = 0.0
        var high = lab[0]
        val a = lab[1]
        val b = lab[2]
        for (i in 0..14) {
            if (high - low <= 0.00001) break
            val l = (low + high) / 2.0
            if (findFg) {
                fg = ColorUtilsFromCompat.LABToColor(l, a, b)
            } else {
                bg = ColorUtilsFromCompat.LABToColor(l, a, b)
            }
            if (ColorUtilsFromCompat.calculateContrast(fg, bg) > minRatio) {
                low = l
            } else {
                high = l
            }
        }
        return ColorUtilsFromCompat.LABToColor(low, a, b)
    }

    fun findContrastColorAgainstDark(color: Int, other: Int, findFg: Boolean, minRatio: Double): Int {
        var fg = if (findFg) color else other
        var bg = if (!findFg) color else other
        if (ColorUtilsFromCompat.calculateContrast(fg, bg) >= minRatio) {
            return color
        }

        val hsl = floatArrayOf(0f, 0f, 0f)
        ColorUtilsFromCompat.colorToHSL(if (findFg) fg else bg, hsl)

        var low = hsl[2]
        var high = 1f
        for (i in 0..14) {
            if (high - low <= 0.00001) break
            val l = (low + high) / 2f
            hsl[2] = l
            if (findFg) {
                fg = ColorUtilsFromCompat.HSLToColor(hsl)
            } else {
                bg = ColorUtilsFromCompat.HSLToColor(hsl)
            }
            if (ColorUtilsFromCompat.calculateContrast(fg, bg) > minRatio) {
                high = l
            } else {
                low = l
            }
        }
        return if (findFg) fg else bg
    }

    fun changeColorLightness(baseColor: Int, amount: Int): Int {
        val result = ColorUtilsFromCompat.getTempDouble3Array()
        ColorUtilsFromCompat.colorToLAB(baseColor, result)
        result[0] = Math.max(Math.min(100.0, result[0] + amount), 0.0)
        return ColorUtilsFromCompat.LABToColor(result[0], result[1], result[2])
    }

    fun calculateLuminance(backgroundColor: Int): Double {
        return ColorUtilsFromCompat.calculateLuminance(backgroundColor)
    }

    fun calculateContrast(foregroundColor: Int, backgroundColor: Int): Double {
        return ColorUtilsFromCompat.calculateContrast(foregroundColor, backgroundColor)
    }

    fun satisfiesTextContrast(backgroundColor: Int, foregroundColor: Int): Boolean {
        return calculateContrast(foregroundColor, backgroundColor) >= 4.5
    }

    object ColorUtilsFromCompat {
        private const val XYZ_WHITE_REFERENCE_X = 95.047
        private const val XYZ_WHITE_REFERENCE_Y = 100.0
        private const val XYZ_WHITE_REFERENCE_Z = 108.883
        private const val XYZ_EPSILON = 0.008856
        private const val XYZ_KAPPA = 903.3

        private val TEMP_ARRAY = ThreadLocal<DoubleArray>()

        fun compositeColors(@ColorInt foreground: Int, @ColorInt background: Int): Int {
            val bgAlpha = Color.alpha(background)
            val fgAlpha = Color.alpha(foreground)
            val a = compositeAlpha(fgAlpha, bgAlpha)

            val r = compositeComponent(Color.red(foreground), fgAlpha, Color.red(background), bgAlpha, a)
            val g = compositeComponent(Color.green(foreground), fgAlpha, Color.green(background), bgAlpha, a)
            val b = compositeComponent(Color.blue(foreground), fgAlpha, Color.blue(background), bgAlpha, a)

            return Color.argb(a, r, g, b)
        }

        private fun compositeAlpha(foregroundAlpha: Int, backgroundAlpha: Int): Int {
            return 0xFF - (((0xFF - backgroundAlpha) * (0xFF - foregroundAlpha)) / 0xFF)
        }

        private fun compositeComponent(fgC: Int, fgA: Int, bgC: Int, bgA: Int, a: Int): Int {
            if (a == 0) return 0
            return ((0xFF * fgC * fgA) + (bgC * bgA * (0xFF - fgA))) / (a * 0xFF)
        }

        @FloatRange(from = 0.0, to = 1.0)
        fun calculateLuminance(@ColorInt color: Int): Double {
            val result = getTempDouble3Array()
            colorToXYZ(color, result)
            return result[1] / 100.0
        }

        fun calculateContrast(@ColorInt foreground: Int, @ColorInt background: Int): Double {
            if (Color.alpha(background) != 255) {
                Log.wtf(TAG, "background can not be translucent: #${Integer.toHexString(background)}")
            }
            var fg = foreground
            if (Color.alpha(fg) < 255) {
                fg = compositeColors(fg, background)
            }

            val luminance1 = calculateLuminance(fg) + 0.05
            val luminance2 = calculateLuminance(background) + 0.05

            return Math.max(luminance1, luminance2) / Math.min(luminance1, luminance2)
        }

        fun colorToLAB(@ColorInt color: Int, outLab: DoubleArray) {
            RGBToLAB(Color.red(color), Color.green(color), Color.blue(color), outLab)
        }

        fun RGBToLAB(
            @IntRange(from = 0x0, to = 0xFF) r: Int,
            @IntRange(from = 0x0, to = 0xFF) g: Int,
            @IntRange(from = 0x0, to = 0xFF) b: Int,
            outLab: DoubleArray
        ) {
            RGBToXYZ(r, g, b, outLab)
            XYZToLAB(outLab[0], outLab[1], outLab[2], outLab)
        }

        fun colorToXYZ(@ColorInt color: Int, outXyz: DoubleArray) {
            RGBToXYZ(Color.red(color), Color.green(color), Color.blue(color), outXyz)
        }

        fun RGBToXYZ(
            @IntRange(from = 0x0, to = 0xFF) r: Int,
            @IntRange(from = 0x0, to = 0xFF) g: Int,
            @IntRange(from = 0x0, to = 0xFF) b: Int,
            outXyz: DoubleArray
        ) {
            require(outXyz.size == 3) { "outXyz must have a length of 3." }

            var sr = r / 255.0
            sr = if (sr < 0.04045) sr / 12.92 else Math.pow((sr + 0.055) / 1.055, 2.4)
            var sg = g / 255.0
            sg = if (sg < 0.04045) sg / 12.92 else Math.pow((sg + 0.055) / 1.055, 2.4)
            var sb = b / 255.0
            sb = if (sb < 0.04045) sb / 12.92 else Math.pow((sb + 0.055) / 1.055, 2.4)

            outXyz[0] = 100.0 * (sr * 0.4124 + sg * 0.3576 + sb * 0.1805)
            outXyz[1] = 100.0 * (sr * 0.2126 + sg * 0.7152 + sb * 0.0722)
            outXyz[2] = 100.0 * (sr * 0.0193 + sg * 0.1192 + sb * 0.9505)
        }

        fun XYZToLAB(
            @FloatRange(from = 0.0, to = XYZ_WHITE_REFERENCE_X) x: Double,
            @FloatRange(from = 0.0, to = XYZ_WHITE_REFERENCE_Y) y: Double,
            @FloatRange(from = 0.0, to = XYZ_WHITE_REFERENCE_Z) z: Double,
            outLab: DoubleArray
        ) {
            var xVal = x
            var yVal = y
            var zVal = z
            require(outLab.size == 3) { "outLab must have a length of 3." }
            xVal = pivotXyzComponent(xVal / XYZ_WHITE_REFERENCE_X)
            yVal = pivotXyzComponent(yVal / XYZ_WHITE_REFERENCE_Y)
            zVal = pivotXyzComponent(zVal / XYZ_WHITE_REFERENCE_Z)
            outLab[0] = Math.max(0.0, 116.0 * yVal - 16.0)
            outLab[1] = 500.0 * (xVal - yVal)
            outLab[2] = 200.0 * (yVal - zVal)
        }

        fun LABToXYZ(
            @FloatRange(from = 0.0, to = 100.0) l: Double,
            @FloatRange(from = -128.0, to = 127.0) a: Double,
            @FloatRange(from = -128.0, to = 127.0) b: Double,
            outXyz: DoubleArray
        ) {
            val fy = (l + 16.0) / 116.0
            val fx = a / 500.0 + fy
            val fz = fy - b / 200.0

            var tmp = Math.pow(fx, 3.0)
            val xr = if (tmp > XYZ_EPSILON) tmp else (116.0 * fx - 16.0) / XYZ_KAPPA
            val yr = if (l > XYZ_KAPPA * XYZ_EPSILON) Math.pow(fy, 3.0) else l / XYZ_KAPPA

            tmp = Math.pow(fz, 3.0)
            val zr = if (tmp > XYZ_EPSILON) tmp else (116.0 * fz - 16.0) / XYZ_KAPPA

            outXyz[0] = xr * XYZ_WHITE_REFERENCE_X
            outXyz[1] = yr * XYZ_WHITE_REFERENCE_Y
            outXyz[2] = zr * XYZ_WHITE_REFERENCE_Z
        }

        @ColorInt
        fun XYZToColor(
            @FloatRange(from = 0.0, to = XYZ_WHITE_REFERENCE_X) x: Double,
            @FloatRange(from = 0.0, to = XYZ_WHITE_REFERENCE_Y) y: Double,
            @FloatRange(from = 0.0, to = XYZ_WHITE_REFERENCE_Z) z: Double
        ): Int {
            var r = (x * 3.2406 + y * -1.5372 + z * -0.4986) / 100.0
            var g = (x * -0.9689 + y * 1.8758 + z * 0.0415) / 100.0
            var b = (x * 0.0557 + y * -0.2040 + z * 1.0570) / 100.0

            r = if (r > 0.0031308) 1.055 * Math.pow(r, 1.0 / 2.4) - 0.055 else 12.92 * r
            g = if (g > 0.0031308) 1.055 * Math.pow(g, 1.0 / 2.4) - 0.055 else 12.92 * g
            b = if (b > 0.0031308) 1.055 * Math.pow(b, 1.0 / 2.4) - 0.055 else 12.92 * b

            return Color.rgb(
                constrain(Math.round(r * 255.0).toInt(), 0, 255),
                constrain(Math.round(g * 255.0).toInt(), 0, 255),
                constrain(Math.round(b * 255.0).toInt(), 0, 255)
            )
        }

        @ColorInt
        fun LABToColor(
            @FloatRange(from = 0.0, to = 100.0) l: Double,
            @FloatRange(from = -128.0, to = 127.0) a: Double,
            @FloatRange(from = -128.0, to = 127.0) b: Double
        ): Int {
            val result = getTempDouble3Array()
            LABToXYZ(l, a, b, result)
            return XYZToColor(result[0], result[1], result[2])
        }

        private fun constrain(amount: Int, low: Int, high: Int): Int {
            return if (amount < low) low else Math.min(amount, high)
        }

        private fun constrain(amount: Float, low: Float, high: Float): Float {
            return if (amount < low) low else Math.min(amount, high)
        }

        private fun pivotXyzComponent(component: Double): Double {
            return if (component > XYZ_EPSILON) Math.pow(component, 1.0 / 3.0) else (XYZ_KAPPA * component + 16.0) / 116.0
        }

        fun getTempDouble3Array(): DoubleArray {
            var result = TEMP_ARRAY.get()
            if (result == null) {
                result = DoubleArray(3)
                TEMP_ARRAY.set(result)
            }
            return result
        }

        @ColorInt
        fun HSLToColor(hsl: FloatArray): Int {
            val h = hsl[0]
            val s = hsl[1]
            val l = hsl[2]

            val c = (1f - Math.abs(2f * l - 1f)) * s
            val m = l - 0.5f * c
            val x = c * (1f - Math.abs((h / 60f % 2f) - 1f))

            val hueSegment = (h / 60f).toInt()

            var r = 0f
            var g = 0f
            var b = 0f

            when (hueSegment) {
                0 -> {
                    r = c + m
                    g = x + m
                    b = m
                }
                1 -> {
                    r = x + m
                    g = c + m
                    b = m
                }
                2 -> {
                    r = m
                    g = c + m
                    b = x + m
                }
                3 -> {
                    r = m
                    g = x + m
                    b = c + m
                }
                4 -> {
                    r = x + m
                    g = m
                    b = c + m
                }
                5, 6 -> {
                    r = c + m
                    g = m
                    b = x + m
                }
            }

            val ri = constrain(Math.round(255f * r), 0, 255)
            val gi = constrain(Math.round(255f * g), 0, 255)
            val bi = constrain(Math.round(255f * b), 0, 255)

            return Color.rgb(ri, gi, bi)
        }

        fun colorToHSL(@ColorInt color: Int, outHsl: FloatArray) {
            RGBToHSL(Color.red(color), Color.green(color), Color.blue(color), outHsl)
        }

        fun RGBToHSL(
            @IntRange(from = 0x0, to = 0xFF) r: Int,
            @IntRange(from = 0x0, to = 0xFF) g: Int,
            @IntRange(from = 0x0, to = 0xFF) b: Int,
            outHsl: FloatArray
        ) {
            val rf = r / 255f
            val gf = g / 255f
            val bf = b / 255f

            val max = Math.max(rf, Math.max(gf, bf))
            val min = Math.min(rf, Math.min(gf, bf))
            val deltaMaxMin = max - min

            var h: Float
            val s: Float
            val l = (max + min) / 2f

            if (max == min) {
                h = 0f
                s = 0f
            } else {
                h = when (max) {
                    rf -> ((gf - bf) / deltaMaxMin) % 6f
                    gf -> ((bf - rf) / deltaMaxMin) + 2f
                    else -> ((rf - gf) / deltaMaxMin) + 4f
                }
                s = deltaMaxMin / (1f - Math.abs(2f * l - 1f))
            }

            h = (h * 60f) % 360f
            if (h < 0) {
                h += 360f
            }

            outHsl[0] = constrain(h, 0f, 360f)
            outHsl[1] = constrain(s, 0f, 1f)
            outHsl[2] = constrain(l, 0f, 1f)
        }
    }
}

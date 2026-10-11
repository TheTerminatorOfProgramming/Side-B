package com.ttop.audiodeck.ui.component.views

import android.content.Context
import android.content.res.TypedArray
import android.graphics.Paint
import android.util.AttributeSet
import android.util.TypedValue
import androidx.annotation.FontRes
import com.google.android.material.textview.MaterialTextView
import com.ttop.audiodeck.R

open class BaselineGridTextView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = android.R.attr.textViewStyle
) : MaterialTextView(context, attrs, defStyleAttr) {

    private val fourDip: Float

    private var extraBottomPadding = 0
    private var extraTopPadding = 0

    @FontRes
    private var fontResId = 0
    private var lineHeightHint = 0f
    private var lineHeightMultiplierHint = 1f
    private var maxLinesByHeight = false

    init {
        val a = context.obtainStyledAttributes(attrs, R.styleable.BaselineGridTextView, defStyleAttr, 0)

        if (a.hasValue(R.styleable.BaselineGridTextView_android_textAppearance)) {
            val textAppearanceId = a.getResourceId(
                R.styleable.BaselineGridTextView_android_textAppearance,
                android.R.style.TextAppearance
            )
            val ta = context.obtainStyledAttributes(textAppearanceId, R.styleable.BaselineGridTextView)
            parseTextAttrs(ta)
            ta.recycle()
        }

        parseTextAttrs(a)
        maxLinesByHeight = a.getBoolean(R.styleable.BaselineGridTextView_maxLinesByHeight, false)
        a.recycle()

        fourDip = TypedValue.applyDimension(
            TypedValue.COMPLEX_UNIT_DIP, 4f, resources.displayMetrics
        )
        computeLineHeight()
    }

    override fun getCompoundPaddingBottom(): Int {
        return super.getCompoundPaddingBottom() + extraBottomPadding
    }

    override fun getCompoundPaddingTop(): Int {
        return super.getCompoundPaddingTop() + extraTopPadding
    }

    @FontRes
    fun getFontResId(): Int = fontResId

    fun getLineHeightHint(): Float = lineHeightHint

    fun setLineHeightHint(lineHeightHint: Float) {
        this.lineHeightHint = lineHeightHint
        computeLineHeight()
    }

    fun getLineHeightMultiplierHint(): Float = lineHeightMultiplierHint

    fun setLineHeightMultiplierHint(lineHeightMultiplierHint: Float) {
        this.lineHeightMultiplierHint = lineHeightMultiplierHint
        computeLineHeight()
    }

    fun getMaxLinesByHeight(): Boolean = maxLinesByHeight

    fun setMaxLinesByHeight(maxLinesByHeight: Boolean) {
        this.maxLinesByHeight = maxLinesByHeight
        requestLayout()
    }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        extraTopPadding = 0
        extraBottomPadding = 0
        super.onMeasure(widthMeasureSpec, heightMeasureSpec)
        var height = measuredHeight
        height += ensureBaselineOnGrid()
        height += ensureHeightGridAligned(height)
        setMeasuredDimension(measuredWidth, height)
        checkMaxLines(height, MeasureSpec.getMode(heightMeasureSpec))
    }

    private fun checkMaxLines(height: Int, heightMode: Int) {
        if (!maxLinesByHeight || heightMode != MeasureSpec.EXACTLY) {
            return
        }

        val textHeight = height - compoundPaddingTop - compoundPaddingBottom
        val completeLines = (textHeight / lineHeight).toInt()
        maxLines = completeLines
    }

    private fun computeLineHeight() {
        val fm = paint.fontMetrics
        val fontHeight = Math.abs(fm.ascent - fm.descent) + fm.leading
        val desiredLineHeight = if (lineHeightHint > 0) lineHeightHint else lineHeightMultiplierHint * fontHeight

        val baselineAlignedLineHeight = ((fourDip * Math.ceil((desiredLineHeight / fourDip).toDouble())) + 0.5f).toInt()
        setLineSpacing((baselineAlignedLineHeight - fontHeight), 1f)
    }

    private fun ensureBaselineOnGrid(): Int {
        val baseline = baseline.toFloat()
        val gridAlign = baseline % fourDip
        if (gridAlign != 0f) {
            extraTopPadding = (fourDip - Math.ceil(gridAlign.toDouble())).toInt()
        }
        return extraTopPadding
    }

    private fun ensureHeightGridAligned(height: Int): Int {
        val gridOverhang = height.toFloat() % fourDip
        if (gridOverhang != 0f) {
            extraBottomPadding = (fourDip - Math.ceil(gridOverhang.toDouble())).toInt()
        }
        return extraBottomPadding
    }

    private fun parseTextAttrs(a: TypedArray) {
        if (a.hasValue(R.styleable.BaselineGridTextView_lineHeightMultiplierHint)) {
            lineHeightMultiplierHint = a.getFloat(R.styleable.BaselineGridTextView_lineHeightMultiplierHint, 1f)
        }
        if (a.hasValue(R.styleable.BaselineGridTextView_lineHeightHint)) {
            lineHeightHint = a.getDimensionPixelSize(R.styleable.BaselineGridTextView_lineHeightHint, 0).toFloat()
        }
        if (a.hasValue(R.styleable.BaselineGridTextView_android_fontFamily)) {
            fontResId = a.getResourceId(R.styleable.BaselineGridTextView_android_fontFamily, 0)
        }
    }
}

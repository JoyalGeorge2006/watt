package com.joyalgeorge.watt.overlay

import android.content.Context
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.util.TypedValue
import android.view.Gravity
import android.widget.LinearLayout
import android.widget.TextView
import com.joyalgeorge.watt.domain.OverlaySize
import com.joyalgeorge.watt.ui.theme.OverlayPalette

/** What one overlay chip says. [measured] is false when the phone reported nothing. */
data class OverlayChipState(
    val label: String,
    val value: String,
    val detail: String?,
    val measured: Boolean,
    val size: OverlaySize,
    val showLabel: Boolean,
)

/**
 * The chip an overlay draws. A plain view on purpose: it is added to the window manager from a
 * service, where there is no Compose owner, and the same view renders the preview in settings.
 */
class OverlayChipView(context: Context) : LinearLayout(context) {

    private val labelView = TextView(context)
    private val valueView = TextView(context)
    private val detailView = TextView(context)

    init {
        orientation = VERTICAL
        gravity = Gravity.START
        isClickable = false
        isFocusable = false
        listOf(labelView, valueView, detailView).forEach { text ->
            text.maxLines = 1
            addView(text)
        }
    }

    fun render(state: OverlayChipState, palette: OverlayPalette) {
        val horizontal = dp(state.size.padDp)
        setPadding(horizontal, dp(7), horizontal, dp(8))
        background = GradientDrawable().apply {
            cornerRadius = dp(20).toFloat()
            setColor(palette.container)
            setStroke(1, palette.outline)
        }

        labelView.apply {
            text = state.label
            setTextSize(TypedValue.COMPLEX_UNIT_SP, state.size.titleSp)
            setTextColor(palette.muted)
            visibility = if (state.showLabel) VISIBLE else GONE
        }
        valueView.apply {
            text = state.value
            setTextSize(TypedValue.COMPLEX_UNIT_SP, state.size.bodySp)
            setTextColor(if (state.measured) palette.content else palette.muted)
            setTypeface(typeface, if (state.measured) Typeface.BOLD else Typeface.NORMAL)
        }
        detailView.apply {
            text = state.detail.orEmpty()
            setTextSize(TypedValue.COMPLEX_UNIT_SP, state.size.titleSp)
            setTextColor(palette.muted)
            visibility = if (state.detail.isNullOrEmpty()) GONE else VISIBLE
        }

        contentDescription = listOfNotNull(
            state.label.takeIf { state.showLabel },
            state.value,
            state.detail,
        ).joinToString(" ")
    }

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()
}

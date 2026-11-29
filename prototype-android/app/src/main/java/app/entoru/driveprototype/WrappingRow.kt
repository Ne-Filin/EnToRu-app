package app.entoru.driveprototype

import android.content.Context
import android.view.View
import android.view.ViewGroup

/** A compact wrapping row for word tiles on narrow screens. */
internal class WrappingRow(context: Context) : ViewGroup(context) {
    private val gap = (6 * resources.displayMetrics.density + .5f).toInt()

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val available = MeasureSpec.getSize(widthMeasureSpec)
        var x = paddingLeft
        var y = paddingTop
        var lineHeight = 0
        for (index in 0 until childCount) {
            val child = getChildAt(index)
            if (child.visibility == View.GONE) continue
            measureChild(child, MeasureSpec.makeMeasureSpec(available - paddingLeft - paddingRight, MeasureSpec.AT_MOST), heightMeasureSpec)
            if (x > paddingLeft && x + child.measuredWidth > available - paddingRight) {
                x = paddingLeft
                y += lineHeight + gap
                lineHeight = 0
            }
            x += child.measuredWidth + gap
            lineHeight = maxOf(lineHeight, child.measuredHeight)
        }
        setMeasuredDimension(resolveSize(available, widthMeasureSpec),
            resolveSize(y + lineHeight + paddingBottom, heightMeasureSpec))
    }

    override fun onLayout(changed: Boolean, left: Int, top: Int, right: Int, bottom: Int) {
        val available = right - left - paddingRight
        var x = paddingLeft
        var y = paddingTop
        var lineHeight = 0
        for (index in 0 until childCount) {
            val child = getChildAt(index)
            if (child.visibility == View.GONE) continue
            if (x > paddingLeft && x + child.measuredWidth > available) {
                x = paddingLeft
                y += lineHeight + gap
                lineHeight = 0
            }
            child.layout(x, y, x + child.measuredWidth, y + child.measuredHeight)
            x += child.measuredWidth + gap
            lineHeight = maxOf(lineHeight, child.measuredHeight)
        }
    }
}

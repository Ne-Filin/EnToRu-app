package app.entoru.driveprototype

import android.graphics.Canvas
import android.graphics.Paint
import android.text.Layout
import android.text.SpannableString
import android.text.Spanned
import android.text.StaticLayout
import android.text.TextPaint
import android.text.style.ReplacementSpan
import kotlin.math.ceil
import kotlin.math.floor

/** Stretch actual space advances, so drawing, hit testing and selection use the same geometry. */
object ReaderJustification {
    fun format(text: String, paint: TextPaint, width: Int, spacingExtra: Float, spacingMultiplier: Float): CharSequence {
        if (width <= 0 || text.isEmpty()) return text
        val layout = StaticLayout.Builder.obtain(text, 0, text.length, TextPaint(paint), width)
            .setAlignment(Layout.Alignment.ALIGN_NORMAL)
            .setLineSpacing(spacingExtra, spacingMultiplier)
            .setBreakStrategy(Layout.BREAK_STRATEGY_SIMPLE)
            .setHyphenationFrequency(Layout.HYPHENATION_FREQUENCY_NONE)
            .setIncludePad(true)
            .build()
        val result = SpannableString(text)
        val naturalSpace = paint.measureText(" ")
        val baseSpace = ceil(naturalSpace).toInt()
        for (line in 0 until layout.lineCount) {
            val start = layout.getLineStart(line)
            val end = layout.getLineEnd(line)
            val visibleEnd = layout.getLineVisibleEnd(line)
            // Last lines of paragraphs must remain naturally aligned.
            if (end >= text.length || (end > 0 && text[end - 1] == '\n')) continue
            val spaces = (start until visibleEnd).filter { text[it] == ' ' && it > start && it + 1 < visibleEnd }
            if (spaces.isEmpty()) continue
            // ReplacementSpan measures integer pixels. Leave a small safety margin so rounding
            // cannot push the last word onto the next line on a different Android version.
            val rounding = ceil((baseSpace - naturalSpace) * spaces.size).toInt()
            // The line breaker also needs room for its trailing break space, even though
            // getLineMax excludes that space from the visible extent.
            val extra = (floor(width - layout.getLineMax(line)).toInt() - rounding - baseSpace - 2).coerceAtLeast(0)
            if (extra == 0) continue
            spaces.forEachIndexed { index, offset ->
                val advance = baseSpace + extra / spaces.size + if (index < extra % spaces.size) 1 else 0
                result.setSpan(JustifiedSpace(advance), offset, offset + 1, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
            }
        }
        return result
    }

    private class JustifiedSpace(private val width: Int) : ReplacementSpan() {
        override fun getSize(paint: Paint, text: CharSequence, start: Int, end: Int, fm: Paint.FontMetricsInt?): Int = width
        override fun draw(canvas: Canvas, text: CharSequence, start: Int, end: Int, x: Float, top: Int, y: Int, bottom: Int, paint: Paint) = Unit
    }
}

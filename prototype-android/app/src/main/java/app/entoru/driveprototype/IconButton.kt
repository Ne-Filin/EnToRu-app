package app.entoru.driveprototype

import android.content.Context
import android.graphics.drawable.Drawable
import android.widget.ImageButton
import android.widget.ImageView

internal fun Context.iconButton(
    symbol: Int, description: String, color: Int, fill: Drawable?, action: () -> Unit
) = ImageButton(this).apply {
    background = fill
    pressFeedback(color)
    setPadding(0, 0, 0, 0)
    scaleType = ImageView.ScaleType.CENTER_INSIDE
    setImageResource(symbol)
    setColorFilter(color)
    contentDescription = description
    isFocusable = true
    setOnClickListener { action() }
}

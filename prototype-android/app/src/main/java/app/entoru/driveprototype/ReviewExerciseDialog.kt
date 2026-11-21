package app.entoru.driveprototype

import android.app.Activity
import android.app.AlertDialog
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView

class ReviewExerciseDialog(
    private val activity: Activity,
    private val listName: String,
    private val dueCount: Int,
    private val configure: (AlertDialog) -> Unit,
    private val onChoose: (Int) -> Unit
) {
    private val ink = Color.rgb(31, 43, 40)
    private val muted = Color.rgb(79, 98, 92)
    private val teal = Color.rgb(40, 88, 79)
    private val border = Color.rgb(216, 225, 219)
    private val pale = Color.rgb(246, 247, 242)

    fun show() {
        val form = LinearLayout(activity).apply {
            orientation = LinearLayout.VERTICAL; setPadding(dp(20), dp(20), dp(20), dp(20)); background = shape(Color.WHITE, radius = 22)
            addView(text("Повторение", 28f).apply { typeface = Typeface.create("serif", Typeface.NORMAL) })
            addView(text(listName, 14f, muted).apply { setPadding(0, dp(4), 0, 0) })
            addView(text("Пора повторить: $dueCount", 14f, teal, true).apply { setPadding(0, dp(8), 0, dp(8)) })
        }
        val dialog = AlertDialog.Builder(activity).setView(ScrollView(activity).apply { addView(form) }).create().also(configure)
        val options = listOf(
            Triple(1, "Создать пару", "Соедините слово и перевод"),
            Triple(2, "Догадайся", "Выберите английское слово"),
            Triple(3, "Вспомни", "Вспомните перевод слова"),
            Triple(4, "Напечатай", "Введите слово по переводу")
        )
        options.forEach { (phase, title, description) ->
            val row = LinearLayout(activity).apply {
                orientation = LinearLayout.VERTICAL; background = shape(pale, border, radius = 16); setPadding(dp(14), dp(10), dp(14), dp(10))
                isClickable = true; isFocusable = true; contentDescription = "$title. $description"
                setOnClickListener { dialog.dismiss(); onChoose(phase) }
            }
            row.addView(text(title, 16f, ink, true))
            row.addView(text(description, 13f, muted).apply { setPadding(0, dp(3), 0, 0) })
            form.addView(row, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { topMargin = dp(8) })
        }
        val close = text("Отмена", 15f, ink, true).apply { gravity = Gravity.CENTER; background = shape(pale); minHeight = dp(48); isClickable = true; isFocusable = true; setOnClickListener { dialog.dismiss() } }
        form.addView(close, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { topMargin = dp(16) })
        dialog.show()
    }
    private fun text(value: String, size: Float, color: Int = ink, bold: Boolean = false) = TextView(activity).apply { text = value; textSize = size; setTextColor(color); if (bold) typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL) }
    private fun shape(fill: Int, outline: Int? = null, radius: Int = 12) = GradientDrawable().apply { setColor(fill); cornerRadius = dp(radius).toFloat(); if (outline != null) setStroke(dp(1), outline) }
    private fun dp(value: Int) = (activity.resources.displayMetrics.density * value + .5f).toInt()
}

package app.entoru.driveprototype

import android.app.Activity
import android.app.AlertDialog
import android.content.Intent
import android.content.SharedPreferences
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast

internal fun Activity.openReviewExercises(
    prefs: SharedPreferences, categoryId: String?, listName: String, configure: (AlertDialog) -> Unit
) {
    try {
        val store = VocabularyStore(prefs)
        val allowed = categoryId?.let { id ->
            val list = store.readCategories().find { it.id == id } ?: error("Список больше не найден.")
            list.words.toSet()
        }
        val words = store.readWords()
        val now = System.currentTimeMillis()
        val due = (0 until words.length()).map { words.getJSONObject(it).getString("word") }.toSet().count { word ->
            (allowed == null || word in allowed) && reviewIsDue(prefs.getLong("due:$word", 0L), now)
        }
        ReviewExerciseDialog(this, listName, due, configure) { phase ->
            startActivity(Intent(this, StudyActivity::class.java)
                .putExtra("reviewPhase", phase).putExtra("reviewCategoryId", categoryId))
        }.show()
    } catch (error: Exception) {
        Toast.makeText(this, error.message ?: "Не удалось открыть повторение.", Toast.LENGTH_LONG).show()
    }
}

class ReviewExerciseDialog(
    private val activity: Activity,
    private val listName: String,
    private val dueCount: Int,
    private val configure: (AlertDialog) -> Unit,
    private val onChoose: (Int) -> Unit
) {
    private val palette = AppPalettes.current(activity)
    private val ink = palette.title
    private val muted = palette.detail
    private val teal = palette.accent
    private val border = palette.border
    private val pale = palette.softAccent

    fun show() {
        val form = LinearLayout(activity).apply {
            orientation = LinearLayout.VERTICAL; setPadding(dp(20), dp(20), dp(20), dp(20)); background = shape(palette.surface, radius = 22)
            addView(text("Повторение", 28f).apply { typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL) })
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
        val optionFill = if (palette.isLime) palette.surface else pale
        options.forEach { (phase, title, description) ->
            val row = LinearLayout(activity).apply {
                orientation = LinearLayout.VERTICAL; background = shape(optionFill, border, radius = 16); setPadding(dp(14), dp(10), dp(14), dp(10))
                isClickable = true; isFocusable = true; contentDescription = "$title. $description"
                setOnClickListener { dialog.dismiss(); onChoose(phase) }
            }
            row.addView(text(title, 16f, ink, true))
            row.addView(text(description, 13f, muted).apply { setPadding(0, dp(3), 0, 0) })
            form.addView(row, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { topMargin = dp(8) })
        }
        val closeFill = if (palette.isLime) palette.primary else pale
        val closeInk = if (palette.isLime) palette.primaryInk else ink
        val close = text("Отмена", 15f, closeInk, true).apply {
            gravity = Gravity.CENTER
            background = shape(closeFill)
            pressFeedback(closeInk)
            minHeight = dp(48)
            isFocusable = true
            setOnClickListener { dialog.dismiss() }
        }
        form.addView(close, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { topMargin = dp(16) })
        dialog.show()
    }
    private fun text(value: String, size: Float, color: Int = ink, bold: Boolean = false) = TextView(activity).apply { text = value; textSize = size; setTextColor(color); if (bold) typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL) }
    private fun shape(fill: Int, outline: Int? = null, radius: Int = 12) = GradientDrawable().apply { setColor(fill); cornerRadius = dp(radius).toFloat(); if (outline != null) setStroke(dp(1), outline) }
    private fun dp(value: Int) = (activity.resources.displayMetrics.density * value + .5f).toInt()
}

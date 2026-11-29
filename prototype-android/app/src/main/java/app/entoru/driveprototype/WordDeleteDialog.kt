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

class WordDeleteDialog(
    private val activity: Activity,
    private val word: String,
    private val listName: String?,
    private val configure: (AlertDialog) -> Unit,
    private val removeFromList: () -> Boolean,
    private val removeEverywhere: () -> Boolean
) {
    private val palette = AppPalettes.current(activity)
    private val ink = palette.title
    private val muted = palette.detail
    private val teal = palette.accent
    private val red = Color.rgb(188, 74, 64)
    private val border = palette.border
    private val pale = palette.softAccent

    fun show() {
        val form = form("Удалить слово?")
        form.addView(text(word, 19f, teal, true).apply { setPadding(0, dp(8), 0, dp(8)) })
        val dialog = dialog(form)
        if (listName != null) option(form, "Удалить из этого списка", "Слово останется в «Все слова» и других списках.", ink) { if (removeFromList()) dialog.dismiss() }
        option(form, "Удалить из всех списков", "Слово также удалится из общего словаря.", red) { dialog.dismiss(); confirmEverywhere() }
        form.addView(button("Отмена", pale, ink) { dialog.dismiss() }, lp(dp(50), 16))
        dialog.show()
    }

    private fun confirmEverywhere() {
        val form = form("Удалить слово?")
        form.addView(text(word, 19f, teal, true).apply { setPadding(0, dp(8), 0, dp(10)) })
        form.addView(text("Слово исчезнет из общего словаря и всех списков. Изменение отправится на Диск при синхронизации.", 15f))
        val dialog = dialog(form)
        val row = LinearLayout(activity).apply { orientation = LinearLayout.HORIZONTAL }
        row.addView(button("Отмена", palette.surface, ink, border) { dialog.dismiss() }, LinearLayout.LayoutParams(0, dp(50), 1f))
        row.addView(button("Удалить", red, Color.WHITE) { if (removeEverywhere()) dialog.dismiss() }, LinearLayout.LayoutParams(0, dp(50), 1f).apply { leftMargin = dp(10) })
        form.addView(row, lp(dp(50), 20))
        dialog.show()
    }

    private fun form(title: String) = LinearLayout(activity).apply {
        orientation = LinearLayout.VERTICAL; setPadding(dp(20), dp(20), dp(20), dp(20)); background = shape(palette.surface, radius = 18)
        addView(text(title, 25f).apply { typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL) })
    }
    private fun dialog(form: LinearLayout): AlertDialog = AlertDialog.Builder(activity).setView(ScrollView(activity).apply { addView(form) }).create().also(configure)
    private fun option(form: LinearLayout, title: String, description: String, color: Int, onClick: () -> Unit) {
        val box = LinearLayout(activity).apply { orientation = LinearLayout.VERTICAL; background = shape(palette.surface, border); setPadding(dp(14), dp(12), dp(14), dp(12)); isClickable = true; isFocusable = true; setOnClickListener { onClick() } }
        box.addView(text(title, 15f, color, true)); box.addView(text(description, 13f, muted).apply { setPadding(0, dp(5), 0, 0) })
        form.addView(box, lp(LinearLayout.LayoutParams.WRAP_CONTENT, 8))
    }
    private fun text(value: String, size: Float, color: Int = ink, bold: Boolean = false) = TextView(activity).apply { text = value; textSize = size; setTextColor(color); if (bold) typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL) }
    private fun button(value: String, fill: Int, color: Int, outline: Int? = null, click: () -> Unit) = text(value, 15f, color, true).apply { gravity = Gravity.CENTER; background = shape(fill, outline); minHeight = dp(48); isClickable = true; isFocusable = true; setOnClickListener { click() } }
    private fun shape(fill: Int, outline: Int? = null, radius: Int = 12) = GradientDrawable().apply { setColor(fill); cornerRadius = dp(radius).toFloat(); if (outline != null) setStroke(dp(1), outline) }
    private fun dp(value: Int) = (activity.resources.displayMetrics.density * value + .5f).toInt()
    private fun lp(height: Int, top: Int) = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, height).apply { topMargin = dp(top) }
}

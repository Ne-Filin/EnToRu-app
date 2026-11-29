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

class MultiListDialogs(
    private val activity: Activity,
    private val selected: List<CategoryList>,
    private val configure: (AlertDialog) -> Unit,
    private val onDelete: (Boolean) -> Unit,
    private val onMerge: (CategoryList) -> Unit
) {
    private val palette = AppPalettes.current(activity)
    private val ink = palette.title
    private val muted = palette.detail
    private val red = Color.rgb(188, 74, 64)
    private val border = palette.border
    private val pale = palette.softAccent

    fun show() {
        val form = form("Выбранные списки", "Выбрано: ${selected.size}")
        val dialog = dialog(form)
        option(form, "Удалить списки", null, red) { dialog.dismiss(); deleteOptions() }
        option(form, "Объединить списки", null) { dialog.dismiss(); mergeOptions() }
        form.addView(button("Закрыть", pale, ink) { dialog.dismiss() }, lp(dp(50), 16))
        dialog.show()
    }
    private fun deleteOptions() {
        val form = form("Удалить списки?", "Выбрано: ${selected.size}")
        val dialog = dialog(form)
        option(form, "Удалить только списки", "Слова останутся в общем словаре и других списках.") { dialog.dismiss(); confirmDelete(false) }
        option(form, "Удалить списки и слова", "Слова удалятся из общего словаря и всех списков.", red) { dialog.dismiss(); confirmDelete(true) }
        form.addView(button("Отмена", pale, ink) { dialog.dismiss() }, lp(dp(50), 16))
        dialog.show()
    }
    private fun confirmDelete(deleteWords: Boolean) {
        val form = form("Подтвердить удаление", selected.joinToString(", ") { it.name })
        val detail = if (deleteWords) "Выбранные списки и все их слова будут удалены из общего словаря и остальных списков." else "Выбранные списки будут удалены. Слова останутся в общем словаре и других списках."
        form.addView(text(detail, 15f))
        val dialog = dialog(form)
        buttons(form, dialog, "Удалить", red) { onDelete(deleteWords); dialog.dismiss() }
        dialog.show()
    }
    private fun mergeOptions() {
        val form = form("Объединить списки", "Выберите список, в который добавить слова")
        val dialog = dialog(form)
        selected.forEach { target -> option(form, target.name, "${target.words.size} ${plural(target.words.size)}") { dialog.dismiss(); confirmMerge(target) } }
        form.addView(button("Отмена", pale, ink) { dialog.dismiss() }, lp(dp(50), 16))
        dialog.show()
    }
    private fun confirmMerge(target: CategoryList) {
        val form = form("Объединить списки?", target.name)
        form.addView(text("Слова из выбранных списков будут добавлены в «${target.name}». Остальные списки, переводы и прогресс сохранятся. Повторяющиеся слова появятся один раз.", 15f))
        val dialog = dialog(form)
        buttons(form, dialog, "Объединить", palette.primary) { onMerge(target); dialog.dismiss() }
        dialog.show()
    }
    private fun form(title: String, subtitle: String?) = LinearLayout(activity).apply {
        orientation = LinearLayout.VERTICAL; setPadding(dp(20), dp(20), dp(20), dp(20)); background = shape(palette.surface, radius = 18)
        addView(text(title, 25f).apply { typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL) })
        if (subtitle != null) addView(text(subtitle, 14f, muted).apply { setPadding(0, dp(4), 0, dp(8)) })
    }
    private fun dialog(form: LinearLayout): AlertDialog = AlertDialog.Builder(activity).setView(ScrollView(activity).apply { addView(form) }).create().also(configure)
    private fun option(form: LinearLayout, title: String, description: String?, color: Int = ink, click: () -> Unit) {
        val box = LinearLayout(activity).apply { orientation = LinearLayout.VERTICAL; background = shape(palette.surface, border); setPadding(dp(14), dp(12), dp(14), dp(12)); isClickable = true; isFocusable = true; setOnClickListener { click() } }
        box.addView(text(title, 15f, color, true))
        if (description != null) box.addView(text(description, 13f, muted).apply { setPadding(0, dp(5), 0, 0) })
        form.addView(box, lp(LinearLayout.LayoutParams.WRAP_CONTENT, 8))
    }
    private fun buttons(form: LinearLayout, dialog: AlertDialog, title: String, color: Int, action: () -> Unit) {
        val row = LinearLayout(activity).apply { orientation = LinearLayout.HORIZONTAL }
        row.addView(button("Отмена", palette.surface, ink, border) { dialog.dismiss() }, LinearLayout.LayoutParams(0, dp(50), 1f))
        row.addView(button(title, color, if (color == red) Color.WHITE else palette.primaryInk, click = action), LinearLayout.LayoutParams(0, dp(50), 1f).apply { leftMargin = dp(10) })
        form.addView(row, lp(dp(50), 20))
    }
    private fun text(value: String, size: Float, color: Int = ink, bold: Boolean = false) = TextView(activity).apply { text = value; textSize = size; setTextColor(color); if (bold) typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL) }
    private fun button(value: String, fill: Int, color: Int, outline: Int? = null, click: () -> Unit) = text(value, 15f, color, true).apply { gravity = Gravity.CENTER; background = shape(fill, outline); minHeight = dp(48); isClickable = true; isFocusable = true; setOnClickListener { click() } }
    private fun shape(fill: Int, outline: Int? = null, radius: Int = 12) = GradientDrawable().apply { setColor(fill); cornerRadius = dp(radius).toFloat(); if (outline != null) setStroke(dp(1), outline) }
    private fun dp(value: Int) = (activity.resources.displayMetrics.density * value + .5f).toInt()
    private fun lp(height: Int, top: Int) = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, height).apply { topMargin = dp(top) }
    private fun plural(n: Int) = if (n % 100 in 11..14) "слов" else when (n % 10) { 1 -> "слово"; in 2..4 -> "слова"; else -> "слов" }
}

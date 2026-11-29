package app.entoru.driveprototype

import android.app.Activity
import android.content.res.Configuration
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.view.View
import android.widget.LinearLayout
import android.widget.TextView

data class ReaderOptions(val size: Float, val theme: String, val font: String, val paged: Boolean)

data class ReaderPalette(val background: Int, val ink: Int, val muted: Int, val surface: Int, val border: Int, val accent: Int, val dark: Boolean) {
    companion object {
        fun from(activity: Activity, theme: String): ReaderPalette {
            val darkSystem = activity.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK == Configuration.UI_MODE_NIGHT_YES
            return when (if (theme == "system") if (darkSystem) "black" else "white" else theme) {
                "black" -> ReaderPalette(Color.rgb(20, 21, 20), Color.rgb(239, 236, 227), Color.rgb(175, 177, 169), Color.rgb(39, 42, 39), Color.rgb(84, 89, 83), Color.rgb(156, 199, 183), true)
                "white" -> ReaderPalette(Color.WHITE, Color.rgb(31, 36, 34), Color.rgb(101, 111, 106), Color.rgb(246, 248, 246), Color.rgb(216, 225, 219), Color.rgb(40, 88, 79), false)
                else -> ReaderPalette(Color.rgb(249, 243, 226), Color.rgb(70, 50, 36), Color.rgb(129, 112, 93), Color.rgb(242, 233, 213), Color.rgb(219, 205, 181), Color.rgb(103, 73, 49), false)
            }
        }
    }
}

class ReaderSettingsSheet(
    private val activity: Activity,
    private var options: ReaderOptions,
    private val onChange: (ReaderOptions) -> Unit,
    private val onSource: () -> Unit,
    private val onDismiss: () -> Unit
) {
    private val form = LinearLayout(activity).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(20), dp(10), dp(20), dp(20)) }
    private val sheet = ReaderBottomSheet(activity, form)
    private var palette = ReaderPalette.from(activity, options.theme)

    fun show() { render(); sheet.dialog.setOnDismissListener { onDismiss() }; sheet.show() }

    private fun change(next: ReaderOptions) {
        if (next == options) return
        options = next
        onChange(next)
        render()
    }

    private fun render() {
        palette = ReaderPalette.from(activity, options.theme)
        form.removeAllViews()
        form.background = shape(palette.background, 24)
        sheet.dialog.window?.navigationBarColor = palette.background
        form.addView(text("━━", 18f, palette.border).apply { gravity = Gravity.CENTER }, rowLp(dp(20)))
        val header = LinearLayout(activity).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
        header.addView(text("Настройки чтения", 24f, palette.ink).apply { typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL) }, LinearLayout.LayoutParams(0, -2, 1f))
        header.addView(button("✕", false) { sheet.dialog.dismiss() }.apply { contentDescription = "Закрыть настройки" }, LinearLayout.LayoutParams(dp(44), dp(44)))
        form.addView(header)

        section("Размер текста")
        val sizeRow = LinearLayout(activity).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
        sizeRow.addView(button("−", false) { change(options.copy(size = (options.size - 1f).coerceAtLeast(14f))) }.apply { contentDescription = "Уменьшить шрифт" }, LinearLayout.LayoutParams(dp(56), dp(48)))
        sizeRow.addView(text("${options.size.toInt()}", 18f, palette.ink, true).apply { gravity = Gravity.CENTER }, LinearLayout.LayoutParams(dp(64), dp(48)))
        sizeRow.addView(button("+", false) { change(options.copy(size = (options.size + 1f).coerceAtMost(32f))) }.apply { contentDescription = "Увеличить шрифт" }, LinearLayout.LayoutParams(dp(56), dp(48)))
        form.addView(sizeRow)

        section("Тема")
        chipGrid(listOf("white" to "Белая", "sepia" to "Сепия", "black" to "Чёрная", "system" to "Как в системе"), options.theme, 2) { change(options.copy(theme = it)) }
        section("Шрифт")
        val largeSystemText = activity.resources.configuration.fontScale >= 1.3f
        chipGrid(listOf("serif" to "Засечки", "sans" to "Без засечек", "mono" to "Моно"), options.font, if (largeSystemText) 2 else 3) { change(options.copy(font = it)) }
        section("Листание")
        val mode = LinearLayout(activity).apply { orientation = if (largeSystemText) LinearLayout.VERTICAL else LinearLayout.HORIZONTAL }
        val firstMode = if (largeSystemText) LinearLayout.LayoutParams(-1, -2) else LinearLayout.LayoutParams(0, -2, 1f)
        val secondMode = if (largeSystemText) LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(7) } else LinearLayout.LayoutParams(0, -2, 1f).apply { leftMargin = dp(8) }
        mode.addView(button("Прокрутка", !options.paged) { change(options.copy(paged = false)) }, firstMode)
        mode.addView(button("Страницы", options.paged) { change(options.copy(paged = true)) }, secondMode)
        form.addView(mode)
        form.addView(text(if (options.paged) "Листайте книгу свайпом влево или вправо." else "Прокручивайте текст вверх и вниз.", 13f, palette.muted).apply { setPadding(0, dp(7), 0, 0) })
        form.addView(button("Источник и условия", false) { sheet.dialog.dismiss(); onSource() }, rowLp(dp(48)).apply { topMargin = dp(16) })
    }

    private fun section(value: String) { form.addView(text(value, 14f, palette.muted, true).apply { setPadding(0, dp(16), 0, dp(7)) }) }
    private fun chipGrid(choices: List<Pair<String, String>>, current: String, columns: Int, select: (String) -> Unit) {
        choices.chunked(columns).forEachIndexed { rowIndex, items ->
            val row = LinearLayout(activity).apply { orientation = LinearLayout.HORIZONTAL }
            items.forEachIndexed { index, (id, label) ->
                row.addView(button(label, id == current) { select(id) }.apply {
                    textSize = 14f; setPadding(dp(4), dp(6), dp(4), dp(6))
                    contentDescription = if (id == current) "$label, выбрано" else label
                }, LinearLayout.LayoutParams(0, -2, 1f).apply { if (index > 0) leftMargin = dp(7) })
            }
            form.addView(row, rowLp(LinearLayout.LayoutParams.WRAP_CONTENT).apply { if (rowIndex > 0) topMargin = dp(7) })
        }
    }
    private fun button(value: String, selected: Boolean, action: () -> Unit) = text(value, 15f, if (selected) palette.accent else palette.ink, true).apply {
        gravity = Gravity.CENTER; setPadding(dp(14), dp(7), dp(14), dp(7)); minHeight = dp(44)
        background = shape(if (selected) palette.surface else palette.background, 14, if (selected) palette.accent else palette.border)
        isClickable = true; isFocusable = true; setOnClickListener { action() }
    }
    private fun text(value: String, size: Float, color: Int, bold: Boolean = false) = TextView(activity).apply { text = value; textSize = size; setTextColor(color); if (bold) typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL) }
    private fun shape(fill: Int, radius: Int, outline: Int? = null) = GradientDrawable().apply { setColor(fill); cornerRadius = dp(radius).toFloat(); if (outline != null) setStroke(dp(1), outline) }
    private fun rowLp(height: Int) = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, height)
    private fun dp(value: Int) = (activity.resources.displayMetrics.density * value + .5f).toInt()
}

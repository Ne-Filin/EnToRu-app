package app.entoru.driveprototype

import android.app.Activity
import android.app.AlertDialog
import android.content.res.ColorStateList
import android.graphics.Color
import android.graphics.Typeface
import android.text.Editable
import android.text.TextWatcher
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.view.inputmethod.EditorInfo
import android.widget.BaseAdapter
import android.widget.CheckBox
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ListView
import android.widget.ScrollView
import android.widget.TextView
import org.json.JSONObject

/** Category dialogs share the styling of the word editor and keep selection across searches. */
class CategoryDialogs(
    private val activity: Activity,
    private val category: CategoryList,
    private val lists: List<CategoryList>,
    private val words: List<JSONObject>,
    private val configure: (AlertDialog) -> Unit,
    private val onRename: (String) -> Unit,
    private val onMembers: (List<String>) -> Unit,
    private val onTransfer: (CategoryList) -> Unit,
    private val onDelete: (Boolean) -> Unit
) {
    private val palette = AppPalettes.current(activity)
    private val ink = palette.title
    private val muted = palette.detail
    private val teal = palette.accent
    private val red = Color.rgb(188, 74, 64)
    private val pale = palette.softAccent
    private val border = palette.border

    fun showMenu() {
        val form = form("Управление списком", category.name)
        val dialog = makeDialog(form)
        option(form, "Переименовать", null) { dialog.dismiss(); showRename() }
        option(form, "Изменить состав", null) { dialog.dismiss(); showMembers() }
        option(form, "Дублировать слова в другой список", null) { dialog.dismiss(); showTransfer() }
        option(form, "Удалить список", null, red) { dialog.dismiss(); showDelete() }
        footer(form, dialog, "Закрыть")
        dialog.show()
    }

    private fun showRename() {
        val form = form("Переименовать список", null)
        form.addView(text("Название списка", 14f))
        val input = EditText(activity).apply {
            hint = "Например, Мебель"; textSize = 16f; setTextColor(ink); setHintTextColor(muted)
            isSingleLine = true; filters = arrayOf(android.text.InputFilter.LengthFilter(60))
            background = shape(palette.surface, border); setPadding(dp(12), dp(8), dp(12), dp(8))
            setText(category.name); setSelection(text.length)
        }
        form.addView(input, lp(dp(52), top = 6))
        val dialog = makeDialog(form)
        buttons(form, dialog, "Сохранить", palette.primary) {
            val value = input.text.toString().trim()
            if (value.isEmpty()) input.error = "Введите название" else { dialog.dismiss(); onRename(value) }
        }
        dialog.show()
    }

    private fun showMembers() {
        val form = form("Изменить состав", category.name)
        form.addView(text("Слова взяты из списка «Все слова». Галочки меняют только этот список: все слова останутся в «Все слова».", 14f, muted))
        val input = EditText(activity).apply {
            hint = "Поиск слова или перевода"; setHintTextColor(muted); setTextColor(ink); textSize = 15f
            isSingleLine = true; imeOptions = EditorInfo.IME_ACTION_SEARCH
            background = shape(palette.surface, border); setPadding(dp(12), 0, dp(12), 0)
            contentDescription = "Поиск по всем словам"
        }
        form.addView(input, lp(dp(50), top = 14))
        val selected = category.words.toMutableSet()
        var visible = words.toList()
        val empty = text("", 14f, muted).apply { setPadding(dp(4), dp(12), dp(4), dp(12)) }
        val adapter = object : BaseAdapter() {
            override fun getCount() = visible.size
            override fun getItem(position: Int): JSONObject = visible[position]
            override fun getItemId(position: Int) = position.toLong()
            override fun getView(position: Int, convertView: View?, parent: ViewGroup): View {
                val item = getItem(position)
                val word = item.getString("word")
                val row = LinearLayout(activity).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL; setPadding(dp(8), dp(4), dp(4), dp(4)); minimumHeight = dp(60) }
                val labels = LinearLayout(activity).apply { orientation = LinearLayout.VERTICAL }
                labels.addView(text(word, 16f, ink, true))
                labels.addView(text(item.optString("translation"), 14f, muted))
                row.addView(labels, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
                val check = CheckBox(activity).apply {
                    buttonTintList = ColorStateList.valueOf(teal); isChecked = word in selected
                    contentDescription = "$word, включить в список ${category.name}"
                    setOnCheckedChangeListener { _, checked -> if (checked) selected.add(word) else selected.remove(word) }
                }
                row.addView(check, LinearLayout.LayoutParams(dp(48), dp(48)))
                row.setOnClickListener { check.isChecked = !check.isChecked }
                return row
            }
        }
        val list = ListView(activity).apply {
            this.adapter = adapter; isVerticalScrollBarEnabled = true; isScrollbarFadingEnabled = false
            divider = android.graphics.drawable.ColorDrawable(border); dividerHeight = dp(1)
            contentDescription = "Слова из списка Все слова"
        }
        val height = minOf(dp(280), (activity.resources.displayMetrics.heightPixels * .30f).toInt()).coerceAtLeast(dp(120))
        form.addView(list, lp(height, top = 8))
        form.addView(empty)
        fun filter() {
            val query = input.text.toString().trim()
            visible = words.filter { it.optString("word").contains(query, true) || it.optString("translation").contains(query, true) }
            list.layoutParams = (list.layoutParams as LinearLayout.LayoutParams).apply {
                this.height = minOf(height, dp(61) * visible.size.coerceAtLeast(1))
            }
            empty.text = if (visible.isEmpty()) if (query.isEmpty()) "В общем словаре пока нет слов." else "Слова не найдены." else ""
            empty.visibility = if (visible.isEmpty()) View.VISIBLE else View.GONE
            adapter.notifyDataSetChanged()
        }
        input.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) = Unit
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) = filter()
            override fun afterTextChanged(s: Editable?) = Unit
        })
        input.setOnEditorActionListener { _, actionId, _ ->
            if (actionId == EditorInfo.IME_ACTION_SEARCH) {
                (activity.getSystemService(Activity.INPUT_METHOD_SERVICE) as android.view.inputmethod.InputMethodManager).hideSoftInputFromWindow(input.windowToken, 0)
                true
            } else false
        }
        filter()
        val dialog = makeDialog(form)
        buttons(form, dialog, "Сохранить", palette.primary) {
            val local = words.map { it.getString("word") }.toSet()
            val unseen = category.words.filter { it !in local }
            val chosen = words.map { it.getString("word") }.filter { it in selected }
            dialog.dismiss(); onMembers((unseen + chosen).distinct())
        }
        dialog.show()
    }

    private fun showTransfer() {
        val form = form("Дублировать слова", "Выберите другой список")
        val targets = lists.filter { it.id != category.id }
        val dialog = makeDialog(form)
        if (targets.isEmpty()) form.addView(text("Пока нет другого списка. Сначала создайте его.", 15f, muted))
        else targets.forEach { target -> option(form, target.name, "${target.words.size} ${plural(target.words.size)}") { dialog.dismiss(); confirmTransfer(target) } }
        footer(form, dialog, "Отмена")
        dialog.show()
    }

    private fun confirmTransfer(target: CategoryList) {
        val form = form("Дублировать слова?", null)
        form.addView(text("Слова из «${category.name}» будут добавлены в «${target.name}». Они также останутся в исходном списке и в «Все слова».", 15f))
        val dialog = makeDialog(form)
        buttons(form, dialog, "Дублировать", palette.primary) { dialog.dismiss(); onTransfer(target) }
        dialog.show()
    }

    private fun showDelete() {
        val form = form("Удалить список?", category.name)
        val dialog = makeDialog(form)
        option(form, "Удалить только список", "Слова из списка останутся в общем и других списках") { dialog.dismiss(); confirmDelete(false) }
        option(form, "Удалить список и слова", "Слова из списка удалятся из всех списков", red) { dialog.dismiss(); confirmDelete(true) }
        footer(form, dialog, "Отмена")
        dialog.show()
    }

    private fun confirmDelete(removeWords: Boolean) {
        val form = form("Подтвердить удаление", category.name)
        val message = if (removeWords) "Список и все его слова будут удалены из общего словаря и других списков. Это действие нельзя отменить." else "Список будет удалён. Его слова останутся в общем словаре и других списках."
        form.addView(text(message, 15f))
        val dialog = makeDialog(form)
        buttons(form, dialog, "Удалить", red) { dialog.dismiss(); onDelete(removeWords) }
        dialog.show()
    }

    private fun form(title: String, subtitle: String?): LinearLayout = LinearLayout(activity).apply {
        orientation = LinearLayout.VERTICAL; setPadding(dp(20), dp(20), dp(20), dp(20)); background = shape(palette.surface, radius = 18)
        addView(text(title, 25f).apply { typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL) })
        if (subtitle != null) addView(text(subtitle, 14f, muted).apply { setPadding(0, dp(4), 0, dp(8)) })
        else addView(View(activity), lp(dp(12)))
    }
    private fun makeDialog(form: LinearLayout): AlertDialog {
        val dialog = AlertDialog.Builder(activity).setView(ScrollView(activity).apply { isFillViewport = false; addView(form) }).create()
        configure(dialog)
        return dialog
    }
    private fun option(form: LinearLayout, title: String, subtitle: String?, color: Int = ink, onClick: () -> Unit) {
        val box = LinearLayout(activity).apply { orientation = LinearLayout.VERTICAL; background = shape(palette.surface, border); setPadding(dp(14), dp(12), dp(14), dp(12)); isClickable = true; isFocusable = true; setOnClickListener { onClick() } }
        box.addView(text(title, 15f, color, true))
        if (subtitle != null) box.addView(text(subtitle, 13f, muted).apply { setPadding(0, dp(5), 0, 0) })
        form.addView(box, lp(LinearLayout.LayoutParams.WRAP_CONTENT, top = 8))
    }
    private fun footer(form: LinearLayout, dialog: AlertDialog, title: String) {
        form.addView(button(title, pale, ink) { dialog.dismiss() }, lp(dp(50), top = 16))
    }
    private fun buttons(form: LinearLayout, dialog: AlertDialog, title: String, color: Int, onConfirm: () -> Unit) {
        val row = LinearLayout(activity).apply { orientation = LinearLayout.HORIZONTAL }
        row.addView(button("Отмена", palette.surface, ink, border) { dialog.dismiss() }, LinearLayout.LayoutParams(0, dp(50), 1f))
        row.addView(button(title, color, if (color == red) Color.WHITE else palette.primaryInk, onClick = onConfirm), LinearLayout.LayoutParams(0, dp(50), 1f).apply { leftMargin = dp(10) })
        form.addView(row, lp(dp(50), top = 20))
    }
    private fun button(title: String, fill: Int, color: Int, outline: Int? = null, onClick: () -> Unit) = text(title, 15f, color, true).apply {
        gravity = Gravity.CENTER; background = shape(fill, outline); minHeight = dp(48); setPadding(dp(8), dp(6), dp(8), dp(6)); isClickable = true; isFocusable = true; setOnClickListener { onClick() }
    }
    private fun text(value: String, size: Float, color: Int = ink, bold: Boolean = false) = TextView(activity).apply { text = value; textSize = size; setTextColor(color); if (bold) typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL) }
    private fun shape(fill: Int, outline: Int? = null, radius: Int = 12) = android.graphics.drawable.GradientDrawable().apply { setColor(fill); cornerRadius = dp(radius).toFloat(); if (outline != null) setStroke(dp(1), outline) }
    private fun dp(n: Int) = (n * activity.resources.displayMetrics.density + .5f).toInt()
    private fun lp(height: Int, top: Int = 0) = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, height).apply { topMargin = dp(top) }
    private fun plural(n: Int) = if (n % 100 in 11..14) "слов" else when (n % 10) { 1 -> "слово"; in 2..4 -> "слова"; else -> "слов" }
}

package app.entoru.driveprototype

import android.app.Activity
import android.app.Dialog
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Handler
import android.os.Looper
import android.view.Gravity
import android.view.View
import android.view.WindowManager
import android.widget.ArrayAdapter
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.Spinner
import android.widget.TextView
import android.widget.Toast
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

/** Translation and local dictionary insertion share the app's existing offline data format. */
class BookWordSheet(private val activity: Activity, private val word: String) {
    private val data by lazy { activity.getSharedPreferences("entoru_prototype", Activity.MODE_PRIVATE) }
    private val reading by lazy { activity.getSharedPreferences("entoru_reading", Activity.MODE_PRIVATE) }
    private val palette = AppPalettes.current(activity)
    private val ink = palette.title
    private val muted = palette.detail
    private val teal = palette.accent
    private val border = palette.border
    private val ui = Handler(Looper.getMainLooper())
    private var selectedId: String? = null
    private var suggestions = emptyList<DictionarySuggestion>()

    fun show() {
        val categories = try { readCategories() } catch (_: Exception) {
            Toast.makeText(activity, "Не удалось прочитать списки. Сначала синхронизируйте данные.", Toast.LENGTH_LONG).show(); return
        }
        val existingTranslation = try {
            val words = JSONArray(data.getString("words", "[]") ?: "[]")
            (0 until words.length()).map { words.getJSONObject(it) }.find { it.optString("word") == word }?.getString("translation")
        } catch (_: Exception) {
            Toast.makeText(activity, "Не удалось прочитать слова. Сначала синхронизируйте данные.", Toast.LENGTH_LONG).show(); return
        }
        selectedId = reading.getString("lastBookCategory", null)?.takeIf { id -> categories.any { it.id == id } }
        val column = LinearLayout(activity).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(20), dp(12), dp(20), dp(20)); background = rounded(palette.surface, 24) }
        val sheet = ReaderBottomSheet(activity, column)
        val dialog = sheet.dialog
        column.addView(text("━━", 18f, border).apply { gravity = Gravity.CENTER }, LinearLayout.LayoutParams(-1, dp(22)))
        column.addView(text(word, 24f, ink, true).apply { setPadding(0, dp(8), 0, dp(8)) })
        val hint = text("Ищем перевод в локальном словаре…", 14f, muted)
        column.addView(hint)
        val variants = Spinner(activity).apply { visibility = View.GONE; contentDescription = "Варианты перевода" }
        column.addView(variants, LinearLayout.LayoutParams(-1, -2))
        column.addView(text("Перевод", 14f, muted).apply { setPadding(0, dp(14), 0, dp(5)) })
        val translation = EditText(activity).apply {
            this.hint = "Введите перевод"; textSize = 17f; setTextColor(ink); setHintTextColor(muted); isSingleLine = true
            filters = arrayOf(android.text.InputFilter.LengthFilter(200))
            setPadding(dp(12), dp(8), dp(12), dp(8)); background = rounded(palette.softAccent, 12, border)
            if (existingTranslation != null) { setText(existingTranslation); isEnabled = false }
        }
        column.addView(translation, LinearLayout.LayoutParams(-1, dp(52)))
        val listButton = text("", 16f, ink, true).apply {
            minHeight = dp(52); gravity = Gravity.CENTER_VERTICAL; setPadding(dp(12), 0, dp(12), 0)
            background = rounded(palette.surface, 12, border); isClickable = true; isFocusable = true
        }
        fun updateList() { listButton.text = "Список: ${categories.find { it.id == selectedId }?.name ?: "Все слова"}   ▾" }
        updateList()
        listButton.setOnClickListener {
            showCategoryPicker(categories) { id -> selectedId = id; updateList() }
        }
        column.addView(listButton, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(16) })
        val add = text("+  Добавить в список", 16f, palette.primaryInk, true).apply {
            gravity = Gravity.CENTER; minHeight = dp(52); background = rounded(palette.primary, 14); isClickable = true; isFocusable = true
        }
        column.addView(add, LinearLayout.LayoutParams(-1, dp(52)).apply { topMargin = dp(14) })
        var settingSuggestion = false
        var translationEdited = false
        var initialSelectionPending = true
        translation.addTextChangedListener(object : android.text.TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) = Unit
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) { if (!settingSuggestion) translationEdited = true }
            override fun afterTextChanged(s: android.text.Editable?) = Unit
        })
        variants.onItemSelectedListener = object : android.widget.AdapterView.OnItemSelectedListener {
            override fun onNothingSelected(parent: android.widget.AdapterView<*>?) = Unit
            override fun onItemSelected(parent: android.widget.AdapterView<*>?, view: View?, position: Int, id: Long) {
                if (existingTranslation != null) return
                if (initialSelectionPending) {
                    initialSelectionPending = false
                    if (translationEdited) return
                }
                suggestions.getOrNull(position)?.let { settingSuggestion = true; translation.setText(it.translation); settingSuggestion = false }
            }
        }
        add.setOnClickListener {
            try {
                val result = saveWord(translation.text.toString().trim(), selectedId)
                reading.edit().apply { if (selectedId == null) remove("lastBookCategory") else putString("lastBookCategory", selectedId) }.apply()
                Toast.makeText(activity, result, Toast.LENGTH_LONG).show(); dialog.dismiss()
            } catch (error: Exception) { hint.text = error.message ?: "Не удалось сохранить слово." }
        }
        sheet.show()
        Thread {
            try {
                val dictionary = JSONObject(activity.assets.open("dictionary.json").bufferedReader(Charsets.UTF_8).use { it.readText() })
                val found = LocalDictionary.lookup(dictionary, word).distinctBy { it.form to it.translation }
                ui.post {
                    if (!dialog.isShowing || activity.isFinishing || activity.isDestroyed) return@post
                    suggestions = found
                    if (found.isEmpty()) hint.text = if (existingTranslation != null) "Слово уже есть в словаре; при добавлении сохранится прежний перевод." else "Перевод не найден. Введите его вручную."
                    else {
                        hint.text = if (existingTranslation != null) "Слово уже есть в словаре; при добавлении сохранится прежний перевод." else "Выберите подходящий вариант или исправьте перевод. Форма слова определена приблизительно."
                        variants.adapter = ArrayAdapter(activity, android.R.layout.simple_spinner_dropdown_item, found.map { "${it.form} — ${it.translation}" })
                        variants.visibility = View.VISIBLE
                        if (existingTranslation == null && !translationEdited) { settingSuggestion = true; translation.setText(found.first().translation); settingSuggestion = false }
                    }
                }
            } catch (_: Exception) { ui.post { if (dialog.isShowing) hint.text = "Не удалось открыть словарь. Введите перевод вручную." } }
        }.start()
    }

    private fun showCategoryPicker(categories: List<CategoryList>, onChoose: (String?) -> Unit) {
        val picker = Dialog(activity)
        val form = LinearLayout(activity).apply {
            orientation = LinearLayout.VERTICAL; setPadding(dp(20), dp(20), dp(20), dp(18)); background = rounded(palette.surface, 22)
        }
        form.addView(text("Добавить в список", 25f, ink).apply { typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL) })
        form.addView(text("Выберите список для слова «$word»", 14f, muted).apply { setPadding(0, dp(5), 0, dp(12)) })
        val options = LinearLayout(activity).apply { orientation = LinearLayout.VERTICAL }
        val choices = listOf<Pair<String?, String>>(null to "Все слова") + categories.map { it.id to it.name }
        choices.forEach { (id, name) ->
            val chosen = id == selectedId
            val row = LinearLayout(activity).apply {
                orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL
                minimumHeight = dp(52); setPadding(dp(14), dp(6), dp(12), dp(6))
                background = rounded(if (chosen) palette.selectedSurface else palette.surface, 12, if (chosen) teal else border)
                isClickable = true; isFocusable = true; contentDescription = if (chosen) "$name, выбран" else name
                setOnClickListener { onChoose(id); picker.dismiss() }
            }
            row.addView(text(name, 16f, ink, chosen), LinearLayout.LayoutParams(0, -2, 1f))
            if (chosen) row.addView(text("✓", 19f, teal, true))
            options.addView(row, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = dp(7) })
        }
        val list = ScrollView(activity).apply { isVerticalScrollBarEnabled = true; isScrollbarFadingEnabled = false; addView(options) }
        val maxHeight = minOf(dp(320), (activity.resources.displayMetrics.heightPixels * .40f).toInt())
        form.addView(list, LinearLayout.LayoutParams(-1, minOf(maxHeight, choices.size * dp(59))))
        form.addView(text("Отмена", 15f, ink, true).apply {
            gravity = Gravity.CENTER; minHeight = dp(48); background = rounded(palette.softAccent, 12)
            isClickable = true; isFocusable = true; setOnClickListener { picker.dismiss() }
        }, LinearLayout.LayoutParams(-1, dp(48)).apply { topMargin = dp(12) })
        picker.setContentView(form)
        picker.window?.apply {
            AppMotion.dialog(this)
            setBackgroundDrawableResource(android.R.color.transparent)
            addFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND); setDimAmount(.45f)
            setGravity(Gravity.CENTER)
            setLayout(minOf(dp(420), activity.resources.displayMetrics.widthPixels - dp(32)), WindowManager.LayoutParams.WRAP_CONTENT)
        }
        picker.show()
        picker.window?.setLayout(minOf(dp(420), activity.resources.displayMetrics.widthPixels - dp(32)), WindowManager.LayoutParams.WRAP_CONTENT)
    }

    private fun readCategories() = CategoryCodec.decode(JSONArray(data.getString("categoriesLists", "[]") ?: "[]"))

    private fun saveWord(translation: String, categoryId: String?): String {
        val words = JSONArray(data.getString("words", "[]") ?: "[]")
        val existing = (0 until words.length()).map { words.getJSONObject(it) }.find { it.optString("word") == word }
        if (existing == null && translation.isBlank()) throw IllegalArgumentException("Введите перевод слова.")
        val categories = readCategories()
        val category = categoryId?.let { id -> categories.find { it.id == id } ?: throw IllegalStateException("Список больше не существует. Откройте перевод снова.") }
        if (existing != null && (category == null || word in category.words)) return "Слово уже есть в этом списке."
        val pending = JSONObject(data.getString("pendingWords", "{}") ?: "{}")
        val changes = JSONObject(data.getString("pendingWordChanges", "{}") ?: "{}")
        val heads = JSONObject(data.getString("heads", "{}") ?: "{}")
        val membership = JSONObject(data.getString("pendingCategoryMembers", "{}") ?: "{}")
        val editor = data.edit()
        if (existing == null) {
            words.put(JSONObject().put("word", word).put("translation", translation))
            val deletion = changes.optJSONObject(word)
            val known = heads.optJSONObject(word)
            val parent = deletion?.optString("parent") ?: known?.optString("head")
            if (!parent.isNullOrBlank() && (deletion != null || known?.isNull("translation") == true))
                changes.put(word, JSONObject().put("opId", UUID.randomUUID().toString()).put("parent", parent).put("translation", translation).put("changedAt", System.currentTimeMillis()))
            else pending.put(word, translation)
            editor.putString("words", words.toString()).putString("pendingWords", pending.toString()).putString("pendingWordChanges", changes.toString())
        }
        if (category != null) {
            val entries = membership.optJSONArray(category.id) ?: JSONArray()
            if ((0 until entries.length()).none { entries.optString(it) == word }) entries.put(word)
            membership.put(category.id, entries)
            val updated = categories.map { if (it.id == category.id) it.copy(words = (it.words + word).distinct()) else it }
            editor.putString("categoriesLists", CategoryCodec.encode(updated).toString()).putString("pendingCategoryMembers", membership.toString())
        }
        if (!editor.commit()) throw IllegalStateException("Не удалось сохранить слово на телефоне.")
        return if (existing != null) "Слово добавлено в список с прежним переводом." else "Слово добавлено. Для передачи на другие устройства нажмите синхронизацию."
    }

    private fun dp(value: Int) = (activity.resources.displayMetrics.density * value + .5f).toInt()
    private fun text(value: String, size: Float, color: Int, bold: Boolean = false) = TextView(activity).apply { text = value; textSize = size; setTextColor(color); if (bold) typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL) }
    private fun rounded(color: Int, radius: Int, outline: Int? = null) = GradientDrawable().apply { setColor(color); cornerRadius = dp(radius).toFloat(); if (outline != null) setStroke(dp(1), outline) }
}

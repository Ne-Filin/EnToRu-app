package app.entoru.driveprototype

import android.app.Activity
import android.app.AlertDialog
import android.content.Intent
import android.os.Bundle
import android.view.Gravity
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.ColorDrawable
import android.graphics.drawable.GradientDrawable
import android.widget.Button
import android.widget.ArrayAdapter
import android.widget.AdapterView
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.Spinner
import android.widget.TextView
import android.widget.FrameLayout
import android.view.View
import com.google.android.gms.auth.api.identity.AuthorizationRequest
import com.google.android.gms.auth.api.identity.AuthorizationResult
import com.google.android.gms.auth.api.identity.Identity
import com.google.android.gms.common.api.Scope
import org.json.JSONObject
import org.json.JSONArray
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.text.DateFormat
import java.util.Date
import java.util.UUID
import java.util.Locale
import java.util.concurrent.Executors

open class MainActivity : Activity() {
    private val scope = "https://www.googleapis.com/auth/drive.appdata"
    private val wordPrefix = "entoru-word-v1-"
    private val revisionPrefix = "entoru-rev-v1-"
    private val requestCode = 101
    private val worker = Executors.newSingleThreadExecutor()
    private lateinit var status: TextView
    private lateinit var button: Button
    private lateinit var wordList: TextView
    private lateinit var wordRows: LinearLayout
    private lateinit var activeCategoryLabel: TextView
    private lateinit var card: TextView
    private lateinit var reveal: Button
    private lateinit var remembered: Button
    private lateinit var repeat: Button
    private var activeWord: JSONObject? = null
    private var words = JSONArray()
    private val prefs by lazy { getSharedPreferences("entoru_prototype", MODE_PRIVATE) }
    private val palette by lazy { AppPalettes.current(this) }
    private data class Change(val word: String, val translation: String?, val expectedHead: String, val expectedTranslation: String)
    private data class WordConflict(val word: String, val options: List<RevisionResolver.State>) : Exception()
    private data class PendingCategoryConflict(val head: String, val lists: List<CategoryList>) : Exception()
    private data class WordResolution(val word: String, val heads: List<String>, val choice: RevisionResolver.State)
    private var pendingChange: Change? = null
    private var pendingWordResolution: WordResolution? = null
    private var pendingProgressResolution: ProgressResolution? = null
    private var pendingWordAdditionResolution: PendingWordResolution? = null
    private var pendingCategoryAction: CategoryAction? = null
    private var pendingCategoryResolution: CategoryResolution? = null
    private var cachedDictionary: JSONObject? = null
    private var busy = false
    private var wordScreen: WordListScreen? = null
    private var addDialog: AlertDialog? = null
    private var addWordInput: EditText? = null
    private var addTranslationInput: EditText? = null
    private var savedAddWord = ""
    private var savedAddTranslation = ""
    private var wordsLoadError = false

    private fun dp(value: Int) = (value * resources.displayMetrics.density + .5f).toInt()
    private fun rounded(fill: Int, outline: Int? = null, radius: Int = 12) = GradientDrawable().apply {
        setColor(fill); cornerRadius = dp(radius).toFloat(); if (outline != null) setStroke(dp(1), outline)
    }
    private fun configureWordDialog(dialog: AlertDialog) {
        // AlertDialog applies its own window layout during creation. Initialize it
        // first so our final dimensions are in place before the window is shown.
        dialog.create()
        dialog.window?.apply {
            AppMotion.dialog(this)
            setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))
            addFlags(android.view.WindowManager.LayoutParams.FLAG_DIM_BEHIND)
            setDimAmount(.32f)
            setGravity(Gravity.CENTER)
            setLayout(minOf(dp(440), resources.displayMetrics.widthPixels - dp(32)), android.view.WindowManager.LayoutParams.WRAP_CONTENT)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val container = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(48, 64, 48, 48)
            gravity = Gravity.TOP
        }
        container.addView(TextView(this).apply {
            text = "EnToRu — мои слова"
            textSize = 24f
        })
        container.addView(TextView(this).apply {
            text = "Добавляйте слова на телефоне или в расширении и синхронизируйте их через Google Диск."
            textSize = 16f
            setPadding(0, 24, 0, 24)
        })
        button = Button(this).apply {
            text = "Синхронизировать слова, списки и прогресс"
            setOnClickListener { authorize() }
        }
        container.addView(button)
        container.addView(Button(this).apply { text = "Добавить слово"; setOnClickListener { showAddWordDialog() } })
        container.addView(Button(this).apply { text = "Списки и категории"; setOnClickListener { showCategories() } })
        status = TextView(this).apply {
            text = "Синхронизируйте данные, чтобы увидеть изменения с других устройств."
            textSize = 16f
            setPadding(0, 24, 0, 0)
        }
        container.addView(status)
        activeCategoryLabel = TextView(this).apply { textSize = 16f; setPadding(0, 16, 0, 0) }
        container.addView(activeCategoryLabel)
        container.addView(Button(this).apply {
            text = "Изучать слова из текущего списка"
            setOnClickListener {
                if (busy) status.text = "Дождитесь окончания синхронизации."
                else startActivity(Intent(this@MainActivity, StudyActivity::class.java))
            }
        })
        wordList = TextView(this).apply { textSize = 16f; setPadding(0, 24, 0, 16) }
        container.addView(Button(this).apply {
            text = "Показать словарь"
            setOnClickListener {
                val show = wordList.visibility != android.view.View.VISIBLE
                wordList.visibility = if (show) android.view.View.VISIBLE else android.view.View.GONE
                wordRows.visibility = if (show) android.view.View.VISIBLE else android.view.View.GONE
                text = if (show) "Скрыть словарь" else "Показать словарь"
            }
        })
        wordList.visibility = android.view.View.GONE
        container.addView(wordList)
        wordRows = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; visibility = android.view.View.GONE }
        container.addView(wordRows)
        val reviewHeading = TextView(this).apply { text = "Повторение"; textSize = 22f }
        container.addView(reviewHeading)
        container.addView(TextView(this).apply { text = "Если помните слово, интервал постепенно растёт; если нет — повторите через 10 минут. После занятия обновите словарь, чтобы сохранить прогресс на Диске." })
        card = TextView(this).apply { textSize = 20f; setPadding(0, 20, 0, 16) }
        container.addView(card)
        reveal = Button(this).apply { text = "Показать перевод"; setOnClickListener { showTranslation() } }
        remembered = Button(this).apply { text = "Помню"; setOnClickListener { answer(true) } }
        repeat = Button(this).apply { text = "Повторить"; setOnClickListener { answer(false) } }
        container.addView(reveal)
        container.addView(remembered)
        container.addView(repeat)
        container.addView(Button(this).apply { text = "Проверить карточки"; setOnClickListener { nextCard() } })
        for (index in 0 until container.childCount) {
            val child = container.getChildAt(index)
            if (child is Button) {
                child.backgroundTintList = android.content.res.ColorStateList.valueOf(palette.surface)
                child.setTextColor(palette.accent)
            } else if (child is TextView) {
                child.setTextColor(palette.canvasInk)
            }
        }
        val scroll = ScrollView(this).apply { setBackgroundColor(palette.canvas); addView(container) }
        setContentView(scroll)
        words = try { JSONArray(prefs.getString("words", "[]")) } catch (_: Exception) { wordsLoadError = true; JSONArray() }
        renderWords()
        nextCard()
        savedAddWord = savedInstanceState?.getString("draftWord", "") ?: ""
        savedAddTranslation = savedInstanceState?.getString("draftTranslation", "") ?: ""
        if (intent.getBooleanExtra("openWordsScreen", false)) {
            @Suppress("DEPRECATION")
            run { window.statusBarColor = palette.canvas; window.navigationBarColor = palette.canvas; window.decorView.systemUiVisibility = View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR or View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR }
            val id = prefs.getString("activeCategory", null)
            val name = if (id == null) "Все слова" else cachedCategories()?.find { it.id == id }?.name ?: "Список недоступен"
            wordScreen = WordListScreen(this, name, savedInstanceState?.getString("wordSearch", "") ?: "", { showAddWordDialog() }, { showWordDialog(it, false) }, { showWordDialog(it, true) }, if (id == null) null else { { showActiveCategoryActions() } })
            setContentView(wordScreen!!.view)
            renderWords()
        }
        if (this is AddWordActivity) {
            @Suppress("DEPRECATION")
            run { window.statusBarColor = Color.TRANSPARENT; window.navigationBarColor = Color.TRANSPARENT; window.decorView.systemUiVisibility = View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR or View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR }
            setContentView(FrameLayout(this).apply { setBackgroundColor(Color.TRANSPARENT) })
            showAddWordDialog()
        } else if (savedInstanceState?.getBoolean("addDialogShowing") == true) showAddWordDialog()
        if (intent.getBooleanExtra("openReview", false)) scroll.post { scroll.smoothScrollTo(0, reviewHeading.top) }
        if (savedInstanceState == null && intent.getBooleanExtra("startSync", false)) authorize()
        if (savedInstanceState == null && intent.getBooleanExtra("openCategoryActions", false)) {
            val lists = cachedCategories()
            val selected = lists?.find { it.id == prefs.getString("activeCategory", null) }
            if (lists != null && selected != null) showCategoryActions(selected, lists)
        }
        if (this !is AddWordActivity && savedInstanceState == null && intent.getBooleanExtra("openAddWord", false)) showAddWordDialog()
    }

    override fun onSaveInstanceState(outState: Bundle) {
        wordScreen?.let { outState.putString("wordSearch", it.query) }
        outState.putBoolean("addDialogShowing", addDialog?.isShowing == true)
        outState.putString("draftWord", addWordInput?.text?.toString() ?: "")
        outState.putString("draftTranslation", addTranslationInput?.text?.toString() ?: "")
        super.onSaveInstanceState(outState)
    }

    override fun onResume() {
        super.onResume()
        if (::card.isInitialized) nextCard()
    }

    private fun cachedCategories(): List<CategoryList>? = try { CategoryCodec.decode(JSONArray(prefs.getString("categoriesLists", "[]") ?: "[]")) } catch (_: Exception) { null }

    private fun showActiveCategoryActions() {
        val lists = cachedCategories()
        val category = lists?.find { it.id == prefs.getString("activeCategory", null) }
        if (lists == null || category == null) android.widget.Toast.makeText(this, "Не удалось открыть настройки списка.", android.widget.Toast.LENGTH_LONG).show()
        else showCategoryActions(category, lists)
    }

    private fun submitCategories(lists: List<CategoryList>, deleteId: String? = null, deleteWords: Boolean = false) {
        if (busy) { status.text = "Дождитесь окончания синхронизации."; return }
        try {
            val current = cachedCategories() ?: throw IllegalStateException("Не удалось прочитать списки.")
            val removedWords = if (deleteWords && deleteId != null) {
                (current.find { it.id == deleteId } ?: throw IllegalStateException("Список не найден.")).words.toSet()
            } else emptySet()
            val wasActive = deleteId != null && prefs.getString("activeCategory", null) == deleteId
            LocalCategoryStore.save(prefs, current, lists, removedWords)
            words = JSONArray(prefs.getString("words", "[]") ?: "[]")
            if (wasActive && wordScreen != null) { finish(); return }
            renderWords(); nextCard()
            status.text = "Изменение сохранено на телефоне. Нажмите синхронизацию, чтобы отправить его на Диск."
            if (wordScreen != null) android.widget.Toast.makeText(this, "Список обновлён", android.widget.Toast.LENGTH_SHORT).show()
        } catch (error: Exception) { status.text = error.message ?: "Не удалось сохранить список."; if (wordScreen != null) android.widget.Toast.makeText(this, status.text, android.widget.Toast.LENGTH_LONG).show() }
    }

    private fun showCategories() {
        if (busy) { status.text = "Дождитесь окончания синхронизации."; return }
        if (prefs.getString("categoriesHead", null) == null) { status.text = "Сначала синхронизируйте слова, списки и прогресс."; return }
        val lists = cachedCategories() ?: run { status.text = "Не удалось прочитать сохранённые списки. Синхронизируйте данные."; return }
        val labels = listOf("Все слова", "Создать список") + lists.map { "${it.name} (${it.words.size})" }
        AlertDialog.Builder(this).setTitle("Списки и категории").setItems(labels.toTypedArray()) { _, index ->
            when (index) {
                0 -> { prefs.edit().remove("activeCategory").apply(); renderWords(); nextCard() }
                1 -> editCategoryName(null, lists)
                else -> showCategoryActions(lists[index - 2], lists)
            }
        }.setNegativeButton("Закрыть", null).show()
    }

    private fun editCategoryName(selected: CategoryList?, lists: List<CategoryList>) {
        val input = EditText(this).apply { hint = "Например, Мебель"; isSingleLine = true; filters = arrayOf(android.text.InputFilter.LengthFilter(60)); if (selected != null) setText(selected.name) }
        val dialog = AlertDialog.Builder(this).setTitle(if (selected == null) "Новый список" else "Переименовать список")
            .setView(input).setNegativeButton("Отмена", null).setPositiveButton("Сохранить", null).create()
        dialog.setOnShowListener {
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
                val name = input.text.toString().trim()
                if (name.isEmpty()) { input.error = "Введите название"; return@setOnClickListener }
                val next = if (selected == null) lists + CategoryList(UUID.randomUUID().toString(), name, emptyList()) else lists.map { if (it.id == selected.id) it.copy(name = name) else it }
                dialog.dismiss(); submitCategories(next)
            }
        }
        dialog.show()
    }

    private fun showCategoryActions(category: CategoryList, lists: List<CategoryList>) {
        if (wordsLoadError) { android.widget.Toast.makeText(this, "Не удалось прочитать слова. Сначала синхронизируйте данные.", android.widget.Toast.LENGTH_LONG).show(); return }
        val entries = (0 until words.length()).map { words.getJSONObject(it) }
        CategoryDialogs(this, category, lists, entries, ::configureWordDialog,
            onRename = { name -> submitCategories(lists.map { if (it.id == category.id) it.copy(name = name) else it }) },
            onMembers = { selected -> submitCategories(lists.map { if (it.id == category.id) it.copy(words = selected) else it }) },
            onTransfer = { target -> submitCategories(lists.map { if (it.id == target.id) it.copy(words = (it.words + category.words).distinct()) else it }) },
            onDelete = { removeWords -> submitCategories(lists.filter { it.id != category.id }, category.id, removeWords) }
        ).showMenu()
    }

    private fun showCategoryConflict(conflict: CategoryConflict) {
        val labels = conflict.options.mapIndexed { index, option -> "Вариант ${index + 1}: ${option.lists.joinToString { "${it.name} (${it.words.size})" }.ifEmpty { "нет списков" }}" }
        AlertDialog.Builder(this).setTitle("Конфликт списков: выберите вариант")
            .setItems(labels.toTypedArray()) { _, index ->
                val detail = conflict.options[index].lists.joinToString("\n") { "${it.name}: ${it.words.joinToString().ifEmpty { "пустой список" }}" }.ifEmpty { "Нет списков." }
                AlertDialog.Builder(this).setTitle("Сохранить выбранный вариант?").setMessage(detail)
                    .setNegativeButton("Отмена", null).setPositiveButton("Сохранить") { _, _ ->
                        pendingCategoryResolution = CategoryResolution(conflict.options.map { it.head }, conflict.options[index]); status.text = "Выбор сохранён. Нажмите синхронизацию."
                    }.show()
            }.setNegativeButton("Позже", null).show()
    }

    private fun showPendingCategoryConflict(conflict: PendingCategoryConflict) {
        val choices = arrayOf("Сохранить списки с телефона", "Взять списки с Диска")
        AlertDialog.Builder(this).setTitle("Списки изменились на двух устройствах")
            .setMessage("Выберите, какие списки сохранить. Изменения отдельных слов синхронизируются отдельно.")
            .setItems(choices) { _, index ->
                try {
                    val queued = JSONObject(prefs.getString("pendingCategories", null) ?: throw IllegalStateException("Локальные изменения списков не найдены."))
                    val editor = prefs.edit()
                    if (index == 0) editor.putString("pendingCategories", queued.put("head", conflict.head).toString())
                    else editor.remove("pendingCategories").putString("categoriesLists", CategoryCodec.encode(conflict.lists).toString()).putString("categoriesHead", conflict.head)
                    if (!editor.commit()) throw IllegalStateException("Не удалось сохранить выбор.")
                    renderWords(); nextCard()
                    status.text = "Выбор сохранён. Нажмите синхронизацию ещё раз."
                } catch (error: Exception) { status.text = error.message ?: "Не удалось сохранить выбор." }
            }.setNegativeButton("Позже", null).show()
    }

    private fun showAddWordDialog() {
        if (wordsLoadError) {
            android.widget.Toast.makeText(this, "Не удалось прочитать слова. Сначала синхронизируйте данные.", android.widget.Toast.LENGTH_LONG).show()
            if (this is AddWordActivity) finish()
            return
        }
        if (busy) { status.text = "Дождитесь окончания синхронизации."; return }
        val ink = palette.title; val muted = palette.detail; val teal = palette.accent; val border = palette.border
        fun caption(value: String, size: Float, color: Int = ink) = TextView(this).apply { text = value; textSize = size; setTextColor(color) }
        fun formButton(value: String, fill: Int, color: Int, outline: Int? = null) = caption(value, 15f, color).apply {
            gravity = Gravity.CENTER; typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL); background = rounded(fill, outline); minHeight = dp(48); setPadding(dp(12), dp(6), dp(12), dp(6)); isClickable = true; isFocusable = true
        }
        val form = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(20), dp(20), dp(20), dp(20)) }
        val category = cachedCategories()?.find { it.id == prefs.getString("activeCategory", null) }
        form.addView(caption("Добавить слово", 25f).apply { typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL) })
        form.addView(caption("Список: ${category?.name ?: "Все слова"}", 13f, muted).apply { setPadding(0, dp(4), 0, dp(14)) })
        form.addView(caption("Слово на английском", 14f, ink))
        val word = EditText(this).apply { hint = "Например, book"; textSize = 16f; setTextColor(ink); setHintTextColor(muted); isSingleLine = true; filters = arrayOf(android.text.InputFilter.LengthFilter(100)); background = rounded(palette.surface, border); setPadding(dp(12), dp(8), dp(12), dp(8)); setText(savedAddWord) }
        addWordInput = word
        form.addView(word, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(52)).apply { topMargin = dp(6) })
        val lookup = if (palette.isLime) {
            formButton("Найти перевод", palette.secondary, palette.secondaryInk)
        } else formButton("Найти перевод", palette.softAccent, teal)
        form.addView(lookup, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(48)).apply { topMargin = dp(8) })
        val explanation = caption("Выберите перевод или введите его самостоятельно.", 13f, muted).apply { setPadding(0, dp(10), 0, dp(8)) }
        form.addView(explanation)
        val alternatives = Spinner(this).apply { visibility = View.GONE }
        form.addView(alternatives, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT))
        form.addView(caption("Перевод", 14f))
        val translation = EditText(this).apply { hint = "Например, книга"; textSize = 16f; setTextColor(ink); setHintTextColor(muted); isSingleLine = true; filters = arrayOf(android.text.InputFilter.LengthFilter(200)); background = rounded(palette.surface, border); setPadding(dp(12), dp(8), dp(12), dp(8)); setText(savedAddTranslation) }
        addTranslationInput = translation
        form.addView(translation, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(52)).apply { topMargin = dp(6) })
        val actions = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        val cancel = formButton("Отмена", palette.surface, ink, border)
        val add = formButton("Добавить", palette.primary, palette.primaryInk)
        actions.addView(cancel, LinearLayout.LayoutParams(0, dp(50), 1f))
        actions.addView(add, LinearLayout.LayoutParams(0, dp(50), 1f).apply { leftMargin = dp(10) })
        form.addView(actions, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(50)).apply { topMargin = dp(20) })
        val dialog = AlertDialog.Builder(this).setView(ScrollView(this).apply { isFillViewport = false; addView(form) }).create()
        form.background = rounded(palette.surface, radius = 18)
        configureWordDialog(dialog)
        addDialog = dialog
        cancel.setOnClickListener { dialog.dismiss() }
        dialog.setOnDismissListener {
            addDialog = null; addWordInput = null; addTranslationInput = null; savedAddWord = ""; savedAddTranslation = ""
            if (this is AddWordActivity && !isChangingConfigurations) finish()
        }
        var latestWord = ""
        var suggestions = emptyList<DictionarySuggestion>()
        word.addTextChangedListener(object : android.text.TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) = Unit
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                latestWord = ""; suggestions = emptyList(); alternatives.visibility = View.GONE
            }
            override fun afterTextChanged(s: android.text.Editable?) = Unit
        })
        alternatives.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onNothingSelected(parent: AdapterView<*>?) = Unit
            override fun onItemSelected(parent: AdapterView<*>?, view: View?, position: Int, id: Long) {
                if (latestWord == word.text.toString().trim().lowercase(Locale.ROOT)) suggestions.getOrNull(position)?.let { translation.setText(it.translation) }
            }
        }
        lookup.setOnClickListener {
            val query = word.text.toString().trim().lowercase(Locale.ROOT)
            if (!query.matches(Regex("[a-z]{1,100}"))) { explanation.text = "Введите одно английское слово."; return@setOnClickListener }
            lookup.isEnabled = false; explanation.text = "Ищем в локальном словаре…"
            worker.execute {
                try {
                    val dictionary = cachedDictionary ?: JSONObject(assets.open("dictionary.json").bufferedReader(Charsets.UTF_8).use { it.readText() }).also { cachedDictionary = it }
                    val found = LocalDictionary.lookup(dictionary, query)
                    runOnUiThread {
                        if (!dialog.isShowing || isFinishing || isDestroyed) return@runOnUiThread
                        lookup.isEnabled = true
                        if (word.text.toString().trim().lowercase(Locale.ROOT) != query) { explanation.text = "Слово изменилось; выполните поиск снова."; return@runOnUiThread }
                        suggestions = found; latestWord = query
                        alternatives.adapter = ArrayAdapter(this, android.R.layout.simple_spinner_dropdown_item, found.map { "${it.form} — ${it.translation}" })
                        alternatives.visibility = if (found.isEmpty()) View.GONE else View.VISIBLE
                        explanation.text = if (found.isEmpty()) "Перевод не найден. Можно ввести его вручную." else "Выберите подходящее значение; форма может быть приблизительной."
                        if (found.isNotEmpty()) translation.setText(found.first().translation)
                    }
                } catch (_: Exception) {
                    runOnUiThread { if (dialog.isShowing && !isFinishing && !isDestroyed) { lookup.isEnabled = true; explanation.text = "Не удалось открыть словарь. Введите перевод вручную." } }
                }
            }
        }
        dialog.setOnShowListener {
            add.setOnClickListener {
                if (busy) { explanation.text = "Дождитесь окончания синхронизации."; return@setOnClickListener }
                val value = word.text.toString().trim().lowercase(Locale.ROOT)
                val translated = translation.text.toString().trim()
                if (!value.matches(Regex("[a-z]{1,100}"))) { explanation.text = "Введите одно английское слово."; return@setOnClickListener }
                if (translated.isEmpty()) { explanation.text = "Введите перевод."; return@setOnClickListener }
                if ((0 until words.length()).any { words.getJSONObject(it).optString("word") == value }) { explanation.text = "Это слово уже есть в словаре."; return@setOnClickListener }
                val pending = try { JSONObject(prefs.getString("pendingWords", "{}") ?: "{}") } catch (_: Exception) { explanation.text = "Не удалось открыть ожидающие отправки слова."; return@setOnClickListener }
                val changes = try { JSONObject(prefs.getString("pendingWordChanges", "{}") ?: "{}") } catch (_: Exception) { explanation.text = "Не удалось открыть ожидающие изменения слов."; return@setOnClickListener }
                val next = JSONArray(words.toString()).put(JSONObject().put("word", value).put("translation", translated))
                val deletion = changes.optJSONObject(value)
                val known = try { JSONObject(prefs.getString("heads", "{}") ?: "{}").optJSONObject(value) } catch (_: Exception) { null }
                val parent = deletion?.optString("parent") ?: known?.optString("head")
                if (!parent.isNullOrBlank() && (deletion != null || known?.isNull("translation") == true)) {
                    changes.put(value, JSONObject().put("opId", UUID.randomUUID().toString()).put("parent", parent).put("translation", translated).put("changedAt", System.currentTimeMillis()))
                } else pending.put(value, translated)
                val activeId = prefs.getString("activeCategory", null)
                val lists = cachedCategories()
                if (activeId != null && lists == null) { explanation.text = "Не удалось прочитать активный список. Сначала синхронизируйте данные."; return@setOnClickListener }
                val active = lists?.find { it.id == activeId }
                if (activeId != null && active == null) { explanation.text = "Активный список не найден. Выберите «Все слова» или синхронизируйте данные."; return@setOnClickListener }
                val membership = try { JSONObject(prefs.getString("pendingCategoryMembers", "{}") ?: "{}") } catch (_: Exception) { explanation.text = "Не удалось прочитать ожидающие изменения списков."; return@setOnClickListener }
                val editor = prefs.edit().putString("words", next.toString()).putString("pendingWords", pending.toString()).putString("pendingWordChanges", changes.toString())
                if (active != null) {
                    val existing = membership.optJSONArray(active.id) ?: JSONArray()
                    if ((0 until existing.length()).none { existing.optString(it) == value }) existing.put(value)
                    membership.put(active.id, existing)
                    val updated = lists!!.map { if (it.id == active.id) it.copy(words = (it.words + value).distinct()) else it }
                    editor.putString("categoriesLists", CategoryCodec.encode(updated).toString()).putString("pendingCategoryMembers", membership.toString())
                }
                if (!editor.commit()) { explanation.text = "Не удалось сохранить слово."; return@setOnClickListener }
                words = next
                status.text = "Слово сохранено на телефоне. Синхронизируйте его с Диском."
                renderWords(); nextCard(); dialog.dismiss()
                android.widget.Toast.makeText(this, "Слово добавлено", android.widget.Toast.LENGTH_SHORT).show()
            }
        }
        dialog.show()
    }

    private fun authorize() {
        if (busy) return
        busy = true
        button.isEnabled = false
        status.text = "Подключаем Google Диск…"
        val request = AuthorizationRequest.builder()
            .setRequestedScopes(listOf(Scope(scope)))
            .build()
        Identity.getAuthorizationClient(this).authorize(request)
            .addOnSuccessListener { result ->
                if (result.hasResolution()) {
                    val pendingIntent = result.pendingIntent
                    if (pendingIntent == null) {
                        showError("Не удалось открыть окно разрешений Google.")
                    } else {
                        try {
                            @Suppress("DEPRECATION")
                            startIntentSenderForResult(pendingIntent.intentSender, requestCode, null, 0, 0, 0)
                        } catch (_: Exception) {
                            showError("Не удалось открыть окно разрешений Google.")
                        }
                    }
                } else {
                    readWithAuthorization(result)
                }
            }
            .addOnFailureListener { error ->
                // A status code helps diagnose configuration without exposing credentials.
                val code = (error as? com.google.android.gms.common.api.ApiException)?.statusCode
                showError("Не удалось получить доступ Google${code?.let { " (код $it)" } ?: ""}. Проверьте настройки Android-клиента и Google Play Services.")
            }
    }

    @Deprecated("Legacy Activity result API keeps this test app independent of AndroidX UI")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode != this.requestCode) return
        if (resultCode != RESULT_OK || data == null) {
            showError("Доступ не предоставлен или окно входа закрыто.")
            return
        }
        try {
            readWithAuthorization(Identity.getAuthorizationClient(this).getAuthorizationResultFromIntent(data))
        } catch (error: com.google.android.gms.common.api.ApiException) {
            showError("Ошибка доступа Google (код ${error.statusCode}).")
        }
    }

    private fun readWithAuthorization(result: AuthorizationResult) {
        val token = result.accessToken
        if (token.isNullOrBlank()) {
            showError("Google не выдал разрешение на чтение.")
            return
        }
        status.text = "Загружаем слова с Google Диска…"
        val change = pendingChange
        val wordResolution = pendingWordResolution
        val resolution = pendingProgressResolution
        val additionResolution = pendingWordAdditionResolution
        val categoryActionFromDialog = pendingCategoryAction
        val pendingCategoriesSnapshot = prefs.getString("pendingCategories", null)
        val categoryResolution = pendingCategoryResolution
        val pendingSnapshot = prefs.getString("pendingWords", "{}") ?: "{}"
        val changesSnapshot = prefs.getString("pendingWordChanges", "{}") ?: "{}"
        val membershipSnapshot = prefs.getString("pendingCategoryMembers", "{}") ?: "{}"
        val wordsSnapshot = prefs.getString("words", "[]") ?: "[]"
        val categoriesSnapshot = prefs.getString("categoriesLists", "[]") ?: "[]"
        val categoryHeadSnapshot = prefs.getString("categoriesHead", null)
        worker.execute {
            try {
                val categoryAction = categoryActionFromDialog ?: pendingCategoriesSnapshot?.let {
                    val queued = JSONObject(it)
                    CategoryAction(queued.getString("head"), CategoryCodec.decode(queued.getJSONArray("lists")))
                }
                var remote = loadRemoteWords(token, wordResolution != null)
                if (wordResolution != null) {
                    val current = remote[wordResolution.word]
                    if (current == null || !current.isConflict || current.candidates.map { it.head }.sorted() != wordResolution.heads.sorted()) throw IllegalStateException("Варианты слова изменились. Обновите список и выберите снова.")
                    val selected = current.candidates.find { it.head == wordResolution.choice.head && it.translation == wordResolution.choice.translation } ?: throw IllegalStateException("Вариант слова изменился. Выберите снова.")
                    val id = UUID.randomUUID().toString()
                    val data = JSONObject().put("schemaVersion", 1).put("word", wordResolution.word).put("opId", id).put("parents", JSONArray(wordResolution.heads)).put("translation", selected.translation ?: JSONObject.NULL)
                    uploadJson(token, "$revisionPrefix${wordResolution.word}-$id.json", data)
                    remote = loadRemoteWords(token)
                    if (remote[wordResolution.word]?.head != id) throw IllegalStateException("Выбор ещё не подтверждён на Диске. Обновите словарь ещё раз.")
                }
                if (change != null) {
                    val current = remote[change.word]
                    if (current == null || current.head != change.expectedHead || current.translation != change.expectedTranslation) {
                        throw IllegalStateException("Слово «${change.word}» изменилось на другом устройстве. Обновите словарь и попробуйте снова.")
                    }
                    val newHead = uploadRevision(token, change.word, current.head, change.translation)
                    remote = loadRemoteWords(token)
                    if (remote[change.word]?.head != newHead) throw IllegalStateException("Изменение ещё не подтверждено при чтении с Диска. Подождите и обновите словарь.")
                }
                val queuedChanges = try { JSONObject(changesSnapshot) } catch (_: Exception) { throw IllegalStateException("Не удалось прочитать ожидающие изменения слов.") }
                val queuedIds = mutableMapOf<String, String>()
                for (word in queuedChanges.keys()) {
                    val queued = queuedChanges.optJSONObject(word) ?: throw IllegalStateException("Повреждена очередь изменений.")
                    val id = queued.optString("opId")
                    val parent = queued.optString("parent")
                    val raw = queued.opt("translation")
                    val time = queued.opt("changedAt")
                    if (!word.matches(Regex("[a-z]{1,100}")) || !id.matches(Regex("[0-9a-f]{8}-[0-9a-f]{4}-4[0-9a-f]{3}-[89ab][0-9a-f]{3}-[0-9a-f]{12}")) || (parent != "base" && !parent.matches(Regex("[0-9a-f]{8}-[0-9a-f]{4}-4[0-9a-f]{3}-[89ab][0-9a-f]{3}-[0-9a-f]{12}"))) || (raw !== JSONObject.NULL && (raw !is String || raw.isBlank() || raw.length > 200)) || time !is Number || time.toLong() < 0 || remote[word] == null) throw IllegalStateException("Повреждено ожидающее изменение слова «$word»; данные сохранены.")
                    val data = JSONObject().put("schemaVersion", 1).put("word", word).put("opId", id).put("parent", parent).put("translation", raw).put("changedAt", time.toLong())
                    val filename = "$revisionPrefix$word-$id.json"
                    val drive = cloudDrive(token, filename)
                    val existing = drive.list().filter { it.name == filename }
                    for (file in existing) {
                        val saved = drive.read(file.id)
                        if (saved.optInt("schemaVersion") != 1 || saved.optString("word") != word || saved.optString("opId") != id || saved.optString("parent") != parent || saved.opt("translation") != raw || saved.optLong("changedAt", -1) != time.toLong()) throw IllegalStateException("Не совпадают данные изменения слова «$word»; локальные данные сохранены.")
                    }
                    if (existing.isEmpty()) uploadJson(token, filename, data)
                    queuedIds[word] = id
                }
                if (queuedChanges.length() > 0) remote = loadRemoteWords(token, requiredChanges = queuedIds)
                val pending = try { JSONObject(pendingSnapshot) } catch (_: Exception) { throw IllegalStateException("Не удалось прочитать ожидающие отправки слова; локальный словарь сохранён.") }
                val pendingValues = sortedMapOf<String, String>()
                for (word in pending.keys()) {
                    val value = pending.opt(word)
                    if (value !is String) throw IllegalStateException("Некорректная локальная запись; словарь сохранён.")
                    pendingValues[word] = value
                }
                val additions = PendingWordPlanner.plan(pendingValues, remote, additionResolution)
                var addedOrChanged = false
                val expected = mutableMapOf<String, String?>()
                for (addition in additions) {
                    when (addition.type) {
                        PendingWordActionType.CREATE -> {
                            uploadJson(token, "$wordPrefix${addition.word}.json", JSONObject().put("schemaVersion", 1).put("word", addition.word).put("translation", addition.translation))
                            addedOrChanged = true
                        }
                        PendingWordActionType.UPDATE -> {
                            uploadRevision(token, addition.word, addition.parent!!, addition.translation)
                            addedOrChanged = true
                        }
                        PendingWordActionType.ACCEPT -> Unit
                    }
                    expected[addition.word] = addition.translation
                }
                if (addedOrChanged) remote = loadRemoteWords(token)
                for ((word, value) in expected) if (remote[word]?.translation != value) throw IllegalStateException("Слово «$word» ещё не подтверждено на Диске. Обновите словарь ещё раз.")
                val categorySync = CategorySync(categoryDrive(token))
                var categories = categorySync.load()
                if (categoryResolution != null) {
                    if (!categories.conflict || categories.choices.map { it.head }.sorted() != categoryResolution.heads.sorted()) throw IllegalStateException("Варианты списков изменились. Повторите синхронизацию.")
                    val choice = categories.choices.find { it.head == categoryResolution.choice.head && it.lists == categoryResolution.choice.lists } ?: throw IllegalStateException("Выбранный вариант списков изменился.")
                    val head = categorySync.write(categoryResolution.heads, choice.lists)
                    categories = categorySync.load()
                    if (categories.conflict || categories.head != head) throw IllegalStateException("Выбор списков ещё не подтверждён на Диске.")
                }
                if (categories.conflict) throw CategoryConflict(categories.choices)
                if (categoryAction != null) {
                    if (categories.head != categoryAction.expectedHead && categories.lists != categoryAction.lists) throw PendingCategoryConflict(categories.head!!, categories.lists)
                    val removed = categoryAction.deleteListId?.let { id -> categories.lists.find { it.id == id } ?: throw IllegalStateException("Список уже изменён.") }
                    if (categoryAction.deleteExclusive && removed != null) {
                        val exclusive = CategoryCodec.exclusive(categories.lists, removed.id)
                        val knownHeads = JSONObject(prefs.getString("heads", "{}") ?: "{}")
                        for (word in exclusive) {
                            val state = remote[word] ?: continue
                            if (state.translation == null) continue
                            val known = knownHeads.optJSONObject(word)
                            val newlyAdded = pendingValues[word] == state.translation
                            if (!newlyAdded && (known == null || known.optString("head") != state.head || known.opt("translation") != state.translation)) throw IllegalStateException("Слово «$word» изменилось. Сначала синхронизируйте словарь.")
                        }
                        for (word in exclusive) {
                            val state = remote[word] ?: continue
                            if (state.translation != null) {
                                val latestCategories = categorySync.load()
                                val latestWord = loadRemoteWords(token)[word]
                                if (latestCategories.conflict || latestCategories.head != categories.head || latestWord == null || latestWord.head != state.head) throw IllegalStateException("Списки или слово «$word» изменились. Сначала синхронизируйте данные.")
                                val id = uploadRevision(token, word, state.head, null)
                                remote = loadRemoteWords(token)
                                if (remote[word]?.head != id) throw IllegalStateException("Удаление слова «$word» не подтверждено. Проверьте словарь перед повтором.")
                            }
                        }
                    }
                    val latestCategories = categorySync.load()
                    if (latestCategories.conflict || latestCategories.head != categories.head) throw IllegalStateException("Списки изменились во время операции. Синхронизируйте данные.")
                    if (categories.lists != categoryAction.lists) {
                        val head = categorySync.write(listOf(categories.head!!), categoryAction.lists)
                        categories = categorySync.load()
                        if (categories.conflict || categories.head != head) throw IllegalStateException("Изменение списков ещё не подтверждено. Обновите их.")
                    }
                }
                val membership = try { JSONObject(membershipSnapshot) } catch (_: Exception) { throw IllegalStateException("Не удалось прочитать ожидающие изменения списков.") }
                val pendingMemberships = mutableMapOf<String, List<String>>()
                for (id in membership.keys()) {
                    val entries = membership.optJSONArray(id) ?: throw IllegalStateException("Повреждены ожидающие изменения списков.")
                    val added = (0 until entries.length()).map { entries.opt(it) as? String ?: throw IllegalStateException("Повреждены ожидающие изменения списков.") }
                    pendingMemberships[id] = added
                }
                val updatedLists = CategoryCodec.addPending(categories.lists, pendingMemberships)
                if (updatedLists != categories.lists) {
                    val head = categorySync.write(listOf(categories.head!!), updatedLists)
                    categories = categorySync.load()
                    if (categories.conflict || categories.head != head) throw IllegalStateException("Состав списков ещё не подтверждён. Синхронизируйте данные ещё раз.")
                }
                val loaded = JSONArray()
                val heads = JSONObject()
                remote.forEach { (word, state) ->
                    heads.put(word, JSONObject().put("head", state.head).put("translation", state.translation ?: JSONObject.NULL))
                    if (state.translation != null) loaded.put(JSONObject().put("word", word).put("translation", state.translation))
                }
                val remoteCount = remote.size
                if (remoteCount == 0 && words.length() > 0) throw IllegalStateException("На Диске не найдено слов. Локальный список сохранён; проверьте Google-аккаунт.")
                val progress = ProgressSync(progressDrive(token), prefs).sync(remote.keys, resolution)
                runOnUiThread {
                    if (isFinishing || isDestroyed) return@runOnUiThread
                    if ((prefs.getString("pendingWords", "{}") ?: "{}") != pendingSnapshot || (prefs.getString("pendingWordChanges", "{}") ?: "{}") != changesSnapshot || (prefs.getString("pendingCategoryMembers", "{}") ?: "{}") != membershipSnapshot || (prefs.getString("words", "[]") ?: "[]") != wordsSnapshot) {
                        showError("Локальный словарь изменился во время синхронизации. Данные сохранены; попробуйте ещё раз.")
                        return@runOnUiThread
                    }
                    if ((prefs.getString("categoriesLists", "[]") ?: "[]") != categoriesSnapshot || prefs.getString("categoriesHead", null) != categoryHeadSnapshot || prefs.getString("pendingCategories", null) != pendingCategoriesSnapshot) {
                        showError("Списки изменились во время синхронизации. Данные сохранены; попробуйте ещё раз.")
                        return@runOnUiThread
                    }
                    val changed = progress.any { entry ->
                        val word = entry.word
                        val current = ProgressSnapshot(prefs.contains("due:$word") || prefs.contains("successes:$word"), ProgressValue(prefs.getLong("due:$word", 0L), prefs.getInt("successes:$word", 0)), prefs.getString("progressHead:$word", null), prefs.getBoolean("progressDirty:$word", false))
                        current != entry.expectedLocal
                    }
                    if (changed) {
                        showError("Прогресс изменился во время синхронизации. Результаты сохранены на телефоне; обновите словарь ещё раз.")
                        return@runOnUiThread
                    }
                    words = loaded
                    val editor = prefs.edit().putString("words", words.toString()).putString("heads", heads.toString()).putString("pendingWords", "{}").putString("pendingWordChanges", "{}").putString("pendingCategoryMembers", "{}").remove("pendingCategories").putString("categoriesLists", CategoryCodec.encode(categories.lists).toString()).putString("categoriesHead", categories.head)
                    progress.forEach { entry -> editor.putLong("due:${entry.word}", entry.value.due).putInt("successes:${entry.word}", entry.value.successes).putString("progressHead:${entry.word}", entry.head).putBoolean("progressDirty:${entry.word}", false) }
                    editor.apply()
                    status.text = if (change == null) "Слова и прогресс синхронизированы. Слов: ${words.length()}." else "Изменение и прогресс сохранены. Синхронизируйте расширение на компьютере."
                    button.isEnabled = true
                    busy = false
                    pendingChange = null
                    pendingWordResolution = null
                    pendingProgressResolution = null
                    pendingWordAdditionResolution = null
                    pendingCategoryAction = null
                    pendingCategoryResolution = null
                    renderWords()
                    nextCard()
                }
            } catch (missing: PendingCategoryMissing) {
                runOnUiThread {
                    if (!isFinishing && !isDestroyed) {
                        busy = false; button.isEnabled = true; pendingChange = null; pendingWordResolution = null; pendingProgressResolution = null; pendingWordAdditionResolution = null; pendingCategoryAction = null; pendingCategoryResolution = null
                        status.text = "Список, в который добавлены слова, удалён на другом устройстве."
                        AlertDialog.Builder(this).setTitle("Список удалён")
                            .setMessage("Слова ${missing.words.joinToString()} можно оставить в общем словаре. Убрать ожидающую привязку к удалённому списку?")
                            .setNegativeButton("Позже", null).setPositiveButton("Оставить слова") { _, _ ->
                                try {
                                    val saved = JSONObject(prefs.getString("pendingCategoryMembers", "{}") ?: "{}")
                                    saved.remove(missing.id)
                                    prefs.edit().putString("pendingCategoryMembers", saved.toString()).remove("activeCategory").apply()
                                    status.text = "Изменение сохранено. Нажмите синхронизацию."
                                } catch (_: Exception) { status.text = "Не удалось обновить локальные данные. Слова сохранены." }
                            }.show()
                    }
                }
            } catch (conflict: CategoryConflict) {
                runOnUiThread {
                    if (!isFinishing && !isDestroyed) {
                        busy = false; button.isEnabled = true; pendingChange = null; pendingWordResolution = null; pendingProgressResolution = null; pendingWordAdditionResolution = null; pendingCategoryAction = null; pendingCategoryResolution = null
                        status.text = "Найден конфликт списков. Выберите вариант."
                        showCategoryConflict(conflict)
                    }
                }
            } catch (conflict: PendingWordConflict) {
                runOnUiThread {
                    if (!isFinishing && !isDestroyed) {
                        busy = false; button.isEnabled = true; pendingChange = null; pendingWordResolution = null; pendingProgressResolution = null; pendingWordAdditionResolution = null; pendingCategoryAction = null; pendingCategoryResolution = null
                        status.text = "Слово уже есть на Диске с другим переводом. Выберите нужный вариант."
                        showPendingWordConflict(conflict)
                    }
                }
            } catch (conflict: PendingCategoryConflict) {
                runOnUiThread {
                    if (!isFinishing && !isDestroyed) {
                        busy = false; button.isEnabled = true
                        status.text = "Найден конфликт списков. Данные сохранены; выберите вариант."
                        showPendingCategoryConflict(conflict)
                    }
                }
            } catch (conflict: WordConflict) {
                runOnUiThread {
                    if (!isFinishing && !isDestroyed) {
                        busy = false; button.isEnabled = true; pendingChange = null; pendingWordResolution = null; pendingProgressResolution = null; pendingWordAdditionResolution = null; pendingCategoryAction = null; pendingCategoryResolution = null
                        status.text = "Найден конфликт слова. Данные сохранены, выберите нужный вариант."
                        showWordConflict(conflict)
                    }
                }
            } catch (conflict: ProgressConflict) {
                runOnUiThread {
                    if (!isFinishing && !isDestroyed) {
                        busy = false; button.isEnabled = true; pendingChange = null; pendingWordResolution = null; pendingProgressResolution = null; pendingWordAdditionResolution = null; pendingCategoryAction = null; pendingCategoryResolution = null
                        status.text = "Найден конфликт прогресса. Данные сохранены, выберите нужный вариант."
                        showProgressConflict(conflict)
                    }
                }
            } catch (error: Exception) {
                val message = if (error is IllegalStateException) error.message else "Не удалось прочитать запись. Проверьте интернет и попробуйте ещё раз."
                runOnUiThread { if (!isFinishing && !isDestroyed) showError((message ?: "Ошибка чтения.") + if (change != null || categoryActionFromDialog != null || pendingCategoriesSnapshot != null || changesSnapshot != "{}") " Часть изменений могла быть отправлена; сначала синхронизируйте и проверьте словарь." else "") }
            }
        }
    }

    private fun showPendingWordConflict(conflict: PendingWordConflict) {
        val choices = arrayOf("На телефоне: ${conflict.local}", "На Диске: ${conflict.remote.translation}")
        AlertDialog.Builder(this).setTitle("Перевод слова «${conflict.word}»")
            .setItems(choices) { _, index ->
                AlertDialog.Builder(this).setTitle("Сохранить выбранный вариант?").setMessage(choices[index])
                    .setNegativeButton("Отмена", null).setPositiveButton("Сохранить") { _, _ ->
                        pendingWordAdditionResolution = PendingWordResolution(conflict.word, conflict.local, conflict.remote.head, conflict.remote.translation, index == 0)
                        status.text = "Выбор сохранён. Нажмите синхронизацию."
                    }.show()
            }.setNegativeButton("Позже", null).show()
    }

    private fun showWordConflict(conflict: WordConflict) {
        val labels = conflict.options.mapIndexed { index, state -> "Вариант ${index + 1}: ${state.translation ?: "слово удалено"}" }
        AlertDialog.Builder(this).setTitle("Слово «${conflict.word}»: выберите вариант")
            .setItems(labels.toTypedArray()) { _, index ->
                val option = conflict.options[index]
                AlertDialog.Builder(this).setTitle("Сохранить выбранный вариант?").setMessage(labels[index])
                    .setNegativeButton("Отмена", null).setPositiveButton("Сохранить") { _, _ ->
                        pendingWordResolution = WordResolution(conflict.word, conflict.options.map { it.head }, option)
                        status.text = "Выбор сохранён. Нажмите синхронизацию."
                    }.show()
            }.setNegativeButton("Позже", null).show()
    }

    private fun showProgressConflict(conflict: ProgressConflict) {
        AlertDialog.Builder(this)
            .setTitle("Прогресс слова «${conflict.word}»: выберите вариант")
            .setItems(conflict.options.map { it.label }.toTypedArray()) { _, index ->
                val option = conflict.options[index]
                AlertDialog.Builder(this).setTitle("Сохранить выбранный прогресс?")
                    .setMessage(option.label)
                    .setNegativeButton("Отмена", null)
                    .setPositiveButton("Сохранить") { _, _ ->
                        pendingProgressResolution = ProgressResolution(conflict.word, conflict.heads, option)
                        status.text = "Выбор сохранён. Нажмите синхронизацию."
                    }.show()
            }
            .setNegativeButton("Позже", null).show()
    }

    private fun progressDrive(token: String): ProgressDrive = cloudDrive(token, "entoru-progress-v1-")
    private fun categoryDrive(token: String): ProgressDrive = cloudDrive(token, "entoru-categories-v1-")
    private fun cloudDrive(token: String, prefix: String): ProgressDrive = object : ProgressDrive {
        override fun list(): List<DriveFile> {
            val files = mutableListOf<DriveFile>()
            val query = URLEncoder.encode("name contains '$prefix' and trashed = false", "UTF-8")
            var pageToken: String? = null
            do {
                val page = pageToken?.let { "&pageToken=${URLEncoder.encode(it, "UTF-8")}" } ?: ""
                val response = JSONObject(get("https://www.googleapis.com/drive/v3/files?spaces=appDataFolder&q=$query&fields=nextPageToken%2Cfiles(id%2Cname)&pageSize=100$page", token))
                val entries = response.getJSONArray("files")
                for (i in 0 until entries.length()) { val f = entries.getJSONObject(i); files.add(DriveFile(f.getString("id"), f.getString("name"))) }
                pageToken = response.optString("nextPageToken").takeIf { it.isNotBlank() }
            } while (pageToken != null)
            return files
        }
        override fun read(id: String) = JSONObject(get("https://www.googleapis.com/drive/v3/files/${URLEncoder.encode(id, "UTF-8")}?alt=media", token))
        override fun write(name: String, data: JSONObject) { uploadJson(token, name, data) }
    }

    private fun loadRemoteWords(token: String, allowConflicts: Boolean = false, requiredChanges: Map<String, String> = emptyMap()): Map<String, RevisionResolver.State> {
        val bases = sortedMapOf<String, String>()
        val revisions = mutableMapOf<String, MutableList<RevisionResolver.Revision>>()
        val query = URLEncoder.encode("name contains 'entoru-' and trashed = false", "UTF-8")
        var pageToken: String? = null
        do {
            val page = pageToken?.let { "&pageToken=${URLEncoder.encode(it, "UTF-8")}" } ?: ""
            val listUrl = "https://www.googleapis.com/drive/v3/files?spaces=appDataFolder&q=$query&fields=nextPageToken%2Cfiles(id%2Cname)&pageSize=100$page"
            val response = JSONObject(get(listUrl, token))
            val files = response.getJSONArray("files")
            for (i in 0 until files.length()) {
                val file = files.getJSONObject(i)
                val name = file.getString("name")
                if (!name.startsWith(wordPrefix) && !name.startsWith(revisionPrefix)) continue
                val baseMatch = Regex("^entoru-word-v1-([a-z]{1,100})\\.json$").matchEntire(name)
                val revisionMatch = Regex("^entoru-rev-v1-([a-z]{1,100})-([0-9a-f-]{36})\\.json$").matchEntire(name)
                if (baseMatch == null && revisionMatch == null) throw IllegalStateException("На Диске найдена запись EnToRu с некорректным именем.")
                val expectedWord = (baseMatch ?: revisionMatch)!!.groupValues[1]
                val id = URLEncoder.encode(file.getString("id"), "UTF-8")
                val data = JSONObject(get("https://www.googleapis.com/drive/v3/files/$id?alt=media", token))
                if (data.optInt("schemaVersion") != 1 || data.opt("word") != expectedWord) throw IllegalStateException("Повреждена запись слова «$expectedWord».")
                if (baseMatch != null) {
                    val translation = data.opt("translation")
                    if (translation !is String || translation.isBlank() || translation.length > 200) throw IllegalStateException("Повреждена запись слова «$expectedWord».")
                    val previous = bases[expectedWord]
                    if (previous != null && previous != translation) throw IllegalStateException("Для слова «$expectedWord» найдены разные исходные переводы.")
                    bases[expectedWord] = translation
                } else {
                    val opId = data.opt("opId")
                    val parent = data.opt("parent")
                    val parentArray = data.optJSONArray("parents")
                    val raw = data.opt("translation")
                    if (opId !is String || opId != revisionMatch!!.groupValues[2] || (raw !== JSONObject.NULL && raw !is String) || (parentArray != null && parent != null) || (parentArray == null && parent !is String)) throw IllegalStateException("Повреждена история слова «$expectedWord».")
                    val parents = if (parentArray != null) (0 until parentArray.length()).map { parentArray.opt(it) as? String ?: throw IllegalStateException("Повреждена история слова «$expectedWord».") } else listOf(parent as String)
                    val changedAt = if (data.has("changedAt")) (data.opt("changedAt") as? Number)?.toLong() ?: throw IllegalStateException("Повреждено время изменения слова «$expectedWord».") else 0L
                    revisions.getOrPut(expectedWord) { mutableListOf() }.add(RevisionResolver.Revision(opId, parents, raw as? String, changedAt))
                }
            }
            pageToken = response.optString("nextPageToken").takeIf { it.isNotBlank() }
        } while (pageToken != null)
        for (word in revisions.keys) if (!bases.containsKey(word)) throw IllegalStateException("Для слова «$word» не найдена исходная запись.")
        for ((word, id) in requiredChanges) if (revisions[word]?.none { it.id == id } != false) throw IllegalStateException("Изменение слова «$word» ещё не подтверждено на Диске. Нажмите синхронизацию ещё раз.")
        val result = sortedMapOf<String, RevisionResolver.State>()
        bases.forEach { (word, translation) ->
            val state = RevisionResolver.analyze(word, translation, revisions[word] ?: emptyList())
            result[word] = if (allowConflicts) state else RevisionResolver.latest(state)
        }
        return result
    }

    private fun renderWords() {
        wordRows.removeAllViews()
        val category = cachedCategories()?.find { it.id == prefs.getString("activeCategory", null) }
        activeCategoryLabel.text = if (category == null) "Текущий список: все слова" else "Текущий список: ${category.name}"
        val allowed = category?.words?.toSet()
        if (intent.getBooleanExtra("openWordsScreen", false) || this is AddWordActivity) {
            val selectedId = prefs.getString("activeCategory", null)
            val invalidList = selectedId != null && category == null
            wordScreen?.updateTitle(if (selectedId == null) "Все слова" else category?.name ?: "Список недоступен")
            val visible = if (invalidList) emptyList() else (0 until words.length()).map { words.getJSONObject(it) }.filter { allowed == null || it.getString("word") in allowed }
            wordScreen?.update(visible, when { wordsLoadError -> "Не удалось прочитать слова. Вернитесь и синхронизируйте данные."; invalidList -> "Список недоступен. Вернитесь к спискам и синхронизируйте данные."; else -> null })
            return
        }
        var count = 0
        for (i in 0 until words.length()) {
            val item = words.getJSONObject(i)
            if (allowed != null && item.getString("word") !in allowed) continue
            count++
            val row = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
            row.addView(TextView(this).apply { text = "${item.getString("word")} — ${item.getString("translation")}"; textSize = 16f })
            val actions = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
            actions.addView(Button(this).apply { text = "Изменить"; setOnClickListener { showWordDialog(item, false) } })
            actions.addView(Button(this).apply { text = "Удалить"; setOnClickListener { showWordDialog(item, true) } })
            row.addView(actions)
            wordRows.addView(row)
        }
        wordList.text = if (count == 0) "В этом списке пока нет слов." else "Слова ($count):"
    }

    private fun showWordDialog(item: JSONObject, deleting: Boolean) {
        if (busy) return
        val word = item.getString("word")
        if (deleting) { showDeleteWordOptions(word); return }
        val oldTranslation = item.getString("translation")
        val ink = palette.title; val muted = palette.detail; val teal = palette.accent; val border = palette.border; val red = Color.rgb(188, 74, 64)
        fun label(value: String, size: Float, color: Int = ink) = TextView(this).apply { text = value; textSize = size; setTextColor(color) }
        fun action(value: String, fill: Int, color: Int, outline: Int? = null) = label(value, 15f, color).apply {
            gravity = Gravity.CENTER; typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL); background = rounded(fill, outline); minHeight = dp(48); setPadding(dp(12), dp(6), dp(12), dp(6)); isClickable = true; isFocusable = true
        }
        val form = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(20), dp(20), dp(20), dp(20)); background = rounded(palette.surface, radius = 18) }
        form.addView(label(if (deleting) "Удалить слово?" else "Изменить слово", 25f).apply { typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL) })
        form.addView(label(word, 19f, teal).apply { typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL); setPadding(0, dp(10), 0, dp(12)) })
        val field = EditText(this).apply { setText(oldTranslation); textSize = 16f; setTextColor(ink); isSingleLine = true; filters = arrayOf(android.text.InputFilter.LengthFilter(200)); background = rounded(palette.surface, border); setPadding(dp(12), dp(8), dp(12), dp(8)); setSelection(text.length) }
        if (deleting) {
            form.addView(label("Слово исчезнет из общего словаря и всех списков.", 15f, ink))
        } else {
            form.addView(label("Перевод", 14f))
            form.addView(field, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(52)).apply { topMargin = dp(6) })
        }
        form.addView(label("Изменение сохранится на телефоне и отправится на Google Диск при синхронизации.", 13f, muted).apply { setPadding(0, dp(14), 0, 0) })
        val actions = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        val cancel = action("Отмена", palette.surface, ink, border)
        val confirm = action(if (deleting) "Удалить" else "Сохранить", if (deleting) red else palette.primary, if (deleting) Color.WHITE else palette.primaryInk)
        actions.addView(cancel, LinearLayout.LayoutParams(0, dp(50), 1f))
        actions.addView(confirm, LinearLayout.LayoutParams(0, dp(50), 1f).apply { leftMargin = dp(10) })
        form.addView(actions, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(50)).apply { topMargin = dp(20) })
        val dialog = AlertDialog.Builder(this).setView(ScrollView(this).apply { isFillViewport = false; addView(form) }).create()
        configureWordDialog(dialog)
        cancel.setOnClickListener { dialog.dismiss() }
        dialog.setOnShowListener {
            confirm.setOnClickListener {
            val translation = if (deleting) null else field.text.toString().trim()
            if (!deleting && translation.isNullOrBlank()) {
                field.error = "Введите перевод."
            } else if (!deleting && translation == oldTranslation) {
                dialog.dismiss()
            } else {
                try {
                    val pending = JSONObject(prefs.getString("pendingWords", "{}") ?: "{}")
                    val changes = JSONObject(prefs.getString("pendingWordChanges", "{}") ?: "{}")
                    if (pending.has(word)) {
                        if (translation == null) pending.remove(word) else pending.put(word, translation)
                    } else {
                        val previous = changes.optJSONObject(word)
                        val known = JSONObject(prefs.getString("heads", "{}") ?: "{}").optJSONObject(word)
                        val parent = previous?.optString("parent") ?: known?.optString("head")
                        if (parent.isNullOrBlank()) throw IllegalStateException("Для этого слова пока нет данных синхронизации. Нажмите кнопку синхронизации один раз.")
                        changes.put(word, JSONObject().put("opId", UUID.randomUUID().toString()).put("parent", parent).put("translation", translation ?: JSONObject.NULL).put("changedAt", System.currentTimeMillis()))
                    }
                    val next = JSONArray()
                    for (i in 0 until words.length()) {
                        val entry = words.getJSONObject(i)
                        if (entry.getString("word") != word) next.put(entry) else if (translation != null) next.put(JSONObject().put("word", word).put("translation", translation))
                    }
                    if (!prefs.edit().putString("words", next.toString()).putString("pendingWords", pending.toString()).putString("pendingWordChanges", changes.toString()).commit()) throw IllegalStateException("Не удалось сохранить изменение на телефоне.")
                    words = next
                    status.text = "Сохранено на телефоне. Для отправки на другие устройства нажмите синхронизацию."
                    renderWords(); nextCard()
                    dialog.dismiss()
                    if (wordScreen != null) android.widget.Toast.makeText(this, if (deleting) "Слово удалено" else "Перевод сохранён", android.widget.Toast.LENGTH_SHORT).show()
                } catch (error: Exception) {
                    status.text = error.message ?: "Не удалось сохранить изменение."
                    if (wordScreen != null) android.widget.Toast.makeText(this, status.text, android.widget.Toast.LENGTH_LONG).show()
                }
            }
            }
        }
        dialog.show()
    }

    private fun showDeleteWordOptions(word: String) {
        val lists = cachedCategories() ?: run { android.widget.Toast.makeText(this, "Не удалось прочитать списки.", android.widget.Toast.LENGTH_LONG).show(); return }
        val activeId = prefs.getString("activeCategory", null)
        val active = lists.find { it.id == activeId }
        if (activeId != null && active == null) { android.widget.Toast.makeText(this, "Список больше не найден.", android.widget.Toast.LENGTH_LONG).show(); return }
        fun delete(everywhere: Boolean): Boolean = try {
            if (!everywhere && (active == null || word !in active.words)) throw IllegalStateException("Слово уже отсутствует в списке.")
            val requested = if (everywhere) lists else lists.map { if (it.id == active!!.id) it.copy(words = it.words.filterNot { value -> value == word }) else it }
            LocalCategoryStore.save(prefs, lists, requested, if (everywhere) setOf(word) else emptySet())
            words = JSONArray(prefs.getString("words", "[]") ?: "[]")
            renderWords(); nextCard()
            android.widget.Toast.makeText(this, if (everywhere) "Слово удалено из словаря" else "Слово убрано из списка", android.widget.Toast.LENGTH_SHORT).show()
            true
        } catch (error: Exception) {
            android.widget.Toast.makeText(this, error.message ?: "Не удалось удалить слово.", android.widget.Toast.LENGTH_LONG).show()
            false
        }
        WordDeleteDialog(this, word, active?.name, ::configureWordDialog, { delete(false) }, { delete(true) }).show()
    }

    private fun uploadRevision(token: String, word: String, parent: String, translation: String?): String {
        val opId = UUID.randomUUID().toString()
        val data = JSONObject().put("schemaVersion", 1).put("word", word).put("opId", opId).put("parent", parent).put("translation", translation ?: JSONObject.NULL).put("changedAt", System.currentTimeMillis())
        uploadJson(token, "$revisionPrefix$word-$opId.json", data)
        return opId
    }

    private fun uploadJson(token: String, name: String, data: JSONObject) {
        val boundary = "entoru_${UUID.randomUUID().toString().replace("-", "")}"
        val metadata = JSONObject().put("name", name).put("parents", JSONArray().put("appDataFolder")).put("mimeType", "application/json")
        val body = "--$boundary\r\nContent-Type: application/json; charset=UTF-8\r\n\r\n$metadata\r\n--$boundary\r\nContent-Type: application/json; charset=UTF-8\r\n\r\n$data\r\n--$boundary--"
        val connection = URL("https://www.googleapis.com/upload/drive/v3/files?uploadType=multipart&fields=id,name").openConnection() as HttpURLConnection
        try {
            connection.requestMethod = "POST"
            connection.connectTimeout = 15000
            connection.readTimeout = 15000
            connection.doOutput = true
            connection.setRequestProperty("Authorization", "Bearer $token")
            connection.setRequestProperty("Content-Type", "multipart/related; boundary=$boundary")
            connection.outputStream.use { it.write(body.toByteArray(Charsets.UTF_8)) }
            val code = connection.responseCode
            if (code !in 200..299) throw IllegalStateException("Google Диск вернул HTTP $code. Изменение не подтверждено.")
        } finally {
            connection.disconnect()
        }
    }

    private fun nextCard() {
        activeWord = null
        var earliest = Long.MAX_VALUE
        var availableWords = 0
        val allowed = cachedCategories()?.find { it.id == prefs.getString("activeCategory", null) }?.words?.toSet()
        val now = System.currentTimeMillis()
        for (i in 0 until words.length()) {
            val item = words.getJSONObject(i)
            if (allowed != null && item.getString("word") !in allowed) continue
            availableWords++
            val due = prefs.getLong("due:${item.getString("word")}", 0L)
            if (reviewIsDue(due, now) && (activeWord == null || due < earliest)) {
                activeWord = item
                earliest = due
            } else if (activeWord == null && due < earliest) {
                earliest = due
            }
        }
        card.text = activeWord?.getString("word") ?: if (availableWords == 0) "В выбранном списке пока нет слов." else "На данный момент все слова повторены. Следующее повторение: ${DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.SHORT).format(Date(earliest))}."
        reveal.visibility = if (activeWord == null) android.view.View.GONE else android.view.View.VISIBLE
        remembered.visibility = android.view.View.GONE
        repeat.visibility = android.view.View.GONE
    }

    private fun showTranslation() {
        val item = activeWord ?: return
        card.text = "${item.getString("word")} — ${item.getString("translation")}"
        reveal.visibility = android.view.View.GONE
        remembered.visibility = android.view.View.VISIBLE
        repeat.visibility = android.view.View.VISIBLE
    }

    private fun answer(remembered: Boolean) {
        if (busy) { status.text = "Дождитесь окончания синхронизации."; return }
        val word = activeWord?.getString("word") ?: return
        val successes = prefs.getInt("successes:$word", 0)
        val due = ReviewSchedule.nextDue(System.currentTimeMillis(), successes, remembered)
        val nextSuccesses = ReviewSchedule.nextSuccesses(successes, remembered)
        prefs.edit().putLong("due:$word", due).putInt("successes:$word", nextSuccesses).putBoolean("progressDirty:$word", true).apply()
        status.text = "Результат сохранён на телефоне. Обновите словарь, чтобы сохранить прогресс на Диске."
        nextCard()
    }

    private fun get(url: String, token: String): String {
        val connection = URL(url).openConnection() as HttpURLConnection
        try {
            connection.requestMethod = "GET"
            connection.connectTimeout = 15000
            connection.readTimeout = 15000
            connection.setRequestProperty("Authorization", "Bearer $token")
            val code = connection.responseCode
            if (code !in 200..299) throw IllegalStateException("Google Диск вернул HTTP $code. Проверьте доступ и настройки API.")
            return connection.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
        } finally {
            connection.disconnect()
        }
    }

    private fun showError(message: String) {
        status.text = message
        button.isEnabled = true
        busy = false
        pendingChange = null
        pendingWordResolution = null
        pendingProgressResolution = null
        pendingWordAdditionResolution = null
        pendingCategoryAction = null
        pendingCategoryResolution = null
    }

    override fun onDestroy() {
        worker.shutdown()
        super.onDestroy()
    }
}

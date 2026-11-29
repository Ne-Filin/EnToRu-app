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
import java.text.DateFormat
import java.util.Date
import java.util.UUID
import java.util.Locale
import java.util.concurrent.Executors

open class MainActivity : Activity() {
    private val scope = "https://www.googleapis.com/auth/drive.appdata"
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
    private val vocabulary by lazy { VocabularyStore(prefs) }
    private val palette by lazy { AppPalettes.current(this) }
    private var pendingProgressResolution: ProgressResolution? = null
    private var pendingWordAdditionResolution: PendingWordResolution? = null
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
        intent.getStringExtra("showStudyForCategory")?.let { id -> prefs.edit().putString("activeCategory", id).apply() }
        words = try { vocabulary.readWords() } catch (_: Exception) { wordsLoadError = true; JSONArray() }
        renderWords()
        nextCard()
        savedAddWord = savedInstanceState?.getString("draftWord", "") ?: ""
        savedAddTranslation = savedInstanceState?.getString("draftTranslation", "") ?: ""
        if (intent.getBooleanExtra("openWordsScreen", false)) {
            @Suppress("DEPRECATION")
            run { window.statusBarColor = palette.canvas; window.navigationBarColor = palette.canvas; window.decorView.systemUiVisibility = View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR or View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR }
            val id = prefs.getString("activeCategory", null)
            val name = if (id == null) "Все слова" else cachedCategories()?.find { it.id == id }?.name ?: "Список недоступен"
            val fromTheory = intent.hasExtra("showStudyForCategory")
            wordScreen = WordListScreen(this, name, savedInstanceState?.getString("wordSearch", "") ?: "",
                { showAddWordDialog() }, ::showEditWordDialog, { showDeleteWordOptions(it.getString("word")) },
                if (id == null) null else ::showActiveCategoryActions,
                onStudy = if (fromTheory) ({ startActivity(Intent(this, StudyActivity::class.java).putExtra("newWordsOnly", true)) }) else null,
                onReview = if (fromTheory) ({ openReviewExercises(prefs, id, name, ::configureWordDialog) }) else null)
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

    private fun cachedCategories(): List<CategoryList>? = try { vocabulary.readCategories() } catch (_: Exception) { null }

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
            words = vocabulary.readWords()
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

    private fun wordDialogLabel(value: String, size: Float, color: Int = palette.title) = TextView(this).apply {
        text = value
        textSize = size
        setTextColor(color)
    }

    private fun wordDialogButton(value: String, fill: Int, color: Int, outline: Int? = null) =
        wordDialogLabel(value, 15f, color).apply {
            gravity = Gravity.CENTER
            typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
            background = rounded(fill, outline)
            minHeight = dp(48)
            setPadding(dp(12), dp(6), dp(12), dp(6))
            isClickable = true
            isFocusable = true
        }

    private fun showAddWordDialog() {
        if (wordsLoadError) {
            android.widget.Toast.makeText(this, "Не удалось прочитать слова. Сначала синхронизируйте данные.", android.widget.Toast.LENGTH_LONG).show()
            if (this is AddWordActivity) finish()
            return
        }
        if (busy) { status.text = "Дождитесь окончания синхронизации."; return }
        val ink = palette.title; val muted = palette.detail; val teal = palette.accent; val border = palette.border
        val form = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(20), dp(20), dp(20), dp(20)) }
        val category = cachedCategories()?.find { it.id == prefs.getString("activeCategory", null) }
        form.addView(wordDialogLabel("Добавить слово", 25f).apply { typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL) })
        form.addView(wordDialogLabel("Список: ${category?.name ?: "Все слова"}", 13f, muted).apply { setPadding(0, dp(4), 0, dp(14)) })
        form.addView(wordDialogLabel("Слово на английском", 14f, ink))
        val word = EditText(this).apply { hint = "Например, book"; textSize = 16f; setTextColor(ink); setHintTextColor(muted); isSingleLine = true; filters = arrayOf(android.text.InputFilter.LengthFilter(100)); background = rounded(palette.surface, border); setPadding(dp(12), dp(8), dp(12), dp(8)); setText(savedAddWord) }
        addWordInput = word
        form.addView(word, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(52)).apply { topMargin = dp(6) })
        val lookup = if (palette.isLime) {
            wordDialogButton("Найти перевод", palette.secondary, palette.secondaryInk)
        } else wordDialogButton("Найти перевод", palette.softAccent, teal)
        form.addView(lookup, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(48)).apply { topMargin = dp(8) })
        val explanation = wordDialogLabel("Выберите перевод или введите его самостоятельно.", 13f, muted).apply { setPadding(0, dp(10), 0, dp(8)) }
        form.addView(explanation)
        val alternatives = Spinner(this).apply { visibility = View.GONE }
        form.addView(alternatives, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT))
        form.addView(wordDialogLabel("Перевод", 14f))
        val translation = EditText(this).apply { hint = "Например, книга"; textSize = 16f; setTextColor(ink); setHintTextColor(muted); isSingleLine = true; filters = arrayOf(android.text.InputFilter.LengthFilter(200)); background = rounded(palette.surface, border); setPadding(dp(12), dp(8), dp(12), dp(8)); setText(savedAddTranslation) }
        addTranslationInput = translation
        form.addView(translation, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(52)).apply { topMargin = dp(6) })
        val actions = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        val cancel = wordDialogButton("Отмена", palette.surface, ink, border)
        val add = wordDialogButton("Добавить", palette.primary, palette.primaryInk)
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
                try {
                    words = vocabulary.add(value, translated, prefs.getString("activeCategory", null)).words
                } catch (error: Exception) {
                    explanation.text = error.message ?: "Не удалось сохранить слово."
                    return@setOnClickListener
                }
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
        val snapshot = vocabulary.snapshot()
        val hadLocalWords = words.length() > 0
        val progressChoice = pendingProgressResolution
        val wordChoice = pendingWordAdditionResolution
        val categoryChoice = pendingCategoryResolution
        worker.execute {
            val synced = try {
                val drive = GoogleDriveFiles(token)
                VocabularySync(prefs, drive::matching).sync(snapshot, hadLocalWords, wordChoice, categoryChoice, progressChoice)
            } catch (error: Exception) {
                runOnUiThread {
                    if (!isFinishing && !isDestroyed) {
                        handleSyncError(error, snapshot.categoryDraft != null || snapshot.wordChanges != "{}")
                    }
                }
                return@execute
            }
            runOnUiThread {
                if (isFinishing || isDestroyed) return@runOnUiThread
                try {
                    vocabulary.applySync(snapshot, synced)
                } catch (error: Exception) {
                    showError(error.message ?: "Не удалось сохранить результаты синхронизации.")
                    return@runOnUiThread
                }
                words = synced.words
                status.text = "Слова и прогресс синхронизированы. Слов: ${words.length()}."
                endSync()
                renderWords()
                nextCard()
            }
        }
    }

    private fun handleSyncError(error: Exception, mayHaveSentChanges: Boolean) {
        endSync(clearChoices = error !is PendingCategoryConflict)
        when (error) {
            is PendingCategoryMissing -> showMissingCategory(error)
            is CategoryConflict -> {
                status.text = "Найден конфликт списков. Выберите вариант."
                showCategoryConflict(error)
            }
            is PendingWordConflict -> {
                status.text = "Слово уже есть на Диске с другим переводом. Выберите нужный вариант."
                showPendingWordConflict(error)
            }
            is PendingCategoryConflict -> {
                status.text = "Найден конфликт списков. Данные сохранены; выберите вариант."
                showPendingCategoryConflict(error)
            }
            is ProgressConflict -> {
                status.text = "Найден конфликт прогресса. Данные сохранены, выберите нужный вариант."
                showProgressConflict(error)
            }
            else -> {
                val message = if (error is IllegalStateException) error.message ?: "Ошибка чтения."
                    else "Не удалось прочитать запись. Проверьте интернет и попробуйте ещё раз."
                val retry = if (mayHaveSentChanges) {
                    " Часть изменений могла быть отправлена; сначала синхронизируйте и проверьте словарь."
                } else ""
                status.text = message + retry
            }
        }
    }

    private fun showMissingCategory(missing: PendingCategoryMissing) {
        status.text = "Список, в который добавлены слова, удалён на другом устройстве."
        AlertDialog.Builder(this)
            .setTitle("Список удалён")
            .setMessage("Слова ${missing.words.joinToString()} можно оставить в общем словаре. Убрать ожидающую привязку к удалённому списку?")
            .setNegativeButton("Позже", null)
            .setPositiveButton("Оставить слова") { _, _ ->
                try {
                    val saved = JSONObject(prefs.getString("pendingCategoryMembers", "{}") ?: "{}")
                    saved.remove(missing.id)
                    prefs.edit().putString("pendingCategoryMembers", saved.toString()).remove("activeCategory").apply()
                    status.text = "Изменение сохранено. Нажмите синхронизацию."
                } catch (_: Exception) {
                    status.text = "Не удалось обновить локальные данные. Слова сохранены."
                }
            }.show()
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
            actions.addView(Button(this).apply { text = "Изменить"; setOnClickListener { showEditWordDialog(item) } })
            actions.addView(Button(this).apply { text = "Удалить"; setOnClickListener { showDeleteWordOptions(item.getString("word")) } })
            row.addView(actions)
            wordRows.addView(row)
        }
        wordList.text = if (count == 0) "В этом списке пока нет слов." else "Слова ($count):"
    }

    private fun showEditWordDialog(item: JSONObject) {
        if (busy) return
        val word = item.getString("word")
        val oldTranslation = item.getString("translation")
        val ink = palette.title
        val muted = palette.detail
        val teal = palette.accent
        val border = palette.border
        val form = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(20), dp(20), dp(20))
            background = rounded(palette.surface, radius = 18)
        }
        form.addView(wordDialogLabel("Изменить слово", 25f).apply { typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL) })
        form.addView(wordDialogLabel(word, 19f, teal).apply {
            typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
            setPadding(0, dp(10), 0, dp(12))
        })
        val field = EditText(this).apply {
            setText(oldTranslation)
            textSize = 16f
            setTextColor(ink)
            isSingleLine = true
            filters = arrayOf(android.text.InputFilter.LengthFilter(200))
            background = rounded(palette.surface, border)
            setPadding(dp(12), dp(8), dp(12), dp(8))
            setSelection(text.length)
        }
        form.addView(wordDialogLabel("Перевод", 14f))
        form.addView(field, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(52)).apply { topMargin = dp(6) })
        form.addView(wordDialogLabel("Изменение сохранится на телефоне и отправится на Google Диск при синхронизации.", 13f, muted)
            .apply { setPadding(0, dp(14), 0, 0) })
        val actions = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        val cancel = wordDialogButton("Отмена", palette.surface, ink, border)
        val confirm = wordDialogButton("Сохранить", palette.primary, palette.primaryInk)
        actions.addView(cancel, LinearLayout.LayoutParams(0, dp(50), 1f))
        actions.addView(confirm, LinearLayout.LayoutParams(0, dp(50), 1f).apply { leftMargin = dp(10) })
        form.addView(actions, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(50)).apply { topMargin = dp(20) })
        val dialog = AlertDialog.Builder(this).setView(ScrollView(this).apply { isFillViewport = false; addView(form) }).create()
        configureWordDialog(dialog)
        cancel.setOnClickListener { dialog.dismiss() }
        dialog.setOnShowListener {
            confirm.setOnClickListener {
                val translation = field.text.toString().trim()
                if (translation.isBlank()) {
                    field.error = "Введите перевод."
                    return@setOnClickListener
                }
                if (translation == oldTranslation) {
                    dialog.dismiss()
                    return@setOnClickListener
                }
                try {
                    words = vocabulary.updateTranslation(word, translation)
                    status.text = "Сохранено на телефоне. Для отправки на другие устройства нажмите синхронизацию."
                    renderWords()
                    nextCard()
                    dialog.dismiss()
                    if (wordScreen != null) android.widget.Toast.makeText(this, "Перевод сохранён", android.widget.Toast.LENGTH_SHORT).show()
                } catch (error: Exception) {
                    status.text = error.message ?: "Не удалось сохранить изменение."
                    if (wordScreen != null) android.widget.Toast.makeText(this, status.text, android.widget.Toast.LENGTH_LONG).show()
                }
            }
        }
        dialog.show()
    }

    private fun showDeleteWordOptions(word: String) {
        if (busy) return
        val lists = cachedCategories() ?: run { android.widget.Toast.makeText(this, "Не удалось прочитать списки.", android.widget.Toast.LENGTH_LONG).show(); return }
        val activeId = prefs.getString("activeCategory", null)
        val active = lists.find { it.id == activeId }
        if (activeId != null && active == null) { android.widget.Toast.makeText(this, "Список больше не найден.", android.widget.Toast.LENGTH_LONG).show(); return }
        fun delete(everywhere: Boolean): Boolean = try {
            if (!everywhere && (active == null || word !in active.words)) throw IllegalStateException("Слово уже отсутствует в списке.")
            val requested = if (everywhere) lists else lists.map { if (it.id == active!!.id) it.copy(words = it.words.filterNot { value -> value == word }) else it }
            LocalCategoryStore.save(prefs, lists, requested, if (everywhere) setOf(word) else emptySet())
            words = vocabulary.readWords()
            renderWords(); nextCard()
            android.widget.Toast.makeText(this, if (everywhere) "Слово удалено из словаря" else "Слово убрано из списка", android.widget.Toast.LENGTH_SHORT).show()
            true
        } catch (error: Exception) {
            android.widget.Toast.makeText(this, error.message ?: "Не удалось удалить слово.", android.widget.Toast.LENGTH_LONG).show()
            false
        }
        WordDeleteDialog(this, word, active?.name, ::configureWordDialog, { delete(false) }, { delete(true) }).show()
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

    private fun showError(message: String) {
        status.text = message
        endSync()
    }

    private fun endSync(clearChoices: Boolean = true) {
        busy = false
        button.isEnabled = true
        if (clearChoices) {
            pendingProgressResolution = null
            pendingWordAdditionResolution = null
            pendingCategoryResolution = null
        }
    }

    override fun onDestroy() {
        worker.shutdown()
        super.onDestroy()
    }
}

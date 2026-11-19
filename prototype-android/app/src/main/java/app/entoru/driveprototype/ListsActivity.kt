package app.entoru.driveprototype

import android.app.Activity
import android.app.AlertDialog
import android.content.Intent
import android.graphics.Color
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.ColorDrawable
import android.os.Bundle
import android.text.Editable
import android.text.InputType
import android.text.TextWatcher
import android.view.Gravity
import android.view.View
import android.view.inputmethod.EditorInfo
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import org.json.JSONArray
import org.json.JSONObject
import java.util.Locale
import java.util.UUID

/** Overview of the user's word lists; the previous dictionary and study screens hold the actions. */
class ListsActivity : Activity() {
    private val prefs by lazy { getSharedPreferences("entoru_prototype", MODE_PRIVATE) }
    private lateinit var content: FrameLayout
    private lateinit var navigation: LinearLayout
    private var selectedPage = 1
    private var searchQuery = ""
    private val selectedIds = linkedSetOf<String>()
    private var listScrollY = 0
    private val selectionBindings = mutableListOf<() -> Unit>()
    private var refreshSelection: (() -> Unit)? = null

    private val teal = Color.rgb(79, 115, 115)
    private val tealProgress = Color.rgb(94, 135, 134)
    private val ink = Color.rgb(20, 29, 46)
    private val muted = Color.rgb(105, 116, 134)
    private val accent = Color.rgb(233, 116, 52)
    private val white = Color.WHITE
    private val lightGray = Color.rgb(242, 243, 245)
    private val border = Color.rgb(223, 226, 232)
    private val pages = listOf("Главная", "Слова", "Упражнения", "Книги", "Чат")
    private val pageIcons = listOf(R.drawable.ic_nav_home, R.drawable.ic_nav_words, R.drawable.ic_nav_exercise, R.drawable.ic_nav_books, R.drawable.ic_nav_chat)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        selectedPage = savedInstanceState?.getInt("page", 1)?.coerceIn(0, pages.lastIndex) ?: 1
        searchQuery = savedInstanceState?.getString("listSearch", "") ?: ""
        selectedIds.addAll(savedInstanceState?.getStringArrayList("selectedLists") ?: emptyList())
        listScrollY = savedInstanceState?.getInt("listScrollY", 0) ?: 0
        @Suppress("DEPRECATION")
        run {
            window.statusBarColor = white
            window.navigationBarColor = white
            window.decorView.systemUiVisibility = View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR or View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR
        }
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(white)
            fitsSystemWindows = true
        }
        content = FrameLayout(this)
        navigation = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; setBackgroundColor(white) }
        val navHost = FrameLayout(this).apply { setBackgroundColor(white) }
        val separator = View(this).apply { setBackgroundColor(Color.rgb(237, 239, 242)) }
        navHost.addView(navigation, FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT, Gravity.TOP or Gravity.CENTER_HORIZONTAL))
        navHost.addView(separator, FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, dp(1), Gravity.TOP or Gravity.CENTER_HORIZONTAL))
        navHost.addOnLayoutChangeListener { _, left, _, right, _, _, _, _, _ ->
            val width = minOf(dp(600), right - left)
            for (child in listOf(navigation, separator)) if (child.layoutParams.width != width) child.layoutParams = (child.layoutParams as FrameLayout.LayoutParams).apply { this.width = width }
        }
        root.addView(content, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f))
        root.addView(navHost, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(88)))
        setContentView(root)
        if (android.os.Build.VERSION.SDK_INT >= 33) {
            onBackInvokedDispatcher.registerOnBackInvokedCallback(android.window.OnBackInvokedDispatcher.PRIORITY_DEFAULT) {
                if (selectedIds.isNotEmpty()) clearSelection() else finish()
            }
        }
        render()
    }

    override fun onResume() { super.onResume(); if (::content.isInitialized) render() }
    override fun onSaveInstanceState(outState: Bundle) {
        outState.putInt("page", selectedPage)
        outState.putString("listSearch", searchQuery)
        outState.putStringArrayList("selectedLists", ArrayList(selectedIds))
        outState.putInt("listScrollY", listScrollY)
        super.onSaveInstanceState(outState)
    }

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density + .5f).toInt()
    private fun rounded(color: Int, radius: Int, outline: Int? = null): GradientDrawable = GradientDrawable().apply {
        setColor(color)
        cornerRadius = dp(radius).toFloat()
        if (outline != null) setStroke(dp(1), outline)
    }
    private fun label(value: String, size: Float, color: Int = ink, bold: Boolean = false): TextView = TextView(this).apply {
        text = value
        textSize = size
        setTextColor(color)
        includeFontPadding = true
        if (bold) typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
    }
    private fun mono(value: String, size: Float, color: Int = muted, bold: Boolean = false): TextView = label(value, size, color).apply {
        typeface = Typeface.create("monospace", if (bold) Typeface.BOLD else Typeface.NORMAL)
    }
    private fun icon(resource: Int, color: Int): ImageView = ImageView(this).apply {
        setImageResource(resource)
        setColorFilter(color)
        scaleType = ImageView.ScaleType.FIT_CENTER
        importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
    }
    private fun horizontal(): LinearLayout = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
    private fun vertical(): LinearLayout = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
    private fun clickTarget(description: String, backgroundColor: Int, symbol: Int, symbolColor: Int, action: () -> Unit): FrameLayout {
        return FrameLayout(this).apply {
            contentDescription = description
            isClickable = true
            isFocusable = true
            setOnClickListener { action() }
            val badge = FrameLayout(this@ListsActivity).apply { background = rounded(backgroundColor, 12) }
            badge.addView(icon(symbol, symbolColor), FrameLayout.LayoutParams(dp(19), dp(19), Gravity.CENTER))
            addView(badge, FrameLayout.LayoutParams(dp(36), dp(36), Gravity.CENTER))
        }
    }
    private fun textTarget(value: String, description: String, color: Int, action: () -> Unit): FrameLayout = FrameLayout(this).apply {
        contentDescription = description; isClickable = true; isFocusable = true; setOnClickListener { action() }
        val face = label(value, if (value == "⋮") 24f else 22f, color, true).apply { gravity = Gravity.CENTER; background = rounded(lightGray, 12); importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO }
        addView(face, FrameLayout.LayoutParams(dp(36), dp(36), Gravity.CENTER))
    }
    private fun toggleSelection(id: String) { if (!selectedIds.add(id)) selectedIds.remove(id); refreshSelection?.invoke() }
    private fun clearSelection() { selectedIds.clear(); refreshSelection?.invoke() }

    @Deprecated("Use back to leave selection mode before exiting")
    override fun onBackPressed() {
        if (selectedIds.isNotEmpty()) clearSelection() else super.onBackPressed()
    }

    private fun configureCategoryDialog(dialog: AlertDialog) {
        dialog.create()
        dialog.window?.apply {
            setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT)); addFlags(android.view.WindowManager.LayoutParams.FLAG_DIM_BEHIND)
            setDimAmount(.32f); setGravity(Gravity.CENTER)
            setLayout(minOf(dp(440), resources.displayMetrics.widthPixels - dp(32)), android.view.WindowManager.LayoutParams.WRAP_CONTENT)
        }
    }

    private fun readCategories() = CategoryCodec.decode(JSONArray(prefs.getString("categoriesLists", "[]") ?: "[]"))
    private fun saveLists(expected: List<CategoryList>, requested: List<CategoryList>, removedWords: Set<String> = emptySet()) {
        try {
            LocalCategoryStore.save(prefs, expected, requested, removedWords)
            selectedIds.retainAll(requested.map { it.id }.toSet())
            render()
            android.widget.Toast.makeText(this, "Изменения сохранены на телефоне", android.widget.Toast.LENGTH_SHORT).show()
        } catch (error: Exception) { android.widget.Toast.makeText(this, error.message ?: "Не удалось сохранить изменения.", android.widget.Toast.LENGTH_LONG).show() }
    }
    private fun showSingleCategoryActions(id: String) {
        try {
            val lists = readCategories()
            val category = lists.find { it.id == id } ?: throw IllegalStateException("Список больше не найден.")
            val array = JSONArray(prefs.getString("words", "[]") ?: "[]")
            val entries = (0 until array.length()).map { array.getJSONObject(it) }
            CategoryDialogs(this, category, lists, entries, ::configureCategoryDialog,
                onRename = { name -> saveLists(lists, lists.map { if (it.id == id) it.copy(name = name) else it }) },
                onMembers = { members -> saveLists(lists, lists.map { if (it.id == id) it.copy(words = members) else it }) },
                onTransfer = { target -> saveLists(lists, lists.map { if (it.id == target.id) it.copy(words = (it.words + category.words).distinct()) else it }) },
                onDelete = { deleteWords -> saveLists(lists, lists.filter { it.id != id }, if (deleteWords) category.words.toSet() else emptySet()) }
            ).showMenu()
        } catch (error: Exception) { android.widget.Toast.makeText(this, error.message ?: "Не удалось открыть список.", android.widget.Toast.LENGTH_LONG).show() }
    }
    private fun showSelectionActions() {
        try {
            val lists = readCategories()
            val selected = lists.filter { it.id in selectedIds }
            if (selected.size != selectedIds.size || selected.isEmpty()) throw IllegalStateException("Выбор изменился. Выберите списки ещё раз.")
            if (selected.size == 1) { showSingleCategoryActions(selected.single().id); return }
            MultiListDialogs(this, selected, ::configureCategoryDialog,
                onDelete = { deleteWords ->
                    val removed = if (deleteWords) selected.flatMap { it.words }.toSet() else emptySet()
                    saveLists(lists, lists.filterNot { it.id in selectedIds }, removed)
                },
                onMerge = { target ->
                    val merged = (target.words + selected.flatMap { it.words }).distinct()
                    saveLists(lists, lists.map { if (it.id == target.id) it.copy(words = merged) else it })
                }
            ).show()
        } catch (error: Exception) { android.widget.Toast.makeText(this, error.message ?: "Не удалось открыть выбранные списки.", android.widget.Toast.LENGTH_LONG).show() }
    }

    private fun render() {
        refreshSelection = null
        selectionBindings.clear()
        content.removeAllViews()
        if (selectedPage == 1) renderLists() else renderPlaceholder()
        renderNavigation()
    }
    private fun renderNavigation() {
        navigation.removeAllViews()
        pages.forEachIndexed { index, name ->
            val active = selectedPage == index
            val item = vertical().apply {
                gravity = Gravity.CENTER
                contentDescription = "$name${if (active) ", выбранный раздел" else ""}"
                isClickable = true
                isFocusable = true
                setOnClickListener { selectedIds.clear(); listScrollY = 0; selectedPage = index; render() }
            }
            val image = icon(pageIcons[index], if (active) accent else muted)
            item.addView(image, LinearLayout.LayoutParams(dp(22), dp(22)).apply { gravity = Gravity.CENTER_HORIZONTAL })
            item.addView(label(name, 10f, if (active) accent else muted, active).apply {
                gravity = Gravity.CENTER
                maxLines = 2
                importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
            }, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(32)).apply { topMargin = dp(8) })
            navigation.addView(item, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.MATCH_PARENT, 1f))
        }
    }
    private fun renderPlaceholder() {
        val column = vertical().apply { setPadding(dp(20), dp(28), dp(20), dp(20)) }
        column.addView(label(pages[selectedPage], 28f).apply { typeface = Typeface.create("serif", Typeface.NORMAL) })
        column.addView(label("Этот раздел пока в разработке.", 15f, muted).apply { setPadding(0, dp(16), 0, 0) })
        content.addView(column)
    }

    private fun renderLists() {
        val categories = try { CategoryCodec.decode(JSONArray(prefs.getString("categoriesLists", "[]") ?: "[]")) } catch (_: Exception) { null }
        if (categories != null) selectedIds.retainAll(categories.map { it.id }.toSet())
        val screen = vertical()
        val heading = vertical().apply { setPadding(dp(16), dp(16), dp(16), dp(12)) }
        val headingRow = horizontal()
        val cancelSelection = textTarget("×", "Отменить выбор", ink) { clearSelection() }
        headingRow.addView(cancelSelection, LinearLayout.LayoutParams(dp(44), dp(48)))
        val title = label("Мои списки", 27f).apply { typeface = Typeface.create("serif", Typeface.NORMAL) }
        headingRow.addView(title, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
        val settings = clickTarget("Настройки и синхронизация", lightGray, R.drawable.ic_ui_settings, ink) { showSettingsMenu() }
        val selectionMenu = textTarget("⋮", "Действия с выбранными списками", ink) { showSelectionActions() }
        headingRow.addView(settings, LinearLayout.LayoutParams(dp(48), dp(48)))
        headingRow.addView(selectionMenu, LinearLayout.LayoutParams(dp(48), dp(48)))
        heading.addView(headingRow)
        val allWords = try {
            val array = JSONArray(prefs.getString("words", "[]") ?: "[]")
            (0 until array.length()).map { array.getJSONObject(it).getString("word") }.toSet()
        } catch (_: Exception) { null }
        val summary = if (categories == null || allWords == null) "Списки недоступны" else "${listCount(categories.size)}  ·  ${wordCount(allWords.size)}"
        val summaryText = mono(summary, 11f).apply { maxLines = 1; ellipsize = android.text.TextUtils.TruncateAt.END }
        heading.addView(summaryText)
        screen.addView(centeredContent(heading))

        val column = vertical().apply { setPadding(dp(16), 0, dp(16), dp(24)) }
        val cardArea = vertical()
        val searchFrame = FrameLayout(this).apply {
            background = rounded(white, 12, border)
            setPadding(dp(12), 0, dp(12), 0)
        }
        val searchLine = horizontal()
        searchLine.addView(icon(R.drawable.ic_ui_search, muted), LinearLayout.LayoutParams(dp(18), dp(18)))
        val search = EditText(this).apply {
            hint = "Найти список по названию"
            setHintTextColor(muted)
            setTextColor(ink)
            textSize = 13f
            typeface = Typeface.create("monospace", Typeface.NORMAL)
            isSingleLine = true
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_CAP_SENTENCES
            imeOptions = EditorInfo.IME_ACTION_SEARCH
            background = null
            setPadding(0, 0, 0, 0)
            setText(searchQuery)
            contentDescription = "Поиск списка по названию"
        }
        searchLine.addView(search, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.MATCH_PARENT, 1f).apply { leftMargin = dp(8) })
        searchFrame.addView(searchLine, FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT))
        column.addView(searchFrame, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(46)))

        val create = outlinedAction("Создать новый список", R.drawable.ic_ui_add) {
            if (categories != null) createList(categories) else showDataError()
        }
        column.addView(create, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(48)).apply { topMargin = dp(8) })
        column.addView(cardArea)

        refreshSelection = {
            val selecting = selectedIds.isNotEmpty()
            cancelSelection.visibility = if (selecting) View.VISIBLE else View.GONE
            settings.visibility = if (selecting) View.GONE else View.VISIBLE
            selectionMenu.visibility = if (selecting) View.VISIBLE else View.GONE
            title.text = if (selecting) "Выбрано: ${selectedIds.size}" else "Мои списки"
            title.textSize = if (selecting) 21f else 27f
            summaryText.text = if (selecting) "Нажмите на список, чтобы изменить выбор" else summary
            create.isEnabled = !selecting
            create.alpha = if (selecting) .45f else 1f
            selectionBindings.forEach { it() }
        }

        fun updateCards() {
            selectionBindings.clear()
            cardArea.removeAllViews()
            if (categories == null || allWords == null) {
                cardArea.addView(label("Не удалось прочитать списки. Откройте словарь и синхронизируйте данные.", 14f, muted).apply { setPadding(0, dp(18), 0, 0) })
                cardArea.addView(outlinedAction("Открыть словарь", null) { openDictionary() }, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(48)).apply { topMargin = dp(8) })
                return
            }
            val query = searchQuery.trim()
            var displayed = 0
            categories.filter { it.name.contains(query, ignoreCase = true) }.forEach { category ->
                addListCard(cardArea, category.name, category.id, category.words.filter { it in allWords }.toSet())
                displayed++
            }
            if (allWords.isNotEmpty() && "Все слова".contains(query, ignoreCase = true)) {
                addListCard(cardArea, "Все слова", null, allWords)
                displayed++
            }
            if (displayed == 0) {
                val message = if (query.isNotEmpty()) "Списки по запросу не найдены." else "Пока нет списков и слов. Создайте список или добавьте слово."
                cardArea.addView(label(message, 14f, muted).apply { setPadding(0, dp(20), 0, dp(12)) })
                if (query.isEmpty()) cardArea.addView(outlinedAction("Добавить слово", R.drawable.ic_ui_add) { selectList(null); openAddWord() }, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(48)))
            }
            refreshSelection?.invoke()
        }
        search.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) = Unit
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) { searchQuery = s?.toString() ?: ""; updateCards() }
            override fun afterTextChanged(s: Editable?) = Unit
        })
        updateCards()
        refreshSelection?.invoke()
        val scroll = ScrollView(this).apply {
            isFillViewport = true
            isVerticalScrollBarEnabled = true
            scrollBarStyle = View.SCROLLBARS_INSIDE_OVERLAY
            addView(centeredContent(column))
            setOnScrollChangeListener { _, _, y, _, _ -> listScrollY = y }
        }
        val restoredY = listScrollY
        scroll.post { scroll.scrollTo(0, restoredY) }
        screen.addView(scroll, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f))
        content.addView(screen, FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT))
    }

    private fun centeredContent(child: View): FrameLayout = FrameLayout(this).apply {
        addView(child, FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.WRAP_CONTENT, Gravity.TOP or Gravity.CENTER_HORIZONTAL))
        addOnLayoutChangeListener { _, left, _, right, _, _, _, _, _ ->
            val width = minOf(dp(600), right - left)
            if (child.layoutParams.width != width) child.layoutParams = (child.layoutParams as FrameLayout.LayoutParams).apply { this.width = width }
        }
    }

    private fun addListCard(parent: LinearLayout, name: String, id: String?, wordSet: Set<String>) {
        val progress = listProgress(wordSet) { prefs.getInt("successes:$it", 0) > 0 }
        val click = {
            if (selectedIds.isNotEmpty()) { if (id != null) toggleSelection(id) else android.widget.Toast.makeText(this, "Общий словарь нельзя выбрать как список.", android.widget.Toast.LENGTH_SHORT).show() }
            else { selectList(id); openWordList() }
        }
        val hold = { if (id != null) { toggleSelection(id); true } else false }
        val frame = FrameLayout(this).apply {
            background = rounded(white, 12, border)
            setPadding(dp(12), dp(12), dp(12), dp(6))
            elevation = dp(1).toFloat()
            isClickable = true
            setOnClickListener { click() }
            setOnLongClickListener { hold() }
        }
        val card = vertical()
        val titleRow = horizontal()
        val title = vertical().apply {
            contentDescription = "Открыть список $name, ${wordCount(progress.total)}"
            isClickable = true; isFocusable = true
            setOnClickListener { click() }
            setOnLongClickListener { hold() }
        }
        title.addView(mono(name, 13f, ink, true).apply { maxLines = 2 })
        title.addView(mono(wordCount(progress.total), 11f).apply { setPadding(0, dp(3), 0, 0) })
        titleRow.addView(title, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
        val categoryIcon = categoryIcon(name)
        if (id == null) {
            val badge = FrameLayout(this).apply { background = rounded(lightGray, 12) }
            badge.addView(icon(categoryIcon, teal), FrameLayout.LayoutParams(dp(18), dp(18), Gravity.CENTER))
            titleRow.addView(badge, LinearLayout.LayoutParams(dp(36), dp(36)))
        } else {
            titleRow.addView(clickTarget("Открыть список $name", lightGray, categoryIcon, teal) { click() }.apply { setOnLongClickListener { hold() } }, LinearLayout.LayoutParams(dp(44), dp(44)))
            val menu = textTarget("⋮", "Управление списком $name", ink) { if (selectedIds.isEmpty()) showSingleCategoryActions(id) else toggleSelection(id) }.apply { setOnLongClickListener { hold() } }
            titleRow.addView(menu, LinearLayout.LayoutParams(dp(44), dp(44)))
            val marker = menu.getChildAt(0) as TextView
            selectionBindings.add {
                val selecting = selectedIds.isNotEmpty()
                val selected = id in selectedIds
                frame.background = rounded(if (selected) Color.rgb(235, 243, 242) else white, 12, if (selected) teal else border)
                marker.text = if (selecting) if (selected) "✓" else "○" else "⋮"
                marker.textSize = if (selecting) 22f else 24f
                marker.setTextColor(if (selecting) teal else ink)
                menu.contentDescription = if (selecting) if (selected) "Выбран список $name" else "Выбрать список $name" else "Управление списком $name"
            }
        }
        card.addView(titleRow)

        val counts = horizontal().apply { setPadding(0, dp(10), 0, dp(3)) }
        counts.addView(mono("Прогресс", 11f), LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
        counts.addView(mono("${progress.remembered} из ${progress.total} · ${progress.percentage}%", 11f))
        card.addView(counts)
        val bar = ProgressTrack(progress.percentage).apply {
            contentDescription = "Прогресс списка $name: ${progress.remembered} из ${progress.total}, ${progress.percentage} процентов"
        }
        card.addView(bar, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(7)))

        val actions = horizontal()
        actions.addView(cardAction("Учить", R.drawable.ic_ui_learn, white, teal, null) { if (selectedIds.isNotEmpty()) click() else { selectList(id); startActivity(Intent(this, StudyActivity::class.java)) } }.apply { setOnLongClickListener { hold() } }, LinearLayout.LayoutParams(0, dp(48), 1f))
        actions.addView(cardAction("Повторить", R.drawable.ic_ui_repeat, ink, white, border) { if (selectedIds.isNotEmpty()) click() else showReviewExercises(id, name) }.apply { setOnLongClickListener { hold() } }, LinearLayout.LayoutParams(0, dp(48), 1f).apply { leftMargin = dp(8) })
        actions.addView(clickTarget("Добавить слово в список $name", lightGray, R.drawable.ic_ui_add, ink) { if (selectedIds.isNotEmpty()) click() else { selectList(id); openAddWord() } }.apply { setOnLongClickListener { hold() } }, LinearLayout.LayoutParams(dp(44), dp(48)).apply { leftMargin = dp(5) })
        card.addView(actions, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(48)).apply { topMargin = dp(8) })
        frame.addView(card)
        parent.addView(frame, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { topMargin = dp(14) })
    }

    private fun categoryIcon(name: String): Int {
        val text = name.lowercase(Locale.ROOT)
        return when {
            listOf("путешеств", "travel", "поезд", "отпуск").any(text::contains) -> R.drawable.ic_category_plane
            listOf("книг", "литератур", "book", "чтен").any(text::contains) -> R.drawable.ic_nav_books
            listOf("повседнев", "ежеднев", "быт", "daily").any(text::contains) -> R.drawable.ic_category_coffee
            listOf("работ", "офис", "work").any(text::contains) -> R.drawable.ic_category_work
            else -> R.drawable.ic_category_folder
        }
    }
    private inner class ProgressTrack(private val percentage: Int) : View(this@ListsActivity) {
        private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        override fun onDraw(canvas: Canvas) {
            super.onDraw(canvas)
            val radius = height / 2f
            paint.color = lightGray
            canvas.drawRoundRect(0f, 0f, width.toFloat(), height.toFloat(), radius, radius, paint)
            if (percentage > 0) {
                paint.color = tealProgress
                val filled = (width * percentage / 100f).coerceIn(0f, width.toFloat())
                canvas.drawRoundRect(0f, 0f, filled, height.toFloat(), radius, radius, paint)
            }
        }
    }
    private fun cardAction(text: String, resource: Int, textColor: Int, bg: Int, outline: Int?, onClick: () -> Unit): FrameLayout {
        val target = FrameLayout(this).apply { contentDescription = text; isClickable = true; isFocusable = true; setOnClickListener { onClick() } }
        val face = horizontal().apply { gravity = Gravity.CENTER; background = rounded(bg, 12, outline); importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO }
        face.addView(icon(resource, textColor), LinearLayout.LayoutParams(dp(14), dp(14)))
        face.addView(label(text, 11f, textColor, true), LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { leftMargin = dp(5) })
        target.addView(face, FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, dp(32), Gravity.CENTER))
        return target
    }
    private fun outlinedAction(text: String, resource: Int?, onClick: () -> Unit): FrameLayout {
        val target = FrameLayout(this).apply { contentDescription = text; isClickable = true; isFocusable = true; setOnClickListener { onClick() } }
        val face = horizontal().apply { gravity = Gravity.CENTER; background = rounded(white, 12, border); importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO }
        if (resource != null) face.addView(icon(resource, teal), LinearLayout.LayoutParams(dp(17), dp(17)))
        face.addView(label(text, 13f, teal, true), LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { if (resource != null) leftMargin = dp(7) })
        target.addView(face, FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, dp(40), Gravity.CENTER))
        return target
    }
    private fun showSettingsMenu() {
        val actions = arrayOf("Синхронизировать", "Открыть словарь", "Настройки")
        AlertDialog.Builder(this).setTitle("EnToRu").setItems(actions) { _, index ->
            when (index) {
                0 -> openDictionary(sync = true)
                1 -> openDictionary()
                2 -> AlertDialog.Builder(this).setTitle("Настройки").setMessage("Этот раздел пока в разработке.").setPositiveButton("Понятно", null).show()
            }
        }.setNegativeButton("Закрыть", null).show()
    }
    private fun showDataError() { AlertDialog.Builder(this).setMessage("Не удалось прочитать списки. Откройте словарь и синхронизируйте данные.").setPositiveButton("Понятно", null).show() }
    private fun selectList(id: String?) { val edit = prefs.edit(); if (id == null) edit.remove("activeCategory") else edit.putString("activeCategory", id); edit.apply() }
    private fun wordCount(count: Int): String = "$count ${plural(count, "слово", "слова", "слов") }"
    private fun listCount(count: Int): String = "$count ${plural(count, "список", "списка", "списков") }"
    private fun plural(count: Int, one: String, few: String, many: String): String = if (count % 100 in 11..14) many else when (count % 10) { 1 -> one; in 2..4 -> few; else -> many }
    private fun openDictionary(sync: Boolean = false, review: Boolean = false, categoryActions: Boolean = false, addWord: Boolean = false) {
        startActivity(Intent(this, MainActivity::class.java).putExtra("startSync", sync).putExtra("openReview", review).putExtra("openCategoryActions", categoryActions).putExtra("openAddWord", addWord))
    }
    private fun openWordList() { startActivity(Intent(this, MainActivity::class.java).putExtra("openWordsScreen", true)) }
    private fun openAddWord() { startActivity(Intent(this, AddWordActivity::class.java)) }
    private fun showReviewExercises(id: String?, name: String) {
        try {
            val lists = readCategories()
            val allowed = if (id == null) null else (lists.find { it.id == id } ?: throw IllegalStateException("Список больше не найден.")).words.toSet()
            val array = JSONArray(prefs.getString("words", "[]") ?: "[]")
            val now = System.currentTimeMillis()
            val count = (0 until array.length()).map { array.getJSONObject(it).getString("word") }.count { (allowed == null || it in allowed) && prefs.getLong("due:$it", 0L) <= now }
            ReviewExerciseDialog(this, name, count, ::configureCategoryDialog) { phase ->
                startActivity(Intent(this, StudyActivity::class.java).putExtra("reviewPhase", phase).putExtra("reviewCategoryId", id))
            }.show()
        } catch (error: Exception) { android.widget.Toast.makeText(this, error.message ?: "Не удалось открыть повторение.", android.widget.Toast.LENGTH_LONG).show() }
    }

    private fun createList(lists: List<CategoryList>) {
        val head = try { prefs.getString("pendingCategories", null)?.let { JSONObject(it).optString("head") } ?: prefs.getString("categoriesHead", null) } catch (_: Exception) { null }
        if (head.isNullOrBlank()) {
            AlertDialog.Builder(this).setTitle("Сначала синхронизируйте данные").setMessage("Это нужно один раз, чтобы подготовить списки на Google Диске.")
                .setNegativeButton("Позже", null).setPositiveButton("Синхронизировать") { _, _ -> openDictionary(sync = true) }.show(); return
        }
        val input = EditText(this).apply { hint = "Например, Мебель"; isSingleLine = true; filters = arrayOf(android.text.InputFilter.LengthFilter(60)); setPadding(dp(24), dp(8), dp(24), dp(8)) }
        val dialog = AlertDialog.Builder(this).setTitle("Создать список").setView(input).setNegativeButton("Отмена", null).setPositiveButton("Создать", null).create()
        dialog.setOnShowListener {
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
                val name = input.text.toString().trim()
                if (name.isEmpty()) { input.error = "Введите название"; return@setOnClickListener }
                try {
                    val current = CategoryCodec.decode(JSONArray(prefs.getString("categoriesLists", "[]") ?: "[]"))
                    if (current != lists) throw IllegalStateException("Списки изменились. Откройте окно создания заново.")
                    val next = current + CategoryList(UUID.randomUUID().toString(), name, emptyList())
                    val queue = JSONObject().put("head", head).put("lists", CategoryCodec.encode(next))
                    if (!prefs.edit().putString("pendingCategories", queue.toString()).putString("categoriesLists", CategoryCodec.encode(next).toString()).commit()) throw IllegalStateException("Не удалось сохранить список.")
                    searchQuery = ""
                    dialog.dismiss(); render()
                } catch (error: Exception) { input.error = error.message ?: "Не удалось сохранить список" }
            }
        }
        dialog.show()
    }
}

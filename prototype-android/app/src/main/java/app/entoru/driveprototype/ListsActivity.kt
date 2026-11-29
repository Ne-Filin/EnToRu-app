package app.entoru.driveprototype

import android.app.Activity
import android.animation.ValueAnimator
import android.app.AlertDialog
import android.content.res.ColorStateList
import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.ColorDrawable
import android.graphics.drawable.RippleDrawable
import android.os.Bundle
import android.text.Editable
import android.text.InputType
import android.text.TextWatcher
import android.util.TypedValue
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
import java.util.UUID

/** Overview of the user's word lists; the previous dictionary and study screens hold the actions. */
class ListsActivity : Activity() {
    private val prefs by lazy { getSharedPreferences("entoru_prototype", MODE_PRIVATE) }
    private lateinit var content: FrameLayout
    private lateinit var navigation: LinearLayout
    private lateinit var navBar: FrameLayout
    private lateinit var navIndicator: View
    private var indicatorTargetX = Float.NaN
    private var moveIndicator = false
    private lateinit var root: LinearLayout
    private lateinit var navHost: FrameLayout
    private var selectedPage = 1
    private var searchQuery = ""
    private var addWordSnapshot: Pair<String?, String?>? = null
    private val selectedIds = linkedSetOf<String>()
    private var listScrollY = 0
    private var grammarLevel = GrammarLevel.BEGINNER
    private var grammarBlockId: String? = null
    private var grammarScrollY = 0
    private var grammarCatalogScrollY = 0
    private val selectionBindings = mutableListOf<() -> Unit>()
    private var refreshSelection: (() -> Unit)? = null
    private val largeText get() = resources.configuration.fontScale >= 1.5f

    private lateinit var palette: AppPalette
    private val teal get() = palette.accent
    private val ink get() = palette.canvasInk
    private val muted get() = palette.canvasDetail
    private val white get() = palette.surface
    private val canvas get() = palette.canvas
    private val tealSurface get() = palette.softAccent
    private val border get() = palette.border
    private val listCardRadius = 22
    private val listCardPadding = 14
    private val listCardInnerRadius get() = (listCardRadius - listCardPadding).coerceAtLeast(0)
    private val pages = listOf("Главная", "Слова", "Уроки", "Книги", "Чат")
    private val pageIcons = listOf(R.drawable.ic_nav_home, R.drawable.ic_nav_words, R.drawable.ic_nav_exercise, R.drawable.ic_nav_books, R.drawable.ic_nav_chat)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        palette = AppPalettes.current(this)
        selectedPage = savedInstanceState?.getInt("page", 1)?.coerceIn(0, pages.lastIndex) ?: 1
        searchQuery = savedInstanceState?.getString("listSearch", "") ?: ""
        selectedIds.addAll(savedInstanceState?.getStringArrayList("selectedLists") ?: emptyList())
        listScrollY = savedInstanceState?.getInt("listScrollY", 0) ?: 0
        grammarLevel = GrammarLevel.entries.find { it.name == savedInstanceState?.getString("grammarLevel") }
            ?: GrammarLevel.BEGINNER
        grammarBlockId = savedInstanceState?.getString("grammarBlockId")
            ?: if (savedInstanceState?.getBoolean("grammarBlockOpen", false) == true) GrammarCourse.id else null
        grammarScrollY = savedInstanceState?.getInt("grammarScrollY", 0) ?: 0
        grammarCatalogScrollY = savedInstanceState?.getInt("grammarCatalogScrollY", 0) ?: 0
        root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(canvas)
            fitsSystemWindows = true
        }
        content = FrameLayout(this)
        navIndicator = View(this).apply { importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO }
        navigation = object : LinearLayout(this) {
            override fun onLayout(changed: Boolean, l: Int, t: Int, r: Int, b: Int) {
                super.onLayout(changed, l, t, r, b)
                positionNavIndicator()
            }
        }
        navBar = FrameLayout(this).apply {
            clipToOutline = true
            addView(navIndicator, FrameLayout.LayoutParams(dp(48), dp(30), Gravity.TOP or Gravity.LEFT))
            addView(navigation, FrameLayout.LayoutParams(-1, -1))
        }
        navHost = FrameLayout(this).apply {
            setPadding(dp(12), dp(5), dp(12), dp(7))
            addView(navBar, FrameLayout.LayoutParams(-1, -1, Gravity.CENTER))
            addOnLayoutChangeListener { _, left, _, right, _, _, _, _, _ ->
                val width = minOf(dp(600), right - left - paddingLeft - paddingRight)
                if (navBar.layoutParams.width != width) navBar.layoutParams =
                    (navBar.layoutParams as FrameLayout.LayoutParams).apply { this.width = width }
            }
        }
        root.addView(content, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f))
        val navigationHeight = if (largeText) 103 else 82
        root.addView(navHost, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(navigationHeight)))
        setContentView(root)
        if (android.os.Build.VERSION.SDK_INT >= 33) {
            onBackInvokedDispatcher.registerOnBackInvokedCallback(android.window.OnBackInvokedDispatcher.PRIORITY_DEFAULT) {
                if (!handleSectionBack()) finish()
            }
        }
        render()
    }

    override fun onResume() {
        super.onResume()
        if (!::content.isInitialized) return
        val beforeAdd = addWordSnapshot
        addWordSnapshot = null
        if (beforeAdd == null || beforeAdd != wordListSnapshot()) render()
    }
    override fun onSaveInstanceState(outState: Bundle) {
        outState.putInt("page", selectedPage)
        outState.putString("listSearch", searchQuery)
        outState.putStringArrayList("selectedLists", ArrayList(selectedIds))
        outState.putInt("listScrollY", listScrollY)
        outState.putString("grammarLevel", grammarLevel.name)
        outState.putString("grammarBlockId", grammarBlockId)
        outState.putInt("grammarScrollY", grammarScrollY)
        outState.putInt("grammarCatalogScrollY", grammarCatalogScrollY)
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
    private fun icon(resource: Int, color: Int): ImageView = ImageView(this).apply {
        setImageResource(resource)
        setColorFilter(color)
        scaleType = ImageView.ScaleType.FIT_CENTER
        importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
    }
    private fun horizontal(): LinearLayout = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
    private fun vertical(): LinearLayout = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
    private fun clickTarget(description: String, backgroundColor: Int, symbol: Int, symbolColor: Int, faceSize: Int = 36, faceRadius: Int = 12, iconSize: Int = 19, action: () -> Unit): FrameLayout {
        return FrameLayout(this).apply {
            contentDescription = description
            isClickable = true
            isFocusable = true
            setOnClickListener { action() }
            val badge = FrameLayout(this@ListsActivity).apply { background = rounded(backgroundColor, faceRadius) }
            badge.addView(icon(symbol, symbolColor), FrameLayout.LayoutParams(dp(iconSize), dp(iconSize), Gravity.CENTER))
            addView(badge, FrameLayout.LayoutParams(dp(faceSize), dp(faceSize), Gravity.CENTER))
        }
    }
    private fun textTarget(value: String, description: String, color: Int, faceSize: Int = 36, faceRadius: Int = 12, fill: Int = canvas, action: () -> Unit): FrameLayout = FrameLayout(this).apply {
        contentDescription = description; isClickable = true; isFocusable = true; setOnClickListener { action() }
        val face = label(value, 22f, color, true).apply {
            setTextSize(TypedValue.COMPLEX_UNIT_DIP, 22f)
            gravity = Gravity.CENTER
            includeFontPadding = false
            background = rounded(fill, faceRadius)
            importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
        }
        addView(face, FrameLayout.LayoutParams(dp(faceSize), dp(faceSize), Gravity.CENTER))
    }
    private fun toggleSelection(id: String) { if (!selectedIds.add(id)) selectedIds.remove(id); refreshSelection?.invoke() }
    private fun clearSelection() { selectedIds.clear(); refreshSelection?.invoke() }

    private fun showGrammarBlock(id: String?) {
        grammarBlockId = id
        grammarScrollY = 0
        render()
        AppMotion.enter(content.getChildAt(0), horizontalDp = if (id != null) 16 else -16)
    }

    private fun handleSectionBack(): Boolean = when {
        selectedIds.isNotEmpty() -> { clearSelection(); true }
        selectedPage == 2 && grammarBlockId != null -> { showGrammarBlock(null); true }
        else -> false
    }

    @Deprecated("Use the registered back callback on Android 13 and later")
    override fun onBackPressed() {
        if (!handleSectionBack()) super.onBackPressed()
    }

    private fun configureCategoryDialog(dialog: AlertDialog) {
        dialog.create()
        dialog.window?.apply {
            AppMotion.dialog(this)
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
        root.setBackgroundColor(canvas)
        navHost.setBackgroundColor(canvas)
        navBar.background = rounded(white, 26, border)
        navIndicator.background = rounded(tealSurface, 16)
        @Suppress("DEPRECATION")
        run {
            window.statusBarColor = canvas
            window.navigationBarColor = canvas
            window.decorView.systemUiVisibility = View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR or View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR
        }
        refreshSelection = null
        selectionBindings.clear()
        content.removeAllViews()
        when (selectedPage) {
            0 -> renderHome()
            1 -> renderLists()
            2 -> renderLessons()
            3 -> renderBooks()
            else -> renderPlaceholder()
        }
        renderNavigation()
    }

    private fun positionNavIndicator() {
        val item = navigation.getChildAt(selectedPage) as? LinearLayout ?: return
        val badge = item.getChildAt(0)
        if (badge.width == 0) return
        val x = (item.left + badge.left).toFloat()
        navIndicator.translationY = (item.top + badge.top).toFloat()
        if (x != indicatorTargetX) {
            navIndicator.animate().cancel()
            if (moveIndicator && indicatorTargetX.isFinite() && ValueAnimator.areAnimatorsEnabled()) {
                navIndicator.animate().translationX(x).setDuration(230).setInterpolator(AppMotion.settle).start()
            } else navIndicator.translationX = x
            indicatorTargetX = x
        }
        moveIndicator = false
    }

    private fun selectPage(index: Int) {
        val direction = index.compareTo(selectedPage)
        selectedIds.clear()
        listScrollY = 0
        grammarBlockId = null
        grammarScrollY = 0
        grammarCatalogScrollY = 0
        selectedPage = index
        moveIndicator = direction != 0
        render()
        if (direction != 0) AppMotion.enter(content.getChildAt(0), horizontalDp = 14 * direction)
    }
    private fun renderNavigation() {
        if (navigation.childCount == 0) buildNavigation()
        pages.forEachIndexed { index, name ->
            val active = selectedPage == index
            val color = if (active) teal else muted
            val item = navigation.getChildAt(index) as LinearLayout
            item.contentDescription = if (active) "$name, выбранный раздел" else name
            val badge = item.getChildAt(0) as FrameLayout
            (badge.getChildAt(0) as ImageView).setColorFilter(color)
            (item.getChildAt(1) as TextView).apply {
                setTextColor(color)
                typeface = if (active) Typeface.create("sans-serif-medium", Typeface.NORMAL) else Typeface.DEFAULT
            }
        }
        positionNavIndicator()
    }

    private fun buildNavigation() {
        pages.forEachIndexed { index, name ->
            val item = vertical().apply {
                gravity = Gravity.CENTER
                isClickable = true
                isFocusable = true
                setOnClickListener { selectPage(index) }
            }
            val badge = FrameLayout(this).apply {
                addView(icon(pageIcons[index], muted), FrameLayout.LayoutParams(dp(21), dp(21), Gravity.CENTER))
            }
            item.addView(badge, LinearLayout.LayoutParams(dp(48), dp(30)).apply { gravity = Gravity.CENTER_HORIZONTAL })
            item.addView(label(name, 11f, muted).apply {
                gravity = Gravity.CENTER
                maxLines = 2
                includeFontPadding = false
                if (largeText) setAutoSizeTextTypeUniformWithConfiguration(8, 11, 1, TypedValue.COMPLEX_UNIT_SP)
                importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
            }, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, if (largeText) dp(46) else LinearLayout.LayoutParams.WRAP_CONTENT).apply { topMargin = dp(4) })
            navigation.addView(item, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.MATCH_PARENT, 1f))
        }
    }
    private fun renderPlaceholder() {
        val column = vertical().apply { setPadding(dp(20), dp(28), dp(20), dp(20)) }
        column.addView(label(pages[selectedPage], 28f, bold = true))
        column.addView(label("Этот раздел пока в разработке.", 15f, muted).apply { setPadding(0, dp(16), 0, 0) })
        content.addView(column)
    }

    private fun renderHome() {
        val column = vertical().apply { setPadding(dp(16), dp(16), dp(16), dp(24)) }
        column.addView(label("Главная", 30f, bold = true))
        val entry = vertical().apply {
            background = rounded(white, 22, border)
            setPadding(dp(16), dp(14), dp(16), dp(14))
            isClickable = true
            isFocusable = true
            setOnClickListener { selectPage(2) }
            addView(label("Уроки", 21f, teal, true))
            addView(label("Beginner и Elementary", 15f, muted).apply { setPadding(0, dp(4), 0, 0) })
        }
        column.addView(entry, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(14) })
        content.addView(centeredContent(column))
    }

    private fun renderLessons() {
        val progress = GrammarProgress(this)
        val column = vertical().apply { setPadding(dp(16), dp(12), dp(16), dp(24)) }
        val blocks = GrammarCourse.blocksFor(grammarLevel)
        val activeBlock = blocks.find { it.id == grammarBlockId }
        if (activeBlock != null) {
            val completed = activeBlock.lessons.count { progress.result(it) != null }
            val summary = "Пройдено $completed из ${activeBlock.lessons.size} занятий"
            val heading = horizontal()
            heading.addView(iconButton(R.drawable.ic_ui_back, "К списку уроков", teal, rounded(white, 14, border)) { showGrammarBlock(null) },
                LinearLayout.LayoutParams(dp(48), dp(48)))
            val titles = vertical().apply {
                addView(label(grammarLevel.title, 14f, teal, true))
                addView(label(activeBlock.title, 28f, bold = true))
            }
            heading.addView(titles, LinearLayout.LayoutParams(0, -2, 1f).apply { marginStart = dp(8) })
            column.addView(heading)
            column.addView(label(summary, 14f, muted).apply { setPadding(0, dp(6), 0, dp(2)) })
            activeBlock.lessons.forEach { lesson -> addGrammarLesson(column, progress, lesson, false) }
            activeBlock.review?.let { review ->
                addGrammarLesson(column, progress, review, grammarLevel == GrammarLevel.BEGINNER && !progress.canReview(activeBlock))
            }
        } else {
            column.addView(label("Уроки", 30f, bold = true))
            val levels = horizontal()
            for (level in GrammarLevel.entries) {
                val active = grammarLevel == level
                val control = listAction(level.title, null, if (active) palette.primaryInk else teal,
                    if (active) palette.primary else white, if (active) null else border) {
                    if (!active) {
                        grammarLevel = level
                        grammarCatalogScrollY = 0
                        render()
                    }
                }.apply { isSelected = active }
                levels.addView(control, LinearLayout.LayoutParams(0, -2, 1f).apply {
                    if (level != GrammarLevel.BEGINNER) marginStart = dp(8)
                })
            }
            column.addView(levels, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(8) })
            blocks.forEachIndexed { index, block ->
                val completed = block.lessons.count { progress.result(it) != null }
                val card = grammarCard(white, border).apply {
                    setOnClickListener { showGrammarBlock(block.id) }
                    addView(label("${grammarLevel.title} · ${index + 1}", 14f, teal, true))
                    addView(label(block.title, 25f, bold = true))
                    addView(label(block.subtitle, 14f, muted))
                    addView(label("Пройдено $completed из ${block.lessons.size} занятий", 14f, muted).apply { setPadding(0, dp(5), 0, 0) })
                    addView(grammarCardAction("Открыть блок") { showGrammarBlock(block.id) },
                        LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(8) })
                }
                column.addView(card, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(14) })
                GrammarCourse.practiceAfter(grammarLevel, index)?.let { addGrammarLesson(column, progress, it, false) }
            }
        }
        val scroll = ScrollView(this).apply {
            isFillViewport = true
            scrollBarStyle = View.SCROLLBARS_INSIDE_OVERLAY
            addView(centeredContent(column))
        }
        content.addView(scroll, FrameLayout.LayoutParams(-1, -1))
        val restoredY = if (activeBlock != null) grammarScrollY else grammarCatalogScrollY
        scroll.setOnScrollChangeListener { _, _, y, _, _ ->
            if (activeBlock != null) grammarScrollY = y else grammarCatalogScrollY = y
        }
        scroll.post { scroll.scrollTo(0, restoredY) }
    }

    private fun addGrammarLesson(column: LinearLayout, progress: GrammarProgress, lesson: GrammarLesson, locked: Boolean) {
        val score = progress.result(lesson)
        val continuing = progress.load(lesson)?.let { !it.finished } == true
        val status = when {
            score != null -> "Пройден"
            continuing -> "В процессе"
            locked -> "Закрыто"
            else -> "Не начат"
        }
        val action = when {
            continuing -> "Продолжить"
            score != null -> "Пройти ещё раз"
            else -> "Начать"
        }
        val open = { startActivity(Intent(this, GrammarLessonActivity::class.java).putExtra("lessonId", lesson.id)) }
        val card = grammarCard(white, border).apply {
            if (!locked) setOnClickListener { open() }
            addView(label(lesson.title, 20f, bold = true))
            addView(label(lesson.subtitle, 15f, muted))
            addView(label(status, 14f, if (locked) muted else teal, true).apply { setPadding(0, dp(7), 0, 0) })
            if (locked) {
                addView(label("Откроется после трёх занятий", 14f, muted).apply { setPadding(0, dp(2), 0, 0) })
            } else {
                if (score != null) addView(label("$score из ${lesson.tasks.size} с первой попытки", 14f, muted))
                val button = grammarCardAction(action, open).apply { contentDescription = "$action · ${lesson.title}" }
                addView(button, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(8) })
            }
        }
        column.addView(card, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(12) })
    }

    private fun grammarCard(fill: Int, outline: Int? = null) = vertical().apply {
        background = rounded(fill, listCardRadius, outline)
        val inset = dp(listCardPadding)
        setPadding(inset, inset, inset, inset)
    }

    private fun grammarCardAction(text: String, action: () -> Unit) =
        listAction(text, null, palette.primaryInk, palette.primary, radius = listCardInnerRadius, onClick = action)

    private fun renderBooks() {
        val screen = vertical()
        val heading = vertical().apply { setPadding(dp(16), dp(12), dp(16), dp(12)) }
        heading.addView(label("Книги", 30f, bold = true))
        heading.addView(label("Короткие истории на английском", 14f, muted).apply { setPadding(0, dp(4), 0, 0) })
        screen.addView(centeredContent(heading))
        val column = vertical().apply { setPadding(dp(16), 0, dp(16), dp(24)) }
        column.addView(label("Оригинальные тексты · уровень указан примерно", 13f, muted).apply { setPadding(0, dp(2), 0, dp(6)) })
        val reading = getSharedPreferences("entoru_reading", MODE_PRIVATE)
        BookCatalog.books.forEach { book ->
            val progress = reading.getInt("percent:${book.id}", 0).coerceIn(0, 100)
            val card = horizontal().apply {
                background = rounded(white, 20, border); setPadding(dp(12), dp(12), dp(12), dp(12)); gravity = Gravity.TOP
                isClickable = true; isFocusable = true
                contentDescription = "${book.title}, ${book.author}, примерный уровень ${book.level}. ${if (progress > 0) "Прочитано $progress процентов" else "Открыть книгу"}"
                setOnClickListener { startActivity(Intent(this@ListsActivity, BookReaderActivity::class.java).putExtra("bookId", book.id)) }
            }
            card.addView(BookCoverView(this, book).apply { importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO }, LinearLayout.LayoutParams(dp(96), dp(140)))
            val details = vertical().apply { setPadding(dp(14), 0, 0, 0) }
            details.addView(label(book.title, 19f, ink, true).apply { maxLines = 3 })
            details.addView(label(book.author, 14f, muted).apply { setPadding(0, dp(5), 0, 0) })
            val tags = horizontal().apply { setPadding(0, dp(10), 0, 0) }
            tags.addView(label(book.level, 12f, teal, true).apply { background = rounded(tealSurface, 8); setPadding(dp(8), dp(4), dp(8), dp(4)) })
            tags.addView(label(book.description, 12f, muted).apply { setPadding(dp(8), 0, 0, 0); maxLines = 2 }, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
            details.addView(tags)
            if (progress > 0) details.addView(label("Прочитано: $progress%", 12f, muted).apply { setPadding(0, dp(8), 0, 0) })
            details.addView(label(if (progress > 0) "Продолжить  →" else "Читать  →", 14f, teal, true).apply { setPadding(0, dp(10), 0, 0) })
            card.addView(details, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
            column.addView(card, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { topMargin = dp(12) })
        }
        val scroll = ScrollView(this).apply { isFillViewport = true; isVerticalScrollBarEnabled = true; scrollBarStyle = View.SCROLLBARS_INSIDE_OVERLAY; addView(centeredContent(column)) }
        screen.addView(scroll, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f))
        content.addView(screen, FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT))
    }

    private fun renderLists() {
        val categories = try { CategoryCodec.decode(JSONArray(prefs.getString("categoriesLists", "[]") ?: "[]")) } catch (_: Exception) { null }
        if (categories != null) selectedIds.retainAll(categories.map { it.id }.toSet())
        val screen = vertical()
        // Align the heading with the search icon inside its padded field.
        val heading = vertical().apply { setPadding(dp(30), dp(12), dp(16), dp(12)) }
        val headingRow = horizontal()
        val cancelSelection = textTarget("×", "Отменить выбор", ink) { clearSelection() }
        headingRow.addView(cancelSelection, LinearLayout.LayoutParams(dp(48), dp(48)))
        val title = label("Мои списки", 30f, bold = true).apply {
            maxLines = 1
            ellipsize = android.text.TextUtils.TruncateAt.END
        }
        val selectionTitle = label("", 30f).apply {
            typeface = title.typeface
            gravity = Gravity.CENTER_VERTICAL
            maxLines = 1
            setAutoSizeTextTypeUniformWithConfiguration(14, 30, 1, TypedValue.COMPLEX_UNIT_SP)
        }
        val titleSlot = FrameLayout(this).apply {
            addView(title, FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.WRAP_CONTENT))
            addView(selectionTitle, FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT))
        }
        headingRow.addView(titleSlot, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
        val settings = clickTarget("Настройки и синхронизация", white, R.drawable.ic_ui_settings, teal) { showSettingsMenu() }
        val selectionMenu = clickTarget("Действия с выбранными списками", palette.utility, R.drawable.ic_ui_more, palette.utilityInk) { showSelectionActions() }
        headingRow.addView(settings, LinearLayout.LayoutParams(dp(48), dp(48)))
        headingRow.addView(selectionMenu, LinearLayout.LayoutParams(dp(48), dp(48)))
        heading.addView(headingRow)
        val allWords = try {
            val array = JSONArray(prefs.getString("words", "[]") ?: "[]")
            (0 until array.length()).map { array.getJSONObject(it).getString("word") }.toSet()
        } catch (_: Exception) { null }
        val summary = if (categories == null || allWords == null) "Списки недоступны" else "${listCount(categories.size)}  ·  ${wordCount(allWords.size)}"
        val summaryText = label(summary, 14f, muted).apply { maxLines = 1; ellipsize = android.text.TextUtils.TruncateAt.END }
        heading.addView(summaryText)
        screen.addView(centeredContent(heading))

        val controls = vertical().apply { setPadding(dp(16), 0, dp(16), 0) }
        val column = vertical().apply {
            setPadding(dp(16), 0, dp(16), dp(24))
            clipChildren = false
            clipToPadding = false
        }
        val cardArea = vertical().apply { clipChildren = false }
        val searchFrame = FrameLayout(this).apply {
            background = rounded(white, 16, border)
            setPadding(dp(14), 0, dp(14), 0)
        }
        val searchLine = horizontal()
        searchLine.addView(icon(R.drawable.ic_ui_search, muted), LinearLayout.LayoutParams(dp(18), dp(18)))
        val search = EditText(this).apply {
            hint = "Найти список"
            setHintTextColor(muted)
            setTextColor(ink)
            textSize = 15f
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
        controls.addView(searchFrame, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(52)))

        val create = outlinedAction("Создать новый список", R.drawable.ic_ui_add) {
            if (categories != null) createList(categories) else showDataError()
        }
        controls.addView(create, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { topMargin = dp(8) })
        screen.addView(centeredContent(controls))
        column.addView(cardArea)

        refreshSelection = {
            val selecting = selectedIds.isNotEmpty()
            cancelSelection.visibility = if (selecting) View.VISIBLE else View.GONE
            settings.visibility = if (selecting) View.GONE else View.VISIBLE
            selectionMenu.visibility = if (selecting) View.VISIBLE else View.GONE
            title.visibility = if (selecting) View.INVISIBLE else View.VISIBLE
            selectionTitle.visibility = if (selecting) View.VISIBLE else View.INVISIBLE
            selectionTitle.text = "Выбрано: ${selectedIds.size}"
            summaryText.text = if (selecting) "Нажмите для выбора" else summary
            create.isEnabled = !selecting
            create.alpha = if (selecting) .45f else 1f
            selectionBindings.forEach { it() }
        }

        fun updateCards() {
            selectionBindings.clear()
            cardArea.removeAllViews()
            if (categories == null || allWords == null) {
                cardArea.addView(label("Не удалось прочитать списки. Откройте словарь и синхронизируйте данные.", 14f, muted).apply { setPadding(0, dp(18), 0, 0) })
                cardArea.addView(outlinedAction("Открыть словарь", null) { openDictionary() }, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { topMargin = dp(8) })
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
                if (query.isEmpty()) cardArea.addView(outlinedAction("Добавить слово", R.drawable.ic_ui_add) { selectList(null); openAddWord() }, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT))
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

    private fun addListCard(parent: LinearLayout, name: String, id: String?, words: Set<String>) {
        val progress = listProgress(words) { prefs.getInt("successes:$it", 0) > 0 }
        val open = {
            if (selectedIds.isNotEmpty()) {
                if (id != null) toggleSelection(id)
                else android.widget.Toast.makeText(this, "Общий словарь нельзя выбрать как список.", android.widget.Toast.LENGTH_SHORT).show()
            } else {
                selectList(id)
                openWordList()
            }
        }
        val hold = id?.let { listId -> View.OnLongClickListener { toggleSelection(listId); true } }
        val card = WordListCard(
            this, palette, name, progress, dueReviewCount(words),
            onOpen = open,
            onMenu = id?.let { listId ->
                { if (selectedIds.isEmpty()) showSingleCategoryActions(listId) else toggleSelection(listId) }
            },
            onLearn = {
                if (selectedIds.isNotEmpty()) open() else {
                    selectList(id)
                    startActivity(Intent(this, StudyActivity::class.java).putExtra("newWordsOnly", true))
                }
            },
            onReview = { if (selectedIds.isNotEmpty()) open() else showReviewExercises(id, name) },
            onAdd = {
                if (selectedIds.isNotEmpty()) open() else {
                    selectList(id)
                    openAddWord()
                }
            },
            onHold = hold
        )
        if (id != null) selectionBindings.add {
            card.updateSelection(selectedIds.isNotEmpty(), id in selectedIds)
        }
        parent.addView(card, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(12) })
    }
    private fun listAction(text: String, resource: Int?, color: Int, fill: Int, outline: Int? = null, radius: Int = 14, onClick: () -> Unit): LinearLayout =
        horizontal().apply {
            contentDescription = text
            isClickable = true
            isFocusable = true
            gravity = Gravity.CENTER
            minimumHeight = dp(48)
            setPadding(dp(6), dp(6), dp(6), dp(6))
            background = rounded(fill, radius, outline)
            pressFeedback(color)
            setOnClickListener { onClick() }
            val buttonIcon = resource?.takeIf { it == R.drawable.ic_ui_add || resources.configuration.fontScale < 1.15f }
            if (buttonIcon != null) addView(icon(buttonIcon, color), LinearLayout.LayoutParams(dp(16), dp(16)))
            addView(label(text, 14f, color, true).apply {
                gravity = Gravity.CENTER
                importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
            }, LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply {
                if (buttonIcon != null) marginStart = dp(5)
            })
        }
    private fun outlinedAction(text: String, resource: Int?, onClick: () -> Unit) =
        listAction(text, resource, teal, white, border, onClick = onClick)
    private fun showSettingsMenu() = showSettingsDialog("Настройки") { dialog, radius ->
        addSettingsRow("Синхронизировать", R.drawable.ic_ui_repeat, radius) {
            dialog.dismiss()
            openDictionary(sync = true)
        }
        addSettingsRow("Открыть словарь", R.drawable.ic_nav_words, radius) {
            dialog.dismiss()
            openDictionary()
        }
        addSettingsRow("Тема оформления", R.drawable.ic_ui_palette, radius, palette.name) {
            dialog.dismiss()
            showThemeSettings()
        }
    }

    private fun LinearLayout.addSettingsRow(
        title: String, symbol: Int, radius: Int, subtitle: String? = null, action: () -> Unit
    ) {
        val option = horizontal().apply {
            background = settingsRowBackground(white, radius, border)
            setPadding(dp(10), dp(8), dp(10), dp(8))
            minimumHeight = dp(56)
            isFocusable = true
            setOnClickListener { action() }
            val badge = FrameLayout(this@ListsActivity).apply {
                background = rounded(palette.utility, radius)
                addView(icon(symbol, palette.utilityInk), FrameLayout.LayoutParams(dp(20), dp(20), Gravity.CENTER))
            }
            addView(badge, LinearLayout.LayoutParams(dp(36), dp(36)))
            val captions = vertical().apply {
                addView(label(title, 16f, palette.title, true))
                if (subtitle != null) addView(label(subtitle, 13f, palette.detail))
            }
            addView(captions, LinearLayout.LayoutParams(0, -2, 1f).apply { marginStart = dp(10); marginEnd = dp(6) })
            addView(icon(R.drawable.ic_ui_back, palette.title).apply { rotation = 180f }, LinearLayout.LayoutParams(dp(18), dp(18)))
        }
        addView(option, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(8) })
    }

    private fun settingsRowBackground(fill: Int, radius: Int, stroke: Int) =
        RippleDrawable(ColorStateList.valueOf((palette.title and 0x00ffffff) or 0x22000000), rounded(fill, radius, stroke), null)

    private fun showSettingsDialog(title: String, addOptions: LinearLayout.(AlertDialog, Int) -> Unit) {
        val radius = 26
        val inset = 14
        val innerRadius = radius - inset
        val form = vertical().apply {
            setPadding(dp(inset), dp(inset), dp(inset), dp(inset))
        }
        val panel = ScrollView(this).apply {
            background = rounded(white, radius)
            clipToOutline = true
            addView(form)
        }
        val dialog = AlertDialog.Builder(this).setView(panel).create()
        configureCategoryDialog(dialog)
        form.addView(label(title, 25f, palette.title, true).apply { setPadding(dp(2), 0, 0, dp(4)) })
        form.addOptions(dialog, innerRadius)
        form.addView(listAction("Закрыть", null, palette.primaryInk, palette.primary, radius = innerRadius) { dialog.dismiss() },
            LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(12) })
        dialog.show()
    }

    private fun showThemeSettings() = showSettingsDialog("Тема оформления") { dialog, innerRadius ->
        AppPalettes.choices.forEach { choice ->
            val active = choice.id == palette.id
            val option = horizontal().apply {
                background = settingsRowBackground(if (active) tealSurface else white, innerRadius, if (active) teal else border)
                setPadding(dp(10), dp(8), dp(10), dp(8))
                minimumHeight = dp(52)
                isFocusable = true
                contentDescription = if (active) "${choice.name}, выбрана" else choice.name
                setOnClickListener {
                    AppPalettes.choose(this@ListsActivity, choice)
                    palette = choice
                    dialog.dismiss()
                    render()
                }
            }
            listOf(choice.primary, choice.secondary, choice.utility).forEach { color ->
                option.addView(View(this@ListsActivity).apply { background = rounded(color, 9, choice.border) },
                    LinearLayout.LayoutParams(dp(16), dp(16)).apply { marginEnd = dp(3) })
            }
            option.addView(label(choice.name, 15f, palette.title, active),
                LinearLayout.LayoutParams(0, -2, 1f).apply { marginStart = dp(8) })
            if (active) option.addView(icon(R.drawable.ic_ui_check, teal), LinearLayout.LayoutParams(dp(19), dp(19)))
            addView(option, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(8) })
        }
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
    private fun wordListSnapshot() =
        prefs.getString("words", null) to prefs.getString("categoriesLists", null)

    private fun openAddWord() {
        addWordSnapshot = wordListSnapshot()
        startActivity(Intent(this, AddWordActivity::class.java))
    }
    private fun dueReviewCount(words: Collection<String>): Int {
        val now = System.currentTimeMillis()
        return words.count { reviewIsDue(prefs.getLong("due:$it", 0L), now) }
    }

    private fun showReviewExercises(id: String?, name: String) {
        openReviewExercises(prefs, id, name, ::configureCategoryDialog)
    }

    private fun createList(lists: List<CategoryList>) {
        val head = try { prefs.getString("pendingCategories", null)?.let { JSONObject(it).optString("head") } ?: prefs.getString("categoriesHead", null) } catch (_: Exception) { null }
        if (head.isNullOrBlank()) {
            AlertDialog.Builder(this).setTitle("Сначала синхронизируйте данные").setMessage("Это нужно один раз, чтобы подготовить списки на Google Диске.")
                .setNegativeButton("Позже", null).setPositiveButton("Синхронизировать") { _, _ -> openDictionary(sync = true) }.show(); return
        }
        val form = vertical().apply {
            setPadding(dp(20), dp(20), dp(20), dp(20))
            background = rounded(white, 22)
            isFocusableInTouchMode = true
        }
        form.addView(label("Новый список", 28f, bold = true))
        val input = EditText(this).apply {
            id = View.generateViewId()
            hint = "Например, Мебель"
            textSize = 16f
            setTextColor(ink)
            setHintTextColor(muted)
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_CAP_SENTENCES
            isSingleLine = true
            imeOptions = EditorInfo.IME_ACTION_DONE
            filters = arrayOf(android.text.InputFilter.LengthFilter(60))
            minHeight = dp(52)
            setPadding(dp(14), dp(10), dp(14), dp(10))
            background = rounded(canvas, 14, border)
        }
        form.addView(label("Название списка", 14f, ink, true).apply { labelFor = input.id },
            LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(16) })
        form.addView(input, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(6) })
        val errorColor = Color.rgb(151, 47, 42)
        val errorLabel = label("", 14f, errorColor).apply {
            visibility = View.GONE
            accessibilityLiveRegion = View.ACCESSIBILITY_LIVE_REGION_POLITE
        }
        form.addView(errorLabel, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(6) })
        val dialog = AlertDialog.Builder(this).setView(ScrollView(this).apply { addView(form) }).create()
        configureCategoryDialog(dialog)
        fun showError(message: String) {
            input.background = rounded(canvas, 14, errorColor)
            errorLabel.text = message
            errorLabel.visibility = View.VISIBLE
        }
        fun submit() {
            val name = input.text.toString().trim()
            if (name.isEmpty()) {
                showError("Введите название списка")
            } else {
                try {
                    val current = CategoryCodec.decode(JSONArray(prefs.getString("categoriesLists", "[]") ?: "[]"))
                    if (current != lists) throw IllegalStateException("Списки изменились. Откройте окно создания заново.")
                    val next = current + CategoryList(UUID.randomUUID().toString(), name, emptyList())
                    val queue = JSONObject().put("head", head).put("lists", CategoryCodec.encode(next))
                    if (!prefs.edit().putString("pendingCategories", queue.toString()).putString("categoriesLists", CategoryCodec.encode(next).toString()).commit()) throw IllegalStateException("Не удалось сохранить список.")
                    searchQuery = ""
                    dialog.dismiss(); render()
                } catch (error: Exception) { showError(error.message ?: "Не удалось сохранить список") }
            }
        }
        input.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) = Unit
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                if (errorLabel.visibility == View.VISIBLE) {
                    errorLabel.visibility = View.GONE
                    input.background = rounded(canvas, 14, border)
                }
            }
            override fun afterTextChanged(s: Editable?) = Unit
        })
        input.setOnEditorActionListener { _, action, _ ->
            if (action != EditorInfo.IME_ACTION_DONE) false else { submit(); true }
        }
        val actions = horizontal()
        actions.addView(outlinedAction("Отмена", null) { dialog.dismiss() }, LinearLayout.LayoutParams(0, -2, 1f))
        actions.addView(listAction("Создать", null, palette.primaryInk, palette.primary, onClick = ::submit),
            LinearLayout.LayoutParams(0, -2, 1f).apply { marginStart = dp(8) })
        form.addView(actions, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(18) })
        form.requestFocus()
        dialog.show()
    }
}

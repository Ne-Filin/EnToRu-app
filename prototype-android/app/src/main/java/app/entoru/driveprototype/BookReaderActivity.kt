package app.entoru.driveprototype

import android.app.Activity
import android.app.AlertDialog
import android.content.Intent
import android.content.ClipData
import android.content.ClipboardManager
import android.graphics.Color
import android.graphics.Canvas
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.text.util.Linkify
import android.text.Layout
import android.view.ActionMode
import android.view.Gravity
import android.view.Menu
import android.view.MenuItem
import android.view.MotionEvent
import android.view.View
import android.view.ViewConfiguration
import android.view.WindowManager
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView

class BookReaderActivity : Activity() {
    private val prefs by lazy { getSharedPreferences("entoru_reading", MODE_PRIVATE) }
    private val handler = Handler(Looper.getMainLooper())
    private var book: Book? = null
    private var rawText = ""
    private var story = ""
    private lateinit var scroll: ReaderScrollView
    private lateinit var body: ReaderTextView
    private lateinit var progress: TextView
    private lateinit var header: View
    private lateinit var screen: FrameLayout
    private lateinit var root: FrameLayout
    private lateinit var backButton: TextView
    private lateinit var titleLabel: TextView
    private lateinit var authorLabel: TextView
    private lateinit var settingsButton: TextView
    private lateinit var options: ReaderOptions
    private var formattedWidth = 0
    private var pendingOffset = 0
    private var layoutGeneration = 0
    private var pages = emptyList<ReaderPage>()
    private var pageIndex = 0
    private var pageAnchor = 0
    private data class ReaderPage(val top: Int, val bottom: Int, val start: Int, val end: Int)
    private var ready = false
    private val saveTask = Runnable { savePosition() }
    private val ink = Color.rgb(31, 43, 40)
    private val muted = Color.rgb(79, 98, 92)
    private val teal = Color.rgb(40, 88, 79)
    private val canvas = Color.rgb(249, 243, 226)
    private val border = Color.rgb(216, 225, 219)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        @Suppress("DEPRECATION")
        window.setFlags(WindowManager.LayoutParams.FLAG_FULLSCREEN, WindowManager.LayoutParams.FLAG_FULLSCREEN)
        @Suppress("DEPRECATION")
        run { window.statusBarColor = canvas; window.navigationBarColor = Color.WHITE; window.decorView.systemUiVisibility = View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR or View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR }
        val item = BookCatalog.find(intent.getStringExtra("bookId"))
        if (item == null) { showError("Книга не найдена."); return }
        book = item
        try {
            rawText = assets.open(item.asset).bufferedReader(Charsets.UTF_8).use { it.readText() }
            story = BookText.story(rawText, item)
            require(story.isNotBlank())
        } catch (_: Exception) { showError("Не удалось открыть текст книги. Попробуйте переустановить приложение."); return }

        options = ReaderOptions(
            prefs.getFloat("fontSize", 19f).coerceIn(14f, 32f),
            prefs.getString("readerTheme", "sepia")?.takeIf { it in listOf("white", "sepia", "black", "system") } ?: "sepia",
            prefs.getString("readerFont", "serif")?.takeIf { it in listOf("serif", "sans", "mono") } ?: "serif",
            prefs.getBoolean("readerPaged", false)
        )
        pendingOffset = savedInstanceState?.getInt("offset") ?: prefs.getInt("offset:${item.id}", 0)

        screen = FrameLayout(this).apply { setBackgroundColor(canvas) }
        val top = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL; setPadding(dp(10), dp(5), dp(10), dp(5)); setBackgroundColor(canvas) }
        header = top
        backButton = label("‹", 28f, ink, true).apply { gravity = Gravity.CENTER; contentDescription = "Назад к книгам"; isClickable = true; isFocusable = true; setOnClickListener { finish() } }
        top.addView(backButton, LinearLayout.LayoutParams(dp(44), dp(48)))
        val titles = vertical().apply { setPadding(dp(12), 0, 0, 0) }
        titleLabel = label(item.title, 18f, ink, true).apply { maxLines = 2 }
        authorLabel = label(item.author, 13f, muted)
        titles.addView(titleLabel); titles.addView(authorLabel)
        top.addView(titles, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
        settingsButton = label("⚙", 24f, ink, true).apply { gravity = Gravity.CENTER; contentDescription = "Настройки чтения"; isClickable = true; isFocusable = true; setOnClickListener { showSettings(item) } }
        top.addView(settingsButton, LinearLayout.LayoutParams(dp(48), dp(48)))
        top.visibility = if (savedInstanceState?.getBoolean("headerVisible") == true) View.VISIBLE else View.GONE
        progress = label("0%", 12f, muted).apply { gravity = Gravity.CENTER; setBackgroundColor(canvas); contentDescription = "Прогресс чтения" }

        body = ReaderTextView().apply {
            text = story; textSize = options.size; setTextColor(Color.rgb(70, 50, 36))
            typeface = readerTypeface(); setTextIsSelectable(true)
            setLineSpacing(dp(2).toFloat(), 1.10f); setPadding(dp(14), dp(6), dp(14), dp(36))
            breakStrategy = Layout.BREAK_STRATEGY_SIMPLE; hyphenationFrequency = Layout.HYPHENATION_FREQUENCY_NONE
            customSelectionActionModeCallback = selectionActions()
        }
        scroll = ReaderScrollView().apply {
            isFillViewport = true; isVerticalScrollBarEnabled = true; scrollBarStyle = View.SCROLLBARS_INSIDE_OVERLAY
            addView(body, FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.WRAP_CONTENT))
            setOnScrollChangeListener { _, _, _, _, _ ->
                if (ready) { updateProgress(); handler.removeCallbacks(saveTask); handler.postDelayed(saveTask, 500) }
            }
        }
        screen.addView(scroll, FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT))
        screen.addView(progress, FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, dp(28), Gravity.BOTTOM))
        screen.addView(top, FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.WRAP_CONTENT, Gravity.TOP))
        root = FrameLayout(this).apply { setBackgroundColor(canvas); fitsSystemWindows = true }
        root.addView(screen, FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT, Gravity.CENTER_HORIZONTAL))
        root.addOnLayoutChangeListener { _, left, _, right, _, _, _, _, _ ->
            val width = minOf(dp(640), right - left)
            if (screen.layoutParams.width != width) screen.layoutParams = (screen.layoutParams as FrameLayout.LayoutParams).apply { this.width = width }
        }
        applyPalette()
        scroll.viewTreeObserver.addOnGlobalLayoutListener {
            val width = body.width - body.paddingLeft - body.paddingRight
            if (width > 0 && scroll.height > 0 && width != formattedWidth) requestReflow(if (ready) currentOffset() else pendingOffset)
        }
        setContentView(root)
    }
    override fun onSaveInstanceState(outState: Bundle) { outState.putInt("offset", if (ready) currentOffset() else pendingOffset); if (::header.isInitialized) outState.putBoolean("headerVisible", header.visibility == View.VISIBLE); super.onSaveInstanceState(outState) }
    override fun onPause() { handler.removeCallbacks(saveTask); if (ready) savePosition(); super.onPause() }
    override fun onDestroy() { handler.removeCallbacks(saveTask); super.onDestroy() }

    private fun currentOffset(): Int {
        if (options.paged && pages.isNotEmpty()) return pageAnchor
        val layout = body.layout ?: return 0
        val y = (scroll.scrollY - body.paddingTop).coerceAtLeast(0)
        return layout.getLineStart(layout.getLineForVertical(y)).coerceIn(0, story.length)
    }
    private fun percent(): Int {
        if (options.paged && pages.isNotEmpty()) return (pages[pageIndex].end.toLong() * 100 / story.length.coerceAtLeast(1)).toInt().coerceIn(0, 100)
        val layout = body.layout ?: return 0
        if (story.isEmpty()) return 0
        val y = (scroll.scrollY + scroll.height - body.paddingTop).coerceAtLeast(0)
        val last = layout.getLineEnd(layout.getLineForVertical(y)).coerceIn(0, story.length)
        return (last.toLong() * 100 / story.length).toInt().coerceIn(0, 100)
    }
    private fun updateProgress() { progress.text = "${percent()}%" }
    private fun savePosition() {
        val item = book ?: return
        if (!ready) return
        prefs.edit().putInt("offset:${item.id}", currentOffset()).putInt("percent:${item.id}", percent()).apply()
    }

    private fun readerTypeface(): Typeface = Typeface.create(when (options.font) {
        "sans" -> "sans-serif"
        "mono" -> "monospace"
        else -> "serif"
    }, Typeface.NORMAL)

    private fun applyPalette() {
        val colors = ReaderPalette.from(this, options.theme)
        root.setBackgroundColor(colors.background); screen.setBackgroundColor(colors.background); header.setBackgroundColor(colors.background)
        progress.setBackgroundColor(colors.background); progress.setTextColor(colors.muted)
        body.setTextColor(colors.ink); backButton.setTextColor(colors.ink); titleLabel.setTextColor(colors.ink)
        authorLabel.setTextColor(colors.muted); settingsButton.setTextColor(colors.ink)
        @Suppress("DEPRECATION")
        run {
            window.statusBarColor = colors.background; window.navigationBarColor = colors.background
            window.decorView.systemUiVisibility = if (colors.dark) 0 else View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR or View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR
        }
    }

    private fun requestReflow(anchor: Int) {
        val width = body.width - body.paddingLeft - body.paddingRight
        pendingOffset = anchor.coerceIn(0, story.length)
        if (width <= 0 || scroll.height <= 0) { formattedWidth = 0; return }
        val generation = ++layoutGeneration
        ready = false
        formattedWidth = width
        body.textSize = options.size; body.typeface = readerTypeface()
        body.setPadding(dp(14), dp(6), dp(14), if (options.paged) scroll.height + dp(36) else dp(36))
        body.setText(ReaderJustification.format(story, body.paint, width, dp(2).toFloat(), 1.10f), TextView.BufferType.SPANNABLE)
        // Replacing selectable text creates a cursor at the beginning on some Android
        // versions; clear it so TextView does not animate the reader back to that cursor.
        (body.text as? android.text.Spannable)?.let { android.text.Selection.removeSelection(it) }
        body.viewTreeObserver.addOnGlobalLayoutListener(object : android.view.ViewTreeObserver.OnGlobalLayoutListener {
            override fun onGlobalLayout() {
                val layout = body.layout ?: return
                body.viewTreeObserver.removeOnGlobalLayoutListener(this)
                if (generation != layoutGeneration || isFinishing || isDestroyed) return
                pages = if (options.paged) buildPages(layout) else emptyList()
                if (options.paged && pages.isNotEmpty()) {
                    pageIndex = pages.indexOfLast { it.start <= pendingOffset }.coerceAtLeast(0)
                    pageAnchor = pendingOffset
                    scroll.scrollTo(0, pages[pageIndex].top)
                } else {
                    val line = layout.getLineForOffset(pendingOffset)
                    scroll.scrollTo(0, if (pendingOffset == 0) 0 else body.paddingTop + layout.getLineTop(line))
                }
                ready = true; body.invalidate(); updateProgress(); savePosition()
            }
        })
        body.requestLayout()
    }

    private fun buildPages(layout: Layout): List<ReaderPage> {
        val result = mutableListOf<ReaderPage>()
        val usable = (scroll.height - dp(28)).coerceAtLeast(dp(40))
        var first = 0
        while (first < layout.lineCount) {
            val top = if (first == 0) 0 else body.paddingTop + layout.getLineTop(first)
            var next = first + 1
            while (next < layout.lineCount && body.paddingTop + layout.getLineBottom(next) <= top + usable) next++
            val bottom = if (next < layout.lineCount) body.paddingTop + layout.getLineTop(next) else body.paddingTop + layout.height
            val start = layout.getLineStart(first).coerceIn(0, story.length)
            val end = if (next < layout.lineCount) layout.getLineStart(next).coerceIn(start, story.length) else story.length
            result.add(ReaderPage(top, bottom, start, end))
            first = next
        }
        return result
    }

    private fun turnPage(delta: Int) {
        if (!ready || !options.paged || pages.isEmpty()) return
        val next = (pageIndex + delta).coerceIn(0, pages.lastIndex)
        if (next == pageIndex) return
        header.visibility = View.GONE
        pageIndex = next
        pageAnchor = pages[pageIndex].start
        scroll.scrollTo(0, pages[pageIndex].top)
        body.invalidate(); updateProgress(); savePosition()
    }

    private inner class ReaderScrollView : ScrollView(this@BookReaderActivity) {
        private var downX = 0f
        private var downY = 0f
        private var swiping = false
        private val slop = ViewConfiguration.get(this@BookReaderActivity).scaledTouchSlop

        override fun onInterceptTouchEvent(event: MotionEvent): Boolean {
            if (!options.paged) return super.onInterceptTouchEvent(event)
            when (event.actionMasked) {
                MotionEvent.ACTION_DOWN -> { downX = event.x; downY = event.y; swiping = false }
                MotionEvent.ACTION_MOVE -> {
                    val dx = event.x - downX; val dy = event.y - downY
                    if (!body.hasSelection() && kotlin.math.abs(dx) > slop && kotlin.math.abs(dx) > kotlin.math.abs(dy) * 1.2f) {
                        swiping = true
                        return true
                    }
                }
            }
            return false
        }

        override fun onTouchEvent(event: MotionEvent): Boolean {
            if (!options.paged) return super.onTouchEvent(event)
            when (event.actionMasked) {
                MotionEvent.ACTION_DOWN -> { downX = event.x; downY = event.y; swiping = false }
                MotionEvent.ACTION_MOVE -> if (kotlin.math.abs(event.x - downX) > slop) swiping = true
                MotionEvent.ACTION_UP -> {
                    val dx = event.x - downX
                    if (swiping && kotlin.math.abs(dx) >= dp(48)) turnPage(if (dx < 0) 1 else -1)
                    swiping = false
                }
                MotionEvent.ACTION_CANCEL -> swiping = false
            }
            return true
        }
    }

    private inner class ReaderTextView : TextView(this@BookReaderActivity) {
        private var downX = 0f
        private var downY = 0f
        private var downTime = 0L
        private var selectedOnDown = false
        override fun onDraw(canvas: Canvas) {
            if (options.paged && pages.isNotEmpty() && ready) {
                val saved = canvas.save()
                val page = pages[pageIndex]
                canvas.clipRect(0, page.top, width, page.bottom)
                super.onDraw(canvas)
                canvas.restoreToCount(saved)
            } else super.onDraw(canvas)
        }
        override fun onTouchEvent(event: MotionEvent): Boolean {
            if (event.actionMasked == MotionEvent.ACTION_DOWN) {
                downX = event.x; downY = event.y; downTime = event.eventTime; selectedOnDown = hasSelection()
            }
            val result = super.onTouchEvent(event)
            if (event.actionMasked == MotionEvent.ACTION_UP && !selectedOnDown && !hasSelection() &&
                event.eventTime - downTime < ViewConfiguration.getLongPressTimeout() &&
                kotlin.math.abs(event.x - downX) < ViewConfiguration.get(context).scaledTouchSlop &&
                kotlin.math.abs(event.y - downY) < ViewConfiguration.get(context).scaledTouchSlop) {
                header.visibility = if (header.visibility == View.VISIBLE) View.GONE else View.VISIBLE
                performClick()
            }
            return result
        }
        override fun performClick(): Boolean { super.performClick(); return true }
    }

    private fun selectionActions() = object : ActionMode.Callback {
        override fun onCreateActionMode(mode: ActionMode, menu: Menu): Boolean = true
        override fun onPrepareActionMode(mode: ActionMode, menu: Menu): Boolean {
            menu.clear()
            menu.add(0, 1, 0, "Копировать").setShowAsAction(MenuItem.SHOW_AS_ACTION_ALWAYS)
            menu.add(0, 2, 1, "Перевести").setShowAsAction(MenuItem.SHOW_AS_ACTION_ALWAYS)
            return true
        }
        override fun onActionItemClicked(mode: ActionMode, item: MenuItem): Boolean {
            val start = minOf(body.selectionStart, body.selectionEnd)
            val end = maxOf(body.selectionStart, body.selectionEnd)
            if (start < 0 || end <= start || end > story.length) return false
            val selected = story.substring(start, end).trim()
            when (item.itemId) {
                1 -> (getSystemService(CLIPBOARD_SERVICE) as ClipboardManager).setPrimaryClip(ClipData.newPlainText("Слово", selected))
                2 -> {
                    if (!selected.matches(Regex("[A-Za-z]{1,100}"))) android.widget.Toast.makeText(this@BookReaderActivity, "Выделите одно английское слово.", android.widget.Toast.LENGTH_SHORT).show()
                    else BookWordSheet(this@BookReaderActivity, selected.lowercase(java.util.Locale.ROOT)).show()
                }
                else -> return false
            }
            mode.finish()
            return true
        }
        override fun onDestroyActionMode(mode: ActionMode) = Unit
    }

    private fun showSettings(item: Book) {
        ReaderSettingsSheet(this, options, { next ->
            val anchor = if (ready) currentOffset() else pendingOffset
            val needsReflow = options.size != next.size || options.font != next.font || options.paged != next.paged
            options = next
            prefs.edit().putFloat("fontSize", next.size).putString("readerTheme", next.theme)
                .putString("readerFont", next.font).putBoolean("readerPaged", next.paged).apply()
            applyPalette()
            if (needsReflow) requestReflow(anchor)
        }, { showSource(item) }, { header.visibility = View.GONE }).show()
    }

    private fun showSource(item: Book) {
        val message = "Оригинальный английский текст: ${item.title}, ${item.author}.\n\nИсточник электронной версии: Project Gutenberg, ${item.sourceUrl}\n\nThis eBook is for the use of anyone anywhere in the United States and most other parts of the world at no cost and with almost no restrictions whatsoever. You may copy it, give it away or re-use it under the terms of the Project Gutenberg License included with this eBook or online at www.gutenberg.org. If you are not located in the United States, you will have to check the laws of the country where you are located before using this eBook.\n\nПолный исходный файл с лицензией доступен офлайн. Уровень английского указан приблизительно."
        AlertDialog.Builder(this).setTitle("Источник и условия").setMessage(message)
            .setNegativeButton("Закрыть", null)
            .setNeutralButton("Открыть сайт") { _, _ ->
                try { startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(item.sourceUrl))) }
                catch (_: Exception) { android.widget.Toast.makeText(this, "Не удалось открыть браузер.", android.widget.Toast.LENGTH_SHORT).show() }
            }
            .setPositiveButton("Текст и лицензия") { _, _ -> showOriginal(item) }.show()
    }
    private fun showOriginal(item: Book) {
        val text = label(rawText, 14f, ink).apply { setPadding(dp(20), dp(12), dp(20), dp(20)); setTextIsSelectable(true); autoLinkMask = Linkify.WEB_URLS }
        AlertDialog.Builder(this).setTitle("${item.title}: исходный файл").setView(ScrollView(this).apply { addView(text) }).setPositiveButton("Закрыть", null).show()
    }
    private fun showError(message: String) {
        val column = vertical().apply { setPadding(dp(20), dp(32), dp(20), dp(20)); setBackgroundColor(canvas) }
        column.addView(label(message, 17f, ink))
        column.addView(label("Вернуться", 16f, teal, true).apply { gravity = Gravity.CENTER; minHeight = dp(48); isClickable = true; isFocusable = true; setOnClickListener { finish() } })
        setContentView(column)
    }
    private fun dp(value: Int) = (resources.displayMetrics.density * value + .5f).toInt()
    private fun vertical() = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
    private fun label(value: String, size: Float, color: Int, bold: Boolean = false) = TextView(this).apply { text = value; textSize = size; setTextColor(color); if (bold) typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL) }
    private fun rounded(fill: Int, outline: Int) = GradientDrawable().apply { setColor(fill); cornerRadius = dp(18).toFloat(); setStroke(dp(1), outline) }
}

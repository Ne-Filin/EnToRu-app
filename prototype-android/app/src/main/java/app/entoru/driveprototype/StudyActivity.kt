package app.entoru.driveprototype

import android.app.Activity
import android.content.res.ColorStateList
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.text.InputType
import android.text.Editable
import android.text.TextWatcher
import android.util.TypedValue
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.ViewConfiguration
import android.view.accessibility.AccessibilityNodeInfo
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputMethodManager
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import org.json.JSONArray
import java.security.MessageDigest
import kotlin.math.ceil
import kotlin.math.abs

class StudyActivity : Activity() {
    private val prefs by lazy { getSharedPreferences("entoru_prototype", MODE_PRIVATE) }
    private lateinit var session: StudySession
    private lateinit var content: LinearLayout
    private lateinit var scroll: ScrollView
    private var sourceFingerprint = ""
    private var listName = "Все слова"
    private var selectedWord: Int? = null
    private var selectedChoice: Int? = null
    private var wrongPair: Int? = null
    private var typingIncorrect = false
    private var revealed = false
    private var accepted = false
    private var typingValue = ""
    private var reviewPhase: Int? = null
    private val failedWords = mutableSetOf<String>()
    private val recallAnswers = mutableMapOf<String, Boolean>()
    private val handler = Handler(Looper.getMainLooper())
    private var remainingMs = 5000L
    private var deadline = 0L
    private var resumed = false
    private var timerLabel: TextView? = null
    private val palette by lazy { AppPalettes.current(this) }
    private val ink get() = palette.canvasInk
    private val muted get() = palette.canvasDetail
    private val teal get() = palette.accent
    private val canvas get() = palette.canvas
    private val tealSurface get() = palette.softAccent
    private val red = Color.rgb(151, 47, 42)
    private val redSurface = Color.rgb(253, 237, 234)
    private val border get() = palette.border
    private val white get() = palette.surface
    private val ticker = object : Runnable {
        override fun run() {
            if (!resumed || !::session.isInitialized || session.phase != 3 || revealed || deadline == 0L) return
            val left = (deadline - SystemClock.elapsedRealtime()).coerceAtLeast(0)
            if (left == 0L) { remainingMs = 0; revealAnswer(); return }
            timerLabel?.text = "Показать перевод · ${ceil(left / 1000.0).toInt()}"
            handler.postDelayed(this, minOf(left, 250L))
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        try {
            val rawWords = prefs.getString("words", "[]") ?: "[]"
            val rawCategories = prefs.getString("categoriesLists", "[]") ?: "[]"
            reviewPhase = if (intent.hasExtra("reviewPhase")) intent.getIntExtra("reviewPhase", -1).also { require(it in 1..4) } else null
            val newWordsOnly = reviewPhase == null && intent.getBooleanExtra("newWordsOnly", false)
            val categoryId = if (reviewPhase != null) intent.getStringExtra("reviewCategoryId") else prefs.getString("activeCategory", null)
            val category = if (categoryId == null) null else (CategoryCodec.decode(JSONArray(rawCategories)).find { it.id == categoryId } ?: throw IllegalStateException("Список не найден"))
            listName = category?.name ?: "Все слова"
            val allowed = category?.words?.toSet()
            val array = JSONArray(rawWords)
            val eligible = (0 until array.length()).map { array.getJSONObject(it) }.map { StudyWord(it.getString("word"), it.getString("translation")) }.filter { allowed == null || it.word in allowed }
            if (eligible.isEmpty()) { showMessage("В выбранном списке пока нет слов. Добавьте слова и начните занятие снова."); return }
            sourceFingerprint = fingerprint(rawWords, rawCategories, categoryId) + ":${reviewPhase ?: 0}" +
                if (newWordsOnly) ":new" else ""
            val canRestore = savedInstanceState != null && savedInstanceState.getString("source") == sourceFingerprint
            val savedWords = if (canRestore) savedInstanceState?.getStringArrayList("sessionWords")
                ?: savedInstanceState?.getStringArrayList("reviewWords") else null
            val words = when {
                savedWords != null -> {
                    require(savedWords.isNotEmpty() && savedWords.distinct().size == savedWords.size)
                    savedWords.map { word -> eligible.find { it.word == word } ?: throw IllegalStateException("Список слов изменился") }
                }
                reviewPhase != null -> {
                    val now = System.currentTimeMillis()
                    eligible.filter { reviewIsDue(prefs.getLong("due:${it.word}", 0L), now) }
                }
                newWordsOnly -> eligible.filter { prefs.getInt("successes:${it.word}", 0) <= 0 }
                else -> eligible
            }
            if (words.isEmpty()) {
                if (newWordsOnly) {
                    showMessage("В этом списке нет новых слов. Выученные слова доступны в повторении по расписанию.")
                    return
                }
                val nearest = eligible.minOf { prefs.getLong("due:${it.word}", 0L) }
                val date = java.text.DateFormat.getDateTimeInstance(java.text.DateFormat.SHORT, java.text.DateFormat.SHORT).format(java.util.Date(nearest))
                showMessage("Пока нет слов, которым пора на повторение. Следующее повторение: $date."); return
            }
            session = StudySession(words, savedInstanceState?.getLong("seed") ?: System.nanoTime(), reviewPhase, if (reviewPhase != null) eligible else words)
            if (savedInstanceState != null && canRestore) {
                session.restore(savedInstanceState.getInt("phase"), savedInstanceState.getInt("index"), savedInstanceState.getIntArray("matchedWords") ?: intArrayOf(), savedInstanceState.getIntArray("matchedTranslations") ?: intArrayOf(), savedInstanceState.getIntArray("stageOrder"))
                selectedWord = savedInstanceState.getInt("selected", -1).takeIf { session.phase == 1 && it in session.batch() && it !in session.matchedWords }
                selectedChoice = savedInstanceState.getInt("choice", -1).takeIf { session.phase == 2 && it in session.choices() }
                revealed = savedInstanceState.getBoolean("revealed")
                accepted = savedInstanceState.getBoolean("accepted")
                wrongPair = savedInstanceState.getInt("wrongPair", -1).takeIf {
                    session.phase == 1 && it in session.batch() && it !in session.matchedTranslations
                }
                typingIncorrect = savedInstanceState.getBoolean("typingIncorrect")
                typingValue = savedInstanceState.getString("typing", "")
                remainingMs = savedInstanceState.getLong("remaining", 5000L).coerceIn(0L, 5000L)
                val answeredWords = savedInstanceState.getStringArrayList("recallWords") ?: arrayListOf()
                val answers = savedInstanceState.getBooleanArray("recallAnswers") ?: booleanArrayOf()
                if (answeredWords.size == answers.size) answeredWords.forEachIndexed { i, word -> recallAnswers[word] = answers[i] }
                failedWords.addAll(savedInstanceState.getStringArrayList("failedWords") ?: emptyList())
            }
            prepareScreen()
            render()
        } catch (_: Exception) { showMessage("Не удалось открыть занятие. Вернитесь и проверьте список слов.") }
    }
    override fun onResume() { super.onResume(); resumed = true; if (::session.isInitialized && session.phase == 3 && !revealed) startTimer() }
    override fun onPause() { freezeTimer(); resumed = false; super.onPause() }
    override fun onDestroy() { handler.removeCallbacks(ticker); super.onDestroy() }
    override fun onSaveInstanceState(out: Bundle) {
        if (::session.isInitialized) {
            out.putString("source", sourceFingerprint); out.putLong("seed", session.seed); out.putInt("phase", session.phase); out.putInt("index", session.index)
            out.putIntArray("matchedWords", session.matchedWords.toIntArray()); out.putIntArray("matchedTranslations", session.matchedTranslations.toIntArray())
            out.putIntArray("stageOrder", session.savedStageOrder())
            if (reviewPhase != null || intent.getBooleanExtra("newWordsOnly", false)) {
                out.putStringArrayList("sessionWords", ArrayList(session.words.map { it.word }))
            }
            out.putStringArrayList("failedWords", ArrayList(failedWords))
            out.putStringArrayList("recallWords", ArrayList(recallAnswers.keys)); out.putBooleanArray("recallAnswers", recallAnswers.values.toBooleanArray())
            out.putInt("selected", selectedWord ?: -1); out.putInt("choice", selectedChoice ?: -1); out.putBoolean("revealed", revealed); out.putBoolean("accepted", accepted)
            out.putInt("wrongPair", wrongPair ?: -1)
            out.putBoolean("typingIncorrect", typingIncorrect)
            out.putString("typing", typingValue)
            out.putLong("remaining", if (deadline != 0L) (deadline - SystemClock.elapsedRealtime()).coerceAtLeast(0) else remainingMs)
        }
        super.onSaveInstanceState(out)
    }
    private fun fingerprint(words: String, lists: String, category: String?): String = MessageDigest.getInstance("SHA-256").digest("$words\u0000$lists\u0000$category".toByteArray()).joinToString("") { "%02x".format(it) }
    private fun dp(value: Int) = (value * resources.displayMetrics.density + .5f).toInt()

    private fun shape(fill: Int, stroke: Int? = null, radius: Int = 14, strokeWidth: Int = 1) = GradientDrawable().apply {
        setColor(fill)
        cornerRadius = dp(radius).toFloat()
        if (stroke != null) setStroke(dp(strokeWidth), stroke)
    }

    private fun column() = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }

    private fun row() = LinearLayout(this).apply {
        orientation = LinearLayout.HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
    }

    private fun label(value: String, size: Float, color: Int = ink, bold: Boolean = false) = TextView(this).apply {
        text = value
        textSize = size
        setTextColor(color)
        if (bold) typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
    }

    private fun title(value: String, size: Float = 28f) = label(value, size).apply {
        typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
    }

    private fun action(value: String, primary: Boolean = false, run: () -> Unit) =
        label(value, 15f, if (primary) palette.primaryInk else teal, bold = true).apply {
            gravity = Gravity.CENTER
            background = shape(if (primary) palette.primary else tealSurface)
            pressFeedback(if (primary) palette.primaryInk else teal)
            minHeight = dp(48)
            setPadding(dp(12), dp(8), dp(12), dp(8))
            isFocusable = true
            setOnClickListener { run() }
        }

    private fun LinearLayout.place(view: View, gap: Int = 0, weight: Float = 0f) {
        addView(view, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT, weight).apply {
            topMargin = dp(gap)
        })
    }

    private fun panel(fill: Int = white, outline: Int? = border) = column().apply {
        background = shape(fill, outline, radius = 22)
        setPadding(dp(16), dp(14), dp(16), dp(14))
    }

    private fun prepareScreen() {
        @Suppress("DEPRECATION")
        run {
            window.statusBarColor = canvas
            window.navigationBarColor = canvas
            window.decorView.systemUiVisibility = View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR or View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR
        }
        content = column().apply {
            setPadding(dp(16), dp(12), dp(16), dp(20))
            isFocusableInTouchMode = true
        }
        scroll = ScrollView(this).apply {
            isFillViewport = true
            addView(content)
        }
        val root = FrameLayout(this).apply {
            setBackgroundColor(canvas)
            fitsSystemWindows = true
            addView(scroll)
        }
        setContentView(root)
        content.requestFocus()
    }

    private fun showMessage(message: String) {
        prepareScreen()
        val card = panel()
        card.place(title(if (reviewPhase == null) "Обучение" else "Повторение"))
        card.place(label(message, 16f, muted), gap = 10)
        card.place(action("Вернуться", primary = true) { finish() }, gap = 16)
        content.place(card)
    }

    private fun next(repeatCurrent: Boolean = false) {
        freezeTimer()
        session.advance(repeatCurrent)
        wrongPair = null
        typingIncorrect = false
        revealed = false
        accepted = false
        typingValue = ""
        remainingMs = 5000
        selectedWord = null
        selectedChoice = null
        render()
        animateCardChange(1)
        scroll.scrollTo(0, 0)
    }

    private fun freezeTimer() {
        if (deadline != 0L) remainingMs = (deadline - SystemClock.elapsedRealtime()).coerceAtLeast(0)
        deadline = 0
        handler.removeCallbacks(ticker)
    }

    private fun startTimer() {
        if (!resumed || revealed || session.phase != 3) return
        handler.removeCallbacks(ticker)
        if (deadline == 0L) deadline = SystemClock.elapsedRealtime() + remainingMs
        ticker.run()
    }

    private fun revealAnswer() {
        freezeTimer()
        revealed = true
        render(animateAnswer = true)
    }

    private fun animateCardChange(direction: Int) {
        // Keep the close button and progress bar stationary as the word changes.
        for (index in 2 until content.childCount) {
            AppMotion.enter(content.getChildAt(index), horizontalDp = 18 * direction)
        }
    }

    private fun render(animateAnswer: Boolean = false) {
        freezeTimer()
        timerLabel = null
        content.removeAllViews()
        addHeader()
        if (session.phase == StudySession.FINISHED) {
            val card = panel(tealSurface, null)
            card.place(title(if (reviewPhase == null) "Занятие завершено!" else "Повторение завершено!"))
            card.place(label("Ответы сохранены на телефоне. Перенести их на другое устройство можно через синхронизацию.", 15f, muted), gap = 8)
            card.place(action("К словарю", primary = true) { finish() }, gap = 18)
            content.place(card, gap = 20)
            return
        }
        val titles = listOf("Знакомство со словом", "Найдите пары", "Угадайте слово", "Вспомните слово", "Напечатайте слово")
        content.place(title(titles[session.phase]), gap = 18)
        when (session.phase) {
            0 -> introduction()
            1 -> pairs()
            2 -> guess()
            3 -> recall(animateAnswer)
            4 -> typing(animateAnswer)
        }
        if (resumed && session.phase == 3 && !revealed) startTimer()
    }

    private fun addHeader() {
        val header = row()
        val close = action("×", primary = palette.isLime) { finish() }.apply {
            setTextSize(TypedValue.COMPLEX_UNIT_DIP, 22f)
            setPadding(0, 0, 0, 0)
            contentDescription = "Закрыть занятие"
        }
        header.addView(close, LinearLayout.LayoutParams(dp(48), dp(48)))
        val info = column()
        info.place(label(if (reviewPhase == null) "Обучение" else "Повторение", 12f, teal, bold = true))
        info.place(label(listName, 14f, muted))
        header.addView(info, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply { marginStart = dp(12) })
        val count = when (session.phase) {
            1 -> "${session.matchedWords.size} из ${session.batch().size} пар"
            StudySession.FINISHED -> "Готово"
            else -> "${session.index + 1} из ${session.stageSize}"
        }
        header.addView(label(count, 13f, teal, bold = true).apply {
            gravity = Gravity.END
            setPadding(dp(8), 0, 0, 0)
        })
        content.place(header)
        val progress = android.widget.ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal).apply {
            max = session.stageSize
            this.progress = when (session.phase) {
                1 -> session.index + session.matchedWords.size
                StudySession.FINISHED -> session.stageSize
                else -> session.index + 1
            }
            progressTintList = ColorStateList.valueOf(teal)
            progressBackgroundTintList = ColorStateList.valueOf(tealSurface)
        }
        content.addView(progress, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(6)).apply { topMargin = dp(8) })
    }

    private fun wordBlock(caption: String, word: String, size: Float = 32f) = column().apply {
        gravity = Gravity.CENTER
        minimumHeight = dp(112)
        setPadding(dp(4), dp(8), dp(4), dp(8))
        place(label(caption, 13f, teal, bold = true).apply { gravity = Gravity.CENTER })
        place(title(word, size).apply { gravity = Gravity.CENTER }, gap = 6)
    }

    @Suppress("ClickableViewAccessibility")
    private fun introduction() {
        val card = panel()
        card.place(wordBlock("Слово", session.current.word, 36f), weight = 1f)
        card.addView(View(this).apply { setBackgroundColor(border) },
            LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(1)))
        card.place(wordBlock("Перевод", session.current.translation, 30f), weight = 1f)
        card.contentDescription = "${session.current.word}, ${session.current.translation}. Смахните влево для следующего слова, вправо для предыдущего."
        card.isFocusable = true
        attachCardSwipe(card)
        card.accessibilityDelegate = object : View.AccessibilityDelegate() {
            override fun onInitializeAccessibilityNodeInfo(host: View, info: AccessibilityNodeInfo) {
                super.onInitializeAccessibilityNodeInfo(host, info)
                info.addAction(AccessibilityNodeInfo.AccessibilityAction(AccessibilityNodeInfo.ACTION_SCROLL_FORWARD, "Следующее слово"))
                if (session.index > 0) info.addAction(AccessibilityNodeInfo.AccessibilityAction(AccessibilityNodeInfo.ACTION_SCROLL_BACKWARD, "Предыдущее слово"))
            }
            override fun performAccessibilityAction(host: View, action: Int, args: Bundle?): Boolean = when (action) {
                AccessibilityNodeInfo.ACTION_SCROLL_FORWARD -> { next(); true }
                AccessibilityNodeInfo.ACTION_SCROLL_BACKWARD -> previousIntroduction()
                else -> super.performAccessibilityAction(host, action, args)
            }
        }
        content.place(card, gap = 12, weight = 1f)
        content.place(label("Смахните влево для следующего слова", 14f, muted).apply { gravity = Gravity.CENTER }, gap = 12)
    }

    @Suppress("ClickableViewAccessibility")
    private fun attachCardSwipe(card: View) {
        var startX = 0f
        var startY = 0f
        var tracking = false
        val slop = ViewConfiguration.get(this).scaledTouchSlop
        fun settle() {
            tracking = false
            card.parent?.requestDisallowInterceptTouchEvent(false)
            if (android.animation.ValueAnimator.areAnimatorsEnabled()) {
                card.animate().translationX(0f).setDuration(170).setInterpolator(AppMotion.settle).start()
            } else card.translationX = 0f
        }
        card.setOnTouchListener { _, event ->
            when (event.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    startX = event.rawX
                    startY = event.rawY
                    tracking = true
                    card.animate().cancel()
                    card.alpha = 1f
                    card.translationX = 0f
                }
                MotionEvent.ACTION_MOVE -> if (tracking) {
                    val dx = event.rawX - startX
                    val dy = event.rawY - startY
                    if (abs(dy) > slop && abs(dy) > abs(dx)) settle()
                    else if (abs(dx) > slop) {
                        card.parent?.requestDisallowInterceptTouchEvent(true)
                        if (android.animation.ValueAnimator.areAnimatorsEnabled()) {
                            val resistance = if (dx > 0 && session.index == 0) .12f else .4f
                            card.translationX = (dx * resistance).coerceIn(-dp(64).toFloat(), dp(64).toFloat())
                        }
                    }
                }
                MotionEvent.ACTION_UP -> if (tracking) {
                    val dx = event.rawX - startX
                    val threshold = (card.width * .18f).coerceIn(dp(40).toFloat(), dp(72).toFloat())
                    card.parent?.requestDisallowInterceptTouchEvent(false)
                    tracking = false
                    when {
                        abs(dx) <= abs(event.rawY - startY) -> settle()
                        dx < -threshold -> next()
                        dx > threshold && session.index > 0 -> previousIntroduction()
                        else -> settle()
                    }
                }
                MotionEvent.ACTION_CANCEL, MotionEvent.ACTION_POINTER_DOWN -> settle()
            }
            true
        }
    }

    private fun previousIntroduction(): Boolean {
        if (!session.previousIntroduction()) return false
        render()
        animateCardChange(-1)
        scroll.scrollTo(0, 0)
        return true
    }

    private enum class AnswerMark(val caption: String) {
        SELECTED("Выбрано"), CORRECT("✓ Верно"), INCORRECT("× Неверно"), NEEDS_WORD("Сначала слово")
    }

    private fun answerTile(
        value: String,
        mark: AnswerMark?,
        enabled: Boolean = true,
        showCaption: Boolean = true,
        onClick: () -> Unit
    ) =
        column().apply {
            val markColor = when (mark) {
                AnswerMark.INCORRECT -> red
                AnswerMark.CORRECT -> palette.correctInk
                else -> teal
            }
            val fill = when (mark) {
                AnswerMark.INCORRECT -> if (showCaption) white else redSurface
                AnswerMark.CORRECT -> palette.correctSurface
                else -> white
            }
            background = if (mark == null) shape(fill, border) else shape(fill, markColor, strokeWidth = 3)
            pressFeedback(markColor)
            minimumHeight = dp(60)
            gravity = Gravity.CENTER
            setPadding(dp(8), dp(6), dp(8), dp(6))
            isFocusable = true
            contentDescription = if (mark == null) value else "$value, ${mark.caption}"
            val answer = label(value, 16f, ink, bold = true).apply { gravity = Gravity.CENTER }
            if (showCaption) {
                place(answer)
                place(label(mark?.caption.orEmpty(), 12f, markColor, bold = true).apply {
                    gravity = Gravity.CENTER
                    visibility = if (mark == null) View.INVISIBLE else View.VISIBLE
                    importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
                })
            } else {
                val face = FrameLayout(this@StudyActivity)
                answer.setPadding(dp(24), 0, dp(24), 0)
                face.addView(answer, FrameLayout.LayoutParams(-1, -2, Gravity.CENTER))
                if (mark != null) {
                    val symbol = label(if (mark == AnswerMark.CORRECT) "✓" else "×", 18f, markColor, bold = true).apply {
                        setTextSize(TypedValue.COMPLEX_UNIT_DIP, 18f)
                        importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
                        gravity = Gravity.CENTER
                    }
                    face.addView(symbol, FrameLayout.LayoutParams(dp(24), -2, Gravity.END or Gravity.CENTER_VERTICAL))
                }
                place(face)
            }
            setOnClickListener { onClick() }
            isEnabled = enabled
        }

    private fun pairs() {
        val grid = row().apply { gravity = Gravity.TOP }
        val words = column()
        val translations = column()
        grid.addView(words, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.MATCH_PARENT, 1f))
        grid.addView(translations, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.MATCH_PARENT, 1f).apply { marginStart = dp(8) })
        for (index in session.batch()) {
            val matched = index in session.matchedWords
            val mark = when {
                matched -> AnswerMark.CORRECT
                selectedWord == index -> AnswerMark.SELECTED
                else -> null
            }
            words.place(answerTile(session.words[index].word, mark, enabled = !matched) {
                selectedWord = index
                wrongPair = null
                render()
            }, gap = 6, weight = 1f)
        }
        for (index in session.translationOrder()) {
            val matched = index in session.matchedTranslations
            val mark = when {
                matched -> AnswerMark.CORRECT
                wrongPair == index && selectedWord == null -> AnswerMark.NEEDS_WORD
                wrongPair == index -> AnswerMark.INCORRECT
                else -> null
            }
            translations.place(answerTile(session.words[index].translation, mark, enabled = !matched) {
                val wordIndex = selectedWord
                if (wordIndex == null) {
                    wrongPair = index
                    render()
                    content.announceForAccessibility("Сначала выберите слово слева")
                    return@answerTile
                }
                val word = session.words[wordIndex].word
                if (!session.canPair(wordIndex, index)) {
                    if (reviewPhase != null) failedWords.add(word)
                    wrongPair = index
                    render()
                    content.announceForAccessibility("Неверная пара")
                } else if (reviewPhase == null || saveReview(word, word !in failedWords)) {
                    val batchStart = session.index
                    failedWords.remove(word)
                    session.pair(wordIndex, index)
                    selectedWord = null
                    wrongPair = null
                    render()
                    if (session.index != batchStart || session.phase != 1) scroll.scrollTo(0, 0)
                    content.announceForAccessibility("Верная пара")
                }
            }, gap = 6, weight = 1f)
        }
        content.place(grid, gap = 12, weight = 1f)
    }

    private fun guess() {
        val prompt = panel(tealSurface, null)
        prompt.place(wordBlock("Перевод", session.current.translation))
        content.place(prompt, gap = 12)
        for (index in session.choices()) {
            val mark = when {
                selectedChoice != index -> null
                accepted -> AnswerMark.CORRECT
                else -> AnswerMark.INCORRECT
            }
            val word = session.choiceWords[index].word
            content.place(answerTile(word, mark, enabled = !accepted, showCaption = false) {
                selectedChoice = index
                accepted = session.correctChoice(index)
                if (reviewPhase != null && !accepted) failedWords.add(session.current.word)
                render()
                val result = if (accepted) "Верно" else "Неверно"
                content.announceForAccessibility("$word, $result")
            }, gap = 8)
        }
        if (accepted) {
            content.place(action("Далее", primary = true) {
                val word = session.current.word
                if (reviewPhase == null || saveReview(word, word !in failedWords)) {
                    failedWords.remove(word)
                    next()
                }
            }, gap = 14)
        }
    }

    private fun recall(animateAnswer: Boolean) {
        val card = panel()
        card.place(wordBlock("Слово", session.current.word, 36f))
        if (revealed) {
            val answer = panel(tealSurface, null)
            answer.place(wordBlock("Перевод", session.current.translation, 30f))
            card.place(answer, gap = 8)
            if (animateAnswer) AppMotion.enter(answer, verticalDp = 8)
            val controls = row().apply { gravity = Gravity.TOP }
            controls.addView(action("Не помню") { recordRecall(false) },
                LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
            controls.addView(action("Помню", primary = true) { recordRecall(true) },
                LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply { marginStart = dp(8) })
            card.place(controls, gap = 14)
        } else {
            timerLabel = action("Показать перевод") { revealAnswer() }
            card.place(requireNotNull(timerLabel), gap = 8)
        }
        content.place(card, gap = 12)
    }

    private fun saveReview(word: String, remembered: Boolean): Boolean {
        val successes = prefs.getInt("successes:$word", 0)
        if (!(remembered && recallAnswers[word] == true)) {
            val saved = prefs.edit()
                .putLong("due:$word", ReviewSchedule.nextDue(System.currentTimeMillis(), successes, remembered))
                .putInt("successes:$word", ReviewSchedule.nextSuccesses(successes, remembered))
                .putBoolean("progressDirty:$word", true)
                .commit()
            if (!saved) {
                android.widget.Toast.makeText(this, "Не удалось сохранить ответ", android.widget.Toast.LENGTH_LONG).show()
                return false
            }
        }
        recallAnswers[word] = remembered
        return true
    }

    private fun recordRecall(remembered: Boolean) {
        if (saveReview(session.current.word, remembered)) next(repeatCurrent = !remembered)
    }

    private fun typing(animateAnswer: Boolean) {
        val prompt = panel(tealSurface, null)
        prompt.place(wordBlock("Перевод", session.current.translation))
        content.place(prompt, gap = 12)

        val answer = panel()
        if (animateAnswer) AppMotion.enter(answer, verticalDp = 8)
        val word = session.current.word
        if (revealed) {
            answer.place(wordBlock("Подсказка", word, 30f))
        } else {
            addTypingInput(answer)
        }
        if (revealed || accepted) {
            answer.place(action("Далее", primary = true) {
                if (reviewPhase == null || saveReview(word, word !in failedWords)) {
                    failedWords.remove(word)
                    next(repeatCurrent = revealed)
                }
            }, gap = 14)
        }
        content.place(answer, gap = 12)
    }

    private fun addTypingInput(answer: LinearLayout) {
        val input = EditText(this).apply {
            id = View.generateViewId()
            hint = "Английское слово"
            textSize = 18f
            setTextColor(ink)
            setHintTextColor(muted)
            setSingleLine()
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS
            imeOptions = EditorInfo.IME_ACTION_DONE
            filters = arrayOf(android.text.InputFilter.LengthFilter(100))
            minHeight = dp(52)
            setPadding(dp(12), dp(8), dp(12), dp(8))
            setText(typingValue)
            setSelection(text.length)
            isEnabled = !accepted
        }
        answer.place(label("Ваш ответ", 14f, ink, bold = true).apply { labelFor = input.id })
        answer.place(input, gap = 6)
        val status = label("", 14f, teal, bold = true).apply {
            accessibilityLiveRegion = View.ACCESSIBILITY_LIVE_REGION_POLITE
        }
        answer.place(status, gap = 6)
        fun updateFeedback() {
            val mark = when {
                accepted -> AnswerMark.CORRECT
                typingIncorrect -> AnswerMark.INCORRECT
                else -> null
            }
            val description = when (mark) {
                AnswerMark.CORRECT -> "✓ Верно"
                AnswerMark.INCORRECT -> "× Неверно. Попробуйте ещё раз."
                else -> ""
            }
            status.text = description
            status.setTextColor(if (typingIncorrect) red else teal)
            status.visibility = if (mark == null) View.GONE else View.VISIBLE
            input.background = when (mark) {
                AnswerMark.CORRECT -> shape(tealSurface, teal)
                AnswerMark.INCORRECT -> shape(redSurface, red)
                else -> shape(canvas, border)
            }
        }
        updateFeedback()
        if (accepted) {
            status.post { status.announceForAccessibility("Верно") }
            return
        }

        fun hideKeyboard() {
            (getSystemService(INPUT_METHOD_SERVICE) as InputMethodManager).hideSoftInputFromWindow(input.windowToken, 0)
        }
        val check = action("Проверить", primary = true) {
            if (session.correctTyped(typingValue)) {
                hideKeyboard()
                accepted = true
                typingIncorrect = false
                render()
            } else {
                if (reviewPhase != null) failedWords.add(session.current.word)
                typingIncorrect = true
                updateFeedback()
            }
        }
        fun updateCheck() {
            check.isEnabled = typingValue.isNotBlank()
            check.alpha = if (check.isEnabled) 1f else .55f
        }
        updateCheck()
        val buttons = row().apply { gravity = Gravity.TOP }
        buttons.addView(action("Помощь") {
            hideKeyboard()
            if (reviewPhase != null) failedWords.add(session.current.word)
            typingIncorrect = false
            revealAnswer()
        }, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
        buttons.addView(check, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply { marginStart = dp(8) })
        answer.place(buttons, gap = 12)
        input.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) = Unit
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                typingValue = s?.toString().orEmpty()
                if (typingIncorrect) {
                    typingIncorrect = false
                    updateFeedback()
                }
                updateCheck()
            }
            override fun afterTextChanged(s: Editable?) = Unit
        })
        input.setOnEditorActionListener { _, action, _ ->
            if (action != EditorInfo.IME_ACTION_DONE || !check.isEnabled) false else { check.performClick(); true }
        }
    }
}

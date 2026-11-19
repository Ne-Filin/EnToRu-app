package app.entoru.driveprototype

import android.app.Activity
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.text.InputType
import android.view.GestureDetector
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.accessibility.AccessibilityNodeInfo
import android.view.inputmethod.EditorInfo
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView
import org.json.JSONArray
import java.security.MessageDigest
import kotlin.math.ceil

class StudyActivity : Activity() {
    private val prefs by lazy { getSharedPreferences("entoru_prototype", MODE_PRIVATE) }
    private lateinit var session: StudySession
    private lateinit var content: LinearLayout
    private var sourceFingerprint = ""
    private var listName = "Все слова"
    private var selectedWord: Int? = null
    private var selectedChoice: Int? = null
    private var feedback = ""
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
    private val ink = Color.rgb(20, 29, 46)
    private val muted = Color.rgb(105, 116, 134)
    private val teal = Color.rgb(79, 115, 115)
    private val orange = Color.rgb(220, 121, 66)
    private val red = Color.rgb(194, 57, 49)
    private val border = Color.rgb(225, 227, 232)
    private val pale = Color.rgb(242, 243, 245)
    private val white = Color.WHITE
    private val ticker = object : Runnable {
        override fun run() {
            if (!resumed || !::session.isInitialized || session.phase != 3 || revealed || deadline == 0L) return
            val left = (deadline - SystemClock.elapsedRealtime()).coerceAtLeast(0)
            if (left == 0L) { remainingMs = 0; deadline = 0; revealed = true; render(); return }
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
            val categoryId = if (reviewPhase != null) intent.getStringExtra("reviewCategoryId") else prefs.getString("activeCategory", null)
            val category = if (categoryId == null) null else (CategoryCodec.decode(JSONArray(rawCategories)).find { it.id == categoryId } ?: throw IllegalStateException("Список не найден"))
            listName = category?.name ?: "Все слова"
            val allowed = category?.words?.toSet()
            val array = JSONArray(rawWords)
            val eligible = (0 until array.length()).map { array.getJSONObject(it) }.map { StudyWord(it.getString("word"), it.getString("translation")) }.filter { allowed == null || it.word in allowed }
            if (eligible.isEmpty()) { showMessage("В выбранном списке пока нет слов. Добавьте слова и начните занятие снова."); return }
            sourceFingerprint = fingerprint(rawWords, rawCategories, categoryId) + ":${reviewPhase ?: 0}"
            val canRestore = savedInstanceState != null && savedInstanceState.getString("source") == sourceFingerprint
            val savedWords = if (canRestore && reviewPhase != null) savedInstanceState?.getStringArrayList("reviewWords") else null
            val words = when {
                savedWords != null -> {
                    require(savedWords.isNotEmpty() && savedWords.distinct().size == savedWords.size)
                    savedWords.map { word -> eligible.find { it.word == word } ?: throw IllegalStateException("Список слов изменился") }
                }
                reviewPhase != null -> { val now = System.currentTimeMillis(); eligible.filter { prefs.getLong("due:${it.word}", 0L) <= now } }
                else -> eligible
            }
            if (words.isEmpty()) {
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
                feedback = savedInstanceState.getString("feedback", "")
                typingValue = savedInstanceState.getString("typing", "")
                remainingMs = savedInstanceState.getLong("remaining", 5000L).coerceIn(0L, 5000L)
                val answeredWords = savedInstanceState.getStringArrayList("recallWords") ?: arrayListOf()
                val answers = savedInstanceState.getBooleanArray("recallAnswers") ?: booleanArrayOf()
                if (answeredWords.size == answers.size) answeredWords.forEachIndexed { i, word -> recallAnswers[word] = answers[i] }
                failedWords.addAll(savedInstanceState.getStringArrayList("failedWords") ?: emptyList())
            }
            @Suppress("DEPRECATION")
            run { window.statusBarColor = white; window.navigationBarColor = white; window.decorView.systemUiVisibility = View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR or View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR }
            content = column().apply { setPadding(dp(16), dp(12), dp(16), dp(14)); setBackgroundColor(white) }
            val root = FrameLayout(this).apply { setBackgroundColor(white); fitsSystemWindows = true; addView(content) }
            setContentView(root)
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
            if (reviewPhase != null) out.putStringArrayList("reviewWords", ArrayList(session.words.map { it.word }))
            out.putStringArrayList("failedWords", ArrayList(failedWords))
            out.putStringArrayList("recallWords", ArrayList(recallAnswers.keys)); out.putBooleanArray("recallAnswers", recallAnswers.values.toBooleanArray())
            out.putInt("selected", selectedWord ?: -1); out.putInt("choice", selectedChoice ?: -1); out.putBoolean("revealed", revealed); out.putBoolean("accepted", accepted)
            out.putString("feedback", feedback); out.putString("typing", typingValue); out.putLong("remaining", if (deadline != 0L) (deadline - SystemClock.elapsedRealtime()).coerceAtLeast(0) else remainingMs)
        }
        super.onSaveInstanceState(out)
    }
    private fun fingerprint(words: String, lists: String, category: String?): String = MessageDigest.getInstance("SHA-256").digest("$words\u0000$lists\u0000$category".toByteArray()).joinToString("") { "%02x".format(it) }
    private fun dp(n: Int) = (n * resources.displayMetrics.density + .5f).toInt()
    private fun shape(fill: Int, stroke: Int? = null, radius: Int = 12, strokeWidth: Int = 1) = GradientDrawable().apply { setColor(fill); cornerRadius = dp(radius).toFloat(); if (stroke != null) setStroke(dp(strokeWidth), stroke) }
    private fun column() = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
    private fun row() = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
    private fun label(value: String, size: Float, color: Int = ink, bold: Boolean = false) = TextView(this).apply { text = value; textSize = size; setTextColor(color); if (bold) typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL) }
    private fun action(value: String, fill: Int, color: Int, outline: Int? = null, run: () -> Unit) = label(value, 17f, color, true).apply {
        gravity = Gravity.CENTER; background = shape(fill, outline); minHeight = dp(48); setPadding(dp(12), dp(5), dp(12), dp(5)); isClickable = true; isFocusable = true; setOnClickListener { run() }
    }
    private fun showMessage(message: String) { val c = column().apply { setPadding(dp(20), dp(32), dp(20), dp(20)) }; c.addView(label(message, 18f)); c.addView(action("Вернуться", teal, white) { finish() }); setContentView(c) }
    private fun next(repeatCurrent: Boolean = false) { freezeTimer(); session.advance(repeatCurrent); feedback = ""; revealed = false; accepted = false; typingValue = ""; remainingMs = 5000; selectedWord = null; selectedChoice = null; render() }
    private fun freezeTimer() { if (deadline != 0L) remainingMs = (deadline - SystemClock.elapsedRealtime()).coerceAtLeast(0); deadline = 0; handler.removeCallbacks(ticker) }
    private fun startTimer() { if (!resumed || revealed || session.phase != 3) return; handler.removeCallbacks(ticker); if (deadline == 0L) deadline = SystemClock.elapsedRealtime() + remainingMs; ticker.run() }
    private fun revealAnswer() { freezeTimer(); revealed = true; render() }

    private fun render() {
        freezeTimer()
        content.removeAllViews()
        val header = row()
        header.addView(action("×", white, ink, border) { finish() }, LinearLayout.LayoutParams(dp(48), dp(48)))
        val info = column().apply { setPadding(dp(12), 0, 0, 0) }
        val infoRow = row()
        infoRow.addView(label(listName, 14f, muted).apply { maxLines = 1 }, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
        val count = if (session.phase == 1) "${session.matchedWords.size} из ${session.batch().size} пар" else if (session.phase < StudySession.FINISHED) "${session.index + 1} из ${session.stageSize}" else "Готово"
        infoRow.addView(label(count, 14f, muted))
        info.addView(infoRow)
        val progress = android.widget.ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal).apply { max = session.stageSize; setProgress(if (session.phase == 1) session.index + session.matchedWords.size else if (session.phase == StudySession.FINISHED) session.stageSize else session.index + 1); progressTintList = android.content.res.ColorStateList.valueOf(teal); progressBackgroundTintList = android.content.res.ColorStateList.valueOf(pale) }
        info.addView(progress, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(5)).apply { topMargin = dp(5) })
        header.addView(info, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
        content.addView(header)
        if (session.phase == StudySession.FINISHED) {
            content.addView(label(if (reviewPhase == null) "Занятие завершено!" else "Повторение завершено!", 24f, ink, true).apply { gravity = Gravity.CENTER }, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f))
            content.addView(label("Ответы сохранены на телефоне. Для отправки на другое устройство нажмите синхронизацию.", 16f, muted))
            content.addView(action("К словарю", orange, white) { finish() }, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(52)).apply { topMargin = dp(12) }); return
        }
        val titles = listOf("ЗНАКОМСТВО СО СЛОВОМ", "НАЙДИТЕ ПАРЫ", "УГАДАЙТЕ СЛОВО", "ВСПОМНИТЕ СЛОВО", "НАПЕЧАТАЙТЕ СЛОВО")
        content.addView(label(titles[session.phase], 14f, muted, true).apply { gravity = Gravity.CENTER }, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(46)))
        when (session.phase) { 0 -> introduction(); 1 -> pairs(); 2 -> guess(); 3 -> recall(); 4 -> typing() }
        if (resumed && session.phase == 3 && !revealed) startTimer()
    }
    private fun bigText(value: String, size: Float = 27f, serif: Boolean = false) = label(value, size).apply {
        gravity = Gravity.CENTER; setPadding(dp(16), dp(8), dp(16), dp(8)); maxLines = 8
        if (serif) typeface = Typeface.create("serif", Typeface.NORMAL)
        setAutoSizeTextTypeUniformWithConfiguration(18, size.toInt(), 1, android.util.TypedValue.COMPLEX_UNIT_SP)
    }
    private fun splitCard(top: View, bottom: View): LinearLayout {
        val card = column().apply { background = shape(white, border); clipToOutline = true }
        card.addView(top, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f))
        card.addView(View(this).apply { setBackgroundColor(border) }, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(1)))
        card.addView(bottom, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f))
        content.addView(card, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f))
        return card
    }
    @Suppress("ClickableViewAccessibility")
    private fun introduction() {
        val card = splitCard(bigText(session.current.word, 36f, true), bigText(session.current.translation, 30f))
        val detector = GestureDetector(this, object : GestureDetector.SimpleOnGestureListener() {
            override fun onDown(e: MotionEvent): Boolean = true
            override fun onFling(e1: MotionEvent?, e2: MotionEvent, velocityX: Float, velocityY: Float): Boolean {
                val start = e1 ?: return false; val dx = e2.x - start.x; val dy = e2.y - start.y
                if (kotlin.math.abs(dx) < dp(60) || kotlin.math.abs(dx) <= kotlin.math.abs(dy)) return false
                if (dx < 0) next() else if (session.previousIntroduction()) { feedback = ""; render() }
                return true
            }
        })
        card.contentDescription = "${session.current.word}, ${session.current.translation}. Смахните влево для следующего слова, вправо для предыдущего."
        card.isFocusable = true
        card.setOnTouchListener { _, event -> detector.onTouchEvent(event); true }
        card.accessibilityDelegate = object : View.AccessibilityDelegate() {
            override fun onInitializeAccessibilityNodeInfo(host: View, info: AccessibilityNodeInfo) { super.onInitializeAccessibilityNodeInfo(host, info); info.addAction(AccessibilityNodeInfo.AccessibilityAction(AccessibilityNodeInfo.ACTION_SCROLL_FORWARD, "Следующее слово")); if (session.index > 0) info.addAction(AccessibilityNodeInfo.AccessibilityAction(AccessibilityNodeInfo.ACTION_SCROLL_BACKWARD, "Предыдущее слово")) }
            override fun performAccessibilityAction(host: View, action: Int, args: Bundle?): Boolean = when (action) { AccessibilityNodeInfo.ACTION_SCROLL_FORWARD -> { next(); true }; AccessibilityNodeInfo.ACTION_SCROLL_BACKWARD -> { if (session.previousIntroduction()) { render(); true } else false }; else -> super.performAccessibilityAction(host, action, args) }
        }
        content.addView(label("Смахните влево или вправо", 14f, muted).apply { gravity = Gravity.CENTER }, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(44)))
    }
    private fun pairs() {
        if (feedback.isNotEmpty()) content.addView(label(feedback, 14f, if (feedback.startsWith("Верно")) teal else orange).apply { gravity = Gravity.CENTER })
        val grid = row().apply { gravity = Gravity.FILL_VERTICAL }
        val left = column(); val right = column()
        grid.addView(left, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.MATCH_PARENT, 1f))
        grid.addView(right, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.MATCH_PARENT, 1f).apply { leftMargin = dp(10) })
        fun cell(column: LinearLayout, text: String, matched: Boolean, selected: Boolean, run: () -> Unit) {
            val item = action(text, if (matched) pale else white, if (matched) muted else ink, if (selected) orange else border, run).apply { maxLines = 3; setAutoSizeTextTypeUniformWithConfiguration(14, 20, 1, android.util.TypedValue.COMPLEX_UNIT_SP); isEnabled = !matched; alpha = 1f; contentDescription = "$text${if (matched) ", пара найдена" else if (selected) ", выбрано" else ""}" }
            column.addView(item, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f).apply { bottomMargin = dp(8) })
        }
        session.batch().forEach { i -> cell(left, session.words[i].word, i in session.matchedWords, selectedWord == i) { selectedWord = i; feedback = ""; render() } }
        session.translationOrder().forEach { i -> cell(right, session.words[i].translation, i in session.matchedTranslations, false) {
            val selected = selectedWord
            if (selected == null) { feedback = "Сначала выберите слово"; render() }
            else if (session.canPair(selected, i)) {
                val word = session.words[selected].word
                if (reviewPhase == null || saveReview(word, word !in failedWords)) {
                    failedWords.remove(word); session.pair(selected, i); selectedWord = null; feedback = ""; render()
                }
            } else { if (reviewPhase != null) failedWords.add(session.words[selected].word); feedback = "Попробуйте ещё раз"; render() }
        } }
        content.addView(grid, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f))
    }
    private fun guess() {
        val body = column()
        body.addView(bigText(session.current.translation, 34f, true).apply { background = shape(white, border) }, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f))
        val options = column().apply { setPadding(0, dp(12), 0, 0) }
        session.choices().forEach { i ->
            val chosen = selectedChoice == i
            val item = action(session.choiceWords[i].word, if (chosen && accepted) pale else white, ink, border) {
                if (!accepted) { selectedChoice = i; accepted = session.correctChoice(i); if (reviewPhase != null && !accepted) failedWords.add(session.current.word); render() }
            }.apply { gravity = Gravity.CENTER; maxLines = 2; setAutoSizeTextTypeUniformWithConfiguration(14, 20, 1, android.util.TypedValue.COMPLEX_UNIT_SP); background = shape(if (chosen && accepted) pale else white, if (chosen) if (accepted) teal else red else border, strokeWidth = if (chosen) 3 else 1); contentDescription = "${session.choiceWords[i].word}${if (chosen) if (accepted) ", верно" else ", неверно" else ""}" }
            options.addView(item, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f).apply { bottomMargin = dp(6) })
        }
        body.addView(options, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f))
        content.addView(body, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f))
        if (accepted) content.addView(action("Далее  →", orange, white) {
            val word = session.current.word
            if (reviewPhase == null || saveReview(word, word !in failedWords)) { failedWords.remove(word); next() }
        }, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(52)).apply { topMargin = dp(8) })
    }
    private fun recall() {
        val bottom = FrameLayout(this)
        if (revealed) bottom.addView(bigText(session.current.translation, 30f), FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT))
        else {
            val show = action("Показать перевод", white, teal, border) { revealAnswer() }
            timerLabel = show
            bottom.addView(show, FrameLayout.LayoutParams(FrameLayout.LayoutParams.WRAP_CONTENT, dp(50), Gravity.CENTER))
        }
        splitCard(bigText(session.current.word, 36f, true), bottom)
        if (revealed) {
            val controls = row()
            controls.addView(action("Не помню", white, ink, border) { recordRecall(false) }, LinearLayout.LayoutParams(0, dp(52), 1f))
            controls.addView(action("Помню", orange, white) { recordRecall(true) }, LinearLayout.LayoutParams(0, dp(52), 1f).apply { leftMargin = dp(10) })
            content.addView(controls, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(52)).apply { topMargin = dp(12) })
        }
    }
    private fun saveReview(word: String, remembered: Boolean): Boolean {
        val successes = prefs.getInt("successes:$word", 0)
        if (!(remembered && recallAnswers[word] == true) && !prefs.edit().putLong("due:$word", ReviewSchedule.nextDue(System.currentTimeMillis(), successes, remembered)).putInt("successes:$word", ReviewSchedule.nextSuccesses(successes, remembered)).putBoolean("progressDirty:$word", true).commit()) { feedback = "Не удалось сохранить ответ"; android.widget.Toast.makeText(this, feedback, android.widget.Toast.LENGTH_LONG).show(); return false }
        recallAnswers[word] = remembered
        return true
    }
    private fun recordRecall(remembered: Boolean) {
        if (saveReview(session.current.word, remembered)) next(repeatCurrent = !remembered)
    }
    private fun typing() {
        val bottom = column().apply { gravity = Gravity.CENTER; setPadding(dp(16), dp(8), dp(16), dp(8)) }
        if (revealed) bottom.addView(bigText(session.current.word, 30f))
        val input = EditText(this).apply { hint = "Английское слово"; textSize = 19f; setSingleLine(); inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS; imeOptions = EditorInfo.IME_ACTION_DONE; filters = arrayOf(android.text.InputFilter.LengthFilter(100)); setText(typingValue); setSelection(text.length); isEnabled = !accepted; addTextChangedListener(object : android.text.TextWatcher { override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) = Unit; override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) { typingValue = s?.toString() ?: "" }; override fun afterTextChanged(s: android.text.Editable?) = Unit }) }
        if (!revealed) bottom.addView(input, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT))
        if (feedback.isNotEmpty()) bottom.addView(label(feedback, 16f, if (accepted) teal else orange))
        val buttons = row().apply { setPadding(0, dp(10), 0, 0) }
        buttons.addView(action("Помощь", white, ink, border) { (getSystemService(INPUT_METHOD_SERVICE) as android.view.inputmethod.InputMethodManager).hideSoftInputFromWindow(input.windowToken, 0); if (reviewPhase != null) failedWords.add(session.current.word); revealed = true; feedback = ""; render() }, LinearLayout.LayoutParams(0, dp(52), 1f))
        buttons.addView(action(if (revealed || accepted) "Далее" else "Проверить", orange, white) {
            if (revealed || accepted) {
                val word = session.current.word
                if (reviewPhase == null || saveReview(word, word !in failedWords)) { failedWords.remove(word); next(repeatCurrent = revealed) }
            } else if (session.correctTyped(typingValue)) { (getSystemService(INPUT_METHOD_SERVICE) as android.view.inputmethod.InputMethodManager).hideSoftInputFromWindow(input.windowToken, 0); accepted = true; feedback = "Верно"; render() } else { if (reviewPhase != null) failedWords.add(session.current.word); feedback = "Пока неверно. Попробуйте ещё раз."; input.error = feedback }
        }, LinearLayout.LayoutParams(0, dp(52), 1f).apply { leftMargin = dp(10) })
        bottom.addView(buttons)
        splitCard(bigText(session.current.translation, 34f, true), bottom)
    }
}

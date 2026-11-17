package app.entoru.driveprototype

import android.app.Activity
import android.os.Bundle
import android.text.InputType
import android.view.Gravity
import android.view.View
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import org.json.JSONArray
import java.security.MessageDigest

class StudyActivity : Activity() {
    private val prefs by lazy { getSharedPreferences("entoru_prototype", MODE_PRIVATE) }
    private lateinit var session: StudySession
    private lateinit var content: LinearLayout
    private var sourceFingerprint = ""
    private var listName = "Все слова"
    private var selectedWord: Int? = null
    private var feedback = ""
    private var revealed = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        try {
            val rawWords = prefs.getString("words", "[]") ?: "[]"
            val rawCategories = prefs.getString("categoriesLists", "[]") ?: "[]"
            val categoryId = prefs.getString("activeCategory", null)
            val category = if (categoryId == null) null else (CategoryCodec.decode(JSONArray(rawCategories)).find { it.id == categoryId }
                ?: throw IllegalStateException("Выбранный список не найден. Вернитесь и выберите список снова."))
            listName = category?.name ?: "Все слова"
            val allowed = category?.words?.toSet()
            val array = JSONArray(rawWords)
            val words = (0 until array.length()).map { array.getJSONObject(it) }.map { StudyWord(it.getString("word"), it.getString("translation")) }.filter { allowed == null || it.word in allowed }
            if (words.isEmpty()) { showMessage("В выбранном списке пока нет слов. Добавьте слова и начните занятие снова."); return }
            sourceFingerprint = fingerprint(rawWords, rawCategories, categoryId)
            val seed = savedInstanceState?.getLong("seed") ?: System.nanoTime()
            session = StudySession(words, seed)
            if (savedInstanceState != null && savedInstanceState.getString("source") == sourceFingerprint) {
                session.restore(savedInstanceState.getInt("phase"), savedInstanceState.getInt("index"), savedInstanceState.getIntArray("matchedWords") ?: intArrayOf(), savedInstanceState.getIntArray("matchedTranslations") ?: intArrayOf())
                selectedWord = savedInstanceState.getInt("selected", -1).takeIf { it in session.batchOrEmpty() && it !in session.matchedWords }
                revealed = savedInstanceState.getBoolean("revealed")
                feedback = savedInstanceState.getString("feedback", "")
            }
            content = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(20), dp(24), dp(20), dp(24)) }
            setContentView(ScrollView(this).apply { isFillViewport = true; addView(content) })
            render()
        } catch (_: Exception) { showMessage("Не удалось открыть занятие. Вернитесь и проверьте список слов.") }
    }

    private fun StudySession.batchOrEmpty() = if (phase == 1) batch() else emptyList()
    private fun fingerprint(words: String, lists: String, category: String?): String = MessageDigest.getInstance("SHA-256").digest("$words\u0000$lists\u0000$category".toByteArray()).joinToString("") { "%02x".format(it) }
    private fun dp(value: Int) = (value * resources.displayMetrics.density).toInt()
    private fun text(value: String, size: Float = 16f): TextView = TextView(this).apply { text = value; textSize = size; setPadding(0, dp(8), 0, dp(8)) }
    private fun button(label: String, action: () -> Unit): Button = Button(this).apply { text = label; isAllCaps = false; setOnClickListener { action() } }
    private fun showMessage(message: String) {
        val layout = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(20), dp(24), dp(20), dp(24)) }
        layout.addView(text(message, 18f)); layout.addView(button("Вернуться") { finish() }); setContentView(layout)
    }
    override fun onSaveInstanceState(outState: Bundle) {
        if (::session.isInitialized) {
            outState.putString("source", sourceFingerprint); outState.putLong("seed", session.seed)
            outState.putInt("phase", session.phase); outState.putInt("index", session.index)
            outState.putIntArray("matchedWords", session.matchedWords.toIntArray()); outState.putIntArray("matchedTranslations", session.matchedTranslations.toIntArray())
            outState.putInt("selected", selectedWord ?: -1); outState.putBoolean("revealed", revealed); outState.putString("feedback", feedback)
        }
        super.onSaveInstanceState(outState)
    }
    private fun next() { session.advance(); feedback = ""; revealed = false; selectedWord = null; render() }
    private fun render() {
        content.removeAllViews()
        content.addView(button("← К словарю") { finish() })
        content.addView(text("Занятие · $listName", 23f))
        if (session.phase == StudySession.FINISHED) {
            content.addView(text("Занятие завершено!", 21f))
            content.addView(text("Изучено слов: ${session.words.size}. Результаты этапа «Вспомни» сохранены на телефоне. Для отправки на другое устройство нажмите синхронизацию в словаре."))
            content.addView(button("Вернуться к словарю") { finish() })
            return
        }
        val titles = listOf("Ознакомление", "Найди пары", "Догадайся", "Вспомни", "Напечатай")
        content.addView(text("Этап ${session.phase + 1} из 5 · ${titles[session.phase]}", 19f))
        val progress = if (session.phase == 1) minOf(session.index + session.matchedWords.size + 1, session.words.size) else session.index + 1
        content.addView(text("Слово $progress из ${session.words.size}", 14f))
        when (session.phase) {
            0 -> showIntroduction()
            1 -> showPairs()
            2 -> showGuess()
            3 -> showRecall()
            4 -> showTyping()
        }
    }
    private fun showIntroduction() {
        content.addView(text("Прочитайте слово и его перевод.", 15f))
        content.addView(text(session.current.word, 26f))
        content.addView(text(session.current.translation, 21f))
        content.addView(button(if (session.index == session.words.lastIndex) "Перейти к парам" else "Следующее слово") { next() })
    }
    private fun showPairs() {
        content.addView(text("Выберите английское слово слева, затем его перевод справа. В каждой группе до пяти слов.", 15f))
        if (feedback.isNotEmpty()) content.addView(text(feedback, 15f))
        val row = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.TOP }
        val left = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        val right = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        row.addView(left, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
        row.addView(right, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
        session.batch().filterNot { it in session.matchedWords }.forEach { index ->
            left.addView(button((if (selectedWord == index) "✓ " else "") + session.words[index].word) { selectedWord = index; feedback = "Теперь выберите перевод."; render() })
        }
        session.translationOrder().filterNot { it in session.matchedTranslations }.forEach { index ->
            right.addView(button(session.words[index].translation) {
                val chosen = selectedWord
                when {
                    chosen == null -> { feedback = "Сначала выберите слово слева."; render() }
                    session.pair(chosen, index) -> { selectedWord = null; feedback = if (session.phase == 1) "Верно!" else ""; render() }
                    else -> { feedback = "Пока не совпало. Попробуйте другой перевод."; render() }
                }
            })
        }
        content.addView(row)
    }
    private fun showGuess() {
        content.addView(text("Выберите английское слово для перевода:", 15f))
        content.addView(text(session.current.translation, 23f))
        if (session.words.size == 1) content.addView(text("В списке одно слово, поэтому вариант один.", 14f))
        if (feedback.isNotEmpty()) content.addView(text(feedback, 15f))
        session.choices().forEach { index -> content.addView(button(session.words[index].word) {
            if (session.correctChoice(index)) next() else { feedback = "Пока неверно. Попробуйте ещё раз."; render() }
        }) }
    }
    private fun showRecall() {
        content.addView(text("Вспомните перевод и оцените себя.", 15f))
        content.addView(text(session.current.word, 26f))
        if (revealed) content.addView(text(session.current.translation, 21f))
        else content.addView(button("Показать перевод") { revealed = true; render() })
        content.addView(button("Помню") { recordRecall(true) })
        content.addView(button("Не помню") { recordRecall(false) })
    }
    private fun recordRecall(remembered: Boolean) {
        val word = session.current.word
        val successes = prefs.getInt("successes:$word", 0)
        val editor = prefs.edit().putLong("due:$word", ReviewSchedule.nextDue(System.currentTimeMillis(), successes, remembered))
            .putInt("successes:$word", ReviewSchedule.nextSuccesses(successes, remembered)).putBoolean("progressDirty:$word", true)
        if (!editor.commit()) { feedback = "Не удалось сохранить ответ. Попробуйте ещё раз."; content.addView(text(feedback)); return }
        next()
    }
    private fun showTyping() {
        content.addView(text("Напечатайте английское слово.", 15f))
        content.addView(text(session.current.translation, 23f))
        if (feedback.isNotEmpty()) content.addView(text(feedback, 15f))
        val input = EditText(this).apply { hint = "Английское слово"; isSingleLine = true; inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS; filters = arrayOf(android.text.InputFilter.LengthFilter(100)) }
        content.addView(input)
        content.addView(button("Проверить") {
            if (session.correctTyped(input.text.toString())) next() else { feedback = "Пока неверно. Попробуйте ещё раз."; render() }
        })
        content.addView(button("Показать ответ") { feedback = "Ответ: ${session.current.word}. Напечатайте его ниже."; render() })
    }
}

package app.entoru.driveprototype

import android.app.Activity
import android.app.Dialog
import android.content.res.ColorStateList
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.ColorDrawable
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.RippleDrawable
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.view.Window
import android.view.WindowManager
import android.widget.Button
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast

class GrammarLessonActivity : Activity() {
    private val progress by lazy { GrammarProgress(this) }
    private lateinit var session: GrammarSession
    private lateinit var screen: LinearLayout
    private var bodyScroll: ScrollView? = null
    private var activePrompt: Int? = null
    private var rejectedOption: String? = null
    private var theoryDialog: Dialog? = null
    private val theoryLists by lazy { TheoryListFlow(this) }

    private val palette by lazy { AppPalettes.current(this) }
    private val canvas get() = palette.canvas
    private val ink get() = palette.canvasInk
    private val muted get() = palette.canvasDetail
    private val teal get() = palette.accent
    private val tint get() = palette.softAccent
    private val border get() = palette.border
    private val red = Color.rgb(151, 47, 42)
    private val redTint = Color.rgb(253, 237, 234)
    private val white get() = palette.surface
    private val cardRadius = 20
    private val cardInset = 12
    private val cardInnerRadius = cardRadius - cardInset
    private val theoryColors by lazy { listOf(
        teal to tint,
        Color.rgb(137, 66, 36) to Color.rgb(249, 232, 216),
        Color.rgb(53, 77, 115) to Color.rgb(231, 238, 247)
    ) }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val lesson = GrammarCourse.find(intent.getStringExtra("lessonId"))
        val block = lesson?.let { GrammarCourse.blockFor(it) }
        if (lesson == null || (block != null && lesson == block.review && GrammarCourse.levelOf(lesson) == GrammarLevel.BEGINNER && !progress.canReview(block))) {
            finish()
            return
        }
        @Suppress("DEPRECATION")
        run {
            window.statusBarColor = canvas
            window.navigationBarColor = canvas
            window.decorView.systemUiVisibility = View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR or View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR
        }
        val saved = progress.load(lesson)
        session = if (saved != null && (!saved.finished || savedInstanceState != null)) saved else GrammarSession(lesson)
        if (session !== saved && !progress.save(session)) showSaveError()
        activePrompt = savedInstanceState?.getInt("matchPrompt", -1)?.takeIf { it >= 0 }
        rejectedOption = savedInstanceState?.getString("matchError")

        screen = column()
        val root = FrameLayout(this).apply {
            fitsSystemWindows = true
            setBackgroundColor(canvas)
            addView(screen, FrameLayout.LayoutParams(-1, -1, Gravity.TOP or Gravity.CENTER_HORIZONTAL))
            addOnLayoutChangeListener { _, left, _, right, _, _, _, _, _ ->
                val width = minOf(dp(600), right - left)
                if (width > 0 && screen.layoutParams.width != width) {
                    screen.layoutParams = (screen.layoutParams as FrameLayout.LayoutParams).apply { this.width = width }
                }
            }
        }
        setContentView(root)
        render()
        savedInstanceState?.let { savedState ->
            val scrollY = savedState.getInt("lessonScroll")
            bodyScroll?.let { scroll -> scroll.post { scroll.scrollTo(0, scrollY) } }
            root.post {
                if (isFinishing || isDestroyed) return@post
                if (savedState.getBoolean("theoryShowing")) showTheory()
                savedState.getBundle("theoryListDraft")?.let { draft ->
                    theoryLists.restore(draft, lesson.theoryBefore.values.mapNotNull { it.vocabulary })
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        theoryLists.onResume()
    }

    override fun onDestroy() {
        theoryLists.dismiss()
        theoryDialog?.dismiss()
        super.onDestroy()
    }

    override fun onSaveInstanceState(outState: Bundle) {
        outState.putInt("matchPrompt", activePrompt ?: -1)
        outState.putString("matchError", rejectedOption)
        outState.putInt("lessonScroll", bodyScroll?.scrollY ?: 0)
        outState.putBoolean("theoryShowing", theoryDialog?.isShowing == true)
        outState.putBundle("theoryListDraft", theoryLists.state())
        super.onSaveInstanceState(outState)
    }

    private fun save(next: GrammarAttempt, keepScroll: Boolean = false, revealFeedback: Boolean = false) {
        if (next == session.attempt) return
        val updated = GrammarSession(session.lesson, next)
        if (!progress.save(updated)) {
            showSaveError()
            return
        }
        val pageChanged = session.attempt.step != next.step || session.attempt.theoryPending != next.theoryPending
        if (pageChanged || next.checked) {
            activePrompt = null
            rejectedOption = null
        }
        session = updated
        render(keepScroll, revealFeedback)
        if (pageChanged) bodyScroll?.let { AppMotion.enter(it, horizontalDp = 16) }
    }

    private fun showSaveError() {
        Toast.makeText(this, "Не удалось сохранить ход урока. Попробуйте ещё раз.", Toast.LENGTH_LONG).show()
    }

    private fun render(keepScroll: Boolean = false, revealFeedback: Boolean = false) {
        val previousScroll = if (keepScroll) bodyScroll?.scrollY ?: 0 else 0
        screen.removeAllViews()
        screen.addView(header())
        val content = column().apply { setPadding(dp(16), dp(10), dp(16), dp(18)) }
        val scroll = ScrollView(this).apply {
            isFillViewport = false
            scrollBarStyle = View.SCROLLBARS_INSIDE_OVERLAY
            addView(content, FrameLayout.LayoutParams(-1, -2))
        }
        bodyScroll = scroll
        screen.addView(scroll, LinearLayout.LayoutParams(-1, 0, 1f))
        val displayed = session
        when {
            displayed.finished -> {
                renderResult(content)
                val footer = footer()
                footer.place(button("К занятиям", primary = true) { finish() })
                footer.place(button("Пройти ещё раз") {
                    if (session === displayed) save(GrammarAttempt())
                }, 8)
            }
            displayed.theory != null -> {
                content.place(card().apply { addTheory(displayed.theory, cardInnerRadius) })
                footer().place(button("К заданиям", primary = true) {
                    if (session === displayed) save(displayed.next())
                })
            }
            else -> {
                renderTask(content, requireNotNull(displayed.task))
                val checked = displayed.attempt.checked
                footer().place(button(
                    if (checked) "Далее" else "Проверить",
                    primary = true,
                    enabled = checked || displayed.canCheck
                ) {
                    if (session === displayed) {
                        if (checked) save(displayed.next())
                        else save(displayed.check(), revealFeedback = true)
                    }
                })
            }
        }
        if (revealFeedback && displayed.attempt.checked) AppMotion.enter(content.getChildAt(content.childCount - 1), verticalDp = 8)
        if (revealFeedback || keepScroll) scroll.post {
            if (scroll === bodyScroll) {
                if (revealFeedback) scroll.scrollTo(0, (content.height - scroll.height).coerceAtLeast(0))
                else scroll.scrollTo(0, previousScroll)
            }
        }
    }

    private fun header(): View = column().apply {
        setPadding(dp(16), dp(8), dp(16), dp(6))
        val row = row()
        row.addView(iconButton(R.drawable.ic_ui_back, "Вернуться к занятиям", teal, shape(white, 14, border)) { finish() },
            LinearLayout.LayoutParams(dp(48), dp(48)))
        val titles = column().apply {
            place(label(GrammarCourse.blockFor(session.lesson)?.title ?: "Ситуационная практика", 13f, muted))
            place(label(session.lesson.title, 17f, bold = true))
        }
        row.addView(titles, LinearLayout.LayoutParams(0, -2, 1f).apply { marginStart = dp(10) })
        if (session.theory == null && (!GrammarCourse.isReview(session.lesson) || GrammarCourse.levelOf(session.lesson) == GrammarLevel.ELEMENTARY)) {
            row.addView(button("Теория") { showTheory() }, LinearLayout.LayoutParams(-2, -2).apply { marginStart = dp(6) })
        }
        place(row)
    }

    private fun footer() = column().also {
        it.setPadding(dp(16), dp(8), dp(16), dp(12))
        screen.addView(it, LinearLayout.LayoutParams(-1, -2))
    }

    private fun LinearLayout.addTheory(theory: GrammarTheory, innerRadius: Int) {
        place(title(theory.title))
        place(label(theory.introduction, 16f).apply { setLineSpacing(dp(3).toFloat(), 1f) }, 8)
        theory.vocabulary?.let { set ->
            place(column().apply {
                background = shape(tint, innerRadius)
                setPadding(dp(12), dp(10), dp(12), dp(12))
                place(label(set.title, 17f, teal, bold = true))
                place(button("Создать список слов", primary = true, radius = innerRadius) { theoryLists.show(set) }, 8)
            }, 12)
        }
        for ((index, section) in theory.sections.withIndex()) {
            val (marker, surface) = theoryColors[index % theoryColors.size]
            val group = column().apply {
                background = shape(surface, innerRadius)
                setPadding(dp(12), dp(10), dp(12), dp(12))
                place(label(section.marker, 17f, marker, bold = true))
                if (section.explanation.isNotBlank()) {
                    place(label(section.explanation, 15f).apply { setLineSpacing(dp(3).toFloat(), 1f) }, 6)
                }
                for (example in section.examples) {
                    place(label(example.english, 17f, marker, bold = true), 10)
                    place(label(example.russian, 14f, muted), 1)
                }
            }
            place(group, 12)
        }
    }

    private fun showTheory() {
        val dialog = Dialog(this)
        theoryDialog = dialog
        dialog.setOnDismissListener { if (theoryDialog === dialog) theoryDialog = null }
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE)
        val outerRadius = 24
        val inset = 14
        val innerRadius = outerRadius - inset
        val notes = column().apply {
            session.lesson.theoryBefore.values.forEachIndexed { index, theory ->
                if (index > 0) place(View(this@GrammarLessonActivity).apply {
                    minimumHeight = dp(1)
                    setBackgroundColor(border)
                }, 16)
                place(column().apply { addTheory(theory, innerRadius) }, if (index == 0) 0 else 14)
            }
        }
        val form = column().apply {
            background = shape(white, outerRadius)
            clipToOutline = true
            setPadding(dp(inset), dp(inset), dp(inset), dp(inset))
            place(label("Теория", 16f, muted, bold = true))
            addView(ScrollView(this@GrammarLessonActivity).apply {
                scrollBarStyle = View.SCROLLBARS_INSIDE_OVERLAY
                addView(notes, FrameLayout.LayoutParams(-1, -2))
            }, LinearLayout.LayoutParams(-1, 0, 1f).apply { topMargin = dp(8) })
            place(button("Закрыть", primary = true, radius = innerRadius) { dialog.dismiss() }, 12)
        }
        dialog.setContentView(form)
        dialog.window?.apply {
            AppMotion.dialog(this)
            setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))
            addFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND)
            setDimAmount(.32f)
        }
        dialog.show()
        val display = resources.displayMetrics
        val width = screen.width.takeIf { it > 0 } ?: display.widthPixels
        val height = screen.height.takeIf { it > 0 } ?: display.heightPixels
        dialog.window?.setLayout(minOf(dp(440), width - dp(32)), minOf(dp(640), height - dp(32)))
    }

    private fun renderTask(content: LinearLayout, task: GrammarTask) {
        val status = if (session.retrying) "Повтор задания ${session.taskNumber} из ${session.total}"
            else "Задание ${session.taskNumber} из ${session.total}"
        content.place(label(status, 14f, teal, bold = true))
        content.place(progressTrack(), 6)
        val prompt = card().apply {
            place(label(task.instruction, 16f, bold = true))
            if (task.kind == GrammarTaskKind.ORDER) place(sentenceSlots(task), 8)
            else task.example?.let { place(title(it, 26f), 8) }
            task.hint?.let { place(label(it, 15f, muted), 5) }
        }
        content.place(prompt, 14)
        when (task.kind) {
            GrammarTaskKind.CHOICE -> showChoices(content, task)
            GrammarTaskKind.MATCH -> showMatching(content, task)
            GrammarTaskKind.ORDER -> showWordBank(content, task)
        }
        if (session.attempt.checked) {
            val success = session.correct
            val feedbackInk = if (success) palette.correctInk else red
            content.place(card(if (success) palette.correctSurface else redTint, feedbackInk).apply {
                val feedback = when {
                    success -> "Верно"
                    session.attempt.pairMistake -> "Пары собраны после ошибки"
                    else -> "Правильный ответ"
                }
                place(label(feedback, 16f, feedbackInk, bold = true))
                place(label(task.answerText(task.correctAnswer), 18f, bold = true), 4)
                place(label(task.translation, 15f, muted), 4)
                place(label(task.explanation, 15f), 8)
                accessibilityLiveRegion = View.ACCESSIBILITY_LIVE_REGION_POLITE
            }, 14)
        }
    }

    private fun progressTrack() = row().apply {
        background = shape(tint, 4)
        val filled = if (session.retrying) session.total else session.taskNumber
        addView(View(this@GrammarLessonActivity).apply { background = shape(teal, 4) },
            LinearLayout.LayoutParams(0, dp(5), filled.toFloat()))
        if (filled < session.total) addView(View(this@GrammarLessonActivity),
            LinearLayout.LayoutParams(0, dp(5), (session.total - filled).toFloat()))
        importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS
    }

    private fun showChoices(content: LinearLayout, task: GrammarTask) {
        val checked = session.attempt.checked
        for (option in task.options) {
            val selected = option.id in session.attempt.draft
            val highlight = when {
                !checked -> null
                option.id in task.correctAnswer -> AnswerHighlight.CORRECT
                else -> AnswerHighlight.INCORRECT
            }
            val choice = button(option.label, selected = selected, enabled = !checked, highlight = highlight) {
                save(session.choose(option.id), keepScroll = true)
            }
            if (checked) {
                val symbol = if (highlight == AnswerHighlight.CORRECT) "✓" else "×"
                val result = if (highlight == AnswerHighlight.CORRECT) "верный вариант" else "неверный вариант"
                choice.text = "${option.label}  $symbol"
                choice.contentDescription = "${option.label}, $result"
            }
            content.place(choice, 8)
        }
    }

    private fun showMatching(content: LinearLayout, task: GrammarTask) {
        val draft = session.attempt.draft.ifEmpty { List(task.matchPrompts.size) { "" } }
        val matched = draft.indices.filter { draft[it].isNotEmpty() &&
            task.optionLabel(draft[it]) == task.optionLabel(task.correctAnswer[it]) }
        val choosing = !session.attempt.checked
        val promptIndex = activePrompt?.takeIf { it in task.matchPrompts.indices && it !in matched }
        val hint = label("Нажмите элемент слева, затем подходящий вариант справа.", 14f, muted).apply {
            accessibilityLiveRegion = View.ACCESSIBILITY_LIVE_REGION_POLITE
        }
        content.place(hint, 10)
        val grid = row().apply { gravity = Gravity.TOP }
        val prompts = column()
        for ((index, prompt) in task.matchPrompts.withIndex()) {
            val paired = index in matched
            prompts.place(pairTile(prompt, paired, selected = choosing && promptIndex == index, enabled = choosing && !paired) {
                activePrompt = index
                rejectedOption = null
                render(keepScroll = true)
            }, 6)
        }
        val options = column()
        for (option in task.options) {
            val paired = matched.any { draft[it] == option.id }
            options.place(pairTile(option.label, paired, wrong = choosing && rejectedOption == option.id, enabled = choosing && !paired) {
                if (promptIndex == null) {
                    hint.text = "Сначала выберите форму слева."
                    return@pairTile
                }
                val next = session.pair(promptIndex, option.id)
                if (next.draft != session.attempt.draft) {
                    activePrompt = null
                    rejectedOption = null
                    save(next, keepScroll = true)
                    screen.announceForAccessibility("Верная пара")
                } else {
                    rejectedOption = option.id
                    if (next == session.attempt) render(keepScroll = true)
                    else save(next, keepScroll = true)
                    screen.announceForAccessibility("Неверная пара")
                }
            }, 6)
        }
        grid.addView(prompts, LinearLayout.LayoutParams(0, -2, 1f))
        grid.addView(options, LinearLayout.LayoutParams(0, -2, 1f).apply { marginStart = dp(8) })
        content.place(grid)
    }

    private fun pairTile(value: String, paired: Boolean, selected: Boolean = false, wrong: Boolean = false, enabled: Boolean, action: () -> Unit): Button {
        val highlight = when {
            paired -> AnswerHighlight.CORRECT
            wrong -> AnswerHighlight.ERROR_OUTLINE
            selected -> AnswerHighlight.SELECTION_OUTLINE
            else -> null
        }
        return button(if (paired) "$value  ✓" else value, selected = selected, enabled = enabled, highlight = highlight, action = action).apply {
            minHeight = dp(58)
            contentDescription = when {
                paired -> "$value, верная пара"
                wrong -> "$value, неверная пара"
                selected -> "$value, выбрано"
                else -> value
            }
        }
    }

    private fun sentenceSlots(task: GrammarTask) = WrappingRow(this).apply {
        val draft = session.attempt.draft
        for (index in task.options.indices) {
            val word = draft.getOrNull(index)
            val slot = column().apply {
                if (word == null) {
                    place(View(this@GrammarLessonActivity).apply {
                        minimumHeight = dp(48)
                        importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
                    })
                } else {
                    val value = task.optionLabel(word)
                    place(button(value, selected = true, enabled = !session.attempt.checked, radius = cardInnerRadius) {
                        save(session.removeWord(word), keepScroll = true)
                    }.apply {
                        textSize = 17f
                        setPadding(dp(3), dp(6), dp(3), dp(6))
                        contentDescription = if (session.attempt.checked) value else "$value, убрать из предложения"
                    })
                }
                place(View(this@GrammarLessonActivity).apply {
                    minimumHeight = dp(2)
                    setBackgroundColor(if (word == null) muted else teal)
                    importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
                }, 2)
            }
            val slotWidth = if (word == null) dp(45) else {
                val probe = label(task.optionLabel(word), 17f, bold = true)
                (probe.paint.measureText(probe.text.toString()).toInt() + dp(16)).coerceAtLeast(dp(45))
            }
            val group = row().apply {
                gravity = Gravity.BOTTOM
                addView(slot, LinearLayout.LayoutParams(slotWidth, -2))
                if (index in task.commasAfter) {
                    addView(label(",", 22f, bold = true).apply {
                        gravity = Gravity.CENTER_VERTICAL
                        minHeight = dp(52)
                    }, LinearLayout.LayoutParams(-2, -2))
                }
            }
            addView(group, android.view.ViewGroup.LayoutParams(-2, -2))
        }
        addView(label(task.punctuation, 22f, bold = true).apply {
            gravity = Gravity.CENTER_VERTICAL
            minHeight = dp(52)
        }, android.view.ViewGroup.LayoutParams(-2, -2))
    }

    private fun showWordBank(content: LinearLayout, task: GrammarTask) {
        val draft = session.attempt.draft
        if (session.attempt.checked) return
        val tiles = WrappingRow(this)
        task.options.forEach { option ->
            val inSentence = option.id in draft
            val probe = label(option.label, 15f, bold = true)
            val tileWidth = (probe.paint.measureText(option.label).toInt() + dp(20)).coerceAtLeast(dp(56))
            tiles.addView(button(if (inSentence) "" else option.label, enabled = !inSentence) {
                save(session.addWord(option.id), keepScroll = true)
            }.apply {
                setPadding(dp(4), dp(8), dp(4), dp(8))
                if (inSentence) importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
                minWidth = dp(56)
            }, android.view.ViewGroup.LayoutParams(tileWidth, -2))
        }
        content.place(tiles, 12)
    }

    private fun renderResult(content: LinearLayout) {
        content.place(card(tint, null).apply {
            place(title(if (GrammarCourse.isReview(session.lesson)) "Повторение завершено" else "Занятие пройдено"))
            place(label("${session.attempt.firstTryCorrect} из ${session.total} с первой попытки", 20f, teal, bold = true), 10)
        })
        content.place(card().apply {
            place(label("Краткая памятка", 16f, bold = true))
            place(label(session.lesson.reminder, 16f), 8)
        }, 12)
    }

    private fun dp(n: Int) = (n * resources.displayMetrics.density + .5f).toInt()
    private fun column() = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
    private fun row() = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
    private fun LinearLayout.place(view: View, top: Int = 0) =
        addView(view, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(top) })

    private fun shape(fill: Int, radius: Int, edge: Int? = null) = GradientDrawable().apply {
        setColor(fill)
        cornerRadius = dp(radius).toFloat()
        if (edge != null) setStroke(dp(1), edge)
    }
    private fun card(fill: Int = white, edge: Int? = border) = column().apply {
        background = shape(fill, cardRadius, edge)
        setPadding(dp(cardInset), dp(cardInset), dp(cardInset), dp(cardInset))
    }
    private fun label(value: String, size: Float, color: Int = ink, bold: Boolean = false) = TextView(this).apply {
        text = value
        textSize = size
        setTextColor(color)
        if (bold) typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
    }
    private fun title(value: String, size: Float = 28f) = label(value, size, bold = true)
    private enum class AnswerHighlight { SELECTION_OUTLINE, CORRECT, INCORRECT, ERROR_OUTLINE }

    private fun button(
        value: String, primary: Boolean = false, selected: Boolean = false, enabled: Boolean = true,
        highlight: AnswerHighlight? = null, radius: Int = 14, action: () -> Unit
    ) =
        Button(this).apply {
            text = value
            textSize = 15f
            isAllCaps = false
            minWidth = 0
            minimumWidth = 0
            minHeight = dp(48)
            gravity = Gravity.CENTER
            setPadding(dp(10), dp(8), dp(10), dp(8))
            typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
            val tone = when {
                highlight == AnswerHighlight.CORRECT -> palette.correctInk
                highlight == AnswerHighlight.INCORRECT || highlight == AnswerHighlight.ERROR_OUTLINE -> red
                primary -> if (enabled) palette.primaryInk else palette.disabledActionInk
                enabled || selected -> teal
                else -> muted
            }
            val fill = when (highlight) {
                AnswerHighlight.CORRECT -> palette.correctSurface
                AnswerHighlight.INCORRECT -> redTint
                AnswerHighlight.SELECTION_OUTLINE, AnswerHighlight.ERROR_OUTLINE -> white
                null -> when {
                    primary -> if (enabled) palette.primary else palette.disabledAction
                    selected || !enabled -> tint
                    else -> white
                }
            }
            val edge = when {
                primary -> null
                highlight != null -> tone
                selected -> teal
                else -> border
            }
            setTextColor(tone)
            background = RippleDrawable(ColorStateList.valueOf((teal and 0xffffff) or 0x22000000), shape(fill, radius, edge), null)
            stateListAnimator = null
            isEnabled = enabled
            isSelected = selected
            setOnClickListener { action() }
        }
}

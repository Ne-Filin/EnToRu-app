package app.entoru.driveprototype

import android.app.Activity
import android.app.Dialog
import android.content.Intent
import android.content.res.ColorStateList
import android.graphics.Typeface
import android.graphics.drawable.ColorDrawable
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.text.InputFilter
import android.view.Gravity
import android.view.View
import android.view.Window
import android.view.WindowManager
import android.widget.CheckBox
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

internal class TheoryListFlow(private val activity: Activity) {
    private val store = VocabularyStore(activity.getSharedPreferences("entoru_prototype", Activity.MODE_PRIVATE))
    private val drafts = activity.getSharedPreferences("entoru_grammar", Activity.MODE_PRIVATE)
    private val palette = AppPalettes.current(activity)
    private val dialogs = mutableSetOf<Dialog>()
    private var closing = false
    private var draft: Draft? = null
    private var refreshPreview: (() -> Unit)? = null

    private data class Draft(
        val set: LessonWordSet,
        val id: String,
        var name: String,
        val selection: MutableSet<Int>,
        val extraCopy: Boolean
    )

    fun show(set: LessonWordSet) {
        try {
            val saved = readDraft(set)
            if (saved != null) {
                showPreview(saved)
                return
            }
            val created = store.theoryList(set.id)
            if (created == null) newPreview(set, extraCopy = false) else showExisting(set, created)
        } catch (error: Exception) {
            Toast.makeText(activity, error.message ?: "Не удалось открыть список слов.", Toast.LENGTH_LONG).show()
        }
    }

    fun onResume() { refreshPreview?.invoke() }

    fun dismiss() {
        closing = true
        dialogs.toList().forEach(Dialog::dismiss)
    }

    fun state(): Bundle? = draft?.let { current ->
        Bundle().apply {
            putString("set", current.set.id)
            putString("id", current.id)
            putString("name", current.name)
            putIntArray("selection", current.selection.toIntArray())
            putBoolean("extraCopy", current.extraCopy)
        }
    }

    fun restore(state: Bundle, sets: Collection<LessonWordSet>) {
        val set = sets.find { it.id == state.getString("set") } ?: return
        val id = state.getString("id") ?: return
        val selected = (state.getIntArray("selection") ?: intArrayOf()).toMutableSet()
        showPreview(Draft(set, id, state.getString("name", set.title), selected, state.getBoolean("extraCopy")))
    }

    private fun readDraft(set: LessonWordSet): Draft? {
        val raw = drafts.getString("theoryDraft:${set.id}", null) ?: return null
        return runCatching {
            val json = JSONObject(raw)
            val saved = json.getJSONArray("selection")
            val selected = (0 until saved.length()).map { saved.getInt(it) }.toMutableSet()
            Draft(set, json.getString("id"), json.getString("name"), selected, json.getBoolean("extraCopy"))
        }.getOrNull()
    }

    private fun saveDraft(current: Draft): Boolean {
        val json = JSONObject().put("id", current.id).put("name", current.name)
            .put("selection", JSONArray(current.selection.toList())).put("extraCopy", current.extraCopy)
        return drafts.edit().putString("theoryDraft:${current.set.id}", json.toString()).commit()
    }

    private fun newPreview(set: LessonWordSet, extraCopy: Boolean) {
        val selection = set.words.indices.filterTo(linkedSetOf()) { dictionaryForm(set.words[it].english) != null }
        showPreview(Draft(set, UUID.randomUUID().toString(), set.title, selection, extraCopy))
    }

    private fun showPreview(current: Draft) {
        draft = current
        val card = Card("Создать список слов", scroll = true)
        val name = EditText(activity).apply {
            id = View.generateViewId()
            isSingleLine = true
            textSize = 17f
            setTextColor(palette.title)
            filters = arrayOf(InputFilter.LengthFilter(60))
            setText(current.name)
            setPadding(dp(12), dp(6), dp(12), dp(6))
            minimumHeight = dp(48)
            background = shape(palette.canvas, 10, palette.border)
            addTextChangedListener(object : android.text.TextWatcher {
                override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) = Unit
                override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) { current.name = s.toString() }
                override fun afterTextChanged(s: android.text.Editable?) = Unit
            })
        }
        card.body.addView(text("Название списка", 14f).apply { labelFor = name.id })
        card.body.place(name, 5)
        val count = text("", 15f, palette.accent, bold = true).apply {
            accessibilityLiveRegion = View.ACCESSIBILITY_LIVE_REGION_POLITE
        }
        card.body.place(count, 12)
        val skipped = current.set.words.count { dictionaryForm(it.english) == null }
        if (skipped > 0) card.body.place(text("Пропущено: $skipped. В словарь можно добавить только отдельные английские слова.", 14f, palette.detail), 6)
        val rows = column()
        card.body.place(rows, 6)
        val message = text("", 14f, palette.accent).apply {
            visibility = View.GONE
            accessibilityLiveRegion = View.ACCESSIBILITY_LIVE_REGION_POLITE
        }
        card.footer.place(message, 4)
        val synchronize = card.action("Синхронизировать") {
            if (saveDraft(current)) {
                activity.startActivity(Intent(activity, MainActivity::class.java).putExtra("startSync", true))
            } else {
                showMessage(message, "Не удалось сохранить выбранные слова для повтора. Попробуйте ещё раз.")
            }
        }
        val save = card.action("Создать список", primary = true) { }
        card.action("Отмена") { card.dialog.dismiss() }

        var shown = emptyMap<String, String>()
        var ready = false
        var saving = false
        fun updateActions() {
            count.text = "Выбрано: ${current.selection.size} из ${current.set.words.size - skipped}"
            save.isEnabled = ready && !saving && current.selection.isNotEmpty()
            save.alpha = if (save.isEnabled) 1f else .55f
        }
        fun refresh() {
            try {
                shown = store.translations()
                ready = store.canCreateList()
                showMessage(message, if (ready) null else TheoryListNeedsSync().message)
                synchronize.visibility = if (ready) View.GONE else View.VISIBLE
                rows.removeAllViews()
                current.set.words.forEachIndexed { index, entry ->
                    val form = dictionaryForm(entry.english)
                    val previous = form?.let(shown::get)
                    val row = row().apply {
                        background = shape(palette.canvas, 10)
                        setPadding(dp(8), dp(7), dp(10), dp(7))
                    }
                    val check = CheckBox(activity).apply {
                        buttonTintList = ColorStateList.valueOf(palette.accent)
                        isEnabled = form != null
                        isChecked = form != null && index in current.selection
                        contentDescription = entry.english
                        setOnCheckedChangeListener { _, checked ->
                            if (checked) current.selection.add(index) else current.selection.remove(index)
                            updateActions()
                        }
                    }
                    row.addView(check, LinearLayout.LayoutParams(dp(48), dp(48)))
                    val labels = column().apply {
                        addView(text(entry.english, 17f, bold = true))
                        addView(text(entry.russian, 15f, palette.detail))
                        val note = when {
                            form == null -> "Фраза пропущена"
                            previous == null -> null
                            previous == entry.russian -> "Уже есть в словаре"
                            else -> "Используется перевод из словаря: $previous"
                        }
                        if (note != null) place(text(note, 14f, palette.accent), 3)
                    }
                    row.addView(labels, LinearLayout.LayoutParams(0, -2, 1f))
                    if (form != null) row.setOnClickListener { check.isChecked = !check.isChecked }
                    rows.place(row, 6)
                }
            } catch (_: Exception) {
                ready = false
                synchronize.visibility = View.VISIBLE
                showMessage(message, "Не удалось прочитать словарь. Синхронизируйте данные и попробуйте снова.")
            }
            updateActions()
        }

        fun submit(allowSameName: Boolean) {
            if (saving || !ready || current.selection.isEmpty() || !card.dialog.isShowing) return
            saving = true
            updateActions()
            try {
                val selected = current.set.words.filterIndexed { index, _ -> index in current.selection }
                val result = store.createTheoryList(TheoryListRequest(current.set.id, current.id, current.name, selected,
                    shown, current.extraCopy, allowSameName))
                card.dialog.dismiss()
                showSuccess(result)
            } catch (_: TheoryListSameName) {
                val prompt = Card("Такое название уже есть")
                prompt.body.addView(text("Можно изменить название или создать отдельный список с таким же именем.", 16f))
                prompt.action("Создать отдельный список", primary = true) { prompt.dialog.dismiss(); submit(true) }
                prompt.action("Изменить название") { prompt.dialog.dismiss(); name.requestFocus() }
                prompt.show()
            } catch (error: TheoryListAlreadyCreated) {
                card.dialog.dismiss()
                showExisting(current.set, error.list)
            } catch (error: TheoryListPreviewChanged) {
                refresh()
                showMessage(message, error.message)
            } catch (error: Exception) {
                if (error is TheoryListNeedsSync) refresh()
                showMessage(message, error.message ?: "Не удалось сохранить список.")
            } finally {
                saving = false
                updateActions()
            }
        }

        save.setOnClickListener { submit(false) }
        card.onDismiss = {
            if (draft === current) {
                if (!closing) drafts.edit().remove("theoryDraft:${current.set.id}").apply()
                draft = null
                refreshPreview = null
            }
        }
        refreshPreview = ::refresh
        refresh()
        card.show()
    }

    private fun showExisting(set: LessonWordSet, existing: CategoryList) {
        val card = Card("Список уже создан")
        card.body.addView(text(existing.name, 18f, bold = true))
        card.action("Открыть", primary = true) { card.dialog.dismiss(); openList(existing.id) }
        card.action("Создать ещё один") { card.dialog.dismiss(); newPreview(set, extraCopy = true) }
        card.action("Отмена") { card.dialog.dismiss() }
        card.show()
    }

    private fun showSuccess(result: TheoryListResult) {
        val card = Card("Список создан")
        card.body.addView(text(result.list.name, 20f, bold = true))
        card.body.place(text("Новых слов: ${result.added}\nИз словаря: ${result.reused}", 16f), 8)
        card.body.place(text("Сохранено на телефоне. Чтобы отправить изменения на Google Диск, нажмите «Синхронизировать» в настройках.",
            14f, palette.detail), 8)
        card.action("Открыть список", primary = true) { card.dialog.dismiss(); openList(result.list.id) }
        card.action("Продолжить урок") { card.dialog.dismiss() }
        card.show()
    }

    private fun openList(id: String) {
        activity.startActivity(Intent(activity, MainActivity::class.java)
            .putExtra("openWordsScreen", true).putExtra("showStudyForCategory", id))
    }

    private inner class Card(title: String, private val scroll: Boolean = false) {
        val dialog = Dialog(activity)
        val body = column()
        val footer = column()
        var onDismiss: (() -> Unit)? = null
        private val surface = column().apply {
            background = shape(palette.surface, 24)
            clipToOutline = true
            setPadding(dp(14), dp(14), dp(14), dp(14))
            isFocusableInTouchMode = true
            addView(text(title, 23f, bold = true))
            if (scroll) {
                val area = ScrollView(activity).apply { addView(body, LinearLayout.LayoutParams(-1, -2)) }
                addView(area, LinearLayout.LayoutParams(-1, 0, 1f).apply { topMargin = dp(12) })
            } else place(body, 12)
            place(footer, 6)
        }

        fun action(title: String, primary: Boolean = false, run: () -> Unit): TextView {
            val fill = if (primary) palette.primary else palette.surface
            val ink = if (primary) palette.primaryInk else palette.accent
            val button = text(title, 16f, ink, bold = true).apply {
                gravity = Gravity.CENTER
                minimumHeight = dp(48)
                setPadding(dp(8), dp(8), dp(8), dp(8))
                background = shape(fill, 10, if (primary) null else palette.border)
                isFocusable = true
                pressFeedback(ink)
                setOnClickListener { run() }
            }
            footer.place(button, 6)
            return button
        }

        fun show() {
            dialog.requestWindowFeature(Window.FEATURE_NO_TITLE)
            dialog.setContentView(surface)
            dialog.window?.apply {
                AppMotion.dialog(this)
                setBackgroundDrawable(ColorDrawable(android.graphics.Color.TRANSPARENT))
                addFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND)
                setDimAmount(.32f)
                setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE or WindowManager.LayoutParams.SOFT_INPUT_STATE_ALWAYS_HIDDEN)
            }
            surface.requestFocus()
            dialogs.add(dialog)
            dialog.setOnDismissListener { dialogs.remove(dialog); onDismiss?.invoke() }
            dialog.show()
            val display = activity.resources.displayMetrics
            dialog.window?.setLayout(minOf(dp(440), display.widthPixels - dp(32)),
                if (scroll) minOf(dp(650), (display.heightPixels * .83f).toInt()) else -2)
        }
    }

    private fun showMessage(view: TextView, message: String?) {
        view.text = message.orEmpty()
        view.visibility = if (message.isNullOrEmpty()) View.GONE else View.VISIBLE
    }
    private fun dp(value: Int) = (activity.resources.displayMetrics.density * value + .5f).toInt()
    private fun column() = LinearLayout(activity).apply { orientation = LinearLayout.VERTICAL }
    private fun row() = LinearLayout(activity).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
    private fun LinearLayout.place(view: View, top: Int = 0) = addView(view, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(top) })
    private fun text(value: String, size: Float, color: Int = palette.title, bold: Boolean = false) = TextView(activity).apply {
        text = value
        textSize = size
        setTextColor(color)
        if (bold) typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
    }
    private fun shape(fill: Int, radius: Int, border: Int? = null) = GradientDrawable().apply {
        setColor(fill)
        cornerRadius = dp(radius).toFloat()
        if (border != null) setStroke(dp(1), border)
    }
}

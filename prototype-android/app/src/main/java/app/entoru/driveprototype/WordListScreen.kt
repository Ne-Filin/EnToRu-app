package app.entoru.driveprototype

import android.app.Activity
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.text.Editable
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
import org.json.JSONObject

/** The list itself is supplied by MainActivity, which owns all word mutations. */
class WordListScreen(
    private val activity: Activity,
    title: String,
    initialQuery: String,
    private val onAdd: () -> Unit,
    private val onEdit: (JSONObject) -> Unit,
    private val onDelete: (JSONObject) -> Unit,
    private val onManage: (() -> Unit)? = null,
    onStudy: (() -> Unit)? = null,
    onReview: (() -> Unit)? = null
) {
    private val palette = AppPalettes.current(activity)
    private val ink = palette.title
    private val muted = palette.detail
    private val teal = palette.accent
    private val border = palette.border
    private val pale = palette.softAccent
    private val rows = vertical()
    private val count = label("", 13f, muted)
    private val headingTitle = label(title, 25f, ink, true).apply { maxLines = 2 }
    private val message = label("", 14f, muted)
    private val studyActions = if (onStudy != null && onReview != null) horizontal().apply {
        addView(button("Учить", palette.primary, palette.primaryInk, action = onStudy), LinearLayout.LayoutParams(0, dp(48), 1f))
        addView(button("Повторить", pale, teal, action = onReview), LinearLayout.LayoutParams(0, dp(48), 1f).apply { marginStart = dp(8) })
    } else null
    private var items = emptyList<JSONObject>()
    private val search: EditText
    val view: View
    val query: String get() = search.text.toString()

    init {
        val screen = vertical().apply { setPadding(dp(16), dp(12), dp(16), 0); setBackgroundColor(palette.canvas) }
        val heading = horizontal()
        heading.addView(activity.iconButton(R.drawable.ic_ui_back, "Назад к спискам", ink, shape(palette.surface, border)) {
            activity.finish()
        }, LinearLayout.LayoutParams(dp(48), dp(48)))
        val headingText = vertical().apply { setPadding(dp(12), 0, dp(8), 0) }
        headingText.addView(headingTitle)
        headingText.addView(count)
        heading.addView(headingText, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
        if (onManage != null) heading.addView(
            activity.iconButton(R.drawable.ic_ui_more, "Управление списком", palette.utilityInk, shape(palette.utility), onManage),
            LinearLayout.LayoutParams(dp(48), dp(48)).apply { marginEnd = dp(6) }
        )
        heading.addView(activity.iconButton(R.drawable.ic_ui_add, "Добавить слово", palette.utilityInk, shape(palette.utility), onAdd),
            LinearLayout.LayoutParams(dp(48), dp(48)))
        screen.addView(heading)
        studyActions?.let { screen.addView(it, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(12) }) }

        val searchLine = horizontal().apply { background = shape(palette.surface, border); setPadding(dp(14), 0, dp(14), 0) }
        searchLine.addView(ImageView(activity).apply { setImageResource(R.drawable.ic_ui_search); setColorFilter(muted); importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO }, LinearLayout.LayoutParams(dp(20), dp(20)))
        search = EditText(activity).apply {
            hint = "Поиск слова или перевода"; setHintTextColor(muted); setTextColor(ink); textSize = 15f
            setSingleLine(); imeOptions = EditorInfo.IME_ACTION_SEARCH; background = null; setPadding(0, 0, 0, 0)
            contentDescription = "Поиск слова или перевода"; setText(initialQuery)
        }
        searchLine.addView(search, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.MATCH_PARENT, 1f).apply { leftMargin = dp(10) })
        screen.addView(searchLine, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(50)).apply { topMargin = dp(18) })
        val scroll = ScrollView(activity).apply { isFillViewport = true; addView(rows) }
        screen.addView(scroll, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f).apply { topMargin = dp(12) })
        search.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) = Unit
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) = renderRows()
            override fun afterTextChanged(s: Editable?) = Unit
        })
        val root = FrameLayout(activity).apply { fitsSystemWindows = true; setBackgroundColor(palette.canvas) }
        root.addView(screen, FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT, Gravity.TOP or Gravity.CENTER_HORIZONTAL))
        root.addOnLayoutChangeListener { _, left, _, right, _, _, _, _, _ ->
            val width = minOf(dp(600), right - left)
            if (screen.layoutParams.width != width) screen.layoutParams = (screen.layoutParams as FrameLayout.LayoutParams).apply { this.width = width }
        }
        view = root
    }

    fun update(words: List<JSONObject>, error: String? = null) {
        items = words
        message.text = error ?: ""
        count.text = "${words.size} ${plural(words.size)}"
        studyActions?.visibility = if (words.isEmpty() || error != null) View.GONE else View.VISIBLE
        renderRows()
    }
    fun updateTitle(title: String) { headingTitle.text = title }

    private fun renderRows() {
        rows.removeAllViews()
        if (message.text.isNotEmpty()) {
            rows.addView(message.apply { (parent as? android.view.ViewGroup)?.removeView(this); setPadding(dp(4), dp(16), dp(4), dp(16)) })
            return
        }
        val q = query.trim()
        val filtered = items.filter { it.optString("word").contains(q, true) || it.optString("translation").contains(q, true) }
        if (filtered.isEmpty()) {
            rows.addView(label(if (q.isEmpty()) "В этом списке пока нет слов. Добавьте первое слово с помощью кнопки +." else "По вашему запросу ничего не найдено.", 15f, muted).apply { setPadding(dp(4), dp(20), dp(4), dp(20)) })
            return
        }
        filtered.forEach { item ->
            val card = vertical().apply { background = shape(palette.surface, border); setPadding(dp(16), dp(14), dp(16), dp(12)) }
            card.addView(label(item.optString("word"), 20f, ink, true))
            card.addView(label(item.optString("translation"), 16f, muted).apply { setPadding(0, dp(4), 0, 0) })
            val controls = horizontal().apply { gravity = Gravity.END or Gravity.CENTER_VERTICAL }
            controls.addView(button("Изменить", pale, teal) { onEdit(item) }, LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, dp(42)))
            controls.addView(button("Удалить", palette.surface, muted, border) { onDelete(item) }, LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, dp(42)).apply { leftMargin = dp(8) })
            card.addView(controls, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(42)).apply { topMargin = dp(12) })
            rows.addView(card, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { bottomMargin = dp(10) })
        }
    }

    private fun dp(n: Int) = (n * activity.resources.displayMetrics.density + .5f).toInt()
    private fun shape(fill: Int, stroke: Int? = null) = GradientDrawable().apply { setColor(fill); cornerRadius = dp(12).toFloat(); if (stroke != null) setStroke(dp(1), stroke) }
    private fun vertical() = LinearLayout(activity).apply { orientation = LinearLayout.VERTICAL }
    private fun horizontal() = LinearLayout(activity).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
    private fun label(value: String, size: Float, color: Int, bold: Boolean = false) = TextView(activity).apply { text = value; textSize = size; setTextColor(color); if (bold) typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL) }
    private fun button(value: String, fill: Int, color: Int, outline: Int? = null, action: () -> Unit) = label(value, 14f, color, true).apply { gravity = Gravity.CENTER; background = shape(fill, outline); setPadding(dp(14), 0, dp(14), 0); isClickable = true; isFocusable = true; setOnClickListener { action() } }
    private fun plural(n: Int) = if (n % 100 in 11..14) "слов" else when (n % 10) { 1 -> "слово"; in 2..4 -> "слова"; else -> "слов" }
}

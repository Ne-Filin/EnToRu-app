package app.entoru.driveprototype

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.view.View
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView

internal class WordListCard(
    context: Context,
    private val palette: AppPalette,
    private val name: String,
    private val progress: ListProgress,
    dueCount: Int,
    onOpen: () -> Unit,
    onMenu: (() -> Unit)?,
    onLearn: () -> Unit,
    onReview: () -> Unit,
    onAdd: () -> Unit,
    onHold: OnLongClickListener?
) : LinearLayout(context) {
    private val widthDp = resources.configuration.screenWidthDp.coerceAtMost(600)
    private val compact = widthDp < 380
    private val cardRadius = if (compact) 23 else 27
    private val inset = if (compact) 12 else 15
    private val buttonRadius = cardRadius - inset
    private val buttonHeight = if (compact) 48 else 52
    private val utilityWidth = if (compact) 44 else 52
    private val gap = if (compact) 6 else 8
    private var menu: FrameLayout? = null
    private var menuFace: FrameLayout? = null
    private var menuIcon: ImageView? = null

    init {
        orientation = VERTICAL
        setPadding(dp(inset), dp(inset), dp(inset), dp(inset))
        elevation = resources.displayMetrics.density * 1.5f
        setOnClickListener { onOpen() }
        setOnLongClickListener(onHold)
        background = shape(palette.surface, cardRadius, palette.border)
        addView(header(onOpen, onMenu, onHold))
        addView(progressRow(), LayoutParams(-1, -2).apply { topMargin = dp(9) })
        addView(track(), LayoutParams(-1, dp(6)).apply { topMargin = dp(5) })
        val footer = if (progress.total == 0) {
            studyButton("Добавить первое слово", R.drawable.ic_ui_add, palette.primary, palette.primaryInk, null, onAdd)
                 .apply { setOnLongClickListener(onHold) }
        } else actions(dueCount, onLearn, onReview, onAdd, onHold)
        addView(footer, LayoutParams(-1, -2).apply { topMargin = dp(if (compact) 12 else 15) })
    }

    private fun header(onOpen: () -> Unit, onMenu: (() -> Unit)?, onHold: OnLongClickListener?) = row().apply {
        val title = row().apply {
            gravity = Gravity.TOP
            contentDescription = "Открыть список $name"
            isFocusable = true
            setOnClickListener { onOpen() }
            setOnLongClickListener(onHold)
            val folder = if (progress.total == 0) R.drawable.ic_category_folder_outline else R.drawable.ic_category_folder
            addView(icon(folder, palette.title).apply { baseline = dp(17) }, LayoutParams(dp(21), dp(17)))
            addView(text(name, if (compact) 19f else 21f, palette.title, true).apply {
                includeFontPadding = false
                importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_NO
            }, LayoutParams(0, -2, 1f).apply { marginStart = dp(6) })
        }
        addView(title, LayoutParams(0, -2, 1f))
        if (onMenu != null) {
            val dots = icon(R.drawable.ic_ui_more, palette.utilityInk)
            menuIcon = dots
            val face = FrameLayout(context).apply {
                background = shape(palette.utility, 20)
                addView(dots, FrameLayout.LayoutParams(dp(18), dp(18), Gravity.CENTER))
            }
            menuFace = face
            menu = FrameLayout(context).apply {
                isFocusable = true
                contentDescription = "Управление списком $name"
                setOnClickListener { onMenu() }
                setOnLongClickListener(onHold)
                addView(face, FrameLayout.LayoutParams(-1, dp(26), Gravity.CENTER))
            }
            addView(menu, LayoutParams(dp(utilityWidth), dp(44)).apply { marginStart = dp(gap) })
        }
        minimumHeight = dp(44)
    }

    fun updateSelection(selecting: Boolean, selected: Boolean) {
        val marker = menuFace ?: return
        background = shape(if (selected) palette.selectedSurface else palette.surface, cardRadius, if (selected) palette.accent else palette.border)
        isSelected = selected
        menuIcon?.apply {
            setImageResource(when {
                selected -> R.drawable.ic_ui_check
                selecting -> R.drawable.ic_ui_unchecked
                else -> R.drawable.ic_ui_more
            })
            setColorFilter(if (selected) palette.primaryInk else palette.utilityInk)
        }
        marker.background = shape(if (selected) palette.primary else palette.utility, 20)
        menu?.contentDescription = when {
            selected -> "Выбран список $name"
            selecting -> "Выбрать список $name"
            else -> "Управление списком $name"
        }
    }

    private fun progressRow() = row().apply {
        addView(text("Выучено ${progress.remembered} из ${progress.total}", 13f, palette.detail),
            LayoutParams(0, -2, 1f))
        addView(text("${progress.percentage}%", 13f, palette.progressInk, true),
            LayoutParams(-2, -2).apply { marginStart = dp(6) })
    }

    private fun track() = object : View(context) {
        private val paint = Paint(Paint.ANTI_ALIAS_FLAG)

        init {
            contentDescription = "Прогресс списка $name: ${progress.remembered} из ${progress.total}, ${progress.percentage} процентов"
        }

        override fun onDraw(canvas: Canvas) {
            val radius = height / 2f
            paint.color = palette.track
            canvas.drawRoundRect(0f, 0f, width.toFloat(), height.toFloat(), radius, radius, paint)
            if (progress.fraction > 0f) {
                paint.color = palette.progress
                canvas.drawRoundRect(0f, 0f, width * progress.fraction, height.toFloat(), radius, radius, paint)
            }
        }
    }

    private fun actions(
        dueCount: Int, onLearn: () -> Unit, onReview: () -> Unit, onAdd: () -> Unit, onHold: OnLongClickListener?
    ) = row().apply {
        val hasNewWords = progress.newWords > 0
        val learnFill = if (hasNewWords) palette.primary else palette.disabledAction
        val learnInk = if (hasNewWords) palette.primaryInk else palette.disabledActionInk
        val learn = studyButton("Учить", R.drawable.ic_ui_learn, learnFill, learnInk, progress.newWords, onLearn).apply {
            isEnabled = hasNewWords
            setOnLongClickListener(onHold)
        }
        val review = studyButton("Повторить", R.drawable.ic_ui_repeat, palette.secondary, palette.secondaryInk, dueCount, onReview)
            .apply { setOnLongClickListener(onHold) }
        val add = FrameLayout(context).apply {
            contentDescription = "Добавить слово в список $name"
            isFocusable = true
            setOnClickListener { onAdd() }
            setOnLongClickListener(onHold)
            val diameter = if (compact) 42 else 48
            val face = FrameLayout(context).apply {
                background = shape(palette.utility, diameter / 2)
                addView(icon(R.drawable.ic_ui_add, palette.utilityInk), FrameLayout.LayoutParams(dp(21), dp(21), Gravity.CENTER))
            }
            addView(face, FrameLayout.LayoutParams(dp(diameter), dp(diameter), Gravity.CENTER))
        }
        val unspecified = MeasureSpec.makeMeasureSpec(0, MeasureSpec.UNSPECIFIED)
        learn.measure(unspecified, unspecified)
        review.measure(unspecified, unspecified)
        val actionSpace = dp(widthDp - 32 - inset * 2 - utilityWidth - gap * 2) - 4
        if (learn.measuredWidth + review.measuredWidth <= actionSpace) {
            addView(learn, LayoutParams(learn.measuredWidth, dp(buttonHeight), 1f))
            addView(review, LayoutParams(review.measuredWidth, dp(buttonHeight), 1f).apply { marginStart = dp(gap) })
        } else {
            val stack = LinearLayout(context).apply {
                orientation = VERTICAL
                addView(learn, LayoutParams(-1, -2))
                addView(review, LayoutParams(-1, -2).apply { topMargin = dp(gap) })
            }
            addView(stack, LayoutParams(0, -2, 1f))
        }
        addView(add, LayoutParams(dp(utilityWidth), dp(buttonHeight)).apply { marginStart = dp(gap) })
    }

    private fun studyButton(title: String, symbol: Int, fill: Int, tone: Int, count: Int?, action: () -> Unit) = row().apply {
        gravity = Gravity.CENTER
        minimumHeight = dp(buttonHeight)
        setPadding(dp(4), dp(5), dp(4), dp(5))
        background = shape(fill, buttonRadius)
        pressFeedback(tone)
        contentDescription = if (count == null) title else "$title, $count"
        isFocusable = true
        setOnClickListener { action() }
        val iconSize = if (compact) 14 else 16
        addView(icon(symbol, tone), LayoutParams(dp(iconSize), dp(iconSize)))
        addView(text(title, if (compact) 12f else 14f, tone, true).apply {
            includeFontPadding = false
            gravity = Gravity.CENTER
            importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_NO
        }, LayoutParams(-2, -2).apply { marginStart = dp(4) })
        if (count != null) {
            val badgeSize = if (compact) 19 else 22
            addView(text(count.toString(), if (compact) 10f else 12f, tone, true).apply {
                gravity = Gravity.CENTER
                includeFontPadding = false
                isSingleLine = true
                minWidth = dp(badgeSize)
                minHeight = dp(badgeSize)
                setPadding(dp(3), 0, dp(3), 0)
                background = shape(palette.badge(fill, tone), badgeSize / 2 + 1)
                importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_NO
            }, LayoutParams(-2, -2).apply { marginStart = dp(4) })
        }
    }

    private fun dp(value: Int) = (value * resources.displayMetrics.density + .5f).toInt()
    private fun row() = LinearLayout(context).apply { orientation = HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
    private fun text(value: String, size: Float, tone: Int, bold: Boolean = false) = TextView(context).apply {
        text = value
        textSize = size
        setTextColor(tone)
        if (bold) typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
    }
    private fun icon(resource: Int, tone: Int) = ImageView(context).apply {
        setImageResource(resource)
        setColorFilter(tone)
        scaleType = ImageView.ScaleType.FIT_CENTER
        importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_NO
    }
    private fun shape(fill: Int, radius: Int, stroke: Int? = null) = GradientDrawable().apply {
        setColor(fill)
        cornerRadius = dp(radius).toFloat()
        if (stroke != null) setStroke(dp(1), stroke)
    }
}

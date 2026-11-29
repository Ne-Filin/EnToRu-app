package app.entoru.driveprototype

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Typeface
import android.view.View

/** Small original illustrations, so the catalogue does not depend on cover downloads. */
class BookCoverView(context: Context, private val book: Book) : View(context) {
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val cream = Color.rgb(251, 243, 221)
    private val rabbit = book.id == "peter_rabbit"

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        canvas.save()
        canvas.scale(width / 100f, height / 144f)
        paint.color = if (rabbit) Color.rgb(47, 91, 80) else Color.rgb(144, 74, 49)
        canvas.drawRoundRect(0f, 0f, 100f, 144f, 9f, 9f, paint)
        paint.style = Paint.Style.STROKE; paint.strokeWidth = .8f; paint.color = if (rabbit) Color.rgb(161, 190, 168) else Color.rgb(230, 180, 136)
        canvas.drawRoundRect(5f, 5f, 95f, 139f, 6f, 6f, paint)
        paint.style = Paint.Style.FILL; paint.color = cream; paint.typeface = Typeface.create("sans-serif", Typeface.BOLD); paint.textAlign = Paint.Align.CENTER
        paint.textSize = if (rabbit) 11f else 10.5f
        if (rabbit) { canvas.drawText("PETER", 50f, 23f, paint); canvas.drawText("RABBIT", 50f, 35f, paint) }
        else { canvas.drawText("THE GIFT", 50f, 23f, paint); canvas.drawText("OF THE MAGI", 50f, 35f, paint) }
        paint.typeface = Typeface.create("sans-serif", Typeface.NORMAL); paint.textSize = 6.2f
        canvas.drawText(if (rabbit) "BEATRIX POTTER" else "O. HENRY", 50f, 130f, paint)
        if (rabbit) drawRabbit(canvas) else drawGift(canvas)
        canvas.restore()
    }

    private fun drawRabbit(canvas: Canvas) {
        paint.color = Color.rgb(174, 198, 169)
        canvas.drawOval(18f, 102f, 82f, 110f, paint)
        paint.color = cream
        canvas.drawOval(37f, 76f, 70f, 107f, paint)
        canvas.drawCircle(43f, 71f, 12f, paint)
        canvas.save(); canvas.rotate(-18f, 37f, 60f); canvas.drawRoundRect(32f, 39f, 39f, 66f, 4f, 4f, paint); canvas.restore()
        canvas.save(); canvas.rotate(12f, 47f, 59f); canvas.drawRoundRect(43f, 37f, 50f, 64f, 4f, 4f, paint); canvas.restore()
        canvas.drawCircle(70f, 91f, 6f, paint)
        paint.color = Color.rgb(47, 91, 80); canvas.drawCircle(39f, 69f, 1.2f, paint)
        paint.color = Color.rgb(205, 154, 116); canvas.drawCircle(33f, 74f, 1.5f, paint)
    }
    private fun drawGift(canvas: Canvas) {
        paint.color = Color.rgb(237, 190, 144); canvas.drawRoundRect(25f, 73f, 75f, 108f, 3f, 3f, paint)
        paint.color = cream; canvas.drawRect(22f, 68f, 78f, 77f, paint); canvas.drawRect(46f, 68f, 54f, 108f, paint)
        paint.style = Paint.Style.STROKE; paint.strokeWidth = 3f
        val bow = Path().apply { moveTo(50f, 69f); cubicTo(19f, 51f, 28f, 43f, 43f, 53f); cubicTo(48f, 56f, 50f, 62f, 50f, 69f); cubicTo(81f, 51f, 72f, 43f, 57f, 53f); cubicTo(52f, 56f, 50f, 62f, 50f, 69f) }
        canvas.drawPath(bow, paint); paint.style = Paint.Style.FILL
        paint.color = Color.rgb(244, 216, 178); canvas.drawCircle(18f, 54f, 1.5f, paint); canvas.drawCircle(82f, 57f, 2f, paint); canvas.drawCircle(81f, 98f, 1.3f, paint)
    }
}

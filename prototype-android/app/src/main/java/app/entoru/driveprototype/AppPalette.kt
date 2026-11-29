package app.entoru.driveprototype

import android.content.Context
import android.graphics.Color
import kotlin.math.roundToInt

internal class AppPalette(
    val id: String,
    val name: String,
    val canvas: Int,
    val surface: Int,
    val title: Int,
    val progress: Int,
    val primary: Int,
    val secondary: Int,
    val utility: Int,
    val detail: Int = title,
    tintBase: Int = primary
) {
    private val dark = 0xff2f2d2d.toInt()
    val isLime = id == "lime"
    val primaryInk = foreground(primary, Color.WHITE)
    val secondaryInk = foreground(secondary, primary)
    val utilityInk = foreground(utility, title)
    val canvasInk = foreground(canvas, title)
    val canvasDetail = foreground(canvas, detail)
    val accent = foreground(surface, primary, title)
    val softAccent = mix(surface, tintBase, .14f)
    val selectedSurface = mix(surface, tintBase, .10f)
    val correctInk = 0xff24613d.toInt()
    val correctSurface = 0xffddf3df.toInt()
    val disabledAction = 0xff6b6a6a.toInt()
    val disabledActionInk = Color.WHITE
    val border = mix(surface, title, .16f)
    val progressInk = foreground(surface, progress, detail)
    val track = mix(surface, progressInk, .15f).let {
        if (contrast(it, progress) >= 3) it else if (id == "lime") surface else foreground(progress, surface, Color.BLACK)
    }

    fun badge(fill: Int, text: Int) = if (contrast(mix(fill, Color.BLACK, .14f), text) >= 4.5)
        mix(fill, Color.BLACK, .14f) else mix(fill, Color.WHITE, .18f)

    private fun foreground(background: Int, preferred: Int, fallback: Int = dark): Int {
        if (contrast(preferred, background) >= 4.5) return preferred
        if (contrast(fallback, background) >= 4.5) return fallback
        val darkest = if (id == "lime") dark else Color.BLACK
        return if (contrast(Color.WHITE, background) >= contrast(darkest, background)) Color.WHITE else darkest
    }

    private fun contrast(a: Int, b: Int): Double {
        val first = Color.luminance(a).toDouble()
        val second = Color.luminance(b).toDouble()
        return (maxOf(first, second) + .05) / (minOf(first, second) + .05)
    }

    private fun mix(from: Int, to: Int, fraction: Float): Int {
        fun channel(a: Int, b: Int) = (a + (b - a) * fraction).roundToInt()
        return Color.rgb(channel(Color.red(from), Color.red(to)), channel(Color.green(from), Color.green(to)),
            channel(Color.blue(from), Color.blue(to)))
    }
}

internal object AppPalettes {
    val choices = listOf(
        AppPalette("coral", "Коралл и графит",
            0xffbfc0c0.toInt(), Color.WHITE, 0xff42475c.toInt(), 0xffef8354.toInt(),
            0xffef8354.toInt(), 0xff4f5d75.toInt(), 0xffbbc3c3.toInt(), 0xff2d3142.toInt()),
        AppPalette("sage", "Шалфей",
            0xffe5eee4.toInt(), 0xfffbfdf9.toInt(), 0xff29483b.toInt(), 0xff4c8065.toInt(),
            0xff34654d.toInt(), 0xffdbeadb.toInt(), 0xffc8decd.toInt()),
        AppPalette("rustic", "Rustic Horizon",
            0xffeee1c8.toInt(), Color.WHITE, 0xff5e3d2f.toInt(), 0xff3f6f69.toInt(),
            0xffde6540.toInt(), 0xffefa84c.toInt(), 0xff3f6f69.toInt()),
        AppPalette("grenadine", "Гренадин",
            0xffaccab2.toInt(), Color.WHITE, 0xff78614d.toInt(), 0xffd44720.toInt(),
            0xffd44720.toInt(), 0xffe9a752.toInt(), 0xffaccab2.toInt()),
        AppPalette("lime", "Лайм",
            0xffdedede.toInt(), Color.WHITE, 0xff2f2d2d.toInt(), 0xff2f2d2d.toInt(),
            0xff2f2d2d.toInt(), 0xffc6ef4e.toInt(), 0xffe4f4b1.toInt(), tintBase = 0xffc6ef4e.toInt())
    )

    private fun prefs(context: Context) = context.getSharedPreferences("entoru_appearance", Context.MODE_PRIVATE)

    fun current(context: Context): AppPalette {
        val id = prefs(context).getString("palette", null)
        return choices.find { it.id == id } ?: choices.first()
    }

    fun choose(context: Context, palette: AppPalette) {
        prefs(context).edit().putString("palette", palette.id).apply()
    }
}

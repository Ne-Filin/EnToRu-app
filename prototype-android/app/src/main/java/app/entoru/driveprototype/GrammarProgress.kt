package app.entoru.driveprototype

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

class GrammarProgress(context: Context) {
    private val prefs = context.getSharedPreferences("entoru_grammar", Context.MODE_PRIVATE)

    fun load(lesson: GrammarLesson): GrammarSession? {
        val stored = prefs.getString("attempt:${lesson.id}", null) ?: return null
        return try {
            GrammarSession(lesson, GrammarAttemptCodec.decode(stored)).keepMatchedPairs()
        } catch (_: Exception) {
            null
        }
    }

    fun result(lesson: GrammarLesson): Int? =
        prefs.getInt("result:${lesson.id}", -1).takeIf { it in 0..lesson.tasks.size }

    fun canReview(block: GrammarBlock = GrammarCourse.blocks.first()): Boolean =
        block.lessons.all { result(it) != null }

    fun save(session: GrammarSession): Boolean {
        val key = session.lesson.id
        val editor = prefs.edit().putString("attempt:$key", GrammarAttemptCodec.encode(session.attempt))
        if (session.finished) editor.putInt("result:$key", session.attempt.firstTryCorrect)
        return editor.commit()
    }
}

object GrammarAttemptCodec {
    fun encode(attempt: GrammarAttempt): String = JSONObject()
        .put("version", 1)
        .put("step", attempt.step)
        .put("retries", JSONArray(attempt.retries))
        .put("score", attempt.firstTryCorrect)
        .put("theory", attempt.theoryPending)
        .put("checked", attempt.checked)
        .put("pairMistake", attempt.pairMistake)
        .put("draft", JSONArray(attempt.draft)).toString()

    fun decode(raw: String): GrammarAttempt {
        val data = JSONObject(raw)
        require(data.getInt("version") == 1)
        fun strings(key: String): List<String> {
            val array = data.getJSONArray(key)
            return List(array.length()) { array.getString(it) }
        }
        return GrammarAttempt(
            data.getInt("step"), strings("retries"), data.getInt("score"),
            data.getBoolean("theory"), data.getBoolean("checked"), strings("draft"), data.optBoolean("pairMistake")
        )
    }
}

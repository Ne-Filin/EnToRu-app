package app.entoru.driveprototype

import android.content.SharedPreferences
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

/** Saves list edits and optional global word deletions as one local transaction. */
object LocalCategoryStore {
    internal fun syncHead(prefs: SharedPreferences): String? =
        prefs.getString("pendingCategories", null)?.let { JSONObject(it).optString("head") }
            ?: prefs.getString("categoriesHead", null)

    internal fun queueLists(editor: SharedPreferences.Editor, head: String, encoded: JSONArray) {
        editor.putString("pendingCategories", JSONObject().put("head", head).put("lists", encoded).toString())
            .putString("categoriesLists", encoded.toString())
            .putString("pendingCategoryMembers", "{}")
    }

    fun save(prefs: SharedPreferences, expected: List<CategoryList>, requested: List<CategoryList>, deleteWords: Set<String> = emptySet()) {
        val current = CategoryCodec.decode(JSONArray(prefs.getString("categoriesLists", "[]") ?: "[]"))
        if (current != expected) throw IllegalStateException("Списки изменились. Откройте действие ещё раз.")
        val nextLists = requested.map { list -> list.copy(words = list.words.filterNot(deleteWords::contains)) }
        val categoriesChanged = nextLists != current
        val encoded = CategoryCodec.encode(nextLists)
        val pending = JSONObject(prefs.getString("pendingWords", "{}") ?: "{}")
        val changes = JSONObject(prefs.getString("pendingWordChanges", "{}") ?: "{}")
        val heads = JSONObject(prefs.getString("heads", "{}") ?: "{}")
        val words = JSONArray(prefs.getString("words", "[]") ?: "[]")
        val nextWords = JSONArray()
        val found = mutableSetOf<String>()
        for (i in 0 until words.length()) {
            val entry = words.getJSONObject(i)
            val word = entry.getString("word")
            if (word !in deleteWords) { nextWords.put(entry); continue }
            found.add(word)
            if (pending.has(word)) pending.remove(word) else {
                val parent = changes.optJSONObject(word)?.optString("parent")?.takeIf { it.isNotBlank() } ?: heads.optJSONObject(word)?.optString("head")
                if (parent.isNullOrBlank()) throw IllegalStateException("Не найдена история слова «$word»; данные сохранены. Сначала синхронизируйте словарь.")
                changes.put(word, JSONObject().put("opId", UUID.randomUUID().toString()).put("parent", parent).put("translation", JSONObject.NULL).put("changedAt", System.currentTimeMillis()))
            }
        }
        val editor = prefs.edit()
        if (categoriesChanged) {
            val head = syncHead(prefs)
            if (head.isNullOrBlank()) throw IllegalStateException("Сначала один раз синхронизируйте слова и списки.")
            queueLists(editor, head, encoded)
            val active = prefs.getString("activeCategory", null)
            if (active != null && nextLists.none { it.id == active }) editor.remove("activeCategory")
        }
        if (found.isNotEmpty()) editor.putString("pendingWords", pending.toString()).putString("pendingWordChanges", changes.toString()).putString("words", nextWords.toString())
        if (!editor.commit()) throw IllegalStateException("Не удалось сохранить изменения на телефоне.")
    }
}

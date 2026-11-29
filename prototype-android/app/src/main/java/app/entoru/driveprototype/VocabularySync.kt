package app.entoru.driveprototype

import android.content.SharedPreferences
import org.json.JSONArray
import org.json.JSONObject

internal data class PendingCategoryConflict(val head: String, val lists: List<CategoryList>) : Exception()

internal data class VocabularySnapshot(
    val words: String,
    val pendingWords: String,
    val wordChanges: String,
    val memberships: String,
    val categories: String,
    val categoryHead: String?,
    val categoryDraft: String?
)

internal data class VocabularySyncResult(
    val words: JSONArray,
    val heads: JSONObject,
    val categories: CategoryState,
    val progress: List<ProgressResult>
)

/** Sends the captured local changes and returns the confirmed Drive state. */
internal class VocabularySync(prefs: SharedPreferences, filesMatching: (String) -> ProgressDrive) {
    private val wordSync = RemoteWords(filesMatching)
    private val categorySync = CategorySync(filesMatching("entoru-categories-v1-"))
    private val progressSync = ProgressSync(filesMatching("entoru-progress-v1-"), prefs)

    fun sync(
        snapshot: VocabularySnapshot,
        hadLocalWords: Boolean,
        wordResolution: PendingWordResolution?,
        categoryResolution: CategoryResolution?,
        progressResolution: ProgressResolution?
    ): VocabularySyncResult {
        val draft = snapshot.categoryDraft?.let { raw ->
            val json = JSONObject(raw)
            CategoryDraft(json.getString("head"), CategoryCodec.decode(json.getJSONArray("lists")))
        }
        val updated = wordSync.applyChanges(snapshot.wordChanges, wordSync.load())
        val remote = wordSync.applyAdditions(snapshot.pendingWords, updated, wordResolution)
        val categories = syncCategories(draft, snapshot.memberships, categoryResolution)
        check(remote.isNotEmpty() || !hadLocalWords) {
            "На Диске не найдено слов. Локальный список сохранён; проверьте Google-аккаунт."
        }
        val words = JSONArray()
        val heads = JSONObject()
        for ((word, state) in remote) {
            val translation = state.translation
            heads.put(word, JSONObject().put("head", state.head).put("translation", translation ?: JSONObject.NULL))
            if (translation != null) words.put(JSONObject().put("word", word).put("translation", translation))
        }
        return VocabularySyncResult(words, heads, categories, progressSync.sync(remote.keys, progressResolution))
    }

    private fun syncCategories(draft: CategoryDraft?, memberships: String, resolution: CategoryResolution?): CategoryState {
        var current = categorySync.load()
        if (resolution != null) {
            check(current.conflict && current.choices.map { it.head }.sorted() == resolution.heads.sorted()) {
                "Варианты списков изменились. Повторите синхронизацию."
            }
            val choice = current.choices.find { it == resolution.choice } ?: error("Выбранный вариант списков изменился.")
            current = writeCategories(resolution.heads, choice.lists, "Выбор списков ещё не подтверждён на Диске.")
        }
        if (current.conflict) throw CategoryConflict(current.choices)
        if (draft != null) {
            if (current.head != draft.head && current.lists != draft.lists) {
                throw PendingCategoryConflict(current.head!!, current.lists)
            }
            val latest = categorySync.load()
            check(!latest.conflict && latest.head == current.head) {
                "Списки изменились во время операции. Синхронизируйте данные."
            }
            if (current.lists != draft.lists) {
                current = writeCategories(listOf(current.head!!), draft.lists, "Изменение списков ещё не подтверждено. Обновите их.")
            }
        }
        val updated = CategoryCodec.addPending(current.lists, decodeMemberships(memberships))
        if (updated != current.lists) {
            current = writeCategories(listOf(current.head!!), updated,
                "Состав списков ещё не подтверждён. Синхронизируйте данные ещё раз.")
        }
        return current
    }

    private fun writeCategories(parents: List<String>, lists: List<CategoryList>, unconfirmed: String): CategoryState {
        val head = categorySync.write(parents, lists)
        val saved = categorySync.load()
        check(!saved.conflict && saved.head == head) { unconfirmed }
        return saved
    }

    private fun decodeMemberships(raw: String): Map<String, List<String>> {
        val json = try { JSONObject(raw) } catch (_: Exception) { error("Не удалось прочитать ожидающие изменения списков.") }
        return json.keys().asSequence().associateWith { id ->
            val words = json.optJSONArray(id) ?: error("Повреждены ожидающие изменения списков.")
            (0 until words.length()).map { words.opt(it) as? String ?: error("Повреждены ожидающие изменения списков.") }
        }
    }

    private data class CategoryDraft(val head: String, val lists: List<CategoryList>)
}

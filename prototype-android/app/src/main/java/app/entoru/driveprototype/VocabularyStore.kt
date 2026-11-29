package app.entoru.driveprototype

import android.content.SharedPreferences
import org.json.JSONArray
import org.json.JSONObject
import java.util.Locale
import java.util.UUID

private val singleWord = Regex("[a-z]{1,100}")

internal fun dictionaryForm(english: String): String? =
    english.trim().lowercase(Locale.ROOT).takeIf(singleWord::matches)

internal data class TheoryListRequest(
    val setId: String,
    val categoryId: String,
    val name: String,
    val selected: List<LessonWord>,
    val shownTranslations: Map<String, String>,
    val extraCopy: Boolean,
    val allowSameName: Boolean
)

internal data class TheoryListResult(val list: CategoryList, val added: Int, val reused: Int)
internal class TheoryListNeedsSync : IllegalStateException("Сначала синхронизируйте словарь и списки на Google Диске. Ваш выбор сохранится.")
internal class TheoryListSameName : IllegalStateException()
internal class TheoryListAlreadyCreated(val list: CategoryList) : IllegalStateException()
internal class TheoryListPreviewChanged : IllegalStateException("Словарь изменился. Проверьте переводы и нажмите «Создать список» ещё раз.")

internal class VocabularyStore(private val prefs: SharedPreferences) {
    enum class AddOutcome { NEW_WORD, ADDED_TO_LIST, ALREADY_IN_LIST }

    data class AddResult(val words: JSONArray, val outcome: AddOutcome)

    fun readWords() = JSONArray(wordEntries())

    fun readCategories() = CategoryCodec.decode(JSONArray(categoryEntries()))

    fun translations(): Map<String, String> = translations(readWords())

    fun theoryList(setId: String): CategoryList? = theoryList(setId, readCategories())

    fun canCreateList(): Boolean = !LocalCategoryStore.syncHead(prefs).isNullOrBlank()

    /** Applies the list, word queues and the creation receipt in a single preferences edit. */
    fun createTheoryList(request: TheoryListRequest): TheoryListResult {
        val lists = readCategories()
        val receiptKey = "theoryListReceipt:${request.categoryId}"
        lists.find { it.id == request.categoryId }?.let { existing ->
            val receipt = JSONObject(prefs.getString(receiptKey, null) ?: error("Обновите предпросмотр списка."))
            check(receipt.getString("set") == request.setId) { "Обновите предпросмотр списка." }
            return TheoryListResult(existing, receipt.getInt("added"), receipt.getInt("reused"))
        }
        val primary = theoryList(request.setId, lists)
        if (primary != null && !request.extraCopy) throw TheoryListAlreadyCreated(primary)
        val name = request.name.trim()
        check(name.isNotEmpty() && name.length <= 60) { "Введите название списка до 60 символов." }
        if (!request.allowSameName && lists.any { it.name.equals(name, ignoreCase = true) }) throw TheoryListSameName()
        val head = LocalCategoryStore.syncHead(prefs)?.takeIf(String::isNotBlank) ?: throw TheoryListNeedsSync()

        val words = readWords()
        val translations = translations(words)
        val selected = linkedMapOf<String, String>()
        for (entry in request.selected) {
            val word = dictionaryForm(entry.english) ?: continue
            check(entry.russian.isNotBlank() && entry.russian.length <= 200) { "Проверьте перевод слова «${entry.english}»." }
            selected.putIfAbsent(word, entry.russian)
        }
        check(selected.isNotEmpty()) { "Выберите хотя бы одно слово." }
        if (selected.keys.any { translations[it] != request.shownTranslations[it] }) throw TheoryListPreviewChanged()

        val list = CategoryList(request.categoryId, name, selected.keys.toList())
        val encoded = CategoryCodec.encode(lists + list)
        val pending = JSONObject(pendingWords())
        val changes = JSONObject(wordChanges())
        val heads = JSONObject(prefs.getString("heads", "{}") ?: "{}")
        val additions = selected.filterKeys { it !in translations }
        for ((word, translation) in additions) {
            words.put(wordEntry(word, translation))
            queueAddition(word, translation, pending, changes, heads)
        }
        val reused = selected.size - additions.size
        val primaryKey = "theoryList:${request.setId}"
        val receipt = JSONObject().put("set", request.setId).put("added", additions.size).put("reused", reused)
        val keys = listOf("categoriesLists", "pendingCategories", "pendingCategoryMembers", "words", "pendingWords",
            "pendingWordChanges", primaryKey, receiptKey)
        val before = keys.associateWith { prefs.getString(it, null) }
        val editor = prefs.edit().putString(receiptKey, receipt.toString())
        if (primary == null) editor.putString(primaryKey, list.id)
        LocalCategoryStore.queueLists(editor, head, encoded)
        if (additions.isNotEmpty()) {
            editor.putString("words", words.toString()).putString("pendingWords", pending.toString())
                .putString("pendingWordChanges", changes.toString())
        }
        if (!editor.commit()) {
            // SharedPreferences can report a disk failure after publishing the edit in memory.
            val rollback = prefs.edit()
            for ((key, value) in before) rollback.putString(key, value)
            rollback.apply()
            error("Не удалось сохранить список на телефоне. Попробуйте ещё раз.")
        }
        return TheoryListResult(list, additions.size, reused)
    }

    fun add(word: String, translation: String, categoryId: String?, allowExisting: Boolean = false): AddResult {
        val words = readWords()
        val exists = (0 until words.length()).any { words.getJSONObject(it).optString("word") == word }
        check(!exists || allowExisting) { "Это слово уже есть в словаре." }
        require(exists || translation.isNotBlank()) { "Введите перевод слова." }

        val lists = if (categoryId == null) emptyList() else try { readCategories() } catch (_: Exception) {
            error("Не удалось прочитать активный список. Сначала синхронизируйте данные.")
        }
        val category = categoryId?.let { id ->
            lists.find { it.id == id } ?: error("Активный список не найден. Выберите «Все слова» или синхронизируйте данные.")
        }
        if (exists && (category == null || word in category.words)) {
            return AddResult(words, AddOutcome.ALREADY_IN_LIST)
        }

        val editor = prefs.edit()
        if (!exists) {
            val pending = try { JSONObject(pendingWords()) } catch (_: Exception) {
                error("Не удалось открыть ожидающие отправки слова.")
            }
            val changes = try { JSONObject(wordChanges()) } catch (_: Exception) {
                error("Не удалось открыть ожидающие изменения слов.")
            }
            val heads = JSONObject(prefs.getString("heads", "{}") ?: "{}")
            queueAddition(word, translation, pending, changes, heads)
            words.put(wordEntry(word, translation))
            editor.putString("words", words.toString()).putString("pendingWords", pending.toString())
                .putString("pendingWordChanges", changes.toString())
        }
        if (category != null) {
            val membership = try { JSONObject(memberships()) } catch (_: Exception) {
                error("Не удалось прочитать ожидающие изменения списков.")
            }
            val entries = membership.optJSONArray(category.id) ?: JSONArray()
            if ((0 until entries.length()).none { entries.optString(it) == word }) entries.put(word)
            membership.put(category.id, entries)
            val updated = lists.map { if (it.id == category.id) it.copy(words = (it.words + word).distinct()) else it }
            editor.putString("categoriesLists", CategoryCodec.encode(updated).toString())
                .putString("pendingCategoryMembers", membership.toString())
        }
        check(editor.commit()) { "Не удалось сохранить слово на телефоне." }
        return AddResult(words, if (exists) AddOutcome.ADDED_TO_LIST else AddOutcome.NEW_WORD)
    }

    fun updateTranslation(word: String, translation: String): JSONArray {
        val words = readWords()
        val next = JSONArray()
        var found = false
        for (index in 0 until words.length()) {
            val entry = words.getJSONObject(index)
            if (entry.getString("word") == word) {
                next.put(wordEntry(word, translation))
                found = true
            } else {
                next.put(entry)
            }
        }
        check(found) { "Слово больше не найдено." }
        val pending = JSONObject(pendingWords())
        val changes = JSONObject(wordChanges())
        if (pending.has(word)) {
            pending.put(word, translation)
        } else {
            val previous = changes.optJSONObject(word)
            val known = JSONObject(prefs.getString("heads", "{}") ?: "{}").optJSONObject(word)
            val parent = previous?.optString("parent") ?: known?.optString("head")
            check(!parent.isNullOrBlank()) {
                "Для этого слова пока нет данных синхронизации. Нажмите кнопку синхронизации один раз."
            }
            changes.put(word, wordChange(parent, translation))
        }
        check(prefs.edit().putString("words", next.toString()).putString("pendingWords", pending.toString())
            .putString("pendingWordChanges", changes.toString()).commit()) {
            "Не удалось сохранить изменение на телефоне."
        }
        return next
    }

    fun snapshot() = VocabularySnapshot(
        words = wordEntries(),
        pendingWords = pendingWords(),
        wordChanges = wordChanges(),
        memberships = memberships(),
        categories = categoryEntries(),
        categoryHead = prefs.getString("categoriesHead", null),
        categoryDraft = prefs.getString("pendingCategories", null)
    )

    // Check and apply on the main thread, alongside local edits.
    fun applySync(expected: VocabularySnapshot, result: VocabularySyncResult) {
        val current = snapshot()
        check(current.pendingWords == expected.pendingWords && current.wordChanges == expected.wordChanges &&
            current.memberships == expected.memberships && current.words == expected.words
        ) { "Локальный словарь изменился во время синхронизации. Данные сохранены; попробуйте ещё раз." }
        check(current.categories == expected.categories && current.categoryHead == expected.categoryHead &&
            current.categoryDraft == expected.categoryDraft
        ) { "Списки изменились во время синхронизации. Данные сохранены; попробуйте ещё раз." }
        check(result.progress.all { prefs.progressSnapshot(it.word) == it.expectedLocal }) {
            "Прогресс изменился во время синхронизации. Результаты сохранены на телефоне; обновите словарь ещё раз."
        }
        val editor = prefs.edit()
            .putString("words", result.words.toString())
            .putString("heads", result.heads.toString())
            .putString("pendingWords", "{}")
            .putString("pendingWordChanges", "{}")
            .putString("pendingCategoryMembers", "{}")
            .remove("pendingCategories")
            .putString("categoriesLists", CategoryCodec.encode(result.categories.lists).toString())
            .putString("categoriesHead", result.categories.head)
        for (entry in result.progress) {
            editor.putLong("due:${entry.word}", entry.value.due)
                .putInt("successes:${entry.word}", entry.value.successes)
                .putString("progressHead:${entry.word}", entry.head)
                .putBoolean("progressDirty:${entry.word}", false)
        }
        editor.apply()
    }

    private fun wordEntries() = prefs.getString("words", "[]") ?: "[]"
    private fun pendingWords() = prefs.getString("pendingWords", "{}") ?: "{}"
    private fun wordChanges() = prefs.getString("pendingWordChanges", "{}") ?: "{}"
    private fun memberships() = prefs.getString("pendingCategoryMembers", "{}") ?: "{}"
    private fun categoryEntries() = prefs.getString("categoriesLists", "[]") ?: "[]"

    private fun theoryList(setId: String, lists: List<CategoryList>): CategoryList? {
        val id = prefs.getString("theoryList:$setId", null)
        return lists.find { it.id == id }
    }

    private fun translations(words: JSONArray): Map<String, String> = buildMap {
        for (index in 0 until words.length()) {
            val entry = words.getJSONObject(index)
            val word = dictionaryForm(entry.getString("word")) ?: continue
            putIfAbsent(word, entry.getString("translation"))
        }
    }

    private fun queueAddition(word: String, translation: String, pending: JSONObject, changes: JSONObject, heads: JSONObject) {
        val deletion = changes.optJSONObject(word)
        val known = heads.optJSONObject(word)
        val parent = deletion?.optString("parent") ?: known?.optString("head")
        if (!parent.isNullOrBlank() && (deletion != null || known?.isNull("translation") == true)) {
            changes.put(word, wordChange(parent, translation))
        } else {
            pending.put(word, translation)
        }
    }

    private fun wordEntry(word: String, translation: String) = JSONObject().put("word", word).put("translation", translation)

    private fun wordChange(parent: String, translation: String) = JSONObject()
        .put("parent", parent)
        .put("translation", translation)
        .put("opId", UUID.randomUUID().toString())
        .put("changedAt", System.currentTimeMillis())
}

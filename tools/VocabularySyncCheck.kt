package app.entoru.driveprototype

import android.content.SharedPreferences
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

// Run this check on Android so the sync uses the same JSON implementation as the app.
private class TestPreferences : SharedPreferences {
    private val values = mutableMapOf<String, Any?>()
    var failNextCommit = false
    override fun getAll() = values.toMap()
    override fun contains(key: String) = key in values
    override fun getString(key: String, defValue: String?) = values[key] as? String ?: defValue
    @Suppress("UNCHECKED_CAST")
    override fun getStringSet(key: String, defValues: Set<String>?) = values[key] as? Set<String> ?: defValues
    override fun getInt(key: String, defValue: Int) = values[key] as? Int ?: defValue
    override fun getLong(key: String, defValue: Long) = values[key] as? Long ?: defValue
    override fun getFloat(key: String, defValue: Float) = values[key] as? Float ?: defValue
    override fun getBoolean(key: String, defValue: Boolean) = values[key] as? Boolean ?: defValue
    override fun registerOnSharedPreferenceChangeListener(listener: SharedPreferences.OnSharedPreferenceChangeListener?) = Unit
    override fun unregisterOnSharedPreferenceChangeListener(listener: SharedPreferences.OnSharedPreferenceChangeListener?) = Unit

    override fun edit(): SharedPreferences.Editor = object : SharedPreferences.Editor {
        private val updates = mutableMapOf<String, Any?>()
        private var clearAll = false
        override fun putString(key: String, value: String?) = put(key, value)
        override fun putStringSet(key: String, values: Set<String>?) = put(key, values)
        override fun putInt(key: String, value: Int) = put(key, value)
        override fun putLong(key: String, value: Long) = put(key, value)
        override fun putFloat(key: String, value: Float) = put(key, value)
        override fun putBoolean(key: String, value: Boolean) = put(key, value)
        override fun remove(key: String) = put(key, null)
        override fun clear(): SharedPreferences.Editor = apply { clearAll = true }
        override fun commit(): Boolean {
            apply()
            if (failNextCommit) {
                failNextCommit = false
                return false
            }
            return true
        }
        override fun apply() {
            if (clearAll) values.clear()
            for ((key, value) in updates) {
                if (value == null) values.remove(key) else values[key] = value
            }
        }
        private fun put(key: String, value: Any?): SharedPreferences.Editor = apply { updates[key] = value }
    }
}

private class TestDrive {
    private val files = linkedMapOf<String, Pair<DriveFile, JSONObject>>()
    var failAfterWriting: String? = null

    fun matching(prefix: String): ProgressDrive = object : ProgressDrive {
        override fun list() = files.values.map { it.first }.filter { it.name.startsWith(prefix) }
        override fun read(id: String) = JSONObject(files.getValue(id).second.toString())
        override fun write(name: String, data: JSONObject) {
            val id = UUID.randomUUID().toString()
            files[id] = DriveFile(id, name) to JSONObject(data.toString())
            if (failAfterWriting?.let(name::startsWith) == true) {
                failAfterWriting = null
                error("simulated interruption")
            }
        }
    }
}

fun main() {
    val prefs = TestPreferences()
    val store = VocabularyStore(prefs)
    val drive = TestDrive()
    val sync = VocabularySync(prefs, drive::matching)
    val first = CategoryList("10000000-0000-4000-8000-000000000001", "Книги", listOf("book"))
    val second = CategoryList("10000000-0000-4000-8000-000000000002", "Мебель", emptyList())
    CategorySync(drive.matching("entoru-categories-v1-")).write(listOf("base"), listOf(first, second))
    val allFiles = drive.matching("entoru-")
    allFiles.write("entoru-word-v1-book.json", JSONObject().put("schemaVersion", 1).put("word", "book").put("translation", "книга"))
    allFiles.write("entoru-word-v1-lamp.json", JSONObject().put("schemaVersion", 1).put("word", "lamp").put("translation", "лампа"))
    val legacyId = "10000000-0000-4000-8000-000000000003"
    val newerId = "10000000-0000-4000-8000-000000000004"
    allFiles.write("entoru-rev-v1-lamp-$newerId.json", JSONObject().put("schemaVersion", 1).put("word", "lamp")
        .put("opId", newerId).put("parent", "base").put("translation", "светильник").put("changedAt", 1000L))
    allFiles.write("entoru-rev-v1-lamp-$legacyId.json", JSONObject().put("schemaVersion", 1).put("word", "lamp")
        .put("opId", legacyId).put("parents", JSONArray().put("base")).put("translation", "лампочка"))
    fun run(snapshot: VocabularySnapshot) = sync.sync(snapshot, store.readWords().length() > 0, null, null, null)
    fun roundTrip() {
        val snapshot = store.snapshot()
        store.applySync(snapshot, run(snapshot))
    }
    fun translation(word: String): String {
        val words = store.readWords()
        return (0 until words.length()).map { words.getJSONObject(it) }.single { it.getString("word") == word }.getString("translation")
    }
    roundTrip()
    check(translation("book") == "книга")
    check(translation("lamp") == "светильник")
    store.add("desk", "парта", second.id)
    store.updateTranslation("desk", "рабочий стол")
    check(store.add("desk", "другой перевод", first.id, allowExisting = true).outcome == VocabularyStore.AddOutcome.ADDED_TO_LIST)
    check(translation("desk") == "рабочий стол")
    check(store.add("desk", "", first.id, allowExisting = true).outcome == VocabularyStore.AddOutcome.ALREADY_IN_LIST)
    check(runCatching { store.add("desk", "стол", second.id) }.isFailure)

    store.updateTranslation("book", "издание")
    val queued = store.snapshot()
    drive.failAfterWriting = "entoru-rev-v1-book-"
    check(runCatching { run(queued) }.exceptionOrNull()?.message == "simulated interruption")
    check(store.snapshot() == queued)
    val confirmed = run(queued)
    val revisions = drive.matching("entoru-rev-v1-book-")
    check(revisions.list().size == 1)

    store.add("shelf", "полка", second.id)
    val edited = store.snapshot()
    check(runCatching { store.applySync(queued, confirmed) }.isFailure)
    check(store.snapshot() == edited)
    roundTrip()
    check(revisions.list().size == 1)
    check(translation("book") == "издание" && translation("shelf") == "полка")
    check(store.readCategories().single { it.id == first.id }.words == listOf("book", "desk"))
    check(store.readCategories().single { it.id == second.id }.words == listOf("desk", "shelf"))
    check(store.snapshot().let { it.pendingWords == "{}" && it.wordChanges == "{}" && it.memberships == "{}" })

    val beforeReview = store.snapshot()
    val oldProgress = run(beforeReview)
    prefs.edit().putLong("due:book", 1000L).putInt("successes:book", 2).putBoolean("progressDirty:book", true).apply()
    check(runCatching { store.applySync(beforeReview, oldProgress) }.isFailure)
    check(prefs.getBoolean("progressDirty:book", false))
    roundTrip()
    check(prefs.progressSnapshot("book").value == ProgressValue(1000L, 2))
    check(!prefs.getBoolean("progressDirty:book", true))

    val lists = store.readCategories()
    LocalCategoryStore.save(prefs, lists, lists, setOf("book"))
    roundTrip()
    store.add("book", "книга снова", first.id)
    check(JSONObject(store.snapshot().wordChanges).has("book"))
    roundTrip()
    check(translation("book") == "книга снова")
    check(store.readCategories().single { it.id == first.id }.words.contains("book"))
    checkTheoryLists()
    println("Vocabulary sync and local store checks passed")
}

private fun checkTheoryLists() {
    val prefs = TestPreferences()
    val store = VocabularyStore(prefs)
    val drive = TestDrive()
    val sync = VocabularySync(prefs, drive::matching)
    val categories = CategorySync(drive.matching("entoru-categories-v1-"))
    fun syncDraft(): VocabularySyncResult = sync.sync(store.snapshot(), store.readWords().length() > 0, null, null, null)
    fun roundTrip() = store.applySync(store.snapshot(), syncDraft())
    val set = GrammarCourse.find("elementary-1a")!!.theoryBefore.getValue(0).vocabulary!!
    val request = TheoryListRequest(set.id, UUID.randomUUID().toString(), set.title,
        set.words + LessonWord("next Monday", "в следующий понедельник"), emptyMap(), extraCopy = false, allowSameName = false)
    val empty = store.snapshot()
    check(runCatching { store.createTheoryList(request) }.exceptionOrNull() is TheoryListNeedsSync)
    check(store.snapshot() == empty)

    val existing = CategoryList(UUID.randomUUID().toString(), set.title, listOf("monday"))
    val existingHead = categories.write(listOf("base"), listOf(existing))
    val remoteWords = drive.matching("entoru-")
    remoteWords.write("entoru-word-v1-monday.json", JSONObject().put("schemaVersion", 1).put("word", "monday").put("translation", "мой перевод"))
    roundTrip()
    prefs.edit().putLong("due:monday", 123000L).putInt("successes:monday", 4).putBoolean("progressDirty:monday", true).apply()
    val ready = request.copy(shownTranslations = store.translations())
    check(runCatching { store.createTheoryList(ready) }.exceptionOrNull() is TheoryListSameName)
    val confirmed = ready.copy(allowSameName = true)
    val before = store.snapshot()
    prefs.failNextCommit = true
    check(runCatching { store.createTheoryList(confirmed) }.isFailure)
    check(store.snapshot() == before && store.theoryList(set.id) == null)

    val created = store.createTheoryList(confirmed)
    check(created.added == 6 && created.reused == 1)
    check(created.list.words == set.words.map { it.english.lowercase() })
    check(store.createTheoryList(confirmed) == created)
    check(store.readCategories() == listOf(existing, created.list))
    check(store.translations()["monday"] == "мой перевод")
    check(prefs.progressSnapshot("monday").value == ProgressValue(123000L, 4))
    check(runCatching { store.createTheoryList(confirmed.copy(categoryId = UUID.randomUUID().toString())) }
        .exceptionOrNull() is TheoryListAlreadyCreated)

    val other = existing.copy(name = "Правка второго устройства")
    val remoteHead = categories.write(listOf(existingHead), listOf(other))
    val pending = store.snapshot()
    val conflict = runCatching { syncDraft() }.exceptionOrNull() as? PendingCategoryConflict ?: error("Category conflict missed")
    check(conflict.head == remoteHead && store.snapshot() == pending)
    // Simulate choosing to keep the phone's lists after reviewing both versions.
    val chosen = JSONObject(pending.categoryDraft!!).put("head", conflict.head)
    prefs.edit().putString("pendingCategories", chosen.toString()).apply()
    roundTrip()
    check(categories.load().lists == listOf(existing, created.list))
    check(remoteWords.list().count { it.name.startsWith("entoru-word-v1-") } == 7)

    val renamed = created.list.copy(name = "Моя неделя")
    LocalCategoryStore.save(prefs, store.readCategories(), listOf(existing, renamed))
    check(VocabularyStore(prefs).theoryList(set.id) == renamed)
    val copyRequest = confirmed.copy(categoryId = UUID.randomUUID().toString(), name = "Ещё одна неделя",
        extraCopy = true, allowSameName = false, shownTranslations = store.translations())
    val copy = store.createTheoryList(copyRequest)
    check(copy.added == 0 && copy.reused == 7 && store.theoryList(set.id) == renamed)
    LocalCategoryStore.save(prefs, store.readCategories(), listOf(existing, copy.list))
    check(store.theoryList(set.id) == null)

    val next = copyRequest.copy(categoryId = UUID.randomUUID().toString(), name = "Новая неделя", extraCopy = false)
    store.updateTranslation("monday", "новый личный перевод")
    check(runCatching { store.createTheoryList(next) }.exceptionOrNull() is TheoryListPreviewChanged)
    check(store.createTheoryList(next.copy(shownTranslations = store.translations())).reused == 7)
    check(store.translations()["monday"] == "новый личный перевод")
}

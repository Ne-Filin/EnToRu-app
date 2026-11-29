package app.entoru.driveprototype

import org.json.JSONObject
import java.util.UUID

internal class RemoteWords(private val filesMatching: (String) -> ProgressDrive) {
    private val drive = filesMatching("entoru-")

    fun load(requiredChanges: Map<String, String> = emptyMap()): Map<String, RevisionResolver.State> {
        val bases = sortedMapOf<String, String>()
        val revisions = mutableMapOf<String, MutableList<RevisionResolver.Revision>>()
        for (file in drive.list()) {
            val name = file.name
            if (!name.startsWith(WORD_PREFIX) && !name.startsWith(REVISION_PREFIX)) continue
            val base = BASE_NAME.matchEntire(name)
            val revision = REVISION_NAME.matchEntire(name)
            val match = base ?: revision ?: error("На Диске найдена запись EnToRu с некорректным именем.")
            val word = match.groupValues[1]
            val data = drive.read(file.id)
            check(data.optInt("schemaVersion") == 1 && data.opt("word") == word) {
                "Повреждена запись слова «$word»."
            }
            if (base != null) {
                val translation = data.opt("translation")
                check(translation is String && translation.isNotBlank() && translation.length <= 200) {
                    "Повреждена запись слова «$word»."
                }
                val previous = bases.put(word, translation)
                check(previous == null || previous == translation) { "Для слова «$word» найдены разные исходные переводы." }
            } else {
                revisions.getOrPut(word) { mutableListOf() }.add(decodeRevision(word, match.groupValues[2], data))
            }
        }
        for (word in revisions.keys) {
            check(word in bases) { "Для слова «$word» не найдена исходная запись." }
        }
        for ((word, id) in requiredChanges) {
            check(revisions[word]?.any { it.id == id } == true) {
                "Изменение слова «$word» ещё не подтверждено на Диске. Нажмите синхронизацию ещё раз."
            }
        }
        return bases.mapValues { (word, translation) ->
            RevisionResolver.latest(RevisionResolver.analyze(word, translation, revisions[word].orEmpty()))
        }
    }

    fun applyChanges(snapshot: String, remote: Map<String, RevisionResolver.State>): Map<String, RevisionResolver.State> {
        val changes = try { JSONObject(snapshot) } catch (_: Exception) { error("Не удалось прочитать ожидающие изменения слов.") }
        if (changes.length() == 0) return remote
        val required = mutableMapOf<String, String>()
        for (word in changes.keys()) {
            val change = changes.optJSONObject(word) ?: error("Повреждена очередь изменений.")
            val id = change.optString("opId")
            val parent = change.optString("parent")
            val raw = change.opt("translation")
            val translation = raw as? String
            val changedAt = (change.opt("changedAt") as? Number)?.toLong()
            val validTranslation = raw === JSONObject.NULL ||
                (translation != null && translation.isNotBlank() && translation.length <= 200)
            val validParent = parent == "base" || OP_ID.matches(parent)
            check(WORD.matches(word) && OP_ID.matches(id) && validParent && validTranslation &&
                changedAt != null && changedAt >= 0 && word in remote
            ) { "Повреждено ожидающее изменение слова «$word»; данные сохранены." }
            val filename = "$REVISION_PREFIX$word-$id.json"
            val exactFile = filesMatching(filename)
            val existing = exactFile.list().filter { it.name == filename }
            for (file in existing) {
                val saved = exactFile.read(file.id)
                check(saved.optInt("schemaVersion") == 1 && saved.optString("word") == word &&
                    saved.optString("opId") == id && saved.optString("parent") == parent &&
                    saved.opt("translation") == raw && saved.optLong("changedAt", -1) == changedAt
                ) { "Не совпадают данные изменения слова «$word»; локальные данные сохранены." }
            }
            if (existing.isEmpty()) {
                writeRevision(word, id, parent, translation, changedAt)
            }
            required[word] = id
        }
        return load(required)
    }

    fun applyAdditions(
        snapshot: String,
        remote: Map<String, RevisionResolver.State>,
        resolution: PendingWordResolution?
    ): Map<String, RevisionResolver.State> {
        val pending = try { JSONObject(snapshot) } catch (_: Exception) {
            error("Не удалось прочитать ожидающие отправки слова; локальный словарь сохранён.")
        }
        val translations = sortedMapOf<String, String>()
        for (word in pending.keys()) {
            val translation = pending.opt(word)
            check(translation is String) { "Некорректная локальная запись; словарь сохранён." }
            translations[word] = translation
        }
        val additions = PendingWordPlanner.plan(translations, remote, resolution)
        for (addition in additions) {
            when (addition.type) {
                PendingWordActionType.CREATE -> drive.write("$WORD_PREFIX${addition.word}.json", JSONObject()
                    .put("schemaVersion", 1).put("word", addition.word).put("translation", addition.translation))
                PendingWordActionType.UPDATE -> writeRevision(addition.word, UUID.randomUUID().toString(),
                    addition.parent!!, addition.translation, System.currentTimeMillis())
                PendingWordActionType.ACCEPT -> Unit
            }
        }
        val confirmed = if (additions.any { it.type != PendingWordActionType.ACCEPT }) load() else remote
        for (addition in additions) {
            check(confirmed[addition.word]?.translation == addition.translation) {
                "Слово «${addition.word}» ещё не подтверждено на Диске. Обновите словарь ещё раз."
            }
        }
        return confirmed
    }

    private fun decodeRevision(word: String, id: String, data: JSONObject): RevisionResolver.Revision {
        val parent = data.opt("parent")
        val parentArray = data.optJSONArray("parents")
        val translation = data.opt("translation")
        val message = "Повреждена история слова «$word»."
        check(data.opt("opId") == id && (translation === JSONObject.NULL || translation is String) &&
            (if (parentArray != null) parent == null else parent is String)
        ) { message }
        val parents = if (parentArray == null) listOf(parent as String) else
            (0 until parentArray.length()).map { parentArray.opt(it) as? String ?: error(message) }
        val changedAt = if (!data.has("changedAt")) 0L else
            (data.opt("changedAt") as? Number)?.toLong() ?: error("Повреждено время изменения слова «$word».")
        return RevisionResolver.Revision(id, parents, translation as? String, changedAt)
    }

    private fun writeRevision(word: String, id: String, parent: String, translation: String?, changedAt: Long) {
        val data = JSONObject().put("schemaVersion", 1).put("word", word).put("opId", id)
            .put("parent", parent).put("translation", translation ?: JSONObject.NULL).put("changedAt", changedAt)
        drive.write("$REVISION_PREFIX$word-$id.json", data)
    }

    private companion object {
        const val WORD_PREFIX = "entoru-word-v1-"
        const val REVISION_PREFIX = "entoru-rev-v1-"
        val WORD = Regex("[a-z]{1,100}")
        val OP_ID = Regex("[0-9a-f]{8}-[0-9a-f]{4}-4[0-9a-f]{3}-[89ab][0-9a-f]{3}-[0-9a-f]{12}")
        val BASE_NAME = Regex("^$WORD_PREFIX([a-z]{1,100})\\.json$")
        val REVISION_NAME = Regex("^$REVISION_PREFIX([a-z]{1,100})-([0-9a-f-]{36})\\.json$")
    }
}

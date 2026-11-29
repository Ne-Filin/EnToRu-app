package app.entoru.driveprototype

import android.content.SharedPreferences
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

data class DriveFile(val id: String, val name: String)
interface ProgressDrive {
    fun list(): List<DriveFile>
    fun read(id: String): JSONObject
    fun write(name: String, data: JSONObject)
}
data class ProgressValue(val due: Long, val successes: Int) {
    fun encoded() = "$due:$successes"
    companion object {
        fun parse(value: String): ProgressValue {
            val match = Regex("^(\\d{1,15}):([0-6])$").matchEntire(value) ?: throw IllegalStateException("Повреждён прогресс повторений.")
            val due = match.groupValues[1].toLongOrNull() ?: throw IllegalStateException("Повреждён прогресс повторений.")
            if (due > 253402300799999L) throw IllegalStateException("Повреждена дата повторения.")
            return ProgressValue(due, match.groupValues[2].toInt())
        }
    }
}
data class ProgressOption(val label: String, val value: ProgressValue, val local: Boolean)
data class ProgressConflict(val word: String, val heads: List<String>, val options: List<ProgressOption>) : Exception()
data class ProgressResolution(val word: String, val heads: List<String>, val option: ProgressOption)
data class ProgressSnapshot(val present: Boolean, val value: ProgressValue, val head: String?, val dirty: Boolean)
data class ProgressResult(val word: String, val head: String, val value: ProgressValue, val expectedLocal: ProgressSnapshot)
private data class ProgressGraph(val state: RevisionResolver.State, val ids: Set<String>)

internal fun SharedPreferences.progressSnapshot(word: String) = ProgressSnapshot(
    contains("due:$word") || contains("successes:$word"),
    ProgressValue(getLong("due:$word", 0L), getInt("successes:$word", 0)),
    getString("progressHead:$word", null),
    getBoolean("progressDirty:$word", false)
)

class ProgressSync(private val drive: ProgressDrive, private val prefs: SharedPreferences) {
    private val prefix = "entoru-progress-v1-"
    private val namePattern = Regex("^entoru-progress-v1-([a-z]{1,100})-([0-9a-f-]{36})\\.json$")

    private fun graphs(): Map<String, ProgressGraph> {
        val events = mutableMapOf<String, MutableList<RevisionResolver.Revision>>()
        for (file in drive.list()) {
            if (!file.name.startsWith(prefix)) continue
            val match = namePattern.matchEntire(file.name) ?: throw IllegalStateException("Некорректное имя файла прогресса.")
            val word = match.groupValues[1]
            val data = drive.read(file.id)
            val id = data.opt("opId")
            val parent = data.opt("parent")
            val parentArray = data.optJSONArray("parents")
            val due = data.opt("due")
            val successes = data.opt("successes")
            if (data.optInt("schemaVersion") != 1 || data.opt("word") != word || id !is String || id != match.groupValues[2] || due !is Number || successes !is Number || (parentArray != null && parent != null) || (parentArray == null && parent !is String)) throw IllegalStateException("Повреждён прогресс слова «$word».")
            val dueLong = due.toLong()
            val successInt = successes.toInt()
            if (due.toDouble() != dueLong.toDouble() || successes.toDouble() != successInt.toDouble()) throw IllegalStateException("Повреждён прогресс слова «$word».")
            val value = ProgressValue.parse("$dueLong:$successInt")
            val parents = if (parentArray != null) (0 until parentArray.length()).map { parentArray.opt(it) as? String ?: throw IllegalStateException("Повреждён прогресс слова «$word».") } else listOf(parent as String)
            events.getOrPut(word) { mutableListOf() }.add(RevisionResolver.Revision(id, parents, value.encoded()))
        }
        return events.mapValues { (word, list) -> ProgressGraph(RevisionResolver.analyze(word, "0:0", list), list.map { it.id }.toSet()) }
    }

    private fun state(word: String, all: Map<String, ProgressGraph>): ProgressGraph = all[word] ?: ProgressGraph(RevisionResolver.resolve(word, "0:0", emptyList()), emptySet())
    private fun heads(graph: ProgressGraph): List<String> = (if (graph.state.isConflict) graph.state.candidates.map { it.head } else listOf(graph.state.head)).sorted()
    private fun local(word: String) = ProgressValue(prefs.getLong("due:$word", 0L), prefs.getInt("successes:$word", 0))
    private fun hasLocal(word: String) = prefs.contains("due:$word") || prefs.contains("successes:$word")
    private fun localDirty(word: String) = prefs.getBoolean("progressDirty:$word", false) || (prefs.getString("progressHead:$word", null) == null && hasLocal(word))
    private fun showValue(value: ProgressValue) = if (value.due == 0L) "без повторений" else "дата: ${java.text.DateFormat.getDateTimeInstance(java.text.DateFormat.SHORT, java.text.DateFormat.SHORT).format(java.util.Date(value.due))}, серия: ${value.successes}"

    private fun conflict(word: String, graph: ProgressGraph): ProgressConflict {
        val options = mutableListOf<ProgressOption>()
        if (hasLocal(word) && localDirty(word)) options.add(ProgressOption("На этом телефоне: ${showValue(local(word))}", local(word), true))
        val tips = if (graph.state.isConflict) graph.state.candidates else listOf(graph.state)
        tips.forEachIndexed { index, tip ->
            val value = ProgressValue.parse(tip.translation)
            options.add(ProgressOption("На Диске, вариант ${index + 1}: ${showValue(value)}", value, false))
        }
        return ProgressConflict(word, heads(graph), options)
    }

    private fun write(word: String, parents: List<String>, value: ProgressValue): String {
        val op = UUID.randomUUID().toString()
        val data = JSONObject().put("schemaVersion", 1).put("word", word).put("opId", op)
            .put("parents", JSONArray(parents)).put("due", value.due).put("successes", value.successes)
        drive.write("$prefix$word-$op.json", data)
        return op
    }

    fun sync(words: Set<String>, resolution: ProgressResolution?): List<ProgressResult> {
        val expectedLocal = words.associateWith { prefs.progressSnapshot(it) }
        var all = graphs()
        if (resolution != null) {
            if (!words.contains(resolution.word)) throw IllegalStateException("Слово больше не найдено; обновите словарь.")
            var graph = state(resolution.word, all)
            if (heads(graph) != resolution.heads.sorted()) throw IllegalStateException("Варианты прогресса изменились. Обновите словарь и выберите снова.")
            if (resolution.option.local && (!hasLocal(resolution.word) || local(resolution.word) != resolution.option.value)) throw IllegalStateException("Прогресс на телефоне изменился. Выберите вариант снова.")
            if (!resolution.option.local) {
                val options = (if (graph.state.isConflict) graph.state.candidates else listOf(graph.state)).map { ProgressValue.parse(it.translation) }
                if (!options.contains(resolution.option.value)) throw IllegalStateException("Вариант на Диске изменился. Выберите снова.")
            }
            // Keep a distinct unsynced local result in the history even when the user chooses the cloud value.
            val currentTips = if (graph.state.isConflict) graph.state.candidates else listOf(graph.state)
            if (hasLocal(resolution.word) && localDirty(resolution.word) && currentTips.none { ProgressValue.parse(it.translation) == local(resolution.word) }) {
                val parent = prefs.getString("progressHead:${resolution.word}", null) ?: "base"
                if (parent != "base" && !graph.ids.contains(parent)) throw IllegalStateException("История прогресса неполная. Данные на телефоне сохранены.")
                val localId = write(resolution.word, listOf(parent), local(resolution.word))
                all = graphs()
                graph = state(resolution.word, all)
                val expectedHeads = (resolution.heads.filter { it != parent } + localId).sorted()
                if (heads(graph) != expectedHeads) throw IllegalStateException("Варианты прогресса изменились. Обновите словарь и выберите снова.")
            }
            val id = write(resolution.word, heads(graph), resolution.option.value)
            all = graphs()
            val after = state(resolution.word, all).state
            if (after.isConflict || after.head != id) throw IllegalStateException("Выбор ещё не подтверждён на Диске. Обновите словарь и проверьте прогресс.")
        }
        val actions = mutableMapOf<String, ProgressDecision.Action>()
        for (word in words.sorted()) {
            val graph = state(word, all)
            if (graph.state.isConflict) throw conflict(word, graph)
            val remote = ProgressValue.parse(graph.state.translation)
            val resolvedNow = resolution?.word == word
            val action = if (resolvedNow) ProgressDecision.Action.ADOPT else ProgressDecision.decide(hasLocal(word), localDirty(word), prefs.getString("progressHead:$word", null), local(word).encoded(), graph.state.head, remote.encoded(), graph.ids)
            if (action == ProgressDecision.Action.CONFLICT) throw conflict(word, graph)
            if (action == ProgressDecision.Action.MISSING_HISTORY) throw IllegalStateException("История прогресса «$word» неполная. Данные на телефоне сохранены.")
            actions[word] = action
        }
        val uploaded = mutableMapOf<String, String>()
        for ((word, action) in actions) if (action == ProgressDecision.Action.PUSH) uploaded[word] = write(word, listOf(state(word, all).state.head), local(word))
        if (uploaded.isNotEmpty()) all = graphs()
        val result = mutableListOf<ProgressResult>()
        for (word in words.sorted()) {
            val graph = state(word, all)
            if (graph.state.isConflict) throw conflict(word, graph)
            if (uploaded.containsKey(word) && graph.state.head != uploaded[word]) throw IllegalStateException("Прогресс «$word» ещё не подтверждён на Диске. Обновите словарь ещё раз.")
            result.add(ProgressResult(word, graph.state.head, ProgressValue.parse(graph.state.translation), expectedLocal.getValue(word)))
        }
        return result
    }
}

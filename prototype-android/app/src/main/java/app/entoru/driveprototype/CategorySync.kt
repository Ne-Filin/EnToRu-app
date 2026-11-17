package app.entoru.driveprototype

import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

data class CategoryList(val id: String, val name: String, val words: List<String>)
data class CategoryChoice(val head: String, val lists: List<CategoryList>)
data class CategoryState(val head: String?, val lists: List<CategoryList>, val choices: List<CategoryChoice>) {
    val conflict: Boolean get() = choices.size > 1
}
data class CategoryConflict(val options: List<CategoryChoice>) : Exception()
data class CategoryAction(val expectedHead: String, val lists: List<CategoryList>, val deleteListId: String? = null, val deleteExclusive: Boolean = false)
data class CategoryResolution(val heads: List<String>, val choice: CategoryChoice)
data class PendingCategoryMissing(val id: String, val words: List<String>) : Exception()

object CategoryCodec {
    private val uuid = Regex("[0-9a-f]{8}-[0-9a-f]{4}-4[0-9a-f]{3}-[89ab][0-9a-f]{3}-[0-9a-f]{12}")
    fun encode(lists: List<CategoryList>): JSONArray {
        validate(lists)
        return JSONArray().apply { lists.forEach { put(JSONObject().put("id", it.id).put("name", it.name).put("words", JSONArray(it.words))) } }
    }
    fun decode(array: JSONArray): List<CategoryList> {
        if (array.length() > 200) throw IllegalStateException("Слишком много списков.")
        val result = (0 until array.length()).map { i ->
            val entry = array.optJSONObject(i) ?: throw IllegalStateException("Повреждён список.")
            val id = entry.opt("id") as? String ?: throw IllegalStateException("Повреждён список.")
            val name = entry.opt("name") as? String ?: throw IllegalStateException("Повреждён список.")
            val words = entry.optJSONArray("words") ?: throw IllegalStateException("Повреждён список.")
            if (words.length() > 10000) throw IllegalStateException("Список слишком велик.")
            CategoryList(id, name, (0 until words.length()).map { words.opt(it) as? String ?: throw IllegalStateException("Повреждён состав списка.") })
        }
        validate(result)
        return result
    }
    private fun validate(lists: List<CategoryList>) {
        if (lists.size > 200 || lists.map { it.id }.distinct().size != lists.size || lists.any { !uuid.matches(it.id) || it.name.isBlank() || it.name != it.name.trim() || it.name.length > 60 || it.words.size > 10000 || it.words.distinct().size != it.words.size || it.words.any { word -> !word.matches(Regex("[a-z]{1,100}")) } }) throw IllegalStateException("Повреждены списки или их состав.")
    }
    fun exclusive(lists: List<CategoryList>, id: String): List<String> {
        val source = lists.find { it.id == id } ?: throw IllegalStateException("Список не найден.")
        val elsewhere = lists.filter { it.id != id }.flatMap { it.words }.toSet()
        return source.words.filter { it !in elsewhere }
    }
    fun addPending(lists: List<CategoryList>, pending: Map<String, List<String>>): List<CategoryList> {
        validate(lists)
        var result = lists
        for ((id, additions) in pending) {
            if (!uuid.matches(id) || additions.any { !it.matches(Regex("[a-z]{1,100}")) }) throw IllegalStateException("Повреждены ожидающие изменения списков.")
            val selected = result.find { it.id == id } ?: throw PendingCategoryMissing(id, additions)
            result = result.map { if (it.id == id) selected.copy(words = (selected.words + additions).distinct()) else it }
        }
        validate(result)
        return result
    }
}

class CategorySync(private val drive: ProgressDrive) {
    private val prefix = "entoru-categories-v1-"
    private val namePattern = Regex("^entoru-categories-v1-([0-9a-f-]{36})\\.json$")
    fun load(): CategoryState {
        val revisions = mutableListOf<RevisionResolver.Revision>()
        for (file in drive.list()) {
            if (!file.name.startsWith(prefix)) continue
            val id = namePattern.matchEntire(file.name)?.groupValues?.get(1) ?: throw IllegalStateException("Некорректное имя файла списков.")
            val data = drive.read(file.id)
            val parent = data.opt("parent")
            val parents = data.optJSONArray("parents")
            val array = data.optJSONArray("lists")
            if (data.optInt("schemaVersion") != 1 || data.opt("opId") != id || array == null || (parents != null && parent != null) || (parents == null && parent !is String)) throw IllegalStateException("Повреждена история списков.")
            val snapshot = CategoryCodec.encode(CategoryCodec.decode(array)).toString()
            if (snapshot.length > 1024 * 1024) throw IllegalStateException("Списки слишком велики.")
            val parentList = if (parents != null) (0 until parents.length()).map { parents.opt(it) as? String ?: throw IllegalStateException("Повреждена история списков.") } else listOf(parent as String)
            revisions.add(RevisionResolver.Revision(id, parentList, snapshot))
        }
        val state = RevisionResolver.analyze("categories", "[]", revisions, 1024 * 1024)
        val candidates = (if (state.isConflict) state.candidates else listOf(state)).map { CategoryChoice(it.head, CategoryCodec.decode(JSONArray(it.translation))) }
        return if (state.isConflict) CategoryState(null, emptyList(), candidates) else CategoryState(state.head, candidates.single().lists, candidates)
    }
    fun write(parents: List<String>, lists: List<CategoryList>): String {
        val array = CategoryCodec.encode(lists)
        if (array.toString().length > 1024 * 1024) throw IllegalStateException("Списки слишком велики.")
        val id = UUID.randomUUID().toString()
        drive.write("$prefix$id.json", JSONObject().put("schemaVersion", 1).put("opId", id).put("parents", JSONArray(parents)).put("lists", array))
        return id
    }
}

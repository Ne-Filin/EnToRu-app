package app.entoru.driveprototype

import org.json.JSONObject
import org.json.JSONArray
import java.io.File
import java.util.UUID

private class CategoryMemoryDrive : ProgressDrive {
    val files = linkedMapOf<String, Pair<String, JSONObject>>()
    override fun list() = files.map { (id, value) -> DriveFile(id, value.first) }
    override fun read(id: String) = files.getValue(id).second
    override fun write(name: String, data: JSONObject) { files[UUID.randomUUID().toString()] = name to JSONObject(data.toString()) }
}
fun main() {
    val fixture = JSONObject(File("tools/category-fixture.json").readText()).getJSONArray("events")
    val drive = CategoryMemoryDrive()
    for (i in 0 until fixture.length()) {
        val event = fixture.getJSONObject(i)
        drive.write("entoru-categories-v1-${event.getString("opId")}.json", event)
    }
    val sync = CategorySync(drive)
    val conflict = sync.load()
    check(conflict.conflict && conflict.choices.size == 2) { "concurrent category edits" }
    val keep = conflict.choices.first { it.lists.isNotEmpty() }
    val source = keep.lists.first { it.name == "Мебель" }
    check(CategoryCodec.exclusive(keep.lists, source.id) == listOf("table")) { "shared words must not be exclusive" }
    val rebased = CategoryCodec.addPending(keep.lists, mapOf(source.id to listOf("chair", "lamp")))
    check(rebased.first { it.id == source.id }.words == listOf("chair", "table", "lamp")) { "offline membership rebasing" }
    try { CategoryCodec.addPending(keep.lists, mapOf("eeeeeeee-eeee-4eee-8eee-eeeeeeeeeeee" to listOf("lamp"))); error("missing category ignored") } catch (_: PendingCategoryMissing) { }
    val mergedId = sync.write(conflict.choices.map { it.head }, keep.lists)
    val merged = sync.load()
    check(!merged.conflict && merged.head == mergedId && merged.lists == keep.lists) { "resolve category conflict" }
    check(CategoryCodec.decode(CategoryCodec.encode(merged.lists)) == merged.lists) { "category encoding" }
    val androidEvents = JSONArray()
    drive.files.values.forEach { androidEvents.put(it.second) }
    File(".test-out/categories-from-android.json").writeText(androidEvents.toString())
    val chromeEvents = JSONArray(File(".test-out/categories-from-chrome.json").readText())
    val fromChrome = CategoryMemoryDrive()
    for (i in 0 until chromeEvents.length()) {
        val event = chromeEvents.getJSONObject(i)
        fromChrome.write("entoru-categories-v1-${event.getString("opId")}.json", event)
    }
    val chromeState = CategorySync(fromChrome).load()
    check(!chromeState.conflict && chromeState.lists.single().name == "Быт" && chromeState.lists.single().words == listOf("chair")) { "Chrome to Android category compatibility" }
    val dictionary = JSONObject(File("prototype-android/app/src/main/assets/dictionary.json").readText())
    check(LocalDictionary.lookup(dictionary, "went").any { it.form == "go" }) { "irregular form" }
    check(LocalDictionary.lookup(dictionary, "dogs").any { it.form == "dog" }) { "plural" }
    check(LocalDictionary.lookup(dictionary, "qwertyy").isEmpty()) { "unknown word" }
    println("Android category conflict resolution, shared words and actual offline dictionary verified.")
}

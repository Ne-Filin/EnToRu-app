package app.entoru.driveprototype

import android.content.SharedPreferences
import org.json.JSONObject
import java.util.UUID

private class MemoryPrefs : SharedPreferences {
    val map = mutableMapOf<String, Any>()
    override fun contains(key: String) = map.containsKey(key)
    override fun getLong(key: String, fallback: Long) = map[key] as? Long ?: fallback
    override fun getInt(key: String, fallback: Int) = map[key] as? Int ?: fallback
    override fun getBoolean(key: String, fallback: Boolean) = map[key] as? Boolean ?: fallback
    override fun getString(key: String, fallback: String?) = map[key] as? String ?: fallback
    fun accept(result: ProgressResult) {
        map["due:${result.word}"] = result.value.due
        map["successes:${result.word}"] = result.value.successes
        map["progressHead:${result.word}"] = result.head
        map["progressDirty:${result.word}"] = false
    }
    fun review(word: String, due: Long, successes: Int) {
        map["due:$word"] = due; map["successes:$word"] = successes; map["progressDirty:$word"] = true
    }
}
private class MemoryDrive : ProgressDrive {
    val entries = linkedMapOf<String, Pair<String, JSONObject>>()
    var failAfterWrite = false
    override fun list() = entries.map { (id, entry) -> DriveFile(id, entry.first) }
    override fun read(id: String) = entries.getValue(id).second
    override fun write(name: String, data: JSONObject) {
        entries[UUID.randomUUID().toString()] = name to data
        if (failAfterWrite) { failAfterWrite = false; throw IllegalStateException("simulated connection loss") }
    }
}
fun main() {
    val drive = MemoryDrive()
    val a = MemoryPrefs().apply { map["due:book"] = 1000L; map["successes:book"] = 2 }
    val first = ProgressSync(drive, a).sync(setOf("book"), null).single()
    check(first.value == ProgressValue(1000, 2) && drive.entries.size == 1) { "existing progress migration" }
    a.accept(first)
    val b = MemoryPrefs()
    val fromCloud = ProgressSync(drive, b).sync(setOf("book"), null).single()
    check(fromCloud.value == first.value) { "restore on second phone" }
    b.accept(fromCloud)
    a.review("book", 2000, 3)
    b.review("book", 3000, 0)
    b.accept(ProgressSync(drive, b).sync(setOf("book"), null).single())
    val conflict = try { ProgressSync(drive, a).sync(setOf("book"), null); error("conflict missed") } catch (e: ProgressConflict) { e }
    check(conflict.options.any { it.local && it.value == ProgressValue(2000, 3) })
    check(conflict.options.any { !it.local && it.value == ProgressValue(3000, 0) })
    check(a.getLong("due:book", 0) == 2000L) { "conflict changed local data" }
    val chosen = conflict.options.first { it.local }
    val merged = ProgressSync(drive, a).sync(setOf("book"), ProgressResolution("book", conflict.heads, chosen)).single()
    a.accept(merged)
    val onB = ProgressSync(drive, b).sync(setOf("book"), null).single()
    check(onB.value == ProgressValue(2000, 3)) { "resolution should sync to another phone" }
    b.accept(onB)
    a.review("book", 4000, 4)
    drive.failAfterWrite = true
    try { ProgressSync(drive, a).sync(setOf("book"), null); error("expected connection error") } catch (e: IllegalStateException) { check(e.message == "simulated connection loss") }
    check(a.getLong("due:book", 0) == 4000L && a.getBoolean("progressDirty:book", false)) { "failed sync lost local data" }
    val retried = ProgressSync(drive, a).sync(setOf("book"), null).single()
    check(retried.value == ProgressValue(4000, 4)) { "retry after successful remote write" }
    a.accept(retried)
    b.accept(ProgressSync(drive, b).sync(setOf("book"), null).single())
    a.review("book", 4500, 2)
    b.review("book", 4700, 3)
    b.accept(ProgressSync(drive, b).sync(setOf("book"), null).single())
    val remoteChoiceConflict = try { ProgressSync(drive, a).sync(setOf("book"), null); error("conflict missed") } catch (e: ProgressConflict) { e }
    val remoteChoice = remoteChoiceConflict.options.first { !it.local && it.value.due == 4700L }
    val remoteMerged = ProgressSync(drive, a).sync(setOf("book"), ProgressResolution("book", remoteChoiceConflict.heads, remoteChoice)).single()
    check(remoteMerged.value.due == 4700L && drive.entries.values.any { (_, data) -> data.opt("due") == 4500L }) { "choosing cloud should retain local history" }
    a.accept(remoteMerged)
    val fork1 = UUID.randomUUID().toString()
    val fork2 = UUID.randomUUID().toString()
    for ((id, due) in listOf(fork1 to 5000L, fork2 to 6000L)) {
        drive.write("entoru-progress-v1-book-$id.json", JSONObject().put("schemaVersion", 1).put("word", "book").put("opId", id).put("parent", remoteMerged.head).put("due", due).put("successes", 1))
    }
    val fork = try { ProgressSync(drive, a).sync(setOf("book"), null); error("fork missed") } catch (e: ProgressConflict) { e }
    check(fork.options.count { !it.local } == 2) { "both remote branches should be offered" }
    val diskChoice = fork.options.first { !it.local && it.value.due == 5000L }
    val forkMerged = ProgressSync(drive, a).sync(setOf("book"), ProgressResolution("book", fork.heads, diskChoice)).single()
    check(forkMerged.value.due == 5000L) { "merge should preserve chosen branch" }
    println("Progress migration, restore, two-device conflict resolution and interrupted sync verified against simulated Drive.")
}

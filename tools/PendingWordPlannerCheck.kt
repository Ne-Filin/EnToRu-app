package app.entoru.driveprototype

fun main() {
    val pending = mapOf("book" to "книга")
    val create = PendingWordPlanner.plan(pending, emptyMap(), null).single()
    check(create.type == PendingWordActionType.CREATE)
    val existing = RevisionResolver.State("base", "книга")
    check(PendingWordPlanner.plan(pending, mapOf("book" to existing), null).single().type == PendingWordActionType.ACCEPT)
    val deleted = RevisionResolver.State("old", null)
    check(PendingWordPlanner.plan(pending, mapOf("book" to deleted), null).single().parent == "old")
    val other = RevisionResolver.State("current", "том")
    try { PendingWordPlanner.plan(pending, mapOf("book" to other), null); error("conflict missed") } catch (_: PendingWordConflict) { }
    val local = PendingWordResolution("book", "книга", "current", "том", true)
    check(PendingWordPlanner.plan(pending, mapOf("book" to other), local).single().type == PendingWordActionType.UPDATE)
    val cloud = local.copy(chooseLocal = false)
    check(PendingWordPlanner.plan(pending, mapOf("book" to other), cloud).single().translation == "том")
    try { PendingWordPlanner.plan(pending, mapOf("book" to RevisionResolver.State("new", "том")), cloud); error("stale resolution") } catch (_: IllegalStateException) { }
    println("Pending word creation, restoration, conflicts and stale choices verified.")
}

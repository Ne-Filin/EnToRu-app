package app.entoru.driveprototype

fun main() {
    check(listProgress(emptyList()) { true } == ListProgress(0, 0))
    check(listProgress(emptyList()) { true }.percentage == 0)
    val progress = listProgress(listOf("book", "chair", "book")) { it == "book" }
    check(progress.total == 2 && progress.remembered == 1 && progress.percentage == 50)
    check(progress.newWords == 1 && progress.fraction == .5f)
    check(ListProgress(3, 1).fraction == 1f / 3f && ListProgress(3, 1).percentage == 33)
    check(ListProgress(0, 0).fraction == 0f && ListProgress(0, 0).newWords == 0)
    check(listProgress(listOf("book")) { false }.percentage == 0)
    check(listProgress(listOf("book")) { true }.percentage == 100)
    check(reviewIsDue(0L, 100L))
    check(reviewIsDue(99L, 100L))
    check(reviewIsDue(100L, 100L))
    check(!reviewIsDue(101L, 100L))
    println("List counts, exact progress fraction, and the review cutoff verified.")
}

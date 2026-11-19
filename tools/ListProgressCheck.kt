package app.entoru.driveprototype

fun main() {
    check(listProgress(emptyList()) { true } == ListProgress(0, 0))
    check(listProgress(emptyList()) { true }.percentage == 0)
    val progress = listProgress(listOf("book", "chair", "book")) { it == "book" }
    check(progress.total == 2 && progress.remembered == 1 && progress.percentage == 50)
    check(listProgress(listOf("book")) { false }.percentage == 0)
    check(listProgress(listOf("book")) { true }.percentage == 100)
    println("List progress: empty, unique words and remembered percentages verified.")
}

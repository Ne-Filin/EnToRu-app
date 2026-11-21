package app.entoru.driveprototype

import java.io.File

fun main() {
    check(BookCatalog.books.size == 2 && BookCatalog.books.map { it.id }.distinct().size == 2)
    for (book in BookCatalog.books) {
        val raw = File("prototype-android/app/src/main/assets/${book.asset}").readText(Charsets.UTF_8)
        check(raw.contains("Project Gutenberg") && raw.contains("THE FULL PROJECT GUTENBERG LICENSE"))
        val story = BookText.story(raw, book)
        check(story.startsWith(book.bodyStart) && story.length > 4000)
        check("[Illustration]" !in story && "THE FULL PROJECT GUTENBERG LICENSE" !in story)
        check(story.contains("\n\n"))
        if (book.id == "peter_rabbit") check(story.endsWith("THE END"))
        if (book.id == "gift_magi") check(story.endsWith("They are the magi."))
        check(BookCatalog.find(book.id) == book)
    }
    check(BookCatalog.find("missing") == null)
    try { BookText.story("broken", BookCatalog.books.first()); error("invalid source accepted") } catch (_: IllegalArgumentException) { }
    println("Both original books, story boundaries, licences and formatting verified.")
}

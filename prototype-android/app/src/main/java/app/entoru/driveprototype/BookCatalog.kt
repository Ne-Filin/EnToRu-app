package app.entoru.driveprototype

data class Book(
    val id: String,
    val title: String,
    val author: String,
    val level: String,
    val description: String,
    val asset: String,
    val sourceUrl: String,
    val bodyStart: String,
    val bodyEnd: String
)

object BookCatalog {
    val books = listOf(
        Book("peter_rabbit", "The Tale of Peter Rabbit", "Beatrix Potter", "B1–B2", "Короткая сказка", "books/pg14838.txt", "https://www.gutenberg.org/ebooks/14838", "Once upon a time there were four little Rabbits", "End of Project Gutenberg's The Tale of Peter Rabbit"),
        Book("gift_magi", "The Gift of the Magi", "O. Henry", "B2–C1", "Короткий рассказ", "books/pg7256.txt", "https://www.gutenberg.org/ebooks/7256", "One dollar and eighty-seven cents.", "End of the Project Gutenberg EBook of The Gift of the Magi")
    )
    fun find(id: String?): Book? = books.find { it.id == id }
}

object BookText {
    /** The original file is retained unchanged; this only formats its story for display. */
    fun story(raw: String, book: Book): String {
        val text = raw.replace("\r\n", "\n").replace('\r', '\n')
        val start = text.indexOf(book.bodyStart)
        val end = if (start >= 0) text.indexOf(book.bodyEnd, start) else -1
        require(start >= 0 && end > start) { "Не удалось прочитать текст книги." }
        return text.substring(start, end)
            .replace(Regex("(?m)^[ \\t]*\\[Illustration[^\\]]*][ \\t]*$"), "")
            .split(Regex("\\n[ \\t]*\\n+"))
            .map { it.trim().replace(Regex("[ \\t]*\\n[ \\t]*"), " ") }
            .filter { it.isNotBlank() }
            .joinToString("\n\n")
    }
}

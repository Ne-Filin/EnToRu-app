package app.entoru.driveprototype

data class ListProgress(val total: Int, val remembered: Int) {
    val percentage: Int get() = if (total == 0) 0 else remembered * 100 / total
}

fun listProgress(words: Collection<String>, remembered: (String) -> Boolean): ListProgress {
    val distinct = words.distinct()
    return ListProgress(distinct.size, distinct.count(remembered))
}

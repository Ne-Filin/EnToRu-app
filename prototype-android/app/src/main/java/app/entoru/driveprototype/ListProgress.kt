package app.entoru.driveprototype

data class ListProgress(val total: Int, val remembered: Int) {
    val newWords: Int get() = total - remembered
    val fraction: Float get() = if (total == 0) 0f else remembered.toFloat() / total
    val percentage: Int get() = if (total == 0) 0 else (remembered.toLong() * 100 / total).toInt()
}

fun listProgress(words: Collection<String>, remembered: (String) -> Boolean): ListProgress {
    val distinct = words.distinct()
    return ListProgress(distinct.size, distinct.count(remembered))
}

fun reviewIsDue(due: Long, now: Long): Boolean = due <= now

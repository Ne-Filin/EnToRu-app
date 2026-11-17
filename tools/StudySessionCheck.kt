package app.entoru.driveprototype

fun main() {
    val words = listOf(StudyWord("book", "книга"), StudyWord("novel", "книга"), StudyWord("chair", "стул"), StudyWord("desk", "стол"), StudyWord("home", "дом"), StudyWord("work", "работа"))
    val s = StudySession(words, 42)
    repeat(words.size) { s.advance() }
    check(s.phase == 1 && s.batch().size == 5)
    check(!s.pair(0, 2) && s.matchedWords.isEmpty())
    check(s.pair(0, 1)) // Two words can share one translation.
    val restored = StudySession(words, 42)
    restored.restore(s.phase, s.index, s.matchedWords.toIntArray(), s.matchedTranslations.toIntArray())
    check(restored.translationOrder() == s.translationOrder())
    check(restored.pair(1, 0))
    check(restored.pair(2, 2)); check(restored.pair(3, 3)); check(restored.pair(4, 4))
    check(restored.batch() == listOf(5))
    check(restored.pair(5, 5) && restored.phase == 2)
    repeat(words.size) { i ->
        check(restored.choices().size == 4 && restored.choices().distinct().size == 4)
        check(restored.correctChoice(i))
        if (i == 0) check(restored.correctChoice(1)) // Both words have the same saved translation.
        check(!restored.correctChoice((i + 2) % words.size))
        restored.advance()
    }
    check(restored.phase == 3)
    repeat(words.size) { restored.advance() }
    check(restored.phase == 4)
    check(restored.correctTyped("  BOOK  ") && !restored.correctTyped("bock"))
    repeat(words.size) { restored.advance() }
    check(restored.phase == StudySession.FINISHED)
    val single = StudySession(listOf(StudyWord("book", "книга")), 0)
    single.advance(); check(single.pair(0, 0)); check(single.choices() == listOf(0))
    try { StudySession(emptyList()); error("empty list accepted") } catch (_: IllegalArgumentException) { }
    println("Study stages, matching duplicates, batching, answer checks, restoration and single-word sessions verified.")
}

package app.entoru.driveprototype

fun main() {
    val words = listOf(StudyWord("book", "книга"), StudyWord("novel", "книга"), StudyWord("chair", "стул"), StudyWord("desk", "стол"), StudyWord("home", "дом"), StudyWord("work", "работа"))
    val s = StudySession(words, 42)
    s.advance(); check(s.previousIntroduction()); check(!s.previousIntroduction())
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
        check(restored.choices().size == 5 && restored.choices().distinct().size == 5)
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
    single.advance(); check(single.phase == 2 && single.choices() == listOf(0))
    single.advance(); check(single.phase == 3)
    single.advance(repeatCurrent = true); check(single.phase == 3 && single.current.word == "book")
    single.advance(); single.advance(repeatCurrent = true)
    check(single.phase == 4 && single.current.word == "book")
    single.advance(); check(single.phase == StudySession.FINISHED)

    for (size in 1..StudySession.BATCH_SIZE) {
        val study = StudySession(words.take(size), 44)
        repeat(size) { study.advance() }
        val expectedPhase = if (size < StudySession.BATCH_SIZE) 2 else 1
        check(study.phase == expectedPhase && study.index == 0)
    }
    val legacy = StudySession(words.take(4), 44)
    legacy.restore(1, 0, intArrayOf(0), intArrayOf(1))
    check(legacy.phase == 2 && legacy.index == 0 && legacy.matchedWords.isEmpty())

    val retries = StudySession(words, 43)
    repeat(words.size) { retries.advance() }
    for (i in 0 until 5) check(retries.pair(i, i))
    check(retries.pair(5, 5))
    repeat(words.size) { retries.advance() }
    check(retries.phase == 3 && retries.current.word == "book")
    retries.advance(repeatCurrent = true)
    check(retries.current.word != "book")
    val restoredRetries = StudySession(words, 43)
    restoredRetries.restore(retries.phase, retries.index, intArrayOf(), intArrayOf(), retries.savedStageOrder())
    check(restoredRetries.current == retries.current && restoredRetries.savedStageOrder().contentEquals(retries.savedStageOrder()))
    var intervening = 0
    while (restoredRetries.current.word != "book") { restoredRetries.advance(); intervening++ }
    check(intervening in 1..3)
    val hasOtherRemaining = restoredRetries.savedStageOrder().drop(restoredRetries.index + 1).any { words[it].word != "book" }
    restoredRetries.advance(repeatCurrent = true)
    check((restoredRetries.current.word != "book") == hasOtherRemaining)
    while (restoredRetries.current.word != "book") restoredRetries.advance()
    restoredRetries.advance()
    while (restoredRetries.phase == 3) restoredRetries.advance()
    check(restoredRetries.phase == 4)
    repeat(words.size - 1) { restoredRetries.advance() }
    val last = restoredRetries.current.word
    restoredRetries.advance(repeatCurrent = true)
    check(restoredRetries.current.word == last)
    restoredRetries.advance()
    check(restoredRetries.phase == StudySession.FINISHED)

    // A retry must never add an already completed word, including at the end of a stage.
    val threeWords = words.take(3)
    for (phase in 3..4) for (target in threeWords.indices) for (seed in 0L..20L) {
        val session = StudySession(threeWords, seed)
        session.restore(phase, 0, intArrayOf(), intArrayOf())
        val seen = mutableListOf<String>()
        var askedForHelp = false
        while (session.phase == phase) {
            val word = session.current.word
            seen.add(word)
            val retry = word == threeWords[target].word && !askedForHelp
            if (retry) askedForHelp = true
            session.advance(repeatCurrent = retry)
        }
        check(seen.size == 4)
        threeWords.forEachIndexed { i, word -> check(seen.count { it == word.word } == if (i == target) 2 else 1) }
        check(seen.distinct() == threeWords.map { it.word })
        if (target == threeWords.lastIndex) check(seen.takeLast(2) == listOf(threeWords[target].word, threeWords[target].word))
    }
    // Standalone review stops after the chosen exercise and can draw distractors
    // from the full list while asking only the words currently due.
    val due = listOf(words[2])
    val guess = StudySession(due, 12, 2, words)
    check(guess.phase == 2 && guess.choices().size == 5)
    check(guess.choices().count { guess.correctChoice(it) } == 1)
    guess.advance(); check(guess.phase == StudySession.FINISHED)
    val matching = StudySession(due, 12, 1, words)
    check(matching.canPair(0, 0) && matching.pair(0, 0) && matching.phase == StudySession.FINISHED)
    for (phase in 3..4) {
        val review = StudySession(due, 12, phase, words)
        review.advance(repeatCurrent = true)
        check(review.phase == phase && review.current == due.single())
        val restoredReview = StudySession(due, 12, phase, words)
        restoredReview.restore(review.phase, review.index, intArrayOf(), intArrayOf(), review.savedStageOrder())
        check(restoredReview.current == review.current && restoredReview.stageSize == review.stageSize)
        restoredReview.advance(); check(restoredReview.phase == StudySession.FINISHED)
        try { StudySession(due, 12, phase, words).restore(2, 0, intArrayOf(), intArrayOf()); error("review restored into another exercise") } catch (_: IllegalArgumentException) { }
    }
    try { StudySession(due, 12, 0); error("invalid review phase accepted") } catch (_: IllegalArgumentException) { }
    try { StudySession(emptyList()); error("empty list accepted") } catch (_: IllegalArgumentException) { }
    println("Study stages, matching, answer checks, delayed repeats, restoration and single-word sessions verified.")
}

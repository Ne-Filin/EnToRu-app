import app.entoru.driveprototype.GrammarAttempt
import app.entoru.driveprototype.GrammarCourse
import app.entoru.driveprototype.GrammarSession
import app.entoru.driveprototype.GrammarTaskKind

private fun GrammarSession.resume(attempt: GrammarAttempt) = GrammarSession(lesson, attempt)

private fun GrammarSession.fill(answer: List<String>): GrammarSession {
    val current = checkNotNull(task)
    return when (current.kind) {
        GrammarTaskKind.CHOICE -> resume(choose(answer.single()))
        GrammarTaskKind.MATCH -> answer.foldIndexed(this) { index, session, id ->
            session.resume(session.pair(index, id))
        }
        GrammarTaskKind.ORDER -> answer.fold(this) { session, id ->
            session.resume(session.addWord(id))
        }
    }
}

fun main() {
    val expected = listOf(
        listOf("I am ready.", "You are early.", "I am → I'm\nyou are → you're", "You're early.", "I am ready.", "You're early."),
        listOf("He is busy.", "She is here.", "It is blue.", "he is → he's\nshe is → she's\nit is → it's", "She is here.", "It's blue."),
        listOf("I am not ready.", "She isn't here.", "Are you early?", "Is he busy?", "Yes, I am.", "No, it isn't."),
        listOf("I am cold.", "It is warm.", "He's at home.", "You aren't alone.", "Are you tired?", "No, she isn't.")
    )
    val initialBlock = GrammarCourse.blocks.first()
    val originalLessons = initialBlock.lessons + requireNotNull(initialBlock.review)
    val ids = originalLessons.flatMap { it.tasks.map { task -> task.id } }
    check(ids.distinct().size == 24)
    for ((index, lesson) in originalLessons.withIndex()) {
        check(lesson.tasks.map { it.answerText(it.correctAnswer) } == expected[index])
        var session = GrammarSession(lesson)
        for (number in 1..6) {
            check((session.theory != null) == (number == 1 || index == 2 && number == 3))
            if (session.theory != null) session = session.resume(session.next())
            check(session.taskNumber == number && !session.canCheck && session.check() == session.attempt)
            session = session.fill(checkNotNull(session.task).correctAnswer)
            check(session.canCheck)
            session = session.resume(session.check())
            check(session.correct && session.attempt.firstTryCorrect == number)
            check(session.check() == session.attempt)
            session = session.resume(session.next())
        }
        check(session.finished && session.attempt.retries.isEmpty() && session.attempt.firstTryCorrect == 6)
    }

    val negative = GrammarCourse.lessons[2].theoryBefore.getValue(0).sections
        .flatMap { it.examples }.joinToString { it.english.lowercase() }
    check(listOf("you aren't", "you're not", "he isn't", "he's not").all(negative::contains))

    val lesson = GrammarCourse.lessons.first()
    var session = GrammarSession(lesson).let { it.resume(it.next()) }
    session = session.resume(session.choose("are")).let { it.resume(it.check()) }
    // Recreate a session from its saved feedback, then advance through a partial matching answer.
    session = GrammarSession(lesson, session.attempt.copy())
    check(!session.correct && session.attempt.retries == listOf("i-ready"))
    check(session.check() == session.attempt)
    session = session.resume(session.next()).let { it.fill(listOf("are")) }.let { it.resume(it.check()) }
    session = session.resume(session.next())
    val wrongPair = session.resume(session.pair(0, "youre"))
    check(wrongPair.attempt.pairMistake && wrongPair.attempt.draft.isEmpty() && !wrongPair.canCheck)
    val correctedPairs = wrongPair.fill(listOf("im", "youre"))
    val checkedPairs = correctedPairs.resume(correctedPairs.check())
    check(!checkedPairs.correct && checkedPairs.attempt.retries == listOf("i-ready", "i-you-match"))
    check(checkedPairs.attempt.firstTryCorrect == 1)
    val olderDraft = GrammarSession(lesson, session.attempt.copy(draft = listOf("youre", ""))).keepMatchedPairs()
    check(olderDraft.attempt.draft.all { it.isEmpty() } && olderDraft.attempt.pairMistake)
    session = session.resume(session.pair(0, "im"))
    session = GrammarSession(lesson, session.attempt.copy())
    check(!session.canCheck && session.attempt.draft == listOf("im", ""))
    check(session.pair(1, "im") == session.attempt)
    check(session.pair(0, "youre") == session.attempt)
    session = session.resume(session.pair(1, "youre"))
    check(session.canCheck)
    session = session.resume(session.check()).let { it.resume(it.next()) }
    for (number in 4..6) {
        check(session.taskNumber == number)
        val task = checkNotNull(session.task)
        if (task.kind == GrammarTaskKind.ORDER) {
            val partial = session.fill(listOf("subject", "verb", "other"))
            val edited = partial.resume(partial.removeWord("verb"))
            check(edited.attempt.draft == listOf("subject", "other") && !edited.canCheck)
            check(edited.resume(edited.addWord("verb")).attempt.draft == listOf("subject", "other", "verb"))
        }
        // Add a second mistake to confirm the queue keeps its order.
        val answer = if (number == 5) task.correctAnswer.reversed() else task.correctAnswer
        session = session.fill(answer).let { it.resume(it.check()) }.let { it.resume(it.next()) }
    }
    check(session.retrying && session.taskNumber == 1 && session.attempt.retries == listOf("i-ready", "i-build"))
    check(session.total == 6 && session.attempt.firstTryCorrect == 4)
    session = session.fill(listOf("are")).let { it.resume(it.check()) }.let { it.resume(it.next()) }
    check(session.retrying && session.taskNumber == 5)
    session = session.fill(checkNotNull(session.task).correctAnswer).let { it.resume(it.check()) }.let { it.resume(it.next()) }
    check(session.finished && session.attempt.firstTryCorrect == 4 && session.attempt.retries.size == 2)
    check(runCatching { GrammarSession(lesson, session.attempt.copy(firstTryCorrect = 6)) }.isFailure)

    println("24 grammar tasks, negative contractions, matching, word order, restored drafts and feedback, and one retry per mistake passed.")
}

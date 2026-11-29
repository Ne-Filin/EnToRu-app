package app.entoru.driveprototype

private fun advance(session: GrammarSession, attempt: GrammarAttempt) = GrammarSession(session.lesson, attempt)

private fun answer(session: GrammarSession, wrong: Boolean): GrammarSession {
    val task = requireNotNull(session.task)
    var current = session
    when (task.kind) {
        GrammarTaskKind.CHOICE -> {
            val id = if (wrong) task.options.first { it.id != task.correctAnswer.single() }.id
                else task.correctAnswer.single()
            current = advance(current, current.choose(id))
        }
        GrammarTaskKind.ORDER -> {
            val ids = if (wrong) task.correctAnswer.reversed() else task.correctAnswer
            for (id in ids) current = advance(current, current.addWord(id))
        }
        GrammarTaskKind.MATCH -> {
            if (wrong) {
                val incorrect = task.options.firstOrNull {
                    it.label != task.optionLabel(task.correctAnswer.first())
                }
                if (incorrect != null) current = advance(current, current.pair(0, incorrect.id))
            }
            for ((index, id) in task.correctAnswer.withIndex()) {
                current = advance(current, current.pair(index, id))
            }
        }
    }
    check(current.canCheck) { "Cannot check ${task.id}" }
    return advance(current, current.check())
}

fun main() {
    val course = GrammarCourse
    check(course.blocks.size == 12 && course.practices.size == 6)
    check(course.blocks.all { it.lessons.size == 3 })
    check(course.all.map { it.id }.distinct().size == course.all.size)
    for (lesson in course.all) {
        check(lesson.tasks.size == 6) { lesson.id }
        check(lesson.tasks.map { it.id }.distinct().size == lesson.tasks.size)
        check(lesson.theoryBefore[0]?.introduction?.isNotBlank() == true)
        for (task in lesson.tasks) {
            check(task.translation.isNotBlank() && task.explanation.isNotBlank()) { task.id }
            check(task.options.map { it.id }.distinct().size == task.options.size)
            check(task.correctAnswer.all { correct -> task.options.any { it.id == correct } })
            if (task.kind == GrammarTaskKind.MATCH) check(task.matchPrompts.size == task.correctAnswer.size)
        }
        var session = GrammarSession(lesson)
        session = advance(session, session.next())
        var mistakes = 0
        while (!session.finished && !session.retrying) {
            if (session.theory != null) {
                session = advance(session, session.next())
                continue
            }
            val task = requireNotNull(session.task)
            val canChooseWrong = when (task.kind) {
                GrammarTaskKind.CHOICE -> task.options.size > 1
                GrammarTaskKind.ORDER -> task.correctAnswer.map { task.optionLabel(it) }.distinct().size > 1
                GrammarTaskKind.MATCH -> task.options.map { it.label }.distinct().size > 1
            }
            val wrong = session.attempt.step % 2 == 0 && canChooseWrong
            session = answer(session, wrong)
            check(session.correct != wrong) { "Wrong result for ${task.id}" }
            if (wrong) mistakes++
            val saved = session.attempt
            session = GrammarSession(lesson, saved)
            session = advance(session, session.next())
        }
        check(session.attempt.retries.size == mistakes)
        check(session.attempt.firstTryCorrect == lesson.tasks.size - mistakes)
        while (!session.finished) {
            val task = requireNotNull(session.task)
            val canChooseWrong = when (task.kind) {
                GrammarTaskKind.CHOICE -> task.options.size > 1
                GrammarTaskKind.ORDER -> task.correctAnswer.map { task.optionLabel(it) }.distinct().size > 1
                GrammarTaskKind.MATCH -> task.options.map { it.label }.distinct().size > 1
            }
            val retryWrong = canChooseWrong && session.attempt.step % 2 == 0
            val previousRetries = session.attempt.retries
            session = answer(session, retryWrong)
            check(session.correct != retryWrong)
            check(session.attempt.retries == previousRetries)
            session = advance(session, session.next())
        }
        check(session.attempt.firstTryCorrect == lesson.tasks.size - mistakes)
    }
    val repeated = course.find("b5-positive")!!.tasks.last()
    var same = GrammarSession(course.find("b5-positive")!!,
        GrammarAttempt(step = 5, theoryPending = false, firstTryCorrect = 5))
    for (index in repeated.matchPrompts.indices) {
        val id = repeated.options[index].id
        same = advance(same, same.pair(index, id))
    }
    same = advance(same, same.check())
    check(same.correct) { "Identical visible matching options must be interchangeable" }
    val sandwich = course.find("practice-shopping")!!.tasks[3]
    check(sandwich.answerText(sandwich.correctAnswer) == "I'd like a sandwich, please.")
    check(sandwich.options.none { it.label.contains(',') })
    println("Verified ${course.blocks.size} blocks, ${course.practices.size} practices, ${course.all.size} lessons, answers, retries and restored attempts.")
}

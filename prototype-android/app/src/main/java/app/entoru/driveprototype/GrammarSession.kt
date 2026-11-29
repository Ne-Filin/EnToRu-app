package app.entoru.driveprototype

data class GrammarAttempt(
    val step: Int = 0,
    val retries: List<String> = emptyList(),
    val firstTryCorrect: Int = 0,
    val theoryPending: Boolean = true,
    val checked: Boolean = false,
    val draft: List<String> = emptyList(),
    val pairMistake: Boolean = false
)

class GrammarSession(val lesson: GrammarLesson, val attempt: GrammarAttempt = GrammarAttempt()) {
    val total = lesson.tasks.size
    val finished = attempt.step == total + attempt.retries.size
    val retrying = attempt.step >= total && !finished
    val theory = lesson.theoryBefore[attempt.step]?.takeIf { attempt.theoryPending }
    val task: GrammarTask? = when {
        finished -> null
        retrying -> lesson.tasks.first { it.id == attempt.retries[attempt.step - total] }
        else -> lesson.tasks[attempt.step]
    }
    private val expectedSize = task?.correctAnswer?.size ?: 0
    val taskNumber = task?.let { lesson.tasks.indexOf(it) + 1 } ?: total
    val canCheck = theory == null && !attempt.checked && task != null &&
        attempt.draft.size == expectedSize && attempt.draft.none { it.isEmpty() }
    val correct = attempt.checked && answerIsCorrect()

    init {
        require(attempt.step in 0..total + attempt.retries.size)
        val mainAnswered = (attempt.step + if (attempt.checked) 1 else 0).coerceAtMost(total)
        val knownIds = lesson.tasks.take(mainAnswered).map { it.id }.toSet()
        require(attempt.retries.distinct().size == attempt.retries.size && knownIds.containsAll(attempt.retries))
        require(attempt.firstTryCorrect == mainAnswered - attempt.retries.size)
        require(!attempt.theoryPending || theory != null)
        if (task == null || theory != null) require(!attempt.checked && attempt.draft.isEmpty())
        require(!attempt.pairMistake || task?.kind == GrammarTaskKind.MATCH && theory == null)
        if (task != null) {
            val assigned = attempt.draft.filter { it.isNotEmpty() }
            require(assigned.distinct().size == assigned.size && assigned.all { id -> task.options.any { it.id == id } })
            if (task.kind == GrammarTaskKind.MATCH) require(attempt.draft.isEmpty() || attempt.draft.size == expectedSize)
            else require(assigned.size == attempt.draft.size && assigned.size <= expectedSize)
            if (attempt.checked) {
                require(assigned.size == expectedSize)
                if (!retrying) require((task.id in attempt.retries) == !correct)
            }
        }
    }

    private fun editable(kind: GrammarTaskKind) = theory == null && !attempt.checked && task?.kind == kind
    private fun sameMatchOption(current: GrammarTask, index: Int, optionId: String) =
        current.optionLabel(optionId) == current.optionLabel(current.correctAnswer[index])

    private fun answerIsCorrect(): Boolean {
        val current = task ?: return false
        if (attempt.pairMistake || attempt.draft.size != current.correctAnswer.size) return false
        return attempt.draft.indices.all { sameMatchOption(current, it, attempt.draft[it]) }
    }

    fun choose(id: String): GrammarAttempt {
        if (!editable(GrammarTaskKind.CHOICE) || task?.options?.none { it.id == id } != false) return attempt
        return attempt.copy(draft = listOf(id))
    }

    fun pair(promptIndex: Int, optionId: String): GrammarAttempt {
        val current = task ?: return attempt
        if (!editable(GrammarTaskKind.MATCH) || promptIndex !in 0 until expectedSize ||
            current.options.none { it.id == optionId }) return attempt
        val draft = attempt.draft.ifEmpty { List(expectedSize) { "" } }
        if (draft[promptIndex].isNotEmpty() || optionId in draft) return attempt
        if (!sameMatchOption(current, promptIndex, optionId)) return attempt.copy(pairMistake = true)
        return attempt.copy(draft = draft.mapIndexed { index, id -> if (index == promptIndex) optionId else id })
    }

    // Older builds allowed incorrect pairs to remain in the draft until checking.
    fun keepMatchedPairs(): GrammarSession {
        if (task?.kind != GrammarTaskKind.MATCH) return this
        if (attempt.checked || attempt.draft.isEmpty()) return this
        val current = requireNotNull(task)
        val matched = attempt.draft.mapIndexed { index, id ->
            id.takeIf { it.isNotEmpty() && sameMatchOption(current, index, it) }.orEmpty()
        }
        if (matched == attempt.draft) return this
        return GrammarSession(lesson, attempt.copy(draft = matched, pairMistake = true))
    }

    fun addWord(id: String): GrammarAttempt {
        if (!editable(GrammarTaskKind.ORDER) || id in attempt.draft || task?.options?.none { it.id == id } != false) return attempt
        return attempt.copy(draft = attempt.draft + id)
    }

    fun removeWord(id: String): GrammarAttempt {
        if (!editable(GrammarTaskKind.ORDER) || id !in attempt.draft) return attempt
        return attempt.copy(draft = attempt.draft - id)
    }

    fun check(): GrammarAttempt {
        val current = task ?: return attempt
        if (!canCheck) return attempt
        val isCorrect = answerIsCorrect()
        return attempt.copy(
            checked = true,
            retries = if (!isCorrect && !retrying) attempt.retries + current.id else attempt.retries,
            firstTryCorrect = if (isCorrect && !retrying) attempt.firstTryCorrect + 1 else attempt.firstTryCorrect
        )
    }

    fun next(): GrammarAttempt {
        if (theory != null) return attempt.copy(theoryPending = false)
        if (!attempt.checked) return attempt
        val step = attempt.step + 1
        return attempt.copy(
            step = step, theoryPending = step in lesson.theoryBefore, checked = false,
            draft = emptyList(), pairMistake = false
        )
    }
}

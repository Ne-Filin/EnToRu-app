package app.entoru.driveprototype

/**
 * Grammar content stays separate from vocabulary and its review schedule.
 * IDs are stable because saved attempts refer to them.
 */
internal object AdditionalGrammarContent {
    val blocks: List<GrammarBlock> by lazy { grammarBlocks2To4() + grammarBlocks5To8() + grammarBlocks9To12() }
    val practices: List<GrammarLesson> by lazy { situationalPractices() }
}

internal class LessonBuilder(
    private val id: String,
    private val title: String,
    private val subtitle: String,
    private val rule: String,
    private val sections: List<GrammarTheorySection>
) {
    private val tasks = mutableListOf<GrammarTask>()

    fun choice(
        example: String,
        correct: String,
        wrong: String,
        translation: String,
        explanation: String = rule,
        context: String? = null
    ) {
        val number = tasks.size + 1
        val right = GrammarOption("right", correct)
        val distractor = GrammarOption("wrong", wrong)
        val options = if (number % 2 == 0) listOf(distractor, right) else listOf(right, distractor)
        tasks.add(GrammarTask(
            "$id-$number", GrammarTaskKind.CHOICE, "Выберите подходящий вариант.",
            example.takeIf { it.isNotBlank() },
            listOfNotNull(context, translation.takeIf { it.isNotBlank() }).joinToString("\n").ifBlank { null },
            options, listOf(right.id), translation, explanation
        ))
    }

    fun order(sentence: String, translation: String, explanation: String = rule, context: String? = null) {
        val number = tasks.size + 1
        val punctuation = sentence.last().takeIf { it == '?' || it == '!' || it == '.' }?.toString() ?: ""
        val words = sentence.removeSuffix(punctuation).split(" ").filter { it.isNotBlank() }
        val commas = words.indices.filter { words[it].endsWith(",") }
        val options = words.mapIndexed { index, word -> GrammarOption("w$index", word.removeSuffix(",")) }
        tasks.add(GrammarTask(
            "$id-$number", GrammarTaskKind.ORDER, "Соберите предложение из слов.",
            null, listOfNotNull(context, translation).joinToString("\n"),
            options.reversed(), options.map { it.id }, translation, explanation,
            punctuation = punctuation, commasAfter = commas
        ))
    }

    fun match(vararg pairs: Pair<String, String>, explanation: String = rule, context: String? = null) {
        val number = tasks.size + 1
        val options = pairs.mapIndexed { index, pair -> GrammarOption("m$index", pair.second) }
        tasks.add(GrammarTask(
            "$id-$number", GrammarTaskKind.MATCH, "Найдите соответствия.",
            null, context, options.reversed(), options.map { it.id },
            pairs.joinToString("\n") { "${it.first} — ${it.second}" }, explanation,
            matchPrompts = pairs.map { it.first }
        ))
    }

    fun build(expectedTasks: Int = 6, vocabulary: LessonWordSet? = null): GrammarLesson {
        require(tasks.size == expectedTasks) { "Lesson $id must have $expectedTasks tasks" }
        val theory = GrammarTheory("$id-theory", title, rule, sections, vocabulary)
        return GrammarLesson(id, title, subtitle, mapOf(0 to theory), tasks.toList(), rule)
    }
}

internal fun lesson(
    id: String, title: String, subtitle: String, rule: String,
    example1: Pair<String, String>, example2: Pair<String, String>,
    contents: LessonBuilder.() -> Unit
): GrammarLesson = lesson(id, title, subtitle, rule, listOf(
    GrammarTheorySection("Примеры", "", listOf(
        GrammarExample(example1.first, example1.second),
        GrammarExample(example2.first, example2.second)
    ))
), contents)

internal fun lesson(
    id: String, title: String, subtitle: String, rule: String,
    sections: List<GrammarTheorySection>, contents: LessonBuilder.() -> Unit
): GrammarLesson {
    val builder = LessonBuilder(id, title, subtitle, rule, sections)
    builder.contents()
    return builder.build()
}

internal fun block(
    number: Int, title: String, subtitle: String,
    first: GrammarLesson, second: GrammarLesson, third: GrammarLesson, review: GrammarLesson
) = GrammarBlock("beginner-$number", title, subtitle, listOf(first, second, third), review)

package app.entoru.driveprototype

internal object ElementaryContent {
    val blocks by lazy { elementaryBlocks1To3() + elementaryBlocks4To6() + elementaryBlocks7To9() + elementaryBlocks10To12() }
    val practices by lazy { elementaryPractices() }
}

internal fun elementaryBlock(number: Int, title: String, subtitle: String, vararg lessons: GrammarLesson, review: GrammarLesson? = null) =
    GrammarBlock("elementary-$number", title, subtitle, lessons.toList(), review)

internal fun elementaryLesson(
    ref: String, title: String, subtitle: String, introduction: String, sections: List<GrammarTheorySection>,
    vocabulary: LessonWordSet? = null, taskCount: Int = 6, contents: LessonBuilder.() -> Unit
): GrammarLesson {
    val titleWithNumber = if (ref.first().isDigit()) "${ref.uppercase()}. $title" else title
    return LessonBuilder("elementary-$ref", titleWithNumber, subtitle, introduction, sections)
        .apply(contents).build(taskCount, vocabulary)
}

internal fun theorySection(marker: String, explanation: String, vararg examples: Pair<String, String>) =
    GrammarTheorySection(marker, explanation, examples.map { (english, russian) -> GrammarExample(english, russian) })

internal fun lessonWords(ref: String, title: String, vararg words: Pair<String, String>) =
    LessonWordSet("elementary-$ref-words", title, words.map { (english, russian) -> LessonWord(english, russian) })

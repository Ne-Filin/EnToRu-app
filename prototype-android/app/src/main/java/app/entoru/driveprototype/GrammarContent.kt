package app.entoru.driveprototype

enum class GrammarTaskKind { CHOICE, MATCH, ORDER }

data class GrammarOption(val id: String, val label: String)
data class GrammarExample(val english: String, val russian: String)
data class GrammarTheorySection(
    val marker: String,
    val explanation: String,
    val examples: List<GrammarExample>
)

data class LessonWord(val english: String, val russian: String)
data class LessonWordSet(val id: String, val title: String, val words: List<LessonWord>)

data class GrammarTheory(
    val id: String,
    val title: String,
    val introduction: String,
    val sections: List<GrammarTheorySection> = emptyList(),
    val vocabulary: LessonWordSet? = null
)

data class GrammarTask(
    val id: String,
    val kind: GrammarTaskKind,
    val instruction: String,
    val example: String?,
    val hint: String?,
    val options: List<GrammarOption>,
    val correctAnswer: List<String>,
    val translation: String,
    val explanation: String,
    val matchPrompts: List<String> = emptyList(),
    val punctuation: String = ".",
    val commasAfter: List<Int> = emptyList()
) {
    fun optionLabel(id: String) = options.first { it.id == id }.label

    fun answerText(answer: List<String>): String = when (kind) {
        GrammarTaskKind.CHOICE -> {
            val option = optionLabel(answer.single())
            if (example?.contains("___") == true) example.replace("___", option) else option
        }
        GrammarTaskKind.MATCH -> matchPrompts.zip(answer).joinToString("\n") { (prompt, id) -> "$prompt → ${optionLabel(id)}" }
        GrammarTaskKind.ORDER -> answer.mapIndexed { index, id ->
            optionLabel(id) + if (index in commasAfter) "," else ""
        }.joinToString(" ") + punctuation
    }
}

data class GrammarLesson(
    val id: String,
    val title: String,
    val subtitle: String,
    val theoryBefore: Map<Int, GrammarTheory>,
    val tasks: List<GrammarTask>,
    val reminder: String
)

data class GrammarBlock(
    val id: String,
    val title: String,
    val subtitle: String,
    val lessons: List<GrammarLesson>,
    val review: GrammarLesson? = null
)

enum class GrammarLevel(val title: String) { BEGINNER("Beginner"), ELEMENTARY("Elementary") }

object GrammarCourse {
    const val id = "beginner-introductions"
    const val title = "Знакомство"
    const val level = "Beginner"

    private val amAre = listOf(GrammarOption("am", "am"), GrammarOption("are", "are"))
    private val forms = listOf(GrammarOption("am", "am"), GrammarOption("is", "is"), GrammarOption("are", "are"))

    private fun choice(
        id: String, instruction: String, example: String, hint: String?,
        options: List<GrammarOption>, correct: String, translation: String, explanation: String
    ) = GrammarTask(id, GrammarTaskKind.CHOICE, instruction, example, hint, options, listOf(correct), translation, explanation)

    private fun match(
        id: String, prompts: List<String>, options: List<GrammarOption>, correct: List<String>,
        translation: String, explanation: String
    ) = GrammarTask(
        id, GrammarTaskKind.MATCH, "Подберите сокращение к каждой полной форме.",
        null, null, options, correct, translation, explanation, matchPrompts = prompts
    )

    private fun order(
        id: String, translation: String, subject: String, verb: String, other: String,
        explanation: String, question: Boolean = false
    ): GrammarTask {
        val punctuation = if (question) "?" else "."
        val answer = if (question) listOf("verb", "subject", "other") else listOf("subject", "verb", "other")
        return GrammarTask(
            id, GrammarTaskKind.ORDER,
            if (question) "Соберите вопрос из слов." else "Соберите предложение в полной форме.",
            null, translation,
            listOf(GrammarOption("other", other), GrammarOption("subject", subject), GrammarOption("verb", verb)),
            answer, translation, explanation, punctuation = punctuation
        )
    }

    val lessons = listOf(
        GrammarLesson(
            "i-you", "Я и ты", "I am / you are",
            mapOf(0 to GrammarTheory(
                "i-you-rule", "I am / you are",
                "По-русски мы говорим «Я готов». В английском между «я» и «готов» нужен глагол be — в этом случае am.",
                listOf(
                    GrammarTheorySection(
                        "I + am",
                        "I означает «я». С I используем am.\nВ разговоре I am часто сокращается до I'm.",
                        listOf(
                            GrammarExample("I am ready. → I'm ready.", "Я готов(а)."),
                            GrammarExample("I'm at home.", "Я дома."),
                            GrammarExample("I am tired.", "Я устал(а).")
                        )
                    ),
                    GrammarTheorySection(
                        "You + are",
                        "You означает «ты» или «вы». В обоих случаях ставим are.\nКороткая форма you are — you're.",
                        listOf(
                            GrammarExample("You are early. → You're early.", "Ты пришёл / пришла рано."),
                            GrammarExample("You're right.", "Ты прав(а)."),
                            GrammarExample("You are here.", "Ты здесь.")
                        )
                    )
                )
            )),
            listOf(
                choice("i-ready", "Выберите форму глагола.", "I ___ ready.", "I — я · ready — готов(а)",
                    amAre, "am", "Я готов(а).", "С I используем am: I am ready."),
                choice("you-early", "Выберите форму глагола.", "You ___ early.", "you — ты · early — рано",
                    amAre, "are", "Ты пришёл / пришла рано.", "С you используем are: You are early."),
                match("i-you-match", listOf("I am", "you are"),
                    listOf(GrammarOption("youre", "you're"), GrammarOption("im", "I'm")), listOf("im", "youre"),
                    "I am — я · you are — ты", "I'm = I am, а you're = you are."),
                choice("you-short", "Выберите предложение с тем же смыслом.", "You are early.", null,
                    listOf(GrammarOption("youre", "You're early."), GrammarOption("im", "I'm early.")), "youre",
                    "Ты пришёл / пришла рано.", "You're — сокращение от you are. I'm означает I am."),
                order("i-build", "Я готов(а).", "I", "am", "ready", "В утверждении сначала идёт I, затем am и ready."),
                choice("you-translation", "Выберите сокращение по смыслу.", "___ early.", "Ты пришёл / пришла рано.",
                    listOf(GrammarOption("im", "I'm"), GrammarOption("youre", "You're")), "youre",
                    "Ты пришёл / пришла рано.", "Ты — это you, поэтому здесь You're. I'm — про себя.")
            ),
            "I am → I'm. You are → you're. С I пишем am, а с you — are."
        ),
        GrammarLesson(
            "he-she-it", "Он, она, это", "he / she / it is",
            mapOf(0 to GrammarTheory(
                "he-she-it-rule", "He / she / it is",
                "У he, she и it одна форма глагола be — is. Слово после is может описывать человека или предмет либо показывать, где он находится.",
                listOf(
                    GrammarTheorySection(
                        "He + is",
                        "He — «он». He is можно сократить до he's.",
                        listOf(
                            GrammarExample("He is busy. → He's busy.", "Он занят."),
                            GrammarExample("He's at home.", "Он дома.")
                        )
                    ),
                    GrammarTheorySection(
                        "She + is",
                        "She — «она». Полная форма she is сокращается до she's.",
                        listOf(
                            GrammarExample("She is here. → She's here.", "Она здесь."),
                            GrammarExample("She's ready.", "Она готова.")
                        )
                    ),
                    GrammarTheorySection(
                        "It + is",
                        "It часто заменяет название предмета. По-русски это может быть «он», «она» или «оно».\nIt is сокращается до it's.",
                        listOf(
                            GrammarExample("It is blue. → It's blue.", "Оно синее."),
                            GrammarExample("It's on the table.", "Оно на столе.")
                        )
                    )
                )
            )),
            listOf(
                choice("he-busy", "Выберите форму глагола.", "He ___ busy.", "he — он · busy — занят",
                    forms, "is", "Он занят.", "Для he, she и it подходит is: He is busy."),
                choice("she-here", "Выберите форму глагола.", "She ___ here.", "she — она · here — здесь",
                    forms, "is", "Она здесь.", "Для he, she и it подходит is: She is here."),
                choice("it-blue", "Выберите форму глагола.", "It ___ blue.", "it — оно · blue — синий",
                    forms, "is", "Оно синее.", "Для he, she и it подходит is: It is blue."),
                match("he-she-it-match", listOf("he is", "she is", "it is"),
                    listOf(GrammarOption("its", "it's"), GrammarOption("hes", "he's"), GrammarOption("shes", "she's")),
                    listOf("hes", "shes", "its"), "he — он · she — она · it — оно",
                    "He is сокращаем до he's, she is — до she's, it is — до it's."),
                order("she-build", "Она здесь.", "She", "is", "here", "В утверждении сначала идёт she, затем is и here."),
                choice("it-short", "Выберите предложение с тем же смыслом.", "It is blue.", null,
                    listOf(GrammarOption("its", "It's blue."), GrammarOption("hes", "He's blue.")), "its",
                    "Оно синее.", "It's — сокращение от it is. He's означает he is.")
            ),
            "He, she и it требуют is. Сокращённые формы: he's, she's, it's."
        ),
        GrammarLesson(
            "questions-negatives", "Вопросы и отрицания", "not, порядок слов и краткие ответы",
            mapOf(
                0 to GrammarTheory(
                    "negative-rule", "Отрицание",
                    "Чтобы сказать «не», оставьте am, is или are на месте и поставьте not сразу после глагола.",
                    listOf(
                        GrammarTheorySection(
                            "I am not",
                            "В коротком варианте I am превращается в I'm, а not остаётся отдельным словом.",
                            listOf(
                                GrammarExample("I am not ready. → I'm not ready.", "Я не готов(а)."),
                                GrammarExample("I'm not tired.", "Я не устал(а).")
                            )
                        ),
                        GrammarTheorySection(
                            "You are not",
                            "Есть два сокращения: you aren't и you're not. Смысл у них одинаковый.",
                            listOf(
                                GrammarExample("You aren't late.", "Ты не опоздал(а)."),
                                GrammarExample("You're not late.", "Ты не опоздал(а).")
                            )
                        ),
                        GrammarTheorySection(
                            "He / she / it is not",
                            "Можно сократить is not до isn't или соединить местоимение с is: he's not, she's not, it's not.",
                            listOf(
                                GrammarExample("He isn't busy. / He's not busy.", "Он не занят."),
                                GrammarExample("She isn't here. / She's not here.", "Её здесь нет."),
                                GrammarExample("It isn't blue. / It's not blue.", "Оно не синее.")
                            )
                        )
                    )
                ),
                2 to GrammarTheory(
                    "question-rule", "Вопрос и краткий ответ",
                    "Если на вопрос можно ответить «да» или «нет», поставьте am, is или are перед местоимением.",
                    listOf(
                        GrammarTheorySection(
                            "Порядок слов",
                            "В утверждении сначала местоимение, в вопросе — глагол. Остальные слова остаются на своих местах.",
                            listOf(
                                GrammarExample("You are early. → Are you early?", "Ты пришёл / пришла рано?"),
                                GrammarExample("He is busy. → Is he busy?", "Он занят?"),
                                GrammarExample("Am I late?", "Я опоздал(а)?")
                            )
                        ),
                        GrammarTheorySection(
                            "Краткое «да»",
                            "После Yes назовите местоимение и полную форму глагола. Когда вас спрашивают Are you…?, отвечайте от себя — I am.",
                            listOf(
                                GrammarExample("Are you ready? — Yes, I am.", "Ты готов(а)? — Да, готов(а)."),
                                GrammarExample("Is he busy? — Yes, he is.", "Он занят? — Да, занят."),
                                GrammarExample("Am I late? — Yes, you are.", "Я опоздал(а)? — Да, ты опоздал(а).")
                            )
                        ),
                        GrammarTheorySection(
                            "Краткое «нет»",
                            "После No используйте not или короткую форму вроде isn't. С I говорим I'm not.",
                            listOf(
                                GrammarExample("No, I'm not.", "Нет, я не …"),
                                GrammarExample("No, she isn't.", "Нет, она не …"),
                                GrammarExample("No, it isn't.", "Нет, оно не …")
                            )
                        )
                    )
                )
            ),
            listOf(
                choice("i-not", "Выберите форму для отрицания.", "I ___ not ready.", "I — я · not — не · ready — готов(а)",
                    forms, "am", "Я не готов(а).", "После I ставим am, затем not: I am not ready."),
                choice("she-not-short", "Выберите равнозначное отрицание.", "She is not here.", null,
                    listOf(GrammarOption("isnt", "She isn't here."), GrammarOption("arent", "She aren't here.")), "isnt",
                    "Её здесь нет.", "She требует is. Is not сокращается до isn't."),
                order("you-question", "Ты пришёл / пришла рано?", "you", "Are", "early",
                    "В вопросе are стоит перед you: Are you early?", question = true),
                order("he-question", "Он занят?", "he", "Is", "busy",
                    "В вопросе is стоит перед he: Is he busy?", question = true),
                choice("you-yes", "Ответьте на вопрос «Да».", "Are you ready?", "Ты готов(а)?",
                    listOf(GrammarOption("am", "Yes, I am."), GrammarOption("is", "Yes, I is.")), "am",
                    "Да, я готов(а).", "You в вопросе относится к вам, поэтому отвечаем от I. С I используем am."),
                choice("it-no", "Ответьте на вопрос «Нет».", "Is it blue?", "Оно синее?",
                    listOf(GrammarOption("is", "No, it is."), GrammarOption("isnt", "No, it isn't.")), "isnt",
                    "Нет, оно не синее.", "В кратком ответе «нет» после it ставим is not, сокращённо isn't.")
            ),
            "В отрицании добавляем not. В вопросе ставим am, is или are перед местоимением. В ответе «да» оставляем полную форму."
        )
    )

    val review = GrammarLesson(
        "introductions-review", "Повторить блок", "Шесть заданий на все правила блока",
        mapOf(0 to GrammarTheory("review-intro", "Итоговое повторение", "Повторим формы, вопросы и отрицания.")),
        listOf(
            choice("review-i-cold", "Выберите форму глагола.", "I ___ cold.", "I — я · cold — холодно",
                forms, "am", "Мне холодно.", "С I используем am: I am cold."),
            choice("review-it-warm", "Выберите форму глагола.", "It ___ warm.", "it — оно · warm — тёплый",
                forms, "is", "Оно тёплое.", "С it используем is: It is warm."),
            choice("review-he-short", "Выберите предложение с тем же смыслом.", "He is at home.", null,
                listOf(GrammarOption("hes", "He's at home."), GrammarOption("shes", "She's at home.")), "hes",
                "Он дома.", "He is сокращается до he's. She's означает she is."),
            choice("review-you-not", "Выберите равнозначное отрицание.", "You are not alone.", null,
                listOf(GrammarOption("isnt", "You isn't alone."), GrammarOption("arent", "You aren't alone.")), "arent",
                "Ты не один / не одна.", "После you используем are. Are not сокращается до aren't."),
            order("review-you-question", "Ты устал / устала?", "you", "Are", "tired",
                "В общем вопросе ставим are перед you.", question = true),
            choice("review-she-no", "Ответьте на вопрос «Нет».", "Is she ready?", "Она готова?",
                listOf(GrammarOption("isnt", "No, she isn't."), GrammarOption("arent", "No, she aren't.")), "isnt",
                "Нет, она не готова.", "После she используем is. Для ответа «нет» добавляем not: No, she isn't.")
        ),
        "I am, you are, he / she / it is. Добавляем not в отрицаниях, а в вопросах ставим глагол перед местоимением."
    )

    val blocks: List<GrammarBlock> by lazy {
        listOf(GrammarBlock(id, title, "am / is / are", lessons, review)) + AdditionalGrammarContent.blocks
    }
    val practices: List<GrammarLesson> by lazy { AdditionalGrammarContent.practices }
    fun blocksFor(level: GrammarLevel) = when (level) {
        GrammarLevel.BEGINNER -> blocks
        GrammarLevel.ELEMENTARY -> ElementaryContent.blocks
    }

    fun practiceAfter(level: GrammarLevel, blockIndex: Int): GrammarLesson? = when (level) {
        GrammarLevel.BEGINNER -> practices.getOrNull(blockIndex / 2).takeIf { blockIndex % 2 == 1 }
        GrammarLevel.ELEMENTARY -> ElementaryContent.practices.getOrNull(blockIndex / 2).takeIf { blockIndex % 2 == 0 }
    }

    val all: List<GrammarLesson> by lazy {
        GrammarLevel.entries.flatMap { level ->
            blocksFor(level).flatMapIndexed { index, block ->
                block.lessons + listOfNotNull(block.review, practiceAfter(level, index))
            }
        }
    }
    fun find(id: String?) = all.find { it.id == id }
    fun levelOf(lesson: GrammarLesson) = if (lesson.id.startsWith("elementary-")) GrammarLevel.ELEMENTARY else GrammarLevel.BEGINNER
    fun blockFor(lesson: GrammarLesson) = blocksFor(levelOf(lesson)).find { lesson in it.lessons || lesson == it.review }
    fun isReview(lesson: GrammarLesson) = blockFor(lesson)?.review == lesson
}

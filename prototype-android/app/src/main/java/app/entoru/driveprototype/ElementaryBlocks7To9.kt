package app.entoru.driveprototype

internal fun elementaryBlocks7To9() = listOf(
    // ENR-33
    elementaryBlock(7, "События прошлого — was / were и Past Simple", "Was, were и was born · Окончание -ed · Неправильные формы и could",
        elementaryLesson(
            "7a", "Was / were и образование слов", "Was, were и was born",
            "Продолжим тему прошедшего времени из Beginner. С формами was и were можно рассказать, где кто-то был и когда родился.",
            listOf(
                theorySection("Утверждение и вопрос",
                    "I, he, she, it употребляем с was. You, we, they — с were. В отрицании используем wasn't или weren't. В вопросе ставим was/were перед подлежащим.",
                    "Were they at home yesterday?" to "Они вчера были дома?",
                    "Yes, they were." to "Да, были.",
                    "No, they weren't." to "Нет, не были."),
                theorySection("Когда кто-то родился",
                    "Для одного человека говорим was born, с you и во множественном числе — were born. Это готовое сочетание.",
                    "She was born in May." to "Она родилась в мае.",
                    "When were you born?" to "Когда вы родились?"),
                theorySection("Профессии и -er",
                    "У некоторых занятий название профессии получается с -er. Проверяйте написание отдельных слов: например, после drive добавляется только r.",
                    "paint — painter" to "рисовать — художник",
                    "drive — driver" to "водить — водитель")
            ),
            vocabulary = lessonWords("7a", "Люди и профессии",
                "painter" to "художник", "singer" to "певец/певица", "writer" to "писатель",
                "driver" to "водитель", "actor" to "актёр")
        ) {
            choice("I ___ at home yesterday", "was", "were",
                "Вчера я был(а) дома.", "С I в прошедшем времени be принимает форму was.")
            choice("They ___ at home yesterday", "were", "was",
                "Вчера они были дома.", "С they используем were.")
            choice("She ___ here yesterday", "wasn't", "weren't",
                "Вчера её здесь не было.", "С she используем was, в отрицании — wasn't.")
            choice("When ___ she born?", "was", "were",
                "Когда она родилась?", "С she употребляем was born. В вопросе was стоит перед she.", context = "Когда она родилась?")
            choice("Were they at home?", "Yes, they were", "Yes, they was",
                "Да, они были дома.", "В коротком ответе с they повторяем were.", context = "Да")
            choice("paint → ___", "painter", "paintor",
                "Художник, который рисует красками.", "У paint это профессия с суффиксом -er: painter.")
        },
        elementaryLesson(
            "7b", "Правильные глаголы в прошлом", "Окончание -ed",
            "Past Simple описывает завершённое событие или привычку, которая была в прошлом. Начнём с правильных глаголов.",
            listOf(
                theorySection("Когда ставить -ed",
                    "В утверждении форма одинаковая для всех лиц. Обычно прибавляем -ed. У глаголов на e дописываем -d, согласная + y превращается в -ied. После короткого ударного гласного в слове stop удваиваем p.",
                    "We visited the market yesterday." to "Мы вчера сходили на рынок.",
                    "As a child I walked there every week." to "В детстве я ходил(а) туда каждую неделю.",
                    "stop — stopped" to "остановиться — остановился"),
                theorySection("Вопросы и отрицания",
                    "В вопросе ставим did перед подлежащим. Для отрицания используем didn't. После did и didn't нужна начальная форма глагола.",
                    "Did they visit the market?" to "Они ходили на рынок?",
                    "He didn't work yesterday." to "Он вчера не работал."),
                theorySection("Когда произошло?",
                    "Обстоятельство времени показывает, что период завершился. Сравните выражения для прошлой недели и количества дней назад.",
                    "last week" to "на прошлой неделе",
                    "two days ago" to "два дня назад")
            ),
            vocabulary = lessonWords("7b", "Время в прошлом",
                "yesterday" to "вчера", "last" to "прошлый/последний", "ago" to "назад",
                "morning" to "утро", "evening" to "вечер", "last week" to "на прошлой неделе",
                "two days ago" to "два дня назад")
        ) {
            choice("Yesterday we ___ the market", "visited", "visit",
                "Вчера мы сходили на рынок.", "Visit — правильный глагол, в Past Simple добавляем -ed.")
            choice("Last week she ___ music", "studied", "studyed",
                "На прошлой неделе она занималась музыкой.", "В study после согласной букву y заменяем на -ied.")
            choice("The bus ___ yesterday", "stopped", "stoped",
                "Вчера автобус остановился.", "У stop удваиваем p перед -ed: stopped.")
            choice("He didn't ___ yesterday", "work", "worked",
                "Вчера он не работал.", "После didn't глагол work остаётся без -ed.")
            choice("Did they ___ the market?", "visit", "visited",
                "Они сходили на рынок?", "После Did используем начальную форму visit.")
            choice("I ___ there every week as a child", "walked", "walk",
                "В детстве я ходил(а) туда каждую неделю.", "Регулярное действие в завершённый период тоже описывается Past Simple: walked.", context = "В детстве это было каждую неделю")
        },
        elementaryLesson(
            "7c", "Неправильные глаголы и could", "Неправильные формы и could",
            "Некоторые формы в утверждениях нужно запомнить. После did, didn't и could снова используем начальную форму.",
            listOf(
                theorySection("Формы без -ed",
                    "В Past Simple неправильные глаголы меняются по-разному. Проверяйте форму по примеру.",
                    "go — went" to "идти — шёл",
                    "have — had" to "иметь — имел",
                    "get — got" to "получать — получил",
                    "take — took" to "брать — взял",
                    "see — saw" to "видеть — видел"),
                theorySection("Как задавать вопрос и отрицать",
                    "Did показывает прошедшее время, поэтому смысловой глагол возвращается в начальную форму. У отрицания схема такая же.",
                    "We went home." to "Мы пошли домой.",
                    "Did you go?" to "Ты ходил(а)?",
                    "I didn't go." to "Я не пошёл / не пошла."),
                theorySection("Could для умения в прошлом",
                    "Could и couldn't выражают умение или его отсутствие в прошлом. В вопросе could идёт перед подлежащим. Предлог to перед следующим глаголом не нужен.",
                    "I could swim at six." to "Я умел(а) плавать в шесть лет.",
                    "Could they swim?" to "Они умели плавать?"),
                theorySection("Готовые сочетания",
                    "Дословный перевод бывает неестественным, поэтому запомните сочетания вместе.",
                    "go home" to "идти домой",
                    "have breakfast" to "завтракать",
                    "get a message" to "получить сообщение")
            ),
            vocabulary = lessonWords("7c", "Неправильные глаголы",
                "go" to "идти", "have" to "иметь", "get" to "получать",
                "take" to "брать", "see" to "видеть")
        ) {
            choice("Yesterday I ___ home", "went", "goed",
                "Вчера я пошёл / пошла домой.", "Прошедшая утвердительная форма go — went.")
            choice("They ___ a picnic last week", "had", "haved",
                "На прошлой неделе они устроили пикник.", "У have форма Past Simple — had.")
            choice("Did she ___ home?", "go", "went",
                "Она пошла домой?", "После did используем go.")
            choice("He didn't ___ the bag", "take", "took",
                "Он не взял сумку.", "После didn't используем take. Took подходит для утвердительной формы.")
            choice("I ___ swim at six", "could", "did can",
                "Я умел(а) плавать в шесть лет.", "Прошедшая форма can для умения — could.", context = "В шесть лет умел плавать")
            order("Could they swim?",
                "Они умели плавать?", "В вопросе сначала could, затем they и начальная форма swim.")
        }
    ),
    // ENR-34
    elementaryBlock(8, "Истории и дома — прошлое и there is / was", "Рассказ в прошлом · Что есть в доме? · Что было и где?",
        elementaryLesson(
            "8a", "Рассказ в Past Simple", "Рассказ в прошлом",
            "Объединим be, could и обычные глаголы, чтобы рассказывать о нескольких событиях в прошлом.",
            listOf(
                theorySection("Состояние и события",
                    "Was/were показывают состояние в прошлом. Для завершённых действий используем Past Simple. У части глаголов есть -ed, а неправильные формы нужно запомнить.",
                    "The street was quiet." to "Улица была тихой.",
                    "We entered the room." to "Мы вошли в комнату.",
                    "Then we saw a shadow." to "Затем мы увидели тень."),
                theorySection("Как спросить о прошлом",
                    "С обычными глаголами используем did или didn't и начальную форму. Was, were и could сами идут перед подлежащим в вопросе. Could превращается в couldn't в отрицании.",
                    "Did she see it?" to "Она это видела?",
                    "Could you hear it?" to "Ты мог(ла) это слышать?",
                    "She couldn't hear." to "Она не слышала.")
            ),
            vocabulary = lessonWords("8a", "История",
                "door" to "дверь", "street" to "улица", "noise" to "шум",
                "shadow" to "тень", "story" to "история")
        ) {
            choice("Yesterday the street ___ quiet", "was", "were",
                "Вчера улица была тихой.", "Улица одна. Для неё используем was.")
            choice("We ___ a shadow yesterday", "saw", "see",
                "Вчера мы увидели тень.", "В утвердительном Past Simple see меняется на saw.")
            choice("They ___ the room.", "entered", "enter",
                "Они вошли в комнату.", "В завершённом событии enter получает -ed.", context = "Действие произошло в прошлом.")
            choice("Did she ___ a noise?", "hear", "heard",
                "Она слышала шум?", "После did ставим начальную форму hear.")
            choice("She ___ hear", "couldn't", "didn't can",
                "Она не слышала.", "Отрицательная форма could — couldn't.")
            choice("Were they outside?", "No, they weren't", "No, they didn't",
                "Нет, они были в помещении.", "В вопросе с Were в коротком отрицательном ответе используем weren't.", context = "Нет")
        },
        elementaryLesson(
            "8b", "Дом: there is / there are", "Что есть в доме?",
            "There is/are сообщает, что предмет существует или находится в каком-то месте.",
            listOf(
                theorySection("Один или несколько предметов",
                    "Для одного предмета употребляем there is или there's, для нескольких — there are. Некоторые предложения с несколькими предметами используют some, когда точное число неизвестно.",
                    "There's a sofa." to "Есть диван.",
                    "There are some shelves." to "Есть полки."),
                theorySection("Отрицания и вопросы",
                    "There isn't a … для одного предмета и there aren't any … для нескольких. В вопросе Is/Are переносим перед there. В нейтральном вопросе с множественным числом подходит any.",
                    "Is there a kitchen?" to "Есть кухня?",
                    "Are there any chairs?" to "Есть стулья?",
                    "There aren't any shelves." to "Полок нет."),
                theorySection("There или it",
                    "There is вводит предмет. После этого it может заменить этот предмет в описании.",
                    "There's a sofa. It's blue." to "Есть диван. Он синий.")
            ),
            vocabulary = lessonWords("8b", "Дом",
                "kitchen" to "кухня", "bedroom" to "спальня", "hallway" to "прихожая/коридор",
                "bathroom" to "ванная", "sofa" to "диван")
        ) {
            choice("There ___ a sofa", "is", "are",
                "Есть диван.", "Для одного предмета используем there is.")
            choice("There ___ two bedrooms", "are", "is",
                "Есть две спальни.", "Для нескольких предметов употребляем there are.")
            choice("There aren't ___ shelves", "any", "some",
                "Полок нет.", "В обычном отрицании с множественным числом ставим any.")
            choice("___ there a kitchen?", "Is", "Are",
                "Есть кухня?", "Один предмет, поэтому вопрос начинаем с Is there.")
            choice("___ there any chairs?", "Are", "Is",
                "Есть стулья?", "Множественное число chairs требует Are there.")
            choice("___ is blue", "It", "There",
                "Он синий.", "It заменяет уже названный диван.", context = "Диван уже упомянут")
        },
        elementaryLesson(
            "8c", "There was / there were и положение", "Что было и где?",
            "По той же схеме можно сказать, что находилось в каком-то месте раньше. Предлоги уточнят положение или направление.",
            listOf(
                theorySection("Наличие в прошлом",
                    "There was употребляем с одним предметом, there were — с несколькими. В вопросе переносим was/were вперёд. В отрицании получаем there wasn't или there weren't.",
                    "There was a tree." to "Там было дерево.",
                    "There were two trees." to "Там было два дерева.",
                    "Were there any lamps?" to "Были лампы?"),
                theorySection("Положение",
                    "Behind — за\nBetween — между\nOpposite — напротив\nIn front of — перед",
                    "The lamp is behind the sofa." to "Лампа за диваном.",
                    "The cat is between two boxes." to "Кот между двумя коробками."),
                theorySection("Движение",
                    "Into — внутрь, out of — наружу или изнутри, through — через, сквозь.",
                    "She went into the room." to "Она вошла в комнату.",
                    "She went out of the room." to "Она вышла из комнаты.")
            ),
            vocabulary = lessonWords("8c", "Дом и места",
                "garden" to "сад", "wall" to "стена", "floor" to "пол",
                "door" to "дверь", "window" to "окно")
        ) {
            choice("There ___ a tree", "was", "were",
                "Вчера там было дерево.", "В прошедшем времени для одного дерева используем there was.", context = "Вчера")
            choice("There ___ two trees", "were", "was",
                "Вчера там было два дерева.", "Для нескольких деревьев в прошлом употребляем there were.", context = "Вчера")
            choice("___ there any lamps?", "Were", "Was",
                "Были лампы?", "Lamps — множественное число. Вопрос строится с Were there.")
            choice("The lamp is ___ the sofa", "behind", "between",
                "Лампа стоит за диваном.", "Behind передаёт положение «за». Between нужно, если говорится о положении между предметами.", context = "Лампа за диваном")
            choice("The cat is ___ two boxes", "between", "opposite",
                "Кот между двумя коробками.", "Between означает «между» двумя объектами.", context = "Кот между двумя коробками")
            choice("She went ___ the room", "into", "out of",
                "Она вошла в комнату.", "Into показывает движение внутрь. Out of — движение изнутри наружу.", context = "Она вошла в комнату")
        },
        review = elementaryLesson(
            "review-8", "Повторение разделов 7–8", "Прошлое и дом",
            "Повторим рассказ в Past Simple и описание того, что есть или было вокруг.",
            listOf(
                theorySection("Короткая памятка",
                    "С they в прошлом ставим were. После didn't используем начальную форму. Could говорит о прошедшем умении. There are — несколько сейчас, there was — один предмет в прошлом.",
                    "They were here yesterday." to "Они были здесь вчера.",
                    "There was one lamp." to "Была одна лампа.")
            )
        ) {
            choice("They ___ here yesterday", "were", "was",
                "Вчера они были здесь.", "С they прошедшая форма be — were.")
            choice("She didn't ___", "go", "went",
                "Она не пошла.", "Did уже показывает прошедшее время. После didn't ставим go.")
            choice("He ___ swim at six.", "could", "can",
                "Он умел плавать в шесть лет.", "Для умения в прошлом используем could.", context = "Речь о возрасте в прошлом.")
            choice("There ___ two shelves", "are", "is",
                "Есть две полки.", "Для нескольких предметов в настоящем ставим there are.")
            choice("There ___ one lamp yesterday", "was", "were",
                "Вчера была одна лампа.", "Для одного предмета в прошлом нужна форма there was.")
            choice("___ the door", "behind", "between",
                "За дверью.", "Behind означает «за». Between передаёт «между».", context = "За дверью")
        }
    ),
    // ENR-35
    elementaryBlock(9, "Еда, количество и сравнение", "Еда, some и any · Сколько и как много? · Сравнения и большие числа",
        elementaryLesson(
            "9a", "Исчисляемые и неисчисляемые", "Еда, some и any",
            "Разберём, какие продукты считают поштучно и как от этого меняются артикли и слова количества.",
            listOf(
                theorySection("Что можно посчитать?",
                    "Исчисляемые слова имеют единственное и множественное число. Неисчисляемые вроде rice и water обычно не употребляются с a/an и не получают -s. У некоторых слов значение зависит от ситуации.",
                    "an apple / two apples" to "яблоко / два яблока",
                    "an ice cream" to "одна порция мороженого",
                    "some ice cream" to "немного мороженого"),
                theorySection("Some или any",
                    "С неопределённым количеством в утверждении часто используем some. В нейтральном вопросе и в отрицании подходит any. В предложении или вежливой просьбе можно использовать some в вопросе.",
                    "We have some rice." to "У нас есть рис.",
                    "We don't have any rice." to "У нас нет риса.",
                    "Do we have any rice?" to "У нас есть рис?",
                    "Would you like some water?" to "Хотите воды?")
            ),
            vocabulary = lessonWords("9a", "Еда",
                "apple" to "яблоко", "carrot" to "морковь", "rice" to "рис",
                "water" to "вода", "bread" to "хлеб", "cheese" to "сыр")
        ) {
            choice("", "an apple", "a rice",
                "Одно яблоко.", "Apple — исчисляемое слово на гласный звук, поэтому an apple. Рис в обычном значении неисчисляемый.", context = "Одно яблоко")
            choice("two ___", "apples", "apple",
                "Два яблока.", "После two существительное apple ставим во множественном числе: apples.", context = "Два яблока")
            choice("We have ___ rice", "some", "any",
                "У нас есть немного риса.", "В обычном утверждении с неисчисляемым словом ставим some.")
            choice("We don't have ___ water", "any", "some",
                "У нас совсем нет воды.", "Any в этом отрицании означает, что воды нет.")
            choice("Do we have ___ carrots?", "any", "a",
                "У нас есть морковь?", "В нейтральном вопросе перед carrots используем any. A подходит только для единственного числа.")
            choice("Would you like ___ water?", "some", "a",
                "Хотите воды?", "В вежливом предложении воды естественно some. A перед water здесь не ставится.", context = "Вежливо предложить воду")
        },
        elementaryLesson(
            "9b", "How much / how many и количество", "Сколько и как много?",
            "Для количества сначала определите, можно ли посчитать предметы поштучно.",
            listOf(
                theorySection("How much и how many",
                    "How many ставим перед исчисляемым во множественном числе. How much ставим перед неисчисляемым. Когда считаем ёмкости с продуктом, число относится к ёмкостям.",
                    "How many carrots?" to "Сколько морковок?",
                    "How much rice?" to "Сколько риса?",
                    "two bottles of water" to "две бутылки воды"),
                theorySection("Много, немного, нисколько",
                    "A lot of подходит обоим типам, в том числе в вопросах и отрицаниях. A few и not many относятся к исчисляемым, a little и not much — к неисчисляемым. Not any и none передают отсутствие.",
                    "a lot of apples" to "много яблок",
                    "a lot of water" to "много воды",
                    "a few carrots" to "несколько морковок",
                    "a little rice" to "немного риса")
            ),
            vocabulary = lessonWords("9b", "Ёмкости",
                "bottle" to "бутылка", "jar" to "банка", "packet" to "пакет",
                "cup" to "чашка", "bowl" to "миска")
        ) {
            choice("___ apples?", "How many", "How much",
                "Сколько яблок?", "Apples можно посчитать, поэтому How many.")
            choice("___ water?", "How much", "How many",
                "Сколько воды?", "Water в этом смысле неисчисляемое, поэтому How much.")
            choice("A ___ carrots", "few", "little",
                "Несколько морковок.", "A few употребляем с исчисляемыми словами во множественном числе.")
            choice("A ___ rice", "little", "few",
                "Немного риса.", "A little употребляем с неисчисляемыми словами.")
            choice("___ water", "a lot of", "a few",
                "Много воды.", "A lot of сочетается с неисчисляемым water. A few требует исчисляемое во множественном числе.", context = "Много воды")
            choice("We don't have ___ water", "any", "many",
                "У нас нет воды.", "В отрицании с water используем any. Many употребляют с исчисляемыми.", context = "Воды нет")
        },
        elementaryLesson(
            "9c", "Сравнительная степень", "Сравнения и большие числа",
            "Научимся сравнивать два предмета и читать числа до миллиона.",
            listOf(
                theorySection("Короткие прилагательные",
                    "Для сравнения добавляем -er. После e добавляется только r. У big удваиваем g. После согласной y переходит в i, затем добавляем -er.",
                    "small — smaller" to "маленький — меньше",
                    "large — larger" to "большой — больше",
                    "big — bigger" to "большой — больше",
                    "busy — busier" to "занятый — более занятый"),
                theorySection("Длинные слова и исключения",
                    "У многих длинных слов используем more. У good, bad и far запоминаем отдельные формы: better, worse и further/farther. После формы сравнения ставим than. More и -er вместе не употребляем.",
                    "more useful" to "более полезный",
                    "This path is shorter than that path." to "Эта тропа короче той.",
                    "better" to "лучше"),
                theorySection("Сто, тысяча, миллион",
                    "После конкретной цифры hundred, thousand и million не получают -s. В британском английском внутри чисел вроде 207 обычно звучит and. Без and этот вариант также встречается.",
                    "one hundred" to "100",
                    "one thousand" to "1 000",
                    "one million" to "1 000 000",
                    "three hundred" to "300",
                    "two hundred and seven" to "207")
            ),
            vocabulary = lessonWords("9c", "Сравнения",
                "small" to "маленький", "large" to "большой", "busy" to "занятый",
                "useful" to "полезный", "good" to "хороший", "bad" to "плохой"),
            taskCount = 10
        ) {
            choice("small → ___", "smaller", "more smaller",
                "Меньше.", "Для small добавляем -er без more.")
            choice("big → ___", "bigger", "biger",
                "Больше.", "В big удваиваем последнюю g перед -er.")
            choice("busy → ___", "busier", "busyer",
                "Более занятый.", "В busy заменяем y на i перед -er.")
            choice("useful → ___", "more useful", "usefuller",
                "Более полезный.", "Useful обычно сравнивают с more: more useful.")
            choice("good → ___", "better", "gooder",
                "Лучше.", "У good неправильная сравнительная форма better.")
            choice("This path is shorter ___ that path", "than", "then",
                "Эта тропа короче той.", "Than связывает сравниваемые предметы. Then означает «затем».")
            choice("1,000 → ___", "one thousand", "one hundred",
                "Тысяча.", "One thousand — тысяча, one hundred — сто.")
            choice("1,000,000 → ___", "one million", "one thousand",
                "Миллион.", "One million обозначает 1 000 000.")
            choice("300 → ___", "three hundred", "three hundreds",
                "Триста.", "После three слово hundred не получает -s.")
            choice("207 → ___", "two hundred and seven", "two thousand and seven",
                "Двести семь.", "Two hundred — 200. Добавляем seven (7). Вариант two hundred seven также означает 207.")
        }
    )
)

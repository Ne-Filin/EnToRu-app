package app.entoru.driveprototype

internal fun elementaryBlocks1To3() = listOf(
    // ENR-27
    elementaryBlock(1, "Знакомство, страны и личные данные", "Be, дни и числа · Страны и be · Данные и алфавит",
        elementaryLesson(
            "1a", "Знакомство: be, дни и числа 0–20", "Be, дни и числа",
            "Вспомним глагол be из Beginner. Затем научимся читать числа до 20 и записывать дни недели.",
            listOf(
                theorySection("Формы be",
                    "С I ставим am, с he, she, it — is, с you, we, they — are. I всегда пишется с заглавной буквы. You означает «ты» или «вы». It может обозначать предмет, а they — людей или предметы.",
                    "I am ready." to "Я готов(а).",
                    "It is a lantern." to "Это фонарь."),
                theorySection("Как сокращать",
                    "В разговоре часто говорят I'm, you're, he's, she's, it's, we're, they're. Сокращение передаёт тот же смысл, что и полная форма.",
                    "We're ready." to "Мы готовы.",
                    "They're neighbours." to "Они соседи."),
                theorySection("Дни недели",
                    "Названия дней всегда пишутся с большой буквы. В списке они расположены с понедельника по воскресенье.",
                    "Monday" to "понедельник",
                    "Tuesday" to "вторник",
                    "Wednesday" to "среда",
                    "Thursday" to "четверг",
                    "Friday" to "пятница",
                    "Saturday" to "суббота",
                    "Sunday" to "воскресенье"),
                theorySection("Числа от 0 до 20",
                    "0–5: zero, one, two, three, four, five.\n6–10: six, seven, eight, nine, ten.\n11–15: eleven, twelve, thirteen, fourteen, fifteen.\n16–20: sixteen, seventeen, eighteen, nineteen, twenty.\nВ телефонном номере цифры читают по одной. Ноль иногда звучит как oh.",
                    "sixteen" to "шестнадцать",
                    "three zero five" to "три ноль пять (305)")
            ),
            vocabulary = lessonWords("1a", "Дни недели",
                "Monday" to "понедельник", "Tuesday" to "вторник", "Wednesday" to "среда",
                "Thursday" to "четверг", "Friday" to "пятница", "Saturday" to "суббота",
                "Sunday" to "воскресенье")
        ) {
            choice("I ___ ready.", "am", "is",
                "Я готов(а).", "С I употребляем am. В разговоре получится I'm ready.")
            choice("They ___ neighbours.", "are", "is",
                "Они соседи.", "С they нужна форма are, как и с we и you.")
            choice("It is a lantern.", "It's a lantern", "I'm a lantern",
                "Это фонарь.", "It's — это сокращение it is. I'm означает I am.")
            choice("После Tuesday идёт ___", "Wednesday", "Saturday",
                "Какой день недели идёт после вторника?", "Wednesday — среда, следующий день после Tuesday.")
            choice("16 → ___", "sixteen", "sixty",
                "Шестнадцать.", "Sixteen — 16, а sixty — 60.")
            choice("Три ноль пять", "305", "350",
                "Запишите цифры в том же порядке.", "Сначала three (3), затем zero (0), затем five (5).")
        },
        elementaryLesson(
            "1b", "Страны, be в вопросах и отрицаниях", "Страны и be",
            "Научимся спрашивать, откуда человек, отвечать кратко и читать двузначные числа.",
            listOf(
                theorySection("Отрицание",
                    "Ставим not после be. После I говорим I'm not. С is и are есть сокращения isn't и aren't. Также возможны she's not и they're not.",
                    "She isn't a pilot." to "Она не пилот.",
                    "They aren't from France." to "Они не из Франции."),
                theorySection("Вопросы и короткие ответы",
                    "Переносим be перед подлежащим. В коротком ответе «да» используем полную форму. В ответе «нет» сокращение подходит.",
                    "Are they from Chile?" to "Они из Чили?",
                    "Yes, they are." to "Да.",
                    "No, they aren't." to "Нет."),
                theorySection("Страны и национальности",
                    "Пишем обе формы с заглавной буквы. У названия страны и национальности разные формы.",
                    "Chile — Chilean" to "Чили — чилиец / чилийка",
                    "Japan — Japanese" to "Япония — японец / японка"),
                theorySection("Числа от 21 до 100",
                    "Десятки: twenty, thirty, forty, fifty, sixty, seventy, eighty, ninety. В числах 21–99 между десятком и единицей ставим дефис. Обратите внимание на forty без буквы u.",
                    "twenty-one" to "двадцать один",
                    "forty-five" to "сорок пять",
                    "one hundred" to "сто")
            ),
            vocabulary = lessonWords("1b", "Страны",
                "Chile" to "Чили", "Japan" to "Япония", "Canada" to "Канада",
                "Egypt" to "Египет", "France" to "Франция")
        ) {
            choice("She ___ a pilot.", "isn't", "aren't",
                "Она не пилот.", "С she употребляем is. Отрицательная форма is not сокращается до isn't.")
            choice("___ they from Chile?", "Are", "Is",
                "Они из Чили?", "В вопросе ставим are перед they: Are they from Chile?")
            choice("Are they from Chile?", "No, they aren't", "No, they isn't",
                "Нет, они не из Чили.", "С they ставим are, а отрицательный краткий ответ — No, they aren't.", context = "Нет")
            choice("Is it a map?", "Yes, it is", "Yes, it's",
                "Да, это карта.", "В коротком ответе «да» используем полную форму: Yes, it is.", context = "Да")
            choice("45", "forty-five", "fourty-five",
                "Сорок пять.", "Сорок пишется forty. Добавьте дефис и five.")
            choice("Japan → ___", "Japanese", "Japan",
                "Японец / японка.", "Japan — название страны, Japanese — национальность.", context = "Выберите название национальности.")
        },
        elementaryLesson(
            "1c", "Притяжательные слова и данные о себе", "Данные и алфавит",
            "Вспомним притяжательные слова и потренируемся читать учебные анкеты и произносить буквы. В примерах используются вымышленные данные.",
            listOf(
                theorySection("Принадлежность",
                    "Перед существительным ставим my — мой, your — твой или ваш, his — его, her — её, its — его или её (о предмете), our — наш, their — их. Форма не меняется во множественном числе.",
                    "our names" to "наши имена",
                    "Her name is Noor." to "Её зовут Нур."),
                theorySection("Its и it's",
                    "Its указывает на принадлежность. It's — это it is. Полезные слова анкеты: first name — имя, surname — фамилия, email — электронная почта. В адресе @ читается at, точка — dot.",
                    "Its colour is green." to "Его цвет зелёный.",
                    "My address is …" to "Мой адрес …"),
                theorySection("Алфавит",
                    "A B C D E F G H I\nJ K L M N O P Q R\nS T U V W X Y Z\nКогда говорят по буквам, называют каждую букву отдельно.",
                    "How do you spell it?" to "Как это пишется по буквам?"),
                theorySection("Фразы в классе",
                    "Эти вопросы можно запомнить целиком.",
                    "Can you repeat that, please?" to "Повторите, пожалуйста.",
                    "What does this word mean?" to "Что означает это слово?")
            ),
            vocabulary = lessonWords("1c", "В классе",
                "chair" to "стул", "desk" to "парта/рабочий стол", "window" to "окно",
                "board" to "доска", "picture" to "картинка"),
            taskCount = 9
        ) {
            choice("___ name is Noor.", "Her", "His",
                "Её зовут Нур.", "Her перед существительным означает «её».", context = "Она")
            choice("___ classroom is bright.", "Our", "Their",
                "Наш класс светлый.", "Для we используем our: our classroom.", context = "Мы")
            choice("The lamp is old. ___ colour is red.", "Its", "It's",
                "Лампа старая. Её цвет красный.", "Its указывает на цвет лампы. It's означает it is.", context = "Предмет")
            choice("Выбери:", "their books", "theirs books",
                "Их книги.", "Перед books ставим their. Theirs употребляют самостоятельно, когда существительное уже понятно.")
            choice("", "surname", "first name",
                "Название, которое обычно указывают после имени.", "Surname — фамилия, first name — имя.", context = "Фамилия")
            choice("В записи email знак @ читается ___", "at", "dot",
                "Как прочитать символ @?", "@ читается at, а точка — dot.")
            choice("После буквы F: ___", "G", "J",
                "Какая буква идёт после F?", "Порядок букв: E, F, G, H.")
            choice("", "Can you repeat that, please?", "Can you close that, please?",
                "Вежливо попросите сказать ещё раз.", "Repeat означает «повторить». Can you …, please? делает просьбу вежливой.", context = "Повторите, пожалуйста")
            choice("Слово CAT по буквам: ___", "C-A-T", "C-T-A",
                "Назовите буквы по порядку.", "CAT пишется через C, затем A, затем T.")
        }
    ),
    // ENR-28
    elementaryBlock(2, "Предметы, описания и инструкции", "Число и место · Прилагательные и цвет · Инструкции и предложения",
        elementaryLesson(
            "2a", "Единственное и множественное число, местоположение", "Число и место",
            "Сначала вспомним a/an из Beginner. Затем разберём, как образуется множественное число и где лежат предметы.",
            listOf(
                theorySection("A или an",
                    "Слушаем первый звук следующего слова. Согласный звук требует a, гласный — an. В uniform начало /juː/ начинается с согласного /j/. В hour буква h не произносится.",
                    "a box" to "коробка",
                    "an apple" to "яблоко",
                    "a uniform" to "форма",
                    "an hour" to "час"),
                theorySection("Как получить множественное",
                    "Обычно добавляем -s. После -ch, -sh, -s и -x добавляем -es. Согласная + y даёт -ies, гласная + y сохраняет y. Во множественном числе a/an не ставим.",
                    "box — boxes" to "коробка — коробки",
                    "city — cities" to "город — города",
                    "toy — toys" to "игрушка — игрушки"),
                theorySection("Исключения",
                    "У некоторых слов форма меняется целиком.",
                    "man — men" to "мужчина — мужчины",
                    "woman — women" to "женщина — женщины",
                    "child — children" to "ребёнок — дети",
                    "person — people" to "человек — люди"),
                theorySection("Где находится предмет",
                    "In — внутри, on — на поверхности, under — под. The показывает, что собеседникам понятно, о каком предмете речь.",
                    "The key is on the shelf." to "Ключ на полке.",
                    "The bottle is in the bag." to "Бутылка в сумке.")
            ),
            vocabulary = lessonWords("2a", "Личные вещи",
                "wallet" to "кошелёк", "umbrella" to "зонт", "bottle" to "бутылка",
                "key" to "ключ", "notebook" to "блокнот")
        ) {
            choice("___ hour", "an", "a",
                "Один час.", "В hour буква h не звучит. Слово начинается с гласного звука, поэтому an.")
            choice("a box → ___", "boxes", "boxs",
                "Коробка — коробки.", "После x прибавляем -es: boxes.")
            choice("a city → ___", "cities", "citys",
                "Город — города.", "Перед y стоит согласная t, поэтому получится cities.")
            choice("child → ___", "children", "childs",
                "Ребёнок — дети.", "Children — неправильная форма множественного числа от child.")
            choice("The bottle is ___ the bag", "in", "on",
                "Бутылка внутри сумки.", "In означает «внутри», а on — «на поверхности».", context = "Бутылка внутри сумки")
            choice("The key is ___ the table", "under", "in",
                "Ключ под столом.", "Under передаёт положение «под».", context = "Ключ под столом")
        },
        elementaryLesson(
            "2b", "Прилагательные и усилители", "Прилагательные и цвет",
            "Научимся ставить описание перед предметом или после be и показывать, насколько сильный признак.",
            listOf(
                theorySection("Два места для прилагательного",
                    "Прилагательное ставим перед существительным или после be. Оно не меняет форму при смене числа и рода предмета.",
                    "a quiet street" to "тихая улица",
                    "The street is quiet." to "Улица тихая.",
                    "quiet rooms" to "тихие комнаты"),
                theorySection("Артикль и усилитель",
                    "A/an выбираем по звуку следующего слова, даже если это прилагательное. Very и really усиливают признак, quite часто означает «довольно». Усилитель ставим перед прилагательным.",
                    "an unusual place" to "необычное место",
                    "The room is very quiet." to "В комнате очень тихо.",
                    "The garden is quite small." to "Сад довольно маленький.")
            ),
            vocabulary = lessonWords("2b", "Цвета",
                "red" to "красный", "blue" to "синий", "green" to "зелёный",
                "yellow" to "жёлтый", "black" to "чёрный", "white" to "белый")
        ) {
            choice("", "a quiet street", "a street quiet",
                "Тихая улица.", "Перед существительным street ставим прилагательное quiet.")
            choice("The street ___", "is quiet", "quiet is",
                "Улица тихая.", "После The street ставим is, затем описание quiet.")
            choice("", "quiet rooms", "quiets rooms",
                "Тихие комнаты.", "Множественное число отмечено на rooms. Quiet не получает -s.")
            choice("___ unusual garden", "an", "a",
                "Необычный сад.", "В unusual первый звук гласный, поэтому выбираем an.")
            choice("", "very small", "small very",
                "О маленьком размере.", "Very стоит перед small и усиливает признак.", context = "Очень маленький")
            order("The wall is green.",
                "Стена зелёная.", "В утверждении сначала предмет The wall, затем is и описание green.")
        },
        elementaryLesson(
            "2c", "Повелительная форма и let's", "Инструкции и предложения",
            "Различим инструкцию собеседнику и предложение сделать что-то вместе.",
            listOf(
                theorySection("Сделай / не делай",
                    "Просьба или инструкция начинается с начальной формы глагола. Don't + глагол образует запрет.",
                    "Wait here, please." to "Подожди здесь, пожалуйста.",
                    "Don't touch it." to "Не трогай это."),
                theorySection("Давайте",
                    "Let's + глагол предлагает совместное действие. Let's not + глагол предлагает вместе отказаться от действия.",
                    "Let's begin." to "Давайте начнём.",
                    "Let's not hurry." to "Давайте не будем спешить."),
                theorySection("Вежливая просьба",
                    "Can you + глагол подходит для просьбы. Please делает её мягче.",
                    "Can you wait, please?" to "Можете подождать, пожалуйста?",
                    "I'm thirsty." to "Я хочу пить.")
            ),
            vocabulary = lessonWords("2c", "Самочувствие",
                "tired" to "уставший", "hungry" to "голодный", "thirsty" to "испытывающий жажду",
                "worried" to "обеспокоенный", "calm" to "спокойный")
        ) {
            choice("___ here", "Wait", "Waits",
                "Подожди здесь.", "В инструкции глагол wait ставим без окончания -s.", context = "Подожди здесь")
            choice("", "Don't hurry", "Doesn't hurry",
                "Не торопись.", "Отрицательная инструкция начинается с Don't.", context = "Не торопись")
            choice("", "Let's begin", "Begin not",
                "Давайте начнём.", "Let's перед begin показывает, что начать предлагается вместе.", context = "Давайте начнём")
            choice("", "Let's not hurry", "Let's hurry",
                "Давайте не будем спешить.", "В совместном предложении not ставится после let's.", context = "Давайте не будем спешить")
            order("Can you wait, please?",
                "Можете подождать, пожалуйста?", "В просьбе порядок Can → you → wait, а please в конце отделяется запятой.")
            choice("I'm ___", "thirsty", "hungry",
                "Я хочу пить.", "Thirsty означает, что хочется пить. Hungry означает, что хочется есть.", context = "Хочу пить")
        },
        review = elementaryLesson(
            "review-2", "Смешанное повторение разделов 1–2", "Be, описание и инструкции",
            "Вспомните, как выбрать форму be и построить просьбу или приглашение. Правила из разделов 1 и 2 собраны ниже.",
            listOf(
                theorySection("Короткая памятка",
                    "I am, they are. Her ставится перед названием её вещи. Прилагательное ставится перед предметом или после be. Let's предлагает действие всем.",
                    "Are they neighbours?" to "Они соседи?",
                    "Let's wait." to "Давайте подождём.")
            )
        ) {
            choice("I ___ ready", "am", "is",
                "Я готов(а).", "I употребляется с am.")
            choice("___ they neighbours?", "Are", "Is",
                "Они соседи?", "В вопросе are ставится перед they.")
            choice("___ umbrella", "her", "his",
                "Её зонт.", "Her перед umbrella обозначает, что зонт принадлежит ей.", context = "Её зонт")
            choice("child", "children", "childs",
                "Ребёнок — дети.", "Неправильное множественное число слова child — children.")
            choice("a ___", "quiet street", "street quiet",
                "Тихая улица.", "Quiet стоит перед существительным street.")
            choice("", "Let's wait", "Waits",
                "Предложите подождать вместе.", "Let's + wait выражает общее предложение.", context = "Давайте подождём")
        }
    ),
    // ENR-29
    elementaryBlock(3, "Привычки, работа и вопросы", "Present Simple · Вопросы о работе · Порядок слов",
        elementaryLesson(
            "3a", "Present Simple: утверждения и отрицания", "Present Simple",
            "Вспомним Present Simple из Beginner. Он нужен, когда действие происходит регулярно или речь идёт об общем факте.",
            listOf(
                theorySection("Утверждение",
                    "С I, you, we, they используем начальную форму. С he, she, it обычно добавляем -s или -es. У have особая форма has.",
                    "I read every evening." to "Я читаю каждый вечер.",
                    "She reads every evening." to "Она читает каждый вечер."),
                theorySection("Написание и отрицание",
                    "Watch становится watches, study становится studies. Для отрицания используем don't или doesn't, а после них глагол возвращается к начальной форме.",
                    "He doesn't read on Sundays." to "Он не читает по воскресеньям.",
                    "She studies here." to "Она учится здесь.")
            ),
            vocabulary = lessonWords("3a", "Повседневные действия",
                "cook" to "готовить", "read" to "читать", "walk" to "ходить",
                "study" to "учиться", "work" to "работать")
        ) {
            choice("I ___ at night", "read", "reads",
                "Я обычно читаю по ночам.", "С I оставляем начальную форму read.", context = "Обычно")
            choice("She ___ at night", "reads", "read",
                "Она обычно читает по ночам.", "С she в утверждении к read добавляем -s.", context = "Обычно")
            choice("He ___ walk on Sundays", "doesn't", "don't",
                "Он не гуляет по воскресеньям.", "С he отрицание строится с doesn't.")
            choice("She doesn't ___ here", "study", "studies",
                "Она здесь не учится.", "После doesn't нужна начальная форма study.")
            choice("study → he ___", "studies", "studys",
                "Он учится.", "После согласной d буква y переходит в -ies.")
            choice("have → she ___", "has", "haves",
                "У неё есть.", "В Present Simple с she форма have меняется на has.")
        },
        elementaryLesson(
            "3b", "Present Simple: вопросы о работе", "Вопросы о работе",
            "Разберём, как спросить о профессии или работе и как коротко ответить.",
            listOf(
                theorySection("Do и does в вопросе",
                    "С I, you, we, they начинаем общий вопрос с do. С he, she, it начинаем с does. Смысловой глагол в обоих случаях остаётся в начальной форме.",
                    "Do they work outdoors?" to "Они работают на улице?",
                    "Does she teach?" to "Она преподаёт?"),
                theorySection("Короткий ответ и глагол do",
                    "В ответе повторяем вспомогательный do или does. В вопросе What do you do? первое do строит вопрос, второе означает «делать».",
                    "Yes, she does." to "Да, преподаёт.",
                    "What do you do?" to "Чем вы занимаетесь?")
            ),
            vocabulary = lessonWords("3b", "Профессии",
                "nurse" to "медсестра/медбрат", "driver" to "водитель", "artist" to "художник",
                "cook" to "повар", "engineer" to "инженер")
        ) {
            choice("___ they work outdoors?", "Do", "Does",
                "Они работают на улице?", "С they вопрос начинается с Do.")
            choice("___ she teach?", "Does", "Do",
                "Она преподаёт?", "С she вспомогательный глагол — Does.")
            choice("Does he ___?", "drive", "drives",
                "Он водит машину?", "После does употребляем начальную форму drive.")
            choice("Does she teach?", "Yes, she does", "Yes, she is",
                "Да, она преподаёт.", "В коротком ответе сохраняем вспомогательное does из вопроса.", context = "Да")
            choice("He's a ___", "driver", "drive",
                "Он водитель.", "Driver называет профессию. Drive — это глагол «водить».", context = "Профессия: водитель")
            order("What do you do?",
                "Чем вы занимаетесь?", "После What сначала идёт вспомогательное do, после you — смысловое do.")
        },
        elementaryLesson(
            "3c", "Порядок слов в вопросах", "Порядок слов",
            "После вопросительного слова выбираем схему по глаголу. Вопрос может быть о месте, времени, способе действия или количестве.",
            listOf(
                theorySection("С be или со смысловым глаголом",
                    "С be ставим его перед подлежащим. Для обычного действия используем do или does, затем подлежащее и начальную форму. В общем вопросе вопросительного слова нет.",
                    "Where is the studio?" to "Где студия?",
                    "Where does she work?" to "Где она работает?"),
                theorySection("Вопросительные слова",
                    "What — что\nWhere — где, куда\nWhen — когда\nHow — как\nHow many — сколько (перед исчисляемым во множественном числе)",
                    "How do you travel?" to "Как ты добираешься?",
                    "How many students?" to "Сколько учеников?")
            ),
            vocabulary = lessonWords("3c", "Вопросительные слова",
                "where" to "где/куда", "what" to "что", "when" to "когда",
                "how" to "как", "who" to "кто")
        ) {
            choice("___ the studio?", "Where is", "Where does",
                "Где студия?", "Когда спрашиваем о месте предмета без другого глагола, используем be перед подлежащим.")
            choice("___ she work?", "Where does", "Where is",
                "Где она работает?", "Для смыслового work в вопросе с she ставим does.")
            choice("What does he ___?", "read", "reads",
                "Что он читает?", "После does смысловой глагол остаётся в начальной форме.")
            order("Where do they live?",
                "Где они живут?", "Сначала Where, затем do, подлежащее they и глагол live.")
            choice("___ do you travel?", "How", "When",
                "Как ты добираешься?", "How спрашивает о способе. When спрашивает о времени.", context = "Как ты добираешься?")
            choice("___ students?", "How many", "How much",
                "Сколько учеников?", "Students можно посчитать, поэтому выбираем How many.", context = "Сколько учеников?")
        }
    )
)

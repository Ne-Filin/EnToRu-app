package app.entoru.driveprototype

internal fun elementaryBlocks4To6() = listOf(
    // ENR-30
    elementaryBlock(4, "Семья, время и частота действий", "Чей предмет? · In, on и at · Как часто?",
        elementaryLesson(
            "4a", "Чья вещь? Притяжательный 's и whose", "Чей предмет?",
            "В Beginner мы использовали 's для принадлежности. Теперь посмотрим, куда ставить апостроф, когда владельцев несколько, и как спросить «чей?».",
            listOf(
                theorySection("Один владелец",
                    "После имени или существительного в единственном числе добавляем 's. Вещь ставим после владельца.",
                    "my aunt's coat" to "пальто моей тёти",
                    "Noor's bag" to "сумка Нур"),
                theorySection("Несколько владельцев",
                    "Если множественное число уже оканчивается на -s, ставим только апостроф. Если в форме множественного числа нет конечного -s, добавляем 's.",
                    "my parents' garden" to "сад моих родителей",
                    "the children's toys" to "игрушки детей"),
                theorySection("Whose и who's",
                    "Whose означает «чей». Who's сокращает who is и спрашивает «кто». Если вещь понятна из вопроса, в ответе достаточно названия владельца с 's.",
                    "Whose coat is this?" to "Чьё это пальто?",
                    "It's my aunt's." to "Моей тёти.",
                    "Who's that woman?" to "Кто эта женщина?")
            ),
            vocabulary = lessonWords("4a", "Семья",
                "aunt" to "тётя", "uncle" to "дядя", "cousin" to "двоюродный брат/сестра",
                "parent" to "родитель", "child" to "ребёнок")
        ) {
            choice("my ___ coat", "aunt's", "aunts'",
                "Пальто моей тёти.", "Владелец один, поэтому после aunt пишем 's.", context = "Пальто одной тёти")
            choice("my ___ garden", "parents'", "parent's",
                "Сад моих родителей.", "Parents уже имеет -s во множественном числе. Добавьте только апостроф.", context = "Сад двух родителей")
            choice("the ___ toys", "children's", "childrens'",
                "Игрушки детей.", "Children — множественное число без -s, поэтому к нему добавляем 's.", context = "Игрушки детей")
            choice("___ coat is this?", "Whose", "Who's",
                "Чьё это пальто?", "Whose задаёт вопрос о владельце.", context = "Чья это вещь?")
            choice("___ that woman?", "Who's", "Whose",
                "Кто эта женщина?", "Who's означает who is. Whose спрашивает, кому принадлежит вещь.", context = "Кто эта женщина?")
            order("Whose coat is this?",
                "Чьё это пальто?", "В начале Whose coat, затем be перед подлежащим this.")
        },
        elementaryLesson(
            "4b", "Предлоги времени и места", "In, on и at",
            "Научимся говорить, когда и где что-то происходит. Сначала определите, о времени или о месте идёт речь.",
            listOf(
                theorySection("Время",
                    "In употребляют с месяцем, годом, временем года и частью дня. On — с днём недели или датой. At — с конкретным часом. Запомните at night и британское at the weekend.",
                    "in March" to "в марте",
                    "in 2028" to "в 2028 году",
                    "in the morning" to "утром",
                    "on 8 April" to "8 апреля",
                    "They leave at six." to "Они уходят в шесть."),
                theorySection("Место и направление",
                    "At часто показывает место как точку или занятие: at home, at work, at school. In показывает нахождение внутри. При движении используем go to work. В выражении go home предлог to опускается.",
                    "She works in an office." to "Она работает в офисе.",
                    "They're at home." to "Они дома.",
                    "They go home." to "Они идут домой.")
            ),
            vocabulary = lessonWords("4b", "Распорядок",
                "wake" to "просыпаться", "breakfast" to "завтрак", "lunch" to "обед",
                "work" to "работа/работать", "sleep" to "спать")
        ) {
            choice("___ March", "in", "on",
                "В марте.", "Перед названием месяца употребляем in.")
            choice("___ Friday", "on", "at",
                "В пятницу.", "Перед днём недели используем on.")
            choice("___ seven o'clock", "at", "in",
                "Ровно в семь.", "Для точного времени ставим at.")
            choice("___ night", "at", "in",
                "Ночью.", "Это устойчивое выражение с at: at night.")
            choice("She works ___ an office", "in", "to",
                "Она работает в офисе.", "In an office показывает место работы внутри помещения.")
            choice("They go ___", "home", "to home",
                "Они идут домой.", "В выражении go home предлог to отсутствует.")
        },
        elementaryLesson(
            "4c", "Наречия и выражения частотности", "Как часто?",
            "В Beginner мы говорили о распорядке. Добавим слова, которые показывают частоту, и потренируем их место в предложении.",
            listOf(
                theorySection("Частотность",
                    "Always — всегда\nUsually — обычно\nOften — часто\nSometimes — иногда\nHardly ever — почти никогда\nNever — никогда",
                    "We often cook." to "Мы часто готовим.",
                    "They never drink tea." to "Они никогда не пьют чай."),
                theorySection("Обычное место в предложении",
                    "Перед смысловым глаголом ставим наречие частоты. После be оно обычно идёт за формой глагола. В отрицании вариант doesn't often + глагол означает «нечасто». С never и hardly ever дополнительное отрицание не нужно.",
                    "She is usually calm." to "Она обычно спокойна.",
                    "He doesn't often cook." to "Он нечасто готовит."),
                theorySection("В конце предложения",
                    "Выражения once a week, twice a month и every day обычно идут после основной мысли.",
                    "once a week" to "раз в неделю",
                    "twice a month" to "дважды в месяц",
                    "I walk every day." to "Я гуляю каждый день.")
            ),
            vocabulary = lessonWords("4c", "Месяцы",
                "January" to "январь", "February" to "февраль", "March" to "март",
                "April" to "апрель", "May" to "май", "June" to "июнь",
                "July" to "июль", "August" to "август", "September" to "сентябрь",
                "October" to "октябрь", "November" to "ноябрь", "December" to "декабрь")
        ) {
            choice("She ___ here.", "usually walks", "walks usually",
                "Она обычно гуляет здесь.", "В нейтральном порядке usually стоит перед walks.", context = "Выберите обычный порядок слов.")
            choice("She ___ calm.", "is usually", "usually is",
                "Она обычно спокойна.", "В обычном порядке usually ставим после формы be.", context = "Выберите нейтральный порядок без особого ударения.")
            choice("He ___.", "doesn't often cook", "often doesn't cooks",
                "Он нечасто готовит.", "В doesn't often cook после doesn't стоит начальная форма cook.")
            choice("They ___ tea", "never drink", "don't never drink",
                "Они никогда не пьют чай.", "Never уже содержит отрицание. Форма don't never здесь не нужна.", context = "Никогда")
            choice("", "twice a week", "once a week",
                "Два раза в неделю.", "Twice означает «дважды», once — «один раз».", context = "Дважды в неделю")
            order("I walk every day.",
                "Я гуляю каждый день.", "В утверждении I + walk, а every day добавляем в конце.")
        },
        review = elementaryLesson(
            "review-4", "Повторение разделов 3–4", "Привычки, принадлежность и время",
            "Соберите вместе правила о привычках, владельцах и времени.",
            listOf(
                theorySection("Короткая памятка",
                    "В утверждении с he или she добавляем -s к глаголу, а после does используем начальную форму. Перед днём недели ставим on. После неправильного множественного числа владельца ставим 's.",
                    "Does she work?" to "Она работает?",
                    "on Monday" to "в понедельник",
                    "children's things" to "вещи детей")
            )
        ) {
            choice("She ___", "works", "work",
                "Она работает.", "В утверждении Present Simple с she употребляем works.")
            choice("Does she ___?", "work", "works",
                "Она работает?", "После does пишем work.")
            choice("Where ___ he work?", "does", "is",
                "Где он работает?", "Для work нужен вспомогательный does с he.")
            choice("___ things", "children's", "childrens'",
                "Вещи детей.", "Children уже обозначает множественное число, без добавления -s. Принадлежность показывает 's.", context = "Вещи детей")
            choice("___ Monday", "on", "in",
                "В понедельник.", "С днём недели употребляем on.")
            choice("He ___ calm.", "is always", "always is",
                "Он всегда спокойный.", "В обычном порядке always ставим после is.", context = "Выберите нейтральный порядок без особого ударения.")
        }
    ),
    // ENR-31
    elementaryBlock(5, "Возможности, действия сейчас и погода", "Умения и просьбы · Present Continuous · Привычка или сейчас?",
        elementaryLesson(
            "5a", "Can и can't", "Умения и просьбы",
            "Вспомним can из Beginner и разберём три его употребления: умение, разрешение и просьбу.",
            listOf(
                theorySection("Can одинаково для всех",
                    "С любым подлежащим используется can. Следующий глагол ставим в начальной форме без to. Can't — короткая форма cannot.",
                    "She can swim." to "Она умеет плавать.",
                    "We can't enter." to "Мы не можем войти."),
                theorySection("Вопросы и короткие ответы",
                    "В вопросе can идёт первым. Can you …? часто является просьбой. Can I …? может спрашивать разрешение. В ответе повторяем can или can't.",
                    "Can you help?" to "Можете помочь?",
                    "Can I sit here?" to "Можно здесь сесть?",
                    "No, I can't." to "Нет, не могу.")
            ),
            vocabulary = lessonWords("5a", "Действия",
                "swim" to "плавать", "draw" to "рисовать", "help" to "помогать",
                "enter" to "входить", "carry" to "нести")
        ) {
            choice("She ___ swim", "can", "cans",
                "Она умеет плавать.", "Can не меняется с she и не получает -s.")
            choice("We can ___", "enter", "to enter",
                "Мы можем войти.", "После can ставим enter без to.")
            choice("You ___ park here", "can't", "can",
                "Вам нельзя здесь парковаться.", "Can't выражает запрет в этом контексте.", context = "Здесь запрещено")
            order("Can you help me?",
                "Вы можете мне помочь?", "В вопросе can ставим перед you. Me идёт после help.")
            choice("Can they enter?", "No, they can't", "No, they don't",
                "Нет, они не могут войти.", "В коротком ответе повторяем can в отрицании: can't.", context = "Нет")
            choice("", "Can I sit here?", "I can sit here.",
                "Спросите, можно ли здесь сесть.", "Для просьбы о разрешении can ставится перед I.", context = "Разрешение")
        },
        elementaryLesson(
            "5b", "Present Continuous", "Present Continuous",
            "В Beginner эта форма описывала действие сейчас. Её также используют для временной ситуации вокруг настоящего.",
            listOf(
                theorySection("Как построить форму",
                    "Сначала ставим am, is или are, затем глагол с -ing. В отрицании добавляем not после be, в вопросе переставляем be вперёд.",
                    "I'm drawing now." to "Я сейчас рисую.",
                    "She's working at home this week." to "На этой неделе она работает дома.",
                    "They aren't waiting." to "Они не ждут.",
                    "Are they waiting?" to "Они ждут?"),
                theorySection("Написание -ing",
                    "Обычно прибавляем -ing. У make опускаем конечную e. У swim удваиваем m. В study сохраняем y.",
                    "read — reading" to "читать",
                    "make — making" to "делать",
                    "swim — swimming" to "плавать",
                    "study — studying" to "учиться")
            ),
            vocabulary = lessonWords("5b", "Звуки",
                "noise" to "шум", "shout" to "кричать", "laugh" to "смеяться",
                "cry" to "плакать", "knock" to "стучать")
        ) {
            choice("I ___ drawing now", "am", "is",
                "Я сейчас рисую.", "С I ставим am перед drawing.")
            choice("They ___ waiting now", "are", "is",
                "Они сейчас ждут.", "С they ставим are.")
            choice("She is ___ tea", "making", "makeing",
                "Она заваривает чай.", "В make опускаем конечную e перед -ing.")
            choice("He is ___ now", "swimming", "swiming",
                "Он сейчас плавает.", "После короткого ударного гласного в swim удваиваем m: swimming.")
            choice("___ the child crying now?", "Is", "Does",
                "Ребёнок сейчас плачет?", "Для вопроса Continuous переносим is перед the child.")
            order("We are listening now.",
                "Мы сейчас слушаем.", "После we используем are, затем listening и now.")
        },
        elementaryLesson(
            "5c", "Present Simple или Continuous: погода", "Привычка или сейчас?",
            "Сравним, как говорить о погоде, работе и других действиях, когда меняется только контекст.",
            listOf(
                theorySection("Обычно и сейчас",
                    "Present Simple описывает привычку или то, что обычно происходит. Present Continuous говорит о действии сейчас или на время. Даже со словом today ориентируйтесь на смысл всей фразы.",
                    "It often rains here in spring." to "Весной здесь часто идёт дождь.",
                    "It's raining now." to "Сейчас идёт дождь.",
                    "She's working at home this week." to "На этой неделе она работает из дома."),
                theorySection("Два вопроса о работе",
                    "What do you do? обычно спрашивает о профессии. What are you doing? — о текущем действии.",
                    "What do you do?" to "Кем вы работаете?",
                    "What are you doing?" to "Что вы сейчас делаете?")
            ),
            vocabulary = lessonWords("5c", "Погода и сезоны",
                "rain" to "дождь/идти о дожде", "snow" to "снег/идти о снеге", "sunny" to "солнечно",
                "windy" to "ветрено", "spring" to "весна", "summer" to "лето",
                "autumn" to "осень", "winter" to "зима")
        ) {
            choice("It ___ here", "snows", "is snowing",
                "Здесь каждую зиму идёт снег.", "Регулярную погоду передаёт Present Simple. С it ставим snows.", context = "Каждую зиму")
            choice("It ___ outside", "is snowing", "snows",
                "На улице сейчас идёт снег.", "Текущее действие передаём формой is snowing.", context = "Сейчас")
            choice("We ___ in spring", "walk", "are walking",
                "Весной мы обычно гуляем.", "Для привычки с we используем начальную форму walk.", context = "Обычно")
            choice("She ___ at home", "is working", "works",
                "Только на этой неделе она работает дома.", "Временную ситуацию передаёт is working.", context = "На этой неделе временно")
            choice("What ___?", "do you do", "are you doing",
                "Кем вы работаете?", "Для профессии обычно спрашивают What do you do?", context = "Какая у вас работа?")
            choice("What ___?", "are you doing", "do you do",
                "Что вы сейчас делаете?", "Для действия в момент речи используем What are you doing?", context = "Что вы делаете сейчас?")
        }
    ),
    // ENR-32
    elementaryBlock(6, "Местоимения-дополнения, интересы и be/do", "Кого и кому? · Увлечения и даты · Be, do и мнения",
        elementaryLesson(
            "6a", "Object pronouns", "Кого и кому?",
            "В Beginner мы познакомились с краткими местоимениями. Теперь выбираем форму по её роли в предложении.",
            listOf(
                theorySection("Подлежащее и дополнение",
                    "I, you, he, she, it, we, they употребляем для подлежащего. После глагола или предлога нужны me, you, him, her, it, us, them. У you и it форма совпадает.",
                    "She knows him." to "Она его знает.",
                    "He sits with us." to "Он сидит с нами."),
                theorySection("Как выбрать форму по смыслу",
                    "Her относится к женщине или девочке, him — к мужчине или мальчику. Them означает «их» или «им», когда речь о нескольких людях или предметах.",
                    "She calls them." to "Она им звонит.",
                    "I found it." to "Я это нашёл / нашла.")
            ),
            vocabulary = lessonWords("6a", "Действия",
                "find" to "находить", "meet" to "встречать", "tell" to "рассказывать",
                "follow" to "следовать", "wait" to "ждать")
        ) {
            choice("I see ___", "her", "she",
                "Я вижу её.", "После see используем форму дополнения her.", context = "Моя сестра")
            choice("We know ___", "him", "he",
                "Мы знаем его.", "После know нужен him. He употребляется как подлежащее.", context = "Мой брат")
            choice("She calls ___", "them", "they",
                "Она им звонит.", "Для этих людей используем them после глагола calls.", context = "Эти люди")
            choice("Sit with ___", "us", "we",
                "Садись с нами.", "После предлога with ставим us.", context = "С нами")
            choice("I found ___", "it", "they",
                "Я это нашёл / нашла.", "It может обозначать уже упомянутый предмет. They — подлежащее во множественном числе.", context = "Этот предмет")
            order("Can you help me?",
                "Ты можешь мне помочь?", "В вопросе Can you help me? местоимение me идёт после help.")
        },
        elementaryLesson(
            "6b", "Отношение к занятиям", "Увлечения и даты",
            "Научимся говорить, что нравится и к чему мы относимся спокойно. Отдельная памятка поможет назвать дату.",
            listOf(
                theorySection("Отношение к занятию",
                    "Когда обсуждаем занятия, после like, love, hate, prefer можно использовать форму -ing. После enjoy и don't mind, если дальше глагол, используем -ing. Love выражает сильную симпатию, don't mind — согласие или отсутствие возражений.",
                    "I enjoy painting." to "Мне нравится рисовать.",
                    "She doesn't mind waiting." to "Она не против подождать.",
                    "Does she like reading?" to "Ей нравится читать?"),
                theorySection("Написание и вопросы",
                    "Обычно добавляем -ing. В dance опускаем конечную e, в run удваиваем n. Вопрос и отрицание строим с do/does у первого глагола.",
                    "read — reading" to "читать",
                    "dance — dancing" to "танцевать",
                    "run — running" to "бегать"),
                theorySection("Как читать даты",
                    "Названия месяцев пишутся с заглавной. Для даты нужны порядковые числительные: first (1st), second (2nd), third (3rd), fourth (4th), fifth (5th), eighth (8th), ninth (9th), twelfth (12th), twentieth (20th), thirtieth (30th). Обычно добавляем -th с нужным изменением написания.",
                    "twenty-first, twenty-second, twenty-third" to "двадцать первый, двадцать второй, двадцать третий",
                    "thirty-first" to "тридцать первый"),
                theorySection("Дата на письме",
                    "У составных чисел меняется последняя часть. Дату можно записать как 21 October или 21st October. Название месяца помогает избежать путаницы между форматами разных стран. Перед датой ставим on.",
                    "the twenty-first of October" to "21 октября",
                    "on 21 October" to "21 октября")
            ),
            vocabulary = lessonWords("6b", "Досуг",
                "painting" to "рисование", "cycling" to "езда на велосипеде", "dancing" to "танцы",
                "reading" to "чтение", "cooking" to "готовка"),
            taskCount = 10
        ) {
            choice("I enjoy ___", "painting", "paint",
                "Мне нравится рисовать.", "После enjoy используем форму -ing: painting.")
            choice("She doesn't mind ___", "waiting", "wait",
                "Она не против подождать.", "После doesn't mind употребляем waiting.")
            choice("They love ___", "dancing", "danceing",
                "Они обожают танцевать.", "В dance перед -ing опускаем конечную e.")
            choice("He hates ___", "running", "runing",
                "Он терпеть не может бегать.", "У run перед -ing удваиваем последнюю n: running.")
            choice("___ she like reading?", "Does", "Do",
                "Ей нравится читать?", "Вопрос в Present Simple с she начинаем с does.")
            choice("I ___", "don't mind cooking", "hate cooking",
                "Я не против готовить.", "Don't mind передаёт отсутствие возражений. Hate означает сильную неприязнь.", context = "Не против готовить")
            choice("", "the fifth of March", "the fifteenth of March",
                "Пятое марта.", "Fifth значит «пятый», fifteenth — «пятнадцатый».", context = "5 марта")
            choice("", "the twenty-first of October", "the twentieth of October",
                "Двадцать первое октября.", "В дате 21 меняем последнюю часть: twenty-first.", context = "21 октября")
            choice("___ 3 May", "on", "in",
                "Третьего мая.", "Перед конкретной датой ставим on.", context = "На 3 мая")
            choice("12th → ___", "twelfth", "twelveth",
                "Двенадцатый.", "У twelve особая форма twelfth. Написание меняется.")
        },
        elementaryLesson(
            "6c", "Be или do?", "Be, do и мнения",
            "Сравним be и do. Затем потренируем короткие фразы, которыми высказывают мнение о музыке.",
            listOf(
                theorySection("Когда нужен be",
                    "Be может описывать состояние самостоятельно или помогать строить Continuous. В вопросе переносим его перед подлежащим.",
                    "She is busy." to "Она занята.",
                    "Is she drawing now?" to "Она сейчас рисует?"),
                theorySection("Два значения do",
                    "Do и does строят вопрос или отрицание Present Simple. В этом случае после них нужна начальная форма. Как смысловой глагол do означает «делать».",
                    "Does she draw?" to "Она рисует?",
                    "She doesn't draw." to "Она не рисует.",
                    "I do my work." to "Я выполняю свою работу.",
                    "What does she do?" to "Кем она работает?"),
                theorySection("Мнение о музыке",
                    "It заменяет ранее упомянутую композицию. I agree выражает согласие. Выбирайте фразу по ситуации.",
                    "I think it's interesting." to "Я думаю, что это интересно.",
                    "I like it." to "Мне это нравится.",
                    "I don't like it." to "Мне это не нравится.",
                    "I agree." to "Я согласен / согласна.")
            ),
            vocabulary = lessonWords("6c", "Музыка",
                "guitar" to "гитара", "singer" to "певец/певица", "song" to "песня",
                "concert" to "концерт", "piano" to "пианино"),
            taskCount = 8
        ) {
            choice("She ___ busy", "is", "does",
                "Она занята.", "Busy описывает состояние, ставим is.")
            choice("___ she drawing now?", "Is", "Does",
                "Она сейчас рисует?", "В Continuous вопрос начинается с формы be, здесь Is.")
            choice("___ she draw every day?", "Does", "Is",
                "Она рисует каждый день?", "В вопросе о привычке с she используем Does.")
            choice("She ___ draw on Sundays.", "doesn't", "isn't",
                "Она не рисует по воскресеньям.", "Для отрицания Present Simple с she используем doesn't и начальную форму draw.")
            choice("I ___ my work every day", "do", "am",
                "Я выполняю свою работу каждый день.", "Do здесь самостоятельный глагол «делать». С I берём начальную форму.")
            order("What does she do?",
                "Кем она работает?", "В вопросе после What ставим вспомогательный does, затем she и смысловое do.")
            choice("", "I like it", "I don't like it",
                "Композиция понравилась.", "I like it выражает симпатию. It заменяет композицию.")
            choice("", "I agree", "I am agree",
                "Я согласен / согласна.", "Agree сам является смысловым глаголом. В утверждении с I дополнительный am не нужен.", context = "Я согласен/согласна")
        },
        review = elementaryLesson(
            "review-6", "Повторение разделов 5–6", "Умения, действия и интересы",
            "Вспомним, как говорить об умении, привычке и том, что происходит сейчас. Проверьте также местоимения и формы на -ing.",
            listOf(
                theorySection("Короткая памятка",
                    "После can ставим начальную форму. Для действия сейчас нужны be и -ing. Местоимение-дополнение идёт после глагола. Enjoy требует -ing.",
                    "She can swim." to "Она умеет плавать.",
                    "They are drawing now." to "Они сейчас рисуют.",
                    "We enjoy cooking." to "Нам нравится готовить.")
            )
        ) {
            choice("She ___ swim", "can", "cans",
                "Она умеет плавать.", "После she форма can остаётся без изменений.")
            choice("They ___ drawing now", "are", "is",
                "Они сейчас рисуют.", "Для Continuous с they используем are.")
            choice("He ___", "walks", "is walking",
                "Он гуляет каждую неделю.", "Для привычки со словом he используем walks.", context = "Каждую неделю")
            choice("I know ___", "him", "he",
                "Я знаю его.", "После know ставим местоимение him.", context = "Мой брат")
            choice("We enjoy ___", "cooking", "cook",
                "Нам нравится готовить.", "После enjoy нужна форма cooking.")
            choice("___ she work here?", "Does", "Is",
                "Она здесь работает?", "Для обычной работы с she вопрос начинается с Does.")
        }
    )
)

package app.entoru.driveprototype

internal fun elementaryBlocks10To12() = listOf(
    // ENR-36
    elementaryBlock(10, "Превосходная степень и планы на будущее", "Самый, лучшая, худший · Going to для планов · Going to для прогнозов",
        elementaryLesson(
            "10a", "Превосходная степень", "Самый, лучшая, худший",
            "Сравнительная форма смотрит на два предмета. Превосходная помогает выделить предмет, который отличается больше всех в группе.",
            listOf(
                theorySection("Формы с -est",
                    "Обычно ставим the и добавляем -est. После e дописываем -st. В big удваиваем g, в busy меняем y на i. После обозначения места часто используем in.",
                    "small — the smallest" to "маленький — самый маленький",
                    "large — the largest" to "большой — самый большой",
                    "big — the biggest" to "большой — самый большой",
                    "busy — the busiest" to "занятый — самый занятый",
                    "the tallest tree in the park" to "самое высокое дерево в парке"),
                theorySection("The most и исключения",
                    "У многих длинных прилагательных ставим the most перед исходной формой. The most и -est вместе не употребляем. У good, bad и far отдельные формы.",
                    "the most useful" to "самый полезный",
                    "the best / the worst" to "лучший / худший",
                    "the furthest / the farthest" to "самый дальний",
                    "This is the smallest room in the house." to "Это самая маленькая комната в доме.")
            ),
            vocabulary = lessonWords("10a", "Места",
                "bridge" to "мост", "park" to "парк", "tower" to "башня",
                "museum" to "музей", "station" to "станция")
        ) {
            choice("small → ___", "the smallest", "the most smallest",
                "Самый маленький.", "С small употребляем the smallest. Уже есть -est, поэтому most не добавляем.")
            choice("big → ___", "the biggest", "the bigest",
                "Самый большой.", "В big удваиваем g перед -est: the biggest.")
            choice("busy → ___", "the busiest", "the busyest",
                "Самый занятый.", "После согласной y меняется на i: the busiest.")
            choice("useful → ___", "the most useful", "the usefulest",
                "Самый полезный.", "Для useful образуем превосходную степень с the most.")
            choice("good → ___", "the best", "the goodest",
                "Лучший.", "У good неправильная форма the best.")
            choice("The tallest tree ___ the park", "in", "than",
                "Самое высокое дерево в парке.", "In the park обозначает группу, в которой выбираем самое высокое дерево.")
        },
        elementaryLesson(
            "10b", "Be going to: планы", "Going to для планов",
            "С помощью be going to можно сказать, что решили сделать в будущем.",
            listOf(
                theorySection("Строение утверждения",
                    "После подлежащего ставим am, is или are, затем going to и начальную форму. Часто добавляют tomorrow, next week, next month или next year.",
                    "I'm going to visit the coast next month." to "Я собираюсь поехать на побережье в следующем месяце.",
                    "They're going to stay on the island." to "Они собираются остаться на острове."),
                theorySection("Отрицание и вопрос",
                    "Not идёт после формы be. В вопросе am/is/are ставим перед подлежащим. В коротком ответе повторяем форму be.",
                    "She isn't going to travel." to "Она не собирается путешествовать.",
                    "Are they going to travel?" to "Они собираются путешествовать?",
                    "Yes, they are." to "Да.",
                    "No, they aren't." to "Нет.")
            ),
            vocabulary = lessonWords("10b", "Поездки",
                "coast" to "побережье", "island" to "остров", "ticket" to "билет",
                "visit" to "посещать", "travel" to "путешествовать")
        ) {
            choice("I ___ going to visit the coast", "am", "is",
                "Я собираюсь поехать на побережье.", "С I используем am.")
            choice("She ___ going to travel", "is", "are",
                "Она собирается путешествовать.", "С she используем is.")
            choice("They are going to ___ the island", "visit", "visiting",
                "Они собираются посетить остров.", "После going to ставим начальную форму visit.")
            choice("He ___ going to travel", "isn't", "doesn't",
                "Он не собирается путешествовать.", "Отрицание строится от is: isn't going to travel.")
            order("Are they going to travel?",
                "Они собираются путешествовать?", "В вопросе Are ставим перед they. После going to используется travel.")
            choice("Are they going to travel?", "Yes, they are", "Yes, they do",
                "Да, они собираются.", "В кратком ответе используем are из вопроса.", context = "Да")
        },
        elementaryLesson(
            "10c", "Be going to: прогнозы", "Going to для прогнозов",
            "Та же конструкция может выражать предположение о будущем. Смысл понятен из ситуации и слов вокруг.",
            listOf(
                theorySection("Прогноз по признакам",
                    "Если видны признаки будущего события, можно употребить be going to. Эта же форма подходит и для прогноза-мнения.",
                    "Look at those clouds. It's going to rain." to "Посмотри на те тучи. Собирается дождь.",
                    "I think they're going to win." to "Думаю, они выиграют."),
                theorySection("Как отличить прогноз и план",
                    "Запланированное действие может зависеть от решения человека. Прогноз говорит, что, по нашему мнению, случится. Строение фразы в обоих случаях одинаковое.",
                    "I'm going to read tonight." to "Сегодня вечером я собираюсь почитать.",
                    "The book is going to fall." to "Книга вот-вот упадёт.")
            ),
            vocabulary = lessonWords("10c", "Прогноз",
                "cloud" to "облако", "rain" to "дождь/идти о дожде", "win" to "выигрывать",
                "fall" to "падать", "sunny" to "солнечный")
        ) {
            choice("It ___", "is going to rain", "goes to raining",
                "Собирается дождь.", "Тучи — признак будущего дождя. Используем is going to rain.", context = "Тучи сейчас над нами")
            choice("I'm going to read tonight.", "план", "прогноз",
                "Сегодня вечером я собираюсь почитать.", "Решение принято заранее, поэтому это план.", context = "Я заранее решил читать вечером")
            choice("It's going to fall.", "прогноз", "план книги",
                "Книга скоро упадёт.", "Положение книги подсказывает, что может случиться. Это прогноз.", context = "Книга на самом краю стола")
            choice("They ___ going to win", "are", "is",
                "Они выиграют.", "Для прогноза с they используем are going to win.")
            choice("It ___", "isn't going to rain", "doesn't going to rain",
                "Дождя не будет.", "Отрицание образуем от is: isn't going to rain.", context = "Прогноз отрицательный")
            order("Is it going to rain?",
                "Собирается дождь?", "Вопрос начинается с Is it, затем идут going to и rain.")
        },
        review = elementaryLesson(
            "review-10", "Повторение разделов 9–10", "Количество, сравнение и будущее",
            "Соедините выражения количества, сравнения и формы для планов и прогнозов.",
            listOf(
                theorySection("Короткая памятка",
                    "How many — для исчисляемых во множественном числе. A little — для неисчисляемого. Smaller сравнивает, the best выделяет из группы. После going to ставим начальную форму.",
                    "How many carrots?" to "Сколько морковок?",
                    "She's going to travel." to "Она собирается путешествовать.")
            )
        ) {
            choice("___ carrots?", "How many", "How much",
                "Сколько морковок?", "Carrots — исчисляемое во множественном числе. Нужно How many.")
            choice("A ___ water", "little", "few",
                "Немного воды.", "Water в этом употреблении неисчисляемое. Выбираем a little.")
            choice("small → ___", "smaller", "the smallest",
                "Меньше.", "Smaller — сравнительная степень. The smallest означает «самый маленький».", context = "Сравните два предмета.")
            choice("good → ___", "the best", "better",
                "Лучший.", "The best — превосходная степень good. Better значит «лучше» при сравнении.", context = "Выберите лучший предмет из группы.")
            choice("She is going to ___", "travel", "travelling",
                "Она собирается путешествовать.", "После going to ставим travel без окончания -ing.")
            choice("It's going to rain.", "прогноз", "план",
                "Собирается дождь.", "Тучи позволяют предположить, что начнётся дождь. Это прогноз.", context = "Над головой тучи.")
        }
    ),
    // ENR-37
    elementaryBlock(11, "Наречия, infinitive и артикль the", "Как происходит действие? · Глагол + to · The и отсутствие артикля",
        elementaryLesson(
            "11a", "Наречия и усилители", "Как происходит действие?",
            "Прилагательное описывает предмет, а наречие может описывать, как происходит действие.",
            listOf(
                theorySection("Прилагательное и наречие",
                    "С careful описываем человека. С carefully описываем, как он действует. Обычно добавляем -ly. После согласной y превращается в i, а possible превращается в possibly.",
                    "a careful cyclist" to "осторожный велосипедист",
                    "She cycles carefully." to "Она едет осторожно.",
                    "slow — slowly" to "медленный — медленно",
                    "easy — easily" to "лёгкий — легко"),
                theorySection("Особые формы",
                    "Good даёт well. Fast и hard совпадают с прилагательным. Hardly значит «едва» или «почти не». Friendly — прилагательное с окончанием -ly.",
                    "She plays well." to "Она хорошо играет.",
                    "He works hard." to "Он усердно работает.",
                    "He hardly works." to "Он почти не работает."),
                theorySection("Усилители",
                    "Very, really и quite ставим перед тем, что усиливаем. Это может быть прилагательное или наречие.",
                    "very careful" to "очень осторожный",
                    "really slowly" to "действительно медленно",
                    "quite quickly" to "довольно быстро")
            ),
            vocabulary = lessonWords("11a", "Как выполняется действие",
                "slowly" to "медленно", "quickly" to "быстро", "carefully" to "осторожно",
                "well" to "хорошо", "fast" to "быстро")
        ) {
            choice("She speaks ___.", "slowly", "slow",
                "Она говорит медленно.", "Наречие slowly описывает, как она говорит.", context = "Выберите форму для нейтральной письменной речи.")
            choice("a ___ cyclist", "careful", "carefully",
                "Осторожный велосипедист.", "Careful описывает существительное cyclist. Наречие carefully относится к действию.")
            choice("good → ___", "well", "goodly",
                "Хороший — хорошо.", "Наречие для good имеет форму well.")
            choice("He works ___", "hard", "hardly",
                "Он усердно работает.", "Hard значит «усердно». Hardly значит «почти не».", context = "он усердно работает")
            choice("easy → ___", "easily", "easyly",
                "Лёгкий — легко.", "В easy после согласной заменяем y на i, затем добавляем -ly.")
            choice("She walks ___", "really slowly", "slowly really",
                "Она ходит действительно медленно.", "Really усиливает slowly и ставится перед ним.")
        },
        elementaryLesson(
            "11b", "Глагол + to + infinitive", "Глагол + to",
            "После ряда глаголов следующая форма начинается с to. Это помогает говорить о желаниях, планах и решениях.",
            listOf(
                theorySection("To + начальная форма",
                    "После want, need, learn, decide, plan и hope часто используем to + глагол. Try to подходит, когда мы пытаемся что-то сделать.",
                    "I want to travel." to "Я хочу путешествовать.",
                    "She decided to study." to "Она решила учиться.",
                    "We need to leave." to "Нам нужно уходить."),
                theorySection("Like и would like",
                    "I'd like to может выразить желание или предложение сейчас или в будущем. I like travelling говорит, что занятие в целом нравится. После like также возможна форма to travel. В заданиях мы сравниваем доступные варианты по смыслу и форме.",
                    "I like travelling." to "Мне нравится путешествовать.",
                    "I'd like to swim today." to "Я хотел(а) бы поплавать сегодня."),
                theorySection("Приглашение и отказ",
                    "Would you like to + глагол помогает вежливо предложить что-то. Вежливые ответы на отказ: I'd rather not или No, thanks.",
                    "Would you like to come?" to "Хотите прийти?",
                    "No, thanks." to "Нет, спасибо.")
            ),
            vocabulary = lessonWords("11b", "Планы",
                "decide" to "решать", "hope" to "надеяться", "learn" to "учиться",
                "plan" to "планировать", "try" to "пытаться")
        ) {
            choice("I want ___", "to travel", "travelling",
                "Я хочу путешествовать.", "После want в этом предложении нужна форма to travel.")
            choice("She decided ___", "to study", "studying",
                "Она решила учиться.", "Решение выражаем с decided to и начальной формой.")
            choice("We need ___", "to leave", "leaving",
                "Нам нужно уходить.", "После need используем to leave.")
            choice("I like ___", "swimming", "to swimming",
                "Вообще мне нравится плавать.", "Из предложенных форм подходит swimming. To swimming — неверное сочетание.", context = "Вообще нравится плавать")
            choice("I'd like ___", "to swim", "swimming",
                "Сегодня я хотел(а) бы поплавать.", "После I'd like ставим to swim.", context = "Хочу поплавать сегодня")
            order("Would you like to come?",
                "Хотите прийти?", "В вежливом вопросе сначала Would you like, затем to come.")
        },
        elementaryLesson(
            "11c", "The или отсутствие артикля", "The и отсутствие артикля",
            "Определённый артикль помогает понять, о какой вещи или группе речь. Начните с вопроса: собеседник уже знает, какую именно вещь вы имеете в виду?",
            listOf(
                theorySection("Известный предмет",
                    "The употребляем, когда предмет уже назван или понятен из ситуации, а также с единственным известным объектом и превосходной степенью.",
                    "A bird is on the fence. The bird is small." to "На заборе птица. Эта птица маленькая.",
                    "the sun" to "солнце",
                    "the largest tower" to "самая большая башня"),
                theorySection("Общий смысл и привычные обороты",
                    "О людях и вещах вообще часто говорим без the. Запомните have breakfast, by bus, at home и go to school в их обычном значении. В конкретной ситуации артикль может появиться.",
                    "Birds can fly." to "Птицы умеют летать.",
                    "I travel by bus." to "Я езжу на автобусе.",
                    "The breakfast at the hotel was excellent." to "Завтрак в отеле был превосходным."),
                theorySection("Принадлежность",
                    "My и your уже уточняют, чей предмет. Для такого сочетания the не нужен.",
                    "my phone" to "мой телефон",
                    "your password" to "ваш пароль")
            ),
            vocabulary = lessonWords("11c", "Интернет",
                "phone" to "телефон", "screen" to "экран", "message" to "сообщение",
                "internet" to "интернет", "password" to "пароль")
        ) {
            choice("___ is small", "The bird", "A bird",
                "Эта птица маленькая.", "Речь об уже упомянутой птице. Используем the bird.", context = "Уже упомянутая птица")
            choice("___ can fly", "Birds", "The birds in this box",
                "Птицы умеют летать.", "Говорим о птицах в целом. Множественное число употребляется без the.", context = "Птицы вообще")
            choice("have ___", "breakfast", "the breakfast",
                "Завтракать.", "При обычном обозначении приёма пищи говорят have breakfast.", context = "обычный приём пищи без уточнения")
            choice("travel ___", "by bus", "by the bus",
                "Ездить на автобусе.", "Для вида транспорта употребляем by bus.", context = "вид транспорта вообще")
            choice("", "my phone", "the my phone",
                "Мой телефон.", "My и the вместе перед phone не ставят.")
            choice("___ tower in the town", "the largest", "largest",
                "Самая большая башня в городе.", "Перед превосходной степенью здесь ставим the.")
        }
    ),
    // ENR-38
    elementaryBlock(12, "Present Perfect и вопросы об опыте", "Have / has и третья форма · Опыт или завершённое время? · Вопросы в разных временах",
        elementaryLesson(
            "12a", "Present Perfect", "Have / has и третья форма",
            "Present Perfect помогает говорить об опыте и о результатах, которые важны сейчас.",
            listOf(
                theorySection("Как построить форму",
                    "I, you, we, they употребляем с have, he, she, it — с has. После have/has нужна третья форма глагола. В вопросе have/has идёт в начало. Для отрицания добавляем not.",
                    "I've visited an island." to "Я бывал(а) на острове.",
                    "She hasn't visited an island." to "Она не бывала на острове.",
                    "Have you visited an island?" to "Вы бывали на острове?",
                    "Yes, I have." to "Да.",
                    "No, I haven't." to "Нет."),
                theorySection("Опыт и результат",
                    "Об опыте спрашиваем без указания завершённого времени. Ever значит «когда-либо», never — «никогда». Never уже передаёт отрицательный смысл. Результат важен, если мы видим его сейчас.",
                    "I've never flown." to "Я никогда не летал(а).",
                    "I've lost my key." to "Я потерял(а) ключ. Сейчас его у меня нет."),
                theorySection("Третья форма",
                    "У правильных глаголов она обычно оканчивается на -ed. У неправильных запоминаем три формы.",
                    "see — saw — seen" to "видеть",
                    "go — went — gone" to "идти, ехать",
                    "eat — ate — eaten" to "есть",
                    "be — was/were — been" to "быть")
            ),
            vocabulary = lessonWords("12a", "Опыт и глаголы",
                "visit" to "посещать", "see" to "видеть", "eat" to "есть",
                "fly" to "летать", "lose" to "терять")
        ) {
            choice("She ___ visited an island", "has", "have",
                "Она бывала на острове.", "С she ставим has перед третьей формой visited.")
            choice("They have ___ an owl", "seen", "saw",
                "Они видели сову.", "После have используем seen. Saw — форма Past Simple.")
            choice("I ___ finished", "haven't", "hasn't",
                "Я ещё не закончил(а).", "С I ставим have, в отрицании — haven't.")
            choice("___ you ever flown?", "Have", "Has",
                "Вы когда-нибудь летали?", "В вопросе с you ставим Have перед подлежащим.")
            choice("Has she visited an island?", "No, she hasn't", "No, she didn't",
                "Нет, она не бывала на острове.", "В коротком ответе на вопрос с Has используем hasn't.", context = "Нет")
            choice("I've ___ flown", "never", "ever",
                "Я никогда не летал(а).", "Never передаёт «никогда». Дополнительное отрицание не нужно.", context = "Никогда")
        },
        elementaryLesson(
            "12b", "Present Perfect или Past Simple?", "Опыт или завершённое время?",
            "Решите, спрашиваем ли мы про опыт вообще или про завершённое событие в определённое время.",
            listOf(
                theorySection("Без даты или с датой",
                    "Present Perfect подходит для опыта, если завершённый период не назван. Когда называем yesterday, last week или in 2020, обычно нужен Past Simple. Вопрос When did …? уточняет время прошлого.",
                    "Have you visited the island?" to "Вы бывали на этом острове?",
                    "Yes, I visited it last year." to "Да, я побывал(а) там в прошлом году.",
                    "When did you visit it?" to "Когда вы там были?"),
                theorySection("Been и gone",
                    "Been to означает, что человек побывал в месте и вернулся. Gone to означает, что человек отправился туда и ещё не вернулся.",
                    "I've been to the island." to "Я уже был(а) на этом острове и вернулся / вернулась.",
                    "She's gone to the island." to "Она уехала на остров и ещё не вернулась.")
            ),
            vocabulary = lessonWords("12b", "Время",
                "yesterday" to "вчера", "recently" to "недавно", "ever" to "когда-либо",
                "never" to "никогда", "already" to "уже")
        ) {
            choice("___ an owl?", "Have you seen", "Did you saw",
                "Вы когда-нибудь видели сову?", "Для вопроса об опыте без даты подходит Have you seen. После did потребовалась бы форма see.", context = "Когда-либо в жизни?")
            choice("I ___ an owl yesterday", "saw", "have seen",
                "Я видел(а) сову вчера.", "Yesterday обозначает закончившееся время. Выбираем прошедшую форму saw.", context = "Вчера")
            choice("___ you visit the island last year?", "When did", "When have",
                "Когда вы посетили остров в прошлом году?", "Last year — завершённое время. В вопросе ставим When did.")
            choice("She has ___ to the island", "been", "gone",
                "Она побывала на острове и вернулась.", "Been to показывает посещение и возвращение.", context = "Побывала и вернулась")
            choice("She has ___ to the island", "gone", "been",
                "Она уехала на остров и ещё там.", "Gone to показывает, что человека ещё нет здесь.", context = "Уехала и ещё там")
            choice("Have they ever ___ shellfish?", "eaten", "ate",
                "Они когда-нибудь ели морепродукты?", "После have нужна третья форма eaten. Ate используется в Past Simple.", context = "Когда-либо")
        },
        elementaryLesson(
            "12c", "Повторение вопросов в разных временах", "Вопросы в разных временах",
            "Посмотрите на смысл вопроса и только потом выбирайте первый глагол.",
            listOf(
                theorySection("Состояние, привычка, действие сейчас",
                    "Состояние спрашиваем с be. Для привычки используем do или does. Для действия сейчас — be и -ing.",
                    "Is she ready?" to "Она готова?",
                    "Does she work here?" to "Она здесь работает?",
                    "Is she working now?" to "Она сейчас работает?"),
                theorySection("Прошлое, умение, план, опыт",
                    "После do/does/did/can ставим начальную форму. После have/has в Present Perfect — третью форму. Для намерения используем be going to.",
                    "Did she work yesterday?" to "Она вчера работала?",
                    "Can she swim?" to "Она умеет плавать?",
                    "Is she going to travel?" to "Она собирается путешествовать?",
                    "Has she visited an island?" to "Она бывала на острове?"),
                theorySection("Вопрос со словом Where",
                    "В специальном вопросе сначала идёт вопросительное слово, затем вспомогательный глагол и подлежащее.",
                    "Where did she go?" to "Куда она пошла?")
            ),
            vocabulary = lessonWords("12c", "Интервью",
                "question" to "вопрос", "answer" to "ответ", "experience" to "опыт",
                "hobby" to "увлечение", "language" to "язык")
        ) {
            choice("___ she work here?", "Does", "Is",
                "Она здесь работает?", "В вопросе о привычке со смысловым work используем Does.", context = "Обычно")
            choice("___ she working?", "Is", "Does",
                "Она сейчас работает?", "Форма working требует be. С she ставим Is.", context = "Сейчас")
            choice("___ she work yesterday?", "Did", "Does",
                "Она вчера работала?", "Для завершённого времени употребляем Did и начальную форму.", context = "Вчера")
            choice("___ she swim?", "Can", "Has",
                "Она умеет плавать?", "Can выражает умение и стоит перед she.", context = "Умение")
            choice("___ she visited an island?", "Has", "Did",
                "Она бывала на острове?", "Для опыта нужна схема Has + she + третья форма visited.", context = "Опыт")
            order("Where did she go?",
                "Куда она пошла?", "После Where ставим did, затем she и начальную форму go.")
        },
        review = elementaryLesson(
            "review-12", "Повторение разделов 11–12", "Наречия, артикль и опыт",
            "На последнем повторении соберите правило о способе действия, to, артикле и выборе времени.",
            listOf(
                theorySection("Короткая памятка",
                    "Slowly описывает действие. Want требует to + глагол. Обычный завтрак — have breakfast. Have/has требует третью форму. Yesterday указывает на Past Simple.",
                    "He has seen an owl." to "Он видел сову.",
                    "He saw an owl yesterday." to "Он вчера видел сову.")
            )
        ) {
            choice("She speaks ___.", "slowly", "slow",
                "Она говорит медленно.", "Slowly описывает действие. Это форма для нейтральной письменной речи.", context = "Выберите форму для нейтральной письменной речи.")
            choice("I want ___", "to travel", "travelling",
                "Я хочу путешествовать.", "После want употребляем to travel.")
            choice("have ___", "breakfast", "the breakfast",
                "Завтракать.", "Без уточнения речь об обычном приёме пищи: have breakfast.", context = "Обычный приём пищи")
            choice("He has ___ an owl", "seen", "saw",
                "Он видел сову.", "После has используем причастие seen.")
            choice("He ___ an owl yesterday", "saw", "has seen",
                "Вчера он видел сову.", "Yesterday задаёт завершённое время. Нужен Past Simple, saw.", context = "Вчера")
            choice("___ he working?", "Is", "Does",
                "Он сейчас работает?", "Working в Continuous употребляется с be. С he в вопросе ставим Is.", context = "Сейчас")
        }
    )
)

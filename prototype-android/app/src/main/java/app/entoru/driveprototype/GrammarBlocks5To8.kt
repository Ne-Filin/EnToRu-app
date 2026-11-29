package app.entoru.driveprototype

internal fun grammarBlocks5To8(): List<GrammarBlock> {
    val habits = block(5, "Привычки", "Present Simple с I / you / we / they",
        lesson("b5-positive", "Утверждения", "I / you / we / they",
            "Для привычек с I, you, we и they используем начальную форму глагола без to: I walk, we read.\n\nUsually — обычно\nEvery day — каждый день\nOn Sundays — по воскресеньям",
            "I walk every day." to "Я гуляю каждый день.", "They read at night." to "Они читают по ночам.") {
            choice("I ___ to the park.", "walk", "walks", "Я хожу в парк пешком.", context = "Каждое утро.")
            choice("We ___ at night.", "read", "reads", "Мы читаем по ночам.", context = "Обычно.")
            choice("They ___ together.", "dance", "dances", "Они танцуют вместе.", context = "По средам.")
            choice("You ___ at home.", "cook", "cooks", "Ты готовишь дома.", context = "Часто.")
            order("I read at night.", "Я читаю по ночам.")
            match("I" to "walk", "we" to "walk", "they" to "walk",
                explanation = "С I, we и they используем одну и ту же форму walk.",
                context = "I — я · we — мы · they — они · walk — ходить пешком")
        },
        lesson("b5-negative", "Отрицания", "don't + глагол",
            "С I, you, we и they используем do not или don't.\n\nУтверждение: We cook. — Мы готовим.\nОтрицание: We don't cook. — Мы не готовим.\n\nПосле don't глагол остаётся в начальной форме.",
            "We don't dance." to "Мы не танцуем.", "I don't cook at night." to "Я не готовлю ночью.") {
            choice("We ___ dance on Mondays.", "don't", "doesn't", "Мы не танцуем по понедельникам.")
            choice("I don't ___ at night.", "cook", "cooks", "Я не готовлю ночью.")
            choice("They ___ magazines.", "don't read", "not read", "Они не читают журналы.")
            choice("do not → ___", "don't", "doesn't", "Не делают.")
            order("You do not walk here.", "Ты здесь не ходишь пешком.")
            choice("We cook at home.", "We don't cook at home.", "We don't cooks at home.", "Мы не готовим дома.", context = "Выберите отрицание.")
        },
        lesson("b5-questions", "Вопросы о привычках", "Do + подлежащее + глагол",
            "С I, you, we и they начинаем общий вопрос с do. Затем ставим подлежащее и начальную форму глагола: Do they dance?\n\nYes, they do. — Да, они танцуют.\nNo, they don't. — Нет, они не танцуют.",
            "Do you read?" to "Ты читаешь?", "No, I don't." to "Нет.") {
            choice("___ you read at night?", "Do", "Does", "Ты читаешь по ночам?")
            choice("Do they ___ to the park?", "walk", "walks", "Они ходят в парк пешком?")
            order("Do we cook here?", "Мы здесь готовим?")
            choice("Do they dance?", "Yes, they do.", "Yes, they are.", "Да, они танцуют.", context = "Ответьте «да».")
            choice("Do you read magazines?", "No, I don't.", "No, I am not.", "Нет, я не читаю журналы.", context = "Ответьте «нет».")
            choice("You walk here.", "Do you walk here?", "You do walk here?", "Ты здесь ходишь пешком?", context = "Составьте обычный общий вопрос.")
        },
        lesson("b5-review", "Повторить блок", "Утверждения, отрицания, вопросы",
            "Для привычек с I / you / we / they используйте глагол без окончания, don't в отрицании и do в вопросе.",
            "We read every day." to "Мы читаем каждый день.", "Do they cook?" to "Они готовят?") {
            choice("I ___ every morning.", "walk", "walks", "Я гуляю каждое утро.")
            choice("They ___ on Sundays.", "read", "reads", "Они читают по воскресеньям.")
            choice("We ___ dance on Mondays.", "don't", "doesn't", "Мы не танцуем по понедельникам.")
            choice("You don't ___ at night.", "cook", "cooks", "Ты не готовишь ночью.")
            choice("___ they read every day?", "Do", "Does", "Они читают каждый день?")
            choice("Do you walk every morning?", "Yes, I do.", "Yes, I am.", "Да, я гуляю каждое утро.", context = "Ответьте «да».")
        })
    val routines = block(6, "Распорядок", "he / she / it и частотность",
        lesson("b6-third", "He / she / it", "Окончания глагола",
            "В Present Simple с he, she и it меняем форму глагола.\n\nОбычно добавляем -s: paint → paints.\nПосле -ch, -sh, -s, -x, -o часто добавляем -es: wash → washes.\nПосле согласной + y пишем -ies: study → studies.\nОсобая форма: have → has.",
            "She studies French." to "Она изучает французский.", "He has a bicycle." to "У него есть велосипед.") {
            choice("She ___ on Sundays.", "paints", "paint", "Она рисует по воскресеньям.")
            choice("He ___ the dishes daily.", "washes", "washs", "Он ежедневно моет посуду.")
            choice("She ___ French.", "studies", "studys", "Она изучает французский.")
            choice("He ___ a bicycle.", "has", "haves", "У него есть велосипед.")
            choice("The clock ___ well.", "works", "work", "Часы работают хорошо.")
            order("He goes home early.", "Он рано уходит домой.")
        },
        lesson("b6-does", "Does и doesn't", "Вопросы и отрицания",
            "Утверждение: She paints. — Она рисует.\nВопрос: Does she paint? — Она рисует?\nОтрицание: She doesn't paint. — Она не рисует.\n\nПосле does и doesn't ставим начальную форму глагола: paint.",
            "Does she paint?" to "Она рисует?", "He doesn't have a bicycle." to "У него нет велосипеда.") {
            choice("___ she paint?", "Does", "Do", "Она рисует?")
            choice("Does he ___ French?", "study", "studies", "Он учит французский?")
            choice("She ___ wash dishes.", "doesn't", "don't", "Она не моет посуду.")
            choice("He doesn't ___ a bicycle.", "have", "has", "У него нет велосипеда.")
            order("Does it work?", "Это работает?")
            choice("Does she paint?", "Yes, she does.", "Yes, she is.", "Да, она рисует.", context = "Ответьте «да».")
        },
        lesson("b6-adverbs", "Как часто?", "always / usually / sometimes / never",
            "Always — всегда\nUsually — обычно\nSometimes — иногда\nNever — никогда\n\nОбычно ставим эти слова перед смысловым глаголом: She always paints. С be ставим после него: She is always ready. Never уже выражает отрицание.",
            "She always paints." to "Она всегда рисует.", "She is always ready." to "Она всегда готова.") {
            match("always" to "всегда", "usually" to "обычно", "sometimes" to "иногда", "never" to "никогда")
            choice("She ___ on Sundays.", "always paints", "always paint", "Она всегда рисует по воскресеньям.")
            choice("He ___ to work.", "usually walks", "usually walk", "Он обычно ходит на работу пешком.")
            choice("We ___ at night.", "never cook", "don't never cook", "Мы никогда не готовим ночью.")
            choice("She ___ ready.", "is always", "always are", "Она всегда готова.")
            order("They sometimes dance.", "Они иногда танцуют.")
        },
        lesson("b6-review", "Повторить блок", "Третье лицо и наречия",
            "После he / she / it глагол обычно получает -s. После does / doesn't используйте начальную форму. Наречие частоты ставьте перед смысловым глаголом или после be.",
            "He works." to "Он работает.", "Does he work?" to "Он работает?") {
            choice("She ___ every day.", "studies", "studys", "Она занимается каждый день.")
            choice("He ___ a cat.", "has", "haves", "У него есть кошка.")
            choice("___ he work here?", "Does", "Do", "Он работает здесь?")
            choice("She doesn't ___ here.", "work", "works", "Она здесь не работает.")
            choice("He ___ breakfast.", "usually cooks", "usually cook", "Он обычно готовит завтрак.")
            choice("They ___ ready.", "are always", "always are not", "Они всегда готовы.")
        })
    val questions = block(7, "Вопросы и инструкции", "Порядок слов и местоимения",
        lesson("b7-questions", "Вопросы с be и do", "What / where + be или do",
            "С be поставьте форму глагола перед подлежащим: Where + is + the station?\n\nСо смысловым глаголом используйте do или does: Where + do + you + work?",
            "Where is the station?" to "Где станция?", "Where do you work?" to "Где ты работаешь?") {
            choice("___ the station?", "Where is", "Where does", "Где станция?")
            choice("___ you work?", "Where do", "Where are", "Где ты работаешь?")
            choice("___ she paint?", "What does", "What is", "Что она рисует?")
            choice("___ they ready?", "Are", "Do", "Они готовы?")
            order("Where does he live?", "Где он живёт?")
            order("Is she busy?", "Она занята?")
        },
        lesson("b7-imperatives", "Просьбы и инструкции", "Повелительная форма",
            "Просьба: Close the window. — Закрой окно.\nЗапрет: Don't close the window. — Не закрывай окно.\nВежливая просьба: Close the window, please. — Закройте окно, пожалуйста.\n\nПосле don't используем начальную форму глагола.",
            "Close the window, please." to "Закройте окно, пожалуйста.", "Don't hurry." to "Не торопись.") {
            choice("___ the window.", "Close", "Closes", "Закрой окно.")
            choice("___ the window.", "Don't close", "Doesn't close", "Не закрывай окно.")
            choice("___ slowly, please.", "Speak", "Speaks", "Говорите медленно, пожалуйста.")
            choice("___", "Don't hurry", "Not hurry", "Не торопись.")
            order("Please sit here.", "Пожалуйста, сядьте здесь.")
            choice("", "Don't touch it.", "Touch it.", "Не трогай это.", context = "Выберите запрет.")
        },
        lesson("b7-objects", "Кого? Что?", "me / you / him / her / it / us / them",
            "После глагола или предлога используем объектную форму местоимения.\n\nMe — меня, мне\nYou — тебя, вам\nHim — его, ему\nHer — её, ей\nIt — его или её, когда речь об одном предмете\nUs — нас, нам\nThem — их, им",
            "I see him." to "Я вижу его.", "Help us, please." to "Помоги нам, пожалуйста.") {
            choice("I can see ___.", "him", "her", "Я вижу его.", context = "Речь о моём брате. Can see — могу видеть.")
            choice("I can hear ___.", "her", "him", "Я слышу её.", context = "Речь о моей сестре.")
            choice("Can you see ___?", "it", "them", "Видишь его?", context = "Один фонарь. Can you see — видишь ли ты.")
            choice("Can you see ___?", "them", "it", "Видишь их?", context = "Несколько фонарей.")
            choice("Help ___, please.", "us", "we", "Помоги нам, пожалуйста.")
            match("I" to "me", "she" to "her", "they" to "them",
                context = "I — я · me — меня · she — она · her — её · they — они · them — их")
        },
        lesson("b7-review", "Повторить блок", "Вопросы, просьбы, местоимения",
            "В вопросах с be ставим be перед подлежащим. Для просьбы используем глагол без окончания. После глагола выбираем объектную форму местоимения.",
            "Where is it?" to "Где это?", "Help me." to "Помоги мне.") {
            choice("___ the bus stop?", "Where is", "Where does", "Где автобусная остановка?")
            choice("___ she work?", "Where does", "Where is", "Где она работает?")
            choice("___ the door, please.", "Open", "Opens", "Откройте дверь, пожалуйста.")
            choice("___ touch it.", "Don't", "Doesn't", "Не трогай это.")
            choice("I see ___.", "her", "she", "Я вижу её.")
            choice("Help ___, please.", "them", "they", "Помоги им, пожалуйста.")
        })
    val abilities = block(8, "Возможности и интересы", "can и like + ing",
        lesson("b8-can", "Can / can't", "Умение и возможность",
            "После can и can't используем начальную форму глагола без to. Форму can сохраняем с любым подлежащим.\n\nУмение: I can swim. — Я умею плавать.\nВозможность: We can wait here. — Мы можем ждать здесь.\nЗапрет: You can't smoke here. — Здесь нельзя курить.",
            "I can swim." to "Я умею плавать.", "We can't enter." to "Мы не можем войти.") {
            choice("I ___ swim.", "can", "can't", "Я умею плавать.", context = "Я умею.")
            choice("You ___ smoke here.", "can't", "can", "Здесь нельзя курить.", context = "Здесь запрещено.")
            choice("She can ___ well.", "draw", "draws", "Она умеет хорошо рисовать.")
            choice("He ___ dance.", "can", "cans", "Он умеет танцевать.")
            order("We can wait here.", "Мы можем ждать здесь.")
            choice("", "They can't enter.", "They don't can enter.", "Они не могут войти.", context = "Выберите отрицание.")
        },
        lesson("b8-questions", "Вопросы с can", "Can + подлежащее + глагол",
            "В вопросе can стоит перед подлежащим: Can + she + draw?\n\nYes, she can. — Да, она умеет рисовать.\nNo, she can't. — Нет, она не умеет рисовать.",
            "Can you swim?" to "Ты умеешь плавать?", "Yes, I can." to "Да, умею.") {
            choice("___ you swim?", "Can", "Do", "Ты умеешь плавать?")
            choice("Can she ___?", "draw", "draws", "Она умеет рисовать?")
            order("Can we sit here?", "Можно нам здесь сесть?")
            choice("Can he dance?", "Yes, he can.", "Yes, he does.", "Да, он умеет танцевать.", context = "Ответьте «да».")
            choice("Can they enter?", "No, they can't.", "No, they don't.", "Нет, они не могут войти.", context = "Ответьте «нет».")
            choice("", "Can I wait here?", "I can wait here?", "Мне можно здесь подождать?", context = "Выберите обычный общий вопрос.")
        },
        lesson("b8-like", "Что нравится делать", "like / love / hate + -ing",
            "Like — нравится\nLove — очень нравится\nHate — терпеть не могу\n\nЧтобы назвать занятие, часто используем форму на -ing. В make убираем конечную e: making. В run удваиваем n: running. В вопросах с like используем do или does.",
            "I like reading." to "Мне нравится читать.", "She loves making models." to "Она обожает делать модели.") {
            choice("I like ___ comics.", "reading", "read", "Мне нравится читать комиксы.")
            choice("She loves ___ models.", "making", "makeing", "Ей нравится делать модели.")
            choice("They hate ___.", "running", "runing", "Они ненавидят бегать.")
            choice("He ___ waiting.", "doesn't like", "don't like", "Ему не нравится ждать.")
            order("Do you like dancing?", "Тебе нравится танцевать?")
            choice("I ___ drawing.", "love", "hate", "Я обожаю рисовать.", context = "Обожаю.")
        },
        lesson("b8-review", "Повторить блок", "Can и интересы",
            "После can ставим начальную форму. После like для занятия используем -ing.",
            "She can draw." to "Она умеет рисовать.", "I like running." to "Мне нравится бегать.") {
            choice("He ___ swim.", "can", "cans", "Он умеет плавать.")
            choice("They ___ enter.", "can't", "don't can", "Они не могут войти.")
            choice("___ she draw?", "Can", "Does", "Она умеет рисовать?")
            choice("Can you swim?", "Yes, I can.", "Yes, I do.", "Да, я умею плавать.", context = "Ответьте «да».")
            choice("We like ___.", "running", "runing", "Нам нравится бегать.")
            choice("I love ___ tea.", "making", "makeing", "Я обожаю заваривать чай.")
        })
    return listOf(habits, routines, questions, abilities)
}

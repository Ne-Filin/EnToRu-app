package app.entoru.driveprototype

internal fun grammarBlocks9To12(): List<GrammarBlock> {
    val now = block(9, "Действия сейчас", "Present Continuous и сравнение времён",
        lesson("b9-positive", "Действия прямо сейчас", "am / is / are + -ing",
            "Present Continuous показывает, что действие идёт сейчас. Поставьте форму be, затем глагол с -ing.\n\nI → am\nHe, she, it → is\nYou, we, they → are\n\nОбратите внимание на написание: make → making, run → running.",
            "I am reading now." to "Я сейчас читаю.", "They are running." to "Они сейчас бегут.") {
            choice("I ___ drawing.", "am", "is", "Я сейчас рисую.", context = "Сейчас.")
            choice("She ___ reading.", "is", "are", "Она сейчас читает.", context = "Сейчас.")
            choice("They ___ running.", "are", "is", "Они сейчас бегут.", context = "Сейчас.")
            choice("He is ___ tea now.", "making", "makeing", "Он сейчас заваривает чай.")
            choice("The dog is ___ now.", "running", "runing", "Собака сейчас бежит.")
            order("We are watching birds.", "Мы сейчас наблюдаем за птицами.")
        },
        lesson("b9-questions", "Вопросы и отрицания", "be + not, вопрос с be",
            "Утверждение: She is reading. — Она читает.\nОтрицание: She isn't reading. — Она не читает.\nВопрос: Is she reading? — Она читает?\n\nВ кратком ответе повторяем форму be: Yes, she is.",
            "He isn't sleeping." to "Он не спит.", "Are they running?" to "Они бегут?") {
            choice("He ___ sleeping now.", "isn't", "doesn't", "Он сейчас не спит.")
            choice("We ___ waiting now.", "aren't", "don't", "Мы сейчас не ждём.")
            choice("___ she reading now?", "Is", "Does", "Она сейчас читает?")
            order("Are they running?", "Они сейчас бегут?")
            choice("Is he sleeping?", "Yes, he is.", "Yes, he does.", "Да, он спит.", context = "Ответьте «да».")
            choice("Are you waiting?", "No, I'm not.", "No, I don't.", "Нет, я не жду.", context = "Ответьте «нет».")
        },
        lesson("b9-compare", "Обычно или сейчас", "Present Simple / Present Continuous",
            "Спросите себя, это привычка или действие прямо сейчас.\n\nPresent Simple — привычка или регулярное действие. Подсказки: usually, every morning.\nPresent Continuous — действие прямо сейчас. Подсказки: now, right now.",
            "She walks every morning." to "Она гуляет каждое утро.", "She is walking now." to "Она гуляет сейчас.") {
            choice("She ___ to the lake.", "walks", "is walking", "Она каждое утро ходит к озеру.", context = "Каждое утро.")
            choice("She ___ to the lake.", "is walking", "walks", "Она сейчас идёт к озеру.", context = "Прямо сейчас.")
            choice("We ___ at home.", "cook", "are cooking", "Мы обычно готовим дома.", context = "Обычно.")
            choice("We ___ lunch.", "are cooking", "cook", "Мы сейчас готовим обед.", context = "Сейчас.")
            choice("___ they visit their aunt?", "Do", "Are", "Они навещают тётю каждую субботу?", context = "Каждую субботу.")
            choice("___ he washing the dishes?", "Is", "Does", "Он сейчас моет посуду?", context = "Сейчас.")
        },
        lesson("b9-review", "Повторить блок", "Сейчас и обычно",
            "Используйте be + -ing для действия сейчас, обычную форму глагола — для регулярного действия.",
            "He reads daily." to "Он читает каждый день.", "He is reading now." to "Он сейчас читает.") {
            choice("We ___ watching birds now.", "are", "is", "Мы сейчас наблюдаем за птицами.")
            choice("She is ___ now.", "running", "runing", "Она сейчас бежит.")
            choice("They ___ sleeping now.", "aren't", "don't", "Они сейчас не спят.")
            choice("___ she cooking now?", "Is", "Does", "Она сейчас готовит?")
            choice("He ___ at home.", "works", "is working", "Он обычно работает дома.", context = "Обычно.")
            choice("He ___ at home.", "is working", "works", "Он сейчас работает дома.", context = "Сейчас.")
        })
    val places = block(10, "Места и прошлое", "there is / are, some / any, was / were",
        lesson("b10-there", "Что находится рядом", "there is / there are",
            "Чтобы сказать, что где-то что-то есть, начните с there. Затем посмотрите на количество предметов.\n\nОдин: There is a lamp.\nНесколько: There are two lamps.\n\nВ вопросе is или are ставим перед there: Is there …? / Are there …?",
            "There is a lamp." to "Здесь есть лампа.", "Are there two chairs?" to "Здесь есть два стула?") {
            choice("There ___ a lamp by the sofa.", "is", "are", "Рядом с диваном есть лампа.")
            choice("There ___ three shelves.", "are", "is", "Есть три полки.")
            choice("___ there a mirror?", "Is", "Are", "Есть зеркало?")
            choice("___ there two chairs?", "Are", "Is", "Есть два стула?")
            order("There is a mirror.", "Есть зеркало.")
            choice("Are there two chairs?", "Yes, there are.", "Yes, there is.", "Да, здесь есть два стула.", context = "Ответьте «да».")
        },
        lesson("b10-some", "Some / any", "Несколько предметов",
            "Здесь говорим о предметах, которые можно посчитать. Выбор слова зависит от типа предложения.\n\nУтверждение → some: There are some chairs.\nОтрицание → any: There aren't any chairs.\nНейтральный вопрос → any: Are there any chairs?",
            "There are some plants." to "Здесь есть растения.", "Are there any chairs?" to "Здесь есть стулья?") {
            choice("There are ___ cushions.", "some", "any", "Есть несколько подушек.", context = "Обычное утверждение.")
            choice("There aren't ___ cushions.", "any", "some", "Подушек нет.", context = "Обычное отрицание.")
            choice("Are there ___ curtains?", "any", "some", "Здесь есть шторы?", context = "Нейтральный вопрос.")
            choice("There are ___ plants by the door.", "some", "any", "У двери есть растения.", context = "Обычное утверждение.")
            order("Are there any chairs?", "Здесь есть стулья?", context = "Нейтральный вопрос.")
            choice("", "There aren't any mirrors.", "There aren't some mirrors.", "Зеркал нет.", context = "Обычное отрицание.")
        },
        lesson("b10-was", "Было или были", "was / were",
            "У be две формы прошедшего времени.\n\nI, he, she, it → was\nYou, we, they → were\n\nДля отрицания добавляем not: wasn't, weren't. В вопросе ставим was или were перед подлежащим: Were you busy?",
            "I was indoors yesterday." to "Вчера я был(а) в помещении.", "Were they outdoors?" to "Они были на улице?") {
            choice("Yesterday I ___ indoors.", "was", "were", "Вчера я был(а) в помещении.")
            choice("Yesterday they ___ outdoors.", "were", "was", "Вчера они были на улице.")
            choice("She ___ ready yesterday.", "wasn't", "weren't", "Вчера она не была готова.")
            choice("___ you busy yesterday?", "Were", "Was", "Ты вчера был(а) занят(а)?")
            order("Where were they yesterday?", "Где они были вчера?")
            choice("Was it cold yesterday?", "No, it wasn't.", "No, it weren't.", "Нет, вчера не было холодно.", context = "Ответьте «нет».")
        },
        lesson("b10-review", "Повторить блок", "Места и прошлое",
            "Для одного предмета используем there is, для нескольких there are. Some и any зависят от типа предложения. В прошлом выбираем was или were.",
            "There are some chairs." to "Здесь есть стулья.", "They were here." to "Они были здесь.") {
            choice("There ___ a chair.", "is", "are", "Здесь есть стул.")
            choice("There ___ two chairs.", "are", "is", "Здесь есть два стула.")
            choice("There are ___ cushions.", "some", "any", "Есть несколько подушек.", context = "Обычное утверждение.")
            choice("Are there ___ plants?", "any", "some", "Здесь есть растения?", context = "Нейтральный вопрос.")
            choice("She ___ here yesterday.", "was", "were", "Вчера она была здесь.")
            choice("They ___ here yesterday.", "were", "was", "Вчера они были здесь.")
        })
    val past = block(11, "Прошедшие действия", "Правильные глаголы, did и первые неправильные",
        lesson("b11-regular", "Правильные глаголы", "Past Simple: -ed",
            "Past Simple описывает завершённое действие в прошлом. У правильных глаголов меняется окончание.\n\nОбычно добавляем -ed: paint → painted.\nПосле e добавляем -d: smile → smiled.\nПосле согласной + y пишем -ied: study → studied.\nВ некоторых коротких глаголах удваиваем последнюю согласную: stop → stopped.",
            "We painted a wall yesterday." to "Вчера мы покрасили стену.", "The bus stopped." to "Автобус остановился.") {
            choice("Yesterday we ___ a wall.", "painted", "paint", "Вчера мы покрасили стену.")
            choice("Yesterday she ___.", "smiled", "smileed", "Вчера она улыбнулась.")
            choice("Last year he ___ French.", "studied", "studyed", "В прошлом году он изучал французский.")
            choice("The bus ___ yesterday.", "stopped", "stoped", "Вчера автобус остановился.")
            choice("They ___ the room yesterday.", "cleaned", "clean", "Вчера они убрали комнату.")
            order("I visited my aunt yesterday.", "Вчера я навестил(а) тётю.")
        },
        lesson("b11-did", "Вопросы и отрицания", "did / didn't",
            "Утверждение: She visited her aunt.\nВопрос: Did she visit her aunt?\nОтрицание: She didn't visit her aunt.\n\nDid и didn't уже указывают на прошлое, поэтому здесь используем visit. Для be выбираем was или were.",
            "Did she visit her aunt?" to "Она навестила тётю?", "He didn't paint." to "Он не красил.") {
            choice("___ she visit her aunt yesterday?", "Did", "Do", "Она вчера навестила тётю?")
            choice("Did they ___ the room?", "clean", "cleaned", "Они убрали комнату?")
            choice("He didn't ___ the wall.", "paint", "painted", "Он не красил стену.")
            order("Did the bus stop?", "Автобус остановился?")
            choice("Did you smile?", "No, I didn't.", "No, I don't.", "Нет, я не улыбнулся / не улыбнулась.", context = "Ответьте «нет».")
            choice("She ___ at home yesterday.", "was", "did be", "Вчера она была дома.")
        },
        lesson("b11-irregular", "Первые неправильные глаголы", "get / go / have / do",
            "У неправильных глаголов нужно запомнить форму прошедшего времени.\n\nGet → got — получить\nGo → went — идти или ехать\nHave → had — иметь\nDo → did — делать\n\nПосле did и didn't ставим начальную форму.",
            "I went outside." to "Я вышел / вышла на улицу.", "Did you go outside?" to "Ты выходил(а) на улицу?") {
            choice("Yesterday I ___ outside.", "went", "goed", "Вчера я вышел / вышла на улицу.")
            choice("We ___ a picnic last Sunday.", "had", "haved", "В прошлое воскресенье у нас был пикник.")
            choice("She ___ a message yesterday.", "got", "getted", "Вчера она получила сообщение.")
            choice("They ___ the exercise yesterday.", "did", "doed", "Вчера они выполнили упражнение.")
            choice("Did you ___ outside?", "go", "went", "Ты выходил(а) на улицу?")
            choice("He didn't ___ a picnic.", "have", "had", "У него не было пикника.")
        },
        lesson("b11-review", "Повторить блок", "Past Simple",
            "Для завершённых действий используйте прошедшую форму. После did и didn't возвращайтесь к начальной форме глагола.",
            "She visited her aunt." to "Она навестила тётю.", "Did she visit her aunt?" to "Она навестила тётю?") {
            choice("Yesterday they ___ the room.", "cleaned", "clean", "Вчера они убрали комнату.")
            choice("The bus ___ yesterday.", "stopped", "stoped", "Вчера автобус остановился.")
            choice("___ you paint yesterday?", "Did", "Do", "Ты вчера красил(а)?")
            choice("They didn't ___ yesterday.", "dance", "danced", "Вчера они не танцевали.")
            choice("Yesterday we ___ outside.", "went", "goed", "Вчера мы вышли на улицу.")
            choice("She ___ a message yesterday.", "got", "getted", "Вчера она получила сообщение.")
        })
    val stories = block(12, "Рассказы о прошлом", "Неправильные глаголы и Past Simple",
        lesson("b12-irregular", "Другие неправильные глаголы", "see / buy / say / write / take / eat",
            "В утверждении о прошлом используйте особую форму глагола.\n\nSee → saw — видеть\nBuy → bought — покупать\nSay → said — сказать\nWrite → wrote — писать\nTake → took — брать\nEat → ate — есть",
            "I saw an owl." to "Я увидел(а) сову.", "She bought a basket." to "Она купила корзину.") {
            choice("Yesterday I ___ an owl.", "saw", "seed", "Вчера я увидел(а) сову.")
            choice("She ___ a basket yesterday.", "bought", "buyed", "Вчера она купила корзину.")
            choice("He ___ a note yesterday.", "wrote", "writed", "Вчера он написал записку.")
            choice("We ___ outdoors yesterday.", "ate", "eated", "Вчера мы ели на улице.")
            choice("They ___ a taxi yesterday.", "took", "taked", "Вчера они взяли такси.")
            match("see — видеть" to "saw", "buy — покупать" to "bought", "say — говорить" to "said")
        },
        lesson("b12-questions", "Вопросы о прошлом", "did и was / were",
            "О действии: What did you buy? — Что ты купил(а)?\nО состоянии: Was the basket heavy? — Корзина была тяжёлой?\n\nВ вопросе о действии вопросительное слово стоит перед did. После did и didn't используем начальную форму. У be свои формы вопроса с was и were.",
            "What did you buy?" to "Что ты купил(а)?", "Was the basket heavy?" to "Корзина была тяжёлой?") {
            choice("What did you ___?", "buy", "bought", "Что ты купил(а)?")
            choice("Where ___ she go yesterday?", "did", "do", "Куда она вчера пошла?")
            choice("He didn't ___ the owl.", "see", "saw", "Он не видел сову.")
            order("What did they eat?", "Что они ели?")
            choice("Did she write a note?", "Yes, she did.", "Yes, she wrote.", "Да, она написала записку.", context = "Выберите краткий ответ «да».")
            choice("___ the basket heavy?", "Was", "Did", "Корзина была тяжёлой?")
        },
        lesson("b12-story", "История о вчерашнем дне", "Смешанные формы прошлого",
            "В рассказе о прошлом сначала опишите обстановку, затем расскажите, что случилось.\n\nОбстановка: It was warm. — Было тепло.\nДействие: We walked to the river. — Мы дошли до реки.\nСобытие: We saw a boat. — Мы увидели лодку.\n\nПосле did или didn't ставим начальную форму глагола.",
            "Yesterday it was warm." to "Вчера было тепло.", "We saw a boat." to "Мы увидели лодку.") {
            choice("Yesterday the weather ___ warm.", "was", "were", "Вчера погода была тёплой.")
            choice("We ___ to the river.", "walked", "walk", "Мы дошли пешком до реки.", context = "Вчера.")
            choice("We ___ a small boat.", "saw", "see", "Мы увидели маленькую лодку.", context = "Вчера.")
            choice("It ___ near us.", "stopped", "stop", "Она остановилась рядом с нами.", context = "Вчера, о лодке.")
            choice("We didn't ___ the boat.", "take", "took", "Мы не сели в лодку.", context = "Вчера.")
            order("Did you enjoy the walk?", "Тебе понравилась прогулка?", context = "Вчера.")
        },
        lesson("b12-review", "Повторить блок", "Формы и вопросы о прошлом",
            "Вчерашние действия выражайте прошедшей формой. После did / didn't используйте начальную форму, а для состояния — was / were.",
            "We saw a bird yesterday." to "Вчера мы увидели птицу.", "Did you see it?" to "Ты видел(а) её?") {
            choice("Yesterday I ___ a bird.", "saw", "seed", "Вчера я увидел(а) птицу.")
            choice("She ___ a book yesterday.", "bought", "buyed", "Вчера она купила книгу.")
            choice("Did they ___ yesterday?", "eat", "ate", "Они вчера ели?")
            choice("He didn't ___ yesterday.", "write", "wrote", "Он вчера не писал.")
            choice("The room ___ warm yesterday.", "was", "were", "Вчера в комнате было тепло.")
            choice("They ___ home yesterday.", "walked", "was walk", "Вчера они дошли домой пешком.")
        })
    return listOf(now, places, past, stories)
}

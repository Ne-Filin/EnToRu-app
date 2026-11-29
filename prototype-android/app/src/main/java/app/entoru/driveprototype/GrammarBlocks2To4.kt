package app.entoru.driveprototype

internal fun grammarBlocks2To4(): List<GrammarBlock> {
    val people = block(2, "Люди и вопросы", "we, they и вопросительные слова",
        lesson("b2-people", "Мы, вы и они", "we / you / they + are",
            "We — мы\nYou — ты или вы\nThey — они\n\nС каждым из этих местоимений используем are.\nwe are → we're\nyou are → you're\nthey are → they're\n\nДля отрицания добавляем not: they aren't или they're not.",
            "We're indoors." to "Мы в помещении.", "They aren't awake." to "Они не проснулись.") {
            choice("We ___ indoors.", "are", "is", "Мы в помещении.")
            choice("They ___ awake.", "are", "am", "Они не спят.")
            match("we are" to "we're", "you are" to "you're", "they are" to "they're",
                context = "we — мы · you — вы · they — они")
            choice("They are awake.", "They aren't awake.", "They isn't awake.", "Они не проснулись.", context = "Они не спят. Выберите отрицание.")
            order("We are indoors.", "Мы в помещении.")
            choice("___ ready.", "You're", "They're", "Вы готовы.", context = "Речь о вас.")
        },
        lesson("b2-questions", "Общие вопросы с be", "Are we / you / they?",
            "Поменяйте местами подлежащее и форму be: They are awake. → Are they awake?\n\nВ кратком ответе повторяем форму be.\nYes, they are. — Да, они не спят.\nNo, they aren't. — Нет, они спят.",
            "Are we late?" to "Мы опоздали?", "Yes, we are." to "Да, мы опоздали.") {
            choice("___ they awake?", "Are", "Is", "Они не спят?")
            order("Are we late?", "Мы опоздали?")
            order("Are you ready?", "Вы готовы?")
            choice("Are they awake?", "Yes, they are.", "Yes, they is.", "Да, они не спят.", context = "Ответьте «да».")
            choice("Are we late?", "No, we aren't.", "No, we isn't.", "Нет, мы не опоздали.", context = "Ответьте «нет».")
            choice("They are awake.", "Are they awake?", "They are awake?", "Они не спят?", context = "Составьте общий вопрос с обратным порядком слов.")
        },
        lesson("b2-wh", "Вопросительные слова", "what / where / who / how old",
            "What — что\nWhere — где\nWho — кто\nHow old — сколько лет\n\nНачните с вопросительного слова, затем поставьте форму be и подлежащее: Where + are + they?",
            "Where are they?" to "Где они?", "How old is your dog?" to "Сколько лет твоей собаке?") {
            choice("___ is the cup? — On the shelf.", "Where", "Who", "Где чашка? На полке.")
            choice("___ is she? — My neighbour.", "Who", "Where", "Кто она? Моя соседка.")
            choice("___ is your dog? — Four.", "How old", "Where", "Сколько лет твоей собаке? Четыре.")
            choice("___ is this? — A lantern.", "What", "Who", "Что это? Фонарь.")
            order("Where are they?", "Где они?")
            match("Where?" to "место", "Who?" to "человек", "How old?" to "возраст")
        },
        lesson("b2-review", "Повторить блок", "Шесть смешанных заданий",
            "Повторите are, порядок слов в вопросах и значения вопросительных слов.",
            "They're here." to "Они здесь.", "Where are you?" to "Где вы?") {
            choice("We ___ here.", "are", "is", "Мы здесь.")
            choice("___ happy.", "They're", "He's", "Они счастливы.")
            choice("___ they at home?", "Are", "Is", "Они дома?")
            choice("Are we ready?", "Yes, we are.", "Yes, we is.", "Да, мы готовы.", context = "Ответьте «да».")
            choice("___ is he? — My brother.", "Who", "Where", "Кто он? Мой брат.")
            choice("___ is the bag? — On the chair.", "Where", "Who", "Где сумка? На стуле.")
        })

    val objects = block(3, "Предметы", "a / an, множественное число, this / those",
        lesson("b3-article", "A / an", "Артикль перед одним предметом",
            "A и an ставим перед названием одного предмета, который можно посчитать, когда говорим о нём в общем или упоминаем впервые. Выбор зависит от первого звука следующего слова.",
            listOf(
                GrammarTheorySection("A перед согласным звуком", "Lamp начинается со звука /l/, а book — со звука /b/. Перед обоими ставим a.", listOf(
                    GrammarExample("a lamp", "лампа"),
                    GrammarExample("a book", "книга")
                )),
                GrammarTheorySection("An перед гласным звуком", "Orange и insect начинаются с гласных звуков. Перед ними ставим an.", listOf(
                    GrammarExample("an orange", "апельсин"),
                    GrammarExample("an insect", "насекомое")
                )),
                GrammarTheorySection("Когда буква и звук различаются", "Произнесите начало слова и прислушайтесь к первому звуку.", listOf(
                    GrammarExample("a university", "университет. Начало /juː/ звучит примерно как «ю». Первый звук /j/ — согласный, похожий на «й»."),
                    GrammarExample("an hour", "час. Буква h не произносится. Слово начинается с гласного /aʊ/, похожего на «ау».")
                ))
            )) {
            choice("___ lamp", "a", "an", "Лампа.", "Первый звук /l/ — согласный. Поэтому a lamp.")
            choice("___ orange", "an", "a", "Апельсин.", "Orange начинается с гласного звука. Поэтому an orange.")
            choice("___ insect", "an", "a", "Насекомое.", "Первый звук /ɪ/ — гласный. Поэтому an insect.")
            choice("___ university", "a", "an", "Университет.", "Начало university произносится /juː/. Первый звук /j/ — согласный, поэтому ставим a.")
            choice("___ hour", "an", "a", "Час.", "Буква h не произносится. Первый звук /aʊ/ — гласный, поэтому ставим an.")
            order("It is a lamp.", "Это лампа.", "Lamp начинается с согласного /l/. Артикль a ставим перед lamp.")
        },
        lesson("b3-plural", "Множественное число", "-s / -es / -ies",
            "Вот как обычно образуется множественное число.\n\nБольшинство слов → добавляем -s: lamp → lamps.\nПосле s, sh, ch, x → добавляем -es: box → boxes.\nСогласная + y → меняем y на -ies: city → cities.\nГласная + y → добавляем -s: toy → toys.",
            "one box → two boxes" to "одна коробка → две коробки", "one toy → two toys" to "одна игрушка → две игрушки") {
            choice("lamp → ___", "lamps", "lampes", "Лампы.")
            choice("box → ___", "boxes", "boxs", "Коробки.")
            choice("brush → ___", "brushes", "brushs", "Щётки.")
            choice("city → ___", "cities", "citys", "Города.")
            choice("toy → ___", "toys", "toies", "Игрушки.")
            choice("two ___", "lamps", "lamp", "Две лампы.")
        },
        lesson("b3-demonstratives", "Указательные слова", "this / that / these / those",
            "Сначала определите, сколько предметов и как далеко они находятся.\n\nThis — один предмет рядом.\nThat — один предмет далеко.\nThese — несколько предметов рядом.\nThose — несколько предметов далеко.\n\nС this и that ставим is, с these и those — are.",
            "This is a cup." to "Эта чашка рядом.", "Those are cups." to "Те чашки далеко.") {
            choice("___ is a lamp.", "This", "These", "Эта лампа.", context = "Одна лампа рядом.")
            choice("___ is a box.", "That", "Those", "Та коробка.", context = "Одна коробка далеко.")
            choice("___ are toys.", "These", "This", "Эти игрушки.", context = "Несколько игрушек рядом.")
            choice("___ are brushes.", "Those", "That", "Те щётки.", context = "Несколько щёток далеко.")
            match("this" to "один рядом", "that" to "один далеко", "these" to "несколько рядом", "those" to "несколько далеко")
            order("Those are boxes.", "Те коробки.", context = "Несколько коробок далеко.")
        },
        lesson("b3-review", "Повторить блок", "Артикли, число, указательные слова",
            "Вспомните звук после a / an, форму множественного числа и расположение предмета.",
            "an apple" to "яблоко", "These are toys." to "Эти игрушки рядом.") {
            choice("___ apple", "an", "a", "Яблоко.")
            choice("___ book", "a", "an", "Книга.")
            choice("one brush → two ___", "brushes", "brushs", "Две щётки.")
            choice("one city → two ___", "cities", "citys", "Два города.")
            choice("___ is my cup.", "This", "These", "Это моя чашка.", context = "Одна чашка рядом.")
            choice("___ are my books.", "Those", "That", "Те книги мои.", context = "Несколько книг далеко.")
        })

    val family = block(4, "Семья и описания", "Принадлежность и прилагательные",
        lesson("b4-possessive", "Чей предмет?", "my / your / his / her / its / our / their",
            "Притяжательное слово зависит от владельца и стоит перед существительным.\n\nMy — мой\nYour — твой или ваш\nHis — его\nHer — её\nIts — его или её, когда речь о предмете или животном\nOur — наш\nTheir — их\n\nIts пишется без апострофа. It's — сокращение от it is.",
            "Her bicycle is blue." to "Её велосипед синий.", "Its name is Bolt." to "Его имя — Болт.") {
            choice("I have a scarf. It is ___ scarf.", "my", "their", "У меня есть шарф. Это мой шарф.")
            choice("She has a bicycle. It is ___ bicycle.", "her", "his", "У неё велосипед. Это её велосипед.")
            choice("He has a hat. It is ___ hat.", "his", "her", "У него шапка. Это его шапка.")
            choice("We have a garden. It is ___ garden.", "our", "their", "У нас сад. Это наш сад.")
            choice("They have a boat. It is ___ boat.", "their", "our", "У них лодка. Это их лодка.")
            choice("___ name is Bolt.", "Its", "It's", "Его имя — Болт.", "Its показывает принадлежность. It's означает it is.", context = "У робота имя Болт.")
        },
        lesson("b4-apostrophe", "Притяжательный апостроф", "sister's / sisters'",
            "Сначала назовите владельца, затем предмет.\n\nОдин владелец: sister → sister's.\nНесколько владельцев, слово уже заканчивается на s: sisters → sisters'.",
            "my sister's bag" to "сумка моей сестры", "my sisters' bag" to "сумка моих сестёр") {
            choice("my ___ backpack", "sister's", "sisters'", "Рюкзак моей сестры.", context = "Одна сестра.")
            choice("my ___ backpack", "sisters'", "sister's", "Рюкзак моих сестёр.", context = "Две сестры.")
            choice("___ garden", "grandmother's", "grandmothers'", "Сад бабушки.", context = "Одна бабушка.")
            choice("the bicycle of my friend", "my friend's bicycle", "my friends bicycle", "Велосипед моего друга.")
            order("my brother's hat", "Шапка моего брата.")
            match("one sister" to "sister's", "two sisters" to "sisters'",
                context = "one sister — одна сестра · two sisters — две сестры")
        },
        lesson("b4-adjectives", "Прилагательные", "Перед предметом и после be",
            "Перед существительным: a quiet street — тихая улица.\nПосле be: The street is quiet. — Улица тихая.\n\nС несколькими предметами форма quiet сохраняется.",
            "a quiet street" to "тихая улица", "The streets are quiet." to "Улицы тихие.") {
            choice("", "a quiet street", "a street quiet", "Тихая улица.")
            choice("The street ___", "is quiet", "quiet is", "Улица тихая.")
            choice("", "old bridges", "olds bridges", "Старые мосты.")
            choice("", "a small garden", "a garden small", "Маленький сад.")
            order("The boat is yellow.", "Лодка жёлтая.")
            choice("", "The bags are heavy.", "The bags are heavies.", "Сумки тяжёлые.")
        },
        lesson("b4-review", "Повторить блок", "Принадлежность и описания",
            "Вспомните владельца, апостроф и положение прилагательного.",
            "our garden" to "наш сад", "The garden is small." to "Сад маленький.") {
            choice("She has a book. It is ___ book.", "her", "his", "У неё книга. Это её книга.")
            choice("We have a cat. It is ___ cat.", "our", "their", "У нас кошка. Это наша кошка.")
            choice("my ___ hat", "brother's", "brothers'", "Шапка моего брата.", context = "Один брат.")
            choice("my ___ hats", "brothers'", "brother's", "Шапки моих братьев.", context = "Два брата.")
            choice("", "a small boat", "a boat small", "Маленькая лодка.")
            choice("The bridges are ___.", "old", "olds", "Мосты старые.")
        })
    return listOf(people, objects, family)
}

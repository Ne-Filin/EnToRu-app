package app.entoru.driveprototype

internal fun situationalPractices(): List<GrammarLesson> = listOf(
    lesson("practice-hotel", "Первые фразы в гостинице", "Практика · после блоков 1–2",
        "Hello — здравствуйте\nI have a reservation — у меня есть бронь\nHere is your key — вот ваш ключ\nThank you — спасибо\nGoodbye — до свидания",
        "I have a reservation." to "У меня есть бронь.", "Here is your key." to "Вот ваш ключ.") {
        choice("", "Hello.", "Goodbye.", "Здравствуйте.", "Hello — приветствие, а goodbye говорят при прощании.", context = "Вы входите в гостиницу. Поздоровайтесь.")
        choice("", "I have a reservation.", "I am a reservation.", "У меня есть бронь.", context = "Сообщите о брони.")
        choice("Here is your key.", "Thank you.", "Goodbye, key.", "Вот ваш ключ. Спасибо.", context = "Сотрудник даёт вам ключ. Ответьте вежливо.")
        order("Here is your key.", "Вот ваш ключ.")
        choice("", "Goodbye.", "Hello.", "До свидания.", context = "Вы уходите. Попрощайтесь.")
        choice("Are you ready?", "Yes, I am.", "Yes, I is.", "Вы готовы? Да.", context = "Ответьте «да».")
    },
    lesson("practice-shopping", "Покупка еды и напитков", "Практика · после блоков 3–4",
        "I'd like …, please — мне, пожалуйста, …\nHow much is it? — сколько это стоит?\nHere you are — вот, пожалуйста\n\nЕсли цена написана цифрами, прочитайте число: £4 — four pounds.",
        "I'd like juice, please." to "Мне сок, пожалуйста.", "How much is it?" to "Сколько это стоит?") {
        choice("", "I'd like juice, please.", "I'm juice, please.", "Мне сок, пожалуйста.")
        choice("", "How much is it?", "How many is it?", "Сколько это стоит?")
        choice("", "four pounds (£4)", "forty pounds (£40)", "Четыре фунта (£4).", "Four — четыре, forty — сорок.", context = "Цена £4.")
        order("I'd like a sandwich, please.", "Мне сэндвич, пожалуйста.")
        choice("Here you are.", "Thank you.", "Here you are?", "Пожалуйста, вот. Спасибо.", context = "Продавец передаёт покупку.")
        choice("", "twelve pounds (£12)", "twenty pounds (£20)", "Двенадцать фунтов (£12).", "Twelve — двенадцать, twenty — двадцать.", context = "Цена £12.")
    },
    lesson("practice-time", "Время и самочувствие", "Практика · после блоков 5–6",
        "O'clock — ровный час, например 09:00\nHalf past — 30 минут после названного часа\nQuarter past — 15 минут после названного часа\nQuarter to — 15 минут до названного часа",
        "half past nine — 09:30" to "половина десятого", "quarter to ten — 09:45" to "без четверти десять") {
        choice("", "nine o'clock", "nine thirty", "Девять часов ровно.", context = "09:00")
        choice("", "half past nine", "half past ten", "Половина десятого.", context = "09:30")
        choice("", "quarter past nine", "quarter to nine", "Четверть десятого.", context = "09:15")
        choice("", "quarter to ten", "quarter past ten", "Без четверти десять.", context = "09:45")
        choice("", "I'm thirsty.", "I'm hungry.", "Я хочу пить.", "Thirsty — испытывать жажду, hungry — быть голодным.")
        order("What time is it?", "Который час?")
    },
    lesson("practice-date-phone", "Даты и телефон", "Практика · после блоков 7–8",
        "Названия месяцев пишем с заглавной буквы. Для числа используем порядковую форму.\n\nFirst — первый\nSecond — второй\nThird — третий\nFourth — четвёртый\n\nThis is … — это …\nCan I speak to …? — могу я поговорить с …?",
        "the third of April" to "третье апреля", "This is your neighbour." to "Это ваш сосед.") {
        choice("", "the third of April", "the thirteenth of April", "Третье апреля.", "Third — третий, thirteenth — тринадцатый.", context = "3 апреля.")
        choice("", "the second of June", "the third of June", "Второе июня.", context = "2 июня.")
        choice("", "the first of May", "the fourth of May", "Первое мая.", context = "1 мая.")
        order("Can I speak to the manager?", "Могу я поговорить с управляющим?")
        choice("", "This is your neighbour.", "These are your neighbour.", "Это ваш сосед.", context = "Вы представляете одного человека по телефону.")
        match("first" to "первый", "second" to "второй", "third" to "третий", "fourth" to "четвёртый")
    },
    lesson("practice-invite", "Приглашения и предложения", "Практика · после блоков 9–10",
        "Предложение: Would you like + предмет?\nYes, please. — Да, пожалуйста.\nNo, thanks. — Нет, спасибо.\n\nПриглашение: Would you like to + глагол?\nYes, I'd love to. — Да, с удовольствием.\nSorry, I can't. — Извини, я не могу.",
        "Would you like some water?" to "Хочешь воды?", "Would you like to walk?" to "Не хочешь прогуляться?") {
        choice("", "Would you like some water?", "Would you like to water?", "Хочешь воды?", context = "Предложите воду.")
        choice("", "Would you like to walk?", "Would you like a walk to?", "Не хочешь прогуляться?", context = "Пригласите на прогулку.")
        choice("Would you like some water?", "Yes, please.", "Yes, I am.", "Хочешь воды? Да, пожалуйста.", context = "Примите предложение.")
        choice("Would you like some water?", "No, thanks.", "No, I can't to.", "Хочешь воды? Нет, спасибо.", context = "Вежливо откажитесь.")
        choice("Would you like to walk?", "Yes, I'd love to.", "Yes, I love.", "Не хочешь прогуляться? Да, с удовольствием.", context = "Примите приглашение.")
        order("Would you like to walk?", "Не хочешь прогуляться?")
    },
    lesson("practice-directions", "Предлоги места и дорога", "Практика · после блоков 11–12",
        "In — внутри\nOn — на поверхности\nUnder — под\n\nTurn left — поверните налево\nTurn right — поверните направо\nGo straight on — идите прямо",
        "The key is in the box." to "Ключ внутри коробки.", "Turn right." to "Поверните направо.") {
        choice("The key is ___ the box.", "in", "under", "Ключ внутри коробки.")
        choice("The cup is ___ the table.", "on", "in", "Чашка на столе.")
        choice("The ball is ___ the chair.", "under", "on", "Мяч под стулом.")
        choice("", "Turn left.", "Turn right.", "Поверните налево.")
        choice("", "Go straight on.", "Turn left.", "Идите прямо.")
        order("Turn right.", "Поверните направо.")
    }
)

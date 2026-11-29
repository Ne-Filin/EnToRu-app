package app.entoru.driveprototype

internal fun elementaryPractices() = listOf(
    elementaryLesson(
        "episode-1", "Регистрация в гостинице", "Практика · Гостиница",
        "Вы приезжаете в гостиницу, где номер уже забронирован. Потренируйтесь назвать цель визита, попросить ключ и понять вопрос сотрудника.",
        listOf(
            theorySection("У стойки регистрации",
                "I have a reservation сообщает о брони. Вопрос о фамилии по буквам не требует произносить реальные данные. В примерах достаточно понять запрос.",
                "I have a reservation." to "У меня есть бронь.",
                "Can you spell your surname?" to "Можете произнести фамилию по буквам?",
                "Can I have my key, please?" to "Можно мой ключ, пожалуйста?"),
            theorySection("Номера и этажи",
                "Single room — номер на одного, double room — номер на двоих. В британской нумерации ground floor находится на уровне земли, first floor — этаж над ним.",
                "single room" to "номер на одного",
                "double room" to "номер на двоих",
                "ground floor" to "этаж на уровне земли",
                "first floor" to "этаж над уровнем земли в британской нумерации"),
            theorySection("Приветствия",
                "Good morning, good afternoon и good evening подходят для приветствия в разное время дня. Goodnight обычно говорят перед сном или при прощании поздним вечером.",
                "Good evening." to "Добрый вечер.",
                "Goodnight." to "Спокойной ночи.")
        ),
        vocabulary = lessonWords("episode-1", "Гостиница",
            "reception" to "стойка регистрации", "reservation" to "бронирование", "key" to "ключ",
            "passport" to "паспорт", "room" to "номер")
    ) {
        choice("", "I have a reservation", "I am a reservation",
            "Скажите, что номер забронирован.", "Have a reservation означает, что у вас есть бронь.", context = "У меня есть бронь")
        choice("", "Can I have my key, please?", "Can I am my key?",
            "Можно мой ключ, пожалуйста?", "Can I have …, please? выражает вежливую просьбу о предмете.", context = "Ключ, пожалуйста")
        choice("", "single room", "double room",
            "Номер для одного гостя.", "Single относится к одному гостю, double — к двум.", context = "Номер на одного")
        choice("", "ground floor", "first floor",
            "Назовите этаж, на который входишь с улицы в британской нумерации.", "Ground floor находится на уровне земли. First floor — этаж выше.", context = "Этаж на уровне земли в британском варианте")
        choice("", "Can you spell your surname?", "Can you eat your surname?",
            "Как сотрудник уточнит написание фамилии?", "Spell означает «произнести по буквам». Surname — фамилия.", context = "Сотрудник просит фамилию по буквам.")
        order("Here is your passport.",
            "Вот ваш паспорт.", "В конструкции Here is … после is называют передаваемый предмет.")
    },
    elementaryLesson(
        "episode-2", "Кафе и время", "Практика · Кафе и время",
        "Закажите напиток, уточните цену и назовите время встречи.",
        listOf(
            theorySection("Заказ и оплата",
                "I'd like …, please — вежливый способ заказать. To take away значит «с собой», to have here — «здесь».",
                "I'd like a tea, please." to "Мне, пожалуйста, чай.",
                "I'd like it to take away." to "Мне с собой, пожалуйста.",
                "How much is it?" to "Сколько это стоит?"),
            theorySection("Как назвать время",
                "Quarter past относится к текущему часу. Quarter to отсчитывает 15 минут до следующего часа. Half past — полчаса после наступившего часа.",
                "08:15 — quarter past eight / eight fifteen" to "восемь пятнадцать",
                "08:30 — half past eight" to "восемь тридцать",
                "08:45 — quarter to nine / eight forty-five" to "без пятнадцати девять")
        ),
        vocabulary = lessonWords("episode-2", "Кафе",
            "tea" to "чай", "milk" to "молоко", "coffee" to "кофе",
            "sandwich" to "сэндвич", "receipt" to "чек")
    ) {
        choice("", "I'd like a tea, please", "I like a tea tomorrow",
            "Закажите чашку чая.", "В заказе вежливо звучит I'd like a tea, please.", context = "Чай, пожалуйста")
        choice("", "to take away", "to have here",
            "Попросите упаковать заказ.", "To take away означает «с собой». To have here означает, что останетесь в кафе.", context = "С собой")
        choice("", "How much is it?", "What time is it?",
            "Спросите цену.", "How much is it? относится к цене. What time is it? — ко времени.", context = "Сколько стоит?")
        choice("08:15", "quarter past eight", "quarter to eight",
            "Восемь пятнадцать.", "Это 15 минут после восьми: quarter past eight.")
        choice("08:45", "quarter to nine", "quarter past nine",
            "Без пятнадцати девять.", "До девяти остаётся 15 минут: quarter to nine.")
        order("Can I have a receipt?",
            "Можно чек?", "Can I have начинает просьбу, затем называем нужный предмет: a receipt.")
    },
    elementaryLesson(
        "episode-3", "Покупка одежды", "Практика · Покупка одежды",
        "В магазине одежду можно попросить нужного размера, примерить и уточнить цену.",
        listOf(
            theorySection("Размер и примерочная",
                "Спросите What size is it? или скажите I need a medium. Changing room — примерочная.",
                "What size is it?" to "Какой это размер?",
                "I need a medium." to "Мне нужен средний размер.",
                "Where can I try it on?" to "Где я могу это примерить?"),
            theorySection("It или them",
                "Для одной куртки подойдёт it. Для shoes или trousers берём them, потому что английские слова здесь во множественном числе.",
                "Can I try it on?" to "Можно это примерить?",
                "Can I try them on?" to "Можно их примерить?"),
            theorySection("Цена и извинение",
                "£6.50 можно прочитать six pounds fifty, а 50p — fifty pence. На I'm sorry в подходящей ситуации отвечают That's OK или Don't worry.",
                "six pounds fifty" to "шесть фунтов пятьдесят пенсов",
                "I'm sorry. — That's OK." to "Извините. — Всё в порядке.")
        ),
        vocabulary = lessonWords("episode-3", "Одежда",
            "jacket" to "куртка", "shirt" to "рубашка", "skirt" to "юбка",
            "shoes" to "обувь", "trousers" to "брюки", "sweater" to "свитер")
    ) {
        choice("", "What size is it?", "What time is it?",
            "Спросите о размере.", "Size — размер. Time — время.", context = "Какой размер?")
        choice("", "medium", "small",
            "Как назвать средний размер?", "Medium означает «средний», small — «маленький».", context = "Средний размер")
        choice("Can I try ___ on?", "it", "them",
            "Можно примерить эту куртку?", "Куртка одна, поэтому после try используем it.", context = "Примерить одну куртку")
        choice("Can I try ___ on?", "them", "it",
            "Можно примерить эти туфли?", "Shoes — множественное число. После try ставим them.", context = "Примерить пару туфель")
        choice("£6.50", "six pounds fifty", "sixty pounds five",
            "Шесть фунтов пятьдесят пенсов.", "Six pounds — 6 фунтов. Fifty передаёт 50 пенсов.")
        choice("I'm sorry.", "That's OK", "What size is it?",
            "Дайте вежливый ответ на «Извините».", "That's OK уместно как ответ на извинение.")
    },
    elementaryLesson(
        "episode-4", "Как пройти", "Практика · Как пройти",
        "Задайте вежливый вопрос о дороге и разберите несколько указаний.",
        listOf(
            theorySection("Как начать разговор",
                "Excuse me привлекает внимание. Could you делает просьбу вежливой. Если вы не расслышали, можно попросить повторить.",
                "Excuse me. Where is the library?" to "Извините, где библиотека?",
                "Could you tell me the way?" to "Не могли бы вы подсказать дорогу?",
                "Could you repeat that, please?" to "Повторите, пожалуйста."),
            theorySection("Как понять указания",
                "Go straight on — идите прямо\nTurn left / right — поверните налево / направо\nGo past — пройдите мимо\nAt the traffic lights — у светофора",
                "Go past the church." to "Пройдите мимо церкви.",
                "Turn left at the corner." to "Поверните налево на углу.")
        ),
        vocabulary = lessonWords("episode-4", "Город",
            "bridge" to "мост", "library" to "библиотека", "street" to "улица",
            "corner" to "угол", "church" to "церковь")
    ) {
        choice("", "Where is the library?", "Who is the library?",
            "Спросите о местоположении библиотеки.", "Where спрашивает о месте. Who спрашивает о человеке.", context = "Где библиотека?")
        choice("", "turn right", "turn left",
            "Укажите поворот направо.", "Right здесь значит «направо», left — «налево».", context = "Направо")
        choice("", "go straight on", "go past",
            "Укажите идти прямо.", "Go straight on — продолжать движение прямо.", context = "Прямо")
        choice("", "go past the church", "go into the church",
            "Укажите движение мимо церкви.", "Go past означает пройти мимо. Go into означает войти внутрь.", context = "Пройти мимо церкви")
        choice("", "Could you repeat that, please?", "Could you close that, please?",
            "Попросите сказать ещё раз.", "Repeat — повторить. Could you …, please? — вежливая просьба.", context = "Повторите, пожалуйста")
        order("Turn left at the corner.",
            "Поверните налево на углу.", "Сначала инструкция Turn left, затем место at the corner.")
    },
    elementaryLesson(
        "episode-5", "Заказ в ресторане", "Практика · Ресторан",
        "Найдите нужную часть меню, сформулируйте заказ и попросите счёт. Для уточнения состава можно задать отдельный вопрос.",
        listOf(
            theorySection("Меню и заказ",
                "Starter — закуска, main course — основное блюдо, dessert — десерт. I'd like … подходит для заказа.",
                "I'd like soup, please." to "Мне, пожалуйста, суп.",
                "still water" to "негазированная вода",
                "sparkling water" to "газированная вода"),
            theorySection("Состав и счёт",
                "Does this contain …? спрашивает о составе. Ответ зависит от конкретного блюда. Could I have …, please? подходит для вежливой просьбы о счёте.",
                "Does this contain nuts?" to "В этом есть орехи?",
                "Could I have the bill, please?" to "Можно счёт, пожалуйста?")
        ),
        vocabulary = lessonWords("episode-5", "Меню",
            "menu" to "меню", "starter" to "закуска", "dessert" to "десерт",
            "water" to "вода", "bill" to "счёт")
    ) {
        choice("", "dessert", "starter",
            "Как называется десерт в меню?", "Dessert — десерт. Starter — закуска.", context = "Десерт")
        choice("", "still water", "sparkling water",
            "Выберите воду без газа.", "Still water — негазированная вода. Sparkling water — газированная.", context = "Негазированная вода")
        choice("", "I'd like soup, please", "I am soup, please",
            "Закажите суп.", "В заказе используем I'd like и название блюда soup.", context = "Мне, пожалуйста, суп")
        choice("", "Could I have the bill, please?", "Could I have the floor, please?",
            "Попросите счёт.", "В ресторане bill означает «счёт».", context = "Можно счёт?")
        choice("", "Does this contain nuts?", "Does this contain a waiter?",
            "Задайте вопрос об орехах в составе.", "Contain значит «содержать». Nuts — орехи.", context = "В блюде есть орехи?")
        order("A table for two, please.",
            "Столик на двоих, пожалуйста.", "Table for two — столик на двоих. Please в конце отделяем запятой.")
    },
    elementaryLesson(
        "episode-6", "Транспорт и аэропорт", "Практика · Транспорт",
        "Попросите вызвать такси, купите билет и разберитесь в обозначениях на вокзале и в аэропорту.",
        listOf(
            theorySection("Такси и билеты",
                "A ticket to … называют билет до места назначения. В британском английском single ticket — билет в одну сторону, return ticket — туда и обратно.",
                "Could you call me a taxi?" to "Не могли бы вы вызвать мне такси?",
                "A ticket to the airport, please." to "Билет до аэропорта, пожалуйста.",
                "Can I pay by card?" to "Можно оплатить картой?"),
            theorySection("Вокзал и аэропорт",
                "Platform — железнодорожная платформа. Gate — выход на посадку в аэропорту. Departure — отправление.",
                "The train leaves from platform two." to "Поезд отправляется со второй платформы.",
                "departure gate" to "выход на посадку")
        ),
        vocabulary = lessonWords("episode-6", "Транспорт",
            "train" to "поезд", "bus" to "автобус", "taxi" to "такси",
            "ticket" to "билет", "platform" to "платформа", "airport" to "аэропорт")
    ) {
        choice("", "Could you call me a taxi?", "Could you eat a taxi?",
            "Попросите вызвать такси.", "Call me a taxi означает «вызвать мне такси». Could you делает просьбу вежливой.", context = "Вызовите такси")
        choice("", "single ticket", "return ticket",
            "Вам нужно только до места назначения.", "Single ticket покрывает поездку в одну сторону.", context = "Билет в одну сторону")
        choice("", "return ticket", "single ticket",
            "Вам нужен билет на дорогу туда и обратно.", "Return ticket покрывает обе поездки.", context = "Билет туда и обратно")
        choice("", "platform", "gate",
            "Где ждут поезд на вокзале?", "На вокзале это platform. В аэропорту к самолёту идут через gate.", context = "Железнодорожная платформа")
        choice("", "Can I pay by card?", "Can I pay by train?",
            "Уточните способ оплаты.", "By card означает «картой».", context = "Можно оплатить картой?")
        order("A ticket to the airport, please.",
            "Билет до аэропорта, пожалуйста.", "Пункт назначения добавляют после to. Please отделяем запятой.")
    }
)

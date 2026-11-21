# Источники книг

В Android-приложение включены два полных оригинальных текстовых файла из Project Gutenberg, полученных через зеркало GITenberg. Файлы в `prototype-android/app/src/main/assets/books/` сохранены без изменений, вместе с уведомлениями, сведениями об оцифровке и полным текстом лицензии. Исходный файл каждой книги можно открыть в приложении через «Источник и условия» → «Текст и лицензия».

- **The Tale of Peter Rabbit**, Beatrix Potter (1902), [Project Gutenberg № 14838](https://www.gutenberg.org/ebooks/14838), [исходный файл зеркала](https://github.com/GITenberg/The-Tale-of-Peter-Rabbit_14838/blob/master/14838.txt). Текст подготовили Robert Cicconetti, Ronald Holder и PG Online Distributed Proofreading Team.
- **The Gift of the Magi**, O. Henry (1905), [Project Gutenberg № 7256](https://www.gutenberg.org/ebooks/7256), [исходный файл зеркала](https://github.com/GITenberg/The-Gift-of-the-Magi_7256/blob/master/7256.txt). Текст подготовила Susan Ritchie; HTML-версию — Jose Menendez.

Для чтения приложение показывает основной текст: скрывает технические заголовок и лицензию, заменяет переносы строк внутри абзацев и убирает пометки `[Illustration]`. Полные оригиналы при этом не изменяются. Уровни B1–B2 и B2–C1 — приблизительные оценки, а не официальные уровни CEFR; тексты не адаптированы. Обложки нарисованы в коде приложения и не являются обложками из источника.

Позиция чтения хранится на устройстве в `entoru_reading` и сейчас не синхронизируется с Google Диском.

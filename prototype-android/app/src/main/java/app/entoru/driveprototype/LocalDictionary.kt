package app.entoru.driveprototype

import org.json.JSONObject

data class DictionarySuggestion(val form: String, val translation: String)

object LocalDictionary {
    private val irregular = mapOf(
        "am" to "be", "is" to "be", "are" to "be", "was" to "be", "were" to "be", "been" to "be", "being" to "be",
        "went" to "go", "gone" to "go", "did" to "do", "done" to "do", "had" to "have", "has" to "have",
        "said" to "say", "saw" to "see", "seen" to "see", "made" to "make", "took" to "take", "taken" to "take",
        "came" to "come", "got" to "get", "given" to "give", "gave" to "give", "knew" to "know", "known" to "know",
        "thought" to "think", "found" to "find", "told" to "tell", "became" to "become", "began" to "begin", "begun" to "begin",
        "brought" to "bring", "bought" to "buy", "wrote" to "write", "written" to "write", "ran" to "run", "ate" to "eat",
        "eaten" to "eat", "drank" to "drink", "drunk" to "drink", "children" to "child", "men" to "man", "women" to "woman",
        "people" to "person", "mice" to "mouse", "feet" to "foot", "teeth" to "tooth"
    )

    fun forms(word: String): List<String> {
        val result = linkedSetOf(word)
        irregular[word]?.let(result::add)
        if (word.endsWith("ies") && word.length > 3) result.add(word.dropLast(3) + "y")
        for (ending in listOf("ing", "ed")) if (word.endsWith(ending) && word.length > ending.length + 1) {
            val stem = word.dropLast(ending.length)
            result.add(stem); result.add(stem + "e")
            if (stem.length > 1 && stem.last() == stem[stem.length - 2]) result.add(stem.dropLast(1))
        }
        if (word.endsWith("es") && word.length > 3) result.add(word.dropLast(2))
        if (word.endsWith("s") && word.length > 2) result.add(word.dropLast(1))
        return result.toList()
    }

    fun lookup(dictionary: JSONObject, word: String): List<DictionarySuggestion> = buildList {
        for (form in forms(word)) {
            val translations = dictionary.optJSONArray(form) ?: continue
            for (i in 0 until translations.length()) {
                val translation = translations.optString(i).trim()
                if (translation.isNotEmpty()) add(DictionarySuggestion(form, translation))
            }
        }
    }
}

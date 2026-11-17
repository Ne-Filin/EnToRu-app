package app.entoru.driveprototype

data class PendingWordConflict(val word: String, val local: String, val remote: RevisionResolver.State) : Exception()
data class PendingWordResolution(val word: String, val local: String, val remoteHead: String, val remoteTranslation: String?, val chooseLocal: Boolean)
enum class PendingWordActionType { CREATE, UPDATE, ACCEPT }
data class PendingWordAction(val word: String, val translation: String?, val type: PendingWordActionType, val parent: String? = null)

object PendingWordPlanner {
    fun plan(pending: Map<String, String>, remote: Map<String, RevisionResolver.State>, resolution: PendingWordResolution?): List<PendingWordAction> {
        if (resolution != null) {
            val current = remote[resolution.word]
            if (pending[resolution.word] != resolution.local || current == null || current.head != resolution.remoteHead || current.translation != resolution.remoteTranslation) throw IllegalStateException("Варианты слова изменились. Обновите список и выберите снова.")
        }
        val actions = mutableListOf<PendingWordAction>()
        for ((word, value) in pending.toSortedMap()) {
            if (!word.matches(Regex("[a-z]{1,100}")) || value.isBlank() || value.length > 200) throw IllegalStateException("Некорректная локальная запись; словарь сохранён.")
            val state = remote[word]
            if (state != null && state.translation != null && state.translation != value &&
                (resolution == null || resolution.word != word || resolution.local != value || resolution.remoteHead != state.head || resolution.remoteTranslation != state.translation)) {
                throw PendingWordConflict(word, value, state)
            }
            when {
                state == null -> actions.add(PendingWordAction(word, value, PendingWordActionType.CREATE))
                state.translation == null || (state.translation != value && resolution?.word == word && resolution.chooseLocal) -> actions.add(PendingWordAction(word, value, PendingWordActionType.UPDATE, state.head))
                else -> actions.add(PendingWordAction(word, state.translation, PendingWordActionType.ACCEPT))
            }
        }
        return actions
    }
}

package app.entoru.driveprototype

import java.util.Locale
import kotlin.random.Random

data class StudyWord(val word: String, val translation: String)

/** State and answer rules for one local study session. */
class StudySession(val words: List<StudyWord>, val seed: Long = System.nanoTime()) {
    companion object { const val BATCH_SIZE = 5; const val FINISHED = 5 }
    var phase = 0
        private set
    var index = 0
        private set
    val matchedWords = mutableSetOf<Int>()
    val matchedTranslations = mutableSetOf<Int>()

    init {
        require(words.isNotEmpty() && words.map { it.word }.distinct().size == words.size)
        require(words.all { it.word.matches(Regex("[a-z]{1,100}")) && it.translation.isNotBlank() })
    }
    val current: StudyWord get() = words[index]
    fun batch(): List<Int> = (index until minOf(index + BATCH_SIZE, words.size)).toList()
    fun translationOrder(): List<Int> = batch().shuffled(Random(seed xor index.toLong()))
    fun choices(): List<Int> {
        val others = words.indices.filter { it != index }.shuffled(Random(seed xor (index.toLong() shl 8)))
        return (listOf(index) + others.take(3)).shuffled(Random(seed xor index.toLong() xor 0x4e71L))
    }
    fun pair(wordIndex: Int, translationIndex: Int): Boolean {
        check(phase == 1)
        if (wordIndex !in batch() || translationIndex !in batch() || wordIndex in matchedWords || translationIndex in matchedTranslations) return false
        if (words[wordIndex].translation.trim().equals(words[translationIndex].translation.trim(), ignoreCase = true).not()) return false
        matchedWords.add(wordIndex); matchedTranslations.add(translationIndex)
        if (matchedWords.size == batch().size) {
            index += batch().size
            matchedWords.clear(); matchedTranslations.clear()
            if (index == words.size) { phase++; index = 0 }
        }
        return true
    }
    fun correctChoice(choice: Int): Boolean = phase == 2 && choice in words.indices && current.translation.trim().equals(words[choice].translation.trim(), ignoreCase = true)
    fun correctTyped(answer: String): Boolean = phase == 4 && answer.trim().lowercase(Locale.ROOT) == current.word
    fun advance() {
        check(phase in listOf(0, 2, 3, 4))
        index++
        if (index == words.size) { phase++; index = 0 }
    }
    fun restore(savedPhase: Int, savedIndex: Int, wordsDone: IntArray, translationsDone: IntArray) {
        require(savedPhase in 0..FINISHED && (if (savedPhase == FINISHED) savedIndex == 0 else savedIndex in words.indices))
        phase = savedPhase; index = savedIndex
        if (phase == 1) {
            val range = batch().toSet()
            require(index % BATCH_SIZE == 0 && wordsDone.size == translationsDone.size && wordsDone.toSet().size == wordsDone.size && translationsDone.toSet().size == translationsDone.size && wordsDone.size < range.size && wordsDone.all { it in range } && translationsDone.all { it in range })
            val a = wordsDone.map { words[it].translation.trim().lowercase(Locale.ROOT) }.sorted()
            val b = translationsDone.map { words[it].translation.trim().lowercase(Locale.ROOT) }.sorted()
            require(a == b)
            matchedWords.addAll(wordsDone.toList()); matchedTranslations.addAll(translationsDone.toList())
        } else require(wordsDone.isEmpty() && translationsDone.isEmpty())
    }
}

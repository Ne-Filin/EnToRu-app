package app.entoru.driveprototype

import java.util.Locale
import kotlin.random.Random

data class StudyWord(val word: String, val translation: String)

/** State and answer rules for one local study session. */
class StudySession(
    val words: List<StudyWord>,
    val seed: Long = System.nanoTime(),
    val exercisePhase: Int? = null,
    val choiceWords: List<StudyWord> = words
) {
    companion object { const val BATCH_SIZE = 5; const val FINISHED = 5 }
    var phase = exercisePhase ?: 0
        private set
    var index = 0
        private set
    val matchedWords = mutableSetOf<Int>()
    val matchedTranslations = mutableSetOf<Int>()
    private val stageOrder = words.indices.toMutableList()
    private val skipPairs = exercisePhase == null && words.size < BATCH_SIZE

    init {
        require(words.isNotEmpty() && words.map { it.word }.distinct().size == words.size)
        require(words.all { it.word.matches(Regex("[a-z]{1,100}")) && it.translation.isNotBlank() })
        require(exercisePhase == null || exercisePhase in 1..4)
        require(choiceWords.map { it.word }.distinct().size == choiceWords.size && words.all { it in choiceWords })
    }
    val stageSize: Int get() = if (phase == 3 || phase == 4) stageOrder.size else words.size
    val current: StudyWord get() = words[if (phase == 3 || phase == 4) stageOrder[index] else index]
    fun savedStageOrder(): IntArray = stageOrder.toIntArray()
    fun batch(): List<Int> = (index until minOf(index + BATCH_SIZE, words.size)).toList()
    fun translationOrder(): List<Int> = batch().shuffled(Random(seed xor index.toLong()))
    fun choices(): List<Int> {
        val correct = choiceWords.indexOf(current)
        val others = choiceWords.indices.filter { it != correct }.shuffled(Random(seed xor (index.toLong() shl 8)))
        return (listOf(correct) + others.take(4)).shuffled(Random(seed xor index.toLong() xor 0x4e71L))
    }
    fun canPair(wordIndex: Int, translationIndex: Int): Boolean {
        check(phase == 1)
        if (wordIndex !in batch() || translationIndex !in batch() || wordIndex in matchedWords || translationIndex in matchedTranslations) return false
        return words[wordIndex].translation.trim().equals(words[translationIndex].translation.trim(), ignoreCase = true)
    }
    fun pair(wordIndex: Int, translationIndex: Int): Boolean {
        if (!canPair(wordIndex, translationIndex)) return false
        matchedWords.add(wordIndex); matchedTranslations.add(translationIndex)
        if (matchedWords.size == batch().size) {
            index += batch().size
            matchedWords.clear(); matchedTranslations.clear()
            if (index == words.size) finishPhase()
        }
        return true
    }
    fun correctChoice(choice: Int): Boolean = phase == 2 && choice in choiceWords.indices && current.translation.trim().equals(choiceWords[choice].translation.trim(), ignoreCase = true)
    fun correctTyped(answer: String): Boolean = phase == 4 && answer.trim().lowercase(Locale.ROOT) == current.word
    fun advance(repeatCurrent: Boolean = false) {
        check(phase in listOf(0, 2, 3, 4))
        require(!repeatCurrent || phase == 3 || phase == 4)
        if (repeatCurrent) {
            val currentWord = stageOrder[index]
            val random = Random(seed xor (phase.toLong() shl 48) xor (index.toLong() shl 16) xor stageOrder.size.toLong())
            val remaining = stageOrder.subList(index + 1, stageOrder.size)
            val firstDifferent = remaining.indexOfFirst { it != currentWord }
            val delay = if (firstDifferent < 0) 0 else {
                val minimum = firstDifferent + 1
                random.nextInt(minimum, maxOf(minimum, minOf(3, remaining.size)) + 1)
            }
            stageOrder.add(index + 1 + delay, currentWord)
        }
        index++
        if (index == stageSize) finishPhase()
    }
    private fun finishPhase() {
        phase = when {
            exercisePhase != null -> FINISHED
            phase == 0 && skipPairs -> 2
            else -> phase + 1
        }
        index = 0
        stageOrder.clear()
        stageOrder.addAll(words.indices)
    }
    fun previousIntroduction(): Boolean {
        if (phase != 0 || index == 0) return false
        index--
        return true
    }
    fun restore(savedPhase: Int, savedIndex: Int, wordsDone: IntArray, translationsDone: IntArray, savedOrder: IntArray? = null) {
        require(savedPhase in 0..FINISHED)
        require(exercisePhase == null || savedPhase == exercisePhase || savedPhase == FINISHED)
        if (savedPhase == 3 || savedPhase == 4) {
            val order = savedOrder ?: words.indices.toList().toIntArray()
            require(order.isNotEmpty() && order.all { it in words.indices })
            stageOrder.clear(); stageOrder.addAll(order.toList())
        }
        require(if (savedPhase == FINISHED) savedIndex == 0 else savedIndex in 0 until if (savedPhase == 3 || savedPhase == 4) stageOrder.size else words.size)
        phase = savedPhase; index = savedIndex
        if (phase == 1) {
            val range = batch().toSet()
            require(index % BATCH_SIZE == 0 && wordsDone.size == translationsDone.size && wordsDone.toSet().size == wordsDone.size && translationsDone.toSet().size == translationsDone.size && wordsDone.size < range.size && wordsDone.all { it in range } && translationsDone.all { it in range })
            val a = wordsDone.map { words[it].translation.trim().lowercase(Locale.ROOT) }.sorted()
            val b = translationsDone.map { words[it].translation.trim().lowercase(Locale.ROOT) }.sorted()
            require(a == b)
            // Older versions can restore a short study session paused in matching.
            if (skipPairs) finishPhase()
            else {
                matchedWords.addAll(wordsDone.toList())
                matchedTranslations.addAll(translationsDone.toList())
            }
        } else require(wordsDone.isEmpty() && translationsDone.isEmpty())
    }
}

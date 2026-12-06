package br.com.falabrasil.audio

import java.text.Normalizer

data class WordMatch(val word: String, val ok: Boolean)

/**
 * Word-level comparison between what the learner was asked to say and what the
 * recogniser heard. Accents and punctuation are ignored; each target word can
 * only be satisfied once, so repeating a word does not cover a missing one.
 *
 * This is not an accent score: it only says whether the recogniser understood
 * the words.
 */
object SpeechMatch {

    fun compare(target: String, heard: String): List<WordMatch> {
        val remaining = HashMap<String, Int>()
        for (word in tokens(heard)) remaining[word] = (remaining[word] ?: 0) + 1

        return rawWords(target).map { word ->
            val key = normalize(word)
            val left = remaining[key] ?: 0
            if (left > 0) remaining[key] = left - 1
            WordMatch(word, left > 0)
        }
    }

    fun matched(matches: List<WordMatch>): Int = matches.count { it.ok }

    /** Whole-text equality ignoring case, accents, punctuation and spacing. */
    fun sameText(a: String, b: String): Boolean {
        val left = tokens(a).joinToString(" ")
        return left.isNotEmpty() && left == tokens(b).joinToString(" ")
    }

    private fun rawWords(text: String): List<String> =
        text.split(WHITESPACE).map { PUNCTUATION.replace(it, "") }.filter { it.isNotEmpty() }

    private fun tokens(text: String): List<String> = rawWords(text).map { normalize(it) }.filter { it.isNotEmpty() }

    private fun normalize(word: String): String =
        NON_WORD.replace(
            DIACRITICS.replace(Normalizer.normalize(word.lowercase(), Normalizer.Form.NFD), ""),
            "",
        )

    private val WHITESPACE = Regex("\\s+")
    private val PUNCTUATION = Regex("^[^\\p{L}\\p{N}]+|[^\\p{L}\\p{N}]+$")
    private val DIACRITICS = Regex("\\p{Mn}+")
    private val NON_WORD = Regex("[^a-z0-9]")
}

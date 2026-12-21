/*
 * Avro Phonetic-compatible parser derived from jsAvroPhonetic 1.1.4.
 * Original code: Copyright (C) OmicronLab. Initial developer: Rifat Nabi.
 * Source: https://github.com/torifat/jsAvroPhonetic
 * License: Mozilla Public License 1.1; see third_party/licenses/MPL-1.1.txt
 * Modified for KeySathi AI in 2026. The accompanying rule data retains the
 * upstream patterns and notices; this Kotlin parser is an adaptation.
 */
package com.keshab1997.keysathi_ai

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

/** Offline phonetic conversion using the published Avro rule table. */
internal class BanglaTransliterator private constructor(
    private val patterns: List<Pattern>,
    private val vowels: String,
    private val consonants: String,
    private val caseSensitive: String,
) {
    fun convert(input: String): String {
        val fixed = fixString(input)
        val output = StringBuilder()
        var cursor = 0
        while (cursor < fixed.length) {
            var matched = false
            for (pattern in patterns) {
                val start = cursor
                val end = cursor + pattern.find.length
                if (end > fixed.length || fixed.substring(start, end) != pattern.find) continue

                if (pattern.rules != null) {
                    for (rule in pattern.rules) {
                        if (rule.matches.all { matches(it, fixed, start, end) }) {
                            output.append(rule.replacement)
                            cursor = end - 1
                            matched = true
                            break
                        }
                    }
                }
                if (!matched) {
                    output.append(pattern.replacement)
                    cursor = end - 1
                    matched = true
                }
                break
            }
            if (!matched) output.append(fixed[cursor])
            cursor++
        }
        return output.toString()
    }

    private fun matches(match: Match, input: String, start: Int, end: Int): Boolean {
        val suffix = match.type == "suffix"
        val checkAt = if (suffix) end else start - 1
        val negative = match.negative || match.scope.startsWith('!')
        val scope = if (match.scope.startsWith('!')) match.scope.drop(1) else match.scope
        val value = match.value.orEmpty()
        val positive = when (scope) {
            "punctuation" -> checkAt !in input.indices || isPunctuation(input[checkAt])
            "vowel" -> checkAt in input.indices && isVowel(input[checkAt])
            "consonant" -> checkAt in input.indices && isConsonant(input[checkAt])
            "exact" -> {
                val from = if (suffix) end else start - value.length
                val until = if (suffix) end + value.length else start
                from >= 0 && until < input.length && input.substring(from, until) == value
            }
            else -> false
        }
        return positive xor negative
    }

    private fun fixString(input: String): String = buildString(input.length) {
        input.forEach { char ->
            if (caseSensitive.contains(char.lowercaseChar())) append(char)
            else append(char.lowercaseChar())
        }
    }

    private fun isVowel(char: Char) = vowels.contains(char.lowercaseChar())
    private fun isConsonant(char: Char) = consonants.contains(char.lowercaseChar())
    private fun isPunctuation(char: Char) = !isVowel(char) && !isConsonant(char)

    private data class Pattern(
        val find: String,
        val replacement: String,
        val rules: List<Rule>?,
    )

    private data class Rule(val matches: List<Match>, val replacement: String)
    private data class Match(
        val type: String,
        val scope: String,
        val value: String?,
        val negative: Boolean,
    )

    companion object {
        fun load(context: Context): BanglaTransliterator {
            val json = context.assets.open("avro_rules.json").bufferedReader().use { it.readText() }
            val root = JSONObject(json)
            val patternsJson = root.getJSONArray("patterns")
            val patterns = (0 until patternsJson.length()).map { index ->
                val item = patternsJson.getJSONObject(index)
                Pattern(
                    find = item.getString("find"),
                    replacement = item.getString("replace"),
                    rules = item.optJSONArray("rules")?.let(::readRules),
                )
            }
            return BanglaTransliterator(
                patterns = patterns,
                vowels = root.getString("vowel"),
                consonants = root.getString("consonant"),
                caseSensitive = root.getString("casesensitive"),
            )
        }

        private fun readRules(array: JSONArray): List<Rule> = (0 until array.length()).map { index ->
            val item = array.getJSONObject(index)
            val matchesJson = item.getJSONArray("matches")
            Rule(
                replacement = item.getString("replace"),
                matches = (0 until matchesJson.length()).map { matchIndex ->
                    val match = matchesJson.getJSONObject(matchIndex)
                    Match(
                        type = match.getString("type"),
                        scope = match.getString("scope"),
                        value = match.optString("value").takeIf { match.has("value") },
                        negative = match.optBoolean("negative", false),
                    )
                },
            )
        }
    }
}

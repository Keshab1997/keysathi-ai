package com.keshab1997.keysathi_ai

/** Small, offline phonetic transliterator used only while Bengali mode is active. */
internal object BanglaTransliterator {
    private val consonants = linkedMapOf(
        "kkh" to "ক্ষ", "chh" to "ছ", "sh" to "শ", "Sh" to "ষ",
        "kh" to "খ", "gh" to "ঘ", "ch" to "চ", "jh" to "ঝ",
        "th" to "থ", "dh" to "ধ", "ph" to "ফ", "bh" to "ভ",
        "ng" to "ং", "ny" to "ঞ", "k" to "ক", "g" to "গ",
        "c" to "চ", "j" to "জ", "T" to "ট", "Th" to "ঠ",
        "D" to "ড", "Dh" to "ঢ", "N" to "ণ", "t" to "ত",
        "d" to "দ", "n" to "ন", "p" to "প", "f" to "ফ",
        "b" to "ব", "m" to "ম", "r" to "র", "l" to "ল",
        "s" to "স", "h" to "হ", "y" to "য", "w" to "ও",
        "v" to "ভ", "R" to "ড়", "rh" to "ঢ়", "z" to "জ",
    ).entries.sortedByDescending { it.key.length }

    private val independentVowels = mapOf(
        "aa" to "আ", "ii" to "ঈ", "ee" to "ঈ", "uu" to "ঊ", "oo" to "ঊ",
        "a" to "আ", "i" to "ই", "e" to "এ", "u" to "উ", "o" to "ও",
    ).entries.sortedByDescending { it.key.length }

    private val vowelSigns = mapOf(
        "aa" to "া", "ii" to "ী", "ee" to "ী", "uu" to "ূ", "oo" to "ূ",
        "a" to "া", "i" to "ি", "e" to "ে", "u" to "ু", "o" to "ো",
    ).entries.sortedByDescending { it.key.length }

    fun convert(roman: String): String {
        val out = StringBuilder()
        var index = 0
        var hasConsonant = false
        while (index < roman.length) {
            val char = roman[index]
            if (!char.isLetter()) {
                out.append(char)
                hasConsonant = false
                index++
                continue
            }

            val vowel = match(roman, index, if (hasConsonant) vowelSigns else independentVowels)
            if (vowel != null) {
                out.append(vowel.value)
                index += vowel.key.length
                hasConsonant = false
                continue
            }

            if (roman.regionMatches(index, "ng", 0, 2, ignoreCase = false)) {
                out.append("ং")
                index += 2
                hasConsonant = false
                continue
            }

            val consonant = match(roman, index, consonants)
            if (consonant != null) {
                if (hasConsonant) out.append('্')
                out.append(consonant.value)
                index += consonant.key.length
                hasConsonant = true
                continue
            }

            out.append(char)
            hasConsonant = false
            index++
        }
        return out.toString()
    }

    private fun <T> match(
        input: String,
        start: Int,
        choices: List<Map.Entry<String, T>>,
    ): Map.Entry<String, T>? = choices.firstOrNull { candidate ->
        input.regionMatches(start, candidate.key, 0, candidate.key.length, ignoreCase = false)
    }
}

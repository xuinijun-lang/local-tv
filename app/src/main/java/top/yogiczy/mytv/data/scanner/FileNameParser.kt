package io.github.localtv.data.scanner

class FileNameParser {
    data class ParseResult(
        val displayName: String,
        val seasonNumber: Int? = null,
        val episodeNumber: Int? = null,
    )

    private val rules = listOf(
        RegexRule(Regex("""[Ss](\d+)\s*[Ee](\d+)"""), seasonGroup = 1, episodeGroup = 2),
        RegexRule(Regex("""[Ss](\d+)\s*[Ee][Pp]?\s*(\d+)"""), seasonGroup = 1, episodeGroup = 2),
        RegexRule(Regex("""第\s*(\d+)\s*季.*?第\s*(\d+)\s*集"""), seasonGroup = 1, episodeGroup = 2),
        RegexRule(Regex("""第\s*(\d+)\s*集"""), seasonGroup = null, episodeGroup = 1),
        RegexRule(Regex("""[Ee][Pp]?\s*(\d+)"""), seasonGroup = null, episodeGroup = 1),
        CircledNumberRule,
        RegexRule(Regex("""^\s*(\d+)\s*$"""), seasonGroup = null, episodeGroup = 1),
    )

    fun parse(fileName: String): ParseResult {
        val name = fileName.substringBeforeLast('.', fileName).trim()
        for (rule in rules) {
            rule.match(name)?.let { return it }
        }
        return ParseResult(displayName = name)
    }

    private interface ParseRule {
        fun match(input: String): ParseResult?
    }

    private class RegexRule(
        private val pattern: Regex,
        private val seasonGroup: Int?,
        private val episodeGroup: Int?,
    ) : ParseRule {
        override fun match(input: String): ParseResult? {
            val match = pattern.find(input) ?: return null
            return ParseResult(
                displayName = input,
                seasonNumber = seasonGroup?.let { match.groupValues[it].toIntOrNull() },
                episodeNumber = episodeGroup?.let { match.groupValues[it].toIntOrNull() },
            )
        }
    }

    private object CircledNumberRule : ParseRule {
        private val episodeMap = mapOf(
            '①' to 1,
            '②' to 2,
            '③' to 3,
            '④' to 4,
            '⑤' to 5,
            '⑥' to 6,
            '⑦' to 7,
            '⑧' to 8,
            '⑨' to 9,
            '⑩' to 10,
        )

        override fun match(input: String): ParseResult? {
            val episodeNumber = input.firstNotNullOfOrNull { episodeMap[it] } ?: return null
            return ParseResult(
                displayName = input,
                episodeNumber = episodeNumber,
            )
        }
    }
}

package com.convertly.app.model

/**
 * Parses text such as "1-3, 5". Blank gives an empty list, meaning every page.
 * Returns null if the text is not valid. Page numbers start at 1.
 */
fun parsePageRanges(text: String): List<IntRange>? {
    if (text.isBlank()) return emptyList()
    val pattern = Regex("""(\d+)(?:\s*-\s*(\d+))?""")
    return text.split(',').map { part ->
        val match = pattern.matchEntire(part.trim()) ?: return null
        val first = match.groupValues[1].toIntOrNull() ?: return null
        val last = if (match.groupValues[2].isEmpty()) first
            else match.groupValues[2].toIntOrNull() ?: return null
        if (first < 1 || last < first) return null
        first..last
    }.distinct()
}

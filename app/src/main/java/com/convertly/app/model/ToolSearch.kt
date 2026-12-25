package com.convertly.app.model

/** Offline search. Every word must match; exact phrases rank first. */
fun searchTools(query: String, tools: List<Tool>, nameOf: (Tool) -> String): List<Tool> {
    val q = query.trim().lowercase()
    val words = q.split(Regex("\\s+")).filter { it.isNotEmpty() && it != "to" }
    if (words.isEmpty()) return emptyList()
    return tools
        .filter { tool -> val text = "${nameOf(tool)} ${tool.keywords}".lowercase(); words.all { it in text } }
        .sortedByDescending { q in nameOf(it).lowercase() }
}

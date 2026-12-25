package com.convertly.app

import com.convertly.app.model.ToolRegistry
import com.convertly.app.model.searchTools
import org.junit.Assert.assertEquals
import org.junit.Test

class ToolSearchTest {
    private fun search(q: String) = searchTools(q, ToolRegistry.all) { it.id.replace("_", " ") }.map { it.id }

    @Test fun naturalPhrase() = assertEquals("compress_pdf", search("Reduce PDF size").first())
    @Test fun blankReturnsNothing() = assertEquals(emptyList<String>(), search("  "))
}

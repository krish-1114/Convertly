package com.convertly.app

import com.convertly.app.model.targetsFor
import org.junit.Assert.assertEquals
import org.junit.Test

class TargetsTest {
    @Test fun onePdfBecomesJpg() = assertEquals(listOf("JPG"), targetsFor(listOf("PDF")))
    @Test fun severalPdfsMerge() = assertEquals(listOf("PDF"), targetsFor(listOf("PDF", "PDF")))
    @Test fun mixedHasNoTarget() = assertEquals(emptyList<String>(), targetsFor(listOf("PDF", "JPG")))
}

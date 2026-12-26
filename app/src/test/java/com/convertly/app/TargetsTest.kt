package com.convertly.app

import com.convertly.app.model.targetsFor
import org.junit.Assert.assertEquals
import org.junit.Test

class TargetsTest {
    @Test fun onePdfBecomesJpgOrSplits() = assertEquals(listOf("JPG", "SPLIT"), targetsFor(listOf("PDF")))
    @Test fun severalPdfsMerge() = assertEquals(listOf("PDF"), targetsFor(listOf("PDF", "PDF")))
    @Test fun imagesBecomePdfOrCompress() = assertEquals(listOf("PDF", "COMPRESS"), targetsFor(listOf("JPG", "PNG")))
    @Test fun mixedHasNoTarget() = assertEquals(emptyList<String>(), targetsFor(listOf("PDF", "JPG")))
}

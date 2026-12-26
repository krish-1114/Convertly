package com.convertly.app

import com.convertly.app.model.targetsFor
import org.junit.Assert.assertEquals
import org.junit.Test

class TargetsTest {
    @Test fun singlePdfSupportsCompression() = assertEquals(listOf("JPG", "SPLIT", "COMPRESS_PDF"), targetsFor(listOf("PDF")))
    @Test fun severalPdfsMerge() = assertEquals(listOf("PDF"), targetsFor(listOf("PDF", "PDF")))
    @Test fun imagesBecomePdfOrCompress() = assertEquals(listOf("PDF", "COMPRESS", "RESIZE"), targetsFor(listOf("JPG", "PNG")))
    @Test fun jpgBatchSupportsPng() = assertEquals(
        listOf("PDF", "COMPRESS", "RESIZE", "PNG"), targetsFor(listOf("JPG", "JPG"))
    )
    @Test fun webpSupportsResize() = assertEquals(
        listOf("PDF", "COMPRESS", "RESIZE"), targetsFor(listOf("WEBP"))
    )
    @Test fun mixedHasNoTarget() = assertEquals(emptyList<String>(), targetsFor(listOf("PDF", "JPG")))
}

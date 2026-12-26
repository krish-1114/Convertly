package com.convertly.app

import com.convertly.app.model.parsePageRanges
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class PageRangesTest {
    @Test fun blankMeansEveryPage() = assertEquals(emptyList<IntRange>(), parsePageRanges("  "))

    @Test fun rangesAndSinglePages() = assertEquals(listOf(1..3, 5..5), parsePageRanges(" 1 - 3, 5 "))

    @Test fun repeatsAreDropped() = assertEquals(listOf(2..2), parsePageRanges("2, 2-2"))

    @Test fun badInputIsRejected() =
        listOf("0", "3-1", "1,", "a", "1-", "-2", "99999999999").forEach { assertNull(it, parsePageRanges(it)) }
}

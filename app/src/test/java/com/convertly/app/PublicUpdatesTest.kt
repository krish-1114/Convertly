package com.convertly.app

import org.junit.Assert.*
import org.junit.Test

class PublicUpdatesTest {
    @Test fun officialLink() {
        val release = requireNotNull(parseRelease("v3.0.1-31"))
        assertEquals(31, release.code)
        assertEquals("https://github.com/krish-1114/Convertly/releases/download/v3.0.1-31/Convertly.apk", release.link)
    }
    @Test fun invalidTags() {
        listOf("v3.0.1-0", "v3.0.1-31/test", "v3.0.1-999999999999", "other").forEach {
            assertNull(parseRelease(it))
        }
    }
}

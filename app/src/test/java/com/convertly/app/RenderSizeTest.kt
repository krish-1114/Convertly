package com.convertly.app

import com.convertly.app.converter.renderSize
import org.junit.Assert.assertEquals
import org.junit.Test

class RenderSizeTest {
    @Test fun normalPageIsDoubled() = assertEquals(1190 to 1684, renderSize(595, 842))

    @Test fun hugePageIsCapped() = assertEquals(2500 to 1250, renderSize(10000, 5000))
}

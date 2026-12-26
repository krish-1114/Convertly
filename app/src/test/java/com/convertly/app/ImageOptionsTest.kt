package com.convertly.app

import com.convertly.app.model.ImageForm
import com.convertly.app.model.resizeOptions
import com.convertly.app.model.bestWithin
import com.convertly.app.model.outputSize
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ImageOptionsTest {
    private fun size(form: ImageForm) = outputSize(4000, 3000, form.options()!!)

    @Test fun resizeNeedsDimensions() {
        assertNull(ImageForm().resizeOptions())
        assertNull(ImageForm(width = "6000", height = "6000", keepRatio = false).resizeOptions())
    }

    @Test fun portraitPresetFitsWithoutCropping() {
        val opts = ImageForm(width = "1080", height = "1920").resizeOptions()!!
        assertEquals(1080 to 1440, outputSize(3000, 4000, opts))
    }

    @Test fun blankKeepsSize() = assertEquals(4000 to 3000, size(ImageForm()))
    @Test fun oneSideKeepsRatio() = assertEquals(800 to 600, size(ImageForm(width = "800")))
    @Test fun bothSidesFitInside() = assertEquals(400 to 300, size(ImageForm(width = "400", height = "400")))
    @Test fun unlockedIsExact() = assertEquals(200 to 230, size(ImageForm(width = "200", height = "230", keepRatio = false)))
    @Test fun hugeSizeIsCapped() = assertEquals(4000 to 4000, size(ImageForm(width = "6000", height = "6000", keepRatio = false)))

    @Test fun badNumbersAreRejected() {
        assertNull(ImageForm(width = "0").options())
        assertNull(ImageForm(height = "abc").options())
        assertNull(ImageForm(maxKb = "99999").options())
    }

    @Test fun picksHighestQualityThatFits() =
        assertEquals(50, bestWithin(500, 1, 100) { ByteArray(it * 10) }!!.size / 10)

    @Test fun nothingFits() = assertNull(bestWithin(5, 1, 100) { ByteArray(it * 10) })
}

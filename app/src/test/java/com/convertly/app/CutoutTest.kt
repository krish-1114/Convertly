package com.convertly.app

import com.convertly.app.model.*
import com.convertly.app.ui.screens.conversion.cutoutSize
import org.junit.Assert.*
import org.junit.Test

class CutoutTest {
    @Test fun searchableInRelease() {
        val tools = ToolRegistry.visible(false)
        val result = searchTools("bg remover", tools) { it.id }
        assertEquals("remove_bg", result.single().id)
        assertEquals(ToolGroup.IMAGE, result.single().group)
    }

    @Test fun noUpscalingAndCorrectAspect() {
        assertEquals(1080 to 1920, cutoutSize(1080,1920))
        assertEquals(4096 to 1024, cutoutSize(8192,2048))
        assertEquals(2828 to 2828, cutoutSize(5000,5000))
        assertEquals(1 to 1280, cutoutSize(1,60000,1280))
    }
}

package com.convertly.app.converter

import com.convertly.app.model.FileInfo
import java.io.File
import kotlinx.coroutines.flow.Flow

sealed interface ConversionState {
    /** fraction is null when real progress cannot be measured. */
    data class Running(val done: Int, val total: Int, val fraction: Float?) : ConversionState
    data class Success(val output: File) : ConversionState
    data class Failed(val messageRes: Int) : ConversionState
}

/** Implementations write to [workDir] only; cancelling the collector must stop the work. */
interface FileConverter {
    fun convert(inputs: List<FileInfo>, target: String, workDir: File): Flow<ConversionState>
}

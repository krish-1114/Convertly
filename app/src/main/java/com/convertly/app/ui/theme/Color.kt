package com.convertly.app.ui.theme

import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color

val Purple = Color(0xFF6C4DFF)

internal val LightColors = lightColorScheme(
    primary = Purple, onPrimary = Color.White,
    primaryContainer = Color(0xFFEEE9FF), onPrimaryContainer = Color(0xFF5135D9),
    background = Color(0xFFF8F9FC), onBackground = Color(0xFF171725),
    surface = Color.White, onSurface = Color(0xFF171725),
    surfaceVariant = Color(0xFFF0F1F6), onSurfaceVariant = Color(0xFF68687A),
    surfaceContainer = Color.White, surfaceContainerHigh = Color.White,
    outline = Color(0xFF84849A), outlineVariant = Color(0xFFE5E7EF),
    error = Color(0xFFC62B3B), onError = Color.White
)

internal val DarkColors = darkColorScheme(
    primary = Color(0xFFB4A3FF), onPrimary = Color(0xFF1E1057),
    primaryContainer = Color(0xFF2E2654), onPrimaryContainer = Color(0xFFDDD5FF),
    background = Color(0xFF101014), onBackground = Color(0xFFF5F5FA),
    surface = Color(0xFF1B1B23), onSurface = Color(0xFFF5F5FA),
    surfaceVariant = Color(0xFF24242F), onSurfaceVariant = Color(0xFFB0B0C0),
    surfaceContainer = Color(0xFF1B1B23), surfaceContainerHigh = Color(0xFF24242F),
    outline = Color(0xFF77778A), outlineVariant = Color(0xFF343442),
    error = Color(0xFFFF7373), onError = Color(0xFF3B0508)
)

// Success and warning are darkened from the brief in light mode for text contrast.
data class StatusColors(val success: Color, val warning: Color)
internal val LightStatus = StatusColors(Color(0xFF0F7F52), Color(0xFFB45309))
internal val DarkStatus = StatusColors(Color(0xFF43D89A), Color(0xFFFFB454))

enum class FileCategory(val tint: Color) {
    Pdf(Color(0xFFD93A49)), Image(Color(0xFFE8710A)), Document(Color(0xFF2F6FE4)),
    Spreadsheet(Color(0xFF16875A)), Presentation(Color(0xFFC98A00)), Video(Color(0xFF7C4DFF)),
    Audio(Color(0xFFD6408C)), Archive(Color(0xFF0D8F8A)), Text(Color(0xFF4F5BD5)),
    Other(Color(0xFF75757F))
}

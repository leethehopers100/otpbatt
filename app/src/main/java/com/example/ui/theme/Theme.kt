package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.unit.dp

private val AppShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(26.dp)
)

@Composable
fun BattOpsTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    template: AppTemplate = AppTemplate.NEURAL_CYAN,
    content: @Composable () -> Unit
) {
    val colorScheme = remember(darkTheme, template) {
        if (darkTheme) template.darkColorScheme() else template.lightColorScheme()
    }
    CompositionLocalProvider(LocalAppTemplatePalette provides template.palette) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = Typography,
            shapes = AppShapes,
            content = content
        )
    }
}

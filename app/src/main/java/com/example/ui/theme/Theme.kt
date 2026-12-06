package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ProvideTextStyle
import androidx.compose.material3.Shapes
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp

private val AbotalalColorScheme = lightColorScheme(
    primary = BrandBluePrimary,
    onPrimary = Color.White,
    primaryContainer = BrandBlueCardTint,
    onPrimaryContainer = BrandNavyText,
    secondary = BrandRedPrimary,
    onSecondary = Color.White,
    secondaryContainer = BrandRedSoft,
    onSecondaryContainer = BrandRedDeep,
    tertiary = BrandBlueBright,
    onTertiary = Color.White,
    background = BrandBlueIceTop,
    onBackground = BrandNavyText,
    surface = BrandCardWhite,
    onSurface = BrandNavyText,
    surfaceVariant = BrandSurfaceSoft,
    onSurfaceVariant = BrandMutedText,
    outline = BrandBlueBorder,
    outlineVariant = BrandDivider,
    error = BrandRedPrimary,
    onError = Color.White
)

val AbotalalShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(18.dp),
    extraLarge = RoundedCornerShape(24.dp)
)

@Composable
fun AbotalalSoftTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = AbotalalColorScheme,
        typography = AppTypography,
        shapes = AbotalalShapes
    ) {
        ProvideTextStyle(value = TextStyle(fontFamily = CairoFontFamily)) {
            content()
        }
    }
}

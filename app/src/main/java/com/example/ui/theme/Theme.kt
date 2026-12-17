package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val WildKingdomColorScheme = darkColorScheme(
    primary = SavannaGold,
    onPrimary = ObsidianForest,
    primaryContainer = BarkElevated,
    onPrimaryContainer = AmberGlow,
    secondary = OasisTeal,
    onSecondary = ObsidianForest,
    secondaryContainer = MossSurface,
    onSecondaryContainer = IvoryText,
    tertiary = TerracottaFang,
    onTertiary = IvoryText,
    background = ObsidianForest,
    onBackground = IvoryText,
    surface = DeepCanopy,
    onSurface = IvoryText,
    surfaceVariant = MossSurface,
    onSurfaceVariant = SageMuted,
    outline = CanopyOutline,
    error = CrimsonDanger,
    onError = IvoryText,
)

val WildKingdomShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(24.dp),
)

@Composable
fun WildKingdomTheme(
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = WildKingdomColorScheme,
        typography = WildKingdomTypography,
        shapes = WildKingdomShapes,
        content = content,
    )
}

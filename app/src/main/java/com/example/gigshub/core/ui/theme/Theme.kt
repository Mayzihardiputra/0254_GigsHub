
package com.example.gigshub.core.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable

private val GigsHubColorScheme = lightColorScheme(
    primary = CoffeeBrown,
    onPrimary = Ivory,

    secondary = WarmMocha,
    onSecondary = Espresso,
    // Dipakai komponen terpilih (mis. SegmentedButton); tanpa ini Material 3 memakai ungu bawaan.
    secondaryContainer = Latte,
    onSecondaryContainer = Espresso,

    tertiary = Latte,
    onTertiary = Espresso,

    background = Background,
    onBackground = TextPrimary,

    surface = Surface,
    onSurface = TextPrimary,

    surfaceVariant = SurfaceVariant,
    onSurfaceVariant = TextSecondary,

    // Dipakai Card, Dialog, dan menu; tanpa ini Material 3 memakai abu-ungu bawaan.
    surfaceContainerLowest = Ivory,
    surfaceContainerLow = Ivory,
    surfaceContainer = CreamBeige,
    surfaceContainerHigh = CreamBeige,
    surfaceContainerHighest = CreamBeige,

    error = Error,
    onError = Ivory
)

@Composable
fun GigsHubTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = GigsHubColorScheme,
        typography = GigsHubTypography,
        content = content
    )
}

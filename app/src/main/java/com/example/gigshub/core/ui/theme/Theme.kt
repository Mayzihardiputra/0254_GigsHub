
package com.example.gigshub.core.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable

/**
 * Semua peran warna yang dipakai komponen Material 3 diisi di sini. Peran yang tidak diisi akan memakai
 * ungu atau abu-ungu bawaan Material.
 */
private val GigsHubColorScheme = lightColorScheme(
    primary = CoffeeBrown,
    onPrimary = Ivory,
    // Tombol tambah (FAB) dan pemilih waktu.
    primaryContainer = Latte,
    onPrimaryContainer = Espresso,
    inversePrimary = Latte,

    secondary = WarmMocha,
    onSecondary = Espresso,
    // Komponen terpilih: SegmentedButton dan FilterChip.
    secondaryContainer = Latte,
    onSecondaryContainer = Espresso,

    tertiary = Latte,
    onTertiary = Espresso,
    tertiaryContainer = Latte,
    onTertiaryContainer = Espresso,

    background = Background,
    onBackground = TextPrimary,

    surface = Surface,
    onSurface = TextPrimary,

    surfaceVariant = SurfaceVariant,
    onSurfaceVariant = TextSecondary,
    surfaceTint = CoffeeBrown,

    // Card, Dialog, dan menu.
    surfaceBright = Ivory,
    surfaceDim = CreamBeige,
    surfaceContainerLowest = Ivory,
    surfaceContainerLow = Ivory,
    surfaceContainer = CreamBeige,
    surfaceContainerHigh = CreamBeige,
    surfaceContainerHighest = CreamBeige,

    // Snackbar.
    inverseSurface = Espresso,
    inverseOnSurface = Ivory,

    // outline: kolom isian, tombol, dan filter; outlineVariant: garis pemisah.
    outline = Umber,
    outlineVariant = Latte,

    error = Error,
    onError = Ivory,
    errorContainer = ErrorLight,
    onErrorContainer = ErrorDark,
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

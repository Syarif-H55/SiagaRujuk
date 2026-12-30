package com.kukakang.siagarujuk.ui.theme

import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color

// Palet teal utuh (lihat UI_AND_SEED.md). Merah/kuning/hijau hanya untuk triase dan galat.
internal val LightColorScheme = lightColorScheme(
    primary = Color(0xFF00696B),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFC2EFEF),
    onPrimaryContainer = Color(0xFF002021),
    secondary = Color(0xFF4A6363),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFCCE8E7),
    onSecondaryContainer = Color(0xFF051F20),
    tertiary = Color(0xFF4B607C),
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFD3E4FF),
    onTertiaryContainer = Color(0xFF041C35),
    background = Color(0xFFF3F8F8),
    onBackground = Color(0xFF161D1D),
    surface = Color(0xFFF3F8F8),
    onSurface = Color(0xFF161D1D),
    surfaceVariant = Color(0xFFDAE4E4),
    onSurfaceVariant = Color(0xFF3F4948),
    surfaceTint = Color(0xFF00696B),
    outline = Color(0xFF6F7979),
    outlineVariant = Color(0xFFBEC9C8),
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = Color(0xFFFFFFFF),
    surfaceContainer = Color(0xFFE9F0F0),
    surfaceContainerHigh = Color(0xFFE3EAEA),
    surfaceContainerHighest = Color(0xFFDDE5E5),
)

internal val DarkColorScheme = darkColorScheme(
    primary = Color(0xFF80D4D6),
    onPrimary = Color(0xFF003738),
    primaryContainer = Color(0xFF004F51),
    onPrimaryContainer = Color(0xFFC2EFEF),
    secondary = Color(0xFFB0CCCB),
    onSecondary = Color(0xFF1B3535),
    secondaryContainer = Color(0xFF324B4B),
    onSecondaryContainer = Color(0xFFCCE8E7),
    tertiary = Color(0xFFB3C8E8),
    onTertiary = Color(0xFF1C314B),
    tertiaryContainer = Color(0xFF334863),
    onTertiaryContainer = Color(0xFFD3E4FF),
    background = Color(0xFF0E1415),
    onBackground = Color(0xFFDDE4E3),
    surface = Color(0xFF0E1415),
    onSurface = Color(0xFFDDE4E3),
    surfaceVariant = Color(0xFF3F4948),
    onSurfaceVariant = Color(0xFFBEC9C8),
    surfaceTint = Color(0xFF80D4D6),
    outline = Color(0xFF889392),
    outlineVariant = Color(0xFF3F4948),
    surfaceContainerLowest = Color(0xFF090F10),
    surfaceContainerLow = Color(0xFF192121),
    surfaceContainer = Color(0xFF1D2525),
    surfaceContainerHigh = Color(0xFF252D2D),
    surfaceContainerHighest = Color(0xFF303838),
)

// Warna triase — selalu dipakai bersama ikon + teks, bukan warna saja.
// Sumber: UI_AND_SEED.md (MERAH "SEGERA", KUNING "CEPAT", HIJAU "STABIL").
val TriaseMerahBg = Color(0xFFFFDAD6)
val TriaseMerahFg = Color(0xFF93000A)
val TriaseKuningBg = Color(0xFFFFE08B)
val TriaseKuningFg = Color(0xFF5C4300)
val TriaseHijauBg = Color(0xFFBFEFC5)
val TriaseHijauFg = Color(0xFF00522A)

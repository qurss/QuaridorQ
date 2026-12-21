package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val QuoridorLightColors = lightColorScheme(
    primary = AntiqueBrass,
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = AntiqueBrassLight,
    onPrimaryContainer = WalnutDeep,
    secondary = EmeraldAccent,
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = EmeraldContainer,
    onSecondaryContainer = Color(0xFF143C31),
    tertiary = WalnutDark,
    onTertiary = IvoryBackground,
    background = IvoryBackground,
    onBackground = LightInkText,
    surface = WarmCreamSurface,
    onSurface = LightInkText,
    surfaceVariant = WarmCreamHigh,
    onSurfaceVariant = MutedInkText,
    outline = HairlineLight,
    outlineVariant = Color(0xFFE3D7C5),
    error = TerracottaError,
    onError = Color(0xFFFFFFFF),
    errorContainer = TerracottaContainer,
    onErrorContainer = Color(0xFF6B1E17)
)

private val QuoridorDarkColors = darkColorScheme(
    primary = TournamentGold,
    onPrimary = TournamentObsidian,
    primaryContainer = Color(0xFF4D3411),
    onPrimaryContainer = Color(0xFFFFE7B0),
    secondary = TournamentEmerald,
    onSecondary = Color(0xFF0A2A20),
    secondaryContainer = Color(0xFF164336),
    onSecondaryContainer = Color(0xFFCFF7EA),
    tertiary = TournamentGoldBright,
    onTertiary = TournamentObsidian,
    background = DarkEspressoBg,
    onBackground = DarkParchmentText,
    surface = DarkWalnutSurface,
    onSurface = DarkParchmentText,
    surfaceVariant = DarkWalnutHigh,
    onSurfaceVariant = MutedDarkText,
    outline = HairlineDark,
    outlineVariant = Color(0xFF352A21),
    error = TournamentRuby,
    onError = Color(0xFF3A0A10),
    errorContainer = Color(0xFF561D24),
    onErrorContainer = Color(0xFFFFD8DC)
)

val QuoridorShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

data class AccentPalette(
    val id: String,
    val titleTr: String,
    val darkPrimary: Color,
    val darkOnPrimary: Color,
    val darkPrimaryContainer: Color,
    val darkOnPrimaryContainer: Color,
    val lightPrimary: Color,
    val lightOnPrimary: Color,
    val lightPrimaryContainer: Color,
    val lightOnPrimaryContainer: Color,
    val swatchColor: Color
)

val ACCENT_PALETTES: List<AccentPalette> = listOf(
    AccentPalette(
        id = "GOLD",
        titleTr = "Altın",
        darkPrimary = TournamentGold,
        darkOnPrimary = TournamentObsidian,
        darkPrimaryContainer = Color(0xFF4D3411),
        darkOnPrimaryContainer = Color(0xFFFFE7B0),
        lightPrimary = AntiqueBrass,
        lightOnPrimary = Color(0xFFFFFFFF),
        lightPrimaryContainer = AntiqueBrassLight,
        lightOnPrimaryContainer = WalnutDeep,
        swatchColor = TournamentGold
    ),
    AccentPalette(
        id = "EMERALD",
        titleTr = "Zümrüt",
        darkPrimary = Color(0xFF38C69A),
        darkOnPrimary = Color(0xFF06261C),
        darkPrimaryContainer = Color(0xFF134535),
        darkOnPrimaryContainer = Color(0xFFC2F7E7),
        lightPrimary = Color(0xFF1E7E60),
        lightOnPrimary = Color(0xFFFFFFFF),
        lightPrimaryContainer = Color(0xFFCDEEE3),
        lightOnPrimaryContainer = Color(0xFF0D382A),
        swatchColor = Color(0xFF38C69A)
    ),
    AccentPalette(
        id = "SAPPHIRE",
        titleTr = "Safir",
        darkPrimary = Color(0xFF5CA8E6),
        darkOnPrimary = Color(0xFF072138),
        darkPrimaryContainer = Color(0xFF173854),
        darkOnPrimaryContainer = Color(0xFFD1EAFF),
        lightPrimary = Color(0xFF1E64A1),
        lightOnPrimary = Color(0xFFFFFFFF),
        lightPrimaryContainer = Color(0xFFD0E6FA),
        lightOnPrimaryContainer = Color(0xFF0B2F4F),
        swatchColor = Color(0xFF5CA8E6)
    ),
    AccentPalette(
        id = "AMETHYST",
        titleTr = "Ametist",
        darkPrimary = Color(0xFFC492FF),
        darkOnPrimary = Color(0xFF230A40),
        darkPrimaryContainer = Color(0xFF3D2161),
        darkOnPrimaryContainer = Color(0xFFEDDFFF),
        lightPrimary = Color(0xFF703BB0),
        lightOnPrimary = Color(0xFFFFFFFF),
        lightPrimaryContainer = Color(0xFFE9D8FC),
        lightOnPrimaryContainer = Color(0xFF2F1254),
        swatchColor = Color(0xFFC492FF)
    ),
    AccentPalette(
        id = "CRIMSON",
        titleTr = "Yakut",
        darkPrimary = Color(0xFFFF6B7A),
        darkOnPrimary = Color(0xFF3B0910),
        darkPrimaryContainer = Color(0xFF5E1D25),
        darkOnPrimaryContainer = Color(0xFFFFD9DE),
        lightPrimary = Color(0xFFB82E3F),
        lightOnPrimary = Color(0xFFFFFFFF),
        lightPrimaryContainer = Color(0xFFFCD8DC),
        lightOnPrimaryContainer = Color(0xFF4D1017),
        swatchColor = Color(0xFFFF6B7A)
    ),
    AccentPalette(
        id = "COPPER",
        titleTr = "Bakır",
        darkPrimary = Color(0xFFF09A5B),
        darkOnPrimary = Color(0xFF331705),
        darkPrimaryContainer = Color(0xFF572C12),
        darkOnPrimaryContainer = Color(0xFFFFE2CC),
        lightPrimary = Color(0xFFB3581E),
        lightOnPrimary = Color(0xFFFFFFFF),
        lightPrimaryContainer = Color(0xFFF9DEC9),
        lightOnPrimaryContainer = Color(0xFF4A2008),
        swatchColor = Color(0xFFF09A5B)
    )
)

fun accentPaletteById(id: String): AccentPalette =
    ACCENT_PALETTES.firstOrNull { it.id == id } ?: ACCENT_PALETTES.first()

@Composable
fun QuoridorTheme(
    themeMode: String = "DARK",
    accentPaletteId: String = "GOLD",
    content: @Composable () -> Unit
) {
    val useDark = when (themeMode) {
        "LIGHT" -> false
        "SYSTEM" -> isSystemInDarkTheme()
        else -> true
    }
    val accent = accentPaletteById(accentPaletteId)
    val scheme = if (useDark) {
        QuoridorDarkColors.copy(
            primary = accent.darkPrimary,
            onPrimary = accent.darkOnPrimary,
            primaryContainer = accent.darkPrimaryContainer,
            onPrimaryContainer = accent.darkOnPrimaryContainer,
            tertiary = accent.darkPrimary
        )
    } else {
        QuoridorLightColors.copy(
            primary = accent.lightPrimary,
            onPrimary = accent.lightOnPrimary,
            primaryContainer = accent.lightPrimaryContainer,
            onPrimaryContainer = accent.lightOnPrimaryContainer
        )
    }
    MaterialTheme(
        colorScheme = scheme,
        typography = Typography,
        shapes = QuoridorShapes,
        content = content
    )
}

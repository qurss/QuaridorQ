package com.example.ui.theme

import androidx.compose.ui.graphics.Color

data class BoardThemePalette(
    val id: String,
    val titleTr: String,
    val frameOuter: Color,
    val frameInner: Color,
    val cellLight: Color,
    val cellDark: Color,
    val grooveColor: Color,
    val coordText: Color,
    val validHint: Color,
    val pathHint: Color,
    val wallPreviewValid: Color,
    val wallPreviewInvalid: Color,
    val goalStripColors: List<Color>,
    val pawnColors: List<Color>
)

data class PawnStyleOption(
    val id: String,
    val titleTr: String
)

data class WallStyleOption(
    val id: String,
    val titleTr: String,
    val fillLight: Color,
    val fillDark: Color,
    val trimColor: Color,
    val outlineColor: Color = Color(0xFF1E120A),
    val pinColor: Color = Color(0xFFFFF4CC)
)

data class AvatarOption(
    val id: String,
    val titleTr: String,
    val bgHex: Long,
    val fgHex: Long
)

object CustomizationCatalog {
    // 10 Board Themes
    val BOARD_THEMES: List<BoardThemePalette> = listOf(
        BoardThemePalette(
            id = "WALNUT_IVORY",
            titleTr = "Ceviz & Altın",
            frameOuter = Color(0xFF3E2719),
            frameInner = Color(0xFF28180E),
            cellLight = Color(0xFF5E422E),
            cellDark = Color(0xFF4F3726),
            grooveColor = Color(0xFF1D120B),
            coordText = Color(0xFFEED9B3),
            validHint = Color(0xFF38C69A),
            pathHint = Color(0xFFFFD166),
            wallPreviewValid = Color(0xFF38C69A),
            wallPreviewInvalid = Color(0xFFFF5D6C),
            goalStripColors = listOf(
                Color(0xFFFFF4DC),
                Color(0xFFFF6B7A),
                Color(0xFF38C69A),
                Color(0xFF5CA8E6)
            ),
            pawnColors = listOf(
                Color(0xFFFFF7E8),
                Color(0xFFD95362),
                Color(0xFF38C69A),
                Color(0xFF4B9CE2)
            )
        ),
        BoardThemePalette(
            id = "LIGHT_WALNUT",
            titleTr = "Açık Ceviz",
            frameOuter = Color(0xFF4A3222),
            frameInner = Color(0xFF352216),
            cellLight = Color(0xFFDAB990),
            cellDark = Color(0xFFCBA477),
            grooveColor = Color(0xFF3A2416),
            coordText = Color(0xFFF3E2C7),
            validHint = Color(0xFF1E8768),
            pathHint = Color(0xFFE5951C),
            wallPreviewValid = Color(0xFF28A77E),
            wallPreviewInvalid = Color(0xFFD93E3E),
            goalStripColors = listOf(
                Color(0xFFFAF4E8),
                Color(0xFFB33645),
                Color(0xFF2C231D),
                Color(0xFF26658C)
            ),
            pawnColors = listOf(
                Color(0xFFFAF6EE),
                Color(0xFF241E1A),
                Color(0xFF9C2E3C),
                Color(0xFF245D80)
            )
        ),
        BoardThemePalette(
            id = "SLATE_PORCELAIN",
            titleTr = "Antrasit & Porselen",
            frameOuter = Color(0xFF262D35),
            frameInner = Color(0xFF171C22),
            cellLight = Color(0xFFCFD6DC),
            cellDark = Color(0xFFB8C3CC),
            grooveColor = Color(0xFF212830),
            coordText = Color(0xFFE3E9EE),
            validHint = Color(0xFF1D8FA3),
            pathHint = Color(0xFFE58C26),
            wallPreviewValid = Color(0xFF26B38E),
            wallPreviewInvalid = Color(0xFFE64852),
            goalStripColors = listOf(
                Color(0xFF2F6DB3),
                Color(0xFFD95A36),
                Color(0xFF23272B),
                Color(0xFF2EA37B)
            ),
            pawnColors = listOf(
                Color(0xFF2F6DB3),
                Color(0xFFD95A36),
                Color(0xFF23272B),
                Color(0xFF2EA37B)
            )
        ),
        BoardThemePalette(
            id = "ROYAL_NAVY_BRASS",
            titleTr = "Lacivert & Pirinç",
            frameOuter = Color(0xFF142236),
            frameInner = Color(0xFF0C1522),
            cellLight = Color(0xFF284261),
            cellDark = Color(0xFF203650),
            grooveColor = Color(0xFF0C1624),
            coordText = Color(0xFFF0CE8B),
            validHint = Color(0xFFF0B449),
            pathHint = Color(0xFF4CE0D2),
            wallPreviewValid = Color(0xFF38C69A),
            wallPreviewInvalid = Color(0xFFFF5D6C),
            goalStripColors = listOf(
                Color(0xFFFFD166),
                Color(0xFFFF6D5A),
                Color(0xFF4CE0D2),
                Color(0xFFC090F0)
            ),
            pawnColors = listOf(
                Color(0xFFFFF2D6),
                Color(0xFFE84F5A),
                Color(0xFF4CE0D2),
                Color(0xFFAE84E0)
            )
        ),
        BoardThemePalette(
            id = "EMERALD_BEECH",
            titleTr = "Zümrüt & Kayın",
            frameOuter = Color(0xFF193F33),
            frameInner = Color(0xFF102A22),
            cellLight = Color(0xFFDFC9A3),
            cellDark = Color(0xFFCEB385),
            grooveColor = Color(0xFF1B3B30),
            coordText = Color(0xFFE2F5EE),
            validHint = Color(0xFFC47A1A),
            pathHint = Color(0xFF167A5F),
            wallPreviewValid = Color(0xFF28A77E),
            wallPreviewInvalid = Color(0xFFD9443A),
            goalStripColors = listOf(
                Color(0xFFF7F2E7),
                Color(0xFF9C303D),
                Color(0xFF2B241E),
                Color(0xFF24608A)
            ),
            pawnColors = listOf(
                Color(0xFFF9F4E8),
                Color(0xFF241E1A),
                Color(0xFFA82F3E),
                Color(0xFF225F8A)
            )
        ),
        BoardThemePalette(
            id = "AMETHYST_PALACE",
            titleTr = "Ametist Saray",
            frameOuter = Color(0xFF2B1942),
            frameInner = Color(0xFF1B0F2B),
            cellLight = Color(0xFF4C336E),
            cellDark = Color(0xFF3E285B),
            grooveColor = Color(0xFF150B21),
            coordText = Color(0xFFE6D4FF),
            validHint = Color(0xFF66F2E4),
            pathHint = Color(0xFFFFD166),
            wallPreviewValid = Color(0xFF38C69A),
            wallPreviewInvalid = Color(0xFFFF5D6C),
            goalStripColors = listOf(
                Color(0xFFFFF4DC),
                Color(0xFFFF7A90),
                Color(0xFF66F2E4),
                Color(0xFFFFD166)
            ),
            pawnColors = listOf(
                Color(0xFFFFF7E8),
                Color(0xFFFF7A90),
                Color(0xFF66F2E4),
                Color(0xFFFFD166)
            )
        ),
        BoardThemePalette(
            id = "CRIMSON_OBSIDIAN",
            titleTr = "Kızıl Obsidyen",
            frameOuter = Color(0xFF30161B),
            frameInner = Color(0xFF1B0C0F),
            cellLight = Color(0xFF422A2E),
            cellDark = Color(0xFF331F23),
            grooveColor = Color(0xFF14080B),
            coordText = Color(0xFFF7CCD2),
            validHint = Color(0xFFFFD166),
            pathHint = Color(0xFFFF6B7A),
            wallPreviewValid = Color(0xFF38C69A),
            wallPreviewInvalid = Color(0xFFFF5D6C),
            goalStripColors = listOf(
                Color(0xFFFFF2D6),
                Color(0xFFFF5D6C),
                Color(0xFF5CA8E6),
                Color(0xFF38C69A)
            ),
            pawnColors = listOf(
                Color(0xFFFFF4E0),
                Color(0xFFFF5D6C),
                Color(0xFF5CA8E6),
                Color(0xFFFFD166)
            )
        ),
        BoardThemePalette(
            id = "GLACIER_MARBLE",
            titleTr = "Buzul Mermer",
            frameOuter = Color(0xFF1B3A4B),
            frameInner = Color(0xFF102531),
            cellLight = Color(0xFFD9EEF5),
            cellDark = Color(0xFFBBDCE8),
            grooveColor = Color(0xFF214A5E),
            coordText = Color(0xFFE3F7FF),
            validHint = Color(0xFF0E7490),
            pathHint = Color(0xFFD97706),
            wallPreviewValid = Color(0xFF10B981),
            wallPreviewInvalid = Color(0xFFE11D48),
            goalStripColors = listOf(
                Color(0xFF0F172A),
                Color(0xFFE11D48),
                Color(0xFFD97706),
                Color(0xFF0284C7)
            ),
            pawnColors = listOf(
                Color(0xFF0F172A),
                Color(0xFFE11D48),
                Color(0xFF0284C7),
                Color(0xFFD97706)
            )
        ),
        BoardThemePalette(
            id = "DESERT_GOLD",
            titleTr = "Çöl Altını",
            frameOuter = Color(0xFF543C20),
            frameInner = Color(0xFF382713),
            cellLight = Color(0xFFE8CE9A),
            cellDark = Color(0xFFD6B476),
            grooveColor = Color(0xFF422D14),
            coordText = Color(0xFFFFEBC2),
            validHint = Color(0xFF1D7A5E),
            pathHint = Color(0xFFB85A14),
            wallPreviewValid = Color(0xFF26A67D),
            wallPreviewInvalid = Color(0xFFC93434),
            goalStripColors = listOf(
                Color(0xFFFFF8E8),
                Color(0xFF8C2626),
                Color(0xFF1E5F52),
                Color(0xFF2A4E7A)
            ),
            pawnColors = listOf(
                Color(0xFFFFFAF0),
                Color(0xFF2E1E12),
                Color(0xFFA82C2C),
                Color(0xFF1E6E5E)
            )
        ),
        BoardThemePalette(
            id = "NIGHT_FOREST",
            titleTr = "Gece Ormanı",
            frameOuter = Color(0xFF152B22),
            frameInner = Color(0xFF0C1B15),
            cellLight = Color(0xFF294A3B),
            cellDark = Color(0xFF1F3B2E),
            grooveColor = Color(0xFF0A1711),
            coordText = Color(0xFFCDEBD9),
            validHint = Color(0xFFFFD166),
            pathHint = Color(0xFF66F2C2),
            wallPreviewValid = Color(0xFF38C69A),
            wallPreviewInvalid = Color(0xFFFF5D6C),
            goalStripColors = listOf(
                Color(0xFFFFF4DC),
                Color(0xFFFF8C42),
                Color(0xFF66F2C2),
                Color(0xFF5CA8E6)
            ),
            pawnColors = listOf(
                Color(0xFFFFF4DC),
                Color(0xFFFF7A45),
                Color(0xFF66F2C2),
                Color(0xFFFFD166)
            )
        )
    )

    // 7 Pawn Models
    val PAWN_STYLES: List<PawnStyleOption> = listOf(
        PawnStyleOption("CLASSIC_TURNED", "Klasik Tornalı"),
        PawnStyleOption("MINIMAL_CYLINDER", "Minimal Silindir"),
        PawnStyleOption("HEX_CROWN", "Altıgen Taç"),
        PawnStyleOption("GLASS_DISC", "Cam Disk"),
        PawnStyleOption("DIAMOND_CUT", "Elmas Kesim"),
        PawnStyleOption("DOUBLE_RING", "Çift Halka"),
        PawnStyleOption("ROYAL_STAR", "Kraliyet Yıldızı")
    )

    // 8 High-Contrast Wall Styles
    val WALL_STYLES: List<WallStyleOption> = listOf(
        WallStyleOption(
            id = "ALTIN_BARIYER",
            titleTr = "Parlak Altın",
            fillLight = Color(0xFFFFD166),
            fillDark = Color(0xFFD98A1C),
            trimColor = Color(0xFFFFF3C4),
            outlineColor = Color(0xFF1E120A),
            pinColor = Color(0xFFFFF9DF)
        ),
        WallStyleOption(
            id = "YAKUT_KIRMIZI",
            titleTr = "Yakut Kırmızı",
            fillLight = Color(0xFFFF6E7D),
            fillDark = Color(0xFFC92438),
            trimColor = Color(0xFFFFD6DC),
            outlineColor = Color(0xFF26080D),
            pinColor = Color(0xFFFFECEF)
        ),
        WallStyleOption(
            id = "FILDISI_MERMER",
            titleTr = "Fildişi Mermer",
            fillLight = Color(0xFFFFF9EE),
            fillDark = Color(0xFFD6C5AA),
            trimColor = Color(0xFFFFFFFF),
            outlineColor = Color(0xFF241A12),
            pinColor = Color(0xFFF0B449)
        ),
        WallStyleOption(
            id = "TURKUAZ_CELIK",
            titleTr = "Turkuaz Çelik",
            fillLight = Color(0xFF66F2E4),
            fillDark = Color(0xFF1B9491),
            trimColor = Color(0xFFDBFFF9),
            outlineColor = Color(0xFF0A2626),
            pinColor = Color(0xFFEFFFFC)
        ),
        WallStyleOption(
            id = "AMETIST_KRISTAL",
            titleTr = "Ametist Kristal",
            fillLight = Color(0xFFD5A8FF),
            fillDark = Color(0xFF7B3FC4),
            trimColor = Color(0xFFF6ECFF),
            outlineColor = Color(0xFF240F3B),
            pinColor = Color(0xFFFFFFFF)
        ),
        WallStyleOption(
            id = "BAKIR_SERIT",
            titleTr = "Bakır Şerit",
            fillLight = Color(0xFFEDA672),
            fillDark = Color(0xFFA65524),
            trimColor = Color(0xFFFFE5D0),
            outlineColor = Color(0xFF2E1508),
            pinColor = Color(0xFFFFF2E6)
        ),
        WallStyleOption(
            id = "NEON_ZUMRUT",
            titleTr = "Parlak Zümrüt",
            fillLight = Color(0xFF5CF2B8),
            fillDark = Color(0xFF168A5C),
            trimColor = Color(0xFFE0FFF2),
            outlineColor = Color(0xFF08261A),
            pinColor = Color(0xFFFFFFFF)
        ),
        WallStyleOption(
            id = "KIZIL_ALEV",
            titleTr = "Kızıl Alev",
            fillLight = Color(0xFFFF9B54),
            fillDark = Color(0xFFC7331C),
            trimColor = Color(0xFFFFE8CC),
            outlineColor = Color(0xFF2B0B06),
            pinColor = Color(0xFFFFF2B2)
        )
    )

    // 12 Avatars
    val AVATARS: List<AvatarOption> = listOf(
        AvatarOption("avatar_walnut_pawn", "Ceviz Piyon", 0xFF4A3222, 0xFFFFD166),
        AvatarOption("avatar_brass_crown", "Altın Taç", 0xFFD98A1C, 0xFF1E120A),
        AvatarOption("avatar_emerald_wall", "Zümrüt Kale", 0xFF237D66, 0xFFE6FFF7),
        AvatarOption("avatar_burgundy_tower", "Yakut Kule", 0xFFB02B3D, 0xFFFFEAEC),
        AvatarOption("avatar_navy_compass", "Lacivert Pusula", 0xFF245573, 0xFFE8F4FF),
        AvatarOption("avatar_ebony_king", "Abanoz Şah", 0xFF231E1A, 0xFFFFD166),
        AvatarOption("avatar_sapphire_shield", "Safir Kalkan", 0xFF1D4F85, 0xFF9EE6FF),
        AvatarOption("avatar_amethyst_star", "Ametist Yıldız", 0xFF5E2B97, 0xFFF4D9FF),
        AvatarOption("avatar_golden_flame", "Altın Alev", 0xFFB84314, 0xFFFFE082),
        AvatarOption("avatar_emerald_bolt", "Zümrüt Şimşek", 0xFF104F3D, 0xFF66F2C2),
        AvatarOption("avatar_ruby_diamond", "Yakut Elmas", 0xFF7D1629, 0xFFFFB3C1),
        AvatarOption("avatar_night_moon", "Gece Ayı", 0xFF141D36, 0xFFFFE599)
    )

    fun boardTheme(id: String): BoardThemePalette =
        BOARD_THEMES.firstOrNull { it.id == id } ?: BOARD_THEMES.first()

    fun wallStyle(id: String): WallStyleOption = when (id) {
        "WALNUT_BRASS", "BRASS_BARRIER" -> WALL_STYLES.first()
        "CRIMSON_LACQUER" -> WALL_STYLES.first { it.id == "YAKUT_KIRMIZI" }
        "STONE_BLOCK" -> WALL_STYLES.first { it.id == "FILDISI_MERMER" }
        else -> WALL_STYLES.firstOrNull { it.id == id } ?: WALL_STYLES.first()
    }

    fun avatar(id: String): AvatarOption =
        AVATARS.firstOrNull { it.id == id } ?: AVATARS.first()

    fun playerColorsFor(theme: BoardThemePalette, primaryColorIndex: Int): List<Color> {
        val base = theme.pawnColors
        if (primaryColorIndex <= 0 || primaryColorIndex >= base.size) return base
        val mutable = base.toMutableList()
        val chosen = mutable.removeAt(primaryColorIndex)
        mutable.add(0, chosen)
        return mutable
    }

    data class CuratedLookPreset(
        val id: String,
        val titleTr: String,
        val subtitleTr: String,
        val uiThemeMode: String,
        val accentPaletteId: String,
        val boardThemeId: String,
        val wallStyleId: String,
        val pawnStyleId: String,
        val primaryPawnColorIndex: Int,
        val previewBg: Color,
        val previewAccent: Color
    )

    // 6 handcrafted whole-app style combinations ("Benim Önerim" signature sets)
    val CURATED_LOOK_PRESETS: List<CuratedLookPreset> = listOf(
        CuratedLookPreset(
            id = "preset_tournament_gold",
            titleTr = "Turnuva Altını",
            subtitleTr = "Ceviz & Parlak Altın • Önerilen",
            uiThemeMode = "DARK",
            accentPaletteId = "GOLD",
            boardThemeId = "WALNUT_IVORY",
            wallStyleId = "ALTIN_BARIYER",
            pawnStyleId = "CLASSIC_TURNED",
            primaryPawnColorIndex = 0,
            previewBg = Color(0xFF3E2719),
            previewAccent = Color(0xFFFFD166)
        ),
        CuratedLookPreset(
            id = "preset_royal_amethyst",
            titleTr = "Kraliyet Ametisti",
            subtitleTr = "Mor Saray & Kristal Duvar",
            uiThemeMode = "DARK",
            accentPaletteId = "AMETHYST",
            boardThemeId = "AMETHYST_PALACE",
            wallStyleId = "AMETIST_KRISTAL",
            pawnStyleId = "ROYAL_STAR",
            primaryPawnColorIndex = 0,
            previewBg = Color(0xFF2B1942),
            previewAccent = Color(0xFFD5A8FF)
        ),
        CuratedLookPreset(
            id = "preset_emerald_master",
            titleTr = "Zümrüt Usta",
            subtitleTr = "Gece Ormanı & Zümrüt Duvar",
            uiThemeMode = "DARK",
            accentPaletteId = "EMERALD",
            boardThemeId = "NIGHT_FOREST",
            wallStyleId = "NEON_ZUMRUT",
            pawnStyleId = "HEX_CROWN",
            primaryPawnColorIndex = 2,
            previewBg = Color(0xFF152B22),
            previewAccent = Color(0xFF5CF2B8)
        ),
        CuratedLookPreset(
            id = "preset_crimson_night",
            titleTr = "Kızıl Gece",
            subtitleTr = "Obsidyen & Yakut Bariyer",
            uiThemeMode = "DARK",
            accentPaletteId = "CRIMSON",
            boardThemeId = "CRIMSON_OBSIDIAN",
            wallStyleId = "YAKUT_KIRMIZI",
            pawnStyleId = "DIAMOND_CUT",
            primaryPawnColorIndex = 1,
            previewBg = Color(0xFF30161B),
            previewAccent = Color(0xFFFF6E7D)
        ),
        CuratedLookPreset(
            id = "preset_glacier_minimal",
            titleTr = "Buzul Minimal",
            subtitleTr = "Mermer & Turkuaz Çelik (Açık)",
            uiThemeMode = "LIGHT",
            accentPaletteId = "SAPPHIRE",
            boardThemeId = "GLACIER_MARBLE",
            wallStyleId = "TURKUAZ_CELIK",
            pawnStyleId = "GLASS_DISC",
            primaryPawnColorIndex = 2,
            previewBg = Color(0xFFBBDCE8),
            previewAccent = Color(0xFF1B9491)
        ),
        CuratedLookPreset(
            id = "preset_desert_legend",
            titleTr = "Çöl Efsanesi",
            subtitleTr = "Çöl Altını & Bakır Şerit (Açık)",
            uiThemeMode = "LIGHT",
            accentPaletteId = "COPPER",
            boardThemeId = "DESERT_GOLD",
            wallStyleId = "BAKIR_SERIT",
            pawnStyleId = "DOUBLE_RING",
            primaryPawnColorIndex = 0,
            previewBg = Color(0xFFD6B476),
            previewAccent = Color(0xFFA65524)
        )
    )
}

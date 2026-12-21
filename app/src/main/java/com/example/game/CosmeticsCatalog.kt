package com.example.game

import androidx.compose.runtime.Immutable

enum class CosmeticRarity(
    val labelTr: String,
    val colorHex: Long
) {
    YAYGIN("Yaygın", 0xFF9EA8B3),
    NADIR("Nadir", 0xFF5CA8E6),
    DESTANSI("Destansı", 0xFFB07CE8),
    EFSANEVI("Efsanevi", 0xFFFFB449),
    MITIK("Mitik", 0xFFFF5D6C)
}

@Immutable
data class CosmeticProgress(
    val totalMatches: Int = 0,
    val totalWins: Int = 0,
    val tournamentCups: Int = 0,
    val solvedPuzzles: Int = 0,
    val level: Int = 1,
    val bestStreak: Int = 0
)

@Immutable
data class UnlockRequirement(
    val requiredMatches: Int = 0,
    val requiredWins: Int = 0,
    val requiredCups: Int = 0,
    val requiredPuzzles: Int = 0,
    val requiredLevel: Int = 0,
    val requiredStreak: Int = 0
) {
    val isFree: Boolean
        get() = requiredMatches == 0 &&
            requiredWins == 0 &&
            requiredCups == 0 &&
            requiredPuzzles == 0 &&
            requiredLevel == 0 &&
            requiredStreak == 0

    fun isSatisfiedBy(p: CosmeticProgress): Boolean =
        p.totalMatches >= requiredMatches &&
            p.totalWins >= requiredWins &&
            p.tournamentCups >= requiredCups &&
            p.solvedPuzzles >= requiredPuzzles &&
            p.level >= requiredLevel &&
            p.bestStreak >= requiredStreak

    fun overallProgress(p: CosmeticProgress): Float {
        if (isFree) return 1f
        val parts = mutableListOf<Float>()
        if (requiredMatches > 0) parts.add((p.totalMatches.toFloat() / requiredMatches).coerceIn(0f, 1f))
        if (requiredWins > 0) parts.add((p.totalWins.toFloat() / requiredWins).coerceIn(0f, 1f))
        if (requiredCups > 0) parts.add((p.tournamentCups.toFloat() / requiredCups).coerceIn(0f, 1f))
        if (requiredPuzzles > 0) parts.add((p.solvedPuzzles.toFloat() / requiredPuzzles).coerceIn(0f, 1f))
        if (requiredLevel > 0) parts.add((p.level.toFloat() / requiredLevel).coerceIn(0f, 1f))
        if (requiredStreak > 0) parts.add((p.bestStreak.toFloat() / requiredStreak).coerceIn(0f, 1f))
        return if (parts.isEmpty()) 1f else parts.average().toFloat()
    }

    fun summaryBadges(p: CosmeticProgress): List<Pair<String, Boolean>> {
        val list = mutableListOf<Pair<String, Boolean>>()
        if (requiredMatches > 0) list.add("${p.totalMatches}/$requiredMatches maç" to (p.totalMatches >= requiredMatches))
        if (requiredWins > 0) list.add("${p.totalWins}/$requiredWins zafer" to (p.totalWins >= requiredWins))
        if (requiredCups > 0) list.add("${p.tournamentCups}/$requiredCups kupa" to (p.tournamentCups >= requiredCups))
        if (requiredPuzzles > 0) list.add("${p.solvedPuzzles}/$requiredPuzzles bulmaca" to (p.solvedPuzzles >= requiredPuzzles))
        if (requiredLevel > 0) list.add("Sv. ${p.level}/$requiredLevel" to (p.level >= requiredLevel))
        if (requiredStreak > 0) list.add("${p.bestStreak}/$requiredStreak seri" to (p.bestStreak >= requiredStreak))
        return list
    }

    fun shortRequirementText(): String {
        if (isFree) return "Başlangıç"
        val parts = mutableListOf<String>()
        if (requiredMatches > 0) parts.add("$requiredMatches maç")
        if (requiredWins > 0) parts.add("$requiredWins zafer")
        if (requiredCups > 0) parts.add("$requiredCups kupa")
        if (requiredPuzzles > 0) parts.add("$requiredPuzzles bulmaca")
        if (requiredLevel > 0) parts.add("Sv. $requiredLevel")
        if (requiredStreak > 0) parts.add("$requiredStreak seri")
        return parts.joinToString(" • ")
    }
}

@Immutable
data class ProfileFrameOption(
    val id: String,
    val titleTr: String,
    val descriptionTr: String,
    val rarity: CosmeticRarity,
    val requirement: UnlockRequirement,
    val primaryHex: Long,
    val secondaryHex: Long,
    val animated: Boolean = false
) {
    val requiredMatches: Int get() = requirement.requiredMatches
}

@Immutable
data class PawnAuraOption(
    val id: String,
    val titleTr: String,
    val descriptionTr: String,
    val rarity: CosmeticRarity,
    val requirement: UnlockRequirement,
    val primaryHex: Long,
    val secondaryHex: Long
) {
    val requiredMatches: Int get() = requirement.requiredMatches
}

@Immutable
data class MoveAnimOption(
    val id: String,
    val titleTr: String,
    val descriptionTr: String,
    val rarity: CosmeticRarity,
    val requirement: UnlockRequirement,
    val accentHex: Long
) {
    val requiredMatches: Int get() = requirement.requiredMatches
}

@Immutable
data class WallEffectOption(
    val id: String,
    val titleTr: String,
    val descriptionTr: String,
    val rarity: CosmeticRarity,
    val requirement: UnlockRequirement,
    val accentHex: Long
) {
    val requiredMatches: Int get() = requirement.requiredMatches
}

@Immutable
data class PlayerTitleOption(
    val id: String,
    val titleTr: String,
    val descriptionTr: String,
    val rarity: CosmeticRarity,
    val requirement: UnlockRequirement,
    val accentHex: Long
)

object CosmeticsCatalog {

    // 20 Profile Frames
    val PROFILE_FRAMES: List<ProfileFrameOption> = listOf(
        ProfileFrameOption("frame_classic", "Standart Ceviz", "Klasik temiz oyun çerçevesi.", CosmeticRarity.YAYGIN, UnlockRequirement(), 0xFF6B5340, 0xFF3E2E22),
        ProfileFrameOption("frame_copper", "Bakır Çember", "İlk ısınma mücadelelerinin sıcak bakır halkası.", CosmeticRarity.YAYGIN, UnlockRequirement(requiredMatches = 5, requiredWins = 2), 0xFFD98B5F, 0xFF6E3B1E),
        ProfileFrameOption("frame_bronze", "Bronz Hale", "Kararlı oyuncuların sıcak bronz halkası.", CosmeticRarity.YAYGIN, UnlockRequirement(requiredMatches = 10, requiredWins = 4), 0xFFCD8B52, 0xFF7D4B24),
        ProfileFrameOption("frame_amber_line", "Kehribar Çizgi", "İnce ve parlak kehribar kenar çizgisi.", CosmeticRarity.YAYGIN, UnlockRequirement(requiredMatches = 18, requiredWins = 8), 0xFFF2B649, 0xFF8C5314),
        ProfileFrameOption("frame_obsidian", "Obsidyen Kenar", "Karanlık ve keskin granit parıltısı.", CosmeticRarity.YAYGIN, UnlockRequirement(requiredMatches = 26, requiredWins = 12), 0xFF8C96A4, 0xFF23272E),
        ProfileFrameOption("frame_emerald", "Zümrüt Yaprak", "Çift çizgili dönen zümrüt çerçeve.", CosmeticRarity.NADIR, UnlockRequirement(requiredMatches = 36, requiredWins = 16), 0xFF38C69A, 0xFF156E53, true),
        ProfileFrameOption("frame_sapphire", "Safir Dalga", "Akıcı dönen safir ışık halkası.", CosmeticRarity.NADIR, UnlockRequirement(requiredMatches = 48, requiredWins = 22, requiredPuzzles = 4), 0xFF5CA8E6, 0xFF1D4F85, true),
        ProfileFrameOption("frame_deep_sea", "Derin Deniz", "Koyu mavi ve turkuaz dönen akıntı halkası.", CosmeticRarity.NADIR, UnlockRequirement(requiredMatches = 62, requiredWins = 28, requiredPuzzles = 6), 0xFF3CC4D6, 0xFF133A5C, true),
        ProfileFrameOption("frame_glacier", "Buzul Kristal", "Soğuk turkuaz ve elmas parlaklığında halka.", CosmeticRarity.NADIR, UnlockRequirement(requiredMatches = 78, requiredWins = 36, requiredLevel = 7), 0xFF8CE8F5, 0xFF2E6F9E, true),
        ProfileFrameOption("frame_amethyst", "Karanlık Ametist", "Gizemli mor ışık yörüngesi.", CosmeticRarity.DESTANSI, UnlockRequirement(requiredMatches = 95, requiredWins = 45, requiredPuzzles = 9), 0xFFB07CE8, 0xFF4B217A, true),
        ProfileFrameOption("frame_ruby", "Yakut Kor", "Canlı yakut ve amber nabız çerçevesi.", CosmeticRarity.DESTANSI, UnlockRequirement(requiredMatches = 115, requiredWins = 55, requiredStreak = 3), 0xFFFF5D6C, 0xFFFFB449, true),
        ProfileFrameOption("frame_crimson_sun", "Kızıl Güneş", "Karanlık ufukta parlayan kor çemberi.", CosmeticRarity.DESTANSI, UnlockRequirement(requiredMatches = 135, requiredWins = 65, requiredPuzzles = 11), 0xFFFF4D4D, 0xFFFFA62B, true),
        ProfileFrameOption("frame_lava", "Lav Damarı", "Sıcak kor ve obsidyen çift halkası.", CosmeticRarity.DESTANSI, UnlockRequirement(requiredMatches = 160, requiredWins = 78, requiredCups = 1), 0xFFFF7A33, 0xFF8F1D14, true),
        ProfileFrameOption("frame_gold", "Altın Şampiyon", "Turnuva parlaklığında altın taç çerçevesi.", CosmeticRarity.EFSANEVI, UnlockRequirement(requiredMatches = 185, requiredWins = 92, requiredCups = 1, requiredLevel = 12), 0xFFFFD166, 0xFFD98A1C, true),
        ProfileFrameOption("frame_nightstar", "Gece Yıldızı", "Derin lacivert üzerinde dönen yıldız ışığı.", CosmeticRarity.EFSANEVI, UnlockRequirement(requiredMatches = 215, requiredWins = 108, requiredPuzzles = 14, requiredStreak = 4), 0xFFFFE599, 0xFF1F306E, true),
        ProfileFrameOption("frame_emerald_dragon", "Zümrüt Ejder", "Efsanevi çift katmanlı zümrüt-altın mühür.", CosmeticRarity.EFSANEVI, UnlockRequirement(requiredMatches = 250, requiredWins = 125, requiredCups = 2), 0xFF34F5B5, 0xFFFFD166, true),
        ProfileFrameOption("frame_royal_velvet", "Kraliyet Kadifesi", "Mor ve saf altından oluşan asil çift halka.", CosmeticRarity.EFSANEVI, UnlockRequirement(requiredMatches = 285, requiredWins = 145, requiredCups = 3, requiredLevel = 17), 0xFFC792EA, 0xFFFFD166, true),
        ProfileFrameOption("frame_prism", "Kraliyet Prizması", "Gerçek ustalara özel dönen prizma aurası.", CosmeticRarity.MITIK, UnlockRequirement(requiredMatches = 325, requiredWins = 165, requiredCups = 3, requiredLevel = 20), 0xFFFFD166, 0xFF4CE0D2, true),
        ProfileFrameOption("frame_supernova", "Süpernova", "Çok renkli yıldız patlaması çerçevesi.", CosmeticRarity.MITIK, UnlockRequirement(requiredMatches = 380, requiredWins = 195, requiredCups = 4, requiredPuzzles = 16, requiredStreak = 5), 0xFF66F2E4, 0xFFFF5D6C, true),
        ProfileFrameOption("frame_eternal", "Ebedi Efsane", "Tahtanın zirvesindeki nihai mitik çerçeve.", CosmeticRarity.MITIK, UnlockRequirement(requiredMatches = 450, requiredWins = 230, requiredCups = 6, requiredPuzzles = 18, requiredLevel = 28), 0xFFFF5D6C, 0xFFFFE680, true)
    )

    // 20 Pawn Auras
    val PAWN_AURAS: List<PawnAuraOption> = listOf(
        PawnAuraOption("aura_none", "Sade", "Ekstra piyon aurası yok, saf tahta görünümü.", CosmeticRarity.YAYGIN, UnlockRequirement(), 0xFFBCAFA0, 0xFF6B5849),
        PawnAuraOption("aura_earth_dust", "Toprak Tozu", "Piyonun çevresinde hafif sıcak halka.", CosmeticRarity.YAYGIN, UnlockRequirement(requiredMatches = 5, requiredWins = 2), 0xFFC29E78, 0xFF6E5338),
        PawnAuraOption("aura_pulse_gold", "Altın Nabız", "Sıran geldiğinde sıcak altın ışık halkası.", CosmeticRarity.YAYGIN, UnlockRequirement(requiredMatches = 12, requiredWins = 5), 0xFFFFD166, 0xFFD98A1C),
        PawnAuraOption("aura_silver_mist", "Gümüş Sis", "Sakin nefes alan gümüş duman halkası.", CosmeticRarity.YAYGIN, UnlockRequirement(requiredMatches = 20, requiredWins = 9), 0xFFD8DEE9, 0xFF6C7A89),
        PawnAuraOption("aura_gold_leaf", "Altın Yaprak", "Yavaşça süzülen altın ışık noktaları.", CosmeticRarity.YAYGIN, UnlockRequirement(requiredMatches = 28, requiredWins = 13), 0xFFE6C273, 0xFF8C6720),
        PawnAuraOption("aura_amber_spark", "Amber Kıvılcım", "Sıcak kehribar kıvılcımlarından oluşan yörünge.", CosmeticRarity.NADIR, UnlockRequirement(requiredMatches = 38, requiredWins = 18), 0xFFFFB449, 0xFFFFE8B3),
        PawnAuraOption("aura_emerald_wind", "Zümrüt Rüzgâr", "Piyonun etrafında dönen zümrüt parçacıkları.", CosmeticRarity.NADIR, UnlockRequirement(requiredMatches = 52, requiredWins = 24, requiredPuzzles = 4), 0xFF38C69A, 0xFFCFF7EA),
        PawnAuraOption("aura_frost", "Buz Kristali", "Dönen turkuaz elmas halkası.", CosmeticRarity.NADIR, UnlockRequirement(requiredMatches = 68, requiredWins = 32, requiredLevel = 7), 0xFF66F2E4, 0xFF3D9BE9),
        PawnAuraOption("aura_ocean_tide", "Okyanus Dalgası", "Derin mavi çift parçacık yörüngesi.", CosmeticRarity.NADIR, UnlockRequirement(requiredMatches = 84, requiredWins = 40, requiredPuzzles = 7), 0xFF4BA3E3, 0xFFB8E4FF),
        PawnAuraOption("aura_amethyst_vortex", "Ametist Girdap", "Mor enerjili sarmal yörünge halkası.", CosmeticRarity.DESTANSI, UnlockRequirement(requiredMatches = 102, requiredWins = 48, requiredPuzzles = 9), 0xFFB07CE8, 0xFF7038B8),
        PawnAuraOption("aura_fire_ring", "Ateş Halkası", "Çift katmanlı sıcak yakut ve amber nabız.", CosmeticRarity.DESTANSI, UnlockRequirement(requiredMatches = 122, requiredWins = 58, requiredStreak = 3), 0xFFFF6B7A, 0xFFFFB449),
        PawnAuraOption("aura_blood_moon", "Kanlı Ay", "Koyu kızıl tutulma ve dış hale halkası.", CosmeticRarity.DESTANSI, UnlockRequirement(requiredMatches = 144, requiredWins = 70, requiredCups = 1), 0xFFE63946, 0xFF5A0B18),
        PawnAuraOption("aura_plasma_ring", "Plazma Çemberi", "Yüksek enerjili mor-turkuaz şok halkası.", CosmeticRarity.DESTANSI, UnlockRequirement(requiredMatches = 166, requiredWins = 80, requiredPuzzles = 12), 0xFF66F2E4, 0xFFB07CE8),
        PawnAuraOption("aura_star_orbit", "Yıldız Yörüngesi", "Piyon çevresinde süzülen 3 parlak altın yıldız.", CosmeticRarity.EFSANEVI, UnlockRequirement(requiredMatches = 192, requiredWins = 95, requiredLevel = 13), 0xFFFFD166, 0xFFFFF4DC),
        PawnAuraOption("aura_storm_circle", "Fırtına Çemberi", "Mavi elektrik ve rüzgâr arkları.", CosmeticRarity.EFSANEVI, UnlockRequirement(requiredMatches = 220, requiredWins = 110, requiredPuzzles = 14, requiredStreak = 4), 0xFF63D2FF, 0xFF2B6CB0),
        PawnAuraOption("aura_phoenix", "Anka Alevi", "Yükselen altın-kızıl efsane kanat halkası.", CosmeticRarity.EFSANEVI, UnlockRequirement(requiredMatches = 252, requiredWins = 128, requiredCups = 2), 0xFFFF8C42, 0xFFFFE066),
        PawnAuraOption("aura_eternal_sun", "Ebedi Güneş", "Kraliyet altını ve beyaz ışınlardan doğan hale.", CosmeticRarity.EFSANEVI, UnlockRequirement(requiredMatches = 285, requiredWins = 145, requiredCups = 3), 0xFFFFE066, 0xFFFF9F1C),
        PawnAuraOption("aura_crown_prism", "Gölge Taç", "Altın ve turkuaz dönen büyükusta aurası.", CosmeticRarity.MITIK, UnlockRequirement(requiredMatches = 325, requiredWins = 165, requiredCups = 3, requiredLevel = 20), 0xFFFFD166, 0xFF66F2E4),
        PawnAuraOption("aura_nebula_crown", "Nebula Tacı", "Derin uzay moru ve yıldız kümesi halkası.", CosmeticRarity.MITIK, UnlockRequirement(requiredMatches = 385, requiredWins = 198, requiredCups = 4, requiredPuzzles = 16, requiredStreak = 5), 0xFFFF6B7A, 0xFF66F2E4),
        PawnAuraOption("aura_cosmic_galaxy", "Kozmik Galaksi", "Çoklu yıldız ve prizma halkalı mitik taht aurası.", CosmeticRarity.MITIK, UnlockRequirement(requiredMatches = 460, requiredWins = 235, requiredCups = 6, requiredPuzzles = 18, requiredLevel = 28), 0xFFB07CE8, 0xFF66F2E4)
    )

    // 14 Move Animations
    val MOVE_ANIMATIONS: List<MoveAnimOption> = listOf(
        MoveAnimOption("anim_classic", "Klasik Kayma", "Turnuva tarzı pürüzsüz ve net kayma.", CosmeticRarity.YAYGIN, UnlockRequirement(), 0xFFBCAFA0),
        MoveAnimOption("anim_bounce", "Yaylı Zıplama", "Piyon havalanıp hedefe yumuşak iniş yapar.", CosmeticRarity.YAYGIN, UnlockRequirement(requiredMatches = 12, requiredWins = 5), 0xFFFFD166),
        MoveAnimOption("anim_frost_slide", "Buzul Kayma", "Serin buz mavisi ince süzülme izi.", CosmeticRarity.YAYGIN, UnlockRequirement(requiredMatches = 24, requiredWins = 10), 0xFF8CE8F5),
        MoveAnimOption("anim_trail", "Işık İzi", "Kalkış ve varış karesi arasında sönümlenen iz.", CosmeticRarity.NADIR, UnlockRequirement(requiredMatches = 38, requiredWins = 18, requiredPuzzles = 4), 0xFF38C69A),
        MoveAnimOption("anim_shadow_step", "Gölge İz", "Karanlık mor yankılarla sessiz geçiş.", CosmeticRarity.NADIR, UnlockRequirement(requiredMatches = 56, requiredWins = 26), 0xFFB07CE8),
        MoveAnimOption("anim_ripple", "Dalga Yankısı", "Varış karesinde genişleyen zarif halka.", CosmeticRarity.DESTANSI, UnlockRequirement(requiredMatches = 78, requiredWins = 38, requiredPuzzles = 7), 0xFF5CA8E6),
        MoveAnimOption("anim_double_echo", "Çift Yankı", "Varışta iç içe açılan çift enerji dalgası.", CosmeticRarity.DESTANSI, UnlockRequirement(requiredMatches = 105, requiredWins = 50, requiredStreak = 3), 0xFF66F2E4),
        MoveAnimOption("anim_emerald_flash", "Zümrüt Sıçrama", "Parlak zümrüt halkalı çevik iniş.", CosmeticRarity.DESTANSI, UnlockRequirement(requiredMatches = 132, requiredWins = 64, requiredPuzzles = 10), 0xFF34F5B5),
        MoveAnimOption("anim_golden_tail", "Altın Kuyruk", "Kuyruklu yıldız gibi parlayan altın iz.", CosmeticRarity.EFSANEVI, UnlockRequirement(requiredMatches = 165, requiredWins = 82, requiredCups = 1), 0xFFFFD166),
        MoveAnimOption("anim_spark", "Yıldırım Sıçraması", "Hızlı geçiş ve varışta parlak kıvılcım saçılması.", CosmeticRarity.EFSANEVI, UnlockRequirement(requiredMatches = 200, requiredWins = 100, requiredLevel = 14), 0xFFFF6B7A),
        MoveAnimOption("anim_starburst", "Yıldız Patlaması", "Merkezden saçılan parlak beyaz-altın yıldızlar.", CosmeticRarity.EFSANEVI, UnlockRequirement(requiredMatches = 240, requiredWins = 120, requiredCups = 2, requiredPuzzles = 14), 0xFFFFE599),
        MoveAnimOption("anim_meteor", "Meteor İnişi", "Turuncu ateş izi ve çarpma kıvılcımları.", CosmeticRarity.MITIK, UnlockRequirement(requiredMatches = 290, requiredWins = 148, requiredCups = 3, requiredPuzzles = 15), 0xFFFF7A33),
        MoveAnimOption("anim_prism_wave", "Prizma Dalga", "Renk değiştiren çoklu halka ve yıldız izi.", CosmeticRarity.MITIK, UnlockRequirement(requiredMatches = 350, requiredWins = 178, requiredCups = 4, requiredLevel = 22), 0xFF4CE0D2),
        MoveAnimOption("anim_cosmic_blink", "Kozmik Işınlanma", "Efsanevi mor-altın çoklu şok dalgası.", CosmeticRarity.MITIK, UnlockRequirement(requiredMatches = 420, requiredWins = 215, requiredCups = 5, requiredPuzzles = 18), 0xFFB07CE8)
    )

    // 14 Wall Effects
    val WALL_EFFECTS: List<WallEffectOption> = listOf(
        WallEffectOption("wall_fx_clean", "Standart", "Sade ve net duvar yerleşimi.", CosmeticRarity.YAYGIN, UnlockRequirement(), 0xFFBCAFA0),
        WallEffectOption("wall_fx_copper", "Bakır Kıvılcım", "Hafif sıcak bakır toz sıçraması.", CosmeticRarity.YAYGIN, UnlockRequirement(requiredMatches = 10, requiredWins = 4), 0xFFD98B5F),
        WallEffectOption("wall_fx_gold", "Altın Kıvılcım", "Duvar oturduğunda altın kıvılcım patlaması.", CosmeticRarity.YAYGIN, UnlockRequirement(requiredMatches = 22, requiredWins = 10), 0xFFFFD166),
        WallEffectOption("wall_fx_sapphire", "Safir Kilit", "Mavi kristal kenar parlaması.", CosmeticRarity.NADIR, UnlockRequirement(requiredMatches = 38, requiredWins = 18, requiredPuzzles = 4), 0xFF5CA8E6),
        WallEffectOption("wall_fx_emerald", "Zümrüt Dalga", "Duvar boyunca yayılan zümrüt şok halkası.", CosmeticRarity.NADIR, UnlockRequirement(requiredMatches = 58, requiredWins = 28), 0xFF38C69A),
        WallEffectOption("wall_fx_amethyst", "Ametist Mühür", "Mor mühür halkası ve parlayan tozlar.", CosmeticRarity.DESTANSI, UnlockRequirement(requiredMatches = 82, requiredWins = 40, requiredPuzzles = 7), 0xFFB07CE8),
        WallEffectOption("wall_fx_ice_crack", "Buz Çatlağı", "Keskin buz mavisi ışın yayılımı.", CosmeticRarity.DESTANSI, UnlockRequirement(requiredMatches = 108, requiredWins = 52, requiredStreak = 3), 0xFF8CE8F5),
        WallEffectOption("wall_fx_ruby_sweep", "Yakut Tarama", "Duvar boyunca kayan keskin yakut ışık.", CosmeticRarity.DESTANSI, UnlockRequirement(requiredMatches = 138, requiredWins = 68, requiredPuzzles = 10), 0xFFFF5D6C),
        WallEffectOption("wall_fx_ember", "Alev Mührü", "Sıcak yakut-altın kor parıltısı.", CosmeticRarity.EFSANEVI, UnlockRequirement(requiredMatches = 172, requiredWins = 85, requiredCups = 1), 0xFFFF6B7A),
        WallEffectOption("wall_fx_lightning", "Şimşek Hattı", "Duvar boyunca çakan beyaz-mavi enerji.", CosmeticRarity.EFSANEVI, UnlockRequirement(requiredMatches = 208, requiredWins = 105, requiredLevel = 14), 0xFF63D2FF),
        WallEffectOption("wall_fx_golden_wave", "Altın Şok", "Çift genişleyen parlak altın halka.", CosmeticRarity.EFSANEVI, UnlockRequirement(requiredMatches = 248, requiredWins = 125, requiredCups = 2, requiredPuzzles = 14), 0xFFFFD166),
        WallEffectOption("wall_fx_royal", "Kraliyet Işığı", "Yeni duvar üzerinde kayan parlak ışık taraması.", CosmeticRarity.MITIK, UnlockRequirement(requiredMatches = 295, requiredWins = 150, requiredCups = 3, requiredPuzzles = 15), 0xFF66F2E4),
        WallEffectOption("wall_fx_cosmic", "Kozmik Bariyer", "Prizma tarama ve yıldız patlamalı mitik efekt.", CosmeticRarity.MITIK, UnlockRequirement(requiredMatches = 355, requiredWins = 180, requiredCups = 4, requiredLevel = 22), 0xFFFFD166),
        WallEffectOption("wall_fx_eternal_seal", "Ebedi Mühür", "Kraliyet bariyerlerinin en nadir çoklu dalga mührü.", CosmeticRarity.MITIK, UnlockRequirement(requiredMatches = 430, requiredWins = 220, requiredCups = 5, requiredPuzzles = 18), 0xFFFF5D6C)
    )

    // 14 Player Prestige Titles
    val PLAYER_TITLES: List<PlayerTitleOption> = listOf(
        PlayerTitleOption("title_novice", "Acemi Yolcu", "Tahtadaki ilk adımlar.", CosmeticRarity.YAYGIN, UnlockRequirement(), 0xFF9EA8B3),
        PlayerTitleOption("title_iron_will", "Çelik İrade", "Vazgeçmeden mücadele edenlere özel.", CosmeticRarity.YAYGIN, UnlockRequirement(requiredMatches = 10, requiredWins = 4), 0xFFCD8B52),
        PlayerTitleOption("title_hunter", "Koridor Avcısı", "Rakibini her adımda sıkıştıran stratejist.", CosmeticRarity.YAYGIN, UnlockRequirement(requiredMatches = 22, requiredWins = 10), 0xFF38C69A),
        PlayerTitleOption("title_puzzle_mind", "Bulmaca Bilgesi", "Taktik zekâsını kanıtlayan oyuncu.", CosmeticRarity.NADIR, UnlockRequirement(requiredPuzzles = 6, requiredWins = 12), 0xFF5CA8E6),
        PlayerTitleOption("title_wall_architect", "Duvar Mimarı", "İnce hesaplı bariyer ustası.", CosmeticRarity.NADIR, UnlockRequirement(requiredMatches = 45, requiredWins = 22, requiredLevel = 6), 0xFF66F2E4),
        PlayerTitleOption("title_streak_master", "Seri Fatihi", "Üst üste zaferlerin sahibi.", CosmeticRarity.DESTANSI, UnlockRequirement(requiredMatches = 65, requiredStreak = 3, requiredWins = 30), 0xFFB07CE8),
        PlayerTitleOption("title_cup_warrior", "Turnuva Savaşçısı", "Kupa finallerinde ter döken savaşçı.", CosmeticRarity.DESTANSI, UnlockRequirement(requiredCups = 1, requiredWins = 40), 0xFFFFB449),
        PlayerTitleOption("title_shadow_tactician", "Gölge Taktisyen", "Sessiz ve ölümcül hamlelerin ustası.", CosmeticRarity.DESTANSI, UnlockRequirement(requiredMatches = 110, requiredWins = 55, requiredPuzzles = 10), 0xFFC792EA),
        PlayerTitleOption("title_golden_citadel", "Altın Kale", "Geçilmesi imkânsız duvarların komutanı.", CosmeticRarity.EFSANEVI, UnlockRequirement(requiredMatches = 160, requiredWins = 80, requiredCups = 2), 0xFFFFD166),
        PlayerTitleOption("title_puzzle_king", "Bulmaca Kralı", "Tüm taktik testleri çözen dahi.", CosmeticRarity.EFSANEVI, UnlockRequirement(requiredPuzzles = 18, requiredWins = 90), 0xFFFFE599),
        PlayerTitleOption("title_unstoppable", "Durdurulamaz", "Büyük zafer serilerinin efsanesi.", CosmeticRarity.EFSANEVI, UnlockRequirement(requiredMatches = 230, requiredWins = 120, requiredStreak = 5), 0xFFFF6B7A),
        PlayerTitleOption("title_grandmaster", "Büyükusta", "Tahtada adını altın harflerle yazdıran usta.", CosmeticRarity.MITIK, UnlockRequirement(requiredMatches = 300, requiredWins = 155, requiredCups = 3, requiredLevel = 20), 0xFFFFD166),
        PlayerTitleOption("title_board_sovereign", "Tahtanın Hükümdarı", "Tüm rakiplere hükmeden efsanevi isim.", CosmeticRarity.MITIK, UnlockRequirement(requiredMatches = 380, requiredWins = 195, requiredCups = 5, requiredLevel = 25), 0xFF4CE0D2),
        PlayerTitleOption("title_immortal", "Ölümsüz Efsane", "Oyundaki en zor kazanılan nihai ünvan.", CosmeticRarity.MITIK, UnlockRequirement(requiredMatches = 480, requiredWins = 250, requiredCups = 6, requiredPuzzles = 18, requiredLevel = 30, requiredStreak = 6), 0xFFFF5D6C)
    )

    fun profileFrame(id: String): ProfileFrameOption =
        PROFILE_FRAMES.firstOrNull { it.id == id } ?: PROFILE_FRAMES.first()

    fun pawnAura(id: String): PawnAuraOption =
        PAWN_AURAS.firstOrNull { it.id == id } ?: PAWN_AURAS.first()

    fun moveAnim(id: String): MoveAnimOption =
        MOVE_ANIMATIONS.firstOrNull { it.id == id } ?: MOVE_ANIMATIONS.first()

    fun wallEffect(id: String): WallEffectOption =
        WALL_EFFECTS.firstOrNull { it.id == id } ?: WALL_EFFECTS.first()

    fun playerTitle(id: String): PlayerTitleOption =
        PLAYER_TITLES.firstOrNull { it.id == id } ?: PLAYER_TITLES.first()

    fun isFrameUnlocked(frame: ProfileFrameOption, progress: CosmeticProgress): Boolean =
        frame.requirement.isSatisfiedBy(progress)

    fun isAuraUnlocked(aura: PawnAuraOption, progress: CosmeticProgress): Boolean =
        aura.requirement.isSatisfiedBy(progress)

    fun isMoveAnimUnlocked(anim: MoveAnimOption, progress: CosmeticProgress): Boolean =
        anim.requirement.isSatisfiedBy(progress)

    fun isWallEffectUnlocked(fx: WallEffectOption, progress: CosmeticProgress): Boolean =
        fx.requirement.isSatisfiedBy(progress)

    fun isTitleUnlocked(title: PlayerTitleOption, progress: CosmeticProgress): Boolean =
        title.requirement.isSatisfiedBy(progress)

    fun unlockedCount(progress: CosmeticProgress): Int {
        return PROFILE_FRAMES.count { it.requirement.isSatisfiedBy(progress) } +
            PAWN_AURAS.count { it.requirement.isSatisfiedBy(progress) } +
            MOVE_ANIMATIONS.count { it.requirement.isSatisfiedBy(progress) } +
            WALL_EFFECTS.count { it.requirement.isSatisfiedBy(progress) } +
            PLAYER_TITLES.count { it.requirement.isSatisfiedBy(progress) }
    }

    fun unlockedCount(totalMatches: Int): Int =
        unlockedCount(CosmeticProgress(totalMatches = totalMatches))

    fun totalCount(): Int =
        PROFILE_FRAMES.size + PAWN_AURAS.size + MOVE_ANIMATIONS.size + WALL_EFFECTS.size + PLAYER_TITLES.size

    fun newlyUnlockedTitles(prev: CosmeticProgress, next: CosmeticProgress): List<String> {
        val list = mutableListOf<String>()
        PROFILE_FRAMES.filter { !it.requirement.isSatisfiedBy(prev) && it.requirement.isSatisfiedBy(next) }
            .forEach { list.add("Çerçeve: ${it.titleTr}") }
        PAWN_AURAS.filter { !it.requirement.isSatisfiedBy(prev) && it.requirement.isSatisfiedBy(next) }
            .forEach { list.add("Aura: ${it.titleTr}") }
        MOVE_ANIMATIONS.filter { !it.requirement.isSatisfiedBy(prev) && it.requirement.isSatisfiedBy(next) }
            .forEach { list.add("Hareket: ${it.titleTr}") }
        WALL_EFFECTS.filter { !it.requirement.isSatisfiedBy(prev) && it.requirement.isSatisfiedBy(next) }
            .forEach { list.add("Duvar Efekti: ${it.titleTr}") }
        PLAYER_TITLES.filter { !it.requirement.isSatisfiedBy(prev) && it.requirement.isSatisfiedBy(next) }
            .forEach { list.add("Ünvan: ${it.titleTr}") }
        return list
    }

    fun newlyUnlockedTitles(prevMatches: Int, nextMatches: Int): List<String> =
        newlyUnlockedTitles(
            CosmeticProgress(totalMatches = prevMatches),
            CosmeticProgress(totalMatches = nextMatches)
        )
}

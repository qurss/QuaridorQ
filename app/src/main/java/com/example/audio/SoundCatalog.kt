package com.example.audio

import androidx.compose.runtime.Immutable

enum class SoundTheme(
    val id: String,
    val labelTr: String,
    val descriptionTr: String
) {
    WOOD("WOOD", "Klasik Ahşap", "Sıcak ceviz tahta ve ahşap taş tınıları"),
    CRYSTAL("CRYSTAL", "Kristal", "Berrak cam ve çan harmonikleri"),
    SOFT("SOFT", "Yumuşak", "Rahatlatıcı gece modu marimba tonları"),
    BRASS("BRASS", "Bakır Turnuva", "Metalik pirinç ve saat hassasiyeti"),
    NIGHT("NIGHT", "Gece Lo-Fi", "Derin baslı sakin ambient dokunuşlar"),
    HARP("HARP", "Efsanevi Arp", "Zengin telli ve büyülü akor yankıları");

    companion object {
        fun fromId(id: String): SoundTheme =
            entries.firstOrNull { it.id.equals(id, ignoreCase = true) } ?: WOOD
    }
}

enum class SoundCue(
    val labelTr: String,
    val categoryTr: String
) {
    // Gameplay: Pawns & Walls
    PAWN_MOVE("Piyon Adımı", "Hamle ve Duvar"),
    JUMP_OVER("Düz Zıplama", "Hamle ve Duvar"),
    DIAGONAL_JUMP("Çapraz Geçiş", "Hamle ve Duvar"),
    WALL_PREVIEW("Duvar Önizleme", "Hamle ve Duvar"),
    WALL_PLACE("Duvar Yerleştirme", "Hamle ve Duvar"),
    WALL_ROTATE("Duvar Döndürme", "Hamle ve Duvar"),
    WALL_CANCEL("Duvar İptali", "Hamle ve Duvar"),
    INVALID_MOVE("Geçersiz Hamle", "Hamle ve Duvar"),

    // Controls & UI
    MODE_PAWN("Piyon Modu", "Arayüz ve Kontroller"),
    MODE_WALL("Duvar Modu", "Arayüz ve Kontroller"),
    BUTTON_CLICK("Buton Tıkı", "Arayüz ve Kontroller"),
    TAB_PLAY("Sekme: Oyna", "Arayüz ve Kontroller"),
    TAB_SOCIAL("Sekme: Sosyal", "Arayüz ve Kontroller"),
    TAB_LEADERBOARD("Sekme: Sıralama", "Arayüz ve Kontroller"),
    TAB_PROFILE("Sekme: Profil", "Arayüz ve Kontroller"),
    TAB_SETTINGS("Sekme: Ayarlar", "Arayüz ve Kontroller"),
    SHEET_OPEN("Ekran Açılışı", "Arayüz ve Kontroller"),
    SHEET_CLOSE("Ekran Kapanışı", "Arayüz ve Kontroller"),
    TOGGLE_ON("Ayar Açık", "Arayüz ve Kontroller"),
    TOGGLE_OFF("Ayar Kapalı", "Arayüz ve Kontroller"),
    THEME_APPLY("Tema Uygulandı", "Arayüz ve Kontroller"),
    BOARD_FLIP("Tahta Çevirme", "Arayüz ve Kontroller"),
    PATH_TOGGLE("Yol Çizgisi", "Arayüz ve Kontroller"),
    HINT("Taktik İpucu", "Arayüz ve Kontroller"),
    UNDO("Geri Alma", "Arayüz ve Kontroller"),
    REPLAY_TICK("Tekrar Kaydırıcı", "Arayüz ve Kontroller"),

    // Match & Timer
    MATCH_START("Maç Başlangıcı", "Maç ve Zamanlayıcı"),
    TOURNAMENT_START("Turnuva Turu", "Maç ve Zamanlayıcı"),
    YOUR_TURN("Sıra Sende", "Maç ve Zamanlayıcı"),
    OPPONENT_TURN("Rakip Hamlesi", "Maç ve Zamanlayıcı"),
    LOW_TIME_TICK("Son 10 Saniye", "Maç ve Zamanlayıcı"),
    LOW_TIME_URGENT("Acil Sayaç (≤3 sn)", "Maç ve Zamanlayıcı"),
    TIMEOUT("Süre Doldu", "Maç ve Zamanlayıcı"),
    RESIGN("Teslim Olma", "Maç ve Zamanlayıcı"),
    VICTORY("Zafer Fanfarı", "Maç ve Zamanlayıcı"),
    DEFEAT("Yenilgi Kadansı", "Maç ve Zamanlayıcı"),

    // Rewards, Puzzles & Progress
    QUEST_CLAIM("Görev Ödülü", "Ödül ve İlerleme"),
    LEVEL_UP("Seviye Atlama", "Ödül ve İlerleme"),
    UNLOCK("Yeni Koleksiyon", "Ödül ve İlerleme"),
    TOURNAMENT_WIN("Kupa Şampiyonluğu", "Ödül ve İlerleme"),
    PUZZLE_STEP("Bulmaca Doğru Adım", "Ödül ve İlerleme"),
    PUZZLE_WRONG("Bulmaca Hatalı", "Ödül ve İlerleme"),
    PUZZLE_SOLVED("Bulmaca Çözüldü", "Ödül ve İlerleme"),

    // Social, Online & System
    EMOTE("Hızlı İfade", "Çevrimiçi ve Sosyal"),
    COPY_CODE("Oda Kodu Kopyala", "Çevrimiçi ve Sosyal"),
    MATCH_FOUND("Rakip Bulundu", "Çevrimiçi ve Sosyal"),
    SOCIAL_PING("Davet / İstek", "Çevrimiçi ve Sosyal"),
    CONNECTION_OK("Bağlantı Başarılı", "Çevrimiçi ve Sosyal"),
    CONNECTION_ERROR("Bağlantı Hatası", "Çevrimiçi ve Sosyal")
}

@Immutable
data class AuraSoundProfile(
    val auraId: String,
    val titleTr: String,
    val soundLabelTr: String,
    val freqs: DoubleArray,
    val durationsMs: IntArray,
    val overtone2: Double,
    val noiseMix: Double,
    val decay: Double,
    val glideToLast: Double? = null,
    val chordMode: Boolean = false
) {
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is AuraSoundProfile) return false
        return auraId == other.auraId
    }

    override fun hashCode(): Int = auraId.hashCode()
}

object SoundCatalog {
    val GALLERY_CATEGORIES: List<String> = listOf(
        "Hamle ve Duvar",
        "Arayüz ve Kontroller",
        "Maç ve Zamanlayıcı",
        "Ödül ve İlerleme",
        "Çevrimiçi ve Sosyal"
    )

    val CUES_BY_CATEGORY: Map<String, List<SoundCue>> =
        SoundCue.entries.groupBy { it.categoryTr }

    /**
     * 20 bespoke acoustic signatures — one unique sound for every Pawn Aura.
     */
    val AURA_SOUND_PROFILES: Map<String, AuraSoundProfile> = listOf(
        AuraSoundProfile(
            "aura_none", "Sade", "Yalın Ceviz Tıkı",
            doubleArrayOf(270.0), intArrayOf(65),
            overtone2 = 0.08, noiseMix = 0.16, decay = 40.0
        ),
        AuraSoundProfile(
            "aura_earth_dust", "Toprak Tozu", "Kuru Toprak Hışırtısı",
            doubleArrayOf(190.0, 145.0), intArrayOf(55, 85),
            overtone2 = 0.12, noiseMix = 0.42, decay = 28.0
        ),
        AuraSoundProfile(
            "aura_pulse_gold", "Altın Nabız", "Sıcak Altın Nabız",
            doubleArrayOf(440.0, 554.37), intArrayOf(85, 140),
            overtone2 = 0.30, noiseMix = 0.0, decay = 14.0
        ),
        AuraSoundProfile(
            "aura_silver_mist", "Gümüş Sis", "İnce Gümüş Esinti",
            doubleArrayOf(659.25, 987.77), intArrayOf(120, 180),
            overtone2 = 0.25, noiseMix = 0.20, decay = 10.0
        ),
        AuraSoundProfile(
            "aura_gold_leaf", "Altın Yaprak", "Yaprak Hışırtısı & Çın",
            doubleArrayOf(587.33, 739.99, 880.0), intArrayOf(60, 65, 125),
            overtone2 = 0.32, noiseMix = 0.14, decay = 16.0
        ),
        AuraSoundProfile(
            "aura_amber_spark", "Amber Kıvılcım", "Kıvılcım Çıtırtısı",
            doubleArrayOf(523.25, 783.99, 1046.5), intArrayOf(45, 50, 110),
            overtone2 = 0.42, noiseMix = 0.28, decay = 22.0
        ),
        AuraSoundProfile(
            "aura_emerald_wind", "Zümrüt Rüzgâr", "Flütvari Yeşil Rüzgâr",
            doubleArrayOf(392.0, 523.25, 659.25), intArrayOf(95, 110, 190),
            overtone2 = 0.18, noiseMix = 0.18, decay = 9.5, chordMode = true
        ),
        AuraSoundProfile(
            "aura_frost", "Buz Kristali", "Donuk Cam Çınlaması",
            doubleArrayOf(1046.5, 1318.5, 1567.98), intArrayOf(75, 85, 185),
            overtone2 = 0.50, noiseMix = 0.08, decay = 12.0
        ),
        AuraSoundProfile(
            "aura_ocean_tide", "Okyanus Dalgası", "Derin Su Dalgası",
            doubleArrayOf(220.0, 293.66, 392.0), intArrayOf(130, 130, 220),
            overtone2 = 0.15, noiseMix = 0.30, decay = 7.0, glideToLast = 440.0
        ),
        AuraSoundProfile(
            "aura_amethyst_vortex", "Ametist Girdap", "Sarmal Mor Yankı",
            doubleArrayOf(349.23, 466.16, 622.25, 830.61), intArrayOf(65, 65, 70, 160),
            overtone2 = 0.36, noiseMix = 0.08, decay = 11.0, glideToLast = 698.46
        ),
        AuraSoundProfile(
            "aura_fire_ring", "Ateş Halkası", "Harlı Kor Patlaması",
            doubleArrayOf(165.0, 246.94, 329.63), intArrayOf(85, 75, 160),
            overtone2 = 0.44, noiseMix = 0.46, decay = 13.0, glideToLast = 146.83
        ),
        AuraSoundProfile(
            "aura_blood_moon", "Kanlı Ay", "Karanlık Tutulma Çanı",
            doubleArrayOf(146.83, 174.61, 220.0), intArrayOf(150, 150, 260),
            overtone2 = 0.38, noiseMix = 0.12, decay = 6.5, chordMode = true
        ),
        AuraSoundProfile(
            "aura_plasma_ring", "Plazma Çemberi", "Elektrik Şok Hızı",
            doubleArrayOf(620.0, 930.0, 1240.0, 740.0), intArrayOf(40, 42, 48, 120),
            overtone2 = 0.56, noiseMix = 0.25, decay = 18.0, glideToLast = 1100.0
        ),
        AuraSoundProfile(
            "aura_star_orbit", "Yıldız Yörüngesi", "Üçlü Yıldız Parıltısı",
            doubleArrayOf(783.99, 987.77, 1174.66, 1567.98), intArrayOf(70, 70, 75, 220),
            overtone2 = 0.42, noiseMix = 0.0, decay = 8.5, chordMode = true
        ),
        AuraSoundProfile(
            "aura_storm_circle", "Fırtına Çemberi", "Gök Gürültüsü & Kıvılcım",
            doubleArrayOf(110.0, 165.0, 880.0), intArrayOf(110, 90, 170),
            overtone2 = 0.48, noiseMix = 0.55, decay = 10.5
        ),
        AuraSoundProfile(
            "aura_phoenix", "Anka Alevi", "Yükselen Alev Kanadı",
            doubleArrayOf(293.66, 440.0, 587.33, 880.0), intArrayOf(85, 85, 95, 240),
            overtone2 = 0.40, noiseMix = 0.22, decay = 7.8, glideToLast = 1174.66
        ),
        AuraSoundProfile(
            "aura_eternal_sun", "Ebedi Güneş", "Kraliyet Güneş Akoru",
            doubleArrayOf(261.63, 392.0, 523.25, 659.25), intArrayOf(120, 120, 120, 290),
            overtone2 = 0.36, noiseMix = 0.0, decay = 6.2, chordMode = true
        ),
        AuraSoundProfile(
            "aura_crown_prism", "Gölge Taç", "Büyükusta Prizma Çanı",
            doubleArrayOf(493.88, 622.25, 739.99, 987.77), intArrayOf(90, 90, 95, 250),
            overtone2 = 0.48, noiseMix = 0.04, decay = 7.0, chordMode = true
        ),
        AuraSoundProfile(
            "aura_nebula_crown", "Nebula Tacı", "Derin Uzay Armonisi",
            doubleArrayOf(233.08, 349.23, 523.25, 783.99), intArrayOf(130, 130, 130, 320),
            overtone2 = 0.42, noiseMix = 0.14, decay = 5.4, chordMode = true
        ),
        AuraSoundProfile(
            "aura_cosmic_galaxy", "Kozmik Galaksi", "Mitik Galaksi Senfonisi",
            doubleArrayOf(261.63, 329.63, 493.88, 659.25, 1046.5), intArrayOf(95, 95, 95, 105, 360),
            overtone2 = 0.50, noiseMix = 0.08, decay = 4.8, chordMode = true
        )
    ).associateBy { it.auraId }

    fun auraSound(auraId: String): AuraSoundProfile =
        AURA_SOUND_PROFILES[auraId] ?: AURA_SOUND_PROFILES.getValue("aura_none")
}

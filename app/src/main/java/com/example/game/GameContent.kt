package com.example.game

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

// --- XP, Level & Rank Titles (Steep Prestige Curve) ---

data class PlayerLevelInfo(
    val level: Int,
    val titleTr: String,
    val totalXp: Int,
    val xpIntoLevel: Int,
    val xpForNextLevel: Int
) {
    val progressFraction: Float
        get() = if (xpForNextLevel <= 0) 1f else (xpIntoLevel.toFloat() / xpForNextLevel.toFloat()).coerceIn(0f, 1f)
}

object ProgressionSystem {
    fun xpRequiredForLevel(level: Int): Int = 180 + (level - 1).coerceAtLeast(0) * 110

    fun titleForLevel(level: Int): String = when {
        level <= 2 -> "Çırak"
        level <= 4 -> "İzci"
        level <= 7 -> "Taktisyen"
        level <= 10 -> "Stratejist"
        level <= 14 -> "Mimar"
        level <= 18 -> "Kale Ustası"
        level <= 23 -> "Barikat Lordu"
        level <= 29 -> "Şampiyon"
        level <= 36 -> "Usta"
        level <= 44 -> "Büyükusta"
        level <= 54 -> "Efsane"
        else -> "Ölümsüz"
    }

    fun computeLevelInfo(totalXp: Int): PlayerLevelInfo {
        var remaining = totalXp.coerceAtLeast(0)
        var level = 1
        while (remaining >= xpRequiredForLevel(level)) {
            remaining -= xpRequiredForLevel(level)
            level++
        }
        return PlayerLevelInfo(
            level = level,
            titleTr = titleForLevel(level),
            totalXp = totalXp.coerceAtLeast(0),
            xpIntoLevel = remaining,
            xpForNextLevel = xpRequiredForLevel(level)
        )
    }
}

// --- Daily Quests (Expanded to 10 Challenging Quests) ---

enum class DailyQuestType {
    WIN_MATCH,
    SMART_WALL,
    SOLVE_PUZZLE,
    PLAY_MATCHES,
    WIN_HARD_AI,
    WIN_STREAK,
    PLAY_4P,
    TOURNAMENT_WIN,
    SMART_WALL_HARD,
    WIN_CHAMPION
}

data class DailyQuestDef(
    val id: String,
    val type: DailyQuestType,
    val titleTr: String,
    val descriptionTr: String,
    val target: Int,
    val rewardXp: Int
)

object DailyQuestCatalog {
    val DAILY_QUESTS: List<DailyQuestDef> = listOf(
        DailyQuestDef(
            id = "win_match",
            type = DailyQuestType.WIN_MATCH,
            titleTr = "Zafer Serisi",
            descriptionTr = "Bugün 3 maç kazan (AI, Turnuva veya Çevrimiçi).",
            target = 3,
            rewardXp = 120
        ),
        DailyQuestDef(
            id = "play_5_matches",
            type = DailyQuestType.PLAY_MATCHES,
            titleTr = "Demir İrade",
            descriptionTr = "Bugün toplam 5 maç tamamla.",
            target = 5,
            rewardXp = 90
        ),
        DailyQuestDef(
            id = "smart_wall",
            type = DailyQuestType.SMART_WALL,
            titleTr = "Altın Bariyer",
            descriptionTr = "Tek duvarla rakibin yolunu en az +3 kare uzat (2 kez).",
            target = 2,
            rewardXp = 110
        ),
        DailyQuestDef(
            id = "smart_wall_hard",
            type = DailyQuestType.SMART_WALL_HARD,
            titleTr = "Kusursuz Kuşatma",
            descriptionTr = "Tek duvarla rakibin yolunu en az +4 kare uzat.",
            target = 1,
            rewardXp = 150
        ),
        DailyQuestDef(
            id = "solve_puzzle",
            type = DailyQuestType.SOLVE_PUZZLE,
            titleTr = "Taktik Deha",
            descriptionTr = "3 taktik bulmaca çöz.",
            target = 3,
            rewardXp = 100
        ),
        DailyQuestDef(
            id = "win_hard_ai",
            type = DailyQuestType.WIN_HARD_AI,
            titleTr = "Usta Avcısı",
            descriptionTr = "Zor, Uzman veya Şampiyon AI'ya karşı 1 maç kazan.",
            target = 1,
            rewardXp = 160
        ),
        DailyQuestDef(
            id = "win_champion_ai",
            type = DailyQuestType.WIN_CHAMPION,
            titleTr = "Şampiyon Katili",
            descriptionTr = "Şampiyon seviye AI'yı mağlup et.",
            target = 1,
            rewardXp = 250
        ),
        DailyQuestDef(
            id = "win_streak_2",
            type = DailyQuestType.WIN_STREAK,
            titleTr = "Üst Üste Zafer",
            descriptionTr = "Kaybetmeden art arda 2 maç kazan.",
            target = 2,
            rewardXp = 140
        ),
        DailyQuestDef(
            id = "play_4p_match",
            type = DailyQuestType.PLAY_4P,
            titleTr = "Dörtlü Arena",
            descriptionTr = "1 adet 4 oyunculu maç tamamla.",
            target = 1,
            rewardXp = 100
        ),
        DailyQuestDef(
            id = "tournament_round_win",
            type = DailyQuestType.TOURNAMENT_WIN,
            titleTr = "Kupa Yolcusu",
            descriptionTr = "Turnuva kupasında 2 tur kazan.",
            target = 2,
            rewardXp = 180
        )
    )

    fun todayKey(nowMs: Long = System.currentTimeMillis()): String {
        val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        return fmt.format(Date(nowMs))
    }

    fun parseProgress(csv: String): Map<String, Int> {
        if (csv.isBlank()) return emptyMap()
        return csv.split(",").mapNotNull { entry ->
            val parts = entry.split(":")
            if (parts.size == 2) {
                val count = parts[1].toIntOrNull() ?: return@mapNotNull null
                parts[0] to count
            } else null
        }.toMap()
    }

    fun encodeProgress(map: Map<String, Int>): String =
        map.entries.sortedBy { it.key }.joinToString(",") { "${it.key}:${it.value}" }

    fun parseClaimed(csv: String): Set<String> =
        if (csv.isBlank()) emptySet() else csv.split(",").filter { it.isNotBlank() }.toSet()

    fun encodeClaimed(set: Set<String>): String = set.sorted().joinToString(",")

    fun normalizedForToday(
        storedDate: String,
        storedProgressCsv: String,
        storedClaimedCsv: String,
        today: String = todayKey()
    ): Triple<String, Map<String, Int>, Set<String>> {
        if (storedDate != today) {
            return Triple(today, emptyMap(), emptySet())
        }
        return Triple(today, parseProgress(storedProgressCsv), parseClaimed(storedClaimedCsv))
    }

    fun incrementQuest(
        progress: Map<String, Int>,
        questId: String,
        delta: Int = 1
    ): Map<String, Int> {
        val def = DAILY_QUESTS.firstOrNull { it.id == questId } ?: return progress
        val current = progress[questId] ?: 0
        val next = (current + delta).coerceAtMost(def.target)
        return progress + (questId to next)
    }

    fun setQuestProgress(
        progress: Map<String, Int>,
        questId: String,
        value: Int
    ): Map<String, Int> {
        val def = DAILY_QUESTS.firstOrNull { it.id == questId } ?: return progress
        return progress + (questId to value.coerceIn(0, def.target))
    }
}

// --- Tactical Puzzles (Expanded to 18 Verified QuoridorEngine Puzzles) ---

enum class PuzzleGoalType {
    MOVE_PAWN,
    PLACE_WALL
}

data class TacticalPuzzle(
    val id: String,
    val titleTr: String,
    val difficultyTr: String,
    val stars: Int,
    val rewardXp: Int,
    val promptTr: String,
    val hintTr: String,
    val explanationTr: String,
    val goalType: PuzzleGoalType,
    val stateBuilder: () -> QuoridorGameState,
    val acceptedMoves: Set<String>
)

object PuzzleCatalog {
    private fun customState(
        p0: Position,
        p1: Position,
        p0Walls: Int = 5,
        p1Walls: Int = 5,
        hWalls: Set<Pair<Int, Int>> = emptySet(),
        vWalls: Set<Pair<Int, Int>> = emptySet()
    ): QuoridorGameState = QuoridorGameState(
        playerCount = 2,
        players = listOf(
            PlayerState(0, "Sen", p0, p0Walls, GoalAxis.ROW, 0, isBot = false),
            PlayerState(1, "Rakip", p1, p1Walls, GoalAxis.ROW, 8, isBot = true)
        ),
        horizontalWalls = hWalls,
        verticalWalls = vWalls,
        currentPlayerIndex = 0,
        playerNames = listOf("Sen", "Rakip")
    )

    val PUZZLES: List<TacticalPuzzle> = listOf(
        TacticalPuzzle(
            id = "puz_win_step",
            titleTr = "Tek Hamlede Zafer",
            difficultyTr = "Kolay",
            stars = 1,
            rewardXp = 25,
            promptTr = "Hedef çizgisine bir adım kaldı. Rakip henüz uzakta; maçı hemen bitir!",
            hintTr = "Piyonunu en üst sıradaki (9. sıra) açık kareye taşı.",
            explanationTr = "e9 karesine ilerleyerek karşı çizgiye ilk sen ulaştın ve maçı kazandın.",
            goalType = PuzzleGoalType.MOVE_PAWN,
            stateBuilder = {
                customState(
                    p0 = Position(1, 4),
                    p1 = Position(4, 2),
                    hWalls = setOf(2 to 1, 2 to 5)
                )
            },
            acceptedMoves = setOf("M:e9")
        ),
        TacticalPuzzle(
            id = "puz_straight_jump",
            titleTr = "Üzerinden Atla",
            difficultyTr = "Kolay",
            stars = 1,
            rewardXp = 30,
            promptTr = "Rakip hemen önünde duruyor ama arkası açık. Özel sıçrama kuralıyla zafere ulaş!",
            hintTr = "Rakibin üzerinden doğrudan e9 karesine zıplayabilirsin.",
            explanationTr = "Rakibin arkasında duvar veya tahta sınırı olmadığında doğrudan üzerinden atlayıp 2 kare ilerleyebilirsin.",
            goalType = PuzzleGoalType.MOVE_PAWN,
            stateBuilder = {
                customState(
                    p0 = Position(2, 4),
                    p1 = Position(1, 4),
                    hWalls = setOf(3 to 4)
                )
            },
            acceptedMoves = setOf("M:e9")
        ),
        TacticalPuzzle(
            id = "puz_edge_diagonal",
            titleTr = "Şampiyonun Çaprazı",
            difficultyTr = "Orta",
            stars = 2,
            rewardXp = 40,
            promptTr = "Rakip tam hedef çizgisinde yolunu kesti. Çapraz geçiş kuralını kullanıp kazan!",
            hintTr = "Düz atlama tahta dışına çıktığı için rakibin sağına veya soluna (d9 / f9) çapraz zıpla.",
            explanationTr = "Rakibin arkası tahta sınırı olduğu için yan çapraz karelere geçerek 1. sıraya ulaşıp maçı kazandın!",
            goalType = PuzzleGoalType.MOVE_PAWN,
            stateBuilder = {
                customState(
                    p0 = Position(1, 4),
                    p1 = Position(0, 4),
                    hWalls = setOf(1 to 2, 1 to 5)
                )
            },
            acceptedMoves = setOf("M:d9", "M:f9")
        ),
        TacticalPuzzle(
            id = "puz_diagonal_escape",
            titleTr = "Çapraz Kaçış",
            difficultyTr = "Orta",
            stars = 2,
            rewardXp = 45,
            promptTr = "Rakibin arkası yatay duvarla kapalı, solu ise dikey duvarla kilitli. Doğru çaprazı bul!",
            hintTr = "Duvar modunu değil, piyon modunu kullanıp sağ çaprazdaki f8 karesine geç.",
            explanationTr = "Düz atlama ve sol çapraz kapalı olduğundan tek legal ileri sıçrama f8 karesiydi.",
            goalType = PuzzleGoalType.MOVE_PAWN,
            stateBuilder = {
                customState(
                    p0 = Position(2, 4),
                    p1 = Position(1, 4),
                    hWalls = setOf(0 to 4),
                    vWalls = setOf(0 to 3)
                )
            },
            acceptedMoves = setOf("M:f8")
        ),
        TacticalPuzzle(
            id = "puz_double_wall_jump",
            titleTr = "Sol Çapraz Manevrası",
            difficultyTr = "Orta",
            stars = 2,
            rewardXp = 50,
            promptTr = "Rakibin arkası ve sağ tarafı duvarlarla kilitlenmiş. Piyonunu doğru çapraz kareye taşı!",
            hintTr = "Piyon modunda sol çaprazdaki c8 karesine zıplayabilirsin.",
            explanationTr = "Düz atlama yatay duvarla, sağ çapraz dikey duvarla kapatıldığı için tek ileri geçiş c8 oldu.",
            goalType = PuzzleGoalType.MOVE_PAWN,
            stateBuilder = {
                customState(
                    p0 = Position(2, 3),
                    p1 = Position(1, 3),
                    hWalls = setOf(0 to 3),
                    vWalls = setOf(1 to 3)
                )
            },
            acceptedMoves = setOf("M:c8")
        ),
        TacticalPuzzle(
            id = "puz_win_via_jump_edge",
            titleTr = "Kenar Sıkıştırması",
            difficultyTr = "Orta",
            stars = 2,
            rewardXp = 50,
            promptTr = "Rakip 9. sırada sağ çaprazı da kapatmış durumda. Maçı tek hamlede bitir!",
            hintTr = "Sol çapraza zıplayarak f9 karesinde zaferi yakala.",
            explanationTr = "Tahta kenarı ve dikey duvar yalnızca sol çaprazdaki f9 karesini açık bıraktı.",
            goalType = PuzzleGoalType.MOVE_PAWN,
            stateBuilder = {
                customState(
                    p0 = Position(1, 6),
                    p1 = Position(0, 6),
                    vWalls = setOf(0 to 6)
                )
            },
            acceptedMoves = setOf("M:f9")
        ),
        TacticalPuzzle(
            id = "puz_back_wall_trap",
            titleTr = "Sağ Kanat Sıçraması",
            difficultyTr = "Orta",
            stars = 2,
            rewardXp = 55,
            promptTr = "Önün ve solun duvarlarla kilitli. Rakibi sağ çaprazdan aşarak hız kazan!",
            hintTr = "d7 karesine çapraz atla.",
            explanationTr = "Düz ve sol yol kapalı olduğundan d7 en kısa ileri geçiş oldu.",
            goalType = PuzzleGoalType.MOVE_PAWN,
            stateBuilder = {
                customState(
                    p0 = Position(3, 2),
                    p1 = Position(2, 2),
                    hWalls = setOf(1 to 2),
                    vWalls = setOf(2 to 1)
                )
            },
            acceptedMoves = setOf("M:d7")
        ),
        TacticalPuzzle(
            id = "puz_golden_block",
            titleTr = "Altın Duvar Engeli",
            difficultyTr = "Orta",
            stars = 2,
            rewardXp = 55,
            promptTr = "Rakip yarışta önde! Tek bir yatay duvarla onu en az 2 kare geciktir ve yarışı çevir.",
            hintTr = "Duvar moduna geç ve rakibin tam önüne yatay bir duvar (d2h veya e2h) yerleştir.",
            explanationTr = "Rakibin önünü kesen yatay duvar, ona ek bir manevra zorlayarak yarış üstünlüğünü sana verdi.",
            goalType = PuzzleGoalType.PLACE_WALL,
            stateBuilder = {
                customState(
                    p0 = Position(3, 4),
                    p1 = Position(6, 4),
                    p0Walls = 2,
                    p1Walls = 0
                )
            },
            acceptedMoves = setOf("W:d2h", "W:e2h", "W:d3h", "W:e3h")
        ),
        TacticalPuzzle(
            id = "puz_edge_jump_left",
            titleTr = "Sol Köşe Zaferi",
            difficultyTr = "Zor",
            stars = 3,
            rewardXp = 65,
            promptTr = "Sol kenarda sıkıştın, rakip tam a9 üzerinde bekliyor. Kazanan hamleyi bul!",
            hintTr = "b9 karesine çapraz sıçra.",
            explanationTr = "Tahtanın sol üst köşesi tek açık çapraz olarak b9 karesini bıraktı.",
            goalType = PuzzleGoalType.MOVE_PAWN,
            stateBuilder = {
                customState(
                    p0 = Position(1, 0),
                    p1 = Position(0, 0)
                )
            },
            acceptedMoves = setOf("M:b9")
        ),
        TacticalPuzzle(
            id = "puz_fork_jump",
            titleTr = "Kilitli Çatal",
            difficultyTr = "Zor",
            stars = 3,
            rewardXp = 65,
            promptTr = "Orta koridor sıkışmış. Rakibin üstü ve sağı kapalıyken en hızlı ileri sıçramayı yap!",
            hintTr = "Sol çaprazdaki d7 karesine zıplayarak yarışta öne geç.",
            explanationTr = "Arka ve sağ kapalı olduğundan d7 çapraz zıplaması en hızlı ilerleme yoluydu.",
            goalType = PuzzleGoalType.MOVE_PAWN,
            stateBuilder = {
                customState(
                    p0 = Position(3, 4),
                    p1 = Position(2, 4),
                    hWalls = setOf(1 to 4),
                    vWalls = setOf(2 to 4)
                )
            },
            acceptedMoves = setOf("M:d7")
        ),
        TacticalPuzzle(
            id = "puz_corridor_trap",
            titleTr = "Koridor Tuzağı",
            difficultyTr = "Zor",
            stars = 3,
            rewardXp = 70,
            promptTr = "Rakip sol koridordan kaçmak üzere. Bir duvarla onu uzun bir dolaşmaya zorla!",
            hintTr = "Yatay duvarla rakibin hemen altını kapatarak (a3h veya b3h) geri dönmeye zorla.",
            explanationTr = "Bu kritik duvar rakibi açık koridordan çıkarıp sağdaki uzun rotaya sürükledi.",
            goalType = PuzzleGoalType.PLACE_WALL,
            stateBuilder = {
                customState(
                    p0 = Position(3, 5),
                    p1 = Position(5, 1),
                    p0Walls = 2,
                    p1Walls = 0,
                    vWalls = setOf(4 to 2, 6 to 2)
                )
            },
            acceptedMoves = setOf("W:a3h", "W:b3h", "W:a4h", "W:b4h", "W:a2h", "W:b2h")
        ),
        TacticalPuzzle(
            id = "puz_funnel_delay",
            titleTr = "Keskin Huni",
            difficultyTr = "Zor",
            stars = 3,
            rewardXp = 80,
            promptTr = "Mevcut yatay duvarla birleşecek TEK kusursuz duvarı bul ve rakibi ciddi şekilde geciktir!",
            hintTr = "Yatay duvar modunda e2h kesişimini kontrol et.",
            explanationTr = "e2h duvarı sol taraftaki barikatla zincirlenerek rakibi uzun bir yan yürüyüşe mecbur bıraktı.",
            goalType = PuzzleGoalType.PLACE_WALL,
            stateBuilder = {
                customState(
                    p0 = Position(5, 4),
                    p1 = Position(6, 4),
                    p0Walls = 1,
                    p1Walls = 0,
                    hWalls = setOf(6 to 2)
                )
            },
            acceptedMoves = setOf("W:e2h")
        ),
        TacticalPuzzle(
            id = "puz_long_detour_left",
            titleTr = "Sol Duvar Zinciri",
            difficultyTr = "Zor",
            stars = 3,
            rewardXp = 85,
            promptTr = "Sol taraftaki duvara eklenecek son yatay barikatı koy ve tüm sol kanadı kapat!",
            hintTr = "En soldaki a3h yatay kesişimine bak.",
            explanationTr = "a3h duvarı 4 karelik blok oluşturarak rakibi merkeze kadar geri itti.",
            goalType = PuzzleGoalType.PLACE_WALL,
            stateBuilder = {
                customState(
                    p0 = Position(3, 5),
                    p1 = Position(5, 1),
                    p0Walls = 1,
                    p1Walls = 0,
                    hWalls = setOf(5 to 2)
                )
            },
            acceptedMoves = setOf("W:a3h")
        ),
        TacticalPuzzle(
            id = "puz_right_wing_lock",
            titleTr = "Sağ Kanat Kilidi",
            difficultyTr = "Usta",
            stars = 3,
            rewardXp = 95,
            promptTr = "Rakip sağ kenardan bitişe koşuyor. Tek duvarla tüm sağ kanadı mühürle!",
            hintTr = "En sağdaki yatay kesişim (h3h) mevcut duvarla birleşir.",
            explanationTr = "h3h duvarı 4 karelik dev bir barikat oluşturarak rakibi tam merkezden dolaşmaya zorladı.",
            goalType = PuzzleGoalType.PLACE_WALL,
            stateBuilder = {
                customState(
                    p0 = Position(4, 1),
                    p1 = Position(5, 7),
                    p0Walls = 1,
                    p1Walls = 0,
                    hWalls = setOf(5 to 5)
                )
            },
            acceptedMoves = setOf("W:h3h")
        ),
        TacticalPuzzle(
            id = "puz_right_corridor_finish",
            titleTr = "Sağ Köşe Zaferi",
            difficultyTr = "Usta",
            stars = 3,
            rewardXp = 95,
            promptTr = "Sağ üst köşede rakip i9 üzerinde bekliyor. Hangi hamle hemen kazandırır?",
            hintTr = "Sol çaprazdaki h9 karesine zıpla.",
            explanationTr = "Köşede düz atlama ve sağ çapraz dışarı taşar; h9 doğrudan zaferi getirir.",
            goalType = PuzzleGoalType.MOVE_PAWN,
            stateBuilder = {
                customState(
                    p0 = Position(1, 8),
                    p1 = Position(0, 8)
                )
            },
            acceptedMoves = setOf("M:h9")
        ),
        TacticalPuzzle(
            id = "puz_center_pincer",
            titleTr = "Merkez Kıskacı",
            difficultyTr = "Usta",
            stars = 3,
            rewardXp = 105,
            promptTr = "Rakip tam merkez boşluğundan geçmek üzere. Tek hamleyle dev barikatı tamamla!",
            hintTr = "e3h yatay duvarı iki yan bariyeri birleştirir.",
            explanationTr = "e3h duvarı rakibin önündeki tüm merkez yolları kapatıp kenara sürükledi.",
            goalType = PuzzleGoalType.PLACE_WALL,
            stateBuilder = {
                customState(
                    p0 = Position(2, 3),
                    p1 = Position(5, 4),
                    p0Walls = 1,
                    p1Walls = 0,
                    hWalls = setOf(5 to 2, 5 to 6)
                )
            },
            acceptedMoves = setOf("W:e3h")
        ),
        TacticalPuzzle(
            id = "puz_grandmaster_squeeze",
            titleTr = "Büyükusta Kapısı",
            difficultyTr = "Büyükusta",
            stars = 3,
            rewardXp = 120,
            promptTr = "İki yan duvarın arasında yalnızca dar bir kapı kaldı. Onu tek hamlede kapatıp oyunu kopar!",
            hintTr = "Tam ortadaki e4h kesişimi 6 karelik duvar zinciri oluşturur.",
            explanationTr = "e4h hamlesi rakibin merkez geçişini tamamen kapatıp en uzun kenar rotasına yönlendirdi!",
            goalType = PuzzleGoalType.PLACE_WALL,
            stateBuilder = {
                customState(
                    p0 = Position(3, 4),
                    p1 = Position(4, 4),
                    p0Walls = 1,
                    p1Walls = 0,
                    hWalls = setOf(4 to 2, 4 to 6)
                )
            },
            acceptedMoves = setOf("W:e4h")
        ),
        TacticalPuzzle(
            id = "puz_master_labyrinth",
            titleTr = "Efsane Labirenti",
            difficultyTr = "Büyükusta",
            stars = 3,
            rewardXp = 140,
            promptTr = "Büyükusta testi! İki uzun duvar arasındaki merkez boşluğu tek duvarla mühürle!",
            hintTr = "d5h yatay duvarı kusursuz bir 6 karelik bariyer kurar.",
            explanationTr = "d5h hamlesi rakibi en uçtaki kenara zorlayarak devasa bir zaman avantajı sağladı!",
            goalType = PuzzleGoalType.PLACE_WALL,
            stateBuilder = {
                customState(
                    p0 = Position(1, 4),
                    p1 = Position(3, 4),
                    p0Walls = 1,
                    p1Walls = 0,
                    hWalls = setOf(3 to 1, 3 to 5)
                )
            },
            acceptedMoves = setOf("W:d5h")
        )
    )
}

// --- Interactive Tutorial Lessons ---

data class TutorialLesson(
    val id: String,
    val stepLabel: String,
    val titleTr: String,
    val bodyTr: String,
    val tipTr: String,
    val stateBuilder: () -> QuoridorGameState,
    val highlightWall: Wall? = null,
    val showValidMoves: Boolean = true,
    val showPath: Boolean = false
)

object TutorialCatalog {
    val LESSONS: List<TutorialLesson> = listOf(
        TutorialLesson(
            id = "tut_move",
            stepLabel = "1 / 4",
            titleTr = "Hedef ve Piyon Hareketi",
            bodyTr = "Her oyuncu karşı kenardaki hedef çizgiye ilk ulaşan olmak için yarışır. Sıran geldiğinde piyonunu yatay veya dikey olarak 1 kare hareket ettirebilirsin.",
            tipTr = "Yeşil noktalar bu turda gidebileceğin geçerli kareleri gösterir.",
            stateBuilder = {
                QuoridorGameState(
                    playerCount = 2,
                    players = listOf(
                        PlayerState(0, "Sen", Position(5, 4), 10, GoalAxis.ROW, 0),
                        PlayerState(1, "Rakip", Position(2, 4), 10, GoalAxis.ROW, 8)
                    ),
                    currentPlayerIndex = 0
                )
            },
            showValidMoves = true,
            showPath = true
        ),
        TutorialLesson(
            id = "tut_jump",
            stepLabel = "2 / 4",
            titleTr = "Atlama ve Çapraz Geçiş",
            bodyTr = "Rakibin hemen önündeyse üzerinden atlayıp 2 kare ileri gidebilirsin. Eğer rakibin arkası bir duvar veya tahta kenarıyla kapalıysa sağa ya da sola çapraz zıplarsın.",
            tipTr = "Şu an rakibin arkası kapalı olduğu için yeşil çapraz kareler açıldı!",
            stateBuilder = {
                QuoridorGameState(
                    playerCount = 2,
                    players = listOf(
                        PlayerState(0, "Sen", Position(5, 4), 10, GoalAxis.ROW, 0),
                        PlayerState(1, "Rakip", Position(4, 4), 10, GoalAxis.ROW, 8)
                    ),
                    horizontalWalls = setOf(3 to 4),
                    currentPlayerIndex = 0
                )
            },
            showValidMoves = true,
            showPath = false
        ),
        TutorialLesson(
            id = "tut_wall",
            stepLabel = "3 / 4",
            titleTr = "Yüksek Kontrastlı Duvarlar",
            bodyTr = "Hareket etmek yerine 2 kare genişliğinde bir duvar yerleştirebilirsin. 2 kişilik oyunda 10, 4 kişilik oyunda 5 duvar hakkın bulunur. Duvarları döndürmek için 'Yatay / Dikey' düğmesine bas.",
            tipTr = "Parlak altın duvarlar iki kare arasındaki geçişi tamamen kapatır.",
            stateBuilder = {
                QuoridorGameState(
                    playerCount = 2,
                    players = listOf(
                        PlayerState(0, "Sen", Position(5, 4), 9, GoalAxis.ROW, 0),
                        PlayerState(1, "Rakip", Position(3, 4), 9, GoalAxis.ROW, 8)
                    ),
                    horizontalWalls = setOf(3 to 3, 5 to 5),
                    verticalWalls = setOf(4 to 2),
                    currentPlayerIndex = 0
                )
            },
            highlightWall = Wall(2, 4, WallOrientation.HORIZONTAL),
            showValidMoves = false,
            showPath = true
        ),
        TutorialLesson(
            id = "tut_no_block",
            stepLabel = "4 / 4",
            titleTr = "Yol Kapatma Yasağı",
            bodyTr = "En önemli kural: Hiçbir duvar yerleşimi bir oyuncunun hedef çizgisine giden TÜM yollarını kapatamaz. En az bir açık rota her zaman kalmalıdır.",
            tipTr = "Önizleme duvarı kırmızı yanarsa ya başka duvarla kesişiyor ya da bir yolu tamamen kapatıyor demektir.",
            stateBuilder = {
                QuoridorGameState(
                    playerCount = 2,
                    players = listOf(
                        PlayerState(0, "Sen", Position(6, 4), 8, GoalAxis.ROW, 0),
                        PlayerState(1, "Rakip", Position(1, 0), 8, GoalAxis.ROW, 8)
                    ),
                    horizontalWalls = setOf(1 to 0, 1 to 2),
                    verticalWalls = setOf(0 to 1),
                    currentPlayerIndex = 0
                )
            },
            highlightWall = Wall(0, 0, WallOrientation.VERTICAL),
            showValidMoves = false,
            showPath = true
        )
    )
}

// --- Tournament Cup (Expanded to 6 Championship Rounds) ---

data class TournamentRoundDef(
    val index: Int,
    val titleTr: String,
    val opponentNameTr: String,
    val difficulty: AiDifficulty,
    val rewardXp: Int
)

object TournamentCatalog {
    val ROUNDS: List<TournamentRoundDef> = listOf(
        TournamentRoundDef(0, "Eleme Turu", "Gezgin Rakip", AiDifficulty.KOLAY, 45),
        TournamentRoundDef(1, "Son 16", "Bölge İzcisi", AiDifficulty.ORTA, 70),
        TournamentRoundDef(2, "Çeyrek Final", "Kale Bekçisi", AiDifficulty.ZOR, 100),
        TournamentRoundDef(3, "Yarı Final", "Usta Mimar", AiDifficulty.ZOR, 140),
        TournamentRoundDef(4, "Final", "Gölge Stratejist", AiDifficulty.UZMAN, 200),
        TournamentRoundDef(5, "Büyük Final", "Altın Şampiyon", AiDifficulty.SAMPIYON, 300)
    )
}

// --- Quick Emotes (Expanded to 10 Expressions) ---

data class QuickEmote(
    val id: String,
    val labelTr: String
)

object EmoteCatalog {
    val EMOTES: List<QuickEmote> = listOf(
        QuickEmote("nice", "İyi hamle!"),
        QuickEmote("wall", "Harika duvar!"),
        QuickEmote("think", "Zor seçim…"),
        QuickEmote("luck", "Bol şans!"),
        QuickEmote("gg", "İyi oyun!"),
        QuickEmote("close", "Çok yakındı!"),
        QuickEmote("bravo", "Tebrikler!"),
        QuickEmote("hmm", "Düşünüyorum…"),
        QuickEmote("oops", "Eyvah!"),
        QuickEmote("rematch", "Rövanş?")
    )
}

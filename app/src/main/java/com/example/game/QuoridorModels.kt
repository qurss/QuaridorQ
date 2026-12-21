package com.example.game

import androidx.compose.runtime.Immutable

const val BOARD_SIZE = 9
const val WALL_GRID_SIZE = 8

@Immutable
data class Position(val row: Int, val col: Int) {
    fun isInBounds(): Boolean = row in 0 until BOARD_SIZE && col in 0 until BOARD_SIZE

    fun toAlgebraic(): String {
        val file = ('a' + col)
        val rank = (BOARD_SIZE - row)
        return "$file$rank"
    }

    companion object {
        fun fromAlgebraic(notation: String): Position? {
            if (notation.length != 2) return null
            val col = notation[0] - 'a'
            val rank = notation[1].digitToIntOrNull() ?: return null
            val row = BOARD_SIZE - rank
            return Position(row, col).takeIf { it.isInBounds() }
        }
    }
}

enum class WallOrientation(val code: Char, val turkishLabel: String) {
    HORIZONTAL('h', "Yatay"),
    VERTICAL('v', "Dikey");

    fun toggled(): WallOrientation = if (this == HORIZONTAL) VERTICAL else HORIZONTAL

    companion object {
        fun fromCode(c: Char): WallOrientation? = entries.firstOrNull { it.code == c }
    }
}

@Immutable
data class Wall(val row: Int, val col: Int, val orientation: WallOrientation) {
    fun isInBounds(): Boolean = row in 0 until WALL_GRID_SIZE && col in 0 until WALL_GRID_SIZE

    fun toNotation(): String {
        val file = ('a' + col)
        val rank = (BOARD_SIZE - row)
        return "$file$rank${orientation.code}"
    }

    fun toTurkishLabel(): String {
        val file = ('a' + col)
        val rank = (BOARD_SIZE - row)
        return "$file$rank (${orientation.turkishLabel})"
    }

    companion object {
        fun fromNotation(notation: String): Wall? {
            if (notation.length != 3) return null
            val col = notation[0] - 'a'
            val rank = notation[1].digitToIntOrNull() ?: return null
            val row = BOARD_SIZE - rank
            val orientation = WallOrientation.fromCode(notation[2]) ?: return null
            return Wall(row, col, orientation).takeIf { it.isInBounds() }
        }
    }
}

sealed class QuoridorMove {
    abstract fun toNotation(): String
    abstract fun toTurkishLabel(): String

    @Immutable
    data class PawnMove(val target: Position) : QuoridorMove() {
        override fun toNotation(): String = "M:${target.toAlgebraic()}"
        override fun toTurkishLabel(): String = target.toAlgebraic()
    }

    @Immutable
    data class PlaceWall(val wall: Wall) : QuoridorMove() {
        override fun toNotation(): String = "W:${wall.toNotation()}"
        override fun toTurkishLabel(): String = wall.toTurkishLabel()
    }

    companion object {
        fun fromNotation(notation: String): QuoridorMove? {
            if (notation.startsWith("M:")) {
                return Position.fromAlgebraic(notation.removePrefix("M:"))?.let { PawnMove(it) }
            }
            if (notation.startsWith("W:")) {
                return Wall.fromNotation(notation.removePrefix("W:"))?.let { PlaceWall(it) }
            }
            return null
        }
    }
}

enum class GoalAxis {
    ROW,
    COL
}

@Immutable
data class PlayerState(
    val index: Int,
    val name: String,
    val position: Position,
    val wallsRemaining: Int,
    val goalAxis: GoalAxis,
    val goalValue: Int,
    val isBot: Boolean = false
) {
    fun hasReachedGoal(): Boolean = when (goalAxis) {
        GoalAxis.ROW -> position.row == goalValue
        GoalAxis.COL -> position.col == goalValue
    }
}

@Immutable
data class MoveRecord(
    val moveNumber: Int,
    val playerIndex: Int,
    val notation: String,
    val displayLabel: String,
    val elapsedMs: Long = 0L,
    val playerPathAfter: Int = 0,
    val bestOpponentPathDelta: Int = 0
)

enum class WallValidationResult {
    VALID,
    OUT_OF_BOUNDS,
    NO_WALLS_LEFT,
    OVERLAPS_EXISTING,
    CROSSES_EXISTING,
    BLOCKS_PATH
}

fun WallValidationResult.turkishMessage(): String = when (this) {
    WallValidationResult.VALID -> "Duvar yerleştirilebilir"
    WallValidationResult.OUT_OF_BOUNDS -> "Duvar tahta sınırları dışında"
    WallValidationResult.NO_WALLS_LEFT -> "Kalan duvarınız yok"
    WallValidationResult.OVERLAPS_EXISTING -> "Bu konumda başka bir duvar var"
    WallValidationResult.CROSSES_EXISTING -> "Duvarlar birbirini kesemez"
    WallValidationResult.BLOCKS_PATH -> "Bir oyuncunun hedef yolu tamamen kapatılamaz"
}

enum class AiDifficulty(
    val labelTr: String,
    val descriptionTr: String,
    val ratingHint: Int,
    val baseDepth: Int,
    val timeBudgetMs: Long,
    val wallCandidateLimit: Int,
    val noiseWeight: Double
) {
    KOLAY(
        labelTr = "Kolay",
        descriptionTr = "Yeni başlayanlar için temel yol takibi ve nadir duvar kullanımı.",
        ratingHint = 850,
        baseDepth = 1,
        timeBudgetMs = 150L,
        wallCandidateLimit = 4,
        noiseWeight = 2.6
    ),
    ORTA(
        labelTr = "Orta",
        descriptionTr = "Rakibin yolunu okuyan ve fırsat duvarları kuran dengeli rakip.",
        ratingHint = 1100,
        baseDepth = 2,
        timeBudgetMs = 280L,
        wallCandidateLimit = 8,
        noiseWeight = 0.7
    ),
    ZOR(
        labelTr = "Zor",
        descriptionTr = "Çok hamleli arama, duvar ekonomisi ve tempo kontrolü yapar.",
        ratingHint = 1350,
        baseDepth = 2,
        timeBudgetMs = 500L,
        wallCandidateLimit = 14,
        noiseWeight = 0.15
    ),
    UZMAN(
        labelTr = "Uzman",
        descriptionTr = "Önbellekli derin arama ve keskin savunma/saldırı planları uygular.",
        ratingHint = 1600,
        baseDepth = 3,
        timeBudgetMs = 750L,
        wallCandidateLimit = 18,
        noiseWeight = 0.0
    ),
    SAMPIYON(
        labelTr = "Şampiyon",
        descriptionTr = "Turnuva seviyesi iteratif derinleştirme ve tuzak duvar analizi.",
        ratingHint = 1850,
        baseDepth = 4,
        timeBudgetMs = 1150L,
        wallCandidateLimit = 22,
        noiseWeight = 0.0
    ),
    UYARLANABILIR(
        labelTr = "Uyarlanabilir",
        descriptionTr = "ELO puanınıza ve son performansınıza göre kendini ayarlar.",
        ratingHint = 1200,
        baseDepth = 2,
        timeBudgetMs = 550L,
        wallCandidateLimit = 14,
        noiseWeight = 0.25
    );

    companion object {
        fun resolveAdaptive(playerElo: Int, winRate: Float): AiDifficulty {
            val adjusted = playerElo + ((winRate - 0.5f) * 320f).toInt()
            return when {
                adjusted < 1020 -> KOLAY
                adjusted < 1200 -> ORTA
                adjusted < 1400 -> ZOR
                adjusted < 1620 -> UZMAN
                else -> SAMPIYON
            }
        }

        fun fromNameSafe(raw: String?): AiDifficulty =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: ORTA
    }
}

enum class GameMode(val labelTr: String) {
    AI("Yapay Zekâ"),
    TOURNAMENT("Turnuva Kupası"),
    LOCAL_2P("Aynı Cihazda 2K"),
    CUSTOM("Özel Mod"),
    ONLINE_MATCH("Çevrimiçi Maç"),
    PRIVATE_ROOM("Özel Oda"),
    ANALYSIS("Oyun Analizi")
}

@Immutable
data class QuoridorGameState(
    val playerCount: Int = 2,
    val players: List<PlayerState>,
    val horizontalWalls: Set<Pair<Int, Int>> = emptySet(),
    val verticalWalls: Set<Pair<Int, Int>> = emptySet(),
    val currentPlayerIndex: Int = 0,
    val moveHistory: List<MoveRecord> = emptyList(),
    val winnerIndex: Int? = null,
    val resignedPlayerIndices: Set<Int> = emptySet(),
    val playerNames: List<String> = players.map { it.name },
    val rules: CustomGameRules = CustomGameRules(),
    val initialHorizontalWalls: Set<Pair<Int, Int>> = emptySet(),
    val initialVerticalWalls: Set<Pair<Int, Int>> = emptySet()
) {
    val isFinished: Boolean get() = winnerIndex != null
    val currentPlayer: PlayerState get() = players[currentPlayerIndex]
    val moveNumber: Int get() = moveHistory.size
    val isInfiniteWalls: Boolean get() = rules.infiniteWalls

    fun allWalls(): List<Wall> = buildList(horizontalWalls.size + verticalWalls.size) {
        horizontalWalls.forEach { (r, c) -> add(Wall(r, c, WallOrientation.HORIZONTAL)) }
        verticalWalls.forEach { (r, c) -> add(Wall(r, c, WallOrientation.VERTICAL)) }
    }

    fun wallNotations(): List<String> = allWalls().map { it.toNotation() }
}

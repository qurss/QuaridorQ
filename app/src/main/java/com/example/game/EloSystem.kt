package com.example.game

import kotlin.math.pow
import kotlin.math.roundToInt

enum class LeagueTier(
    val titleTr: String,
    val minElo: Int,
    val colorHex: Long
) {
    BRONZ("Bronz", 0, 0xFF9E6B47),
    GUMUS("Gümüş", 1100, 0xFF8C96A0),
    ALTIN("Altın", 1300, 0xFFD49A2A),
    PLATIN("Platin", 1500, 0xFF3E8E8E),
    ELMAS("Elmas", 1700, 0xFF4B79C9),
    USTA("Usta", 1900, 0xFF8E4B79),
    BUYUKUSTA("Büyükusta", 2100, 0xFFB87A2A),
    USTAT("Üstat", 2300, 0xFFFF5D6C),
    EFSANE("Efsane", 2500, 0xFFFFD166);

    companion object {
        fun fromElo(elo: Int): LeagueTier =
            entries.lastOrNull { elo >= it.minElo } ?: BRONZ
    }
}

data class AchievementDef(
    val id: String,
    val titleTr: String,
    val descriptionTr: String
)

object EloSystem {

    const val STARTING_ELO = 1200
    const val MIN_ELO = 600
    const val MAX_ELO = 3000

    // 18 Achievements
    val ALL_ACHIEVEMENTS: List<AchievementDef> = listOf(
        AchievementDef("first_win", "İlk Zafer", "İlk maçını kazan."),
        AchievementDef("wall_master", "Duvar Ustası", "Tek bir hamlede rakibin yolunu 4 veya daha fazla kare uzat."),
        AchievementDef("wall_architect", "Duvar Mimarı", "Tek bir hamlede rakibin yolunu 5 veya daha fazla kare uzat."),
        AchievementDef("wall_emperor", "Barikat İmparatoru", "Tek bir hamlede rakibin yolunu 6 veya daha fazla kare uzat."),
        AchievementDef("speed_runner", "Yıldırım Adım", "Bir maçı 14 hamleden kısa sürede kazan."),
        AchievementDef("ultra_fast", "Işık Hızı", "Bir maçı 10 hamleden kısa sürede kazan."),
        AchievementDef("ai_hunter", "Stratejist", "Zor veya üzeri bir yapay zekâyı mağlup et."),
        AchievementDef("expert_slayer", "Uzman Avcısı", "Uzman seviye yapay zekâyı yen."),
        AchievementDef("champion_slayer", "Şampiyon Avcısı", "Şampiyon seviye yapay zekâyı yen."),
        AchievementDef("streak_3", "Üçlü Seri", "Üst üste 3 maç kazan."),
        AchievementDef("streak_5", "Beşli Seri", "Üst üste 5 maç kazan."),
        AchievementDef("streak_7", "Yenilmez Seri", "Üst üste 7 maç kazan."),
        AchievementDef("online_debut", "Çevrimiçi Arena", "İlk çevrimiçi maçını tamamla."),
        AchievementDef("gold_league", "Altın Lig", "Dereceli ELO puanını 1300 üzerine çıkar."),
        AchievementDef("platinum_league", "Platin Lig", "Dereceli ELO puanını 1500 üzerine çıkar."),
        AchievementDef("diamond_league", "Elmas Lig", "Dereceli ELO puanını 1700 üzerine çıkar."),
        AchievementDef("master_league", "Usta Ligi", "Dereceli ELO puanını 1900 üzerine çıkar."),
        AchievementDef("grandmaster_league", "Büyükusta Ligi", "Dereceli ELO puanını 2100 üzerine çıkar.")
    )

    fun kFactor(gamesPlayed: Int, elo: Int): Double = when {
        gamesPlayed < 15 -> 32.0
        elo >= 2000 -> 16.0
        else -> 24.0
    }

    fun expectedScore(playerElo: Int, opponentElo: Int): Double =
        1.0 / (1.0 + 10.0.pow((opponentElo - playerElo) / 400.0))

    fun calculateDelta(
        playerElo: Int,
        opponentElo: Int,
        score: Double,
        gamesPlayed: Int = 20
    ): Int {
        val k = kFactor(gamesPlayed, playerElo)
        val expected = expectedScore(playerElo, opponentElo)
        val delta = (k * (score - expected)).roundToInt()
        val clampedNext = (playerElo + delta).coerceIn(MIN_ELO, MAX_ELO)
        return clampedNext - playerElo
    }

    fun calculateFourPlayerDelta(
        playerElo: Int,
        otherElos: List<Int>,
        placementIndex: Int,
        gamesPlayed: Int = 20
    ): Int {
        if (otherElos.isEmpty()) return 0
        val k = kFactor(gamesPlayed, playerElo) / otherElos.size.toDouble()
        var totalDelta = 0.0
        otherElos.forEachIndexed { idx, oppElo ->
            val rank = if (idx < placementIndex) 0.0 else 1.0
            totalDelta += k * (rank - expectedScore(playerElo, oppElo))
        }
        val rounded = totalDelta.roundToInt()
        val clampedNext = (playerElo + rounded).coerceIn(MIN_ELO, MAX_ELO)
        return clampedNext - playerElo
    }

    fun evaluateUnlockedAchievements(
        existing: Set<String>,
        didWin: Boolean,
        moveCount: Int,
        bestWallDelay: Int,
        aiDifficulty: AiDifficulty?,
        isOnline: Boolean,
        newStreak: Int,
        newElo: Int
    ): Set<String> {
        val unlocked = existing.toMutableSet()
        if (didWin) unlocked.add("first_win")
        if (bestWallDelay >= 4) unlocked.add("wall_master")
        if (bestWallDelay >= 5) unlocked.add("wall_architect")
        if (bestWallDelay >= 6) unlocked.add("wall_emperor")
        if (didWin && moveCount in 1..27) unlocked.add("speed_runner")
        if (didWin && moveCount in 1..19) unlocked.add("ultra_fast")
        if (didWin && aiDifficulty != null && aiDifficulty.ordinal >= AiDifficulty.ZOR.ordinal && aiDifficulty != AiDifficulty.UYARLANABILIR) {
            unlocked.add("ai_hunter")
        }
        if (didWin && aiDifficulty != null && aiDifficulty.ordinal >= AiDifficulty.UZMAN.ordinal && aiDifficulty != AiDifficulty.UYARLANABILIR) {
            unlocked.add("expert_slayer")
        }
        if (didWin && aiDifficulty == AiDifficulty.SAMPIYON) unlocked.add("champion_slayer")
        if (newStreak >= 3) unlocked.add("streak_3")
        if (newStreak >= 5) unlocked.add("streak_5")
        if (newStreak >= 7) unlocked.add("streak_7")
        if (isOnline) unlocked.add("online_debut")
        if (newElo >= LeagueTier.ALTIN.minElo) unlocked.add("gold_league")
        if (newElo >= LeagueTier.PLATIN.minElo) unlocked.add("platinum_league")
        if (newElo >= LeagueTier.ELMAS.minElo) unlocked.add("diamond_league")
        if (newElo >= LeagueTier.USTA.minElo) unlocked.add("master_league")
        if (newElo >= LeagueTier.BUYUKUSTA.minElo) unlocked.add("grandmaster_league")
        return unlocked
    }

    fun analyzeMatch(state: QuoridorGameState): MatchAnalysis {
        val playerStats = state.players.map { p ->
            val moves = state.moveHistory.filter { it.playerIndex == p.index }
            val pawnMoves = moves.count { it.notation.startsWith("M:") }
            val wallMoves = moves.count { it.notation.startsWith("W:") }
            val avgMs = if (moves.isNotEmpty()) moves.map { it.elapsedMs }.average().toLong() else 0L
            val bestDelay = moves.maxOfOrNull { it.bestOpponentPathDelta } ?: 0
            val finalDist = QuoridorEngine.shortestPathLength(p, state.horizontalWalls, state.verticalWalls)
            PlayerMatchStats(
                playerIndex = p.index,
                name = p.name,
                pawnMoves = pawnMoves,
                wallsPlaced = wallMoves,
                wallsRemaining = p.wallsRemaining,
                avgMoveMs = avgMs,
                bestWallDelay = bestDelay,
                finalDistance = finalDist.coerceAtLeast(0)
            )
        }
        return MatchAnalysis(
            totalMoves = state.moveHistory.size,
            winnerIndex = state.winnerIndex,
            playerStats = playerStats
        )
    }
}

data class PlayerMatchStats(
    val playerIndex: Int,
    val name: String,
    val pawnMoves: Int,
    val wallsPlaced: Int,
    val wallsRemaining: Int,
    val avgMoveMs: Long,
    val bestWallDelay: Int,
    val finalDistance: Int
)

data class MatchAnalysis(
    val totalMoves: Int,
    val winnerIndex: Int?,
    val playerStats: List<PlayerMatchStats>
)

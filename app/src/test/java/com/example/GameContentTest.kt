package com.example

import com.example.game.CosmeticProgress
import com.example.game.CosmeticsCatalog
import com.example.game.DailyQuestCatalog
import com.example.game.EloSystem
import com.example.game.EmoteCatalog
import com.example.game.LeagueTier
import com.example.game.ProgressionSystem
import com.example.game.PuzzleCatalog
import com.example.game.PuzzleGoalType
import com.example.game.QuoridorEngine
import com.example.game.QuoridorMove
import com.example.game.TournamentCatalog
import com.example.ui.theme.CustomizationCatalog
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class GameContentTest {

    @Test
    fun allPuzzles_haveValidPathsAndLegalAcceptedMoves() {
        assertEquals(18, PuzzleCatalog.PUZZLES.size)
        for (puzzle in PuzzleCatalog.PUZZLES) {
            val state = puzzle.stateBuilder()
            val p0Before = QuoridorEngine.shortestPathLength(state.players[0], state.horizontalWalls, state.verticalWalls)
            val p1Before = QuoridorEngine.shortestPathLength(state.players[1], state.horizontalWalls, state.verticalWalls)
            assertTrue("Puzzle ${puzzle.id} p0 has no path initially", p0Before >= 0)
            assertTrue("Puzzle ${puzzle.id} p1 has no path initially", p1Before >= 0)
            assertTrue("Puzzle ${puzzle.id} has no accepted moves", puzzle.acceptedMoves.isNotEmpty())

            for (notation in puzzle.acceptedMoves) {
                val move = QuoridorMove.fromNotation(notation)
                assertNotNull("Puzzle ${puzzle.id} invalid notation: $notation", move)
                val applied = QuoridorEngine.applyMove(state, move!!, 0L)
                assertTrue(
                    "Puzzle ${puzzle.id} move $notation failed: ${applied.exceptionOrNull()?.message}",
                    applied.isSuccess
                )
                val after = applied.getOrThrow()
                if (puzzle.goalType == PuzzleGoalType.PLACE_WALL) {
                    val p1After = QuoridorEngine.shortestPathLength(after.players[1], after.horizontalWalls, after.verticalWalls)
                    assertTrue(
                        "Puzzle ${puzzle.id} wall $notation should delay opponent (before=$p1Before, after=$p1After)",
                        p1After > p1Before
                    )
                }
            }
        }
    }

    @Test
    fun progressionSystem_hasHarderCurveAndDeeperRanks() {
        val lv1 = ProgressionSystem.computeLevelInfo(0)
        assertEquals(1, lv1.level)
        assertEquals("Çırak", lv1.titleTr)
        assertEquals(180, lv1.xpForNextLevel)

        val lv2 = ProgressionSystem.computeLevelInfo(180)
        assertEquals(2, lv2.level)
        assertEquals(290, lv2.xpForNextLevel)

        val mythic = ProgressionSystem.computeLevelInfo(200_000)
        assertTrue(mythic.level >= 55)
        assertEquals("Ölümsüz", mythic.titleTr)
    }

    @Test
    fun expandedCatalogs_haveExpectedSizes() {
        assertEquals(10, DailyQuestCatalog.DAILY_QUESTS.size)
        assertEquals(6, TournamentCatalog.ROUNDS.size)
        assertEquals(10, EmoteCatalog.EMOTES.size)
        assertEquals(18, EloSystem.ALL_ACHIEVEMENTS.size)
        assertEquals(9, LeagueTier.entries.size)
        assertEquals(10, CustomizationCatalog.BOARD_THEMES.size)
        assertEquals(8, CustomizationCatalog.WALL_STYLES.size)
        assertEquals(7, CustomizationCatalog.PAWN_STYLES.size)
        assertEquals(12, CustomizationCatalog.AVATARS.size)
    }

    @Test
    fun cosmeticsCatalog_has82ItemsAndNoThirdPartyBrandNames() {
        assertEquals(82, CosmeticsCatalog.totalCount())
        val zero = CosmeticProgress()
        assertEquals(5, CosmeticsCatalog.unlockedCount(zero))

        // Playing 1 match alone unlocks nothing under hard progression
        assertTrue(
            CosmeticsCatalog.newlyUnlockedTitles(zero, CosmeticProgress(totalMatches = 1)).isEmpty()
        )

        // Ensure no third-party site names appear in any cosmetic description
        val allText = buildString {
            CosmeticsCatalog.PROFILE_FRAMES.forEach { append(it.titleTr).append(' ').append(it.descriptionTr).append(' ') }
            CosmeticsCatalog.PAWN_AURAS.forEach { append(it.titleTr).append(' ').append(it.descriptionTr).append(' ') }
            CosmeticsCatalog.MOVE_ANIMATIONS.forEach { append(it.titleTr).append(' ').append(it.descriptionTr).append(' ') }
            CosmeticsCatalog.WALL_EFFECTS.forEach { append(it.titleTr).append(' ').append(it.descriptionTr).append(' ') }
            CosmeticsCatalog.PLAYER_TITLES.forEach { append(it.titleTr).append(' ').append(it.descriptionTr).append(' ') }
        }.lowercase()
        assertFalse("Should not mention third-party site name", allText.contains("chess.com"))
        assertFalse("Should not mention third-party site name", allText.contains("lichess"))

        val mythicProg = CosmeticProgress(
            totalMatches = 480,
            totalWins = 250,
            tournamentCups = 6,
            solvedPuzzles = 18,
            level = 30,
            bestStreak = 6
        )
        assertEquals(82, CosmeticsCatalog.unlockedCount(mythicProg))
    }

    @Test
    fun legacyWallStyle_mapsToHighContrastGold() {
        val resolved = CustomizationCatalog.wallStyle("WALNUT_BRASS")
        assertEquals("ALTIN_BARIYER", resolved.id)
        assertFalse(resolved.titleTr.contains("Ceviz", ignoreCase = true))
    }
}

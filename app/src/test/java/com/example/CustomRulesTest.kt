package com.example

import com.example.game.AiDifficulty
import com.example.game.BoardPreset
import com.example.game.CustomGameRules
import com.example.game.CustomModeCatalog
import com.example.game.INFINITE_WALLS
import com.example.game.QuoridorAi
import com.example.game.QuoridorEngine
import com.example.game.QuoridorMove
import com.example.game.Wall
import com.example.game.WallOrientation
import com.example.game.WallValidationResult
import com.example.ui.theme.ACCENT_PALETTES
import com.example.ui.theme.CustomizationCatalog
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CustomRulesTest {

    @Test
    fun infiniteWalls_neverDecrement_andStillEnforcePathBlocking() {
        val rules = CustomGameRules(infiniteWalls = true)
        var state = QuoridorEngine.initialState(2, rules = rules)
        assertEquals(INFINITE_WALLS, state.players[0].wallsRemaining)
        assertEquals(INFINITE_WALLS, state.players[1].wallsRemaining)

        // Place 12 valid walls alternating turns — more than the standard 10 per player!
        for (col in listOf(0, 2, 4, 6)) {
            val w1 = Wall(1, col, WallOrientation.HORIZONTAL)
            val res1 = QuoridorEngine.applyMove(state, QuoridorMove.PlaceWall(w1))
            assertTrue("P1 wall at $w1 should succeed", res1.isSuccess)
            state = res1.getOrThrow()
            assertEquals(INFINITE_WALLS, state.players[0].wallsRemaining)

            val w2 = Wall(6, col, WallOrientation.HORIZONTAL)
            val res2 = QuoridorEngine.applyMove(state, QuoridorMove.PlaceWall(w2))
            assertTrue("P2 wall at $w2 should succeed", res2.isSuccess)
            state = res2.getOrThrow()
            assertEquals(INFINITE_WALLS, state.players[1].wallsRemaining)
        }

        // Still cannot completely close off the last gap
        val blocking = Wall(0, 7, WallOrientation.VERTICAL)
        state = state.copy(
            horizontalWalls = setOf(1 to 0, 1 to 2, 1 to 4, 1 to 6),
            verticalWalls = emptySet(),
            players = listOf(
                state.players[0].copy(position = com.example.game.Position(8, 4)),
                state.players[1].copy(position = com.example.game.Position(0, 4))
            ),
            currentPlayerIndex = 0
        )
        assertEquals(
            WallValidationResult.BLOCKS_PATH,
            QuoridorEngine.validateWallPlacement(state, blocking, 0)
        )
    }

    @Test
    fun handicapAndWallRegen_workAsConfigured() {
        val rules = CustomGameRules(
            startingWallsPerPlayer = 3,
            opponentWallsOverride = 8,
            wallRegenEveryMoves = 2
        )
        var state = QuoridorEngine.initialState(2, rules = rules)
        assertEquals(3, state.players[0].wallsRemaining)
        assertEquals(8, state.players[1].wallsRemaining)

        // P1 move 1 (pawn up)
        state = QuoridorEngine.applyMove(state, QuoridorMove.PawnMove(com.example.game.Position(7, 4))).getOrThrow()
        assertEquals(3, state.players[0].wallsRemaining)
        // P2 move 1 (pawn down)
        state = QuoridorEngine.applyMove(state, QuoridorMove.PawnMove(com.example.game.Position(1, 4))).getOrThrow()
        assertEquals(8, state.players[1].wallsRemaining)
        // P1 move 2 (triggers +1 wall regen!)
        state = QuoridorEngine.applyMove(state, QuoridorMove.PawnMove(com.example.game.Position(6, 4))).getOrThrow()
        assertEquals(4, state.players[0].wallsRemaining)
    }

    @Test
    fun allBoardPresets_keepValidPaths_for2pAnd4p() {
        for (playerCount in listOf(2, 4)) {
            for (preset in BoardPreset.entries) {
                val rules = CustomGameRules(boardPreset = preset)
                val state = QuoridorEngine.initialState(playerCount, rules = rules, presetSeed = 12345L)
                for (p in state.players) {
                    val dist = QuoridorEngine.shortestPathLength(p, state.horizontalWalls, state.verticalWalls)
                    assertTrue("Preset $preset ($playerCount P) blocked player ${p.index}", dist > 0)
                }
            }
        }
    }

    @Test
    fun undoInCustomPresetMatch_preservesInitialWallsAndRules() {
        val rules = CustomGameRules(
            infiniteWalls = true,
            boardPreset = BoardPreset.MERKEZ_KALE
        )
        val initial = QuoridorEngine.initialState(2, rules = rules, presetSeed = 77L)
        val initialCount = initial.horizontalWalls.size + initial.verticalWalls.size
        assertTrue(initialCount > 0)

        val after1 = QuoridorEngine.applyMove(initial, QuoridorMove.PawnMove(com.example.game.Position(7, 4))).getOrThrow()
        val undone = QuoridorEngine.undoMoves(after1, 1)
        assertEquals(initial.horizontalWalls, undone.horizontalWalls)
        assertEquals(initial.verticalWalls, undone.verticalWalls)
        assertTrue(undone.rules.infiniteWalls)
        assertEquals(INFINITE_WALLS, undone.players[0].wallsRemaining)
    }

    @Test
    fun aiInInfiniteWallsMode_returnsLegalMoveQuickly() {
        val rules = CustomGameRules(infiniteWalls = true, boardPreset = BoardPreset.CIFT_KAPI)
        var state = QuoridorEngine.initialState(2, rules = rules, presetSeed = 42L)
        val move = QuoridorAi.chooseBestMove(state, AiDifficulty.ORTA, seed = 42L)
        val applied = QuoridorEngine.applyMove(state, move)
        assertTrue("AI move $move should be legal in infinite wall mode", applied.isSuccess)
        state = applied.getOrThrow()
        assertEquals(INFINITE_WALLS, state.players[0].wallsRemaining)
    }

    @Test
    fun curatedLookPresets_andAccentPalettes_areConsistent() {
        assertEquals(6, CustomizationCatalog.CURATED_LOOK_PRESETS.size)
        assertEquals(6, ACCENT_PALETTES.size)
        assertEquals(6, CustomModeCatalog.PRESETS.size)
        val themeIds = CustomizationCatalog.BOARD_THEMES.map { it.id }.toSet()
        val wallIds = CustomizationCatalog.WALL_STYLES.map { it.id }.toSet()
        val pawnIds = CustomizationCatalog.PAWN_STYLES.map { it.id }.toSet()
        val accentIds = ACCENT_PALETTES.map { it.id }.toSet()
        for (preset in CustomizationCatalog.CURATED_LOOK_PRESETS) {
            assertTrue("Missing theme ${preset.boardThemeId}", preset.boardThemeId in themeIds)
            assertTrue("Missing wall ${preset.wallStyleId}", preset.wallStyleId in wallIds)
            assertTrue("Missing pawn ${preset.pawnStyleId}", preset.pawnStyleId in pawnIds)
            assertTrue("Missing accent ${preset.accentPaletteId}", preset.accentPaletteId in accentIds)
        }
    }
}

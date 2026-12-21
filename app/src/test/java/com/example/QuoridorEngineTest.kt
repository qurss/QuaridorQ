package com.example

import com.example.game.AiDifficulty
import com.example.game.EloSystem
import com.example.game.LeagueTier
import com.example.game.Position
import com.example.game.QuoridorAi
import com.example.game.QuoridorEngine
import com.example.game.QuoridorMove
import com.example.game.Wall
import com.example.game.WallOrientation
import com.example.game.WallValidationResult
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class QuoridorEngineTest {

    @Test
    fun initialStates_matchOfficialRules() {
        val s2 = QuoridorEngine.initialState(2)
        assertEquals(2, s2.playerCount)
        assertEquals(Position(8, 4), s2.players[0].position)
        assertEquals(Position(0, 4), s2.players[1].position)
        assertEquals(10, s2.players[0].wallsRemaining)
        assertEquals(10, s2.players[1].wallsRemaining)

        val s4 = QuoridorEngine.initialState(4)
        assertEquals(4, s4.playerCount)
        assertTrue(s4.players.all { it.wallsRemaining == 5 })
        assertEquals(Position(8, 4), s4.players[0].position)
        assertEquals(Position(4, 8), s4.players[1].position)
        assertEquals(Position(0, 4), s4.players[2].position)
        assertEquals(Position(4, 0), s4.players[3].position)
    }

    @Test
    fun straightJump_andDiagonalWhenWallBlocksBehind() {
        val base = QuoridorEngine.initialState(2)
        val playersClose = listOf(
            base.players[0].copy(position = Position(4, 4)),
            base.players[1].copy(position = Position(3, 4))
        )
        val faceToFace = base.copy(players = playersClose)

        // Straight jump over opponent at (3,4) -> (2,4)
        val straightMoves = QuoridorEngine.getValidPawnMoves(faceToFace, 0)
        assertTrue(Position(2, 4) in straightMoves)
        assertFalse(Position(3, 4) in straightMoves)

        // Place horizontal wall directly behind opponent between row 2 and 3
        val withBackWall = faceToFace.copy(horizontalWalls = setOf(2 to 4))
        val diagMoves = QuoridorEngine.getValidPawnMoves(withBackWall, 0)
        assertFalse(Position(2, 4) in diagMoves)
        assertTrue(Position(3, 3) in diagMoves)
        assertTrue(Position(3, 5) in diagMoves)
    }

    @Test
    fun wallValidation_rejectsOverlapCrossingAndPathBlock() {
        val state = QuoridorEngine.initialState(2).copy(
            horizontalWalls = setOf(4 to 4)
        )

        // Exact same wall
        assertEquals(
            WallValidationResult.OVERLAPS_EXISTING,
            QuoridorEngine.validateWallPlacement(state, Wall(4, 4, WallOrientation.HORIZONTAL))
        )
        // Collinear overlap
        assertEquals(
            WallValidationResult.OVERLAPS_EXISTING,
            QuoridorEngine.validateWallPlacement(state, Wall(4, 5, WallOrientation.HORIZONTAL))
        )
        // Crossing perpendicular wall
        assertEquals(
            WallValidationResult.CROSSES_EXISTING,
            QuoridorEngine.validateWallPlacement(state, Wall(4, 4, WallOrientation.VERTICAL))
        )
        // Adjacent non-overlapping wall is valid
        assertEquals(
            WallValidationResult.VALID,
            QuoridorEngine.validateWallPlacement(state, Wall(4, 6, WallOrientation.HORIZONTAL))
        )

        // Construct a legal non-crossing pocket around Player 1 at (0,4) across cells (0,3) and (0,4)
        val trapState = QuoridorEngine.initialState(2).copy(
            players = listOf(
                QuoridorEngine.initialState(2).players[0],
                QuoridorEngine.initialState(2).players[1].copy(position = Position(0, 4))
            ),
            horizontalWalls = setOf(0 to 3), // Blocks down from (0,3) and (0,4)
            verticalWalls = setOf(0 to 4)    // Blocks right from (0,4)
        )
        // Closing the left side of (0,3) traps Player 1 inside {(0,3), (0,4)} with zero path to row 8
        assertEquals(
            WallValidationResult.BLOCKS_PATH,
            QuoridorEngine.validateWallPlacement(trapState, Wall(0, 2, WallOrientation.VERTICAL))
        )
    }

    @Test
    fun winCondition_andUndoReplayConsistency() {
        val nearWin = QuoridorEngine.initialState(2).copy(
            players = listOf(
                QuoridorEngine.initialState(2).players[0].copy(position = Position(1, 4)),
                QuoridorEngine.initialState(2).players[1].copy(position = Position(5, 4))
            )
        )
        val finished = QuoridorEngine.applyMove(nearWin, QuoridorMove.PawnMove(Position(0, 4))).getOrThrow()
        assertTrue(finished.isFinished)
        assertEquals(0, finished.winnerIndex)

        // Further moves rejected after finish
        assertTrue(QuoridorEngine.applyMove(finished, QuoridorMove.PawnMove(Position(6, 4))).isFailure)

        // Undo & replay
        var s = QuoridorEngine.initialState(2)
        s = QuoridorEngine.applyMove(s, QuoridorMove.PawnMove(Position(7, 4))).getOrThrow()
        s = QuoridorEngine.applyMove(s, QuoridorMove.PawnMove(Position(1, 4))).getOrThrow()
        s = QuoridorEngine.applyMove(s, QuoridorMove.PlaceWall(Wall(1, 4, WallOrientation.HORIZONTAL))).getOrThrow()
        assertEquals(3, s.moveNumber)
        assertEquals(9, s.players[0].wallsRemaining)

        val undone = QuoridorEngine.undoMoves(s, 1, emptySet())
        assertEquals(2, undone.moveNumber)
        assertEquals(10, undone.players[0].wallsRemaining)
        assertTrue(undone.horizontalWalls.isEmpty())
    }

    @Test
    fun aiDifficulties_alwaysProduceLegalMovesAndTakeImmediateWin() {
        val base = QuoridorEngine.initialState(2)
        // AI (player 1) one step from goal line row 8
        val winNow = base.copy(
            players = listOf(
                base.players[0].copy(position = Position(2, 4)),
                base.players[1].copy(position = Position(7, 4))
            ),
            currentPlayerIndex = 1
        )
        for (diff in AiDifficulty.entries) {
            val chosen = QuoridorAi.chooseBestMove(winNow, diff, playerElo = 1350, seed = 7L)
            assertEquals("Diff $diff must take winning move", QuoridorMove.PawnMove(Position(8, 4)), chosen)
        }

        // Verify AI produces legal strategic moves in midgame 2P and 4P
        val mid2p = base.copy(
            players = listOf(
                base.players[0].copy(position = Position(4, 4)),
                base.players[1].copy(position = Position(4, 2))
            ),
            currentPlayerIndex = 1
        )
        val champMove = QuoridorAi.chooseBestMove(mid2p, AiDifficulty.SAMPIYON, seed = 1L)
        assertTrue(QuoridorEngine.applyMove(mid2p, champMove).isSuccess)

        val s4 = QuoridorEngine.initialState(4).copy(currentPlayerIndex = 1)
        val ai4Move = QuoridorAi.chooseBestMove(s4, AiDifficulty.ZOR, seed = 3L)
        assertNotNull(ai4Move)
        assertTrue(QuoridorEngine.applyMove(s4, ai4Move).isSuccess)
    }

    @Test
    fun eloSystem_andLeaguesWorkAccurately() {
        val winDelta = EloSystem.calculateDelta(1200, 1200, 1.0, gamesPlayed = 10)
        val lossDelta = EloSystem.calculateDelta(1200, 1200, 0.0, gamesPlayed = 10)
        assertEquals(16, winDelta)
        assertEquals(-16, lossDelta)

        assertEquals(LeagueTier.BRONZ, LeagueTier.fromElo(950))
        assertEquals(LeagueTier.GUMUS, LeagueTier.fromElo(1200))
        assertEquals(LeagueTier.ALTIN, LeagueTier.fromElo(1350))
        assertEquals(LeagueTier.BUYUKUSTA, LeagueTier.fromElo(2150))

        val delta4pFirst = EloSystem.calculateFourPlayerDelta(1200, listOf(1200, 1200, 1200), placementIndex = 0)
        val delta4pLast = EloSystem.calculateFourPlayerDelta(1200, listOf(1200, 1200, 1200), placementIndex = 3)
        assertTrue(delta4pFirst > 0)
        assertTrue(delta4pLast < 0)
    }
}

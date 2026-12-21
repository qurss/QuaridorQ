package com.example.game

import java.util.ArrayDeque

/**
 * Pure Kotlin authoritative Quoridor rules engine.
 * Single source of truth for move validation, BFS path checking, jumps, diagonals,
 * 2-player and 4-player rules, replay reconstruction, and undo support.
 */
object QuoridorEngine {

    private val ORTHO_DIRS = arrayOf(
        -1 to 0, // Up (row--)
        1 to 0,  // Down (row++)
        0 to -1, // Left (col--)
        0 to 1   // Right (col++)
    )

    fun initialState(
        playerCount: Int,
        playerNames: List<String>? = null,
        botIndices: Set<Int> = emptySet(),
        rules: CustomGameRules = CustomGameRules(),
        presetSeed: Long = System.nanoTime(),
        fixedInitialWalls: Pair<Set<Pair<Int, Int>>, Set<Pair<Int, Int>>>? = null
    ): QuoridorGameState {
        require(playerCount == 2 || playerCount == 4) { "Quoridor yalnızca 2 veya 4 oyuncu destekler." }
        val defaultWalls = if (playerCount == 2) 10 else 5
        val p1Walls = when {
            rules.infiniteWalls -> INFINITE_WALLS
            else -> (rules.startingWallsPerPlayer ?: defaultWalls).coerceIn(0, 25)
        }
        val oppWalls = when {
            rules.infiniteWalls -> INFINITE_WALLS
            rules.opponentWallsOverride != null -> rules.opponentWallsOverride.coerceIn(0, 25)
            else -> p1Walls
        }

        val players = if (playerCount == 2) {
            listOf(
                PlayerState(
                    index = 0,
                    name = playerNames?.getOrNull(0) ?: "Oyuncu 1",
                    position = Position(8, 4),
                    wallsRemaining = p1Walls,
                    goalAxis = GoalAxis.ROW,
                    goalValue = 0,
                    isBot = 0 in botIndices
                ),
                PlayerState(
                    index = 1,
                    name = playerNames?.getOrNull(1) ?: "Oyuncu 2",
                    position = Position(0, 4),
                    wallsRemaining = oppWalls,
                    goalAxis = GoalAxis.ROW,
                    goalValue = 8,
                    isBot = 1 in botIndices
                )
            )
        } else {
            listOf(
                PlayerState(
                    index = 0,
                    name = playerNames?.getOrNull(0) ?: "Oyuncu 1",
                    position = Position(8, 4),
                    wallsRemaining = p1Walls,
                    goalAxis = GoalAxis.ROW,
                    goalValue = 0,
                    isBot = 0 in botIndices
                ),
                PlayerState(
                    index = 1,
                    name = playerNames?.getOrNull(1) ?: "Oyuncu 2",
                    position = Position(4, 8),
                    wallsRemaining = oppWalls,
                    goalAxis = GoalAxis.COL,
                    goalValue = 0,
                    isBot = 1 in botIndices
                ),
                PlayerState(
                    index = 2,
                    name = playerNames?.getOrNull(2) ?: "Oyuncu 3",
                    position = Position(0, 4),
                    wallsRemaining = oppWalls,
                    goalAxis = GoalAxis.ROW,
                    goalValue = 8,
                    isBot = 2 in botIndices
                ),
                PlayerState(
                    index = 3,
                    name = playerNames?.getOrNull(3) ?: "Oyuncu 4",
                    position = Position(4, 0),
                    wallsRemaining = oppWalls,
                    goalAxis = GoalAxis.COL,
                    goalValue = 8,
                    isBot = 3 in botIndices
                )
            )
        }
        val (initH, initV) = fixedInitialWalls ?: CustomModeCatalog.generatePresetWalls(
            preset = rules.boardPreset,
            players = players,
            seed = presetSeed
        )
        val starter = when {
            rules.randomizeStarter -> kotlin.random.Random(presetSeed).nextInt(playerCount)
            rules.opponentStarts -> 1.coerceAtMost(playerCount - 1)
            else -> 0
        }
        return QuoridorGameState(
            playerCount = playerCount,
            players = players,
            horizontalWalls = initH,
            verticalWalls = initV,
            currentPlayerIndex = starter,
            playerNames = players.map { it.name },
            rules = rules,
            initialHorizontalWalls = initH,
            initialVerticalWalls = initV
        )
    }

    /**
     * Checks whether an orthogonal edge between adjacent squares (r1, c1) and (r2, c2)
     * is blocked by any placed horizontal or vertical wall.
     */
    fun isEdgeBlocked(
        r1: Int,
        c1: Int,
        r2: Int,
        c2: Int,
        horizontalWalls: Set<Pair<Int, Int>>,
        verticalWalls: Set<Pair<Int, Int>>
    ): Boolean {
        return when {
            r2 == r1 - 1 && c2 == c1 -> { // Moving up
                (r2 to c1) in horizontalWalls || (r2 to (c1 - 1)) in horizontalWalls
            }
            r2 == r1 + 1 && c2 == c1 -> { // Moving down
                (r1 to c1) in horizontalWalls || (r1 to (c1 - 1)) in horizontalWalls
            }
            c2 == c1 - 1 && r2 == r1 -> { // Moving left
                (r1 to c2) in verticalWalls || ((r1 - 1) to c2) in verticalWalls
            }
            c2 == c1 + 1 && r2 == r1 -> { // Moving right
                (r1 to c1) in verticalWalls || ((r1 - 1) to c1) in verticalWalls
            }
            else -> true
        }
    }

    fun getValidPawnMoves(state: QuoridorGameState, playerIndex: Int = state.currentPlayerIndex): List<Position> {
        if (state.isFinished) return emptyList()
        val player = state.players[playerIndex]
        val origin = player.position
        val occupied = HashSet<Position>(state.playerCount)
        state.players.forEachIndexed { idx, p ->
            if (idx != playerIndex && idx !in state.resignedPlayerIndices) {
                occupied.add(p.position)
            }
        }

        val valid = LinkedHashSet<Position>(6)
        for ((dr, dc) in ORTHO_DIRS) {
            val adjR = origin.row + dr
            val adjC = origin.col + dc
            val adj = Position(adjR, adjC)
            if (!adj.isInBounds()) continue
            if (isEdgeBlocked(origin.row, origin.col, adjR, adjC, state.horizontalWalls, state.verticalWalls)) {
                continue
            }

            if (adj !in occupied) {
                valid.add(adj)
            } else {
                // Attempt straight jump over adjacent opponent
                val jumpR = adjR + dr
                val jumpC = adjC + dc
                val jump = Position(jumpR, jumpC)
                val straightJumpPossible = jump.isInBounds() &&
                    !isEdgeBlocked(adjR, adjC, jumpR, jumpC, state.horizontalWalls, state.verticalWalls) &&
                    jump !in occupied

                if (straightJumpPossible) {
                    valid.add(jump)
                } else {
                    // Straight jump blocked by wall, board border, or another pawn: allow diagonal sidesteps
                    val perp1 = -dc to dr
                    val perp2 = dc to -dr
                    for ((pdr, pdc) in listOf(perp1, perp2)) {
                        val diagR = adjR + pdr
                        val diagC = adjC + pdc
                        val diag = Position(diagR, diagC)
                        if (diag.isInBounds() &&
                            !isEdgeBlocked(adjR, adjC, diagR, diagC, state.horizontalWalls, state.verticalWalls) &&
                            diag !in occupied
                        ) {
                            valid.add(diag)
                        }
                    }
                }
            }
        }
        return valid.toList()
    }

    fun validateWallPlacement(
        state: QuoridorGameState,
        wall: Wall,
        playerIndex: Int = state.currentPlayerIndex
    ): WallValidationResult {
        if (state.isFinished) return WallValidationResult.OUT_OF_BOUNDS
        val player = state.players[playerIndex]
        if (!state.rules.infiniteWalls && player.wallsRemaining <= 0) return WallValidationResult.NO_WALLS_LEFT
        if (!wall.isInBounds()) return WallValidationResult.OUT_OF_BOUNDS

        val anchor = wall.row to wall.col
        when (wall.orientation) {
            WallOrientation.HORIZONTAL -> {
                if (anchor in state.horizontalWalls) return WallValidationResult.OVERLAPS_EXISTING
                if ((wall.row to (wall.col - 1)) in state.horizontalWalls ||
                    (wall.row to (wall.col + 1)) in state.horizontalWalls
                ) {
                    return WallValidationResult.OVERLAPS_EXISTING
                }
                if (anchor in state.verticalWalls) return WallValidationResult.CROSSES_EXISTING
            }
            WallOrientation.VERTICAL -> {
                if (anchor in state.verticalWalls) return WallValidationResult.OVERLAPS_EXISTING
                if (((wall.row - 1) to wall.col) in state.verticalWalls ||
                    ((wall.row + 1) to wall.col) in state.verticalWalls
                ) {
                    return WallValidationResult.OVERLAPS_EXISTING
                }
                if (anchor in state.horizontalWalls) return WallValidationResult.CROSSES_EXISTING
            }
        }

        // Verify all active players retain at least one path to their goal line
        val nextH = if (wall.orientation == WallOrientation.HORIZONTAL) {
            state.horizontalWalls + anchor
        } else state.horizontalWalls
        val nextV = if (wall.orientation == WallOrientation.VERTICAL) {
            state.verticalWalls + anchor
        } else state.verticalWalls

        for (p in state.players) {
            if (p.index in state.resignedPlayerIndices) continue
            if (shortestPathLength(p, nextH, nextV) < 0) {
                return WallValidationResult.BLOCKS_PATH
            }
        }
        return WallValidationResult.VALID
    }

    /**
     * BFS shortest path distance from player's current position to their target line.
     * Returns -1 if unreachable.
     */
    fun shortestPathLength(
        player: PlayerState,
        horizontalWalls: Set<Pair<Int, Int>>,
        verticalWalls: Set<Pair<Int, Int>>
    ): Int {
        if (player.hasReachedGoal()) return 0
        val visited = BooleanArray(BOARD_SIZE * BOARD_SIZE)
        val queue = ArrayDeque<Int>(32)
        val dist = IntArray(BOARD_SIZE * BOARD_SIZE) { -1 }

        val startKey = player.position.row * BOARD_SIZE + player.position.col
        visited[startKey] = true
        dist[startKey] = 0
        queue.add(startKey)

        while (queue.isNotEmpty()) {
            val cur = queue.removeFirst()
            val r = cur / BOARD_SIZE
            val c = cur % BOARD_SIZE
            val nextDist = dist[cur] + 1

            for ((dr, dc) in ORTHO_DIRS) {
                val nr = r + dr
                val nc = c + dc
                if (nr !in 0 until BOARD_SIZE || nc !in 0 until BOARD_SIZE) continue
                val nKey = nr * BOARD_SIZE + nc
                if (visited[nKey]) continue
                if (isEdgeBlocked(r, c, nr, nc, horizontalWalls, verticalWalls)) continue
                if (isGoal(player.goalAxis, player.goalValue, nr, nc)) return nextDist
                visited[nKey] = true
                dist[nKey] = nextDist
                queue.add(nKey)
            }
        }
        return -1
    }

    /**
     * Computes one shortest path as a list of Positions (including start and goal) for UI hints & analysis.
     */
    fun findShortestPath(
        player: PlayerState,
        horizontalWalls: Set<Pair<Int, Int>>,
        verticalWalls: Set<Pair<Int, Int>>
    ): List<Position> {
        if (player.hasReachedGoal()) return listOf(player.position)
        val visited = BooleanArray(BOARD_SIZE * BOARD_SIZE)
        val parent = IntArray(BOARD_SIZE * BOARD_SIZE) { -1 }
        val queue = ArrayDeque<Int>(48)

        val startKey = player.position.row * BOARD_SIZE + player.position.col
        visited[startKey] = true
        queue.add(startKey)

        var goalKey = -1
        while (queue.isNotEmpty()) {
            val cur = queue.removeFirst()
            val r = cur / BOARD_SIZE
            val c = cur % BOARD_SIZE
            for ((dr, dc) in ORTHO_DIRS) {
                val nr = r + dr
                val nc = c + dc
                if (nr !in 0 until BOARD_SIZE || nc !in 0 until BOARD_SIZE) continue
                val nKey = nr * BOARD_SIZE + nc
                if (visited[nKey]) continue
                if (isEdgeBlocked(r, c, nr, nc, horizontalWalls, verticalWalls)) continue
                visited[nKey] = true
                parent[nKey] = cur
                if (isGoal(player.goalAxis, player.goalValue, nr, nc)) {
                    goalKey = nKey
                    break
                }
                queue.add(nKey)
            }
            if (goalKey >= 0) break
        }
        if (goalKey < 0) return emptyList()
        val path = ArrayList<Position>()
        var cur = goalKey
        while (cur != -1) {
            path.add(Position(cur / BOARD_SIZE, cur % BOARD_SIZE))
            cur = parent[cur]
        }
        path.reverse()
        return path
    }

    private fun isGoal(axis: GoalAxis, value: Int, row: Int, col: Int): Boolean =
        if (axis == GoalAxis.ROW) row == value else col == value

    fun applyMove(
        state: QuoridorGameState,
        move: QuoridorMove,
        elapsedMs: Long = 0L
    ): Result<QuoridorGameState> {
        if (state.isFinished) {
            return Result.failure(IllegalStateException("Maç zaten sona erdi."))
        }
        val activeIdx = state.currentPlayerIndex
        val activePlayer = state.players[activeIdx]

        // Precompute opponent shortest paths for analytics delta
        val oppPathsBefore = state.players
            .filter { it.index != activeIdx && it.index !in state.resignedPlayerIndices }
            .associate { it.index to shortestPathLength(it, state.horizontalWalls, state.verticalWalls) }

        val updatedPlayers: List<PlayerState>
        val updatedH: Set<Pair<Int, Int>>
        val updatedV: Set<Pair<Int, Int>>
        val winner: Int?

        when (move) {
            is QuoridorMove.PawnMove -> {
                val legalMoves = getValidPawnMoves(state, activeIdx)
                if (move.target !in legalMoves) {
                    return Result.failure(IllegalArgumentException("Geçersiz piyon hamlesi: ${move.target.toAlgebraic()}"))
                }
                val movedPlayer = activePlayer.copy(position = move.target)
                updatedPlayers = state.players.toMutableList().apply { set(activeIdx, movedPlayer) }
                updatedH = state.horizontalWalls
                updatedV = state.verticalWalls
                winner = if (movedPlayer.hasReachedGoal()) activeIdx else null
            }
            is QuoridorMove.PlaceWall -> {
                val validation = validateWallPlacement(state, move.wall, activeIdx)
                if (validation != WallValidationResult.VALID) {
                    return Result.failure(IllegalArgumentException(validation.turkishMessage()))
                }
                val nextWalls = if (state.rules.infiniteWalls) {
                    INFINITE_WALLS
                } else {
                    (activePlayer.wallsRemaining - 1).coerceAtLeast(0)
                }
                val decremented = activePlayer.copy(wallsRemaining = nextWalls)
                updatedPlayers = state.players.toMutableList().apply { set(activeIdx, decremented) }
                if (move.wall.orientation == WallOrientation.HORIZONTAL) {
                    updatedH = state.horizontalWalls + (move.wall.row to move.wall.col)
                    updatedV = state.verticalWalls
                } else {
                    updatedH = state.horizontalWalls
                    updatedV = state.verticalWalls + (move.wall.row to move.wall.col)
                }
                winner = null
            }
        }

        // Wall regeneration rule (grants +1 wall every N moves made by this player)
        val regenPlayers = if (
            winner == null &&
            !state.rules.infiniteWalls &&
            state.rules.wallRegenEveryMoves > 0
        ) {
            val movesByActive = state.moveHistory.count { it.playerIndex == activeIdx } + 1
            if (movesByActive % state.rules.wallRegenEveryMoves == 0) {
                updatedPlayers.toMutableList().apply {
                    val cur = get(activeIdx)
                    set(activeIdx, cur.copy(wallsRemaining = (cur.wallsRemaining + 1).coerceAtMost(25)))
                }
            } else updatedPlayers
        } else updatedPlayers

        val selfPathAfter = shortestPathLength(regenPlayers[activeIdx], updatedH, updatedV)
        val bestOppDelta = oppPathsBefore.entries.maxOfOrNull { (idx, beforeLen) ->
            val afterLen = shortestPathLength(regenPlayers[idx], updatedH, updatedV)
            (afterLen - beforeLen)
        } ?: 0

        val record = MoveRecord(
            moveNumber = state.moveHistory.size + 1,
            playerIndex = activeIdx,
            notation = move.toNotation(),
            displayLabel = move.toTurkishLabel(),
            elapsedMs = elapsedMs,
            playerPathAfter = selfPathAfter,
            bestOpponentPathDelta = bestOppDelta.coerceAtLeast(0)
        )

        val nextPlayerIdx = if (winner != null) activeIdx else nextActivePlayerIndex(
            from = activeIdx,
            playerCount = state.playerCount,
            resigned = state.resignedPlayerIndices
        )

        return Result.success(
            state.copy(
                players = regenPlayers,
                horizontalWalls = updatedH,
                verticalWalls = updatedV,
                currentPlayerIndex = nextPlayerIdx,
                moveHistory = state.moveHistory + record,
                winnerIndex = winner
            )
        )
    }

    fun resignPlayer(state: QuoridorGameState, playerIndex: Int): QuoridorGameState {
        if (state.isFinished) return state
        val newResigned = state.resignedPlayerIndices + playerIndex
        val remaining = (0 until state.playerCount).filter { it !in newResigned }
        val winner = if (remaining.size == 1) remaining.first() else null
        val nextTurn = if (winner != null) winner else if (state.currentPlayerIndex == playerIndex) {
            nextActivePlayerIndex(playerIndex, state.playerCount, newResigned)
        } else state.currentPlayerIndex
        return state.copy(
            resignedPlayerIndices = newResigned,
            winnerIndex = winner,
            currentPlayerIndex = nextTurn
        )
    }

    fun nextActivePlayerIndex(from: Int, playerCount: Int, resigned: Set<Int>): Int {
        for (step in 1..playerCount) {
            val idx = (from + step) % playerCount
            if (idx !in resigned) return idx
        }
        return from
    }

    /**
     * Rebuilds a game state cleanly up to [moveCount] moves from scratch (for Undo & Analysis Replay).
     */
    fun replay(
        playerCount: Int,
        playerNames: List<String>,
        botIndices: Set<Int>,
        moveNotations: List<String>,
        moveCount: Int = moveNotations.size,
        rules: CustomGameRules = CustomGameRules(),
        initialHorizontalWalls: Set<Pair<Int, Int>> = emptySet(),
        initialVerticalWalls: Set<Pair<Int, Int>> = emptySet()
    ): QuoridorGameState {
        val fixedWalls = if (initialHorizontalWalls.isNotEmpty() || initialVerticalWalls.isNotEmpty()) {
            initialHorizontalWalls to initialVerticalWalls
        } else null
        // Preserve deterministic starter during replay (ignore randomizeStarter when recreating exact history)
        val replayRules = rules.copy(randomizeStarter = false)
        var state = initialState(playerCount, playerNames, botIndices, replayRules, fixedInitialWalls = fixedWalls)
        val limit = moveCount.coerceIn(0, moveNotations.size)
        for (i in 0 until limit) {
            val move = QuoridorMove.fromNotation(moveNotations[i]) ?: continue
            val res = applyMove(state, move)
            if (res.isSuccess) state = res.getOrThrow()
        }
        return state
    }

    /**
     * Returns a new state with [steps] moves undone (e.g., 2 steps in AI mode to undo both AI and player move).
     */
    fun undoMoves(
        state: QuoridorGameState,
        steps: Int,
        botIndices: Set<Int> = state.players.filter { it.isBot }.map { it.index }.toSet()
    ): QuoridorGameState {
        val targetCount = (state.moveHistory.size - steps).coerceAtLeast(0)
        return replay(
            playerCount = state.playerCount,
            playerNames = state.playerNames,
            botIndices = botIndices,
            moveNotations = state.moveHistory.map { it.notation },
            moveCount = targetCount,
            rules = state.rules,
            initialHorizontalWalls = state.initialHorizontalWalls,
            initialVerticalWalls = state.initialVerticalWalls
        )
    }
}

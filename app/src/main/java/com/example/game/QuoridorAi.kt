package com.example.game

import java.util.Random
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

/**
 * Genuine strategic Quoridor AI engine running 100% locally offline.
 *
 * Uses a zero-allocation fast board representation with generation-stamped BFS,
 * Iterative Deepening Minimax + Alpha-Beta pruning, Transposition Table caching,
 * critical-path strategic wall pruning, tempo/economy heuristics, and MaxN/Paranoid
 * evaluation for 4-player matches.
 */
object QuoridorAi {

    private val DR = intArrayOf(-1, 1, 0, 0)
    private val DC = intArrayOf(0, 0, -1, 1)
    private const val INF = 1_000_000
    private const val WIN_SCORE = 100_000

    /**
     * Computes the best move for [state.currentPlayerIndex] according to [difficulty].
     * When [difficulty] is [AiDifficulty.UYARLANABILIR], it adapts to [playerElo] and [recentWinRate].
     */
    fun chooseBestMove(
        state: QuoridorGameState,
        difficulty: AiDifficulty,
        playerElo: Int = 1200,
        recentWinRate: Float = 0.5f,
        seed: Long = System.nanoTime()
    ): QuoridorMove {
        val effectiveDiff = if (difficulty == AiDifficulty.UYARLANABILIR) {
            AiDifficulty.resolveAdaptive(playerElo, recentWinRate)
        } else difficulty

        val board = FastBoard.fromState(state)
        val me = board.turn
        val deadline = System.currentTimeMillis() + effectiveDiff.timeBudgetMs
        val tt = HashMap<Long, TTEntry>(4096)
        val rng = Random(seed)

        return if (board.playerCount == 2) {
            chooseTwoPlayerMove(board, me, effectiveDiff, deadline, tt, rng)
        } else {
            chooseFourPlayerMove(board, me, effectiveDiff, deadline, rng)
        }
    }

    /**
     * Computes a strong hint move for the human player.
     */
    fun suggestHint(state: QuoridorGameState): QuoridorMove? {
        if (state.isFinished) return null
        return chooseBestMove(state, AiDifficulty.UZMAN, seed = 42L)
    }

    private fun chooseTwoPlayerMove(
        board: FastBoard,
        me: Int,
        diff: AiDifficulty,
        deadline: Long,
        tt: HashMap<Long, TTEntry>,
        rng: Random
    ): QuoridorMove {
        val opp = 1 - me
        val rootMoves = board.generateCandidateMoves(me, diff.wallCandidateLimit, includeDefensiveWalls = diff.ordinal >= AiDifficulty.ZOR.ordinal)
        if (rootMoves.isEmpty()) {
            return QuoridorMove.PawnMove(Position(board.pr[me], board.pc[me]))
        }

        // Immediate winning check
        for (m in rootMoves) {
            if (m.isPawnMove && board.isGoal(me, m.targetR, m.targetC)) {
                return m.toQuoridorMove()
            }
        }

        // Easy mode: fast 1-ply with limited walls and gentle noise so beginners have fun
        if (diff == AiDifficulty.KOLAY) {
            val scored = rootMoves.map { m ->
                val undo = board.applyMove(m)
                val baseScore = evaluateTwoPlayer(board, me, diff)
                board.undoMove(undo)
                val wallPenalty = if (!m.isPawnMove) 18.0 else 0.0
                val noise = (rng.nextDouble() * 2.0 - 1.0) * diff.noiseWeight * 16.0
                m to (baseScore - wallPenalty + noise)
            }.sortedByDescending { it.second }
            return scored.first().first.toQuoridorMove()
        }

        var bestMove = rootMoves.first()
        var orderedMoves: List<FastMove> = rootMoves
        val maxDepth = diff.baseDepth
        var timedOut = false

        val ctx = SearchContext(deadline = deadline, tt = tt, diff = diff, rootPlayer = me)

        for (depth in 1..maxDepth) {
            val scoredAtDepth = ArrayList<Pair<FastMove, Int>>(orderedMoves.size)
            var alpha = -INF
            val beta = INF
            var currentBest = orderedMoves.first()
            var currentBestScore = -INF

            for (m in orderedMoves) {
                if (depth > 1 && System.currentTimeMillis() > deadline) {
                    timedOut = true
                    break
                }
                val undo = board.applyMove(m)
                val score = -negamax(board, opp, depth - 1, -beta, -alpha, ctx)
                board.undoMove(undo)

                if (ctx.aborted) {
                    timedOut = true
                    break
                }
                scoredAtDepth.add(m to score)
                if (score > currentBestScore) {
                    currentBestScore = score
                    currentBest = m
                }
                if (score > alpha) alpha = score
            }

            if (!timedOut && scoredAtDepth.isNotEmpty()) {
                if (diff.noiseWeight > 0.0 && scoredAtDepth.size >= 2) {
                    val jittered = scoredAtDepth.map { (mv, sc) ->
                        val noise = ((rng.nextDouble() * 2.0 - 1.0) * diff.noiseWeight * 14.0).toInt()
                        mv to (sc + noise)
                    }.sortedByDescending { it.second }
                    bestMove = jittered.first().first
                    orderedMoves = jittered.map { it.first }
                } else {
                    scoredAtDepth.sortByDescending { it.second }
                    bestMove = currentBest
                    orderedMoves = scoredAtDepth.map { it.first }
                }
                if (currentBestScore >= WIN_SCORE - 10) break
            } else {
                break
            }
        }
        return bestMove.toQuoridorMove()
    }

    private fun negamax(
        board: FastBoard,
        player: Int,
        depth: Int,
        alphaInit: Int,
        betaInit: Int,
        ctx: SearchContext
    ): Int {
        if ((++ctx.nodes and 0x7F) == 0 && System.currentTimeMillis() > ctx.deadline) {
            ctx.aborted = true
            return 0
        }

        val opp = 1 - player
        if (board.isGoal(opp, board.pr[opp], board.pc[opp])) {
            return -(WIN_SCORE + depth)
        }
        if (board.isGoal(player, board.pr[player], board.pc[player])) {
            return WIN_SCORE + depth
        }
        if (depth <= 0) {
            return evaluateTwoPlayer(board, player, ctx.diff)
        }

        val hash = board.hashKey(player)
        val ttEntry = ctx.tt[hash]
        var alpha = alphaInit
        var beta = betaInit
        if (ttEntry != null && ttEntry.depth >= depth) {
            when (ttEntry.flag) {
                TT_EXACT -> return ttEntry.score
                TT_LOWER -> alpha = max(alpha, ttEntry.score)
                TT_UPPER -> beta = min(beta, ttEntry.score)
            }
            if (alpha >= beta) return ttEntry.score
        }

        val wallCap = when {
            depth >= 3 -> max(6, ctx.diff.wallCandidateLimit / 2)
            depth == 2 -> max(8, (ctx.diff.wallCandidateLimit * 2) / 3)
            else -> max(4, ctx.diff.wallCandidateLimit / 2)
        }
        val moves = board.generateCandidateMoves(player, wallCap, includeDefensiveWalls = depth >= 2 && ctx.diff.ordinal >= AiDifficulty.ZOR.ordinal)
        if (moves.isEmpty()) return evaluateTwoPlayer(board, player, ctx.diff)

        // Put cached best move first for alpha-beta cutoff efficiency
        if (ttEntry?.bestMove != null) {
            val idx = moves.indexOf(ttEntry.bestMove)
            if (idx > 0) {
                val tmp = moves[0]
                moves[0] = moves[idx]
                moves[idx] = tmp
            }
        }

        var bestScore = -INF
        var bestMove: FastMove? = moves.first()
        val origAlpha = alpha

        for (m in moves) {
            val undo = board.applyMove(m)
            val score = -negamax(board, opp, depth - 1, -beta, -alpha, ctx)
            board.undoMove(undo)
            if (ctx.aborted) return 0

            if (score > bestScore) {
                bestScore = score
                bestMove = m
            }
            if (score > alpha) {
                alpha = score
                if (alpha >= beta) break
            }
        }

        val flag = when {
            bestScore <= origAlpha -> TT_UPPER
            bestScore >= beta -> TT_LOWER
            else -> TT_EXACT
        }
        if (ctx.tt.size < 30_000) {
            ctx.tt[hash] = TTEntry(depth, bestScore, flag, bestMove)
        }
        return bestScore
    }

    /**
     * Strategic evaluation function for 2-player Quoridor from [me]'s perspective.
     * Combines exact BFS shortest-path delta, tempo advantage, wall reserve economics,
     * branching flexibility, center corridor control, and race-end conservation.
     */
    private fun evaluateTwoPlayer(board: FastBoard, me: Int, diff: AiDifficulty): Int {
        val opp = 1 - me
        val myDist = board.shortestPathDistance(me)
        val oppDist = board.shortestPathDistance(opp)
        if (myDist == 0) return WIN_SCORE
        if (oppDist == 0) return -WIN_SCORE
        if (myDist < 0) return -WIN_SCORE / 2
        if (oppDist < 0) return WIN_SCORE / 2

        val distDiff = (oppDist - myDist) * 100
        val tempoBonus = 24 // Active player moves next

        val myWalls = board.walls[me]
        val oppWalls = board.walls[opp]
        val wallScore = if (board.infiniteWalls) {
            0
        } else {
            val wallValue = when {
                diff == AiDifficulty.KOLAY -> 12
                // When opponent is out of walls and we're ahead in the race, conserve walls
                oppWalls == 0 && myDist <= oppDist -> 18
                // Walls are extra valuable in the middlegame and late tight races
                myDist <= 4 || oppDist <= 4 -> 52
                else -> 40
            }
            (myWalls - oppWalls) * wallValue
        }

        // Advanced positional factors for Zor / Uzman / Şampiyon
        val positional = if (diff.ordinal >= AiDifficulty.ZOR.ordinal) {
            val centerBonus = (4 - abs(board.pc[me] - 4)) * 3 - (4 - abs(board.pc[opp] - 4)) * 3
            val mobilityBonus = (board.countOpenNeighbors(me) - board.countOpenNeighbors(opp)) * 4
            // Reward holding at least 1 emergency wall late game
            val reserveBonus = if (board.infiniteWalls) 0 else when {
                myWalls == 0 && oppWalls > 0 -> -35
                oppWalls == 0 && myWalls > 0 -> 35
                else -> 0
            }
            // Champion mode penalizes falling slightly behind with no walls and boosts trap awareness
            val dangerPenalty = if (diff == AiDifficulty.SAMPIYON && oppDist <= 2 && myDist > oppDist + 1) {
                -60
            } else 0
            centerBonus + mobilityBonus + reserveBonus + dangerPenalty
        } else 0

        return distDiff + tempoBonus + wallScore + positional
    }

    /**
     * Multi-player Paranoid / MaxN hybrid decision algorithm for 4-player Quoridor.
     * Targets the closest rival leader with strategic wall placements while minimizing own distance.
     */
    private fun chooseFourPlayerMove(
        board: FastBoard,
        me: Int,
        diff: AiDifficulty,
        deadline: Long,
        rng: Random
    ): QuoridorMove {
        val candidates = board.generateCandidateMoves(
            player = me,
            wallLimit = max(4, diff.wallCandidateLimit / 2),
            includeDefensiveWalls = diff.ordinal >= AiDifficulty.ZOR.ordinal
        )
        if (candidates.isEmpty()) {
            return QuoridorMove.PawnMove(Position(board.pr[me], board.pc[me]))
        }

        for (m in candidates) {
            if (m.isPawnMove && board.isGoal(me, m.targetR, m.targetC)) {
                return m.toQuoridorMove()
            }
        }

        val depth = when (diff) {
            AiDifficulty.KOLAY -> 1
            AiDifficulty.ORTA -> 1
            else -> 2
        }

        var bestMove = candidates.first()
        var bestScore = -INF

        for (m in candidates) {
            if (System.currentTimeMillis() > deadline) break
            val undo = board.applyMove(m)
            val score = if (depth <= 1) {
                evaluateFourPlayer(board, me, diff)
            } else {
                // Paranoid 2-ply: assume the closest leading opponent responds best against me
                val leader = board.closestOpponent(me)
                if (leader >= 0) {
                    val oppMoves = board.generateCandidateMoves(leader, 6, includeDefensiveWalls = false)
                    var worst = evaluateFourPlayer(board, me, diff)
                    for (om in oppMoves) {
                        if (System.currentTimeMillis() > deadline) break
                        val u2 = board.applyMove(om)
                        val s2 = evaluateFourPlayer(board, me, diff)
                        board.undoMove(u2)
                        if (s2 < worst) worst = s2
                    }
                    worst
                } else evaluateFourPlayer(board, me, diff)
            }
            board.undoMove(undo)

            val noise = if (diff.noiseWeight > 0.0) {
                ((rng.nextDouble() * 2.0 - 1.0) * diff.noiseWeight * 15.0).toInt()
            } else 0
            val total = score + noise
            if (total > bestScore) {
                bestScore = total
                bestMove = m
            }
        }
        return bestMove.toQuoridorMove()
    }

    private fun evaluateFourPlayer(board: FastBoard, me: Int, diff: AiDifficulty): Int {
        val myDist = board.shortestPathDistance(me)
        if (myDist == 0) return WIN_SCORE
        if (myDist < 0) return -WIN_SCORE / 2

        var minOppDist = Int.MAX_VALUE
        var avgOppDist = 0
        var activeOppCount = 0
        for (i in 0 until board.playerCount) {
            if (i == me || board.resigned[i]) continue
            val d = board.shortestPathDistance(i)
            if (d == 0) return -WIN_SCORE
            if (d > 0) {
                minOppDist = min(minOppDist, d)
                avgOppDist += d
                activeOppCount++
            }
        }
        if (activeOppCount == 0) return WIN_SCORE
        val avg = avgOppDist.toDouble() / activeOppCount

        val distScore = (minOppDist - myDist) * 110 + ((avg - myDist) * 45).toInt()
        val wallWeight = if (board.infiniteWalls) 0 else if (diff == AiDifficulty.KOLAY) 15 else 38
        return distScore + board.walls[me] * wallWeight
    }

    // --- Fast Mutable Search Structures ---

    private const val TT_EXACT = 0
    private const val TT_LOWER = 1
    private const val TT_UPPER = 2

    private data class TTEntry(
        val depth: Int,
        val score: Int,
        val flag: Int,
        val bestMove: FastMove?
    )

    private class SearchContext(
        val deadline: Long,
        val tt: HashMap<Long, TTEntry>,
        val diff: AiDifficulty,
        val rootPlayer: Int,
        var nodes: Int = 0,
        var aborted: Boolean = false
    )

    private data class FastMove(
        val isPawnMove: Boolean,
        val targetR: Int,
        val targetC: Int,
        val isHorizontal: Boolean = false,
        var priority: Int = 0
    ) {
        fun toQuoridorMove(): QuoridorMove = if (isPawnMove) {
            QuoridorMove.PawnMove(Position(targetR, targetC))
        } else {
            QuoridorMove.PlaceWall(
                Wall(
                    targetR,
                    targetC,
                    if (isHorizontal) WallOrientation.HORIZONTAL else WallOrientation.VERTICAL
                )
            )
        }
    }

    private class UndoToken(
        val player: Int,
        val move: FastMove,
        val prevR: Int,
        val prevC: Int,
        val prevTurn: Int
    )

    private class FastBoard(
        val playerCount: Int,
        val pr: IntArray,
        val pc: IntArray,
        val walls: IntArray,
        val goalAxis: IntArray, // 0 = ROW, 1 = COL
        val goalVal: IntArray,
        val resigned: BooleanArray,
        val hWalls: BooleanArray, // 8x8 -> r*8 + c
        val vWalls: BooleanArray, // 8x8 -> r*8 + c
        var turn: Int,
        val infiniteWalls: Boolean = false
    ) {
        private val visitedGen = IntArray(81)
        private val distArr = IntArray(81)
        private val parentArr = IntArray(81)
        private val queue = IntArray(81)
        private var currentGen = 0

        fun isGoal(p: Int, r: Int, c: Int): Boolean =
            if (goalAxis[p] == 0) r == goalVal[p] else c == goalVal[p]

        fun hashKey(activePlayer: Int): Long {
            var h = 1125899906842597L
            h = h * 31L + activePlayer
            for (i in 0 until playerCount) {
                h = h * 31L + (pr[i] * 9 + pc[i])
                h = h * 31L + walls[i]
            }
            for (i in 0 until 64) {
                if (hWalls[i]) h = h * 31L + (100 + i)
                if (vWalls[i]) h = h * 31L + (200 + i)
            }
            return h
        }

        private fun isBlocked(r1: Int, c1: Int, r2: Int, c2: Int): Boolean {
            return when {
                r2 == r1 - 1 -> {
                    (r2 < 8 && c1 < 8 && hWalls[r2 * 8 + c1]) ||
                        (r2 < 8 && c1 - 1 >= 0 && hWalls[r2 * 8 + (c1 - 1)])
                }
                r2 == r1 + 1 -> {
                    (r1 < 8 && c1 < 8 && hWalls[r1 * 8 + c1]) ||
                        (r1 < 8 && c1 - 1 >= 0 && hWalls[r1 * 8 + (c1 - 1)])
                }
                c2 == c1 - 1 -> {
                    (r1 < 8 && c2 < 8 && vWalls[r1 * 8 + c2]) ||
                        (r1 - 1 >= 0 && c2 < 8 && vWalls[(r1 - 1) * 8 + c2])
                }
                c2 == c1 + 1 -> {
                    (r1 < 8 && c1 < 8 && vWalls[r1 * 8 + c1]) ||
                        (r1 - 1 >= 0 && c1 < 8 && vWalls[(r1 - 1) * 8 + c1])
                }
                else -> true
            }
        }

        fun countOpenNeighbors(p: Int): Int {
            val r = pr[p]
            val c = pc[p]
            var count = 0
            for (d in 0 until 4) {
                val nr = r + DR[d]
                val nc = c + DC[d]
                if (nr in 0..8 && nc in 0..8 && !isBlocked(r, c, nr, nc)) count++
            }
            return count
        }

        fun closestOpponent(me: Int): Int {
            var bestIdx = -1
            var bestDist = Int.MAX_VALUE
            for (i in 0 until playerCount) {
                if (i == me || resigned[i]) continue
                val d = shortestPathDistance(i)
                if (d in 1 until bestDist) {
                    bestDist = d
                    bestIdx = i
                }
            }
            return bestIdx
        }

        fun shortestPathDistance(p: Int): Int {
            val sr = pr[p]
            val sc = pc[p]
            if (isGoal(p, sr, sc)) return 0

            currentGen++
            val gen = currentGen
            var head = 0
            var tail = 0
            val start = sr * 9 + sc
            visitedGen[start] = gen
            distArr[start] = 0
            queue[tail++] = start

            while (head < tail) {
                val cur = queue[head++]
                val r = cur / 9
                val c = cur % 9
                val nd = distArr[cur] + 1

                for (d in 0 until 4) {
                    val nr = r + DR[d]
                    val nc = c + DC[d]
                    if (nr !in 0..8 || nc !in 0..8) continue
                    val nk = nr * 9 + nc
                    if (visitedGen[nk] == gen) continue
                    if (isBlocked(r, c, nr, nc)) continue
                    if (isGoal(p, nr, nc)) return nd
                    visitedGen[nk] = gen
                    distArr[nk] = nd
                    queue[tail++] = nk
                }
            }
            return -1
        }

        /**
         * Returns cell indices along player's shortest path (used to focus candidate wall generation).
         */
        fun shortestPathCells(p: Int): IntArray {
            val sr = pr[p]
            val sc = pc[p]
            if (isGoal(p, sr, sc)) return IntArray(0)

            currentGen++
            val gen = currentGen
            var head = 0
            var tail = 0
            val start = sr * 9 + sc
            visitedGen[start] = gen
            parentArr[start] = -1
            queue[tail++] = start

            var goalCell = -1
            while (head < tail) {
                val cur = queue[head++]
                val r = cur / 9
                val c = cur % 9
                for (d in 0 until 4) {
                    val nr = r + DR[d]
                    val nc = c + DC[d]
                    if (nr !in 0..8 || nc !in 0..8) continue
                    val nk = nr * 9 + nc
                    if (visitedGen[nk] == gen) continue
                    if (isBlocked(r, c, nr, nc)) continue
                    visitedGen[nk] = gen
                    parentArr[nk] = cur
                    if (isGoal(p, nr, nc)) {
                        goalCell = nk
                        break
                    }
                    queue[tail++] = nk
                }
                if (goalCell >= 0) break
            }
            if (goalCell < 0) return IntArray(0)
            val tmp = IntArray(81)
            var len = 0
            var cur = goalCell
            while (cur != -1) {
                tmp[len++] = cur
                cur = parentArr[cur]
            }
            val result = IntArray(len)
            for (i in 0 until len) result[i] = tmp[len - 1 - i]
            return result
        }

        private fun isOccupiedByOther(r: Int, c: Int, self: Int): Boolean {
            for (i in 0 until playerCount) {
                if (i != self && !resigned[i] && pr[i] == r && pc[i] == c) return true
            }
            return false
        }

        fun generatePawnMoves(p: Int): ArrayList<FastMove> {
            val moves = ArrayList<FastMove>(6)
            val r = pr[p]
            val c = pc[p]
            for (d in 0 until 4) {
                val dr = DR[d]
                val dc = DC[d]
                val ar = r + dr
                val ac = c + dc
                if (ar !in 0..8 || ac !in 0..8) continue
                if (isBlocked(r, c, ar, ac)) continue

                if (!isOccupiedByOther(ar, ac, p)) {
                    moves.add(FastMove(true, ar, ac))
                } else {
                    val jr = ar + dr
                    val jc = ac + dc
                    if (jr in 0..8 && jc in 0..8 && !isBlocked(ar, ac, jr, jc) && !isOccupiedByOther(jr, jc, p)) {
                        moves.add(FastMove(true, jr, jc))
                    } else {
                        val p1r = ar - dc
                        val p1c = ac + dr
                        if (p1r in 0..8 && p1c in 0..8 && !isBlocked(ar, ac, p1r, p1c) && !isOccupiedByOther(p1r, p1c, p)) {
                            moves.add(FastMove(true, p1r, p1c))
                        }
                        val p2r = ar + dc
                        val p2c = ac - dr
                        if (p2r in 0..8 && p2c in 0..8 && !isBlocked(ar, ac, p2r, p2c) && !isOccupiedByOther(p2r, p2c, p)) {
                            moves.add(FastMove(true, p2r, p2c))
                        }
                    }
                }
            }
            return moves
        }

        private fun canPlaceWallGeometry(r: Int, c: Int, isH: Boolean): Boolean {
            if (r !in 0..7 || c !in 0..7) return false
            val idx = r * 8 + c
            return if (isH) {
                !hWalls[idx] && !vWalls[idx] &&
                    (c == 0 || !hWalls[r * 8 + (c - 1)]) &&
                    (c == 7 || !hWalls[r * 8 + (c + 1)])
            } else {
                !vWalls[idx] && !hWalls[idx] &&
                    (r == 0 || !vWalls[(r - 1) * 8 + c]) &&
                    (r == 7 || !vWalls[(r + 1) * 8 + c])
            }
        }

        fun generateCandidateMoves(
            player: Int,
            wallLimit: Int,
            includeDefensiveWalls: Boolean
        ): ArrayList<FastMove> {
            val pawnMoves = generatePawnMoves(player)
            val myBaseDist = shortestPathDistance(player)

            // Order pawn moves by shortest path progress
            for (m in pawnMoves) {
                val oldR = pr[player]
                val oldC = pc[player]
                pr[player] = m.targetR
                pc[player] = m.targetC
                val newDist = shortestPathDistance(player)
                pr[player] = oldR
                pc[player] = oldC
                m.priority = if (newDist == 0) WIN_SCORE else (myBaseDist - newDist) * 100 + 20
            }

            if ((!infiniteWalls && walls[player] <= 0) || wallLimit <= 0) {
                pawnMoves.sortByDescending { it.priority }
                return pawnMoves
            }

            val targetOpp = closestOpponent(player)
            if (targetOpp < 0) {
                pawnMoves.sortByDescending { it.priority }
                return pawnMoves
            }

            val oppBaseDist = shortestPathDistance(targetOpp)
            val oppPath = shortestPathCells(targetOpp)

            val candidateWallKeys = LinkedHashSet<Int>(48)

            // Generate wall anchors directly intersecting opponent's shortest path
            val pathFocusLimit = min(oppPath.size - 1, 7)
            for (i in 0 until pathFocusLimit) {
                val a = oppPath[i]
                val b = oppPath[i + 1]
                val r1 = a / 9; val c1 = a % 9
                val r2 = b / 9; val c2 = b % 9
                if (r1 != r2) {
                    val wr = min(r1, r2)
                    addWallCandidate(candidateWallKeys, wr, c1, true)
                    addWallCandidate(candidateWallKeys, wr, c1 - 1, true)
                } else {
                    val wc = min(c1, c2)
                    addWallCandidate(candidateWallKeys, r1, wc, false)
                    addWallCandidate(candidateWallKeys, r1 - 1, wc, false)
                }
            }

            // Add walls directly adjacent to opponent and optionally around self (defensive shields)
            addNearbyWalls(candidateWallKeys, pr[targetOpp], pc[targetOpp])
            if (includeDefensiveWalls) {
                addNearbyWalls(candidateWallKeys, pr[player], pc[player])
            }

            val scoredWalls = ArrayList<FastMove>(candidateWallKeys.size)
            for (key in candidateWallKeys) {
                val isH = key >= 100
                val raw = if (isH) key - 100 else key
                val wr = raw / 8
                val wc = raw % 8
                if (!canPlaceWallGeometry(wr, wc, isH)) continue

                val arr = if (isH) hWalls else vWalls
                val wIdx = wr * 8 + wc
                arr[wIdx] = true

                var allReachable = true
                for (i in 0 until playerCount) {
                    if (!resigned[i] && shortestPathDistance(i) < 0) {
                        allReachable = false
                        break
                    }
                }
                if (allReachable) {
                    val newOppDist = shortestPathDistance(targetOpp)
                    val newMyDist = shortestPathDistance(player)
                    val oppGain = newOppDist - oppBaseDist
                    val selfLoss = newMyDist - myBaseDist
                    val netGain = oppGain - selfLoss
                    // Keep walls that genuinely delay the opponent or protect a defensive corridor
                    if (netGain >= 1 || (includeDefensiveWalls && oppGain >= 1 && selfLoss <= 1)) {
                        val priority = netGain * 95 + oppGain * 20 - (if (oppBaseDist > 5) 25 else 0)
                        scoredWalls.add(FastMove(false, wr, wc, isH, priority))
                    }
                }
                arr[wIdx] = false
            }

            scoredWalls.sortByDescending { it.priority }
            val result = ArrayList<FastMove>(pawnMoves.size + min(wallLimit, scoredWalls.size))
            result.addAll(pawnMoves)
            for (i in 0 until min(wallLimit, scoredWalls.size)) {
                result.add(scoredWalls[i])
            }
            result.sortByDescending { it.priority }
            return result
        }

        private fun addWallCandidate(set: LinkedHashSet<Int>, r: Int, c: Int, isH: Boolean) {
            if (r in 0..7 && c in 0..7) {
                set.add((if (isH) 100 else 0) + r * 8 + c)
            }
        }

        private fun addNearbyWalls(set: LinkedHashSet<Int>, r: Int, c: Int) {
            for (dr in -1..0) {
                for (dc in -1..0) {
                    addWallCandidate(set, r + dr, c + dc, true)
                    addWallCandidate(set, r + dr, c + dc, false)
                }
            }
        }

        fun applyMove(m: FastMove): UndoToken {
            val p = turn
            val prevR = pr[p]
            val prevC = pc[p]
            val prevTurn = turn
            if (m.isPawnMove) {
                pr[p] = m.targetR
                pc[p] = m.targetC
            } else {
                val idx = m.targetR * 8 + m.targetC
                if (m.isHorizontal) hWalls[idx] = true else vWalls[idx] = true
                if (!infiniteWalls) walls[p]--
            }
            var next = (turn + 1) % playerCount
            while (resigned[next] && next != turn) next = (next + 1) % playerCount
            turn = next
            return UndoToken(p, m, prevR, prevC, prevTurn)
        }

        fun undoMove(token: UndoToken) {
            val p = token.player
            if (token.move.isPawnMove) {
                pr[p] = token.prevR
                pc[p] = token.prevC
            } else {
                val idx = token.move.targetR * 8 + token.move.targetC
                if (token.move.isHorizontal) hWalls[idx] = false else vWalls[idx] = false
                if (!infiniteWalls) walls[p]++
            }
            turn = token.prevTurn
        }

        companion object {
            fun fromState(state: QuoridorGameState): FastBoard {
                val n = state.playerCount
                val pr = IntArray(n)
                val pc = IntArray(n)
                val w = IntArray(n)
                val axis = IntArray(n)
                val valArr = IntArray(n)
                val res = BooleanArray(n)
                state.players.forEachIndexed { idx, p ->
                    pr[idx] = p.position.row
                    pc[idx] = p.position.col
                    w[idx] = p.wallsRemaining
                    axis[idx] = if (p.goalAxis == GoalAxis.ROW) 0 else 1
                    valArr[idx] = p.goalValue
                    res[idx] = idx in state.resignedPlayerIndices
                }
                val hWalls = BooleanArray(64)
                val vWalls = BooleanArray(64)
                state.horizontalWalls.forEach { (r, c) -> if (r in 0..7 && c in 0..7) hWalls[r * 8 + c] = true }
                state.verticalWalls.forEach { (r, c) -> if (r in 0..7 && c in 0..7) vWalls[r * 8 + c] = true }
                return FastBoard(n, pr, pc, w, axis, valArr, res, hWalls, vWalls, state.currentPlayerIndex, state.rules.infiniteWalls)
            }
        }
    }
}

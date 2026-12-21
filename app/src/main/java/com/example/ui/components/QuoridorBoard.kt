package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.min
import androidx.compose.ui.unit.sp
import com.example.game.BOARD_SIZE
import com.example.game.CosmeticsCatalog
import com.example.game.GoalAxis
import com.example.game.Position
import com.example.game.QuoridorGameState
import com.example.game.QuoridorMove
import com.example.game.WALL_GRID_SIZE
import com.example.game.Wall
import com.example.game.WallOrientation
import com.example.game.WallValidationResult
import com.example.ui.theme.BoardThemePalette
import com.example.ui.theme.WallStyleOption
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.random.Random

enum class InputMode {
    PAWN,
    WALL
}

private const val GROOVE_RATIO = 0.26f

@Composable
fun QuoridorBoardCanvas(
    state: QuoridorGameState,
    boardTheme: BoardThemePalette,
    wallStyle: WallStyleOption,
    pawnStyleId: String,
    playerColors: List<Color>,
    inputMode: InputMode,
    wallOrientation: WallOrientation,
    previewWall: Wall?,
    previewWallValidation: WallValidationResult?,
    validMoves: List<Position>,
    showValidMoves: Boolean,
    hintMove: QuoridorMove?,
    shortestPath: List<Position>,
    showShortestPath: Boolean,
    animationsEnabled: Boolean,
    visualEffectsEnabled: Boolean,
    interactive: Boolean,
    keyboardCursor: Position,
    onCellTapped: (Position) -> Unit,
    onWallAnchorTapped: (Int, Int) -> Unit,
    onMoveCursor: (dr: Int, dc: Int) -> Unit,
    onRotateWall: () -> Unit,
    onConfirmCursor: () -> Unit,
    onRequestUndo: () -> Unit,
    onRequestHint: () -> Unit,
    shakeTrigger: Int = 0,
    invalidPos: Position? = null,
    userPlayerIndex: Int = 0,
    pawnAuraId: String = "aura_pulse_gold",
    moveAnimId: String = "anim_classic",
    wallEffectId: String = "wall_fx_gold",
    boardFlipped: Boolean = false,
    lowTimeWarning: Boolean = false,
    modifier: Modifier = Modifier
) {
    val textMeasurer = rememberTextMeasurer()
    val focusRequester = remember { FocusRequester() }

    val flipRow: (Int) -> Int = { r -> if (boardFlipped) (BOARD_SIZE - 1 - r) else r }
    val flipCol: (Int) -> Int = { c -> if (boardFlipped) (BOARD_SIZE - 1 - c) else c }
    val flipWallRow: (Int) -> Int = { r -> if (boardFlipped) (WALL_GRID_SIZE - 1 - r) else r }
    val flipWallCol: (Int) -> Int = { c -> if (boardFlipped) (WALL_GRID_SIZE - 1 - c) else c }

    // Turnuva tarzı akıcı animasyonlu piyon koordinatları
    val animSpec = when (moveAnimId) {
        "anim_spark" -> spring<Float>(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessHigh)
        "anim_bounce" -> spring<Float>(dampingRatio = 0.58f, stiffness = Spring.StiffnessMediumLow)
        else -> spring<Float>(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMedium)
    }
    val animatedRows = state.players.mapIndexed { idx, p ->
        val target = flipRow(p.position.row).toFloat()
        if (animationsEnabled) {
            animateFloatAsState(targetValue = target, animationSpec = animSpec, label = "pawn_row_$idx").value
        } else target
    }
    val animatedCols = state.players.mapIndexed { idx, p ->
        val target = flipCol(p.position.col).toFloat()
        if (animationsEnabled) {
            animateFloatAsState(targetValue = target, animationSpec = animSpec, label = "pawn_col_$idx").value
        } else target
    }

    // Track last pawn origin & destination for trail/origin highlight
    var lastMovedFrom by remember { mutableStateOf<Position?>(null) }
    var lastMovedTo by remember { mutableStateOf<Position?>(null) }
    var prevPositions by remember { mutableStateOf(state.players.map { it.position }) }
    val moveFxProgress = remember { Animatable(1f) }
    val pawnLiftScale = remember { Animatable(1f) }
    var lastMovedPlayerIdx by remember { mutableIntStateOf(-1) }

    LaunchedEffect(state.players.map { it.position }) {
        val currentPositions = state.players.map { it.position }
        if (currentPositions.size == prevPositions.size) {
            val changedIdx = currentPositions.indices.firstOrNull { currentPositions[it] != prevPositions[it] }
            if (changedIdx != null) {
                lastMovedFrom = prevPositions[changedIdx]
                lastMovedTo = currentPositions[changedIdx]
                lastMovedPlayerIdx = changedIdx
                if (animationsEnabled) {
                    if (moveAnimId == "anim_bounce" || moveAnimId == "anim_spark") {
                        pawnLiftScale.snapTo(1.22f)
                        pawnLiftScale.animateTo(1f, spring(dampingRatio = 0.5f, stiffness = Spring.StiffnessMedium))
                    }
                    if (visualEffectsEnabled && moveAnimId != "anim_classic") {
                        moveFxProgress.snapTo(0f)
                        moveFxProgress.animateTo(
                            1f,
                            tween(if (moveAnimId == "anim_trail") 650 else 520, easing = FastOutSlowInEasing)
                        )
                    }
                }
            }
        }
        prevPositions = currentPositions
    }

    // Active turn, aura orbit & preview pulse
    val infiniteTransition = rememberInfiniteTransition(label = "board_loops")
    val pulseValue by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(1100, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse_val"
    )
    val orbitAngle by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(4200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "orbit_angle"
    )

    // Soft calm red border flash on invalid action (NO screen shake!)
    val invalidRedFlash = remember { Animatable(0f) }
    LaunchedEffect(shakeTrigger) {
        if (shakeTrigger > 0) {
            invalidRedFlash.snapTo(0.85f)
            invalidRedFlash.animateTo(0f, tween(420, easing = FastOutSlowInEasing))
        }
    }

    // Wall placement flourish & pop-in bounce
    val lastMove = remember(state.moveHistory.size) {
        state.moveHistory.lastOrNull()?.let { QuoridorMove.fromNotation(it.notation) }
    }
    val lastWall = (lastMove as? QuoridorMove.PlaceWall)?.wall
    val lastPawnTarget = (lastMove as? QuoridorMove.PawnMove)?.target

    var prevWallCount by remember { mutableIntStateOf(state.horizontalWalls.size + state.verticalWalls.size) }
    var fxWall by remember { mutableStateOf<Wall?>(null) }
    val wallFxProgress = remember { Animatable(1f) }
    val wallPopScale = remember { Animatable(1f) }
    LaunchedEffect(state.horizontalWalls.size, state.verticalWalls.size) {
        val currentCount = state.horizontalWalls.size + state.verticalWalls.size
        if (currentCount > prevWallCount && lastWall != null) {
            fxWall = lastWall
            if (animationsEnabled) {
                wallPopScale.snapTo(0.76f)
                wallPopScale.animateTo(1f, spring(dampingRatio = 0.55f, stiffness = Spring.StiffnessMedium))
            }
            if (visualEffectsEnabled && wallEffectId != "wall_fx_clean") {
                wallFxProgress.snapTo(0f)
                wallFxProgress.animateTo(1f, tween(600, easing = FastOutSlowInEasing))
            }
        }
        prevWallCount = currentCount
    }

    LaunchedEffect(Unit) {
        try {
            focusRequester.requestFocus()
        } catch (_: Exception) {
        }
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .widthIn(max = 540.dp)
            .focusRequester(focusRequester)
            .focusable()
            .onPreviewKeyEvent { event ->
                if (!interactive || event.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                val dirSign = if (boardFlipped) -1 else 1
                when (event.key) {
                    Key.DirectionUp, Key.W -> { onMoveCursor(-1 * dirSign, 0); true }
                    Key.DirectionDown, Key.S -> { onMoveCursor(1 * dirSign, 0); true }
                    Key.DirectionLeft, Key.A -> { onMoveCursor(0, -1 * dirSign); true }
                    Key.DirectionRight, Key.D -> { onMoveCursor(0, 1 * dirSign); true }
                    Key.R -> { onRotateWall(); true }
                    Key.Enter, Key.Spacebar -> { onConfirmCursor(); true }
                    Key.U -> { onRequestUndo(); true }
                    Key.H -> { onRequestHint(); true }
                    else -> false
                }
            },
        contentAlignment = Alignment.Center
    ) {
        val boardDim = min(maxWidth, maxHeight.takeIf { it.value.isFinite() && it.value > 120f } ?: maxWidth)

        Canvas(
            modifier = Modifier
                .size(boardDim)
                .aspectRatio(1f)
                .testTag("quoridor_board_canvas")
                .semantics {
                    contentDescription = "Quoridor 9x9 oyun tahtası. Sıra ${state.currentPlayer.name} oyuncusunda."
                }
                .pointerInput(inputMode, interactive, state.currentPlayerIndex, wallOrientation, boardFlipped) {
                    if (!interactive) return@pointerInput
                    detectTapGestures { offset ->
                        val total = size.width.toFloat()
                        val framePad = total * 0.055f
                        val innerSize = total - framePad * 2f
                        val cellSize = innerSize / (BOARD_SIZE + (BOARD_SIZE - 1) * GROOVE_RATIO)
                        val grooveSize = cellSize * GROOVE_RATIO
                        val step = cellSize + grooveSize

                        val localX = offset.x - framePad
                        val localY = offset.y - framePad
                        if (localX < -grooveSize || localY < -grooveSize ||
                            localX > innerSize + grooveSize || localY > innerSize + grooveSize
                        ) return@detectTapGestures

                        if (inputMode == InputMode.PAWN) {
                            val visCol = (localX / step).toInt().coerceIn(0, BOARD_SIZE - 1)
                            val visRow = (localY / step).toInt().coerceIn(0, BOARD_SIZE - 1)
                            onCellTapped(Position(flipRow(visRow), flipCol(visCol)))
                        } else {
                            val visCol = ((localX - cellSize * 0.5f) / step).roundToInt().coerceIn(0, WALL_GRID_SIZE - 1)
                            val visRow = ((localY - cellSize * 0.5f) / step).roundToInt().coerceIn(0, WALL_GRID_SIZE - 1)
                            onWallAnchorTapped(flipWallRow(visRow), flipWallCol(visCol))
                        }
                    }
                }
        ) {
            val total = size.width
            val framePad = total * 0.055f
            val innerSize = total - framePad * 2f
            val cellSize = innerSize / (BOARD_SIZE + (BOARD_SIZE - 1) * GROOVE_RATIO)
            val grooveSize = cellSize * GROOVE_RATIO
            val step = cellSize + grooveSize

            // Outer frame with subtle gold hairline bevel
            drawRoundRect(
                brush = Brush.linearGradient(
                    colors = listOf(boardTheme.frameOuter, boardTheme.frameInner),
                    start = Offset.Zero,
                    end = Offset(total, total)
                ),
                size = size,
                cornerRadius = CornerRadius(total * 0.045f, total * 0.045f)
            )

            // Frame rim color smoothly shifts to soft red on invalid move or low clock pulse
            val lowTimeGlow = if (lowTimeWarning && visualEffectsEnabled) (0.2f + pulseValue * 0.35f) else 0f
            val redAlpha = maxOf(invalidRedFlash.value * 0.65f, lowTimeGlow)
            if (redAlpha > 0.01f) {
                drawRoundRect(
                    color = Color(0xFFFF5D6C).copy(alpha = redAlpha),
                    topLeft = Offset(1.5f, 1.5f),
                    size = Size(size.width - 3f, size.height - 3f),
                    cornerRadius = CornerRadius(total * 0.043f, total * 0.043f),
                    style = Stroke(width = 5f + redAlpha * 4f)
                )
            } else {
                drawRoundRect(
                    color = boardTheme.pathHint.copy(alpha = 0.25f),
                    topLeft = Offset(1.5f, 1.5f),
                    size = Size(size.width - 3f, size.height - 3f),
                    cornerRadius = CornerRadius(total * 0.043f, total * 0.043f),
                    style = Stroke(width = 2.2f)
                )
            }

            // Inner recessed trough
            drawRoundRect(
                color = boardTheme.grooveColor,
                topLeft = Offset(framePad - grooveSize * 0.55f, framePad - grooveSize * 0.55f),
                size = Size(innerSize + grooveSize * 1.1f, innerSize + grooveSize * 1.1f),
                cornerRadius = CornerRadius(total * 0.022f, total * 0.022f)
            )

            // Geçersiz hamlede yumuşak kırmızı kenar ve oluk parlaması
            if (invalidRedFlash.value > 0.02f) {
                drawRoundRect(
                    color = Color(0xFFFF4D5E).copy(alpha = invalidRedFlash.value * 0.14f),
                    topLeft = Offset(framePad - grooveSize * 0.55f, framePad - grooveSize * 0.55f),
                    size = Size(innerSize + grooveSize * 1.1f, innerSize + grooveSize * 1.1f),
                    cornerRadius = CornerRadius(total * 0.022f, total * 0.022f)
                )
            }

            // Goal edge indicator strips
            drawGoalStrips(state, boardTheme, framePad, innerSize, total, boardFlipped)

            // Algebraic coordinates around frame (respects board flip!)
            drawCoordinates(textMeasurer, boardTheme, framePad, cellSize, step, boardFlipped)

            // 9x9 cells
            val validSet = if (showValidMoves && inputMode == InputMode.PAWN) validMoves.toSet() else emptySet()
            val hintTarget = (hintMove as? QuoridorMove.PawnMove)?.target
            for (r in 0 until BOARD_SIZE) {
                for (c in 0 until BOARD_SIZE) {
                    val vr = flipRow(r)
                    val vc = flipCol(c)
                    val x = framePad + vc * step
                    val y = framePad + vr * step
                    val baseColor = if ((r + c) % 2 == 0) boardTheme.cellLight else boardTheme.cellDark

                    drawRoundRect(
                        color = baseColor,
                        topLeft = Offset(x, y),
                        size = Size(cellSize, cellSize),
                        cornerRadius = CornerRadius(cellSize * 0.12f, cellSize * 0.12f)
                    )
                    if (visualEffectsEnabled) {
                        drawRoundRect(
                            color = Color.White.copy(alpha = 0.09f),
                            topLeft = Offset(x + 1f, y + 1f),
                            size = Size(cellSize - 2f, cellSize * 0.34f),
                            cornerRadius = CornerRadius(cellSize * 0.1f, cellSize * 0.1f)
                        )
                    }

                    val pos = Position(r, c)

                    // Turnuva tarzı yumuşak son hamle vurgusu (başlangıç halkası ve varış karesi)
                    if (lastMovedFrom == pos && lastMovedTo != pos) {
                        drawCircle(
                            color = boardTheme.pathHint.copy(alpha = 0.42f),
                            radius = cellSize * 0.16f,
                            center = Offset(x + cellSize * 0.5f, y + cellSize * 0.5f),
                            style = Stroke(width = 2.2f)
                        )
                    }
                    if (lastPawnTarget == pos || lastMovedTo == pos) {
                        drawRoundRect(
                            color = boardTheme.pathHint.copy(alpha = 0.22f),
                            topLeft = Offset(x, y),
                            size = Size(cellSize, cellSize),
                            cornerRadius = CornerRadius(cellSize * 0.12f, cellSize * 0.12f)
                        )
                        drawRoundRect(
                            color = boardTheme.pathHint.copy(alpha = 0.65f),
                            topLeft = Offset(x + 2f, y + 2f),
                            size = Size(cellSize - 4f, cellSize - 4f),
                            cornerRadius = CornerRadius(cellSize * 0.12f, cellSize * 0.12f),
                            style = Stroke(width = 2.2f)
                        )
                    }

                    // Soft red flash on the invalid square tapped
                    if (invalidPos == pos && invalidRedFlash.value > 0.02f) {
                        drawRoundRect(
                            color = Color(0xFFFF4D5E).copy(alpha = invalidRedFlash.value * 0.42f),
                            topLeft = Offset(x, y),
                            size = Size(cellSize, cellSize),
                            cornerRadius = CornerRadius(cellSize * 0.12f, cellSize * 0.12f)
                        )
                    }

                    if (pos in validSet) {
                        val dotScale = if (visualEffectsEnabled) 0.17f + pulseValue * 0.04f else 0.18f
                        drawRoundRect(
                            color = boardTheme.validHint.copy(alpha = 0.25f),
                            topLeft = Offset(x, y),
                            size = Size(cellSize, cellSize),
                            cornerRadius = CornerRadius(cellSize * 0.12f, cellSize * 0.12f)
                        )
                        drawCircle(
                            color = boardTheme.validHint.copy(alpha = 0.92f),
                            radius = cellSize * dotScale,
                            center = Offset(x + cellSize * 0.5f, y + cellSize * 0.5f)
                        )
                        drawCircle(
                            color = Color.White.copy(alpha = 0.52f),
                            radius = cellSize * dotScale * 0.36f,
                            center = Offset(x + cellSize * 0.5f - cellSize * 0.04f, y + cellSize * 0.5f - cellSize * 0.04f)
                        )
                    }

                    if (hintTarget == pos) {
                        drawRoundRect(
                            color = Color(0xFFFFD166).copy(alpha = 0.95f),
                            topLeft = Offset(x + 2f, y + 2f),
                            size = Size(cellSize - 4f, cellSize - 4f),
                            cornerRadius = CornerRadius(cellSize * 0.12f, cellSize * 0.12f),
                            style = Stroke(width = cellSize * 0.1f)
                        )
                    }

                    if (interactive && inputMode == InputMode.PAWN && keyboardCursor == pos && !state.isFinished) {
                        drawRoundRect(
                            color = boardTheme.coordText.copy(alpha = 0.55f),
                            topLeft = Offset(x + 2f, y + 2f),
                            size = Size(cellSize - 4f, cellSize - 4f),
                            cornerRadius = CornerRadius(cellSize * 0.12f, cellSize * 0.12f),
                            style = Stroke(width = 2.5f)
                        )
                    }
                }
            }

            // Custom Move Animation Effects (trail, ripple, spark)
            if (visualEffectsEnabled && moveFxProgress.value < 1f && lastMovedFrom != null && lastMovedTo != null) {
                val fxColor = Color(CosmeticsCatalog.moveAnim(moveAnimId).accentHex)
                val sx = framePad + flipCol(lastMovedFrom!!.col) * step + cellSize * 0.5f
                val sy = framePad + flipRow(lastMovedFrom!!.row) * step + cellSize * 0.5f
                val ex = framePad + flipCol(lastMovedTo!!.col) * step + cellSize * 0.5f
                val ey = framePad + flipRow(lastMovedTo!!.row) * step + cellSize * 0.5f
                drawMoveArrivalEffect(moveAnimId, moveFxProgress.value, Offset(sx, sy), Offset(ex, ey), cellSize, fxColor)
            }

            // Subtle intersection anchor dots in WALL mode
            if (interactive && inputMode == InputMode.WALL && !state.isFinished) {
                val occupiedCrossings = buildSet {
                    state.horizontalWalls.forEach { add(it) }
                    state.verticalWalls.forEach { add(it) }
                }
                for (wr in 0 until WALL_GRID_SIZE) {
                    for (wc in 0 until WALL_GRID_SIZE) {
                        if ((wr to wc) in occupiedCrossings) continue
                        val vwr = flipWallRow(wr)
                        val vwc = flipWallCol(wc)
                        val cx = framePad + (vwc + 1) * cellSize + vwc * grooveSize + grooveSize * 0.5f
                        val cy = framePad + (vwr + 1) * cellSize + vwr * grooveSize + grooveSize * 0.5f
                        drawCircle(
                            color = boardTheme.coordText.copy(alpha = 0.28f),
                            radius = grooveSize * 0.22f,
                            center = Offset(cx, cy)
                        )
                    }
                }
            }

            // Optional shortest path line overlay
            if (showShortestPath && shortestPath.size >= 2) {
                val path = Path()
                shortestPath.forEachIndexed { idx, p ->
                    val cx = framePad + flipCol(p.col) * step + cellSize * 0.5f
                    val cy = framePad + flipRow(p.row) * step + cellSize * 0.5f
                    if (idx == 0) path.moveTo(cx, cy) else path.lineTo(cx, cy)
                }
                drawPath(
                    path = path,
                    color = boardTheme.pathHint.copy(alpha = 0.78f),
                    style = Stroke(width = cellSize * 0.11f, cap = StrokeCap.Round)
                )
            }

            // Placed horizontal & vertical walls (HIGH CONTRAST)
            state.horizontalWalls.forEach { (wr, wc) ->
                val isLast = lastWall?.orientation == WallOrientation.HORIZONTAL && lastWall.row == wr && lastWall.col == wc
                val scale = if (isLast && animationsEnabled) wallPopScale.value else 1f
                drawHighContrastWall(
                    row = flipWallRow(wr), col = flipWallCol(wc), orientation = WallOrientation.HORIZONTAL,
                    framePad = framePad, cellSize = cellSize, grooveSize = grooveSize, step = step,
                    fillLight = wallStyle.fillLight, fillDark = wallStyle.fillDark,
                    trimColor = wallStyle.trimColor, outlineColor = wallStyle.outlineColor,
                    pinColor = wallStyle.pinColor,
                    isPreview = false, isLastMove = isLast, alpha = 1f, scale = scale,
                    visualEffectsEnabled = visualEffectsEnabled
                )
            }
            state.verticalWalls.forEach { (wr, wc) ->
                val isLast = lastWall?.orientation == WallOrientation.VERTICAL && lastWall.row == wr && lastWall.col == wc
                val scale = if (isLast && animationsEnabled) wallPopScale.value else 1f
                drawHighContrastWall(
                    row = flipWallRow(wr), col = flipWallCol(wc), orientation = WallOrientation.VERTICAL,
                    framePad = framePad, cellSize = cellSize, grooveSize = grooveSize, step = step,
                    fillLight = wallStyle.fillLight, fillDark = wallStyle.fillDark,
                    trimColor = wallStyle.trimColor, outlineColor = wallStyle.outlineColor,
                    pinColor = wallStyle.pinColor,
                    isPreview = false, isLastMove = isLast, alpha = 1f, scale = scale,
                    visualEffectsEnabled = visualEffectsEnabled
                )
            }

            // Custom Wall Placement Flourish Effect
            if (visualEffectsEnabled && fxWall != null && wallFxProgress.value < 1f) {
                drawWallPlacementEffect(
                    wall = fxWall!!.copy(row = flipWallRow(fxWall!!.row), col = flipWallCol(fxWall!!.col)),
                    wallEffectId = wallEffectId,
                    progress = wallFxProgress.value,
                    framePad = framePad,
                    cellSize = cellSize,
                    grooveSize = grooveSize,
                    step = step
                )
            }

            // Hint wall highlight
            (hintMove as? QuoridorMove.PlaceWall)?.let { hw ->
                drawHighContrastWall(
                    row = flipWallRow(hw.wall.row), col = flipWallCol(hw.wall.col), orientation = hw.wall.orientation,
                    framePad = framePad, cellSize = cellSize, grooveSize = grooveSize, step = step,
                    fillLight = Color(0xFFFFE28A), fillDark = Color(0xFFE09F24),
                    trimColor = Color.White, outlineColor = Color(0xFF1E120A),
                    pinColor = Color.White,
                    isPreview = true, isLastMove = false, alpha = 0.85f + pulseValue * 0.12f,
                    scale = 1f, visualEffectsEnabled = false
                )
            }

            // Active wall placement preview
            if (inputMode == InputMode.WALL && previewWall != null) {
                val isValid = previewWallValidation == WallValidationResult.VALID
                val c1 = if (isValid) boardTheme.wallPreviewValid else boardTheme.wallPreviewInvalid
                val c2 = if (isValid) Color(0xFF1B8A68) else Color(0xFFC42B3B)
                drawHighContrastWall(
                    row = flipWallRow(previewWall.row), col = flipWallCol(previewWall.col), orientation = previewWall.orientation,
                    framePad = framePad, cellSize = cellSize, grooveSize = grooveSize, step = step,
                    fillLight = c1, fillDark = c2,
                    trimColor = Color.White, outlineColor = Color.Black.copy(alpha = 0.85f),
                    pinColor = Color.White,
                    isPreview = true, isLastMove = false,
                    alpha = if (visualEffectsEnabled) 0.78f + pulseValue * 0.2f else 0.9f,
                    scale = 1f, visualEffectsEnabled = visualEffectsEnabled
                )
            }

            // Pawns with customizable aura & lift scale animation
            state.players.forEachIndexed { idx, _ ->
                if (idx in state.resignedPlayerIndices) return@forEachIndexed
                val cx = framePad + animatedCols[idx] * step + cellSize * 0.5f
                val cy = framePad + animatedRows[idx] * step + cellSize * 0.5f
                val pColor = playerColors.getOrElse(idx) { Color.White }
                val isActive = idx == state.currentPlayerIndex && !state.isFinished
                val lift = if (idx == lastMovedPlayerIdx && animationsEnabled) pawnLiftScale.value else 1f
                val auraToDraw = if (idx == userPlayerIndex) pawnAuraId else "aura_none"

                drawPawnAura(
                    center = Offset(cx, cy),
                    radius = cellSize * 0.355f,
                    auraId = auraToDraw,
                    isActive = isActive,
                    pulseFactor = if (visualEffectsEnabled) pulseValue else 0.5f,
                    orbitAngle = orbitAngle,
                    visualEffectsEnabled = visualEffectsEnabled
                )

                drawPawn(
                    center = Offset(cx, cy),
                    radius = cellSize * 0.355f * lift,
                    color = pColor,
                    styleId = pawnStyleId,
                    isActive = isActive,
                    activeRingColor = boardTheme.pathHint,
                    pulseFactor = if (visualEffectsEnabled) pulseValue else 0.5f,
                    visualEffectsEnabled = visualEffectsEnabled
                )
            }
        }
    }
}

private fun DrawScope.drawPawnAura(
    center: Offset,
    radius: Float,
    auraId: String,
    isActive: Boolean,
    pulseFactor: Float,
    orbitAngle: Float,
    visualEffectsEnabled: Boolean
) {
    if (!visualEffectsEnabled || auraId == "aura_none") return
    val option = CosmeticsCatalog.pawnAura(auraId)
    val c1 = Color(option.primaryHex)
    val c2 = Color(option.secondaryHex)
    val activeBoost = if (isActive) 1f else 0.58f

    when (auraId) {
        "aura_pulse_gold", "aura_silver_mist", "aura_earth_dust" -> {
            val scale = 1.24f + pulseFactor * 0.18f
            drawCircle(
                color = c1.copy(alpha = (0.24f + pulseFactor * 0.2f) * activeBoost),
                radius = radius * scale,
                center = center
            )
            if (auraId == "aura_silver_mist") {
                drawCircle(
                    color = c2.copy(alpha = 0.35f * activeBoost),
                    radius = radius * (1.42f - pulseFactor * 0.08f),
                    center = center,
                    style = Stroke(width = 2f)
                )
            }
        }
        "aura_emerald_wind", "aura_amber_spark", "aura_amethyst_vortex", "aura_gold_leaf", "aura_ocean_tide" -> {
            val count = when (auraId) {
                "aura_amethyst_vortex" -> 5
                "aura_ocean_tide" -> 6
                "aura_gold_leaf" -> 3
                else -> 4
            }
            drawCircle(color = c1.copy(alpha = 0.20f * activeBoost), radius = radius * 1.38f, center = center)
            for (i in 0 until count) {
                val rad = Math.toRadians((orbitAngle + i * (360f / count)).toDouble())
                val dist = if (auraId == "aura_amethyst_vortex" || auraId == "aura_ocean_tide") radius * (1.2f + (i % 2) * 0.18f) else radius * 1.28f
                val px = center.x + (cos(rad) * dist).toFloat()
                val py = center.y + (sin(rad) * dist).toFloat()
                drawCircle(color = (if (i % 2 == 0) c1 else c2).copy(alpha = 0.9f * activeBoost), radius = radius * 0.14f, center = Offset(px, py))
            }
        }
        "aura_frost" -> {
            rotate(degrees = orbitAngle * 0.6f, pivot = center) {
                val s = radius * 1.85f
                drawRoundRect(
                    color = c1.copy(alpha = 0.65f * activeBoost),
                    topLeft = Offset(center.x - s / 2f, center.y - s / 2f),
                    size = Size(s, s),
                    cornerRadius = CornerRadius(radius * 0.22f, radius * 0.22f),
                    style = Stroke(width = 2.4f)
                )
            }
            drawCircle(color = c2.copy(alpha = 0.2f * activeBoost), radius = radius * (1.28f + pulseFactor * 0.1f), center = center)
        }
        "aura_fire_ring", "aura_blood_moon", "aura_phoenix", "aura_plasma_ring", "aura_eternal_sun" -> {
            drawCircle(
                color = c1.copy(alpha = (0.26f + pulseFactor * 0.2f) * activeBoost),
                radius = radius * (1.36f + pulseFactor * 0.12f),
                center = center
            )
            drawCircle(
                color = c2.copy(alpha = 0.85f * activeBoost),
                radius = radius * 1.22f,
                center = center,
                style = Stroke(width = radius * (if (auraId == "aura_blood_moon") 0.18f else 0.12f))
            )
            if (auraId in setOf("aura_phoenix", "aura_plasma_ring", "aura_eternal_sun")) {
                val dotCount = if (auraId == "aura_eternal_sun") 6 else 4
                for (i in 0 until dotCount) {
                    val rad = Math.toRadians((orbitAngle * 1.2f + i * (360f / dotCount)).toDouble())
                    drawCircle(
                        color = c2.copy(alpha = 0.95f * activeBoost),
                        radius = radius * 0.13f,
                        center = Offset(center.x + (cos(rad) * radius * 1.44f).toFloat(), center.y + (sin(rad) * radius * 1.44f).toFloat())
                    )
                }
            }
        }
        "aura_star_orbit", "aura_storm_circle" -> {
            val count = if (auraId == "aura_storm_circle") 6 else 3
            if (auraId == "aura_storm_circle") {
                drawCircle(
                    color = c2.copy(alpha = 0.45f * activeBoost),
                    radius = radius * 1.3f,
                    center = center,
                    style = Stroke(width = 2.2f)
                )
            }
            for (i in 0 until count) {
                val rad = Math.toRadians((orbitAngle + i * (360f / count)).toDouble())
                val px = center.x + (cos(rad) * radius * 1.34f).toFloat()
                val py = center.y + (sin(rad) * radius * 1.34f).toFloat()
                drawCircle(color = c1.copy(alpha = 0.95f * activeBoost), radius = radius * (if (auraId == "aura_star_orbit") 0.17f else 0.11f), center = Offset(px, py))
                drawCircle(color = c2.copy(alpha = 0.95f * activeBoost), radius = radius * 0.07f, center = Offset(px, py))
            }
        }
        "aura_crown_prism", "aura_cosmic_galaxy", "aura_nebula_crown" -> {
            val ringColors = when (auraId) {
                "aura_cosmic_galaxy" -> listOf(Color(0xFFB07CE8), Color(0xFF66F2E4), Color(0xFFFFD166), Color(0xFFFF5D6C), Color(0xFFB07CE8))
                "aura_nebula_crown" -> listOf(Color(0xFFFF6B7A), Color(0xFF66F2E4), Color(0xFFB07CE8), Color(0xFFFF6B7A))
                else -> listOf(Color(0xFFFFD166), Color(0xFF66F2E4), Color(0xFFFF6B7A), Color(0xFFFFD166))
            }
            rotate(degrees = orbitAngle, pivot = center) {
                drawCircle(
                    brush = Brush.sweepGradient(colors = ringColors, center = center),
                    radius = radius * 1.36f,
                    center = center,
                    style = Stroke(width = radius * 0.16f)
                )
            }
            val dotCount = if (auraId == "aura_cosmic_galaxy" || auraId == "aura_nebula_crown") 6 else 4
            for (i in 0 until dotCount) {
                val rad = Math.toRadians((-orbitAngle + i * (360f / dotCount)).toDouble())
                val dist = if (auraId == "aura_cosmic_galaxy" && i % 2 == 1) radius * 1.6f else radius * 1.48f
                val px = center.x + (cos(rad) * dist).toFloat()
                val py = center.y + (sin(rad) * dist).toFloat()
                drawCircle(color = (if (i % 2 == 0) c1 else c2).copy(alpha = 0.9f * activeBoost), radius = radius * 0.11f, center = Offset(px, py))
            }
        }
    }
}

private fun DrawScope.drawMoveArrivalEffect(
    moveAnimId: String,
    progress: Float,
    start: Offset,
    end: Offset,
    cellSize: Float,
    color: Color
) {
    val alpha = (1f - progress).coerceIn(0f, 1f)
    when (moveAnimId) {
        "anim_trail", "anim_shadow_step", "anim_golden_tail", "anim_frost_slide" -> {
            val steps = if (moveAnimId == "anim_golden_tail") 6 else 4
            for (i in 0..steps) {
                val frac = i / steps.toFloat()
                val px = start.x + (end.x - start.x) * frac
                val py = start.y + (end.y - start.y) * frac
                drawCircle(
                    color = color.copy(alpha = alpha * (0.25f + frac * 0.7f)),
                    radius = cellSize * (0.09f + frac * 0.09f) * (1f - progress * 0.35f),
                    center = Offset(px, py)
                )
            }
        }
        "anim_ripple", "anim_double_echo", "anim_prism_wave", "anim_emerald_flash", "anim_cosmic_blink" -> {
            drawCircle(
                color = color.copy(alpha = alpha * 0.85f),
                radius = cellSize * (0.24f + progress * 0.65f),
                center = end,
                style = Stroke(width = cellSize * 0.08f * (1f - progress * 0.5f))
            )
            if (moveAnimId != "anim_ripple" && moveAnimId != "anim_emerald_flash") {
                val secondColor = if (moveAnimId == "anim_prism_wave" || moveAnimId == "anim_cosmic_blink") Color(0xFFFFD166) else Color.White
                drawCircle(
                    color = secondColor.copy(alpha = alpha * 0.75f),
                    radius = cellSize * (0.14f + progress * 0.92f),
                    center = end,
                    style = Stroke(width = cellSize * 0.055f * (1f - progress * 0.5f))
                )
            }
        }
        "anim_spark", "anim_meteor", "anim_starburst" -> {
            val count = if (moveAnimId == "anim_meteor" || moveAnimId == "anim_starburst") 12 else 8
            for (i in 0 until count) {
                val angle = (2.0 * PI * i) / count
                val dist = cellSize * (if (moveAnimId == "anim_meteor") 0.88f else 0.72f) * progress
                val px = end.x + (cos(angle) * dist).toFloat()
                val py = end.y + (sin(angle) * dist).toFloat()
                drawCircle(
                    color = (if (i % 2 == 0) color else Color(0xFFFFE066)).copy(alpha = alpha),
                    radius = cellSize * 0.085f * (1f - progress * 0.45f),
                    center = Offset(px, py)
                )
            }
        }
    }
}

private fun DrawScope.drawWallPlacementEffect(
    wall: Wall,
    wallEffectId: String,
    progress: Float,
    framePad: Float,
    cellSize: Float,
    grooveSize: Float,
    step: Float
) {
    if (wallEffectId == "wall_fx_clean") return
    val option = CosmeticsCatalog.wallEffect(wallEffectId)
    val fxColor = Color(option.accentHex)
    val alpha = (1f - progress).coerceIn(0f, 1f)
    val cx = framePad + wall.col * step + cellSize + grooveSize * 0.5f
    val cy = framePad + wall.row * step + cellSize + grooveSize * 0.5f

    when (wallEffectId) {
        "wall_fx_emerald", "wall_fx_amethyst", "wall_fx_sapphire", "wall_fx_golden_wave", "wall_fx_eternal_seal" -> {
            drawCircle(
                color = fxColor.copy(alpha = alpha * 0.85f),
                radius = cellSize * (0.22f + progress * 0.98f),
                center = Offset(cx, cy),
                style = Stroke(width = grooveSize * 0.25f)
            )
            if (wallEffectId in setOf("wall_fx_amethyst", "wall_fx_golden_wave", "wall_fx_eternal_seal")) {
                drawCircle(
                    color = (if (wallEffectId == "wall_fx_eternal_seal") Color(0xFFFFD166) else Color.White).copy(alpha = alpha * 0.65f),
                    radius = cellSize * (0.12f + progress * 0.65f),
                    center = Offset(cx, cy),
                    style = Stroke(width = grooveSize * 0.16f)
                )
            }
        }
        "wall_fx_royal", "wall_fx_cosmic", "wall_fx_lightning", "wall_fx_ruby_sweep" -> {
            val length = cellSize * 2f + grooveSize
            val thickness = grooveSize * 1.15f
            val sweepColor = if (wallEffectId == "wall_fx_lightning") Color(0xFFD6F4FF) else Color.White
            if (wall.orientation == WallOrientation.HORIZONTAL) {
                val x = framePad + wall.col * step + length * progress
                val y = framePad + wall.row * step + cellSize + (grooveSize - thickness) * 0.5f
                drawRoundRect(
                    color = sweepColor.copy(alpha = alpha * 0.92f),
                    topLeft = Offset(x - cellSize * 0.24f, y),
                    size = Size(cellSize * 0.48f, thickness),
                    cornerRadius = CornerRadius(thickness * 0.4f, thickness * 0.4f)
                )
            } else {
                val x = framePad + wall.col * step + cellSize + (grooveSize - thickness) * 0.5f
                val y = framePad + wall.row * step + length * progress
                drawRoundRect(
                    color = sweepColor.copy(alpha = alpha * 0.92f),
                    topLeft = Offset(x, y - cellSize * 0.24f),
                    size = Size(thickness, cellSize * 0.48f),
                    cornerRadius = CornerRadius(thickness * 0.4f, thickness * 0.4f)
                )
            }
            if (wallEffectId == "wall_fx_cosmic") {
                for (i in 0 until 8) {
                    val ang = (2.0 * PI * i) / 8 + progress * 1.5
                    val d = cellSize * 0.95f * progress
                    drawCircle(
                        color = (if (i % 2 == 0) Color(0xFFFFD166) else Color(0xFF66F2E4)).copy(alpha = alpha),
                        radius = grooveSize * 0.22f,
                        center = Offset(cx + (cos(ang) * d).toFloat(), cy + (sin(ang) * d).toFloat())
                    )
                }
            }
        }
        else -> {
            val count = if (wallEffectId == "wall_fx_ember" || wallEffectId == "wall_fx_ice_crack") 16 else 10
            val maxDist = cellSize * 1.05f
            val altColor = if (wallEffectId == "wall_fx_ice_crack") Color.White else Color(0xFFFFD166)
            for (i in 0 until count) {
                val angle = (2.0 * PI * i) / count + 0.3
                val dist = maxDist * progress * (0.7f + (i % 3) * 0.22f)
                val px = cx + (cos(angle) * dist).toFloat()
                val py = cy + (sin(angle) * dist).toFloat()
                drawCircle(
                    color = (if (i % 2 == 0) fxColor else altColor).copy(alpha = alpha),
                    radius = (grooveSize * 0.28f) * (1f - progress * 0.45f),
                    center = Offset(px, py)
                )
            }
        }
    }
}

private fun DrawScope.drawGoalStrips(
    state: QuoridorGameState,
    theme: BoardThemePalette,
    framePad: Float,
    innerSize: Float,
    total: Float,
    boardFlipped: Boolean
) {
    val thickness = (framePad * 0.24f).coerceAtLeast(3.5f)
    state.players.forEachIndexed { idx, p ->
        val c = theme.goalStripColors.getOrElse(idx) { Color.White }.copy(alpha = 0.88f)
        when (p.goalAxis) {
            GoalAxis.ROW -> {
                val atTop = if (boardFlipped) p.goalValue != 0 else p.goalValue == 0
                val y = if (atTop) framePad * 0.55f else total - framePad * 0.55f - thickness
                drawRoundRect(
                    color = c,
                    topLeft = Offset(framePad + innerSize * 0.12f, y),
                    size = Size(innerSize * 0.76f, thickness),
                    cornerRadius = CornerRadius(thickness, thickness)
                )
            }
            GoalAxis.COL -> {
                val atLeft = if (boardFlipped) p.goalValue != 0 else p.goalValue == 0
                val x = if (atLeft) framePad * 0.55f else total - framePad * 0.55f - thickness
                drawRoundRect(
                    color = c,
                    topLeft = Offset(x, framePad + innerSize * 0.12f),
                    size = Size(thickness, innerSize * 0.76f),
                    cornerRadius = CornerRadius(thickness, thickness)
                )
            }
        }
    }
}

private fun DrawScope.drawCoordinates(
    measurer: TextMeasurer,
    theme: BoardThemePalette,
    framePad: Float,
    cellSize: Float,
    step: Float,
    boardFlipped: Boolean
) {
    val textSize = (framePad * 0.34f).toSp().let { if (it.value < 7f) 7.sp else if (it.value > 11f) 11.sp else it }
    val style = TextStyle(
        color = theme.coordText.copy(alpha = 0.82f),
        fontSize = textSize,
        fontWeight = FontWeight.SemiBold
    )
    for (i in 0 until BOARD_SIZE) {
        val fileIdx = if (boardFlipped) (BOARD_SIZE - 1 - i) else i
        val fileLabel = ('a' + fileIdx).toString()
        val fLayout = measurer.measure(fileLabel, style)
        val fx = framePad + i * step + (cellSize - fLayout.size.width) * 0.5f
        val fy = size.height - fLayout.size.height - framePad * 0.06f
        drawText(fLayout, topLeft = Offset(fx, fy))

        val rankLabel = if (boardFlipped) (i + 1).toString() else (BOARD_SIZE - i).toString()
        val rLayout = measurer.measure(rankLabel, style)
        val rx = (framePad * 0.44f - rLayout.size.width * 0.5f).coerceAtLeast(2f)
        val ry = framePad + i * step + (cellSize - rLayout.size.height) * 0.5f
        drawText(rLayout, topLeft = Offset(rx, ry))
    }
}

private fun DrawScope.drawHighContrastWall(
    row: Int,
    col: Int,
    orientation: WallOrientation,
    framePad: Float,
    cellSize: Float,
    grooveSize: Float,
    step: Float,
    fillLight: Color,
    fillDark: Color,
    trimColor: Color,
    outlineColor: Color,
    pinColor: Color,
    isPreview: Boolean,
    isLastMove: Boolean,
    alpha: Float,
    scale: Float,
    visualEffectsEnabled: Boolean
) {
    val baseLen = cellSize * 2f + grooveSize
    val baseThick = grooveSize * 0.96f
    val bx: Float
    val by: Float
    val bw: Float
    val bh: Float
    if (orientation == WallOrientation.HORIZONTAL) {
        bx = framePad + col * step
        by = framePad + row * step + cellSize + (grooveSize - baseThick) * 0.5f
        bw = baseLen
        bh = baseThick
    } else {
        bx = framePad + col * step + cellSize + (grooveSize - baseThick) * 0.5f
        by = framePad + row * step
        bw = baseThick
        bh = baseLen
    }

    val w = bw * scale
    val h = bh * scale
    val x = bx + (bw - w) * 0.5f
    val y = by + (bh - h) * 0.5f
    val thickness = if (orientation == WallOrientation.HORIZONTAL) h else w
    val radius = CornerRadius(thickness * 0.36f, thickness * 0.36f)

    if (isLastMove && !isPreview) {
        drawRoundRect(
            color = fillLight.copy(alpha = 0.46f),
            topLeft = Offset(x - 3f, y - 3f),
            size = Size(w + 6f, h + 6f),
            cornerRadius = CornerRadius(thickness * 0.5f, thickness * 0.5f)
        )
    }

    if (visualEffectsEnabled && !isPreview) {
        drawRoundRect(
            color = Color.Black.copy(alpha = 0.48f),
            topLeft = Offset(x + 2.2f, y + 3.2f),
            size = Size(w, h),
            cornerRadius = radius
        )
    }

    drawRoundRect(
        brush = Brush.linearGradient(
            colors = listOf(fillLight.copy(alpha = alpha), fillDark.copy(alpha = alpha)),
            start = Offset(x, y),
            end = if (orientation == WallOrientation.HORIZONTAL) Offset(x, y + h) else Offset(x + w, y)
        ),
        topLeft = Offset(x, y),
        size = Size(w, h),
        cornerRadius = radius
    )

    if (!isPreview) {
        if (orientation == WallOrientation.HORIZONTAL) {
            drawRoundRect(
                color = trimColor.copy(alpha = 0.55f),
                topLeft = Offset(x + thickness * 0.3f, y + h * 0.16f),
                size = Size((w - thickness * 0.6f).coerceAtLeast(1f), h * 0.24f),
                cornerRadius = CornerRadius(h * 0.15f, h * 0.15f)
            )
        } else {
            drawRoundRect(
                color = trimColor.copy(alpha = 0.55f),
                topLeft = Offset(x + w * 0.16f, y + thickness * 0.3f),
                size = Size(w * 0.24f, (h - thickness * 0.6f).coerceAtLeast(1f)),
                cornerRadius = CornerRadius(w * 0.15f, w * 0.15f)
            )
        }
    }

    drawRoundRect(
        color = (if (isPreview) Color.White else outlineColor).copy(alpha = if (isPreview) 0.95f else 0.92f),
        topLeft = Offset(x, y),
        size = Size(w, h),
        cornerRadius = radius,
        style = Stroke(width = if (isPreview) 2.8f else (thickness * 0.14f).coerceAtLeast(1.8f))
    )

    if (!isPreview) {
        val pinRadius = thickness * 0.14f
        if (orientation == WallOrientation.HORIZONTAL) {
            drawCircle(pinColor.copy(alpha = 0.9f), pinRadius, Offset(x + thickness * 0.55f, y + h * 0.5f))
            drawCircle(pinColor.copy(alpha = 0.9f), pinRadius, Offset(x + w - thickness * 0.55f, y + h * 0.5f))
        } else {
            drawCircle(pinColor.copy(alpha = 0.9f), pinRadius, Offset(x + w * 0.5f, y + thickness * 0.55f))
            drawCircle(pinColor.copy(alpha = 0.9f), pinRadius, Offset(x + w * 0.5f, y + h - thickness * 0.55f))
        }
    }
}

private fun DrawScope.drawPawn(
    center: Offset,
    radius: Float,
    color: Color,
    styleId: String,
    isActive: Boolean,
    activeRingColor: Color,
    pulseFactor: Float,
    visualEffectsEnabled: Boolean
) {
    if (isActive) {
        drawCircle(
            color = activeRingColor.copy(alpha = 0.26f + pulseFactor * 0.16f),
            radius = radius * 1.24f,
            center = center
        )
        drawCircle(
            color = activeRingColor,
            radius = radius * 1.18f,
            center = center,
            style = Stroke(width = radius * 0.13f)
        )
    }

    if (visualEffectsEnabled) {
        drawCircle(
            color = Color.Black.copy(alpha = 0.42f),
            radius = radius * 0.98f,
            center = Offset(center.x + radius * 0.12f, center.y + radius * 0.2f)
        )
    }

    val luminance = (0.299f * color.red + 0.587f * color.green + 0.114f * color.blue)
    val borderColor = if (luminance > 0.55f) Color(0xFF3A2416) else Color(0xFFF5E2BA)
    val highlight = Color.White.copy(alpha = if (luminance > 0.55f) 0.7f else 0.3f)

    when (styleId) {
        "HEX_CROWN" -> {
            val hexPath = Path()
            for (i in 0 until 6) {
                val angle = Math.toRadians((60.0 * i) - 30.0)
                val px = center.x + (radius * cos(angle)).toFloat()
                val py = center.y + (radius * sin(angle)).toFloat()
                if (i == 0) hexPath.moveTo(px, py) else hexPath.lineTo(px, py)
            }
            hexPath.close()
            drawPath(hexPath, color = color)
            drawPath(hexPath, color = borderColor, style = Stroke(width = radius * 0.12f))
            drawCircle(color = borderColor.copy(alpha = 0.5f), radius = radius * 0.35f, center = center)
        }
        "GLASS_DISC" -> {
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(highlight, color, color.copy(alpha = 0.88f)),
                    center = Offset(center.x - radius * 0.25f, center.y - radius * 0.25f),
                    radius = radius * 1.4f
                ),
                radius = radius,
                center = center
            )
            drawCircle(color = Color.White.copy(alpha = 0.75f), radius = radius * 0.96f, center = center, style = Stroke(width = radius * 0.1f))
        }
        "DIAMOND_CUT" -> {
            val dPath = Path().apply {
                moveTo(center.x, center.y - radius)
                lineTo(center.x + radius * 0.92f, center.y)
                lineTo(center.x, center.y + radius)
                lineTo(center.x - radius * 0.92f, center.y)
                close()
            }
            drawPath(dPath, color = color)
            drawPath(dPath, color = borderColor, style = Stroke(width = radius * 0.12f))
            drawCircle(color = highlight, radius = radius * 0.26f, center = Offset(center.x, center.y - radius * 0.12f))
        }
        "DOUBLE_RING" -> {
            drawCircle(color = color, radius = radius * 0.96f, center = center)
            drawCircle(color = borderColor, radius = radius * 0.96f, center = center, style = Stroke(width = radius * 0.12f))
            drawCircle(color = borderColor.copy(alpha = 0.7f), radius = radius * 0.66f, center = center, style = Stroke(width = radius * 0.1f))
            drawCircle(color = highlight, radius = radius * 0.34f, center = center)
        }
        "ROYAL_STAR" -> {
            val star = Path()
            for (i in 0 until 10) {
                val r = if (i % 2 == 0) radius * 1.02f else radius * 0.52f
                val ang = Math.toRadians((36.0 * i) - 90.0)
                val px = center.x + (r * cos(ang)).toFloat()
                val py = center.y + (r * sin(ang)).toFloat()
                if (i == 0) star.moveTo(px, py) else star.lineTo(px, py)
            }
            star.close()
            drawPath(star, color = color)
            drawPath(star, color = borderColor, style = Stroke(width = radius * 0.1f))
            drawCircle(color = highlight, radius = radius * 0.22f, center = center)
        }
        "MINIMAL_CYLINDER" -> {
            drawCircle(color = color, radius = radius * 0.94f, center = center)
            drawCircle(color = borderColor, radius = radius * 0.94f, center = center, style = Stroke(width = radius * 0.12f))
            drawCircle(color = borderColor.copy(alpha = 0.35f), radius = radius * 0.58f, center = center, style = Stroke(width = radius * 0.08f))
        }
        else -> {
            drawCircle(color = color, radius = radius * 0.98f, center = center)
            drawCircle(color = borderColor, radius = radius * 0.98f, center = center, style = Stroke(width = radius * 0.11f))
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(highlight, color),
                    center = Offset(center.x - radius * 0.22f, center.y - radius * 0.22f),
                    radius = radius * 0.95f
                ),
                radius = radius * 0.62f,
                center = center
            )
            drawCircle(color = borderColor.copy(alpha = 0.45f), radius = radius * 0.55f, center = center, style = Stroke(width = radius * 0.07f))
            drawCircle(color = color, radius = radius * 0.24f, center = Offset(center.x, center.y - radius * 0.04f))
            drawCircle(color = highlight, radius = radius * 0.12f, center = Offset(center.x - radius * 0.06f, center.y - radius * 0.1f))
        }
    }
}

private data class ConfettiPiece(
    val xFraction: Float,
    val speed: Float,
    val phase: Float,
    val sizeDp: Float,
    val color: Color,
    val drift: Float
)

@Composable
fun VictoryConfettiOverlay(
    visible: Boolean,
    modifier: Modifier = Modifier
) {
    if (!visible) return
    val pieces = remember {
        val rng = Random(42)
        val colors = listOf(
            Color(0xFFFFD166),
            Color(0xFF38C69A),
            Color(0xFFFF6B7A),
            Color(0xFF5CA8E6),
            Color(0xFFFFF4DC)
        )
        List(44) {
            ConfettiPiece(
                xFraction = rng.nextFloat(),
                speed = 0.35f + rng.nextFloat() * 0.55f,
                phase = rng.nextFloat(),
                sizeDp = 5f + rng.nextFloat() * 5f,
                color = colors[it % colors.size],
                drift = (rng.nextFloat() - 0.5f) * 36f
            )
        }
    }

    val transition = rememberInfiniteTransition(label = "confetti")
    val t by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(3200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "confetti_t"
    )

    Canvas(modifier = modifier.fillMaxSize()) {
        pieces.forEach { p ->
            val progress = (t * p.speed + p.phase) % 1f
            val x = p.xFraction * size.width + sin(progress * 6.28f) * p.drift
            val y = progress * (size.height + 60f) - 30f
            val s = p.sizeDp.dp.toPx()
            drawRoundRect(
                color = p.color.copy(alpha = (1f - progress * 0.5f).coerceIn(0f, 1f)),
                topLeft = Offset(x, y),
                size = Size(s, s * 0.55f),
                cornerRadius = CornerRadius(2f, 2f)
            )
        }
    }
}

package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Extension
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.RotateRight
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.TaskAlt
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.UserSettingsEntity
import com.example.game.DailyQuestCatalog
import com.example.game.Position
import com.example.game.ProgressionSystem
import com.example.game.PuzzleCatalog
import com.example.game.PuzzleGoalType
import com.example.game.QuoridorEngine
import com.example.game.QuoridorMove
import com.example.game.TacticalPuzzle
import com.example.game.TournamentCatalog
import com.example.game.TutorialCatalog
import com.example.game.Wall
import com.example.game.WallOrientation
import com.example.game.WallValidationResult
import com.example.ui.components.InputMode
import com.example.ui.components.QuoridorBoardCanvas
import com.example.ui.theme.CustomizationCatalog

// --- Daily Quests Screen ---

@Composable
fun DailyQuestsScreen(
    settings: UserSettingsEntity,
    onBack: () -> Unit,
    onClaimQuest: (String) -> Unit
) {
    BackHandler(onBack = onBack)
    val levelInfo = ProgressionSystem.computeLevelInfo(settings.xp)
    val (_, progressMap, claimedSet) = DailyQuestCatalog.normalizedForToday(
        settings.dailyQuestDate,
        settings.dailyQuestProgressCsv,
        settings.dailyQuestClaimedCsv
    )

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        contentPadding = PaddingValues(top = 12.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        item {
            ScreenHeaderBar(title = "Günlük Görevler", onBack = onBack)
        }

        item {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 640.dp),
                shape = RoundedCornerShape(22.dp),
                color = MaterialTheme.colorScheme.primaryContainer,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f))
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "Seviye ${levelInfo.level} • ${levelInfo.titleTr}",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Toplam ${levelInfo.totalXp} XP",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = MaterialTheme.colorScheme.primary
                        ) {
                            Text(
                                text = "${levelInfo.xpIntoLevel}/${levelInfo.xpForNextLevel} XP",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onPrimary,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                            )
                        }
                    }
                    LinearProgressIndicator(
                        progress = { levelInfo.progressFraction },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(10.dp)
                            .clip(RoundedCornerShape(50)),
                        color = MaterialTheme.colorScheme.primary,
                        trackColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.4f)
                    )
                }
            }
        }

        items(DailyQuestCatalog.DAILY_QUESTS, key = { it.id }) { quest ->
            val current = progressMap[quest.id] ?: 0
            val completed = current >= quest.target
            val claimed = quest.id in claimedSet

            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 640.dp),
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(
                    if (completed && !claimed) 1.5.dp else 1.dp,
                    if (completed && !claimed) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                )
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(CircleShape)
                                    .background(
                                        if (completed) MaterialTheme.colorScheme.secondaryContainer
                                        else MaterialTheme.colorScheme.surfaceVariant
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = if (claimed) Icons.Rounded.CheckCircle else Icons.Rounded.TaskAlt,
                                    contentDescription = null,
                                    tint = if (completed) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Column {
                                Text(quest.titleTr, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                Text(quest.descriptionTr, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = MaterialTheme.colorScheme.primaryContainer
                        ) {
                            Text(
                                text = "+${quest.rewardXp} XP",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        LinearProgressIndicator(
                            progress = { (current.toFloat() / quest.target.toFloat()).coerceIn(0f, 1f) },
                            modifier = Modifier
                                .weight(1f)
                                .height(8.dp)
                                .clip(RoundedCornerShape(50)),
                            color = if (completed) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.primary,
                            trackColor = MaterialTheme.colorScheme.surfaceVariant
                        )
                        Text(
                            text = "$current/${quest.target}",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold
                        )
                    }

                    if (completed && !claimed) {
                        Button(
                            onClick = { onClaimQuest(quest.id) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("claim_quest_${quest.id}"),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Ödülü Al (+${quest.rewardXp} XP)", fontWeight = FontWeight.Bold)
                        }
                    } else if (claimed) {
                        Text(
                            text = "Bugünkü ödül alındı ✓",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.secondary
                        )
                    }
                }
            }
        }
    }
}

// --- Tactical Puzzles Screen ---

@Composable
fun PuzzlesScreen(
    settings: UserSettingsEntity,
    onBack: () -> Unit,
    onPuzzleSolved: (TacticalPuzzle) -> Unit
) {
    var activePuzzle by remember { mutableStateOf<TacticalPuzzle?>(null) }
    val solvedIds = remember(settings.solvedPuzzleIdsCsv) {
        settings.solvedPuzzleIdsCsv.split(",").filter { it.isNotBlank() }.toSet()
    }

    if (activePuzzle != null) {
        PuzzlePlayView(
            puzzle = activePuzzle!!,
            settings = settings,
            alreadySolved = activePuzzle!!.id in solvedIds,
            onBack = { activePuzzle = null },
            onSolved = { onPuzzleSolved(activePuzzle!!) },
            onNextPuzzle = {
                val idx = PuzzleCatalog.PUZZLES.indexOfFirst { it.id == activePuzzle!!.id }
                activePuzzle = PuzzleCatalog.PUZZLES.getOrNull(idx + 1)
            }
        )
        return
    }

    BackHandler(onBack = onBack)
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        contentPadding = PaddingValues(top = 12.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        item {
            ScreenHeaderBar(title = "Taktik Bulmacalar", onBack = onBack)
        }
        item {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 640.dp),
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surfaceVariant
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(Icons.Rounded.Extension, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Text(
                            text = "Çözülen: ${solvedIds.size} / ${PuzzleCatalog.PUZZLES.size}",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Text(
                        text = "Gerçek oyun kuralları",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        items(PuzzleCatalog.PUZZLES, key = { it.id }) { puzzle ->
            val solved = puzzle.id in solvedIds
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 640.dp)
                    .clickable { activePuzzle = puzzle }
                    .testTag("puzzle_item_${puzzle.id}"),
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(
                    if (solved) 1.5.dp else 1.dp,
                    if (solved) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.outlineVariant
                )
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(46.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(
                                if (solved) MaterialTheme.colorScheme.secondaryContainer
                                else MaterialTheme.colorScheme.primaryContainer
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (solved) Icons.Rounded.CheckCircle else Icons.Rounded.Extension,
                            contentDescription = null,
                            tint = if (solved) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(puzzle.titleTr, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        Text(
                            text = "${puzzle.difficultyTr} • +${puzzle.rewardXp} XP",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                            repeat(3) { starIdx ->
                                Icon(
                                    imageVector = Icons.Rounded.Star,
                                    contentDescription = null,
                                    modifier = Modifier.size(14.dp),
                                    tint = if (starIdx < puzzle.stars) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
                                )
                            }
                        }
                    }
                    Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = "Çöz")
                }
            }
        }
    }
}

@Composable
private fun PuzzlePlayView(
    puzzle: TacticalPuzzle,
    settings: UserSettingsEntity,
    alreadySolved: Boolean,
    onBack: () -> Unit,
    onSolved: () -> Unit,
    onNextPuzzle: () -> Unit
) {
    BackHandler(onBack = onBack)
    val boardTheme = CustomizationCatalog.boardTheme(settings.boardThemeId)
    val wallStyle = CustomizationCatalog.wallStyle(settings.wallStyleId)
    val playerColors = CustomizationCatalog.playerColorsFor(boardTheme, settings.primaryPawnColorIndex)

    val initialState = remember(puzzle.id) { puzzle.stateBuilder() }
    var state by remember(puzzle.id) { mutableStateOf(initialState) }
    var inputMode by remember(puzzle.id) {
        mutableStateOf(if (puzzle.goalType == PuzzleGoalType.PLACE_WALL) InputMode.WALL else InputMode.PAWN)
    }
    var orientation by remember(puzzle.id) { mutableStateOf(WallOrientation.HORIZONTAL) }
    var previewWall by remember(puzzle.id) { mutableStateOf<Wall?>(null) }
    var previewValidation by remember(puzzle.id) { mutableStateOf<WallValidationResult?>(null) }
    var showHint by remember(puzzle.id) { mutableStateOf(false) }
    var solvedNow by remember(puzzle.id) { mutableStateOf(false) }
    var feedbackMsg by remember(puzzle.id) { mutableStateOf<String?>(null) }
    var shakeTrigger by remember(puzzle.id) { mutableIntStateOf(0) }

    val validMoves = remember(state) { QuoridorEngine.getValidPawnMoves(state, 0) }
    val shortestPath = remember(state) {
        QuoridorEngine.findShortestPath(state.players[0], state.horizontalWalls, state.verticalWalls)
    }

    fun tryMove(move: QuoridorMove) {
        val notation = move.toNotation()
        val applied = QuoridorEngine.applyMove(state, move, 0L)
        if (applied.isFailure) {
            shakeTrigger++
            feedbackMsg = applied.exceptionOrNull()?.message ?: "Geçersiz hamle."
            return
        }
        if (notation in puzzle.acceptedMoves) {
            state = applied.getOrThrow()
            solvedNow = true
            previewWall = null
            feedbackMsg = puzzle.explanationTr
            onSolved()
        } else {
            shakeTrigger++
            feedbackMsg = "Bu hamle en güçlü çözüm değil. Tekrar dene veya ipucu al."
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        ScreenHeaderBar(title = puzzle.titleTr, onBack = onBack)

        Surface(
            shape = RoundedCornerShape(16.dp),
            color = if (solvedNow) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, if (solvedNow) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = if (solvedNow) "Harika Çözüm! (+${if (alreadySolved) 0 else puzzle.rewardXp} XP)" else puzzle.promptTr,
                    style = MaterialTheme.typography.bodySmall,
                    color = if (solvedNow) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.onSurface,
                    fontWeight = if (solvedNow) FontWeight.Bold else FontWeight.Normal
                )
                if (showHint && !solvedNow) {
                    Text(
                        text = "İpucu: ${puzzle.hintTr}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }

        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentAlignment = Alignment.Center
        ) {
            QuoridorBoardCanvas(
                state = state,
                boardTheme = boardTheme,
                wallStyle = wallStyle,
                pawnStyleId = settings.pawnStyleId,
                playerColors = playerColors,
                inputMode = inputMode,
                wallOrientation = orientation,
                previewWall = previewWall,
                previewWallValidation = previewValidation,
                validMoves = validMoves,
                showValidMoves = true,
                hintMove = null,
                shortestPath = shortestPath,
                showShortestPath = showHint,
                animationsEnabled = settings.animationsEnabled && !settings.lowPerformanceMode,
                visualEffectsEnabled = settings.visualEffectsEnabled && !settings.lowPerformanceMode,
                interactive = !solvedNow,
                keyboardCursor = state.players[0].position,
                onCellTapped = { pos ->
                    if (pos in validMoves) tryMove(QuoridorMove.PawnMove(pos))
                    else {
                        shakeTrigger++
                        feedbackMsg = "Yeşil işaretli geçerli karelere dokunabilirsin."
                    }
                },
                onWallAnchorTapped = { r, c ->
                    val candidate = Wall(r, c, orientation)
                    val validation = QuoridorEngine.validateWallPlacement(state, candidate)
                    if (previewWall == candidate && validation == WallValidationResult.VALID) {
                        tryMove(QuoridorMove.PlaceWall(candidate))
                    } else {
                        previewWall = candidate
                        previewValidation = validation
                        if (validation != WallValidationResult.VALID) shakeTrigger++
                    }
                },
                onMoveCursor = { _, _ -> },
                onRotateWall = {
                    orientation = orientation.toggled()
                    previewWall = previewWall?.copy(orientation = orientation)?.also {
                        previewValidation = QuoridorEngine.validateWallPlacement(state, it)
                    }
                },
                onConfirmCursor = {},
                onRequestUndo = {},
                onRequestHint = { showHint = true },
                shakeTrigger = shakeTrigger
            )
        }

        if (!feedbackMsg.isNullOrBlank()) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = if (solvedNow) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surfaceVariant,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = feedbackMsg!!,
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    color = if (solvedNow) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        if (solvedNow) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = onBack,
                    modifier = Modifier.weight(1f).height(48.dp)
                ) { Text("Liste") }
                Button(
                    onClick = onNextPuzzle,
                    modifier = Modifier.weight(1.4f).height(48.dp)
                ) {
                    Text("Sonraki Bulmaca", fontWeight = FontWeight.Bold)
                }
            }
        } else {
            AnimatedVisibility(visible = inputMode == InputMode.WALL && previewWall != null) {
                Button(
                    onClick = { previewWall?.let { tryMove(QuoridorMove.PlaceWall(it)) } },
                    enabled = previewValidation == WallValidationResult.VALID,
                    modifier = Modifier.fillMaxWidth().height(48.dp)
                ) {
                    Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Duvarı Dene")
                }
            }
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        FilterChip(
                            selected = inputMode == InputMode.PAWN,
                            onClick = { inputMode = InputMode.PAWN; previewWall = null },
                            label = { Text("Piyon") },
                            leadingIcon = { Icon(Icons.Rounded.SportsEsports, contentDescription = null, modifier = Modifier.size(18.dp)) }
                        )
                        FilterChip(
                            selected = inputMode == InputMode.WALL,
                            onClick = { inputMode = InputMode.WALL },
                            label = { Text(if (inputMode == InputMode.WALL) orientation.turkishLabel else "Duvar") },
                            leadingIcon = { Icon(Icons.Rounded.Security, contentDescription = null, modifier = Modifier.size(18.dp)) }
                        )
                    }
                    Row {
                        if (inputMode == InputMode.WALL) {
                            IconButton(onClick = { orientation = orientation.toggled() }) {
                                Icon(Icons.Rounded.RotateRight, contentDescription = "Yön değiştir")
                            }
                        }
                        IconButton(onClick = { showHint = true }) {
                            Icon(Icons.Rounded.Lightbulb, contentDescription = "İpucu", tint = MaterialTheme.colorScheme.primary)
                        }
                        IconButton(onClick = {
                            state = initialState
                            previewWall = null
                            feedbackMsg = null
                        }) {
                            Icon(Icons.Rounded.Refresh, contentDescription = "Sıfırla")
                        }
                    }
                }
            }
        }
    }
}

// --- Interactive Tutorial Screen ---

@Composable
fun TutorialScreen(
    settings: UserSettingsEntity,
    onBack: () -> Unit,
    onStartPracticeMatch: () -> Unit
) {
    BackHandler(onBack = onBack)
    val boardTheme = CustomizationCatalog.boardTheme(settings.boardThemeId)
    val wallStyle = CustomizationCatalog.wallStyle(settings.wallStyleId)
    val playerColors = CustomizationCatalog.playerColorsFor(boardTheme, settings.primaryPawnColorIndex)

    var stepIndex by remember { mutableIntStateOf(0) }
    val lesson = TutorialCatalog.LESSONS[stepIndex]
    val state = remember(lesson.id) { lesson.stateBuilder() }
    val validMoves = remember(state) { QuoridorEngine.getValidPawnMoves(state, 0) }
    val path = remember(state) {
        QuoridorEngine.findShortestPath(state.players[0], state.horizontalWalls, state.verticalWalls)
    }
    val highlightValidation = remember(state, lesson.highlightWall) {
        lesson.highlightWall?.let { QuoridorEngine.validateWallPlacement(state, it) }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        ScreenHeaderBar(title = "Nasıl Oynanır? (${lesson.stepLabel})", onBack = onBack)

        // Step dots
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            TutorialCatalog.LESSONS.forEachIndexed { idx, _ ->
                Box(
                    modifier = Modifier
                        .height(8.dp)
                        .width(if (idx == stepIndex) 28.dp else 10.dp)
                        .clip(RoundedCornerShape(50))
                        .background(if (idx == stepIndex) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant)
                )
            }
        }

        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentAlignment = Alignment.Center
        ) {
            QuoridorBoardCanvas(
                state = state,
                boardTheme = boardTheme,
                wallStyle = wallStyle,
                pawnStyleId = settings.pawnStyleId,
                playerColors = playerColors,
                inputMode = if (lesson.highlightWall != null) InputMode.WALL else InputMode.PAWN,
                wallOrientation = lesson.highlightWall?.orientation ?: WallOrientation.HORIZONTAL,
                previewWall = lesson.highlightWall,
                previewWallValidation = highlightValidation,
                validMoves = validMoves,
                showValidMoves = lesson.showValidMoves,
                hintMove = null,
                shortestPath = path,
                showShortestPath = lesson.showPath,
                animationsEnabled = true,
                visualEffectsEnabled = settings.visualEffectsEnabled && !settings.lowPerformanceMode,
                interactive = false,
                keyboardCursor = Position(0, 0),
                onCellTapped = {},
                onWallAnchorTapped = { _, _ -> },
                onMoveCursor = { _, _ -> },
                onRotateWall = {},
                onConfirmCursor = {},
                onRequestUndo = {},
                onRequestHint = {}
            )
        }

        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 600.dp),
            shape = RoundedCornerShape(22.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(lesson.titleTr, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Text(lesson.bodyTr, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface)
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
                ) {
                    Text(
                        text = lesson.tipTr,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                }
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 600.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            OutlinedButton(
                onClick = { if (stepIndex > 0) stepIndex-- else onBack() },
                modifier = Modifier.weight(1f).height(50.dp)
            ) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(4.dp))
                Text(if (stepIndex > 0) "Önceki" else "Kapat")
            }
            Button(
                onClick = {
                    if (stepIndex < TutorialCatalog.LESSONS.lastIndex) stepIndex++
                    else onStartPracticeMatch()
                },
                modifier = Modifier.weight(1.4f).height(50.dp)
            ) {
                Text(
                    text = if (stepIndex < TutorialCatalog.LESSONS.lastIndex) "Sonraki" else "İlk Maçına Başla",
                    fontWeight = FontWeight.Bold
                )
                Spacer(Modifier.width(4.dp))
                Icon(
                    imageVector = if (stepIndex < TutorialCatalog.LESSONS.lastIndex) Icons.AutoMirrored.Rounded.ArrowForward else Icons.Rounded.PlayArrow,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

// --- Tournament Cup Screen (3-Round Knockout) ---

@Composable
fun TournamentCupScreen(
    settings: UserSettingsEntity,
    onBack: () -> Unit,
    onStartRound: (Int) -> Unit,
    onResetCup: () -> Unit
) {
    BackHandler(onBack = onBack)
    val currentRound = settings.tournamentRound.coerceIn(0, TournamentCatalog.ROUNDS.lastIndex)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        ScreenHeaderBar(title = "Turnuva Kupası", onBack = onBack)

        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 600.dp),
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.primaryContainer,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.5f))
        ) {
            Row(
                modifier = Modifier.padding(20.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(60.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primary),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.EmojiEvents,
                        contentDescription = "Kupa",
                        tint = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.size(34.dp)
                    )
                }
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = "Kazanılan Kupalar: ${settings.tournamentCupsWon}",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Arka arkaya ${TournamentCatalog.ROUNDS.size} maçı kazanıp Altın Kupayı kaldır!",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f)
                    )
                }
            }
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 600.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            TournamentCatalog.ROUNDS.forEach { round ->
                val isDone = round.index < currentRound
                val isCurrent = round.index == currentRound
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = when {
                        isDone -> MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.65f)
                        isCurrent -> MaterialTheme.colorScheme.surface
                        else -> MaterialTheme.colorScheme.surface.copy(alpha = 0.6f)
                    },
                    border = BorderStroke(
                        if (isCurrent) 2.dp else 1.dp,
                        when {
                            isDone -> MaterialTheme.colorScheme.secondary
                            isCurrent -> MaterialTheme.colorScheme.primary
                            else -> MaterialTheme.colorScheme.outlineVariant
                        }
                    )
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp), modifier = Modifier.weight(1f)) {
                            Text(
                                text = "${round.index + 1}. Tur • ${round.titleTr}",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "Rakip: ${round.opponentNameTr} (${round.difficulty.labelTr})",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = "Ödül: +${round.rewardXp} XP${if (round.index == 2) " + Altın Kupa" else ""}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                        if (isDone) {
                            Icon(Icons.Rounded.CheckCircle, contentDescription = "Geçildi", tint = MaterialTheme.colorScheme.secondary, modifier = Modifier.size(28.dp))
                        } else if (isCurrent) {
                            Button(
                                onClick = { onStartRound(round.index) },
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = MaterialTheme.colorScheme.primary,
                                    contentColor = MaterialTheme.colorScheme.onPrimary
                                ),
                                modifier = Modifier.testTag("start_tournament_round_${round.index}")
                            ) {
                                Text("Oyna", fontWeight = FontWeight.Bold)
                            }
                        } else {
                            Text("Kilitli", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        }

        if (currentRound > 0) {
            OutlinedButton(
                onClick = onResetCup,
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 600.dp)
                    .height(48.dp)
            ) {
                Text("Turnuvayı Baştan Başlat")
            }
        }
    }
}

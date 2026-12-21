package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.Analytics
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.RotateRight
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material.icons.rounded.SwapVert
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.WifiOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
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
import androidx.compose.material.icons.rounded.ChatBubbleOutline
import com.example.data.UserSettingsEntity
import com.example.game.EloSystem
import com.example.game.EmoteCatalog
import com.example.game.GameMode
import com.example.game.Position
import com.example.game.QuoridorEngine
import com.example.game.WallValidationResult
import com.example.ui.GameUiState
import com.example.ui.components.InputMode
import com.example.ui.components.QuoridorBoardCanvas
import com.example.ui.components.VictoryConfettiOverlay
import com.example.ui.theme.CustomizationCatalog
import kotlinx.coroutines.delay
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GameScreen(
    ui: GameUiState,
    settings: UserSettingsEntity,
    currentUserId: String?,
    onBack: () -> Unit,
    onSetInputMode: (InputMode) -> Unit,
    onRotateWall: () -> Unit,
    onCellTapped: (Position) -> Unit,
    onWallAnchorTapped: (Int, Int) -> Unit,
    onConfirmWall: () -> Unit,
    onClearPreviewWall: () -> Unit,
    onMoveCursor: (Int, Int) -> Unit,
    onConfirmCursor: () -> Unit,
    onUndo: () -> Unit,
    onRespondOnlineUndo: (Boolean) -> Unit,
    onHint: () -> Unit,
    onResign: () -> Unit,
    onEnterAnalysis: () -> Unit,
    onScrubReplay: (Int) -> Unit,
    onPlayAgain: () -> Unit,
    onToggleFlipBoard: () -> Unit,
    onToggleSound: () -> Unit,
    onTogglePathHint: () -> Unit,
    onEmote: () -> Unit = {}
) {
    BackHandler(onBack = onBack)

    val boardTheme = CustomizationCatalog.boardTheme(settings.boardThemeId)
    val wallStyle = CustomizationCatalog.wallStyle(settings.wallStyleId)
    val playerColors = CustomizationCatalog.playerColorsFor(boardTheme, settings.primaryPawnColorIndex)

    var showHistorySheet by remember { mutableStateOf(false) }
    var showResignDialog by remember { mutableStateOf(false) }
    var showEmoteBar by remember { mutableStateOf(false) }
    var activeEmoteText by remember { mutableStateOf<String?>(null) }
    var resultDismissed by remember(ui.gameState.winnerIndex, ui.isAnalyzingReplay) { mutableStateOf(ui.isAnalyzingReplay) }

    androidx.compose.runtime.LaunchedEffect(activeEmoteText) {
        if (activeEmoteText != null) {
            delay(2200L)
            activeEmoteText = null
        }
    }

    val onlineUndoPendingForMe = ui.onlineMatch?.let {
        it.undoStatus == "pending" && it.undoRequesterUid != currentUserId && it.status == "active"
    } == true

    val showConfetti = ui.gameState.isFinished && !ui.isAnalyzingReplay &&
        ui.gameState.winnerIndex == ui.userPlayerIndex &&
        settings.visualEffectsEnabled && !settings.lowPerformanceMode

    Box(modifier = Modifier.fillMaxSize()) {
    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val isWide = maxWidth >= 820.dp

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Top bar with Back, Mode Title, Timer, History & Resign
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("game_back_button")) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Geri")
                    }
                    Column {
                        Text(
                            text = when {
                                ui.isAnalyzingReplay -> "Oyun Analizi"
                                ui.mode == GameMode.TOURNAMENT -> "Kupa • ${ui.tournamentRoundLabel ?: "Turnuva"}"
                                ui.mode == GameMode.CUSTOM -> {
                                    val badge = ui.gameState.rules.summaryBadgeTr()
                                    if (badge.isNotBlank()) "Özel • $badge" else "Özel Mod"
                                }
                                ui.mode == GameMode.AI -> "Yapay Zekâ (${ui.aiDifficulty.labelTr})"
                                ui.ranked -> "Dereceli Online"
                                else -> ui.mode.labelTr
                            },
                            style = MaterialTheme.typography.titleMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "Hamle #${ui.gameState.moveNumber} • Sıra: ${ui.gameState.currentPlayer.name}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (ui.turnTimeSec > 0 && !ui.isAnalyzingReplay && !ui.gameState.isFinished) {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = if (ui.remainingTurnSec <= 10) MaterialTheme.colorScheme.errorContainer else MaterialTheme.colorScheme.surfaceVariant
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    Icons.Rounded.Timer,
                                    contentDescription = "Kalan süre",
                                    modifier = Modifier.size(14.dp),
                                    tint = if (ui.remainingTurnSec <= 10) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = "${ui.remainingTurnSec}s",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                    IconButton(onClick = onToggleFlipBoard, modifier = Modifier.testTag("flip_board_button")) {
                        Icon(Icons.Rounded.SwapVert, contentDescription = "Tahtayı çevir")
                    }
                    IconButton(onClick = onToggleSound, modifier = Modifier.testTag("mute_sound_button")) {
                        Icon(
                            imageVector = if (settings.soundEnabled) Icons.AutoMirrored.Rounded.VolumeUp else Icons.AutoMirrored.Rounded.VolumeOff,
                            contentDescription = "Sesi aç/kapat"
                        )
                    }
                    if (!isWide) {
                        IconButton(onClick = { showHistorySheet = true }, modifier = Modifier.testTag("open_history_button")) {
                            Icon(Icons.Rounded.History, contentDescription = "Hamle geçmişi")
                        }
                    }
                    if (!ui.gameState.isFinished && !ui.isAnalyzingReplay) {
                        IconButton(onClick = { showResignDialog = true }, modifier = Modifier.testTag("resign_button")) {
                            Icon(Icons.Rounded.Flag, contentDescription = "Teslim ol", tint = MaterialTheme.colorScheme.error)
                        }
                    }
                }
            }

            // Players Status Strip (Remaining walls as visual pips & active turn highlight)
            PlayerStatusStrip(
                ui = ui,
                playerColors = playerColors
            )

            // Turnuva tarzı canlı yol yarışı değerlendirme çubuğu (2 kişilik maçlar)
            if (settings.showEvalBar && ui.gameState.playerCount == 2) {
                PathRaceEvalBar(
                    state = ui.gameState,
                    userPlayerIndex = ui.userPlayerIndex
                )
            }

            // Disconnect or Online Undo Approval Banners
            AnimatedVisibility(visible = ui.opponentDisconnected) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.errorContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Rounded.WifiOff, contentDescription = null, tint = MaterialTheme.colorScheme.onErrorContainer, modifier = Modifier.size(18.dp))
                        Text(
                            text = "Rakibin bağlantısı kesildi. Yeniden bağlanması bekleniyor…",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onErrorContainer
                        )
                    }
                }
            }

            AnimatedVisibility(visible = onlineUndoPendingForMe) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Rakip son hamleyi geri almak istiyor.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.weight(1f)
                        )
                        Row {
                            TextButton(onClick = { onRespondOnlineUndo(false) }) { Text("Reddet") }
                            TextButton(onClick = { onRespondOnlineUndo(true) }) { Text("Onayla") }
                        }
                    }
                }
            }

            // Main Adaptive Content: Side-by-side on tablets/wide, Vertical on phones
            if (isWide) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .weight(1.35f)
                            .fillMaxHeight(),
                        contentAlignment = Alignment.Center
                    ) {
                        QuoridorBoardCanvas(
                            state = ui.gameState,
                            boardTheme = boardTheme,
                            wallStyle = wallStyle,
                            pawnStyleId = settings.pawnStyleId,
                            playerColors = playerColors,
                            inputMode = ui.inputMode,
                            wallOrientation = ui.wallOrientation,
                            previewWall = ui.previewWall,
                            previewWallValidation = ui.previewWallValidation,
                            validMoves = ui.validMoves,
                            showValidMoves = settings.showValidMoves,
                            hintMove = ui.hintMove,
                            shortestPath = ui.shortestPath,
                            showShortestPath = settings.showShortestPathHint || ui.isAnalyzingReplay,
                            animationsEnabled = settings.animationsEnabled && !settings.lowPerformanceMode,
                            visualEffectsEnabled = settings.visualEffectsEnabled && !settings.lowPerformanceMode,
                            interactive = !ui.isAnalyzingReplay && !ui.isAiThinking && !ui.isSubmittingOnlineMove && !ui.gameState.isFinished,
                            keyboardCursor = ui.keyboardCursor,
                            onCellTapped = onCellTapped,
                            onWallAnchorTapped = onWallAnchorTapped,
                            onMoveCursor = onMoveCursor,
                            onRotateWall = onRotateWall,
                            onConfirmCursor = onConfirmCursor,
                            onRequestUndo = onUndo,
                            onRequestHint = onHint,
                            shakeTrigger = ui.shakeTrigger,
                            invalidPos = ui.lastInvalidPos,
                            userPlayerIndex = ui.userPlayerIndex,
                            pawnAuraId = settings.selectedPawnAuraId,
                            moveAnimId = settings.selectedMoveAnimId,
                            wallEffectId = settings.selectedWallEffectId,
                            boardFlipped = settings.boardFlipped,
                            lowTimeWarning = ui.turnTimeSec > 0 && ui.remainingTurnSec in 1..10 && !ui.gameState.isFinished && !ui.isAnalyzingReplay
                        )
                        androidx.compose.animation.AnimatedVisibility(
                            visible = activeEmoteText != null,
                            modifier = Modifier.align(Alignment.TopCenter).padding(top = 12.dp)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = MaterialTheme.colorScheme.primary,
                                shadowElevation = 6.dp
                            ) {
                                Text(
                                    text = activeEmoteText.orEmpty(),
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onPrimary,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                                )
                            }
                        }
                    }
                    Surface(
                        modifier = Modifier
                            .weight(0.65f)
                            .fillMaxHeight(),
                        shape = RoundedCornerShape(22.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text("Canlı Analiz & Hamleler", style = MaterialTheme.typography.titleMedium)
                            val myDist = QuoridorEngine.shortestPathLength(ui.gameState.players[ui.userPlayerIndex], ui.gameState.horizontalWalls, ui.gameState.verticalWalls)
                            Text(
                                text = "Hedefinize en kısa yol: ${if (myDist >= 0) "$myDist kare" else "—"}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.secondary
                            )
                            Text(
                                text = "Klavye: Yön/WASD • R döndür • Enter onayla • U geri al • H ipucu",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            LazyColumn(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                items(ui.gameState.moveHistory.reversed()) { rec ->
                                    MoveHistoryRow(rec.moveNumber, ui.gameState.playerNames.getOrElse(rec.playerIndex) { "Oyuncu" }, rec.displayLabel, rec.bestOpponentPathDelta)
                                }
                            }
                        }
                    }
                }
            } else {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    QuoridorBoardCanvas(
                        state = ui.gameState,
                        boardTheme = boardTheme,
                        wallStyle = wallStyle,
                        pawnStyleId = settings.pawnStyleId,
                        playerColors = playerColors,
                        inputMode = ui.inputMode,
                        wallOrientation = ui.wallOrientation,
                        previewWall = ui.previewWall,
                        previewWallValidation = ui.previewWallValidation,
                        validMoves = ui.validMoves,
                        showValidMoves = settings.showValidMoves,
                        hintMove = ui.hintMove,
                        shortestPath = ui.shortestPath,
                        showShortestPath = settings.showShortestPathHint || ui.isAnalyzingReplay,
                        animationsEnabled = settings.animationsEnabled && !settings.lowPerformanceMode,
                        visualEffectsEnabled = settings.visualEffectsEnabled && !settings.lowPerformanceMode,
                        interactive = !ui.isAnalyzingReplay && !ui.isAiThinking && !ui.isSubmittingOnlineMove && !ui.gameState.isFinished,
                        keyboardCursor = ui.keyboardCursor,
                        onCellTapped = onCellTapped,
                        onWallAnchorTapped = onWallAnchorTapped,
                        onMoveCursor = onMoveCursor,
                        onRotateWall = onRotateWall,
                        onConfirmCursor = onConfirmCursor,
                        onRequestUndo = onUndo,
                        onRequestHint = onHint,
                        shakeTrigger = ui.shakeTrigger,
                        invalidPos = ui.lastInvalidPos,
                        userPlayerIndex = ui.userPlayerIndex,
                        pawnAuraId = settings.selectedPawnAuraId,
                        moveAnimId = settings.selectedMoveAnimId,
                        wallEffectId = settings.selectedWallEffectId,
                        boardFlipped = settings.boardFlipped,
                        lowTimeWarning = ui.turnTimeSec > 0 && ui.remainingTurnSec in 1..10 && !ui.gameState.isFinished && !ui.isAnalyzingReplay
                    )
                    androidx.compose.animation.AnimatedVisibility(
                        visible = activeEmoteText != null,
                        modifier = Modifier.align(Alignment.TopCenter).padding(top = 12.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = MaterialTheme.colorScheme.primary,
                            shadowElevation = 6.dp
                        ) {
                            Text(
                                text = activeEmoteText.orEmpty(),
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onPrimary,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                            )
                        }
                    }
                }
            }

            // Status Banner (inline concise feedback)
            if (!ui.statusBanner.isNullOrBlank()) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = if (ui.previewWallValidation != null && ui.previewWallValidation != WallValidationResult.VALID) {
                        MaterialTheme.colorScheme.errorContainer
                    } else MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = ui.statusBanner,
                        style = MaterialTheme.typography.bodySmall,
                        color = if (ui.previewWallValidation != null && ui.previewWallValidation != WallValidationResult.VALID) {
                            MaterialTheme.colorScheme.onErrorContainer
                        } else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            // Replay Scrubber OR Live Play Controls
            if (ui.isAnalyzingReplay) {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Hamle ${ui.replayMoveIndex} / ${ui.replayMoveNotations.size}", style = MaterialTheme.typography.titleSmall)
                            TextButton(onClick = onBack) { Text("Kapat") }
                        }
                        Slider(
                            value = ui.replayMoveIndex.toFloat(),
                            onValueChange = { onScrubReplay(it.roundToInt()) },
                            valueRange = 0f..ui.replayMoveNotations.size.coerceAtLeast(1).toFloat()
                        )
                    }
                }
            } else {
                // Wall Preview Confirm Bar
                AnimatedVisibility(visible = ui.inputMode == InputMode.WALL && ui.previewWall != null) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = onClearPreviewWall,
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                        ) {
                            Icon(Icons.Rounded.Close, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("İptal")
                        }
                        Button(
                            onClick = onConfirmWall,
                            enabled = ui.previewWallValidation == WallValidationResult.VALID,
                            modifier = Modifier
                                .weight(1.4f)
                                .height(48.dp)
                                .testTag("confirm_wall_button")
                        ) {
                            Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Duvarı Yerleştir")
                        }
                    }
                }

                // Bottom Game Controls Bar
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
                                selected = ui.inputMode == InputMode.PAWN,
                                onClick = { onSetInputMode(InputMode.PAWN) },
                                label = { Text("Piyon") },
                                leadingIcon = { Icon(Icons.Rounded.SportsEsports, contentDescription = null, modifier = Modifier.size(18.dp)) },
                                modifier = Modifier.testTag("mode_pawn_chip")
                            )
                            FilterChip(
                                selected = ui.inputMode == InputMode.WALL,
                                onClick = { onSetInputMode(InputMode.WALL) },
                                label = { Text(if (ui.inputMode == InputMode.WALL) ui.wallOrientation.turkishLabel else "Duvar") },
                                leadingIcon = { Icon(Icons.Rounded.Security, contentDescription = null, modifier = Modifier.size(18.dp)) },
                                modifier = Modifier.testTag("mode_wall_chip")
                            )
                        }

                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(onClick = onTogglePathHint, modifier = Modifier.testTag("toggle_path_button")) {
                                Icon(
                                    imageVector = if (settings.showShortestPathHint) Icons.Rounded.Visibility else Icons.Rounded.VisibilityOff,
                                    contentDescription = "En kısa yol çizgisi",
                                    tint = if (settings.showShortestPathHint) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            IconButton(onClick = { showEmoteBar = !showEmoteBar }, modifier = Modifier.testTag("emote_toggle_button")) {
                                Icon(Icons.Rounded.ChatBubbleOutline, contentDescription = "Hızlı ifade", tint = MaterialTheme.colorScheme.secondary)
                            }
                            if (ui.inputMode == InputMode.WALL) {
                                IconButton(onClick = onRotateWall, modifier = Modifier.testTag("rotate_wall_button")) {
                                    Icon(Icons.Rounded.RotateRight, contentDescription = "Duvar yönünü değiştir")
                                }
                            }
                            if (!ui.ranked && ui.mode != GameMode.ONLINE_MATCH && ui.gameState.rules.allowHints) {
                                IconButton(onClick = onHint, modifier = Modifier.testTag("hint_button")) {
                                    Icon(Icons.Rounded.Lightbulb, contentDescription = "İpucu göster", tint = MaterialTheme.colorScheme.primary)
                                }
                            }
                            if (ui.allowUndo && !ui.ranked) {
                                IconButton(onClick = onUndo, modifier = Modifier.testTag("undo_button")) {
                                    Icon(Icons.AutoMirrored.Rounded.Undo, contentDescription = "Hamleyi geri al")
                                }
                            }
                        }
                    }
                }

                AnimatedVisibility(visible = showEmoteBar) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        EmoteCatalog.EMOTES.forEach { emote ->
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = MaterialTheme.colorScheme.surfaceVariant,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)),
                                modifier = Modifier.clickable {
                                    activeEmoteText = emote.labelTr
                                    showEmoteBar = false
                                    onEmote()
                                }
                            ) {
                                Text(
                                    text = emote.labelTr,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
    VictoryConfettiOverlay(visible = showConfetti)
    }

    if (showHistorySheet) {
        ModalBottomSheet(onDismissRequest = { showHistorySheet = false }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("Hamle Geçmişi (${ui.gameState.moveNumber})", style = MaterialTheme.typography.headlineMedium)
                if (ui.gameState.moveHistory.isEmpty()) {
                    Text("Henüz hamle yapılmadı.", color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(vertical = 20.dp))
                } else {
                    LazyColumn(
                        modifier = Modifier.height(320.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        items(ui.gameState.moveHistory.reversed()) { rec ->
                            MoveHistoryRow(
                                number = rec.moveNumber,
                                playerName = ui.gameState.playerNames.getOrElse(rec.playerIndex) { "Oyuncu" },
                                label = rec.displayLabel,
                                oppDelay = rec.bestOpponentPathDelta
                            )
                        }
                    }
                }
                Spacer(Modifier.height(16.dp))
            }
        }
    }

    if (showResignDialog) {
        AlertDialog(
            onDismissRequest = { showResignDialog = false },
            title = { Text("Maçtan Teslim Ol") },
            text = { Text("Bu maçtan çekilmek istediğinize emin misiniz?") },
            confirmButton = {
                Button(
                    onClick = { showResignDialog = false; onResign() },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) { Text("Teslim Ol") }
            },
            dismissButton = {
                TextButton(onClick = { showResignDialog = false }) { Text("Vazgeç") }
            }
        )
    }

    if (ui.gameState.isFinished && !resultDismissed && !ui.isAnalyzingReplay) {
        val winnerIdx = ui.gameState.winnerIndex ?: 0
        val winnerName = ui.gameState.playerNames.getOrElse(winnerIdx) { "Oyuncu" }
        val userWon = winnerIdx == ui.userPlayerIndex
        AlertDialog(
            onDismissRequest = { resultDismissed = true },
            icon = {
                Icon(
                    imageVector = Icons.Rounded.EmojiEvents,
                    contentDescription = null,
                    tint = if (userWon) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(38.dp)
                )
            },
            title = {
                Text(
                    text = when {
                        ui.mode == GameMode.LOCAL_2P -> "$winnerName Kazandı!"
                        userWon -> "Tebrikler, Kazandınız!"
                        else -> "Maçı Kaybettiniz"
                    },
                    style = MaterialTheme.typography.headlineMedium
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Kazanan: $winnerName • Toplam ${ui.gameState.moveNumber} hamle")
                    ui.eloDeltaResult?.let { delta ->
                        val sign = if (delta >= 0) "+" else ""
                        Text(
                            text = "Dereceli ELO Değişimi: $sign$delta",
                            fontWeight = FontWeight.Bold,
                            color = if (delta >= 0) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.error
                        )
                    }
                    if (ui.xpEarnedResult > 0) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.primaryContainer
                        ) {
                            Text(
                                text = "+${ui.xpEarnedResult} XP kazanıldı${if (ui.leveledUpTo != null) " • Seviye ${ui.leveledUpTo}!" else ""}",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            )
                        }
                    }
                    ui.analysis?.playerStats?.forEach { st ->
                        Text(
                            text = "${st.name}: ${st.pawnMoves} hamle, ${st.wallsPlaced} duvar (En iyi engel +${st.bestWallDelay})",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (ui.newAchievementsUnlocked.isNotEmpty()) {
                        val titles = ui.newAchievementsUnlocked.mapNotNull { id ->
                            EloSystem.ALL_ACHIEVEMENTS.firstOrNull { it.id == id }?.titleTr
                        }
                        if (titles.isNotEmpty()) {
                            Text(
                                text = "Yeni Başarım: ${titles.joinToString(", ")}",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                    if (ui.newCosmeticsUnlocked.isNotEmpty()) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.secondaryContainer
                        ) {
                            Text(
                                text = "Yeni Koleksiyon Açıldı!\n${ui.newCosmeticsUnlocked.joinToString(" • ")}",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            )
                        }
                    }
                }
            },
            confirmButton = {
                Button(onClick = { resultDismissed = true; onEnterAnalysis() }) {
                    Icon(Icons.Rounded.Analytics, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Analiz Et")
                }
            },
            dismissButton = {
                Row {
                    TextButton(onClick = { resultDismissed = true; onBack() }) { Text("Ana Menü") }
                    if (ui.mode == GameMode.AI || ui.mode == GameMode.LOCAL_2P || ui.mode == GameMode.CUSTOM) {
                        TextButton(onClick = { resultDismissed = true; onPlayAgain() }) { Text("Tekrar") }
                    }
                }
            }
        )
    }
}

@Composable
private fun PlayerStatusStrip(
    ui: GameUiState,
    playerColors: List<Color>
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        ui.gameState.players.forEachIndexed { idx, player ->
            val isTurn = idx == ui.gameState.currentPlayerIndex && !ui.gameState.isFinished
            val color = playerColors.getOrElse(idx) { Color.White }
            Surface(
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(14.dp),
                color = if (isTurn) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
                border = BorderStroke(
                    if (isTurn) 1.5.dp else 1.dp,
                    if (isTurn) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                )
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(16.dp)
                            .clip(CircleShape)
                            .background(color)
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = player.name,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        val isInfinite = ui.gameState.rules.infiniteWalls
                        val defaultMax = if (ui.gameState.playerCount == 2) 10 else 5
                        val playerMax = ui.gameState.rules.let { r ->
                            if (idx != 0 && r.opponentWallsOverride != null) r.opponentWallsOverride
                            else r.startingWallsPerPlayer ?: defaultMax
                        }.coerceAtLeast(player.wallsRemaining)
                        Text(
                            text = if (isInfinite) {
                                "Duvar: ∞ Sonsuz"
                            } else if (ui.gameState.rules.wallRegenEveryMoves > 0) {
                                "Duvar: ${player.wallsRemaining} (+1/${ui.gameState.rules.wallRegenEveryMoves})"
                            } else {
                                "Duvar: ${player.wallsRemaining}"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = if (isInfinite) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                            fontWeight = if (isInfinite) FontWeight.Bold else FontWeight.Normal
                        )
                        if (isInfinite) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(4.dp)
                                    .clip(RoundedCornerShape(2.dp))
                                    .background(MaterialTheme.colorScheme.primary)
                            )
                        } else if (playerMax <= 12 && playerMax > 0) {
                            Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                                repeat(playerMax) { pipIdx ->
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(4.dp)
                                            .clip(RoundedCornerShape(2.dp))
                                            .background(
                                                if (pipIdx < player.wallsRemaining) MaterialTheme.colorScheme.primary
                                                else MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)
                                            )
                                    )
                                }
                            }
                        } else if (playerMax > 12) {
                            val fraction = (player.wallsRemaining.toFloat() / playerMax.toFloat()).coerceIn(0f, 1f)
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(4.dp)
                                    .clip(RoundedCornerShape(2.dp))
                                    .background(MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth(fraction)
                                        .height(4.dp)
                                        .clip(RoundedCornerShape(2.dp))
                                        .background(MaterialTheme.colorScheme.primary)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PathRaceEvalBar(
    state: com.example.game.QuoridorGameState,
    userPlayerIndex: Int
) {
    val oppIdx = if (userPlayerIndex == 0) 1 else 0
    val myDist = QuoridorEngine.shortestPathLength(state.players[userPlayerIndex], state.horizontalWalls, state.verticalWalls).coerceAtLeast(0)
    val oppDist = QuoridorEngine.shortestPathLength(state.players[oppIdx], state.horizontalWalls, state.verticalWalls).coerceAtLeast(0)
    val diff = oppDist - myDist // Positive = user is closer to goal (ahead!)
    val targetFraction = (0.5f + diff * 0.08f).coerceIn(0.12f, 0.88f)
    val animatedFraction by androidx.compose.animation.core.animateFloatAsState(
        targetValue = targetFraction,
        label = "eval_fraction"
    )
    val statusText = when {
        diff > 0 -> "+$diff hamle öndesin"
        diff < 0 -> "${-diff} hamle geridesin"
        else -> "Eşit yarış"
    }

    Column(verticalArrangement = Arrangement.spacedBy(3.dp), modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Sen: $myDist adım",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.secondary,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                text = statusText,
                style = MaterialTheme.typography.labelSmall,
                color = when {
                    diff > 0 -> MaterialTheme.colorScheme.primary
                    diff < 0 -> MaterialTheme.colorScheme.error
                    else -> MaterialTheme.colorScheme.onSurfaceVariant
                },
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "Rakip: $oppDist adım",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(RoundedCornerShape(50))
                .background(MaterialTheme.colorScheme.errorContainer)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(animatedFraction)
                    .fillMaxHeight()
                    .background(MaterialTheme.colorScheme.secondary)
            )
        }
    }
}

@Composable
private fun MoveHistoryRow(
    number: Int,
    playerName: String,
    label: String,
    oppDelay: Int
) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.surfaceVariant
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "#$number $playerName",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold
            )
            if (oppDelay > 0) {
                Spacer(Modifier.width(8.dp))
                Text(
                    text = "+$oppDelay yol",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.secondary
                )
            }
        }
    }
}

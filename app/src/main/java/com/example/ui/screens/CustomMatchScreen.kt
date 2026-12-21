package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AllInclusive
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.game.AiDifficulty
import com.example.game.BoardPreset
import com.example.game.CustomGameRules
import com.example.game.CustomModeCatalog
import com.example.game.QuoridorEngine
import com.example.ui.theme.BoardThemePalette
import com.example.ui.theme.CustomizationCatalog
import com.example.ui.theme.WallStyleOption

@Composable
fun CustomMatchScreen(
    boardThemeId: String,
    wallStyleId: String,
    defaultPlayerName: String,
    initialInfiniteWalls: Boolean = false,
    onBack: () -> Unit,
    onStartCustomMatch: (
        vsAi: Boolean,
        playerCount: Int,
        difficulty: AiDifficulty,
        rules: CustomGameRules
    ) -> Unit
) {
    BackHandler(onBack = onBack)

    val boardTheme = CustomizationCatalog.boardTheme(boardThemeId)
    val wallStyle = CustomizationCatalog.wallStyle(wallStyleId)

    var vsAi by remember { mutableStateOf(true) }
    var playerCount by remember { mutableIntStateOf(2) }
    var difficulty by remember { mutableStateOf(AiDifficulty.ORTA) }

    var infiniteWalls by remember { mutableStateOf(initialInfiniteWalls) }
    var startingWalls by remember { mutableIntStateOf(10) }
    var useHandicap by remember { mutableStateOf(false) }
    var opponentWalls by remember { mutableIntStateOf(6) }
    var regenEvery by remember { mutableIntStateOf(0) }
    var boardPreset by remember { mutableStateOf(BoardPreset.KLASIK) }
    var turnTimeSec by remember { mutableIntStateOf(if (initialInfiniteWalls) 45 else 60) }
    var allowUndo by remember { mutableStateOf(true) }
    var allowHints by remember { mutableStateOf(true) }
    var starterMode by remember { mutableIntStateOf(0) } // 0 = Ben, 1 = Rakip, 2 = Rastgele
    var p1Name by remember { mutableStateOf("") }
    var p2Name by remember { mutableStateOf("") }

    val activeRules = remember(
        infiniteWalls, startingWalls, useHandicap, opponentWalls,
        regenEvery, boardPreset, turnTimeSec, allowUndo, allowHints,
        starterMode, p1Name, p2Name
    ) {
        CustomGameRules(
            infiniteWalls = infiniteWalls,
            startingWallsPerPlayer = if (infiniteWalls) null else startingWalls,
            opponentWallsOverride = if (!infiniteWalls && useHandicap) opponentWalls else null,
            wallRegenEveryMoves = if (infiniteWalls) 0 else regenEvery,
            boardPreset = boardPreset,
            turnTimeSec = turnTimeSec,
            allowUndo = allowUndo,
            allowHints = allowHints,
            opponentStarts = starterMode == 1,
            randomizeStarter = starterMode == 2,
            customPlayer1Name = p1Name.trim(),
            customPlayer2Name = p2Name.trim()
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        ScreenHeaderBar(title = "Özel Mod Atölyesi", onBack = onBack)

        // Hero Banner for Infinite Walls
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 640.dp),
            shape = RoundedCornerShape(22.dp),
            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.32f),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.55f))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.horizontalGradient(
                            colors = listOf(
                                MaterialTheme.colorScheme.primary.copy(alpha = 0.18f),
                                Color.Transparent
                            )
                        )
                    )
                    .padding(16.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(MaterialTheme.colorScheme.primary),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AllInclusive,
                            contentDescription = "Sonsuz Duvar",
                            tint = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.size(28.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Kendi Kurallarını Oluştur",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Sonsuz duvar, yenilenen duvar, handikap ve özel arena düzenleriyle yerel maç oyna. (ELO puanını etkilemez)",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        // Quick Curated Custom Presets
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 640.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.AutoAwesome,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp)
                )
                Text("Hazır Özel Modlar", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                CustomModeCatalog.PRESETS.forEach { preset ->
                    Surface(
                        modifier = Modifier
                            .width(176.dp)
                            .clickable {
                                val r = preset.rules
                                infiniteWalls = r.infiniteWalls
                                startingWalls = r.startingWallsPerPlayer ?: 10
                                useHandicap = r.opponentWallsOverride != null
                                opponentWalls = r.opponentWallsOverride ?: 6
                                regenEvery = r.wallRegenEveryMoves
                                boardPreset = r.boardPreset
                                turnTimeSec = r.turnTimeSec
                                allowUndo = r.allowUndo
                                allowHints = r.allowHints
                            }
                            .testTag("custom_preset_${preset.id}"),
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(
                            if (preset.rules.infiniteWalls == infiniteWalls && preset.rules.boardPreset == boardPreset && preset.rules.wallRegenEveryMoves == regenEvery && preset.rules.turnTimeSec == turnTimeSec) 2.dp else 1.dp,
                            if (preset.rules.infiniteWalls == infiniteWalls && preset.rules.boardPreset == boardPreset && preset.rules.wallRegenEveryMoves == regenEvery && preset.rules.turnTimeSec == turnTimeSec) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                        )
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = MaterialTheme.colorScheme.primaryContainer
                            ) {
                                Text(
                                    text = preset.badgeTr,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                )
                            }
                            Text(
                                text = preset.titleTr,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = preset.subtitleTr,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }

        // Opponent & Format Card
        CustomSectionCard(title = "Rakip ve Format") {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = vsAi,
                    onClick = { vsAi = true },
                    label = { Text("Yapay Zekâ") },
                    modifier = Modifier.testTag("custom_vs_ai_chip")
                )
                FilterChip(
                    selected = !vsAi,
                    onClick = { vsAi = false; playerCount = 2 },
                    label = { Text("Aynı Cihazda 2K") },
                    modifier = Modifier.testTag("custom_vs_local_chip")
                )
            }
            AnimatedVisibility(visible = vsAi) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = playerCount == 2,
                            onClick = { playerCount = 2 },
                            label = { Text("2 Oyuncu") }
                        )
                        FilterChip(
                            selected = playerCount == 4,
                            onClick = { playerCount = 4 },
                            label = { Text("4 Oyuncu") }
                        )
                    }
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        AiDifficulty.entries.forEach { diff ->
                            FilterChip(
                                selected = difficulty == diff,
                                onClick = { difficulty = diff },
                                label = { Text(diff.labelTr) }
                            )
                        }
                    }
                }
            }
        }

        // Wall Rules Card (Infinite Walls, Count, Handicap, Regen)
        CustomSectionCard(title = "Duvar Kuralları") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AllInclusive,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                        Text("Sonsuz Duvar Modu", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    }
                    Text(
                        text = "Hiçbir oyuncunun duvarı bitmez (yol kapatma yasağı sürer).",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Switch(
                    checked = infiniteWalls,
                    onCheckedChange = { infiniteWalls = it },
                    modifier = Modifier.testTag("infinite_walls_switch")
                )
            }

            AnimatedVisibility(visible = !infiniteWalls) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = if (useHandicap) "Senin Duvar Sayın: $startingWalls" else "Oyuncu Başına Duvar: $startingWalls",
                        style = MaterialTheme.typography.labelLarge
                    )
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf(0, 3, 5, 10, 15, 20, 25).forEach { count ->
                            FilterChip(
                                selected = startingWalls == count,
                                onClick = { startingWalls = count },
                                label = { Text("$count") }
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Asimetrik Duvar (Handikap)", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                            Text("Rakip farklı duvar sayısıyla başlar.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Switch(checked = useHandicap, onCheckedChange = { useHandicap = it })
                    }

                    AnimatedVisibility(visible = useHandicap) {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("Rakibin Duvar Sayısı: $opponentWalls", style = MaterialTheme.typography.labelLarge)
                            Row(
                                modifier = Modifier.horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                listOf(0, 3, 5, 10, 15, 20, 25).forEach { count ->
                                    FilterChip(
                                        selected = opponentWalls == count,
                                        onClick = { opponentWalls = count },
                                        label = { Text("$count") }
                                    )
                                }
                            }
                        }
                    }

                    Text("Duvar Yenileme (+1 duvar kazan)", style = MaterialTheme.typography.labelLarge)
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf(0 to "Kapalı", 2 to "2 hamlede", 3 to "3 hamlede", 5 to "5 hamlede").forEach { (n, label) ->
                            FilterChip(
                                selected = regenEvery == n,
                                onClick = { regenEvery = n },
                                label = { Text(label) }
                            )
                        }
                    }
                }
            }
        }

        // Board Arena Layout Presets with Live Mini Wall Preview
        CustomSectionCard(title = "Arena Düzeni (Başlangıç Duvarları)") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                BoardPreset.entries.forEach { preset ->
                    val selected = boardPreset == preset
                    Surface(
                        modifier = Modifier
                            .width(116.dp)
                            .clickable { boardPreset = preset }
                            .testTag("board_preset_${preset.name.lowercase()}"),
                        shape = RoundedCornerShape(16.dp),
                        color = if (selected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f) else MaterialTheme.colorScheme.surfaceVariant,
                        border = BorderStroke(
                            if (selected) 2.dp else 1.dp,
                            if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                        )
                    ) {
                        Column(
                            modifier = Modifier.padding(10.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            MiniPresetBoardPreview(
                                preset = preset,
                                boardTheme = boardTheme,
                                wallStyle = wallStyle
                            )
                            Text(
                                text = preset.labelTr,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
            Text(
                text = boardPreset.subtitleTr,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        // Timer, Starter & Gameplay Switches
        CustomSectionCard(title = "Süre ve Maç Kuralları") {
            Text("Hamle Süresi", style = MaterialTheme.typography.labelLarge)
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf(
                    0 to "Süresiz",
                    10 to "10 sn",
                    20 to "20 sn",
                    30 to "30 sn",
                    45 to "45 sn",
                    60 to "60 sn",
                    120 to "120 sn"
                ).forEach { (sec, label) ->
                    FilterChip(
                        selected = turnTimeSec == sec,
                        onClick = { turnTimeSec = sec },
                        label = { Text(label) }
                    )
                }
            }

            Text("İlk Hamle", style = MaterialTheme.typography.labelLarge)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(0 to "Ben / O1", 1 to "Rakip / O2", 2 to "Rastgele").forEach { (mode, label) ->
                    FilterChip(
                        selected = starterMode == mode,
                        onClick = { starterMode = mode },
                        label = { Text(label) }
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("Hamle Geri Almaya İzin Ver", style = MaterialTheme.typography.bodyMedium)
                Switch(checked = allowUndo, onCheckedChange = { allowUndo = it })
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("İpucu Kullanımına İzin Ver", style = MaterialTheme.typography.bodyMedium)
                Switch(checked = allowHints, onCheckedChange = { allowHints = it })
            }
        }

        // Custom Player Names
        CustomSectionCard(title = "Oyuncu İsimleri (İsteğe Bağlı)") {
            OutlinedTextField(
                value = p1Name,
                onValueChange = { p1Name = it.take(18) },
                label = { Text("1. Oyuncu Adı (Varsayılan: $defaultPlayerName)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            if (!vsAi) {
                OutlinedTextField(
                    value = p2Name,
                    onValueChange = { p2Name = it.take(18) },
                    label = { Text("2. Oyuncu Adı (Varsayılan: Oyuncu 2)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        // Summary + Start Button
        val summary = buildList {
            add(activeRules.summaryBadgeTr().ifBlank { "Standart Duvar" })
            add(if (turnTimeSec == 0) "Süresiz" else "${turnTimeSec}s")
            add(if (vsAi) "${playerCount}K • ${difficulty.labelTr}" else "Yerel 2K")
        }.joinToString(" • ")

        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 640.dp),
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surfaceVariant
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(Icons.Rounded.Tune, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                Text(
                    text = summary,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        Button(
            onClick = { onStartCustomMatch(vsAi, playerCount, difficulty, activeRules) },
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 640.dp)
                .height(54.dp)
                .testTag("start_custom_match_button"),
            shape = RoundedCornerShape(16.dp)
        ) {
            Icon(Icons.Rounded.PlayArrow, contentDescription = null)
            Spacer(Modifier.width(8.dp))
            Text(
                text = if (infiniteWalls) "Sonsuz Duvar Maçını Başlat" else "Özel Maçı Başlat",
                fontWeight = FontWeight.Bold
            )
        }
        Spacer(Modifier.height(12.dp))
    }
}

@Composable
private fun CustomSectionCard(
    title: String,
    content: @Composable () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .widthIn(max = 640.dp),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            content()
        }
    }
}

@Composable
private fun MiniPresetBoardPreview(
    preset: BoardPreset,
    boardTheme: BoardThemePalette,
    wallStyle: WallStyleOption
) {
    val samplePlayers = remember { QuoridorEngine.initialState(2).players }
    val (hWalls, vWalls) = remember(preset) {
        CustomModeCatalog.generatePresetWalls(preset, samplePlayers, seed = 101L)
    }
    Canvas(
        modifier = Modifier
            .size(72.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(boardTheme.frameOuter)
            .padding(4.dp)
    ) {
        val side = size.minDimension
        val cell = side / 9f
        for (r in 0 until 9) {
            for (c in 0 until 9) {
                val color = if ((r + c) % 2 == 0) boardTheme.cellLight else boardTheme.cellDark
                drawRoundRect(
                    color = color,
                    topLeft = Offset(c * cell + 0.5f, r * cell + 0.5f),
                    size = Size(cell - 1f, cell - 1f),
                    cornerRadius = CornerRadius(2f, 2f)
                )
            }
        }
        val wallThick = (cell * 0.28f).coerceAtLeast(2.5f)
        hWalls.forEach { (r, c) ->
            drawRoundRect(
                color = wallStyle.fillLight,
                topLeft = Offset(c * cell, (r + 1) * cell - wallThick / 2f),
                size = Size(cell * 2f, wallThick),
                cornerRadius = CornerRadius(2f, 2f)
            )
        }
        vWalls.forEach { (r, c) ->
            drawRoundRect(
                color = wallStyle.fillLight,
                topLeft = Offset((c + 1) * cell - wallThick / 2f, r * cell),
                size = Size(wallThick, cell * 2f),
                cornerRadius = CornerRadius(2f, 2f)
            )
        }
        // P1 & P2 dots
        drawCircle(boardTheme.pawnColors.getOrElse(0) { Color.White }, radius = cell * 0.34f, center = Offset(4.5f * cell, 8.5f * cell))
        drawCircle(boardTheme.pawnColors.getOrElse(1) { Color.Red }, radius = cell * 0.34f, center = Offset(4.5f * cell, 0.5f * cell))
    }
}

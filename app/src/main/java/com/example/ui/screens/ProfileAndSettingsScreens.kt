package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.Analytics
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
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
import com.example.data.LocalMatchEntity
import com.example.data.UserProfile
import com.example.data.UserSettingsEntity
import androidx.compose.material.icons.rounded.AutoAwesome
import com.example.game.CosmeticProgress
import com.example.game.CosmeticsCatalog
import com.example.game.EloSystem
import com.example.game.ProgressionSystem
import com.example.ui.components.AvatarBadge
import com.example.ui.components.GoogleSignInButton
import com.example.ui.components.LeagueBadgePill
import com.example.ui.theme.CustomizationCatalog
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun ProfileScreen(
    userProfile: UserProfile?,
    settings: UserSettingsEntity,
    localMatches: List<LocalMatchEntity>,
    onSaveProfile: (username: String, bio: String, avatarId: String) -> Unit,
    onAnalyzeMatch: (LocalMatchEntity) -> Unit,
    onOpenCosmetics: () -> Unit,
    onReturnToEntry: () -> Unit,
    onSignOut: () -> Unit,
    onAuthSuccess: () -> Unit,
    onAuthError: (String) -> Unit
) {
    var showEditDialog by remember { mutableStateOf(false) }

    val displayName = userProfile?.username ?: settings.guestDisplayName
    val displayAvatar = userProfile?.avatarId ?: settings.selectedAvatarId
    val displayElo = userProfile?.elo?.toInt() ?: settings.guestRatingEstimate
    val wins = userProfile?.wins?.toInt() ?: settings.guestWins
    val losses = userProfile?.losses?.toInt() ?: settings.guestLosses
    val streak = userProfile?.streak?.toInt() ?: settings.guestStreak
    val unlockedSet = remember(userProfile, settings) {
        if (userProfile != null) userProfile.achievements.toSet()
        else settings.guestAchievementsCsv.split(",").filter { it.isNotBlank() }.toSet()
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        contentPadding = PaddingValues(top = 12.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        item {
            Text(
                text = "Profil",
                style = MaterialTheme.typography.displaySmall,
                modifier = Modifier.fillMaxWidth().widthIn(max = 680.dp)
            )
        }

        // Player Summary Card
        item {
            Surface(
                modifier = Modifier.fillMaxWidth().widthIn(max = 680.dp),
                shape = RoundedCornerShape(24.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(14.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            AvatarBadge(
                                avatarId = displayAvatar,
                                size = 66.dp,
                                frameId = settings.selectedProfileFrameId
                            )
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(displayName, style = MaterialTheme.typography.headlineMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                val titleOpt = CosmeticsCatalog.playerTitle(settings.selectedTitleId)
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = Color(titleOpt.accentHex).copy(alpha = 0.16f),
                                    border = BorderStroke(1.dp, Color(titleOpt.accentHex).copy(alpha = 0.5f))
                                ) {
                                    Text(
                                        text = titleOpt.titleTr,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color(titleOpt.accentHex),
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                    )
                                }
                                if (userProfile != null) {
                                    LeagueBadgePill(elo = displayElo)
                                } else {
                                    Text("Çevrimdışı Misafir Hesabı", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                        OutlinedButton(
                            onClick = { showEditDialog = true },
                            modifier = Modifier.testTag("edit_profile_button")
                        ) {
                            Icon(Icons.Rounded.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Düzenle")
                        }
                    }

                    if (userProfile != null && userProfile.bio.isNotBlank()) {
                        Text(userProfile.bio, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }

                    val levelInfo = ProgressionSystem.computeLevelInfo(settings.xp)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        StatTile("Seviye", "${levelInfo.level}", Modifier.weight(1f))
                        StatTile("Galibiyet", "$wins", Modifier.weight(1f))
                        StatTile("Kupa", "${settings.tournamentCupsWon}", Modifier.weight(1f))
                        StatTile("Seri", "$streak", Modifier.weight(1f))
                    }

                    if (userProfile == null) {
                        Text(
                            text = "Çevrimiçi dereceli ELO, arkadaş listesi ve bulut yedekleme için Google hesabınızı bağlayın.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        GoogleSignInButton(
                            label = "Google Hesabına Bağla",
                            onSuccess = onAuthSuccess,
                            onError = onAuthError,
                            modifier = Modifier.fillMaxWidth()
                        )
                    } else {
                        OutlinedButton(
                            onClick = onSignOut,
                            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("sign_out_button")
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Hesaptan Çıkış Yap")
                        }
                    }

                    OutlinedButton(
                        onClick = onOpenCosmetics,
                        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("profile_open_cosmetics_button")
                    ) {
                        Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp), tint = MaterialTheme.colorScheme.primary)
                        Spacer(Modifier.width(8.dp))
                        val cosmProg = CosmeticProgress(
                            totalMatches = settings.totalMatchesPlayed,
                            totalWins = settings.guestWins + (userProfile?.wins?.toInt() ?: 0),
                            tournamentCups = settings.tournamentCupsWon,
                            solvedPuzzles = settings.solvedPuzzleIdsCsv.split(",").count { it.isNotBlank() },
                            level = ProgressionSystem.computeLevelInfo(settings.xp).level,
                            bestStreak = maxOf(settings.guestStreak, userProfile?.streak?.toInt() ?: 0)
                        )
                        val unlockedCosm = CosmeticsCatalog.unlockedCount(cosmProg)
                        val totalCosm = CosmeticsCatalog.totalCount()
                        Text("Aura & Çerçeve Koleksiyonu ($unlockedCosm/$totalCosm)")
                    }

                    OutlinedButton(
                        onClick = onReturnToEntry,
                        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("return_to_entry_button")
                    ) {
                        Text("Giriş Ekranına Dön")
                    }
                }
            }
        }

        // Achievements
        item {
            Text(
                text = "Başarımlar (${unlockedSet.size}/${EloSystem.ALL_ACHIEVEMENTS.size})",
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.fillMaxWidth().widthIn(max = 680.dp)
            )
        }
        items(EloSystem.ALL_ACHIEVEMENTS, key = { it.id }) { ach ->
            val unlocked = ach.id in unlockedSet
            Surface(
                modifier = Modifier.fillMaxWidth().widthIn(max = 680.dp),
                shape = RoundedCornerShape(16.dp),
                color = if (unlocked) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f) else MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(
                        imageVector = if (unlocked) Icons.Rounded.EmojiEvents else Icons.Rounded.Lock,
                        contentDescription = null,
                        tint = if (unlocked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(ach.titleTr, style = MaterialTheme.typography.titleSmall)
                        Text(ach.descriptionTr, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    if (unlocked) {
                        Icon(Icons.Rounded.CheckCircle, contentDescription = "Açıldı", tint = MaterialTheme.colorScheme.secondary)
                    }
                }
            }
        }

        // Match History
        item {
            Text(
                text = "Son Maç Geçmişi (${localMatches.size})",
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.fillMaxWidth().widthIn(max = 680.dp)
            )
        }
        if (localMatches.isEmpty()) {
            item {
                Text(
                    "Henüz tamamlanmış bir maçınız yok. İlk maçınızı oynadığınızda analiz kaydı burada görünür.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(16.dp)
                )
            }
        } else {
            val fmt = SimpleDateFormat("dd MMM HH:mm", Locale.forLanguageTag("tr-TR"))
            items(localMatches.take(15), key = { it.localId }) { match ->
                val won = match.winnerIndex == match.userPlayerIndex
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 680.dp)
                        .clickable { onAnalyzeMatch(match) },
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "${match.mode}${match.difficulty?.let { " • $it" } ?: ""}",
                                style = MaterialTheme.typography.titleSmall
                            )
                            Text(
                                text = "${fmt.format(Date(match.createdAtMs))} • ${match.moveCount} hamle • ${if (won) "Galibiyet" else "Mağlubiyet"}",
                                style = MaterialTheme.typography.bodySmall,
                                color = if (won) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Icon(Icons.Rounded.Analytics, contentDescription = "Maçı analiz et", tint = MaterialTheme.colorScheme.primary)
                    }
                }
            }
        }
    }

    if (showEditDialog) {
        var nameInput by remember { mutableStateOf(displayName) }
        var bioInput by remember { mutableStateOf(userProfile?.bio ?: "") }
        var avatarInput by remember { mutableStateOf(displayAvatar) }

        AlertDialog(
            onDismissRequest = { showEditDialog = false },
            title = { Text("Profili Düzenle") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    OutlinedTextField(
                        value = nameInput,
                        onValueChange = { nameInput = it.take(24) },
                        label = { Text("Kullanıcı adı (3-24 karakter)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (userProfile != null) {
                        OutlinedTextField(
                            value = bioInput,
                            onValueChange = { bioInput = it.take(180) },
                            label = { Text("Hakkımda") },
                            maxLines = 2,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    Text("Avatar Seç", style = MaterialTheme.typography.labelLarge)
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        CustomizationCatalog.AVATARS.forEach { av ->
                            Box(
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .clickable { avatarInput = av.id }
                                    .padding(2.dp)
                                    .background(
                                        if (avatarInput == av.id) MaterialTheme.colorScheme.primary else Color.Transparent,
                                        CircleShape
                                    )
                                    .padding(2.dp)
                            ) {
                                AvatarBadge(av.id, size = 40.dp)
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onSaveProfile(nameInput, bioInput, avatarInput)
                        showEditDialog = false
                    },
                    enabled = nameInput.trim().length >= 3
                ) { Text("Kaydet") }
            },
            dismissButton = {
                TextButton(onClick = { showEditDialog = false }) { Text("İptal") }
            }
        )
    }
}

@Composable
private fun StatTile(label: String, value: String, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceVariant
    ) {
        Column(
            modifier = Modifier.padding(vertical = 12.dp, horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(value, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
fun SettingsScreen(
    settings: UserSettingsEntity,
    onUpdateSettings: ((UserSettingsEntity) -> UserSettingsEntity) -> Unit,
    onApplyLookPreset: (CustomizationCatalog.CuratedLookPreset) -> Unit,
    onTestSound: () -> Unit = {},
    firebaseStatus: com.example.data.FirebaseConnectionStatus = com.example.data.FirebaseConnectionStatus.Checking,
    onTestFirebaseConnection: () -> Unit = {},
    onOpenSoundGallery: () -> Unit = {},
    onClearHistory: () -> Unit
) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        contentPadding = PaddingValues(top = 12.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        item {
            Text(
                text = "Ayarlar ve Görünüm",
                style = MaterialTheme.typography.displaySmall,
                modifier = Modifier.fillMaxWidth().widthIn(max = 680.dp)
            )
        }

        // Curated Whole-App Style Kits ("Hazır Stil Kombinasyonları")
        item {
            SettingsSectionCard(title = "Özel Stil Kombinasyonları (Tek Dokunuş)") {
                Text(
                    text = "Tahta, duvar, piyon ve uygulama vurgu rengini uyumlu setlerle anında değiştirin.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    CustomizationCatalog.CURATED_LOOK_PRESETS.forEach { preset ->
                        val isActive = settings.boardThemeId == preset.boardThemeId &&
                            settings.accentPaletteId == preset.accentPaletteId &&
                            settings.uiThemeMode == preset.uiThemeMode &&
                            settings.wallStyleId == preset.wallStyleId
                        Surface(
                            modifier = Modifier
                                .width(156.dp)
                                .clickable { onApplyLookPreset(preset) }
                                .testTag("look_preset_${preset.id}"),
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            border = BorderStroke(
                                if (isActive) 2.dp else 1.dp,
                                if (isActive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                            )
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Box(
                                        Modifier
                                            .size(22.dp)
                                            .clip(RoundedCornerShape(6.dp))
                                            .background(preset.previewBg)
                                    )
                                    Box(
                                        Modifier
                                            .size(22.dp)
                                            .clip(RoundedCornerShape(6.dp))
                                            .background(preset.previewAccent)
                                    )
                                }
                                Text(
                                    text = preset.titleTr,
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = preset.subtitleTr,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }

        // Visual Customization
        item {
            SettingsSectionCard(title = "Tahta ve Arayüz Teması") {
                Text("Arayüz Modu", style = MaterialTheme.typography.labelLarge)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("LIGHT" to "Açık", "DARK" to "Koyu", "SYSTEM" to "Sistem").forEach { (id, label) ->
                        FilterChip(
                            selected = settings.uiThemeMode == id,
                            onClick = { onUpdateSettings { it.copy(uiThemeMode = id) } },
                            label = { Text(label) }
                        )
                    }
                }

                Spacer(Modifier.height(4.dp))
                Text("Uygulama Vurgu Rengi", style = MaterialTheme.typography.labelLarge)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    com.example.ui.theme.ACCENT_PALETTES.forEach { pal ->
                        val selected = settings.accentPaletteId == pal.id
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { onUpdateSettings { it.copy(accentPaletteId = pal.id) } }
                                .padding(4.dp)
                                .testTag("accent_${pal.id.lowercase()}")
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(CircleShape)
                                    .background(if (selected) MaterialTheme.colorScheme.onSurface else Color.Transparent)
                                    .padding(3.dp)
                                    .clip(CircleShape)
                                    .background(pal.swatchColor)
                            )
                            Text(
                                text = pal.titleTr,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal
                            )
                        }
                    }
                }

                Spacer(Modifier.height(6.dp))
                Text("Tahta Teması", style = MaterialTheme.typography.labelLarge)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    CustomizationCatalog.BOARD_THEMES.forEach { theme ->
                        val selected = settings.boardThemeId == theme.id
                        Surface(
                            modifier = Modifier.clickable { onUpdateSettings { it.copy(boardThemeId = theme.id) } },
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            border = BorderStroke(if (selected) 2.dp else 1.dp, if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Column(
                                modifier = Modifier.padding(10.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Box(Modifier.size(18.dp).clip(RoundedCornerShape(4.dp)).background(theme.frameOuter))
                                    Box(Modifier.size(18.dp).clip(RoundedCornerShape(4.dp)).background(theme.cellLight))
                                    Box(Modifier.size(18.dp).clip(RoundedCornerShape(4.dp)).background(theme.validHint))
                                }
                                Text(theme.titleTr, style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }
                }

                Spacer(Modifier.height(6.dp))
                Text("Piyon Modeli", style = MaterialTheme.typography.labelLarge)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    CustomizationCatalog.PAWN_STYLES.forEach { style ->
                        FilterChip(
                            selected = settings.pawnStyleId == style.id,
                            onClick = { onUpdateSettings { it.copy(pawnStyleId = style.id) } },
                            label = { Text(style.titleTr) }
                        )
                    }
                }

                Text("Duvar Görünümü (Yüksek Kontrast)", style = MaterialTheme.typography.labelLarge)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    CustomizationCatalog.WALL_STYLES.forEach { style ->
                        val selected = CustomizationCatalog.wallStyle(settings.wallStyleId).id == style.id
                        Surface(
                            modifier = Modifier.clickable { onUpdateSettings { it.copy(wallStyleId = style.id) } },
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            border = BorderStroke(
                                if (selected) 2.dp else 1.dp,
                                if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                            )
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .width(54.dp)
                                        .height(12.dp)
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(style.fillLight)
                                )
                                Text(style.titleTr, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                }

                Text("Piyon Rengi Önceliği", style = MaterialTheme.typography.labelLarge)
                val activeTheme = CustomizationCatalog.boardTheme(settings.boardThemeId)
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    activeTheme.pawnColors.forEachIndexed { idx, color ->
                        val selected = settings.primaryPawnColorIndex == idx
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(if (selected) MaterialTheme.colorScheme.primary else Color.Transparent)
                                .padding(3.dp)
                                .clip(CircleShape)
                                .background(color)
                                .clickable { onUpdateSettings { it.copy(primaryPawnColorIndex = idx) } }
                        )
                    }
                }
            }
        }

        // Audio & Gameplay
        item {
            SettingsSectionCard(title = "Ses ve Oynanış") {
                ToggleRow("Ses Efektleri", settings.soundEnabled) { v -> onUpdateSettings { it.copy(soundEnabled = v) } }
                if (settings.soundEnabled) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Ses Seviyesi: ${(settings.soundVolume * 100).toInt()}%", style = MaterialTheme.typography.bodySmall)
                        Slider(
                            value = settings.soundVolume,
                            onValueChange = { v -> onUpdateSettings { it.copy(soundVolume = v) } }
                        )
                        Text("Ses Teması (6 Paket)", style = MaterialTheme.typography.labelLarge)
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            com.example.audio.SoundTheme.entries.forEach { theme ->
                                FilterChip(
                                    selected = settings.soundThemeId == theme.id,
                                    onClick = {
                                        onUpdateSettings { it.copy(soundThemeId = theme.id) }
                                        onTestSound()
                                    },
                                    label = { Text(theme.labelTr) },
                                    modifier = Modifier.testTag("sound_theme_${theme.id.lowercase()}")
                                )
                            }
                        }
                        val activeSoundTheme = com.example.audio.SoundTheme.fromId(settings.soundThemeId)
                        Text(
                            text = "${activeSoundTheme.labelTr}: ${activeSoundTheme.descriptionTr}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = onTestSound,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("test_sound_button")
                            ) {
                                Text("Sesi Test Et")
                            }
                            OutlinedButton(
                                onClick = onOpenSoundGallery,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("open_sound_gallery_button")
                            ) {
                                Text("Aura & Sesler")
                            }
                        }
                    }
                }
                ToggleRow("Titreşim Geri Bildirimi", settings.hapticsEnabled) { v -> onUpdateSettings { it.copy(hapticsEnabled = v) } }
                ToggleRow("Geçerli Hamle İşaretleri", settings.showValidMoves) { v -> onUpdateSettings { it.copy(showValidMoves = v) } }
                ToggleRow("En Kısa Yol Çizgisi", settings.showShortestPathHint) { v -> onUpdateSettings { it.copy(showShortestPathHint = v) } }
                ToggleRow("Canlı Yol Yarışı Çubuğu", settings.showEvalBar) { v -> onUpdateSettings { it.copy(showEvalBar = v) } }
                ToggleRow("Tahtayı Çevir (180°)", settings.boardFlipped) { v -> onUpdateSettings { it.copy(boardFlipped = v) } }
            }
        }

        // Animations & Performance
        item {
            SettingsSectionCard(title = "Animasyon ve Performans") {
                ToggleRow("Piyon & Duvar Animasyonları", settings.animationsEnabled) { v -> onUpdateSettings { it.copy(animationsEnabled = v) } }
                ToggleRow("Gölgeler ve Görsel Efektler", settings.visualEffectsEnabled) { v -> onUpdateSettings { it.copy(visualEffectsEnabled = v) } }
                ToggleRow("Düşük Performans / Pil Tasarrufu", settings.lowPerformanceMode) { v -> onUpdateSettings { it.copy(lowPerformanceMode = v) } }
            }
        }

        // Notifications & Privacy
        item {
            SettingsSectionCard(title = "Gizlilik ve Bildirimler") {
                ToggleRow("Oyun ve Davet Bildirimleri", settings.notificationsEnabled) { v -> onUpdateSettings { it.copy(notificationsEnabled = v) } }
                ToggleRow("Arkadaş Oda Davetlerine İzin Ver", settings.allowFriendInvites) { v -> onUpdateSettings { it.copy(allowFriendInvites = v) } }
                ToggleRow("Profilim Aramada Görünsün", settings.publicProfileVisible) { v -> onUpdateSettings { it.copy(publicProfileVisible = v) } }
                OutlinedButton(
                    onClick = onClearHistory,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Yerel Maç Geçmişini Temizle")
                }
            }
        }

        // Live Firebase Connection Diagnostics & Recovery
        item {
            SettingsSectionCard(title = "Bulut ve Firebase Bağlantısı") {
                val dotColor = when (firebaseStatus) {
                    is com.example.data.FirebaseConnectionStatus.Connected,
                    is com.example.data.FirebaseConnectionStatus.ReadySignedOut -> Color(0xFF38C69A)
                    is com.example.data.FirebaseConnectionStatus.Checking -> MaterialTheme.colorScheme.primary
                    else -> Color(0xFFFF6B7A)
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(12.dp)
                            .clip(CircleShape)
                            .background(dotColor)
                    )
                    Text(
                        text = firebaseStatus.titleTr,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                }
                Text(
                    text = firebaseStatus.detailTr,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedButton(
                    onClick = onTestFirebaseConnection,
                    enabled = firebaseStatus !is com.example.data.FirebaseConnectionStatus.Checking,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("test_firebase_button")
                ) {
                    Text(
                        if (firebaseStatus is com.example.data.FirebaseConnectionStatus.Checking) {
                            "Kontrol Ediliyor…"
                        } else {
                            "Bağlantıyı Test Et"
                        }
                    )
                }
            }
        }

        // Transparency & Free Quota Info
        item {
            Surface(
                modifier = Modifier.fillMaxWidth().widthIn(max = 680.dp),
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surfaceVariant
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Icon(Icons.Rounded.Info, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("Ücretsiz Altyapı ve Kota Bilgisi", style = MaterialTheme.typography.titleSmall)
                        Text(
                            text = "Çevrimiçi özellikler ücretsiz Firebase Firestore Spark katmanını kullanır. Günlük okuma/yazma ve eşzamanlı bağlantı sınırları mevcuttur; gereksiz veri kullanımını önlemek için liderlik sorguları sınırlandırılır. E-posta/şifre girişi için Firebase Console üzerinden manuel etkinleştirme gerekir.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingsSectionCard(
    title: String,
    content: @Composable () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth().widthIn(max = 680.dp),
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            content()
        }
    }
}

@Composable
private fun ToggleRow(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.material.icons.rounded.AllInclusive
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Extension
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.People
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.SmartToy
import androidx.compose.material.icons.rounded.TaskAlt
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.FriendRecord
import com.example.data.MatchmakingTicket
import com.example.data.OnlineMatch
import com.example.data.PrivateRoom
import com.example.data.UserProfile
import com.example.data.UserSettingsEntity
import androidx.compose.material.icons.rounded.AutoAwesome
import com.example.game.AiDifficulty
import com.example.game.CosmeticProgress
import com.example.game.CosmeticsCatalog
import com.example.game.DailyQuestCatalog
import com.example.game.ProgressionSystem
import com.example.ui.components.AvatarBadge
import com.example.ui.components.GoogleSignInButton
import com.example.ui.components.LeagueBadgePill
import com.example.ui.components.SignInRequiredCard

@Composable
fun HomePlayScreen(
    userProfile: UserProfile?,
    settings: UserSettingsEntity,
    activeOnlineMatches: List<OnlineMatch>,
    onQuickPlayAi: () -> Unit,
    onOpenAiSetup: () -> Unit,
    onStartLocal2p: () -> Unit,
    onOpenOnlineMatchmaking: () -> Unit,
    onOpenPrivateRoom: () -> Unit,
    onOpenPuzzles: () -> Unit,
    onOpenTournamentCup: () -> Unit,
    onOpenDailyQuests: () -> Unit,
    onOpenTutorial: () -> Unit,
    onOpenCosmetics: () -> Unit,
    onOpenCustomMatch: () -> Unit,
    onQuickInfiniteWalls: () -> Unit,
    onResumeOnlineMatch: (String) -> Unit,
    onAuthSuccess: () -> Unit,
    onAuthError: (String) -> Unit
) {
    val levelInfo = ProgressionSystem.computeLevelInfo(settings.xp)
    val (_, questProgress, questClaimed) = DailyQuestCatalog.normalizedForToday(
        settings.dailyQuestDate,
        settings.dailyQuestProgressCsv,
        settings.dailyQuestClaimedCsv
    )
    val claimableCount = DailyQuestCatalog.DAILY_QUESTS.count { q ->
        (questProgress[q.id] ?: 0) >= q.target && q.id !in questClaimed
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        contentPadding = PaddingValues(top = 12.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Header Identity Strip with Level & Trophy Badges
        item {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 680.dp),
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            AvatarBadge(
                                avatarId = userProfile?.avatarId ?: settings.selectedAvatarId,
                                size = 50.dp,
                                frameId = settings.selectedProfileFrameId
                            )
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = userProfile?.username ?: settings.guestDisplayName,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(50),
                                        color = MaterialTheme.colorScheme.primaryContainer
                                    ) {
                                        Text(
                                            text = "Sv. ${levelInfo.level} • ${levelInfo.titleTr}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                        )
                                    }
                                    if (userProfile != null) {
                                        LeagueBadgePill(elo = userProfile.elo.toInt())
                                    } else {
                                        Text(
                                            text = "AI ${settings.guestRatingEstimate}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }

                        if (settings.tournamentCupsWon > 0) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.EmojiEvents,
                                        contentDescription = "Kazanılan kupalar",
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = "${settings.tournamentCupsWon}",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        } else if (userProfile == null) {
                            GoogleSignInButton(
                                label = "Giriş",
                                onSuccess = onAuthSuccess,
                                onError = onAuthError
                            )
                        }
                    }

                    // XP Bar
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        LinearProgressIndicator(
                            progress = { levelInfo.progressFraction },
                            modifier = Modifier
                                .weight(1f)
                                .height(7.dp)
                                .clip(RoundedCornerShape(50)),
                            color = MaterialTheme.colorScheme.primary,
                            trackColor = MaterialTheme.colorScheme.surfaceVariant
                        )
                        Text(
                            text = "${levelInfo.xpIntoLevel}/${levelInfo.xpForNextLevel} XP",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        // Reconnect active online match banner
        if (activeOnlineMatches.isNotEmpty()) {
            item {
                val active = activeOnlineMatches.first()
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 680.dp)
                        .clickable { onResumeOnlineMatch(active.docId) }
                        .testTag("reconnect_match_banner"),
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.55f))
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Refresh,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                            Column {
                                Text(
                                    text = "Devam Eden Çevrimiçi Maçınız Var",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer
                                )
                                Text(
                                    text = "${active.playerNames.joinToString(" • ")} • Hamle ${active.moveNumber}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.85f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        Text(
                            text = "Devam Et",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.secondary,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }

        // Dramatic Hero Card with Play Button
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 680.dp)
                    .height(198.dp)
                    .clip(RoundedCornerShape(26.dp))
                    .clickable { onQuickPlayAi() }
                    .testTag("hero_quick_play_card")
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_quoridor_splash),
                    contentDescription = "Quoridor altın duvarlı oyun tahtası",
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.horizontalGradient(
                                colors = listOf(
                                    Color(0xEB150F0B),
                                    Color(0xB31B130D),
                                    Color(0x28150F0B)
                                )
                            )
                        )
                )
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(20.dp),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = "QUORIDOR ARENA",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color(0xFFFFD166),
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Yolu Kısalt,\nAltın Duvarla Durdur.",
                            style = MaterialTheme.typography.headlineMedium,
                            color = Color(0xFFFFF4DC),
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Button(
                        onClick = onQuickPlayAi,
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color(0xFFF0B449),
                            contentColor = Color(0xFF1E120A)
                        ),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("quick_play_button")
                    ) {
                        Icon(Icons.Rounded.PlayArrow, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text("HEMEN OYNA", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        // Extra Content Quick Strip: Puzzles, Tournament Cup, Daily Quests, Tutorial
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 680.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                QuickActivityTile(
                    title = "Bulmaca",
                    icon = Icons.Rounded.Extension,
                    accent = Color(0xFF38C69A),
                    badge = null,
                    onClick = onOpenPuzzles,
                    modifier = Modifier.weight(1f).testTag("open_puzzles_tile")
                )
                QuickActivityTile(
                    title = "Kupa",
                    icon = Icons.Rounded.EmojiEvents,
                    accent = Color(0xFFFFD166),
                    badge = "${settings.tournamentRound + 1}/6",
                    onClick = onOpenTournamentCup,
                    modifier = Modifier.weight(1f).testTag("open_cup_tile")
                )
                QuickActivityTile(
                    title = "Görevler",
                    icon = Icons.Rounded.TaskAlt,
                    accent = Color(0xFFFF6B7A),
                    badge = if (claimableCount > 0) "$claimableCount!" else null,
                    onClick = onOpenDailyQuests,
                    modifier = Modifier.weight(1f).testTag("open_quests_tile")
                )
                QuickActivityTile(
                    title = "Eğitim",
                    icon = Icons.Rounded.MenuBook,
                    accent = Color(0xFF5CA8E6),
                    badge = null,
                    onClick = onOpenTutorial,
                    modifier = Modifier.weight(1f).testTag("open_tutorial_tile")
                )
            }
        }

        // Featured Custom Match & Infinite Walls Banner
        item {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 680.dp)
                    .clickable { onOpenCustomMatch() }
                    .testTag("open_custom_match_banner"),
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.28f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.55f))
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(MaterialTheme.colorScheme.primary),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AllInclusive,
                            contentDescription = "Sonsuz Duvar ve Özel Modlar",
                            tint = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Özel Mod & Sonsuz Duvar",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "∞ Duvar, yenilenen duvar, handikap ve 6 arena düzeni",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Button(
                        onClick = onQuickInfiniteWalls,
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("quick_infinite_walls_button")
                    ) {
                        Text("∞ Oyna", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        // Aura & Profile Frame Collection Banner
        item {
            val cosmProg = CosmeticProgress(
                totalMatches = settings.totalMatchesPlayed,
                totalWins = settings.guestWins + (userProfile?.wins?.toInt() ?: 0),
                tournamentCups = settings.tournamentCupsWon,
                solvedPuzzles = settings.solvedPuzzleIdsCsv.split(",").count { it.isNotBlank() },
                level = levelInfo.level,
                bestStreak = maxOf(settings.guestStreak, userProfile?.streak?.toInt() ?: 0)
            )
            val unlockedCosm = CosmeticsCatalog.unlockedCount(cosmProg)
            val totalCosm = CosmeticsCatalog.totalCount()
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 680.dp)
                    .clickable { onOpenCosmetics() }
                    .testTag("open_cosmetics_banner"),
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f))
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(MaterialTheme.colorScheme.primaryContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AutoAwesome,
                            contentDescription = "Aura ve Çerçeve Koleksiyonu",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Aura & Çerçeve Koleksiyonu",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Zafer, kupa ve bulmacalarla nadir parça aç ($unlockedCosm/$totalCosm açık)",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }

        // Section Label
        item {
            Text(
                text = "Oyun Modları",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 680.dp)
            )
        }

        // 4 Core Mode Cards
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 680.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    ModeCard(
                        title = "Yapay Zekâ",
                        subtitle = "5 seviye + uyarlanabilir\n2 veya 4 kişilik",
                        badge = "Çevrimdışı",
                        icon = Icons.Rounded.SmartToy,
                        accent = MaterialTheme.colorScheme.primary,
                        onClick = onOpenAiSetup,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("mode_ai_card")
                    )
                    ModeCard(
                        title = "Aynı Cihazda",
                        subtitle = "2 kişilik sırayla\nklasik tahta maçı",
                        badge = "Yerel 2K",
                        icon = Icons.Rounded.People,
                        accent = MaterialTheme.colorScheme.secondary,
                        onClick = onStartLocal2p,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("mode_local_2p_card")
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    ModeCard(
                        title = "Çevrimiçi Maç",
                        subtitle = "Dereceli ELO veya puansız\n2 & 4 kişilik eşleşme",
                        badge = if (userProfile != null) "Canlı" else "Google",
                        icon = Icons.Rounded.Public,
                        accent = Color(0xFF5CA8E6),
                        onClick = onOpenOnlineMatchmaking,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("mode_online_card")
                    )
                    ModeCard(
                        title = "Özel Oda",
                        subtitle = "Oda koduyla katıl,\narkadaşlarını davet et",
                        badge = "Puansız",
                        icon = Icons.Rounded.Key,
                        accent = Color(0xFFFF6B7A),
                        onClick = onOpenPrivateRoom,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("mode_private_room_card")
                    )
                }
            }
        }

        // Quick Guide Summary Card
        item {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 680.dp)
                    .clickable { onOpenTutorial() },
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primaryContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Bolt,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Etkileşimli Kurallar Rehberi",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Atlama, çapraz geçiş ve altın duvar kurallarını mini tahtada 1 dakikada öğren.",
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
private fun QuickActivityTile(
    title: String,
    icon: ImageVector,
    accent: Color,
    badge: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .height(84.dp)
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, accent.copy(alpha = 0.35f))
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 6.dp, vertical = 10.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(accent.copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = title,
                        tint = accent,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (badge != null) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = accent,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(6.dp)
                ) {
                    Text(
                        text = badge,
                        style = MaterialTheme.typography.labelSmall,
                        color = Color(0xFF1E120A),
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun ModeCard(
    title: String,
    subtitle: String,
    badge: String,
    icon: ImageVector,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .height(152.dp)
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 2.dp,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(accent.copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = title,
                        tint = accent,
                        modifier = Modifier.size(24.dp)
                    )
                }
                Surface(
                    shape = RoundedCornerShape(50),
                    color = MaterialTheme.colorScheme.surfaceVariant
                ) {
                    Text(
                        text = badge,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            }
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
fun AiSetupScreen(
    currentRatingHint: Int,
    onBack: () -> Unit,
    onOpenCustomMatch: () -> Unit,
    onStart: (playerCount: Int, difficulty: AiDifficulty, turnTimeSec: Int) -> Unit
) {
    BackHandler(onBack = onBack)
    var playerCount by remember { mutableIntStateOf(2) }
    var selectedDiff by remember { mutableStateOf(AiDifficulty.ORTA) }
    var turnTimeSec by remember { mutableIntStateOf(60) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        ScreenHeaderBar(title = "Yapay Zekâ Maçı", onBack = onBack)

        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 620.dp),
            shape = RoundedCornerShape(22.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Text("Oyuncu Sayısı", style = MaterialTheme.typography.titleMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    FilterChip(
                        selected = playerCount == 2,
                        onClick = { playerCount = 2 },
                        label = { Text("2 Kişilik (10 duvar)") }
                    )
                    FilterChip(
                        selected = playerCount == 4,
                        onClick = { playerCount = 4 },
                        label = { Text("4 Kişilik (5 duvar)") }
                    )
                }

                Text("Hamle Süresi", style = MaterialTheme.typography.titleMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(0 to "Süresiz", 45 to "45 sn", 60 to "60 sn", 90 to "90 sn").forEach { (sec, label) ->
                        FilterChip(
                            selected = turnTimeSec == sec,
                            onClick = { turnTimeSec = sec },
                            label = { Text(label) }
                        )
                    }
                }

                Text(
                    "Zorluk Seviyesi (Mevcut AI Puanınız: $currentRatingHint)",
                    style = MaterialTheme.typography.titleMedium
                )
                AiDifficulty.entries.forEach { diff ->
                    val isSelected = selectedDiff == diff
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { selectedDiff = diff }
                            .testTag("ai_diff_${diff.name.lowercase()}"),
                        shape = RoundedCornerShape(14.dp),
                        color = if (isSelected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant,
                        border = BorderStroke(
                            if (isSelected) 2.dp else 1.dp,
                            if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                        )
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "${diff.labelTr} (~${diff.ratingHint})",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = diff.descriptionTr,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f) else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            if (isSelected) {
                                Icon(
                                    Icons.Rounded.CheckCircle,
                                    contentDescription = "Seçili",
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                }

                Spacer(Modifier.height(4.dp))
                Button(
                    onClick = { onStart(playerCount, selectedDiff, turnTimeSec) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("start_ai_match_button"),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(Icons.Rounded.PlayArrow, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("Maçı Başlat", fontWeight = FontWeight.Bold)
                }
                OutlinedButton(
                    onClick = onOpenCustomMatch,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("ai_setup_open_custom_button"),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(Icons.Rounded.Tune, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Sonsuz Duvar & Özel Kurallar")
                }
            }
        }
    }
}

@Composable
fun OnlineMatchmakingScreen(
    userProfile: UserProfile?,
    queueTicket: MatchmakingTicket?,
    onBack: () -> Unit,
    onStartQueue: (playerCount: Int, ranked: Boolean) -> Unit,
    onCancelQueue: () -> Unit,
    onAuthSuccess: () -> Unit,
    onAuthError: (String) -> Unit
) {
    BackHandler(onBack = onBack)
    var playerCount by remember { mutableIntStateOf(2) }
    var ranked by remember { mutableStateOf(true) }
    val isSearching = queueTicket?.status == "waiting"

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        ScreenHeaderBar(title = "Çevrimiçi Eşleştirme", onBack = onBack)

        if (userProfile == null) {
            SignInRequiredCard(
                title = "Çevrimiçi Oynamak İçin Giriş Yapın",
                description = "Gerçek zamanlı dereceli maçlar, ELO sıralaması ve rakip eşleştirmesi Google hesabınızla güvence altındadır. Çevrimdışı AI maçlarına girişsiz devam edebilirsiniz.",
                onSuccess = onAuthSuccess,
                onError = onAuthError,
                modifier = Modifier.widthIn(max = 560.dp)
            )
            return@Column
        }

        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 580.dp),
            shape = RoundedCornerShape(22.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                LeagueBadgePill(elo = userProfile.elo.toInt())

                if (isSearching) {
                    Spacer(Modifier.height(8.dp))
                    CircularProgressIndicator(
                        modifier = Modifier.size(56.dp),
                        strokeWidth = 4.dp,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = "Rakip Aranıyor…",
                        style = MaterialTheme.typography.headlineMedium
                    )
                    Text(
                        text = "${queueTicket.playerCount} kişilik • ${if (queueTicket.ranked) "Dereceli" else "Puansız"} maç kuyruğu\nELO Aralığı: ${userProfile.elo - 180} – ${userProfile.elo + 180}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedButton(
                        onClick = onCancelQueue,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("cancel_queue_button")
                    ) {
                        Text("Aramayı İptal Et")
                    }
                } else {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text("Maç Türü", style = MaterialTheme.typography.titleMedium)
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            FilterChip(
                                selected = ranked,
                                onClick = { ranked = true },
                                label = { Text("Dereceli (ELO)") }
                            )
                            FilterChip(
                                selected = !ranked,
                                onClick = { ranked = false },
                                label = { Text("Puansız Dostluk") }
                            )
                        }
                        Text("Oyuncu Sayısı", style = MaterialTheme.typography.titleMedium)
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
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
                        Text(
                            text = if (ranked) {
                                "Dereceli maçlarda geri alma ve ipucu kapalıdır. Maç sonucu global ELO ve lig sıralamanızı günceller."
                            } else {
                                "Puansız maçlarda ELO değişmez ve rakip onayıyla hamle geri alma kullanılabilir."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    Button(
                        onClick = { onStartQueue(playerCount, ranked) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("find_opponent_button"),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Icon(Icons.Rounded.Public, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("Rakip Bul", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
fun PrivateRoomScreen(
    userProfile: UserProfile?,
    currentRoom: PrivateRoom?,
    friends: List<FriendRecord>,
    onBack: () -> Unit,
    onCreateRoom: (playerCount: Int, allowUndo: Boolean, turnTimeSec: Int) -> Unit,
    onJoinRoom: (String) -> Unit,
    onToggleReady: (Boolean) -> Unit,
    onUpdateRoomSettings: (playerCount: Int, allowUndo: Boolean, turnTimeSec: Int) -> Unit,
    onInviteFriend: (FriendRecord) -> Unit,
    onStartMatch: () -> Unit,
    onCopyMessage: (String) -> Unit,
    onAuthSuccess: () -> Unit,
    onAuthError: (String) -> Unit
) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current
    var joinCode by remember { mutableStateOf("") }
    var createCount by remember { mutableIntStateOf(2) }
    var createUndo by remember { mutableStateOf(true) }
    var createTimer by remember { mutableIntStateOf(60) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        ScreenHeaderBar(title = "Arkadaşlarla Özel Oda", onBack = onBack)

        if (userProfile == null) {
            SignInRequiredCard(
                title = "Özel Oda İçin Giriş Yapın",
                description = "Oda koduyla arkadaş davet etmek ve gerçek zamanlı lobi oluşturmak için Google hesabınızla giriş yapın.",
                onSuccess = onAuthSuccess,
                onError = onAuthError,
                modifier = Modifier.widthIn(max = 560.dp)
            )
            return@Column
        }

        if (currentRoom != null && currentRoom.status == "waiting") {
            val isHost = currentRoom.hostUid == userProfile.userId
            val myReady = currentRoom.memberReady[userProfile.userId] == true

            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 620.dp),
                shape = RoundedCornerShape(22.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("Oda Kodu", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(
                                text = currentRoom.roomCode,
                                style = MaterialTheme.typography.displaySmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        IconButton(
                            onClick = {
                                val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                cm.setPrimaryClip(ClipData.newPlainText("Quoridor Oda Kodu", currentRoom.roomCode))
                                onCopyMessage("Oda kodu panoya kopyalandı: ${currentRoom.roomCode}")
                            },
                            modifier = Modifier.testTag("copy_room_code_button")
                        ) {
                            Icon(Icons.Rounded.ContentCopy, contentDescription = "Kodu kopyala")
                        }
                    }

                    Text(
                        text = "Katılımcılar (${currentRoom.memberUids.size}/${currentRoom.playerCount}) • Puansız",
                        style = MaterialTheme.typography.titleMedium
                    )

                    currentRoom.memberUids.forEach { uid ->
                        val name = currentRoom.memberNames[uid] ?: "Oyuncu"
                        val ready = currentRoom.memberReady[uid] == true
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = if (uid == currentRoom.hostUid) "$name (Kurucu)" else name,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = if (ready) "Hazır" else "Bekleniyor",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (ready) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    AnimatedVisibility(visible = isHost) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("Oda Ayarları (Kurucu)", style = MaterialTheme.typography.titleSmall)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                FilterChip(
                                    selected = currentRoom.playerCount == 2L,
                                    onClick = { onUpdateRoomSettings(2, currentRoom.allowUndo, currentRoom.turnTimeSec.toInt()) },
                                    label = { Text("2 Oyuncu") }
                                )
                                FilterChip(
                                    selected = currentRoom.playerCount == 4L,
                                    onClick = { onUpdateRoomSettings(4, currentRoom.allowUndo, currentRoom.turnTimeSec.toInt()) },
                                    label = { Text("4 Oyuncu") }
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("Onaylı Geri Alma İzni", style = MaterialTheme.typography.bodyMedium)
                                Switch(
                                    checked = currentRoom.allowUndo,
                                    onCheckedChange = {
                                        onUpdateRoomSettings(currentRoom.playerCount.toInt(), it, currentRoom.turnTimeSec.toInt())
                                    }
                                )
                            }
                        }
                    }

                    if (!isHost) {
                        Button(
                            onClick = { onToggleReady(!myReady) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("room_ready_button")
                        ) {
                            Text(if (myReady) "Hazır Değilim" else "Hazırım")
                        }
                    } else {
                        val readyToStart = currentRoom.memberUids.size == currentRoom.playerCount.toInt()
                        Button(
                            onClick = onStartMatch,
                            enabled = readyToStart,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                                .testTag("start_room_match_button")
                        ) {
                            Text(if (readyToStart) "Maçı Başlat" else "Oyuncular Bekleniyor…")
                        }
                    }

                    if (friends.isNotEmpty()) {
                        Text("Arkadaşlarını Davet Et", style = MaterialTheme.typography.titleSmall)
                        friends.take(6).forEach { friend ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    AvatarBadge(friend.avatarId, size = 32.dp)
                                    Text(friend.username, style = MaterialTheme.typography.bodyMedium)
                                }
                                OutlinedButton(onClick = { onInviteFriend(friend) }) {
                                    Text("Davet Et")
                                }
                            }
                        }
                    }
                }
            }
        } else {
            // Join existing room
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 580.dp),
                shape = RoundedCornerShape(22.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text("Oda Koduyla Katıl", style = MaterialTheme.typography.titleMedium)
                    OutlinedTextField(
                        value = joinCode,
                        onValueChange = { joinCode = it.uppercase().filter { ch -> ch.isLetterOrDigit() }.take(6) },
                        label = { Text("6 haneli oda kodu") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("join_room_code_input")
                    )
                    Button(
                        onClick = { onJoinRoom(joinCode) },
                        enabled = joinCode.length == 6,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("join_room_button")
                    ) {
                        Text("Odaya Katıl")
                    }
                }
            }

            // Create new private room
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 580.dp),
                shape = RoundedCornerShape(22.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text("Yeni Özel Oda Oluştur", style = MaterialTheme.typography.titleMedium)
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        FilterChip(
                            selected = createCount == 2,
                            onClick = { createCount = 2 },
                            label = { Text("2 Oyuncu") }
                        )
                        FilterChip(
                            selected = createCount == 4,
                            onClick = { createCount = 4 },
                            label = { Text("4 Oyuncu") }
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(45 to "45 sn", 60 to "60 sn", 90 to "90 sn").forEach { (sec, label) ->
                            FilterChip(
                                selected = createTimer == sec,
                                onClick = { createTimer = sec },
                                label = { Text(label) }
                            )
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Rakip onaylı geri alma", style = MaterialTheme.typography.bodyMedium)
                        Switch(checked = createUndo, onCheckedChange = { createUndo = it })
                    }
                    Button(
                        onClick = { onCreateRoom(createCount, createUndo, createTimer) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("create_room_button")
                    ) {
                        Icon(Icons.Rounded.Group, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("Oda Oluştur (Puansız)")
                    }
                }
            }
        }
    }
}

@Composable
fun ScreenHeaderBar(
    title: String,
    onBack: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .widthIn(max = 680.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        IconButton(
            onClick = onBack,
            modifier = Modifier.testTag("overlay_back_button")
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                contentDescription = "Geri"
            )
        }
        Text(
            text = title,
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.onBackground,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

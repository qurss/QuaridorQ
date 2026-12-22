package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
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
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.audio.SoundCatalog
import com.example.audio.SoundCue
import com.example.audio.SoundTheme
import com.example.data.UserSettingsEntity
import com.example.game.CosmeticProgress
import com.example.game.CosmeticRarity
import com.example.game.CosmeticsCatalog
import com.example.game.UnlockRequirement
import com.example.ui.components.AvatarBadge
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private enum class CosmeticTab(val labelTr: String) {
    FRAMES("Çerçeveler (20)"),
    AURAS("Auralar (20)"),
    MOVES("Hareketler (14)"),
    WALLS("Duvarlar (14)"),
    TITLES("Ünvanlar (14)"),
    SOUNDS("Sesler (69)")
}

private enum class CosmeticFilter(val labelTr: String) {
    ALL("Tümü"),
    UNLOCKED("Açık"),
    LOCKED("Kilitli")
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CosmeticsScreen(
    settings: UserSettingsEntity,
    progress: CosmeticProgress,
    avatarId: String,
    onBack: () -> Unit,
    onSelectFrame: (String) -> Unit,
    onSelectAura: (String) -> Unit,
    onSelectMoveAnim: (String) -> Unit,
    onSelectWallEffect: (String) -> Unit,
    onSelectTitle: (String) -> Unit,
    onPreviewFrameSound: (String) -> Unit = {},
    onPreviewAuraSound: (String) -> Unit = {},
    onPreviewMoveSound: (String) -> Unit = {},
    onPreviewWallSound: (String) -> Unit = {},
    onPreviewTitleSound: (String) -> Unit = {},
    onSelectSoundTheme: (String) -> Unit = {},
    onPreviewSoundCue: (SoundCue) -> Unit = {}
) {
    BackHandler(onBack = onBack)
    var selectedTab by remember { mutableStateOf(CosmeticTab.FRAMES) }
    var selectedFilter by remember { mutableStateOf(CosmeticFilter.ALL) }
    var previewFrameId by remember(settings.selectedProfileFrameId) { mutableStateOf(settings.selectedProfileFrameId) }
    var previewAuraId by remember(settings.selectedPawnAuraId) { mutableStateOf(settings.selectedPawnAuraId) }
    var previewMoveId by remember(settings.selectedMoveAnimId) { mutableStateOf(settings.selectedMoveAnimId) }
    var previewWallFxId by remember(settings.selectedWallEffectId) { mutableStateOf(settings.selectedWallEffectId) }
    var demoPlayTrigger by remember { mutableIntStateOf(0) }

    val unlockedTotal = CosmeticsCatalog.unlockedCount(progress)
    val allTotal = CosmeticsCatalog.totalCount()

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        contentPadding = PaddingValues(top = 12.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        item {
            ScreenHeaderBar(title = "Aura & Çerçeve Koleksiyonu", onBack = onBack)
        }

        // Live Interactive Showcase Card
        item {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 640.dp),
                shape = RoundedCornerShape(24.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f))
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Canlı Önizleme",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "$unlockedTotal / $allTotal nadir parça açıldı",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = MaterialTheme.colorScheme.primaryContainer
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    Icons.Rounded.AutoAwesome,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = "$unlockedTotal/$allTotal",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            }
                        }
                    }

                    // Player milestone summary pills
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        StatMiniPill("${progress.totalMatches} maç")
                        StatMiniPill("${progress.totalWins} zafer")
                        StatMiniPill("${progress.tournamentCups} kupa")
                        StatMiniPill("${progress.solvedPuzzles} bulmaca")
                        StatMiniPill("Sv. ${progress.level}")
                        StatMiniPill("${progress.bestStreak} seri")
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            AvatarBadge(
                                avatarId = avatarId,
                                size = 78.dp,
                                frameId = previewFrameId,
                                animated = true
                            )
                            Text(
                                text = CosmeticsCatalog.profileFrame(previewFrameId).titleTr,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            MiniCosmeticBoardPreview(
                                auraId = previewAuraId,
                                moveAnimId = previewMoveId,
                                wallEffectId = previewWallFxId,
                                trigger = demoPlayTrigger,
                                onTapDemo = { demoPlayTrigger++ }
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                modifier = Modifier.clickable { demoPlayTrigger++ }
                            ) {
                                Icon(
                                    Icons.Rounded.PlayArrow,
                                    contentDescription = "Efekti dene",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = "Dokun ve dene",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }
                }
            }
        }

        // Category Tabs
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 640.dp)
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                CosmeticTab.entries.forEach { tab ->
                    FilterChip(
                        selected = selectedTab == tab,
                        onClick = { selectedTab = tab },
                        label = { Text(tab.labelTr) },
                        modifier = Modifier.testTag("cosmetic_tab_${tab.name.lowercase()}")
                    )
                }
            }
        }

        // Status Filter Row (hidden on Sounds tab where all sounds are immediately testable)
        if (selectedTab != CosmeticTab.SOUNDS) {
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 640.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    CosmeticFilter.entries.forEach { f ->
                        FilterChip(
                            selected = selectedFilter == f,
                            onClick = { selectedFilter = f },
                            label = { Text(f.labelTr) },
                            modifier = Modifier.testTag("cosmetic_filter_${f.name.lowercase()}")
                        )
                    }
                }
            }
        }

        when (selectedTab) {
            CosmeticTab.FRAMES -> {
                val filtered = CosmeticsCatalog.PROFILE_FRAMES.filter {
                    val ok = CosmeticsCatalog.isFrameUnlocked(it, progress)
                    selectedFilter == CosmeticFilter.ALL || (selectedFilter == CosmeticFilter.UNLOCKED && ok) || (selectedFilter == CosmeticFilter.LOCKED && !ok)
                }
                items(filtered, key = { it.id }) { frame ->
                    val unlocked = CosmeticsCatalog.isFrameUnlocked(frame, progress)
                    val equipped = settings.selectedProfileFrameId == frame.id
                    CosmeticItemCard(
                        title = frame.titleTr,
                        description = frame.descriptionTr,
                        rarity = frame.rarity,
                        requirement = frame.requirement,
                        progress = progress,
                        unlocked = unlocked,
                        equipped = equipped,
                        leading = {
                            AvatarBadge(
                                avatarId = avatarId,
                                size = 48.dp,
                                frameId = frame.id,
                                animated = true
                            )
                        },
                        onClick = {
                            previewFrameId = frame.id
                            if (unlocked) onSelectFrame(frame.id) else onPreviewFrameSound(frame.id)
                        }
                    )
                }
            }
            CosmeticTab.AURAS -> {
                val filtered = CosmeticsCatalog.PAWN_AURAS.filter {
                    val ok = CosmeticsCatalog.isAuraUnlocked(it, progress)
                    selectedFilter == CosmeticFilter.ALL || (selectedFilter == CosmeticFilter.UNLOCKED && ok) || (selectedFilter == CosmeticFilter.LOCKED && !ok)
                }
                items(filtered, key = { it.id }) { aura ->
                    val unlocked = CosmeticsCatalog.isAuraUnlocked(aura, progress)
                    val equipped = settings.selectedPawnAuraId == aura.id
                    CosmeticItemCard(
                        title = aura.titleTr,
                        description = aura.descriptionTr,
                        rarity = aura.rarity,
                        requirement = aura.requirement,
                        progress = progress,
                        unlocked = unlocked,
                        equipped = equipped,
                        leading = {
                            Box(
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(CircleShape)
                                    .background(Color(0xFF3E2719)),
                                contentAlignment = Alignment.Center
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(30.dp)
                                        .clip(CircleShape)
                                        .background(Color(aura.primaryHex).copy(alpha = 0.35f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(16.dp)
                                            .clip(CircleShape)
                                            .background(Color(0xFFFFF4DC))
                                    )
                                }
                            }
                        },
                        onClick = {
                            previewAuraId = aura.id
                            demoPlayTrigger++
                            if (unlocked) onSelectAura(aura.id) else onPreviewAuraSound(aura.id)
                        }
                    )
                }
            }
            CosmeticTab.MOVES -> {
                val filtered = CosmeticsCatalog.MOVE_ANIMATIONS.filter {
                    val ok = CosmeticsCatalog.isMoveAnimUnlocked(it, progress)
                    selectedFilter == CosmeticFilter.ALL || (selectedFilter == CosmeticFilter.UNLOCKED && ok) || (selectedFilter == CosmeticFilter.LOCKED && !ok)
                }
                items(filtered, key = { it.id }) { anim ->
                    val unlocked = CosmeticsCatalog.isMoveAnimUnlocked(anim, progress)
                    val equipped = settings.selectedMoveAnimId == anim.id
                    CosmeticItemCard(
                        title = anim.titleTr,
                        description = anim.descriptionTr,
                        rarity = anim.rarity,
                        requirement = anim.requirement,
                        progress = progress,
                        unlocked = unlocked,
                        equipped = equipped,
                        leading = {
                            Box(
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(Color(anim.accentHex).copy(alpha = 0.18f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    Icons.Rounded.PlayArrow,
                                    contentDescription = null,
                                    tint = Color(anim.accentHex)
                                )
                            }
                        },
                        onClick = {
                            previewMoveId = anim.id
                            demoPlayTrigger++
                            if (unlocked) onSelectMoveAnim(anim.id) else onPreviewMoveSound(anim.id)
                        }
                    )
                }
            }
            CosmeticTab.WALLS -> {
                val filtered = CosmeticsCatalog.WALL_EFFECTS.filter {
                    val ok = CosmeticsCatalog.isWallEffectUnlocked(it, progress)
                    selectedFilter == CosmeticFilter.ALL || (selectedFilter == CosmeticFilter.UNLOCKED && ok) || (selectedFilter == CosmeticFilter.LOCKED && !ok)
                }
                items(filtered, key = { it.id }) { fx ->
                    val unlocked = CosmeticsCatalog.isWallEffectUnlocked(fx, progress)
                    val equipped = settings.selectedWallEffectId == fx.id
                    CosmeticItemCard(
                        title = fx.titleTr,
                        description = fx.descriptionTr,
                        rarity = fx.rarity,
                        requirement = fx.requirement,
                        progress = progress,
                        unlocked = unlocked,
                        equipped = equipped,
                        leading = {
                            Box(
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(Color(0xFF28180E)),
                                contentAlignment = Alignment.Center
                            ) {
                                Box(
                                    modifier = Modifier
                                        .width(32.dp)
                                        .height(8.dp)
                                        .clip(RoundedCornerShape(4.dp))
                                        .background(Color(fx.accentHex))
                                )
                            }
                        },
                        onClick = {
                            previewWallFxId = fx.id
                            demoPlayTrigger++
                            if (unlocked) onSelectWallEffect(fx.id) else onPreviewWallSound(fx.id)
                        }
                    )
                }
            }
            CosmeticTab.TITLES -> {
                val filtered = CosmeticsCatalog.PLAYER_TITLES.filter {
                    val ok = CosmeticsCatalog.isTitleUnlocked(it, progress)
                    selectedFilter == CosmeticFilter.ALL || (selectedFilter == CosmeticFilter.UNLOCKED && ok) || (selectedFilter == CosmeticFilter.LOCKED && !ok)
                }
                items(filtered, key = { it.id }) { titleOpt ->
                    val unlocked = CosmeticsCatalog.isTitleUnlocked(titleOpt, progress)
                    val equipped = settings.selectedTitleId == titleOpt.id
                    CosmeticItemCard(
                        title = titleOpt.titleTr,
                        description = titleOpt.descriptionTr,
                        rarity = titleOpt.rarity,
                        requirement = titleOpt.requirement,
                        progress = progress,
                        unlocked = unlocked,
                        equipped = equipped,
                        leading = {
                            Box(
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(Color(titleOpt.accentHex).copy(alpha = 0.2f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    Icons.Rounded.AutoAwesome,
                                    contentDescription = null,
                                    tint = Color(titleOpt.accentHex)
                                )
                            }
                        },
                        onClick = {
                            if (unlocked) onSelectTitle(titleOpt.id) else onPreviewTitleSound(titleOpt.id)
                        }
                    )
                }
            }
            CosmeticTab.SOUNDS -> {
                // 6 Sound Themes Card
                item(key = "sound_themes_card") {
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
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    Icons.Rounded.GraphicEq,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text = "Ses Temaları (6 Paket)",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Text(
                                text = "Bir paket seçtiğinde tüm oyun hamleleri, butonlar ve bildirimler o tınıyla çalar.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                SoundTheme.entries.forEach { theme ->
                                    val active = settings.soundThemeId == theme.id
                                    FilterChip(
                                        selected = active,
                                        onClick = { onSelectSoundTheme(theme.id) },
                                        label = { Text(theme.labelTr) },
                                        modifier = Modifier.testTag("cosmetic_sound_theme_${theme.id.lowercase()}")
                                    )
                                }
                            }
                            val activeTheme = SoundTheme.fromId(settings.soundThemeId)
                            Text(
                                text = "${activeTheme.labelTr}: ${activeTheme.descriptionTr}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }

                // 20 Aura Signature Sounds
                item(key = "aura_sounds_header") {
                    Text(
                        text = "Aura İmza Sesleri (20 Özel Ses)",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 640.dp)
                            .padding(top = 6.dp)
                    )
                }

                items(CosmeticsCatalog.PAWN_AURAS, key = { "snd_${it.id}" }) { aura ->
                    val snd = SoundCatalog.auraSound(aura.id)
                    val rarityColor = Color(aura.rarity.colorHex)
                    val unlocked = CosmeticsCatalog.isAuraUnlocked(aura, progress)
                    val equipped = settings.selectedPawnAuraId == aura.id
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 640.dp)
                            .clickable {
                                previewAuraId = aura.id
                                demoPlayTrigger++
                                onPreviewAuraSound(aura.id)
                            }
                            .testTag("aura_sound_${aura.id}"),
                        shape = RoundedCornerShape(18.dp),
                        color = if (equipped) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f) else MaterialTheme.colorScheme.surface,
                        border = BorderStroke(
                            if (equipped) 1.8.dp else 1.dp,
                            if (equipped) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                        )
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(CircleShape)
                                    .background(Color(aura.primaryHex).copy(alpha = 0.25f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    Icons.Rounded.VolumeUp,
                                    contentDescription = "${aura.titleTr} sesini dinle",
                                    tint = Color(aura.primaryHex),
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = aura.titleTr,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = aura.rarity.labelTr,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = rarityColor,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                                Text(
                                    text = snd.soundLabelTr,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Text(
                                text = if (equipped) "Aktif" else if (unlocked) "Dinle" else "Önizle",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = if (equipped) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                // 49 Categorized Game & UI Sound Effects Gallery
                SoundCatalog.GALLERY_CATEGORIES.forEach { category ->
                    val cues = SoundCatalog.CUES_BY_CATEGORY[category].orEmpty()
                    item(key = "cue_cat_$category") {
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
                                Text(
                                    text = "$category (${cues.size})",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    cues.forEach { cue ->
                                        Surface(
                                            shape = RoundedCornerShape(12.dp),
                                            color = MaterialTheme.colorScheme.surfaceVariant,
                                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                            modifier = Modifier
                                                .clickable { onPreviewSoundCue(cue) }
                                                .testTag("sound_cue_${cue.name.lowercase()}")
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                                            ) {
                                                Icon(
                                                    Icons.Rounded.PlayArrow,
                                                    contentDescription = cue.labelTr,
                                                    tint = MaterialTheme.colorScheme.primary,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                                Text(
                                                    text = cue.labelTr,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    fontWeight = FontWeight.Medium
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StatMiniPill(label: String) {
    Surface(
        shape = RoundedCornerShape(50),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            fontWeight = FontWeight.Medium,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CosmeticItemCard(
    title: String,
    description: String,
    rarity: CosmeticRarity,
    requirement: UnlockRequirement,
    progress: CosmeticProgress,
    unlocked: Boolean,
    equipped: Boolean,
    leading: @Composable () -> Unit,
    onClick: () -> Unit
) {
    val rarityColor = Color(rarity.colorHex)
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .widthIn(max = 640.dp)
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(20.dp),
        color = if (equipped) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f) else MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            width = if (equipped) 2.dp else 1.dp,
            color = when {
                equipped -> MaterialTheme.colorScheme.primary
                !unlocked && rarity.ordinal >= CosmeticRarity.EFSANEVI.ordinal -> rarityColor.copy(alpha = 0.45f)
                else -> MaterialTheme.colorScheme.outlineVariant
            }
        )
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                leading()
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = title,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = rarityColor.copy(alpha = 0.18f),
                            border = BorderStroke(1.dp, rarityColor.copy(alpha = 0.55f))
                        ) {
                            Text(
                                text = rarity.labelTr,
                                style = MaterialTheme.typography.labelSmall,
                                color = rarityColor,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                            )
                        }
                    }
                    Text(
                        text = description,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (equipped) {
                    Icon(
                        Icons.Rounded.CheckCircle,
                        contentDescription = "Seçili",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(24.dp)
                    )
                } else if (!unlocked) {
                    Icon(
                        Icons.Rounded.Lock,
                        contentDescription = "Kilitli",
                        tint = rarityColor.copy(alpha = 0.85f),
                        modifier = Modifier.size(20.dp)
                    )
                } else {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = MaterialTheme.colorScheme.surfaceVariant
                    ) {
                        Text(
                            text = "Seç",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                        )
                    }
                }
            }

            if (!unlocked && !requirement.isFree) {
                val badges = requirement.summaryBadges(progress)
                val pct = requirement.overallProgress(progress)
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        LinearProgressIndicator(
                            progress = { pct },
                            modifier = Modifier
                                .weight(1f)
                                .height(6.dp)
                                .clip(RoundedCornerShape(50)),
                            color = rarityColor,
                            trackColor = MaterialTheme.colorScheme.surfaceVariant
                        )
                        Text(
                            text = "%${(pct * 100).toInt()}",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = rarityColor
                        )
                    }
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        badges.forEach { (label, done) ->
                            val bg = if (done) Color(0xFF1A4B3C) else MaterialTheme.colorScheme.surfaceVariant
                            val fg = if (done) Color(0xFF66F2C2) else MaterialTheme.colorScheme.onSurfaceVariant
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = bg
                            ) {
                                Text(
                                    text = if (done) "✓ $label" else label,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = fg,
                                    fontWeight = if (done) FontWeight.Bold else FontWeight.Normal,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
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
private fun MiniCosmeticBoardPreview(
    auraId: String,
    moveAnimId: String,
    wallEffectId: String,
    trigger: Int,
    onTapDemo: () -> Unit
) {
    val transition = rememberInfiniteTransition(label = "mini_cosmetic_loop")
    val orbit by transition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(3800, easing = LinearEasing), RepeatMode.Restart),
        label = "mini_orbit"
    )
    val pulse by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(950, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "mini_pulse"
    )
    val slideProg = remember { Animatable(1f) }
    var directionRight by remember { mutableStateOf(true) }

    LaunchedEffect(trigger) {
        if (trigger > 0) {
            directionRight = !directionRight
            slideProg.snapTo(0f)
            slideProg.animateTo(1f, tween(520, easing = FastOutSlowInEasing))
        }
    }

    val aura = CosmeticsCatalog.pawnAura(auraId)
    val moveFx = CosmeticsCatalog.moveAnim(moveAnimId)
    val wallFx = CosmeticsCatalog.wallEffect(wallEffectId)

    Box(
        modifier = Modifier
            .width(142.dp)
            .height(78.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(Color(0xFF28180E))
            .clickable(onClick = onTapDemo)
            .padding(6.dp)
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val tileW = (size.width - 10f) / 2f
            val tileH = size.height - 16f
            drawRoundRect(Color(0xFF5E422E), Offset(0f, 8f), Size(tileW, tileH), CornerRadius(8f, 8f))
            drawRoundRect(Color(0xFF4F3726), Offset(tileW + 10f, 8f), Size(tileW, tileH), CornerRadius(8f, 8f))

            drawRoundRect(
                Color(wallFx.accentHex),
                Offset(tileW * 0.3f, size.height - 7f),
                Size(size.width - tileW * 0.6f, 6f),
                CornerRadius(4f, 4f)
            )

            val p = slideProg.value
            val startX = if (directionRight) tileW * 0.5f else tileW + 10f + tileW * 0.5f
            val endX = if (directionRight) tileW + 10f + tileW * 0.5f else tileW * 0.5f
            val cx = startX + (endX - startX) * p
            val cy = size.height * 0.45f
            val radius = (tileH * 0.30f) * if (moveAnimId == "anim_bounce" && p < 1f) (1f + sin(p * PI).toFloat() * 0.25f) else 1f

            if (p < 1f && moveAnimId != "anim_classic") {
                val fxC = Color(moveFx.accentHex)
                when (moveAnimId) {
                    "anim_trail", "anim_shadow_step", "anim_golden_tail", "anim_frost_slide" -> {
                        val cnt = if (moveAnimId == "anim_golden_tail") 5 else 3
                        for (i in 0..cnt) {
                            val fx = startX + (cx - startX) * (i / cnt.toFloat())
                            drawCircle(fxC.copy(alpha = (1f - p) * 0.7f), radius * 0.4f, Offset(fx, cy))
                        }
                    }
                    "anim_ripple", "anim_double_echo", "anim_prism_wave", "anim_emerald_flash", "anim_cosmic_blink" -> {
                        drawCircle(fxC.copy(alpha = 1f - p), radius * (1f + p * 0.85f), Offset(endX, cy), style = Stroke(3f))
                        if (moveAnimId != "anim_ripple" && moveAnimId != "anim_emerald_flash") {
                            drawCircle(Color(0xFFFFD166).copy(alpha = 1f - p), radius * (0.6f + p * 1.1f), Offset(endX, cy), style = Stroke(2f))
                        }
                    }
                    "anim_spark", "anim_meteor", "anim_starburst" -> {
                        val cnt = if (moveAnimId == "anim_meteor" || moveAnimId == "anim_starburst") 10 else 6
                        for (i in 0 until cnt) {
                            val ang = (2.0 * PI * i) / cnt
                            val d = radius * 1.45f * p
                            drawCircle(fxC.copy(alpha = 1f - p), 4f, Offset(endX + (cos(ang) * d).toFloat(), cy + (sin(ang) * d).toFloat()))
                        }
                    }
                }
            }

            val center = Offset(cx, cy)
            val a1 = Color(aura.primaryHex)
            val a2 = Color(aura.secondaryHex)
            if (auraId != "aura_none") {
                drawCircle(a1.copy(alpha = 0.26f + pulse * 0.16f), radius * 1.38f, center)
                when (auraId) {
                    "aura_emerald_wind", "aura_amber_spark", "aura_amethyst_vortex", "aura_gold_leaf",
                    "aura_ocean_tide", "aura_star_orbit", "aura_storm_circle", "aura_crown_prism",
                    "aura_cosmic_galaxy", "aura_nebula_crown" -> {
                        val count = when (auraId) {
                            "aura_star_orbit", "aura_gold_leaf" -> 3
                            "aura_amethyst_vortex" -> 5
                            "aura_storm_circle", "aura_cosmic_galaxy", "aura_nebula_crown", "aura_ocean_tide" -> 6
                            else -> 4
                        }
                        if (auraId in setOf("aura_crown_prism", "aura_cosmic_galaxy", "aura_nebula_crown")) {
                            rotate(orbit, center) {
                                drawCircle(
                                    brush = Brush.sweepGradient(listOf(a1, a2, Color(0xFFFFD166), a1), center),
                                    radius = radius * 1.24f,
                                    center = center,
                                    style = Stroke(2.8f)
                                )
                            }
                        }
                        for (i in 0 until count) {
                            val rad = Math.toRadians((orbit + i * (360f / count)).toDouble())
                            drawCircle(
                                if (i % 2 == 0) a1 else a2,
                                4.0f,
                                Offset(center.x + (cos(rad) * radius * 1.32f).toFloat(), center.y + (sin(rad) * radius * 1.32f).toFloat())
                            )
                        }
                    }
                    "aura_frost" -> {
                        rotate(orbit * 0.5f, center) {
                            drawRoundRect(a1, Offset(center.x - radius * 1.15f, center.y - radius * 1.15f), Size(radius * 2.3f, radius * 2.3f), CornerRadius(6f, 6f), style = Stroke(2.2f))
                        }
                    }
                    "aura_fire_ring", "aura_blood_moon", "aura_phoenix", "aura_plasma_ring", "aura_eternal_sun" -> {
                        drawCircle(a2, radius * 1.25f, center, style = Stroke(2.5f))
                    }
                    "aura_silver_mist", "aura_earth_dust" -> {
                        drawCircle(a2.copy(alpha = 0.55f), radius * (1.35f - pulse * 0.1f), center, style = Stroke(2f))
                    }
                }
            }

            drawCircle(Color(0xFFFFF4DC), radius, center)
            drawCircle(Color(0xFF3A2416), radius, center, style = Stroke(2f))
            drawCircle(Color(0xFFFFFFFF).copy(alpha = 0.45f), radius * 0.42f, Offset(center.x - radius * 0.2f, center.y - radius * 0.2f))
        }
    }
}

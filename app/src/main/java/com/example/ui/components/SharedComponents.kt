package com.example.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Casino
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Diamond
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import com.example.auth.launchGoogleSignIn
import com.example.game.CosmeticsCatalog
import com.example.game.LeagueTier
import com.example.ui.theme.CustomizationCatalog

@Composable
fun AvatarBadge(
    avatarId: String,
    size: Dp = 44.dp,
    frameId: String = "frame_classic",
    animated: Boolean = true,
    modifier: Modifier = Modifier
) {
    val option = CustomizationCatalog.avatar(avatarId)
    val frame = CosmeticsCatalog.profileFrame(frameId)
    val icon: ImageVector = when (option.id) {
        "avatar_brass_crown" -> Icons.Rounded.EmojiEvents
        "avatar_emerald_wall" -> Icons.Rounded.Security
        "avatar_burgundy_tower" -> Icons.Rounded.AutoAwesome
        "avatar_navy_compass" -> Icons.Rounded.Explore
        "avatar_ebony_king" -> Icons.Rounded.Star
        "avatar_sapphire_shield" -> Icons.Rounded.Shield
        "avatar_amethyst_star" -> Icons.Rounded.WorkspacePremium
        "avatar_golden_flame" -> Icons.Rounded.LocalFireDepartment
        "avatar_emerald_bolt" -> Icons.Rounded.Bolt
        "avatar_ruby_diamond" -> Icons.Rounded.Diamond
        "avatar_night_moon" -> Icons.Rounded.DarkMode
        else -> Icons.Rounded.Casino
    }

    val shouldAnimate = animated && frame.animated
    val angle = if (shouldAnimate) {
        val transition = rememberInfiniteTransition(label = "avatar_frame_$frameId")
        transition.animateFloat(
            initialValue = 0f,
            targetValue = 360f,
            animationSpec = infiniteRepeatable(
                animation = tween(if (frame.id in setOf("frame_prism", "frame_eternal", "frame_supernova")) 3000 else 4800, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "frame_angle"
        ).value
    } else 0f

    val ringPad = (size * 0.11f).coerceAtLeast(3.dp)
    Box(
        modifier = modifier.size(size),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.matchParentSize()) {
            val strokeW = (ringPad.toPx() * 0.78f).coerceAtLeast(2.2f)
            val radius = (this.size.minDimension - strokeW) / 2f
            val c1 = Color(frame.primaryHex)
            val c2 = Color(frame.secondaryHex)
            val isPrism = frame.id in setOf("frame_prism", "frame_eternal", "frame_supernova")
            val isDoubleRing = frame.id in setOf(
                "frame_gold", "frame_ruby", "frame_emerald_dragon", "frame_royal_velvet",
                "frame_lava", "frame_nightstar", "frame_amethyst", "frame_eternal",
                "frame_crimson_sun", "frame_supernova"
            )
            if (isPrism) {
                rotate(degrees = angle) {
                    val palette = if (frame.id == "frame_eternal") {
                        listOf(
                            Color(0xFFFF5D6C),
                            Color(0xFFFFD166),
                            Color(0xFFFFF4DC),
                            Color(0xFFB07CE8),
                            Color(0xFF4CE0D2),
                            Color(0xFFFF5D6C)
                        )
                    } else {
                        listOf(
                            Color(0xFFFFD166),
                            Color(0xFF4CE0D2),
                            Color(0xFFFF6B7A),
                            Color(0xFF5CA8E6),
                            Color(0xFFFFD166)
                        )
                    }
                    drawCircle(
                        brush = Brush.sweepGradient(colors = palette),
                        radius = radius,
                        style = Stroke(width = strokeW * 1.18f)
                    )
                }
                if (frame.id == "frame_eternal") {
                    drawCircle(
                        color = Color(0xFFFFE680).copy(alpha = 0.55f),
                        radius = radius + strokeW * 0.42f,
                        style = Stroke(width = 1.9f)
                    )
                }
            } else if (shouldAnimate) {
                rotate(degrees = angle) {
                    drawCircle(
                        brush = Brush.sweepGradient(
                            colors = listOf(c1, c2, Color.White.copy(alpha = 0.85f), c1)
                        ),
                        radius = radius,
                        style = Stroke(width = strokeW)
                    )
                }
                if (isDoubleRing) {
                    drawCircle(
                        color = c1.copy(alpha = 0.42f),
                        radius = radius + strokeW * 0.45f,
                        style = Stroke(width = 1.7f)
                    )
                }
            } else {
                drawCircle(
                    brush = Brush.linearGradient(listOf(c1, c2), start = Offset.Zero, end = Offset(this.size.width, this.size.height)),
                    radius = radius,
                    style = Stroke(width = strokeW)
                )
            }
        }

        Box(
            modifier = Modifier
                .size(size - ringPad * 2)
                .clip(CircleShape)
                .background(Color(option.bgHex)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = option.titleTr,
                tint = Color(option.fgHex),
                modifier = Modifier.size((size - ringPad * 2) * 0.58f)
            )
        }
    }
}

@Composable
fun LeagueBadgePill(
    elo: Int,
    modifier: Modifier = Modifier
) {
    val tier = LeagueTier.fromElo(elo)
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(50),
        color = Color(tier.colorHex).copy(alpha = 0.16f),
        border = BorderStroke(1.dp, Color(tier.colorHex).copy(alpha = 0.45f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.EmojiEvents,
                contentDescription = tier.titleTr,
                tint = Color(tier.colorHex),
                modifier = Modifier.size(14.dp)
            )
            Text(
                text = "${tier.titleTr} • $elo",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurface,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun GoogleSignInButton(
    label: String = "Google ile Giriş Yap",
    onSuccess: () -> Unit,
    onError: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember { com.example.auth.safeCreateCredentialManager(context) }
    var isLoading by remember { mutableStateOf(false) }

    Button(
        onClick = {
            isLoading = true
            launchGoogleSignIn(
                context = context,
                credentialManager = credentialManager,
                scope = scope,
                onSuccess = {
                    isLoading = false
                    onSuccess()
                },
                onError = { msg ->
                    isLoading = false
                    onError(msg)
                },
                onCancelled = {
                    isLoading = false
                }
            )
        },
        enabled = !isLoading,
        modifier = modifier
            .height(50.dp)
            .testTag("google_sign_in_button"),
        shape = RoundedCornerShape(14.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary
        )
    ) {
        if (isLoading) {
            CircularProgressIndicator(
                modifier = Modifier.size(20.dp),
                color = MaterialTheme.colorScheme.onPrimary,
                strokeWidth = 2.dp
            )
            Spacer(Modifier.width(10.dp))
            Text("Giriş yapılıyor…")
        } else {
            Icon(
                imageVector = Icons.Rounded.AccountCircle,
                contentDescription = null,
                modifier = Modifier.size(20.dp)
            )
            Spacer(Modifier.width(8.dp))
            Text(label, fontWeight = FontWeight.SemiBold)
        }
    }
}

@Composable
fun SignInRequiredCard(
    title: String,
    description: String,
    onSuccess: () -> Unit,
    onError: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 2.dp,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier.padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.AccountCircle,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.size(32.dp)
                )
            }
            Text(
                text = title,
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = description,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(4.dp))
            GoogleSignInButton(
                onSuccess = onSuccess,
                onError = onError,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

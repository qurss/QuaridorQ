package com.example.ui.screens

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.UserProfile
import com.example.ui.components.GoogleSignInButton
import kotlin.math.sin
import kotlin.random.Random

@Composable
fun EntryLoginScreen(
    userProfile: UserProfile?,
    lowPerformanceMode: Boolean,
    authErrorMessage: String? = null,
    snackbarHostState: SnackbarHostState? = null,
    onDismissError: () -> Unit = {},
    onContinueSignedIn: () -> Unit,
    onPlayAsGuest: () -> Unit,
    onAuthSuccess: () -> Unit,
    onAuthError: (String) -> Unit
) {
    Box(modifier = Modifier.fillMaxSize()) {
        // Dramatic Dark Walnut & Gold Tabletop Key Art
        Image(
            painter = painterResource(id = R.drawable.img_quoridor_splash),
            contentDescription = "Quoridor koyu ceviz ve altın duvarlı oyun tahtası",
            modifier = Modifier.fillMaxSize(),
            contentScale = ContentScale.Crop
        )

        // Contrast scrim ensuring crisp title and button readability
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0.0f to Color(0xD90E0A07),
                        0.32f to Color(0x66120D09),
                        0.62f to Color(0x88120D09),
                        1.0f to Color(0xF5120D09)
                    )
                )
        )

        // Subtle floating gold dust motes
        if (!lowPerformanceMode) {
            FloatingGoldParticles(modifier = Modifier.fillMaxSize())
        }

        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = maxHeight)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 24.dp, vertical = 24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceBetween
            ) {
            // Top Game Brand Identity
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.padding(top = 18.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = Color(0x40FFD166),
                    border = BorderStroke(1.dp, Color(0x99FFD166))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AutoAwesome,
                            contentDescription = null,
                            tint = Color(0xFFFFD166),
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = "9×9 STRATEJİ & LABİRENT",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color(0xFFFFEAB0),
                            letterSpacing = 1.4.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                Text(
                    text = "QUORIDOR",
                    style = MaterialTheme.typography.displayLarge.copy(
                        fontSize = 46.sp,
                        letterSpacing = 3.sp,
                        fontWeight = FontWeight.Bold
                    ),
                    color = Color(0xFFFFF4DC),
                    textAlign = TextAlign.Center
                )

                Text(
                    text = "Yolunu kısalt. Altın duvarla rakibini durdur.",
                    style = MaterialTheme.typography.bodyLarge,
                    color = Color(0xFFE6D5BB),
                    textAlign = TextAlign.Center
                )
            }

            // Bottom Login / Guest Actions Card
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 420.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(26.dp),
                    color = Color(0xCC211913),
                    border = BorderStroke(1.dp, Color(0x66FFD166))
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        if (userProfile != null) {
                            Text(
                                text = "Tekrar hoş geldin, ${userProfile.username}",
                                style = MaterialTheme.typography.titleMedium,
                                color = Color(0xFFFFF4DC),
                                textAlign = TextAlign.Center
                            )
                            Button(
                                onClick = onContinueSignedIn,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(54.dp)
                                    .testTag("entry_continue_button"),
                                shape = RoundedCornerShape(16.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = Color(0xFFF0B449),
                                    contentColor = Color(0xFF1E120A)
                                )
                            ) {
                                Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(22.dp))
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = "Oyuna Başla",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        } else {
                            if (!authErrorMessage.isNullOrBlank()) {
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = Color(0x559E2A2B),
                                    border = BorderStroke(1.dp, Color(0xAAFF7A7A)),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.padding(start = 12.dp, end = 4.dp, top = 6.dp, bottom = 6.dp),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.ErrorOutline,
                                            contentDescription = null,
                                            tint = Color(0xFFFFB4B4),
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Text(
                                            text = authErrorMessage,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = Color(0xFFFFE5E5),
                                            modifier = Modifier.weight(1f)
                                        )
                                        IconButton(
                                            onClick = onDismissError,
                                            modifier = Modifier.testTag("entry_dismiss_error_button")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Close,
                                                contentDescription = "Hatayı kapat",
                                                tint = Color(0xFFFFB4B4),
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }
                                }
                            }

                            GoogleSignInButton(
                                label = "Google ile Giriş Yap",
                                onSuccess = onAuthSuccess,
                                onError = onAuthError,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(54.dp)
                                    .testTag("entry_google_signin_button")
                            )

                            OutlinedButton(
                                onClick = onPlayAsGuest,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(52.dp)
                                    .testTag("entry_guest_button"),
                                shape = RoundedCornerShape(16.dp),
                                border = BorderStroke(1.2.dp, Color(0x99FFD166)),
                                colors = ButtonDefaults.outlinedButtonColors(
                                    contentColor = Color(0xFFFFF4DC)
                                )
                            ) {
                                Icon(Icons.Rounded.SportsEsports, contentDescription = null, modifier = Modifier.size(20.dp))
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = "Misafir Olarak Oyna",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }

                            Text(
                                text = "Çevrimiçi maçlar, ELO ve arkadaş davetleri için Google hesabı gerekir. Yapay zekâ, bulmaca ve turnuva kupası misafir modunda açıktır.",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color(0xFFCBBBA4),
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            }
        }
        }

        if (snackbarHostState != null) {
            SnackbarHost(
                hostState = snackbarHostState,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .windowInsetsPadding(WindowInsets.safeDrawing)
                    .padding(horizontal = 16.dp, vertical = 12.dp)
            )
        }
    }
}

private data class GoldMote(
    val x: Float,
    val y: Float,
    val speed: Float,
    val radius: Float,
    val phase: Float
)

@Composable
private fun FloatingGoldParticles(modifier: Modifier = Modifier) {
    val motes = remember {
        val rng = Random(99)
        List(22) {
            GoldMote(
                x = rng.nextFloat(),
                y = rng.nextFloat(),
                speed = 0.04f + rng.nextFloat() * 0.08f,
                radius = 1.6f + rng.nextFloat() * 2.8f,
                phase = rng.nextFloat() * 6.28f
            )
        }
    }
    val transition = rememberInfiniteTransition(label = "splash_gold")
    val t by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(12000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "splash_t"
    )
    Canvas(modifier = modifier) {
        motes.forEach { m ->
            val py = ((m.y - t * m.speed) % 1f + 1f) % 1f
            val px = m.x + sin(t * 6.28f + m.phase) * 0.015f
            val alpha = 0.25f + (sin(t * 12.56f + m.phase) * 0.5f + 0.5f) * 0.45f
            drawCircle(
                color = Color(0xFFFFD166).copy(alpha = alpha),
                radius = m.radius.dp.toPx(),
                center = Offset(px * size.width, py * size.height)
            )
        }
    }
}

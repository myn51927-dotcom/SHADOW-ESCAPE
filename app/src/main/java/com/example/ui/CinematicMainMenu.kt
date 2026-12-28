package com.example.ui

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.filled.Diamond
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.MonetizationOn
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.AchievementCatalog
import com.example.game.GameHudSnapshot
import com.example.ui.theme.AshGrey
import com.example.ui.theme.BrightGold
import com.example.ui.theme.CinzelFontFamily
import com.example.ui.theme.CrimsonScarf
import com.example.ui.theme.DawnGold
import com.example.ui.theme.MistCyan
import com.example.ui.theme.MoonWhite
import com.example.ui.theme.SoftEmber
import com.example.ui.theme.VazirmatnFontFamily
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private data class MenuEmber(val x: Float, val y: Float, val speed: Float, val size: Float, val phase: Float)
private data class MenuLeaf(val x: Float, val y: Float, val speedY: Float, val speedX: Float, val size: Float, val phase: Float)

@Composable
fun CinematicMainMenu(
    strings: LocalizedStrings,
    hud: GameHudSnapshot,
    unlockedAchievementCount: Int,
    onStartOrContinue: () -> Unit,
    onNewGame: () -> Unit,
    onStageSelect: () -> Unit,
    onSettings: () -> Unit,
    onAchievements: () -> Unit,
    onExit: () -> Unit
) {
    val transition = rememberInfiniteTransition(label = "menu_atmosphere")
    val animTime by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 16000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "anim_time"
    )
    val glowPulse by transition.animateFloat(
        initialValue = 0.45f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2400, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "glow_pulse"
    )
    val kenBurnsScale by transition.animateFloat(
        initialValue = 1.02f,
        targetValue = 1.08f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 18000, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "ken_burns"
    )

    val embers = remember {
        List(34) { i ->
            MenuEmber(
                x = ((i * 73 + 17) % 100) / 100f,
                y = ((i * 41 + 29) % 100) / 100f,
                speed = 0.28f + (i % 5) * 0.08f,
                size = 2.0f + (i % 4) * 1.15f,
                phase = i * 0.9f
            )
        }
    }
    val leaves = remember {
        List(16) { i ->
            MenuLeaf(
                x = ((i * 61 + 11) % 100) / 100f,
                y = ((i * 53 + 7) % 100) / 100f,
                speedY = 0.16f + (i % 4) * 0.045f,
                speedX = -0.07f - (i % 3) * 0.03f,
                size = 6.5f + (i % 4) * 2.2f,
                phase = i * 1.3f
            )
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        // Layer 1: Dark Fantasy Japanese Castle + Giant Moon + Forest + Ninja Silhouette
        Image(
            painter = painterResource(id = R.drawable.menu_castle_backdrop_1798496297544),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxSize()
                .scale(kenBurnsScale)
        )

        // Layer 2: Live animated fog, glowing moon halo, rising red embers, falling leaves
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val tau = (2.0 * PI).toFloat()

            // Subtle moon pulse halo enhancing the giant moon behind the castle
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color(0x38D8E4FF).copy(alpha = 0.14f + glowPulse * 0.08f),
                        Color.Transparent
                    ),
                    center = Offset(w * 0.45f, h * 0.27f),
                    radius = h * 0.42f
                ),
                radius = h * 0.42f,
                center = Offset(w * 0.45f, h * 0.27f)
            )

            // Animated rolling mist bands
            for (m in 0..3) {
                val drift = ((animTime + m * 0.25f) % 1f) * (w + w * 0.5f) - w * 0.25f
                val my = h * (0.58f + (m % 2) * 0.16f)
                drawOval(
                    color = Color(0x28627494),
                    topLeft = Offset(drift - 180f, my - h * 0.08f),
                    size = Size(w * 0.48f, h * 0.22f)
                )
            }

            // Floating red ember particles rising organically
            for (e in embers) {
                val ey = ((1f + e.y - animTime * e.speed * 2.2f) % 1f) * h
                val ex = (e.x * w + sin(animTime * tau * 2f + e.phase) * 28f + w) % w
                val flicker = 0.5f + 0.5f * sin(animTime * tau * 6f + e.phase)
                drawCircle(
                    color = Color(0xFFDF3242).copy(alpha = 0.28f * flicker),
                    radius = e.size * 2.6f,
                    center = Offset(ex, ey)
                )
                drawCircle(
                    color = Color(0xFFFF7A66).copy(alpha = 0.78f * flicker),
                    radius = e.size,
                    center = Offset(ex, ey)
                )
            }

            // Falling crimson-dark leaves drifting across the sky & castle
            val leafPath = Path()
            for (lf in leaves) {
                val ly = ((lf.y + animTime * lf.speedY * 3.0f) % 1f) * h
                val lx = ((lf.x + animTime * lf.speedX * 2.4f + sin(animTime * tau * 3f + lf.phase) * 0.03f) % 1f + 1f) % 1f * w
                val angle = (animTime * 720f + lf.phase * 57f) % 360f
                rotate(degrees = angle, pivot = Offset(lx, ly)) {
                    leafPath.reset()
                    leafPath.moveTo(lx, ly - lf.size)
                    leafPath.quadraticTo(lx + lf.size * 0.8f, ly, lx, ly + lf.size)
                    leafPath.quadraticTo(lx - lf.size * 0.8f, ly, lx, ly - lf.size)
                    leafPath.close()
                    drawPath(leafPath, color = Color(0xCC9C2230))
                }
            }
        }

        // Layer 3: Subtle cinematic gradient scrim so Persian typography & metallic buttons pop crisply
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.horizontalGradient(
                        0f to Color(0xCC04060B),
                        0.45f to Color(0x8805070D),
                        0.75f to Color(0x2805070D),
                        1f to Color(0x4405070D)
                    )
                )
        )

        // Layer 4: Menu Content in proper RTL Persian layout (or LTR if switched to English)
        val layoutDir = if (strings.isRtl) LayoutDirection.Rtl else LayoutDirection.Ltr
        CompositionLocalProvider(LocalLayoutDirection provides layoutDir) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .safeDrawingPadding()
                    .padding(horizontal = 30.dp, vertical = 16.dp)
            ) {
                // Best stats chip in corner
                if (hud.bestCoins > 0 || hud.bestRelics > 0 || hud.gameCompleted) {
                    Row(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .clip(RoundedCornerShape(22.dp))
                            .background(Color(0xB80A0F18))
                            .border(1.dp, DawnGold.copy(alpha = 0.45f), RoundedCornerShape(22.dp))
                            .padding(horizontal = 14.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            Icon(Icons.Default.MonetizationOn, null, tint = DawnGold, modifier = Modifier.size(15.dp))
                            Text(strings.formatNumber(hud.bestCoins), color = MoonWhite, fontFamily = VazirmatnFontFamily, fontSize = 12.sp)
                        }
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            Icon(Icons.Default.Diamond, null, tint = MistCyan, modifier = Modifier.size(15.dp))
                            Text("${strings.formatNumber(hud.bestRelics)}/${strings.formatNumber(3)}", color = MoonWhite, fontFamily = VazirmatnFontFamily, fontSize = 12.sp)
                        }
                    }
                }

                // Title & Metallic Buttons column anchored visually on the open castle side
                Column(
                    modifier = Modifier
                        .align(Alignment.CenterStart)
                        .widthIn(min = 250.dp, max = 330.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    // Only SHADOW ESCAPE remains in English as requested
                    Text(
                        text = strings.titleEnglish,
                        fontFamily = CinzelFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 31.sp,
                        letterSpacing = 3.5.sp,
                        color = MoonWhite,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = strings.titleSubtitle,
                        fontFamily = VazirmatnFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 18.sp,
                        color = DawnGold,
                        textAlign = TextAlign.Center
                    )
                    Box(
                        modifier = Modifier
                            .width(150.dp)
                            .height(1.5.dp)
                            .background(
                                Brush.horizontalGradient(
                                    listOf(Color.Transparent, CrimsonScarf, DawnGold, Color.Transparent)
                                )
                            )
                    )
                    Spacer(modifier = Modifier.height(6.dp))

                    // 1. شروع بازی / ادامه بازی (Hero glowing metallic button)
                    MetallicMenuButton(
                        text = if (hud.hasSave) strings.btnContinue else strings.btnStart,
                        icon = Icons.Default.PlayArrow,
                        isPrimary = true,
                        glowAlpha = glowPulse,
                        onClick = onStartOrContinue,
                        modifier = Modifier.testTag("menu_start_button")
                    )

                    if (hud.hasSave) {
                        MetallicMenuButton(
                            text = strings.btnNewGame,
                            icon = Icons.Default.PlayArrow,
                            isPrimary = false,
                            glowAlpha = glowPulse * 0.6f,
                            heightDp = 38,
                            onClick = onNewGame,
                            modifier = Modifier.testTag("menu_new_game_button")
                        )
                    }

                    // 2. انتخاب مرحله
                    MetallicMenuButton(
                        text = strings.btnStageSelect,
                        icon = Icons.Default.Map,
                        isPrimary = false,
                        glowAlpha = glowPulse * 0.6f,
                        onClick = onStageSelect,
                        modifier = Modifier.testTag("menu_stages_button")
                    )

                    // 3. تنظیمات
                    MetallicMenuButton(
                        text = strings.btnSettings,
                        icon = Icons.Default.Settings,
                        isPrimary = false,
                        glowAlpha = glowPulse * 0.6f,
                        onClick = onSettings,
                        modifier = Modifier.testTag("menu_settings_button")
                    )

                    // 4. دستاوردها
                    MetallicMenuButton(
                        text = "${strings.btnAchievements}  (${strings.formatNumber(unlockedAchievementCount)}/${strings.formatNumber(AchievementCatalog.all.size)})",
                        icon = Icons.Default.EmojiEvents,
                        isPrimary = false,
                        glowAlpha = glowPulse * 0.7f,
                        onClick = onAchievements,
                        modifier = Modifier.testTag("menu_achievements_button")
                    )

                    // 5. خروج
                    MetallicMenuButton(
                        text = strings.btnExit,
                        icon = Icons.AutoMirrored.Filled.ExitToApp,
                        isPrimary = false,
                        isDanger = true,
                        glowAlpha = glowPulse * 0.55f,
                        heightDp = 40,
                        onClick = onExit,
                        modifier = Modifier.testTag("menu_exit_button")
                    )
                }

                // Required Persian developer credit: ساخته شده توسط معین
                Text(
                    text = strings.developerCredit,
                    fontFamily = VazirmatnFontFamily,
                    fontWeight = FontWeight.Medium,
                    fontSize = 13.sp,
                    color = BrightGold.copy(alpha = 0.88f),
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .clip(RoundedCornerShape(16.dp))
                        .background(Color(0x8806080E))
                        .padding(horizontal = 16.dp, vertical = 4.dp)
                        .testTag("developer_credit")
                )
            }
        }
    }
}

@Composable
private fun MetallicMenuButton(
    text: String,
    icon: ImageVector,
    isPrimary: Boolean,
    isDanger: Boolean = false,
    glowAlpha: Float,
    heightDp: Int = 44,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale = if (pressed) 0.965f else 1f

    val bgBrush = when {
        isPrimary -> Brush.verticalGradient(
            listOf(Color(0xFF4A3114), Color(0xFF28190A), Color(0xFF1A1006))
        )
        isDanger -> Brush.verticalGradient(
            listOf(Color(0xCC2C1116), Color(0xDD1A0A0D))
        )
        else -> Brush.verticalGradient(
            listOf(Color(0xCC212A39), Color(0xDD111620), Color(0xEE0B0E15))
        )
    }

    val borderBrush = when {
        isPrimary -> Brush.horizontalGradient(
            listOf(
                DawnGold.copy(alpha = 0.55f + glowAlpha * 0.4f),
                BrightGold,
                CrimsonScarf.copy(alpha = 0.85f),
                DawnGold.copy(alpha = 0.55f + glowAlpha * 0.4f)
            )
        )
        isDanger -> Brush.horizontalGradient(
            listOf(SoftEmber.copy(alpha = 0.4f), SoftEmber.copy(alpha = 0.8f), SoftEmber.copy(alpha = 0.4f))
        )
        else -> Brush.horizontalGradient(
            listOf(Color(0xFF495973), MistCyan.copy(alpha = 0.35f + glowAlpha * 0.3f), Color(0xFF495973))
        )
    }

    val textColor = when {
        isPrimary -> BrightGold
        isDanger -> SoftEmber
        else -> MoonWhite
    }

    val shape = RoundedCornerShape(10.dp)
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .scale(scale)
            .fillMaxWidth()
            .height(heightDp.dp)
            .clip(shape)
            .background(bgBrush)
            .border(width = if (isPrimary) 1.8.dp else 1.2.dp, brush = borderBrush, shape = shape)
            .clickable(interactionSource = interactionSource, indication = null, onClick = onClick)
            .padding(horizontal = 16.dp)
    ) {
        // Subtle metallic top specular sheen line
        Box(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth(0.86f)
                .height(1.dp)
                .background(Color.White.copy(alpha = if (isPrimary) 0.32f else 0.16f))
        )
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = textColor,
                modifier = Modifier.size(if (isPrimary) 21.dp else 18.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = text,
                fontFamily = VazirmatnFontFamily,
                fontWeight = if (isPrimary) FontWeight.Bold else FontWeight.SemiBold,
                fontSize = if (isPrimary) 15.sp else 13.5.sp,
                color = textColor,
                maxLines = 1
            )
        }
    }
}

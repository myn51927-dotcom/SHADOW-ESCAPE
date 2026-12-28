package com.example.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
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
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Diamond
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MonetizationOn
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.AchievementCatalog
import com.example.data.AppLanguage
import com.example.data.GameSettings
import com.example.data.GraphicsQuality
import com.example.game.Biome
import com.example.game.GameHudSnapshot
import com.example.ui.theme.AshGrey
import com.example.ui.theme.BrightGold
import com.example.ui.theme.CrimsonScarf
import com.example.ui.theme.DarkInk
import com.example.ui.theme.DawnGold
import com.example.ui.theme.ElevatedSlate
import com.example.ui.theme.MistBorder
import com.example.ui.theme.MistCyan
import com.example.ui.theme.MoonWhite
import com.example.ui.theme.NightSlate
import com.example.ui.theme.SoftEmber
import com.example.ui.theme.StealthTeal
import com.example.ui.theme.VazirmatnFontFamily
import com.example.ui.theme.VoidObsidian

@Composable
fun GameplayHudOverlay(
    strings: LocalizedStrings,
    hud: GameHudSnapshot,
    achievementToast: String?,
    onPause: () -> Unit
) {
    val layoutDir = if (strings.isRtl) LayoutDirection.Rtl else LayoutDirection.Ltr
    CompositionLocalProvider(LocalLayoutDirection provides layoutDir) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .padding(horizontal = 20.dp, vertical = 10.dp)
        ) {
            // Top-start: Metallic Health Bar, Special Energy Bar, Zone & Journey Progress
            Column(
                modifier = Modifier.align(Alignment.TopStart),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Default.Favorite, contentDescription = strings.livesLabel, tint = SoftEmber, modifier = Modifier.size(18.dp))
                    // Framed metallic Health Bar
                    val hpRatio = (hud.lives.toFloat() / hud.maxLives.coerceAtLeast(1)).coerceIn(0f, 1f)
                    Box(
                        modifier = Modifier
                            .width(128.dp)
                            .height(12.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .background(Color(0xBB0A0D14))
                            .border(1.dp, Color(0xFF7B8CA3), RoundedCornerShape(6.dp))
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxHeight()
                                .fillMaxWidth(hpRatio)
                                .background(
                                    Brush.horizontalGradient(listOf(CrimsonScarf, SoftEmber))
                                )
                        )
                    }
                    Text(
                        text = "${strings.formatNumber(hud.lives)}/${strings.formatNumber(hud.maxLives)}",
                        color = MoonWhite,
                        fontFamily = VazirmatnFontFamily,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                // Special ability energy bar
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Default.AutoAwesome, contentDescription = strings.energyLabel, tint = MistCyan, modifier = Modifier.size(15.dp))
                    Box(
                        modifier = Modifier
                            .width(104.dp)
                            .height(7.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .background(Color(0xAA080D16))
                            .border(0.8.dp, MistCyan.copy(alpha = 0.45f), RoundedCornerShape(4.dp))
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxHeight()
                                .fillMaxWidth(hud.specialEnergy.coerceIn(0f, 1f))
                                .background(
                                    Brush.horizontalGradient(listOf(Color(0xFF1F8AE0), MistCyan, BrightGold))
                                )
                        )
                    }
                }

                // Subtle zone & Persian mission subtitle
                Text(
                    text = "${strings.biomeName(hud.biome)}  •  ${strings.missionForBiome(hud.biome)}",
                    fontFamily = VazirmatnFontFamily,
                    fontSize = 10.sp,
                    color = MoonWhite.copy(alpha = 0.72f),
                    maxLines = 1
                )
            }

            // Top-end: Coin counter, Relic counter & Pause button
            Row(
                modifier = Modifier.align(Alignment.TopEnd),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(20.dp))
                        .background(Color(0xAA070B12))
                        .border(1.dp, MistBorder.copy(alpha = 0.7f), RoundedCornerShape(20.dp))
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    StatChip(Icons.Default.MonetizationOn, strings.formatNumber(hud.coins), DawnGold)
                    StatChip(Icons.Default.Diamond, "${strings.formatNumber(hud.relics)}/${strings.formatNumber(hud.totalRelics)}", MistCyan)
                }

                IconButton(
                    onClick = onPause,
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(Color(0xAA0B101A))
                        .border(1.2.dp, DawnGold.copy(alpha = 0.5f), CircleShape)
                        .testTag("pause_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.Pause,
                        contentDescription = strings.cdPause,
                        tint = BrightGold,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }

            // Center-top dynamic status / achievement / notification badges
            Box(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 2.dp)
            ) {
                when {
                    achievementToast != null -> {
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(18.dp))
                                .background(Color(0xDD261A08))
                                .border(1.2.dp, DawnGold, RoundedCornerShape(18.dp))
                                .padding(horizontal = 14.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(Icons.Default.EmojiEvents, null, tint = BrightGold, modifier = Modifier.size(16.dp))
                            Text(
                                text = "${strings.bannerAchievement}: $achievementToast",
                                fontFamily = VazirmatnFontFamily,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = BrightGold
                            )
                        }
                    }
                    hud.isDetected -> {
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(18.dp))
                                .background(CrimsonScarf.copy(alpha = 0.9f))
                                .padding(horizontal = 14.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(Icons.Default.Warning, contentDescription = null, tint = MoonWhite, modifier = Modifier.size(15.dp))
                            Text(
                                text = strings.statusDetected,
                                fontFamily = VazirmatnFontFamily,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = MoonWhite
                            )
                        }
                    }
                    hud.isHidden -> {
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(18.dp))
                                .background(Color(0xCC0C2426))
                                .border(1.dp, StealthTeal.copy(alpha = 0.75f), RoundedCornerShape(18.dp))
                                .padding(horizontal = 14.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(Icons.Default.VisibilityOff, contentDescription = null, tint = StealthTeal, modifier = Modifier.size(15.dp))
                            Text(
                                text = strings.statusHidden,
                                fontFamily = VazirmatnFontFamily,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = StealthTeal
                            )
                        }
                    }
                    hud.checkpointBannerAlpha > 0.05f -> {
                        Text(
                            text = strings.bannerCheckpoint,
                            fontFamily = VazirmatnFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp,
                            color = BrightGold,
                            modifier = Modifier.alpha(hud.checkpointBannerAlpha)
                        )
                    }
                    hud.secretBannerAlpha > 0.05f -> {
                        Text(
                            text = strings.bannerSecret,
                            fontFamily = VazirmatnFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp,
                            color = MistCyan,
                            modifier = Modifier.alpha(hud.secretBannerAlpha)
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun PauseMenuOverlay(
    strings: LocalizedStrings,
    hud: GameHudSnapshot,
    onResume: () -> Unit,
    onCheckpoint: () -> Unit,
    onRestart: () -> Unit,
    onSettings: () -> Unit,
    onMainMenu: () -> Unit
) {
    val layoutDir = if (strings.isRtl) LayoutDirection.Rtl else LayoutDirection.Ltr
    CompositionLocalProvider(LocalLayoutDirection provides layoutDir) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xBB04060B))
                .safeDrawingPadding()
                .padding(20.dp)
        ) {
            Surface(
                color = NightSlate.copy(alpha = 0.96f),
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.2.dp, DawnGold.copy(alpha = 0.45f)),
                modifier = Modifier.widthIn(min = 320.dp, max = 420.dp)
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 26.dp, vertical = 20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = strings.pausedTitle,
                        fontFamily = VazirmatnFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 22.sp,
                        color = DawnGold
                    )
                    Text(
                        text = "${strings.biomeName(hud.biome)}  •  ${strings.formatNumber(hud.coins)} ${strings.coinsLabel}  •  ${strings.formatNumber(hud.relics)}/${strings.formatNumber(hud.totalRelics)} ${strings.relicsLabel}",
                        fontFamily = VazirmatnFontFamily,
                        fontSize = 12.sp,
                        color = AshGrey
                    )
                    Spacer(modifier = Modifier.height(4.dp))

                    Button(
                        onClick = onResume,
                        colors = ButtonDefaults.buttonColors(containerColor = DawnGold, contentColor = DarkInk),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("resume_button")
                    ) {
                        Text(strings.btnResume, fontFamily = VazirmatnFontFamily, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = onCheckpoint,
                            shape = RoundedCornerShape(8.dp),
                            border = BorderStroke(1.dp, MistBorder),
                            modifier = Modifier.weight(1f).height(48.dp).testTag("checkpoint_button")
                        ) {
                            Text(strings.btnCheckpoint, fontFamily = VazirmatnFontFamily, fontSize = 11.sp, color = MoonWhite, maxLines = 1)
                        }
                        OutlinedButton(
                            onClick = onRestart,
                            shape = RoundedCornerShape(8.dp),
                            border = BorderStroke(1.dp, MistBorder),
                            modifier = Modifier.weight(1f).height(48.dp).testTag("restart_button")
                        ) {
                            Text(strings.btnRestart, fontFamily = VazirmatnFontFamily, fontSize = 11.sp, color = MoonWhite, maxLines = 1)
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        TextButton(
                            onClick = onSettings,
                            modifier = Modifier.weight(1f).height(48.dp).testTag("pause_settings_button")
                        ) {
                            Text(strings.btnSettings, fontFamily = VazirmatnFontFamily, fontSize = 12.sp, color = AshGrey)
                        }
                        TextButton(
                            onClick = onMainMenu,
                            modifier = Modifier.weight(1f).height(48.dp).testTag("main_menu_button")
                        ) {
                            Text(strings.btnMainMenu, fontFamily = VazirmatnFontFamily, fontSize = 12.sp, color = SoftEmber)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun GameOverOverlay(
    strings: LocalizedStrings,
    hud: GameHudSnapshot,
    onRetryCheckpoint: () -> Unit,
    onRestart: () -> Unit,
    onMainMenu: () -> Unit
) {
    val layoutDir = if (strings.isRtl) LayoutDirection.Rtl else LayoutDirection.Ltr
    CompositionLocalProvider(LocalLayoutDirection provides layoutDir) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xCC060306))
                .safeDrawingPadding()
                .padding(20.dp)
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Text(
                    text = strings.gameOverTitle,
                    fontFamily = VazirmatnFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 26.sp,
                    color = SoftEmber,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = "${strings.formatNumber(hud.coins)} ${strings.coinsLabel}  •  ${strings.formatNumber(hud.relics)}/${strings.formatNumber(hud.totalRelics)} ${strings.relicsLabel}",
                    fontFamily = VazirmatnFontFamily,
                    fontSize = 13.sp,
                    color = AshGrey
                )
                Spacer(modifier = Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Button(
                        onClick = onRetryCheckpoint,
                        colors = ButtonDefaults.buttonColors(containerColor = DawnGold, contentColor = DarkInk),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.height(48.dp).testTag("retry_checkpoint_button")
                    ) {
                        Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (hud.checkpointIndex > 0) strings.btnCheckpoint else strings.btnRestart,
                            fontFamily = VazirmatnFontFamily,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    OutlinedButton(
                        onClick = onRestart,
                        border = BorderStroke(1.dp, MistBorder),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.height(48.dp)
                    ) {
                        Text(strings.btnNewGame, fontFamily = VazirmatnFontFamily, color = MoonWhite)
                    }
                    TextButton(onClick = onMainMenu, modifier = Modifier.height(48.dp)) {
                        Text(strings.btnMainMenu, fontFamily = VazirmatnFontFamily, color = AshGrey)
                    }
                }
            }
        }
    }
}

@Composable
fun GoldenOrbEndingOverlay(
    strings: LocalizedStrings,
    hud: GameHudSnapshot,
    onPlayAgain: () -> Unit,
    onMainMenu: () -> Unit
) {
    val layoutDir = if (strings.isRtl) LayoutDirection.Rtl else LayoutDirection.Ltr
    CompositionLocalProvider(LocalLayoutDirection provides layoutDir) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .padding(horizontal = 32.dp, vertical = 24.dp)
        ) {
            Column(
                modifier = Modifier.align(Alignment.Center),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = strings.endingLine1,
                    fontFamily = VazirmatnFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 34.sp,
                    color = VoidObsidian.copy(alpha = 0.9f),
                    textAlign = TextAlign.Center,
                    modifier = Modifier.alpha(hud.endingTextAlpha1)
                )
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = strings.endingLine2,
                    fontFamily = VazirmatnFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 24.sp,
                    color = Color(0xFF7D4C00),
                    textAlign = TextAlign.Center,
                    modifier = Modifier.alpha(hud.endingTextAlpha2)
                )
            }

            AnimatedVisibility(
                visible = hud.endingButtonsAlpha > 0.05f,
                enter = fadeIn(),
                exit = fadeOut(),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .alpha(hud.endingButtonsAlpha)
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(24.dp))
                            .background(Color(0xCC12161E))
                            .padding(horizontal = 20.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(18.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        StatChip(Icons.Default.MonetizationOn, "${strings.formatNumber(hud.coins)}/${strings.formatNumber(hud.totalCoins)}", DawnGold)
                        StatChip(Icons.Default.Diamond, "${strings.formatNumber(hud.relics)}/${strings.formatNumber(hud.totalRelics)}", MistCyan)
                        Text(
                            text = strings.formatTime(hud.elapsedSeconds),
                            fontFamily = VazirmatnFontFamily,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = MoonWhite
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                        Button(
                            onClick = onPlayAgain,
                            colors = ButtonDefaults.buttonColors(containerColor = DawnGold, contentColor = DarkInk),
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier.height(48.dp).testTag("play_again_button")
                        ) {
                            Text(strings.btnPlayAgain, fontFamily = VazirmatnFontFamily, fontWeight = FontWeight.Bold)
                        }
                        OutlinedButton(
                            onClick = onMainMenu,
                            border = BorderStroke(1.2.dp, Color(0xFF3E3220)),
                            colors = ButtonDefaults.outlinedButtonColors(
                                containerColor = Color(0xBB12161E),
                                contentColor = MoonWhite
                            ),
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier.height(48.dp).testTag("ending_menu_button")
                        ) {
                            Text(strings.btnMainMenu, fontFamily = VazirmatnFontFamily, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun SettingsOverlay(
    strings: LocalizedStrings,
    settings: GameSettings,
    onSaveSettings: (GameSettings) -> Unit,
    onResetProgress: () -> Unit,
    onClose: () -> Unit
) {
    var draft by remember(settings) { mutableStateOf(settings) }
    var savedBanner by remember { mutableStateOf(false) }
    val draftStrings = stringsFor(draft.language)
    val layoutDir = if (draftStrings.isRtl) LayoutDirection.Rtl else LayoutDirection.Ltr

    CompositionLocalProvider(LocalLayoutDirection provides layoutDir) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xD404060B))
                .safeDrawingPadding()
                .padding(16.dp)
        ) {
            Surface(
                color = NightSlate,
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.2.dp, DawnGold.copy(alpha = 0.48f)),
                modifier = Modifier.widthIn(min = 360.dp, max = 560.dp)
            ) {
                Column(
                    modifier = Modifier
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 24.dp, vertical = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = draftStrings.settingsTitle,
                            fontFamily = VazirmatnFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 20.sp,
                            color = DawnGold
                        )
                        IconButton(onClick = onClose, modifier = Modifier.testTag("settings_close_icon")) {
                            Icon(Icons.Default.Close, contentDescription = draftStrings.btnClose, tint = AshGrey)
                        }
                    }

                    // Music Volume
                    SettingsSliderRow(
                        label = draftStrings.settingsMusic,
                        valueText = "${draftStrings.formatNumber((draft.musicVolume * 100).toInt())}%",
                        value = draft.musicVolume,
                        valueRange = 0f..1f,
                        onValueChange = { draft = draft.copy(musicVolume = it); savedBanner = false }
                    )

                    // SFX Volume
                    SettingsSliderRow(
                        label = draftStrings.settingsSfx,
                        valueText = "${draftStrings.formatNumber((draft.sfxVolume * 100).toInt())}%",
                        value = draft.sfxVolume,
                        valueRange = 0f..1f,
                        onValueChange = { draft = draft.copy(sfxVolume = it); savedBanner = false }
                    )

                    // Graphics Quality
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(draftStrings.settingsGraphics, color = MoonWhite, fontSize = 13.sp, fontFamily = VazirmatnFontFamily)
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            GraphicsQuality.entries.forEach { q ->
                                ChoiceChipPill(
                                    label = draftStrings.graphicsLabel(q),
                                    selected = draft.graphicsQuality == q,
                                    onClick = { draft = draft.copy(graphicsQuality = q); savedBanner = false }
                                )
                            }
                        }
                    }

                    // Target FPS (30 / 60)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(draftStrings.settingsFps, color = MoonWhite, fontSize = 13.sp, fontFamily = VazirmatnFontFamily)
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf(30, 60).forEach { fps ->
                                ChoiceChipPill(
                                    label = draftStrings.formatNumber(fps),
                                    selected = draft.targetFps == fps,
                                    onClick = { draft = draft.copy(targetFps = fps); savedBanner = false }
                                )
                            }
                        }
                    }

                    // Control Sensitivity
                    SettingsSliderRow(
                        label = draftStrings.settingsSensitivity,
                        valueText = "${draftStrings.formatNumber((draft.controlSensitivity * 100).toInt())}%",
                        value = draft.controlSensitivity,
                        valueRange = 0.6f..1.6f,
                        onValueChange = { draft = draft.copy(controlSensitivity = it); savedBanner = false }
                    )

                    // Button Size
                    SettingsSliderRow(
                        label = draftStrings.settingsButtonSize,
                        valueText = "${draftStrings.formatNumber((draft.buttonScale * 100).toInt())}%",
                        value = draft.buttonScale,
                        valueRange = 0.8f..1.3f,
                        onValueChange = { draft = draft.copy(buttonScale = it); savedBanner = false }
                    )

                    // Button Position Offset
                    SettingsSliderRow(
                        label = draftStrings.settingsButtonPos,
                        valueText = draftStrings.formatNumber(draft.buttonPositionOffset.toInt()),
                        value = draft.buttonPositionOffset,
                        valueRange = -16f..24f,
                        onValueChange = { draft = draft.copy(buttonPositionOffset = it); savedBanner = false }
                    )

                    // Language Switch (فارسی default / English)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(draftStrings.settingsLanguage, color = MoonWhite, fontSize = 13.sp, fontFamily = VazirmatnFontFamily)
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            ChoiceChipPill(
                                label = draftStrings.langPersian,
                                selected = draft.language == AppLanguage.PERSIAN,
                                onClick = { draft = draft.copy(language = AppLanguage.PERSIAN); savedBanner = false }
                            )
                            ChoiceChipPill(
                                label = draftStrings.langEnglish,
                                selected = draft.language == AppLanguage.ENGLISH,
                                onClick = { draft = draft.copy(language = AppLanguage.ENGLISH); savedBanner = false }
                            )
                        }
                    }

                    // Haptics & Labels Toggles
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(draftStrings.settingsVibration, color = MoonWhite, fontSize = 13.sp, fontFamily = VazirmatnFontFamily)
                        Switch(
                            checked = draft.vibrationEnabled,
                            onCheckedChange = { draft = draft.copy(vibrationEnabled = it); savedBanner = false },
                            colors = SwitchDefaults.colors(checkedThumbColor = DarkInk, checkedTrackColor = DawnGold)
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(draftStrings.settingsHints, color = MoonWhite, fontSize = 13.sp, fontFamily = VazirmatnFontFamily)
                        Switch(
                            checked = draft.showControlLabels,
                            onCheckedChange = { draft = draft.copy(showControlLabels = it); savedBanner = false },
                            colors = SwitchDefaults.colors(checkedThumbColor = DarkInk, checkedTrackColor = DawnGold)
                        )
                    }

                    if (savedBanner) {
                        Text(
                            text = draftStrings.bannerSettingsSaved,
                            color = StealthTeal,
                            fontFamily = VazirmatnFontFamily,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.align(Alignment.CenterHorizontally)
                        )
                    }

                    HorizontalDivider(color = MistBorder.copy(alpha = 0.6f))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TextButton(onClick = onResetProgress, modifier = Modifier.height(48.dp)) {
                            Text(draftStrings.settingsReset, color = SoftEmber, fontSize = 11.5.sp, fontFamily = VazirmatnFontFamily)
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(
                                onClick = onClose,
                                shape = RoundedCornerShape(8.dp),
                                border = BorderStroke(1.dp, MistBorder),
                                modifier = Modifier.height(48.dp).testTag("settings_close_button")
                            ) {
                                Text(draftStrings.btnClose, fontFamily = VazirmatnFontFamily, color = MoonWhite)
                            }
                            Button(
                                onClick = {
                                    onSaveSettings(draft)
                                    savedBanner = true
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = DawnGold, contentColor = DarkInk),
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier.height(48.dp).testTag("settings_save_button")
                            ) {
                                Icon(Icons.Default.Save, null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(draftStrings.btnSaveSettings, fontFamily = VazirmatnFontFamily, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun StageSelectOverlay(
    strings: LocalizedStrings,
    highestUnlockedStage: Int,
    onSelectStage: (Int) -> Unit,
    onClose: () -> Unit
) {
    val biomes = listOf(
        Biome.DARK_FOREST,
        Biome.RUINED_BRIDGE,
        Biome.UNDERGROUND_CAVE,
        Biome.ANCIENT_TEMPLE,
        Biome.SANCTUARY
    )
    val layoutDir = if (strings.isRtl) LayoutDirection.Rtl else LayoutDirection.Ltr

    CompositionLocalProvider(LocalLayoutDirection provides layoutDir) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xD804060B))
                .safeDrawingPadding()
                .padding(22.dp)
        ) {
            Surface(
                color = NightSlate,
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.2.dp, DawnGold.copy(alpha = 0.48f)),
                modifier = Modifier.fillMaxWidth(0.92f)
            ) {
                Column(
                    modifier = Modifier.padding(22.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = strings.stagesTitle,
                            fontFamily = VazirmatnFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 22.sp,
                            color = DawnGold
                        )
                        IconButton(onClick = onClose, modifier = Modifier.testTag("stages_close_button")) {
                            Icon(Icons.Default.Close, contentDescription = strings.btnClose, tint = AshGrey)
                        }
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        biomes.forEachIndexed { idx, biome ->
                            val unlocked = idx <= highestUnlockedStage
                            val accent = if (unlocked) DawnGold else AshGrey
                            Column(
                                modifier = Modifier
                                    .width(172.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(
                                        if (unlocked) Brush.verticalGradient(listOf(Color(0xFF1F2736), Color(0xFF101520)))
                                        else Brush.verticalGradient(listOf(Color(0xFF11141C), Color(0xFF0A0C11)))
                                    )
                                    .border(1.2.dp, accent.copy(alpha = if (unlocked) 0.7f else 0.25f), RoundedCornerShape(12.dp))
                                    .clickable(enabled = unlocked) { onSelectStage(idx) }
                                    .padding(14.dp)
                                    .testTag("stage_card_$idx"),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = strings.formatNumber(idx + 1),
                                        color = accent,
                                        fontFamily = VazirmatnFontFamily,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 20.sp
                                    )
                                    Icon(
                                        imageVector = if (unlocked) Icons.Default.PlayArrow else Icons.Default.Lock,
                                        contentDescription = null,
                                        tint = accent,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                                Text(
                                    text = strings.biomeName(biome),
                                    color = if (unlocked) MoonWhite else AshGrey.copy(alpha = 0.6f),
                                    fontFamily = VazirmatnFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.sp
                                )
                                Text(
                                    text = strings.stageDesc(idx),
                                    color = AshGrey.copy(alpha = if (unlocked) 0.85f else 0.4f),
                                    fontFamily = VazirmatnFontFamily,
                                    fontSize = 11.sp,
                                    lineHeight = 16.sp,
                                    minLines = 2
                                )
                                Text(
                                    text = if (unlocked) strings.stagePlay else strings.stageLocked,
                                    color = if (unlocked) BrightGold else SoftEmber.copy(alpha = 0.6f),
                                    fontFamily = VazirmatnFontFamily,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 12.sp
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
fun AchievementsOverlay(
    strings: LocalizedStrings,
    unlockedIds: Set<String>,
    onClose: () -> Unit
) {
    val layoutDir = if (strings.isRtl) LayoutDirection.Rtl else LayoutDirection.Ltr
    CompositionLocalProvider(LocalLayoutDirection provides layoutDir) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xD804060B))
                .safeDrawingPadding()
                .padding(22.dp)
        ) {
            Surface(
                color = NightSlate,
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.2.dp, DawnGold.copy(alpha = 0.48f)),
                modifier = Modifier
                    .widthIn(min = 380.dp, max = 560.dp)
                    .fillMaxHeight(0.86f)
            ) {
                Column(modifier = Modifier.padding(22.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Default.EmojiEvents, null, tint = DawnGold, modifier = Modifier.size(24.dp))
                            Text(
                                text = "${strings.achievementsTitle} (${strings.formatNumber(unlockedIds.size)}/${strings.formatNumber(AchievementCatalog.all.size)})",
                                fontFamily = VazirmatnFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 19.sp,
                                color = DawnGold
                            )
                        }
                        IconButton(onClick = onClose, modifier = Modifier.testTag("achievements_close_button")) {
                            Icon(Icons.Default.Close, contentDescription = strings.btnClose, tint = AshGrey)
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))

                    LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(AchievementCatalog.all, key = { it.id }) { ach ->
                            val unlocked = ach.id in unlockedIds
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(if (unlocked) Color(0xFF211A0E) else Color(0xFF10141D))
                                    .border(1.dp, if (unlocked) DawnGold.copy(alpha = 0.65f) else MistBorder.copy(alpha = 0.4f), RoundedCornerShape(10.dp))
                                    .padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Icon(
                                    imageVector = if (unlocked) Icons.Default.CheckCircle else Icons.Default.Lock,
                                    contentDescription = null,
                                    tint = if (unlocked) BrightGold else AshGrey.copy(alpha = 0.5f),
                                    modifier = Modifier.size(22.dp)
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = if (strings.isRtl) ach.titleFa else ach.titleEn,
                                        color = if (unlocked) MoonWhite else AshGrey,
                                        fontFamily = VazirmatnFontFamily,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 13.5.sp
                                    )
                                    Text(
                                        text = if (strings.isRtl) ach.descFa else ach.descEn,
                                        color = AshGrey.copy(alpha = if (unlocked) 0.9f else 0.55f),
                                        fontFamily = VazirmatnFontFamily,
                                        fontSize = 11.5.sp
                                    )
                                }
                                Text(
                                    text = if (unlocked) strings.achievementUnlocked else strings.achievementLocked,
                                    color = if (unlocked) StealthTeal else AshGrey.copy(alpha = 0.45f),
                                    fontFamily = VazirmatnFontFamily,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold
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
fun ExitConfirmOverlay(
    strings: LocalizedStrings,
    onConfirmExit: () -> Unit,
    onCancel: () -> Unit
) {
    val layoutDir = if (strings.isRtl) LayoutDirection.Rtl else LayoutDirection.Ltr
    CompositionLocalProvider(LocalLayoutDirection provides layoutDir) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xD004060B))
                .safeDrawingPadding()
        ) {
            Surface(
                color = NightSlate,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.2.dp, SoftEmber.copy(alpha = 0.55f)),
                modifier = Modifier.widthIn(min = 300.dp, max = 380.dp)
            ) {
                Column(
                    modifier = Modifier.padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(strings.exitConfirmTitle, fontFamily = VazirmatnFontFamily, fontWeight = FontWeight.Bold, fontSize = 18.sp, color = SoftEmber)
                    Text(strings.exitConfirmBody, fontFamily = VazirmatnFontFamily, fontSize = 13.sp, color = AshGrey, textAlign = TextAlign.Center)
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        OutlinedButton(onClick = onCancel, border = BorderStroke(1.dp, MistBorder), modifier = Modifier.height(48.dp)) {
                            Text(strings.btnCancel, fontFamily = VazirmatnFontFamily, color = MoonWhite)
                        }
                        Button(
                            onClick = onConfirmExit,
                            colors = ButtonDefaults.buttonColors(containerColor = CrimsonScarf, contentColor = MoonWhite),
                            modifier = Modifier.height(48.dp).testTag("confirm_exit_button")
                        ) {
                            Text(strings.btnConfirmExit, fontFamily = VazirmatnFontFamily, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingsSliderRow(
    label: String,
    valueText: String,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(0.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(label, color = MoonWhite, fontSize = 12.5.sp, fontFamily = VazirmatnFontFamily)
            Text(valueText, color = DawnGold, fontSize = 12.sp, fontFamily = VazirmatnFontFamily, fontWeight = FontWeight.Bold)
        }
        Slider(
            value = value,
            valueRange = valueRange,
            onValueChange = onValueChange,
            colors = SliderDefaults.colors(
                thumbColor = DawnGold,
                activeTrackColor = DawnGold,
                inactiveTrackColor = ElevatedSlate
            ),
            modifier = Modifier.height(28.dp)
        )
    }
}

@Composable
private fun ChoiceChipPill(label: String, selected: Boolean, onClick: () -> Unit) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .background(if (selected) DawnGold else ElevatedSlate)
            .border(1.dp, if (selected) BrightGold else MistBorder, RoundedCornerShape(8.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 6.dp)
    ) {
        Text(
            text = label,
            fontFamily = VazirmatnFontFamily,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            fontSize = 12.sp,
            color = if (selected) DarkInk else MoonWhite
        )
    }
}

@Composable
private fun StatChip(icon: androidx.compose.ui.graphics.vector.ImageVector, value: String, tint: Color) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(16.dp))
        Text(value, color = MoonWhite, fontFamily = VazirmatnFontFamily, fontSize = 12.sp, fontWeight = FontWeight.Bold)
    }
}

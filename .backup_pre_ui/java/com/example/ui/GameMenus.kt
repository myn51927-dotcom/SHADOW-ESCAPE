package com.example.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Diamond
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.MonetizationOn
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.GameSettings
import com.example.game.Biome
import com.example.game.GameHudSnapshot
import com.example.ui.theme.AshGrey
import com.example.ui.theme.BodyFontFamily
import com.example.ui.theme.BrightGold
import com.example.ui.theme.CinzelFontFamily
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
fun MainMenuOverlay(
    hud: GameHudSnapshot,
    onContinue: () -> Unit,
    onNewGame: () -> Unit,
    onOpenSettings: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(
                        Color(0x6604060C),
                        Color(0x3304060C),
                        Color(0x9904060C)
                    )
                )
            )
            .safeDrawingPadding()
            .padding(horizontal = 32.dp, vertical = 18.dp)
    ) {
        // Top-right Settings button
        IconButton(
            onClick = onOpenSettings,
            modifier = Modifier
                .align(Alignment.TopEnd)
                .testTag("menu_settings_button")
        ) {
            Icon(
                imageVector = Icons.Default.Settings,
                contentDescription = stringResource(R.string.action_settings),
                tint = MoonWhite.copy(alpha = 0.85f),
                modifier = Modifier.size(26.dp)
            )
        }

        // Best stats chip top-left if player has played before
        if (hud.bestCoins > 0 || hud.bestRelics > 0 || hud.gameCompleted) {
            Row(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .clip(RoundedCornerShape(24.dp))
                    .background(Color(0xAA0C111B))
                    .border(1.dp, MistBorder.copy(alpha = 0.7f), RoundedCornerShape(24.dp))
                    .padding(horizontal = 14.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                StatChip(Icons.Default.MonetizationOn, "${hud.bestCoins}", DawnGold)
                StatChip(Icons.Default.Diamond, "${hud.bestRelics}/3", MistCyan)
                if (hud.bestTimeSeconds > 0f) {
                    Text(
                        text = formatTime(hud.bestTimeSeconds),
                        color = BrightGold,
                        fontFamily = BodyFontFamily,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }

        // Center atmospheric title & actions
        Column(
            modifier = Modifier.align(Alignment.Center),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = stringResource(R.string.title_english),
                fontFamily = CinzelFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 44.sp,
                letterSpacing = 6.sp,
                color = MoonWhite,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = stringResource(R.string.title_persian),
                fontFamily = VazirmatnFontFamily,
                fontWeight = FontWeight.Medium,
                fontSize = 20.sp,
                color = DawnGold,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(10.dp))
            Box(
                modifier = Modifier
                    .width(120.dp)
                    .height(1.5.dp)
                    .background(
                        Brush.horizontalGradient(
                            listOf(Color.Transparent, DawnGold.copy(alpha = 0.8f), Color.Transparent)
                        )
                    )
            )
            Spacer(modifier = Modifier.height(28.dp))

            Row(
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (hud.hasSave) {
                    Button(
                        onClick = onContinue,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = DawnGold,
                            contentColor = DarkInk
                        ),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier
                            .height(50.dp)
                            .widthIn(min = 164.dp)
                            .testTag("continue_button")
                    ) {
                        Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(20.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = stringResource(R.string.action_continue),
                            fontFamily = CinzelFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp,
                            letterSpacing = 1.8.sp
                        )
                    }
                    OutlinedButton(
                        onClick = onNewGame,
                        border = BorderStroke(1.2.dp, MoonWhite.copy(alpha = 0.5f)),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = MoonWhite),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier
                            .height(50.dp)
                            .widthIn(min = 144.dp)
                            .testTag("new_game_button")
                    ) {
                        Text(
                            text = stringResource(R.string.action_new_game),
                            fontFamily = CinzelFontFamily,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 13.sp,
                            letterSpacing = 1.5.sp
                        )
                    }
                } else {
                    Button(
                        onClick = onNewGame,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = DawnGold,
                            contentColor = DarkInk
                        ),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier
                            .height(52.dp)
                            .widthIn(min = 188.dp)
                            .testTag("play_button")
                    ) {
                        Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(22.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.action_play),
                            fontFamily = CinzelFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp,
                            letterSpacing = 2.4.sp
                        )
                    }
                }
            }
        }

        // Required developer credit on main menu
        Text(
            text = stringResource(R.string.developer_credit),
            fontFamily = BodyFontFamily,
            fontSize = 12.sp,
            letterSpacing = 1.4.sp,
            color = AshGrey.copy(alpha = 0.85f),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .testTag("developer_credit")
        )
    }
}

@Composable
fun GameplayHudOverlay(
    hud: GameHudSnapshot,
    onPause: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .safeDrawingPadding()
            .padding(horizontal = 22.dp, vertical = 12.dp)
    ) {
        // Top-left: Lives + Zone + journey progress bar
        Column(
            modifier = Modifier.align(Alignment.TopStart),
            verticalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                for (i in 0 until hud.maxLives) {
                    val alive = i < hud.lives
                    Icon(
                        imageVector = if (alive) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                        contentDescription = stringResource(R.string.cd_lives),
                        tint = if (alive) SoftEmber else AshGrey.copy(alpha = 0.35f),
                        modifier = Modifier.size(20.dp)
                    )
                }
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = biomeDisplayName(hud.biome),
                    fontFamily = CinzelFontFamily,
                    fontSize = 11.sp,
                    letterSpacing = 1.4.sp,
                    color = MoonWhite.copy(alpha = 0.78f)
                )
            }
            LinearProgressIndicator(
                progress = { hud.progressRatio },
                modifier = Modifier
                    .width(164.dp)
                    .height(3.dp)
                    .clip(CircleShape),
                color = DawnGold,
                trackColor = MoonWhite.copy(alpha = 0.16f)
            )
        }

        // Top-right: Collectibles + Pause button
        Row(
            modifier = Modifier.align(Alignment.TopEnd),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(20.dp))
                    .background(Color(0x99070B12))
                    .border(1.dp, MistBorder.copy(alpha = 0.55f), RoundedCornerShape(20.dp))
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                StatChip(Icons.Default.MonetizationOn, "${hud.coins}", DawnGold)
                StatChip(Icons.Default.Diamond, "${hud.relics}/${hud.totalRelics}", MistCyan)
            }

            IconButton(
                onClick = onPause,
                modifier = Modifier
                    .clip(CircleShape)
                    .background(Color(0x99070B12))
                    .border(1.dp, MistBorder.copy(alpha = 0.65f), CircleShape)
                    .testTag("pause_button")
            ) {
                Icon(
                    imageVector = Icons.Default.Pause,
                    contentDescription = stringResource(R.string.cd_pause),
                    tint = MoonWhite,
                    modifier = Modifier.size(22.dp)
                )
            }
        }

        // Center-top stealth / hunted indicator
        Box(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 6.dp)
        ) {
            when {
                hud.isDetected -> {
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(18.dp))
                            .background(CrimsonScarf.copy(alpha = 0.85f))
                            .padding(horizontal = 14.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(Icons.Default.Warning, contentDescription = null, tint = MoonWhite, modifier = Modifier.size(15.dp))
                        Text(
                            text = stringResource(R.string.status_detected),
                            fontFamily = CinzelFontFamily,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.6.sp,
                            color = MoonWhite
                        )
                    }
                }
                hud.isHidden -> {
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(18.dp))
                            .background(Color(0xCC0C2426))
                            .border(1.dp, StealthTeal.copy(alpha = 0.7f), RoundedCornerShape(18.dp))
                            .padding(horizontal = 14.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(Icons.Default.VisibilityOff, contentDescription = null, tint = StealthTeal, modifier = Modifier.size(15.dp))
                        Text(
                            text = stringResource(R.string.status_hidden),
                            fontFamily = CinzelFontFamily,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.6.sp,
                            color = StealthTeal
                        )
                    }
                }
                hud.checkpointBannerAlpha > 0.05f -> {
                    Text(
                        text = "CHECKPOINT SAVED",
                        fontFamily = CinzelFontFamily,
                        fontSize = 14.sp,
                        letterSpacing = 2.6.sp,
                        color = DawnGold,
                        modifier = Modifier.alpha(hud.checkpointBannerAlpha)
                    )
                }
                hud.secretBannerAlpha > 0.05f -> {
                    Text(
                        text = "SECRET DISCOVERED",
                        fontFamily = CinzelFontFamily,
                        fontSize = 14.sp,
                        letterSpacing = 2.4.sp,
                        color = MistCyan,
                        modifier = Modifier.alpha(hud.secretBannerAlpha)
                    )
                }
            }
        }
    }
}

@Composable
fun PauseMenuOverlay(
    hud: GameHudSnapshot,
    onResume: () -> Unit,
    onCheckpoint: () -> Unit,
    onRestart: () -> Unit,
    onSettings: () -> Unit,
    onMainMenu: () -> Unit
) {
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
            border = BorderStroke(1.dp, MistBorder),
            modifier = Modifier.widthIn(min = 320.dp, max = 420.dp)
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 28.dp, vertical = 22.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = stringResource(R.string.paused_title),
                    fontFamily = CinzelFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 24.sp,
                    letterSpacing = 3.5.sp,
                    color = DawnGold
                )
                Text(
                    text = "${biomeDisplayName(hud.biome)}  •  ${hud.coins} Coins  •  ${hud.relics}/${hud.totalRelics} Relics",
                    fontFamily = BodyFontFamily,
                    fontSize = 12.sp,
                    color = AshGrey
                )
                Spacer(modifier = Modifier.height(6.dp))

                Button(
                    onClick = onResume,
                    colors = ButtonDefaults.buttonColors(containerColor = DawnGold, contentColor = DarkInk),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("resume_button")
                ) {
                    Text(stringResource(R.string.action_resume), fontFamily = CinzelFontFamily, fontWeight = FontWeight.Bold, letterSpacing = 2.sp)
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
                        Text(stringResource(R.string.action_checkpoint), fontFamily = CinzelFontFamily, fontSize = 11.sp, color = MoonWhite)
                    }
                    OutlinedButton(
                        onClick = onRestart,
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.dp, MistBorder),
                        modifier = Modifier.weight(1f).height(48.dp).testTag("restart_button")
                    ) {
                        Text(stringResource(R.string.action_restart), fontFamily = CinzelFontFamily, fontSize = 11.sp, color = MoonWhite)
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
                        Text(stringResource(R.string.action_settings), fontFamily = CinzelFontFamily, fontSize = 12.sp, color = AshGrey)
                    }
                    TextButton(
                        onClick = onMainMenu,
                        modifier = Modifier.weight(1f).height(48.dp).testTag("main_menu_button")
                    ) {
                        Text(stringResource(R.string.action_main_menu), fontFamily = CinzelFontFamily, fontSize = 12.sp, color = SoftEmber)
                    }
                }
            }
        }
    }
}

@Composable
fun GameOverOverlay(
    hud: GameHudSnapshot,
    onRetryCheckpoint: () -> Unit,
    onRestart: () -> Unit,
    onMainMenu: () -> Unit
) {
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
                text = stringResource(R.string.game_over_title),
                fontFamily = CinzelFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 30.sp,
                letterSpacing = 3.sp,
                color = SoftEmber,
                textAlign = TextAlign.Center
            )
            Text(
                text = "${hud.coins} Coins  •  ${hud.relics}/${hud.totalRelics} Hidden Relics",
                fontFamily = BodyFontFamily,
                fontSize = 14.sp,
                color = AshGrey
            )
            Spacer(modifier = Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                Button(
                    onClick = onRetryCheckpoint,
                    colors = ButtonDefaults.buttonColors(containerColor = DawnGold, contentColor = DarkInk),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.height(48.dp).testTag("retry_checkpoint_button")
                ) {
                    Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (hud.checkpointIndex > 0) stringResource(R.string.action_checkpoint) else stringResource(R.string.action_restart),
                        fontFamily = CinzelFontFamily,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.6.sp
                    )
                }
                OutlinedButton(
                    onClick = onRestart,
                    border = BorderStroke(1.dp, MistBorder),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.height(48.dp)
                ) {
                    Text(stringResource(R.string.action_new_game), fontFamily = CinzelFontFamily, color = MoonWhite)
                }
                TextButton(
                    onClick = onMainMenu,
                    modifier = Modifier.height(48.dp)
                ) {
                    Text(stringResource(R.string.action_main_menu), fontFamily = CinzelFontFamily, color = AshGrey)
                }
            }
        }
    }
}

@Composable
fun GoldenOrbEndingOverlay(
    hud: GameHudSnapshot,
    onPlayAgain: () -> Unit,
    onMainMenu: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .safeDrawingPadding()
            .padding(horizontal = 32.dp, vertical = 28.dp)
    ) {
        Column(
            modifier = Modifier.align(Alignment.Center),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = stringResource(R.string.ending_line_1),
                fontFamily = CinzelFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 34.sp,
                letterSpacing = 4.5.sp,
                color = VoidObsidian.copy(alpha = 0.88f),
                textAlign = TextAlign.Center,
                modifier = Modifier.alpha(hud.endingTextAlpha1)
            )
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = stringResource(R.string.ending_line_2),
                fontFamily = CinzelFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 24.sp,
                letterSpacing = 6.sp,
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
                    StatChip(Icons.Default.MonetizationOn, "${hud.coins}/${hud.totalCoins}", DawnGold)
                    StatChip(Icons.Default.Diamond, "${hud.relics}/${hud.totalRelics}", MistCyan)
                    Text(
                        text = formatTime(hud.elapsedSeconds),
                        fontFamily = BodyFontFamily,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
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
                        Text(stringResource(R.string.action_play_again), fontFamily = CinzelFontFamily, fontWeight = FontWeight.Bold, letterSpacing = 1.6.sp)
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
                        Text(stringResource(R.string.action_main_menu), fontFamily = CinzelFontFamily, letterSpacing = 1.5.sp)
                    }
                }
            }
        }
    }
}

@Composable
fun SettingsOverlay(
    settings: GameSettings,
    onUpdateSettings: (GameSettings) -> Unit,
    onResetProgress: () -> Unit,
    onClose: () -> Unit
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xCC04060B))
            .safeDrawingPadding()
            .padding(16.dp)
    ) {
        Surface(
            color = NightSlate,
            shape = RoundedCornerShape(16.dp),
            border = BorderStroke(1.dp, MistBorder),
            modifier = Modifier.widthIn(min = 340.dp, max = 460.dp)
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 26.dp, vertical = 18.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = stringResource(R.string.action_settings),
                    fontFamily = CinzelFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 20.sp,
                    letterSpacing = 2.6.sp,
                    color = DawnGold
                )

                // Music volume slider
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(stringResource(R.string.settings_music), color = MoonWhite, fontSize = 13.sp, fontFamily = BodyFontFamily)
                    Text("${(settings.musicVolume * 100).toInt()}%", color = DawnGold, fontSize = 12.sp, fontFamily = BodyFontFamily)
                }
                Slider(
                    value = settings.musicVolume,
                    onValueChange = { onUpdateSettings(settings.copy(musicVolume = it)) },
                    colors = SliderDefaults.colors(thumbColor = DawnGold, activeTrackColor = DawnGold, inactiveTrackColor = ElevatedSlate)
                )

                // SFX volume slider
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(stringResource(R.string.settings_sfx), color = MoonWhite, fontSize = 13.sp, fontFamily = BodyFontFamily)
                    Text("${(settings.sfxVolume * 100).toInt()}%", color = DawnGold, fontSize = 12.sp, fontFamily = BodyFontFamily)
                }
                Slider(
                    value = settings.sfxVolume,
                    onValueChange = { onUpdateSettings(settings.copy(sfxVolume = it)) },
                    colors = SliderDefaults.colors(thumbColor = DawnGold, activeTrackColor = DawnGold, inactiveTrackColor = ElevatedSlate)
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(stringResource(R.string.settings_vibration), color = MoonWhite, fontSize = 13.sp, fontFamily = BodyFontFamily)
                    Switch(
                        checked = settings.vibrationEnabled,
                        onCheckedChange = { onUpdateSettings(settings.copy(vibrationEnabled = it)) },
                        colors = SwitchDefaults.colors(checkedThumbColor = DarkInk, checkedTrackColor = DawnGold)
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(stringResource(R.string.settings_hints), color = MoonWhite, fontSize = 13.sp, fontFamily = BodyFontFamily)
                    Switch(
                        checked = settings.showControlLabels,
                        onCheckedChange = { onUpdateSettings(settings.copy(showControlLabels = it)) },
                        colors = SwitchDefaults.colors(checkedThumbColor = DarkInk, checkedTrackColor = DawnGold)
                    )
                }

                HorizontalDivider(color = MistBorder.copy(alpha = 0.6f))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(onClick = onResetProgress, modifier = Modifier.height(48.dp)) {
                        Text(stringResource(R.string.settings_reset_progress), color = SoftEmber, fontSize = 12.sp, fontFamily = BodyFontFamily)
                    }
                    Button(
                        onClick = onClose,
                        colors = ButtonDefaults.buttonColors(containerColor = DawnGold, contentColor = DarkInk),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.height(48.dp).testTag("settings_close_button")
                    ) {
                        Text(stringResource(R.string.action_close), fontFamily = CinzelFontFamily, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
private fun StatChip(icon: androidx.compose.ui.graphics.vector.ImageVector, value: String, tint: Color) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(16.dp))
        Text(value, color = MoonWhite, fontFamily = BodyFontFamily, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
    }
}

private fun biomeDisplayName(biome: Biome): String = when (biome) {
    Biome.DARK_FOREST -> "DARK FOREST"
    Biome.RUINED_BRIDGE -> "RUINED BRIDGES"
    Biome.UNDERGROUND_CAVE -> "SHADOW CAVES"
    Biome.ANCIENT_TEMPLE -> "ANCIENT TEMPLE"
    Biome.SANCTUARY -> "DAWN SANCTUARY"
}

private fun formatTime(seconds: Float): String {
    val total = seconds.toInt().coerceAtLeast(0)
    val mins = total / 60
    val secs = total % 60
    return "%d:%02d".format(mins, secs)
}

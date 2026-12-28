package com.example.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.FlashOn
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.GameSettings
import com.example.game.ControlInput
import com.example.ui.theme.BrightGold
import com.example.ui.theme.DawnGold
import com.example.ui.theme.MistCyan
import com.example.ui.theme.MoonWhite
import com.example.ui.theme.SoftEmber
import com.example.ui.theme.StealthTeal
import com.example.ui.theme.VazirmatnFontFamily
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.min
import kotlin.math.sin

/**
 * Exclusive Shadow Escape gameplay controls pinned physically LTR regardless of Persian RTL:
 * - LEFT: Circular metallic virtual joystick with glowing blue center thumb
 * - RIGHT: پرش (Jump/Double jump), حمله (Attack), مخفی شدن (Hide), قدرت ویژه (Special Ability)
 * All buttons support simultaneous multi-touch, dynamic size, position offset, and sensitivity.
 */
@Composable
fun TouchControlsOverlay(
    input: ControlInput,
    strings: LocalizedStrings,
    settings: GameSettings,
    canHide: Boolean,
    isHidden: Boolean,
    canClimb: Boolean,
    specialEnergy: Float,
    attackCooldownRatio: Float,
    specialCooldownRatio: Float,
    modifier: Modifier = Modifier
) {
    val scale = settings.buttonScale.coerceIn(0.8f, 1.3f)
    val sensitivity = settings.controlSensitivity.coerceIn(0.6f, 1.6f)
    val posOffsetDp = settings.buttonPositionOffset.coerceIn(-16f, 24f).dp

    var joyBounds by remember { mutableStateOf(androidx.compose.ui.geometry.Rect.Zero) }
    var jumpBounds by remember { mutableStateOf(androidx.compose.ui.geometry.Rect.Zero) }
    var attackBounds by remember { mutableStateOf(androidx.compose.ui.geometry.Rect.Zero) }
    var hideBounds by remember { mutableStateOf(androidx.compose.ui.geometry.Rect.Zero) }
    var specialBounds by remember { mutableStateOf(androidx.compose.ui.geometry.Rect.Zero) }
    var rootOrigin by remember { mutableStateOf(Offset.Zero) }

    var joyThumbNorm by remember { mutableStateOf(Offset.Zero) }
    var joyActive by remember { mutableStateOf(false) }
    var jumpHeld by remember { mutableStateOf(false) }
    var attackHeld by remember { mutableStateOf(false) }
    var hideHeld by remember { mutableStateOf(false) }
    var specialHeld by remember { mutableStateOf(false) }

    val sensState = rememberUpdatedState(sensitivity)
    val prevJumpIds = remember { mutableSetOf<Long>() }
    val prevAttackIds = remember { mutableSetOf<Long>() }
    val prevHideIds = remember { mutableSetOf<Long>() }
    val prevSpecialIds = remember { mutableSetOf<Long>() }
    var activeJoyPointerId by remember { mutableStateOf<Long?>(null) }

    // Physically anchor joystick LEFT & action cluster RIGHT even when app UI is RTL
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Box(
            modifier = modifier
                .fillMaxSize()
                .onGloballyPositioned { rootOrigin = it.boundsInRoot().topLeft }
                .pointerInput(Unit) {
                    awaitPointerEventScope {
                        while (true) {
                            val event = awaitPointerEvent()
                            var j = false
                            var a = false
                            var h = false
                            var s = false
                            var joyX = 0f
                            var joyY = 0f
                            var joyStillHeld = false

                            val currJumpIds = mutableSetOf<Long>()
                            val currAttackIds = mutableSetOf<Long>()
                            val currHideIds = mutableSetOf<Long>()
                            val currSpecialIds = mutableSetOf<Long>()

                            for (change in event.changes) {
                                val id = change.id.value
                                val pt = rootOrigin + change.position

                                if (!change.pressed) {
                                    if (activeJoyPointerId == id) {
                                        activeJoyPointerId = null
                                    }
                                    continue
                                }

                                // Track active virtual joystick drag smoothly even outside ring
                                if (activeJoyPointerId == id || (activeJoyPointerId == null && joyBounds.inflate(32f).contains(pt))) {
                                    activeJoyPointerId = id
                                    joyStillHeld = true
                                    val center = joyBounds.center
                                    val maxR = min(joyBounds.width, joyBounds.height) * 0.42f
                                    if (maxR > 1f) {
                                        val dx = pt.x - center.x
                                        val dy = pt.y - center.y
                                        val dist = hypot(dx, dy)
                                        val clamped = min(dist, maxR)
                                        val nx = if (dist > 0.01f) (dx / dist) * (clamped / maxR) else 0f
                                        val ny = if (dist > 0.01f) (dy / dist) * (clamped / maxR) else 0f
                                        joyX = (nx * sensState.value).coerceIn(-1f, 1f)
                                        joyY = (ny * sensState.value).coerceIn(-1f, 1f)
                                        joyThumbNorm = Offset(nx, ny)
                                    }
                                    continue
                                }

                                when {
                                    jumpBounds.inflate(22f).contains(pt) -> {
                                        j = true
                                        currJumpIds.add(id)
                                    }
                                    attackBounds.inflate(20f).contains(pt) -> {
                                        a = true
                                        currAttackIds.add(id)
                                    }
                                    hideBounds.inflate(18f).contains(pt) -> {
                                        h = true
                                        currHideIds.add(id)
                                    }
                                    specialBounds.inflate(18f).contains(pt) -> {
                                        s = true
                                        currSpecialIds.add(id)
                                    }
                                }
                            }

                            if (!joyStillHeld) {
                                activeJoyPointerId = null
                                joyThumbNorm = Offset.Zero
                            }

                            if (currJumpIds.any { it !in prevJumpIds }) input.jumpPressed = true
                            if (currAttackIds.any { it !in prevAttackIds }) input.attackPressed = true
                            if (currHideIds.any { it !in prevHideIds }) input.hidePressed = true
                            if (currSpecialIds.any { it !in prevSpecialIds }) input.specialPressed = true

                            prevJumpIds.clear(); prevJumpIds.addAll(currJumpIds)
                            prevAttackIds.clear(); prevAttackIds.addAll(currAttackIds)
                            prevHideIds.clear(); prevHideIds.addAll(currHideIds)
                            prevSpecialIds.clear(); prevSpecialIds.addAll(currSpecialIds)

                            input.axisX = if (joyStillHeld) joyX else 0f
                            input.axisY = if (joyStillHeld) joyY else 0f
                            input.jumpHeld = j

                            joyActive = joyStillHeld
                            jumpHeld = j
                            attackHeld = a
                            hideHeld = h
                            specialHeld = s
                        }
                    }
                }
                .navigationBarsPadding()
                .padding(horizontal = 24.dp, vertical = 16.dp)
        ) {
            // LEFT: Metallic Circular Virtual Joystick with Blue Glowing Center
            MetallicJoystick(
                thumbNorm = joyThumbNorm,
                active = joyActive,
                canClimb = canClimb,
                size = (126f * scale).dp,
                contentDesc = strings.cdJoystick,
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .offset(x = posOffsetDp * 0.5f, y = -posOffsetDp)
                    .testTag("virtual_joystick")
                    .onGloballyPositioned { joyBounds = it.boundsInRoot() }
            )

            // RIGHT: Ergonomic Arc Cluster (پرش / حمله / مخفی شدن / قدرت ویژه)
            val jumpSize = (74f * scale).dp
            val attackSize = (62f * scale).dp
            val subSize = (56f * scale).dp
            val specialReady = specialEnergy >= 0.5f

            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .offset(x = -posOffsetDp * 0.5f, y = -posOffsetDp)
                    .size(width = (224f * scale).dp, height = (158f * scale).dp)
            ) {
                // قدرت ویژه (Special Ability - top-inner arc)
                ActionMetallicCircle(
                    icon = Icons.Default.AutoAwesome,
                    label = if (strings.showLabelsOrEmpty(settings.showControlLabels)) strings.ctrlSpecial else null,
                    contentDesc = strings.cdSpecial,
                    pressed = specialHeld,
                    accent = if (specialReady) MistCyan else Color(0xFF5A6B82),
                    size = subSize,
                    cooldownRatio = specialCooldownRatio,
                    energyRing = specialEnergy,
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .offset(x = (46f * scale).dp, y = (2f * scale).dp)
                        .testTag("btn_special")
                        .onGloballyPositioned { specialBounds = it.boundsInRoot() }
                )

                // مخفی شدن (Hide - bottom-left of arc)
                ActionMetallicCircle(
                    icon = Icons.Default.VisibilityOff,
                    label = if (strings.showLabelsOrEmpty(settings.showControlLabels)) {
                        if (isHidden) strings.ctrlExitHide else strings.ctrlHide
                    } else null,
                    contentDesc = strings.cdHide,
                    pressed = hideHeld || isHidden,
                    accent = if (canHide || isHidden) StealthTeal else Color(0xFF6B8188),
                    size = subSize,
                    highlightPulse = canHide && !isHidden,
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .offset(x = (2f * scale).dp, y = (-6f * scale).dp)
                        .testTag("btn_hide")
                        .onGloballyPositioned { hideBounds = it.boundsInRoot() }
                )

                // حمله (Ninja Attack - mid-arc)
                ActionMetallicCircle(
                    icon = Icons.Default.FlashOn,
                    label = if (strings.showLabelsOrEmpty(settings.showControlLabels)) strings.ctrlAttack else null,
                    contentDesc = strings.cdAttack,
                    pressed = attackHeld,
                    accent = SoftEmber,
                    size = attackSize,
                    cooldownRatio = attackCooldownRatio,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .offset(x = (-10f * scale).dp, y = (-32f * scale).dp)
                        .testTag("btn_attack")
                        .onGloballyPositioned { attackBounds = it.boundsInRoot() }
                )

                // پرش (Primary Jump & Double Jump - outer right)
                ActionMetallicCircle(
                    icon = Icons.Default.ArrowUpward,
                    label = if (strings.showLabelsOrEmpty(settings.showControlLabels)) strings.ctrlJump else null,
                    contentDesc = strings.cdJump,
                    pressed = jumpHeld,
                    accent = DawnGold,
                    size = jumpSize,
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .testTag("btn_jump")
                        .onGloballyPositioned { jumpBounds = it.boundsInRoot() }
                )
            }
        }
    }
}

private fun LocalizedStrings.showLabelsOrEmpty(flag: Boolean): Boolean = flag

@Composable
private fun MetallicJoystick(
    thumbNorm: Offset,
    active: Boolean,
    canClimb: Boolean,
    size: Dp,
    contentDesc: String,
    modifier: Modifier = Modifier
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(size)
            .semantics { contentDescription = contentDesc }
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val r = min(this.size.width, this.size.height) * 0.5f
            val center = Offset(this.size.width * 0.5f, this.size.height * 0.5f)

            // Outer recessed metallic bezel
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0x99080E1A), Color(0xCC0D1624), Color(0xEE182334)),
                    center = center,
                    radius = r
                ),
                radius = r,
                center = center
            )

            // Brushed metallic frame border ring
            drawCircle(
                brush = Brush.linearGradient(
                    colors = listOf(Color(0xFF9FB4CC), Color(0xFF334257), Color(0xFF8AA4C0))
                ),
                radius = r - 3f,
                center = center,
                style = Stroke(width = 4.5f)
            )

            // Subtle blue inner glow halo
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color(if (active) 0x663CC8FF else 0x332BA8E6),
                        Color.Transparent
                    ),
                    center = center,
                    radius = r * 0.85f
                ),
                radius = r * 0.85f,
                center = center
            )

            // Cardinal directional tick marks
            val angles = if (canClimb) listOf(0f, 90f, 180f, 270f) else listOf(0f, 180f)
            for (deg in angles) {
                val rad = Math.toRadians(deg.toDouble())
                val tx = center.x + (cos(rad) * (r * 0.72f)).toFloat()
                val ty = center.y + (sin(rad) * (r * 0.72f)).toFloat()
                drawCircle(
                    color = if (canClimb && (deg == 90f || deg == 270f)) BrightGold else Color(0x997CE0FF),
                    radius = 4f,
                    center = Offset(tx, ty)
                )
            }

            // Glowing blue movable center knob
            val travel = r * 0.42f
            val knobCenter = Offset(center.x + thumbNorm.x * travel, center.y + thumbNorm.y * travel)
            val knobR = r * 0.34f
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0xFF9FF2FF), Color(0xFF1F92E0), Color(0xFF0A3264)),
                    center = knobCenter - Offset(knobR * 0.25f, knobR * 0.25f),
                    radius = knobR * 1.2f
                ),
                radius = knobR,
                center = knobCenter
            )
            drawCircle(
                color = Color(0xCCBBF6FF),
                radius = knobR,
                center = knobCenter,
                style = Stroke(width = if (active) 3f else 1.8f)
            )
        }
    }
}

@Composable
private fun ActionMetallicCircle(
    icon: ImageVector,
    label: String?,
    contentDesc: String,
    pressed: Boolean,
    accent: Color,
    size: Dp,
    cooldownRatio: Float = 0f,
    energyRing: Float? = null,
    highlightPulse: Boolean = false,
    modifier: Modifier = Modifier
) {
    val borderAlpha = when {
        pressed -> 1f
        highlightPulse -> 0.95f
        else -> 0.62f
    }

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(
                Brush.verticalGradient(
                    if (pressed) listOf(accent.copy(alpha = 0.42f), Color(0xCC0D131E))
                    else listOf(Color(0xCC222B3B), Color(0xDD0B0F17))
                )
            )
            .border(width = if (pressed || highlightPulse) 2.2.dp else 1.5.dp, color = accent.copy(alpha = borderAlpha), shape = CircleShape)
            .semantics { contentDescription = contentDesc }
    ) {
        if (energyRing != null) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                drawArc(
                    color = accent.copy(alpha = 0.9f),
                    startAngle = -90f,
                    sweepAngle = 360f * energyRing.coerceIn(0f, 1f),
                    useCenter = false,
                    style = Stroke(width = 4f)
                )
            }
        }
        if (cooldownRatio > 0.02f) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                drawArc(
                    color = Color(0x7704060B),
                    startAngle = -90f,
                    sweepAngle = 360f * cooldownRatio.coerceIn(0f, 1f),
                    useCenter = true
                )
            }
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (pressed) BrightGold else MoonWhite.copy(alpha = 0.92f),
                modifier = Modifier.size(if (label != null) 22.dp else 26.dp)
            )
            if (label != null) {
                Text(
                    text = label,
                    color = if (pressed) BrightGold else accent.copy(alpha = 0.92f),
                    fontSize = 8.5.sp,
                    fontFamily = VazirmatnFontFamily,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1
                )
            }
        }
    }
}

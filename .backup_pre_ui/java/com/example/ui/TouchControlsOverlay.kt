package com.example.ui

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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.game.ControlInput
import com.example.ui.theme.AshGrey
import com.example.ui.theme.BodyFontFamily
import com.example.ui.theme.DawnGold
import com.example.ui.theme.MoonWhite
import com.example.ui.theme.StealthTeal

/**
 * Multi-touch landscape ninja controls tracking all simultaneous pointer IDs
 * independently inside a single root pointerInput handler so running, jumping,
 * double-jumping, climbing, and hiding never block each other.
 */
@Composable
fun TouchControlsOverlay(
    input: ControlInput,
    canHide: Boolean,
    isHidden: Boolean,
    canClimb: Boolean,
    showLabels: Boolean,
    modifier: Modifier = Modifier
) {
    var leftBounds by remember { mutableStateOf(Rect.Zero) }
    var rightBounds by remember { mutableStateOf(Rect.Zero) }
    var jumpBounds by remember { mutableStateOf(Rect.Zero) }
    var hideBounds by remember { mutableStateOf(Rect.Zero) }
    var upBounds by remember { mutableStateOf(Rect.Zero) }
    var downBounds by remember { mutableStateOf(Rect.Zero) }
    var rootOrigin by remember { mutableStateOf(Offset.Zero) }

    var leftHeld by remember { mutableStateOf(false) }
    var rightHeld by remember { mutableStateOf(false) }
    var jumpHeld by remember { mutableStateOf(false) }
    var hideHeld by remember { mutableStateOf(false) }
    var upHeld by remember { mutableStateOf(false) }
    var downHeld by remember { mutableStateOf(false) }

    val canHideState = androidx.compose.runtime.rememberUpdatedState(canHide)
    val isHiddenState = androidx.compose.runtime.rememberUpdatedState(isHidden)
    val canClimbState = androidx.compose.runtime.rememberUpdatedState(canClimb)

    val prevJumpIds = remember { mutableSetOf<Long>() }
    val prevHideIds = remember { mutableSetOf<Long>() }

    Box(
        modifier = modifier
            .fillMaxSize()
            .onGloballyPositioned { rootOrigin = it.boundsInRoot().topLeft }
            .pointerInput(Unit) {
                awaitPointerEventScope {
                    while (true) {
                        val event = awaitPointerEvent()
                        var l = false
                        var r = false
                        var j = false
                        var h = false
                        var u = false
                        var d = false

                        val currJumpIds = mutableSetOf<Long>()
                        val currHideIds = mutableSetOf<Long>()

                        for (change in event.changes) {
                            if (!change.pressed) continue
                            val pt = rootOrigin + change.position
                            when {
                                leftBounds.inflate(18f).contains(pt) -> l = true
                                rightBounds.inflate(18f).contains(pt) -> r = true
                                jumpBounds.inflate(22f).contains(pt) -> {
                                    j = true
                                    currJumpIds.add(change.id.value)
                                }
                                (canHideState.value || isHiddenState.value) && hideBounds.inflate(20f).contains(pt) -> {
                                    h = true
                                    currHideIds.add(change.id.value)
                                }
                                canClimbState.value && upBounds.inflate(18f).contains(pt) -> u = true
                                canClimbState.value && downBounds.inflate(18f).contains(pt) -> d = true
                            }
                        }

                        // Rising-edge triggers for crisp jump / double-jump / stealth toggle
                        if (currJumpIds.any { it !in prevJumpIds }) {
                            input.jumpPressed = true
                        }
                        if (currHideIds.any { it !in prevHideIds }) {
                            input.hidePressed = true
                        }

                        prevJumpIds.clear()
                        prevJumpIds.addAll(currJumpIds)
                        prevHideIds.clear()
                        prevHideIds.addAll(currHideIds)

                        input.left = l
                        input.right = r
                        input.jumpHeld = j
                        input.up = u
                        input.down = d

                        leftHeld = l
                        rightHeld = r
                        jumpHeld = j
                        hideHeld = h
                        upHeld = u
                        downHeld = d
                    }
                }
            }
            .navigationBarsPadding()
            .padding(horizontal = 24.dp, vertical = 18.dp)
    ) {
        // Left side: directional movement + optional climb buttons
        Row(
            modifier = Modifier
                .align(Alignment.BottomStart),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalAlignment = Alignment.Bottom
        ) {
            GameControlCircle(
                icon = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                label = if (showLabels) "LEFT" else null,
                contentDesc = "Move left",
                pressed = leftHeld,
                accentColor = MoonWhite,
                size = 66.dp,
                modifier = Modifier
                    .testTag("btn_move_left")
                    .onGloballyPositioned { leftBounds = it.boundsInRoot() }
            )
            GameControlCircle(
                icon = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                label = if (showLabels) "RIGHT" else null,
                contentDesc = "Move right",
                pressed = rightHeld,
                accentColor = MoonWhite,
                size = 66.dp,
                modifier = Modifier
                    .testTag("btn_move_right")
                    .onGloballyPositioned { rightBounds = it.boundsInRoot() }
            )
            if (canClimb) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    GameControlCircle(
                        icon = Icons.Default.KeyboardArrowUp,
                        label = null,
                        contentDesc = "Climb up",
                        pressed = upHeld,
                        accentColor = DawnGold,
                        size = 54.dp,
                        modifier = Modifier
                            .testTag("btn_climb_up")
                            .onGloballyPositioned { upBounds = it.boundsInRoot() }
                    )
                    GameControlCircle(
                        icon = Icons.Default.KeyboardArrowDown,
                        label = null,
                        contentDesc = "Climb down",
                        pressed = downHeld,
                        accentColor = DawnGold,
                        size = 54.dp,
                        modifier = Modifier
                            .testTag("btn_climb_down")
                            .onGloballyPositioned { downBounds = it.boundsInRoot() }
                    )
                }
            }
        }

        // Right side: contextual Hide + primary Jump
        Row(
            modifier = Modifier
                .align(Alignment.BottomEnd),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalAlignment = Alignment.Bottom
        ) {
            if (canHide || isHidden) {
                GameControlCircle(
                    icon = Icons.Default.VisibilityOff,
                    label = if (showLabels) (if (isHidden) "EXIT" else "HIDE") else null,
                    contentDesc = "Hide in shadows",
                    pressed = hideHeld || isHidden,
                    accentColor = StealthTeal,
                    size = 62.dp,
                    modifier = Modifier
                        .testTag("btn_hide")
                        .onGloballyPositioned { hideBounds = it.boundsInRoot() }
                )
            } else {
                Spacer(modifier = Modifier.width(4.dp))
            }

            GameControlCircle(
                icon = Icons.Default.ArrowUpward,
                label = if (showLabels) "JUMP" else null,
                contentDesc = "Jump",
                pressed = jumpHeld,
                accentColor = DawnGold,
                size = 74.dp,
                modifier = Modifier
                    .testTag("btn_jump")
                    .onGloballyPositioned { jumpBounds = it.boundsInRoot() }
            )
        }
    }
}

@Composable
private fun GameControlCircle(
    icon: ImageVector,
    label: String?,
    contentDesc: String,
    pressed: Boolean,
    accentColor: Color,
    size: Dp,
    modifier: Modifier = Modifier
) {
    val bgAlpha = if (pressed) 0.34f else 0.16f
    val borderAlpha = if (pressed) 0.85f else 0.38f

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(if (pressed) accentColor.copy(alpha = bgAlpha) else Color(0xFF0A0E16).copy(alpha = 0.56f))
            .border(width = if (pressed) 2.dp else 1.4.dp, color = accentColor.copy(alpha = borderAlpha), shape = CircleShape)
            .semantics { contentDescription = contentDesc }
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (pressed) accentColor else MoonWhite.copy(alpha = 0.88f),
                modifier = Modifier.size(if (label != null) 26.dp else 30.dp)
            )
            if (label != null) {
                Text(
                    text = label,
                    color = if (pressed) accentColor else AshGrey.copy(alpha = 0.85f),
                    fontSize = 9.sp,
                    fontFamily = BodyFontFamily,
                    letterSpacing = 0.8.sp
                )
            }
        }
    }
}

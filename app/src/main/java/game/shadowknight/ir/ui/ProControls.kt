package game.shadowknight.ir.ui

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import game.shadowknight.ir.R
import game.shadowknight.ir.data.PersianDigits
import game.shadowknight.ir.engine.GameEngine
import game.shadowknight.ir.engine.InputControls
import game.shadowknight.ir.ui.theme.MoonlitWhite
import game.shadowknight.ir.ui.theme.ObsidianVoid
import game.shadowknight.ir.ui.theme.SoulGold
import game.shadowknight.ir.ui.theme.SteelBorder
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.hypot
import kotlin.math.roundToInt

/**
 * Illustrated dark-fantasy analog virtual joystick (always physical LEFT side).
 * - Horizontal Left / Right movement ONLY (holding a direction builds sprint speed in GameEngine).
 * - Pulling DOWN enters crouched ready-guard stance (no upward movement or flick-up jump).
 */
@Composable
fun ProShadowJoystick(
    modifier: Modifier = Modifier,
    sizeDp: Dp = 140.dp,
    onAxisChanged: (Float) -> Unit,
    onCrouchChanged: ((Boolean) -> Unit)? = null
) {
    var knobX by remember { mutableFloatStateOf(0f) }
    var knobY by remember { mutableFloatStateOf(0f) }
    var active by remember { mutableStateOf(false) }

    Box(
        modifier = modifier
            .size(sizeDp)
            .pointerInput(Unit) {
                val maxR = (size.width.coerceAtLeast(1) * 0.34f)
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    active = true
                    val center = Offset(size.width * 0.5f, size.height * 0.5f)
                    fun updatePos(pos: Offset) {
                        val dx = pos.x - center.x
                        val dy = (pos.y - center.y).coerceAtLeast(0f)
                        val dist = hypot(dx, dy)
                        val clamped = dist.coerceAtMost(maxR)
                        val nx = if (dist > 0.001f) (dx / dist) * (clamped / maxR) else 0f
                        val ny = if (dist > 0.001f) (dy / dist) * (clamped / maxR) else 0f
                        val crouching = onCrouchChanged != null && ny > 0.48f && ny > abs(nx) * 0.72f
                        knobX = if (crouching) nx * 0.25f else nx
                        knobY = if (onCrouchChanged != null) ny.coerceIn(0f, 1f) else 0f
                        onCrouchChanged?.invoke(crouching)
                        val axis = if (crouching || abs(nx) < 0.12f) 0f else nx
                        onAxisChanged(axis.coerceIn(-1f, 1f))
                    }
                    updatePos(down.position)
                    while (true) {
                        val event = awaitPointerEvent()
                        val change = event.changes.firstOrNull { it.id == down.id } ?: break
                        if (!change.pressed) break
                        updatePos(change.position)
                    }
                    active = false
                    knobX = 0f
                    knobY = 0f
                    onAxisChanged(0f)
                    onCrouchChanged?.invoke(false)
                }
            }
            .testTag("ctrl_joystick"),
        contentAlignment = Alignment.Center
    ) {
        Image(
            painter = painterResource(R.drawable.img_joy_base),
            contentDescription = "جوی‌استیک حرکت",
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxSize()
                .clip(CircleShape)
                .border(
                    width = if (active) 2.2.dp else 1.4.dp,
                    color = if (active) MoonlitWhite.copy(alpha = 0.85f) else SteelBorder.copy(alpha = 0.65f),
                    shape = CircleShape
                )
                .graphicsLayer {
                    scaleX = 1.04f
                    scaleY = 1.04f
                    alpha = if (active) 0.94f else 0.78f
                }
        )

        val knobSize = sizeDp * 0.44f
        val maxOffsetPx = sizeDp * 0.27f
        Image(
            painter = painterResource(R.drawable.img_joy_knob),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .offset {
                    IntOffset(
                        x = (knobX * maxOffsetPx.toPx()).roundToInt(),
                        y = (knobY * maxOffsetPx.toPx()).roundToInt()
                    )
                }
                .size(knobSize)
                .clip(CircleShape)
                .border(
                    width = if (active) 2.dp else 1.4.dp,
                    color = if (active) MoonlitWhite else SteelBorder,
                    shape = CircleShape
                )
                .graphicsLayer {
                    scaleX = if (active) 1.08f else 1.04f
                    scaleY = if (active) 1.08f else 1.04f
                }
        )
    }
}

/**
 * Ergonomic illustrated dark-fantasy combat cluster (always physical RIGHT side):
 * - Primary Shadow Sword Medallion (bottom-right)
 * - Jump Medallion (top-right)
 * - Shield / Guard & Parry Medallion (bottom-middle)
 * - Active Tianshang Relic Skill + quick Relic Switcher (top-middle)
 * - Shadow Twin Medallion (top-left)
 * - Shadow Dash / Shadow Wrath Medallion (bottom-left)
 */
@Composable
fun ArcActionCluster(
    engine: GameEngine,
    controls: InputControls,
    ownedRelicCount: Int,
    modifier: Modifier = Modifier
) {
    val twin = engine.shadowTwin
    val twinActiveFrac = twin?.let { (it.life / it.maxLife.coerceAtLeast(0.1f)).coerceIn(0f, 1f) } ?: 0f
    val twinCdSec = ceil(engine.shadowTwinCooldownTimer.toDouble()).toInt().coerceAtLeast(0)
    val twinCdFrac = if (twin == null) {
        (engine.shadowTwinCooldownTimer / engine.shadowTwinMaxCooldown.coerceAtLeast(0.1f)).coerceIn(0f, 1f)
    } else 0f
    val twinReady = twin == null && engine.shadowTwinCharges >= 1 && engine.shadowTwinCooldownTimer <= 0f

    val activeRelic = engine.activeRelic
    val relicCdSec = ceil(engine.relicCooldownTimer.toDouble()).toInt().coerceAtLeast(0)
    val relicReady = activeRelic != null && engine.relicCooldownTimer <= 0f && engine.heroShadow >= activeRelic.shadowCost
    val relicCdFrac = if (activeRelic != null && engine.relicCooldownTimer > 0f) {
        (engine.relicCooldownTimer / activeRelic.cooldownSec.coerceAtLeast(0.1f)).coerceIn(0f, 1f)
    } else 0f

    val dashCdFrac = if (engine.dashCooldownTimer > 0f) {
        (engine.dashCooldownTimer / 0.55f).coerceIn(0f, 1f)
    } else 0f

    Box(
        modifier = modifier
            .size(width = 276.dp, height = 182.dp)
            .padding(bottom = 2.dp, end = 2.dp)
    ) {
        // 1. Shadow Twin Medallion (top-left of cluster — single charge, 90s cooldown after use)
        Box(
            modifier = Modifier
                .align(Alignment.TopStart)
                .offset(x = 12.dp, y = 22.dp)
        ) {
            var twinPressed by remember { mutableStateOf(false) }
            val twinScale by animateFloatAsState(if (twinPressed) 0.88f else 1f, tween(55), label = "twin_tap")
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .graphicsLayer { scaleX = twinScale; scaleY = twinScale }
                    .clip(CircleShape)
                    .background(ObsidianVoid)
                    .border(
                        width = if (twin != null || twinReady) 2.2.dp else 1.4.dp,
                        color = if (twin != null || twinReady) MoonlitWhite else SteelBorder.copy(alpha = 0.55f),
                        shape = CircleShape
                    )
                    .pointerInput(Unit) {
                        detectTapGestures(onPress = {
                            twinPressed = true
                            controls.summonPressed = true
                            tryAwaitRelease()
                            twinPressed = false
                        })
                    }
                    .testTag("ctrl_summon"),
                contentAlignment = Alignment.Center
            ) {
                Image(
                    painter = painterResource(R.drawable.img_btn_twin),
                    contentDescription = "احضار سایه‌ی همزاد (۳ ثانیه)",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(CircleShape)
                        .graphicsLayer {
                            scaleX = 1.10f
                            scaleY = 1.10f
                            alpha = if (twin != null || twinReady) 1f else 0.40f
                        }
                )
                if (twinCdFrac > 0f) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Color(0x99030406))
                    )
                    CircularProgressIndicator(
                        progress = { twinCdFrac },
                        color = SteelBorder,
                        trackColor = Color.Transparent,
                        strokeWidth = 3.dp,
                        strokeCap = StrokeCap.Round,
                        modifier = Modifier.fillMaxSize().padding(2.dp)
                    )
                }
                if (twin != null) {
                    CircularProgressIndicator(
                        progress = { twinActiveFrac },
                        color = MoonlitWhite,
                        trackColor = Color.Transparent,
                        strokeWidth = 3.5.dp,
                        strokeCap = StrokeCap.Round,
                        modifier = Modifier.fillMaxSize().padding(2.dp)
                    )
                }
            }
            if (twin != null) {
                TimerPill(
                    text = "${PersianDigits.format(ceil(twin.life.toDouble()).toInt())}ث",
                    inverted = true,
                    modifier = Modifier.align(Alignment.TopEnd).offset(x = 6.dp, y = (-4).dp)
                )
            } else if (twinCdSec > 0) {
                TimerPill(
                    text = formatCooldownFa(twinCdSec),
                    inverted = false,
                    modifier = Modifier.align(Alignment.TopEnd).offset(x = 6.dp, y = (-4).dp)
                )
            } else if (twinReady) {
                TimerPill(
                    text = "۱/۱",
                    inverted = true,
                    modifier = Modifier.align(Alignment.TopEnd).offset(x = 6.dp, y = (-4).dp)
                )
            }
        }

        // 2. Shadow Dash Medallion (bottom-left of cluster)
        Box(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .offset(x = 10.dp, y = (-10).dp)
        ) {
            var dashPressed by remember { mutableStateOf(false) }
            val dashScale by animateFloatAsState(if (dashPressed) 0.87f else 1f, tween(50), label = "dash_tap")
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .graphicsLayer { scaleX = dashScale; scaleY = dashScale }
                    .clip(CircleShape)
                    .background(ObsidianVoid)
                    .border(
                        width = if (dashPressed) 2.5.dp else 1.8.dp,
                        color = if (dashPressed) MoonlitWhite else SteelBorder,
                        shape = CircleShape
                    )
                    .pointerInput(Unit) {
                        detectTapGestures(onPress = {
                            dashPressed = true
                            controls.dashPressed = true
                            tryAwaitRelease()
                            dashPressed = false
                        })
                    }
                    .testTag("ctrl_dash"),
                contentAlignment = Alignment.Center
            ) {
                Image(
                    painter = painterResource(R.drawable.spr_hero_dash),
                    contentDescription = "جهش سایه",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(CircleShape)
                        .graphicsLayer {
                            alpha = if (dashCdFrac > 0f) 0.45f else 1f
                        }
                )
                if (dashCdFrac > 0f) {
                    CircularProgressIndicator(
                        progress = { dashCdFrac },
                        color = MoonlitWhite.copy(alpha = 0.7f),
                        trackColor = Color.Transparent,
                        strokeWidth = 2.5.dp,
                        modifier = Modifier.fillMaxSize().padding(2.dp)
                    )
                }
            }
        }

        // 3. Active Legendary Tianshang Relic Skill + Cycle Relic Pill (top-middle of cluster)
        Box(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .offset(x = (-82).dp, y = 26.dp)
        ) {
            var relicPressed by remember { mutableStateOf(false) }
            val relicScale by animateFloatAsState(if (relicPressed) 0.88f else 1f, tween(50), label = "relic_tap")
            val borderCol = when {
                activeRelic == null -> SteelBorder.copy(alpha = 0.45f)
                relicReady -> activeRelic.accent
                else -> SteelBorder
            }
            Box(
                modifier = Modifier
                    .size(62.dp)
                    .graphicsLayer { scaleX = relicScale; scaleY = relicScale }
                    .clip(CircleShape)
                    .background(ObsidianVoid)
                    .border(
                        width = if (relicReady) 2.4.dp else 1.6.dp,
                        color = borderCol,
                        shape = CircleShape
                    )
                    .pointerInput(activeRelic?.id) {
                        detectTapGestures(onPress = {
                            relicPressed = true
                            controls.relicPressed = true
                            tryAwaitRelease()
                            relicPressed = false
                        })
                    }
                    .testTag("ctrl_relic"),
                contentAlignment = Alignment.Center
            ) {
                Image(
                    painter = painterResource(activeRelic?.iconRes ?: R.drawable.img_wpn_gauntlet),
                    contentDescription = activeRelic?.nameFa ?: "سلاح تیان‌شانگ (قفل)",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(CircleShape)
                        .graphicsLayer {
                            alpha = when {
                                activeRelic == null -> 0.24f
                                relicReady -> 1f
                                else -> 0.48f
                            }
                        }
                )
                if (relicCdFrac > 0f && activeRelic != null) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Color(0x88030406))
                    )
                    CircularProgressIndicator(
                        progress = { relicCdFrac },
                        color = activeRelic.accent,
                        trackColor = Color.Transparent,
                        strokeWidth = 3.dp,
                        strokeCap = StrokeCap.Round,
                        modifier = Modifier.fillMaxSize().padding(2.dp)
                    )
                }
            }

            if (relicCdSec > 0 && activeRelic != null) {
                TimerPill(
                    text = formatCooldownFa(relicCdSec),
                    inverted = false,
                    modifier = Modifier.align(Alignment.BottomEnd).offset(x = 4.dp, y = 4.dp)
                )
            }

            if (ownedRelicCount >= 2) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .offset(x = (-14).dp, y = (-14).dp)
                        .size(48.dp)
                        .clickable { engine.cycleRelic() }
                        .testTag("ctrl_cycle_relic"),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .clip(CircleShape)
                            .background(Color(0xEB0A0C12))
                            .border(1.4.dp, activeRelic?.accent ?: SoulGold, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.SwapHoriz,
                            contentDescription = "تغییر سلاح تیان‌شانگ",
                            tint = MoonlitWhite,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }
        }

        // 4. Jump Medallion (top-right of cluster)
        run {
            var jumpPressed by remember { mutableStateOf(false) }
            val jumpScale by animateFloatAsState(if (jumpPressed) 0.87f else 1f, tween(50), label = "jump_tap")
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .offset(x = (-4).dp, y = 4.dp)
                    .size(64.dp)
                    .graphicsLayer { scaleX = jumpScale; scaleY = jumpScale }
                    .clip(CircleShape)
                    .background(ObsidianVoid)
                    .border(2.2.dp, if (jumpPressed) MoonlitWhite else SteelBorder, CircleShape)
                    .pointerInput(Unit) {
                        detectTapGestures(onPress = {
                            jumpPressed = true
                            controls.jumpPressed = true
                            tryAwaitRelease()
                            jumpPressed = false
                        })
                    }
                    .testTag("ctrl_jump"),
                contentAlignment = Alignment.Center
            ) {
                Image(
                    painter = painterResource(R.drawable.img_btn_jump),
                    contentDescription = "پرش",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(CircleShape)
                        .graphicsLayer {
                            scaleX = 1.08f
                            scaleY = 1.08f
                        }
                )
            }
        }

        // 5. Shield / Guard & Parry Medallion (bottom-middle of cluster — hold to guard)
        run {
            var guardPressed by remember { mutableStateOf(false) }
            val guardScale by animateFloatAsState(if (guardPressed) 0.88f else 1f, tween(50), label = "guard_hold")
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .offset(x = (-96).dp, y = (-6).dp)
                    .size(64.dp)
                    .graphicsLayer { scaleX = guardScale; scaleY = guardScale }
                    .clip(CircleShape)
                    .background(ObsidianVoid)
                    .border(
                        width = if (guardPressed || engine.isGuarding) 2.8.dp else 2.dp,
                        color = if (guardPressed || engine.isGuarding) MoonlitWhite else SteelBorder,
                        shape = CircleShape
                    )
                    .pointerInput(Unit) {
                        detectTapGestures(onPress = {
                            guardPressed = true
                            controls.guard = true
                            tryAwaitRelease()
                            guardPressed = false
                            controls.guard = false
                        })
                    }
                    .testTag("ctrl_guard"),
                contentAlignment = Alignment.Center
            ) {
                Image(
                    painter = painterResource(R.drawable.img_btn_shield),
                    contentDescription = "سپر و دفاع",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(CircleShape)
                        .graphicsLayer {
                            scaleX = 1.08f
                            scaleY = 1.08f
                        }
                )
            }
        }

        // 6. Primary Shadow Sword Medallion (bottom-right)
        run {
            var swordPressed by remember { mutableStateOf(false) }
            val swordScale by animateFloatAsState(if (swordPressed) 0.87f else 1f, tween(50), label = "sword_tap")
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .size(84.dp)
                    .graphicsLayer { scaleX = swordScale; scaleY = swordScale }
                    .clip(CircleShape)
                    .background(ObsidianVoid)
                    .border(3.dp, MoonlitWhite, CircleShape)
                    .pointerInput(Unit) {
                        detectTapGestures(onPress = {
                            swordPressed = true
                            controls.attackPressed = true
                            tryAwaitRelease()
                            swordPressed = false
                        })
                    }
                    .testTag("ctrl_attack"),
                contentAlignment = Alignment.Center
            ) {
                Image(
                    painter = painterResource(R.drawable.img_btn_sword),
                    contentDescription = "ضربه‌ی شمشیر سایه",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(CircleShape)
                        .graphicsLayer {
                            scaleX = 1.12f
                            scaleY = 1.12f
                        }
                )
            }
        }
    }
}

fun formatCooldownFa(totalSec: Int): String {
    val s = totalSec.coerceAtLeast(0)
    return if (s >= 60) {
        val m = s / 60
        val rem = s % 60
        val remStr = if (rem < 10) "0$rem" else "$rem"
        PersianDigits.format("$m:$remStr")
    } else {
        "${PersianDigits.format(s)}ث"
    }
}

@Composable
private fun TimerPill(text: String, inverted: Boolean, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(9.dp))
            .background(if (inverted) MoonlitWhite else Color(0xF0080A0F))
            .border(1.2.dp, if (inverted) MoonlitWhite else SteelBorder, RoundedCornerShape(9.dp))
            .padding(horizontal = 6.dp, vertical = 2.dp)
    ) {
        Text(
            text = text,
            fontSize = 11.sp,
            fontWeight = FontWeight.ExtraBold,
            color = if (inverted) ObsidianVoid else MoonlitWhite
        )
    }
}


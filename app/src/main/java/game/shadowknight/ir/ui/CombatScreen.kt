package game.shadowknight.ir.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.LocalHospital
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import game.shadowknight.ir.audio.ShadowSfx
import game.shadowknight.ir.data.PersianDigits
import game.shadowknight.ir.data.SaveState
import game.shadowknight.ir.data.StageDef
import game.shadowknight.ir.data.StatChoice
import game.shadowknight.ir.engine.GameEngine
import game.shadowknight.ir.engine.InputControls
import game.shadowknight.ir.engine.StageRenderer.renderStage
import game.shadowknight.ir.engine.StageResult
import game.shadowknight.ir.ui.theme.AshMuted
import game.shadowknight.ir.ui.theme.BoneSilver
import game.shadowknight.ir.ui.theme.CharcoalDepth
import game.shadowknight.ir.ui.theme.CrimsonBlood
import game.shadowknight.ir.ui.theme.DisplayFontFamily
import game.shadowknight.ir.ui.theme.EarthBronze
import game.shadowknight.ir.ui.theme.ForgedSteel
import game.shadowknight.ir.ui.theme.HealthEmerald
import game.shadowknight.ir.ui.theme.MoonlitWhite
import game.shadowknight.ir.ui.theme.ObsidianVoid
import game.shadowknight.ir.ui.theme.SoulGold
import game.shadowknight.ir.ui.theme.SteelBorder

@Composable
fun CombatScreen(
    stage: StageDef,
    save: SaveState,
    sfx: ShadowSfx,
    onApplyStatChoice: (StatChoice) -> Unit,
    onStageFinished: (StageResult) -> Unit,
    onExitToVillage: () -> Unit,
    onRestartStage: () -> Unit
) {
    val resources = LocalContext.current.resources
    val engine = remember(stage.id) { GameEngine(stage, save, sfx) }
    val controls = remember(stage.id) { InputControls() }

    LaunchedEffect(save.level, save.vitalityPts, save.strengthPts, save.shadowPts, save.unlockedRelics) {
        engine.syncUpgrades(save)
    }

    var isPaused by remember { mutableStateOf(false) }
    var reportedResult by remember(stage.id) { mutableStateOf<StageResult?>(null) }
    var viewAspect by remember { mutableFloatStateOf(16f / 9f) }
    var frameTick by remember { mutableLongStateOf(0L) }
    var hudTick by remember { mutableLongStateOf(0L) }

    BackHandler { isPaused = !isPaused }

    // 60fps fixed-step game loop
    LaunchedEffect(stage.id) {
        var lastNs = 0L
        var accumHud = 0f
        while (true) {
            withFrameNanos { now ->
                if (lastNs != 0L) {
                    val dt = ((now - lastNs) / 1_000_000_000f).coerceIn(0f, 0.04f)
                    if (!isPaused && reportedResult == null) {
                        engine.step(dt, controls, viewAspect)
                        frameTick++
                        accumHud += dt
                        if (accumHud >= 0.08f) {
                            accumHud = 0f
                            hudTick++
                        }
                        engine.result?.let { res ->
                            reportedResult = res
                            hudTick++
                        }
                    }
                }
                lastNs = now
            }
        }
    }

    // Read hudTick inside composable scope so HUD updates smoothly at ~12Hz without recomposing at 60Hz
    val ignoredHud = hudTick
    val boss = engine.activeBoss()

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianVoid)
            .onSizeChanged {
                if (it.height > 0) viewAspect = it.width.toFloat() / it.height.toFloat()
            }
            .testTag("combat_screen")
    ) {
        // Fullscreen 2D Canvas renderer
        Canvas(modifier = Modifier.fillMaxSize()) {
            @Suppress("UNUSED_VARIABLE")
            val tick = frameTick
            renderStage(engine, resources)
        }

        // Top HUD bar (HP, Shadow Energy, Potions, Soul Shards, Combo, Pause)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.TopCenter)
                .safeDrawingPadding()
                .padding(horizontal = 14.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                // Minimal dark-fantasy HUD: hero HP + Shadow energy + souls/level + crisp active objective pill
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Column(
                        modifier = Modifier
                            .width(204.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(Color(0xB806070A))
                            .border(1.dp, SteelBorder.copy(alpha = 0.7f), RoundedCornerShape(10.dp))
                            .padding(horizontal = 9.dp, vertical = 6.dp)
                            .testTag("hud_bars_panel"),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                                Icon(Icons.Default.Favorite, contentDescription = null, tint = CrimsonBlood, modifier = Modifier.size(12.dp))
                                Text(
                                    text = "${PersianDigits.format(engine.heroHp)}/${PersianDigits.format(engine.heroMaxHp)}",
                                    fontSize = 11.sp,
                                    color = MoonlitWhite,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }
                            if (engine.comboCount >= 2) {
                                Text(
                                    text = "${PersianDigits.format(engine.comboCount)}×",
                                    fontSize = 11.sp,
                                    color = SoulGold,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }
                        }
                        StatBar(engine.heroHp.toFloat() / engine.heroMaxHp.coerceAtLeast(1), CrimsonBlood, heightDp = 9, showGhost = true)
                        StatBar(
                            fraction = engine.heroShadow / engine.heroMaxShadow.coerceAtLeast(1f),
                            color = engine.activeRelic?.accent ?: BoneSilver,
                            heightDp = 4,
                            showGhost = false
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                                Icon(Icons.Default.Star, contentDescription = null, tint = SoulGold, modifier = Modifier.size(11.dp))
                                Text(PersianDigits.format(save.level), fontSize = 10.sp, color = BoneSilver, fontWeight = FontWeight.Bold)
                            }
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = SoulGold, modifier = Modifier.size(11.dp))
                                    Text("+${PersianDigits.format(engine.shardsGained)}", fontSize = 10.sp, color = SoulGold, fontWeight = FontWeight.Bold)
                                }
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Icon(Icons.Default.Person, contentDescription = null, tint = BoneSilver, modifier = Modifier.size(11.dp))
                                    Text(PersianDigits.format(engine.totalStoredShadows), fontSize = 10.sp, color = BoneSilver, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }

                    val activeSw = engine.switches.count { it.activated }
                    val totalSw = engine.switches.size
                    val openCh = engine.chests.count { it.opened }
                    val totalCh = engine.chests.size
                    val baseGoal = stage.objectiveFa.ifBlank { stage.subtitleFa }
                    val goalLabel = when {
                        engine.bossDefeated && stage.isBossStage -> "وارد دروازه‌ی خروج شو!"
                        totalSw > 0 && activeSw < totalSw -> "$baseGoal • کلید ${PersianDigits.format(activeSw)}/${PersianDigits.format(totalSw)}"
                        totalCh > 0 -> "$baseGoal • صندوق ${PersianDigits.format(openCh)}/${PersianDigits.format(totalCh)}"
                        else -> baseGoal
                    }
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(Color(0xBA06070A))
                            .border(1.dp, SoulGold.copy(alpha = 0.45f), RoundedCornerShape(8.dp))
                            .padding(horizontal = 8.dp, vertical = 3.dp)
                            .testTag("hud_objective_pill"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(Icons.Default.Flag, contentDescription = null, tint = SoulGold, modifier = Modifier.size(11.dp))
                        Text(
                            text = "هدف: $goalLabel",
                            fontSize = 10.sp,
                            color = MoonlitWhite,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1
                        )
                    }
                }

                // Event banner ONLY when active (no noisy constant minimap or extra header bar!)
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    if (engine.bannerTimer > 0f && engine.bannerText.isNotBlank()) {
                        Text(
                            text = engine.bannerText,
                            style = MaterialTheme.typography.labelSmall,
                            color = MoonlitWhite,
                            textAlign = TextAlign.Center,
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(Color(0xDC080A0E))
                                .border(1.dp, SteelBorder, RoundedCornerShape(8.dp))
                                .padding(horizontal = 12.dp, vertical = 5.dp)
                        )
                    }
                }

                // Right top: Potion quick button + Pause
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(Color(0xD2101216))
                            .border(1.5.dp, if (engine.heroPotions > 0) HealthEmerald else SteelBorder, CircleShape)
                            .clickable { controls.healPressed = true }
                            .testTag("hud_potion_btn"),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.LocalHospital,
                            contentDescription = "معجون جان",
                            tint = if (engine.heroPotions > 0) HealthEmerald else AshMuted,
                            modifier = Modifier.size(22.dp)
                        )
                        Box(
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .padding(2.dp)
                                .clip(CircleShape)
                                .background(if (engine.heroPotions > 0) HealthEmerald else Color(0xFF2B303A))
                                .padding(horizontal = 4.dp, vertical = 0.dp)
                        ) {
                            Text(
                                text = PersianDigits.format(engine.heroPotions),
                                fontSize = 9.sp,
                                color = if (engine.heroPotions > 0) ObsidianVoid else BoneSilver,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                    }
                    IconButton(
                        onClick = { sfx.playClick(); isPaused = true },
                        modifier = Modifier
                            .size(48.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(Color(0xD2101216))
                            .border(1.dp, SteelBorder, RoundedCornerShape(10.dp))
                            .testTag("hud_pause_btn")
                    ) {
                        Icon(Icons.Default.Pause, contentDescription = "توقف", tint = MoonlitWhite)
                    }
                }
            }

            // Boss HP bar with dark-fantasy portrait thumbnail
            if (boss != null) {
                Row(
                    modifier = Modifier
                        .align(Alignment.CenterHorizontally)
                        .width(410.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color(0xE008090C))
                        .border(1.2.dp, if (boss.phaseTwo) CrimsonBlood else EarthBronze.copy(alpha = 0.8f), RoundedCornerShape(12.dp))
                        .padding(horizontal = 10.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Image(
                        painter = painterResource(boss.kind.portraitRes),
                        contentDescription = boss.kind.nameFa,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(38.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .border(1.dp, if (boss.phaseTwo) CrimsonBlood else EarthBronze, RoundedCornerShape(8.dp))
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(
                                text = when {
                                    boss.phaseThree -> "${boss.kind.nameFa} • فاز پایانی"
                                    boss.phaseTwo -> "${boss.kind.nameFa} • فاز ۲"
                                    else -> boss.kind.nameFa
                                },
                                style = MaterialTheme.typography.labelMedium,
                                color = if (boss.phaseTwo || boss.phaseThree) CrimsonBlood else MoonlitWhite,
                                fontWeight = FontWeight.ExtraBold
                            )
                            Text(
                                "${PersianDigits.format(boss.hp)}/${PersianDigits.format(boss.maxHp)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = AshMuted
                            )
                        }
                        Spacer(Modifier.height(3.dp))
                        StatBar(
                            fraction = boss.hp.toFloat() / boss.maxHp.coerceAtLeast(1),
                            color = if (boss.phaseTwo) CrimsonBlood else EarthBronze,
                            heightDp = 10,
                            showGhost = true
                        )
                    }
                }
            }
        }

        // Bottom ergonomic pro controls (physical LEFT = analog Joystick / D-pad, physical RIGHT = curved thumb-arc cluster)
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.BottomCenter)
                    .safeDrawingPadding()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom
            ) {
                ProShadowJoystick(
                    sizeDp = 140.dp,
                    onAxisChanged = { controls.moveAxis = it },
                    onCrouchChanged = { controls.crouch = it }
                )

                ArcActionCluster(
                    engine = engine,
                    controls = controls,
                    ownedRelicCount = save.unlockedRelics.size
                )
            }
        }

        // Dramatic cinematic boss entrance letterbox banner
        if (boss != null && engine.bossIntroTimer > 0f && !isPaused && reportedResult == null) {
            val alpha = (engine.bossIntroTimer / 0.6f).coerceIn(0f, 1f)
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer { this.alpha = alpha }
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(42.dp)
                        .align(Alignment.TopCenter)
                        .background(Color(0xEE040406))
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(42.dp)
                        .align(Alignment.BottomCenter)
                        .background(Color(0xEE040406))
                )
                Row(
                    modifier = Modifier
                        .align(Alignment.Center)
                        .clip(RoundedCornerShape(14.dp))
                        .background(Color(0xE4050608))
                        .border(1.5.dp, EarthBronze, RoundedCornerShape(14.dp))
                        .padding(horizontal = 22.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Image(
                        painter = painterResource(boss.kind.portraitRes),
                        contentDescription = boss.kind.nameFa,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(84.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .border(1.5.dp, EarthBronze, RoundedCornerShape(12.dp))
                    )
                    Column(horizontalAlignment = Alignment.Start) {
                        Text(
                            text = "رویارویی با رقیب",
                            style = MaterialTheme.typography.labelMedium,
                            color = EarthBronze
                        )
                        Text(
                            text = boss.kind.nameFa,
                            style = MaterialTheme.typography.headlineLarge.copy(fontFamily = DisplayFontFamily),
                            color = MoonlitWhite
                        )
                        Text(
                            text = boss.kind.titleFa,
                            style = MaterialTheme.typography.bodySmall,
                            color = BoneSilver
                        )
                    }
                }
            }
        }

        // Level-up stat choice overlay (Swordigo signature!)
        if (save.statPoints > 0 && reportedResult == null && !isPaused) {
            LevelUpBanner(
                points = save.statPoints,
                onChoose = {
                    sfx.playLevelUp()
                    onApplyStatChoice(it)
                }
            )
        }

        // Pause dialog
        if (isPaused && reportedResult == null) {
            CenterModal(title = "توقف بازی", subtitle = stage.nameFa) {
                Button(
                    onClick = { sfx.playClick(); isPaused = false },
                    colors = ButtonDefaults.buttonColors(containerColor = MoonlitWhite, contentColor = ObsidianVoid),
                    modifier = Modifier.fillMaxWidth().height(48.dp)
                ) { Text("ادامه‌ی نبرد", fontWeight = FontWeight.ExtraBold) }
                OutlinedButton(
                    onClick = { sfx.playClick(); onRestartStage() },
                    modifier = Modifier.fillMaxWidth().height(48.dp)
                ) { Text("شروع مجدد مرحله", color = BoneSilver) }
                OutlinedButton(
                    onClick = { sfx.playClick(); onExitToVillage() },
                    modifier = Modifier.fillMaxWidth().height(48.dp)
                ) { Text("بازگشت به دهکده‌ی امن", color = AshMuted) }
            }
        }

        // Victory / Defeat result modal
        reportedResult?.let { res ->
            CenterModal(
                title = if (res.victory) "مرحله با پیروزی تمام شد!" else "شوالیه زمین خورد...",
                subtitle = stage.nameFa
            ) {
                Text(
                    text = "تجربه (EXP): +${PersianDigits.format(res.expGained)} • خرده روح: +${PersianDigits.format(res.shardsGained)}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = SoulGold
                )
                if (res.victory && res.rewardRelic != null) {
                    Text(
                        text = "سلاح جدید آزاد شد: ${res.rewardRelic.nameFa}",
                        style = MaterialTheme.typography.titleSmall,
                        color = res.rewardRelic.accent
                    )
                }
                Spacer(Modifier.height(4.dp))
                if (res.victory) {
                    Button(
                        onClick = { onStageFinished(res) },
                        colors = ButtonDefaults.buttonColors(containerColor = MoonlitWhite, contentColor = ObsidianVoid),
                        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("result_continue_btn")
                    ) { Text("ادامه", fontWeight = FontWeight.ExtraBold) }
                } else {
                    Button(
                        onClick = { onStageFinished(res); onRestartStage() },
                        colors = ButtonDefaults.buttonColors(containerColor = MoonlitWhite, contentColor = ObsidianVoid),
                        modifier = Modifier.fillMaxWidth().height(48.dp)
                    ) { Text("تلاش دوباره", fontWeight = FontWeight.ExtraBold) }
                    OutlinedButton(
                        onClick = { onStageFinished(res) },
                        modifier = Modifier.fillMaxWidth().height(48.dp)
                    ) { Text("بازگشت به دهکده", color = BoneSilver) }
                }
            }
        }
    }
}

@Composable
private fun StatBar(fraction: Float, color: Color, heightDp: Int = 7, showGhost: Boolean = false) {
    val clamped = fraction.coerceIn(0f, 1f)
    val ghost by animateFloatAsState(
        targetValue = clamped,
        animationSpec = tween(durationMillis = 480),
        label = "bar_ghost"
    )
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(heightDp.dp)
            .clip(RoundedCornerShape(4.dp))
            .background(Color(0xFF171A21))
    ) {
        if (showGhost && ghost > clamped) {
            Box(
                modifier = Modifier
                    .fillMaxHeight()
                    .fillMaxWidth(ghost)
                    .clip(RoundedCornerShape(4.dp))
                    .background(Color(0x99F8FAFC))
            )
        }
        Box(
            modifier = Modifier
                .fillMaxHeight()
                .fillMaxWidth(clamped)
                .clip(RoundedCornerShape(4.dp))
                .background(Brush.horizontalGradient(listOf(color.copy(alpha = 0.85f), color)))
        )
    }
}

@Composable
private fun LevelUpBanner(points: Int, onChoose: (StatChoice) -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(top = 66.dp),
        contentAlignment = Alignment.TopCenter
    ) {
        Row(
            modifier = Modifier
                .clip(RoundedCornerShape(14.dp))
                .background(Color(0xEE0D0F14))
                .border(1.5.dp, SoulGold, RoundedCornerShape(14.dp))
                .padding(horizontal = 14.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                "ارتقای سطح (${PersianDigits.format(points)})!",
                style = MaterialTheme.typography.labelLarge,
                color = SoulGold
            )
            MiniChoice("+جان") { onChoose(StatChoice.VITALITY) }
            MiniChoice("+شمشیر") { onChoose(StatChoice.STRENGTH) }
            MiniChoice("+سایه") { onChoose(StatChoice.SHADOW) }
        }
    }
}

@Composable
private fun MiniChoice(text: String, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .height(36.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(ForgedSteel)
            .border(1.dp, SoulGold.copy(alpha = 0.7f), RoundedCornerShape(8.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(text, style = MaterialTheme.typography.labelSmall, color = MoonlitWhite, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun CenterModal(title: String, subtitle: String, content: @Composable () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xCC000000)),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .width(340.dp)
                .clip(RoundedCornerShape(18.dp))
                .background(CharcoalDepth)
                .border(1.5.dp, SteelBorder, RoundedCornerShape(18.dp))
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(title, style = MaterialTheme.typography.headlineMedium.copy(fontFamily = DisplayFontFamily), color = MoonlitWhite, textAlign = TextAlign.Center)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = AshMuted)
            content()
        }
    }
}

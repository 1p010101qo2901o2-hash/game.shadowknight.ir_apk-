package game.shadowknight.ir.ui

import androidx.activity.compose.BackHandler
import androidx.annotation.DrawableRes
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.LocalHospital
import androidx.compose.material.icons.filled.Login
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.MeetingRoom
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import game.shadowknight.ir.R
import game.shadowknight.ir.audio.ShadowSfx
import game.shadowknight.ir.data.PersianDigits
import game.shadowknight.ir.data.RelicWeapon
import game.shadowknight.ir.data.SaveState
import game.shadowknight.ir.data.ShadowTrinket
import game.shadowknight.ir.data.WorldCatalog
import game.shadowknight.ir.engine.BitmapBank
import game.shadowknight.ir.ui.theme.AshMuted
import game.shadowknight.ir.ui.theme.BoneSilver
import game.shadowknight.ir.ui.theme.CharcoalDepth
import game.shadowknight.ir.ui.theme.DisplayFontFamily
import game.shadowknight.ir.ui.theme.EarthBronze
import game.shadowknight.ir.ui.theme.ForgedSteel
import game.shadowknight.ir.ui.theme.HealthEmerald
import game.shadowknight.ir.ui.theme.MoonlitWhite
import game.shadowknight.ir.ui.theme.ObsidianVoid
import game.shadowknight.ir.ui.theme.SoulGold
import game.shadowknight.ir.ui.theme.SteelBorder
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.math.sin

private enum class VillageModal { NONE, BLACKSMITH, SHOP, ELDER }

private data class VillageDoor(
    val id: String,
    val centerX: Float,
    val halfWidth: Float,
    val icon: ImageVector,
    val accent: Color,
    val contentDesc: String
)

private val VILLAGE_DOORS = listOf(
    VillageDoor("forge", 0.16f, 0.10f, Icons.Default.Build, Color(0xFFF97316), "آهنگری"),
    VillageDoor("potion", 0.42f, 0.095f, Icons.Default.LocalHospital, HealthEmerald, "معجون‌فروشی"),
    VillageDoor("elder", 0.64f, 0.095f, Icons.Default.MenuBook, SoulGold, "محراب پیمان‌ها"),
    VillageDoor("portal", 0.87f, 0.10f, Icons.Default.Map, MoonlitWhite, "پورتال نقشه")
)

private val VILLAGE_RUN_FRAMES = intArrayOf(
    R.drawable.spr_hero_run1,
    R.drawable.spr_hero_run3,
    R.drawable.spr_hero_run4,
    R.drawable.spr_hero_run2,
    R.drawable.spr_hero_run5,
    R.drawable.spr_hero_run6
)

/**
 * Interactive dark-fantasy safe hub village (دهکده‌ی امن وانکون):
 * Walk physically up to each glowing storefront doorway (Blacksmith, Potion Shop,
 * Elder Shrine, World Map Portal) and press the right-side Enter button to step inside.
 * Joystick is ALWAYS on the physical LEFT; Enter button is ALWAYS on the physical RIGHT.
 */
@Composable
fun VillageHubScreen(
    roomName: String,
    save: SaveState,
    sfx: ShadowSfx,
    onUpdateSave: (SaveState) -> Unit,
    onOpenMap: () -> Unit,
    onQuickPlayNext: () -> Unit,
    onOpenChambers: () -> Unit,
    onSwitchRooms: () -> Unit
) {
    var activeModal by remember { mutableStateOf(VillageModal.NONE) }
    BackHandler {
        if (activeModal != VillageModal.NONE) activeModal = VillageModal.NONE
        else onSwitchRooms()
    }

    val resources = LocalContext.current.resources
    var knightX by remember { mutableFloatStateOf(0.50f) }
    var joyAxis by remember { mutableFloatStateOf(0f) }
    var facingRight by remember { mutableStateOf(true) }
    var runTime by remember { mutableFloatStateOf(0f) }
    var ambientTime by remember { mutableFloatStateOf(0f) }

    LaunchedEffect(Unit) {
        var lastNs = 0L
        while (true) {
            withFrameNanos { now ->
                if (lastNs != 0L) {
                    val dt = ((now - lastNs) / 1_000_000_000f).coerceIn(0f, 0.05f)
                    ambientTime += dt
                    if (activeModal == VillageModal.NONE) {
                        val dir = if (abs(joyAxis) > 0.08f) joyAxis else 0f
                        if (abs(dir) > 0.05f) {
                            facingRight = dir > 0f
                            knightX = (knightX + dir * 0.29f * dt).coerceIn(0.08f, 0.92f)
                            runTime += dt * (4.8f + 5.8f * abs(dir))
                        }
                    }
                }
                lastNs = now
            }
        }
    }

    fun openDoor(door: VillageDoor) {
        when (door.id) {
            "forge" -> { sfx.playClick(); activeModal = VillageModal.BLACKSMITH }
            "potion" -> { sfx.playClick(); activeModal = VillageModal.SHOP }
            "elder" -> { sfx.playClick(); activeModal = VillageModal.ELDER }
            "portal" -> { sfx.playPortal(); onOpenMap() }
        }
    }

    val nearDoor = VILLAGE_DOORS.firstOrNull { abs(knightX - it.centerX) <= it.halfWidth }
    val isMoving = abs(joyAxis) > 0.08f
    val nextStageId = WorldCatalog.nextRecommendedStageId(save)

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianVoid)
            .testTag("village_hub_screen")
    ) {
        val screenW = maxWidth
        val screenH = maxHeight

        // Illustrated village backdrop + glowing doorway beams + walkable Shadow Knight
        Canvas(modifier = Modifier.fillMaxSize()) {
            val bg = BitmapBank.get(resources, R.drawable.img_bg_village, 1280)
            if (bg != null) {
                val srcAspect = bg.width.toFloat() / bg.height.coerceAtLeast(1)
                val dstAspect = size.width / size.height.coerceAtLeast(1f)
                val w: Float
                val h: Float
                if (srcAspect > dstAspect) {
                    h = size.height
                    w = h * srcAspect
                } else {
                    w = size.width
                    h = w / srcAspect
                }
                drawImage(
                    image = bg,
                    dstOffset = IntOffset(((size.width - w) * 0.5f).roundToInt(), ((size.height - h) * 0.5f).roundToInt()),
                    dstSize = IntSize(w.roundToInt(), h.roundToInt()),
                    filterQuality = FilterQuality.Medium
                )
            }

            val glowBmp = BitmapBank.get(resources, R.drawable.spr_vfx_glow_blob, 192)
            val sparkBmp = BitmapBank.get(resources, R.drawable.spr_vfx_ember_drop, 64)

            // Warm forge flicker + rising ember sprites on left
            if (glowBmp != null) {
                val forgeAlpha = 0.28f + 0.08f * sin(ambientTime * 7f)
                val fr = size.height * 0.36f
                drawImage(
                    image = glowBmp,
                    dstOffset = IntOffset((size.width * 0.16f - fr).roundToInt(), (size.height * 0.62f - fr).roundToInt()),
                    dstSize = IntSize((fr * 2f).roundToInt(), (fr * 2f).roundToInt()),
                    alpha = forgeAlpha,
                    colorFilter = ColorFilter.tint(Color(0xFFF97316), BlendMode.Modulate),
                    filterQuality = FilterQuality.Medium
                )
            }
            if (sparkBmp != null) {
                for (i in 0 until 12) {
                    val fx = size.width * 0.14f + sin(ambientTime * 2.2f + i * 1.3f) * size.width * 0.06f
                    val fy = size.height * 0.78f - ((ambientTime * (42f + (i % 4) * 16f) + i * 37f) % (size.height * 0.55f))
                    val sw = (10f + (i % 3) * 4f).roundToInt()
                    val sh = (sw * 1.25f).roundToInt()
                    val col = if (i % 3 == 0) Color(0xFFFEF08A) else Color(0xFFF97316)
                    drawImage(
                        image = sparkBmp,
                        dstOffset = IntOffset((fx - sw * 0.5f).roundToInt(), (fy - sh * 0.5f).roundToInt()),
                        dstSize = IntSize(sw, sh),
                        alpha = 0.72f,
                        colorFilter = ColorFilter.tint(col, BlendMode.Modulate),
                        filterQuality = FilterQuality.Low
                    )
                }
            }

            // Potion stall emerald lantern glow & Elder shrine warm gold glow
            if (glowBmp != null) {
                val potionAlpha = 0.24f + 0.06f * sin(ambientTime * 4.5f + 1f)
                val pr = size.height * 0.26f
                drawImage(
                    image = glowBmp,
                    dstOffset = IntOffset((size.width * 0.42f - pr).roundToInt(), (size.height * 0.64f - pr).roundToInt()),
                    dstSize = IntSize((pr * 2f).roundToInt(), (pr * 2f).roundToInt()),
                    alpha = potionAlpha,
                    colorFilter = ColorFilter.tint(HealthEmerald, BlendMode.Modulate),
                    filterQuality = FilterQuality.Medium
                )
                val elderAlpha = 0.22f + 0.05f * sin(ambientTime * 3.2f + 2f)
                val er = size.height * 0.25f
                drawImage(
                    image = glowBmp,
                    dstOffset = IntOffset((size.width * 0.64f - er).roundToInt(), (size.height * 0.64f - er).roundToInt()),
                    dstSize = IntSize((er * 2f).roundToInt(), (er * 2f).roundToInt()),
                    alpha = elderAlpha,
                    colorFilter = ColorFilter.tint(SoulGold, BlendMode.Modulate),
                    filterQuality = FilterQuality.Medium
                )
            }

            val laneY = size.height * 0.86f

            // Painted soft doorway light beams & threshold halos on the cobblestone lane
            if (glowBmp != null) {
                VILLAGE_DOORS.forEach { door ->
                    val isNear = nearDoor?.id == door.id
                    val dx = size.width * door.centerX
                    val pulse = 0.5f + 0.5f * sin(ambientTime * 5f)
                    val beamW = size.width * (if (isNear) 0.14f else 0.09f)
                    val beamH = size.height * (if (isNear) 0.42f else 0.26f)
                    drawImage(
                        image = glowBmp,
                        dstOffset = IntOffset((dx - beamW * 0.5f).roundToInt(), (laneY - beamH * 0.88f).roundToInt()),
                        dstSize = IntSize(beamW.roundToInt(), beamH.roundToInt()),
                        alpha = if (isNear) 0.34f + pulse * 0.14f else 0.12f,
                        colorFilter = ColorFilter.tint(door.accent, BlendMode.Modulate),
                        filterQuality = FilterQuality.Low
                    )
                    // Soft threshold floor aura
                    val padW = beamW * 1.1f
                    val padH = 26f
                    drawImage(
                        image = glowBmp,
                        dstOffset = IntOffset((dx - padW * 0.5f).roundToInt(), (laneY - padH * 0.5f).roundToInt()),
                        dstSize = IntSize(padW.roundToInt(), padH.roundToInt()),
                        alpha = if (isNear) 0.65f else 0.26f,
                        colorFilter = ColorFilter.tint(door.accent, BlendMode.Modulate),
                        filterQuality = FilterQuality.Low
                    )
                }
            }

            // Gentle painted moonlight dust motes drifting across the village lane
            if (glowBmp != null) {
                for (i in 0 until 14) {
                    val mx = ((i * 151f + ambientTime * (12f + (i % 3) * 6f)) % size.width)
                    val my = ((i * 89f + sin(ambientTime + i) * 24f) % (size.height * 0.85f) + size.height * 0.85f) % (size.height * 0.85f)
                    val sz = (7 + (i % 2) * 4)
                    drawImage(
                        image = glowBmp,
                        dstOffset = IntOffset((mx - sz * 0.5f).roundToInt(), (my - sz * 0.5f).roundToInt()),
                        dstSize = IntSize(sz, sz),
                        alpha = 0.34f,
                        colorFilter = ColorFilter.tint(Color(0xFFE2E8F0), BlendMode.Modulate),
                        filterQuality = FilterQuality.Low
                    )
                }
            }

            // Walkable Shadow Knight sprite grounded on the cobblestone lane
            val footX = size.width * knightX
            val footY = laneY
            if (glowBmp != null) {
                val shW = (size.height * 0.16f).roundToInt()
                val shH = 22
                drawImage(
                    image = glowBmp,
                    dstOffset = IntOffset((footX - shW * 0.5f).roundToInt(), (footY - shH * 0.45f).roundToInt()),
                    dstSize = IntSize(shW, shH),
                    alpha = 0.62f,
                    colorFilter = ColorFilter.tint(Color.Black, BlendMode.Modulate),
                    filterQuality = FilterQuality.Low
                )
            }
            val sprRes = if (!isMoving) {
                R.drawable.spr_hero_idle
            } else {
                VILLAGE_RUN_FRAMES[runTime.toInt() % VILLAGE_RUN_FRAMES.size]
            }
            val bmp = BitmapBank.get(resources, sprRes, 512)
            if (bmp != null) {
                val drawH = size.height * 0.30f
                val drawW = drawH * (bmp.width.toFloat() / bmp.height.coerceAtLeast(1))
                val bob = if (isMoving) abs(sin(runTime * 1.05f)) * 4.5f else sin(ambientTime * 2.4f) * 2f
                val leanDeg = if (isMoving) (if (facingRight) 4.5f else -4.5f) * abs(joyAxis).coerceIn(0.3f, 1f) else 0f
                val left = footX - drawW * 0.5f
                val top = footY - drawH - bob
                withTransform({
                    rotate(leanDeg, pivot = Offset(footX, footY))
                    if (!facingRight) scale(-1f, 1f, pivot = Offset(footX, footY))
                }) {
                    drawImage(
                        image = bmp,
                        dstOffset = IntOffset(left.roundToInt(), top.roundToInt()),
                        dstSize = IntSize(drawW.roundToInt(), drawH.roundToInt()),
                        filterQuality = FilterQuality.Medium
                    )
                }
            }
        }

        // In-world floating icon signposts pinned directly above each storefront doorway (LTR coordinates)
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            Box(modifier = Modifier.fillMaxSize()) {
                VILLAGE_DOORS.forEach { door ->
                    val isNear = nearDoor?.id == door.id
                    val bobDp = if (isNear) (sin(ambientTime * 5.2f) * 4f).dp else 0.dp
                    val badgeSize = if (isNear) 46.dp else 36.dp
                    val xOff = screenW * door.centerX - badgeSize / 2f
                    val yOff = screenH * 0.44f + bobDp - badgeSize / 2f
                    Box(
                        modifier = Modifier
                            .offset(x = xOff, y = yOff)
                            .size(badgeSize)
                            .clip(CircleShape)
                            .background(if (isNear) Color(0xEB0B0D12) else Color(0xA608090C))
                            .border(
                                width = if (isNear) 2.2.dp else 1.dp,
                                color = if (isNear) door.accent else SteelBorder.copy(alpha = 0.65f),
                                shape = CircleShape
                            )
                            .clickable {
                                knightX = door.centerX
                                openDoor(door)
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = door.icon,
                            contentDescription = door.contentDesc,
                            tint = if (isNear) door.accent else BoneSilver.copy(alpha = 0.85f),
                            modifier = Modifier.size(if (isNear) 24.dp else 18.dp)
                        )
                    }
                }
            }
        }

        // Minimal icon-badged top HUD bar + always-visible mission banner
        val (missionTitle, missionDesc) = WorldCatalog.elderGuidanceFa(save)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.TopCenter)
                .safeDrawingPadding()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color(0xCE08090C))
                        .border(1.dp, SteelBorder, RoundedCornerShape(12.dp))
                        .padding(horizontal = 12.dp, vertical = 7.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = roomName,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = BoneSilver,
                        maxLines = 1
                    )
                    HudIconChip(Icons.Default.Star, PersianDigits.format(save.level), MoonlitWhite)
                    HudIconChip(Icons.Default.AutoAwesome, PersianDigits.format(save.soulShards), SoulGold)
                    HudIconChip(Icons.Default.LocalHospital, PersianDigits.format(save.potions), HealthEmerald)
                    HudIconChip(Icons.Default.Shield, "${PersianDigits.format(save.unlockedRelics.size)}/۴", EarthBronze)
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = { sfx.playPortal(); onQuickPlayNext() },
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(if (nextStageId == "shadow_altar") SoulGold else MoonlitWhite)
                            .border(1.5.dp, Color(0xFF0A0C10), CircleShape)
                            .testTag("village_quick_play_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Default.PlayArrow,
                            contentDescription = "ادامه‌ی بازی",
                            tint = ObsidianVoid,
                            modifier = Modifier.size(28.dp)
                        )
                    }
                    IconButton(
                        onClick = { sfx.playClick(); onOpenChambers() },
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(Color(0xD2101216))
                            .border(1.dp, SteelBorder, CircleShape)
                            .testTag("village_chambers_btn")
                    ) {
                        Icon(Icons.Default.Groups, contentDescription = "تالار ارواح و برج", tint = BoneSilver)
                    }
                    IconButton(
                        onClick = { sfx.playClick(); onSwitchRooms() },
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(Color(0xD2101216))
                            .border(1.dp, SteelBorder, CircleShape)
                            .testTag("village_switch_rooms_btn")
                    ) {
                        Icon(Icons.Default.MeetingRoom, contentDescription = "اتاق‌های بازی", tint = BoneSilver)
                    }
                }
            }

            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color(0xC6080A0E))
                    .border(1.dp, SoulGold.copy(alpha = 0.55f), RoundedCornerShape(10.dp))
                    .clickable { sfx.playPortal(); onQuickPlayNext() }
                    .padding(horizontal = 10.dp, vertical = 5.dp)
                    .testTag("village_mission_banner"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(Icons.Default.PlayArrow, contentDescription = null, tint = SoulGold, modifier = Modifier.size(14.dp))
                Text(
                    text = "ماموریت فعلی: $missionTitle — $missionDesc",
                    fontSize = 11.sp,
                    color = MoonlitWhite,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1
                )
            }
        }

        // Bottom controls ALWAYS in physical LTR: LEFT = Pro Joystick, RIGHT = Walk-up Enter icon button
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.BottomCenter)
                    .safeDrawingPadding()
                    .padding(horizontal = 18.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom
            ) {
                ProShadowJoystick(
                    sizeDp = 122.dp,
                    onAxisChanged = { joyAxis = it }
                )

                // Single physical-RIGHT context Enter door button (lights up when standing in front of a shop)
                val activeDoor = nearDoor
                val btnScale by animateFloatAsState(
                    targetValue = if (activeDoor != null) 1.04f else 0.90f,
                    animationSpec = tween(160),
                    label = "enter_scale"
                )
                Box(
                    modifier = Modifier
                        .padding(bottom = 8.dp)
                        .size(76.dp)
                        .graphicsLayer { scaleX = btnScale; scaleY = btnScale }
                        .clip(CircleShape)
                        .background(
                            if (activeDoor != null) {
                                Brush.radialGradient(listOf(Color(0xFFF8FAFC), Color(0xFFCBD5E1)))
                            } else {
                                Brush.radialGradient(listOf(Color(0x99161922), Color(0xAA07080B)))
                            }
                        )
                        .border(
                            width = if (activeDoor != null) 2.8.dp else 1.4.dp,
                            color = activeDoor?.accent ?: SteelBorder.copy(alpha = 0.45f),
                            shape = CircleShape
                        )
                        .clickable(enabled = activeDoor != null) {
                            activeDoor?.let { openDoor(it) }
                        }
                        .testTag("village_interact_prompt"),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = activeDoor?.icon ?: Icons.Default.Login,
                        contentDescription = activeDoor?.contentDesc ?: "ورود به مغازه",
                        tint = if (activeDoor != null) ObsidianVoid else AshMuted.copy(alpha = 0.45f),
                        modifier = Modifier.size(34.dp)
                    )
                }
            }
        }

        // Full-bleed illustrated interior modals for each walk-up storefront
        when (activeModal) {
            VillageModal.BLACKSMITH -> BlacksmithModal(
                save = save,
                onUpgradeSword = {
                    if (save.soulShards >= save.swordUpgradeCost) {
                        sfx.playLevelUp()
                        onUpdateSave(save.copy(soulShards = save.soulShards - save.swordUpgradeCost, swordUpgrade = save.swordUpgrade + 1))
                    }
                },
                onUpgradeArmor = {
                    if (save.soulShards >= save.armorUpgradeCost) {
                        sfx.playLevelUp()
                        onUpdateSave(save.copy(soulShards = save.soulShards - save.armorUpgradeCost, armorUpgrade = save.armorUpgrade + 1))
                    }
                },
                onSelectTrinket = { trinket ->
                    if (trinket in save.unlockedTrinkets) {
                        sfx.playClick()
                        onUpdateSave(save.copy(equippedTrinket = if (save.equippedTrinket == trinket) null else trinket))
                    } else if (save.soulShards >= trinket.costShards) {
                        sfx.playLevelUp()
                        onUpdateSave(
                            save.copy(
                                soulShards = save.soulShards - trinket.costShards,
                                unlockedTrinkets = save.unlockedTrinkets + trinket,
                                equippedTrinket = trinket
                            )
                        )
                    }
                },
                onClose = { activeModal = VillageModal.NONE }
            )
            VillageModal.SHOP -> MerchantModal(
                save = save,
                onBuyPotion = {
                    if (save.soulShards >= 30) {
                        sfx.playChest()
                        onUpdateSave(save.copy(soulShards = save.soulShards - 30, potions = save.potions + 1))
                    }
                },
                onClose = { activeModal = VillageModal.NONE }
            )
            VillageModal.ELDER -> ElderModal(
                save = save,
                onClaimContract = { c ->
                    if (c.id !in save.claimedContracts && c.progress(save) >= c.target) {
                        sfx.playLevelUp()
                        onUpdateSave(
                            save.copy(
                                soulShards = save.soulShards + c.rewardShards,
                                potions = save.potions + c.rewardPotions,
                                claimedContracts = save.claimedContracts + c.id
                            )
                        )
                    }
                },
                onClose = { activeModal = VillageModal.NONE }
            )
            VillageModal.NONE -> Unit
        }
    }
}

@Composable
private fun HudIconChip(icon: ImageVector, value: String, tint: Color) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(16.dp))
        Text(
            text = value,
            fontSize = 12.sp,
            fontWeight = FontWeight.ExtraBold,
            color = tint
        )
    }
}


@Composable
private fun BlacksmithModal(
    save: SaveState,
    onUpgradeSword: () -> Unit,
    onUpgradeArmor: () -> Unit,
    onSelectTrinket: (ShadowTrinket) -> Unit,
    onClose: () -> Unit
) {
    IllustratedShopDialog(
        backdropRes = R.drawable.img_room_forge,
        title = "آهنگری و طلسم‌ها",
        accent = Color(0xFFF97316),
        shards = save.soulShards,
        onClose = onClose
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                ShopActionCard(
                    icon = Icons.Default.Build,
                    title = "شمشیر +${PersianDigits.format(save.swordUpgrade)}",
                    stat = "آسیب ${PersianDigits.format(save.swordDamage)} (+۱۱)",
                    cost = save.swordUpgradeCost,
                    accent = EarthBronze,
                    canAfford = save.soulShards >= save.swordUpgradeCost,
                    modifier = Modifier.weight(1f),
                    buttonTestTag = "shop_upgrade_sword_btn",
                    onClick = onUpgradeSword
                )
                ShopActionCard(
                    icon = Icons.Default.Shield,
                    title = "زره +${PersianDigits.format(save.armorUpgrade)}",
                    stat = "دفاع ${PersianDigits.format(save.armorDefensePercent)}٪ (+۶٪) • جان ${PersianDigits.format(save.maxHp)}",
                    cost = save.armorUpgradeCost,
                    accent = BoneSilver,
                    canAfford = save.soulShards >= save.armorUpgradeCost,
                    modifier = Modifier.weight(1f),
                    buttonTestTag = "shop_upgrade_armor_btn",
                    onClick = onUpgradeArmor
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                ShadowTrinket.entries.forEach { t ->
                    val owned = t in save.unlockedTrinkets
                    val active = save.equippedTrinket == t
                    val affordable = save.soulShards >= t.costShards
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (active) Color(0xE01A1F29) else Color(0xC80C0E14))
                            .border(
                                width = if (active) 1.8.dp else 1.dp,
                                color = if (active) t.accent else if (owned) BoneSilver.copy(alpha = 0.45f) else SteelBorder,
                                shape = RoundedCornerShape(10.dp)
                            )
                            .clickable(enabled = owned || affordable) { onSelectTrinket(t) }
                            .padding(horizontal = 8.dp, vertical = 7.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = t.nameFa,
                            color = if (active) t.accent else MoonlitWhite,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.ExtraBold,
                            maxLines = 1
                        )
                        Text(
                            text = t.effectFa,
                            color = BoneSilver,
                            fontSize = 9.sp,
                            maxLines = 2,
                            lineHeight = 12.sp
                        )
                        Text(
                            text = when {
                                active -> "فعال ✓"
                                owned -> "نصب"
                                else -> "${PersianDigits.format(t.costShards)} روح"
                            },
                            color = when {
                                active -> HealthEmerald
                                owned -> MoonlitWhite
                                affordable -> SoulGold
                                else -> AshMuted
                            },
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MerchantModal(save: SaveState, onBuyPotion: () -> Unit, onClose: () -> Unit) {
    IllustratedShopDialog(
        backdropRes = R.drawable.img_shop_potion,
        title = "معجون‌فروشی",
        accent = HealthEmerald,
        shards = save.soulShards,
        onClose = onClose
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            ShopActionCard(
                icon = Icons.Default.Favorite,
                title = "معجون جان (×${PersianDigits.format(save.potions)})",
                stat = "+۵۵٪ HP",
                cost = 30,
                accent = HealthEmerald,
                canAfford = save.soulShards >= 30,
                modifier = Modifier.fillMaxWidth(),
                onClick = onBuyPotion
            )
        }
    }
}

@Composable
private fun ElderModal(
    save: SaveState,
    onClaimContract: (game.shadowknight.ir.data.BountyContractDef) -> Unit,
    onClose: () -> Unit
) {
    val (title, _) = WorldCatalog.elderGuidanceFa(save)
    IllustratedShopDialog(
        backdropRes = R.drawable.img_shop_shrine,
        title = "لوح پیمان‌های شکار • اهداف",
        accent = SoulGold,
        shards = save.soulShards,
        onClose = onClose
    ) {
        Text(title, style = MaterialTheme.typography.labelMedium, color = BoneSilver)
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
            RelicWeapon.entries.forEach { relic ->
                val owned = relic in save.unlockedRelics
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(8.dp))
                        .background(Color(0xD60B0D12))
                        .border(1.dp, if (owned) relic.accent else SteelBorder.copy(alpha = 0.4f), RoundedCornerShape(8.dp))
                        .padding(4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Image(
                        painter = painterResource(relic.iconRes),
                        contentDescription = relic.nameFa,
                        contentScale = ContentScale.Crop,
                        alpha = if (owned) 1f else 0.25f,
                        modifier = Modifier.size(26.dp).clip(RoundedCornerShape(6.dp))
                    )
                    Text(
                        text = if (owned) relic.elementFa else "—",
                        fontSize = 10.sp,
                        color = if (owned) relic.accent else AshMuted,
                        maxLines = 1
                    )
                }
            }
        }
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .height(142.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            WorldCatalog.contracts.forEach { c ->
                val cur = c.progress(save).coerceAtMost(c.target)
                val claimed = c.id in save.claimedContracts
                val ready = !claimed && cur >= c.target
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color(0xDD0A0C12))
                        .border(
                            1.dp,
                            when {
                                ready -> SoulGold
                                claimed -> HealthEmerald.copy(alpha = 0.45f)
                                else -> SteelBorder.copy(alpha = 0.45f)
                            },
                            RoundedCornerShape(10.dp)
                        )
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(c.titleFa, fontSize = 11.sp, color = if (claimed) AshMuted else MoonlitWhite, fontWeight = FontWeight.Bold, maxLines = 1)
                        val potTxt = if (c.rewardPotions > 0) " • +${PersianDigits.format(c.rewardPotions)} معجون" else ""
                        Text(
                            text = "${PersianDigits.format(cur)}/${PersianDigits.format(c.target)}  •  +${PersianDigits.format(c.rewardShards)} روح$potTxt",
                            fontSize = 10.sp,
                            color = if (ready) SoulGold else AshMuted
                        )
                    }
                    when {
                        claimed -> Text("✓", color = HealthEmerald, fontWeight = FontWeight.ExtraBold, fontSize = 14.sp)
                        ready -> Button(
                            onClick = { onClaimContract(c) },
                            colors = ButtonDefaults.buttonColors(containerColor = SoulGold, contentColor = ObsidianVoid),
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier.height(32.dp)
                        ) {
                            Text("دریافت", fontSize = 10.sp, fontWeight = FontWeight.ExtraBold)
                        }
                        else -> Text(
                            text = "${PersianDigits.format((cur * 100 / c.target.coerceAtLeast(1)))}٪",
                            fontSize = 10.sp,
                            color = BoneSilver,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun IllustratedShopDialog(
    @DrawableRes backdropRes: Int,
    title: String,
    accent: Color,
    shards: Int,
    onClose: () -> Unit,
    content: @Composable () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xCC000000))
            .clickable(onClick = onClose)
            .safeDrawingPadding()
            .padding(18.dp),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .width(500.dp)
                .height(300.dp)
                .clip(RoundedCornerShape(20.dp))
                .background(CharcoalDepth)
                .border(1.8.dp, accent.copy(alpha = 0.8f), RoundedCornerShape(20.dp))
                .clickable(enabled = false) {}
        ) {
            // Full-bleed illustrated shop interior art
            Image(
                painter = painterResource(backdropRes),
                contentDescription = title,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            // Dramatic dark gradient so foreground upgrade cards read effortlessly
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            listOf(Color(0xBA040508), Color(0x40040508), Color(0xEC040508))
                        )
                    )
            )
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.headlineSmall.copy(fontFamily = DisplayFontFamily),
                        color = MoonlitWhite
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(9.dp))
                                .background(Color(0xD8080A0E))
                                .border(1.dp, SoulGold.copy(alpha = 0.7f), RoundedCornerShape(9.dp))
                                .padding(horizontal = 10.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = SoulGold, modifier = Modifier.size(14.dp))
                            Text(PersianDigits.format(shards), color = SoulGold, fontWeight = FontWeight.ExtraBold, fontSize = 12.sp)
                        }
                        IconButton(
                            onClick = onClose,
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(Color(0xD80A0C10))
                                .border(1.dp, SteelBorder, CircleShape)
                        ) {
                            Icon(Icons.Default.Close, contentDescription = "بستن", tint = MoonlitWhite, modifier = Modifier.size(18.dp))
                        }
                    }
                }
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    content()
                }
            }
        }
    }
}

@Composable
private fun ShopActionCard(
    icon: ImageVector,
    title: String,
    stat: String,
    cost: Int,
    accent: Color,
    canAfford: Boolean,
    modifier: Modifier = Modifier,
    buttonTestTag: String? = null,
    onClick: () -> Unit
) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(Color(0xDE0A0C12))
            .border(1.2.dp, if (canAfford) accent.copy(alpha = 0.8f) else SteelBorder.copy(alpha = 0.45f), RoundedCornerShape(14.dp))
            .padding(horizontal = 12.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            modifier = Modifier.weight(1f),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(ForgedSteel)
                    .border(1.dp, accent.copy(alpha = 0.7f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(20.dp))
            }
            Column {
                Text(title, style = MaterialTheme.typography.labelLarge, color = MoonlitWhite, fontWeight = FontWeight.ExtraBold, maxLines = 1)
                Text(stat, fontSize = 10.sp, color = accent, fontWeight = FontWeight.Bold, maxLines = 2)
            }
        }
        Spacer(Modifier.width(6.dp))
        Button(
            onClick = onClick,
            enabled = canAfford,
            shape = RoundedCornerShape(10.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = accent,
                contentColor = ObsidianVoid,
                disabledContainerColor = CharcoalDepth,
                disabledContentColor = AshMuted
            ),
            modifier = Modifier
                .height(48.dp)
                .let { m -> if (buttonTestTag != null) m.testTag(buttonTestTag) else m }
        ) {
            Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(14.dp))
            Spacer(Modifier.width(3.dp))
            Text(PersianDigits.format(cost), fontWeight = FontWeight.ExtraBold, fontSize = 12.sp)
        }
    }
}

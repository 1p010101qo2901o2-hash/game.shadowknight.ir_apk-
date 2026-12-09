package game.shadowknight.ir.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MeetingRoom
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.sin
import game.shadowknight.ir.R
import game.shadowknight.ir.data.PersianDigits
import game.shadowknight.ir.data.RealmDef
import game.shadowknight.ir.data.SaveState
import game.shadowknight.ir.data.WorldCatalog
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

@Composable
fun TitleScreen(
    onOpenRooms: () -> Unit
) {
    var animTime by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(Unit) {
        var lastNs = 0L
        while (true) {
            withFrameNanos { now ->
                if (lastNs != 0L) {
                    animTime += ((now - lastNs) / 1_000_000_000f).coerceIn(0f, 0.05f)
                }
                lastNs = now
            }
        }
    }
    val kenBurnsScale = 1.03f + 0.025f * sin(animTime * 0.35f)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianVoid)
            .testTag("title_screen")
    ) {
        // Full-bleed new Shadow Knight title art with slow cinematic breathing motion (ZERO purple)
        Image(
            painter = painterResource(R.drawable.img_sk_title),
            contentDescription = "شوالیه‌ی سایه",
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    scaleX = kenBurnsScale
                    scaleY = kenBurnsScale
                }
        )
        // Balanced radial center dark scrim so centered title & button pop sharply while art breathes around edges
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.radialGradient(
                        colorStops = arrayOf(
                            0.0f to Color(0xBA050507),
                            0.42f to Color(0x96050507),
                            0.78f to Color(0x46050507),
                            1.0f to Color(0xAA040406)
                        )
                    )
                )
        )
        // Subtle vertical vignette for theatrical depth
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(Color(0x66040406), Color.Transparent, Color(0x88040406))
                    )
                )
        )

        Column(
            modifier = Modifier
                .align(Alignment.Center)
                .safeDrawingPadding()
                .padding(horizontal = 24.dp, vertical = 12.dp)
                .width(308.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "شوالیه‌ی سایه",
                style = MaterialTheme.typography.displayLarge.copy(
                    fontFamily = DisplayFontFamily,
                    fontSize = 52.sp,
                    shadow = Shadow(
                        color = Color(0xE6000000),
                        offset = Offset(0f, 5f),
                        blurRadius = 18f
                    )
                ),
                color = MoonlitWhite,
                modifier = Modifier.testTag("title_game_name")
            )
            // Metallic razor divider line
            Box(
                modifier = Modifier
                    .width(216.dp)
                    .height(2.dp)
                    .background(Brush.horizontalGradient(listOf(Color.Transparent, MoonlitWhite, Color.Transparent)))
            )

            Spacer(Modifier.height(10.dp))

            // Single centered primary button: اتاق‌های بازی (no settings, no extra clutter)
            Button(
                onClick = onOpenRooms,
                colors = ButtonDefaults.buttonColors(containerColor = MoonlitWhite, contentColor = ObsidianVoid),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(60.dp)
                    .border(1.5.dp, Color(0xFFFFFFFF), RoundedCornerShape(16.dp))
                    .testTag("btn_open_rooms")
            ) {
                Icon(Icons.Default.MeetingRoom, contentDescription = null, modifier = Modifier.size(24.dp))
                Spacer(Modifier.width(10.dp))
                Text(
                    text = "اتاق‌های بازی",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.ExtraBold
                )
            }
        }
    }
}

@Composable
fun WorldMapScreen(
    save: SaveState,
    onSelectStage: (String) -> Unit,
    onEnterAltar: () -> Unit,
    onBackToVillage: () -> Unit
) {
    BackHandler { onBackToVillage() }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianVoid)
            .safeDrawingPadding()
            .testTag("world_map_screen")
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "نقشه‌ی سرزمین‌ها",
                        style = MaterialTheme.typography.displaySmall.copy(fontFamily = DisplayFontFamily),
                        color = MoonlitWhite
                    )
                    val compPct = save.completionPercent(WorldCatalog.stages.size, WorldCatalog.totalStoryChests)
                    val (curMission, curDetail) = WorldCatalog.elderGuidanceFa(save)
                    Text(
                        text = "پیشرفت کل: ${PersianDigits.format(compPct)}٪ • سلاح‌ها: ${PersianDigits.format(save.unlockedRelics.size)}/۴ • صندوق: ${PersianDigits.format(save.openedChests.size)}/${PersianDigits.format(WorldCatalog.totalStoryChests)} • روح: ${PersianDigits.format(save.soulShards)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = SoulGold
                    )
                    Text(
                        text = "ماموریت فعلی: $curMission — $curDetail",
                        fontSize = 11.sp,
                        color = BoneSilver,
                        maxLines = 1
                    )
                }
                OutlinedButton(
                    onClick = onBackToVillage,
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("map_back_village_btn")
                ) {
                    Text("بازگشت به دهکده", color = BoneSilver)
                }
            }

            // Horizontal scrolling realm cards
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                WorldCatalog.realms.forEach { realm ->
                    RealmCard(
                        realm = realm,
                        save = save,
                        onSelectStage = onSelectStage,
                        onEnterAltar = onEnterAltar
                    )
                }
            }
        }
    }
}

@Composable
private fun RealmCard(
    realm: RealmDef,
    save: SaveState,
    onSelectStage: (String) -> Unit,
    onEnterAltar: () -> Unit
) {
    val unlocked = WorldCatalog.isRealmUnlocked(realm, save)
    val accent = realm.relic?.accent ?: MoonlitWhite
    val relicOwned = realm.relic != null && realm.relic in save.unlockedRelics

    Column(
        modifier = Modifier
            .width(260.dp)
            .fillMaxHeight()
            .clip(RoundedCornerShape(16.dp))
            .background(CharcoalDepth)
            .border(if (unlocked) 1.5.dp else 1.dp, if (unlocked) accent.copy(alpha = 0.65f) else SteelBorder.copy(alpha = 0.4f), RoundedCornerShape(16.dp))
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(106.dp)
        ) {
            Image(
                painter = painterResource(realm.bgRes),
                contentDescription = realm.nameFa,
                contentScale = ContentScale.Crop,
                alpha = if (unlocked) 1f else 0.35f,
                modifier = Modifier.fillMaxSize()
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Brush.verticalGradient(listOf(Color(0x22060608), Color(0xCC101216))))
            )
            Text(
                text = "${realm.chapterFa} • ${realm.locationFa}",
                style = MaterialTheme.typography.labelSmall,
                color = if (unlocked) accent else AshMuted,
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(10.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(Color(0xC0060608))
                    .padding(horizontal = 8.dp, vertical = 3.dp)
            )
            if (realm.relic != null) {
                Image(
                    painter = painterResource(realm.relic.iconRes),
                    contentDescription = realm.relic.nameFa,
                    contentScale = ContentScale.Crop,
                    alpha = if (relicOwned) 1f else 0.45f,
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(8.dp)
                        .size(38.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .border(1.dp, if (relicOwned) accent else SteelBorder, RoundedCornerShape(8.dp))
                )
            }
            Text(
                text = realm.nameFa,
                style = MaterialTheme.typography.headlineSmall,
                color = if (unlocked) MoonlitWhite else AshMuted,
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(10.dp)
            )
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = realm.summaryFa,
                style = MaterialTheme.typography.bodySmall,
                color = AshMuted,
                maxLines = 2
            )
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (realm.id == "realm_altar") {
                    Button(
                        onClick = onEnterAltar,
                        enabled = unlocked,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MoonlitWhite,
                            contentColor = ObsidianVoid,
                            disabledContainerColor = ForgedSteel,
                            disabledContentColor = AshMuted
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("stage_btn_shadow_altar")
                    ) {
                        Text(
                            text = if (unlocked) "احضار لشکر سایه" else "نیاز به هر ۴ سلاح",
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                } else {
                    realm.stageIds.forEach { stageId ->
                        val st = WorldCatalog.stageById(stageId)
                        val stOpen = WorldCatalog.isStageUnlocked(stageId, save)
                        val cleared = stageId in save.clearedStages
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(42.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (stOpen) ForgedSteel else Color(0xFF0D0F13))
                                .border(
                                    1.dp,
                                    when {
                                        cleared -> HealthEmerald.copy(alpha = 0.7f)
                                        stOpen -> accent.copy(alpha = 0.6f)
                                        else -> SteelBorder.copy(alpha = 0.35f)
                                    },
                                    RoundedCornerShape(10.dp)
                                )
                                .clickable(enabled = stOpen) { onSelectStage(stageId) }
                                .padding(horizontal = 10.dp)
                                .testTag("stage_btn_$stageId"),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = st.nameFa,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (stOpen) MoonlitWhite else AshMuted,
                                    maxLines = 1
                                )
                                val stChestsOpen = st.chests.count { it.id in save.openedChests }
                                val chestSuffix = if (st.chests.isNotEmpty()) {
                                    " • صندوق ${PersianDigits.format(stChestsOpen)}/${PersianDigits.format(st.chests.size)}"
                                } else ""
                                Text(
                                    text = "${st.objectiveFa.ifBlank { st.subtitleFa }}$chestSuffix",
                                    fontSize = 10.sp,
                                    maxLines = 1,
                                    color = when {
                                        st.realmId == "realm_trials" && stOpen -> Color(0xFFEF4444)
                                        st.realmId == "realm_dungeons" && stOpen -> SoulGold
                                        st.isBossStage && stOpen -> EarthBronze
                                        else -> AshMuted
                                    }
                                )
                            }
                            Icon(
                                imageVector = when {
                                    cleared -> Icons.Default.CheckCircle
                                    stOpen -> Icons.Default.PlayArrow
                                    else -> Icons.Default.Lock
                                },
                                contentDescription = null,
                                tint = when {
                                    cleared -> HealthEmerald
                                    stOpen -> MoonlitWhite
                                    else -> AshMuted
                                },
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

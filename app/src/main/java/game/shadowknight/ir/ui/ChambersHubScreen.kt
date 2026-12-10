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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Whatshot
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import game.shadowknight.ir.R
import game.shadowknight.ir.audio.ShadowSfx
import game.shadowknight.ir.data.EnemyKind
import game.shadowknight.ir.data.PersianDigits
import game.shadowknight.ir.data.RelicWeapon
import game.shadowknight.ir.data.SaveState
import game.shadowknight.ir.ui.theme.AshMuted
import game.shadowknight.ir.ui.theme.BoneSilver
import game.shadowknight.ir.ui.theme.DisplayFontFamily
import game.shadowknight.ir.ui.theme.EarthBronze
import game.shadowknight.ir.ui.theme.ForgedSteel
import game.shadowknight.ir.ui.theme.HealthEmerald
import game.shadowknight.ir.ui.theme.MoonlitWhite
import game.shadowknight.ir.ui.theme.ObsidianVoid
import game.shadowknight.ir.ui.theme.SoulGold
import game.shadowknight.ir.ui.theme.SteelBorder

private enum class ChamberTab(val labelFa: String, val icon: ImageVector, val bgRes: Int) {
    VAULT("ارواح شمشیر", Icons.Default.Groups, R.drawable.img_room_vault),
    RELICS("چهار سلاح", Icons.Default.Shield, R.drawable.img_room_relics),
    TOWER("برج بی‌پایان", Icons.Default.Whatshot, R.drawable.img_room_tower),
    FORGE("آهنگری", Icons.Default.Build, R.drawable.img_room_forge)
}

/**
 * Illustrated "اتاق‌ها" (Chambers) hub — minimal text, rich full-bleed dark-fantasy art:
 * 1. Shadow Blade Soul Vault (all enemies & bosses trapped in your sword + army upgrades)
 * 2. Hall of 4 Legendary Tianshang Weapons (+ story cutscene replay)
 * 3. Endless Shadow Tower (infinite replayable floors with bosses every 3 floors)
 * 4. Blacksmith Forge & Quick Shop
 */
@Composable
fun ChambersHubScreen(
    save: SaveState,
    sfx: ShadowSfx,
    onUpdateSave: (SaveState) -> Unit,
    onStartTowerFloor: (Int) -> Unit,
    onEnterVillage: () -> Unit,
    onReplayCutscene: (CutsceneKind) -> Unit,
    onBack: () -> Unit
) {
    BackHandler { onBack() }
    var tab by remember { mutableStateOf(ChamberTab.VAULT) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianVoid)
            .testTag("chambers_screen")
    ) {
        // Full-bleed illustrated chamber backdrop
        Image(
            painter = painterResource(tab.bgRes),
            contentDescription = tab.labelFa,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(Color(0xB8050608), Color(0x44050608), Color(0xD8050608))
                    )
                )
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .padding(horizontal = 18.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Top bar: Back + Room Switch Tabs + Soul Shards
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    OutlinedButton(
                        onClick = { sfx.playClick(); onBack() },
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.height(44.dp).testTag("chambers_back_btn")
                    ) {
                        Text("بازگشت", color = MoonlitWhite, style = MaterialTheme.typography.labelLarge)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        ChamberTab.entries.forEach { t ->
                            val selected = t == tab
                            Row(
                                modifier = Modifier
                                    .height(44.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(if (selected) MoonlitWhite else Color(0xC80D0F14))
                                    .border(1.dp, if (selected) MoonlitWhite else SteelBorder, RoundedCornerShape(10.dp))
                                    .clickable { sfx.playClick(); tab = t }
                                    .padding(horizontal = 12.dp)
                                    .testTag("chamber_tab_${t.name.lowercase()}"),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = t.icon,
                                    contentDescription = t.labelFa,
                                    tint = if (selected) ObsidianVoid else BoneSilver,
                                    modifier = Modifier.size(17.dp)
                                )
                                Text(
                                    text = t.labelFa,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (selected) ObsidianVoid else MoonlitWhite,
                                    fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.Medium
                                )
                            }
                        }
                    }
                }

                // Compact shard counter pill
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color(0xD80A0C10))
                        .border(1.dp, SoulGold.copy(alpha = 0.7f), RoundedCornerShape(10.dp))
                        .padding(horizontal = 12.dp, vertical = 7.dp)
                ) {
                    Text(
                        text = "روح: ${PersianDigits.format(save.soulShards)}",
                        style = MaterialTheme.typography.labelLarge,
                        color = SoulGold,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
            }

            // Chamber main visual body
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .padding(vertical = 10.dp),
                contentAlignment = Alignment.BottomCenter
            ) {
                when (tab) {
                    ChamberTab.VAULT -> ShadowVaultBody(save, sfx, onUpdateSave)
                    ChamberTab.RELICS -> RelicHallBody(save, sfx, onReplayCutscene)
                    ChamberTab.TOWER -> EndlessTowerBody(save, sfx, onStartTowerFloor)
                    ChamberTab.FORGE -> QuickForgeBody(save, sfx, onUpdateSave, onEnterVillage)
                }
            }
        }
    }
}

@Composable
private fun ShadowVaultBody(save: SaveState, sfx: ShadowSfx, onUpdateSave: (SaveState) -> Unit) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Horizontal gallery of all captured shadow silhouettes trapped in the Shadow Sword
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            EnemyKind.entries.forEach { kind ->
                val count = save.capturedShadows[kind] ?: 0
                val owned = count > 0
                Column(
                    modifier = Modifier
                        .width(108.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(if (owned) Color(0xDA0B0D12) else Color(0x9906070A))
                        .border(
                            width = if (owned && kind.isBoss) 1.8.dp else 1.dp,
                            color = when {
                                owned && kind.isBoss -> EarthBronze
                                owned -> MoonlitWhite.copy(alpha = 0.75f)
                                else -> SteelBorder.copy(alpha = 0.35f)
                            },
                            shape = RoundedCornerShape(14.dp)
                        )
                        .padding(8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(66.dp)
                            .clip(RoundedCornerShape(10.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Image(
                            painter = painterResource(if (kind.isBoss) kind.portraitRes else kind.spriteRes),
                            contentDescription = kind.nameFa,
                            contentScale = if (kind.isBoss) ContentScale.Crop else ContentScale.Fit,
                            colorFilter = when {
                                kind.isBoss && owned -> null
                                kind.isBoss -> ColorFilter.tint(Color(0xCC040406), BlendMode.SrcAtop)
                                owned -> ColorFilter.tint(Color(0xD2050609), BlendMode.SrcAtop)
                                else -> ColorFilter.tint(Color(0xF0030305), BlendMode.SrcAtop)
                            },
                            modifier = Modifier.fillMaxSize()
                        )
                        if (!owned) {
                            Icon(Icons.Default.Lock, contentDescription = null, tint = AshMuted.copy(alpha = 0.6f), modifier = Modifier.size(20.dp))
                        } else {
                            Box(
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(MoonlitWhite)
                                    .padding(horizontal = 5.dp, vertical = 1.dp)
                            ) {
                                Text(
                                    text = "×${PersianDigits.format(count)}",
                                    fontSize = 10.sp,
                                    color = ObsidianVoid,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }
                        }
                    }
                    Text(
                        text = kind.nameFa.substringBefore(" ("),
                        style = MaterialTheme.typography.labelSmall,
                        color = if (owned) MoonlitWhite else AshMuted,
                        maxLines = 1,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }

        // Compact upgrade bar for Own Shadow Twin duration & power + sealed soul status
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(Color(0xDE080A0F))
                .border(1.dp, SteelBorder, RoundedCornerShape(14.dp))
                .padding(horizontal = 14.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = "ارواح مهرشده در شمشیر: ${PersianDigits.format(save.totalCapturedShadows)}",
                    style = MaterialTheme.typography.titleSmall,
                    color = MoonlitWhite,
                    fontWeight = FontWeight.ExtraBold
                )
                Text(
                    text = "احضار کل لشکر سایه در محراب پایانی (پس از ۴ سلاح)",
                    fontSize = 10.sp,
                    color = AshMuted
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                val canFury = save.soulShards >= save.shadowCapUpgradeCost
                Button(
                    onClick = {
                        sfx.playLevelUp()
                        onUpdateSave(
                            save.copy(
                                soulShards = save.soulShards - save.shadowCapUpgradeCost,
                                shadowCapacityLevel = save.shadowCapacityLevel + 1
                            )
                        )
                    },
                    enabled = canFury,
                    colors = ButtonDefaults.buttonColors(containerColor = MoonlitWhite, contentColor = ObsidianVoid),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Text(
                        text = "توان سایه (۳ث) +۲۵٪ • ${PersianDigits.format(save.shadowCapUpgradeCost)}",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
                val canPow = save.soulShards >= save.shadowPowUpgradeCost
                Button(
                    onClick = {
                        sfx.playLevelUp()
                        onUpdateSave(
                            save.copy(
                                soulShards = save.soulShards - save.shadowPowUpgradeCost,
                                shadowPowerLevel = save.shadowPowerLevel + 1
                            )
                        )
                    },
                    enabled = canPow,
                    colors = ButtonDefaults.buttonColors(containerColor = ForgedSteel, contentColor = MoonlitWhite),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Text(
                        text = "تیغ سایه‌ی خود +۲۵٪ • ${PersianDigits.format(save.shadowPowUpgradeCost)}",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@Composable
private fun RelicHallBody(save: SaveState, sfx: ShadowSfx, onReplayCutscene: (CutsceneKind) -> Unit) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterHorizontally)
        ) {
            RelicWeapon.entries.forEach { relic ->
                val owned = relic in save.unlockedRelics
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(14.dp))
                        .background(Color(0xD80A0C10))
                        .border(if (owned) 2.dp else 1.dp, if (owned) relic.accent else SteelBorder.copy(alpha = 0.4f), RoundedCornerShape(14.dp))
                        .padding(10.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(86.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color(0xFF10131A)),
                        contentAlignment = Alignment.Center
                    ) {
                        if (owned) {
                            Image(
                                painter = painterResource(relic.iconRes),
                                contentDescription = relic.nameFa,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        } else {
                            Icon(Icons.Default.Lock, contentDescription = null, tint = AshMuted.copy(alpha = 0.55f), modifier = Modifier.size(30.dp))
                        }
                    }
                    Text(
                        text = relic.nameFa,
                        style = MaterialTheme.typography.labelLarge,
                        color = if (owned) MoonlitWhite else AshMuted,
                        maxLines = 1,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = relic.elementFa,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (owned) relic.accent else AshMuted.copy(alpha = 0.7f)
                    )
                }
            }
        }

        // Multi-frame Dragon Knight film replay strip
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedButton(
                onClick = { sfx.playClick(); onReplayCutscene(CutsceneKind.OpeningTheft) },
                shape = RoundedCornerShape(10.dp)
            ) {
                Icon(Icons.Default.Movie, contentDescription = null, tint = BoneSilver, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(5.dp))
                Text("آغاز", color = MoonlitWhite, style = MaterialTheme.typography.labelMedium)
            }
            listOf(
                "realm_china" to "فصل ۱",
                "realm_india" to "فصل ۲",
                "realm_islands" to "فصل ۳",
                "realm_castle" to "فصل ۴"
            ).forEach { (realmId, label) ->
                OutlinedButton(
                    onClick = { sfx.playClick(); onReplayCutscene(CutsceneKind.ChapterIntro(realmId)) },
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Icon(Icons.Default.Movie, contentDescription = null, tint = BoneSilver, modifier = Modifier.size(15.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(label, color = BoneSilver, style = MaterialTheme.typography.labelSmall)
                }
            }
            if (save.hasAllFourRelics || save.endingSeen) {
                Button(
                    onClick = { sfx.playPortal(); onReplayCutscene(CutsceneKind.ShadowArmyEnding) },
                    colors = ButtonDefaults.buttonColors(containerColor = MoonlitWhite, contentColor = ObsidianVoid),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Icon(Icons.Default.Movie, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(5.dp))
                    Text("پایان", fontWeight = FontWeight.ExtraBold, style = MaterialTheme.typography.labelMedium)
                }
            }
        }
    }
}

@Composable
private fun EndlessTowerBody(
    save: SaveState,
    sfx: ShadowSfx,
    onStartTowerFloor: (Int) -> Unit
) {
    val nextFloor = (save.bestTowerFloor + 1).coerceAtLeast(1)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(Color(0xDE07090D))
            .border(1.5.dp, SteelBorder, RoundedCornerShape(16.dp))
            .padding(horizontal = 20.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(
                    text = "برج بی‌پایان سایه",
                    style = MaterialTheme.typography.headlineMedium.copy(fontFamily = DisplayFontFamily),
                    color = MoonlitWhite
                )
                Text(
                    text = "رکورد: طبقه‌ی ${PersianDigits.format(save.bestTowerFloor)} • هر ۳ طبقه یک باس • +۱۵٪ سختی هر طبقه",
                    style = MaterialTheme.typography.bodySmall,
                    color = BoneSilver
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                if (save.bestTowerFloor > 0) {
                    OutlinedButton(
                        onClick = { sfx.playPortal(); onStartTowerFloor(1) },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.height(50.dp)
                    ) {
                        Text("طبقه‌ی ۱", color = BoneSilver)
                    }
                }
                Button(
                    onClick = { sfx.playPortal(); onStartTowerFloor(nextFloor) },
                    colors = ButtonDefaults.buttonColors(containerColor = MoonlitWhite, contentColor = ObsidianVoid),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.height(50.dp).testTag("tower_enter_btn")
                ) {
                    Icon(Icons.Default.PlayArrow, contentDescription = null)
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = "ورود به طبقه‌ی ${PersianDigits.format(nextFloor)}",
                        fontWeight = FontWeight.ExtraBold
                    )
                }
            }
        }
    }
}

@Composable
private fun QuickForgeBody(
    save: SaveState,
    sfx: ShadowSfx,
    onUpdateSave: (SaveState) -> Unit,
    onEnterVillage: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(Color(0xDE080A0E))
            .border(1.dp, SteelBorder, RoundedCornerShape(16.dp))
            .padding(14.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        ForgeTile(
            title = "شمشیر سایه +${PersianDigits.format(save.swordUpgrade)}",
            stat = "آسیب: ${PersianDigits.format(save.swordDamage)}",
            cost = save.swordUpgradeCost,
            enabled = save.soulShards >= save.swordUpgradeCost,
            modifier = Modifier.weight(1f)
        ) {
            sfx.playLevelUp()
            onUpdateSave(save.copy(soulShards = save.soulShards - save.swordUpgradeCost, swordUpgrade = save.swordUpgrade + 1))
        }
        ForgeTile(
            title = "زره سایه +${PersianDigits.format(save.armorUpgrade)}",
            stat = "دفاع ${PersianDigits.format(save.armorDefensePercent)}٪ • جان ${PersianDigits.format(save.maxHp)}",
            cost = save.armorUpgradeCost,
            enabled = save.soulShards >= save.armorUpgradeCost,
            modifier = Modifier.weight(1f)
        ) {
            sfx.playLevelUp()
            onUpdateSave(save.copy(soulShards = save.soulShards - save.armorUpgradeCost, armorUpgrade = save.armorUpgrade + 1))
        }
        ForgeTile(
            title = "معجون جان (${PersianDigits.format(save.potions)})",
            stat = "+۵۵٪ جان",
            cost = 25,
            accent = HealthEmerald,
            enabled = save.soulShards >= 25,
            modifier = Modifier.weight(1f)
        ) {
            sfx.playChest()
            onUpdateSave(save.copy(soulShards = save.soulShards - 25, potions = save.potions + 1))
        }
        OutlinedButton(
            onClick = { sfx.playClick(); onEnterVillage() },
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.height(64.dp)
        ) {
            Text("دهکده", color = MoonlitWhite, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun ForgeTile(
    title: String,
    stat: String,
    cost: Int,
    enabled: Boolean,
    modifier: Modifier = Modifier,
    accent: Color = MoonlitWhite,
    onBuy: () -> Unit
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(Color(0xFF12151C))
            .border(1.dp, if (enabled) accent.copy(alpha = 0.7f) else SteelBorder.copy(alpha = 0.4f), RoundedCornerShape(12.dp))
            .clickable(enabled = enabled, onClick = onBuy)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        Text(title, style = MaterialTheme.typography.labelLarge, color = MoonlitWhite, maxLines = 1)
        Text(stat, style = MaterialTheme.typography.labelSmall, color = accent)
        Text(
            text = "${PersianDigits.format(cost)} روح",
            style = MaterialTheme.typography.labelSmall,
            color = if (enabled) SoulGold else AshMuted,
            fontWeight = FontWeight.ExtraBold
        )
    }
}

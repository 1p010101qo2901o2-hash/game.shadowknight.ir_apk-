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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowForward
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Logout
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import game.shadowknight.ir.R
import game.shadowknight.ir.audio.ShadowSfx
import game.shadowknight.ir.data.GameRoomSlot
import game.shadowknight.ir.data.PersianDigits
import game.shadowknight.ir.data.RelicWeapon
import game.shadowknight.ir.data.WorldCatalog
import game.shadowknight.ir.ui.theme.AshMuted
import game.shadowknight.ir.ui.theme.BoneSilver
import game.shadowknight.ir.ui.theme.CharcoalDepth
import game.shadowknight.ir.ui.theme.CrimsonBlood
import game.shadowknight.ir.ui.theme.DisplayFontFamily
import game.shadowknight.ir.ui.theme.ForgedSteel
import game.shadowknight.ir.ui.theme.HealthEmerald
import game.shadowknight.ir.ui.theme.MoonlitWhite
import game.shadowknight.ir.ui.theme.ObsidianVoid
import game.shadowknight.ir.ui.theme.SoulGold
import game.shadowknight.ir.ui.theme.SteelBorder

/**
 * Independent multi-save Game Rooms manager ("اتاق‌های بازی").
 * Every room has its own editable name and 100% isolated progression.
 */
@Composable
fun GameRoomsScreen(
    rooms: List<GameRoomSlot>,
    sfx: ShadowSfx,
    isSignedIn: Boolean = false,
    cloudSynced: Boolean = false,
    accountLabel: String = "",
    onCreateRoom: (String) -> Unit,
    onEnterRoom: (GameRoomSlot) -> Unit,
    onRenameRoom: (roomId: String, newName: String) -> Unit,
    onDeleteRoom: (roomId: String) -> Unit,
    onSignInClick: () -> Unit = {},
    onSignOut: () -> Unit = {},
    onBack: () -> Unit
) {
    BackHandler { onBack() }

    var showCreateDialog by remember { mutableStateOf(false) }
    var renamingRoom by remember { mutableStateOf<GameRoomSlot?>(null) }
    var deletingRoom by remember { mutableStateOf<GameRoomSlot?>(null) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianVoid)
            .testTag("game_rooms_screen")
    ) {
        Image(
            painter = painterResource(R.drawable.img_room_vault),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(Color(0xD8040508), Color(0x96040508), Color(0xE8040508))
                    )
                )
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .padding(horizontal = 22.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Top bar: Back icon + title + New Room button
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = { sfx.playClick(); onBack() },
                        modifier = Modifier
                            .size(46.dp)
                            .clip(CircleShape)
                            .background(Color(0xCC101216))
                            .border(1.dp, SteelBorder, CircleShape)
                            .testTag("rooms_back_btn")
                    ) {
                        Icon(Icons.Default.ArrowForward, contentDescription = "بازگشت", tint = MoonlitWhite)
                    }
                    Text(
                        text = "اتاق‌های بازی",
                        style = MaterialTheme.typography.displaySmall.copy(fontFamily = DisplayFontFamily),
                        color = MoonlitWhite
                    )
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(Color(0xCC0D1016))
                            .border(
                                1.dp,
                                when {
                                    isSignedIn && cloudSynced -> HealthEmerald.copy(alpha = 0.6f)
                                    isSignedIn -> SoulGold.copy(alpha = 0.6f)
                                    else -> SteelBorder
                                },
                                RoundedCornerShape(10.dp)
                            )
                            .clickable(enabled = !isSignedIn) { sfx.playClick(); onSignInClick() }
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = if (isSignedIn && cloudSynced) Icons.Default.CloudDone else Icons.Default.CloudSync,
                            contentDescription = "وضعیت ذخیره‌ی ابری",
                            tint = if (isSignedIn && cloudSynced) HealthEmerald else SoulGold,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = when {
                                isSignedIn && cloudSynced -> "ابری + گوشی"
                                isSignedIn -> "همگام‌سازی..."
                                else -> "آفلاین • اتصال گوگل"
                            },
                            color = BoneSilver,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    if (isSignedIn) {
                        IconButton(
                            onClick = { sfx.playClick(); onSignOut() },
                            modifier = Modifier
                                .size(46.dp)
                                .clip(CircleShape)
                                .background(Color(0xCC101216))
                                .border(1.dp, SteelBorder, CircleShape)
                                .testTag("rooms_sign_out_btn")
                        ) {
                            Icon(
                                Icons.Default.Logout,
                                contentDescription = if (accountLabel.isNotBlank()) "خروج از $accountLabel" else "خروج از حساب",
                                tint = BoneSilver,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }

                    Button(
                        onClick = { sfx.playClick(); showCreateDialog = true },
                        colors = ButtonDefaults.buttonColors(containerColor = MoonlitWhite, contentColor = ObsidianVoid),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("btn_create_room")
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("اتاق جدید", fontWeight = FontWeight.ExtraBold, style = MaterialTheme.typography.titleSmall)
                    }
                }
            }

            // Room cards row or empty create card
            if (rooms.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        modifier = Modifier
                            .width(310.dp)
                            .clip(RoundedCornerShape(20.dp))
                            .background(Color(0xD80A0C12))
                            .border(1.5.dp, SteelBorder, RoundedCornerShape(20.dp))
                            .clickable { sfx.playClick(); showCreateDialog = true }
                            .padding(28.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(64.dp)
                                .clip(CircleShape)
                                .background(MoonlitWhite),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Default.Add, contentDescription = null, tint = ObsidianVoid, modifier = Modifier.size(34.dp))
                        }
                        Text(
                            text = "ساخت اولین اتاق بازی",
                            style = MaterialTheme.typography.titleMedium,
                            color = MoonlitWhite,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }
            } else {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    rooms.forEach { slot ->
                        GameRoomCard(
                            slot = slot,
                            onEnter = { sfx.playPortal(); onEnterRoom(slot) },
                            onRename = { sfx.playClick(); renamingRoom = slot },
                            onDelete = { sfx.playClick(); deletingRoom = slot }
                        )
                    }
                    // Quick "+" add card at end of horizontal shelf
                    Box(
                        modifier = Modifier
                            .width(146.dp)
                            .fillMaxHeight(0.88f)
                            .clip(RoundedCornerShape(18.dp))
                            .background(Color(0x990A0C12))
                            .border(1.4.dp, SteelBorder.copy(alpha = 0.65f), RoundedCornerShape(18.dp))
                            .clickable { sfx.playClick(); showCreateDialog = true },
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Default.Add, contentDescription = "اتاق جدید", tint = BoneSilver, modifier = Modifier.size(38.dp))
                            Text("اتاق جدید", color = BoneSilver, style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }
            }
        }

        // Create Room dialog
        if (showCreateDialog) {
            RoomNameDialog(
                title = "ساخت اتاق جدید",
                initialName = "اتاق ${PersianDigits.format(rooms.size + 1)}",
                confirmLabel = "ساخت و ورود",
                onConfirm = { name ->
                    showCreateDialog = false
                    onCreateRoom(name)
                },
                onDismiss = { showCreateDialog = false }
            )
        }

        // Rename Room dialog
        renamingRoom?.let { slot ->
            RoomNameDialog(
                title = "ویرایش نام اتاق",
                initialName = slot.name,
                confirmLabel = "ذخیره",
                onConfirm = { name ->
                    onRenameRoom(slot.id, name)
                    renamingRoom = null
                },
                onDismiss = { renamingRoom = null }
            )
        }

        // Delete confirmation dialog
        deletingRoom?.let { slot ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color(0xCC000000))
                    .clickable { deletingRoom = null },
                contentAlignment = Alignment.Center
            ) {
                Column(
                    modifier = Modifier
                        .width(340.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .background(CharcoalDepth)
                        .border(1.5.dp, CrimsonBlood.copy(alpha = 0.8f), RoundedCornerShape(18.dp))
                        .clickable(enabled = false) {}
                        .padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "حذف «${slot.name}»؟",
                        style = MaterialTheme.typography.titleLarge,
                        color = MoonlitWhite,
                        fontWeight = FontWeight.ExtraBold,
                        textAlign = TextAlign.Center
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = { deletingRoom = null },
                            modifier = Modifier.weight(1f).height(46.dp)
                        ) {
                            Text("لغو", color = BoneSilver)
                        }
                        Button(
                            onClick = {
                                sfx.playClick()
                                onDeleteRoom(slot.id)
                                deletingRoom = null
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = CrimsonBlood, contentColor = MoonlitWhite),
                            modifier = Modifier.weight(1f).height(46.dp)
                        ) {
                            Text("حذف", fontWeight = FontWeight.ExtraBold)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun GameRoomCard(
    slot: GameRoomSlot,
    onEnter: () -> Unit,
    onRename: () -> Unit,
    onDelete: () -> Unit
) {
    val save = slot.save
    val nextId = WorldCatalog.nextRecommendedStageId(save)
    val bannerRes = when {
        nextId == "shadow_altar" -> R.drawable.img_bg_altar_hall
        nextId.startsWith("castle") -> R.drawable.img_bg_castle
        nextId.startsWith("volcano") || nextId.startsWith("tikal") -> R.drawable.img_bg_volcano
        nextId.startsWith("islands") -> R.drawable.img_bg_islands
        nextId.startsWith("india") -> R.drawable.img_bg_india
        else -> R.drawable.img_bg_china
    }
    val pct = save.completionPercent(WorldCatalog.stages.size, WorldCatalog.totalStoryChests)

    Column(
        modifier = Modifier
            .width(268.dp)
            .fillMaxHeight(0.88f)
            .clip(RoundedCornerShape(18.dp))
            .background(Color(0xE60B0D12))
            .border(1.5.dp, if (save.hasAllFourRelics) SoulGold else SteelBorder, RoundedCornerShape(18.dp))
            .clickable(onClick = onEnter)
            .testTag("room_card_${slot.id}")
    ) {
        // Illustrated realm header + editable name + action icons
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(98.dp)
        ) {
            Image(
                painter = painterResource(bannerRes),
                contentDescription = slot.name,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Brush.verticalGradient(listOf(Color(0x55040508), Color(0xE20B0D12))))
            )
            Row(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(6.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                IconButton(
                    onClick = onRename,
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(Color(0xCC0A0C10))
                        .testTag("room_rename_${slot.id}")
                ) {
                    Icon(Icons.Default.Edit, contentDescription = "ویرایش نام", tint = MoonlitWhite, modifier = Modifier.size(16.dp))
                }
                IconButton(
                    onClick = onDelete,
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(Color(0xCC0A0C10))
                        .testTag("room_delete_${slot.id}")
                ) {
                    Icon(Icons.Default.Delete, contentDescription = "حذف اتاق", tint = CrimsonBlood, modifier = Modifier.size(16.dp))
                }
            }
            Text(
                text = "${PersianDigits.format(pct)}٪",
                fontSize = 11.sp,
                fontWeight = FontWeight.ExtraBold,
                color = if (pct == 100) HealthEmerald else MoonlitWhite,
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(8.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(Color(0xD006070A))
                    .padding(horizontal = 7.dp, vertical = 2.dp)
            )
            Text(
                text = slot.name,
                style = MaterialTheme.typography.titleLarge.copy(fontFamily = DisplayFontFamily),
                color = MoonlitWhite,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(horizontal = 12.dp, vertical = 6.dp)
            )
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(12.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Compact icon stats row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                StatChip(Icons.Default.Star, PersianDigits.format(save.level), MoonlitWhite)
                StatChip(Icons.Default.AutoAwesome, PersianDigits.format(save.soulShards), SoulGold)
                StatChip(Icons.Default.Person, PersianDigits.format(save.totalCapturedShadows), BoneSilver)
            }

            // 4 relic emblem badges
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                RelicWeapon.entries.forEach { relic ->
                    val owned = relic in save.unlockedRelics
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(42.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(ForgedSteel)
                            .border(if (owned) 1.5.dp else 1.dp, if (owned) relic.accent else SteelBorder.copy(alpha = 0.4f), RoundedCornerShape(8.dp)),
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
                            Icon(Icons.Default.Lock, contentDescription = null, tint = AshMuted.copy(alpha = 0.45f), modifier = Modifier.size(14.dp))
                        }
                    }
                }
            }

            // Completion bar
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(3.dp))
                    .background(Color(0xFF171A22))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxHeight()
                        .fillMaxWidth((pct / 100f).coerceIn(0.02f, 1f))
                        .clip(RoundedCornerShape(3.dp))
                        .background(if (pct == 100) HealthEmerald else MoonlitWhite)
                )
            }

            Button(
                onClick = onEnter,
                colors = ButtonDefaults.buttonColors(containerColor = MoonlitWhite, contentColor = ObsidianVoid),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(44.dp)
            ) {
                Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(4.dp))
                Text("ورود", fontWeight = FontWeight.ExtraBold)
            }
        }
    }
}

@Composable
private fun StatChip(icon: androidx.compose.ui.graphics.vector.ImageVector, text: String, tint: Color) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(14.dp))
        Text(text, color = tint, fontSize = 12.sp, fontWeight = FontWeight.ExtraBold)
    }
}

@Composable
private fun RoomNameDialog(
    title: String,
    initialName: String,
    confirmLabel: String,
    onConfirm: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var text by remember { mutableStateOf(initialName) }
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xCC000000))
            .clickable(onClick = onDismiss),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .width(380.dp)
                .clip(RoundedCornerShape(18.dp))
                .background(CharcoalDepth)
                .border(1.5.dp, SteelBorder, RoundedCornerShape(18.dp))
                .clickable(enabled = false) {}
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.headlineSmall.copy(fontFamily = DisplayFontFamily),
                color = MoonlitWhite
            )
            OutlinedTextField(
                value = text,
                onValueChange = { if (it.length <= 28) text = it },
                singleLine = true,
                placeholder = { Text("نام اتاق...", color = AshMuted) },
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = MoonlitWhite,
                    unfocusedBorderColor = SteelBorder,
                    focusedTextColor = MoonlitWhite,
                    unfocusedTextColor = MoonlitWhite,
                    cursorColor = MoonlitWhite
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("room_name_input")
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = onDismiss,
                    modifier = Modifier.weight(1f).height(46.dp)
                ) {
                    Text("لغو", color = BoneSilver)
                }
                Button(
                    onClick = { onConfirm(text.trim().ifBlank { initialName }) },
                    colors = ButtonDefaults.buttonColors(containerColor = MoonlitWhite, contentColor = ObsidianVoid),
                    modifier = Modifier
                        .weight(1f)
                        .height(46.dp)
                        .testTag("room_name_confirm_btn")
                ) {
                    Text(confirmLabel, fontWeight = FontWeight.ExtraBold)
                }
            }
        }
    }
}

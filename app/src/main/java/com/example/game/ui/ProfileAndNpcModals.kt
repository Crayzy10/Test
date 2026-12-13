package com.example.game.ui

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material.icons.filled.AddCircle
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.R
import com.example.game.model.CultivatorClass
import com.example.game.model.EquipSlot
import com.example.game.model.GameItem
import com.example.game.model.NpcDialogData
import com.example.game.model.PlayerState
import com.example.game.model.StatUpgradeType
import com.example.ui.theme.DemonViolet
import com.example.ui.theme.HpRed
import com.example.ui.theme.ImmortalGold
import com.example.ui.theme.KiBlueBright
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.SpiritCyan
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import java.text.NumberFormat
import java.util.Locale

private fun formatVN(value: Long): String {
    return NumberFormat.getNumberInstance(Locale("vi", "VN")).format(value)
}

@Composable
fun CharacterProfileModal(
    player: PlayerState,
    initialTab: Int = 0,
    onDismiss: () -> Unit,
    onEquipItem: (GameItem) -> Unit,
    onUseConsumable: (GameItem) -> Unit,
    onUpgradeStat: (StatUpgradeType, Int) -> Unit,
) {
    val classAccent = if (player.cultivatorClass == CultivatorClass.KIEM_TU) SpiritCyan else DemonViolet
    var selectedTab by remember(initialTab) { mutableIntStateOf(initialTab.coerceIn(0, 2)) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .widthIn(max = 840.dp)
                .fillMaxHeight(0.94f)
                .testTag("profile_modal"),
            shape = RoundedCornerShape(20.dp),
            color = ObsidianSurface,
            border = BorderStroke(1.5.dp, classAccent.copy(alpha = 0.8f)),
        ) {
            Column(modifier = Modifier.fillMaxSize().padding(horizontal = 14.dp, vertical = 10.dp)) {
                // Header: Avatar + Realm + Khí Vận / Linh Thạch + Tabs + Close
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.char_portrait),
                            contentDescription = "Avatar nhân vật",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(42.dp)
                                .clip(CircleShape)
                                .border(2.dp, ImmortalGold, CircleShape),
                        )
                        Column {
                            Text(
                                text = player.name,
                                style = MaterialTheme.typography.titleMedium,
                                color = ImmortalGold,
                                fontSize = 14.sp,
                            )
                            Text(
                                text = "${player.cultivatorClass.displayName} · ${player.realmName} (Cấp ${player.level})",
                                style = MaterialTheme.typography.labelMedium,
                                color = classAccent,
                                fontSize = 11.sp,
                            )
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        ModalTabChip(
                            label = "Hồ Sơ",
                            icon = Icons.Default.Person,
                            selected = selectedTab == 0,
                            accent = classAccent,
                            testTag = "tab_profile",
                            onClick = { selectedTab = 0 },
                        )
                        ModalTabChip(
                            label = "Nâng Chỉ Số",
                            icon = Icons.Default.TrendingUp,
                            selected = selectedTab == 1,
                            accent = ImmortalGold,
                            testTag = "tab_upgrade",
                            onClick = { selectedTab = 1 },
                        )
                        ModalTabChip(
                            label = "Túi Đồ & Trang Bị",
                            icon = Icons.Default.Inventory2,
                            selected = selectedTab == 2,
                            accent = SpiritCyan,
                            testTag = "tab_inventory",
                            onClick = { selectedTab = 2 },
                        )

                        IconButton(
                            onClick = onDismiss,
                            modifier = Modifier.testTag("close_profile_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "Đóng hồ sơ",
                                tint = TextPrimary,
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))
                HorizontalDivider(color = Color.White.copy(alpha = 0.12f))
                Spacer(modifier = Modifier.height(8.dp))

                when (selectedTab) {
                    0 -> ProfileStatsTab(
                        player = player,
                        classAccent = classAccent,
                        onJumpToUpgrade = { selectedTab = 1 },
                        onJumpToInventory = { selectedTab = 2 },
                    )
                    1 -> StatUpgradeTab(
                        player = player,
                        onUpgradeStat = onUpgradeStat,
                    )
                    else -> InventoryAndEquipmentTab(
                        player = player,
                        classAccent = classAccent,
                        onEquipItem = onEquipItem,
                        onUseConsumable = onUseConsumable,
                    )
                }
            }
        }
    }
}

@Composable
private fun ModalTabChip(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    accent: Color,
    testTag: String,
    onClick: () -> Unit,
) {
    Surface(
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .testTag(testTag),
        shape = RoundedCornerShape(10.dp),
        color = if (selected) accent.copy(alpha = 0.22f) else Color.White.copy(alpha = 0.05f),
        border = BorderStroke(
            width = 1.dp,
            color = if (selected) accent else Color.White.copy(alpha = 0.14f),
        ),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = if (selected) accent else TextSecondary,
                modifier = Modifier.size(14.dp),
            )
            Text(
                text = label,
                color = if (selected) TextPrimary else TextSecondary,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
            )
        }
    }
}

@Composable
private fun ProfileStatsTab(
    player: PlayerState,
    classAccent: Color,
    onJumpToUpgrade: () -> Unit,
    onJumpToInventory: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxSize(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        // Left Column: Character Art + 5 Core Stats + Sức Mạnh / Cảnh Giới
        Column(
            modifier = Modifier
                .weight(1.05f)
                .fillMaxHeight()
                .clip(RoundedCornerShape(14.dp))
                .background(Color.White.copy(alpha = 0.04f))
                .padding(10.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(
                    modifier = Modifier.weight(0.72f),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Box(
                        modifier = Modifier.height(148.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        if (player.hasAura) {
                            Box(
                                modifier = Modifier
                                    .size(130.dp)
                                    .clip(CircleShape)
                                    .background(
                                        Brush.radialGradient(
                                            colors = listOf(
                                                classAccent.copy(alpha = 0.35f),
                                                Color.Transparent,
                                            ),
                                        ),
                                    ),
                            )
                        }
                        Image(
                            painter = painterResource(id = R.drawable.char_full_body),
                            contentDescription = "Hình nhân vật",
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.fillMaxHeight(),
                        )
                    }
                    Surface(
                        color = if (player.hasAura) ImmortalGold.copy(alpha = 0.18f) else Color.White.copy(alpha = 0.06f),
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(
                            1.dp,
                            if (player.hasAura) ImmortalGold.copy(alpha = 0.7f) else Color.White.copy(alpha = 0.15f),
                        ),
                    ) {
                        Text(
                            text = if (player.hasAura) "Hào Quang: Đã Mở" else "Hào Quang: 1.5M SM",
                            color = if (player.hasAura) ImmortalGold else TextMuted,
                            fontSize = 9.5.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                        )
                    }
                }

                Column(
                    modifier = Modifier.weight(1.28f),
                    verticalArrangement = Arrangement.spacedBy(3.dp),
                ) {
                    Text(
                        text = "CHỈ SỐ NHÂN VẬT",
                        color = ImmortalGold,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                    )
                    StatDetailRow(
                        icon = Icons.Default.Favorite,
                        label = "Máu",
                        value = "${player.currentHp} / ${player.maxHp}",
                        bonusText = if (player.bonusHp > 0) "+${player.bonusHp}" else null,
                        color = HpRed,
                    )
                    StatDetailRow(
                        icon = Icons.Default.Bolt,
                        label = "Sức Đánh",
                        value = "${player.totalAtk}",
                        bonusText = if (player.bonusAtk > 0) "+${player.bonusAtk}" else null,
                        color = ImmortalGold,
                    )
                    StatDetailRow(
                        icon = Icons.Default.Star,
                        label = "Chí Mạng",
                        value = "${player.totalCritPercent}%",
                        bonusText = if (player.bonusCrit > 0) "+${player.bonusCrit}%" else null,
                        color = Color(0xFFFB923C),
                    )
                    StatDetailRow(
                        icon = Icons.Default.Shield,
                        label = "Giáp",
                        value = "${player.totalDef}",
                        bonusText = if (player.bonusDef > 0) "+${player.bonusDef}" else null,
                        color = Color(0xFF34D399),
                    )
                    StatDetailRow(
                        icon = Icons.Default.AutoAwesome,
                        label = "Linh Khí",
                        value = "${player.currentKi} / ${player.maxKi}",
                        bonusText = if (player.bonusKi > 0) "+${player.bonusKi}" else null,
                        color = KiBlueBright,
                    )
                }
            }

            // Sức Mạnh & Cảnh Giới progress box
            val nextMilestone = when {
                player.sucManh < 10_000L -> 10_000L
                player.sucManh < 100_000L -> ((player.sucManh / 10_000L) + 1L) * 10_000L
                else -> PlayerState.AURA_UNLOCK_SUC_MANH
            }
            val smFrac = (player.sucManh.toFloat() / nextMilestone.toFloat()).coerceIn(0f, 1f)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color.White.copy(alpha = 0.05f))
                    .padding(8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = "Sức Mạnh: ${formatVN(player.sucManh)}",
                        color = ImmortalGold,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = "Khí Vận: ${formatVN(player.khiVan)}" +
                            if (player.bonusSmKvPercent > 0) " (+${player.bonusSmKvPercent}%)" else "",
                        color = Color(0xFF34D399),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                    )
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(7.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(Color(0xFF1E293B)),
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxHeight()
                            .fillMaxWidth(smFrac)
                            .background(Brush.horizontalGradient(listOf(SpiritCyan, ImmortalGold))),
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = "Cảnh giới: ${player.realmName}",
                        color = SpiritCyan,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Text(
                        text = "Mốc kế: ${formatVN(nextMilestone)} SM",
                        color = TextMuted,
                        fontSize = 10.sp,
                    )
                }
            }
        }

        // Right Column: Trang Bị Đang Mặc + Quick Action buttons to Upgrade & Bag
        Column(
            modifier = Modifier
                .weight(0.95f)
                .fillMaxHeight()
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "TRANG BỊ ĐANG MẶC",
                    color = ImmortalGold,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    text = "Linh Thạch: ${player.linhThach}",
                    color = ImmortalGold,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                )
            }

            // 2x2 Grid of 4 Equipment Slots so names and stats read clearly
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    EquipSlotCard(
                        slot = EquipSlot.VU_KHI,
                        item = player.equippedItems[EquipSlot.VU_KHI],
                        accent = classAccent,
                        modifier = Modifier.weight(1f),
                    )
                    EquipSlotCard(
                        slot = EquipSlot.AO_GIAP,
                        item = player.equippedItems[EquipSlot.AO_GIAP],
                        accent = classAccent,
                        modifier = Modifier.weight(1f),
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    EquipSlotCard(
                        slot = EquipSlot.NGOC_BOI,
                        item = player.equippedItems[EquipSlot.NGOC_BOI],
                        accent = classAccent,
                        modifier = Modifier.weight(1f),
                    )
                    EquipSlotCard(
                        slot = EquipSlot.GIAY,
                        item = player.equippedItems[EquipSlot.GIAY],
                        accent = classAccent,
                        modifier = Modifier.weight(1f),
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Button(
                    onClick = onJumpToUpgrade,
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = ImmortalGold,
                        contentColor = ObsidianBg,
                    ),
                ) {
                    Icon(Icons.Default.TrendingUp, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(5.dp))
                    Text("Nâng Chỉ Số", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }
                OutlinedButton(
                    onClick = onJumpToInventory,
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, SpiritCyan.copy(alpha = 0.7f)),
                ) {
                    Icon(Icons.Default.Inventory2, contentDescription = null, tint = SpiritCyan, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(5.dp))
                    Text("Túi Đồ (${player.bagItems.size})", color = SpiritCyan, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun StatUpgradeTab(
    player: PlayerState,
    onUpgradeStat: (StatUpgradeType, Int) -> Unit,
) {
    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        // Top Khí Vận Summary Strip
        Surface(
            color = Color.White.copy(alpha = 0.05f),
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.dp, ImmortalGold.copy(alpha = 0.55f)),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column {
                    Text(
                        text = "Điểm Khí Vận Khả Dụng: ${formatVN(player.khiVan)}",
                        color = ImmortalGold,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.ExtraBold,
                        modifier = Modifier.testTag("khi_van_balance"),
                    )
                    Text(
                        text = "1 Sức Đánh gây ra = 1 Sức Mạnh & 1 Điểm Khí Vận (+${player.bonusSmKvPercent}% từ đồ)",
                        color = TextSecondary,
                        fontSize = 10.5.sp,
                    )
                }
                Text(
                    text = "SM: ${formatVN(player.sucManh)}",
                    color = SpiritCyan,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                )
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            items(StatUpgradeType.entries) { stat ->
                val currentValue = when (stat) {
                    StatUpgradeType.HP -> "${player.maxHp} (Gốc ${player.baseMaxHp})"
                    StatUpgradeType.KI -> "${player.maxKi} (Gốc ${player.baseMaxKi})"
                    StatUpgradeType.ATK -> "${player.totalAtk} (Gốc ${player.baseAtk})"
                    StatUpgradeType.DEF -> "${player.totalDef} (Gốc ${player.baseDef})"
                    StatUpgradeType.CRIT -> "${player.totalCritPercent}% (Gốc ${player.baseCritPercent}%)"
                }
                val canAffordOne = player.khiVan >= stat.costPerStep &&
                    (stat != StatUpgradeType.CRIT || player.baseCritPercent < 100)
                val canAffordTen = player.khiVan >= stat.costPerStep * 10 &&
                    (stat != StatUpgradeType.CRIT || player.baseCritPercent < 100)

                Surface(
                    color = Color.White.copy(alpha = 0.05f),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.12f)),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "${stat.label}: $currentValue",
                                color = TextPrimary,
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.Bold,
                            )
                            Text(
                                text = "${stat.bonusDesc} · Cần ${stat.costPerStep} Khí Vận",
                                color = TextSecondary,
                                fontSize = 10.5.sp,
                            )
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Button(
                                onClick = { onUpgradeStat(stat, 1) },
                                enabled = canAffordOne,
                                shape = RoundedCornerShape(8.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = ImmortalGold,
                                    contentColor = ObsidianBg,
                                ),
                                modifier = Modifier.testTag("upgrade_${stat.name.lowercase()}_1"),
                            ) {
                                Icon(Icons.Default.AddCircle, contentDescription = null, modifier = Modifier.size(14.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("+1 (${stat.costPerStep})", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            }
                            OutlinedButton(
                                onClick = { onUpgradeStat(stat, 10) },
                                enabled = canAffordTen,
                                shape = RoundedCornerShape(8.dp),
                                border = BorderStroke(
                                    1.dp,
                                    if (canAffordTen) SpiritCyan else TextMuted.copy(alpha = 0.3f),
                                ),
                                modifier = Modifier.testTag("upgrade_${stat.name.lowercase()}_10"),
                            ) {
                                Text(
                                    text = "+10",
                                    color = if (canAffordTen) SpiritCyan else TextMuted,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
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
private fun InventoryAndEquipmentTab(
    player: PlayerState,
    classAccent: Color,
    onEquipItem: (GameItem) -> Unit,
    onUseConsumable: (GameItem) -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxSize(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        // Left: 4 Equipped Slots with full stat summary
        Column(
            modifier = Modifier
                .weight(0.85f)
                .fillMaxHeight()
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Text(
                text = "TRANG BỊ ĐANG MẶC",
                color = ImmortalGold,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
            )
            EquipSlot.entries.forEach { slot ->
                val item = player.equippedItems[slot]
                Surface(
                    color = if (item != null) classAccent.copy(alpha = 0.12f) else Color.White.copy(alpha = 0.04f),
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(
                        1.dp,
                        if (item != null) classAccent.copy(alpha = 0.7f) else Color.White.copy(alpha = 0.14f),
                    ),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 7.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(
                                text = slot.label,
                                color = TextMuted,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                            )
                            if (item != null && item.bonusSmKvPercent > 0) {
                                Text(
                                    text = "+${item.bonusSmKvPercent}% SM/KV",
                                    color = ImmortalGold,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                )
                            }
                        }
                        Text(
                            text = item?.name ?: "Chưa trang bị",
                            color = if (item != null) TextPrimary else TextMuted,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                        )
                        if (item != null) {
                            Text(
                                text = item.description,
                                color = TextSecondary,
                                fontSize = 10.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }
        }

        // Right: Bag / Túi Đồ
        Column(
            modifier = Modifier
                .weight(1.15f)
                .fillMaxHeight(),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Text(
                text = "TÚI ĐỒ & VẬT PHẨM (${player.bagItems.size})",
                color = SpiritCyan,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
            )

            if (player.bagItems.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color.White.copy(alpha = 0.04f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = "Túi đồ trống. Hãy đánh Lợn Rừng, Quỷ Cẩu hoặc Boss Ma Tôn để nhặt đồ!",
                        color = TextMuted,
                        fontSize = 12.sp,
                        modifier = Modifier.padding(14.dp),
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    items(player.bagItems, key = { it.id }) { item ->
                        BagItemRow(
                            item = item,
                            onAction = {
                                if (item.isConsumable) onUseConsumable(item) else onEquipItem(item)
                            },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun StatDetailRow(
    icon: ImageVector,
    label: String,
    value: String,
    bonusText: String?,
    color: Color,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(7.dp))
            .background(Color.White.copy(alpha = 0.05f))
            .padding(horizontal = 8.dp, vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = color,
                modifier = Modifier.size(15.dp),
            )
            Text(text = label, color = TextSecondary, fontSize = 11.5.sp)
        }
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(
                text = value,
                color = TextPrimary,
                fontSize = 11.5.sp,
                fontWeight = FontWeight.Bold,
            )
            if (bonusText != null) {
                Text(
                    text = "($bonusText)",
                    color = Color(0xFF34D399),
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                )
            }
        }
    }
}

@Composable
private fun EquipSlotCard(
    slot: EquipSlot,
    item: GameItem?,
    accent: Color,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier.height(74.dp),
        shape = RoundedCornerShape(10.dp),
        color = if (item != null) accent.copy(alpha = 0.12f) else Color.White.copy(alpha = 0.04f),
        border = BorderStroke(
            width = 1.dp,
            color = if (item != null) accent.copy(alpha = 0.7f) else Color.White.copy(alpha = 0.14f),
        ),
    ) {
        Column(
            modifier = Modifier.fillMaxSize().padding(7.dp),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = slot.label,
                    color = TextMuted,
                    fontSize = 9.5.sp,
                    fontWeight = FontWeight.Bold,
                )
                if (item != null && item.bonusSmKvPercent > 0) {
                    Text(
                        text = "+${item.bonusSmKvPercent}%",
                        color = ImmortalGold,
                        fontSize = 9.5.sp,
                        fontWeight = FontWeight.ExtraBold,
                    )
                }
            }
            Text(
                text = item?.name ?: "Trống",
                color = if (item != null) TextPrimary else TextMuted,
                fontSize = 10.5.sp,
                fontWeight = if (item != null) FontWeight.Bold else FontWeight.Normal,
                maxLines = 2,
                lineHeight = 13.sp,
            )
        }
    }
}

@Composable
private fun BagItemRow(
    item: GameItem,
    onAction: () -> Unit,
) {
    Surface(
        color = Color.White.copy(alpha = 0.05f),
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.12f)),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 7.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        text = if (item.quantity > 1) "${item.name} x${item.quantity}" else item.name,
                        color = TextPrimary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                    )
                    if (item.bonusSmKvPercent > 0) {
                        Text(
                            text = "+${item.bonusSmKvPercent}% SM/KV",
                            color = ImmortalGold,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.ExtraBold,
                        )
                    }
                }
                Text(
                    text = item.description,
                    color = TextSecondary,
                    fontSize = 10.5.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            Button(
                onClick = onAction,
                shape = RoundedCornerShape(8.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (item.isConsumable) Color(0xFF10B981) else SpiritCyan,
                    contentColor = ObsidianBg,
                ),
            ) {
                Text(
                    text = if (item.isConsumable) "Dùng" else "Trang bị",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                )
            }
        }
    }
}

@Composable
fun NpcQuestDialogModal(
    dialog: NpcDialogData,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            modifier = Modifier
                .widthIn(min = 320.dp, max = 520.dp)
                .testTag("npc_quest_dialog"),
            shape = RoundedCornerShape(18.dp),
            color = ObsidianSurface,
            border = BorderStroke(1.5.dp, ImmortalGold.copy(alpha = 0.85f)),
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Column {
                    Text(
                        text = dialog.npcName,
                        style = MaterialTheme.typography.titleMedium,
                        color = ImmortalGold,
                    )
                    Text(
                        text = dialog.npcTitle,
                        style = MaterialTheme.typography.labelSmall,
                        color = SpiritCyan,
                    )
                }

                Text(
                    text = dialog.message,
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextPrimary,
                    lineHeight = 20.sp,
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        border = BorderStroke(1.dp, TextMuted.copy(alpha = 0.5f)),
                    ) {
                        Text("Đóng", color = TextSecondary)
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Button(
                        onClick = onConfirm,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = ImmortalGold,
                            contentColor = ObsidianBg,
                        ),
                        modifier = Modifier.testTag("npc_confirm_button"),
                    ) {
                        Text(dialog.primaryActionLabel, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

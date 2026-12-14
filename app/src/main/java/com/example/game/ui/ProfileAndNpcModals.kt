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
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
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
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FlashOn
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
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
import com.example.R
import com.example.game.model.CultivatorClass
import com.example.game.model.EquipSlot
import com.example.game.model.GameItem
import com.example.game.model.NpcDialogData
import com.example.game.model.PlayerState
import com.example.game.model.QuestState
import com.example.game.model.SkillSlotInfo
import com.example.game.model.StatUpgradeType
import com.example.ui.theme.DemonCrimson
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
    return NumberFormat.getNumberInstance(Locale.forLanguageTag("vi-VN")).format(value)
}

/**
 * Classic Ngọc Rồng Online style collapsible left-docked drawer:
 * Leaves the right side of the 2.5D game world visible and interactive,
 * with compact header, 4 tabs (Hồ Sơ / Nâng Cấp / Hành Trang / Kỹ Năng),
 * item inspection popup card, skill learning UI, and currency footer.
 */
@Composable
fun CharacterProfileModal(
    player: PlayerState,
    initialTab: Int = 0,
    skills: List<SkillSlotInfo> = emptyList(),
    quest: QuestState? = null,
    accountEmail: String? = null,
    isSaving: Boolean = false,
    lastSavedText: String? = null,
    onSaveNow: (() -> Unit)? = null,
    onSignOut: (() -> Unit)? = null,
    onDismiss: () -> Unit,
    onEquipItem: (GameItem) -> Unit,
    onUnequipSlot: (EquipSlot) -> Unit = {},
    onDiscardItem: (GameItem) -> Unit = {},
    onUseConsumable: (GameItem) -> Unit,
    onUpgradeStat: (StatUpgradeType, Int) -> Unit,
    onLearnOrUpgradeSkill: (String) -> Unit = {},
) {
    val classAccent = if (player.cultivatorClass == CultivatorClass.KIEM_TU) SpiritCyan else DemonViolet
    var selectedTab by remember(initialTab) { mutableIntStateOf(initialTab.coerceIn(0, 3)) }
    var inspectedBagItem by remember { mutableStateOf<GameItem?>(null) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(start = 6.dp, top = 6.dp, bottom = 6.dp),
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.56f)
                .widthIn(min = 340.dp, max = 460.dp)
                .fillMaxHeight()
                .shadow(14.dp, RoundedCornerShape(16.dp))
                .testTag("profile_modal"),
            shape = RoundedCornerShape(16.dp),
            color = Color(0xF50B1628),
            border = BorderStroke(1.8.dp, ImmortalGold.copy(alpha = 0.78f)),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 8.dp, vertical = 5.dp),
            ) {
                // 1. Compact NRO-Style Top Character Strip + Red X Close Button
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(9.dp))
                        .background(Color(0xFF13223A))
                        .border(1.dp, classAccent.copy(alpha = 0.4f), RoundedCornerShape(9.dp))
                        .padding(horizontal = 7.dp, vertical = 3.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(7.dp),
                        modifier = Modifier.weight(1f),
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.char_portrait),
                            contentDescription = "Avatar nhân vật",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(32.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .border(1.5.dp, ImmortalGold, RoundedCornerShape(8.dp)),
                        )
                        Column(verticalArrangement = Arrangement.spacedBy(0.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Text(
                                    text = "${player.name} · ${player.cultivatorClass.displayName} (${player.gender.displayName})",
                                    color = ImmortalGold,
                                    fontSize = 10.5.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f, fill = false),
                                )
                                Surface(
                                    color = classAccent.copy(alpha = 0.2f),
                                    shape = RoundedCornerShape(4.dp),
                                    border = BorderStroke(0.6.dp, classAccent.copy(alpha = 0.6f)),
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(2.dp),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Lock,
                                            contentDescription = "Môn phái cố định",
                                            tint = classAccent,
                                            modifier = Modifier.size(8.dp),
                                        )
                                        Text(
                                            text = "Cố định",
                                            color = classAccent,
                                            fontSize = 7.5.sp,
                                            fontWeight = FontWeight.Bold,
                                        )
                                    }
                                }
                            }
                            Text(
                                text = "HP ${player.currentHp}/${player.maxHp} · Đánh ${player.totalAtk} · Giáp ${player.totalDef}",
                                color = Color(0xFFFDE68A),
                                fontSize = 8.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }

                    // Classic Red X Close Button
                    Box(
                        modifier = Modifier
                            .size(30.dp)
                            .clip(RoundedCornerShape(7.dp))
                            .background(
                                Brush.verticalGradient(listOf(Color(0xFFEF4444), Color(0xFFB91C1C))),
                            )
                            .border(1.2.dp, Color(0xFFFCA5A5), RoundedCornerShape(7.dp))
                            .clickable(onClick = onDismiss)
                            .testTag("close_profile_button"),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Đóng bảng nhân vật",
                            tint = Color.White,
                            modifier = Modifier.size(16.dp),
                        )
                    }
                }

                Spacer(modifier = Modifier.height(4.dp))

                // 2. 4 Classic Beveled Tabs (Hồ Sơ / Nâng Cấp / Hành Trang / Kỹ Năng)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    DrawerTabButton(
                        label = "Hồ Sơ",
                        icon = Icons.Default.Person,
                        selected = selectedTab == 0,
                        testTag = "tab_profile",
                        modifier = Modifier.weight(1f),
                        onClick = { selectedTab = 0 },
                    )
                    DrawerTabButton(
                        label = "Nâng Cấp",
                        icon = Icons.AutoMirrored.Filled.TrendingUp,
                        selected = selectedTab == 1,
                        testTag = "tab_upgrade",
                        modifier = Modifier.weight(1f),
                        onClick = { selectedTab = 1 },
                    )
                    DrawerTabButton(
                        label = "Hành Trang",
                        icon = Icons.Default.Inventory2,
                        selected = selectedTab == 2,
                        testTag = "tab_inventory",
                        modifier = Modifier.weight(1f),
                        onClick = { selectedTab = 2 },
                    )
                    DrawerTabButton(
                        label = "Kỹ Năng",
                        icon = Icons.Default.School,
                        selected = selectedTab == 3,
                        testTag = "tab_skills",
                        modifier = Modifier.weight(1f),
                        onClick = { selectedTab = 3 },
                    )
                }

                Spacer(modifier = Modifier.height(4.dp))
                HorizontalDivider(color = ImmortalGold.copy(alpha = 0.28f))
                Spacer(modifier = Modifier.height(4.dp))

                // 3. Active Tab Content
                Box(modifier = Modifier.weight(1f)) {
                    when (selectedTab) {
                        0 -> ProfileStatsTab(
                            player = player,
                            classAccent = classAccent,
                            quest = quest,
                            onJumpToUpgrade = { selectedTab = 1 },
                            onJumpToInventory = { selectedTab = 2 },
                            onJumpToSkills = { selectedTab = 3 },
                        )
                        1 -> StatUpgradeTab(
                            player = player,
                            onUpgradeStat = onUpgradeStat,
                        )
                        2 -> InventoryAndEquipmentTab(
                            player = player,
                            classAccent = classAccent,
                            inspectedItem = inspectedBagItem,
                            onInspectItem = { inspectedBagItem = it },
                            onDismissInspect = { inspectedBagItem = null },
                            onEquipItem = {
                                inspectedBagItem = null
                                onEquipItem(it)
                            },
                            onUnequipSlot = onUnequipSlot,
                            onDiscardItem = {
                                inspectedBagItem = null
                                onDiscardItem(it)
                            },
                            onUseConsumable = {
                                inspectedBagItem = null
                                onUseConsumable(it)
                            },
                        )
                        else -> SkillLearningTab(
                            player = player,
                            skills = skills,
                            classAccent = classAccent,
                            onLearnOrUpgradeSkill = onLearnOrUpgradeSkill,
                        )
                    }
                }

                Spacer(modifier = Modifier.height(5.dp))

                // 4. Compact Bottom Currency + Cloud Save / Account Strip
                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .background(Color(0xFF07101F))
                            .border(0.8.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(8.dp))
                            .padding(horizontal = 8.dp, vertical = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "Linh Thạch: ${formatVN(player.linhThach.toLong())}",
                            color = ImmortalGold,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.ExtraBold,
                        )
                        Text(
                            text = "Khí Vận: ${formatVN(player.khiVan)}",
                            color = Color(0xFF34D399),
                            fontSize = 10.sp,
                            fontWeight = FontWeight.ExtraBold,
                        )
                        Text(
                            text = "SM: ${formatVN(player.sucManh)}",
                            color = SpiritCyan,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.ExtraBold,
                        )
                    }

                    if (onSaveNow != null || onSignOut != null) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .background(Color(0xFF0A1426))
                                .border(0.8.dp, SpiritCyan.copy(alpha = 0.25f), RoundedCornerShape(8.dp))
                                .padding(horizontal = 8.dp, vertical = 3.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = buildString {
                                    if (!accountEmail.isNullOrBlank()) {
                                        append(accountEmail)
                                        append(" · ")
                                    }
                                    append(if (isSaving) "Đang lưu..." else lastSavedText ?: "Tự động lưu")
                                },
                                color = TextSecondary,
                                fontSize = 8.5.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f),
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                if (onSaveNow != null) {
                                    Surface(
                                        color = Color(0xFF15803D),
                                        shape = RoundedCornerShape(5.dp),
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(5.dp))
                                            .clickable(enabled = !isSaving, onClick = onSaveNow)
                                            .testTag("save_now_button"),
                                    ) {
                                        Text(
                                            text = "Lưu ngay",
                                            color = Color.White,
                                            fontSize = 8.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                                        )
                                    }
                                }
                                if (onSignOut != null) {
                                    Surface(
                                        color = Color(0xFF334155),
                                        shape = RoundedCornerShape(5.dp),
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(5.dp))
                                            .clickable(onClick = onSignOut)
                                            .testTag("sign_out_button"),
                                    ) {
                                        Text(
                                            text = "Đăng xuất",
                                            color = Color(0xFFFCA5A5),
                                            fontSize = 8.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DrawerTabButton(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    testTag: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val bg = if (selected) {
        Brush.verticalGradient(listOf(Color(0xFF4ADE80), Color(0xFF16A34A)))
    } else {
        Brush.verticalGradient(listOf(Color(0xFF1E293B), Color(0xFF0F172A)))
    }
    Surface(
        modifier = modifier
            .height(30.dp)
            .clip(RoundedCornerShape(7.dp))
            .clickable(onClick = onClick)
            .testTag(testTag),
        shape = RoundedCornerShape(7.dp),
        color = Color.Transparent,
        border = BorderStroke(
            width = if (selected) 1.5.dp else 1.dp,
            color = if (selected) Color(0xFFBBF7D0) else ImmortalGold.copy(alpha = 0.3f),
        ),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(bg)
                .padding(horizontal = 4.dp),
            contentAlignment = Alignment.Center,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(3.dp),
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = label,
                    tint = if (selected) Color.White else TextSecondary,
                    modifier = Modifier.size(12.dp),
                )
                Text(
                    text = label,
                    color = if (selected) Color.White else TextSecondary,
                    fontSize = 9.5.sp,
                    fontWeight = FontWeight.ExtraBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun ProfileStatsTab(
    player: PlayerState,
    classAccent: Color,
    quest: QuestState?,
    onJumpToUpgrade: () -> Unit,
    onJumpToInventory: () -> Unit,
    onJumpToSkills: () -> Unit,
) {
    val nextMilestone = when {
        player.sucManh < 10_000L -> 10_000L
        player.sucManh < 100_000L -> ((player.sucManh / 10_000L) + 1L) * 10_000L
        else -> PlayerState.AURA_UNLOCK_SUC_MANH
    }
    val smFrac = (player.sucManh.toFloat() / nextMilestone.toFloat()).coerceIn(0f, 1f)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        // Side-by-side 2-Column Core Overview: Left (Hero + Equipped Gear), Right (5 Core Stats + Quick Actions)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.Top,
        ) {
            // Left Column: Hero Art + Realm + 4 Equipped Slots
            Column(
                modifier = Modifier
                    .weight(0.95f)
                    .clip(RoundedCornerShape(9.dp))
                    .background(Color.White.copy(alpha = 0.04f))
                    .padding(5.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(3.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    Box(
                        modifier = Modifier.size(44.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        if (player.hasAura) {
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(CircleShape)
                                    .background(
                                        Brush.radialGradient(
                                            colors = listOf(
                                                classAccent.copy(alpha = 0.38f),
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
                            modifier = Modifier.fillMaxSize(),
                        )
                    }
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        Text(
                            text = "${player.realmName} · C.${player.level}",
                            color = SpiritCyan,
                            fontSize = 8.5.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(4.dp)
                                .clip(RoundedCornerShape(3.dp))
                                .background(Color(0xFF1E293B)),
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxHeight()
                                    .fillMaxWidth(smFrac)
                                    .background(Brush.horizontalGradient(listOf(SpiritCyan, ImmortalGold))),
                            )
                        }
                        Text(
                            text = if (player.hasAura) "Hào Quang: Mở" else "Hào Quang: 1.5M",
                            color = if (player.hasAura) ImmortalGold else TextMuted,
                            fontSize = 7.5.sp,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }

                Text(
                    text = "TRANG BỊ ĐANG MẶC",
                    color = ImmortalGold,
                    fontSize = 8.5.sp,
                    fontWeight = FontWeight.ExtraBold,
                    modifier = Modifier.align(Alignment.Start),
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(3.dp),
                ) {
                    EquipSlotCard(EquipSlot.VU_KHI, player.equippedItems[EquipSlot.VU_KHI], classAccent, Modifier.weight(1f))
                    EquipSlotCard(EquipSlot.AO_GIAP, player.equippedItems[EquipSlot.AO_GIAP], classAccent, Modifier.weight(1f))
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(3.dp),
                ) {
                    EquipSlotCard(EquipSlot.NGOC_BOI, player.equippedItems[EquipSlot.NGOC_BOI], classAccent, Modifier.weight(1f))
                    EquipSlotCard(EquipSlot.GIAY, player.equippedItems[EquipSlot.GIAY], classAccent, Modifier.weight(1f))
                }
            }

            // Right Column: 5 Core Stats + Quick Jump Buttons
            Column(
                modifier = Modifier
                    .weight(1.05f)
                    .clip(RoundedCornerShape(9.dp))
                    .background(Color.White.copy(alpha = 0.04f))
                    .padding(5.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = "CHỈ SỐ NHÂN VẬT",
                    color = ImmortalGold,
                    fontSize = 9.sp,
                    fontWeight = FontWeight.ExtraBold,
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

                Spacer(modifier = Modifier.height(2.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Button(
                        onClick = onJumpToUpgrade,
                        modifier = Modifier.weight(1f).height(26.dp),
                        shape = RoundedCornerShape(6.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = ImmortalGold, contentColor = ObsidianBg),
                        contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 4.dp, vertical = 0.dp),
                    ) {
                        Text("Nâng", fontSize = 8.5.sp, fontWeight = FontWeight.Bold)
                    }
                    OutlinedButton(
                        onClick = onJumpToInventory,
                        modifier = Modifier.weight(1f).height(26.dp),
                        shape = RoundedCornerShape(6.dp),
                        border = BorderStroke(1.dp, SpiritCyan.copy(alpha = 0.7f)),
                        contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 4.dp, vertical = 0.dp),
                    ) {
                        Text("Đồ (${player.bagItems.size})", color = SpiritCyan, fontSize = 8.5.sp, fontWeight = FontWeight.Bold)
                    }
                    OutlinedButton(
                        onClick = onJumpToSkills,
                        modifier = Modifier.weight(1f).height(26.dp),
                        shape = RoundedCornerShape(6.dp),
                        border = BorderStroke(1.dp, Color(0xFF4ADE80).copy(alpha = 0.7f)),
                        contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 4.dp, vertical = 0.dp),
                    ) {
                        Text("Skill", color = Color(0xFF4ADE80), fontSize = 8.5.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        if (quest != null) {
            Surface(
                color = Color.White.copy(alpha = 0.04f),
                shape = RoundedCornerShape(8.dp),
                border = BorderStroke(0.8.dp, ImmortalGold.copy(alpha = 0.3f)),
            ) {
                Column(modifier = Modifier.fillMaxWidth().padding(6.dp)) {
                    Text(
                        text = "Nhiệm vụ: ${quest.title}",
                        color = ImmortalGold,
                        fontSize = 9.5.sp,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = quest.objectiveText,
                        color = TextSecondary,
                        fontSize = 9.sp,
                        lineHeight = 12.sp,
                    )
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
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Surface(
            color = Color.White.copy(alpha = 0.05f),
            shape = RoundedCornerShape(10.dp),
            border = BorderStroke(1.dp, ImmortalGold.copy(alpha = 0.55f)),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Điểm Khí Vận: ${formatVN(player.khiVan)}",
                        color = ImmortalGold,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.ExtraBold,
                        modifier = Modifier.testTag("khi_van_balance"),
                    )
                    Text(
                        text = "1 Sức Đánh = 1 Sức Mạnh & 1 Khí Vận (+${player.bonusSmKvPercent}% đồ)",
                        color = TextSecondary,
                        fontSize = 9.5.sp,
                    )
                }
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            items(StatUpgradeType.entries) { stat ->
                val currentValue = when (stat) {
                    StatUpgradeType.HP -> "${player.maxHp}"
                    StatUpgradeType.KI -> "${player.maxKi}"
                    StatUpgradeType.ATK -> "${player.totalAtk}"
                    StatUpgradeType.DEF -> "${player.totalDef}"
                    StatUpgradeType.CRIT -> "${player.totalCritPercent}%"
                }
                val canAffordOne = player.khiVan >= stat.costPerStep &&
                    (stat != StatUpgradeType.CRIT || player.baseCritPercent < 100)
                val canAffordTen = player.khiVan >= stat.costPerStep * 10 &&
                    (stat != StatUpgradeType.CRIT || player.baseCritPercent < 100)

                Surface(
                    color = Color.White.copy(alpha = 0.05f),
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.12f)),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 9.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "${stat.label}: $currentValue",
                                color = TextPrimary,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Bold,
                            )
                            Text(
                                text = "${stat.bonusDesc} · ${stat.costPerStep} KV",
                                color = TextSecondary,
                                fontSize = 9.5.sp,
                            )
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            Button(
                                onClick = { onUpgradeStat(stat, 1) },
                                enabled = canAffordOne,
                                shape = RoundedCornerShape(7.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = ImmortalGold,
                                    contentColor = ObsidianBg,
                                ),
                                contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                                modifier = Modifier
                                    .height(32.dp)
                                    .testTag("upgrade_${stat.name.lowercase()}_1"),
                            ) {
                                Icon(Icons.Default.AddCircle, contentDescription = null, modifier = Modifier.size(12.dp))
                                Spacer(Modifier.width(3.dp))
                                Text("+1", fontSize = 10.sp, fontWeight = FontWeight.Bold)
                            }
                            OutlinedButton(
                                onClick = { onUpgradeStat(stat, 10) },
                                enabled = canAffordTen,
                                shape = RoundedCornerShape(7.dp),
                                border = BorderStroke(
                                    1.dp,
                                    if (canAffordTen) SpiritCyan else TextMuted.copy(alpha = 0.3f),
                                ),
                                contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                                modifier = Modifier
                                    .height(32.dp)
                                    .testTag("upgrade_${stat.name.lowercase()}_10"),
                            ) {
                                Text(
                                    text = "+10",
                                    color = if (canAffordTen) SpiritCyan else TextMuted,
                                    fontSize = 10.sp,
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
    inspectedItem: GameItem?,
    onInspectItem: (GameItem) -> Unit,
    onDismissInspect: () -> Unit,
    onEquipItem: (GameItem) -> Unit,
    onUnequipSlot: (EquipSlot) -> Unit,
    onDiscardItem: (GameItem) -> Unit,
    onUseConsumable: (GameItem) -> Unit,
) {
    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        // Equipped 4 Slots Compact Grid with Unequip option
        Text(
            text = "TRANG BỊ ĐANG MẶC",
            color = ImmortalGold,
            fontSize = 10.5.sp,
            fontWeight = FontWeight.ExtraBold,
        )
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                EquippedMiniRow(
                    slot = EquipSlot.VU_KHI,
                    item = player.equippedItems[EquipSlot.VU_KHI],
                    accent = classAccent,
                    onUnequip = { onUnequipSlot(EquipSlot.VU_KHI) },
                    modifier = Modifier.weight(1f),
                )
                EquippedMiniRow(
                    slot = EquipSlot.AO_GIAP,
                    item = player.equippedItems[EquipSlot.AO_GIAP],
                    accent = classAccent,
                    onUnequip = { onUnequipSlot(EquipSlot.AO_GIAP) },
                    modifier = Modifier.weight(1f),
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                EquippedMiniRow(
                    slot = EquipSlot.NGOC_BOI,
                    item = player.equippedItems[EquipSlot.NGOC_BOI],
                    accent = classAccent,
                    onUnequip = { onUnequipSlot(EquipSlot.NGOC_BOI) },
                    modifier = Modifier.weight(1f),
                )
                EquippedMiniRow(
                    slot = EquipSlot.GIAY,
                    item = player.equippedItems[EquipSlot.GIAY],
                    accent = classAccent,
                    onUnequip = { onUnequipSlot(EquipSlot.GIAY) },
                    modifier = Modifier.weight(1f),
                )
            }
        }

        // Classic NRO Item Inspection Card (shown when tapping a bag item)
        if (inspectedItem != null) {
            Surface(
                color = Color(0xFFFDF8EE),
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.8.dp, Color(0xFFD97706)),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = inspectedItem.name,
                            color = Color(0xFFB91C1C),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.ExtraBold,
                        )
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Đóng chi tiết",
                            tint = Color(0xFF475569),
                            modifier = Modifier
                                .size(18.dp)
                                .clickable(onClick = onDismissInspect),
                        )
                    }
                    Text(
                        text = inspectedItem.description,
                        color = Color(0xFF15803D),
                        fontSize = 10.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Button(
                            onClick = {
                                if (inspectedItem.isConsumable) onUseConsumable(inspectedItem)
                                else onEquipItem(inspectedItem)
                            },
                            modifier = Modifier.weight(1f).height(32.dp),
                            shape = RoundedCornerShape(8.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color(0xFF16A34A),
                                contentColor = Color.White,
                            ),
                            contentPadding = androidx.compose.foundation.layout.PaddingValues(4.dp),
                        ) {
                            Text(
                                text = if (inspectedItem.isConsumable) "Sử dụng" else "Trang bị",
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                        Button(
                            onClick = { onDiscardItem(inspectedItem) },
                            modifier = Modifier.weight(0.75f).height(32.dp),
                            shape = RoundedCornerShape(8.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color(0xFFEA580C),
                                contentColor = Color.White,
                            ),
                            contentPadding = androidx.compose.foundation.layout.PaddingValues(4.dp),
                        ) {
                            Icon(Icons.Default.DeleteOutline, contentDescription = null, modifier = Modifier.size(13.dp))
                            Spacer(Modifier.width(3.dp))
                            Text("Bỏ ra", fontSize = 10.5.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        // Bag Items List
        Text(
            text = "TÚI ĐỒ & VẬT PHẨM (${player.bagItems.size})",
            color = SpiritCyan,
            fontSize = 10.5.sp,
            fontWeight = FontWeight.ExtraBold,
        )

        if (player.bagItems.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color.White.copy(alpha = 0.04f)),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = "Kho đồ trống. Đánh Lợn Rừng, Quỷ Cẩu hoặc Boss Ma Tôn để nhặt trang bị!",
                    color = TextMuted,
                    fontSize = 11.sp,
                    modifier = Modifier.padding(12.dp),
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                items(player.bagItems, key = { it.id }) { item ->
                    BagItemRow(
                        item = item,
                        onInspect = { onInspectItem(item) },
                        onAction = {
                            if (item.isConsumable) onUseConsumable(item) else onEquipItem(item)
                        },
                    )
                }
            }
        }
    }
}

/**
 * Classic Ngọc Rồng Online Skill Learning & Upgrade Tab (inspired by Screenshot 4).
 */
@Composable
private fun SkillLearningTab(
    player: PlayerState,
    skills: List<SkillSlotInfo>,
    classAccent: Color,
    onLearnOrUpgradeSkill: (String) -> Unit,
) {
    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Surface(
            color = Color.White.copy(alpha = 0.05f),
            shape = RoundedCornerShape(10.dp),
            border = BorderStroke(1.dp, Color(0xFF4ADE80).copy(alpha = 0.5f)),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column {
                    Text(
                        text = "Bí Kíp Môn Phái · ${player.cultivatorClass.displayName}",
                        color = Color(0xFF4ADE80),
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.ExtraBold,
                    )
                    Text(
                        text = "Dùng Sức Mạnh & Điểm Khí Vận để lĩnh ngộ hoặc thăng cấp chiêu thức",
                        color = TextSecondary,
                        fontSize = 9.5.sp,
                    )
                }
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            items(skills, key = { it.id }) { skill ->
                val upgradeCost = if (skill.isLocked) skill.learnCostKhiVan else skill.learnCostKhiVan + skill.level * 100L
                val hasEnoughSm = !skill.isLocked || player.sucManh >= skill.requiredSucManh
                val hasEnoughKv = player.khiVan >= upgradeCost
                val isMax = skill.level >= skill.maxLevel
                val canLearnOrUpgrade = !isMax && hasEnoughSm && hasEnoughKv

                Surface(
                    color = if (skill.isLocked) Color(0xFF0E1729) else classAccent.copy(alpha = 0.11f),
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(
                        1.dp,
                        if (skill.isLocked) Color.White.copy(alpha = 0.14f) else ImmortalGold.copy(alpha = 0.6f),
                    ),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        // Left Skill Icon Box (like Screenshot 4)
                        Box(
                            modifier = Modifier
                                .size(42.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(
                                    if (skill.isLocked) Color(0xFF1E293B) else ImmortalGold.copy(alpha = 0.16f),
                                )
                                .border(
                                    1.2.dp,
                                    if (skill.isLocked) TextMuted.copy(alpha = 0.4f) else ImmortalGold,
                                    RoundedCornerShape(10.dp),
                                ),
                            contentAlignment = Alignment.Center,
                        ) {
                            when {
                                skill.isLocked -> Icon(
                                    imageVector = Icons.Default.Lock,
                                    contentDescription = "Chưa học",
                                    tint = ImmortalGold.copy(alpha = 0.8f),
                                    modifier = Modifier.size(18.dp),
                                )
                                skill.id.endsWith("1") -> Image(
                                    painter = painterResource(id = R.drawable.icon_skill_1_gold),
                                    contentDescription = skill.name,
                                    contentScale = ContentScale.Fit,
                                    modifier = Modifier.fillMaxSize().padding(3.dp),
                                )
                                skill.isShieldBuff -> Icon(
                                    imageVector = Icons.Default.Shield,
                                    contentDescription = skill.name,
                                    tint = Color(0xFF34D399),
                                    modifier = Modifier.size(22.dp),
                                )
                                else -> Icon(
                                    imageVector = Icons.Default.FlashOn,
                                    contentDescription = skill.name,
                                    tint = classAccent,
                                    modifier = Modifier.size(22.dp),
                                )
                            }
                        }

                        // Middle Skill Details + Mastery Bar
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(2.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = skill.name,
                                    color = if (skill.isLocked) TextSecondary else SpiritCyan,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                )
                                Text(
                                    text = if (skill.isLocked) "Chưa học" else "Cấp: ${skill.level}/${skill.maxLevel}",
                                    color = if (skill.isLocked) TextMuted else ImmortalGold,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                )
                            }

                            Text(
                                text = skill.description,
                                color = TextSecondary,
                                fontSize = 9.5.sp,
                                lineHeight = 12.5.sp,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )

                            if (skill.isLocked) {
                                Text(
                                    text = "Yêu cầu: ${formatVN(skill.requiredSucManh)} SM · ${formatVN(upgradeCost)} Khí Vận",
                                    color = if (hasEnoughSm && hasEnoughKv) Color(0xFF4ADE80) else Color(0xFFFCA5A5),
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.SemiBold,
                                )
                            } else {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    Text(
                                        text = "Thành thạo:",
                                        color = Color(0xFF4ADE80),
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.Bold,
                                    )
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(6.dp)
                                            .clip(RoundedCornerShape(3.dp))
                                            .background(Color(0xFF1E293B)),
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxHeight()
                                                .fillMaxWidth((skill.masteryPercent / 100f).coerceIn(0f, 1f))
                                                .background(Color(0xFF4ADE80)),
                                        )
                                    }
                                    Text(
                                        text = "${skill.masteryPercent}%",
                                        color = TextPrimary,
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.Bold,
                                    )
                                }
                            }
                        }

                        // Right Learn / Upgrade Button
                        Button(
                            onClick = { onLearnOrUpgradeSkill(skill.id) },
                            enabled = canLearnOrUpgrade,
                            shape = RoundedCornerShape(8.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (skill.isLocked) Color(0xFF16A34A) else ImmortalGold,
                                contentColor = if (skill.isLocked) Color.White else ObsidianBg,
                            ),
                            contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                            modifier = Modifier
                                .height(34.dp)
                                .testTag("learn_skill_${skill.id}"),
                        ) {
                            Text(
                                text = when {
                                    isMax -> "Tối đa"
                                    skill.isLocked -> "Học"
                                    else -> "+Cấp (${upgradeCost})"
                                },
                                fontSize = 9.5.sp,
                                fontWeight = FontWeight.ExtraBold,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun EquippedMiniRow(
    slot: EquipSlot,
    item: GameItem?,
    accent: Color,
    onUnequip: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        color = if (item != null) accent.copy(alpha = 0.12f) else Color.White.copy(alpha = 0.04f),
        shape = RoundedCornerShape(8.dp),
        border = BorderStroke(
            0.9.dp,
            if (item != null) accent.copy(alpha = 0.6f) else Color.White.copy(alpha = 0.14f),
        ),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 7.dp, vertical = 5.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = slot.label,
                    color = TextMuted,
                    fontSize = 8.5.sp,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    text = item?.name ?: "Trống",
                    color = if (item != null) TextPrimary else TextMuted,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (item != null) {
                Text(
                    text = "Tháo",
                    color = Color(0xFFFBBF24),
                    fontSize = 9.sp,
                    fontWeight = FontWeight.ExtraBold,
                    modifier = Modifier
                        .clip(RoundedCornerShape(5.dp))
                        .background(Color(0x33FBBF24))
                        .clickable(onClick = onUnequip)
                        .padding(horizontal = 5.dp, vertical = 2.dp),
                )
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
            .clip(RoundedCornerShape(5.dp))
            .background(Color.White.copy(alpha = 0.05f))
            .padding(horizontal = 6.dp, vertical = 1.5.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = color,
                modifier = Modifier.size(11.dp),
            )
            Text(text = label, color = TextSecondary, fontSize = 9.5.sp)
        }
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(3.dp),
        ) {
            Text(
                text = value,
                color = TextPrimary,
                fontSize = 9.5.sp,
                fontWeight = FontWeight.Bold,
            )
            if (bonusText != null) {
                Text(
                    text = "($bonusText)",
                    color = Color(0xFF34D399),
                    fontSize = 8.5.sp,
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
        modifier = modifier.height(34.dp),
        shape = RoundedCornerShape(7.dp),
        color = if (item != null) accent.copy(alpha = 0.12f) else Color.White.copy(alpha = 0.04f),
        border = BorderStroke(
            width = 0.9.dp,
            color = if (item != null) accent.copy(alpha = 0.65f) else Color.White.copy(alpha = 0.14f),
        ),
    ) {
        Column(
            modifier = Modifier.fillMaxSize().padding(horizontal = 6.dp, vertical = 3.dp),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = slot.label,
                    color = TextMuted,
                    fontSize = 7.5.sp,
                    fontWeight = FontWeight.Bold,
                )
                if (item != null && item.bonusSmKvPercent > 0) {
                    Text(
                        text = "+${item.bonusSmKvPercent}%",
                        color = ImmortalGold,
                        fontSize = 7.5.sp,
                        fontWeight = FontWeight.ExtraBold,
                    )
                }
            }
            Text(
                text = item?.name ?: "Trống",
                color = if (item != null) TextPrimary else TextMuted,
                fontSize = 9.sp,
                fontWeight = if (item != null) FontWeight.Bold else FontWeight.Normal,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun BagItemRow(
    item: GameItem,
    onInspect: () -> Unit,
    onAction: () -> Unit,
) {
    Surface(
        modifier = Modifier
            .clip(RoundedCornerShape(9.dp))
            .clickable(onClick = onInspect),
        color = Color.White.copy(alpha = 0.05f),
        shape = RoundedCornerShape(9.dp),
        border = BorderStroke(0.9.dp, Color.White.copy(alpha = 0.14f)),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    Text(
                        text = if (item.quantity > 1) "${item.name} x${item.quantity}" else item.name,
                        color = TextPrimary,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                    )
                    if (item.bonusSmKvPercent > 0) {
                        Text(
                            text = "+${item.bonusSmKvPercent}% SM/KV",
                            color = ImmortalGold,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.ExtraBold,
                        )
                    }
                }
                Text(
                    text = item.description,
                    color = TextSecondary,
                    fontSize = 9.5.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Spacer(modifier = Modifier.width(6.dp))
            Button(
                onClick = onAction,
                shape = RoundedCornerShape(7.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (item.isConsumable) Color(0xFF10B981) else SpiritCyan,
                    contentColor = ObsidianBg,
                ),
                contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 9.dp, vertical = 3.dp),
                modifier = Modifier.height(30.dp),
            ) {
                Text(
                    text = if (item.isConsumable) "Dùng" else "Trang bị",
                    fontSize = 10.sp,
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

package com.example.game.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateOffsetAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Assignment
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.FlashOn
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.LocalPharmacy
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.QuestionAnswer
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.hypot
import kotlin.math.roundToInt
import com.example.R
import com.example.game.model.CultivatorClass
import com.example.game.model.GameMapId
import com.example.game.model.GameUiState
import com.example.game.model.SkillSlotInfo
import com.example.ui.theme.DemonCrimson
import com.example.ui.theme.DemonViolet
import com.example.ui.theme.HpRed
import com.example.ui.theme.ImmortalGold
import com.example.ui.theme.KiBlueBright
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.ObsidianPanel
import com.example.ui.theme.SpiritCyan
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

import androidx.compose.material.icons.automirrored.filled.MenuOpen
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.MusicOff
import androidx.compose.material.icons.filled.School

@Composable
fun GameHudOverlay(
    state: GameUiState,
    onOpenProfile: () -> Unit,
    onOpenUpgrade: () -> Unit,
    onOpenInventory: () -> Unit,
    onOpenSkills: () -> Unit = {},
    onToggleQuest: () -> Unit,
    onSwitchMap: (GameMapId) -> Unit,
    onMoveLeftChanged: (Boolean) -> Unit,
    onMoveRightChanged: (Boolean) -> Unit,
    onFlyHeldChanged: (Boolean) -> Unit,
    onAttack: () -> Unit,
    onUseSkill1: () -> Unit,
    onUseSkillSlot: (Int) -> Unit = { idx -> if (idx == 0) onUseSkill1() },
    onLockedSkillClick: (SkillSlotInfo) -> Unit,
    onInteract: () -> Unit,
    onUsePotion: () -> Unit,
    onToggleSound: () -> Unit = {},
    onToggleMusic: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val classAccent = if (state.player.cultivatorClass == CultivatorClass.KIEM_TU) SpiritCyan else DemonViolet
    val potionCount = state.player.bagItems.firstOrNull { it.isConsumable }?.quantity ?: 0
    var topBarCompact by remember { mutableStateOf(false) }

    Box(
        modifier = modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(horizontal = 10.dp, vertical = 6.dp),
    ) {
        // TOP BAR: Profile Pill + Collapsible Quick Menu (Map / Upgrade / Bag / Skills / Audio) + Quest Tracker
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.TopCenter),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Top,
        ) {
            Row(
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                PlayerProfileHudCard(
                    state = state,
                    accent = classAccent,
                    onClick = onOpenProfile,
                )

                Column(
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        // Compact toggle to collapse/expand top quick menu buttons ("có thể đóng mở để gọn")
                        Surface(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(RoundedCornerShape(9.dp))
                                .clickable { topBarCompact = !topBarCompact }
                                .testTag("hud_menu_toggle"),
                            color = ObsidianPanel,
                            shape = RoundedCornerShape(9.dp),
                            border = BorderStroke(1.dp, ImmortalGold.copy(alpha = 0.65f)),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = if (topBarCompact) Icons.Default.Menu else Icons.AutoMirrored.Filled.MenuOpen,
                                    contentDescription = if (topBarCompact) "Mở thanh chức năng" else "Thu gọn thanh chức năng",
                                    tint = ImmortalGold,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        }

                        AnimatedVisibility(visible = !topBarCompact) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                MapChipButton(
                                    currentMap = state.currentMap,
                                    onQuickTeleport = {
                                        val next = when (state.currentMap) {
                                            GameMapId.TIEN_GIA -> GameMapId.NUI_PHONG_CHAU
                                            GameMapId.NUI_PHONG_CHAU -> GameMapId.QUY_VUC
                                            GameMapId.QUY_VUC -> GameMapId.TIEN_GIA
                                        }
                                        onSwitchMap(next)
                                    },
                                )

                                HudAudioChip(
                                    active = state.soundEnabled,
                                    icon = if (state.soundEnabled) Icons.AutoMirrored.Filled.VolumeUp else Icons.AutoMirrored.Filled.VolumeOff,
                                    contentDesc = if (state.soundEnabled) "Tắt hiệu ứng âm thanh" else "Bật hiệu ứng âm thanh",
                                    testTag = "hud_sound_toggle",
                                    onClick = onToggleSound,
                                )
                                HudAudioChip(
                                    active = state.musicEnabled,
                                    icon = if (state.musicEnabled) Icons.Default.MusicNote else Icons.Default.MusicOff,
                                    contentDesc = if (state.musicEnabled) "Tắt nhạc nền" else "Bật nhạc nền",
                                    testTag = "hud_music_toggle",
                                    onClick = onToggleMusic,
                                )
                            }
                        }
                    }

                    AnimatedVisibility(visible = !topBarCompact) {
                        QuickCultivationChips(
                            khiVan = state.player.khiVan,
                            onOpenUpgrade = onOpenUpgrade,
                            onOpenInventory = onOpenInventory,
                            onOpenSkills = onOpenSkills,
                        )
                    }
                }
            }

            // Top-Right: Collapsible Quest Tracker
            CollapsibleQuestTracker(
                state = state,
                onToggle = onToggleQuest,
            )
        }

        // TOP-CENTER TRANSIENT NOTICE BANNER
        AnimatedVisibility(
            visible = state.bannerMessage != null,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 64.dp),
        ) {
            Surface(
                color = Color(0xDF0B172A),
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, ImmortalGold.copy(alpha = 0.75f)),
            ) {
                Text(
                    text = state.bannerMessage.orEmpty(),
                    color = ImmortalGold,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                )
            }
        }

        // BOTTOM CONTROLS: Movement Pad (Left) & Skill Bar + Attack Button (Right)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.BottomCenter),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Bottom,
        ) {
            // Bottom-Left: D-Pad Left / Right + Jump & Fly
            MovementControlCluster(
                accent = classAccent,
                onMoveLeftChanged = onMoveLeftChanged,
                onMoveRightChanged = onMoveRightChanged,
                onFlyHeldChanged = onFlyHeldChanged,
            )

            // Bottom-Right: Contextual Interact + Potion + 4 Locked Skill Slots + Attack Button
            Column(
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                // Contextual Interact Button when near NPC, Shrine, or Portal
                val interactLabel = when {
                    state.nearPortal && state.portalDestination == GameMapId.NUI_PHONG_CHAU -> "Vào Núi Phong Châu"
                    state.nearPortal && state.portalDestination == GameMapId.QUY_VUC -> "Tiến Vào Quỷ Vực"
                    state.nearPortal && state.portalDestination == GameMapId.TIEN_GIA -> "Về Tiên Gia"
                    state.nearNpc -> "Nói chuyện Sư Phụ"
                    state.nearShrine -> "Hồi Phục Tiên Tuyền"
                    else -> null
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (interactLabel != null) {
                        Surface(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable(onClick = onInteract)
                                .testTag("interact_button"),
                            color = ImmortalGold,
                            shape = RoundedCornerShape(12.dp),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Default.QuestionAnswer,
                                    contentDescription = interactLabel,
                                    tint = ObsidianBg,
                                    modifier = Modifier.size(16.dp),
                                )
                                Text(
                                    text = interactLabel,
                                    color = ObsidianBg,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                        }
                    }

                    // Quick Healing Pill Button
                    Surface(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable(onClick = onUsePotion)
                            .testTag("use_potion_button"),
                        color = ObsidianPanel,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, Color(0xFF34D399).copy(alpha = 0.7f)),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Default.LocalPharmacy,
                                contentDescription = "Dùng Hồi Huyết Đan",
                                tint = Color(0xFF34D399),
                                modifier = Modifier.size(16.dp),
                            )
                            Text(
                                text = "Đan ($potionCount)",
                                color = TextPrimary,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                    }
                }

                // Skill Slots (Skill 1 + learnable Skills 2-4) + Main Round Attack Button
                Row(
                    verticalAlignment = Alignment.Bottom,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    state.lockedSkills.forEachIndexed { idx, skill ->
                        if (!skill.isLocked && idx == 0) {
                            Skill1ActionButton(
                                skill = skill,
                                cooldownMs = state.skillCooldownsMs.getOrElse(0) { state.skill1CooldownMs },
                                maxCooldownMs = state.skillMaxCooldownsMs.getOrElse(0) { state.skill1MaxCooldownMs },
                                onClick = { onUseSkillSlot(0) },
                            )
                        } else if (!skill.isLocked) {
                            UnlockedExtraSkillButton(
                                skill = skill,
                                index = idx,
                                accent = classAccent,
                                cooldownMs = state.skillCooldownsMs.getOrElse(idx) { 0L },
                                maxCooldownMs = state.skillMaxCooldownsMs.getOrElse(idx) { 12_000L },
                                onClick = { onUseSkillSlot(idx) },
                            )
                        } else {
                            LockedSkillSlotButton(
                                skill = skill,
                                index = idx,
                                onClick = { onLockedSkillClick(skill) },
                            )
                        }
                    }

                    Spacer(modifier = Modifier.width(4.dp))

                    // Primary Round Normal Attack Button
                    AttackActionButton(
                        onAttack = onAttack,
                    )
                }
            }
        }
    }
}

@Composable
private fun PlayerProfileHudCard(
    state: GameUiState,
    accent: Color,
    onClick: () -> Unit,
) {
    val player = state.player
    val hpFraction = (player.currentHp.toFloat() / player.maxHp.toFloat()).coerceIn(0f, 1f)
    val kiFraction = (player.currentKi.toFloat() / player.maxKi.toFloat()).coerceIn(0f, 1f)

    Surface(
        modifier = Modifier
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .testTag("open_profile_button"),
        color = ObsidianPanel,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.4.dp, accent.copy(alpha = 0.75f)),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Box {
                Image(
                    painter = painterResource(id = R.drawable.char_portrait),
                    contentDescription = "Hồ sơ nhân vật",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(42.dp)
                        .clip(CircleShape)
                        .border(1.8.dp, ImmortalGold, CircleShape),
                )
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .clip(RoundedCornerShape(6.dp))
                        .background(accent)
                        .padding(horizontal = 3.dp, vertical = 1.dp),
                ) {
                    Text(
                        text = "C.${player.level}",
                        color = ObsidianBg,
                        fontSize = 8.5.sp,
                        fontWeight = FontWeight.ExtraBold,
                    )
                }
            }

            Column(
                modifier = Modifier.width(132.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = player.cultivatorClass.displayName,
                        color = ImmortalGold,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Default.Person,
                            contentDescription = null,
                            tint = SpiritCyan,
                            modifier = Modifier.size(11.dp),
                        )
                        Text(
                            text = "Hồ sơ",
                            color = SpiritCyan,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                }

                // HP Bar
                HudStatBar(
                    label = "HP",
                    valueText = "${player.currentHp}/${player.maxHp}",
                    fraction = hpFraction,
                    barColor = HpRed,
                )
                // Linh Khí Bar
                HudStatBar(
                    label = "KI",
                    valueText = "${player.currentKi}/${player.maxKi}",
                    fraction = kiFraction,
                    barColor = KiBlueBright,
                )
                Text(
                    text = "${player.realmName} · SM ${player.sucManh}",
                    color = ImmortalGold.copy(alpha = 0.92f),
                    fontSize = 9.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun HudStatBar(
    label: String,
    valueText: String,
    fraction: Float,
    barColor: Color,
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(14.dp)
            .clip(RoundedCornerShape(6.dp))
            .background(Color(0xFF1E293B))
            .border(0.6.dp, Color.White.copy(alpha = 0.2f), RoundedCornerShape(6.dp)),
    ) {
        Box(
            modifier = Modifier
                .fillMaxHeight()
                .fillMaxWidth(fraction)
                .background(barColor),
        )
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 5.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = label,
                color = Color.White,
                fontSize = 8.5.sp,
                fontWeight = FontWeight.ExtraBold,
            )
            Text(
                text = valueText,
                color = Color.White,
                fontSize = 9.sp,
                fontWeight = FontWeight.Bold,
            )
        }
    }
}

@Composable
private fun MapChipButton(
    currentMap: GameMapId,
    onQuickTeleport: () -> Unit,
) {
    val mapAccent = when (currentMap) {
        GameMapId.TIEN_GIA -> SpiritCyan
        GameMapId.NUI_PHONG_CHAU -> DemonViolet
        GameMapId.QUY_VUC -> DemonCrimson
    }
    val nextLabel = when (currentMap) {
        GameMapId.TIEN_GIA -> "Qua Phong Châu"
        GameMapId.NUI_PHONG_CHAU -> "Vào Quỷ Vực"
        GameMapId.QUY_VUC -> "Về Tiên Gia"
    }
    Surface(
        modifier = Modifier
            .height(34.dp)
            .clip(RoundedCornerShape(9.dp))
            .clickable(onClick = onQuickTeleport)
            .testTag("map_switch_button"),
        color = ObsidianPanel,
        shape = RoundedCornerShape(9.dp),
        border = BorderStroke(1.dp, mapAccent.copy(alpha = 0.65f)),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Icon(
                imageVector = Icons.Default.Map,
                contentDescription = "Bản đồ",
                tint = mapAccent,
                modifier = Modifier.size(14.dp),
            )
            Column {
                Text(
                    text = currentMap.mapName,
                    color = TextPrimary,
                    fontSize = 9.5.sp,
                    fontWeight = FontWeight.Bold,
                    lineHeight = 11.sp,
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Icon(
                        imageVector = Icons.Default.SwapHoriz,
                        contentDescription = null,
                        tint = ImmortalGold,
                        modifier = Modifier.size(9.dp),
                    )
                    Text(
                        text = nextLabel,
                        color = ImmortalGold,
                        fontSize = 8.sp,
                        fontWeight = FontWeight.SemiBold,
                        lineHeight = 10.sp,
                    )
                }
            }
        }
    }
}

@Composable
private fun QuickCultivationChips(
    khiVan: Long,
    onOpenUpgrade: () -> Unit,
    onOpenInventory: () -> Unit,
    onOpenSkills: () -> Unit,
) {
    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        Surface(
            modifier = Modifier
                .height(30.dp)
                .clip(RoundedCornerShape(8.dp))
                .clickable(onClick = onOpenUpgrade)
                .testTag("open_upgrade_button"),
            color = ObsidianPanel,
            shape = RoundedCornerShape(8.dp),
            border = BorderStroke(1.dp, ImmortalGold.copy(alpha = 0.6f)),
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(3.dp),
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.TrendingUp,
                    contentDescription = "Nâng chỉ số",
                    tint = ImmortalGold,
                    modifier = Modifier.size(12.dp),
                )
                Text(
                    text = "Nâng Cấp",
                    color = TextPrimary,
                    fontSize = 9.5.sp,
                    fontWeight = FontWeight.Bold,
                )
            }
        }

        Surface(
            modifier = Modifier
                .height(30.dp)
                .clip(RoundedCornerShape(8.dp))
                .clickable(onClick = onOpenInventory)
                .testTag("open_bag_button"),
            color = ObsidianPanel,
            shape = RoundedCornerShape(8.dp),
            border = BorderStroke(1.dp, SpiritCyan.copy(alpha = 0.6f)),
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(3.dp),
            ) {
                Icon(
                    imageVector = Icons.Default.Inventory2,
                    contentDescription = "Túi đồ",
                    tint = SpiritCyan,
                    modifier = Modifier.size(12.dp),
                )
                Text(
                    text = "Túi Đồ",
                    color = TextPrimary,
                    fontSize = 9.5.sp,
                    fontWeight = FontWeight.Bold,
                )
            }
        }

        Surface(
            modifier = Modifier
                .height(30.dp)
                .clip(RoundedCornerShape(8.dp))
                .clickable(onClick = onOpenSkills)
                .testTag("open_skills_button"),
            color = ObsidianPanel,
            shape = RoundedCornerShape(8.dp),
            border = BorderStroke(1.dp, Color(0xFF4ADE80).copy(alpha = 0.65f)),
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(3.dp),
            ) {
                Icon(
                    imageVector = Icons.Default.School,
                    contentDescription = "Học kỹ năng",
                    tint = Color(0xFF4ADE80),
                    modifier = Modifier.size(12.dp),
                )
                Text(
                    text = "Kỹ Năng",
                    color = TextPrimary,
                    fontSize = 9.5.sp,
                    fontWeight = FontWeight.Bold,
                )
            }
        }
    }
}

@Composable
private fun HudAudioChip(
    active: Boolean,
    icon: ImageVector,
    contentDesc: String,
    testTag: String,
    onClick: () -> Unit,
) {
    Surface(
        modifier = Modifier
            .size(34.dp)
            .clip(RoundedCornerShape(9.dp))
            .clickable(onClick = onClick)
            .testTag(testTag),
        color = ObsidianPanel,
        shape = RoundedCornerShape(9.dp),
        border = BorderStroke(
            1.dp,
            if (active) ImmortalGold.copy(alpha = 0.65f) else TextMuted.copy(alpha = 0.35f),
        ),
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = icon,
                contentDescription = contentDesc,
                tint = if (active) ImmortalGold else TextMuted,
                modifier = Modifier.size(16.dp),
            )
        }
    }
}

@Composable
private fun CollapsibleQuestTracker(
    state: GameUiState,
    onToggle: () -> Unit,
) {
    val quest = state.quest
    Surface(
        modifier = Modifier.widthIn(min = 148.dp, max = 225.dp),
        color = ObsidianPanel,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.2.dp, ImmortalGold.copy(alpha = 0.65f)),
    ) {
        AnimatedContent(
            targetState = quest.isMinimized,
            label = "questCollapse",
        ) { minimized ->
            if (minimized) {
                Row(
                    modifier = Modifier
                        .clickable(onClick = onToggle)
                        .padding(start = 10.dp, end = 4.dp, top = 2.dp, bottom = 2.dp)
                        .testTag("quest_tracker_toggle"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.Assignment,
                        contentDescription = "Nhiệm vụ",
                        tint = ImmortalGold,
                        modifier = Modifier.size(15.dp),
                    )
                    Text(
                        text = "NV: ${quest.title}",
                        color = ImmortalGold,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                    IconButton(
                        onClick = onToggle,
                        modifier = Modifier.size(36.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Default.ExpandMore,
                            contentDescription = "Mở rộng nhiệm vụ",
                            tint = TextPrimary,
                        )
                    }
                }
            } else {
                Column(
                    modifier = Modifier.padding(start = 10.dp, end = 4.dp, top = 4.dp, bottom = 8.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.Assignment,
                                contentDescription = "Nhiệm vụ",
                                tint = ImmortalGold,
                                modifier = Modifier.size(15.dp),
                            )
                            Text(
                                text = "Nhiệm Vụ: ${quest.title}",
                                color = ImmortalGold,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                        IconButton(
                            onClick = onToggle,
                            modifier = Modifier
                                .size(36.dp)
                                .testTag("quest_tracker_toggle"),
                        ) {
                            Icon(
                                imageVector = Icons.Default.ExpandLess,
                                contentDescription = "Thu nhỏ nhiệm vụ",
                                tint = TextSecondary,
                            )
                        }
                    }
                    Text(
                        text = quest.objectiveText,
                        color = TextPrimary,
                        fontSize = 11.sp,
                        lineHeight = 15.sp,
                        modifier = Modifier.padding(end = 6.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun MovementControlCluster(
    accent: Color,
    onMoveLeftChanged: (Boolean) -> Unit,
    onMoveRightChanged: (Boolean) -> Unit,
    onFlyHeldChanged: (Boolean) -> Unit,
) {
    val wheelSizeDp = 136.dp
    val orbSizeDp = 68.dp
    val density = LocalDensity.current
    val maxThumbTravelPx = with(density) { 18.dp.toPx() }

    var activeLeft by remember { mutableStateOf(false) }
    var activeRight by remember { mutableStateOf(false) }
    var activeUp by remember { mutableStateOf(false) }
    var activeDown by remember { mutableStateOf(false) }
    var targetThumbOffset by remember { mutableStateOf(Offset.Zero) }

    val animatedThumbOffset by animateOffsetAsState(
        targetValue = targetThumbOffset,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessHigh,
        ),
        label = "dpadOrbOffset",
    )

    fun updateControls(left: Boolean, right: Boolean, up: Boolean, down: Boolean, thumb: Offset) {
        if (left != activeLeft) {
            activeLeft = left
            onMoveLeftChanged(left)
        }
        if (right != activeRight) {
            activeRight = right
            onMoveRightChanged(right)
        }
        if (up != activeUp) {
            activeUp = up
            onFlyHeldChanged(up)
        }
        activeDown = down
        targetThumbOffset = thumb
    }

    fun releaseAll() {
        updateControls(left = false, right = false, up = false, down = false, thumb = Offset.Zero)
    }

    DisposableEffect(Unit) {
        onDispose {
            releaseAll()
        }
    }

    Box(
        modifier = Modifier
            .size(wheelSizeDp)
            .clip(CircleShape)
            .pointerInput(maxThumbTravelPx) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    val cx = size.width / 2f
                    val cy = size.height / 2f
                    val radius = (minOf(size.width, size.height) / 2f).coerceAtLeast(1f)

                    fun applyPosition(pos: Offset) {
                        val dx = pos.x - cx
                        val dy = pos.y - cy
                        val nx = (dx / radius).coerceIn(-1f, 1f)
                        val ny = (dy / radius).coerceIn(-1f, 1f)
                        val dist = hypot(dx, dy)
                        val clamped = if (dist > maxThumbTravelPx && dist > 0f) {
                            Offset(dx / dist * maxThumbTravelPx, dy / dist * maxThumbTravelPx)
                        } else {
                            Offset(dx, dy)
                        }

                        val left = nx < -0.22f
                        val right = nx > 0.22f
                        val up = ny < -0.24f
                        val downDir = ny > 0.28f
                        updateControls(left = left, right = right, up = up, down = downDir, thumb = clamped)
                    }

                    applyPosition(down.position)
                    try {
                        while (true) {
                            val event = awaitPointerEvent()
                            val tracked = event.changes.firstOrNull { it.id == down.id }
                            if (tracked == null || !tracked.pressed) {
                                break
                            }
                            applyPosition(tracked.position)
                            tracked.consume()
                        }
                    } finally {
                        releaseAll()
                    }
                }
            }
            .testTag("movement_dpad_circle"),
        contentAlignment = Alignment.Center,
    ) {
        // Active directional glow feedback beneath the bronze ring
        Canvas(modifier = Modifier.fillMaxSize()) {
            val r = size.minDimension / 2f
            val c = Offset(size.width / 2f, size.height / 2f)
            val glowColor = accent.copy(alpha = 0.55f)
            val flyGlowColor = ImmortalGold.copy(alpha = 0.65f)
            if (activeLeft) {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(glowColor, Color.Transparent),
                        center = Offset(c.x - r * 0.80f, c.y),
                        radius = r * 0.34f,
                    ),
                    radius = r * 0.34f,
                    center = Offset(c.x - r * 0.80f, c.y),
                )
            }
            if (activeRight) {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(glowColor, Color.Transparent),
                        center = Offset(c.x + r * 0.80f, c.y),
                        radius = r * 0.34f,
                    ),
                    radius = r * 0.34f,
                    center = Offset(c.x + r * 0.80f, c.y),
                )
            }
            if (activeUp) {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(flyGlowColor, Color.Transparent),
                        center = Offset(c.x, c.y - r * 0.80f),
                        radius = r * 0.34f,
                    ),
                    radius = r * 0.34f,
                    center = Offset(c.x, c.y - r * 0.80f),
                )
            }
            if (activeDown) {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(SpiritCyan.copy(alpha = 0.45f), Color.Transparent),
                        center = Offset(c.x, c.y + r * 0.80f),
                        radius = r * 0.32f,
                    ),
                    radius = r * 0.32f,
                    center = Offset(c.x, c.y + r * 0.80f),
                )
            }
        }

        // Outer Bronze/Gold Cloud Ring with 4 Cyan Crystal Directional Triangles
        Image(
            painter = painterResource(id = R.drawable.dpad_outer_ring),
            contentDescription = "Bàn di chuyển Âm Dương",
            contentScale = ContentScale.Fit,
            modifier = Modifier.fillMaxSize(),
        )

        // Movable Center Yin-Yang Orb
        Image(
            painter = painterResource(id = R.drawable.dpad_center_orb),
            contentDescription = null,
            contentScale = ContentScale.Fit,
            modifier = Modifier
                .size(orbSizeDp)
                .offset {
                    IntOffset(
                        animatedThumbOffset.x.roundToInt(),
                        animatedThumbOffset.y.roundToInt(),
                    )
                },
        )

        // Non-consuming semantic & testTag quadrant anchors for Left / Right / Jump-Fly
        Box(
            modifier = Modifier
                .align(Alignment.CenterStart)
                .size(48.dp)
                .semantics { contentDescription = "Di chuyển sang trái" }
                .testTag("move_left_button"),
        )
        Box(
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .size(48.dp)
                .semantics { contentDescription = "Di chuyển sang phải" }
                .testTag("move_right_button"),
        )
        Box(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .size(48.dp)
                .semantics { contentDescription = "Nhảy và Bay" }
                .testTag("jump_button"),
        )
    }
}

@Composable
private fun LockedSkillSlotButton(
    skill: SkillSlotInfo,
    index: Int,
    onClick: () -> Unit,
) {
    Surface(
        modifier = Modifier
            .size(width = 52.dp, height = 56.dp)
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .testTag("locked_skill_$index"),
        color = Color(0xCC0A1322),
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, TextMuted.copy(alpha = 0.45f)),
    ) {
        Box(
            modifier = Modifier.fillMaxSize().padding(3.dp),
        ) {
            Column(
                modifier = Modifier.align(Alignment.Center),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(26.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.06f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Default.Lock,
                        contentDescription = "Kỹ năng chưa mở",
                        tint = ImmortalGold.copy(alpha = 0.85f),
                        modifier = Modifier.size(15.dp),
                    )
                }
                Text(
                    text = skill.name,
                    color = TextSecondary,
                    fontSize = 8.5.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = "Chưa mở",
                    color = TextMuted,
                    fontSize = 7.5.sp,
                    fontWeight = FontWeight.Bold,
                )
            }
        }
    }
}

@Composable
private fun Skill1ActionButton(
    skill: SkillSlotInfo,
    cooldownMs: Long,
    maxCooldownMs: Long,
    onClick: () -> Unit,
) {
    val isCoolingDown = cooldownMs > 0L
    val cooldownFraction = if (maxCooldownMs > 0L) {
        (cooldownMs.toFloat() / maxCooldownMs.toFloat()).coerceIn(0f, 1f)
    } else {
        0f
    }
    val secLeft = kotlin.math.ceil(cooldownMs / 1000.0).toInt().coerceAtLeast(1)

    Box(
        modifier = Modifier
            .size(56.dp)
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .testTag("skill_1_button"),
        contentAlignment = Alignment.Center,
    ) {
        Image(
            painter = painterResource(id = R.drawable.icon_skill_1_gold),
            contentDescription = "Skill 1: ${skill.name}",
            contentScale = ContentScale.Fit,
            modifier = Modifier.fillMaxSize(),
        )

        if (isCoolingDown) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(3.dp)
                    .clip(RoundedCornerShape(7.dp))
                    .background(Color(0xAA040812)),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .fillMaxHeight(cooldownFraction)
                        .align(Alignment.BottomCenter)
                        .background(Color(0x7716A34A)),
                )
            }
            Text(
                text = "${secLeft}s",
                color = Color.White,
                fontSize = 15.sp,
                fontWeight = FontWeight.ExtraBold,
            )
        } else {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(2.dp)
                    .clip(RoundedCornerShape(5.dp))
                    .background(Color(0xCC064E3B))
                    .border(0.8.dp, Color(0xFF4ADE80), RoundedCornerShape(5.dp))
                    .padding(horizontal = 4.dp, vertical = 1.dp),
            ) {
                Text(
                    text = "${skill.damagePercent}%",
                    color = Color(0xFF86EFAC),
                    fontSize = 8.sp,
                    fontWeight = FontWeight.ExtraBold,
                )
            }
        }
    }
}

@Composable
private fun UnlockedExtraSkillButton(
    skill: SkillSlotInfo,
    index: Int,
    accent: Color,
    cooldownMs: Long,
    maxCooldownMs: Long,
    onClick: () -> Unit,
) {
    val isCoolingDown = cooldownMs > 0L
    val cooldownFraction = if (maxCooldownMs > 0L) (cooldownMs.toFloat() / maxCooldownMs.toFloat()).coerceIn(0f, 1f) else 0f
    val secLeft = kotlin.math.ceil(cooldownMs / 1000.0).toInt().coerceAtLeast(1)
    val slotColor = if (skill.isShieldBuff) Color(0xFF34D399) else accent

    Box(
        modifier = Modifier
            .size(width = 54.dp, height = 56.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(ObsidianPanel)
            .border(1.6.dp, slotColor, RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .testTag("unlocked_skill_$index"),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp),
            modifier = Modifier.padding(3.dp),
        ) {
            Icon(
                imageVector = if (skill.isShieldBuff) Icons.Default.Shield else Icons.Default.FlashOn,
                contentDescription = skill.name,
                tint = slotColor,
                modifier = Modifier.size(22.dp),
            )
            Text(
                text = skill.name,
                color = TextPrimary,
                fontSize = 8.5.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = if (skill.isShieldBuff) "Giáp+" else "${skill.damagePercent}%",
                color = ImmortalGold,
                fontSize = 8.sp,
                fontWeight = FontWeight.ExtraBold,
            )
        }

        if (isCoolingDown) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color(0xBB040812)),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .fillMaxHeight(cooldownFraction)
                        .align(Alignment.BottomCenter)
                        .background(slotColor.copy(alpha = 0.35f)),
                )
            }
            Text(
                text = "${secLeft}s",
                color = Color.White,
                fontSize = 14.sp,
                fontWeight = FontWeight.ExtraBold,
            )
        }
    }
}

@Composable
private fun AttackActionButton(
    onAttack: () -> Unit,
) {
    Box(
        modifier = Modifier
            .size(76.dp)
            .clip(CircleShape)
            .clickable(onClick = onAttack)
            .testTag("attack_button"),
        contentAlignment = Alignment.Center,
    ) {
        Image(
            painter = painterResource(id = R.drawable.icon_attack_round),
            contentDescription = "Đánh thường",
            contentScale = ContentScale.Fit,
            modifier = Modifier.fillMaxSize(),
        )
    }
}

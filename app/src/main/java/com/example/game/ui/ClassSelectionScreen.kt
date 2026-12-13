package com.example.game.ui

import androidx.compose.animation.animateColorAsState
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
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.FlashOn
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.game.model.CultivatorClass
import com.example.ui.theme.DemonViolet
import com.example.ui.theme.HpRed
import com.example.ui.theme.ImmortalGold
import com.example.ui.theme.KiBlueBright
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.ObsidianPanel
import com.example.ui.theme.SpiritCyan
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun ClassSelectionScreen(
    selectedClass: CultivatorClass,
    onSelectClass: (CultivatorClass) -> Unit,
    onStartGame: (CultivatorClass) -> Unit,
) {
    val accentColor by animateColorAsState(
        targetValue = if (selectedClass == CultivatorClass.KIEM_TU) SpiritCyan else DemonViolet,
        label = "classAccent",
    )

    Box(modifier = Modifier.fillMaxSize()) {
        Image(
            painter = painterResource(id = R.drawable.bg_home_sect),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize().alpha(0.42f),
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.horizontalGradient(
                        colors = listOf(
                            ObsidianBg.copy(alpha = 0.88f),
                            ObsidianBg.copy(alpha = 0.68f),
                            ObsidianBg.copy(alpha = 0.92f),
                        ),
                    ),
                ),
        )

        Row(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 20.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(20.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            // Left: Character Showcase & Base Stats
            Box(
                modifier = Modifier
                    .weight(0.95f)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(20.dp))
                    .background(ObsidianPanel)
                    .border(1.5.dp, accentColor.copy(alpha = 0.65f), RoundedCornerShape(20.dp))
                    .padding(14.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxSize(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight(),
                        contentAlignment = Alignment.Center,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(190.dp)
                                .clip(CircleShape)
                                .background(
                                    Brush.radialGradient(
                                        colors = listOf(
                                            accentColor.copy(alpha = 0.35f),
                                            Color.Transparent,
                                        ),
                                    ),
                                ),
                        )
                        Image(
                            painter = painterResource(id = R.drawable.char_full_body),
                            contentDescription = "Nhân vật Lam Ngọc",
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.fillMaxHeight(),
                        )
                    }

                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Image(
                                painter = painterResource(id = R.drawable.char_portrait),
                                contentDescription = "Chân dung nhân vật",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(CircleShape)
                                    .border(1.5.dp, ImmortalGold, CircleShape),
                            )
                            Column {
                                Text(
                                    text = "Lam Ngọc Đạo Nhân",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = ImmortalGold,
                                )
                                Text(
                                    text = selectedClass.title,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = accentColor,
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "Chỉ số nhập môn",
                            style = MaterialTheme.typography.labelMedium,
                            color = TextSecondary,
                        )
                        BaseStatPill("Máu", "500", HpRed)
                        BaseStatPill("Linh Khí", "500", KiBlueBright)
                        BaseStatPill("Sức Đánh", "20", ImmortalGold)
                        BaseStatPill("Chí Mạng", "1%", accentColor)
                        BaseStatPill("Giáp", "10", Color(0xFF34D399))
                    }
                }
            }

            // Right: Class Selection Cards & Enter Button
            Column(
                modifier = Modifier
                    .weight(1.05f)
                    .fillMaxHeight(),
                verticalArrangement = Arrangement.SpaceBetween,
            ) {
                Column {
                    Text(
                        text = "TIÊN KIẾM KÝ",
                        style = MaterialTheme.typography.displaySmall,
                        color = ImmortalGold,
                    )
                    Text(
                        text = "Chọn môn phái để bước vào con đường tu tiên",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary,
                    )
                }

                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    ClassOptionCard(
                        cultivatorClass = CultivatorClass.KIEM_TU,
                        isSelected = selectedClass == CultivatorClass.KIEM_TU,
                        accent = SpiritCyan,
                        badgeIcon = Icons.Default.FlashOn,
                        testTag = "select_kiem_tu",
                        onClick = { onSelectClass(CultivatorClass.KIEM_TU) },
                    )
                    ClassOptionCard(
                        cultivatorClass = CultivatorClass.MA_TU,
                        isSelected = selectedClass == CultivatorClass.MA_TU,
                        accent = DemonViolet,
                        badgeIcon = Icons.Default.AutoAwesome,
                        testTag = "select_ma_tu",
                        onClick = { onSelectClass(CultivatorClass.MA_TU) },
                    )
                }

                Button(
                    onClick = { onStartGame(selectedClass) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("start_game_button"),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = accentColor,
                        contentColor = ObsidianBg,
                    ),
                ) {
                    Icon(
                        imageVector = Icons.Default.PlayArrow,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Vào Giang Hồ (${selectedClass.displayName})",
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp,
                    )
                }
            }
        }
    }
}

@Composable
private fun BaseStatPill(label: String, value: String, color: Color) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .background(Color.White.copy(alpha = 0.06f))
            .padding(horizontal = 10.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = TextSecondary,
        )
        Text(
            text = value,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold,
            color = color,
        )
    }
}

@Composable
private fun ClassOptionCard(
    cultivatorClass: CultivatorClass,
    isSelected: Boolean,
    accent: Color,
    badgeIcon: androidx.compose.ui.graphics.vector.ImageVector,
    testTag: String,
    onClick: () -> Unit,
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .testTag(testTag),
        shape = RoundedCornerShape(14.dp),
        color = if (isSelected) accent.copy(alpha = 0.16f) else ObsidianPanel,
        border = BorderStroke(
            width = if (isSelected) 2.dp else 1.dp,
            color = if (isSelected) accent else Color.White.copy(alpha = 0.16f),
        ),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(accent.copy(alpha = 0.22f))
                    .border(1.dp, accent, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = badgeIcon,
                    contentDescription = cultivatorClass.displayName,
                    tint = accent,
                    modifier = Modifier.size(24.dp),
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = cultivatorClass.displayName,
                        style = MaterialTheme.typography.titleMedium,
                        color = if (isSelected) accent else TextPrimary,
                    )
                    Surface(
                        color = accent.copy(alpha = 0.2f),
                        shape = RoundedCornerShape(6.dp),
                    ) {
                        Text(
                            text = cultivatorClass.weaponType,
                            style = MaterialTheme.typography.labelSmall,
                            color = accent,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                        )
                    }
                }
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = cultivatorClass.description,
                    style = MaterialTheme.typography.bodyMedium,
                    fontSize = 12.sp,
                    color = TextSecondary,
                )
            }
            if (isSelected) {
                Icon(
                    imageVector = Icons.Default.Shield,
                    contentDescription = "Đã chọn",
                    tint = ImmortalGold,
                    modifier = Modifier.size(20.dp),
                )
            }
        }
    }
}

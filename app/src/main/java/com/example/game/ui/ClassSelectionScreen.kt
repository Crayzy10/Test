package com.example.game.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.FlashOn
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.game.model.CultivatorClass
import com.example.ui.theme.DemonViolet
import com.example.ui.theme.ImmortalGold
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.SpiritCyan

@Composable
fun ClassSelectionScreen(
    selectedClass: CultivatorClass,
    onSelectClass: (CultivatorClass) -> Unit,
    onStartGame: (CultivatorClass) -> Unit,
    characterName: String = "Lam Ngọc",
    onNameChange: (String) -> Unit = {},
    soundEnabled: Boolean = true,
    onToggleSound: () -> Unit = {},
) {
    val accentColor by animateColorAsState(
        targetValue = if (selectedClass == CultivatorClass.KIEM_TU) SpiritCyan else DemonViolet,
        label = "classAccent",
    )

    val idleTransition = rememberInfiniteTransition(label = "heroIdle")
    val idleBobDp by idleTransition.animateFloat(
        initialValue = 0f,
        targetValue = -4f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "idleBob",
    )

    Box(modifier = Modifier.fillMaxSize()) {
        // 2.5D Scenic World Backdrop
        Image(
            painter = painterResource(id = R.drawable.bg_home_sect),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
        )
        // Atmospheric Depth Vignette & Sunlight Tint
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color(0x66061326),
                            Color(0x220B172A),
                            Color(0x5506101E),
                        ),
                    ),
                ),
        )

        // Bottom 2.5D Ground Strip (matches the in-game ground world)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.24f)
                .align(Alignment.BottomCenter),
        ) {
            Image(
                painter = painterResource(id = R.drawable.map_1_nen_dat),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
            // Subtle 2.5D ground horizon shade
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(10.dp)
                    .align(Alignment.TopCenter)
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(Color(0x44000000), Color.Transparent),
                        ),
                    ),
            )
        }

        // Main Interactive Content
        Box(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 16.dp, vertical = 10.dp),
        ) {
            // Top-Left Server Badge + Top-Right Sound Toggle
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.TopCenter),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top,
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Surface(
                        color = Color(0xCC0A182E),
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, ImmortalGold.copy(alpha = 0.6f)),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Text(
                                text = "Tiên Giới 1",
                                color = ImmortalGold,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.ExtraBold,
                            )
                            Surface(
                                color = Color(0xFFEA580C),
                                shape = RoundedCornerShape(4.dp),
                            ) {
                                Text(
                                    text = "12+",
                                    color = Color.White,
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp),
                                )
                            }
                        }
                    }
                    Text(
                        text = "TIÊN KIẾM KÝ · 2.5D",
                        color = Color.White,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(start = 4.dp),
                    )
                }

                // Editable Character Name Pill (Classic Ngọc Rồng Green/Jade Capsule)
                Surface(
                    modifier = Modifier
                        .widthIn(min = 210.dp, max = 300.dp)
                        .shadow(6.dp, RoundedCornerShape(14.dp)),
                    shape = RoundedCornerShape(14.dp),
                    color = Color(0xFFE2FBE6),
                    border = BorderStroke(2.dp, Color(0xFF22C55E)),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Tên nhân vật",
                                color = Color(0xFF15803D),
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold,
                            )
                            BasicTextField(
                                value = characterName,
                                onValueChange = onNameChange,
                                singleLine = true,
                                cursorBrush = SolidColor(Color(0xFF15803D)),
                                textStyle = TextStyle(
                                    color = Color(0xFF14532D),
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("character_name_input"),
                                decorationBox = { innerTextField ->
                                    if (characterName.isEmpty()) {
                                        Text(
                                            text = "Nhập đạo hiệu...",
                                            color = Color(0xFF64748B),
                                            fontSize = 13.sp,
                                        )
                                    }
                                    innerTextField()
                                },
                            )
                        }
                        if (characterName.isNotEmpty()) {
                            IconButton(
                                onClick = { onNameChange("") },
                                modifier = Modifier.size(28.dp),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(20.dp)
                                        .clip(CircleShape)
                                        .background(Color(0xFFB91C1C)),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Close,
                                        contentDescription = "Xóa tên",
                                        tint = Color.White,
                                        modifier = Modifier.size(13.dp),
                                    )
                                }
                            }
                        }
                    }
                }

                // Sound Toggle Button
                Surface(
                    color = Color(0xCC0A182E),
                    shape = CircleShape,
                    border = BorderStroke(1.dp, ImmortalGold.copy(alpha = 0.6f)),
                ) {
                    IconButton(
                        onClick = onToggleSound,
                        modifier = Modifier
                            .size(44.dp)
                            .testTag("class_sound_toggle"),
                    ) {
                        Icon(
                            imageVector = if (soundEnabled) Icons.AutoMirrored.Filled.VolumeUp else Icons.AutoMirrored.Filled.VolumeOff,
                            contentDescription = if (soundEnabled) "Tắt âm thanh" else "Bật âm thanh",
                            tint = if (soundEnabled) ImmortalGold else Color(0xFF94A3B8),
                        )
                    }
                }
            }

            // Center Stage: Live Hero Standing on Left + Classic Glossy Class Selector on Right
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.Center)
                    .padding(top = 34.dp, bottom = 30.dp),
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                // Left: Live Hero Standing on Ground with 2.5D Shadow & Nameplate
                Column(
                    modifier = Modifier
                        .weight(0.75f)
                        .fillMaxHeight(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Bottom,
                ) {
                    Surface(
                        color = Color(0xCC07101F),
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.dp, accentColor.copy(alpha = 0.8f)),
                    ) {
                        Text(
                            text = characterName.trim().ifEmpty { "Lam Ngọc" } + " · " + selectedClass.displayName,
                            color = ImmortalGold,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Box(
                        modifier = Modifier
                            .size(width = 130.dp, height = 148.dp),
                        contentAlignment = Alignment.BottomCenter,
                    ) {
                        // 2.5D soft shadow under feet
                        Canvas(
                            modifier = Modifier
                                .size(width = 96.dp, height = 18.dp)
                                .align(Alignment.BottomCenter),
                        ) {
                            drawOval(
                                brush = Brush.radialGradient(
                                    colors = listOf(Color(0x99000000), Color.Transparent),
                                    center = Offset(size.width / 2f, size.height / 2f),
                                    radius = size.width / 2f,
                                ),
                                topLeft = Offset.Zero,
                                size = Size(size.width, size.height),
                            )
                        }
                        // Subtle class energy halo behind standing hero
                        Box(
                            modifier = Modifier
                                .size(116.dp)
                                .align(Alignment.Center)
                                .clip(CircleShape)
                                .background(
                                    Brush.radialGradient(
                                        colors = listOf(
                                            accentColor.copy(alpha = 0.32f),
                                            Color.Transparent,
                                        ),
                                    ),
                                ),
                        )
                        Image(
                            painter = painterResource(
                                id = if (selectedClass == CultivatorClass.KIEM_TU) {
                                    R.drawable.char_attack_slash
                                } else {
                                    R.drawable.char_attack_blast
                                },
                            ),
                            contentDescription = "Nhân vật ${selectedClass.displayName}",
                            contentScale = ContentScale.Fit,
                            modifier = Modifier
                                .fillMaxHeight(0.92f)
                                .offset(y = idleBobDp.dp),
                        )
                    }
                }

                // Right: Classic Glossy Class Tabs + Compact Info Box
                Column(
                    modifier = Modifier
                        .weight(1.35f)
                        .fillMaxHeight(),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    // Row of 2 Class Pill Buttons (NRO Glossy Green/Orange Bevel)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        ClassicClassPill(
                            cultivatorClass = CultivatorClass.KIEM_TU,
                            isSelected = selectedClass == CultivatorClass.KIEM_TU,
                            icon = Icons.Default.FlashOn,
                            testTag = "select_kiem_tu",
                            modifier = Modifier.weight(1f),
                            onClick = { onSelectClass(CultivatorClass.KIEM_TU) },
                        )
                        ClassicClassPill(
                            cultivatorClass = CultivatorClass.MA_TU,
                            isSelected = selectedClass == CultivatorClass.MA_TU,
                            icon = Icons.Default.AutoAwesome,
                            testTag = "select_ma_tu",
                            modifier = Modifier.weight(1f),
                            onClick = { onSelectClass(CultivatorClass.MA_TU) },
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    // Compact Parchment/Obsidian Class Detail Card
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        color = Color(0xE80A1628),
                        border = BorderStroke(1.5.dp, accentColor.copy(alpha = 0.78f)),
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(7.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = "${selectedClass.displayName} · ${selectedClass.title}",
                                    color = ImmortalGold,
                                    fontSize = 13.5.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                )
                                Surface(
                                    color = accentColor.copy(alpha = 0.22f),
                                    shape = RoundedCornerShape(6.dp),
                                ) {
                                    Text(
                                        text = selectedClass.weaponType,
                                        color = accentColor,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                                    )
                                }
                            }

                            Text(
                                text = selectedClass.description,
                                color = Color(0xFFE2E8F0),
                                fontSize = 11.5.sp,
                                lineHeight = 16.sp,
                            )

                            // Compact 5 Base Stat Chips
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                MiniStatChip("Máu", "500", Color(0xFFF43F5E), Modifier.weight(1f))
                                MiniStatChip("Linh Khí", "500", SpiritCyan, Modifier.weight(1f))
                                MiniStatChip("Đánh", "20", ImmortalGold, Modifier.weight(1f))
                                MiniStatChip("Chí Mạng", "1%", Color(0xFFFB923C), Modifier.weight(1f))
                                MiniStatChip("Giáp", "10", Color(0xFF34D399), Modifier.weight(1f))
                            }
                        }
                    }
                }
            }

            // Bottom-Center Permanent Lock Warning + Classic Glossy Orange/Gold Start Button
            Column(
                modifier = Modifier.align(Alignment.BottomCenter),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                Surface(
                    color = Color(0xDC0B172A),
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(1.dp, Color(0xFFF59E0B).copy(alpha = 0.7f)),
                ) {
                    Text(
                        text = "Lưu ý: Chọn Kiếm Tu hoặc Ma Tu xong sẽ khóa vĩnh viễn, không thể đổi lại!",
                        color = Color(0xFFFDE68A),
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier
                            .padding(horizontal = 10.dp, vertical = 3.dp)
                            .testTag("class_lock_notice"),
                    )
                }

                Surface(
                    modifier = Modifier
                        .widthIn(min = 220.dp, max = 300.dp)
                        .height(48.dp)
                        .shadow(8.dp, RoundedCornerShape(14.dp))
                        .clip(RoundedCornerShape(14.dp))
                        .clickable { onStartGame(selectedClass) }
                        .testTag("start_game_button"),
                    shape = RoundedCornerShape(14.dp),
                    color = Color.Transparent,
                    border = BorderStroke(2.dp, Color(0xFFFDE68A)),
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(
                                        Color(0xFFFB923C),
                                        Color(0xFFEA580C),
                                        Color(0xFFC2410C),
                                    ),
                                ),
                            ),
                        contentAlignment = Alignment.Center,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Default.PlayArrow,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(20.dp),
                            )
                            Text(
                                text = "Tạo Mới · Vào ${selectedClass.displayName}",
                                color = Color.White,
                                fontSize = 14.sp,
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
private fun ClassicClassPill(
    cultivatorClass: CultivatorClass,
    isSelected: Boolean,
    icon: ImageVector,
    testTag: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val bgBrush = if (isSelected) {
        Brush.verticalGradient(listOf(Color(0xFF4ADE80), Color(0xFF16A34A), Color(0xFF15803D)))
    } else {
        Brush.verticalGradient(listOf(Color(0xFFFDBA74), Color(0xFFF97316), Color(0xFFEA580C)))
    }
    val borderColor = if (isSelected) Color(0xFFBBF7D0) else Color(0xFFFED7AA)

    Surface(
        modifier = modifier
            .height(50.dp)
            .shadow(if (isSelected) 8.dp else 3.dp, RoundedCornerShape(14.dp))
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .testTag(testTag),
        shape = RoundedCornerShape(14.dp),
        color = Color.Transparent,
        border = BorderStroke(if (isSelected) 2.2.dp else 1.4.dp, borderColor),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(bgBrush)
                .padding(horizontal = 12.dp),
            contentAlignment = Alignment.Center,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = cultivatorClass.displayName,
                    tint = Color.White,
                    modifier = Modifier.size(20.dp),
                )
                Column {
                    Text(
                        text = cultivatorClass.displayName,
                        color = Color.White,
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.ExtraBold,
                    )
                    Text(
                        text = if (isSelected) "Đang chọn" else cultivatorClass.weaponType,
                        color = Color.White.copy(alpha = 0.9f),
                        fontSize = 9.5.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            }
        }
    }
}

@Composable
private fun MiniStatChip(
    label: String,
    value: String,
    color: Color,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .background(ObsidianBg.copy(alpha = 0.85f))
            .border(0.8.dp, color.copy(alpha = 0.45f), RoundedCornerShape(8.dp))
            .padding(vertical = 4.dp, horizontal = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = label,
            color = Color(0xFF94A3B8),
            fontSize = 8.5.sp,
            maxLines = 1,
            textAlign = TextAlign.Center,
        )
        Text(
            text = value,
            color = color,
            fontSize = 11.sp,
            fontWeight = FontWeight.ExtraBold,
            maxLines = 1,
        )
    }
}

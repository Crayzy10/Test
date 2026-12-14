package com.example.game.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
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
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.foundation.shape.GenericShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.SolidColor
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
import com.example.game.model.CharacterGender
import com.example.game.model.CultivatorClass
import com.example.ui.theme.DemonViolet
import com.example.ui.theme.ImmortalGold
import com.example.ui.theme.SpiritCyan

private val ChamferPlaqueShape: Shape = GenericShape { size, _ ->
    val cut = size.height * 0.24f
    moveTo(cut, 0f)
    lineTo(size.width - cut, 0f)
    lineTo(size.width, cut)
    lineTo(size.width, size.height - cut)
    lineTo(size.width - cut, size.height)
    lineTo(cut, size.height)
    lineTo(0f, size.height - cut)
    lineTo(0f, cut)
    close()
}

private val SubPlaqueShape: Shape = GenericShape { size, _ ->
    val cut = size.height * 0.26f
    moveTo(0f, 0f)
    lineTo(size.width, 0f)
    lineTo(size.width - cut, size.height)
    lineTo(cut, size.height)
    close()
}

@Composable
fun ClassSelectionScreen(
    selectedClass: CultivatorClass,
    onSelectClass: (CultivatorClass) -> Unit,
    onStartGame: (CultivatorClass) -> Unit,
    selectedGender: CharacterGender = CharacterGender.NAM,
    onSelectGender: (CharacterGender) -> Unit = {},
    characterName: String = "Lam Ngọc",
    onNameChange: (String) -> Unit = {},
    soundEnabled: Boolean = true,
    onToggleSound: () -> Unit = {},
    onClose: (() -> Unit)? = null,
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

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val compactHeight = maxHeight < 420.dp

        // 1. Scenic Xianxia World Backdrop
        Image(
            painter = painterResource(id = R.drawable.bg_home_sect),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
        )

        // Subtle atmospheric depth without darkening the bright xianxia sky
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color(0x28061326),
                            Color(0x100B172A),
                            Color(0x2806101E),
                        ),
                    ),
                ),
        )

        // 2. Bottom Grass & Earth Ground Strip
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.22f)
                .align(Alignment.BottomCenter),
        ) {
            Image(
                painter = painterResource(id = R.drawable.map_1_nen_dat),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .align(Alignment.TopCenter)
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(Color(0x33000000), Color.Transparent),
                        ),
                    ),
            )
        }

        // 3. Standing Hero Preview on Bottom-Left Grass Edge
        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(start = 34.dp, bottom = if (compactHeight) 44.dp else 56.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Surface(
                color = Color(0xBD081426),
                shape = RoundedCornerShape(8.dp),
                border = BorderStroke(1.dp, accentColor.copy(alpha = 0.8f)),
            ) {
                Text(
                    text = "${characterName.trim().ifEmpty { "Lam Ngọc" }} · ${selectedClass.displayName} (${selectedGender.displayName})",
                    color = ImmortalGold,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                )
            }
            Spacer(modifier = Modifier.height(2.dp))
            Box(
                modifier = Modifier.size(
                    width = if (compactHeight) 104.dp else 124.dp,
                    height = if (compactHeight) 114.dp else 138.dp,
                ),
                contentAlignment = Alignment.BottomCenter,
            ) {
                Canvas(
                    modifier = Modifier
                        .size(width = 76.dp, height = 14.dp)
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
                Box(
                    modifier = Modifier
                        .size(if (compactHeight) 88.dp else 108.dp)
                        .align(Alignment.Center)
                        .clip(CircleShape)
                        .background(
                            Brush.radialGradient(
                                colors = listOf(
                                    accentColor.copy(alpha = 0.34f),
                                    Color.Transparent,
                                ),
                            ),
                        ),
                )
                Image(
                    painter = painterResource(
                        id = if (selectedClass == CultivatorClass.KIEM_TU) {
                            R.drawable.char_full_body
                        } else {
                            R.drawable.char_attack_blast
                        },
                    ),
                    contentDescription = "Nhân vật ${selectedClass.displayName}",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .fillMaxHeight(0.95f)
                        .offset(y = idleBobDp.dp),
                )
            }
        }

        // 4. Foreground UI Overlay Layer
        Box(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 16.dp, vertical = 8.dp),
        ) {
            // Top-Left Server Label
            Text(
                text = "Máy chủ: Tiên Giới 1",
                color = Color.White,
                fontSize = 14.sp,
                fontWeight = FontWeight.ExtraBold,
                style = TextStyle(
                    shadow = Shadow(
                        color = Color(0xCC0F172A),
                        offset = Offset(1.5f, 1.5f),
                        blurRadius = 4f,
                    ),
                ),
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(top = 4.dp),
            )

            // Top-Center Cream Parchment Name Pill with Red Clear X
            Surface(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 2.dp)
                    .widthIn(min = 210.dp, max = 285.dp)
                    .height(42.dp)
                    .shadow(6.dp, RoundedCornerShape(12.dp)),
                shape = RoundedCornerShape(12.dp),
                color = Color(0xFFF6E7C8),
                border = BorderStroke(2.2.dp, Color(0xFF7B4A22)),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(Color(0xFFFAF0D9), Color(0xFFEAD4A8)),
                            ),
                        )
                        .padding(start = 14.dp, end = 6.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            modifier = Modifier.weight(1f),
                            contentAlignment = Alignment.Center,
                        ) {
                            BasicTextField(
                                value = characterName,
                                onValueChange = onNameChange,
                                singleLine = true,
                                cursorBrush = SolidColor(Color(0xFF5A3114)),
                                textStyle = TextStyle(
                                    color = Color(0xFF43220E),
                                    fontSize = 15.5.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    textAlign = TextAlign.Center,
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("character_name_input"),
                                decorationBox = { innerTextField ->
                                    Box(
                                        modifier = Modifier.fillMaxWidth(),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        if (characterName.isEmpty()) {
                                            Text(
                                                text = "Nhập đạo hiệu...",
                                                color = Color(0xFF8C6B4A),
                                                fontSize = 14.sp,
                                                fontWeight = FontWeight.SemiBold,
                                            )
                                        }
                                        innerTextField()
                                    }
                                },
                            )
                        }

                        if (characterName.isNotEmpty()) {
                            IconButton(
                                onClick = { onNameChange("") },
                                modifier = Modifier.size(30.dp),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(22.dp)
                                        .clip(CircleShape)
                                        .background(
                                            Brush.verticalGradient(
                                                colors = listOf(Color(0xFFE53935), Color(0xFFB71C1C)),
                                            ),
                                        )
                                        .border(1.dp, Color(0xFFFFCDD2), CircleShape),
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
                        } else {
                            Spacer(modifier = Modifier.width(6.dp))
                        }
                    }
                }
            }

            // Top-Right Sound Toggle Button
            Surface(
                modifier = Modifier.align(Alignment.TopEnd),
                color = Color(0xBF0A182E),
                shape = CircleShape,
                border = BorderStroke(1.2.dp, ImmortalGold.copy(alpha = 0.7f)),
            ) {
                IconButton(
                    onClick = onToggleSound,
                    modifier = Modifier
                        .size(42.dp)
                        .testTag("class_sound_toggle"),
                ) {
                    Icon(
                        imageVector = if (soundEnabled) Icons.AutoMirrored.Filled.VolumeUp else Icons.AutoMirrored.Filled.VolumeOff,
                        contentDescription = if (soundEnabled) "Tắt âm thanh" else "Bật âm thanh",
                        tint = if (soundEnabled) ImmortalGold else Color(0xFF94A3B8),
                    )
                }
            }

            // Center Stage: Side-by-Side Kiếm Tu & Ma Tu Plaques + Nam / Nữ Gender Pills
            Column(
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(top = if (compactHeight) 14.dp else 18.dp, bottom = if (compactHeight) 14.dp else 18.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(if (compactHeight) 10.dp else 14.dp),
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(22.dp),
                    verticalAlignment = Alignment.Top,
                ) {
                    OrnamentalClassPlaque(
                        title = CultivatorClass.KIEM_TU.displayName,
                        sectSubtitle = "Chính phái",
                        isSelected = selectedClass == CultivatorClass.KIEM_TU,
                        mainColors = listOf(
                            Color(0xFF69F6F0),
                            Color(0xFF1BB7CE),
                            Color(0xFF0E6C88),
                        ),
                        subBgColor = Color(0xFF214A5E),
                        borderColor = Color(0xFFF6D37A),
                        unselectedBorderColor = Color(0xFF67E8F9).copy(alpha = 0.65f),
                        testTag = "select_kiem_tu",
                        compact = compactHeight,
                        onClick = { onSelectClass(CultivatorClass.KIEM_TU) },
                    )

                    OrnamentalClassPlaque(
                        title = CultivatorClass.MA_TU.displayName,
                        sectSubtitle = "Tà phái",
                        isSelected = selectedClass == CultivatorClass.MA_TU,
                        mainColors = listOf(
                            Color(0xFF8332CB),
                            Color(0xFF661A5E),
                            Color(0xFF8A1344),
                        ),
                        subBgColor = Color(0xFF3E2258),
                        borderColor = Color(0xFFF472B6),
                        unselectedBorderColor = Color(0xFFA855F7).copy(alpha = 0.65f),
                        testTag = "select_ma_tu",
                        compact = compactHeight,
                        onClick = { onSelectClass(CultivatorClass.MA_TU) },
                    )
                }

                // Nam / Nữ Gender Selector Row
                Row(
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    GenderPillButton(
                        label = CharacterGender.NAM.displayName,
                        isSelected = selectedGender == CharacterGender.NAM,
                        colors = listOf(Color(0xFF64D191), Color(0xFF2B955F)),
                        selectedBorder = Color(0xFFFDE68A),
                        testTag = "select_gender_nam",
                        onClick = { onSelectGender(CharacterGender.NAM) },
                    )
                    GenderPillButton(
                        label = CharacterGender.NU.displayName,
                        isSelected = selectedGender == CharacterGender.NU,
                        colors = listOf(Color(0xFFF89AA0), Color(0xFFDE5B68)),
                        selectedBorder = Color(0xFFFDE68A),
                        testTag = "select_gender_nu",
                        onClick = { onSelectGender(CharacterGender.NU) },
                    )
                }

                // Compact permanent class-lock notice
                Surface(
                    color = Color(0xBA091526),
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(1.dp, Color(0xFFF59E0B).copy(alpha = 0.65f)),
                ) {
                    Row(
                        modifier = Modifier
                            .padding(horizontal = 10.dp, vertical = 3.dp)
                            .testTag("class_lock_notice"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Default.Lock,
                            contentDescription = null,
                            tint = Color(0xFFFBBF24),
                            modifier = Modifier.size(12.dp),
                        )
                        Text(
                            text = "Lưu ý: Chọn Kiếm Tu hoặc Ma Tu xong sẽ khóa vĩnh viễn, không thể đổi lại!",
                            color = Color(0xFFFDE68A),
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }

            // Bottom-Left "Đóng" Button (Sign out / back to Auth)
            WarmAmberBevelButton(
                label = "Đóng",
                testTag = "close_class_select_button",
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .minimumInteractiveComponentSize()
                    .width(106.dp)
                    .height(38.dp),
                onClick = { onClose?.invoke() },
            )

            // Bottom-Center "Tạo mới" Button
            WarmAmberBevelButton(
                label = "Tạo mới",
                testTag = "start_game_button",
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .minimumInteractiveComponentSize()
                    .width(142.dp)
                    .height(40.dp),
                onClick = { onStartGame(selectedClass) },
            )
        }
    }
}

@Composable
private fun OrnamentalClassPlaque(
    title: String,
    sectSubtitle: String,
    isSelected: Boolean,
    mainColors: List<Color>,
    subBgColor: Color,
    borderColor: Color,
    unselectedBorderColor: Color,
    testTag: String,
    compact: Boolean,
    onClick: () -> Unit,
) {
    val scale by animateFloatAsState(
        targetValue = if (isSelected) 1.05f else 0.96f,
        label = "plaqueScale",
    )
    val plaqueWidth = if (compact) 158.dp else 178.dp
    val plaqueHeight = if (compact) 54.dp else 62.dp
    val activeBorder = if (isSelected) borderColor else unselectedBorderColor

    Column(
        modifier = Modifier
            .scale(scale)
            .alpha(if (isSelected) 1f else 0.84f)
            .clip(ChamferPlaqueShape)
            .clickable(onClick = onClick)
            .testTag(testTag),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        // Main Ornamental Plaque
        Surface(
            modifier = Modifier
                .size(width = plaqueWidth, height = plaqueHeight)
                .shadow(if (isSelected) 12.dp else 4.dp, ChamferPlaqueShape),
            shape = ChamferPlaqueShape,
            color = Color.Transparent,
            border = BorderStroke(if (isSelected) 2.6.dp else 1.5.dp, activeBorder),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Brush.verticalGradient(mainColors))
                    .padding(horizontal = 12.dp),
                contentAlignment = Alignment.Center,
            ) {
                // Inner rim highlight
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(3.dp)
                        .border(1.dp, Color.White.copy(alpha = if (isSelected) 0.42f else 0.18f), ChamferPlaqueShape),
                )
                Text(
                    text = title,
                    color = Color.White,
                    fontSize = if (compact) 18.sp else 20.sp,
                    fontWeight = FontWeight.ExtraBold,
                    style = TextStyle(
                        shadow = Shadow(
                            color = Color(0xDD0B1220),
                            offset = Offset(1.5f, 2f),
                            blurRadius = 4f,
                        ),
                    ),
                )
            }
        }

        // Attached Sub-Plaque ("Chính phái" / "Tà phái")
        Surface(
            modifier = Modifier
                .width(if (compact) 98.dp else 108.dp)
                .height(22.dp)
                .offset(y = (-1).dp),
            shape = SubPlaqueShape,
            color = subBgColor,
            border = BorderStroke(1.2.dp, activeBorder.copy(alpha = 0.85f)),
        ) {
            Box(contentAlignment = Alignment.Center) {
                Text(
                    text = sectSubtitle,
                    color = Color(0xFFF8FAFC),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                )
            }
        }
    }
}

@Composable
private fun GenderPillButton(
    label: String,
    isSelected: Boolean,
    colors: List<Color>,
    selectedBorder: Color,
    testTag: String,
    onClick: () -> Unit,
) {
    val scale by animateFloatAsState(
        targetValue = if (isSelected) 1.06f else 0.97f,
        label = "genderScale",
    )
    Surface(
        modifier = Modifier
            .scale(scale)
            .alpha(if (isSelected) 1f else 0.78f)
            .width(86.dp)
            .height(34.dp)
            .shadow(if (isSelected) 8.dp else 3.dp, RoundedCornerShape(10.dp))
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .testTag(testTag),
        shape = RoundedCornerShape(10.dp),
        color = Color.Transparent,
        border = BorderStroke(
            width = if (isSelected) 2.2.dp else 1.2.dp,
            color = if (isSelected) selectedBorder else Color(0xFF475569),
        ),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Brush.verticalGradient(colors)),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = label,
                color = Color.White,
                fontSize = 13.5.sp,
                fontWeight = FontWeight.ExtraBold,
                style = TextStyle(
                    shadow = Shadow(
                        color = Color(0xAA0F172A),
                        offset = Offset(1f, 1.5f),
                        blurRadius = 3f,
                    ),
                ),
            )
        }
    }
}

@Composable
private fun WarmAmberBevelButton(
    label: String,
    testTag: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    Surface(
        modifier = modifier
            .shadow(6.dp, RoundedCornerShape(10.dp))
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .testTag(testTag),
        shape = RoundedCornerShape(10.dp),
        color = Color.Transparent,
        border = BorderStroke(2.dp, Color(0xFF8C4C17)),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color(0xFFF8CA6B),
                            Color(0xFFEA9C38),
                            Color(0xFFD67822),
                        ),
                    ),
                )
                .border(1.dp, Color(0xFFFFF3C4).copy(alpha = 0.65f), RoundedCornerShape(9.dp)),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = label,
                color = Color.White,
                fontSize = 14.5.sp,
                fontWeight = FontWeight.ExtraBold,
                style = TextStyle(
                    shadow = Shadow(
                        color = Color(0xDD4A2508),
                        offset = Offset(1.2f, 1.5f),
                        blurRadius = 3f,
                    ),
                ),
            )
        }
    }
}

package com.example.game.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.imageResource
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.game.GameViewModel
import com.example.game.model.CultivatorClass
import com.example.game.model.FloatingTextType
import com.example.game.model.GameMapId
import com.example.game.model.MonsterActionState
import com.example.game.model.MonsterEntity
import com.example.game.model.MonsterType
import com.example.game.model.PlayerActionState
import com.example.game.model.WorldRenderState
import com.example.ui.theme.DemonCrimson
import com.example.ui.theme.DemonViolet
import com.example.ui.theme.HpRed
import com.example.ui.theme.ImmortalGold
import com.example.ui.theme.SpiritCyan
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

@Composable
fun GameWorldViewport(
    worldState: State<WorldRenderState>,
    onViewportWidthChanged: (Float) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val resources = context.resources
    val density = LocalDensity.current
    val textMeasurer = rememberTextMeasurer()

    val currentMap = worldState.value.currentMap

    // Pre-decode player sprites once, and map/monster bitmaps per active map to keep RAM low at 1080p
    val bgHomeSect = remember(currentMap) {
        if (currentMap == GameMapId.TIEN_GIA) ImageBitmap.imageResource(resources, R.drawable.bg_home_sect) else null
    }
    val groundTienGia = remember(currentMap) {
        if (currentMap == GameMapId.TIEN_GIA) ImageBitmap.imageResource(resources, R.drawable.map_1_nen_dat) else null
    }
    val bgQuyVuc = remember(currentMap) {
        if (currentMap == GameMapId.QUY_VUC) ImageBitmap.imageResource(resources, R.drawable.bg_quy_vuc) else null
    }
    val groundQuyVuc = remember(currentMap) {
        if (currentMap == GameMapId.QUY_VUC) ImageBitmap.imageResource(resources, R.drawable.map_3_nen_dat) else null
    }

    val charAura = remember { ImageBitmap.imageResource(resources, R.drawable.char_aura) }
    val charWalkFrames = remember {
        listOf(
            ImageBitmap.imageResource(resources, R.drawable.char_walk_1),
            ImageBitmap.imageResource(resources, R.drawable.char_walk_2),
            ImageBitmap.imageResource(resources, R.drawable.char_walk_3),
            ImageBitmap.imageResource(resources, R.drawable.char_walk_4),
            ImageBitmap.imageResource(resources, R.drawable.char_walk_5),
        )
    }
    val charDash = remember { ImageBitmap.imageResource(resources, R.drawable.char_dash) }
    val charMeditate = remember { ImageBitmap.imageResource(resources, R.drawable.char_meditate) }
    val charSlash = remember { ImageBitmap.imageResource(resources, R.drawable.char_attack_slash) }
    val charBlast = remember { ImageBitmap.imageResource(resources, R.drawable.char_attack_blast) }
    val vfxGreenSlash = remember { ImageBitmap.imageResource(resources, R.drawable.vfx_green_slash) }
    val vfxGreenWave = remember { ImageBitmap.imageResource(resources, R.drawable.vfx_green_wave) }
    val vfxGreenBurst = remember { ImageBitmap.imageResource(resources, R.drawable.vfx_green_burst) }

    val mobLonRung = remember(currentMap) {
        if (currentMap == GameMapId.TIEN_GIA) ImageBitmap.imageResource(resources, R.drawable.mob_lon_rung) else null
    }
    val mobQuyCau = remember(currentMap) {
        if (currentMap == GameMapId.NUI_PHONG_CHAU) ImageBitmap.imageResource(resources, R.drawable.mob_quy_cau) else null
    }
    val bossWalkFrames = remember(currentMap) {
        if (currentMap == GameMapId.QUY_VUC) {
            listOf(
                ImageBitmap.imageResource(resources, R.drawable.boss_walk_1),
                ImageBitmap.imageResource(resources, R.drawable.boss_walk_2),
                ImageBitmap.imageResource(resources, R.drawable.boss_walk_3),
                ImageBitmap.imageResource(resources, R.drawable.boss_walk_4),
                ImageBitmap.imageResource(resources, R.drawable.boss_walk_5),
            )
        } else {
            emptyList()
        }
    }
    val bossAttackSlash = remember(currentMap) {
        if (currentMap == GameMapId.QUY_VUC) ImageBitmap.imageResource(resources, R.drawable.boss_attack_slash) else null
    }
    val bossAttackBlast = remember(currentMap) {
        if (currentMap == GameMapId.QUY_VUC) ImageBitmap.imageResource(resources, R.drawable.boss_attack_blast) else null
    }

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val screenWPx = with(density) { maxWidth.toPx() }
        LaunchedEffect(screenWPx) {
            onViewportWidthChanged(screenWPx)
        }

        // Single GPU-accelerated 1080p Canvas reading worldState.value inside onDraw -> 0 HUD recompositions
        Canvas(modifier = Modifier.fillMaxSize()) {
            val state = worldState.value
            val screenW = size.width
            val screenH = size.height
            val groundScreenY = screenH * 0.77f
            val cameraX = state.cameraX
            val timeSec = state.animTimeSec

            // 1. Background, 2.5D Midground Parallax & Ground Platform Layer
            when (state.currentMap) {
                GameMapId.TIEN_GIA -> {
                    if (bgHomeSect != null && groundTienGia != null) {
                        drawParallaxAndTiledGround(
                            bgSky = bgHomeSect,
                            groundStrip = groundTienGia,
                            groundSurfaceOffsetRatio = 0.34f,
                            bottomFillColor = Color(0xFF84552B),
                            cameraX = cameraX,
                            worldWidth = state.currentMap.worldWidth,
                            screenW = screenW,
                            screenH = screenH,
                            groundY = groundScreenY,
                            timeSec = timeSec,
                            isDemonRealm = false,
                        )
                    }
                    drawSpiritShrine(GameViewModel.SHRINE_X - cameraX, groundScreenY, timeSec)
                    drawQuestNpc(GameViewModel.NPC_X - cameraX, groundScreenY, state.questActionable, timeSec)
                    drawPortalGate(GameViewModel.PORTAL_RIGHT_TIEN_GIA_X - cameraX, groundScreenY, DemonViolet, timeSec)

                    drawWorldTag(textMeasurer, "Sư Phụ (Nhận NV)", GameViewModel.NPC_X - cameraX, groundScreenY - 148f, ImmortalGold)
                    drawWorldTag(textMeasurer, "Tiên Tuyền (Hồi HP/KI)", GameViewModel.SHRINE_X - cameraX, groundScreenY - 82f, Color(0xFF34D399))
                    drawWorldTag(textMeasurer, "→ Núi Phong Châu", GameViewModel.PORTAL_RIGHT_TIEN_GIA_X - cameraX, groundScreenY - 152f, DemonViolet)
                }

                GameMapId.NUI_PHONG_CHAU -> {
                    drawPhongChauBackground(cameraX, screenW, screenH, groundScreenY, timeSec)
                    drawPortalGate(GameViewModel.PORTAL_LEFT_PHONG_CHAU_X - cameraX, groundScreenY, SpiritCyan, timeSec)
                    drawPortalGate(GameViewModel.PORTAL_RIGHT_PHONG_CHAU_X - cameraX, groundScreenY, DemonCrimson, timeSec)
                    drawWorldTag(textMeasurer, "← Về Tiên Gia", GameViewModel.PORTAL_LEFT_PHONG_CHAU_X - cameraX, groundScreenY - 152f, SpiritCyan)
                    drawWorldTag(textMeasurer, "→ Quỷ Vực (Boss Ma Tôn)", GameViewModel.PORTAL_RIGHT_PHONG_CHAU_X - cameraX, groundScreenY - 152f, DemonCrimson)
                }

                GameMapId.QUY_VUC -> {
                    if (bgQuyVuc != null && groundQuyVuc != null) {
                        drawParallaxAndTiledGround(
                            bgSky = bgQuyVuc,
                            groundStrip = groundQuyVuc,
                            groundSurfaceOffsetRatio = 0.36f,
                            bottomFillColor = Color(0xFF160B12),
                            cameraX = cameraX,
                            worldWidth = state.currentMap.worldWidth,
                            screenW = screenW,
                            screenH = screenH,
                            groundY = groundScreenY,
                            timeSec = timeSec,
                            isDemonRealm = true,
                        )
                    }
                    drawPortalGate(GameViewModel.PORTAL_LEFT_QUY_VUC_X - cameraX, groundScreenY, DemonViolet, timeSec)
                    drawWorldTag(textMeasurer, "← Núi Phong Châu", GameViewModel.PORTAL_LEFT_QUY_VUC_X - cameraX, groundScreenY - 152f, SpiritCyan)
                }
            }

            // 2. Monsters & Boss Ma Tôn Layer (crisp sprites planted on groundScreenY)
            state.monsters.forEach { monster ->
                if (monster.mapId == state.currentMap && !monster.isDead) {
                    val mx = monster.x - cameraX
                    if (mx in -220f..(screenW + 220f)) {
                        drawMonsterSpriteAndBar(
                            textMeasurer = textMeasurer,
                            monster = monster,
                            screenX = mx,
                            groundY = groundScreenY,
                            densityScale = density.density,
                            timeSec = timeSec,
                            lonRungBitmap = mobLonRung,
                            quyCauBitmap = mobQuyCau,
                            bossWalkFrames = bossWalkFrames,
                            bossSlashBitmap = bossAttackSlash,
                            bossBlastBitmap = bossAttackBlast,
                        )
                    }
                }
            }

            // 3. Player Shadow, Conditional Aura (>= 1,500,000 Sức Mạnh ONLY), and Grounded Sprite
            val player = state.player
            val px = player.x - cameraX
            val pyBottom = groundScreenY - player.y
            val shadowScale = (1f - (player.y / 300f)).coerceIn(0.38f, 1f)

            // 2.5D Soft Radial Ground Shadow under feet
            val shadowW = 82f * shadowScale
            val shadowH = 18f * shadowScale
            drawOval(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0x99000000), Color(0x44000000), Color.Transparent),
                    center = Offset(px, groundScreenY + 1f),
                    radius = shadowW / 2f,
                ),
                topLeft = Offset(px - shadowW / 2f, groundScreenY - shadowH / 2f + 1f),
                size = Size(shadowW, shadowH),
            )

            val isKiemTu = player.cultivatorClass == CultivatorClass.KIEM_TU
            val auraColor = if (isKiemTu) SpiritCyan else DemonViolet

            // No aura ring before reaching 1,500,000 Sức Mạnh
            if (player.hasAura && player.y < 14f) {
                val pulse = 1f + 0.08f * sin(timeSec * 5f)
                drawOval(
                    color = auraColor.copy(alpha = 0.48f),
                    topLeft = Offset(px - 46f * pulse, groundScreenY - 11f),
                    size = Size(92f * pulse, 22f),
                    style = Stroke(width = 3.5f),
                )
            }

            val spriteBitmap = when (player.actionState) {
                PlayerActionState.IDLE -> if (player.hasAura) charAura else charWalkFrames[0]
                PlayerActionState.WALKING -> charWalkFrames[player.walkFrameIndex.coerceIn(0, 4)]
                PlayerActionState.JUMPING -> charWalkFrames[3]
                PlayerActionState.FLYING -> if (abs(player.vx) > 85f) charDash else charMeditate
                PlayerActionState.ATTACK_SLASH -> charSlash
                PlayerActionState.ATTACK_BLAST -> charBlast
                PlayerActionState.MEDITATE -> charMeditate
            }

            // Grounded walking/standing stays planted on groundScreenY; only bob when actively flying
            val flyBob = if (player.actionState == PlayerActionState.FLYING) sin(timeSec * 6.5f) * 5f else 0f

            val targetHeightPx = when (player.actionState) {
                PlayerActionState.IDLE -> if (player.hasAura) 122f * density.density else 104f * density.density
                PlayerActionState.MEDITATE -> 118f * density.density
                PlayerActionState.FLYING -> if (abs(player.vx) > 85f) 86f * density.density else 118f * density.density
                PlayerActionState.ATTACK_SLASH, PlayerActionState.ATTACK_BLAST -> 112f * density.density
                else -> 104f * density.density
            }
            val aspect = spriteBitmap.width.toFloat() / spriteBitmap.height.toFloat().coerceAtLeast(1f)
            val targetWidthPx = targetHeightPx * aspect
            val drawTop = pyBottom - targetHeightPx + 3f + flyBob
            val tiltDeg = if (player.actionState == PlayerActionState.FLYING) {
                (player.vx / 540f) * 10f
            } else {
                0f
            }

            withTransform({
                rotate(degrees = tiltDeg, pivot = Offset(px, drawTop + targetHeightPx * 0.5f))
                if (!player.facingRight) {
                    scale(scaleX = -1f, scaleY = 1f, pivot = Offset(px, drawTop + targetHeightPx * 0.5f))
                }
            }) {
                drawImage(
                    image = spriteBitmap,
                    srcOffset = IntOffset.Zero,
                    srcSize = IntSize(spriteBitmap.width, spriteBitmap.height),
                    dstOffset = IntOffset((px - targetWidthPx / 2f).roundToInt(), drawTop.roundToInt()),
                    dstSize = IntSize(targetWidthPx.roundToInt(), targetHeightPx.roundToInt()),
                    alpha = if (player.hitFlashMs > 0L) 0.55f else 1f,
                    filterQuality = FilterQuality.High,
                )

                // Kiếm Tu glowing sword blade during attack
                if (isKiemTu && player.actionState == PlayerActionState.ATTACK_SLASH) {
                    drawLine(
                        color = Color(0xFFE0F2FE),
                        start = Offset(px + targetWidthPx * 0.08f, drawTop + targetHeightPx * 0.58f),
                        end = Offset(px + targetWidthPx * 0.58f, drawTop + targetHeightPx * 0.22f),
                        strokeWidth = 7f,
                        cap = StrokeCap.Round,
                    )
                    drawLine(
                        color = ImmortalGold,
                        start = Offset(px + targetWidthPx * 0.02f, drawTop + targetHeightPx * 0.61f),
                        end = Offset(px + targetWidthPx * 0.16f, drawTop + targetHeightPx * 0.53f),
                        strokeWidth = 6f,
                        cap = StrokeCap.Round,
                    )
                }
            }

            // Active Skill 3 Shield Barrier (Hộ Thể / Ma Giáp)
            if (state.shieldActive) {
                val shieldColor = if (isKiemTu) Color(0xFF34D399) else DemonViolet
                val shieldR = targetHeightPx * 0.56f
                val shieldCenterY = drawTop + targetHeightPx * 0.5f
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(Color.Transparent, shieldColor.copy(alpha = 0.16f), shieldColor.copy(alpha = 0.45f)),
                        center = Offset(px, shieldCenterY),
                        radius = shieldR,
                    ),
                    radius = shieldR,
                    center = Offset(px, shieldCenterY),
                )
                drawCircle(
                    color = shieldColor.copy(alpha = 0.8f),
                    radius = shieldR,
                    center = Offset(px, shieldCenterY),
                    style = Stroke(width = 2.5f),
                )
            }

            // Player Overhead Nameplate + Cảnh Giới
            drawWorldTag(
                textMeasurer = textMeasurer,
                text = "${player.name} · ${player.realmName}",
                centerX = px,
                topY = drawTop - 24f,
                textColor = if (player.hasAura) ImmortalGold else Color.White,
            )

            // 4. Particles (flying qi trail & combat sparks)
            state.particles.forEach { pt ->
                val progress = (pt.ageMs.toFloat() / pt.maxAgeMs.toFloat()).coerceIn(0f, 1f)
                val ptx = pt.x - cameraX
                val pty = groundScreenY - pt.y
                drawCircle(
                    color = Color(pt.colorArgb).copy(alpha = (1f - progress) * 0.9f),
                    radius = pt.radius * (1f - progress * 0.45f),
                    center = Offset(ptx, pty),
                )
            }

            // 5. Slash Arcs (Skill 1 Green Kiếm Khí, Kiếm Tu, Ma Tu, and Boss Ma Tôn)
            state.slashEffects.forEach { slash ->
                val sx = slash.x - cameraX
                val sy = groundScreenY - slash.y
                val progress = (slash.ageMs.toFloat() / slash.maxAgeMs.toFloat()).coerceIn(0f, 1f)
                val alpha = 1f - progress
                if (slash.isGreenSkill) {
                    val scale = 0.85f + progress * 0.42f
                    val drawH = 128f * density.density * scale
                    val aspect = vfxGreenSlash.width.toFloat() / vfxGreenSlash.height.toFloat().coerceAtLeast(1f)
                    val drawW = drawH * aspect
                    withTransform({
                        if (!slash.facingRight) {
                            scale(scaleX = -1f, scaleY = 1f, pivot = Offset(sx, sy))
                        }
                    }) {
                        drawImage(
                            image = vfxGreenSlash,
                            srcOffset = IntOffset.Zero,
                            srcSize = IntSize(vfxGreenSlash.width, vfxGreenSlash.height),
                            dstOffset = IntOffset((sx - drawW * 0.45f).roundToInt(), (sy - drawH * 0.52f).roundToInt()),
                            dstSize = IntSize(drawW.roundToInt(), drawH.roundToInt()),
                            alpha = (alpha * 1.15f).coerceIn(0f, 1f),
                            filterQuality = FilterQuality.High,
                        )
                    }
                } else if (slash.isBossDemon) {
                    val sweepStart = if (slash.facingRight) -70f else 110f
                    drawArc(
                        color = Color(0xFFA855F7).copy(alpha = alpha),
                        startAngle = sweepStart,
                        sweepAngle = 145f,
                        useCenter = false,
                        topLeft = Offset(sx - 86f, sy - 86f),
                        size = Size(172f, 172f),
                        style = Stroke(width = 16f * (1f - progress * 0.45f), cap = StrokeCap.Round),
                    )
                    drawArc(
                        color = DemonCrimson.copy(alpha = alpha * 0.95f),
                        startAngle = sweepStart + 14f,
                        sweepAngle = 115f,
                        useCenter = false,
                        topLeft = Offset(sx - 70f, sy - 70f),
                        size = Size(140f, 140f),
                        style = Stroke(width = 6f, cap = StrokeCap.Round),
                    )
                } else if (slash.isSword) {
                    val sweepStart = if (slash.facingRight) -65f else 115f
                    drawArc(
                        color = SpiritCyan.copy(alpha = alpha),
                        startAngle = sweepStart,
                        sweepAngle = 135f,
                        useCenter = false,
                        topLeft = Offset(sx - 72f, sy - 72f),
                        size = Size(144f, 144f),
                        style = Stroke(width = 13f * (1f - progress * 0.5f), cap = StrokeCap.Round),
                    )
                    drawArc(
                        color = ImmortalGold.copy(alpha = alpha * 0.95f),
                        startAngle = sweepStart + 14f,
                        sweepAngle = 105f,
                        useCenter = false,
                        topLeft = Offset(sx - 58f, sy - 58f),
                        size = Size(116f, 116f),
                        style = Stroke(width = 5f, cap = StrokeCap.Round),
                    )
                } else {
                    val radius = 26f + progress * 54f
                    drawCircle(
                        color = DemonViolet.copy(alpha = alpha * 0.8f),
                        radius = radius,
                        center = Offset(sx, sy),
                        style = Stroke(width = 7f),
                    )
                }
            }

            // 6a. Player Projectiles (Skill 1 Green Kiếm Khí, Kiếm Khí wave, & Ma Chưởng energy sphere)
            state.projectiles.forEach { proj ->
                val prx = proj.x - cameraX
                val pry = groundScreenY - proj.y
                if (proj.isSkill1GreenWave) {
                    val targetH = 112f * density.density
                    val aspect = vfxGreenWave.width.toFloat() / vfxGreenWave.height.toFloat().coerceAtLeast(1f)
                    val targetW = targetH * aspect
                    val glowPulse = 1f + 0.08f * sin(timeSec * 22f)
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(Color(0x884ADE80), Color(0x4410B981), Color.Transparent),
                            center = Offset(prx, pry),
                            radius = targetH * 0.62f * glowPulse,
                        ),
                        radius = targetH * 0.62f * glowPulse,
                        center = Offset(prx, pry),
                    )
                    withTransform({
                        if (proj.vx < 0f) {
                            scale(scaleX = -1f, scaleY = 1f, pivot = Offset(prx, pry))
                        }
                    }) {
                        drawImage(
                            image = vfxGreenWave,
                            srcOffset = IntOffset.Zero,
                            srcSize = IntSize(vfxGreenWave.width, vfxGreenWave.height),
                            dstOffset = IntOffset((prx - targetW * 0.55f).roundToInt(), (pry - targetH * 0.5f).roundToInt()),
                            dstSize = IntSize(targetW.roundToInt(), targetH.roundToInt()),
                            filterQuality = FilterQuality.High,
                        )
                    }
                } else if (proj.isSwordWave) {
                    val dir = if (proj.vx >= 0f) 1f else -1f
                    drawArc(
                        color = SpiritCyan,
                        startAngle = if (dir > 0f) -55f else 125f,
                        sweepAngle = 110f,
                        useCenter = false,
                        topLeft = Offset(prx - 30f, pry - 44f),
                        size = Size(60f, 88f),
                        style = Stroke(width = 9f, cap = StrokeCap.Round),
                    )
                    drawArc(
                        color = Color.White,
                        startAngle = if (dir > 0f) -45f else 135f,
                        sweepAngle = 90f,
                        useCenter = false,
                        topLeft = Offset(prx - 23f, pry - 37f),
                        size = Size(46f, 74f),
                        style = Stroke(width = 3.5f, cap = StrokeCap.Round),
                    )
                } else {
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(Color.White, SpiritCyan, DemonViolet.copy(alpha = 0.75f), Color.Transparent),
                            center = Offset(prx, pry),
                            radius = 36f,
                        ),
                        radius = 36f,
                        center = Offset(prx, pry),
                    )
                    drawCircle(color = Color.White, radius = 12f, center = Offset(prx, pry))
                }
            }

            // 6b. Boss Ma Tôn Enemy Projectiles (Skill Chưởng Tím-Đỏ)
            state.enemyProjectiles.forEach { ep ->
                val epx = ep.x - cameraX
                val epy = groundScreenY - ep.y
                val pulse = 1f + 0.12f * sin(timeSec * 14f)
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(Color(0xFFFDF4FF), Color(0xFFC026D3), DemonCrimson.copy(alpha = 0.8f), Color.Transparent),
                        center = Offset(epx, epy),
                        radius = 42f * pulse,
                    ),
                    radius = 42f * pulse,
                    center = Offset(epx, epy),
                )
                drawCircle(
                    color = Color(0xFFF0ABFC),
                    radius = 18f,
                    center = Offset(epx, epy),
                    style = Stroke(width = 3f),
                )
                drawCircle(color = Color.White, radius = 10f, center = Offset(epx, epy))
            }

            // 6c. Skill 1 Green Kiếm Khí Impact Bursts
            state.skillBursts.forEach { burst ->
                val bx = burst.x - cameraX
                val by = groundScreenY - burst.y
                val progress = (burst.ageMs.toFloat() / burst.maxAgeMs.toFloat()).coerceIn(0f, 1f)
                val alpha = (1f - progress * progress).coerceIn(0f, 1f)
                val scale = 0.65f + progress * 0.65f
                val burstSize = 98f * density.density * scale
                drawImage(
                    image = vfxGreenBurst,
                    srcOffset = IntOffset.Zero,
                    srcSize = IntSize(vfxGreenBurst.width, vfxGreenBurst.height),
                    dstOffset = IntOffset((bx - burstSize / 2f).roundToInt(), (by - burstSize / 2f).roundToInt()),
                    dstSize = IntSize(burstSize.roundToInt(), burstSize.roundToInt()),
                    alpha = alpha,
                    filterQuality = FilterQuality.High,
                )
            }

            // 7. Crisp Outlined Floating Combat & Reward Texts
            state.floatingTexts.forEach { ft ->
                val progress = (ft.ageMs.toFloat() / ft.maxAgeMs.toFloat()).coerceIn(0f, 1f)
                val fx = ft.x - cameraX
                val fy = groundScreenY - ft.y - progress * 54f
                val textColor = when (ft.type) {
                    FloatingTextType.NORMAL_DMG -> Color(0xFFFDE047)
                    FloatingTextType.CRIT_DMG -> Color(0xFFFF6B00)
                    FloatingTextType.PLAYER_DMG -> DemonCrimson
                    FloatingTextType.REWARD -> Color(0xFF34D399)
                    FloatingTextType.HEAL -> Color(0xFF4ADE80)
                    FloatingTextType.NOTICE -> SpiritCyan
                    FloatingTextType.SUC_MANH -> Color(0xFFFBBF24)
                }
                val fontSize = if (ft.type == FloatingTextType.CRIT_DMG) 15.5.sp else 12.5.sp
                val alpha = (1f - progress * 0.72f).coerceIn(0f, 1f)
                val shadowMeasured = textMeasurer.measure(
                    text = ft.text,
                    style = TextStyle(
                        color = Color(0xCC020617).copy(alpha = alpha),
                        fontSize = fontSize,
                        fontWeight = FontWeight.ExtraBold,
                    ),
                )
                val measured = textMeasurer.measure(
                    text = ft.text,
                    style = TextStyle(
                        color = textColor.copy(alpha = alpha),
                        fontSize = fontSize,
                        fontWeight = FontWeight.ExtraBold,
                    ),
                )
                drawText(
                    textLayoutResult = shadowMeasured,
                    topLeft = Offset(fx - measured.size.width / 2f + 2f, fy + 2f),
                )
                drawText(
                    textLayoutResult = measured,
                    topLeft = Offset(fx - measured.size.width / 2f, fy),
                )
            }

            // 8. 2.5D Foreground Depth Silhouette Layer (1.28x parallax speed along bottom edge)
            drawForegroundDepthSilhouettes(
                cameraX = cameraX,
                screenW = screenW,
                screenH = screenH,
                isDemonMap = state.currentMap != GameMapId.TIEN_GIA,
                timeSec = timeSec,
            )
        }
    }
}

private fun DrawScope.drawParallaxAndTiledGround(
    bgSky: ImageBitmap,
    groundStrip: ImageBitmap,
    groundSurfaceOffsetRatio: Float,
    bottomFillColor: Color,
    cameraX: Float,
    worldWidth: Float,
    screenW: Float,
    screenH: Float,
    groundY: Float,
    timeSec: Float,
    isDemonRealm: Boolean,
) {
    // 1. Far parallax 1080p backdrop (slow 2.5D depth)
    val skyAspect = bgSky.width.toFloat() / bgSky.height.toFloat()
    val drawSkyH = screenH
    val drawSkyW = (drawSkyH * skyAspect).coerceAtLeast(screenW * 1.42f)
    val maxCam = (worldWidth - screenW).coerceAtLeast(1f)
    val scrollRatio = (cameraX / maxCam).coerceIn(0f, 1f)
    val skyOffsetX = -(drawSkyW - screenW) * scrollRatio

    drawImage(
        image = bgSky,
        srcOffset = IntOffset.Zero,
        srcSize = IntSize(bgSky.width, bgSky.height),
        dstOffset = IntOffset(skyOffsetX.roundToInt(), 0),
        dstSize = IntSize(drawSkyW.roundToInt(), drawSkyH.roundToInt()),
        filterQuality = FilterQuality.High,
    )

    // 1b. 2.5D Volumetric Lighting & Midground Parallax Peaks + Ambient Spirit Motes
    if (!isDemonRealm) {
        // Warm Immortal Sunbeam Rays
        val rayShift = -(cameraX * 0.14f) % 520f
        for (r in 0..3) {
            val rx = rayShift + r * 440f
            val rayPath = Path().apply {
                moveTo(rx + 60f, 0f)
                lineTo(rx + 180f, 0f)
                lineTo(rx + 360f, groundY)
                lineTo(rx + 140f, groundY)
                close()
            }
            drawPath(
                path = rayPath,
                brush = Brush.verticalGradient(
                    colors = listOf(Color(0x28FEF08A), Color(0x0AFEFA8A), Color.Transparent),
                    startY = 0f,
                    endY = groundY,
                ),
            )
        }
    } else {
        // Abyssal Violet Fog & Crimson Glow in Quỷ Vực
        drawRect(
            brush = Brush.verticalGradient(
                colors = listOf(Color.Transparent, Color(0x447C3AED), Color(0x664C1D95)),
                startY = groundY - 120f,
                endY = groundY + 12f,
            ),
            topLeft = Offset(0f, groundY - 120f),
            size = Size(screenW, 132f),
        )
    }

    // Midground 2.5D Distant Mountain Ridge Silhouettes (0.42x parallax)
    val midShift = -(cameraX * 0.42f) % 460f
    val ridgeColor = if (isDemonRealm) Color(0x661F0E2E) else Color(0x3D1E3A5F)
    for (i in -1..5) {
        val mx = midShift + i * 460f
        val path = Path().apply {
            moveTo(mx - 30f, groundY + 4f)
            lineTo(mx + 120f, groundY - screenH * 0.16f)
            lineTo(mx + 250f, groundY - screenH * 0.08f)
            lineTo(mx + 370f, groundY - screenH * 0.19f)
            lineTo(mx + 500f, groundY + 4f)
            close()
        }
        drawPath(path, color = ridgeColor)
    }

    // Drifting ambient spirit fireflies / demon embers
    val moteColor = if (isDemonRealm) Color(0xFFC084FC) else Color(0xFFFEF08A)
    for (i in 0..9) {
        val baseX = ((i * 217f - cameraX * 0.65f + timeSec * (12f + (i % 3) * 6f)) % (screenW + 80f))
        val drawX = if (baseX < -40f) baseX + screenW + 80f else baseX
        val drawY = groundY - 40f - ((i * 53f) % (groundY * 0.6f)) + sin(timeSec * 2.2f + i) * 14f
        drawCircle(
            color = moteColor.copy(alpha = 0.45f + 0.25f * sin(timeSec * 3f + i)),
            radius = 2.6f + (i % 2) * 1.2f,
            center = Offset(drawX, drawY),
        )
    }

    // 2. Seamless tiled 1080p foreground ground strip
    val stripScale = ((screenH - groundY) / (groundStrip.height * (1f - groundSurfaceOffsetRatio))).coerceIn(0.65f, 1.35f)
    val tileW = (groundStrip.width * stripScale).roundToInt().coerceAtLeast(200)
    val tileH = (groundStrip.height * stripScale).roundToInt()
    val tileTopY = (groundY - tileH * groundSurfaceOffsetRatio).roundToInt()

    val startTile = (cameraX / tileW).toInt() - 1
    val endTile = ((cameraX + screenW) / tileW).toInt() + 1

    for (idx in startTile..endTile) {
        val dstX = (idx * tileW - cameraX).roundToInt()
        drawImage(
            image = groundStrip,
            srcOffset = IntOffset.Zero,
            srcSize = IntSize(groundStrip.width, groundStrip.height),
            dstOffset = IntOffset(dstX, tileTopY),
            dstSize = IntSize(tileW + 2, tileH),
            filterQuality = FilterQuality.High,
        )
    }

    val bottomEdge = tileTopY + tileH.toFloat()
    if (bottomEdge < screenH) {
        drawRect(
            color = bottomFillColor,
            topLeft = Offset(0f, bottomEdge - 2f),
            size = Size(screenW, screenH - bottomEdge + 4f),
        )
    }

    // 2.5D Ground Perspective Horizon AO Shadow & Specular Rim
    drawRect(
        brush = Brush.verticalGradient(
            colors = listOf(Color(0x40000000), Color.Transparent),
            startY = groundY - 10f,
            endY = groundY + 14f,
        ),
        topLeft = Offset(0f, groundY - 10f),
        size = Size(screenW, 24f),
    )
}

private fun DrawScope.drawForegroundDepthSilhouettes(
    cameraX: Float,
    screenW: Float,
    screenH: Float,
    isDemonMap: Boolean,
    timeSec: Float,
) {
    val fgShift = -(cameraX * 1.28f) % 320f
    val silhouetteColor = if (isDemonMap) Color(0x99090412) else Color(0x770B1E13)
    for (i in -1..7) {
        val fx = fgShift + i * 320f
        val sway = sin(timeSec * 2.5f + i) * 3f
        val tuft = Path().apply {
            moveTo(fx, screenH)
            lineTo(fx + 14f + sway, screenH - 22f)
            lineTo(fx + 28f, screenH)
            lineTo(fx + 42f + sway * 0.7f, screenH - 16f)
            lineTo(fx + 58f, screenH)
            close()
        }
        drawPath(tuft, color = silhouetteColor)
    }
}

private fun DrawScope.drawPhongChauBackground(
    cameraX: Float,
    screenW: Float,
    screenH: Float,
    groundScreenY: Float,
    timeSec: Float,
) {
    drawRect(
        brush = Brush.verticalGradient(
            colors = listOf(
                Color(0xFF0F091D),
                Color(0xFF24103B),
                Color(0xFF431C42),
                Color(0xFF1F162C),
            ),
        ),
        size = Size(screenW, groundScreenY),
    )

    val moonX = screenW * 0.72f - cameraX * 0.08f
    val moonY = screenH * 0.24f
    val moonPulse = 118f + 6f * sin(timeSec * 2f)
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(Color(0xFFFCA5A5), Color(0xFFDC2626), Color.Transparent),
            center = Offset(moonX, moonY),
            radius = moonPulse,
        ),
        radius = moonPulse,
        center = Offset(moonX, moonY),
    )
    drawCircle(color = Color(0xFFFEE2E2), radius = 44f, center = Offset(moonX, moonY))

    val farShift = -(cameraX * 0.22f) % 420f
    for (i in -1..5) {
        val bx = farShift + i * 420f
        val path = Path().apply {
            moveTo(bx - 40f, groundScreenY)
            lineTo(bx + 150f, groundScreenY - screenH * 0.42f)
            lineTo(bx + 290f, groundScreenY - screenH * 0.24f)
            lineTo(bx + 430f, groundScreenY - screenH * 0.36f)
            lineTo(bx + 520f, groundScreenY)
            close()
        }
        drawPath(path, color = Color(0xFF1E1330))
    }

    val nearShift = -(cameraX * 0.48f) % 360f
    for (i in -1..6) {
        val bx = nearShift + i * 360f
        val path = Path().apply {
            moveTo(bx, groundScreenY)
            lineTo(bx + 90f, groundScreenY - screenH * 0.22f)
            lineTo(bx + 190f, groundScreenY - screenH * 0.11f)
            lineTo(bx + 280f, groundScreenY - screenH * 0.18f)
            lineTo(bx + 390f, groundScreenY)
            close()
        }
        drawPath(path, color = Color(0xFF150D22))
    }

    // Subtle mist along horizon
    drawRect(
        brush = Brush.verticalGradient(
            colors = listOf(Color.Transparent, Color(0x557C3AED)),
            startY = groundScreenY - 48f,
            endY = groundScreenY,
        ),
        topLeft = Offset(0f, groundScreenY - 48f),
        size = Size(screenW, 48f),
    )

    drawRect(
        brush = Brush.verticalGradient(
            colors = listOf(Color(0xFF3B214A), Color(0xFF1D1128), Color(0xFF0E0814)),
            startY = groundScreenY,
            endY = screenH,
        ),
        topLeft = Offset(0f, groundScreenY),
        size = Size(screenW, screenH - groundScreenY),
    )
    drawRect(
        color = Color(0xFF7C3AED),
        topLeft = Offset(0f, groundScreenY),
        size = Size(screenW, 7f),
    )
    val stoneShift = -(cameraX % 220f)
    for (i in -1..8) {
        val sx = stoneShift + i * 220f
        drawRoundRect(
            color = Color(0xFF2D1B3B),
            topLeft = Offset(sx + 28f, groundScreenY + 20f),
            size = Size(54f, 22f),
            cornerRadius = CornerRadius(10f, 10f),
        )
        drawRoundRect(
            color = Color(0xFF231430),
            topLeft = Offset(sx + 115f, groundScreenY + 34f),
            size = Size(38f, 16f),
            cornerRadius = CornerRadius(8f, 8f),
        )
    }
}

private fun DrawScope.drawQuestNpc(screenX: Float, groundY: Float, hasAlert: Boolean, timeSec: Float) {
    if (screenX < -120f || screenX > size.width + 120f) return
    drawOval(
        color = Color(0x66000000),
        topLeft = Offset(screenX - 30f, groundY - 6f),
        size = Size(60f, 14f),
    )
    val robePath = Path().apply {
        moveTo(screenX - 24f, groundY - 4f)
        lineTo(screenX - 16f, groundY - 70f)
        lineTo(screenX + 16f, groundY - 70f)
        lineTo(screenX + 24f, groundY - 4f)
        close()
    }
    drawPath(robePath, color = Color(0xFF0F766E))
    drawPath(robePath, color = ImmortalGold, style = Stroke(width = 2.5f))
    drawRect(color = ImmortalGold, topLeft = Offset(screenX - 15f, groundY - 46f), size = Size(30f, 7f))
    drawCircle(color = Color(0xFFFDE68A), radius = 16f, center = Offset(screenX, groundY - 84f))
    drawCircle(color = Color(0xFFE2E8F0), radius = 7f, center = Offset(screenX, groundY - 103f))
    val beardPath = Path().apply {
        moveTo(screenX - 9f, groundY - 74f)
        lineTo(screenX + 9f, groundY - 74f)
        lineTo(screenX, groundY - 48f)
        close()
    }
    drawPath(beardPath, color = Color.White)
    drawLine(Color(0xFF92400E), Offset(screenX + 24f, groundY - 4f), Offset(screenX + 28f, groundY - 96f), 5f, StrokeCap.Round)
    drawCircle(SpiritCyan, 7f, Offset(screenX + 28f, groundY - 98f))
    if (hasAlert) {
        val alertBob = sin(timeSec * 5f) * 4f
        drawCircle(ImmortalGold, 13f, Offset(screenX, groundY - 124f + alertBob))
        drawRect(Color(0xFF0F172A), Offset(screenX - 2.2f, groundY - 132f + alertBob), Size(4.4f, 10f))
        drawCircle(Color(0xFF0F172A), 2.4f, Offset(screenX, groundY - 118f + alertBob))
    }
}

private fun DrawScope.drawSpiritShrine(screenX: Float, groundY: Float, timeSec: Float) {
    if (screenX < -120f || screenX > size.width + 120f) return
    drawOval(
        brush = Brush.radialGradient(
            colors = listOf(Color(0xFF34D399), Color(0xFF0EA5E9), Color.Transparent),
            center = Offset(screenX, groundY - 4f),
            radius = 52f,
        ),
        topLeft = Offset(screenX - 48f, groundY - 14f),
        size = Size(96f, 22f),
    )
    drawOval(Color(0xAA6EE7B7), Offset(screenX - 36f, groundY - 9f), Size(72f, 14f), style = Stroke(width = 2.5f))
    val floatY = sin(timeSec * 3.5f) * 5f
    drawCircle(Color(0xAA34D399), 14f, Offset(screenX, groundY - 36f + floatY))
    drawCircle(Color(0xFFE0F2FE), 6f, Offset(screenX, groundY - 36f + floatY))
}

private fun DrawScope.drawPortalGate(screenX: Float, groundY: Float, portalColor: Color, timeSec: Float) {
    if (screenX < -140f || screenX > size.width + 140f) return
    val center = Offset(screenX, groundY - 62f)
    val pulse = 66f + 6f * sin(timeSec * 4f)
    drawOval(
        brush = Brush.radialGradient(listOf(Color.White, portalColor, Color.Transparent), center, pulse),
        topLeft = Offset(screenX - 46f, groundY - 122f),
        size = Size(92f, 120f),
    )
    drawOval(Color.White.copy(alpha = 0.85f), Offset(screenX - 30f, groundY - 104f), Size(60f, 84f), style = Stroke(width = 4f))
    drawOval(ImmortalGold, Offset(screenX - 42f, groundY - 118f), Size(84f, 112f), style = Stroke(width = 3f))
}

private fun DrawScope.drawMonsterSpriteAndBar(
    textMeasurer: TextMeasurer,
    monster: MonsterEntity,
    screenX: Float,
    groundY: Float,
    densityScale: Float,
    timeSec: Float,
    lonRungBitmap: ImageBitmap?,
    quyCauBitmap: ImageBitmap?,
    bossWalkFrames: List<ImageBitmap>,
    bossSlashBitmap: ImageBitmap?,
    bossBlastBitmap: ImageBitmap?,
) {
    val isHit = monster.hitFlashMs > 0L
    val stepBob = if (monster.type == MonsterType.MA_TON) 0f else abs(sin(monster.animPhase)) * 3.5f

    val sprite: ImageBitmap = when (monster.type) {
        MonsterType.LON_RUNG -> lonRungBitmap
        MonsterType.QUY_CAU -> quyCauBitmap
        MonsterType.MA_TON -> when (monster.actionState) {
            MonsterActionState.SLASH -> bossSlashBitmap ?: bossWalkFrames.firstOrNull()
            MonsterActionState.BLAST -> bossBlastBitmap ?: bossWalkFrames.firstOrNull()
            MonsterActionState.WALK -> bossWalkFrames.getOrNull(monster.walkFrameIndex.coerceIn(0, 4))
            MonsterActionState.IDLE -> bossWalkFrames.firstOrNull()
        }
    } ?: return

    val targetHeightPx = when (monster.type) {
        MonsterType.LON_RUNG -> 74f * densityScale
        MonsterType.QUY_CAU -> 96f * densityScale
        MonsterType.MA_TON -> 124f * densityScale
    }
    val aspect = sprite.width.toFloat() / sprite.height.toFloat().coerceAtLeast(1f)
    val targetWidthPx = targetHeightPx * aspect
    val drawTop = groundY - targetHeightPx + 4f - stepBob

    // 2.5D Soft Radial Ground Shadow Oval
    val shadowW = when (monster.type) {
        MonsterType.LON_RUNG -> 82f
        MonsterType.QUY_CAU -> 106f
        MonsterType.MA_TON -> 108f
    }
    drawOval(
        brush = Brush.radialGradient(
            colors = listOf(Color(0x99000000), Color(0x44000000), Color.Transparent),
            center = Offset(screenX, groundY + 1f),
            radius = shadowW / 2f,
        ),
        topLeft = Offset(screenX - shadowW / 2f, groundY - 8f),
        size = Size(shadowW, 18f),
    )

    // Boss Ma Tôn demon sigil aura ring beneath feet
    if (monster.type == MonsterType.MA_TON) {
        val pulse = 1f + 0.08f * sin(timeSec * 5f)
        drawOval(
            color = Color(0xFFA855F7).copy(alpha = 0.55f),
            topLeft = Offset(screenX - 54f * pulse, groundY - 12f),
            size = Size(108f * pulse, 22f),
            style = Stroke(width = 3.5f),
        )
    }

    withTransform({
        if (!monster.facingRight) {
            scale(scaleX = -1f, scaleY = 1f, pivot = Offset(screenX, drawTop + targetHeightPx * 0.5f))
        }
    }) {
        drawImage(
            image = sprite,
            srcOffset = IntOffset.Zero,
            srcSize = IntSize(sprite.width, sprite.height),
            dstOffset = IntOffset((screenX - targetWidthPx / 2f).roundToInt(), drawTop.roundToInt()),
            dstSize = IntSize(targetWidthPx.roundToInt(), targetHeightPx.roundToInt()),
            alpha = if (isHit) 0.6f else 1f,
            colorFilter = if (isHit) ColorFilter.tint(Color(0x55EF4444)) else null,
            filterQuality = FilterQuality.High,
        )
    }

    // Overhead Name + HP Bar rendered directly in Canvas
    val barTopY = drawTop - 20f
    val labelColor = when (monster.type) {
        MonsterType.MA_TON -> Color(0xFFF472B6)
        MonsterType.QUY_CAU -> Color(0xFFFCA5A5)
        MonsterType.LON_RUNG -> Color(0xFFFDE68A)
    }
    val titleText = if (monster.type.isBoss) {
        "BOSS ${monster.type.displayName} (${monster.hp}/${monster.maxHp})"
    } else {
        "${monster.type.displayName} (${monster.hp}/${monster.maxHp})"
    }
    drawWorldTag(
        textMeasurer = textMeasurer,
        text = titleText,
        centerX = screenX,
        topY = barTopY - 22f,
        textColor = labelColor,
    )
    val barW = if (monster.type.isBoss) 144f else 104f
    val barH = if (monster.type.isBoss) 12f else 10f
    val hpFrac = (monster.hp.toFloat() / monster.maxHp.toFloat()).coerceIn(0f, 1f)
    drawRoundRect(
        color = Color(0xCC0F172A),
        topLeft = Offset(screenX - barW / 2f, barTopY),
        size = Size(barW, barH),
        cornerRadius = CornerRadius(5f, 5f),
    )
    if (hpFrac > 0f) {
        drawRoundRect(
            color = when (monster.type) {
                MonsterType.MA_TON -> Color(0xFFC026D3)
                MonsterType.QUY_CAU -> DemonCrimson
                MonsterType.LON_RUNG -> HpRed
            },
            topLeft = Offset(screenX - barW / 2f, barTopY),
            size = Size(barW * hpFrac, barH),
            cornerRadius = CornerRadius(5f, 5f),
        )
    }
    drawRoundRect(
        color = if (monster.type.isBoss) ImmortalGold.copy(alpha = 0.85f) else Color.White.copy(alpha = 0.45f),
        topLeft = Offset(screenX - barW / 2f, barTopY),
        size = Size(barW, barH),
        cornerRadius = CornerRadius(5f, 5f),
        style = Stroke(width = if (monster.type.isBoss) 1.6f else 1.2f),
    )
}

private fun DrawScope.drawWorldTag(
    textMeasurer: TextMeasurer,
    text: String,
    centerX: Float,
    topY: Float,
    textColor: Color,
) {
    if (centerX < -180f || centerX > size.width + 180f) return
    val layout = textMeasurer.measure(
        text = text,
        style = TextStyle(
            color = textColor,
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
        ),
    )
    val padX = 8f
    val padY = 3f
    val boxW = layout.size.width + padX * 2
    val boxH = layout.size.height + padY * 2
    drawRoundRect(
        color = Color(0xB807101F),
        topLeft = Offset(centerX - boxW / 2f, topY),
        size = Size(boxW, boxH),
        cornerRadius = CornerRadius(6f, 6f),
    )
    drawText(
        textLayoutResult = layout,
        topLeft = Offset(centerX - layout.size.width / 2f, topY + padY),
    )
}

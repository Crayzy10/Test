import React, { useEffect, useRef } from 'react';
import {
  ALL_SPRITE_FOLDERS,
  CharacterSpriteFolder,
  getCharacterSpriteKey,
  getCharacterSpritePaths,
  getClassThemeColors,
} from '../game/characterSprites';
import {
  CharacterGender,
  CultivatorClass,
  FloatingTextType,
  GAME_MAP_INFO,
  GameMapId,
  getPlayerDerivedStats,
  MONSTER_TYPE_INFO,
  MonsterActionState,
  MonsterEntity,
  MonsterType,
  PlayerActionState,
  WORLD_CONSTANTS,
  WorldRenderState,
} from '../game/types';

interface GameWorldViewportProps {
  worldRef: React.MutableRefObject<WorldRenderState>;
  stepFrame: (dtSec: number) => void;
  onViewportWidthChanged: (widthPx: number) => void;
}

interface LoadedCharacterPack {
  walk: HTMLImageElement[];
  jump: HTMLImageElement;
  fall: HTMLImageElement;
  land: HTMLImageElement;
  combatIdle: HTMLImageElement;
  attackSlash: HTMLImageElement;
  attackBlast: HTMLImageElement;
  airAttack: HTMLImageElement;
  dash: HTMLImageElement;
  meditate: HTMLImageElement;
  aura: HTMLImageElement;
  hurt: HTMLImageElement;
}

interface LoadedMobPack {
  walk: HTMLImageElement[];
  combatIdle?: HTMLImageElement;
  attackSlash: HTMLImageElement;
  attackBlast: HTMLImageElement;
  aura: HTMLImageElement;
}

interface LoadedAssets {
  bgHomeSect?: HTMLImageElement;
  groundTienGia?: HTMLImageElement;
  bgQuyVuc?: HTMLImageElement;
  groundQuyVuc?: HTMLImageElement;
  spritesByKey: Record<CharacterSpriteFolder, LoadedCharacterPack>;
  vfxGreenSlash?: HTMLImageElement;
  vfxGreenWave?: HTMLImageElement;
  vfxGreenBurst?: HTMLImageElement;
  mobLonRung: LoadedMobPack;
  mobQuyCau: LoadedMobPack;
  bossWalk: HTMLImageElement[];
  bossSlash?: HTMLImageElement;
  bossBlast?: HTMLImageElement;
}

function loadImg(src: string): HTMLImageElement {
  const img = new Image();
  img.src = src;
  return img;
}

function loadCharacterPack(
  cultivatorClass: CultivatorClass,
  gender: CharacterGender
): LoadedCharacterPack {
  const paths = getCharacterSpritePaths(cultivatorClass, gender);
  return {
    walk: paths.walk.map(loadImg),
    jump: loadImg(paths.jump),
    fall: loadImg(paths.fall),
    land: loadImg(paths.land),
    combatIdle: loadImg(paths.combatIdle),
    attackSlash: loadImg(paths.attackSlash),
    attackBlast: loadImg(paths.attackBlast),
    airAttack: loadImg(paths.airAttack),
    dash: loadImg(paths.dash),
    meditate: loadImg(paths.meditate),
    aura: loadImg(paths.aura),
    hurt: loadImg(paths.hurt),
  };
}

function isReady(img?: HTMLImageElement): img is HTMLImageElement {
  return Boolean(img && img.complete && img.naturalWidth > 0);
}

export const GameWorldViewport: React.FC<GameWorldViewportProps> = ({
  worldRef,
  stepFrame,
  onViewportWidthChanged,
}) => {
  const canvasRef = useRef<HTMLCanvasElement | null>(null);
  const assetsRef = useRef<LoadedAssets | null>(null);

  useEffect(() => {
    const spritesByKey: Record<CharacterSpriteFolder, LoadedCharacterPack> = {
      kiem_nam: loadCharacterPack(CultivatorClass.KIEM_TU, CharacterGender.NAM),
      kiem_nu: loadCharacterPack(CultivatorClass.KIEM_TU, CharacterGender.NU),
      ma_nam: loadCharacterPack(CultivatorClass.MA_TU, CharacterGender.NAM),
      ma_nu: loadCharacterPack(CultivatorClass.MA_TU, CharacterGender.NU),
    };
    void ALL_SPRITE_FOLDERS;

    assetsRef.current = {
      bgHomeSect: loadImg('/assets/game/bg_home_sect.jpg'),
      groundTienGia: loadImg('/assets/game/map_1_nen_dat.png'),
      bgQuyVuc: loadImg('/assets/game/bg_quy_vuc.jpg'),
      groundQuyVuc: loadImg('/assets/game/map_3_nen_dat.png'),
      spritesByKey,
      vfxGreenSlash: loadImg('/assets/game/vfx_green_slash.png'),
      vfxGreenWave: loadImg('/assets/game/vfx_green_wave.png'),
      vfxGreenBurst: loadImg('/assets/game/vfx_green_burst.png'),
      mobLonRung: {
        walk: [
          loadImg('/assets/game/sprites/mobs/lon_rung/walk_1.png'),
          loadImg('/assets/game/sprites/mobs/lon_rung/walk_2.png'),
          loadImg('/assets/game/sprites/mobs/lon_rung/walk_3.png'),
          loadImg('/assets/game/sprites/mobs/lon_rung/walk_4.png'),
          loadImg('/assets/game/sprites/mobs/lon_rung/walk_5.png'),
        ],
        attackSlash: loadImg('/assets/game/sprites/mobs/lon_rung/attack_slash.png'),
        attackBlast: loadImg('/assets/game/sprites/mobs/lon_rung/attack_blast.png'),
        aura: loadImg('/assets/game/sprites/mobs/lon_rung/aura.png'),
      },
      mobQuyCau: {
        walk: [
          loadImg('/assets/game/sprites/mobs/quy_cau/walk_1.png'),
          loadImg('/assets/game/sprites/mobs/quy_cau/walk_2.png'),
          loadImg('/assets/game/sprites/mobs/quy_cau/walk_3.png'),
          loadImg('/assets/game/sprites/mobs/quy_cau/walk_4.png'),
          loadImg('/assets/game/sprites/mobs/quy_cau/walk_5.png'),
        ],
        combatIdle: loadImg('/assets/game/sprites/mobs/quy_cau/combat_idle.png'),
        attackSlash: loadImg('/assets/game/sprites/mobs/quy_cau/attack_slash.png'),
        attackBlast: loadImg('/assets/game/sprites/mobs/quy_cau/attack_blast.png'),
        aura: loadImg('/assets/game/sprites/mobs/quy_cau/aura.png'),
      },
      bossWalk: [
        loadImg('/assets/game/boss_walk_1.png'),
        loadImg('/assets/game/boss_walk_2.png'),
        loadImg('/assets/game/boss_walk_3.png'),
        loadImg('/assets/game/boss_walk_4.png'),
        loadImg('/assets/game/boss_walk_5.png'),
      ],
      bossSlash: loadImg('/assets/game/boss_attack_slash.png'),
      bossBlast: loadImg('/assets/game/boss_attack_blast.png'),
    };
  }, []);

  useEffect(() => {
    const canvas = canvasRef.current;
    if (!canvas) return;
    const ctx = canvas.getContext('2d');
    if (!ctx) return;

    const resize = () => {
      const rect = canvas.getBoundingClientRect();
      const dpr = Math.min(2, window.devicePixelRatio || 1);
      const w = Math.max(320, Math.floor(rect.width));
      const h = Math.max(240, Math.floor(rect.height));
      if (canvas.width !== Math.floor(w * dpr) || canvas.height !== Math.floor(h * dpr)) {
        canvas.width = Math.floor(w * dpr);
        canvas.height = Math.floor(h * dpr);
      }
      onViewportWidthChanged(w);
    };

    resize();
    const ro = new ResizeObserver(resize);
    ro.observe(canvas);

    let rafId = 0;
    let lastTs = 0;

    const renderLoop = (ts: number) => {
      if (lastTs !== 0) {
        const dtSec = (ts - lastTs) / 1000;
        stepFrame(dtSec);
      }
      lastTs = ts;

      const dpr = Math.min(2, window.devicePixelRatio || 1);
      const screenW = canvas.width / dpr;
      const screenH = canvas.height / dpr;

      ctx.save();
      ctx.scale(dpr, dpr);
      ctx.clearRect(0, 0, screenW, screenH);

      const state = worldRef.current;
      const assets = assetsRef.current;
      if (assets) {
        drawWorldScene(ctx, state, assets, screenW, screenH);
      }

      ctx.restore();
      rafId = requestAnimationFrame(renderLoop);
    };

    rafId = requestAnimationFrame(renderLoop);

    return () => {
      cancelAnimationFrame(rafId);
      ro.disconnect();
    };
  }, [onViewportWidthChanged, stepFrame, worldRef]);

  return (
    <canvas
      ref={canvasRef}
      className="absolute inset-0 w-full h-full block bg-[#07101f]"
    />
  );
};

function drawWorldScene(
  ctx: CanvasRenderingContext2D,
  state: WorldRenderState,
  assets: LoadedAssets,
  screenW: number,
  screenH: number
) {
  const groundScreenY = screenH * 0.77;
  const cameraX = state.cameraX;
  const timeSec = state.animTimeSec;
  const worldWidth = GAME_MAP_INFO[state.currentMap].worldWidth;

  // 1. Background & Ground Platform
  if (state.currentMap === GameMapId.TIEN_GIA) {
    drawParallaxAndTiledGround(
      ctx,
      assets.bgHomeSect,
      assets.groundTienGia,
      0.34,
      '#84552b',
      cameraX,
      worldWidth,
      screenW,
      screenH,
      groundScreenY,
      timeSec,
      false
    );
    drawSpiritShrine(ctx, WORLD_CONSTANTS.SHRINE_X - cameraX, groundScreenY, timeSec);
    drawQuestNpc(
      ctx,
      WORLD_CONSTANTS.NPC_X - cameraX,
      groundScreenY,
      state.questActionable,
      timeSec
    );
    drawPortalGate(
      ctx,
      WORLD_CONSTANTS.PORTAL_RIGHT_TIEN_GIA_X - cameraX,
      groundScreenY,
      '#a855f7',
      timeSec
    );
    drawWorldTag(
      ctx,
      'Sư Phụ (Nhận NV)',
      WORLD_CONSTANTS.NPC_X - cameraX,
      groundScreenY - 148,
      '#fbbf24',
      screenW
    );
    drawWorldTag(
      ctx,
      'Tiên Tuyền (Hồi HP/KI)',
      WORLD_CONSTANTS.SHRINE_X - cameraX,
      groundScreenY - 82,
      '#34d399',
      screenW
    );
    drawWorldTag(
      ctx,
      '→ Núi Phong Châu',
      WORLD_CONSTANTS.PORTAL_RIGHT_TIEN_GIA_X - cameraX,
      groundScreenY - 152,
      '#c084fc',
      screenW
    );
  } else if (state.currentMap === GameMapId.NUI_PHONG_CHAU) {
    drawPhongChauBackground(ctx, cameraX, screenW, screenH, groundScreenY, timeSec);
    drawPortalGate(
      ctx,
      WORLD_CONSTANTS.PORTAL_LEFT_PHONG_CHAU_X - cameraX,
      groundScreenY,
      '#38bdf8',
      timeSec
    );
    drawPortalGate(
      ctx,
      WORLD_CONSTANTS.PORTAL_RIGHT_PHONG_CHAU_X - cameraX,
      groundScreenY,
      '#ef4444',
      timeSec
    );
    drawWorldTag(
      ctx,
      '← Về Tiên Gia',
      WORLD_CONSTANTS.PORTAL_LEFT_PHONG_CHAU_X - cameraX,
      groundScreenY - 152,
      '#38bdf8',
      screenW
    );
    drawWorldTag(
      ctx,
      '→ Quỷ Vực (Boss Ma Tôn)',
      WORLD_CONSTANTS.PORTAL_RIGHT_PHONG_CHAU_X - cameraX,
      groundScreenY - 152,
      '#f87171',
      screenW
    );
  } else {
    drawParallaxAndTiledGround(
      ctx,
      assets.bgQuyVuc,
      assets.groundQuyVuc,
      0.36,
      '#160b12',
      cameraX,
      worldWidth,
      screenW,
      screenH,
      groundScreenY,
      timeSec,
      true
    );
    drawPortalGate(
      ctx,
      WORLD_CONSTANTS.PORTAL_LEFT_QUY_VUC_X - cameraX,
      groundScreenY,
      '#a855f7',
      timeSec
    );
    drawWorldTag(
      ctx,
      '← Núi Phong Châu',
      WORLD_CONSTANTS.PORTAL_LEFT_QUY_VUC_X - cameraX,
      groundScreenY - 152,
      '#38bdf8',
      screenW
    );
  }

  // 2. Monsters & Boss Ma Tôn
  for (const m of state.monsters) {
    if (m.mapId === state.currentMap && !m.isDead) {
      const mx = m.x - cameraX;
      if (mx >= -220 && mx <= screenW + 220) {
        drawMonsterSpriteAndBar(ctx, m, mx, groundScreenY, timeSec, assets, screenW);
      }
    }
  }

  // 3. Player Shadow, Conditional Aura, & Sprite
  const player = state.player;
  const derived = getPlayerDerivedStats(player);
  const px = player.x - cameraX;
  const pyBottom = groundScreenY - player.y;
  const shadowScale = Math.min(1, Math.max(0.38, 1 - player.y / 300));
  const shadowW = 82 * shadowScale;
  const shadowH = 18 * shadowScale;

  drawSoftShadow(ctx, px, groundScreenY + 1, shadowW, shadowH);

  const spriteKey = getCharacterSpriteKey(player.cultivatorClass, player.gender);
  const pack = assets.spritesByKey[spriteKey];
  const theme = getClassThemeColors(player.cultivatorClass, player.gender);
  const auraColor = theme.primary;

  if (derived.hasAura && player.y < 14) {
    const pulse = 1 + 0.08 * Math.sin(timeSec * 5);
    ctx.save();
    ctx.strokeStyle = auraColor;
    ctx.globalAlpha = 0.55;
    ctx.lineWidth = 3.5;
    ctx.beginPath();
    ctx.ellipse(px, groundScreenY, 48 * pulse, 12 * pulse, 0, 0, Math.PI * 2);
    ctx.stroke();
    ctx.restore();
  }

  let sprite: HTMLImageElement | undefined = pack.walk[0];
  let scaleX = 1;
  let scaleY = 1;
  let offsetY = 0;
  let offsetX = 0;
  let targetH = 104;
  const isAirborne = player.y > 14;
  const isFlyingDash = player.actionState === PlayerActionState.FLYING && Math.abs(player.vx) > 75;
  const isFlyingHover = player.actionState === PlayerActionState.FLYING && !isFlyingDash;

  switch (player.actionState) {
    case PlayerActionState.IDLE:
      if (player.hitFlashMs > 120) {
        sprite = pack.hurt;
      } else if (derived.hasAura) {
        sprite = pack.aura;
        targetH = 124;
      } else {
        sprite = pack.walk[0];
      }
      scaleY = 1 + 0.018 * Math.sin(timeSec * 3.4);
      scaleX = 1 - 0.008 * Math.sin(timeSec * 3.4);
      break;
    case PlayerActionState.WALKING: {
      sprite = pack.walk[player.walkFrameIndex % pack.walk.length];
      offsetY = -Math.abs(Math.sin(timeSec * 12)) * 3.5;
      break;
    }
    case PlayerActionState.JUMPING:
      sprite = pack.jump;
      targetH = 108;
      scaleY = 1.05;
      scaleX = 0.96;
      break;
    case PlayerActionState.FALLING:
      sprite = pack.fall;
      targetH = 106;
      scaleY = 1.02;
      break;
    case PlayerActionState.LANDING:
      sprite = pack.land;
      targetH = 100;
      scaleY = 0.92;
      scaleX = 1.07;
      break;
    case PlayerActionState.FLYING:
      if (isFlyingDash) {
        sprite = pack.dash;
        targetH = 92;
      } else {
        sprite = pack.meditate;
        targetH = 118;
      }
      offsetY = Math.sin(timeSec * 5.8) * 5;
      break;
    case PlayerActionState.ATTACK_SLASH:
      sprite = isAirborne ? pack.airAttack : pack.attackSlash;
      targetH = 112;
      scaleX = 1.04;
      offsetX = (player.facingRight ? 1 : -1) * 5;
      break;
    case PlayerActionState.ATTACK_BLAST:
      sprite = isAirborne ? pack.airAttack : pack.attackBlast;
      targetH = 110;
      scaleX = 1.03;
      break;
    case PlayerActionState.MEDITATE:
      sprite = pack.meditate;
      targetH = 118;
      offsetY = Math.sin(timeSec * 4.5) * 4;
      break;
  }

  // Draw glowing spirit circle under feet when hovering/meditating
  if (isFlyingHover || player.actionState === PlayerActionState.MEDITATE) {
    const ringPulse = 1 + 0.07 * Math.sin(timeSec * 6);
    ctx.save();
    ctx.strokeStyle = theme.secondary;
    ctx.globalAlpha = 0.65;
    ctx.lineWidth = 2.5;
    ctx.beginPath();
    ctx.ellipse(px, pyBottom + 2 + offsetY * 0.4, 38 * ringPulse, 9 * ringPulse, 0, 0, Math.PI * 2);
    ctx.stroke();
    ctx.restore();
  }

  // Draw speed wind streaks while dashing through the sky
  if (isFlyingDash) {
    const dir = player.vx >= 0 ? 1 : -1;
    ctx.save();
    ctx.strokeStyle = theme.secondary;
    ctx.lineCap = 'round';
    ctx.lineWidth = 2.2;
    for (let s = 0; s < 3; s++) {
      ctx.globalAlpha = 0.48 - s * 0.12;
      const sy = pyBottom - targetH * (0.28 + s * 0.24) + offsetY;
      const sxStart = px - dir * (28 + s * 10);
      const sxEnd = sxStart - dir * (34 + (s % 2) * 16);
      ctx.beginPath();
      ctx.moveTo(sxStart, sy);
      ctx.lineTo(sxEnd, sy);
      ctx.stroke();
    }
    ctx.restore();
  }

  const tiltRad =
    player.actionState === PlayerActionState.FLYING
      ? ((player.vx / 480) * 12 * Math.PI) / 180
      : 0;

  // Anchor character sprite cleanly at bottom feet (pyBottom) so squash/stretch never floats off the ground
  const drawHeight = targetH * scaleY;
  const drawBottomY = pyBottom + 4 + offsetY;
  const drawTop = drawBottomY - drawHeight;

  if (isReady(sprite)) {
    const aspect = sprite.naturalWidth / Math.max(1, sprite.naturalHeight);
    const drawWidth = targetH * aspect * scaleX;
    const centerY = drawTop + drawHeight * 0.5;

    ctx.save();
    ctx.translate(px + offsetX, centerY);
    if (tiltRad !== 0) ctx.rotate(tiltRad);
    if (!player.facingRight) ctx.scale(-1, 1);
    ctx.globalAlpha = player.hitFlashMs > 0 ? 0.58 : 1;
    ctx.drawImage(sprite, -drawWidth / 2, -drawHeight / 2, drawWidth, drawHeight);
    ctx.restore();
  }

  // Active Skill 3 Shield Barrier
  if (state.shieldActive) {
    const shieldR = targetH * 0.56;
    const shieldCY = drawTop + drawHeight * 0.5;
    ctx.save();
    const grad = ctx.createRadialGradient(px, shieldCY, shieldR * 0.2, px, shieldCY, shieldR);
    grad.addColorStop(0, 'transparent');
    grad.addColorStop(0.65, theme.badgeBg);
    grad.addColorStop(1, theme.glow);
    ctx.fillStyle = grad;
    ctx.beginPath();
    ctx.arc(px, shieldCY, shieldR, 0, Math.PI * 2);
    ctx.fill();

    ctx.strokeStyle = theme.primary;
    ctx.globalAlpha = 0.85;
    ctx.lineWidth = 2.5;
    ctx.stroke();
    ctx.restore();
  }

  // Player Nameplate
  drawWorldTag(
    ctx,
    `${player.name} · ${derived.realmName}`,
    px,
    drawTop - 24,
    derived.hasAura ? '#fbbf24' : '#ffffff',
    screenW
  );

  // 4. Particles
  for (const pt of state.particles) {
    const prog = Math.min(1, Math.max(0, pt.ageMs / pt.maxAgeMs));
    const ptx = pt.x - cameraX;
    const pty = groundScreenY - pt.y;
    ctx.save();
    ctx.fillStyle = pt.color;
    ctx.globalAlpha = (1 - prog) * 0.9;
    ctx.beginPath();
    ctx.arc(ptx, pty, pt.radius * (1 - prog * 0.45), 0, Math.PI * 2);
    ctx.fill();
    ctx.restore();
  }

  // 5. Slash Arcs
  for (const slash of state.slashEffects) {
    const sx = slash.x - cameraX;
    const sy = groundScreenY - slash.y;
    const prog = Math.min(1, Math.max(0, slash.ageMs / slash.maxAgeMs));
    const alpha = 1 - prog;

    if (slash.isGreenSkill && isReady(assets.vfxGreenSlash)) {
      const scale = 0.85 + prog * 0.42;
      const drawH = 128 * scale;
      const aspect =
        assets.vfxGreenSlash.naturalWidth / Math.max(1, assets.vfxGreenSlash.naturalHeight);
      const drawW = drawH * aspect;
      ctx.save();
      ctx.translate(sx, sy);
      if (!slash.facingRight) ctx.scale(-1, 1);
      ctx.globalAlpha = Math.min(1, alpha * 1.15);
      ctx.drawImage(assets.vfxGreenSlash, -drawW * 0.45, -drawH * 0.52, drawW, drawH);
      ctx.restore();
    } else if (slash.isBossDemon) {
      const startDeg = slash.facingRight ? -70 : 110;
      const sweepDeg = 145;
      drawArcStroke(
        ctx,
        sx,
        sy,
        86,
        startDeg,
        sweepDeg,
        `rgba(168,85,247,${alpha})`,
        16 * (1 - prog * 0.45)
      );
      drawArcStroke(
        ctx,
        sx,
        sy,
        70,
        startDeg + 14,
        115,
        `rgba(239,68,68,${alpha * 0.95})`,
        6
      );
    } else if (slash.isSword) {
      const startDeg = slash.facingRight ? -65 : 115;
      const strokeColor = slash.accentColor ?? '#38bdf8';
      ctx.save();
      ctx.globalAlpha = alpha;
      drawArcStroke(
        ctx,
        sx,
        sy,
        72,
        startDeg,
        135,
        strokeColor,
        13 * (1 - prog * 0.5)
      );
      drawArcStroke(
        ctx,
        sx,
        sy,
        58,
        startDeg + 14,
        105,
        '#fef3c7',
        4.5
      );
      ctx.restore();
    } else {
      const radius = 26 + prog * 54;
      ctx.save();
      ctx.strokeStyle = slash.accentColor ?? '#a855f7';
      ctx.globalAlpha = alpha * 0.8;
      ctx.lineWidth = 7;
      ctx.beginPath();
      ctx.arc(sx, sy, radius, 0, Math.PI * 2);
      ctx.stroke();
      ctx.restore();
    }
  }

  // 6a. Player Projectiles
  for (const proj of state.projectiles) {
    const prx = proj.x - cameraX;
    const pry = groundScreenY - proj.y;
    const pAccent = proj.accentColor ?? (proj.isSwordWave ? '#38bdf8' : '#a855f7');
    if (proj.isSkill1GreenWave && isReady(assets.vfxGreenWave)) {
      const targetH = 112;
      const aspect =
        assets.vfxGreenWave.naturalWidth / Math.max(1, assets.vfxGreenWave.naturalHeight);
      const targetW = targetH * aspect;
      const glowPulse = 1 + 0.08 * Math.sin(timeSec * 22);
      const glowR = targetH * 0.62 * glowPulse;
      const grad = ctx.createRadialGradient(prx, pry, 0, prx, pry, glowR);
      grad.addColorStop(0, 'rgba(74,222,128,0.55)');
      grad.addColorStop(0.55, 'rgba(16,185,129,0.28)');
      grad.addColorStop(1, 'transparent');
      ctx.fillStyle = grad;
      ctx.beginPath();
      ctx.arc(prx, pry, glowR, 0, Math.PI * 2);
      ctx.fill();

      ctx.save();
      ctx.translate(prx, pry);
      if (proj.vx < 0) ctx.scale(-1, 1);
      ctx.drawImage(assets.vfxGreenWave, -targetW * 0.55, -targetH * 0.5, targetW, targetH);
      ctx.restore();
    } else if (proj.isSwordWave) {
      const dir = proj.vx >= 0 ? 1 : -1;
      drawArcStroke(
        ctx,
        prx,
        pry,
        36,
        dir > 0 ? -55 : 125,
        110,
        pAccent,
        9
      );
      drawArcStroke(
        ctx,
        prx,
        pry,
        29,
        dir > 0 ? -45 : 135,
        90,
        '#ffffff',
        3.5
      );
    } else {
      const grad = ctx.createRadialGradient(prx, pry, 0, prx, pry, 36);
      grad.addColorStop(0, '#ffffff');
      grad.addColorStop(0.35, pAccent);
      grad.addColorStop(0.7, 'rgba(15,23,42,0.0)');
      grad.addColorStop(1, 'transparent');
      ctx.fillStyle = grad;
      ctx.beginPath();
      ctx.arc(prx, pry, 36, 0, Math.PI * 2);
      ctx.fill();

      ctx.fillStyle = '#ffffff';
      ctx.beginPath();
      ctx.arc(prx, pry, 12, 0, Math.PI * 2);
      ctx.fill();
    }
  }

  // 6b. Boss Ma Tôn Enemy Projectiles
  for (const ep of state.enemyProjectiles) {
    const epx = ep.x - cameraX;
    const epy = groundScreenY - ep.y;
    const pulse = 1 + 0.12 * Math.sin(timeSec * 14);
    const r = 42 * pulse;
    const grad = ctx.createRadialGradient(epx, epy, 0, epx, epy, r);
    grad.addColorStop(0, '#fdf4ff');
    grad.addColorStop(0.35, '#c026d3');
    grad.addColorStop(0.75, 'rgba(239,68,68,0.8)');
    grad.addColorStop(1, 'transparent');
    ctx.fillStyle = grad;
    ctx.beginPath();
    ctx.arc(epx, epy, r, 0, Math.PI * 2);
    ctx.fill();

    ctx.strokeStyle = '#f0abfc';
    ctx.lineWidth = 3;
    ctx.beginPath();
    ctx.arc(epx, epy, 18, 0, Math.PI * 2);
    ctx.stroke();

    ctx.fillStyle = '#ffffff';
    ctx.beginPath();
    ctx.arc(epx, epy, 10, 0, Math.PI * 2);
    ctx.fill();
  }

  // 6c. Skill 1 Green Impact Bursts
  if (isReady(assets.vfxGreenBurst)) {
    for (const burst of state.skillBursts) {
      const bx = burst.x - cameraX;
      const by = groundScreenY - burst.y;
      const prog = Math.min(1, Math.max(0, burst.ageMs / burst.maxAgeMs));
      const alpha = Math.max(0, 1 - prog * prog);
      const size = 98 * (0.65 + prog * 0.65);
      ctx.save();
      ctx.globalAlpha = alpha;
      ctx.drawImage(assets.vfxGreenBurst, bx - size / 2, by - size / 2, size, size);
      ctx.restore();
    }
  }

  // 7. Outlined Floating Texts
  for (const ft of state.floatingTexts) {
    const prog = Math.min(1, Math.max(0, ft.ageMs / ft.maxAgeMs));
    const fx = ft.x - cameraX;
    const fy = groundScreenY - ft.y - prog * 54;
    const alpha = Math.max(0, 1 - prog * 0.72);

    let color = '#fde047';
    if (ft.type === FloatingTextType.CRIT_DMG) color = '#ff6b00';
    else if (ft.type === FloatingTextType.PLAYER_DMG) color = '#ef4444';
    else if (ft.type === FloatingTextType.REWARD) color = '#34d399';
    else if (ft.type === FloatingTextType.HEAL) color = '#4ade80';
    else if (ft.type === FloatingTextType.NOTICE) color = '#38bdf8';
    else if (ft.type === FloatingTextType.SUC_MANH) color = '#fbbf24';

    const fontPx = ft.type === FloatingTextType.CRIT_DMG ? 16 : 13;
    ctx.save();
    ctx.font = `800 ${fontPx}px "XianxiaBody", sans-serif`;
    ctx.textAlign = 'center';
    ctx.textBaseline = 'middle';
    ctx.globalAlpha = alpha;
    ctx.fillStyle = 'rgba(2, 6, 23, 0.85)';
    ctx.fillText(ft.text, fx + 2, fy + 2);
    ctx.fillStyle = color;
    ctx.fillText(ft.text, fx, fy);
    ctx.restore();
  }

  // 8. Foreground Depth Silhouettes
  drawForegroundDepthSilhouettes(
    ctx,
    cameraX,
    screenW,
    screenH,
    state.currentMap !== GameMapId.TIEN_GIA,
    timeSec
  );
}

function drawArcStroke(
  ctx: CanvasRenderingContext2D,
  cx: number,
  cy: number,
  r: number,
  startDeg: number,
  sweepDeg: number,
  color: string,
  lineWidth: number
) {
  ctx.save();
  ctx.strokeStyle = color;
  ctx.lineWidth = lineWidth;
  ctx.lineCap = 'round';
  ctx.beginPath();
  ctx.arc(cx, cy, r, (startDeg * Math.PI) / 180, ((startDeg + sweepDeg) * Math.PI) / 180);
  ctx.stroke();
  ctx.restore();
}

function drawSoftShadow(
  ctx: CanvasRenderingContext2D,
  cx: number,
  cy: number,
  w: number,
  h: number
) {
  ctx.save();
  ctx.translate(cx, cy);
  ctx.scale(1, h / Math.max(1, w));
  const r = w / 2;
  const grad = ctx.createRadialGradient(0, 0, 0, 0, 0, r);
  grad.addColorStop(0, 'rgba(0,0,0,0.6)');
  grad.addColorStop(0.65, 'rgba(0,0,0,0.28)');
  grad.addColorStop(1, 'transparent');
  ctx.fillStyle = grad;
  ctx.beginPath();
  ctx.arc(0, 0, r, 0, Math.PI * 2);
  ctx.fill();
  ctx.restore();
}

function drawParallaxAndTiledGround(
  ctx: CanvasRenderingContext2D,
  bgSky: HTMLImageElement | undefined,
  groundStrip: HTMLImageElement | undefined,
  groundSurfaceOffsetRatio: number,
  bottomFillColor: string,
  cameraX: number,
  worldWidth: number,
  screenW: number,
  screenH: number,
  groundY: number,
  timeSec: number,
  isDemonRealm: boolean
) {
  if (isReady(bgSky)) {
    const skyAspect = bgSky.naturalWidth / Math.max(1, bgSky.naturalHeight);
    const drawSkyH = screenH;
    const drawSkyW = Math.max(screenW * 1.42, drawSkyH * skyAspect);
    const maxCam = Math.max(1, worldWidth - screenW);
    const scrollRatio = Math.min(1, Math.max(0, cameraX / maxCam));
    const skyOffsetX = -(drawSkyW - screenW) * scrollRatio;
    ctx.drawImage(bgSky, skyOffsetX, 0, drawSkyW, drawSkyH);
  } else {
    ctx.fillStyle = isDemonRealm ? '#15081e' : '#0b1e36';
    ctx.fillRect(0, 0, screenW, groundY);
  }

  // Sunbeams / Abyssal Fog
  if (!isDemonRealm) {
    const rayShift = -(cameraX * 0.14) % 520;
    for (let r = 0; r <= 3; r++) {
      const rx = rayShift + r * 440;
      const grad = ctx.createLinearGradient(0, 0, 0, groundY);
      grad.addColorStop(0, 'rgba(254,240,138,0.16)');
      grad.addColorStop(0.55, 'rgba(254,250,138,0.04)');
      grad.addColorStop(1, 'transparent');
      ctx.fillStyle = grad;
      ctx.beginPath();
      ctx.moveTo(rx + 60, 0);
      ctx.lineTo(rx + 180, 0);
      ctx.lineTo(rx + 360, groundY);
      ctx.lineTo(rx + 140, groundY);
      ctx.closePath();
      ctx.fill();
    }
  } else {
    const fogGrad = ctx.createLinearGradient(0, groundY - 120, 0, groundY + 12);
    fogGrad.addColorStop(0, 'transparent');
    fogGrad.addColorStop(0.5, 'rgba(124,58,237,0.28)');
    fogGrad.addColorStop(1, 'rgba(76,29,149,0.42)');
    ctx.fillStyle = fogGrad;
    ctx.fillRect(0, groundY - 120, screenW, 132);
  }

  // Midground Mountain Ridge Silhouettes
  const midShift = -(cameraX * 0.42) % 460;
  ctx.fillStyle = isDemonRealm ? 'rgba(31,14,46,0.4)' : 'rgba(30,58,95,0.24)';
  for (let i = -1; i <= 5; i++) {
    const mx = midShift + i * 460;
    ctx.beginPath();
    ctx.moveTo(mx - 30, groundY + 4);
    ctx.lineTo(mx + 120, groundY - screenH * 0.16);
    ctx.lineTo(mx + 250, groundY - screenH * 0.08);
    ctx.lineTo(mx + 370, groundY - screenH * 0.19);
    ctx.lineTo(mx + 500, groundY + 4);
    ctx.closePath();
    ctx.fill();
  }

  // Drifting fireflies / demon embers
  const moteBaseColor = isDemonRealm ? [192, 132, 252] : [254, 240, 138];
  for (let i = 0; i < 10; i++) {
    const rawX = (i * 217 - cameraX * 0.65 + timeSec * (12 + (i % 3) * 6)) % (screenW + 80);
    const drawX = rawX < -40 ? rawX + screenW + 80 : rawX;
    const drawY =
      groundY - 40 - ((i * 53) % Math.max(40, groundY * 0.6)) + Math.sin(timeSec * 2.2 + i) * 14;
    const alpha = 0.45 + 0.25 * Math.sin(timeSec * 3 + i);
    ctx.fillStyle = `rgba(${moteBaseColor[0]},${moteBaseColor[1]},${moteBaseColor[2]},${alpha})`;
    ctx.beginPath();
    ctx.arc(drawX, drawY, 2.6 + (i % 2) * 1.2, 0, Math.PI * 2);
    ctx.fill();
  }

  // Seamless tiled ground strip
  if (isReady(groundStrip)) {
    const stripScale = Math.min(
      1.35,
      Math.max(
        0.65,
        (screenH - groundY) / (groundStrip.naturalHeight * (1 - groundSurfaceOffsetRatio))
      )
    );
    const tileW = Math.max(200, Math.round(groundStrip.naturalWidth * stripScale));
    const tileH = Math.round(groundStrip.naturalHeight * stripScale);
    const tileTopY = Math.round(groundY - tileH * groundSurfaceOffsetRatio);

    const startTile = Math.floor(cameraX / tileW) - 1;
    const endTile = Math.floor((cameraX + screenW) / tileW) + 1;
    for (let idx = startTile; idx <= endTile; idx++) {
      const dstX = Math.round(idx * tileW - cameraX);
      ctx.drawImage(groundStrip, dstX, tileTopY, tileW + 2, tileH);
    }

    const bottomEdge = tileTopY + tileH;
    if (bottomEdge < screenH) {
      ctx.fillStyle = bottomFillColor;
      ctx.fillRect(0, bottomEdge - 2, screenW, screenH - bottomEdge + 4);
    }
  } else {
    ctx.fillStyle = bottomFillColor;
    ctx.fillRect(0, groundY, screenW, screenH - groundY);
  }

  // Horizon AO Shadow
  const aoGrad = ctx.createLinearGradient(0, groundY - 10, 0, groundY + 14);
  aoGrad.addColorStop(0, 'rgba(0,0,0,0.25)');
  aoGrad.addColorStop(1, 'transparent');
  ctx.fillStyle = aoGrad;
  ctx.fillRect(0, groundY - 10, screenW, 24);
}

function drawPhongChauBackground(
  ctx: CanvasRenderingContext2D,
  cameraX: number,
  screenW: number,
  screenH: number,
  groundScreenY: number,
  timeSec: number
) {
  const skyGrad = ctx.createLinearGradient(0, 0, 0, groundScreenY);
  skyGrad.addColorStop(0, '#0f091d');
  skyGrad.addColorStop(0.35, '#24103b');
  skyGrad.addColorStop(0.75, '#431c42');
  skyGrad.addColorStop(1, '#1f162c');
  ctx.fillStyle = skyGrad;
  ctx.fillRect(0, 0, screenW, groundScreenY);

  // Crimson Moon
  const moonX = screenW * 0.72 - cameraX * 0.08;
  const moonY = screenH * 0.24;
  const moonPulse = 118 + 6 * Math.sin(timeSec * 2);
  const moonGrad = ctx.createRadialGradient(moonX, moonY, 0, moonX, moonY, moonPulse);
  moonGrad.addColorStop(0, '#fca5a5');
  moonGrad.addColorStop(0.45, '#dc2626');
  moonGrad.addColorStop(1, 'transparent');
  ctx.fillStyle = moonGrad;
  ctx.beginPath();
  ctx.arc(moonX, moonY, moonPulse, 0, Math.PI * 2);
  ctx.fill();

  ctx.fillStyle = '#fee2e2';
  ctx.beginPath();
  ctx.arc(moonX, moonY, 44, 0, Math.PI * 2);
  ctx.fill();

  // Far & Near Mountain Ranges
  const farShift = -(cameraX * 0.22) % 420;
  ctx.fillStyle = '#1e1330';
  for (let i = -1; i <= 5; i++) {
    const bx = farShift + i * 420;
    ctx.beginPath();
    ctx.moveTo(bx - 40, groundScreenY);
    ctx.lineTo(bx + 150, groundScreenY - screenH * 0.42);
    ctx.lineTo(bx + 290, groundScreenY - screenH * 0.24);
    ctx.lineTo(bx + 430, groundScreenY - screenH * 0.36);
    ctx.lineTo(bx + 520, groundScreenY);
    ctx.closePath();
    ctx.fill();
  }

  const nearShift = -(cameraX * 0.48) % 360;
  ctx.fillStyle = '#150d22';
  for (let i = -1; i <= 6; i++) {
    const bx = nearShift + i * 360;
    ctx.beginPath();
    ctx.moveTo(bx, groundScreenY);
    ctx.lineTo(bx + 90, groundScreenY - screenH * 0.22);
    ctx.lineTo(bx + 190, groundScreenY - screenH * 0.11);
    ctx.lineTo(bx + 280, groundScreenY - screenH * 0.18);
    ctx.lineTo(bx + 390, groundScreenY);
    ctx.closePath();
    ctx.fill();
  }

  // Horizon mist
  const mistGrad = ctx.createLinearGradient(0, groundScreenY - 48, 0, groundScreenY);
  mistGrad.addColorStop(0, 'transparent');
  mistGrad.addColorStop(1, 'rgba(124,58,237,0.34)');
  ctx.fillStyle = mistGrad;
  ctx.fillRect(0, groundScreenY - 48, screenW, 48);

  // Ground
  const groundGrad = ctx.createLinearGradient(0, groundScreenY, 0, screenH);
  groundGrad.addColorStop(0, '#3b214a');
  groundGrad.addColorStop(0.5, '#1d1128');
  groundGrad.addColorStop(1, '#0e0814');
  ctx.fillStyle = groundGrad;
  ctx.fillRect(0, groundScreenY, screenW, screenH - groundScreenY);

  ctx.fillStyle = '#7c3aed';
  ctx.fillRect(0, groundScreenY, screenW, 7);

  const stoneShift = -(cameraX % 220);
  for (let i = -1; i <= 8; i++) {
    const sx = stoneShift + i * 220;
    ctx.fillStyle = '#2d1b3b';
    drawRoundedRect(ctx, sx + 28, groundScreenY + 20, 54, 22, 10);
    ctx.fillStyle = '#231430';
    drawRoundedRect(ctx, sx + 115, groundScreenY + 34, 38, 16, 8);
  }
}

function drawForegroundDepthSilhouettes(
  ctx: CanvasRenderingContext2D,
  cameraX: number,
  screenW: number,
  screenH: number,
  isDemonMap: boolean,
  timeSec: number
) {
  const fgShift = -(cameraX * 1.28) % 320;
  ctx.fillStyle = isDemonMap ? 'rgba(9,4,18,0.6)' : 'rgba(11,30,19,0.47)';
  for (let i = -1; i <= 7; i++) {
    const fx = fgShift + i * 320;
    const sway = Math.sin(timeSec * 2.5 + i) * 3;
    ctx.beginPath();
    ctx.moveTo(fx, screenH);
    ctx.lineTo(fx + 14 + sway, screenH - 22);
    ctx.lineTo(fx + 28, screenH);
    ctx.lineTo(fx + 42 + sway * 0.7, screenH - 16);
    ctx.lineTo(fx + 58, screenH);
    ctx.closePath();
    ctx.fill();
  }
}

function drawQuestNpc(
  ctx: CanvasRenderingContext2D,
  screenX: number,
  groundY: number,
  hasAlert: boolean,
  timeSec: number
) {
  if (screenX < -120 || screenX > ctx.canvas.width + 120) return;

  drawSoftShadow(ctx, screenX, groundY, 60, 14);

  // Robe
  ctx.fillStyle = '#0f766e';
  ctx.strokeStyle = '#fbbf24';
  ctx.lineWidth = 2.5;
  ctx.beginPath();
  ctx.moveTo(screenX - 24, groundY - 4);
  ctx.lineTo(screenX - 16, groundY - 70);
  ctx.lineTo(screenX + 16, groundY - 70);
  ctx.lineTo(screenX + 24, groundY - 4);
  ctx.closePath();
  ctx.fill();
  ctx.stroke();

  // Belt
  ctx.fillStyle = '#fbbf24';
  ctx.fillRect(screenX - 15, groundY - 46, 30, 7);

  // Head & Topknot
  ctx.fillStyle = '#fde68a';
  ctx.beginPath();
  ctx.arc(screenX, groundY - 84, 16, 0, Math.PI * 2);
  ctx.fill();

  ctx.fillStyle = '#e2e8f0';
  ctx.beginPath();
  ctx.arc(screenX, groundY - 103, 7, 0, Math.PI * 2);
  ctx.fill();

  // Beard
  ctx.fillStyle = '#ffffff';
  ctx.beginPath();
  ctx.moveTo(screenX - 9, groundY - 74);
  ctx.lineTo(screenX + 9, groundY - 74);
  ctx.lineTo(screenX, groundY - 48);
  ctx.closePath();
  ctx.fill();

  // Staff + Orb
  ctx.strokeStyle = '#92400e';
  ctx.lineWidth = 5;
  ctx.lineCap = 'round';
  ctx.beginPath();
  ctx.moveTo(screenX + 24, groundY - 4);
  ctx.lineTo(screenX + 28, groundY - 96);
  ctx.stroke();

  ctx.fillStyle = '#38bdf8';
  ctx.beginPath();
  ctx.arc(screenX + 28, groundY - 98, 7, 0, Math.PI * 2);
  ctx.fill();

  if (hasAlert) {
    const bob = Math.sin(timeSec * 5) * 4;
    ctx.fillStyle = '#fbbf24';
    ctx.beginPath();
    ctx.arc(screenX, groundY - 124 + bob, 13, 0, Math.PI * 2);
    ctx.fill();

    ctx.fillStyle = '#0f172a';
    ctx.fillRect(screenX - 2.2, groundY - 132 + bob, 4.4, 10);
    ctx.beginPath();
    ctx.arc(screenX, groundY - 118 + bob, 2.4, 0, Math.PI * 2);
    ctx.fill();
  }
}

function drawSpiritShrine(
  ctx: CanvasRenderingContext2D,
  screenX: number,
  groundY: number,
  timeSec: number
) {
  if (screenX < -120 || screenX > ctx.canvas.width + 120) return;

  ctx.save();
  ctx.translate(screenX, groundY - 4);
  ctx.scale(1, 0.25);
  const grad = ctx.createRadialGradient(0, 0, 0, 0, 0, 52);
  grad.addColorStop(0, '#34d399');
  grad.addColorStop(0.55, '#0ea5e9');
  grad.addColorStop(1, 'transparent');
  ctx.fillStyle = grad;
  ctx.beginPath();
  ctx.arc(0, 0, 52, 0, Math.PI * 2);
  ctx.fill();
  ctx.restore();

  ctx.strokeStyle = 'rgba(110,231,183,0.68)';
  ctx.lineWidth = 2.5;
  ctx.beginPath();
  ctx.ellipse(screenX, groundY - 2, 36, 7, 0, 0, Math.PI * 2);
  ctx.stroke();

  const floatY = Math.sin(timeSec * 3.5) * 5;
  ctx.fillStyle = 'rgba(52,211,153,0.68)';
  ctx.beginPath();
  ctx.arc(screenX, groundY - 36 + floatY, 14, 0, Math.PI * 2);
  ctx.fill();
  ctx.fillStyle = '#e0f2fe';
  ctx.beginPath();
  ctx.arc(screenX, groundY - 36 + floatY, 6, 0, Math.PI * 2);
  ctx.fill();
}

function drawPortalGate(
  ctx: CanvasRenderingContext2D,
  screenX: number,
  groundY: number,
  portalColor: string,
  timeSec: number
) {
  if (screenX < -140 || screenX > ctx.canvas.width + 140) return;
  const centerY = groundY - 62;
  const pulse = 66 + 6 * Math.sin(timeSec * 4);

  const grad = ctx.createRadialGradient(screenX, centerY, 0, screenX, centerY, pulse);
  grad.addColorStop(0, '#ffffff');
  grad.addColorStop(0.45, portalColor);
  grad.addColorStop(1, 'transparent');
  ctx.fillStyle = grad;
  ctx.beginPath();
  ctx.ellipse(screenX, centerY, 46, 60, 0, 0, Math.PI * 2);
  ctx.fill();

  ctx.strokeStyle = 'rgba(255,255,255,0.85)';
  ctx.lineWidth = 4;
  ctx.beginPath();
  ctx.ellipse(screenX, centerY, 30, 42, 0, 0, Math.PI * 2);
  ctx.stroke();

  ctx.strokeStyle = '#fbbf24';
  ctx.lineWidth = 3;
  ctx.beginPath();
  ctx.ellipse(screenX, centerY, 42, 56, 0, 0, Math.PI * 2);
  ctx.stroke();
}

function drawMonsterSpriteAndBar(
  ctx: CanvasRenderingContext2D,
  monster: MonsterEntity,
  screenX: number,
  groundY: number,
  timeSec: number,
  assets: LoadedAssets,
  screenW: number
) {
  const isHit = monster.hitFlashMs > 0;
  const isWalking = monster.actionState === MonsterActionState.WALK;
  const stepBob =
    monster.type === MonsterType.MA_TON || !isWalking
      ? 0
      : Math.abs(Math.sin(monster.animPhase * 1.4)) * 3;

  let sprite: HTMLImageElement | undefined;
  let targetH = 92;
  let scaleX = 1;
  let scaleY = 1;

  if (monster.type === MonsterType.LON_RUNG) {
    const pack = assets.mobLonRung;
    if (monster.actionState === MonsterActionState.SLASH) {
      sprite = pack.attackSlash;
      targetH = 102;
    } else if (monster.actionState === MonsterActionState.BLAST) {
      sprite = pack.attackBlast;
      targetH = 98;
    } else if (monster.actionState === MonsterActionState.WALK) {
      sprite = pack.walk[Math.min(4, Math.max(0, monster.walkFrameIndex))];
      targetH = 90;
    } else {
      sprite = pack.walk[0];
      targetH = 90;
      scaleY = 1 + 0.018 * Math.sin(timeSec * 3.5);
    }
  } else if (monster.type === MonsterType.QUY_CAU) {
    const pack = assets.mobQuyCau;
    if (monster.actionState === MonsterActionState.SLASH) {
      sprite = pack.attackSlash;
      targetH = 108;
    } else if (monster.actionState === MonsterActionState.BLAST) {
      sprite = pack.attackBlast;
      targetH = 104;
    } else if (monster.actionState === MonsterActionState.WALK) {
      sprite = pack.walk[Math.min(4, Math.max(0, monster.walkFrameIndex))];
      targetH = 94;
    } else {
      sprite = pack.combatIdle ?? pack.walk[0];
      targetH = 96;
      scaleY = 1 + 0.018 * Math.sin(timeSec * 4);
    }
  } else {
    targetH = 124;
    if (monster.actionState === MonsterActionState.SLASH) {
      sprite = assets.bossSlash ?? assets.bossWalk[0];
    } else if (monster.actionState === MonsterActionState.BLAST) {
      sprite = assets.bossBlast ?? assets.bossWalk[0];
    } else if (monster.actionState === MonsterActionState.WALK) {
      sprite = assets.bossWalk[Math.min(4, Math.max(0, monster.walkFrameIndex))];
    } else {
      sprite = assets.bossWalk[0];
    }
  }

  const drawHeight = targetH * scaleY;
  const drawBottomY = groundY + 4 - stepBob;
  const drawTop = drawBottomY - drawHeight;
  const shadowW =
    monster.type === MonsterType.LON_RUNG ? 80 : monster.type === MonsterType.QUY_CAU ? 102 : 108;

  drawSoftShadow(ctx, screenX, groundY + 1, shadowW, 18);

  if (monster.type === MonsterType.MA_TON) {
    const pulse = 1 + 0.08 * Math.sin(timeSec * 5);
    ctx.save();
    ctx.strokeStyle = 'rgba(168,85,247,0.55)';
    ctx.lineWidth = 3.5;
    ctx.beginPath();
    ctx.ellipse(screenX, groundY - 1, 54 * pulse, 11 * pulse, 0, 0, Math.PI * 2);
    ctx.stroke();
    ctx.restore();
  } else if (
    monster.actionState === MonsterActionState.SLASH ||
    monster.actionState === MonsterActionState.BLAST
  ) {
    ctx.save();
    ctx.strokeStyle =
      monster.type === MonsterType.QUY_CAU
        ? 'rgba(56,189,248,0.62)'
        : 'rgba(74,222,128,0.62)';
    ctx.lineWidth = 2.6;
    ctx.beginPath();
    ctx.ellipse(screenX, groundY, shadowW * 0.56, 10, 0, 0, Math.PI * 2);
    ctx.stroke();
    ctx.restore();
  }

  if (isReady(sprite)) {
    const aspect = sprite.naturalWidth / Math.max(1, sprite.naturalHeight);
    const targetW = targetH * aspect * scaleX;
    ctx.save();
    ctx.translate(screenX, drawTop + drawHeight * 0.5);
    if (!monster.facingRight) ctx.scale(-1, 1);
    ctx.globalAlpha = isHit ? 0.6 : 1;
    ctx.drawImage(sprite, -targetW / 2, -drawHeight / 2, targetW, drawHeight);
    ctx.restore();
  }

  // Overhead Name + HP Bar
  const info = MONSTER_TYPE_INFO[monster.type];
  const barTopY = drawTop - 20;
  const labelColor =
    monster.type === MonsterType.MA_TON
      ? '#f472b6'
      : monster.type === MonsterType.QUY_CAU
        ? '#fca5a5'
        : '#fde68a';
  const titleText = info.isBoss
    ? `BOSS ${info.displayName} (${monster.hp}/${monster.maxHp})`
    : `${info.displayName} (${monster.hp}/${monster.maxHp})`;

  drawWorldTag(ctx, titleText, screenX, barTopY - 22, labelColor, screenW);

  const barW = info.isBoss ? 144 : 104;
  const barH = info.isBoss ? 12 : 10;
  const hpFrac = Math.min(1, Math.max(0, monster.hp / monster.maxHp));

  ctx.fillStyle = 'rgba(15,23,42,0.8)';
  drawRoundedRect(ctx, screenX - barW / 2, barTopY, barW, barH, 5);

  if (hpFrac > 0) {
    ctx.fillStyle =
      monster.type === MonsterType.MA_TON
        ? '#c026d3'
        : monster.type === MonsterType.QUY_CAU
          ? '#ef4444'
          : '#e11d48';
    drawRoundedRect(ctx, screenX - barW / 2, barTopY, barW * hpFrac, barH, 5);
  }

  ctx.strokeStyle = info.isBoss ? 'rgba(251,191,36,0.85)' : 'rgba(255,255,255,0.45)';
  ctx.lineWidth = info.isBoss ? 1.6 : 1.2;
  strokeRoundedRect(ctx, screenX - barW / 2, barTopY, barW, barH, 5);
}

function drawWorldTag(
  ctx: CanvasRenderingContext2D,
  text: string,
  centerX: number,
  topY: number,
  textColor: string,
  screenW: number
) {
  if (centerX < -180 || centerX > screenW + 180) return;
  ctx.save();
  ctx.font = '700 10.5px "XianxiaBody", sans-serif';
  const metrics = ctx.measureText(text);
  const padX = 8;
  const boxW = metrics.width + padX * 2;
  const boxH = 18;
  ctx.fillStyle = 'rgba(7,16,31,0.72)';
  drawRoundedRect(ctx, centerX - boxW / 2, topY, boxW, boxH, 6);
  ctx.fillStyle = textColor;
  ctx.textAlign = 'center';
  ctx.textBaseline = 'middle';
  ctx.fillText(text, centerX, topY + boxH / 2 + 0.5);
  ctx.restore();
}

function drawRoundedRect(
  ctx: CanvasRenderingContext2D,
  x: number,
  y: number,
  w: number,
  h: number,
  r: number
) {
  const rad = Math.min(r, w / 2, h / 2);
  ctx.beginPath();
  ctx.moveTo(x + rad, y);
  ctx.lineTo(x + w - rad, y);
  ctx.quadraticCurveTo(x + w, y, x + w, y + rad);
  ctx.lineTo(x + w, y + h - rad);
  ctx.quadraticCurveTo(x + w, y + h, x + w - rad, y + h);
  ctx.lineTo(x + rad, y + h);
  ctx.quadraticCurveTo(x, y + h, x, y + h - rad);
  ctx.lineTo(x, y + rad);
  ctx.quadraticCurveTo(x, y, x + rad, y);
  ctx.closePath();
  ctx.fill();
}

function strokeRoundedRect(
  ctx: CanvasRenderingContext2D,
  x: number,
  y: number,
  w: number,
  h: number,
  r: number
) {
  const rad = Math.min(r, w / 2, h / 2);
  ctx.beginPath();
  ctx.moveTo(x + rad, y);
  ctx.lineTo(x + w - rad, y);
  ctx.quadraticCurveTo(x + w, y, x + w, y + rad);
  ctx.lineTo(x + w, y + h - rad);
  ctx.quadraticCurveTo(x + w, y + h, x + w - rad, y + h);
  ctx.lineTo(x + rad, y + h);
  ctx.quadraticCurveTo(x, y + h, x, y + h - rad);
  ctx.lineTo(x, y + rad);
  ctx.quadraticCurveTo(x, y, x + rad, y);
  ctx.closePath();
  ctx.stroke();
}

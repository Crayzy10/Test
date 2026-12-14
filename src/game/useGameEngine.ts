import { useCallback, useEffect, useRef, useState } from 'react';
import { getClassThemeColors } from './characterSprites';
import {
  GameSaveRepository,
  loadLocalCharacter,
  saveLocalCharacter,
  serializeLoadedToLocal,
} from './GameSaveRepository';
import { GameSoundEngine, SoundEffect } from './GameSoundEngine';
import {
  CharacterGender,
  createDefaultPlayer,
  createDefaultQuest,
  CULTIVATOR_CLASS_INFO,
  CultivatorClass,
  EnemyProjectile,
  EquipSlot,
  FloatingText,
  FloatingTextType,
  GAME_MAP_INFO,
  GameItem,
  GameMapId,
  GameUiState,
  getPlayerDerivedStats,
  isQuestActionableTurnIn,
  MONSTER_TYPE_INFO,
  MonsterActionState,
  MonsterEntity,
  MonsterType,
  ParticleEffect,
  PlayerActionState,
  PlayerState,
  ProjectileEffect,
  QuestStage,
  QuestState,
  SkillBurstEffect,
  SkillSlotInfo,
  SlashEffect,
  STAT_UPGRADE_LIST,
  StatUpgradeType,
  WORLD_CONSTANTS,
  WorldRenderState,
} from './types';

function skillsForClass(cultivatorClass: CultivatorClass): SkillSlotInfo[] {
  if (cultivatorClass === CultivatorClass.KIEM_TU) {
    return [
      {
        id: 'k1',
        name: 'Thanh Phong',
        unlockHint: 'Chém kiếm khí xanh lá 140% Sức Đánh · Hồi 10s',
        isLocked: false,
        damagePercent: 140,
        cooldownSeconds: 10,
        level: 1,
        maxLevel: 7,
        masteryPercent: 0,
        kiCost: 15,
        learnCostKhiVan: 120,
        requiredSucManh: 0,
        description: 'Phóng kiếm khí Thanh Phong xuyên phá tối đa 3 mục tiêu.',
        isShieldBuff: false,
      },
      {
        id: 'k2',
        name: 'Kiếm Ảnh',
        unlockHint: 'Cần 500 Sức Mạnh & 150 Khí Vận để học',
        isLocked: true,
        damagePercent: 185,
        cooldownSeconds: 12,
        level: 0,
        maxLevel: 7,
        masteryPercent: 0,
        kiCost: 25,
        learnCostKhiVan: 150,
        requiredSucManh: 500,
        description: 'Liên hoàn kiếm ảnh xung kích 185% Sức Đánh tầm trung.',
        isShieldBuff: false,
      },
      {
        id: 'k3',
        name: 'Hộ Thể',
        unlockHint: 'Cần 2.000 Sức Mạnh & 400 Khí Vận để học',
        isLocked: true,
        damagePercent: 0,
        cooldownSeconds: 18,
        level: 0,
        maxLevel: 7,
        masteryPercent: 0,
        kiCost: 30,
        learnCostKhiVan: 400,
        requiredSucManh: 2000,
        description: 'Kết ấn Hộ Thể tăng +20 Giáp trong 8s và hồi 80 Máu.',
        isShieldBuff: true,
      },
      {
        id: 'k4',
        name: 'Vạn Kiếm',
        unlockHint: 'Cần 5.000 Sức Mạnh & 800 Khí Vận để học',
        isLocked: true,
        damagePercent: 260,
        cooldownSeconds: 22,
        level: 0,
        maxLevel: 7,
        masteryPercent: 0,
        kiCost: 45,
        learnCostKhiVan: 800,
        requiredSucManh: 5000,
        description: 'Triệu hồi Vạn Kiếm Quy Tông gây 260% Sức Đánh diện rộng.',
        isShieldBuff: false,
      },
    ];
  }

  return [
    {
      id: 'm1',
      name: 'Thanh Phong',
      unlockHint: 'Chém kiếm khí xanh lá 140% Sức Đánh · Hồi 10s',
      isLocked: false,
      damagePercent: 140,
      cooldownSeconds: 10,
      level: 1,
      maxLevel: 7,
      masteryPercent: 0,
      kiCost: 15,
      learnCostKhiVan: 120,
      requiredSucManh: 0,
      description: 'Tung luồng linh khí Thanh Phong công phá tối đa 3 mục tiêu.',
      isShieldBuff: false,
    },
    {
      id: 'm2',
      name: 'Huyết Trảo',
      unlockHint: 'Cần 500 Sức Mạnh & 150 Khí Vận để học',
      isLocked: true,
      damagePercent: 185,
      cooldownSeconds: 12,
      level: 0,
      maxLevel: 7,
      masteryPercent: 0,
      kiCost: 25,
      learnCostKhiVan: 150,
      requiredSucManh: 500,
      description: 'Phóng Ma Trảo tầm xa gây 185% Sức Đánh bạo phát.',
      isShieldBuff: false,
    },
    {
      id: 'm3',
      name: 'Ma Giáp',
      unlockHint: 'Cần 2.000 Sức Mạnh & 400 Khí Vận để học',
      isLocked: true,
      damagePercent: 0,
      cooldownSeconds: 18,
      level: 0,
      maxLevel: 7,
      masteryPercent: 0,
      kiCost: 30,
      learnCostKhiVan: 400,
      requiredSucManh: 2000,
      description: 'Kích hoạt Ma Giáp tăng +20 Giáp trong 8s và hồi 80 Máu.',
      isShieldBuff: true,
    },
    {
      id: 'm4',
      name: 'Thiên Ma',
      unlockHint: 'Cần 5.000 Sức Mạnh & 800 Khí Vận để học',
      isLocked: true,
      damagePercent: 260,
      cooldownSeconds: 22,
      level: 0,
      maxLevel: 7,
      masteryPercent: 0,
      kiCost: 45,
      learnCostKhiVan: 800,
      requiredSucManh: 5000,
      description: 'Thiên Ma Giáng Lâm bùng nổ 260% Sức Đánh diện rộng.',
      isShieldBuff: false,
    },
  ];
}

function createInitialMonsters(): MonsterEntity[] {
  const make = (
    id: string,
    type: MonsterType,
    mapId: GameMapId,
    x: number,
    patrolDir: number,
    animPhase: number,
    actionState = MonsterActionState.WALK
  ): MonsterEntity => {
    const info = MONSTER_TYPE_INFO[type];
    return {
      id,
      type,
      mapId,
      homeX: x,
      x,
      facingRight: patrolDir > 0,
      hp: info.maxHp,
      maxHp: info.maxHp,
      isDead: false,
      respawnTimerMs: 0,
      hitFlashMs: 0,
      attackCooldownMs: 0,
      skillCooldownMs: 0,
      actionState,
      attackAnimTimerMs: 0,
      walkFrameIndex: 0,
      patrolDir,
      knockbackVx: 0,
      animPhase,
    };
  };

  return [
    make('boar_1', MonsterType.LON_RUNG, GameMapId.TIEN_GIA, 1060, 1, 0.2),
    make('boar_2', MonsterType.LON_RUNG, GameMapId.TIEN_GIA, 1320, -1, 1.4),
    make('boar_3', MonsterType.LON_RUNG, GameMapId.TIEN_GIA, 1580, 1, 2.6),
    make('boar_4', MonsterType.LON_RUNG, GameMapId.TIEN_GIA, 1820, -1, 3.8),
    make('hound_1', MonsterType.QUY_CAU, GameMapId.NUI_PHONG_CHAU, 680, 1, 0.5),
    make('hound_2', MonsterType.QUY_CAU, GameMapId.NUI_PHONG_CHAU, 1100, -1, 1.8),
    make('hound_3', MonsterType.QUY_CAU, GameMapId.NUI_PHONG_CHAU, 1540, 1, 3.1),
    make('hound_4', MonsterType.QUY_CAU, GameMapId.NUI_PHONG_CHAU, 1960, -1, 4.4),
    make('boss_ma_ton', MonsterType.MA_TON, GameMapId.QUY_VUC, 1520, -1, 0, MonsterActionState.IDLE),
  ];
}

function rollMonsterDrop(type: MonsterType): GameItem | null {
  const roll = Math.floor(Math.random() * 100);
  if (type === MonsterType.LON_RUNG) {
    if (roll < 28) {
      return {
        id: 'potion_small',
        name: 'Hồi Huyết Đan',
        description: 'Khôi phục ngay 150 Máu và 100 Linh Khí.',
        slot: null,
        isConsumable: true,
        healHp: 150,
        healKi: 100,
        bonusHp: 0,
        bonusKi: 0,
        bonusAtk: 0,
        bonusCrit: 0,
        bonusDef: 0,
        bonusSmKvPercent: 0,
        quantity: 1,
      };
    }
    if (roll < 44) {
      return {
        id: 'boar_tusk_charm',
        name: 'Nanh Lợn Rừng',
        description: 'Ngọc bội sơ cấp: +3 Sức Đánh, +20 Máu, +10% SM/KV.',
        slot: EquipSlot.NGOC_BOI,
        isConsumable: false,
        healHp: 0,
        healKi: 0,
        bonusHp: 20,
        bonusKi: 0,
        bonusAtk: 3,
        bonusCrit: 0,
        bonusDef: 0,
        bonusSmKvPercent: 10,
        quantity: 1,
      };
    }
    return null;
  }

  if (type === MonsterType.QUY_CAU) {
    if (roll < 30) {
      return {
        id: 'potion_small',
        name: 'Hồi Huyết Đan',
        description: 'Khôi phục ngay 150 Máu và 100 Linh Khí.',
        slot: null,
        isConsumable: true,
        healHp: 150,
        healKi: 100,
        bonusHp: 0,
        bonusKi: 0,
        bonusAtk: 0,
        bonusCrit: 0,
        bonusDef: 0,
        bonusSmKvPercent: 0,
        quantity: 1,
      };
    }
    if (roll < 54) {
      return {
        id: 'demon_fang_weapon',
        name: 'Huyết Cẩu Pháp Khí',
        description: '+8 Sức Đánh, +3% Chí Mạng, +15% SM/KV.',
        slot: EquipSlot.VU_KHI,
        isConsumable: false,
        healHp: 0,
        healKi: 0,
        bonusHp: 0,
        bonusKi: 0,
        bonusAtk: 8,
        bonusCrit: 3,
        bonusDef: 0,
        bonusSmKvPercent: 15,
        quantity: 1,
      };
    }
    if (roll < 74) {
      return {
        id: 'black_scale_robe',
        name: 'Hắc Lân Đạo Bào',
        description: '+5 Giáp, +60 Máu, +10% SM/KV.',
        slot: EquipSlot.AO_GIAP,
        isConsumable: false,
        healHp: 0,
        healKi: 0,
        bonusHp: 60,
        bonusKi: 0,
        bonusAtk: 0,
        bonusCrit: 0,
        bonusDef: 5,
        bonusSmKvPercent: 10,
        quantity: 1,
      };
    }
    if (roll < 90) {
      return {
        id: 'spirit_gather_jade',
        name: 'Ngọc Bội Tụ Linh',
        description: '+4 Sức Đánh, +40 Linh Khí, +25% Sức Mạnh & Khí Vận.',
        slot: EquipSlot.NGOC_BOI,
        isConsumable: false,
        healHp: 0,
        healKi: 0,
        bonusHp: 0,
        bonusKi: 40,
        bonusAtk: 4,
        bonusCrit: 0,
        bonusDef: 0,
        bonusSmKvPercent: 25,
        quantity: 1,
      };
    }
    return null;
  }

  // MA_TON Boss guaranteed rare drop
  if (roll < 35) {
    return {
      id: 'boss_blood_seal',
      name: 'Ma Tôn Huyết Ấn',
      description: 'Báu vật Quỷ Vực: +15 ATK, +10% Crit, +150 HP, +50% SM/KV.',
      slot: EquipSlot.NGOC_BOI,
      isConsumable: false,
      healHp: 0,
      healKi: 0,
      bonusHp: 150,
      bonusKi: 0,
      bonusAtk: 15,
      bonusCrit: 10,
      bonusDef: 0,
      bonusSmKvPercent: 50,
      quantity: 1,
    };
  }
  if (roll < 68) {
    return {
      id: 'boss_demon_armor',
      name: 'Áo Giáp Ma Thần',
      description: 'Ma giáp thượng cổ: +14 Giáp, +220 HP, +120 KI, +30% SM/KV.',
      slot: EquipSlot.AO_GIAP,
      isConsumable: false,
      healHp: 0,
      healKi: 0,
      bonusHp: 220,
      bonusKi: 120,
      bonusAtk: 0,
      bonusCrit: 0,
      bonusDef: 14,
      bonusSmKvPercent: 30,
      quantity: 1,
    };
  }
  return {
    id: 'boss_blood_blade',
    name: 'Huyết Ma Thần Khí',
    description: 'Thần binh Ma Tôn: +22 ATK, +8% Crit, +25% SM/KV.',
    slot: EquipSlot.VU_KHI,
    isConsumable: false,
    healHp: 0,
    healKi: 0,
    bonusHp: 0,
    bonusKi: 0,
    bonusAtk: 22,
    bonusCrit: 8,
    bonusDef: 0,
    bonusSmKvPercent: 25,
    quantity: 1,
  };
}

function grantExpAndItem(
  player: PlayerState,
  expGain: number,
  linhThachGain: number,
  newItem: GameItem | null
): PlayerState {
  let newExp = player.exp + expGain;
  let newLevel = player.level;
  let newExpToNext = player.expToNext;
  let baseHp = player.baseMaxHp;
  let baseKi = player.baseMaxKi;
  let baseAtk = player.baseAtk;

  while (newExp >= newExpToNext) {
    newExp -= newExpToNext;
    newLevel++;
    newExpToNext = Math.floor(newExpToNext * 1.45);
    baseHp += 40;
    baseKi += 30;
    baseAtk += 3;
  }

  let updatedBag = player.bagItems;
  if (newItem) {
    const list = [...player.bagItems];
    const existingIdx = list.findIndex((x) => x.id === newItem.id && x.isConsumable);
    if (existingIdx >= 0) {
      list[existingIdx] = { ...list[existingIdx], quantity: list[existingIdx].quantity + 1 };
    } else if (
      !list.some((x) => x.id === newItem.id) &&
      !Object.values(player.equippedItems).some((x) => x?.id === newItem.id)
    ) {
      list.push(newItem);
    }
    updatedBag = list;
  }

  return {
    ...player,
    level: newLevel,
    exp: newExp,
    expToNext: newExpToNext,
    linhThach: player.linhThach + linhThachGain,
    baseMaxHp: baseHp,
    baseMaxKi: baseKi,
    baseAtk: baseAtk,
    bagItems: updatedBag,
  };
}

const DEFAULT_SKILL_MAX_COOLDOWNS = [10_000, 12_000, 18_000, 22_000];

export function useGameEngine(params: {
  currentUserId: string | null;
  accountEmail: string | null;
  isOfflineMode: boolean;
}) {
  const { currentUserId, accountEmail, isOfflineMode } = params;

  const [uiState, setUiState] = useState<GameUiState>(() => ({
    hasSelectedClass: false,
    selectedDraftClass: CultivatorClass.KIEM_TU,
    selectedDraftGender: CharacterGender.NAM,
    draftCharacterName: 'Lam Ngọc',
    currentMap: GameMapId.TIEN_GIA,
    player: createDefaultPlayer(),
    quest: createDefaultQuest(),
    lockedSkills: skillsForClass(CultivatorClass.KIEM_TU),
    skill1CooldownMs: 0,
    skill1MaxCooldownMs: WORLD_CONSTANTS.SKILL_1_COOLDOWN_MS,
    skillCooldownsMs: [0, 0, 0, 0],
    skillMaxCooldownsMs: [...DEFAULT_SKILL_MAX_COOLDOWNS],
    showProfileModal: false,
    profileInitialTab: 0,
    npcDialog: null,
    bannerMessage: null,
    nearNpc: false,
    nearPortal: false,
    portalDestination: null,
    nearShrine: false,
    soundEnabled: true,
    musicEnabled: true,
    isLoadingSave: Boolean(currentUserId),
    saveLoadError: null,
    isSaving: false,
    lastSavedText: null,
    accountEmail,
  }));

  const uiStateRef = useRef<GameUiState>(uiState);

  const commitUiState = useCallback(
    (updater: GameUiState | ((prev: GameUiState) => GameUiState)) => {
      const next =
        typeof updater === 'function'
          ? (updater as (prev: GameUiState) => GameUiState)(uiStateRef.current)
          : updater;
      uiStateRef.current = next;
      setUiState(next);
    },
    []
  );

  const worldRef = useRef<WorldRenderState>({
    currentMap: GameMapId.TIEN_GIA,
    player: createDefaultPlayer(),
    cameraX: 0,
    animTimeSec: 0,
    questActionable: true,
    monsters: [],
    projectiles: [],
    enemyProjectiles: [],
    slashEffects: [],
    skillBursts: [],
    particles: [],
    floatingTexts: [],
    shieldActive: false,
  });

  // Simulation mutable state
  const simRef = useRef({
    moveLeftHeld: false,
    moveRightHeld: false,
    flyHeld: false,
    viewportWidthPx: 960,
    nextEffectId: 1,
    bannerClearAtMs: 0,
    walkAnimAccumulatorSec: 0,
    flyParticleAccumulatorSec: 0,
    flySoundCooldownMs: 0,
    landAnimTimerMs: 0,
    attackComboToggle: false,
    regenAccumulatorMs: 0,
    periodicSaveAccumulatorMs: 0,
    lastLocalSyncAtMs: 0,
    hasUnsavedChanges: false,
    isSavingLock: false,
    pendingSaveAfterLock: false,
    pendingInitialCreate: false,
    skillCooldownsMs: [0, 0, 0, 0],
    monsters: [] as MonsterEntity[],
    projectiles: [] as ProjectileEffect[],
    enemyProjectiles: [] as EnemyProjectile[],
    slashes: [] as SlashEffect[],
    skillBursts: [] as SkillBurstEffect[],
    particles: [] as ParticleEffect[],
    floatingTexts: [] as FloatingText[],
  });

  const soundRef = useRef<GameSoundEngine | null>(null);
  if (!soundRef.current) {
    soundRef.current = new GameSoundEngine();
  }

  const repoRef = useRef<GameSaveRepository | null>(null);
  if (!repoRef.current && currentUserId && !isOfflineMode) {
    repoRef.current = new GameSaveRepository();
  }

  const showBanner = useCallback(
    (message: string, durationMs = 3600) => {
      simRef.current.bannerClearAtMs = Date.now() + durationMs;
      commitUiState((prev) => ({ ...prev, bannerMessage: message }));
    },
    [commitUiState]
  );

  const spawnQiBurst = useCallback((x: number, y: number, count: number, color: string) => {
    const sim = simRef.current;
    for (let i = 0; i < count; i++) {
      const angle = Math.random() * Math.PI * 2;
      const speed = 60 + Math.random() * 140;
      sim.particles.push({
        id: sim.nextEffectId++,
        x,
        y,
        vx: Math.cos(angle) * speed,
        vy: Math.sin(angle) * speed,
        radius: 3.5 + Math.random() * 3.5,
        color,
        ageMs: 0,
        maxAgeMs: 260 + Math.floor(Math.random() * 160),
      });
    }
  }, []);

  const performSave = useCallback(
    async (isInitialCreate: boolean, notifyOnSuccess = false) => {
      const hud = uiStateRef.current;
      if (!hud.hasSelectedClass) return;
      const snapshot: GameUiState = {
        ...hud,
        currentMap: worldRef.current.currentMap,
        player: worldRef.current.player,
      };

      // Always write synchronous local backup/mirror immediately so exiting never resets progress
      saveLocalCharacter(snapshot, isOfflineMode ? null : currentUserId, !isOfflineMode);
      simRef.current.lastLocalSyncAtMs = Date.now();

      if (isOfflineMode || !currentUserId || !repoRef.current) {
        simRef.current.hasUnsavedChanges = false;
        commitUiState((prev) => ({ ...prev, lastSavedText: 'Đã lưu cục bộ' }));
        if (notifyOnSuccess) {
          showBanner('Đã lưu tiến trình vào trình duyệt (chế độ cục bộ)!');
        }
        return;
      }

      if (simRef.current.isSavingLock) {
        simRef.current.pendingSaveAfterLock = true;
        if (isInitialCreate) {
          simRef.current.pendingInitialCreate = true;
        }
        return;
      }
      simRef.current.isSavingLock = true;
      commitUiState((prev) => ({ ...prev, isSaving: true }));

      try {
        if (isInitialCreate) {
          await repoRef.current.createCharacter(currentUserId, snapshot);
        } else {
          await repoRef.current.saveProgress(currentUserId, snapshot);
        }
        if (!simRef.current.pendingSaveAfterLock) {
          saveLocalCharacter(snapshot, currentUserId, false);
          simRef.current.hasUnsavedChanges = false;
        }
        commitUiState((prev) => ({
          ...prev,
          isSaving: false,
          lastSavedText: 'Đã lưu Cloud',
        }));
        if (notifyOnSuccess) {
          showBanner('Đã lưu tiến trình nhân vật lên đám mây!');
        }
      } catch {
        commitUiState((prev) => ({
          ...prev,
          isSaving: false,
          lastSavedText: 'Chờ đồng bộ...',
        }));
      } finally {
        simRef.current.isSavingLock = false;
        if (simRef.current.pendingSaveAfterLock) {
          const queuedInitial = simRef.current.pendingInitialCreate;
          simRef.current.pendingSaveAfterLock = false;
          simRef.current.pendingInitialCreate = false;
          void performSave(queuedInitial, false);
        }
      }
    },
    [commitUiState, currentUserId, isOfflineMode, showBanner]
  );

  const markDirtyAndSave = useCallback(
    (immediate = false) => {
      const hud = uiStateRef.current;
      if (!hud.hasSelectedClass) return;
      simRef.current.hasUnsavedChanges = true;
      const snapshot: GameUiState = {
        ...hud,
        currentMap: worldRef.current.currentMap,
        player: worldRef.current.player,
      };
      saveLocalCharacter(snapshot, isOfflineMode ? null : currentUserId, !isOfflineMode);
      simRef.current.lastLocalSyncAtMs = Date.now();
      if (immediate) {
        void performSave(false, false);
      }
    },
    [currentUserId, isOfflineMode, performSave]
  );

  const applyLoadedCharacter = useCallback(
    (
      loaded: NonNullable<ReturnType<typeof loadLocalCharacter>>,
      email: string | null,
      savedStatusText: string,
      hasUnsaved: boolean
    ) => {
      const sound = soundRef.current!;
      const sim = simRef.current;
      const baseSkills = skillsForClass(loaded.player.cultivatorClass);
      const savedById = new Map(loaded.skillProgress.map((s) => [s.id, s]));
      const restoredSkills = baseSkills.map((base) => {
        const saved = savedById.get(base.id);
        return saved
          ? {
              ...base,
              isLocked: saved.locked,
              level: saved.level,
              damagePercent: saved.damagePercent,
              masteryPercent: saved.masteryPercent,
              unlockHint: saved.unlockHint.trim() ? saved.unlockHint : base.unlockHint,
            }
          : base;
      });

      sim.monsters = createInitialMonsters();
      sim.projectiles = [];
      sim.enemyProjectiles = [];
      sim.slashes = [];
      sim.skillBursts = [];
      sim.particles = [];
      sim.floatingTexts = [];
      sim.skillCooldownsMs = [0, 0, 0, 0];

      const mapWidth = GAME_MAP_INFO[loaded.currentMap].worldWidth;
      const camX = Math.min(
        Math.max(0, mapWidth - sim.viewportWidthPx),
        Math.max(0, loaded.player.x - sim.viewportWidthPx * 0.42)
      );

      sound.sfxEnabled = loaded.soundEnabled;
      sound.bgmEnabled = loaded.musicEnabled;
      if (loaded.musicEnabled) sound.startBgm();

      sim.bannerClearAtMs = Date.now() + 4500;
      sim.hasUnsavedChanges = hasUnsaved;
      sim.lastLocalSyncAtMs = Date.now();
      worldRef.current = {
        currentMap: loaded.currentMap,
        player: loaded.player,
        cameraX: camX,
        animTimeSec: 0,
        questActionable: isQuestActionableTurnIn(loaded.quest.stage),
        monsters: sim.monsters,
        projectiles: [],
        enemyProjectiles: [],
        slashEffects: [],
        skillBursts: [],
        particles: [],
        floatingTexts: [],
        shieldActive: loaded.player.shieldBuffMs > 0,
      };
      commitUiState((prev) => ({
        ...prev,
        hasSelectedClass: true,
        selectedDraftClass: loaded.player.cultivatorClass,
        selectedDraftGender: loaded.player.gender,
        draftCharacterName: loaded.player.name,
        currentMap: loaded.currentMap,
        player: loaded.player,
        quest: loaded.quest,
        lockedSkills: restoredSkills,
        skill1CooldownMs: 0,
        skillCooldownsMs: [0, 0, 0, 0],
        soundEnabled: loaded.soundEnabled,
        musicEnabled: loaded.musicEnabled,
        isLoadingSave: false,
        saveLoadError: null,
        lastSavedText: savedStatusText,
        accountEmail: email,
        bannerMessage: `Chào mừng ${loaded.player.name} (${CULTIVATOR_CLASS_INFO[loaded.player.cultivatorClass].displayName}) trở lại!`,
      }));
    },
    [commitUiState]
  );

  const loadSaved = useCallback(async () => {
    if (isOfflineMode || !currentUserId) {
      const local = loadLocalCharacter(null);
      if (!local) {
        commitUiState((prev) => ({
          ...prev,
          isLoadingSave: false,
          saveLoadError: null,
          hasSelectedClass: false,
          accountEmail: null,
        }));
        return;
      }
      applyLoadedCharacter(local, null, 'Dữ liệu cục bộ', false);
      return;
    }

    if (!repoRef.current) {
      repoRef.current = new GameSaveRepository();
    }

    commitUiState((prev) => ({
      ...prev,
      isLoadingSave: true,
      saveLoadError: null,
      accountEmail,
    }));

    const localMirror = loadLocalCharacter(currentUserId);

    try {
      const cloud = await repoRef.current.loadCharacter(currentUserId);

      if (!cloud) {
        if (localMirror && localMirror.pendingCloudSync) {
          applyLoadedCharacter(localMirror, accountEmail, 'Đang đồng bộ lên Cloud...', true);
          void performSave(true, false);
          return;
        }
        commitUiState((prev) => ({
          ...prev,
          isLoadingSave: false,
          saveLoadError: null,
          hasSelectedClass: false,
          accountEmail,
        }));
        return;
      }

      if (
        localMirror &&
        localMirror.pendingCloudSync &&
        localMirror.updatedAtMs >= cloud.updatedAtMs
      ) {
        applyLoadedCharacter(localMirror, accountEmail, 'Đang đồng bộ lên Cloud...', true);
        void performSave(false, false);
        return;
      }

      serializeLoadedToLocal(cloud, currentUserId, false);
      applyLoadedCharacter(cloud, accountEmail, 'Đã đồng bộ dữ liệu', false);
    } catch (err) {
      if (localMirror) {
        applyLoadedCharacter(
          localMirror,
          accountEmail,
          'Bản lưu cục bộ (chờ đồng bộ)',
          true
        );
        return;
      }
      commitUiState((prev) => ({
        ...prev,
        isLoadingSave: false,
        saveLoadError: err instanceof Error ? err.message : 'Không thể tải dữ liệu lưu trữ.',
      }));
    }
  }, [accountEmail, applyLoadedCharacter, commitUiState, currentUserId, isOfflineMode, performSave]);

  useEffect(() => {
    void loadSaved();
  }, [loadSaved]);

  const flushSaveBeforeExit = useCallback(async () => {
    const hud = uiStateRef.current;
    if (!hud.hasSelectedClass) return;
    const snapshot: GameUiState = {
      ...hud,
      currentMap: worldRef.current.currentMap,
      player: worldRef.current.player,
    };
    saveLocalCharacter(snapshot, isOfflineMode ? null : currentUserId, !isOfflineMode);
    simRef.current.lastLocalSyncAtMs = Date.now();
    await performSave(false, false);
  }, [currentUserId, isOfflineMode, performSave]);

  // Visibility, pagehide & unload save
  useEffect(() => {
    const syncSnapshotNow = (attemptCloudSync: boolean) => {
      const hud = uiStateRef.current;
      if (!hud.hasSelectedClass) return;
      const snapshot: GameUiState = {
        ...hud,
        currentMap: worldRef.current.currentMap,
        player: worldRef.current.player,
      };
      saveLocalCharacter(snapshot, isOfflineMode ? null : currentUserId, !isOfflineMode);
      simRef.current.lastLocalSyncAtMs = Date.now();
      if (attemptCloudSync) {
        void performSave(false, false);
      }
    };

    const handleVisibility = () => {
      if (document.hidden) {
        soundRef.current?.onPause();
        syncSnapshotNow(simRef.current.hasUnsavedChanges);
      } else {
        soundRef.current?.onResume();
      }
    };
    const handleUnload = () => {
      syncSnapshotNow(simRef.current.hasUnsavedChanges);
    };
    document.addEventListener('visibilitychange', handleVisibility);
    window.addEventListener('pagehide', handleUnload);
    window.addEventListener('beforeunload', handleUnload);
    return () => {
      syncSnapshotNow(simRef.current.hasUnsavedChanges);
      document.removeEventListener('visibilitychange', handleVisibility);
      window.removeEventListener('pagehide', handleUnload);
      window.removeEventListener('beforeunload', handleUnload);
      soundRef.current?.release();
    };
  }, [currentUserId, isOfflineMode, performSave]);

  const advanceQuestOnKill = useCallback(
    (quest: QuestState, monsterType: MonsterType): QuestState => {
      if (quest.stage === QuestStage.KILL_BOARS_1 && monsterType === MonsterType.LON_RUNG) {
        const killed = Math.min(quest.boarsRequired, quest.boarsKilled + 1);
        if (killed >= quest.boarsRequired) {
          showBanner('Đã đủ 3 Lợn Rừng! Quay lại gặp Sư Phụ nhận thưởng.');
          return { ...quest, boarsKilled: killed, stage: QuestStage.TURN_IN_1 };
        }
        return { ...quest, boarsKilled: killed };
      }
      if (quest.stage === QuestStage.KILL_HOUNDS_2 && monsterType === MonsterType.QUY_CAU) {
        const killed = Math.min(quest.houndsRequired, quest.houndsKilled + 1);
        if (killed >= quest.houndsRequired) {
          showBanner('Đã đủ 5 Quỷ Cẩu! Quay về Tiên Gia báo cáo Sư Phụ.');
          return { ...quest, houndsKilled: killed, stage: QuestStage.TURN_IN_2 };
        }
        return { ...quest, houndsKilled: killed };
      }
      if (quest.stage === QuestStage.KILL_BOSS_3 && monsterType === MonsterType.MA_TON) {
        const killed = Math.min(quest.bossRequired, quest.bossKilled + 1);
        if (killed >= quest.bossRequired) {
          showBanner('Đã hạ gục Boss Ma Tôn! Về Tiên Gia báo tin vui cho Sư Phụ.');
          return { ...quest, bossKilled: killed, stage: QuestStage.TURN_IN_3 };
        }
        return { ...quest, bossKilled: killed };
      }
      return quest;
    },
    [showBanner]
  );

  const applyPlayerHitInRadius = useCallback(
    (args: {
      monsters: MonsterEntity[];
      currentMap: GameMapId;
      hitCenterX: number;
      hitRadius: number;
      damage: number;
      isCrit: boolean;
      player: PlayerState;
      quest: QuestState;
      dir: number;
      maxTargets?: number;
    }) => {
      const {
        monsters,
        currentMap,
        hitCenterX,
        hitRadius,
        damage,
        isCrit,
        dir,
        maxTargets = 3,
      } = args;
      let updatedPlayer = args.player;
      let updatedQuest = args.quest;
      let hitsCount = 0;
      const sim = simRef.current;
      const sound = soundRef.current!;

      const updatedMonsters = monsters.map((m) => {
        const info = MONSTER_TYPE_INFO[m.type];
        const effectiveRadius = info.isBoss ? hitRadius + 24 : hitRadius;
        if (hitsCount >= maxTargets || m.mapId !== currentMap || m.isDead) {
          return m;
        }
        if (Math.abs(m.x - hitCenterX) <= effectiveRadius) {
          hitsCount++;
          const remainingHp = Math.max(0, m.hp - damage);
          const oldDerived = getPlayerDerivedStats(updatedPlayer);
          const smKvGain = Math.max(
            1,
            Math.round((damage * (100 + oldDerived.bonusSmKvPercent)) / 100)
          );
          updatedPlayer = {
            ...updatedPlayer,
            sucManh: updatedPlayer.sucManh + smKvGain,
            khiVan: updatedPlayer.khiVan + smKvGain,
          };
          const newDerived = getPlayerDerivedStats(updatedPlayer);
          if (newDerived.realmName !== oldDerived.realmName) {
            showBanner(`Đột phá cảnh giới: ${newDerived.realmName}!`);
          } else if (!oldDerived.hasAura && newDerived.hasAura) {
            showBanner('Chúc mừng đạt 1.500.000 Sức Mạnh! Khai mở Hào Quang Tu Tiên!');
          }

          sim.floatingTexts.push({
            id: sim.nextEffectId++,
            x: m.x,
            y: info.isBoss ? 136 : 98,
            text: isCrit ? `CHÍ MẠNG -${damage}!` : `-${damage}`,
            type: isCrit ? FloatingTextType.CRIT_DMG : FloatingTextType.NORMAL_DMG,
            ageMs: 0,
            maxAgeMs: 950,
          });
          sim.floatingTexts.push({
            id: sim.nextEffectId++,
            x: updatedPlayer.x,
            y: updatedPlayer.y + 128,
            text: `+${smKvGain} SM · +${smKvGain} KV`,
            type: FloatingTextType.SUC_MANH,
            ageMs: 0,
            maxAgeMs: 950,
          });
          spawnQiBurst(m.x, 48, isCrit ? 12 : 6, isCrit ? '#fbbf24' : '#fde047');
          sound.play(isCrit ? SoundEffect.HIT_CRIT : SoundEffect.HIT_NORMAL);

          if (remainingHp === 0) {
            sound.play(SoundEffect.REWARD);
            const drop = rollMonsterDrop(m.type);
            updatedPlayer = grantExpAndItem(
              updatedPlayer,
              info.expReward,
              info.linhThachReward,
              drop
            );
            sim.floatingTexts.push({
              id: sim.nextEffectId++,
              x: m.x,
              y: info.isBoss ? 168 : 132,
              text: `+${info.expReward} Tu Vi · +${info.linhThachReward} Linh Thạch`,
              type: FloatingTextType.REWARD,
              ageMs: 0,
              maxAgeMs: 950,
            });
            if (drop) {
              sim.floatingTexts.push({
                id: sim.nextEffectId++,
                x: m.x,
                y: info.isBoss ? 196 : 160,
                text: `Nhặt: ${drop.name}`,
                type: FloatingTextType.NOTICE,
                ageMs: 0,
                maxAgeMs: 950,
              });
            }
            updatedQuest = advanceQuestOnKill(updatedQuest, m.type);
            sim.hasUnsavedChanges = true;
            return {
              ...m,
              hp: 0,
              isDead: true,
              respawnTimerMs: info.isBoss ? 7500 : 4500,
              hitFlashMs: 0,
              knockbackVx: 0,
            };
          }

          return {
            ...m,
            hp: remainingHp,
            hitFlashMs: 160,
            knockbackVx: info.isBoss ? dir * 90 : dir * 210,
          };
        }
        return m;
      });

      return {
        monsters: updatedMonsters,
        player: updatedPlayer,
        quest: updatedQuest,
        didHitAny: hitsCount > 0,
      };
    },
    [advanceQuestOnKill, showBanner, spawnQiBurst]
  );

  // Actions
  const updateViewportWidth = useCallback((widthPx: number) => {
    if (widthPx > 100) {
      simRef.current.viewportWidthPx = widthPx;
    }
  }, []);

  const setDraftClass = useCallback(
    (c: CultivatorClass) => {
      if (uiStateRef.current.hasSelectedClass) return;
      soundRef.current?.play(SoundEffect.UI_CLICK);
      commitUiState((prev) => ({ ...prev, selectedDraftClass: c }));
    },
    [commitUiState]
  );

  const setDraftGender = useCallback(
    (g: CharacterGender) => {
      if (uiStateRef.current.hasSelectedClass) return;
      soundRef.current?.play(SoundEffect.UI_CLICK);
      commitUiState((prev) => ({ ...prev, selectedDraftGender: g }));
    },
    [commitUiState]
  );

  const setDraftName = useCallback(
    (name: string) => {
      if (uiStateRef.current.hasSelectedClass) return;
      commitUiState((prev) => ({ ...prev, draftCharacterName: name.slice(0, 18) }));
    },
    [commitUiState]
  );

  const confirmClassAndStart = useCallback(
    (chosenClass: CultivatorClass) => {
      if (uiStateRef.current.hasSelectedClass) {
        showBanner('Môn phái đã được cố định, không thể đổi lại!');
        return;
      }
      const sound = soundRef.current!;
      sound.play(SoundEffect.REWARD);
      if (uiStateRef.current.musicEnabled) {
        sound.startBgm();
      }
      const draftName = uiStateRef.current.draftCharacterName.trim();
      const chosenName =
        draftName ||
        (chosenClass === CultivatorClass.KIEM_TU ? 'Lam Ngọc Kiếm Tôn' : 'Lam Ngọc Ma Tôn');

      const starterWeapon: GameItem =
        chosenClass === CultivatorClass.KIEM_TU
          ? {
              id: 'starter_sword',
              name: 'Thanh Vân Mộc Kiếm',
              description: 'Thanh kiếm nhập môn của đệ tử Kiếm Tu.',
              slot: EquipSlot.VU_KHI,
              isConsumable: false,
              healHp: 0,
              healKi: 0,
              bonusHp: 0,
              bonusKi: 0,
              bonusAtk: 0,
              bonusCrit: 0,
              bonusDef: 0,
              bonusSmKvPercent: 0,
              quantity: 1,
            }
          : {
              id: 'starter_orb',
              name: 'Hắc Ngọc Ma Châu',
              description: 'Pháp bảo sơ cấp dẫn tụ ma linh khí để xuất chưởng.',
              slot: EquipSlot.VU_KHI,
              isConsumable: false,
              healHp: 0,
              healKi: 0,
              bonusHp: 0,
              bonusKi: 0,
              bonusAtk: 0,
              bonusCrit: 0,
              bonusDef: 0,
              bonusSmKvPercent: 0,
              quantity: 1,
            };

      const starterRobe: GameItem = {
        id: 'starter_robe',
        name: 'Lam Ngọc Đạo Bào',
        description: 'Y phục tu luyện cơ bản, bảo hộ kinh mạch.',
        slot: EquipSlot.AO_GIAP,
        isConsumable: false,
        healHp: 0,
        healKi: 0,
        bonusHp: 0,
        bonusKi: 0,
        bonusAtk: 0,
        bonusCrit: 0,
        bonusDef: 0,
        bonusSmKvPercent: 0,
        quantity: 1,
      };

      const starterPotion: GameItem = {
        id: 'potion_small',
        name: 'Hồi Huyết Đan',
        description: 'Khôi phục ngay 150 Máu và 100 Linh Khí.',
        slot: null,
        isConsumable: true,
        healHp: 150,
        healKi: 100,
        bonusHp: 0,
        bonusKi: 0,
        bonusAtk: 0,
        bonusCrit: 0,
        bonusDef: 0,
        bonusSmKvPercent: 0,
        quantity: 3,
      };

      const initialPlayer: PlayerState = {
        ...createDefaultPlayer(),
        name: chosenName,
        cultivatorClass: chosenClass,
        gender: uiStateRef.current.selectedDraftGender,
        x: 380,
        y: 0,
        equippedItems: {
          [EquipSlot.VU_KHI]: starterWeapon,
          [EquipSlot.AO_GIAP]: starterRobe,
        },
        bagItems: [starterPotion],
      };

      const sim = simRef.current;
      sim.monsters = createInitialMonsters();
      sim.projectiles = [];
      sim.enemyProjectiles = [];
      sim.slashes = [];
      sim.skillBursts = [];
      sim.particles = [];
      sim.floatingTexts = [];
      sim.skillCooldownsMs = [0, 0, 0, 0];

      const initialQuest = createDefaultQuest();
      const initialSkills = skillsForClass(chosenClass);

      worldRef.current = {
        currentMap: GameMapId.TIEN_GIA,
        player: initialPlayer,
        cameraX: 0,
        animTimeSec: 0,
        questActionable: isQuestActionableTurnIn(initialQuest.stage),
        monsters: sim.monsters,
        projectiles: [],
        enemyProjectiles: [],
        slashEffects: [],
        skillBursts: [],
        particles: [],
        floatingTexts: [],
        shieldActive: false,
      };

      sim.bannerClearAtMs = Date.now() + 4500;
      const nextUiState: GameUiState = {
        ...uiStateRef.current,
        hasSelectedClass: true,
        selectedDraftClass: chosenClass,
        draftCharacterName: chosenName,
        currentMap: GameMapId.TIEN_GIA,
        player: initialPlayer,
        quest: initialQuest,
        lockedSkills: initialSkills,
        skill1CooldownMs: 0,
        skill1MaxCooldownMs: WORLD_CONSTANTS.SKILL_1_COOLDOWN_MS,
        skillCooldownsMs: [0, 0, 0, 0],
        skillMaxCooldownsMs: [...DEFAULT_SKILL_MAX_COOLDOWNS],
        lastSavedText: currentUserId && !isOfflineMode ? 'Đang lưu...' : 'Chế độ cục bộ',
        bannerMessage: `Chào mừng ${chosenName} đến Tiên Gia! Môn phái ${CULTIVATOR_CLASS_INFO[chosenClass].displayName} đã được khóa cố định.`,
      };
      commitUiState(nextUiState);
      saveLocalCharacter(
        nextUiState,
        isOfflineMode ? null : currentUserId,
        !isOfflineMode
      );
      simRef.current.lastLocalSyncAtMs = Date.now();
      void performSave(true, false);
    },
    [commitUiState, currentUserId, isOfflineMode, performSave, showBanner]
  );

  const setMoveLeft = useCallback((held: boolean) => {
    simRef.current.moveLeftHeld = held;
  }, []);

  const setMoveRight = useCallback((held: boolean) => {
    simRef.current.moveRightHeld = held;
  }, []);

  const jump = useCallback(() => {
    const hud = uiStateRef.current;
    if (!hud.hasSelectedClass || hud.showProfileModal || hud.npcDialog) return;
    const p = worldRef.current.player;
    if (p.y <= 2) {
      const theme = getClassThemeColors(p.cultivatorClass, p.gender);
      soundRef.current?.play(SoundEffect.JUMP);
      simRef.current.landAnimTimerMs = 0;
      const boosted: PlayerState = {
        ...p,
        vy: WORLD_CONSTANTS.JUMP_VELOCITY,
        actionState: PlayerActionState.JUMPING,
      };
      spawnQiBurst(p.x, 8, 8, theme.particle);
      worldRef.current.player = boosted;
      commitUiState((prev) => ({ ...prev, player: boosted }));
    }
  }, [commitUiState, spawnQiBurst]);

  const setFlyHeld = useCallback(
    (held: boolean) => {
      const wasHeld = simRef.current.flyHeld;
      simRef.current.flyHeld = held;
      if (held && !wasHeld) {
        const p = worldRef.current.player;
        if (p.y <= 2) {
          jump();
        } else if (simRef.current.flySoundCooldownMs <= 0) {
          soundRef.current?.play(SoundEffect.FLY_WHOOSH);
          simRef.current.flySoundCooldownMs = 420;
        }
      }
    },
    [jump]
  );

  const attack = useCallback(() => {
    const hud = uiStateRef.current;
    const world = worldRef.current;
    if (!hud.hasSelectedClass || hud.showProfileModal || hud.npcDialog) return;
    const player = world.player;
    if (player.attackCooldownMs > 0) return;

    const isKiemTu = player.cultivatorClass === CultivatorClass.KIEM_TU;
    const theme = getClassThemeColors(player.cultivatorClass, player.gender);
    const sim = simRef.current;
    sim.attackComboToggle = !sim.attackComboToggle;

    soundRef.current?.play(isKiemTu ? SoundEffect.SWORD_SLASH : SoundEffect.MAGIC_BLAST);
    const kiCost = isKiemTu ? 2 : 6;
    const hasEnoughKi = player.currentKi >= kiCost;
    const actualKi = hasEnoughKi ? player.currentKi - kiCost : player.currentKi;

    const derived = getPlayerDerivedStats(player);
    const isCrit = Math.floor(Math.random() * 100) < derived.totalCritPercent;
    const finalDamage = Math.max(1, isCrit ? derived.totalAtk * 2 : derived.totalAtk);
    const dir = player.facingRight ? 1 : -1;

    sim.slashes.push({
      id: sim.nextEffectId++,
      x: player.x + dir * 56,
      y: player.y + 54,
      facingRight: player.facingRight,
      isSword: isKiemTu,
      isBossDemon: false,
      isGreenSkill: false,
      accentColor: theme.primary,
      ageMs: 0,
      maxAgeMs: 260,
    });

    const attackPose = isKiemTu
      ? sim.attackComboToggle
        ? PlayerActionState.ATTACK_SLASH
        : PlayerActionState.ATTACK_BLAST
      : sim.attackComboToggle
        ? PlayerActionState.ATTACK_BLAST
        : PlayerActionState.ATTACK_SLASH;

    let updatedPlayer: PlayerState = {
      ...player,
      currentKi: actualKi,
      vx: player.vx + dir * (isKiemTu ? 150 : -45),
      actionState: attackPose,
      attackAnimTimerMs: 270,
      attackCooldownMs: isKiemTu ? 290 : 350,
    };
    let quest = hud.quest;

    if (isKiemTu) {
      const hitRes = applyPlayerHitInRadius({
        monsters: sim.monsters,
        currentMap: world.currentMap,
        hitCenterX: player.x + dir * 84,
        hitRadius: 128,
        damage: finalDamage,
        isCrit,
        player: updatedPlayer,
        quest,
        dir,
      });
      sim.monsters = hitRes.monsters;
      updatedPlayer = hitRes.player;
      quest = hitRes.quest;

      if (hasEnoughKi) {
        sim.projectiles.push({
          id: sim.nextEffectId++,
          x: player.x + dir * 68,
          y: player.y + 54,
          vx: dir * 840,
          isSwordWave: true,
          isSkill1GreenWave: false,
          accentColor: theme.primary,
          damage: Math.max(1, Math.floor(finalDamage * 0.75)),
          isCrit,
          lifeMs: 360,
        });
      }
      spawnQiBurst(player.x + dir * 60, player.y + 52, 7, theme.particle);
    } else {
      sim.projectiles.push({
        id: sim.nextEffectId++,
        x: player.x + dir * 58,
        y: player.y + 58,
        vx: dir * 900,
        isSwordWave: false,
        isSkill1GreenWave: false,
        accentColor: theme.primary,
        damage: finalDamage,
        isCrit,
        lifeMs: 820,
      });
      spawnQiBurst(player.x + dir * 50, player.y + 58, 8, theme.particle);
    }

    world.player = updatedPlayer;
    world.monsters = sim.monsters;
    commitUiState((prev) => ({
      ...prev,
      player: updatedPlayer,
      quest,
    }));
  }, [applyPlayerHitInRadius, commitUiState, spawnQiBurst]);

  const onLockedSkillClicked = useCallback(
    (skill: SkillSlotInfo) => {
      soundRef.current?.play(SoundEffect.UI_CLICK);
      showBanner(`Ô kỹ năng "${skill.name}" chưa mở · ${skill.unlockHint}`);
    },
    [showBanner]
  );

  const useSkill1 = useCallback(() => {
    const hud = uiStateRef.current;
    const world = worldRef.current;
    if (!hud.hasSelectedClass || hud.showProfileModal || hud.npcDialog) return;
    const sim = simRef.current;

    if (sim.skillCooldownsMs[0] > 0) {
      const secLeft = Math.max(1, Math.ceil(sim.skillCooldownsMs[0] / 1000));
      showBanner(`Skill 1 đang hồi chiêu (${secLeft}s)!`);
      return;
    }
    const player = world.player;
    if (player.currentKi < WORLD_CONSTANTS.SKILL_1_KI_COST) {
      showBanner(`Không đủ Linh Khí (cần ${WORLD_CONSTANTS.SKILL_1_KI_COST} KI)!`);
      return;
    }

    const skill1 = hud.lockedSkills[0];
    const derived = getPlayerDerivedStats(player);
    const mult = (skill1?.damagePercent ?? 140) / 100;
    const isCrit = Math.floor(Math.random() * 100) < derived.totalCritPercent;
    const base140 = Math.max(1, Math.round(derived.totalAtk * mult));
    const finalDamage = Math.max(1, isCrit ? base140 * 2 : base140);
    const dir = player.facingRight ? 1 : -1;

    soundRef.current?.play(SoundEffect.SKILL_GREEN);
    sim.skillCooldownsMs[0] = WORLD_CONSTANTS.SKILL_1_COOLDOWN_MS;

    sim.slashes.push({
      id: sim.nextEffectId++,
      x: player.x + dir * 64,
      y: player.y + 56,
      facingRight: player.facingRight,
      isSword: true,
      isBossDemon: false,
      isGreenSkill: true,
      ageMs: 0,
      maxAgeMs: 340,
    });
    sim.projectiles.push({
      id: sim.nextEffectId++,
      x: player.x + dir * 68,
      y: player.y + 56,
      vx: dir * 880,
      isSwordWave: true,
      isSkill1GreenWave: true,
      damage: finalDamage,
      isCrit,
      lifeMs: 950,
    });
    spawnQiBurst(player.x + dir * 54, player.y + 56, 12, '#4ade80');

    const updatedPlayer: PlayerState = {
      ...player,
      currentKi: Math.max(0, player.currentKi - WORLD_CONSTANTS.SKILL_1_KI_COST),
      vx: player.vx + dir * 180,
      actionState: PlayerActionState.ATTACK_SLASH,
      attackAnimTimerMs: 340,
      attackCooldownMs: 300,
    };
    const updatedSkills = hud.lockedSkills.map((sk, i) =>
      i === 0 ? { ...sk, masteryPercent: Math.min(100, sk.masteryPercent + 10) } : sk
    );

    world.player = updatedPlayer;
    commitUiState((prev) => ({
      ...prev,
      player: updatedPlayer,
      lockedSkills: updatedSkills,
      skill1CooldownMs: sim.skillCooldownsMs[0],
      skillCooldownsMs: [...sim.skillCooldownsMs],
    }));
  }, [commitUiState, showBanner, spawnQiBurst]);

  const useSkillSlot = useCallback(
    (slotIndex: number) => {
      if (slotIndex === 0) {
        useSkill1();
        return;
      }
      const hud = uiStateRef.current;
      const world = worldRef.current;
      if (!hud.hasSelectedClass || hud.showProfileModal || hud.npcDialog) return;

      const skill = hud.lockedSkills[slotIndex];
      if (!skill) return;
      if (skill.isLocked) {
        onLockedSkillClicked(skill);
        return;
      }
      const sim = simRef.current;
      const cdMs = sim.skillCooldownsMs[slotIndex] ?? 0;
      if (cdMs > 0) {
        const secLeft = Math.max(1, Math.ceil(cdMs / 1000));
        showBanner(`${skill.name} đang hồi chiêu (${secLeft}s)!`);
        return;
      }
      let player = world.player;
      if (player.currentKi < skill.kiCost) {
        showBanner(`Không đủ Linh Khí (cần ${skill.kiCost} KI)!`);
        return;
      }

      const maxCd = skill.cooldownSeconds * 1000;
      sim.skillCooldownsMs[slotIndex] = maxCd;
      let quest = hud.quest;
      const dir = player.facingRight ? 1 : -1;
      const derived = getPlayerDerivedStats(player);

      if (skill.isShieldBuff) {
        soundRef.current?.play(SoundEffect.UPGRADE);
        const healAmt = 80 + skill.level * 25;
        player = {
          ...player,
          currentKi: Math.max(0, player.currentKi - skill.kiCost),
          currentHp: Math.min(derived.maxHp, player.currentHp + healAmt),
          shieldBuffMs: 8000 + skill.level * 1000,
          actionState: PlayerActionState.MEDITATE,
          attackAnimTimerMs: 360,
        };
        spawnQiBurst(player.x, player.y + 48, 16, '#34d399');
        sim.floatingTexts.push({
          id: sim.nextEffectId++,
          x: player.x,
          y: player.y + 115,
          text: `${skill.name}: +20 Giáp · +${healAmt} Máu`,
          type: FloatingTextType.HEAL,
          ageMs: 0,
          maxAgeMs: 950,
        });
      } else {
        const isUlt = slotIndex === 3;
        soundRef.current?.play(isUlt ? SoundEffect.SKILL_ULTIMATE : SoundEffect.SKILL_GREEN);
        const isCrit = Math.floor(Math.random() * 100) < derived.totalCritPercent;
        const mult = skill.damagePercent / 100;
        const baseDmg = Math.max(1, Math.round(derived.totalAtk * mult));
        const finalDmg = isCrit ? baseDmg * 2 : baseDmg;

        const theme = getClassThemeColors(player.cultivatorClass, player.gender);
        sim.slashes.push({
          id: sim.nextEffectId++,
          x: player.x + dir * 70,
          y: player.y + 56,
          facingRight: player.facingRight,
          isSword: true,
          isBossDemon: player.cultivatorClass === CultivatorClass.MA_TU,
          isGreenSkill: player.cultivatorClass === CultivatorClass.KIEM_TU,
          accentColor: theme.primary,
          ageMs: 0,
          maxAgeMs: isUlt ? 420 : 320,
        });

        const hitRes = applyPlayerHitInRadius({
          monsters: sim.monsters,
          currentMap: world.currentMap,
          hitCenterX: isUlt ? player.x + dir * 40 : player.x + dir * 100,
          hitRadius: isUlt ? 280 : 175,
          damage: finalDmg,
          isCrit,
          player: {
            ...player,
            currentKi: Math.max(0, player.currentKi - skill.kiCost),
            actionState: PlayerActionState.ATTACK_SLASH,
            attackAnimTimerMs: 380,
            attackCooldownMs: 300,
          },
          quest,
          dir,
          maxTargets: isUlt ? 6 : 3,
        });
        sim.monsters = hitRes.monsters;
        player = hitRes.player;
        quest = hitRes.quest;

        if (isUlt) {
          sim.skillBursts.push({
            id: sim.nextEffectId++,
            x: player.x + dir * 90,
            y: player.y + 54,
            ageMs: 0,
            maxAgeMs: 420,
          });
        } else {
          sim.projectiles.push({
            id: sim.nextEffectId++,
            x: player.x + dir * 68,
            y: player.y + 58,
            vx: dir * 920,
            isSwordWave: player.cultivatorClass === CultivatorClass.KIEM_TU,
            isSkill1GreenWave: false,
            accentColor: theme.primary,
            damage: Math.max(1, Math.round(finalDmg * 0.6)),
            isCrit,
            lifeMs: 760,
          });
        }
        spawnQiBurst(
          player.x + dir * 64,
          player.y + 56,
          isUlt ? 22 : 14,
          theme.particle
        );
      }

      const updatedSkills = hud.lockedSkills.map((sk, i) =>
        i === slotIndex ? { ...sk, masteryPercent: Math.min(100, sk.masteryPercent + 12) } : sk
      );
      world.player = player;
      world.monsters = sim.monsters;
      world.shieldActive = player.shieldBuffMs > 0;
      commitUiState((prev) => ({
        ...prev,
        player,
        quest,
        lockedSkills: updatedSkills,
        skillCooldownsMs: [...sim.skillCooldownsMs],
      }));
    },
    [applyPlayerHitInRadius, commitUiState, onLockedSkillClicked, showBanner, spawnQiBurst, useSkill1]
  );

  const learnOrUpgradeSkill = useCallback(
    (skillId: string) => {
      const hud = uiStateRef.current;
      const idx = hud.lockedSkills.findIndex((s) => s.id === skillId);
      if (idx < 0) return;
      const skill = hud.lockedSkills[idx];
      const player = worldRef.current.player;

      if (skill.level >= skill.maxLevel) {
        showBanner(`${skill.name} đã đạt cấp tối đa (${skill.maxLevel})!`);
        return;
      }
      if (skill.isLocked && player.sucManh < skill.requiredSucManh) {
        showBanner(`Cần ${skill.requiredSucManh} Sức Mạnh để lĩnh ngộ ${skill.name}!`);
        return;
      }
      const cost = skill.isLocked ? skill.learnCostKhiVan : skill.learnCostKhiVan + skill.level * 100;
      if (player.khiVan < cost) {
        showBanner(
          `Không đủ Khí Vận! Cần ${cost} Khí Vận để ${skill.isLocked ? 'học' : 'nâng cấp'} ${skill.name}.`
        );
        return;
      }

      soundRef.current?.play(SoundEffect.UPGRADE);
      const nextLevel = skill.isLocked ? 1 : skill.level + 1;
      const nextDmg = skill.isShieldBuff ? 0 : skill.damagePercent + (skill.isLocked ? 0 : 15);
      const updatedSkill: SkillSlotInfo = {
        ...skill,
        isLocked: false,
        level: nextLevel,
        damagePercent: nextDmg,
        masteryPercent: 0,
        unlockHint: skill.isShieldBuff
          ? `Cấp ${nextLevel} · +20 Giáp & hồi ${80 + nextLevel * 25} Máu · Hồi ${skill.cooldownSeconds}s`
          : `Cấp ${nextLevel} · ${nextDmg}% Sức Đánh · Hồi ${skill.cooldownSeconds}s`,
      };
      const updatedSkills = hud.lockedSkills.map((sk, i) => (i === idx ? updatedSkill : sk));
      const updatedPlayer: PlayerState = { ...player, khiVan: player.khiVan - cost };

      worldRef.current.player = updatedPlayer;
      commitUiState((prev) => ({
        ...prev,
        player: updatedPlayer,
        lockedSkills: updatedSkills,
      }));
      showBanner(
        skill.isLocked
          ? `Đã lĩnh ngộ tuyệt học ${skill.name}!`
          : `Đã nâng ${skill.name} lên Cấp ${nextLevel}!`
      );
      markDirtyAndSave(true);
    },
    [commitUiState, markDirtyAndSave, showBanner]
  );

  const toggleQuestMinimized = useCallback(() => {
    soundRef.current?.play(SoundEffect.UI_CLICK);
    commitUiState((prev) => ({
      ...prev,
      quest: { ...prev.quest, isMinimized: !prev.quest.isMinimized },
    }));
    markDirtyAndSave(false);
  }, [commitUiState, markDirtyAndSave]);

  const openProfile = useCallback(
    (initialTab = 0) => {
      soundRef.current?.play(SoundEffect.UI_CLICK);
      simRef.current.moveLeftHeld = false;
      simRef.current.moveRightHeld = false;
      simRef.current.flyHeld = false;
      const p = worldRef.current.player;
      commitUiState((prev) => ({
        ...prev,
        showProfileModal: true,
        profileInitialTab: Math.min(4, Math.max(0, initialTab)),
        player: p,
      }));
    },
    [commitUiState]
  );

  const closeProfile = useCallback(() => {
    soundRef.current?.play(SoundEffect.UI_CLICK);
    commitUiState((prev) => ({ ...prev, showProfileModal: false }));
  }, [commitUiState]);

  const upgradeStat = useCallback(
    (statType: StatUpgradeType, times = 1) => {
      const count = Math.max(1, times);
      const p = worldRef.current.player;
      const meta = STAT_UPGRADE_LIST.find((s) => s.id === statType);
      if (!meta) return;

      const totalCost = meta.costPerStep * count;
      if (p.khiVan < totalCost) {
        showBanner(`Không đủ Điểm Khí Vận! Cần ${totalCost} Khí Vận để nâng ${meta.label}.`);
        return;
      }
      if (statType === StatUpgradeType.CRIT && p.baseCritPercent >= 100) {
        showBanner('Chí Mạng cơ bản đã đạt tối đa 100%!');
        return;
      }

      const derived = getPlayerDerivedStats(p);
      let updatedPlayer: PlayerState = p;
      let actualAdded = meta.stepAmount * count;

      switch (statType) {
        case StatUpgradeType.HP: {
          const gain = meta.stepAmount * count;
          updatedPlayer = {
            ...p,
            khiVan: p.khiVan - totalCost,
            baseMaxHp: p.baseMaxHp + gain,
            currentHp: Math.min(derived.maxHp + gain, p.currentHp + gain),
            hpUpgrades: p.hpUpgrades + count,
          };
          break;
        }
        case StatUpgradeType.KI: {
          const gain = meta.stepAmount * count;
          updatedPlayer = {
            ...p,
            khiVan: p.khiVan - totalCost,
            baseMaxKi: p.baseMaxKi + gain,
            currentKi: Math.min(derived.maxKi + gain, p.currentKi + gain),
            kiUpgrades: p.kiUpgrades + count,
          };
          break;
        }
        case StatUpgradeType.ATK:
          updatedPlayer = {
            ...p,
            khiVan: p.khiVan - totalCost,
            baseAtk: p.baseAtk + meta.stepAmount * count,
            atkUpgrades: p.atkUpgrades + count,
          };
          break;
        case StatUpgradeType.DEF:
          updatedPlayer = {
            ...p,
            khiVan: p.khiVan - totalCost,
            baseDef: p.baseDef + meta.stepAmount * count,
            defUpgrades: p.defUpgrades + count,
          };
          break;
        case StatUpgradeType.CRIT: {
          const actualSteps = Math.min(count, 100 - p.baseCritPercent);
          const actualCost = meta.costPerStep * actualSteps;
          actualAdded = actualSteps;
          updatedPlayer = {
            ...p,
            khiVan: p.khiVan - actualCost,
            baseCritPercent: Math.min(100, p.baseCritPercent + actualSteps),
            critUpgrades: p.critUpgrades + actualSteps,
          };
          break;
        }
      }

      soundRef.current?.play(SoundEffect.UPGRADE);
      worldRef.current.player = updatedPlayer;
      commitUiState((prev) => ({ ...prev, player: updatedPlayer }));
      showBanner(`Đã nâng ${meta.label} (+${actualAdded})!`);
      markDirtyAndSave(true);
    },
    [commitUiState, markDirtyAndSave, showBanner]
  );

  const switchMap = useCallback(
    (targetMap: GameMapId) => {
      soundRef.current?.play(SoundEffect.JUMP);
      const sim = simRef.current;
      sim.moveLeftHeld = false;
      sim.moveRightHeld = false;
      sim.flyHeld = false;
      const currentMap = worldRef.current.currentMap;
      let spawnX = 380;
      if (targetMap === GameMapId.TIEN_GIA) {
        spawnX =
          currentMap === GameMapId.NUI_PHONG_CHAU
            ? WORLD_CONSTANTS.PORTAL_RIGHT_TIEN_GIA_X - 130
            : 380;
      } else if (targetMap === GameMapId.NUI_PHONG_CHAU) {
        spawnX =
          currentMap === GameMapId.QUY_VUC
            ? WORLD_CONSTANTS.PORTAL_RIGHT_PHONG_CHAU_X - 130
            : WORLD_CONSTANTS.PORTAL_LEFT_PHONG_CHAU_X + 130;
      } else if (targetMap === GameMapId.QUY_VUC) {
        spawnX = WORLD_CONSTANTS.PORTAL_LEFT_QUY_VUC_X + 140;
      }

      const movedPlayer: PlayerState = {
        ...worldRef.current.player,
        x: spawnX,
        y: 0,
        vx: 0,
        vy: 0,
        actionState: PlayerActionState.IDLE,
      };
      sim.projectiles = [];
      sim.enemyProjectiles = [];
      sim.slashes = [];
      sim.particles = [];
      const mapW = GAME_MAP_INFO[targetMap].worldWidth;
      const camX = Math.min(
        Math.max(0, mapW - sim.viewportWidthPx),
        Math.max(0, spawnX - sim.viewportWidthPx * 0.42)
      );

      worldRef.current = {
        ...worldRef.current,
        currentMap: targetMap,
        player: movedPlayer,
        cameraX: camX,
        projectiles: [],
        enemyProjectiles: [],
        slashEffects: [],
        particles: [],
      };
      commitUiState((prev) => ({
        ...prev,
        currentMap: targetMap,
        player: movedPlayer,
        npcDialog: null,
      }));
      showBanner(`Đã dịch chuyển đến ${GAME_MAP_INFO[targetMap].mapName}`);
      markDirtyAndSave(true);
    },
    [commitUiState, markDirtyAndSave, showBanner]
  );

  const healAtShrine = useCallback(() => {
    const p = worldRef.current.player;
    const derived = getPlayerDerivedStats(p);
    const healedPlayer: PlayerState = {
      ...p,
      currentHp: derived.maxHp,
      currentKi: derived.maxKi,
      actionState: PlayerActionState.MEDITATE,
      attackAnimTimerMs: 450,
    };
    const sim = simRef.current;
    sim.floatingTexts.push({
      id: sim.nextEffectId++,
      x: p.x,
      y: p.y + 115,
      text: 'Hồi phục toàn phần!',
      type: FloatingTextType.HEAL,
      ageMs: 0,
      maxAgeMs: 950,
    });
    spawnQiBurst(p.x, p.y + 40, 12, '#34d399');
    worldRef.current.player = healedPlayer;
    commitUiState((prev) => ({ ...prev, player: healedPlayer }));
    showBanner('Tiên Tuyền linh khí đã hồi đầy Máu và Linh Khí!');
  }, [commitUiState, showBanner, spawnQiBurst]);

  const openNpcDialog = useCallback(() => {
    simRef.current.moveLeftHeld = false;
    simRef.current.moveRightHeld = false;
    simRef.current.flyHeld = false;
    commitUiState((prev) => {
      const quest = prev.quest;
      const derived = getPlayerDerivedStats(prev.player);
      let message = '';
      let primaryActionLabel = '';
      switch (quest.stage) {
        case QuestStage.NOT_ACCEPTED_1:
          message =
            'Đồ nhi mới nhập môn! Ngoài bìa rừng phía Đông có bầy Lợn Rừng (25 máu) đang quấy phá linh điền. Hãy đi tiêu diệt 3 con rồi quay lại báo cho ta.';
          primaryActionLabel = 'Nhận Nhiệm Vụ (3 Lợn Rừng)';
          break;
        case QuestStage.KILL_BOARS_1:
          message = `Con đã hạ được ${quest.boarsKilled}/${quest.boarsRequired} con Lợn Rừng rồi. Hãy đi sang phía phải của Tiên Gia để tiêu diệt nốt nhé!`;
          primaryActionLabel = 'Đã Hiểu';
          break;
        case QuestStage.TURN_IN_1:
          message =
            'Khá lắm! Hãy nhận Thanh Ngọc Bội (+15% SM/KV) và tiến vào Cổng Dịch Chuyển sang Núi Phong Châu tiêu diệt 5 con Quỷ Cẩu (200 máu)!';
          primaryActionLabel = 'Nhận Thưởng & Nhận Nhiệm Vụ 2';
          break;
        case QuestStage.KILL_HOUNDS_2:
          message = `Quỷ Cẩu tại Núi Phong Châu có 200 máu và khá hung dữ (${quest.houndsKilled}/${quest.houndsRequired}). Đừng quên dùng Điểm Khí Vận nâng chỉ số!`;
          primaryActionLabel = 'Tiếp Tục Lên Đường';
          break;
        case QuestStage.TURN_IN_2:
          message =
            'Xuất sắc! Nhưng hiểm họa lớn hơn đang trỗi dậy tại Quỷ Vực phía Đông Núi Phong Châu: Boss Ma Tôn (1000 Máu, 50 Sức Đánh, 100% Chí Mạng). Hãy nhận Đạp Vân Hài và đi chinh phục Quỷ Vực!';
          primaryActionLabel = 'Nhận Thưởng & Khiêu Chiến Ma Tôn';
          break;
        case QuestStage.KILL_BOSS_3:
          message =
            'Boss Ma Tôn tại Quỷ Vực có cả chiêu Chém Cận Chiến và Chưởng Pháp tầm xa với 100% chí mạng! Hãy nhảy hoặc bay để né chưởng lực và tiêu diệt hắn.';
          primaryActionLabel = 'Đi Quỷ Vực Ngay';
          break;
        case QuestStage.TURN_IN_3:
          message =
            'Không hổ danh đệ tử chân truyền! Con đã đánh bại Boss Ma Tôn, chấn hưng Tiên Môn. Ta ban thưởng 2.000 Điểm Khí Vận để con tiếp tục đột phá!';
          primaryActionLabel = 'Nhận Đại Thưởng';
          break;
        case QuestStage.COMPLETED_ALL:
          message = `Tu tiên không ngừng nghỉ! Con đạt cảnh giới ${derived.realmName}. Hãy tích lũy 1.500.000 Sức Mạnh để khai mở Hào Quang Vô Thượng!`;
          primaryActionLabel = 'Đa Tạ Sư Phụ';
          break;
      }

      return {
        ...prev,
        npcDialog: {
          npcName: 'Thanh Vân Trưởng Lão',
          npcTitle: 'Sư Phụ Tiên Gia',
          message,
          primaryActionLabel,
          canHeal: true,
        },
      };
    });
  }, [commitUiState]);

  const confirmNpcDialogAction = useCallback(() => {
    commitUiState((prev) => {
      const quest = prev.quest;
      const derived = getPlayerDerivedStats(worldRef.current.player);
      let player: PlayerState = {
        ...worldRef.current.player,
        currentHp: derived.maxHp,
        currentKi: derived.maxKi,
      };
      let nextQuest = quest;
      let banner: string | null = null;

      if (quest.stage === QuestStage.NOT_ACCEPTED_1) {
        nextQuest = { ...quest, stage: QuestStage.KILL_BOARS_1, boarsKilled: 0 };
        banner = 'Đã nhận nhiệm vụ: Đánh 3 con Lợn Rừng (25 máu) ở phía phải!';
      } else if (quest.stage === QuestStage.TURN_IN_1) {
        const rewardRing: GameItem = {
          id: 'reward_jade_pendant',
          name: 'Thanh Ngọc Bội',
          description: 'Tăng 5 ATK, +2% Chí Mạng và +15% Sức Mạnh & Khí Vận.',
          slot: EquipSlot.NGOC_BOI,
          isConsumable: false,
          healHp: 0,
          healKi: 0,
          bonusHp: 50,
          bonusKi: 50,
          bonusAtk: 5,
          bonusCrit: 2,
          bonusDef: 0,
          bonusSmKvPercent: 15,
          quantity: 1,
        };
        player = grantExpAndItem(player, 80, 50, rewardRing);
        nextQuest = { ...quest, stage: QuestStage.KILL_HOUNDS_2, houndsKilled: 0 };
        banner = 'Nhận Thanh Ngọc Bội (+15% SM/KV)! Nhiệm vụ mới: Đánh 5 Quỷ Cẩu!';
      } else if (quest.stage === QuestStage.TURN_IN_2) {
        const rewardBoots: GameItem = {
          id: 'reward_cloud_boots',
          name: 'Đạp Vân Hài',
          description: 'Tăng 80 Máu, 6 Giáp, 3% Chí Mạng và +20% Sức Mạnh & Khí Vận.',
          slot: EquipSlot.GIAY,
          isConsumable: false,
          healHp: 0,
          healKi: 0,
          bonusHp: 80,
          bonusKi: 0,
          bonusAtk: 0,
          bonusCrit: 3,
          bonusDef: 6,
          bonusSmKvPercent: 20,
          quantity: 1,
        };
        player = grantExpAndItem(player, 180, 150, rewardBoots);
        nextQuest = { ...quest, stage: QuestStage.KILL_BOSS_3, bossKilled: 0 };
        banner = 'Nhận Đạp Vân Hài (+20% SM/KV)! Tiến vào Quỷ Vực hạ Boss Ma Tôn!';
      } else if (quest.stage === QuestStage.TURN_IN_3) {
        player = grantExpAndItem(player, 400, 500, null);
        player = { ...player, khiVan: player.khiVan + 2000 };
        nextQuest = { ...quest, stage: QuestStage.COMPLETED_ALL };
        banner = 'Hoàn thành Quỷ Vực! Nhận +2.000 Điểm Khí Vận!';
      }

      if (banner) {
        simRef.current.bannerClearAtMs = Date.now() + 4500;
      }

      worldRef.current.player = player;
      worldRef.current.questActionable = isQuestActionableTurnIn(nextQuest.stage);

      return {
        ...prev,
        player,
        quest: nextQuest,
        npcDialog: null,
        bannerMessage: banner ?? prev.bannerMessage,
      };
    });
    markDirtyAndSave(true);
  }, [commitUiState, markDirtyAndSave]);

  const dismissNpcDialog = useCallback(() => {
    commitUiState((prev) => ({ ...prev, npcDialog: null }));
  }, [commitUiState]);

  const interactNearest = useCallback(() => {
    const hud = uiStateRef.current;
    if (hud.nearPortal && hud.portalDestination) {
      switchMap(hud.portalDestination);
      return;
    }
    if (hud.nearNpc && hud.currentMap === GameMapId.TIEN_GIA) {
      openNpcDialog();
      return;
    }
    if (hud.nearShrine && hud.currentMap === GameMapId.TIEN_GIA) {
      healAtShrine();
    }
  }, [healAtShrine, openNpcDialog, switchMap]);

  const equipItem = useCallback(
    (item: GameItem) => {
      if (!item.slot) return;
      const p = worldRef.current.player;
      const newBag = [...p.bagItems];
      const idx = newBag.findIndex((x) => x.id === item.id);
      if (idx < 0) return;

      const bagItem = newBag[idx];
      if (bagItem.quantity > 1) {
        newBag[idx] = { ...bagItem, quantity: bagItem.quantity - 1 };
      } else {
        newBag.splice(idx, 1);
      }

      const previousEquipped = p.equippedItems[item.slot];
      if (previousEquipped && !newBag.some((x) => x.id === previousEquipped.id)) {
        newBag.push({ ...previousEquipped, quantity: 1 });
      }
      const newEquipped = { ...p.equippedItems, [item.slot]: { ...bagItem, quantity: 1 } };
      const temp: PlayerState = { ...p, equippedItems: newEquipped, bagItems: newBag };
      const derived = getPlayerDerivedStats(temp);
      const updatedPlayer: PlayerState = {
        ...temp,
        currentHp: Math.min(temp.currentHp, derived.maxHp),
        currentKi: Math.min(temp.currentKi, derived.maxKi),
      };
      soundRef.current?.play(SoundEffect.EQUIP);
      worldRef.current.player = updatedPlayer;
      commitUiState((prev) => ({ ...prev, player: updatedPlayer }));
      showBanner(`Đã trang bị ${bagItem.name}`);
      markDirtyAndSave(true);
    },
    [commitUiState, markDirtyAndSave, showBanner]
  );

  const unequipSlot = useCallback(
    (slot: EquipSlot) => {
      const p = worldRef.current.player;
      const existing = p.equippedItems[slot];
      if (!existing) return;
      const newEquipped = { ...p.equippedItems };
      delete newEquipped[slot];
      const newBag = [...p.bagItems];
      if (!newBag.some((x) => x.id === existing.id)) {
        newBag.push({ ...existing, quantity: 1 });
      }
      const temp: PlayerState = { ...p, equippedItems: newEquipped, bagItems: newBag };
      const derived = getPlayerDerivedStats(temp);
      const updatedPlayer: PlayerState = {
        ...temp,
        currentHp: Math.min(temp.currentHp, derived.maxHp),
        currentKi: Math.min(temp.currentKi, derived.maxKi),
      };
      soundRef.current?.play(SoundEffect.EQUIP);
      worldRef.current.player = updatedPlayer;
      commitUiState((prev) => ({ ...prev, player: updatedPlayer }));
      showBanner(`Đã tháo ${existing.name} vào Hành Trang`);
      markDirtyAndSave(true);
    },
    [commitUiState, markDirtyAndSave, showBanner]
  );

  const discardBagItem = useCallback(
    (item: GameItem) => {
      const p = worldRef.current.player;
      const newBag = [...p.bagItems];
      const idx = newBag.findIndex((x) => x.id === item.id);
      if (idx < 0) return;
      if (newBag[idx].quantity > 1) {
        newBag[idx] = { ...newBag[idx], quantity: newBag[idx].quantity - 1 };
      } else {
        newBag.splice(idx, 1);
      }
      const updatedPlayer: PlayerState = { ...p, bagItems: newBag };
      soundRef.current?.play(SoundEffect.UI_CLICK);
      worldRef.current.player = updatedPlayer;
      commitUiState((prev) => ({ ...prev, player: updatedPlayer }));
      showBanner(`Đã bỏ ${item.name} khỏi Hành Trang`);
      markDirtyAndSave(true);
    },
    [commitUiState, markDirtyAndSave, showBanner]
  );

  const useConsumable = useCallback(
    (item: GameItem) => {
      if (!item.isConsumable) return;
      const p = worldRef.current.player;
      const newBag = [...p.bagItems];
      const idx = newBag.findIndex((x) => x.id === item.id);
      if (idx < 0) return;
      if (newBag[idx].quantity > 1) {
        newBag[idx] = { ...newBag[idx], quantity: newBag[idx].quantity - 1 };
      } else {
        newBag.splice(idx, 1);
      }
      const derived = getPlayerDerivedStats(p);
      const newHp = Math.min(derived.maxHp, p.currentHp + item.healHp);
      const newKi = Math.min(derived.maxKi, p.currentKi + item.healKi);
      const updatedPlayer: PlayerState = { ...p, currentHp: newHp, currentKi: newKi, bagItems: newBag };

      soundRef.current?.play(SoundEffect.REWARD);
      const sim = simRef.current;
      sim.floatingTexts.push({
        id: sim.nextEffectId++,
        x: p.x,
        y: p.y + 100,
        text: `+${item.healHp} Máu`,
        type: FloatingTextType.HEAL,
        ageMs: 0,
        maxAgeMs: 950,
      });
      worldRef.current.player = updatedPlayer;
      commitUiState((prev) => ({ ...prev, player: updatedPlayer }));
      markDirtyAndSave(true);
    },
    [commitUiState, markDirtyAndSave]
  );

  const useQuickPotion = useCallback(() => {
    const potion = worldRef.current.player.bagItems.find((i) => i.isConsumable);
    if (potion) {
      useConsumable(potion);
    } else {
      showBanner('Hết Hồi Huyết Đan! Có thể hồi phục tại Tiên Tuyền ở Tiên Gia.');
    }
  }, [showBanner, useConsumable]);

  const toggleSound = useCallback(() => {
    const sound = soundRef.current!;
    const next = !uiStateRef.current.soundEnabled;
    sound.sfxEnabled = next;
    commitUiState((prev) => ({ ...prev, soundEnabled: next }));
    if (next) sound.play(SoundEffect.UI_CLICK);
    markDirtyAndSave(true);
  }, [commitUiState, markDirtyAndSave]);

  const toggleMusic = useCallback(() => {
    const sound = soundRef.current!;
    const next = !uiStateRef.current.musicEnabled;
    sound.bgmEnabled = next;
    sound.play(SoundEffect.UI_CLICK);
    commitUiState((prev) => ({ ...prev, musicEnabled: next }));
    markDirtyAndSave(true);
  }, [commitUiState, markDirtyAndSave]);

  const saveNow = useCallback(() => {
    if (!uiStateRef.current.hasSelectedClass) return;
    simRef.current.hasUnsavedChanges = true;
    void performSave(false, true);
  }, [performSave]);

  // 60FPS Simulation Step
  const stepFrame = useCallback(
    (dtSecRaw: number) => {
      const hud = uiStateRef.current;
      if (!hud.hasSelectedClass) return;
      const dtSec = Math.min(0.045, Math.max(0.001, dtSecRaw));
      const dtMs = Math.max(1, Math.round(dtSec * 1000));
      const now = Date.now();
      const sim = simRef.current;

      if (hud.showProfileModal || hud.npcDialog) {
        if (hud.bannerMessage && now > sim.bannerClearAtMs) {
          commitUiState((prev) => ({ ...prev, bannerMessage: null }));
        }
        return;
      }

      const world = worldRef.current;
      let player = world.player;
      let quest = hud.quest;
      let currentMap = world.currentMap;
      const mapWidth = GAME_MAP_INFO[currentMap].worldWidth;
      const derived = getPlayerDerivedStats(player);

      // 1. Movement & Physics
      const moveInput =
        sim.moveLeftHeld && !sim.moveRightHeld
          ? -1
          : sim.moveRightHeld && !sim.moveLeftHeld
            ? 1
            : 0;
      const isAirborne = player.y > 2 || sim.flyHeld;
      const targetVx =
        moveInput *
        (isAirborne ? WORLD_CONSTANTS.FLY_MOVE_SPEED : WORLD_CONSTANTS.GROUND_MOVE_SPEED);
      const accelFactor = 1 - Math.exp(-14 * dtSec);
      const rawVx = player.vx + (targetVx - player.vx) * accelFactor;
      const cleanedVx = Math.abs(rawVx) < 4 && moveInput === 0 ? 0 : rawVx;

      const newX = Math.min(mapWidth - 70, Math.max(70, player.x + cleanedVx * dtSec));
      const newFacing =
        moveInput > 0 ? true : moveInput < 0 ? false : player.facingRight;

      let newVy = player.vy;
      let curKi = player.currentKi;
      let curHp = player.currentHp;
      const prevY = player.y;
      const theme = getClassThemeColors(player.cultivatorClass, player.gender);

      sim.flySoundCooldownMs = Math.max(0, sim.flySoundCooldownMs - dtMs);

      if (sim.flyHeld && player.y > 1) {
        const targetFlyVy =
          player.y < WORLD_CONSTANTS.MAX_FLY_HEIGHT ? WORLD_CONSTANTS.FLY_ASCEND_SPEED : 0;
        newVy += (targetFlyVy - newVy) * (1 - Math.exp(-10 * dtSec));
        if (sim.flySoundCooldownMs <= 0) {
          soundRef.current?.play(SoundEffect.FLY_WHOOSH);
          sim.flySoundCooldownMs = 420;
        }
        sim.flyParticleAccumulatorSec += dtSec;
        if (sim.flyParticleAccumulatorSec >= 0.05) {
          sim.flyParticleAccumulatorSec = 0;
          sim.particles.push({
            id: sim.nextEffectId++,
            x: newX - (newFacing ? 14 : -14),
            y: player.y + 8,
            vx: -cleanedVx * 0.25 + (Math.random() * 40 - 20),
            vy: -60 - Math.random() * 40,
            radius: 5.5,
            color: theme.particle,
            ageMs: 0,
            maxAgeMs: 320,
          });
        }
      } else {
        newVy -= WORLD_CONSTANTS.GRAVITY * dtSec;
      }

      let newY = Math.min(WORLD_CONSTANTS.MAX_FLY_HEIGHT + 24, player.y + newVy * dtSec);
      if (newY <= 0) {
        newY = 0;
        newVy = 0;
      }

      const landedNow = prevY > 14 && newY <= 0;
      if (landedNow) {
        soundRef.current?.play(SoundEffect.LAND);
        sim.landAnimTimerMs = 135;
        spawnQiBurst(newX, 4, 7, theme.secondary);
      } else {
        sim.landAnimTimerMs = Math.max(0, sim.landAnimTimerMs - dtMs);
      }

      const nextAttackAnimTimer = Math.max(0, player.attackAnimTimerMs - dtMs);
      const nextAttackCooldown = Math.max(0, player.attackCooldownMs - dtMs);
      const nextHitFlash = Math.max(0, player.hitFlashMs - dtMs);
      const nextShieldBuff = Math.max(0, player.shieldBuffMs - dtMs);

      let skillSecChanged = false;
      for (let i = 0; i < sim.skillCooldownsMs.length; i++) {
        const prevSec = Math.ceil(sim.skillCooldownsMs[i] / 1000);
        sim.skillCooldownsMs[i] = Math.max(0, sim.skillCooldownsMs[i] - dtMs);
        const newSec = Math.ceil(sim.skillCooldownsMs[i] / 1000);
        if (prevSec !== newSec) skillSecChanged = true;
      }

      let walkFrame = player.walkFrameIndex;
      if (Math.abs(cleanedVx) > 25 && newY <= 2) {
        const ratio = Math.min(
          1.45,
          Math.max(0.7, Math.abs(cleanedVx) / WORLD_CONSTANTS.GROUND_MOVE_SPEED)
        );
        sim.walkAnimAccumulatorSec += dtSec * ratio;
        if (sim.walkAnimAccumulatorSec >= 0.095) {
          sim.walkAnimAccumulatorSec = 0;
          walkFrame = (walkFrame + 1) % 4;
        }
      } else {
        sim.walkAnimAccumulatorSec = 0;
        walkFrame = 0;
      }

      let nextActionState = PlayerActionState.IDLE;
      if (nextAttackAnimTimer > 0) {
        nextActionState = player.actionState;
      } else if (sim.landAnimTimerMs > 0 && newY <= 2) {
        nextActionState = PlayerActionState.LANDING;
      } else if (newY > 4 && (sim.flyHeld || Math.abs(cleanedVx) > 85)) {
        nextActionState = PlayerActionState.FLYING;
      } else if (newY > 10 && newVy < -75) {
        nextActionState = PlayerActionState.FALLING;
      } else if (newY > 2) {
        nextActionState = PlayerActionState.JUMPING;
      } else if (Math.abs(cleanedVx) > 25) {
        nextActionState = PlayerActionState.WALKING;
      }

      const maxCam = Math.max(0, mapWidth - sim.viewportWidthPx);
      const targetCam = Math.min(maxCam, Math.max(0, newX - sim.viewportWidthPx * 0.42));
      const newCamX = world.cameraX + (targetCam - world.cameraX) * (1 - Math.exp(-9 * dtSec));

      let hudStatsChanged = skillSecChanged;
      sim.regenAccumulatorMs += dtMs;
      if (sim.regenAccumulatorMs >= 450) {
        sim.regenAccumulatorMs = 0;
        const nearShrineNow =
          currentMap === GameMapId.TIEN_GIA && Math.abs(newX - WORLD_CONSTANTS.SHRINE_X) < 130;
        const hpGain = nearShrineNow ? 25 : 2;
        const kiGain = nearShrineNow ? 35 : 6;
        const nextHp = Math.min(derived.maxHp, curHp + hpGain);
        const nextKi = Math.min(derived.maxKi, curKi + kiGain);
        if (nextHp !== curHp || nextKi !== curKi) {
          curHp = nextHp;
          curKi = nextKi;
          hudStatsChanged = true;
        }
      }

      player = {
        ...player,
        x: newX,
        y: newY,
        vx: cleanedVx,
        vy: newVy,
        facingRight: newFacing,
        actionState: nextActionState,
        walkFrameIndex: walkFrame,
        attackAnimTimerMs: nextAttackAnimTimer,
        attackCooldownMs: nextAttackCooldown,
        hitFlashMs: nextHitFlash,
        shieldBuffMs: nextShieldBuff,
        currentHp: curHp,
        currentKi: curKi,
      };

      // 2. Step Floating Texts, Slashes, Bursts, Particles
      sim.floatingTexts = sim.floatingTexts
        .map((ft) => ({ ...ft, ageMs: ft.ageMs + dtMs }))
        .filter((ft) => ft.ageMs < ft.maxAgeMs);
      sim.slashes = sim.slashes
        .map((sl) => ({ ...sl, ageMs: sl.ageMs + dtMs }))
        .filter((sl) => sl.ageMs < sl.maxAgeMs);
      sim.skillBursts = sim.skillBursts
        .map((sb) => ({ ...sb, ageMs: sb.ageMs + dtMs }))
        .filter((sb) => sb.ageMs < sb.maxAgeMs);
      sim.particles = sim.particles
        .map((pt) => ({
          ...pt,
          x: pt.x + pt.vx * dtSec,
          y: Math.max(0, pt.y + pt.vy * dtSec),
          ageMs: pt.ageMs + dtMs,
        }))
        .filter((pt) => pt.ageMs < pt.maxAgeMs);

      // 3a. Step Player Projectiles
      const nextProjectiles: ProjectileEffect[] = [];
      for (const proj of sim.projectiles) {
        const moved: ProjectileEffect = {
          ...proj,
          x: proj.x + proj.vx * dtSec,
          lifeMs: proj.lifeMs - dtMs,
        };
        if (moved.lifeMs <= 0 || moved.x < 0 || moved.x > mapWidth) continue;

        const dir = moved.vx >= 0 ? 1 : -1;
        const hitRes = applyPlayerHitInRadius({
          monsters: sim.monsters,
          currentMap,
          hitCenterX: moved.x,
          hitRadius: moved.isSkill1GreenWave ? 92 : 68,
          damage: moved.damage,
          isCrit: moved.isCrit,
          player,
          quest,
          dir,
          maxTargets: moved.isSkill1GreenWave ? 3 : 1,
        });
        sim.monsters = hitRes.monsters;
        if (hitRes.didHitAny) {
          player = hitRes.player;
          quest = hitRes.quest;
          hudStatsChanged = true;
          if (moved.isSkill1GreenWave) {
            sim.skillBursts.push({
              id: sim.nextEffectId++,
              x: moved.x,
              y: moved.y,
              ageMs: 0,
              maxAgeMs: 360,
            });
            spawnQiBurst(moved.x, moved.y, 16, '#4ade80');
          } else {
            spawnQiBurst(
              moved.x,
              moved.y,
              10,
              moved.accentColor ?? (moved.isSwordWave ? '#38bdf8' : '#a855f7')
            );
          }
        } else {
          nextProjectiles.push(moved);
        }
      }
      sim.projectiles = nextProjectiles;

      // 3b. Step Enemy Projectiles
      const nextEnemyProjectiles: EnemyProjectile[] = [];
      for (const ep of sim.enemyProjectiles) {
        const moved: EnemyProjectile = {
          ...ep,
          x: ep.x + ep.vx * dtSec,
          lifeMs: ep.lifeMs - dtMs,
        };
        if (moved.lifeMs <= 0 || moved.x < 0 || moved.x > mapWidth) continue;
        if (Math.abs(moved.x - player.x) <= 44 && Math.abs(moved.y - (player.y + 52)) <= 54) {
          const curDerived = getPlayerDerivedStats(player);
          const dmgTaken = Math.max(1, moved.damage - curDerived.totalDef);
          player = {
            ...player,
            currentHp: Math.max(0, player.currentHp - dmgTaken),
            hitFlashMs: 220,
          };
          hudStatsChanged = true;
          sim.floatingTexts.push({
            id: sim.nextEffectId++,
            x: player.x,
            y: player.y + 114,
            text: `CHÍ MẠNG -${dmgTaken}!`,
            type: FloatingTextType.PLAYER_DMG,
            ageMs: 0,
            maxAgeMs: 950,
          });
          spawnQiBurst(moved.x, moved.y, 12, '#c026d3');
        } else {
          nextEnemyProjectiles.push(moved);
        }
      }
      sim.enemyProjectiles = nextEnemyProjectiles;

      // 4. Step Monsters & Boss Ma Tôn AI
      sim.monsters = sim.monsters.map((m) => {
        const phase = m.animPhase + dtSec * 4.5;
        if (m.mapId !== currentMap) {
          if (m.isDead) {
            const rem = Math.max(0, m.respawnTimerMs - dtMs);
            if (rem === 0) {
              return {
                ...m,
                isDead: false,
                hp: m.maxHp,
                x: m.homeX,
                respawnTimerMs: 0,
                knockbackVx: 0,
                animPhase: phase,
              };
            }
            return { ...m, respawnTimerMs: rem, animPhase: phase };
          }
          return m;
        }

        if (m.isDead) {
          const rem = Math.max(0, m.respawnTimerMs - dtMs);
          if (rem === 0) {
            return {
              ...m,
              isDead: false,
              hp: m.maxHp,
              x: m.homeX,
              respawnTimerMs: 0,
              hitFlashMs: 0,
              knockbackVx: 0,
              actionState: MonsterActionState.IDLE,
              attackAnimTimerMs: 0,
              animPhase: phase,
            };
          }
          return { ...m, respawnTimerMs: rem, animPhase: phase };
        }

        const info = MONSTER_TYPE_INFO[m.type];
        if (m.type === MonsterType.MA_TON) {
          const kbDecay = Math.exp(-14 * dtSec);
          const nextKb = Math.abs(m.knockbackVx) > 5 ? m.knockbackVx * kbDecay : 0;
          const kbMovedX = Math.min(mapWidth - 140, Math.max(220, m.x + nextKb * dtSec));
          const distToPlayer = player.x - kbMovedX;
          const absDist = Math.abs(distToPlayer);
          const dir = distToPlayer >= 0 ? 1 : -1;
          const flash = Math.max(0, m.hitFlashMs - dtMs);
          const cd = Math.max(0, m.attackCooldownMs - dtMs);
          const skillCd = Math.max(0, m.skillCooldownMs - dtMs);
          const animTimer = Math.max(0, m.attackAnimTimerMs - dtMs);

          const critRoll = Math.floor(Math.random() * 100) < info.critPercent;
          const bossRawDamage = critRoll ? info.atk * 2 : info.atk;

          if (absDist <= 118 && player.y < 95 && cd === 0) {
            const curDerived = getPlayerDerivedStats(player);
            const dmgTaken = Math.max(1, bossRawDamage - curDerived.totalDef);
            player = {
              ...player,
              currentHp: Math.max(0, player.currentHp - dmgTaken),
              hitFlashMs: 220,
            };
            hudStatsChanged = true;
            sim.slashes.push({
              id: sim.nextEffectId++,
              x: kbMovedX + dir * 68,
              y: 58,
              facingRight: dir > 0,
              isSword: true,
              isBossDemon: true,
              isGreenSkill: false,
              ageMs: 0,
              maxAgeMs: 300,
            });
            sim.floatingTexts.push({
              id: sim.nextEffectId++,
              x: player.x,
              y: player.y + 114,
              text: critRoll ? `CHÍ MẠNG -${dmgTaken}!` : `-${dmgTaken}`,
              type: FloatingTextType.PLAYER_DMG,
              ageMs: 0,
              maxAgeMs: 950,
            });
            spawnQiBurst(player.x, player.y + 52, 10, '#a855f7');
            return {
              ...m,
              x: kbMovedX,
              knockbackVx: nextKb,
              facingRight: dir > 0,
              hitFlashMs: flash,
              attackCooldownMs: 1350,
              skillCooldownMs: skillCd,
              actionState: MonsterActionState.SLASH,
              attackAnimTimerMs: 360,
              animPhase: phase,
            };
          }
          if (absDist >= 125 && absDist <= 660 && skillCd === 0) {
            sim.enemyProjectiles.push({
              id: sim.nextEffectId++,
              x: kbMovedX + dir * 64,
              y: 62,
              vx: dir * 560,
              damage: bossRawDamage,
              isCrit: critRoll,
              lifeMs: 1400,
            });
            spawnQiBurst(kbMovedX + dir * 64, 62, 10, '#c084fc');
            return {
              ...m,
              x: kbMovedX,
              knockbackVx: nextKb,
              facingRight: dir > 0,
              hitFlashMs: flash,
              attackCooldownMs: Math.max(950, cd),
              skillCooldownMs: 2600,
              actionState: MonsterActionState.BLAST,
              attackAnimTimerMs: 420,
              animPhase: phase,
            };
          }
          if (animTimer > 0) {
            return {
              ...m,
              x: kbMovedX,
              knockbackVx: nextKb,
              facingRight: dir > 0,
              hitFlashMs: flash,
              attackCooldownMs: cd,
              skillCooldownMs: skillCd,
              attackAnimTimerMs: animTimer,
              animPhase: phase,
            };
          }
          if (absDist < 780) {
            const chaseSpeed = 195;
            const walkFrame = Math.floor(phase * 2.2) % 5;
            return {
              ...m,
              x: Math.min(mapWidth - 140, Math.max(260, kbMovedX + dir * chaseSpeed * dtSec)),
              knockbackVx: nextKb,
              facingRight: dir > 0,
              hitFlashMs: flash,
              attackCooldownMs: cd,
              skillCooldownMs: skillCd,
              actionState: MonsterActionState.WALK,
              attackAnimTimerMs: 0,
              walkFrameIndex: walkFrame,
              animPhase: phase,
            };
          }
          const patrolSpeed = 70;
          let nextDir = m.patrolDir;
          let nextMx = kbMovedX + nextDir * patrolSpeed * dtSec;
          if (nextMx > m.homeX + 180) {
            nextMx = m.homeX + 180;
            nextDir = -1;
          } else if (nextMx < m.homeX - 180) {
            nextMx = m.homeX - 180;
            nextDir = 1;
          }
          return {
            ...m,
            x: nextMx,
            knockbackVx: nextKb,
            patrolDir: nextDir,
            facingRight: nextDir > 0,
            hitFlashMs: flash,
            attackCooldownMs: cd,
            skillCooldownMs: skillCd,
            actionState: MonsterActionState.WALK,
            attackAnimTimerMs: 0,
            walkFrameIndex: Math.floor(phase * 1.6) % 5,
            animPhase: phase,
          };
        }

        // Regular Monsters
        const kbDecay = Math.exp(-12 * dtSec);
        const nextKb = Math.abs(m.knockbackVx) > 5 ? m.knockbackVx * kbDecay : 0;
        const kbMovedX = Math.min(mapWidth - 100, Math.max(100, m.x + nextKb * dtSec));
        const distToPlayer = player.x - kbMovedX;
        const absDist = Math.abs(distToPlayer);
        const flash = Math.max(0, m.hitFlashMs - dtMs);
        const cd = Math.max(0, m.attackCooldownMs - dtMs);
        const animTimer = Math.max(0, m.attackAnimTimerMs - dtMs);
        const aggroRange = m.type === MonsterType.QUY_CAU ? 320 : 220;
        const attackRange = 86;

        if (absDist <= attackRange && player.y < 85) {
          if (cd === 0) {
            const curDerived = getPlayerDerivedStats(player);
            const dmgTaken = Math.max(1, info.atk - curDerived.totalDef);
            player = {
              ...player,
              currentHp: Math.max(0, player.currentHp - dmgTaken),
              hitFlashMs: 180,
            };
            hudStatsChanged = true;
            sim.floatingTexts.push({
              id: sim.nextEffectId++,
              x: player.x,
              y: player.y + 108,
              text: `-${dmgTaken}`,
              type: FloatingTextType.PLAYER_DMG,
              ageMs: 0,
              maxAgeMs: 950,
            });
            const burstColor = m.type === MonsterType.QUY_CAU ? '#38bdf8' : '#4ade80';
            spawnQiBurst(player.x, player.y + 46, 8, burstColor);
            const nextAtkState =
              Math.floor(phase) % 2 === 1 ? MonsterActionState.BLAST : MonsterActionState.SLASH;
            return {
              ...m,
              x: kbMovedX,
              knockbackVx: nextKb,
              facingRight: distToPlayer > 0,
              hitFlashMs: flash,
              attackCooldownMs: m.type === MonsterType.QUY_CAU ? 1250 : 1500,
              actionState: nextAtkState,
              attackAnimTimerMs: 440,
              animPhase: phase,
            };
          }
          if (animTimer > 0) {
            return {
              ...m,
              x: kbMovedX,
              knockbackVx: nextKb,
              facingRight: distToPlayer > 0,
              hitFlashMs: flash,
              attackCooldownMs: cd,
              attackAnimTimerMs: animTimer,
              animPhase: phase,
            };
          }
          return {
            ...m,
            x: kbMovedX,
            knockbackVx: nextKb,
            facingRight: distToPlayer > 0,
            hitFlashMs: flash,
            attackCooldownMs: cd,
            actionState: MonsterActionState.IDLE,
            attackAnimTimerMs: 0,
            animPhase: phase,
          };
        }
        if (animTimer > 0) {
          return {
            ...m,
            x: kbMovedX,
            knockbackVx: nextKb,
            facingRight: distToPlayer > 0,
            hitFlashMs: flash,
            attackCooldownMs: cd,
            attackAnimTimerMs: animTimer,
            animPhase: phase,
          };
        }
        if (absDist < aggroRange && Math.abs(player.x - m.homeX) < 380) {
          const chaseSpeed = m.type === MonsterType.QUY_CAU ? 170 : 115;
          const dir = distToPlayer > 0 ? 1 : -1;
          return {
            ...m,
            x: Math.min(mapWidth - 120, Math.max(120, kbMovedX + dir * chaseSpeed * dtSec)),
            knockbackVx: nextKb,
            facingRight: dir > 0,
            hitFlashMs: flash,
            attackCooldownMs: cd,
            actionState: MonsterActionState.WALK,
            attackAnimTimerMs: 0,
            walkFrameIndex: Math.floor(phase * 2.6) % 5,
            animPhase: phase,
          };
        }
        const patrolSpeed = 58;
        let nextDir = m.patrolDir;
        let nextMx = kbMovedX + nextDir * patrolSpeed * dtSec;
        if (nextMx > m.homeX + 120) {
          nextMx = m.homeX + 120;
          nextDir = -1;
        } else if (nextMx < m.homeX - 120) {
          nextMx = m.homeX - 120;
          nextDir = 1;
        }
        return {
          ...m,
          x: nextMx,
          knockbackVx: nextKb,
          patrolDir: nextDir,
          facingRight: nextDir > 0,
          hitFlashMs: flash,
          attackCooldownMs: cd,
          actionState: MonsterActionState.WALK,
          attackAnimTimerMs: 0,
          walkFrameIndex: Math.floor(phase * 1.4) % 4,
          animPhase: phase,
        };
      });

      // 5. Death Recovery
      let bannerMsg = hud.bannerMessage;
      let bannerExpired = false;
      if (bannerMsg && now > sim.bannerClearAtMs) {
        bannerMsg = null;
        bannerExpired = true;
      }
      if (player.currentHp <= 0) {
        currentMap = GameMapId.TIEN_GIA;
        sim.enemyProjectiles = [];
        const resetDerived = getPlayerDerivedStats(player);
        player = {
          ...player,
          currentHp: resetDerived.maxHp,
          currentKi: resetDerived.maxKi,
          x: 380,
          y: 0,
          vx: 0,
          vy: 0,
          actionState: PlayerActionState.IDLE,
        };
        bannerMsg = 'Trọng thương! Được Tiên Đan hộ mệnh đưa về Tiên Gia hồi phục.';
        sim.bannerClearAtMs = now + 4500;
        hudStatsChanged = true;
      }

      // 6. Push fast 60fps WorldRenderState
      worldRef.current = {
        currentMap,
        player,
        cameraX: newCamX,
        animTimeSec: world.animTimeSec + dtSec,
        questActionable: isQuestActionableTurnIn(quest.stage),
        monsters: sim.monsters,
        projectiles: sim.projectiles,
        enemyProjectiles: sim.enemyProjectiles,
        slashEffects: sim.slashes,
        skillBursts: sim.skillBursts,
        particles: sim.particles,
        floatingTexts: sim.floatingTexts,
        shieldActive: player.shieldBuffMs > 0,
      };

      // 7. Sync slow HUD state only when changed
      const nearNpc =
        currentMap === GameMapId.TIEN_GIA && Math.abs(player.x - WORLD_CONSTANTS.NPC_X) < 125;
      const nearShrine =
        currentMap === GameMapId.TIEN_GIA && Math.abs(player.x - WORLD_CONSTANTS.SHRINE_X) < 125;

      let portalDest: GameMapId | null = null;
      if (
        currentMap === GameMapId.TIEN_GIA &&
        Math.abs(player.x - WORLD_CONSTANTS.PORTAL_RIGHT_TIEN_GIA_X) < 130
      ) {
        portalDest = GameMapId.NUI_PHONG_CHAU;
      } else if (currentMap === GameMapId.NUI_PHONG_CHAU) {
        if (Math.abs(player.x - WORLD_CONSTANTS.PORTAL_LEFT_PHONG_CHAU_X) < 130) {
          portalDest = GameMapId.TIEN_GIA;
        } else if (Math.abs(player.x - WORLD_CONSTANTS.PORTAL_RIGHT_PHONG_CHAU_X) < 130) {
          portalDest = GameMapId.QUY_VUC;
        }
      } else if (
        currentMap === GameMapId.QUY_VUC &&
        Math.abs(player.x - WORLD_CONSTANTS.PORTAL_LEFT_QUY_VUC_X) < 130
      ) {
        portalDest = GameMapId.NUI_PHONG_CHAU;
      }
      const nearPortal = portalDest !== null;

      const nearChanged =
        nearNpc !== hud.nearNpc ||
        nearPortal !== hud.nearPortal ||
        portalDest !== hud.portalDestination ||
        nearShrine !== hud.nearShrine;

      const milestoneChanged =
        quest !== hud.quest ||
        currentMap !== hud.currentMap ||
        player.level !== hud.player.level ||
        player.bagItems.length !== hud.player.bagItems.length;

      if (
        hudStatsChanged ||
        nearChanged ||
        bannerExpired ||
        quest !== hud.quest ||
        currentMap !== hud.currentMap
      ) {
        sim.hasUnsavedChanges = true;
        commitUiState((prev) => ({
          ...prev,
          currentMap,
          player,
          quest,
          skill1CooldownMs: sim.skillCooldownsMs[0],
          skillCooldownsMs: [...sim.skillCooldownsMs],
          bannerMessage: bannerMsg,
          nearNpc,
          nearPortal,
          portalDestination: portalDest,
          nearShrine,
        }));
      }

      if (Math.abs(cleanedVx) > 25) {
        sim.hasUnsavedChanges = true;
      }

      if (sim.hasUnsavedChanges && (milestoneChanged || now - sim.lastLocalSyncAtMs >= 1000)) {
        saveLocalCharacter(
          {
            ...uiStateRef.current,
            currentMap,
            player,
            quest,
          },
          isOfflineMode ? null : currentUserId,
          !isOfflineMode
        );
        sim.lastLocalSyncAtMs = now;
      }

      sim.periodicSaveAccumulatorMs += dtMs;
      if (milestoneChanged || sim.periodicSaveAccumulatorMs >= 2500) {
        sim.periodicSaveAccumulatorMs = 0;
        if (sim.hasUnsavedChanges) {
          void performSave(false, false);
        }
      }
    },
    [
      applyPlayerHitInRadius,
      commitUiState,
      currentUserId,
      isOfflineMode,
      performSave,
      spawnQiBurst,
    ]
  );

  // Desktop keyboard bindings (WASD/Arrows, Space, J/Enter, 1-4, E, H, P)
  useEffect(() => {
    const onKeyDown = (e: KeyboardEvent) => {
      if (!uiStateRef.current.hasSelectedClass) return;
      const tag = (e.target as HTMLElement | null)?.tagName;
      if (tag === 'INPUT' || tag === 'TEXTAREA') return;

      if (e.key === 'Escape') {
        if (uiStateRef.current.showProfileModal) closeProfile();
        else if (uiStateRef.current.npcDialog) dismissNpcDialog();
        return;
      }
      if (uiStateRef.current.showProfileModal || uiStateRef.current.npcDialog) return;

      switch (e.key.toLowerCase()) {
        case 'a':
        case 'arrowleft':
          setMoveLeft(true);
          break;
        case 'd':
        case 'arrowright':
          setMoveRight(true);
          break;
        case 'w':
        case 'arrowup':
        case ' ':
          e.preventDefault();
          setFlyHeld(true);
          break;
        case 'j':
        case 'enter':
          e.preventDefault();
          attack();
          break;
        case '1':
          useSkillSlot(0);
          break;
        case '2':
          useSkillSlot(1);
          break;
        case '3':
          useSkillSlot(2);
          break;
        case '4':
          useSkillSlot(3);
          break;
        case 'e':
          interactNearest();
          break;
        case 'h':
          useQuickPotion();
          break;
        case 'p':
          openProfile(0);
          break;
      }
    };

    const onKeyUp = (e: KeyboardEvent) => {
      switch (e.key.toLowerCase()) {
        case 'a':
        case 'arrowleft':
          setMoveLeft(false);
          break;
        case 'd':
        case 'arrowright':
          setMoveRight(false);
          break;
        case 'w':
        case 'arrowup':
        case ' ':
          setFlyHeld(false);
          break;
      }
    };

    window.addEventListener('keydown', onKeyDown);
    window.addEventListener('keyup', onKeyUp);
    return () => {
      window.removeEventListener('keydown', onKeyDown);
      window.removeEventListener('keyup', onKeyUp);
    };
  }, [
    attack,
    closeProfile,
    dismissNpcDialog,
    interactNearest,
    openProfile,
    setFlyHeld,
    setMoveLeft,
    setMoveRight,
    useQuickPotion,
    useSkillSlot,
  ]);

  return {
    uiState,
    worldRef,
    stepFrame,
    retryLoadSavedCharacter: loadSaved,
    updateViewportWidth,
    setDraftClass,
    setDraftGender,
    setDraftName,
    confirmClassAndStart,
    setMoveLeft,
    setMoveRight,
    setFlyHeld,
    attack,
    useSkill1,
    useSkillSlot,
    onLockedSkillClicked,
    learnOrUpgradeSkill,
    toggleQuestMinimized,
    openProfile,
    closeProfile,
    upgradeStat,
    switchMap,
    interactNearest,
    confirmNpcDialogAction,
    dismissNpcDialog,
    equipItem,
    unequipSlot,
    discardBagItem,
    useConsumable,
    useQuickPotion,
    toggleSound,
    toggleMusic,
    saveNow,
    flushSaveBeforeExit,
  };
}

export enum CultivatorClass {
  KIEM_TU = 'KIEM_TU',
  MA_TU = 'MA_TU',
}

export interface CultivatorClassMeta {
  id: CultivatorClass;
  displayName: string;
  sectSubtitle: string;
  title: string;
  weaponType: string;
  description: string;
}

export const CULTIVATOR_CLASS_INFO: Record<CultivatorClass, CultivatorClassMeta> = {
  [CultivatorClass.KIEM_TU]: {
    id: CultivatorClass.KIEM_TU,
    displayName: 'Kiếm Tu',
    sectSubtitle: 'Chính phái',
    title: 'Thanh Vân Kiếm Tông',
    weaponType: 'Kiếm Pháp',
    description: 'Ngự kiếm xuất chiêu nhanh bén, chém cận chiến kèm phóng Kiếm Khí xuyên phá.',
  },
  [CultivatorClass.MA_TU]: {
    id: CultivatorClass.MA_TU,
    displayName: 'Ma Tu',
    sectSubtitle: 'Tà phái',
    title: 'U Minh Ma Cung',
    weaponType: 'Ma Chưởng',
    description: 'Vận linh khí tung Chưởng Lực tầm xa giống Ngọc Rồng, bạo phát ma hỏa.',
  },
};

export enum CharacterGender {
  NAM = 'NAM',
  NU = 'NU',
}

export const CHARACTER_GENDER_LABELS: Record<CharacterGender, string> = {
  [CharacterGender.NAM]: 'Nam',
  [CharacterGender.NU]: 'Nữ',
};

export enum GameMapId {
  TIEN_GIA = 'TIEN_GIA',
  NUI_PHONG_CHAU = 'NUI_PHONG_CHAU',
  QUY_VUC = 'QUY_VUC',
}

export interface GameMapMeta {
  id: GameMapId;
  mapName: string;
  subtitle: string;
  worldWidth: number;
}

export const GAME_MAP_INFO: Record<GameMapId, GameMapMeta> = {
  [GameMapId.TIEN_GIA]: {
    id: GameMapId.TIEN_GIA,
    mapName: 'Tiên Gia (Nhà)',
    subtitle: 'Cổng Tiên Giới · Nhận Nhiệm Vụ',
    worldWidth: 2200,
  },
  [GameMapId.NUI_PHONG_CHAU]: {
    id: GameMapId.NUI_PHONG_CHAU,
    mapName: 'Núi Phong Châu',
    subtitle: 'Hắc Phong Lĩnh · Quỷ Cẩu Hoành Hành',
    worldWidth: 2400,
  },
  [GameMapId.QUY_VUC]: {
    id: GameMapId.QUY_VUC,
    mapName: 'Quỷ Vực',
    subtitle: 'Vực Sâu Ma Tộc · Boss Ma Tôn',
    worldWidth: 2400,
  },
};

export enum MonsterType {
  LON_RUNG = 'LON_RUNG',
  QUY_CAU = 'QUY_CAU',
  MA_TON = 'MA_TON',
}

export interface MonsterTypeMeta {
  id: MonsterType;
  displayName: string;
  maxHp: number;
  atk: number;
  critPercent: number;
  expReward: number;
  linhThachReward: number;
  isBoss: boolean;
}

export const MONSTER_TYPE_INFO: Record<MonsterType, MonsterTypeMeta> = {
  [MonsterType.LON_RUNG]: {
    id: MonsterType.LON_RUNG,
    displayName: 'Lợn Rừng',
    maxHp: 25,
    atk: 12,
    critPercent: 0,
    expReward: 25,
    linhThachReward: 15,
    isBoss: false,
  },
  [MonsterType.QUY_CAU]: {
    id: MonsterType.QUY_CAU,
    displayName: 'Quỷ Cẩu',
    maxHp: 200,
    atk: 28,
    critPercent: 0,
    expReward: 80,
    linhThachReward: 65,
    isBoss: false,
  },
  [MonsterType.MA_TON]: {
    id: MonsterType.MA_TON,
    displayName: 'Boss Ma Tôn',
    maxHp: 1000,
    atk: 50,
    critPercent: 100,
    expReward: 500,
    linhThachReward: 350,
    isBoss: true,
  },
};

export enum MonsterActionState {
  IDLE = 'IDLE',
  WALK = 'WALK',
  SLASH = 'SLASH',
  BLAST = 'BLAST',
}

export enum EquipSlot {
  VU_KHI = 'VU_KHI',
  AO_GIAP = 'AO_GIAP',
  NGOC_BOI = 'NGOC_BOI',
  GIAY = 'GIAY',
}

export const EQUIP_SLOT_LABELS: Record<EquipSlot, string> = {
  [EquipSlot.VU_KHI]: 'Vũ Khí',
  [EquipSlot.AO_GIAP]: 'Đạo Bào',
  [EquipSlot.NGOC_BOI]: 'Ngọc Bội',
  [EquipSlot.GIAY]: 'Hài Tu Tiên',
};

export enum StatUpgradeType {
  HP = 'HP',
  KI = 'KI',
  ATK = 'ATK',
  DEF = 'DEF',
  CRIT = 'CRIT',
}

export interface StatUpgradeMeta {
  id: StatUpgradeType;
  label: string;
  bonusDesc: string;
  costPerStep: number;
  stepAmount: number;
}

export const STAT_UPGRADE_LIST: StatUpgradeMeta[] = [
  { id: StatUpgradeType.HP, label: 'Máu', bonusDesc: '+20 Máu tối đa', costPerStep: 40, stepAmount: 20 },
  { id: StatUpgradeType.KI, label: 'Linh Khí', bonusDesc: '+20 Linh Khí tối đa', costPerStep: 40, stepAmount: 20 },
  { id: StatUpgradeType.ATK, label: 'Sức Đánh', bonusDesc: '+1 Sức Đánh', costPerStep: 60, stepAmount: 1 },
  { id: StatUpgradeType.DEF, label: 'Giáp', bonusDesc: '+1 Giáp', costPerStep: 50, stepAmount: 1 },
  { id: StatUpgradeType.CRIT, label: 'Chí Mạng', bonusDesc: '+1% Chí Mạng', costPerStep: 120, stepAmount: 1 },
];

export interface GameItem {
  id: string;
  name: string;
  description: string;
  slot: EquipSlot | null;
  isConsumable: boolean;
  healHp: number;
  healKi: number;
  bonusHp: number;
  bonusKi: number;
  bonusAtk: number;
  bonusCrit: number;
  bonusDef: number;
  bonusSmKvPercent: number;
  quantity: number;
}

export interface SkillSlotInfo {
  id: string;
  name: string;
  unlockHint: string;
  isLocked: boolean;
  damagePercent: number;
  cooldownSeconds: number;
  level: number;
  maxLevel: number;
  masteryPercent: number;
  kiCost: number;
  learnCostKhiVan: number;
  requiredSucManh: number;
  description: string;
  isShieldBuff: boolean;
}

export enum QuestStage {
  NOT_ACCEPTED_1 = 'NOT_ACCEPTED_1',
  KILL_BOARS_1 = 'KILL_BOARS_1',
  TURN_IN_1 = 'TURN_IN_1',
  KILL_HOUNDS_2 = 'KILL_HOUNDS_2',
  TURN_IN_2 = 'TURN_IN_2',
  KILL_BOSS_3 = 'KILL_BOSS_3',
  TURN_IN_3 = 'TURN_IN_3',
  COMPLETED_ALL = 'COMPLETED_ALL',
}

export interface QuestState {
  stage: QuestStage;
  boarsKilled: number;
  boarsRequired: number;
  houndsKilled: number;
  houndsRequired: number;
  bossKilled: number;
  bossRequired: number;
  isMinimized: boolean;
}

export function getQuestTitle(stage: QuestStage): string {
  switch (stage) {
    case QuestStage.NOT_ACCEPTED_1:
      return 'Khởi Đầu Tu Tiên';
    case QuestStage.KILL_BOARS_1:
      return 'Trừ Hại Lợn Rừng';
    case QuestStage.TURN_IN_1:
      return 'Báo Cáo Sư Phụ';
    case QuestStage.KILL_HOUNDS_2:
      return 'Thí Luyện Phong Châu';
    case QuestStage.TURN_IN_2:
      return 'Báo Cáo Phong Châu';
    case QuestStage.KILL_BOSS_3:
      return 'Chinh Phục Quỷ Vực';
    case QuestStage.TURN_IN_3:
      return 'Hoàn Thành Quỷ Vực';
    case QuestStage.COMPLETED_ALL:
      return 'Tự Do Tu Luyện';
  }
}

export function getQuestObjectiveText(quest: QuestState): string {
  switch (quest.stage) {
    case QuestStage.NOT_ACCEPTED_1:
      return 'Nói chuyện với Sư Phụ tại Tiên Gia để nhận nhiệm vụ';
    case QuestStage.KILL_BOARS_1:
      return `Đánh Lợn Rừng (25 Máu): ${quest.boarsKilled} / ${quest.boarsRequired}`;
    case QuestStage.TURN_IN_1:
      return 'Quay về Tiên Gia gặp Sư Phụ nhận thưởng';
    case QuestStage.KILL_HOUNDS_2:
      return `Qua Núi Phong Châu đánh Quỷ Cẩu (200 Máu): ${quest.houndsKilled} / ${quest.houndsRequired}`;
    case QuestStage.TURN_IN_2:
      return 'Về Tiên Gia gặp Sư Phụ nhận nhiệm vụ Quỷ Vực';
    case QuestStage.KILL_BOSS_3:
      return `Tiến vào Quỷ Vực hạ Boss Ma Tôn (1000 Máu): ${quest.bossKilled} / ${quest.bossRequired}`;
    case QuestStage.TURN_IN_3:
      return 'Về Tiên Gia báo cáo Sư Phụ hoàn tất đại thí luyện';
    case QuestStage.COMPLETED_ALL:
      return 'Đã phá giải Quỷ Vực! Tiếp tục luyện Sức Mạnh đạt 1.500.000 mở Hào Quang';
  }
}

export function isQuestActionableTurnIn(stage: QuestStage): boolean {
  return (
    stage === QuestStage.NOT_ACCEPTED_1 ||
    stage === QuestStage.TURN_IN_1 ||
    stage === QuestStage.TURN_IN_2 ||
    stage === QuestStage.TURN_IN_3
  );
}

export enum PlayerActionState {
  IDLE = 'IDLE',
  WALKING = 'WALKING',
  JUMPING = 'JUMPING',
  FALLING = 'FALLING',
  LANDING = 'LANDING',
  FLYING = 'FLYING',
  ATTACK_SLASH = 'ATTACK_SLASH',
  ATTACK_BLAST = 'ATTACK_BLAST',
  MEDITATE = 'MEDITATE',
}

export const AURA_UNLOCK_SUC_MANH = 1_500_000;
export const REALM_STEP_SUC_MANH = 10_000;

export function realmForSucManh(sucManh: number): string {
  if (sucManh < REALM_STEP_SUC_MANH) {
    return 'Nhập Môn';
  }
  const tier = Math.min(10, Math.max(1, Math.floor(sucManh / REALM_STEP_SUC_MANH)));
  return `Luyện Khí Kỳ Tầng ${tier}`;
}

export interface PlayerState {
  name: string;
  cultivatorClass: CultivatorClass;
  gender: CharacterGender;
  level: number;
  exp: number;
  expToNext: number;
  linhThach: number;
  sucManh: number;
  khiVan: number;
  hpUpgrades: number;
  kiUpgrades: number;
  atkUpgrades: number;
  defUpgrades: number;
  critUpgrades: number;
  baseMaxHp: number;
  baseMaxKi: number;
  baseAtk: number;
  baseCritPercent: number;
  baseDef: number;
  currentHp: number;
  currentKi: number;
  x: number;
  y: number;
  vx: number;
  vy: number;
  facingRight: boolean;
  actionState: PlayerActionState;
  walkFrameIndex: number;
  attackAnimTimerMs: number;
  attackCooldownMs: number;
  hitFlashMs: number;
  shieldBuffMs: number;
  equippedItems: Partial<Record<EquipSlot, GameItem>>;
  bagItems: GameItem[];
}

export interface PlayerDerivedStats {
  bonusHp: number;
  bonusKi: number;
  bonusAtk: number;
  bonusCrit: number;
  bonusDef: number;
  bonusSmKvPercent: number;
  maxHp: number;
  maxKi: number;
  totalAtk: number;
  totalCritPercent: number;
  totalDef: number;
  hasAura: boolean;
  realmName: string;
}

export function getPlayerDerivedStats(player: PlayerState): PlayerDerivedStats {
  const equipped = Object.values(player.equippedItems).filter(Boolean) as GameItem[];
  let bonusHp = 0;
  let bonusKi = 0;
  let bonusAtk = 0;
  let bonusCrit = 0;
  let bonusDef = 0;
  let bonusSmKvPercent = 0;

  for (const item of equipped) {
    bonusHp += item.bonusHp;
    bonusKi += item.bonusKi;
    bonusAtk += item.bonusAtk;
    bonusCrit += item.bonusCrit;
    bonusDef += item.bonusDef;
    bonusSmKvPercent += item.bonusSmKvPercent;
  }

  return {
    bonusHp,
    bonusKi,
    bonusAtk,
    bonusCrit,
    bonusDef,
    bonusSmKvPercent,
    maxHp: player.baseMaxHp + bonusHp,
    maxKi: player.baseMaxKi + bonusKi,
    totalAtk: player.baseAtk + bonusAtk,
    totalCritPercent: Math.min(100, player.baseCritPercent + bonusCrit),
    totalDef: player.baseDef + bonusDef + (player.shieldBuffMs > 0 ? 20 : 0),
    hasAura: player.sucManh >= AURA_UNLOCK_SUC_MANH,
    realmName: realmForSucManh(player.sucManh),
  };
}

export interface MonsterEntity {
  id: string;
  type: MonsterType;
  mapId: GameMapId;
  homeX: number;
  x: number;
  facingRight: boolean;
  hp: number;
  maxHp: number;
  isDead: boolean;
  respawnTimerMs: number;
  hitFlashMs: number;
  attackCooldownMs: number;
  skillCooldownMs: number;
  actionState: MonsterActionState;
  attackAnimTimerMs: number;
  walkFrameIndex: number;
  patrolDir: number;
  knockbackVx: number;
  animPhase: number;
}

export interface ProjectileEffect {
  id: number;
  x: number;
  y: number;
  vx: number;
  isSwordWave: boolean;
  isSkill1GreenWave: boolean;
  accentColor?: string;
  damage: number;
  isCrit: boolean;
  lifeMs: number;
}

export interface EnemyProjectile {
  id: number;
  x: number;
  y: number;
  vx: number;
  damage: number;
  isCrit: boolean;
  lifeMs: number;
}

export interface SlashEffect {
  id: number;
  x: number;
  y: number;
  facingRight: boolean;
  isSword: boolean;
  isBossDemon: boolean;
  isGreenSkill: boolean;
  accentColor?: string;
  ageMs: number;
  maxAgeMs: number;
}

export interface SkillBurstEffect {
  id: number;
  x: number;
  y: number;
  ageMs: number;
  maxAgeMs: number;
}

export interface ParticleEffect {
  id: number;
  x: number;
  y: number;
  vx: number;
  vy: number;
  radius: number;
  color: string;
  ageMs: number;
  maxAgeMs: number;
}

export enum FloatingTextType {
  NORMAL_DMG = 'NORMAL_DMG',
  CRIT_DMG = 'CRIT_DMG',
  PLAYER_DMG = 'PLAYER_DMG',
  REWARD = 'REWARD',
  HEAL = 'HEAL',
  NOTICE = 'NOTICE',
  SUC_MANH = 'SUC_MANH',
}

export interface FloatingText {
  id: number;
  x: number;
  y: number;
  text: string;
  type: FloatingTextType;
  ageMs: number;
  maxAgeMs: number;
}

export interface NpcDialogData {
  npcName: string;
  npcTitle: string;
  message: string;
  primaryActionLabel: string;
  canHeal: boolean;
}

export interface WorldRenderState {
  currentMap: GameMapId;
  player: PlayerState;
  cameraX: number;
  animTimeSec: number;
  questActionable: boolean;
  monsters: MonsterEntity[];
  projectiles: ProjectileEffect[];
  enemyProjectiles: EnemyProjectile[];
  slashEffects: SlashEffect[];
  skillBursts: SkillBurstEffect[];
  particles: ParticleEffect[];
  floatingTexts: FloatingText[];
  shieldActive: boolean;
}

export interface GameUiState {
  hasSelectedClass: boolean;
  selectedDraftClass: CultivatorClass;
  selectedDraftGender: CharacterGender;
  draftCharacterName: string;
  currentMap: GameMapId;
  player: PlayerState;
  quest: QuestState;
  lockedSkills: SkillSlotInfo[];
  skill1CooldownMs: number;
  skill1MaxCooldownMs: number;
  skillCooldownsMs: number[];
  skillMaxCooldownsMs: number[];
  showProfileModal: boolean;
  profileInitialTab: number;
  npcDialog: NpcDialogData | null;
  bannerMessage: string | null;
  nearNpc: boolean;
  nearPortal: boolean;
  portalDestination: GameMapId | null;
  nearShrine: boolean;
  soundEnabled: boolean;
  musicEnabled: boolean;
  isLoadingSave: boolean;
  saveLoadError: string | null;
  isSaving: boolean;
  lastSavedText: string | null;
  accountEmail: string | null;
}

export const WORLD_CONSTANTS = {
  NPC_X: 240,
  SHRINE_X: 480,
  PORTAL_RIGHT_TIEN_GIA_X: 2050,
  PORTAL_LEFT_PHONG_CHAU_X: 120,
  PORTAL_RIGHT_PHONG_CHAU_X: 2280,
  PORTAL_LEFT_QUY_VUC_X: 140,
  GROUND_MOVE_SPEED: 300,
  FLY_MOVE_SPEED: 430,
  JUMP_VELOCITY: 560,
  FLY_ASCEND_SPEED: 290,
  GRAVITY: 1450,
  MAX_FLY_HEIGHT: 245,
  SKILL_1_KI_COST: 15,
  SKILL_1_COOLDOWN_MS: 10_000,
};

export function createDefaultPlayer(): PlayerState {
  return {
    name: 'Lam Ngọc Tiên Tử',
    cultivatorClass: CultivatorClass.KIEM_TU,
    gender: CharacterGender.NAM,
    level: 1,
    exp: 0,
    expToNext: 100,
    linhThach: 50,
    sucManh: 0,
    khiVan: 0,
    hpUpgrades: 0,
    kiUpgrades: 0,
    atkUpgrades: 0,
    defUpgrades: 0,
    critUpgrades: 0,
    baseMaxHp: 500,
    baseMaxKi: 500,
    baseAtk: 20,
    baseCritPercent: 1,
    baseDef: 10,
    currentHp: 500,
    currentKi: 500,
    x: 360,
    y: 0,
    vx: 0,
    vy: 0,
    facingRight: true,
    actionState: PlayerActionState.IDLE,
    walkFrameIndex: 0,
    attackAnimTimerMs: 0,
    attackCooldownMs: 0,
    hitFlashMs: 0,
    shieldBuffMs: 0,
    equippedItems: {},
    bagItems: [],
  };
}

export function createDefaultQuest(): QuestState {
  return {
    stage: QuestStage.NOT_ACCEPTED_1,
    boarsKilled: 0,
    boarsRequired: 3,
    houndsKilled: 0,
    houndsRequired: 5,
    bossKilled: 0,
    bossRequired: 1,
    isMinimized: false,
  };
}

export function formatVN(value: number): string {
  return Math.round(value).toLocaleString('vi-VN');
}

import { doc, getDoc, serverTimestamp, setDoc, updateDoc } from 'firebase/firestore';
import { auth, db, handleFirestoreError, OperationType } from './firebase';
import {
  CharacterGender,
  createDefaultPlayer,
  createDefaultQuest,
  CultivatorClass,
  EquipSlot,
  GAME_MAP_INFO,
  GameItem,
  GameMapId,
  GameUiState,
  PlayerState,
  QuestStage,
  QuestState,
  SkillSlotInfo,
} from './types';

export interface SavedSkillProgress {
  id: string;
  locked: boolean;
  level: number;
  damagePercent: number;
  masteryPercent: number;
  unlockHint: string;
}

export interface LoadedCharacterData {
  player: PlayerState;
  currentMap: GameMapId;
  quest: QuestState;
  skillProgress: SavedSkillProgress[];
  soundEnabled: boolean;
  musicEnabled: boolean;
  updatedAtMs: number;
  pendingCloudSync: boolean;
}

const CHARACTER_DOC_ID = 'main';
const MAX_BAG_ITEMS = 100;
const MAX_SKILLS = 10;

function requireUserId(): string {
  const uid = auth.currentUser?.uid;
  if (!uid) {
    throw new Error('Bạn chưa đăng nhập tài khoản Google.');
  }
  return uid;
}

function itemToMap(item: GameItem): Record<string, unknown> {
  return {
    id: item.id,
    name: item.name,
    description: item.description,
    slot: item.slot ?? null,
    consumable: item.isConsumable,
    healHp: Math.trunc(item.healHp),
    healKi: Math.trunc(item.healKi),
    bonusHp: Math.trunc(item.bonusHp),
    bonusKi: Math.trunc(item.bonusKi),
    bonusAtk: Math.trunc(item.bonusAtk),
    bonusCrit: Math.trunc(item.bonusCrit),
    bonusDef: Math.trunc(item.bonusDef),
    bonusSmKvPercent: Math.trunc(item.bonusSmKvPercent),
    quantity: Math.max(1, Math.trunc(item.quantity)),
  };
}

function skillToMap(skill: SkillSlotInfo): Record<string, unknown> {
  return {
    id: skill.id,
    locked: skill.isLocked,
    level: Math.trunc(skill.level),
    damagePercent: Math.trunc(skill.damagePercent),
    masteryPercent: Math.trunc(skill.masteryPercent),
    unlockHint: skill.unlockHint,
  };
}

function parseItem(map: Record<string, unknown>): GameItem | null {
  const id = typeof map.id === 'string' ? map.id : null;
  const name = typeof map.name === 'string' ? map.name : null;
  if (!id || !name) return null;
  const description = typeof map.description === 'string' ? map.description : '';
  const rawSlot = typeof map.slot === 'string' ? map.slot : null;
  const slot =
    rawSlot && Object.values(EquipSlot).includes(rawSlot as EquipSlot)
      ? (rawSlot as EquipSlot)
      : null;

  return {
    id,
    name,
    description,
    slot,
    isConsumable: Boolean(map.consumable),
    healHp: Number(map.healHp) || 0,
    healKi: Number(map.healKi) || 0,
    bonusHp: Number(map.bonusHp) || 0,
    bonusKi: Number(map.bonusKi) || 0,
    bonusAtk: Number(map.bonusAtk) || 0,
    bonusCrit: Number(map.bonusCrit) || 0,
    bonusDef: Number(map.bonusDef) || 0,
    bonusSmKvPercent: Number(map.bonusSmKvPercent) || 0,
    quantity: Math.max(1, Math.trunc(Number(map.quantity) || 1)),
  };
}

function parseCharacterData(data: Record<string, unknown>): LoadedCharacterData {
  const rawClass = typeof data.cultivatorClass === 'string' ? data.cultivatorClass : '';
  const cultivatorClass = Object.values(CultivatorClass).includes(rawClass as CultivatorClass)
    ? (rawClass as CultivatorClass)
    : CultivatorClass.KIEM_TU;

  const rawGender = typeof data.gender === 'string' ? data.gender : '';
  const gender = Object.values(CharacterGender).includes(rawGender as CharacterGender)
    ? (rawGender as CharacterGender)
    : CharacterGender.NAM;

  const rawMap = typeof data.currentMap === 'string' ? data.currentMap : '';
  const currentMap = Object.values(GameMapId).includes(rawMap as GameMapId)
    ? (rawMap as GameMapId)
    : GameMapId.TIEN_GIA;

  const rawQuest = typeof data.questStage === 'string' ? data.questStage : '';
  const questStage = Object.values(QuestStage).includes(rawQuest as QuestStage)
    ? (rawQuest as QuestStage)
    : QuestStage.NOT_ACCEPTED_1;

  const equippedMap: Partial<Record<EquipSlot, GameItem>> = {};
  if (data.equippedItems && typeof data.equippedItems === 'object') {
    for (const [slotKey, itemVal] of Object.entries(data.equippedItems as Record<string, unknown>)) {
      if (Object.values(EquipSlot).includes(slotKey as EquipSlot) && itemVal && typeof itemVal === 'object') {
        const parsed = parseItem(itemVal as Record<string, unknown>);
        if (parsed) {
          equippedMap[slotKey as EquipSlot] = parsed;
        }
      }
    }
  }

  const bagList: GameItem[] = [];
  if (Array.isArray(data.bagItems)) {
    for (const entry of data.bagItems) {
      if (entry && typeof entry === 'object') {
        const parsed = parseItem(entry as Record<string, unknown>);
        if (parsed) bagList.push(parsed);
      }
    }
  }

  const skillProgress: SavedSkillProgress[] = [];
  if (Array.isArray(data.skills)) {
    for (const entry of data.skills) {
      if (entry && typeof entry === 'object') {
        const m = entry as Record<string, unknown>;
        if (typeof m.id === 'string') {
          skillProgress.push({
            id: m.id,
            locked: typeof m.locked === 'boolean' ? m.locked : true,
            level: Math.trunc(Number(m.level) || 0),
            damagePercent: Math.trunc(Number(m.damagePercent) || 100),
            masteryPercent: Math.trunc(Number(m.masteryPercent) || 0),
            unlockHint: typeof m.unlockHint === 'string' ? m.unlockHint : '',
          });
        }
      }
    }
  }

  const baseMaxHp = Math.max(1, Math.trunc(Number(data.baseMaxHp) || 500));
  const baseMaxKi = Math.max(1, Math.trunc(Number(data.baseMaxKi) || 500));
  const mapWidth = GAME_MAP_INFO[currentMap].worldWidth;

  const player: PlayerState = {
    ...createDefaultPlayer(),
    name: typeof data.name === 'string' && data.name.trim() ? data.name.trim().slice(0, 30) : 'Lam Ngọc',
    cultivatorClass,
    gender,
    level: Math.max(1, Math.trunc(Number(data.level) || 1)),
    exp: Math.max(0, Math.trunc(Number(data.exp) || 0)),
    expToNext: Math.max(1, Math.trunc(Number(data.expToNext) || 100)),
    linhThach: Math.max(0, Math.trunc(Number(data.linhThach) || 50)),
    sucManh: Math.max(0, Math.trunc(Number(data.sucManh) || 0)),
    khiVan: Math.max(0, Math.trunc(Number(data.khiVan) || 0)),
    hpUpgrades: Math.max(0, Math.trunc(Number(data.hpUpgrades) || 0)),
    kiUpgrades: Math.max(0, Math.trunc(Number(data.kiUpgrades) || 0)),
    atkUpgrades: Math.max(0, Math.trunc(Number(data.atkUpgrades) || 0)),
    defUpgrades: Math.max(0, Math.trunc(Number(data.defUpgrades) || 0)),
    critUpgrades: Math.max(0, Math.trunc(Number(data.critUpgrades) || 0)),
    baseMaxHp,
    baseMaxKi,
    baseAtk: Math.max(1, Math.trunc(Number(data.baseAtk) || 20)),
    baseCritPercent: Math.min(100, Math.max(0, Math.trunc(Number(data.baseCritPercent) ?? 1))),
    baseDef: Math.max(0, Math.trunc(Number(data.baseDef) ?? 10)),
    currentHp: Math.max(1, Math.trunc(Number(data.currentHp) || baseMaxHp)),
    currentKi: Math.max(0, Math.trunc(Number(data.currentKi) ?? baseMaxKi)),
    x: Math.min(mapWidth - 70, Math.max(70, Number(data.posX) || 380)),
    y: Math.min(300, Math.max(0, Number(data.posY) || 0)),
    equippedItems: equippedMap,
    bagItems: bagList,
  };

  const quest: QuestState = {
    ...createDefaultQuest(),
    stage: questStage,
    boarsKilled: Math.max(0, Math.trunc(Number(data.boarsKilled) || 0)),
    houndsKilled: Math.max(0, Math.trunc(Number(data.houndsKilled) || 0)),
    bossKilled: Math.max(0, Math.trunc(Number(data.bossKilled) || 0)),
    isMinimized: Boolean(data.questMinimized),
  };

  const rawUpdatedAt = data.updatedAt as { toMillis?: () => number } | undefined;
  const updatedAtMs =
    typeof rawUpdatedAt?.toMillis === 'function'
      ? rawUpdatedAt.toMillis()
      : Number(data.savedAtMs) || 0;

  return {
    player,
    currentMap,
    quest,
    skillProgress,
    soundEnabled: typeof data.soundEnabled === 'boolean' ? data.soundEnabled : true,
    musicEnabled: typeof data.musicEnabled === 'boolean' ? data.musicEnabled : true,
    updatedAtMs,
    pendingCloudSync: Boolean(data.pendingCloudSync),
  };
}

function buildUpdatePayload(state: GameUiState): Record<string, unknown> {
  const p = state.player;
  const q = state.quest;
  const safeName = (p.name.trim() || 'Lam Ngọc').slice(0, 30);

  const equippedMap: Record<string, unknown> = {};
  const entries = Object.entries(p.equippedItems).slice(0, 4);
  for (const [slot, item] of entries) {
    if (item) {
      equippedMap[slot] = itemToMap(item);
    }
  }

  const bagList = p.bagItems.slice(0, MAX_BAG_ITEMS).map(itemToMap);
  const skillList = state.lockedSkills.slice(0, MAX_SKILLS).map(skillToMap);

  return {
    name: safeName,
    currentMap: state.currentMap,
    level: Math.max(1, Math.trunc(p.level)),
    exp: Math.max(0, Math.trunc(p.exp)),
    expToNext: Math.max(1, Math.trunc(p.expToNext)),
    linhThach: Math.max(0, Math.trunc(p.linhThach)),
    sucManh: Math.max(0, Math.trunc(p.sucManh)),
    khiVan: Math.max(0, Math.trunc(p.khiVan)),
    hpUpgrades: Math.max(0, Math.trunc(p.hpUpgrades)),
    kiUpgrades: Math.max(0, Math.trunc(p.kiUpgrades)),
    atkUpgrades: Math.max(0, Math.trunc(p.atkUpgrades)),
    defUpgrades: Math.max(0, Math.trunc(p.defUpgrades)),
    critUpgrades: Math.max(0, Math.trunc(p.critUpgrades)),
    baseMaxHp: Math.max(1, Math.trunc(p.baseMaxHp)),
    baseMaxKi: Math.max(1, Math.trunc(p.baseMaxKi)),
    baseAtk: Math.max(1, Math.trunc(p.baseAtk)),
    baseCritPercent: Math.min(100, Math.max(0, Math.trunc(p.baseCritPercent))),
    baseDef: Math.max(0, Math.trunc(p.baseDef)),
    currentHp: Math.max(0, Math.trunc(p.currentHp)),
    currentKi: Math.max(0, Math.trunc(p.currentKi)),
    posX: Math.min(5000, Math.max(0, Number(p.x.toFixed(2)))),
    posY: Math.min(1000, Math.max(0, Number(p.y.toFixed(2)))),
    questStage: q.stage,
    boarsKilled: Math.min(100, Math.max(0, Math.trunc(q.boarsKilled))),
    houndsKilled: Math.min(100, Math.max(0, Math.trunc(q.houndsKilled))),
    bossKilled: Math.min(100, Math.max(0, Math.trunc(q.bossKilled))),
    questMinimized: q.isMinimized,
    soundEnabled: state.soundEnabled,
    musicEnabled: state.musicEnabled,
    equippedItems: equippedMap,
    bagItems: bagList,
    skills: skillList,
    updatedAt: serverTimestamp(),
  };
}

function buildCreatePayload(uid: string, state: GameUiState): Record<string, unknown> {
  return {
    ...buildUpdatePayload(state),
    userId: uid,
    cultivatorClass: state.player.cultivatorClass,
    gender: state.player.gender,
    createdAt: serverTimestamp(),
  };
}

export class GameSaveRepository {
  async loadCharacter(userId: string): Promise<LoadedCharacterData | null> {
    const path = `users/${userId}/characters/${CHARACTER_DOC_ID}`;
    try {
      const uid = requireUserId();
      if (uid !== userId) throw new Error('Tài khoản đăng nhập đã thay đổi.');
      const docRef = doc(db, 'users', uid, 'characters', CHARACTER_DOC_ID);
      const snapshot = await getDoc(docRef);
      if (!snapshot.exists()) return null;
      const data = snapshot.data();
      if (!data) return null;
      return parseCharacterData(data);
    } catch (error) {
      handleFirestoreError(error, OperationType.GET, path);
    }
  }

  async createCharacter(userId: string, state: GameUiState): Promise<void> {
    const path = `users/${userId}/characters/${CHARACTER_DOC_ID}`;
    try {
      const uid = requireUserId();
      if (uid !== userId) throw new Error('Tài khoản đăng nhập đã thay đổi.');
      const docRef = doc(db, 'users', uid, 'characters', CHARACTER_DOC_ID);
      const payload = buildCreatePayload(uid, state);
      await setDoc(docRef, payload);
    } catch (error) {
      handleFirestoreError(error, OperationType.CREATE, path);
    }
  }

  async saveProgress(userId: string, state: GameUiState): Promise<void> {
    const path = `users/${userId}/characters/${CHARACTER_DOC_ID}`;
    try {
      const uid = requireUserId();
      if (uid !== userId) throw new Error('Tài khoản đăng nhập đã thay đổi.');
      const docRef = doc(db, 'users', uid, 'characters', CHARACTER_DOC_ID);
      const updatePayload = buildUpdatePayload(state);
      try {
        await updateDoc(docRef, updatePayload);
      } catch (err: unknown) {
        const code = (err as { code?: string })?.code;
        if (code === 'not-found') {
          await setDoc(docRef, buildCreatePayload(uid, state));
        } else {
          throw err;
        }
      }
    } catch (error) {
      handleFirestoreError(error, OperationType.UPDATE, path);
    }
  }
}

// Local session & mirror backup repository
const LOCAL_SAVE_KEY = 'tien_kiem_ky_local_save_v1';
const CLOUD_MIRROR_PREFIX = 'tien_kiem_ky_cloud_mirror_v1_';
const OFFLINE_ACTIVE_KEY = 'tien_kiem_ky_offline_active_v1';

function storageKeyForUser(userId?: string | null): string {
  return userId ? `${CLOUD_MIRROR_PREFIX}${userId}` : LOCAL_SAVE_KEY;
}

export function isOfflineSessionActive(): boolean {
  try {
    return localStorage.getItem(OFFLINE_ACTIVE_KEY) === '1';
  } catch {
    return false;
  }
}

export function setOfflineSessionActive(active: boolean): void {
  try {
    if (active) {
      localStorage.setItem(OFFLINE_ACTIVE_KEY, '1');
    } else {
      localStorage.removeItem(OFFLINE_ACTIVE_KEY);
    }
  } catch {
    // Ignore storage errors
  }
}

export function serializeLoadedToLocal(
  loaded: LoadedCharacterData,
  userId?: string | null,
  pendingCloudSync = false
): void {
  try {
    const p = loaded.player;
    const payload = {
      name: p.name,
      cultivatorClass: p.cultivatorClass,
      gender: p.gender,
      currentMap: loaded.currentMap,
      level: p.level,
      exp: p.exp,
      expToNext: p.expToNext,
      linhThach: p.linhThach,
      sucManh: p.sucManh,
      khiVan: p.khiVan,
      hpUpgrades: p.hpUpgrades,
      kiUpgrades: p.kiUpgrades,
      atkUpgrades: p.atkUpgrades,
      defUpgrades: p.defUpgrades,
      critUpgrades: p.critUpgrades,
      baseMaxHp: p.baseMaxHp,
      baseMaxKi: p.baseMaxKi,
      baseAtk: p.baseAtk,
      baseCritPercent: p.baseCritPercent,
      baseDef: p.baseDef,
      currentHp: p.currentHp,
      currentKi: p.currentKi,
      posX: p.x,
      posY: p.y,
      questStage: loaded.quest.stage,
      boarsKilled: loaded.quest.boarsKilled,
      houndsKilled: loaded.quest.houndsKilled,
      bossKilled: loaded.quest.bossKilled,
      questMinimized: loaded.quest.isMinimized,
      soundEnabled: loaded.soundEnabled,
      musicEnabled: loaded.musicEnabled,
      equippedItems: Object.fromEntries(
        Object.entries(p.equippedItems).map(([k, v]) => [k, v ? itemToMap(v) : null])
      ),
      bagItems: p.bagItems.map(itemToMap),
      skills: loaded.skillProgress,
      savedAtMs: loaded.updatedAtMs || Date.now(),
      pendingCloudSync,
    };
    localStorage.setItem(storageKeyForUser(userId), JSON.stringify(payload));
  } catch {
    // Ignore storage quota errors
  }
}

export function saveLocalCharacter(
  state: GameUiState,
  userId?: string | null,
  pendingCloudSync = true
): void {
  if (!state.hasSelectedClass) return;
  try {
    const payload = {
      name: state.player.name,
      cultivatorClass: state.player.cultivatorClass,
      gender: state.player.gender,
      currentMap: state.currentMap,
      level: state.player.level,
      exp: state.player.exp,
      expToNext: state.player.expToNext,
      linhThach: state.player.linhThach,
      sucManh: state.player.sucManh,
      khiVan: state.player.khiVan,
      hpUpgrades: state.player.hpUpgrades,
      kiUpgrades: state.player.kiUpgrades,
      atkUpgrades: state.player.atkUpgrades,
      defUpgrades: state.player.defUpgrades,
      critUpgrades: state.player.critUpgrades,
      baseMaxHp: state.player.baseMaxHp,
      baseMaxKi: state.player.baseMaxKi,
      baseAtk: state.player.baseAtk,
      baseCritPercent: state.player.baseCritPercent,
      baseDef: state.player.baseDef,
      currentHp: state.player.currentHp,
      currentKi: state.player.currentKi,
      posX: state.player.x,
      posY: state.player.y,
      questStage: state.quest.stage,
      boarsKilled: state.quest.boarsKilled,
      houndsKilled: state.quest.houndsKilled,
      bossKilled: state.quest.bossKilled,
      questMinimized: state.quest.isMinimized,
      soundEnabled: state.soundEnabled,
      musicEnabled: state.musicEnabled,
      equippedItems: Object.fromEntries(
        Object.entries(state.player.equippedItems).map(([k, v]) => [k, v ? itemToMap(v) : null])
      ),
      bagItems: state.player.bagItems.map(itemToMap),
      skills: state.lockedSkills.map(skillToMap),
      savedAtMs: Date.now(),
      pendingCloudSync,
    };
    localStorage.setItem(storageKeyForUser(userId), JSON.stringify(payload));
  } catch {
    // Ignore storage quota errors
  }
}

export function loadLocalCharacter(userId?: string | null): LoadedCharacterData | null {
  try {
    const raw = localStorage.getItem(storageKeyForUser(userId));
    if (!raw) return null;
    const parsed = JSON.parse(raw) as Record<string, unknown>;
    return parseCharacterData(parsed);
  } catch {
    return null;
  }
}

export function getLocalCharacterSummary(): { name: string; level: number } | null {
  const data = loadLocalCharacter(null);
  if (!data) return null;
  return { name: data.player.name, level: data.player.level };
}

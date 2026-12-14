import React, { useEffect, useState } from 'react';
import {
  BookOpen,
  Cloud,
  Coins,
  Compass,
  Flame,
  FlaskConical,
  Footprints,
  Gem,
  Heart,
  Lock,
  PlusCircle,
  Save,
  Shield,
  Shirt,
  Sparkles,
  Star,
  Sword,
  Trash2,
  TrendingUp,
  X,
  Zap,
} from 'lucide-react';
import { getCharacterSpritePaths, getClassThemeColors } from '../game/characterSprites';
import {
  AURA_UNLOCK_SUC_MANH,
  CHARACTER_GENDER_LABELS,
  CULTIVATOR_CLASS_INFO,
  CultivatorClass,
  EQUIP_SLOT_LABELS,
  EquipSlot,
  formatVN,
  GameItem,
  getPlayerDerivedStats,
  getQuestObjectiveText,
  getQuestTitle,
  NpcDialogData,
  PlayerState,
  QuestState,
  SkillSlotInfo,
  STAT_UPGRADE_LIST,
  StatUpgradeType,
} from '../game/types';

interface CharacterProfileModalProps {
  player: PlayerState;
  quest: QuestState;
  skills: SkillSlotInfo[];
  initialTab: number;
  accountEmail: string | null;
  isSaving: boolean;
  lastSavedText: string | null;
  onDismiss: () => void;
  onSaveNow: () => void;
  onSignOut: () => void;
  onEquipItem: (item: GameItem) => void;
  onUnequipSlot: (slot: EquipSlot) => void;
  onDiscardItem: (item: GameItem) => void;
  onUseConsumable: (item: GameItem) => void;
  onUpgradeStat: (stat: StatUpgradeType, times: number) => void;
  onLearnOrUpgradeSkill: (skillId: string) => void;
}

type InventorySelection =
  | { kind: 'bag'; itemId: string }
  | { kind: 'equipped'; slot: EquipSlot }
  | null;

const TAB_TITLES = [
  'NHIỆM VỤ & HỒ SƠ',
  'HÀNH TRANG',
  'KỸ NĂNG',
  'NÂNG CẤP',
  'CHỨC NĂNG',
];

export const CharacterProfileModal: React.FC<CharacterProfileModalProps> = ({
  player,
  quest,
  skills,
  initialTab,
  accountEmail,
  isSaving,
  lastSavedText,
  onDismiss,
  onSaveNow,
  onSignOut,
  onEquipItem,
  onUnequipSlot,
  onDiscardItem,
  onUseConsumable,
  onUpgradeStat,
  onLearnOrUpgradeSkill,
}) => {
  const [selectedTab, setSelectedTab] = useState(() => Math.min(4, Math.max(0, initialTab)));
  const [selection, setSelection] = useState<InventorySelection>(null);

  useEffect(() => {
    setSelectedTab(Math.min(4, Math.max(0, initialTab)));
  }, [initialTab]);

  // Auto-clear selection if the referenced item is no longer present
  useEffect(() => {
    if (!selection) return;
    if (selection.kind === 'bag' && !player.bagItems.some((i) => i.id === selection.itemId)) {
      setSelection(null);
    } else if (selection.kind === 'equipped' && !player.equippedItems[selection.slot]) {
      setSelection(null);
    }
  }, [player.bagItems, player.equippedItems, selection]);

  const spritePaths = getCharacterSpritePaths(player.cultivatorClass, player.gender);
  const theme = getClassThemeColors(player.cultivatorClass, player.gender);
  const derived = getPlayerDerivedStats(player);
  const expPct = Math.min(100, Math.max(0, (player.exp / Math.max(1, player.expToNext)) * 100));

  return (
    <div
      className="fixed inset-0 z-40 flex items-stretch bg-black/50 p-1.5 sm:p-2.5"
      onClick={onDismiss}
    >
      <div
        role="dialog"
        aria-label="Hành trang và hồ sơ nhân vật"
        onClick={(e) => e.stopPropagation()}
        className="w-full max-w-[468px] h-full rounded-2xl bg-gradient-to-b from-[#f8f0df] via-[#f3e7cf] to-[#ead9b7] border-[3px] border-[#517e99] ring-1 ring-[#d7b065] shadow-2xl flex flex-col overflow-hidden select-none text-[#3d2914]"
      >
        {/* 1. Ornate Teal/Gold Ribbon Header (matching reference UI) */}
        <div className="relative h-11 bg-gradient-to-b from-[#6eaac5] via-[#4a87a6] to-[#346985] border-b-2 border-[#d4ae64] px-2.5 flex items-center justify-between shrink-0 shadow-sm">
          <div className="w-6 h-6 flex items-center justify-center shrink-0">
            <div className="w-4 h-4 rotate-45 rounded-[3px] bg-gradient-to-br from-[#9be7ff] to-[#2d7da1] border border-[#fde68a] shadow-inner" />
          </div>

          <h2 className="font-display-xianxia text-[15px] sm:text-base font-extrabold tracking-wide text-[#fff1b8] drop-shadow-[0_1px_2px_rgba(15,23,42,0.85)]">
            {TAB_TITLES[selectedTab] ?? 'HÀNH TRANG'}
          </h2>

          <button
            type="button"
            onClick={onDismiss}
            aria-label="Đóng bảng nhân vật"
            className="w-7.5 h-7.5 rounded-lg bg-gradient-to-b from-[#f05252] to-[#b91c1c] border border-[#fecaca] flex items-center justify-center text-white shadow hover:brightness-110 active:scale-95 cursor-pointer shrink-0"
          >
            <X className="w-4 h-4 stroke-[2.7]" />
          </button>
        </div>

        {/* 2. Top Character Summary Card (Portrait + Realm + Core Stats) */}
        <div className="px-2.5 pt-2 shrink-0">
          <div className="rounded-xl bg-[#fcf7eb] border border-[#cbb389] p-2 shadow-inner flex items-center gap-2.5">
            <div
              className="relative w-16 h-16 sm:w-[70px] sm:h-[70px] rounded-xl bg-gradient-to-b from-[#cde9f7] to-[#9bcbe6] border-2 shrink-0 overflow-hidden flex items-center justify-center shadow-sm"
              style={{ borderColor: theme.primary }}
            >
              <img
                src={spritePaths.portrait}
                alt={player.name}
                className="w-full h-full object-cover object-top"
              />
              <span
                className="absolute bottom-0.5 right-0.5 px-1 py-0.5 rounded text-[8px] font-extrabold text-white leading-none shadow"
                style={{ backgroundColor: theme.primary }}
              >
                C.{player.level}
              </span>
            </div>

            <div className="min-w-0 flex-1 flex flex-col gap-0.5 text-[11px] leading-tight">
              <div className="flex items-center justify-between gap-1.5">
                <span className="font-extrabold text-[#33200f] truncate">
                  Tiên tử: {player.name}
                </span>
                <span
                  className="px-1.5 py-0.5 rounded text-[9px] font-extrabold shrink-0 border"
                  style={{
                    backgroundColor: `${theme.primary}1A`,
                    color: theme.primary,
                    borderColor: `${theme.primary}66`,
                  }}
                >
                  {CULTIVATOR_CLASS_INFO[player.cultivatorClass].displayName} ·{' '}
                  {CHARACTER_GENDER_LABELS[player.gender]}
                </span>
              </div>

              <div className="font-bold text-[#4a331d] tabular-nums truncate">
                Cảnh giới:{' '}
                <span className="text-[#0d6e8c]">
                  {derived.realmName} ({expPct.toFixed(1)}%)
                </span>
              </div>

              <div className="font-bold text-[#4a331d] tabular-nums">
                Sức mạnh: <span className="text-[#b45309]">{formatVN(player.sucManh)}</span>
              </div>

              <div className="grid grid-cols-2 gap-x-2 text-[10.5px] font-bold text-[#4a331d] tabular-nums">
                <span>
                  HP:{' '}
                  <span className="text-[#be123c]">
                    {formatVN(player.currentHp)}/{formatVN(derived.maxHp)}
                  </span>
                </span>
                <span>
                  Linh lực:{' '}
                  <span className="text-[#0369a1]">
                    {formatVN(player.currentKi)}/{formatVN(derived.maxKi)}
                  </span>
                </span>
              </div>

              <div className="text-[10.5px] font-bold text-[#5a4228] tabular-nums truncate">
                Giáp: {derived.totalDef} · Chí mạng: {derived.totalCritPercent}% · Đánh:{' '}
                {derived.totalAtk}
              </div>
            </div>
          </div>
        </div>

        {/* 3. 5 Tabs Row (matching Image 5 pill styling) */}
        <div className="px-2.5 pt-2 shrink-0">
          <div className="grid grid-cols-5 gap-1">
            <ParchmentTabButton
              label="Nhiệm vụ"
              selected={selectedTab === 0}
              onClick={() => setSelectedTab(0)}
            />
            <ParchmentTabButton
              label="Hành trang"
              selected={selectedTab === 1}
              onClick={() => setSelectedTab(1)}
            />
            <ParchmentTabButton
              label="Kỹ năng"
              selected={selectedTab === 2}
              onClick={() => setSelectedTab(2)}
            />
            <ParchmentTabButton
              label="Nâng cấp"
              selected={selectedTab === 3}
              onClick={() => setSelectedTab(3)}
            />
            <ParchmentTabButton
              label="Chức năng"
              selected={selectedTab === 4}
              onClick={() => setSelectedTab(4)}
            />
          </div>
        </div>

        {/* 4. Active Tab Content */}
        <div className="flex-1 min-h-0 px-2.5 py-2 overflow-hidden">
          {selectedTab === 0 && (
            <QuestAndOverviewTab
              player={player}
              quest={quest}
              onJumpToTab={(tab) => setSelectedTab(tab)}
            />
          )}

          {selectedTab === 1 && (
            <HanhTrangTab
              player={player}
              selection={selection}
              onSelect={setSelection}
              onEquipItem={(item) => {
                setSelection(null);
                onEquipItem(item);
              }}
              onUnequipSlot={(slot) => {
                setSelection(null);
                onUnequipSlot(slot);
              }}
              onDiscardItem={(item) => {
                if (item.quantity <= 1) setSelection(null);
                onDiscardItem(item);
              }}
              onUseConsumable={(item) => {
                if (item.quantity <= 1) setSelection(null);
                onUseConsumable(item);
              }}
            />
          )}

          {selectedTab === 2 && (
            <SkillLearningTab
              player={player}
              skills={skills}
              onLearnOrUpgradeSkill={onLearnOrUpgradeSkill}
            />
          )}

          {selectedTab === 3 && (
            <StatUpgradeTab player={player} onUpgradeStat={onUpgradeStat} />
          )}

          {selectedTab === 4 && (
            <FunctionsAndCloudTab
              player={player}
              accountEmail={accountEmail}
              isSaving={isSaving}
              lastSavedText={lastSavedText}
              onSaveNow={onSaveNow}
              onSignOut={onSignOut}
            />
          )}
        </div>

        {/* 5. Bottom Currency Bar (matching Image 5) */}
        <div className="h-9 bg-[#f4ead4] border-t border-[#cbb389] px-3 flex items-center justify-between text-[11px] font-extrabold tabular-nums shrink-0">
          <div className="flex items-center gap-1.5 text-[#92400e]">
            <Coins className="w-4 h-4 text-[#eab308]" />
            <span>{formatVN(player.linhThach)}</span>
          </div>
          <div className="flex items-center gap-1.5 text-[#0369a1]">
            <Gem className="w-4 h-4 text-[#0ea5e9]" />
            <span>{formatVN(player.khiVan)}</span>
          </div>
          <div className="flex items-center gap-1.5 text-[#b91c1c]">
            <Sparkles className="w-4 h-4 text-[#ef4444]" />
            <span>{formatVN(player.sucManh)}</span>
          </div>
        </div>
      </div>
    </div>
  );
};

const ParchmentTabButton: React.FC<{
  label: string;
  selected: boolean;
  onClick: () => void;
}> = ({ label, selected, onClick }) => (
  <button
    type="button"
    onClick={onClick}
    className={`h-7.5 rounded-lg px-1 text-[10px] sm:text-[10.5px] font-extrabold border transition-all cursor-pointer truncate ${
      selected
        ? 'bg-gradient-to-b from-[#73c9ec] to-[#3c9bc5] text-white border-[#2e7fa3] shadow-sm'
        : 'bg-gradient-to-b from-[#f5edd9] to-[#dfd0b1] text-[#5e4425] border-[#bfa67a] hover:brightness-97'
    }`}
  >
    {label}
  </button>
);

/* -------------------------------------------------------------------------- */
/* TAB 1: HÀNH TRANG (Equipment Showcase + 6-Column Bag Grid + 3 Actions)      */
/* -------------------------------------------------------------------------- */

function getItemVisuals(item?: GameItem | null, slotFallback?: EquipSlot) {
  const slot = item?.slot ?? slotFallback ?? null;
  if (item?.isConsumable) {
    return {
      icon: <FlaskConical className="w-5 h-5 text-[#0ea5e9]" />,
      bg: 'from-[#e0f2fe] to-[#bae6fd]',
      border: '#38bdf8',
    };
  }
  switch (slot) {
    case EquipSlot.VU_KHI:
      return {
        icon: <Sword className="w-5 h-5 text-[#0284c7]" />,
        bg: 'from-[#e0f2fe] to-[#bae6fd]',
        border: '#0ea5e9',
      };
    case EquipSlot.AO_GIAP:
      return {
        icon: <Shirt className="w-5 h-5 text-[#2563eb]" />,
        bg: 'from-[#dbeafe] to-[#bfdbfe]',
        border: '#3b82f6',
      };
    case EquipSlot.NGOC_BOI:
      return {
        icon: <Gem className="w-5 h-5 text-[#059669]" />,
        bg: 'from-[#d1fae5] to-[#a7f3d0]',
        border: '#10b981',
      };
    case EquipSlot.GIAY:
      return {
        icon: <Footprints className="w-5 h-5 text-[#d97706]" />,
        bg: 'from-[#fef3c7] to-[#fde68a]',
        border: '#f59e0b',
      };
    default:
      return {
        icon: <Sparkles className="w-5 h-5 text-[#7c3aed]" />,
        bg: 'from-[#ede9fe] to-[#ddd6fe]',
        border: '#8b5cf6',
      };
  }
}

function buildItemStatSummary(item: GameItem): string {
  const tags: string[] = [];
  if (item.healHp > 0) tags.push(`+${item.healHp} Máu`);
  if (item.healKi > 0) tags.push(`+${item.healKi} Linh Khí`);
  if (item.bonusAtk > 0) tags.push(`+${item.bonusAtk} Đánh`);
  if (item.bonusHp > 0) tags.push(`+${item.bonusHp} HP`);
  if (item.bonusKi > 0) tags.push(`+${item.bonusKi} KI`);
  if (item.bonusDef > 0) tags.push(`+${item.bonusDef} Giáp`);
  if (item.bonusCrit > 0) tags.push(`+${item.bonusCrit}% Chí mạng`);
  if (item.bonusSmKvPercent > 0) tags.push(`+${item.bonusSmKvPercent}% SM/KV`);
  return tags.join(' · ');
}

interface HanhTrangTabProps {
  player: PlayerState;
  selection: InventorySelection;
  onSelect: (sel: InventorySelection) => void;
  onEquipItem: (item: GameItem) => void;
  onUnequipSlot: (slot: EquipSlot) => void;
  onDiscardItem: (item: GameItem) => void;
  onUseConsumable: (item: GameItem) => void;
}

const HanhTrangTab: React.FC<HanhTrangTabProps> = ({
  player,
  selection,
  onSelect,
  onEquipItem,
  onUnequipSlot,
  onDiscardItem,
  onUseConsumable,
}) => {
  const spritePaths = getCharacterSpritePaths(player.cultivatorClass, player.gender);
  const firstPotion = player.bagItems.find((i) => i.isConsumable) ?? null;

  const selectedBagItem =
    selection?.kind === 'bag'
      ? player.bagItems.find((i) => i.id === selection.itemId) ?? null
      : null;
  const selectedEquippedItem =
    selection?.kind === 'equipped'
      ? player.equippedItems[selection.slot] ?? null
      : null;
  const inspectedItem = selectedBagItem ?? selectedEquippedItem;

  // Pad to 6-column grid rows (minimum 18 slots = 3 rows)
  const totalBagSlots = Math.max(18, Math.ceil(player.bagItems.length / 6) * 6);
  const bagSlots = Array.from({ length: totalBagSlots }, (_, i) => player.bagItems[i] ?? null);

  // Primary left button handler
  const handlePrimaryAction = () => {
    if (selectedBagItem) {
      if (selectedBagItem.isConsumable) onUseConsumable(selectedBagItem);
      else onEquipItem(selectedBagItem);
    } else if (selectedEquippedItem && selection?.kind === 'equipped') {
      onUnequipSlot(selection.slot);
    }
  };

  // Secondary center button handler
  const handleSecondaryAction = () => {
    if (selection?.kind === 'equipped' && selectedEquippedItem) {
      onUnequipSlot(selection.slot);
    } else if (firstPotion) {
      onUseConsumable(firstPotion);
    }
  };

  // Discard button handler
  const handleDiscardAction = () => {
    if (selectedBagItem) {
      onDiscardItem(selectedBagItem);
    }
  };

  const primaryLabel = selectedBagItem
    ? selectedBagItem.isConsumable
      ? 'Sử dụng'
      : 'Trang bị'
    : selectedEquippedItem
      ? 'Tháo đồ'
      : 'Sử dụng';

  const primaryEnabled = Boolean(selectedBagItem || selectedEquippedItem);

  const secondaryLabel =
    selection?.kind === 'equipped' && selectedEquippedItem
      ? 'Tháo trang bị'
      : firstPotion
        ? `Dùng đan (${firstPotion.quantity})`
        : 'Dùng đan';

  const secondaryEnabled = Boolean(
    (selection?.kind === 'equipped' && selectedEquippedItem) || firstPotion
  );

  return (
    <div className="h-full flex flex-col gap-1.5">
      {/* Upper Scenic Equipment Showcase (3 Left Slots + Cloud Character + 3 Right Slots) */}
      <div className="rounded-xl bg-gradient-to-b from-[#cbe9f7] via-[#e4f5fc] to-[#d0ebf7] border border-[#96bcd0] p-2 shadow-inner shrink-0">
        <div className="grid grid-cols-[1fr_92px_1fr] sm:grid-cols-[1fr_104px_1fr] items-center gap-1.5">
          {/* Left 3 Equipment Slots */}
          <div className="flex flex-col gap-1.5">
            <LockedEquipmentSlotRow label="Nón Tiên" hint="Sắp mở" />
            <ActiveEquipmentSlotRow
              slot={EquipSlot.AO_GIAP}
              item={player.equippedItems[EquipSlot.AO_GIAP]}
              selected={
                selection?.kind === 'equipped' && selection.slot === EquipSlot.AO_GIAP
              }
              onClick={() => {
                if (player.equippedItems[EquipSlot.AO_GIAP]) {
                  onSelect({ kind: 'equipped', slot: EquipSlot.AO_GIAP });
                }
              }}
            />
            <ActiveEquipmentSlotRow
              slot={EquipSlot.GIAY}
              item={player.equippedItems[EquipSlot.GIAY]}
              selected={selection?.kind === 'equipped' && selection.slot === EquipSlot.GIAY}
              onClick={() => {
                if (player.equippedItems[EquipSlot.GIAY]) {
                  onSelect({ kind: 'equipped', slot: EquipSlot.GIAY });
                }
              }}
            />
          </div>

          {/* Center Character Standing on Celestial Cloud */}
          <div className="relative h-[126px] flex flex-col items-center justify-end pointer-events-none">
            <img
              src={spritePaths.fullBody}
              alt={player.name}
              className="relative z-10 h-[102px] object-contain animate-float-gentle drop-shadow-[0_6px_10px_rgba(15,23,42,0.35)]"
            />
            <div className="relative -mt-3 w-20 h-6 rounded-full bg-gradient-to-b from-white via-[#eef8ff] to-[#bae6fd] border border-[#7dd3fc] shadow-md flex items-center justify-center">
              <div className="w-12 h-2.5 rounded-full bg-white/80 blur-[1px]" />
            </div>
          </div>

          {/* Right 3 Equipment Slots */}
          <div className="flex flex-col gap-1.5">
            <ActiveEquipmentSlotRow
              slot={EquipSlot.VU_KHI}
              item={player.equippedItems[EquipSlot.VU_KHI]}
              selected={
                selection?.kind === 'equipped' && selection.slot === EquipSlot.VU_KHI
              }
              onClick={() => {
                if (player.equippedItems[EquipSlot.VU_KHI]) {
                  onSelect({ kind: 'equipped', slot: EquipSlot.VU_KHI });
                }
              }}
            />
            <ActiveEquipmentSlotRow
              slot={EquipSlot.NGOC_BOI}
              item={player.equippedItems[EquipSlot.NGOC_BOI]}
              selected={
                selection?.kind === 'equipped' && selection.slot === EquipSlot.NGOC_BOI
              }
              onClick={() => {
                if (player.equippedItems[EquipSlot.NGOC_BOI]) {
                  onSelect({ kind: 'equipped', slot: EquipSlot.NGOC_BOI });
                }
              }}
            />
            <LockedEquipmentSlotRow label="Nhẫn Linh" hint="Sắp mở" />
          </div>
        </div>
      </div>

      {/* Middle 6-Column Bag Grid */}
      <div className="flex-1 min-h-0 rounded-xl bg-[#dce8ef] border border-[#9bb7c7] p-1.5 flex flex-col gap-1.5">
        <div className="flex-1 min-h-0 overflow-y-auto parchment-scroll pr-0.5">
          <div className="grid grid-cols-6 gap-1.5">
            {bagSlots.map((item, idx) => {
              if (!item) {
                return (
                  <div
                    key={`empty_${idx}`}
                    className="aspect-square rounded-lg bg-[#cbdbe5]/80 border border-[#b0c6d4]"
                  />
                );
              }
              const isSelected = selection?.kind === 'bag' && selection.itemId === item.id;
              const vis = getItemVisuals(item);
              return (
                <button
                  key={item.id}
                  type="button"
                  title={`${item.name}: ${item.description}`}
                  onClick={() => onSelect({ kind: 'bag', itemId: item.id })}
                  className={`relative aspect-square rounded-lg bg-gradient-to-b ${vis.bg} border-2 flex items-center justify-center cursor-pointer transition-transform active:scale-95 ${
                    isSelected
                      ? 'border-[#d97706] ring-2 ring-[#fbbf24] scale-[1.03]'
                      : 'border-[#9eb9c9] hover:border-[#4b8aa8]'
                  }`}
                >
                  {vis.icon}
                  <span className="absolute bottom-0.5 right-0.5 px-1 rounded bg-[#1e293b]/85 text-white text-[8.5px] font-extrabold leading-tight tabular-nums">
                    x{item.quantity}
                  </span>
                </button>
              );
            })}
          </div>
        </div>

        {/* Live Item Detail Strip */}
        <div className="rounded-lg bg-[#faf3e2] border border-[#c8b28d] px-2 py-1 min-h-[42px] flex flex-col justify-center shrink-0">
          {inspectedItem ? (
            <>
              <div className="flex items-center justify-between gap-2">
                <span className="text-[11px] font-extrabold text-[#9a3412] truncate">
                  {inspectedItem.name}
                  {inspectedItem.quantity > 1 ? ` (x${inspectedItem.quantity})` : ''}
                </span>
                {buildItemStatSummary(inspectedItem) && (
                  <span className="text-[9.5px] font-extrabold text-[#047857] shrink-0">
                    {buildItemStatSummary(inspectedItem)}
                  </span>
                )}
              </div>
              <p className="text-[9.5px] text-[#5c4328] truncate">
                {inspectedItem.description}
              </p>
            </>
          ) : (
            <p className="text-[10px] text-[#6d5336] text-center font-semibold">
              Chạm vào ô trang bị hoặc vật phẩm trong túi để xem chỉ số & thao tác.
            </p>
          )}
        </div>
      </div>

      {/* Bottom 3 Action Buttons (matching Image 5) */}
      <div className="grid grid-cols-3 gap-1.5 shrink-0">
        <button
          type="button"
          disabled={!primaryEnabled}
          onClick={handlePrimaryAction}
          className="h-9 rounded-xl bg-gradient-to-b from-[#6fe3b5] to-[#28a876] border border-[#1d7d57] text-[#052e1e] font-extrabold text-xs shadow-sm hover:brightness-105 active:scale-95 disabled:opacity-45 disabled:cursor-not-allowed cursor-pointer transition-all"
        >
          {primaryLabel}
        </button>

        <button
          type="button"
          disabled={!secondaryEnabled}
          onClick={handleSecondaryAction}
          className="h-9 rounded-xl bg-gradient-to-b from-[#fde08d] to-[#e6a637] border border-[#b47418] text-[#452406] font-extrabold text-xs shadow-sm hover:brightness-105 active:scale-95 disabled:opacity-45 disabled:cursor-not-allowed cursor-pointer transition-all"
        >
          {secondaryLabel}
        </button>

        <button
          type="button"
          disabled={!selectedBagItem}
          onClick={handleDiscardAction}
          className="h-9 rounded-xl bg-gradient-to-b from-[#fbc875] to-[#e8872a] border border-[#b85a10] text-[#4a1d04] font-extrabold text-xs shadow-sm hover:brightness-105 active:scale-95 disabled:opacity-45 disabled:cursor-not-allowed cursor-pointer flex items-center justify-center gap-1 transition-all"
        >
          <Trash2 className="w-3.5 h-3.5" />
          <span>Bỏ ra</span>
        </button>
      </div>
    </div>
  );
};

const ActiveEquipmentSlotRow: React.FC<{
  slot: EquipSlot;
  item?: GameItem;
  selected: boolean;
  onClick: () => void;
}> = ({ slot, item, selected, onClick }) => {
  const vis = getItemVisuals(item, slot);
  return (
    <button
      type="button"
      onClick={onClick}
      disabled={!item}
      className={`h-10 rounded-lg px-1.5 flex items-center gap-1.5 text-left transition-all ${
        item ? 'cursor-pointer hover:brightness-98' : 'cursor-default'
      } ${
        selected
          ? 'bg-[#fef6dc] border-2 border-[#d97706] shadow-sm'
          : 'bg-[#f8fcff]/85 border border-[#8db4c9]'
      }`}
    >
      <div
        className={`w-7.5 h-7.5 rounded-md bg-gradient-to-b ${
          item ? vis.bg : 'from-[#dce7ee] to-[#cbdbe5]'
        } border border-[#96b6c9] flex items-center justify-center shrink-0`}
      >
        {item ? vis.icon : <span className="text-[9px] text-[#7c95a6]">—</span>}
      </div>
      <div className="min-w-0 flex-1 leading-tight">
        <div className="text-[8.5px] font-bold text-[#5a798c] truncate">
          {EQUIP_SLOT_LABELS[slot]}
        </div>
        <div
          className={`text-[9.5px] truncate ${
            item ? 'font-extrabold text-[#2a1b0d]' : 'font-semibold text-[#7b93a3]'
          }`}
        >
          {item?.name ?? 'Trống'}
        </div>
      </div>
    </button>
  );
};

const LockedEquipmentSlotRow: React.FC<{ label: string; hint: string }> = ({
  label,
  hint,
}) => (
  <div className="h-10 rounded-lg px-1.5 flex items-center gap-1.5 bg-[#dbe8f0]/75 border border-[#a5bfd0] opacity-75">
    <div className="w-7.5 h-7.5 rounded-md bg-[#c5d6e2] border border-[#9db6c7] flex items-center justify-center shrink-0">
      <Lock className="w-3.5 h-3.5 text-[#5e788a]" />
    </div>
    <div className="min-w-0 flex-1 leading-tight">
      <div className="text-[8.5px] font-bold text-[#5a798c] truncate">{label}</div>
      <div className="text-[9px] font-semibold text-[#6e8696] truncate">{hint}</div>
    </div>
  </div>
);

/* -------------------------------------------------------------------------- */
/* TAB 0: NHIỆM VỤ & HỒ SƠ                                                    */
/* -------------------------------------------------------------------------- */

const QuestAndOverviewTab: React.FC<{
  player: PlayerState;
  quest: QuestState;
  onJumpToTab: (tab: number) => void;
}> = ({ player, quest, onJumpToTab }) => {
  const derived = getPlayerDerivedStats(player);
  const auraPct = Math.min(100, Math.max(0, (player.sucManh / AURA_UNLOCK_SUC_MANH) * 100));

  return (
    <div className="h-full overflow-y-auto parchment-scroll flex flex-col gap-2 pr-0.5">
      {/* Active Quest Card */}
      <div className="rounded-xl bg-[#fcf7eb] border border-[#c8b28d] p-2.5 flex flex-col gap-1">
        <div className="flex items-center gap-1.5 text-xs font-extrabold text-[#9a3412]">
          <Compass className="w-4 h-4 text-[#d97706]" />
          <span>Nhiệm vụ hiện tại: {getQuestTitle(quest.stage)}</span>
        </div>
        <p className="text-[11px] font-semibold text-[#4a331d] leading-snug">
          {getQuestObjectiveText(quest)}
        </p>
      </div>

      {/* Aura / Realm Progress */}
      <div className="rounded-xl bg-[#fcf7eb] border border-[#c8b28d] p-2.5 flex flex-col gap-1">
        <div className="flex items-center justify-between text-[11px] font-extrabold text-[#4a331d] tabular-nums">
          <span>Tiến độ Hào Quang Tu Tiên</span>
          <span className="text-[#b45309]">
            {formatVN(player.sucManh)} / {formatVN(AURA_UNLOCK_SUC_MANH)}
          </span>
        </div>
        <div className="w-full h-2 rounded-full bg-[#e2d4b7] overflow-hidden border border-[#cbb389]">
          <div
            className="h-full bg-gradient-to-r from-[#38bdf8] to-[#f59e0b]"
            style={{ width: `${auraPct}%` }}
          />
        </div>
        <span className="text-[10px] font-bold text-[#047857]">
          {derived.hasAura
            ? 'Đã khai mở Hào Quang Vô Thượng!'
            : 'Đánh quái & Boss để tăng Sức Mạnh khai mở Hào Quang.'}
        </span>
      </div>

      {/* Detailed Stats Grid */}
      <div className="rounded-xl bg-[#fcf7eb] border border-[#c8b28d] p-2.5 flex flex-col gap-1.5">
        <div className="text-[10.5px] font-extrabold text-[#9a3412]">CHỈ SỐ CHI TIẾT</div>
        <div className="grid grid-cols-2 gap-1.5 text-[10.5px]">
          <StatBox
            icon={<Heart className="w-3.5 h-3.5 text-[#e11d48]" />}
            label="Máu"
            value={`${formatVN(player.currentHp)}/${formatVN(derived.maxHp)}`}
            bonus={derived.bonusHp > 0 ? `+${derived.bonusHp}` : null}
          />
          <StatBox
            icon={<Sparkles className="w-3.5 h-3.5 text-[#0284c7]" />}
            label="Linh khí"
            value={`${formatVN(player.currentKi)}/${formatVN(derived.maxKi)}`}
            bonus={derived.bonusKi > 0 ? `+${derived.bonusKi}` : null}
          />
          <StatBox
            icon={<Zap className="w-3.5 h-3.5 text-[#d97706]" />}
            label="Sức đánh"
            value={`${derived.totalAtk}`}
            bonus={derived.bonusAtk > 0 ? `+${derived.bonusAtk}` : null}
          />
          <StatBox
            icon={<Shield className="w-3.5 h-3.5 text-[#059669]" />}
            label="Giáp"
            value={`${derived.totalDef}`}
            bonus={derived.bonusDef > 0 ? `+${derived.bonusDef}` : null}
          />
          <StatBox
            icon={<Star className="w-3.5 h-3.5 text-[#ea580c]" />}
            label="Chí mạng"
            value={`${derived.totalCritPercent}%`}
            bonus={derived.bonusCrit > 0 ? `+${derived.bonusCrit}%` : null}
          />
          <StatBox
            icon={<TrendingUp className="w-3.5 h-3.5 text-[#7c3aed]" />}
            label="Hiệu suất SM/KV"
            value={`+${derived.bonusSmKvPercent}%`}
            bonus={null}
          />
        </div>
      </div>

      <div className="grid grid-cols-3 gap-1.5">
        <button
          type="button"
          onClick={() => onJumpToTab(1)}
          className="h-8 rounded-lg bg-gradient-to-b from-[#6ec6eb] to-[#3c9bc5] border border-[#2e7fa3] text-white text-[10.5px] font-extrabold cursor-pointer"
        >
          Hành trang ({player.bagItems.length})
        </button>
        <button
          type="button"
          onClick={() => onJumpToTab(2)}
          className="h-8 rounded-lg bg-gradient-to-b from-[#6fe3b5] to-[#28a876] border border-[#1d7d57] text-[#052e1e] text-[10.5px] font-extrabold cursor-pointer"
        >
          Kỹ năng
        </button>
        <button
          type="button"
          onClick={() => onJumpToTab(3)}
          className="h-8 rounded-lg bg-gradient-to-b from-[#fde08d] to-[#e6a637] border border-[#b47418] text-[#452406] text-[10.5px] font-extrabold cursor-pointer"
        >
          Nâng cấp
        </button>
      </div>
    </div>
  );
};

const StatBox: React.FC<{
  icon: React.ReactNode;
  label: string;
  value: string;
  bonus: string | null;
}> = ({ icon, label, value, bonus }) => (
  <div className="rounded-lg bg-[#f3ead6] border border-[#d6c29d] px-2 py-1 flex items-center justify-between gap-1 tabular-nums">
    <div className="flex items-center gap-1 text-[#5c4328] font-bold">
      {icon}
      <span>{label}</span>
    </div>
    <div className="font-extrabold text-[#2a1b0d]">
      {value}
      {bonus && <span className="ml-1 text-[9px] text-[#059669]">({bonus})</span>}
    </div>
  </div>
);

/* -------------------------------------------------------------------------- */
/* TAB 2: KỸ NĂNG                                                             */
/* -------------------------------------------------------------------------- */

const SkillLearningTab: React.FC<{
  player: PlayerState;
  skills: SkillSlotInfo[];
  onLearnOrUpgradeSkill: (skillId: string) => void;
}> = ({ player, skills, onLearnOrUpgradeSkill }) => {
  const theme = getClassThemeColors(player.cultivatorClass, player.gender);

  return (
    <div className="h-full flex flex-col gap-1.5">
      <div className="rounded-xl bg-[#fcf7eb] border border-[#c8b28d] px-2.5 py-1.5 shrink-0">
        <div className="flex items-center gap-1.5 text-[11.5px] font-extrabold text-[#047857]">
          <BookOpen className="w-3.5 h-3.5" />
          <span>
            Bí Kíp Môn Phái · {CULTIVATOR_CLASS_INFO[player.cultivatorClass].displayName}
          </span>
        </div>
        <div className="text-[10px] font-semibold text-[#5c4328]">
          Dùng Sức Mạnh & Điểm Khí Vận để lĩnh ngộ hoặc thăng cấp chiêu thức
        </div>
      </div>

      <div className="flex-1 min-h-0 overflow-y-auto parchment-scroll flex flex-col gap-1.5 pr-0.5">
        {skills.map((skill) => {
          const upgradeCost = skill.isLocked
            ? skill.learnCostKhiVan
            : skill.learnCostKhiVan + skill.level * 100;
          const hasEnoughSm = !skill.isLocked || player.sucManh >= skill.requiredSucManh;
          const hasEnoughKv = player.khiVan >= upgradeCost;
          const isMax = skill.level >= skill.maxLevel;
          const canLearnOrUpgrade = !isMax && hasEnoughSm && hasEnoughKv;

          return (
            <div
              key={skill.id}
              className="rounded-xl bg-[#fcf7eb] border border-[#cbb389] px-2.5 py-1.5 flex items-center gap-2"
            >
              <div
                className="w-10 h-10 rounded-xl flex items-center justify-center shrink-0 border"
                style={{
                  backgroundColor: skill.isLocked ? '#e7decb' : `${theme.primary}1A`,
                  borderColor: skill.isLocked ? '#bda884' : theme.primary,
                }}
              >
                {skill.isLocked ? (
                  <Lock className="w-4 h-4 text-[#7c6244]" />
                ) : skill.id.endsWith('1') ? (
                  <img
                    src="/assets/game/icon_skill_1_gold.png"
                    alt={skill.name}
                    className="w-8 h-8 object-contain"
                  />
                ) : skill.isShieldBuff ? (
                  <Shield className="w-5 h-5 text-[#059669]" />
                ) : (
                  <Flame className="w-5 h-5" style={{ color: theme.primary }} />
                )}
              </div>

              <div className="min-w-0 flex-1 flex flex-col gap-0.5">
                <div className="flex items-center justify-between gap-2">
                  <span className="text-xs font-extrabold text-[#0369a1] truncate">
                    {skill.name}
                  </span>
                  <span className="text-[10px] font-bold text-[#9a3412] shrink-0">
                    {skill.isLocked ? 'Chưa học' : `Cấp ${skill.level}/${skill.maxLevel}`}
                  </span>
                </div>

                <p className="text-[9.5px] text-[#5c4328] leading-tight line-clamp-2">
                  {skill.description}
                </p>

                {skill.isLocked ? (
                  <div
                    className={`text-[9.5px] font-bold ${
                      hasEnoughSm && hasEnoughKv ? 'text-[#047857]' : 'text-[#b91c1c]'
                    }`}
                  >
                    Cần: {formatVN(skill.requiredSucManh)} SM · {formatVN(upgradeCost)} KV
                  </div>
                ) : (
                  <div className="flex items-center gap-1.5 pt-0.5">
                    <span className="text-[9px] font-bold text-[#047857] shrink-0">
                      Thành thạo:
                    </span>
                    <div className="flex-1 h-1.5 rounded-full bg-[#dfd1b4] overflow-hidden">
                      <div
                        className="h-full bg-[#10b981]"
                        style={{
                          width: `${Math.min(100, Math.max(0, skill.masteryPercent))}%`,
                        }}
                      />
                    </div>
                    <span className="text-[9px] font-bold text-[#3d2914] tabular-nums shrink-0">
                      {skill.masteryPercent}%
                    </span>
                  </div>
                )}
              </div>

              <button
                type="button"
                disabled={!canLearnOrUpgrade}
                onClick={() => onLearnOrUpgradeSkill(skill.id)}
                className={`h-8 px-2.5 rounded-lg text-[10px] font-extrabold cursor-pointer disabled:opacity-45 disabled:cursor-not-allowed shrink-0 whitespace-nowrap ${
                  skill.isLocked
                    ? 'bg-gradient-to-b from-[#6fe3b5] to-[#28a876] border border-[#1d7d57] text-[#052e1e]'
                    : 'bg-gradient-to-b from-[#fde08d] to-[#e6a637] border border-[#b47418] text-[#452406]'
                }`}
              >
                {isMax ? 'Tối đa' : skill.isLocked ? 'Học' : `+Cấp (${upgradeCost})`}
              </button>
            </div>
          );
        })}
      </div>
    </div>
  );
};

/* -------------------------------------------------------------------------- */
/* TAB 3: NÂNG CẤP CHỈ SỐ                                                     */
/* -------------------------------------------------------------------------- */

const StatUpgradeTab: React.FC<{
  player: PlayerState;
  onUpgradeStat: (stat: StatUpgradeType, times: number) => void;
}> = ({ player, onUpgradeStat }) => {
  const derived = getPlayerDerivedStats(player);

  return (
    <div className="h-full flex flex-col gap-1.5">
      <div className="rounded-xl bg-[#fcf7eb] border border-[#c8b28d] px-2.5 py-1.5 shrink-0">
        <div className="text-xs font-extrabold text-[#0369a1] tabular-nums">
          Điểm Khí Vận hiện có: {formatVN(player.khiVan)}
        </div>
        <div className="text-[10px] font-semibold text-[#5c4328]">
          1 Sức Đánh = 1 Sức Mạnh & 1 Khí Vận (+{derived.bonusSmKvPercent}% từ trang bị)
        </div>
      </div>

      <div className="flex-1 min-h-0 overflow-y-auto parchment-scroll flex flex-col gap-1.5 pr-0.5">
        {STAT_UPGRADE_LIST.map((stat) => {
          let currentValue = '';
          if (stat.id === StatUpgradeType.HP) currentValue = `${derived.maxHp}`;
          else if (stat.id === StatUpgradeType.KI) currentValue = `${derived.maxKi}`;
          else if (stat.id === StatUpgradeType.ATK) currentValue = `${derived.totalAtk}`;
          else if (stat.id === StatUpgradeType.DEF) currentValue = `${derived.totalDef}`;
          else currentValue = `${derived.totalCritPercent}%`;

          const notCapped = stat.id !== StatUpgradeType.CRIT || player.baseCritPercent < 100;
          const canAffordOne = player.khiVan >= stat.costPerStep && notCapped;
          const canAffordTen = player.khiVan >= stat.costPerStep * 10 && notCapped;

          return (
            <div
              key={stat.id}
              className="rounded-xl bg-[#fcf7eb] border border-[#cbb389] px-2.5 py-1.5 flex items-center justify-between gap-2"
            >
              <div className="min-w-0 flex-1">
                <div className="text-[11.5px] font-extrabold text-[#2a1b0d] tabular-nums">
                  {stat.label}: {currentValue}
                </div>
                <div className="text-[9.5px] font-semibold text-[#5c4328]">
                  {stat.bonusDesc} · {stat.costPerStep} Khí Vận
                </div>
              </div>

              <div className="flex items-center gap-1 shrink-0">
                <button
                  type="button"
                  disabled={!canAffordOne}
                  onClick={() => onUpgradeStat(stat.id, 1)}
                  className="h-8 px-2.5 rounded-lg bg-gradient-to-b from-[#fde08d] to-[#e6a637] border border-[#b47418] text-[#452406] text-[10.5px] font-extrabold flex items-center gap-1 cursor-pointer disabled:opacity-45 disabled:cursor-not-allowed"
                >
                  <PlusCircle className="w-3 h-3" />
                  <span>+1</span>
                </button>
                <button
                  type="button"
                  disabled={!canAffordTen}
                  onClick={() => onUpgradeStat(stat.id, 10)}
                  className="h-8 px-2.5 rounded-lg bg-gradient-to-b from-[#73c9ec] to-[#3c9bc5] border border-[#2e7fa3] text-white text-[10.5px] font-extrabold cursor-pointer disabled:opacity-45 disabled:cursor-not-allowed"
                >
                  +10
                </button>
              </div>
            </div>
          );
        })}
      </div>
    </div>
  );
};

/* -------------------------------------------------------------------------- */
/* TAB 4: CHỨC NĂNG & ĐỒNG BỘ                                                 */
/* -------------------------------------------------------------------------- */

const FunctionsAndCloudTab: React.FC<{
  player: PlayerState;
  accountEmail: string | null;
  isSaving: boolean;
  lastSavedText: string | null;
  onSaveNow: () => void;
  onSignOut: () => void;
}> = ({ player, accountEmail, isSaving, lastSavedText, onSaveNow, onSignOut }) => (
  <div className="h-full overflow-y-auto parchment-scroll flex flex-col gap-2 pr-0.5">
    <div className="rounded-xl bg-[#fcf7eb] border border-[#c8b28d] p-3 flex flex-col gap-2">
      <div className="flex items-center gap-2 text-xs font-extrabold text-[#0369a1]">
        <Cloud className="w-4 h-4" />
        <span>Lưu Trữ & Đồng Bộ Tài Khoản</span>
      </div>
      <div className="text-[11px] font-semibold text-[#4a331d] space-y-1">
        <div>
          Tài khoản:{' '}
          <span className="font-extrabold">
            {accountEmail ?? 'Chơi cục bộ (Trình duyệt)'}
          </span>
        </div>
        <div>
          Nhân vật: <span className="font-extrabold">{player.name}</span> ·{' '}
          {CULTIVATOR_CLASS_INFO[player.cultivatorClass].displayName} (
          {CHARACTER_GENDER_LABELS[player.gender]})
        </div>
        <div>
          Trạng thái:{' '}
          <span className="font-bold text-[#047857]">
            {isSaving ? 'Đang lưu...' : lastSavedText ?? 'Tự động lưu'}
          </span>
        </div>
      </div>

      <div className="grid grid-cols-2 gap-2 pt-1">
        <button
          type="button"
          disabled={isSaving}
          onClick={onSaveNow}
          className="h-9 rounded-xl bg-gradient-to-b from-[#6fe3b5] to-[#28a876] border border-[#1d7d57] text-[#052e1e] font-extrabold text-xs flex items-center justify-center gap-1.5 cursor-pointer disabled:opacity-50"
        >
          <Save className="w-3.5 h-3.5" />
          <span>Lưu ngay</span>
        </button>
        <button
          type="button"
          onClick={onSignOut}
          className="h-9 rounded-xl bg-gradient-to-b from-[#fca5a5] to-[#dc2626] border border-[#991b1b] text-white font-extrabold text-xs cursor-pointer"
        >
          Đăng xuất
        </button>
      </div>
    </div>

    <div className="rounded-xl bg-[#fcf7eb] border border-[#c8b28d] p-3 text-[10.5px] font-semibold text-[#5c4328] space-y-1">
      <div className="font-extrabold text-[#9a3412]">PHÍM TẮT ĐIỀU KHIỂN (PC)</div>
      <div>• A / D hoặc Mũi tên Trái / Phải: Di chuyển</div>
      <div>• W / Mũi tên Lên / Space: Nhảy & Giữ để Ngự Không bay</div>
      <div>• J / Enter: Đánh thường · Phím 1–4: Thi triển Kỹ năng</div>
      <div>• E: Nói chuyện Sư Phụ / Vào Cổng · H: Dùng Đan · P: Mở Bảng</div>
    </div>
  </div>
);

/* -------------------------------------------------------------------------- */
/* NPC DIALOG MODAL                                                           */
/* -------------------------------------------------------------------------- */

interface NpcQuestDialogModalProps {
  dialog: NpcDialogData;
  onConfirm: () => void;
  onDismiss: () => void;
}

export const NpcQuestDialogModal: React.FC<NpcQuestDialogModalProps> = ({
  dialog,
  onConfirm,
  onDismiss,
}) => {
  return (
    <div
      className="fixed inset-0 z-50 flex items-center justify-center bg-black/55 p-4"
      onClick={onDismiss}
    >
      <div
        role="dialog"
        aria-label={dialog.npcName}
        onClick={(e) => e.stopPropagation()}
        className="w-full max-w-[500px] rounded-[18px] bg-[#0b1628] border-[1.5px] border-[#fbbf24]/85 p-4 shadow-2xl flex flex-col gap-3"
      >
        <div>
          <h3 className="text-base font-extrabold text-[#fbbf24] font-display-xianxia">
            {dialog.npcName}
          </h3>
          <p className="text-[11px] font-semibold text-[#38bdf8]">{dialog.npcTitle}</p>
        </div>

        <p className="text-sm text-slate-100 leading-relaxed">{dialog.message}</p>

        <div className="flex items-center justify-end gap-2.5 pt-1">
          <button
            type="button"
            onClick={onDismiss}
            className="h-10 px-4 rounded-xl border border-slate-500/50 text-slate-300 hover:text-white hover:bg-white/5 text-xs font-semibold cursor-pointer"
          >
            Đóng
          </button>
          <button
            type="button"
            onClick={onConfirm}
            className="h-10 px-4 rounded-xl bg-[#fbbf24] hover:bg-[#fcd34d] text-[#07101f] text-xs font-extrabold cursor-pointer whitespace-nowrap"
          >
            {dialog.primaryActionLabel}
          </button>
        </div>
      </div>
    </div>
  );
};

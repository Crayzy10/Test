import React, { useCallback, useEffect, useRef, useState } from 'react';
import {
  Backpack,
  BookOpen,
  Lock,
  Map as MapIcon,
  Menu,
  MessageSquare,
  Music,
  PanelLeftClose,
  Pill,
  RefreshCw,
  Shield,
  TrendingUp,
  User,
  Volume2,
  VolumeX,
  Zap,
} from 'lucide-react';
import { getCharacterSpritePaths, getClassThemeColors } from '../game/characterSprites';
import {
  CultivatorClass,
  formatVN,
  GAME_MAP_INFO,
  GameMapId,
  GameUiState,
  getPlayerDerivedStats,
  getQuestObjectiveText,
  getQuestTitle,
  SkillSlotInfo,
} from '../game/types';

interface GameHudOverlayProps {
  state: GameUiState;
  onOpenProfile: () => void;
  onOpenUpgrade: () => void;
  onOpenInventory: () => void;
  onOpenSkills: () => void;
  onToggleQuest: () => void;
  onSwitchMap: (targetMap: GameMapId) => void;
  onMoveLeftChanged: (held: boolean) => void;
  onMoveRightChanged: (held: boolean) => void;
  onFlyHeldChanged: (held: boolean) => void;
  onAttack: () => void;
  onUseSkillSlot: (slotIndex: number) => void;
  onLockedSkillClick: (skill: SkillSlotInfo) => void;
  onInteract: () => void;
  onUsePotion: () => void;
  onToggleSound: () => void;
  onToggleMusic: () => void;
}

export const GameHudOverlay: React.FC<GameHudOverlayProps> = ({
  state,
  onOpenProfile,
  onOpenUpgrade,
  onOpenInventory,
  onOpenSkills,
  onToggleQuest,
  onSwitchMap,
  onMoveLeftChanged,
  onMoveRightChanged,
  onFlyHeldChanged,
  onAttack,
  onUseSkillSlot,
  onLockedSkillClick,
  onInteract,
  onUsePotion,
  onToggleSound,
  onToggleMusic,
}) => {
  const [topBarCompact, setTopBarCompact] = useState(false);
  const classAccent = getClassThemeColors(
    state.player.cultivatorClass,
    state.player.gender
  ).primary;
  const potionCount =
    state.player.bagItems.find((i) => i.isConsumable)?.quantity ?? 0;

  let interactLabel: string | null = null;
  if (state.nearPortal && state.portalDestination === GameMapId.NUI_PHONG_CHAU) {
    interactLabel = 'Vào Núi Phong Châu';
  } else if (state.nearPortal && state.portalDestination === GameMapId.QUY_VUC) {
    interactLabel = 'Tiến Vào Quỷ Vực';
  } else if (state.nearPortal && state.portalDestination === GameMapId.TIEN_GIA) {
    interactLabel = 'Về Tiên Gia';
  } else if (state.nearNpc) {
    interactLabel = 'Nói chuyện Sư Phụ';
  } else if (state.nearShrine) {
    interactLabel = 'Hồi Phục Tiên Tuyền';
  }

  const handleQuickTeleport = () => {
    const nextMap =
      state.currentMap === GameMapId.TIEN_GIA
        ? GameMapId.NUI_PHONG_CHAU
        : state.currentMap === GameMapId.NUI_PHONG_CHAU
          ? GameMapId.QUY_VUC
          : GameMapId.TIEN_GIA;
    onSwitchMap(nextMap);
  };

  return (
    <div className="pointer-events-none absolute inset-0 z-20 flex flex-col justify-between p-2.5 sm:p-3.5 select-none">
      {/* TOP BAR */}
      <div className="flex items-start justify-between gap-2">
        {/* Top-Left: Profile Card + Collapsible Quick Menu */}
        <div className="pointer-events-auto flex items-start gap-1.5 sm:gap-2">
          <PlayerProfileHudCard
            state={state}
            accent={classAccent}
            onClick={onOpenProfile}
          />

          <div className="flex flex-col gap-1">
            <div className="flex items-center gap-1">
              <button
                type="button"
                onClick={() => setTopBarCompact((prev) => !prev)}
                aria-label={topBarCompact ? 'Mở thanh chức năng' : 'Thu gọn thanh chức năng'}
                title={topBarCompact ? 'Mở thanh chức năng' : 'Thu gọn thanh chức năng'}
                className="w-8.5 h-8.5 rounded-[9px] bg-[#0b172a]/88 border border-[#fbbf24]/65 flex items-center justify-center text-[#fbbf24] hover:bg-[#11223d] transition-colors cursor-pointer"
              >
                {topBarCompact ? (
                  <Menu className="w-4.5 h-4.5" />
                ) : (
                  <PanelLeftClose className="w-4.5 h-4.5" />
                )}
              </button>

              {!topBarCompact && (
                <>
                  <MapChipButton
                    currentMap={state.currentMap}
                    onQuickTeleport={handleQuickTeleport}
                  />
                  <HudAudioChip
                    active={state.soundEnabled}
                    label={state.soundEnabled ? 'Tắt hiệu ứng âm thanh' : 'Bật hiệu ứng âm thanh'}
                    onClick={onToggleSound}
                    icon={
                      state.soundEnabled ? (
                        <Volume2 className="w-4 h-4" />
                      ) : (
                        <VolumeX className="w-4 h-4" />
                      )
                    }
                  />
                  <HudAudioChip
                    active={state.musicEnabled}
                    label={state.musicEnabled ? 'Tắt nhạc nền' : 'Bật nhạc nền'}
                    onClick={onToggleMusic}
                    icon={<Music className="w-4 h-4" />}
                    crossed={!state.musicEnabled}
                  />
                </>
              )}
            </div>

            {!topBarCompact && (
              <QuickCultivationChips
                onOpenUpgrade={onOpenUpgrade}
                onOpenInventory={onOpenInventory}
                onOpenSkills={onOpenSkills}
              />
            )}
          </div>
        </div>

        {/* Top-Right: Collapsible Quest Tracker */}
        <div className="pointer-events-auto">
          <CollapsibleQuestTracker state={state} onToggle={onToggleQuest} />
        </div>
      </div>

      {/* TOP-CENTER TRANSIENT NOTICE BANNER */}
      {state.bannerMessage && (
        <div className="pointer-events-none absolute top-18 left-1/2 -translate-x-1/2 z-30 max-w-[90vw]">
          <div className="px-3.5 py-1.5 rounded-xl bg-[#0b172a]/90 border border-[#fbbf24]/75 text-[#fbbf24] text-xs font-semibold shadow-lg text-center backdrop-blur-xs">
            {state.bannerMessage}
          </div>
        </div>
      )}

      {/* BOTTOM CONTROLS */}
      <div className="flex items-end justify-between gap-2">
        {/* Bottom-Left: Yin-Yang D-Pad */}
        <div className="pointer-events-auto">
          <MovementControlCluster
            accent={classAccent}
            onMoveLeftChanged={onMoveLeftChanged}
            onMoveRightChanged={onMoveRightChanged}
            onFlyHeldChanged={onFlyHeldChanged}
          />
        </div>

        {/* Bottom-Right: Contextual Interact + Quick Potion + 4 Skills + Attack */}
        <div className="pointer-events-auto flex flex-col items-end gap-2">
          <div className="flex items-center gap-2">
            {interactLabel && (
              <button
                type="button"
                onClick={onInteract}
                className="min-h-10 px-3 py-2 rounded-xl bg-[#fbbf24] hover:bg-[#fcd34d] active:scale-95 text-[#07101f] font-bold text-xs flex items-center gap-1.5 shadow-lg transition-all cursor-pointer whitespace-nowrap"
              >
                <MessageSquare className="w-4 h-4 shrink-0" />
                <span>{interactLabel}</span>
              </button>
            )}

            <button
              type="button"
              onClick={onUsePotion}
              className="min-h-10 px-2.5 py-1.5 rounded-xl bg-[#0b172a]/90 border border-[#34d399]/70 hover:bg-[#11223d] active:scale-95 text-slate-100 font-bold text-[11px] flex items-center gap-1.5 shadow-md transition-all cursor-pointer whitespace-nowrap"
            >
              <Pill className="w-4 h-4 text-[#34d399] shrink-0" />
              <span>Đan ({potionCount})</span>
            </button>
          </div>

          <div className="flex items-end gap-1.5 sm:gap-2">
            {state.lockedSkills.map((skill, idx) => {
              const cdMs =
                state.skillCooldownsMs[idx] ??
                (idx === 0 ? state.skill1CooldownMs : 0);
              const maxCdMs =
                state.skillMaxCooldownsMs[idx] ??
                (idx === 0 ? state.skill1MaxCooldownMs : 12_000);

              if (!skill.isLocked && idx === 0) {
                return (
                  <Skill1ActionButton
                    key={skill.id}
                    skill={skill}
                    cooldownMs={cdMs}
                    maxCooldownMs={maxCdMs}
                    onClick={() => onUseSkillSlot(0)}
                  />
                );
              }
              if (!skill.isLocked) {
                return (
                  <UnlockedExtraSkillButton
                    key={skill.id}
                    skill={skill}
                    accent={classAccent}
                    cooldownMs={cdMs}
                    maxCooldownMs={maxCdMs}
                    onClick={() => onUseSkillSlot(idx)}
                  />
                );
              }
              return (
                <LockedSkillSlotButton
                  key={skill.id}
                  skill={skill}
                  onClick={() => onLockedSkillClick(skill)}
                />
              );
            })}

            <button
              type="button"
              onClick={onAttack}
              aria-label="Đánh thường"
              title="Đánh thường (J / Enter)"
              className="w-[68px] h-[68px] sm:w-[76px] sm:h-[76px] ml-1 rounded-full active:scale-92 transition-transform cursor-pointer shrink-0 focus:outline-none"
            >
              <img
                src="/assets/game/icon_attack_round.png"
                alt="Đánh thường"
                draggable={false}
                className="w-full h-full object-contain drop-shadow-[0_4px_12px_rgba(0,0,0,0.65)]"
              />
            </button>
          </div>
        </div>
      </div>
    </div>
  );
};

interface PlayerProfileHudCardProps {
  state: GameUiState;
  accent: string;
  onClick: () => void;
}

const PlayerProfileHudCard: React.FC<PlayerProfileHudCardProps> = ({
  state,
  accent,
  onClick,
}) => {
  const player = state.player;
  const derived = getPlayerDerivedStats(player);
  const portraitSrc = getCharacterSpritePaths(player.cultivatorClass, player.gender).portrait;
  const hpPct = Math.min(100, Math.max(0, (player.currentHp / Math.max(1, derived.maxHp)) * 100));
  const kiPct = Math.min(100, Math.max(0, (player.currentKi / Math.max(1, derived.maxKi)) * 100));
  const classNameLabel =
    player.cultivatorClass === CultivatorClass.KIEM_TU ? 'Kiếm Tu' : 'Ma Tu';

  return (
    <button
      type="button"
      onClick={onClick}
      className="rounded-[14px] bg-[#0b172a]/88 px-2 py-1.5 flex items-center gap-2 text-left shadow-lg hover:bg-[#10203a] transition-colors cursor-pointer"
      style={{ border: `1.5px solid ${accent}BF` }}
    >
      <div className="relative shrink-0">
        <img
          src={portraitSrc}
          alt="Hồ sơ nhân vật"
          className="w-10.5 h-10.5 rounded-full object-cover object-top border-2 border-[#fbbf24] bg-[#0e1d35]"
        />
        <span
          className="absolute -bottom-0.5 -right-0.5 px-1 py-0.5 rounded-md text-[8.5px] font-extrabold text-[#07101f] leading-none"
          style={{ backgroundColor: accent }}
        >
          C.{player.level}
        </span>
      </div>

      <div className="w-[128px] sm:w-[138px] flex flex-col gap-0.5">
        <div className="flex items-center justify-between gap-1">
          <span className="text-[11px] font-bold text-[#fbbf24] truncate">
            {classNameLabel}
          </span>
          <span className="inline-flex items-center gap-0.5 text-[10px] font-semibold text-[#38bdf8] shrink-0">
            <User className="w-2.5 h-2.5" />
            <span>Hồ sơ</span>
          </span>
        </div>

        <HudStatBar
          label="HP"
          valueText={`${player.currentHp}/${derived.maxHp}`}
          pct={hpPct}
          barColor="#e11d48"
        />
        <HudStatBar
          label="KI"
          valueText={`${player.currentKi}/${derived.maxKi}`}
          pct={kiPct}
          barColor="#38bdf8"
        />

        <span className="text-[9px] font-semibold text-[#fbbf24]/90 truncate tabular-nums">
          {derived.realmName} · SM {formatVN(player.sucManh)}
        </span>
      </div>
    </button>
  );
};

interface HudStatBarProps {
  label: string;
  valueText: string;
  pct: number;
  barColor: string;
}

const HudStatBar: React.FC<HudStatBarProps> = ({ label, valueText, pct, barColor }) => (
  <div className="relative w-full h-3.5 rounded-md bg-slate-800 border border-white/20 overflow-hidden">
    <div
      className="h-full transition-[width] duration-150"
      style={{ width: `${pct}%`, backgroundColor: barColor }}
    />
    <div className="absolute inset-0 px-1.5 flex items-center justify-between text-[8.5px] leading-none text-white tabular-nums">
      <span className="font-extrabold">{label}</span>
      <span className="font-bold">{valueText}</span>
    </div>
  </div>
);

interface MapChipButtonProps {
  currentMap: GameMapId;
  onQuickTeleport: () => void;
}

const MapChipButton: React.FC<MapChipButtonProps> = ({ currentMap, onQuickTeleport }) => {
  const mapAccent =
    currentMap === GameMapId.TIEN_GIA
      ? '#38bdf8'
      : currentMap === GameMapId.NUI_PHONG_CHAU
        ? '#a855f7'
        : '#ef4444';
  const nextLabel =
    currentMap === GameMapId.TIEN_GIA
      ? 'Qua Phong Châu'
      : currentMap === GameMapId.NUI_PHONG_CHAU
        ? 'Vào Quỷ Vực'
        : 'Về Tiên Gia';

  return (
    <button
      type="button"
      onClick={onQuickTeleport}
      className="h-8.5 px-2 rounded-[9px] bg-[#0b172a]/88 flex items-center gap-1.5 text-left hover:bg-[#11223d] transition-colors cursor-pointer"
      style={{ border: `1px solid ${mapAccent}A6` }}
    >
      <MapIcon className="w-3.5 h-3.5 shrink-0" style={{ color: mapAccent }} />
      <div className="leading-tight">
        <div className="text-[9.5px] font-bold text-slate-100 whitespace-nowrap">
          {GAME_MAP_INFO[currentMap].mapName}
        </div>
        <div className="flex items-center gap-0.5 text-[8px] font-semibold text-[#fbbf24] whitespace-nowrap">
          <RefreshCw className="w-2.5 h-2.5" />
          <span>{nextLabel}</span>
        </div>
      </div>
    </button>
  );
};

interface HudAudioChipProps {
  active: boolean;
  label: string;
  onClick: () => void;
  icon: React.ReactNode;
  crossed?: boolean;
}

const HudAudioChip: React.FC<HudAudioChipProps> = ({
  active,
  label,
  onClick,
  icon,
  crossed,
}) => (
  <button
    type="button"
    onClick={onClick}
    aria-label={label}
    title={label}
    className={`relative w-8.5 h-8.5 rounded-[9px] bg-[#0b172a]/88 flex items-center justify-center transition-colors cursor-pointer hover:bg-[#11223d] ${
      active
        ? 'border border-[#fbbf24]/70 text-[#fbbf24]'
        : 'border border-slate-500/45 text-slate-400'
    }`}
  >
    {icon}
    {crossed && (
      <span className="absolute w-4.5 h-0.5 bg-rose-400 rotate-45 rounded-full pointer-events-none" />
    )}
  </button>
);

interface QuickCultivationChipsProps {
  onOpenUpgrade: () => void;
  onOpenInventory: () => void;
  onOpenSkills: () => void;
}

const QuickCultivationChips: React.FC<QuickCultivationChipsProps> = ({
  onOpenUpgrade,
  onOpenInventory,
  onOpenSkills,
}) => (
  <div className="flex items-center gap-1">
    <button
      type="button"
      onClick={onOpenUpgrade}
      className="h-7.5 px-2 rounded-lg bg-[#0b172a]/88 border border-[#fbbf24]/60 hover:bg-[#11223d] flex items-center gap-1 text-[9.5px] font-bold text-slate-100 cursor-pointer whitespace-nowrap"
    >
      <TrendingUp className="w-3 h-3 text-[#fbbf24]" />
      <span>Nâng Cấp</span>
    </button>
    <button
      type="button"
      onClick={onOpenInventory}
      className="h-7.5 px-2 rounded-lg bg-[#0b172a]/88 border border-[#38bdf8]/60 hover:bg-[#11223d] flex items-center gap-1 text-[9.5px] font-bold text-slate-100 cursor-pointer whitespace-nowrap"
    >
      <Backpack className="w-3 h-3 text-[#38bdf8]" />
      <span>Túi Đồ</span>
    </button>
    <button
      type="button"
      onClick={onOpenSkills}
      className="h-7.5 px-2 rounded-lg bg-[#0b172a]/88 border border-[#4ade80]/65 hover:bg-[#11223d] flex items-center gap-1 text-[9.5px] font-bold text-slate-100 cursor-pointer whitespace-nowrap"
    >
      <BookOpen className="w-3 h-3 text-[#4ade80]" />
      <span>Kỹ Năng</span>
    </button>
  </div>
);

interface CollapsibleQuestTrackerProps {
  state: GameUiState;
  onToggle: () => void;
}

const CollapsibleQuestTracker: React.FC<CollapsibleQuestTrackerProps> = ({
  state,
  onToggle,
}) => {
  const title = getQuestTitle(state.quest.stage);
  const objective = getQuestObjectiveText(state.quest);

  return (
    <button
      type="button"
      onClick={onToggle}
      className={`text-left rounded-xl bg-[#0b172a]/88 border border-[#fbbf24]/60 px-2.5 py-1.5 hover:bg-[#11223d] transition-colors cursor-pointer shadow-md ${
        state.quest.isMinimized ? 'max-w-[175px]' : 'max-w-[230px] sm:max-w-[260px]'
      }`}
    >
      <div className="flex items-center justify-between gap-2">
        <span className="text-[10px] font-extrabold text-[#fbbf24] truncate">
          {state.quest.isMinimized ? `NV: ${title}` : title}
        </span>
        <span className="text-[9px] font-bold text-slate-300 shrink-0">
          {state.quest.isMinimized ? '▼' : '▲'}
        </span>
      </div>
      {!state.quest.isMinimized && (
        <p className="mt-0.5 text-[9.5px] leading-snug text-slate-200">{objective}</p>
      )}
    </button>
  );
};

interface MovementControlClusterProps {
  accent: string;
  onMoveLeftChanged: (held: boolean) => void;
  onMoveRightChanged: (held: boolean) => void;
  onFlyHeldChanged: (held: boolean) => void;
}

const MovementControlCluster: React.FC<MovementControlClusterProps> = ({
  accent,
  onMoveLeftChanged,
  onMoveRightChanged,
  onFlyHeldChanged,
}) => {
  const padRef = useRef<HTMLDivElement | null>(null);
  const activePointerIdRef = useRef<number | null>(null);
  const activeDirRef = useRef({ left: false, right: false, up: false, down: false });

  const [thumbOffset, setThumbOffset] = useState({ x: 0, y: 0 });
  const [activeDirs, setActiveDirs] = useState({
    left: false,
    right: false,
    up: false,
    down: false,
  });

  const releaseAll = useCallback(() => {
    activePointerIdRef.current = null;
    if (activeDirRef.current.left) onMoveLeftChanged(false);
    if (activeDirRef.current.right) onMoveRightChanged(false);
    if (activeDirRef.current.up) onFlyHeldChanged(false);
    activeDirRef.current = { left: false, right: false, up: false, down: false };
    setActiveDirs({ left: false, right: false, up: false, down: false });
    setThumbOffset({ x: 0, y: 0 });
  }, [onFlyHeldChanged, onMoveLeftChanged, onMoveRightChanged]);

  useEffect(() => {
    const onWindowBlur = () => releaseAll();
    window.addEventListener('blur', onWindowBlur);
    return () => {
      window.removeEventListener('blur', onWindowBlur);
      releaseAll();
    };
  }, [releaseAll]);

  const applyPointerPosition = (clientX: number, clientY: number) => {
    const el = padRef.current;
    if (!el) return;
    const rect = el.getBoundingClientRect();
    const cx = rect.left + rect.width / 2;
    const cy = rect.top + rect.height / 2;
    const radius = Math.max(1, Math.min(rect.width, rect.height) / 2);
    const maxTravel = radius * 0.44;

    const dx = clientX - cx;
    const dy = clientY - cy;
    const nx = Math.max(-1, Math.min(1, dx / radius));
    const ny = Math.max(-1, Math.min(1, dy / radius));
    const dist = Math.hypot(dx, dy);

    const clamped =
      dist > maxTravel && dist > 0
        ? { x: (dx / dist) * maxTravel, y: (dy / dist) * maxTravel }
        : { x: dx, y: dy };

    const left = nx < -0.22;
    const right = nx > 0.22;
    const up = ny < -0.24;
    const down = ny > 0.28;

    if (left !== activeDirRef.current.left) onMoveLeftChanged(left);
    if (right !== activeDirRef.current.right) onMoveRightChanged(right);
    if (up !== activeDirRef.current.up) onFlyHeldChanged(up);

    activeDirRef.current = { left, right, up, down };
    setActiveDirs({ left, right, up, down });
    setThumbOffset(clamped);
  };

  return (
    <div
      ref={padRef}
      role="group"
      aria-label="Bàn di chuyển Âm Dương"
      onPointerDown={(e) => {
        e.preventDefault();
        activePointerIdRef.current = e.pointerId;
        e.currentTarget.setPointerCapture(e.pointerId);
        applyPointerPosition(e.clientX, e.clientY);
      }}
      onPointerMove={(e) => {
        if (activePointerIdRef.current !== e.pointerId) return;
        applyPointerPosition(e.clientX, e.clientY);
      }}
      onPointerUp={(e) => {
        if (activePointerIdRef.current === e.pointerId) {
          releaseAll();
        }
      }}
      onPointerCancel={(e) => {
        if (activePointerIdRef.current === e.pointerId) {
          releaseAll();
        }
      }}
      className="relative w-[124px] h-[124px] sm:w-[136px] sm:h-[136px] rounded-full touch-none select-none flex items-center justify-center cursor-grab active:cursor-grabbing"
    >
      {/* Active directional glow indicators */}
      {activeDirs.left && (
        <div
          className="absolute left-1 top-1/2 -translate-y-1/2 w-10 h-10 rounded-full blur-md pointer-events-none opacity-65"
          style={{ backgroundColor: accent }}
        />
      )}
      {activeDirs.right && (
        <div
          className="absolute right-1 top-1/2 -translate-y-1/2 w-10 h-10 rounded-full blur-md pointer-events-none opacity-65"
          style={{ backgroundColor: accent }}
        />
      )}
      {activeDirs.up && (
        <div className="absolute top-1 left-1/2 -translate-x-1/2 w-10 h-10 rounded-full bg-[#fbbf24] blur-md pointer-events-none opacity-70" />
      )}
      {activeDirs.down && (
        <div className="absolute bottom-1 left-1/2 -translate-x-1/2 w-10 h-10 rounded-full bg-[#38bdf8] blur-md pointer-events-none opacity-55" />
      )}

      {/* Outer Ring */}
      <img
        src="/assets/game/dpad_outer_ring.png"
        alt="Bàn di chuyển"
        draggable={false}
        className="w-full h-full object-contain pointer-events-none"
      />

      {/* Center Yin-Yang Orb */}
      <img
        src="/assets/game/dpad_center_orb.png"
        alt=""
        draggable={false}
        className="absolute w-[48px] h-[48px] sm:w-[54px] sm:h-[54px] object-contain pointer-events-none transition-transform duration-75"
        style={{
          transform: `translate(${thumbOffset.x}px, ${thumbOffset.y}px)`,
        }}
      />
    </div>
  );
};

interface Skill1ActionButtonProps {
  skill: SkillSlotInfo;
  cooldownMs: number;
  maxCooldownMs: number;
  onClick: () => void;
}

const Skill1ActionButton: React.FC<Skill1ActionButtonProps> = ({
  skill,
  cooldownMs,
  maxCooldownMs,
  onClick,
}) => {
  const isCoolingDown = cooldownMs > 0;
  const cdPct = maxCooldownMs > 0 ? Math.min(100, Math.max(0, (cooldownMs / maxCooldownMs) * 100)) : 0;
  const secLeft = Math.max(1, Math.ceil(cooldownMs / 1000));

  return (
    <button
      type="button"
      onClick={onClick}
      aria-label={`Skill 1: ${skill.name}`}
      title={`${skill.name} (${skill.damagePercent}% Sức Đánh)`}
      className="relative w-[52px] h-[52px] sm:w-[56px] sm:h-[56px] rounded-[10px] overflow-hidden active:scale-92 transition-transform cursor-pointer shrink-0"
    >
      <img
        src="/assets/game/icon_skill_1_gold.png"
        alt={skill.name}
        draggable={false}
        className="w-full h-full object-contain"
      />
      {isCoolingDown ? (
        <div className="absolute inset-0.5 rounded-[7px] bg-[#040812]/70 flex items-center justify-center overflow-hidden">
          <div
            className="absolute bottom-0 left-0 right-0 bg-[#16a34a]/45"
            style={{ height: `${cdPct}%` }}
          />
          <span className="relative z-10 text-white text-sm font-extrabold tabular-nums">
            {secLeft}s
          </span>
        </div>
      ) : (
        <span className="absolute bottom-0.5 right-0.5 px-1 py-0.5 rounded-[5px] bg-[#064e3b]/85 border border-[#4ade80] text-[#86efac] text-[8px] font-extrabold leading-none">
          {skill.damagePercent}%
        </span>
      )}
    </button>
  );
};

interface UnlockedExtraSkillButtonProps {
  skill: SkillSlotInfo;
  accent: string;
  cooldownMs: number;
  maxCooldownMs: number;
  onClick: () => void;
}

const UnlockedExtraSkillButton: React.FC<UnlockedExtraSkillButtonProps> = ({
  skill,
  accent,
  cooldownMs,
  maxCooldownMs,
  onClick,
}) => {
  const isCoolingDown = cooldownMs > 0;
  const cdPct = maxCooldownMs > 0 ? Math.min(100, Math.max(0, (cooldownMs / maxCooldownMs) * 100)) : 0;
  const secLeft = Math.max(1, Math.ceil(cooldownMs / 1000));
  const slotColor = skill.isShieldBuff ? '#34d399' : accent;

  return (
    <button
      type="button"
      onClick={onClick}
      className="relative w-[50px] h-[54px] sm:w-[54px] sm:h-[56px] rounded-xl bg-[#0b172a]/90 flex flex-col items-center justify-center gap-0.5 px-1 active:scale-92 transition-transform cursor-pointer overflow-hidden shrink-0"
      style={{ border: `1.6px solid ${slotColor}` }}
    >
      {skill.isShieldBuff ? (
        <Shield className="w-5 h-5" style={{ color: slotColor }} />
      ) : (
        <Zap className="w-5 h-5" style={{ color: slotColor }} />
      )}
      <span className="text-[8.5px] font-bold text-slate-100 truncate max-w-full leading-tight">
        {skill.name}
      </span>
      <span className="text-[8px] font-extrabold text-[#fbbf24] leading-none">
        {skill.isShieldBuff ? 'Giáp+' : `${skill.damagePercent}%`}
      </span>

      {isCoolingDown && (
        <div className="absolute inset-0 bg-[#040812]/75 flex items-center justify-center overflow-hidden">
          <div
            className="absolute bottom-0 left-0 right-0 opacity-35"
            style={{ height: `${cdPct}%`, backgroundColor: slotColor }}
          />
          <span className="relative z-10 text-white text-sm font-extrabold tabular-nums">
            {secLeft}s
          </span>
        </div>
      )}
    </button>
  );
};

interface LockedSkillSlotButtonProps {
  skill: SkillSlotInfo;
  onClick: () => void;
}

const LockedSkillSlotButton: React.FC<LockedSkillSlotButtonProps> = ({
  skill,
  onClick,
}) => (
  <button
    type="button"
    onClick={onClick}
    className="w-[48px] h-[54px] sm:w-[52px] sm:h-[56px] rounded-xl bg-[#0a1322]/80 border border-slate-500/45 flex flex-col items-center justify-center gap-0.5 px-1 hover:bg-[#111e34] transition-colors cursor-pointer shrink-0"
  >
    <div className="w-6 h-6 rounded-full bg-white/8 flex items-center justify-center">
      <Lock className="w-3.5 h-3.5 text-[#fbbf24]/85" />
    </div>
    <span className="text-[8.5px] text-slate-300 truncate max-w-full leading-tight">
      {skill.name}
    </span>
    <span className="text-[7.5px] font-bold text-slate-400 leading-none">
      Chưa mở
    </span>
  </button>
);

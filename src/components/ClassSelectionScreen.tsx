import React from 'react';
import { Lock, Volume2, VolumeX, X } from 'lucide-react';
import { getCharacterSpritePaths, getClassThemeColors } from '../game/characterSprites';
import {
  CHARACTER_GENDER_LABELS,
  CharacterGender,
  CULTIVATOR_CLASS_INFO,
  CultivatorClass,
} from '../game/types';

interface ClassSelectionScreenProps {
  selectedClass: CultivatorClass;
  selectedGender: CharacterGender;
  characterName: string;
  soundEnabled: boolean;
  onSelectClass: (c: CultivatorClass) => void;
  onSelectGender: (g: CharacterGender) => void;
  onNameChange: (name: string) => void;
  onToggleSound: () => void;
  onStartGame: (chosen: CultivatorClass) => void;
  onClose?: () => void;
}

export const ClassSelectionScreen: React.FC<ClassSelectionScreenProps> = ({
  selectedClass,
  selectedGender,
  characterName,
  soundEnabled,
  onSelectClass,
  onSelectGender,
  onNameChange,
  onToggleSound,
  onStartGame,
  onClose,
}) => {
  const isKiemTu = selectedClass === CultivatorClass.KIEM_TU;
  const spritePaths = getCharacterSpritePaths(selectedClass, selectedGender);
  const theme = getClassThemeColors(selectedClass, selectedGender);

  return (
    <div className="relative w-full h-full overflow-hidden bg-[#07101f] select-none">
      {/* 1. Fullscreen Scenic Immortal Gate Backdrop */}
      <img
        src="/assets/game/bg_home_sect.jpg"
        alt=""
        className="absolute inset-0 w-full h-full object-cover"
        referrerPolicy="no-referrer"
      />
      <div
        className="absolute inset-0"
        style={{
          background:
            'linear-gradient(180deg, rgba(8,21,38,0.42) 0%, rgba(11,26,46,0.16) 55%, rgba(8,16,30,0.48) 100%)',
        }}
      />

      {/* 2. Bottom Ground Strip */}
      <div className="absolute bottom-0 left-0 right-0 h-[25%] overflow-hidden pointer-events-none">
        <img
          src="/assets/game/map_1_nen_dat.png"
          alt=""
          className="w-full h-full object-cover"
          referrerPolicy="no-referrer"
        />
      </div>

      {/* 3. Center Animated Character Preview */}
      <div className="absolute inset-0 flex items-end justify-center pb-[11vh] pointer-events-none">
        <div className="relative flex flex-col items-center justify-end w-36 h-44 sm:w-44 sm:h-52">
          <div
            className="absolute inset-4 rounded-full blur-xl opacity-50 transition-colors duration-300"
            style={{ backgroundColor: theme.primary }}
          />
          <img
            key={`${selectedClass}_${selectedGender}`}
            src={spritePaths.fullBody}
            alt={`Nhân vật ${CULTIVATOR_CLASS_INFO[selectedClass].displayName} ${CHARACTER_GENDER_LABELS[selectedGender]}`}
            className="relative z-10 h-[92%] object-contain animate-float-gentle drop-shadow-[0_10px_18px_rgba(0,0,0,0.65)]"
            referrerPolicy="no-referrer"
          />
          <div className="w-22 h-3.5 rounded-full bg-black/55 blur-[2px] -mt-2" />
        </div>
      </div>

      {/* 4. Foreground UI Overlay */}
      <div className="relative z-20 w-full h-full px-4 sm:px-6 py-3 flex flex-col justify-between">
        {/* Top Row: Server Label / Parchment Name Input / Sound Toggle */}
        <div className="flex items-start justify-between gap-3">
          <div className="pt-1 text-white font-extrabold text-xs sm:text-sm drop-shadow-[0_2px_4px_rgba(15,23,42,0.85)] whitespace-nowrap">
            Máy chủ: Tiên Giới 1
          </div>

          {/* Cream Parchment Name Field */}
          <div className="flex-1 max-w-[285px] h-10 rounded-xl border-2 border-[#7b4a22] bg-gradient-to-b from-[#faf0d9] to-[#ead4a8] shadow-lg flex items-center px-3 gap-1.5">
            <input
              type="text"
              value={characterName}
              onChange={(e) => onNameChange(e.target.value)}
              maxLength={18}
              placeholder="Nhập đạo hiệu..."
              aria-label="Tên nhân vật"
              className="w-full bg-transparent text-center text-[#43220e] placeholder-[#8c6b4a] font-extrabold text-sm sm:text-[15px] focus:outline-none"
            />
            {characterName.length > 0 && (
              <button
                type="button"
                onClick={() => onNameChange('')}
                aria-label="Xóa tên"
                className="w-6 h-6 shrink-0 rounded-full bg-gradient-to-b from-[#e53935] to-[#b71c1c] border border-[#ffcdd2] flex items-center justify-center text-white cursor-pointer hover:brightness-110"
              >
                <X className="w-3.5 h-3.5" />
              </button>
            )}
          </div>

          <button
            type="button"
            onClick={onToggleSound}
            aria-label={soundEnabled ? 'Tắt âm thanh' : 'Bật âm thanh'}
            className="w-10 h-10 shrink-0 rounded-full bg-[#0a182e]/75 border border-[#fbbf24]/70 flex items-center justify-center cursor-pointer hover:bg-[#0a182e] transition-colors"
          >
            {soundEnabled ? (
              <Volume2 className="w-5 h-5 text-[#fbbf24]" />
            ) : (
              <VolumeX className="w-5 h-5 text-slate-400" />
            )}
          </button>
        </div>

        {/* Center Stage: Class Plaques + Gender Buttons + Permanent Lock Notice */}
        <div className="flex flex-col items-center gap-3 my-auto pb-8">
          <div className="flex items-start justify-center gap-4 sm:gap-7">
            {/* Kiếm Tu Plaque */}
            <OrnamentalClassPlaque
              title={CULTIVATOR_CLASS_INFO[CultivatorClass.KIEM_TU].displayName}
              sectSubtitle={CULTIVATOR_CLASS_INFO[CultivatorClass.KIEM_TU].sectSubtitle}
              isSelected={isKiemTu}
              gradientClass="from-[#69f6f0] via-[#1bb7ce] to-[#0e6c88]"
              subBgClass="bg-[#214a5e]"
              selectedBorderClass="border-[#f6d37a]"
              unselectedBorderClass="border-[#67e8f9]/65"
              onClick={() => onSelectClass(CultivatorClass.KIEM_TU)}
            />

            {/* Ma Tu Plaque */}
            <OrnamentalClassPlaque
              title={CULTIVATOR_CLASS_INFO[CultivatorClass.MA_TU].displayName}
              sectSubtitle={CULTIVATOR_CLASS_INFO[CultivatorClass.MA_TU].sectSubtitle}
              isSelected={!isKiemTu}
              gradientClass="from-[#8332cb] via-[#661a5e] to-[#8a1344]"
              subBgClass="bg-[#3e2258]"
              selectedBorderClass="border-[#f472b6]"
              unselectedBorderClass="border-[#a855f7]/65"
              onClick={() => onSelectClass(CultivatorClass.MA_TU)}
            />
          </div>

          {/* Gender Selector */}
          <div className="flex items-center justify-center gap-3.5">
            <button
              type="button"
              onClick={() => onSelectGender(CharacterGender.NAM)}
              className={`w-[88px] h-9 rounded-xl font-extrabold text-sm text-white border-2 transition-all cursor-pointer shadow-md bg-gradient-to-b from-[#64d191] to-[#2b955f] ${
                selectedGender === CharacterGender.NAM
                  ? 'scale-105 border-[#fde68a] opacity-100'
                  : 'scale-95 border-slate-600 opacity-75 hover:opacity-95'
              }`}
            >
              {CHARACTER_GENDER_LABELS[CharacterGender.NAM]}
            </button>
            <button
              type="button"
              onClick={() => onSelectGender(CharacterGender.NU)}
              className={`w-[88px] h-9 rounded-xl font-extrabold text-sm text-white border-2 transition-all cursor-pointer shadow-md bg-gradient-to-b from-[#f89aa0] to-[#de5b68] ${
                selectedGender === CharacterGender.NU
                  ? 'scale-105 border-[#fde68a] opacity-100'
                  : 'scale-95 border-slate-600 opacity-75 hover:opacity-95'
              }`}
            >
              {CHARACTER_GENDER_LABELS[CharacterGender.NU]}
            </button>
          </div>

          {/* Class lock warning */}
          <div className="px-3 py-1.5 rounded-lg bg-[#091526]/75 border border-amber-500/65 flex items-center gap-1.5 max-w-full">
            <Lock className="w-3.5 h-3.5 text-[#fbbf24] shrink-0" />
            <span className="text-[11px] font-bold text-[#fde68a] truncate">
              Lưu ý: Chọn Kiếm Tu hoặc Ma Tu xong sẽ khóa vĩnh viễn, không thể đổi lại!
            </span>
          </div>
        </div>

        {/* Bottom Row: Đóng + Tạo mới */}
        <div className="relative flex items-center justify-between pb-1">
          {onClose ? (
            <button
              type="button"
              onClick={onClose}
              className="h-10 px-6 rounded-xl border-2 border-[#8c4c17] bg-gradient-to-b from-[#f8ca6b] via-[#ea9c38] to-[#d67822] text-white font-extrabold text-sm shadow-lg hover:brightness-105 active:scale-95 transition-all cursor-pointer whitespace-nowrap"
            >
              Đóng
            </button>
          ) : (
            <div className="w-24" />
          )}

          <button
            type="button"
            onClick={() => onStartGame(selectedClass)}
            className="h-10 px-8 rounded-xl border-2 border-[#8c4c17] bg-gradient-to-b from-[#f8ca6b] via-[#ea9c38] to-[#d67822] text-white font-extrabold text-sm shadow-lg hover:brightness-105 active:scale-95 transition-all cursor-pointer whitespace-nowrap"
          >
            Tạo mới
          </button>

          <div className="w-24 hidden sm:block" />
        </div>
      </div>
    </div>
  );
};

interface OrnamentalClassPlaqueProps {
  title: string;
  sectSubtitle: string;
  isSelected: boolean;
  gradientClass: string;
  subBgClass: string;
  selectedBorderClass: string;
  unselectedBorderClass: string;
  onClick: () => void;
}

const OrnamentalClassPlaque: React.FC<OrnamentalClassPlaqueProps> = ({
  title,
  sectSubtitle,
  isSelected,
  gradientClass,
  subBgClass,
  selectedBorderClass,
  unselectedBorderClass,
  onClick,
}) => {
  return (
    <button
      type="button"
      onClick={onClick}
      className={`flex flex-col items-center transition-all cursor-pointer focus:outline-none ${
        isSelected ? 'scale-105 opacity-100' : 'scale-95 opacity-80 hover:opacity-95'
      }`}
    >
      <div
        className={`w-40 sm:w-44 h-14 sm:h-16 rounded-xl bg-gradient-to-b ${gradientClass} border-2 ${
          isSelected ? selectedBorderClass : unselectedBorderClass
        } shadow-xl flex items-center justify-center relative overflow-hidden`}
      >
        <div
          className={`absolute inset-1 rounded-lg border ${
            isSelected ? 'border-white/40' : 'border-white/15'
          } pointer-events-none`}
        />
        <span className="text-white text-lg sm:text-xl font-extrabold drop-shadow-[1px_2px_4px_rgba(11,18,32,0.85)]">
          {title}
        </span>
      </div>
      <div
        className={`-mt-0.5 w-24 sm:w-28 h-5.5 rounded-b-lg ${subBgClass} border border-t-0 ${
          isSelected ? selectedBorderClass : unselectedBorderClass
        } flex items-center justify-center`}
      >
        <span className="text-[11px] font-bold text-slate-100 whitespace-nowrap">
          {sectSubtitle}
        </span>
      </div>
    </button>
  );
};

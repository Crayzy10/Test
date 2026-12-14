import { CharacterGender, CultivatorClass } from './types';

export type CharacterSpriteFolder = 'kiem_nam' | 'kiem_nu' | 'ma_nam' | 'ma_nu';

export interface CharacterSpritePaths {
  folder: CharacterSpriteFolder;
  fullBody: string;
  portrait: string;
  walk: [string, string, string, string];
  jump: string;
  fall: string;
  land: string;
  combatIdle: string;
  attackSlash: string;
  attackBlast: string;
  airAttack: string;
  dash: string;
  meditate: string;
  aura: string;
  skill1: string;
  skillUlt: string;
  hurt: string;
}

export interface ClassThemeColors {
  primary: string;
  secondary: string;
  glow: string;
  particle: string;
  badgeBg: string;
  badgeText: string;
}

export function getCharacterSpriteKey(
  cultivatorClass: CultivatorClass,
  gender: CharacterGender
): CharacterSpriteFolder {
  if (cultivatorClass === CultivatorClass.KIEM_TU) {
    return gender === CharacterGender.NU ? 'kiem_nu' : 'kiem_nam';
  }
  return gender === CharacterGender.NU ? 'ma_nu' : 'ma_nam';
}

export function getCharacterSpritePaths(
  cultivatorClass: CultivatorClass,
  gender: CharacterGender
): CharacterSpritePaths {
  const folder = getCharacterSpriteKey(cultivatorClass, gender);
  const base = `/assets/game/sprites/${folder}`;
  const hasSeparateCombatAndHurt = folder !== 'kiem_nu';

  return {
    folder,
    fullBody: `${base}/full_body.png`,
    portrait: `${base}/portrait.png`,
    walk: [
      `${base}/walk_1.png`,
      `${base}/walk_2.png`,
      `${base}/walk_3.png`,
      `${base}/walk_4.png`,
    ],
    jump: `${base}/jump.png`,
    fall: `${base}/fall.png`,
    land: `${base}/land.png`,
    combatIdle: hasSeparateCombatAndHurt ? `${base}/combat_idle.png` : `${base}/walk_1.png`,
    attackSlash: `${base}/attack_slash.png`,
    attackBlast: `${base}/attack_blast.png`,
    airAttack: `${base}/air_attack.png`,
    dash: `${base}/dash.png`,
    meditate: `${base}/meditate.png`,
    aura: `${base}/aura.png`,
    skill1: `${base}/skill_1.png`,
    skillUlt: `${base}/skill_ult.png`,
    hurt: hasSeparateCombatAndHurt ? `${base}/hurt.png` : `${base}/fall.png`,
  };
}

export function getClassThemeColors(
  cultivatorClass: CultivatorClass,
  gender: CharacterGender
): ClassThemeColors {
  const key = getCharacterSpriteKey(cultivatorClass, gender);
  switch (key) {
    case 'kiem_nam':
      return {
        primary: '#10b981',
        secondary: '#a7f3d0',
        glow: 'rgba(16, 185, 129, 0.55)',
        particle: '#34d399',
        badgeBg: 'rgba(16, 185, 129, 0.18)',
        badgeText: '#6ee7b7',
      };
    case 'kiem_nu':
      return {
        primary: '#0ea5e9',
        secondary: '#bae6fd',
        glow: 'rgba(56, 189, 248, 0.55)',
        particle: '#38bdf8',
        badgeBg: 'rgba(56, 189, 248, 0.18)',
        badgeText: '#7dd3fc',
      };
    case 'ma_nam':
      return {
        primary: '#ef4444',
        secondary: '#fecaca',
        glow: 'rgba(239, 68, 68, 0.55)',
        particle: '#f87171',
        badgeBg: 'rgba(239, 68, 68, 0.18)',
        badgeText: '#fca5a5',
      };
    case 'ma_nu':
      return {
        primary: '#f97316',
        secondary: '#fed7aa',
        glow: 'rgba(249, 115, 22, 0.55)',
        particle: '#fb923c',
        badgeBg: 'rgba(249, 115, 22, 0.18)',
        badgeText: '#fdba74',
      };
  }
}

export const ALL_SPRITE_FOLDERS: CharacterSpriteFolder[] = [
  'kiem_nam',
  'kiem_nu',
  'ma_nam',
  'ma_nu',
];

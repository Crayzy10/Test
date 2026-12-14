export enum SoundEffect {
  UI_CLICK = 'UI_CLICK',
  SWORD_SLASH = 'SWORD_SLASH',
  MAGIC_BLAST = 'MAGIC_BLAST',
  SKILL_GREEN = 'SKILL_GREEN',
  SKILL_ULTIMATE = 'SKILL_ULTIMATE',
  HIT_NORMAL = 'HIT_NORMAL',
  HIT_CRIT = 'HIT_CRIT',
  JUMP = 'JUMP',
  LAND = 'LAND',
  FLY_WHOOSH = 'FLY_WHOOSH',
  REWARD = 'REWARD',
  UPGRADE = 'UPGRADE',
  EQUIP = 'EQUIP',
}

const SAMPLE_RATE = 22050;
const D_PENTATONIC_HZ = [293.66, 329.63, 392.0, 440.0, 523.25, 587.33, 659.25];
const BGM_PATTERN = [0, 2, 3, 5, 4, 3, 2, 1, 0, 3, 4, 6, 5, 3, 2, 0];

class SeededRng {
  private seed: number;
  constructor(seed = 42) {
    this.seed = seed;
  }
  next(): number {
    this.seed = (this.seed * 1664525 + 1013904223) >>> 0;
    return this.seed / 4294967296;
  }
}

export class GameSoundEngine {
  private ctx: AudioContext | null = null;
  private buffers = new Map<SoundEffect, AudioBuffer>();
  private bgmTimer: number | null = null;
  private bgmStep = 0;
  private _sfxEnabled = true;
  private _bgmEnabled = true;
  private isPaused = false;

  get sfxEnabled(): boolean {
    return this._sfxEnabled;
  }
  set sfxEnabled(val: boolean) {
    this._sfxEnabled = val;
  }

  get bgmEnabled(): boolean {
    return this._bgmEnabled;
  }
  set bgmEnabled(val: boolean) {
    this._bgmEnabled = val;
    if (!val) {
      this.stopBgm();
    } else if (!this.isPaused) {
      this.startBgm();
    }
  }

  private ensureContext(): AudioContext | null {
    if (typeof window === 'undefined') return null;
    if (!this.ctx) {
      const AudioCtx = window.AudioContext || (window as unknown as { webkitAudioContext?: typeof AudioContext }).webkitAudioContext;
      if (!AudioCtx) return null;
      this.ctx = new AudioCtx();
    }
    if (this.ctx.state === 'suspended') {
      void this.ctx.resume().catch(() => {});
    }
    return this.ctx;
  }

  play(effect: SoundEffect): void {
    if (!this._sfxEnabled || this.isPaused) return;
    const ctx = this.ensureContext();
    if (!ctx) return;
    try {
      let buffer = this.buffers.get(effect);
      if (!buffer) {
        buffer = this.synthesize(ctx, effect);
        this.buffers.set(effect, buffer);
      }
      const source = ctx.createBufferSource();
      const gain = ctx.createGain();
      gain.gain.value = 0.45;
      source.buffer = buffer;
      source.connect(gain);
      gain.connect(ctx.destination);
      source.start();
    } catch {
      // Safe no-op if audio blocked
    }
  }

  startBgm(): void {
    if (!this._bgmEnabled || this.isPaused || this.bgmTimer !== null) return;
    if (typeof window === 'undefined') return;
    this.bgmTimer = window.setInterval(() => {
      if (!this._bgmEnabled || this.isPaused) return;
      const ctx = this.ensureContext();
      if (!ctx || ctx.state !== 'running') return;
      try {
        const freq = D_PENTATONIC_HZ[BGM_PATTERN[this.bgmStep % BGM_PATTERN.length]];
        const buf = this.synthesizePluck(ctx, freq, 0.65);
        const source = ctx.createBufferSource();
        const gain = ctx.createGain();
        gain.gain.value = 0.11;
        source.buffer = buf;
        source.connect(gain);
        gain.connect(ctx.destination);
        source.start();
        this.bgmStep++;
      } catch {
        // Ignore audio errors
      }
    }, 720);
  }

  stopBgm(): void {
    if (this.bgmTimer !== null) {
      clearInterval(this.bgmTimer);
      this.bgmTimer = null;
    }
  }

  onPause(): void {
    this.isPaused = true;
    this.stopBgm();
  }

  onResume(): void {
    this.isPaused = false;
    if (this._bgmEnabled) {
      this.startBgm();
    }
  }

  release(): void {
    this.stopBgm();
    if (this.ctx) {
      void this.ctx.close().catch(() => {});
      this.ctx = null;
    }
  }

  private synthesizePluck(ctx: AudioContext, freq: number, durationSec: number): AudioBuffer {
    const count = Math.floor(SAMPLE_RATE * durationSec);
    const buf = ctx.createBuffer(1, count, SAMPLE_RATE);
    const data = buf.getChannelData(0);
    for (let i = 0; i < count; i++) {
      const t = i / SAMPLE_RATE;
      const env = Math.exp(-t * 4.8) * (1 - Math.exp(-t * 80));
      const wave =
        Math.sin(2 * Math.PI * freq * t) * 0.72 +
        Math.sin(2 * Math.PI * (freq * 2) * t) * 0.2 * Math.exp(-t * 8) +
        Math.sin(2 * Math.PI * (freq * 0.5) * t) * 0.18;
      data[i] = Math.max(-1, Math.min(1, wave * env * 0.55));
    }
    return buf;
  }

  private genTone(
    ctx: AudioContext,
    durationSec: number,
    generator: (t: number, rng: SeededRng) => number
  ): AudioBuffer {
    const count = Math.max(1, Math.floor(SAMPLE_RATE * durationSec));
    const buf = ctx.createBuffer(1, count, SAMPLE_RATE);
    const data = buf.getChannelData(0);
    const rng = new SeededRng(42);
    for (let i = 0; i < count; i++) {
      const t = i / SAMPLE_RATE;
      data[i] = Math.max(-1, Math.min(1, generator(t, rng) * 0.75));
    }
    return buf;
  }

  private genArpeggio(ctx: AudioContext, notesHz: number[], noteSec: number): AudioBuffer {
    const noteSamples = Math.floor(SAMPLE_RATE * noteSec);
    const tailSamples = Math.floor(SAMPLE_RATE * 0.12);
    const total = notesHz.length * noteSamples + tailSamples;
    const buf = ctx.createBuffer(1, total, SAMPLE_RATE);
    const data = buf.getChannelData(0);

    notesHz.forEach((freq, idx) => {
      const start = idx * noteSamples;
      const len = noteSamples + tailSamples;
      for (let i = 0; i < len; i++) {
        const pos = start + i;
        if (pos >= total) break;
        const t = i / SAMPLE_RATE;
        const env = Math.exp(-t * 14) * (1 - Math.exp(-t * 140));
        const sample =
          (Math.sin(2 * Math.PI * freq * t) * 0.7 + Math.sin(2 * Math.PI * freq * 2 * t) * 0.2) *
          env *
          0.55;
        data[pos] = Math.max(-1, Math.min(1, data[pos] + sample));
      }
    });
    return buf;
  }

  private synthesize(ctx: AudioContext, effect: SoundEffect): AudioBuffer {
    switch (effect) {
      case SoundEffect.UI_CLICK:
        return this.genTone(ctx, 0.055, (t) => {
          const env = Math.exp(-t * 48);
          const f = 760 + 420 * (1 - t / 0.055);
          return Math.sin(2 * Math.PI * f * t) * env * 0.55;
        });
      case SoundEffect.SWORD_SLASH:
        return this.genTone(ctx, 0.17, (t, rng) => {
          const p = t / 0.17;
          const env = Math.exp(-t * 15) * (1 - Math.exp(-t * 160));
          const whooshFreq = 1380 - 940 * p;
          const bladeSweep =
            Math.sin(2 * Math.PI * whooshFreq * t) * 0.38 +
            Math.sin(2 * Math.PI * (whooshFreq * 1.52) * t) * 0.16 * Math.exp(-t * 12);
          const air = (rng.next() * 2 - 1) * 0.38 * Math.exp(-t * 18);
          return (bladeSweep + air) * env;
        });
      case SoundEffect.MAGIC_BLAST:
        return this.genTone(ctx, 0.21, (t, rng) => {
          const p = t / 0.21;
          const env = Math.exp(-t * 10.5) * (1 - Math.exp(-t * 95));
          const mod = Math.sin(2 * Math.PI * 38 * t) * 55;
          const f = 560 - 300 * p + mod;
          const body =
            Math.sin(2 * Math.PI * f * t) * 0.6 +
            Math.sin(2 * Math.PI * f * 1.5 * t) * 0.24 +
            Math.sin(2 * Math.PI * (f * 0.5) * t) * 0.2;
          const flame = (rng.next() * 2 - 1) * 0.18 * Math.exp(-t * 14);
          return (body + flame) * env;
        });
      case SoundEffect.SKILL_GREEN:
        return this.genTone(ctx, 0.28, (t, rng) => {
          const env = Math.exp(-t * 8.5) * (1 - Math.exp(-t * 75));
          const f1 = 460 + 480 * Math.sin(Math.PI * (t / 0.28));
          const chime = Math.sin(2 * Math.PI * f1 * t) * 0.5 + Math.sin(2 * Math.PI * (f1 * 1.498) * t) * 0.3;
          const wind = (rng.next() * 2 - 1) * 0.32 * Math.exp(-t * 10);
          return (chime + wind) * env;
        });
      case SoundEffect.SKILL_ULTIMATE:
        return this.genTone(ctx, 0.36, (t, rng) => {
          const env = Math.exp(-t * 6.5) * (1 - Math.exp(-t * 80));
          const sub = Math.sin(2 * Math.PI * (145 - 70 * (t / 0.36)) * t) * 0.55;
          const chord = (Math.sin(2 * Math.PI * 587.33 * t) + Math.sin(2 * Math.PI * 880 * t)) * 0.25;
          const roar = (rng.next() * 2 - 1) * 0.32 * Math.exp(-t * 9);
          return (sub + chord + roar) * env;
        });
      case SoundEffect.HIT_NORMAL:
        return this.genTone(ctx, 0.095, (t, rng) => {
          const env = Math.exp(-t * 28);
          const punch = Math.sin(2 * Math.PI * (195 - 125 * (t / 0.095)) * t) * 0.72;
          const crack = (rng.next() * 2 - 1) * 0.35 * Math.exp(-t * 45);
          return (punch + crack) * env;
        });
      case SoundEffect.HIT_CRIT:
        return this.genTone(ctx, 0.17, (t, rng) => {
          const env = Math.exp(-t * 16);
          const punch = Math.sin(2 * Math.PI * (240 - 140 * (t / 0.17)) * t) * 0.55;
          const ring = Math.sin(2 * Math.PI * 1480 * t) * 0.38 * Math.exp(-t * 12);
          const crack = (rng.next() * 2 - 1) * 0.32 * Math.exp(-t * 38);
          return (punch + ring + crack) * env;
        });
      case SoundEffect.JUMP:
        return this.genTone(ctx, 0.14, (t, rng) => {
          const p = t / 0.14;
          const env = Math.exp(-t * 15) * (1 - Math.exp(-t * 80));
          const f = 250 + 440 * Math.pow(p, 0.85);
          const tone =
            Math.sin(2 * Math.PI * f * t) * 0.42 +
            Math.sin(2 * Math.PI * (f * 1.5) * t) * 0.14;
          const air = (rng.next() * 2 - 1) * 0.18 * Math.exp(-t * 16);
          return (tone + air) * env;
        });
      case SoundEffect.LAND:
        return this.genTone(ctx, 0.11, (t, rng) => {
          const p = t / 0.11;
          const env = Math.exp(-t * 26) * (1 - Math.exp(-t * 180));
          const thud = Math.sin(2 * Math.PI * (145 - 88 * p) * t) * 0.62;
          const grit = (rng.next() * 2 - 1) * 0.24 * Math.exp(-t * 34);
          return (thud + grit) * env;
        });
      case SoundEffect.FLY_WHOOSH:
        return this.genTone(ctx, 0.24, (t, rng) => {
          const p = t / 0.24;
          const env = Math.sin(Math.PI * p) * Math.exp(-t * 3.8);
          const swirlFreq = 320 + 180 * Math.sin(Math.PI * p);
          const hum = Math.sin(2 * Math.PI * swirlFreq * t) * 0.22;
          const wind = (rng.next() * 2 - 1) * 0.24;
          return (hum + wind) * env * 0.72;
        });
      case SoundEffect.REWARD:
        return this.genArpeggio(ctx, [523.25, 659.25, 783.99, 1046.5], 0.085);
      case SoundEffect.UPGRADE:
        return this.genArpeggio(ctx, [587.33, 739.99, 880.0, 1174.66], 0.075);
      case SoundEffect.EQUIP:
        return this.genArpeggio(ctx, [660.0, 990.0], 0.06);
    }
  }
}

import React, { useMemo, useState } from 'react';
import { GoogleAuthProvider, signInWithPopup } from 'firebase/auth';
import { Cloud, Lock, UserCircle2 } from 'lucide-react';
import { auth } from '../game/firebase';
import { getLocalCharacterSummary } from '../game/GameSaveRepository';

interface AuthScreenProps {
  onPlayOffline: () => void;
}

export const AuthScreen: React.FC<AuthScreenProps> = ({ onPlayOffline }) => {
  const [isLoading, setIsLoading] = useState(false);
  const [errorMessage, setErrorMessage] = useState<string | null>(null);
  const localSummary = useMemo(() => getLocalCharacterSummary(), []);

  const handleGoogleSignIn = async () => {
    setErrorMessage(null);
    setIsLoading(true);
    try {
      const provider = new GoogleAuthProvider();
      await signInWithPopup(auth, provider);
    } catch (err: unknown) {
      const code = (err as { code?: string })?.code;
      if (code === 'auth/popup-closed-by-user' || code === 'auth/cancelled-popup-request') {
        setErrorMessage(null);
      } else if (code === 'auth/popup-blocked') {
        setErrorMessage(
          'Trình duyệt đang chặn cửa sổ đăng nhập Google. Vui lòng cho phép popup hoặc dùng chế độ cục bộ bên dưới.'
        );
      } else {
        setErrorMessage(
          err instanceof Error ? err.message : 'Đăng nhập Google thất bại. Vui lòng thử lại.'
        );
      }
    } finally {
      setIsLoading(false);
    }
  };

  return (
    <div className="relative w-full h-full overflow-hidden bg-[#07101f]">
      {/* Background sky & mountain art */}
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
            'linear-gradient(180deg, rgba(6,19,38,0.62) 0%, rgba(11,23,42,0.42) 55%, rgba(6,16,30,0.72) 100%)',
        }}
      />
      {/* Bottom ground strip */}
      <div className="absolute bottom-0 left-0 right-0 h-[22%] overflow-hidden pointer-events-none">
        <img
          src="/assets/game/map_1_nen_dat.png"
          alt=""
          className="w-full h-full object-cover"
          referrerPolicy="no-referrer"
        />
      </div>

      {/* Main Content */}
      <div className="relative z-10 w-full h-full max-w-5xl mx-auto px-6 py-4 flex flex-col md:flex-row items-center justify-center gap-6 md:gap-10">
        {/* Left Hero Illustration */}
        <div className="hidden sm:flex flex-1 h-[65%] md:h-[78%] items-center justify-center">
          <img
            src="/assets/game/char_attack_slash.png"
            alt="Nhân vật Tiên Kiếm Ký"
            className="h-full max-h-[360px] object-contain drop-shadow-[0_14px_28px_rgba(0,0,0,0.75)]"
            referrerPolicy="no-referrer"
          />
        </div>

        {/* Right Sign-In Card */}
        <div className="w-full max-w-[440px] rounded-2xl bg-[#091527]/92 border-2 border-[#fbbf24]/80 shadow-2xl px-6 py-5 flex flex-col items-center gap-3.5 text-center backdrop-blur-sm">
          <h1 className="text-xl sm:text-2xl font-extrabold text-[#fbbf24] tracking-wide font-display-xianxia">
            TIÊN KIẾM KÝ · 2.5D
          </h1>
          <p className="text-xs sm:text-[13px] text-slate-300 leading-relaxed">
            Đăng nhập Google để lưu dữ liệu nhân vật, trang bị, nhiệm vụ và giữ cố định môn phái
            khi thoát ra vào lại.
          </p>

          <div className="flex flex-wrap items-center justify-center gap-4 text-[11px] font-semibold">
            <span className="inline-flex items-center gap-1.5 text-[#38bdf8]">
              <Cloud className="w-3.5 h-3.5" />
              <span>Tự động lưu Cloud</span>
            </span>
            <span className="text-slate-600" aria-hidden="true">
              ·
            </span>
            <span className="inline-flex items-center gap-1.5 text-[#fbbf24]">
              <Lock className="w-3.5 h-3.5" />
              <span>Khóa môn phái vĩnh viễn</span>
            </span>
          </div>

          {errorMessage && (
            <p className="text-[11px] text-rose-300 bg-rose-950/50 border border-rose-500/40 rounded-lg px-3 py-2 w-full">
              {errorMessage}
            </p>
          )}

          <button
            type="button"
            onClick={handleGoogleSignIn}
            disabled={isLoading}
            className="w-full h-12 rounded-xl bg-[#fbbf24] hover:bg-[#fcd34d] active:scale-[0.99] disabled:opacity-60 text-[#07101f] font-extrabold text-sm flex items-center justify-center gap-2 transition-all cursor-pointer shadow-lg whitespace-nowrap"
          >
            {isLoading ? (
              <>
                <span className="w-4 h-4 border-2 border-[#07101f] border-t-transparent rounded-full animate-spin" />
                <span>Đang đăng nhập...</span>
              </>
            ) : (
              <>
                <UserCircle2 className="w-5 h-5" />
                <span>Đăng nhập bằng Google</span>
              </>
            )}
          </button>

          <button
            type="button"
            onClick={onPlayOffline}
            className="text-xs text-slate-300 hover:text-[#fbbf24] underline underline-offset-4 transition-colors cursor-pointer py-1"
          >
            {localSummary
              ? `Tiếp tục chơi cục bộ (${localSummary.name} · Cấp ${localSummary.level})`
              : 'Chơi nhanh chế độ cục bộ (trên trình duyệt)'}
          </button>
        </div>
      </div>
    </div>
  );
};

interface LoadingSaveScreenProps {
  message?: string;
  errorMessage: string | null;
  onRetry?: () => void;
  onSignOut?: () => void;
}

export const LoadingSaveScreen: React.FC<LoadingSaveScreenProps> = ({
  message = 'Đang tải dữ liệu tu tiên...',
  errorMessage,
  onRetry,
  onSignOut,
}) => {
  return (
    <div className="relative w-full h-full overflow-hidden bg-[#07101f] flex items-center justify-center p-6">
      <img
        src="/assets/game/bg_home_sect.jpg"
        alt=""
        className="absolute inset-0 w-full h-full object-cover"
        referrerPolicy="no-referrer"
      />
      <div className="absolute inset-0 bg-[#061326]/75" />

      <div className="relative z-10 w-full max-w-[400px] rounded-2xl bg-[#0b1628]/95 border border-[#fbbf24]/75 p-6 flex flex-col items-center gap-3.5 text-center shadow-2xl">
        {errorMessage == null ? (
          <>
            <span className="w-9 h-9 border-3 border-[#fbbf24] border-t-transparent rounded-full animate-spin" />
            <p className="text-sm font-bold text-white">{message}</p>
          </>
        ) : (
          <>
            <h2 className="text-[15px] font-extrabold text-rose-300">
              Không thể tải dữ liệu lưu trữ
            </h2>
            <p className="text-xs text-slate-300 break-words leading-relaxed">{errorMessage}</p>
            <div className="flex items-center gap-2.5 pt-1">
              {onRetry && (
                <button
                  type="button"
                  onClick={onRetry}
                  className="h-11 px-5 rounded-xl bg-[#fbbf24] text-[#07101f] font-bold text-xs hover:bg-[#fcd34d] transition-colors cursor-pointer whitespace-nowrap"
                >
                  Thử lại
                </button>
              )}
              {onSignOut && (
                <button
                  type="button"
                  onClick={onSignOut}
                  className="h-11 px-5 rounded-xl bg-slate-700 text-white font-bold text-xs hover:bg-slate-600 transition-colors cursor-pointer whitespace-nowrap"
                >
                  Đổi tài khoản
                </button>
              )}
            </div>
          </>
        )}
      </div>
    </div>
  );
};

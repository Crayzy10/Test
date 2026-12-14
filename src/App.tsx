import React, { useEffect, useState } from 'react';
import { onAuthStateChanged, signOut, User } from 'firebase/auth';
import { AuthScreen, LoadingSaveScreen } from './components/AuthScreen';
import { ClassSelectionScreen } from './components/ClassSelectionScreen';
import { ErrorBoundary } from './components/ErrorBoundary';
import { GameHudOverlay } from './components/GameHudOverlay';
import { GameWorldViewport } from './components/GameWorldViewport';
import {
  CharacterProfileModal,
  NpcQuestDialogModal,
} from './components/ProfileAndNpcModals';
import { auth, testFirestoreConnection } from './game/firebase';
import {
  getLocalCharacterSummary,
  isOfflineSessionActive,
  setOfflineSessionActive,
} from './game/GameSaveRepository';
import { useGameEngine } from './game/useGameEngine';

interface GameSessionProps {
  uid: string | null;
  email: string | null;
  isOfflineMode: boolean;
  onSignOut: () => void;
}

const GameSession: React.FC<GameSessionProps> = ({
  uid,
  email,
  isOfflineMode,
  onSignOut,
}) => {
  const {
    uiState,
    worldRef,
    stepFrame,
    retryLoadSavedCharacter,
    updateViewportWidth,
    setDraftClass,
    setDraftGender,
    setDraftName,
    confirmClassAndStart,
    setMoveLeft,
    setMoveRight,
    setFlyHeld,
    attack,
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
  } = useGameEngine({
    currentUserId: uid,
    accountEmail: email,
    isOfflineMode,
  });

  const handleExitSession = async () => {
    await flushSaveBeforeExit();
    onSignOut();
  };

  if (uiState.isLoadingSave || uiState.saveLoadError) {
    return (
      <LoadingSaveScreen
        message="Đang tải dữ liệu nhân vật từ đám mây..."
        errorMessage={uiState.saveLoadError}
        onRetry={() => void retryLoadSavedCharacter()}
        onSignOut={() => void handleExitSession()}
      />
    );
  }

  if (!uiState.hasSelectedClass) {
    return (
      <ClassSelectionScreen
        selectedClass={uiState.selectedDraftClass}
        selectedGender={uiState.selectedDraftGender}
        characterName={uiState.draftCharacterName}
        soundEnabled={uiState.soundEnabled}
        onSelectClass={setDraftClass}
        onSelectGender={setDraftGender}
        onNameChange={setDraftName}
        onToggleSound={toggleSound}
        onStartGame={confirmClassAndStart}
        onClose={() => void handleExitSession()}
      />
    );
  }

  return (
    <div className="relative w-full h-full overflow-hidden bg-[#07101f]">
      <GameWorldViewport
        worldRef={worldRef}
        stepFrame={stepFrame}
        onViewportWidthChanged={updateViewportWidth}
      />

      <GameHudOverlay
        state={uiState}
        onOpenProfile={() => openProfile(0)}
        onOpenUpgrade={() => openProfile(3)}
        onOpenInventory={() => openProfile(1)}
        onOpenSkills={() => openProfile(2)}
        onToggleQuest={toggleQuestMinimized}
        onSwitchMap={switchMap}
        onMoveLeftChanged={setMoveLeft}
        onMoveRightChanged={setMoveRight}
        onFlyHeldChanged={setFlyHeld}
        onAttack={attack}
        onUseSkillSlot={useSkillSlot}
        onLockedSkillClick={onLockedSkillClicked}
        onInteract={interactNearest}
        onUsePotion={useQuickPotion}
        onToggleSound={toggleSound}
        onToggleMusic={toggleMusic}
      />

      {uiState.showProfileModal && (
        <CharacterProfileModal
          player={uiState.player}
          quest={uiState.quest}
          skills={uiState.lockedSkills}
          initialTab={uiState.profileInitialTab}
          accountEmail={uiState.accountEmail}
          isSaving={uiState.isSaving}
          lastSavedText={uiState.lastSavedText}
          onDismiss={closeProfile}
          onSaveNow={saveNow}
          onSignOut={() => void handleExitSession()}
          onEquipItem={equipItem}
          onUnequipSlot={unequipSlot}
          onDiscardItem={discardBagItem}
          onUseConsumable={useConsumable}
          onUpgradeStat={upgradeStat}
          onLearnOrUpgradeSkill={learnOrUpgradeSkill}
        />
      )}

      {uiState.npcDialog && (
        <NpcQuestDialogModal
          dialog={uiState.npcDialog}
          onConfirm={confirmNpcDialogAction}
          onDismiss={dismissNpcDialog}
        />
      )}
    </div>
  );
};

export const App: React.FC = () => {
  const [authReady, setAuthReady] = useState(false);
  const [user, setUser] = useState<User | null>(null);
  const [isOfflineMode, setIsOfflineMode] = useState(
    () => isOfflineSessionActive() && Boolean(getLocalCharacterSummary())
  );

  useEffect(() => {
    void testFirestoreConnection();
    const unsub = onAuthStateChanged(auth, (nextUser) => {
      setUser(nextUser);
      setAuthReady(true);
      if (nextUser) {
        setOfflineSessionActive(false);
        setIsOfflineMode(false);
      }
    });
    return () => unsub();
  }, []);

  const handlePlayOffline = () => {
    setOfflineSessionActive(true);
    setIsOfflineMode(true);
  };

  const handleSignOut = async () => {
    setOfflineSessionActive(false);
    setIsOfflineMode(false);
    if (user) {
      try {
        await signOut(auth);
      } catch {
        // Ignore sign-out errors
      }
    }
  };

  if (!authReady) {
    return (
      <LoadingSaveScreen
        message="Đang khởi tạo Tiên Kiếm Ký..."
        errorMessage={null}
      />
    );
  }

  if (!user && !isOfflineMode) {
    return (
      <ErrorBoundary>
        <AuthScreen onPlayOffline={handlePlayOffline} />
      </ErrorBoundary>
    );
  }

  return (
    <ErrorBoundary>
      <GameSession
        key={user?.uid ?? 'offline'}
        uid={user?.uid ?? null}
        email={user?.email ?? null}
        isOfflineMode={isOfflineMode}
        onSignOut={() => void handleSignOut()}
      />
    </ErrorBoundary>
  );
};

export default App;

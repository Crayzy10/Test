package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.tooling.preview.Preview
import androidx.credentials.CredentialManager
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.game.GameViewModel
import com.example.game.data.GameSaveRepository
import com.example.game.model.CultivatorClass
import com.example.game.ui.AuthScreen
import com.example.game.ui.CharacterProfileModal
import com.example.game.ui.ClassSelectionScreen
import com.example.game.ui.GameHudOverlay
import com.example.game.ui.GameWorldViewport
import com.example.game.ui.LoadingSaveScreen
import com.example.game.ui.NpcQuestDialogModal
import com.example.game.ui.signOutFromGame
import com.example.ui.theme.MyApplicationTheme
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.isActive

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            MyApplicationTheme {
                AppEntry()
            }
        }
    }
}

@Composable
fun AppEntry() {
    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose {
            Firebase.auth.removeAuthStateListener(listener)
        }
    }

    val user = currentUser
    if (user == null) {
        AuthScreen(
            onAuthSuccess = { currentUser = Firebase.auth.currentUser },
        )
    } else {
        val uid = user.uid
        val email = user.email
        key(uid) {
            val gameViewModel: GameViewModel = viewModel(
                key = uid,
                factory = viewModelFactory {
                    initializer {
                        val app = checkNotNull(this[APPLICATION_KEY]) {
                            "APPLICATION_KEY missing from CreationExtras"
                        }
                        val databaseId = app.getString(R.string.firestore_database_id)
                        val db = FirebaseFirestore.getInstance(databaseId)
                        GameViewModel(
                            saveRepository = GameSaveRepository(db),
                            currentUserId = uid,
                            accountEmail = email,
                        )
                    }
                },
            )
            TienKiemKyApp(
                gameViewModel = gameViewModel,
                onSignOut = {
                    signOutFromGame(
                        credentialManager = credentialManager,
                        scope = scope,
                        onSignOutComplete = { currentUser = Firebase.auth.currentUser },
                    )
                },
            )
        }
    }
}

@Composable
fun TienKiemKyApp(
    gameViewModel: GameViewModel = viewModel(),
    onSignOut: (() -> Unit)? = null,
) {
    val uiState by gameViewModel.uiState.collectAsStateWithLifecycle()
    val lifecycleOwner = LocalLifecycleOwner.current

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_PAUSE -> gameViewModel.onLifecyclePause()
                Lifecycle.Event.ON_RESUME -> gameViewModel.onLifecycleResume()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    // VSync-locked 60fps/90fps/120fps game loop using Choreographer frame nanos
    LaunchedEffect(uiState.hasSelectedClass) {
        if (!uiState.hasSelectedClass) return@LaunchedEffect
        var lastNanos = 0L
        while (isActive) {
            withFrameNanos { frameNanos ->
                if (lastNanos != 0L) {
                    val dtSec = (frameNanos - lastNanos) / 1_000_000_000f
                    gameViewModel.stepFrame(dtSec)
                }
                lastNanos = frameNanos
            }
        }
    }

    if (uiState.isLoadingSave || uiState.saveLoadError != null) {
        LoadingSaveScreen(
            message = "Đang tải dữ liệu tu tiên...",
            errorMessage = uiState.saveLoadError,
            onRetry = gameViewModel::retryLoadSavedCharacter,
            onSignOut = onSignOut,
        )
    } else if (!uiState.hasSelectedClass) {
        ClassSelectionScreen(
            selectedClass = uiState.selectedDraftClass,
            onSelectClass = gameViewModel::setDraftClass,
            onStartGame = { chosen -> gameViewModel.confirmClassAndStart(chosen) },
            selectedGender = uiState.selectedDraftGender,
            onSelectGender = gameViewModel::setDraftGender,
            characterName = uiState.draftCharacterName,
            onNameChange = gameViewModel::setDraftName,
            soundEnabled = uiState.soundEnabled,
            onToggleSound = gameViewModel::toggleSound,
            onClose = onSignOut,
        )
    } else {
        BackHandler(enabled = uiState.showProfileModal || uiState.npcDialog != null) {
            if (uiState.showProfileModal) {
                gameViewModel.closeProfile()
            } else if (uiState.npcDialog != null) {
                gameViewModel.dismissNpcDialog()
            }
        }

        Box(modifier = Modifier.fillMaxSize()) {
            GameWorldViewport(
                worldState = gameViewModel.worldState,
                onViewportWidthChanged = gameViewModel::updateViewportWidth,
                modifier = Modifier.fillMaxSize(),
            )

            GameHudOverlay(
                state = uiState,
                onOpenProfile = { gameViewModel.openProfile(0) },
                onOpenUpgrade = { gameViewModel.openProfile(1) },
                onOpenInventory = { gameViewModel.openProfile(2) },
                onOpenSkills = { gameViewModel.openProfile(3) },
                onToggleQuest = gameViewModel::toggleQuestMinimized,
                onSwitchMap = gameViewModel::switchMap,
                onMoveLeftChanged = gameViewModel::setMoveLeft,
                onMoveRightChanged = gameViewModel::setMoveRight,
                onFlyHeldChanged = gameViewModel::setFlyHeld,
                onAttack = gameViewModel::attack,
                onUseSkill1 = gameViewModel::useSkill1,
                onUseSkillSlot = gameViewModel::useSkillSlot,
                onLockedSkillClick = gameViewModel::onLockedSkillClicked,
                onInteract = gameViewModel::interactNearest,
                onUsePotion = gameViewModel::useQuickPotion,
                onToggleSound = gameViewModel::toggleSound,
                onToggleMusic = gameViewModel::toggleMusic,
            )

            AnimatedVisibility(
                visible = uiState.showProfileModal,
                enter = slideInHorizontally(
                    animationSpec = tween(180),
                    initialOffsetX = { -it },
                ) + fadeIn(animationSpec = tween(160)),
                exit = slideOutHorizontally(
                    animationSpec = tween(160),
                    targetOffsetX = { -it },
                ) + fadeOut(animationSpec = tween(140)),
            ) {
                CharacterProfileModal(
                    player = uiState.player,
                    initialTab = uiState.profileInitialTab,
                    skills = uiState.lockedSkills,
                    quest = uiState.quest,
                    accountEmail = uiState.accountEmail,
                    isSaving = uiState.isSaving,
                    lastSavedText = uiState.lastSavedText,
                    onSaveNow = gameViewModel::saveNow,
                    onSignOut = onSignOut,
                    onDismiss = gameViewModel::closeProfile,
                    onEquipItem = gameViewModel::equipItem,
                    onUnequipSlot = gameViewModel::unequipSlot,
                    onDiscardItem = gameViewModel::discardBagItem,
                    onUseConsumable = gameViewModel::useConsumable,
                    onUpgradeStat = gameViewModel::upgradeStat,
                    onLearnOrUpgradeSkill = gameViewModel::learnOrUpgradeSkill,
                )
            }

            uiState.npcDialog?.let { dialog ->
                NpcQuestDialogModal(
                    dialog = dialog,
                    onConfirm = gameViewModel::confirmNpcDialogAction,
                    onDismiss = gameViewModel::dismissNpcDialog,
                )
            }
        }
    }
}

@Preview(showBackground = true, widthDp = 800, heightDp = 360)
@Composable
fun ClassSelectionPreview() {
    MyApplicationTheme {
        ClassSelectionScreen(
            selectedClass = CultivatorClass.KIEM_TU,
            onSelectClass = {},
            onStartGame = {},
        )
    }
}

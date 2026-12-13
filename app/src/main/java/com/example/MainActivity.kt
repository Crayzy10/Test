package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.game.GameViewModel
import com.example.game.model.CultivatorClass
import com.example.game.ui.CharacterProfileModal
import com.example.game.ui.ClassSelectionScreen
import com.example.game.ui.GameHudOverlay
import com.example.game.ui.GameWorldViewport
import com.example.game.ui.NpcQuestDialogModal
import com.example.ui.theme.MyApplicationTheme
import kotlinx.coroutines.isActive

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            MyApplicationTheme {
                TienKiemKyApp()
            }
        }
    }
}

@Composable
fun TienKiemKyApp(gameViewModel: GameViewModel = viewModel()) {
    val uiState by gameViewModel.uiState.collectAsStateWithLifecycle()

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

    if (!uiState.hasSelectedClass) {
        ClassSelectionScreen(
            selectedClass = uiState.selectedDraftClass,
            onSelectClass = gameViewModel::setDraftClass,
            onStartGame = gameViewModel::confirmClassAndStart,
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
                onToggleQuest = gameViewModel::toggleQuestMinimized,
                onSwitchMap = gameViewModel::switchMap,
                onMoveLeftChanged = gameViewModel::setMoveLeft,
                onMoveRightChanged = gameViewModel::setMoveRight,
                onFlyHeldChanged = gameViewModel::setFlyHeld,
                onAttack = gameViewModel::attack,
                onUseSkill1 = gameViewModel::useSkill1,
                onLockedSkillClick = gameViewModel::onLockedSkillClicked,
                onInteract = gameViewModel::interactNearest,
                onUsePotion = gameViewModel::useQuickPotion,
            )

            if (uiState.showProfileModal) {
                CharacterProfileModal(
                    player = uiState.player,
                    initialTab = uiState.profileInitialTab,
                    onDismiss = gameViewModel::closeProfile,
                    onEquipItem = gameViewModel::equipItem,
                    onUseConsumable = gameViewModel::useConsumable,
                    onUpgradeStat = gameViewModel::upgradeStat,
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

package com.example.game

import androidx.compose.runtime.State
import androidx.compose.runtime.mutableStateOf
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.game.audio.GameSoundEngine
import com.example.game.audio.SoundEffect
import com.example.game.data.GameSaveRepository
import com.example.game.model.CharacterGender
import com.example.game.model.CultivatorClass
import com.example.game.model.EnemyProjectile
import com.example.game.model.EquipSlot
import com.example.game.model.FloatingText
import com.example.game.model.FloatingTextType
import com.example.game.model.GameItem
import com.example.game.model.GameMapId
import com.example.game.model.GameUiState
import com.example.game.model.MonsterActionState
import com.example.game.model.MonsterEntity
import com.example.game.model.MonsterType
import com.example.game.model.NpcDialogData
import com.example.game.model.ParticleEffect
import com.example.game.model.PlayerActionState
import com.example.game.model.PlayerState
import com.example.game.model.ProjectileEffect
import com.example.game.model.QuestStage
import com.example.game.model.QuestState
import com.example.game.model.SkillBurstEffect
import com.example.game.model.SkillSlotInfo
import com.example.game.model.SlashEffect
import com.example.game.model.StatUpgradeType
import com.example.game.model.WorldRenderState
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.exp
import kotlin.math.roundToInt
import kotlin.math.roundToLong
import kotlin.random.Random

class GameViewModel(
    private val saveRepository: GameSaveRepository? = null,
    private val currentUserId: String? = null,
    private val accountEmail: String? = null,
) : ViewModel() {

    companion object {
        const val NPC_X = 280f
        const val SHRINE_X = 480f
        const val PORTAL_RIGHT_TIEN_GIA_X = 2050f
        const val PORTAL_LEFT_PHONG_CHAU_X = 150f
        const val PORTAL_RIGHT_PHONG_CHAU_X = 2250f
        const val PORTAL_LEFT_QUY_VUC_X = 150f

        private const val GROUND_MOVE_SPEED = 450f
        private const val FLY_MOVE_SPEED = 540f
        private const val JUMP_VELOCITY = 640f
        private const val FLY_ASCEND_SPEED = 290f
        private const val MAX_FLY_HEIGHT = 240f
        private const val GRAVITY = 1650f
        private const val TICK_MS = 16L
        const val SKILL_1_COOLDOWN_MS = 10_000L
        const val SKILL_1_KI_COST = 15
        const val SKILL_1_DAMAGE_MULTIPLIER = 1.40f
    }

    // Slow HUD state: only updated when HUD-visible values (HP/KI/SM/KV/Quest/Modal/Interact) change
    private val _uiState = MutableStateFlow(GameUiState())
    val uiState: StateFlow<GameUiState> = _uiState.asStateFlow()

    // Fast 60fps VSync-driven world state: read ONLY inside Canvas draw scope (0 HUD recompositions)
    private val _worldState = mutableStateOf(WorldRenderState())
    val worldState: State<WorldRenderState> = _worldState

    private var moveLeftHeld = false
    private var moveRightHeld = false
    private var flyHeld = false

    private var viewportWidthPx = 1280f
    private var walkAnimAccumulatorSec = 0f
    private var flyParticleAccumulatorSec = 0f
    private var regenAccumulatorMs = 0L
    private var hudSyncAccumulatorMs = 0L
    private var nextEffectId = 1L
    private var bannerClearAtMs = 0L

    private var simMonsters: List<MonsterEntity> = emptyList()
    private var simProjectiles: MutableList<ProjectileEffect> = mutableListOf()
    private var simEnemyProjectiles: MutableList<EnemyProjectile> = mutableListOf()
    private var simSlashes: MutableList<SlashEffect> = mutableListOf()
    private var simSkillBursts: MutableList<SkillBurstEffect> = mutableListOf()
    private var simParticles: MutableList<ParticleEffect> = mutableListOf()
    private var simFloatingTexts: MutableList<FloatingText> = mutableListOf()
    private var simSkill1CooldownMs: Long = 0L
    private val simSkillCooldownsMs = longArrayOf(0L, 0L, 0L, 0L)
    private val simSkillMaxCooldownsMs = longArrayOf(10_000L, 12_000L, 18_000L, 22_000L)
    private var simCameraX: Float = 0f
    private var simAnimTimeSec: Float = 0f

    private val soundEngine = GameSoundEngine()
    private val saveMutex = Mutex()
    private var hasUnsavedChanges = false
    private var periodicSaveAccumulatorMs = 0L
    private var activeSaveJob: Job? = null

    init {
        if (saveRepository != null && !currentUserId.isNullOrBlank()) {
            _uiState.update {
                it.copy(
                    isLoadingSave = true,
                    accountEmail = accountEmail,
                )
            }
            loadSavedCharacter()
        } else {
            _uiState.update { it.copy(accountEmail = accountEmail) }
        }
    }

    fun retryLoadSavedCharacter() {
        if (saveRepository != null && !currentUserId.isNullOrBlank()) {
            loadSavedCharacter()
        }
    }

    private fun loadSavedCharacter() {
        val repo = saveRepository ?: return
        val uid = currentUserId?.takeIf { it.isNotBlank() } ?: return
        _uiState.update { it.copy(isLoadingSave = true, saveLoadError = null) }
        viewModelScope.launch {
            val result = repo.loadCharacter(uid)
            result.onSuccess { loaded ->
                if (loaded == null) {
                    _uiState.update {
                        it.copy(
                            isLoadingSave = false,
                            saveLoadError = null,
                            hasSelectedClass = false,
                        )
                    }
                } else {
                    val baseSkills = skillsForClass(loaded.player.cultivatorClass)
                    val savedById = loaded.skillProgress.associateBy { it.id }
                    val restoredSkills = baseSkills.map { base ->
                        val saved = savedById[base.id]
                        if (saved != null) {
                            base.copy(
                                isLocked = saved.locked,
                                level = saved.level,
                                damagePercent = saved.damagePercent,
                                masteryPercent = saved.masteryPercent,
                                unlockHint = saved.unlockHint.ifBlank { base.unlockHint },
                            )
                        } else {
                            base
                        }
                    }

                    simMonsters = createInitialMonsters()
                    simProjectiles.clear()
                    simEnemyProjectiles.clear()
                    simSlashes.clear()
                    simSkillBursts.clear()
                    simParticles.clear()
                    simFloatingTexts.clear()
                    simSkill1CooldownMs = 0L
                    for (i in simSkillCooldownsMs.indices) simSkillCooldownsMs[i] = 0L
                    simAnimTimeSec = 0f
                    simCameraX = (loaded.player.x - viewportWidthPx * 0.42f)
                        .coerceIn(0f, (loaded.currentMap.worldWidth - viewportWidthPx).coerceAtLeast(0f))

                    soundEngine.sfxEnabled = loaded.soundEnabled
                    soundEngine.bgmEnabled = loaded.musicEnabled
                    if (loaded.musicEnabled) {
                        soundEngine.startBgm()
                    }

                    bannerClearAtMs = System.currentTimeMillis() + 4500L
                    _uiState.value = GameUiState(
                        hasSelectedClass = true,
                        selectedDraftClass = loaded.player.cultivatorClass,
                        selectedDraftGender = loaded.player.gender,
                        draftCharacterName = loaded.player.name,
                        currentMap = loaded.currentMap,
                        player = loaded.player,
                        quest = loaded.quest,
                        monsters = simMonsters,
                        lockedSkills = restoredSkills,
                        skill1CooldownMs = 0L,
                        skill1MaxCooldownMs = SKILL_1_COOLDOWN_MS,
                        skillCooldownsMs = simSkillCooldownsMs.toList(),
                        skillMaxCooldownsMs = simSkillMaxCooldownsMs.toList(),
                        soundEnabled = loaded.soundEnabled,
                        musicEnabled = loaded.musicEnabled,
                        isLoadingSave = false,
                        saveLoadError = null,
                        lastSavedText = "Đã đồng bộ dữ liệu",
                        accountEmail = accountEmail,
                        bannerMessage = "Chào mừng ${loaded.player.name} (${loaded.player.cultivatorClass.displayName}) trở lại!",
                    )
                    _worldState.value = WorldRenderState(
                        currentMap = loaded.currentMap,
                        player = loaded.player,
                        cameraX = simCameraX,
                        animTimeSec = 0f,
                        questActionable = loaded.quest.isActionableTurnIn,
                        monsters = simMonsters,
                    )
                    hasUnsavedChanges = false
                }
            }.onFailure { err ->
                _uiState.update {
                    it.copy(
                        isLoadingSave = false,
                        saveLoadError = err.localizedMessage ?: "Không thể tải dữ liệu lưu trữ.",
                    )
                }
            }
        }
    }

    private fun buildSaveSnapshot(): GameUiState {
        val hud = _uiState.value
        val world = _worldState.value
        return hud.copy(
            currentMap = world.currentMap,
            player = world.player,
        )
    }

    private fun markDirtyAndSave(immediate: Boolean = false) {
        if (!_uiState.value.hasSelectedClass) return
        hasUnsavedChanges = true
        if (!immediate || saveRepository == null || currentUserId.isNullOrBlank()) return
        launchSave(isInitialCreate = false)
    }

    fun saveNow() {
        if (!_uiState.value.hasSelectedClass) return
        if (saveRepository == null || currentUserId.isNullOrBlank()) {
            showBanner("Đã lưu tạm trong phiên (chế độ cục bộ).")
            return
        }
        hasUnsavedChanges = true
        launchSave(isInitialCreate = false, notifyOnSuccess = true)
    }

    private fun launchSave(isInitialCreate: Boolean, notifyOnSuccess: Boolean = false) {
        val repo = saveRepository ?: return
        val uid = currentUserId?.takeIf { it.isNotBlank() } ?: return
        val snapshot = buildSaveSnapshot()
        activeSaveJob = viewModelScope.launch {
            saveMutex.withLock {
                _uiState.update { it.copy(isSaving = true) }
                val res = if (isInitialCreate) {
                    repo.createCharacter(uid, snapshot)
                } else {
                    repo.saveProgress(uid, snapshot)
                }
                res.onSuccess {
                    hasUnsavedChanges = false
                    _uiState.update {
                        it.copy(
                            isSaving = false,
                            lastSavedText = "Đã lưu Cloud",
                        )
                    }
                    if (notifyOnSuccess) {
                        showBanner("Đã lưu tiến trình nhân vật lên đám mây!")
                    }
                }.onFailure {
                    _uiState.update {
                        it.copy(
                            isSaving = false,
                            lastSavedText = "Chờ đồng bộ...",
                        )
                    }
                }
            }
        }
    }

    override fun onCleared() {
        if (_uiState.value.hasSelectedClass && hasUnsavedChanges && saveRepository != null && !currentUserId.isNullOrBlank()) {
            val snapshot = buildSaveSnapshot()
            val repo = saveRepository
            val uid = currentUserId
            CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
                repo.saveProgress(uid, snapshot)
            }
        }
        super.onCleared()
        soundEngine.release()
    }

    fun onLifecyclePause() {
        soundEngine.onPause()
        if (_uiState.value.hasSelectedClass) {
            hasUnsavedChanges = true
            launchSave(isInitialCreate = false)
        }
    }

    fun onLifecycleResume() {
        soundEngine.onResume()
        if (_uiState.value.hasSelectedClass && _uiState.value.musicEnabled) {
            soundEngine.startBgm()
        }
    }

    fun toggleSound() {
        val next = !_uiState.value.soundEnabled
        soundEngine.sfxEnabled = next
        _uiState.update { it.copy(soundEnabled = next) }
        if (next) soundEngine.play(SoundEffect.UI_CLICK)
        markDirtyAndSave(immediate = true)
    }

    fun toggleMusic() {
        val next = !_uiState.value.musicEnabled
        soundEngine.bgmEnabled = next
        _uiState.update { it.copy(musicEnabled = next) }
        soundEngine.play(SoundEffect.UI_CLICK)
        markDirtyAndSave(immediate = true)
    }

    fun updateViewportWidth(widthPx: Float) {
        if (widthPx > 100f) {
            viewportWidthPx = widthPx
        }
    }

    fun setDraftClass(cultivatorClass: CultivatorClass) {
        if (_uiState.value.hasSelectedClass) return
        soundEngine.play(SoundEffect.UI_CLICK)
        _uiState.update { it.copy(selectedDraftClass = cultivatorClass) }
    }

    fun setDraftGender(gender: CharacterGender) {
        if (_uiState.value.hasSelectedClass) return
        soundEngine.play(SoundEffect.UI_CLICK)
        _uiState.update { it.copy(selectedDraftGender = gender) }
    }

    fun setDraftName(name: String) {
        if (_uiState.value.hasSelectedClass) return
        val sanitized = name.take(18)
        _uiState.update { it.copy(draftCharacterName = sanitized) }
    }

    fun confirmClassAndStart(cultivatorClass: CultivatorClass, customName: String? = null) {
        if (_uiState.value.hasSelectedClass) {
            showBanner("Môn phái đã được cố định, không thể đổi lại!")
            return
        }
        soundEngine.play(SoundEffect.REWARD)
        if (_uiState.value.musicEnabled) {
            soundEngine.startBgm()
        }
        val chosenName = (customName ?: _uiState.value.draftCharacterName).trim()
            .ifEmpty { if (cultivatorClass == CultivatorClass.KIEM_TU) "Lam Ngọc Kiếm Tôn" else "Lam Ngọc Ma Tôn" }
        val starterWeapon = when (cultivatorClass) {
            CultivatorClass.KIEM_TU -> GameItem(
                id = "starter_sword",
                name = "Thanh Vân Mộc Kiếm",
                description = "Thanh kiếm nhập môn của đệ tử Kiếm Tu.",
                slot = EquipSlot.VU_KHI,
            )
            CultivatorClass.MA_TU -> GameItem(
                id = "starter_orb",
                name = "Hắc Ngọc Ma Châu",
                description = "Pháp bảo sơ cấp dẫn tụ ma linh khí để xuất chưởng.",
                slot = EquipSlot.VU_KHI,
            )
        }
        val starterRobe = GameItem(
            id = "starter_robe",
            name = "Lam Ngọc Đạo Bào",
            description = "Y phục tu luyện cơ bản, bảo hộ kinh mạch.",
            slot = EquipSlot.AO_GIAP,
        )
        val starterPotion = GameItem(
            id = "potion_small",
            name = "Hồi Huyết Đan",
            description = "Khôi phục ngay 150 Máu và 100 Linh Khí.",
            isConsumable = true,
            healHp = 150,
            healKi = 100,
            quantity = 3,
        )

        val initialPlayer = PlayerState(
            name = chosenName,
            cultivatorClass = cultivatorClass,
            gender = _uiState.value.selectedDraftGender,
            currentHp = 500,
            currentKi = 500,
            baseMaxHp = 500,
            baseMaxKi = 500,
            baseAtk = 20,
            baseCritPercent = 1,
            baseDef = 10,
            sucManh = 0L,
            khiVan = 0L,
            x = 380f,
            y = 0f,
            equippedItems = mapOf(
                EquipSlot.VU_KHI to starterWeapon,
                EquipSlot.AO_GIAP to starterRobe,
            ),
            bagItems = listOf(starterPotion),
        )

        simMonsters = createInitialMonsters()
        simProjectiles.clear()
        simEnemyProjectiles.clear()
        simSlashes.clear()
        simSkillBursts.clear()
        simParticles.clear()
        simFloatingTexts.clear()
        simSkill1CooldownMs = 0L
        for (i in simSkillCooldownsMs.indices) simSkillCooldownsMs[i] = 0L
        simCameraX = 0f
        simAnimTimeSec = 0f

        val initialQuest = QuestState(stage = QuestStage.NOT_ACCEPTED_1)
        val initialSkills = skillsForClass(cultivatorClass)
        _uiState.value = GameUiState(
            hasSelectedClass = true,
            selectedDraftClass = cultivatorClass,
            draftCharacterName = chosenName,
            currentMap = GameMapId.TIEN_GIA,
            player = initialPlayer,
            quest = initialQuest,
            monsters = simMonsters,
            lockedSkills = initialSkills,
            skill1CooldownMs = 0L,
            skill1MaxCooldownMs = SKILL_1_COOLDOWN_MS,
            skillCooldownsMs = simSkillCooldownsMs.toList(),
            skillMaxCooldownsMs = simSkillMaxCooldownsMs.toList(),
            soundEnabled = _uiState.value.soundEnabled,
            musicEnabled = _uiState.value.musicEnabled,
            accountEmail = accountEmail,
            lastSavedText = if (saveRepository != null) "Đang lưu..." else null,
            bannerMessage = "Chào mừng $chosenName đến Tiên Gia! Môn phái ${cultivatorClass.displayName} đã được khóa cố định.",
        )
        _worldState.value = WorldRenderState(
            currentMap = GameMapId.TIEN_GIA,
            player = initialPlayer,
            cameraX = 0f,
            animTimeSec = 0f,
            questActionable = initialQuest.isActionableTurnIn,
            monsters = simMonsters,
        )
        bannerClearAtMs = System.currentTimeMillis() + 4500L
        if (saveRepository != null && !currentUserId.isNullOrBlank()) {
            launchSave(isInitialCreate = true)
        }
    }

    private fun skillsForClass(cultivatorClass: CultivatorClass): List<SkillSlotInfo> {
        return when (cultivatorClass) {
            CultivatorClass.KIEM_TU -> listOf(
                SkillSlotInfo(
                    id = "k1",
                    name = "Thanh Phong",
                    unlockHint = "Chém kiếm khí xanh lá 140% Sức Đánh · Hồi 10s",
                    isLocked = false,
                    damagePercent = 140,
                    cooldownSeconds = 10,
                    level = 1,
                    kiCost = 15,
                    learnCostKhiVan = 120L,
                    requiredSucManh = 0L,
                    description = "Phóng kiếm khí Thanh Phong xuyên phá tối đa 3 mục tiêu.",
                ),
                SkillSlotInfo(
                    id = "k2",
                    name = "Kiếm Ảnh",
                    unlockHint = "Cần 500 Sức Mạnh & 150 Khí Vận để học",
                    isLocked = true,
                    damagePercent = 185,
                    cooldownSeconds = 12,
                    level = 0,
                    kiCost = 25,
                    learnCostKhiVan = 150L,
                    requiredSucManh = 500L,
                    description = "Liên hoàn kiếm ảnh xung kích 185% Sức Đánh tầm trung.",
                ),
                SkillSlotInfo(
                    id = "k3",
                    name = "Hộ Thể",
                    unlockHint = "Cần 2.000 Sức Mạnh & 400 Khí Vận để học",
                    isLocked = true,
                    damagePercent = 0,
                    cooldownSeconds = 18,
                    level = 0,
                    kiCost = 30,
                    learnCostKhiVan = 400L,
                    requiredSucManh = 2_000L,
                    description = "Kết ấn Hộ Thể tăng +20 Giáp trong 8s và hồi 80 Máu.",
                    isShieldBuff = true,
                ),
                SkillSlotInfo(
                    id = "k4",
                    name = "Vạn Kiếm",
                    unlockHint = "Cần 5.000 Sức Mạnh & 800 Khí Vận để học",
                    isLocked = true,
                    damagePercent = 260,
                    cooldownSeconds = 22,
                    level = 0,
                    kiCost = 45,
                    learnCostKhiVan = 800L,
                    requiredSucManh = 5_000L,
                    description = "Triệu hồi Vạn Kiếm Quy Tông gây 260% Sức Đánh diện rộng.",
                ),
            )
            CultivatorClass.MA_TU -> listOf(
                SkillSlotInfo(
                    id = "m1",
                    name = "Thanh Phong",
                    unlockHint = "Chém kiếm khí xanh lá 140% Sức Đánh · Hồi 10s",
                    isLocked = false,
                    damagePercent = 140,
                    cooldownSeconds = 10,
                    level = 1,
                    kiCost = 15,
                    learnCostKhiVan = 120L,
                    requiredSucManh = 0L,
                    description = "Tung luồng linh khí Thanh Phong công phá tối đa 3 mục tiêu.",
                ),
                SkillSlotInfo(
                    id = "m2",
                    name = "Huyết Trảo",
                    unlockHint = "Cần 500 Sức Mạnh & 150 Khí Vận để học",
                    isLocked = true,
                    damagePercent = 185,
                    cooldownSeconds = 12,
                    level = 0,
                    kiCost = 25,
                    learnCostKhiVan = 150L,
                    requiredSucManh = 500L,
                    description = "Phóng Ma Trảo tầm xa gây 185% Sức Đánh bạo phát.",
                ),
                SkillSlotInfo(
                    id = "m3",
                    name = "Ma Giáp",
                    unlockHint = "Cần 2.000 Sức Mạnh & 400 Khí Vận để học",
                    isLocked = true,
                    damagePercent = 0,
                    cooldownSeconds = 18,
                    level = 0,
                    kiCost = 30,
                    learnCostKhiVan = 400L,
                    requiredSucManh = 2_000L,
                    description = "Kích hoạt Ma Giáp tăng +20 Giáp trong 8s và hồi 80 Máu.",
                    isShieldBuff = true,
                ),
                SkillSlotInfo(
                    id = "m4",
                    name = "Thiên Ma",
                    unlockHint = "Cần 5.000 Sức Mạnh & 800 Khí Vận để học",
                    isLocked = true,
                    damagePercent = 260,
                    cooldownSeconds = 22,
                    level = 0,
                    kiCost = 45,
                    learnCostKhiVan = 800L,
                    requiredSucManh = 5_000L,
                    description = "Thiên Ma Giáng Lâm bùng nổ 260% Sức Đánh diện rộng.",
                ),
            )
        }
    }

    private fun createInitialMonsters(): List<MonsterEntity> {
        return listOf(
            MonsterEntity("boar_1", MonsterType.LON_RUNG, GameMapId.TIEN_GIA, 1060f, 1060f, hp = 25, maxHp = 25, patrolDir = 1f, animPhase = 0.2f),
            MonsterEntity("boar_2", MonsterType.LON_RUNG, GameMapId.TIEN_GIA, 1320f, 1320f, hp = 25, maxHp = 25, patrolDir = -1f, animPhase = 1.4f),
            MonsterEntity("boar_3", MonsterType.LON_RUNG, GameMapId.TIEN_GIA, 1580f, 1580f, hp = 25, maxHp = 25, patrolDir = 1f, animPhase = 2.6f),
            MonsterEntity("boar_4", MonsterType.LON_RUNG, GameMapId.TIEN_GIA, 1820f, 1820f, hp = 25, maxHp = 25, patrolDir = -1f, animPhase = 3.8f),
            MonsterEntity("hound_1", MonsterType.QUY_CAU, GameMapId.NUI_PHONG_CHAU, 680f, 680f, hp = 200, maxHp = 200, patrolDir = 1f, animPhase = 0.5f),
            MonsterEntity("hound_2", MonsterType.QUY_CAU, GameMapId.NUI_PHONG_CHAU, 1100f, 1100f, hp = 200, maxHp = 200, patrolDir = -1f, animPhase = 1.8f),
            MonsterEntity("hound_3", MonsterType.QUY_CAU, GameMapId.NUI_PHONG_CHAU, 1540f, 1540f, hp = 200, maxHp = 200, patrolDir = 1f, animPhase = 3.1f),
            MonsterEntity("hound_4", MonsterType.QUY_CAU, GameMapId.NUI_PHONG_CHAU, 1960f, 1960f, hp = 200, maxHp = 200, patrolDir = -1f, animPhase = 4.4f),
            MonsterEntity(
                id = "boss_ma_ton",
                type = MonsterType.MA_TON,
                mapId = GameMapId.QUY_VUC,
                homeX = 1520f,
                x = 1520f,
                facingRight = false,
                hp = 1000,
                maxHp = 1000,
                actionState = MonsterActionState.IDLE,
                patrolDir = -1f,
                animPhase = 0f,
            ),
        )
    }

    fun setMoveLeft(held: Boolean) {
        moveLeftHeld = held
    }

    fun setMoveRight(held: Boolean) {
        moveRightHeld = held
    }

    fun setFlyHeld(held: Boolean) {
        val wasHeld = flyHeld
        flyHeld = held
        if (held && !wasHeld) {
            jump()
        }
    }

    fun jump() {
        val state = _uiState.value
        val world = _worldState.value
        if (!state.hasSelectedClass || state.showProfileModal || state.npcDialog != null) return
        val p = world.player
        if (p.y <= 2f) {
            soundEngine.play(SoundEffect.JUMP)
            val boosted = p.copy(
                vy = JUMP_VELOCITY,
                actionState = PlayerActionState.JUMPING,
            )
            spawnQiBurst(p.x, 8f, count = 7, colorArgb = 0xFF7DD3FC)
            _worldState.value = world.copy(player = boosted)
            _uiState.update { it.copy(player = boosted) }
        }
    }

    fun attack() {
        val state = _uiState.value
        val world = _worldState.value
        if (!state.hasSelectedClass || state.showProfileModal || state.npcDialog != null) return

        val player = world.player
        if (player.attackCooldownMs > 0L) return

        val isKiemTu = player.cultivatorClass == CultivatorClass.KIEM_TU
        soundEngine.play(if (isKiemTu) SoundEffect.SWORD_SLASH else SoundEffect.MAGIC_BLAST)
        val kiCost = if (isKiemTu) 2 else 6
        val hasEnoughKi = player.currentKi >= kiCost
        val actualKi = if (hasEnoughKi) player.currentKi - kiCost else player.currentKi

        val isCrit = Random.nextInt(100) < player.totalCritPercent
        val baseRoll = player.totalAtk
        val finalDamage = (if (isCrit) baseRoll * 2 else baseRoll).coerceAtLeast(1)

        val dir = if (player.facingRight) 1f else -1f
        simSlashes += SlashEffect(
            id = nextEffectId++,
            x = player.x + dir * 56f,
            y = player.y + 54f,
            facingRight = player.facingRight,
            isSword = isKiemTu,
        )

        var updatedPlayer = player.copy(
            currentKi = actualKi,
            vx = player.vx + dir * (if (isKiemTu) 150f else -50f),
            actionState = if (isKiemTu) PlayerActionState.ATTACK_SLASH else PlayerActionState.ATTACK_BLAST,
            attackAnimTimerMs = 280L,
            attackCooldownMs = if (isKiemTu) 300L else 360L,
        )
        var quest = state.quest

        if (isKiemTu) {
            val hitRes = applyPlayerHitInRadius(
                monsters = simMonsters,
                currentMap = world.currentMap,
                hitCenterX = player.x + dir * 84f,
                hitRadius = 128f,
                damage = finalDamage,
                isCrit = isCrit,
                player = updatedPlayer,
                quest = quest,
                dir = dir,
            )
            simMonsters = hitRes.monsters
            updatedPlayer = hitRes.player
            quest = hitRes.quest

            if (hasEnoughKi) {
                simProjectiles += ProjectileEffect(
                    id = nextEffectId++,
                    x = player.x + dir * 68f,
                    y = player.y + 54f,
                    vx = dir * 820f,
                    isSwordWave = true,
                    damage = (finalDamage * 0.75f).toInt().coerceAtLeast(1),
                    isCrit = isCrit,
                    lifeMs = 360L,
                )
            }
            spawnQiBurst(player.x + dir * 60f, player.y + 52f, count = 6, colorArgb = 0xFF38BDF8)
        } else {
            simProjectiles += ProjectileEffect(
                id = nextEffectId++,
                x = player.x + dir * 58f,
                y = player.y + 58f,
                vx = dir * 880f,
                isSwordWave = false,
                damage = finalDamage,
                isCrit = isCrit,
                lifeMs = 820L,
            )
            spawnQiBurst(player.x + dir * 50f, player.y + 58f, count = 7, colorArgb = 0xFFA855F7)
        }

        _worldState.value = world.copy(
            player = updatedPlayer,
            monsters = simMonsters,
            projectiles = simProjectiles.toList(),
            slashEffects = simSlashes.toList(),
            particles = simParticles.toList(),
            floatingTexts = simFloatingTexts.toList(),
        )
        _uiState.update {
            it.copy(
                player = updatedPlayer,
                quest = quest,
                monsters = simMonsters,
                projectiles = simProjectiles.toList(),
                slashEffects = simSlashes.toList(),
                floatingTexts = simFloatingTexts.toList(),
            )
        }
    }

    fun useSkill1() {
        val state = _uiState.value
        val world = _worldState.value
        if (!state.hasSelectedClass || state.showProfileModal || state.npcDialog != null) return

        if (simSkill1CooldownMs > 0L) {
            val secLeft = ceil(simSkill1CooldownMs / 1000.0).toInt().coerceAtLeast(1)
            showBanner("Skill 1 đang hồi chiêu (${secLeft}s)!")
            return
        }

        val player = world.player
        if (player.currentKi < SKILL_1_KI_COST) {
            showBanner("Không đủ Linh Khí (cần $SKILL_1_KI_COST KI)!")
            return
        }

        val skill1 = state.lockedSkills.getOrNull(0)
        val skillDamageMult = (skill1?.damagePercent ?: 140) / 100f
        val isCrit = Random.nextInt(100) < player.totalCritPercent
        val base140 = (player.totalAtk * skillDamageMult).roundToInt().coerceAtLeast(1)
        val finalDamage = (if (isCrit) base140 * 2 else base140).coerceAtLeast(1)
        val dir = if (player.facingRight) 1f else -1f

        soundEngine.play(SoundEffect.SKILL_GREEN)
        simSkill1CooldownMs = SKILL_1_COOLDOWN_MS
        simSkillCooldownsMs[0] = SKILL_1_COOLDOWN_MS

        simSlashes += SlashEffect(
            id = nextEffectId++,
            x = player.x + dir * 64f,
            y = player.y + 56f,
            facingRight = player.facingRight,
            isSword = true,
            isGreenSkill = true,
            maxAgeMs = 340L,
        )

        simProjectiles += ProjectileEffect(
            id = nextEffectId++,
            x = player.x + dir * 68f,
            y = player.y + 56f,
            vx = dir * 880f,
            isSwordWave = true,
            isSkill1GreenWave = true,
            damage = finalDamage,
            isCrit = isCrit,
            lifeMs = 950L,
        )

        spawnQiBurst(player.x + dir * 54f, player.y + 56f, count = 12, colorArgb = 0xFF4ADE80)

        val updatedPlayer = player.copy(
            currentKi = (player.currentKi - SKILL_1_KI_COST).coerceAtLeast(0),
            vx = player.vx + dir * 180f,
            actionState = PlayerActionState.ATTACK_SLASH,
            attackAnimTimerMs = 340L,
            attackCooldownMs = 300L,
        )
        val updatedSkills = state.lockedSkills.mapIndexed { i, sk ->
            if (i == 0) sk.copy(masteryPercent = (sk.masteryPercent + 10).coerceAtMost(100)) else sk
        }

        _worldState.value = world.copy(
            player = updatedPlayer,
            projectiles = simProjectiles.toList(),
            slashEffects = simSlashes.toList(),
            particles = simParticles.toList(),
        )
        _uiState.update {
            it.copy(
                player = updatedPlayer,
                lockedSkills = updatedSkills,
                projectiles = simProjectiles.toList(),
                slashEffects = simSlashes.toList(),
                skill1CooldownMs = simSkill1CooldownMs,
                skillCooldownsMs = simSkillCooldownsMs.toList(),
            )
        }
    }

    fun useSkillSlot(slotIndex: Int) {
        if (slotIndex == 0) {
            useSkill1()
            return
        }
        val state = _uiState.value
        val world = _worldState.value
        if (!state.hasSelectedClass || state.showProfileModal || state.npcDialog != null) return

        val skill = state.lockedSkills.getOrNull(slotIndex) ?: return
        if (skill.isLocked) {
            onLockedSkillClicked(skill)
            return
        }
        val cdMs = simSkillCooldownsMs.getOrElse(slotIndex) { 0L }
        if (cdMs > 0L) {
            val secLeft = ceil(cdMs / 1000.0).toInt().coerceAtLeast(1)
            showBanner("${skill.name} đang hồi chiêu (${secLeft}s)!")
            return
        }
        var player = world.player
        if (player.currentKi < skill.kiCost) {
            showBanner("Không đủ Linh Khí (cần ${skill.kiCost} KI)!")
            return
        }

        val maxCd = skill.cooldownSeconds * 1000L
        simSkillCooldownsMs[slotIndex] = maxCd
        var quest = state.quest
        val dir = if (player.facingRight) 1f else -1f

        if (skill.isShieldBuff) {
            soundEngine.play(SoundEffect.UPGRADE)
            val healAmt = 80 + skill.level * 25
            player = player.copy(
                currentKi = (player.currentKi - skill.kiCost).coerceAtLeast(0),
                currentHp = (player.currentHp + healAmt).coerceAtMost(player.maxHp),
                shieldBuffMs = 8_000L + skill.level * 1_000L,
                actionState = PlayerActionState.MEDITATE,
                attackAnimTimerMs = 360L,
            )
            spawnQiBurst(player.x, player.y + 48f, count = 16, colorArgb = 0xFF34D399)
            simFloatingTexts += FloatingText(
                id = nextEffectId++,
                x = player.x,
                y = player.y + 115f,
                text = "${skill.name}: +20 Giáp · +$healAmt Máu",
                type = FloatingTextType.HEAL,
            )
        } else {
            val isUlt = slotIndex == 3
            soundEngine.play(if (isUlt) SoundEffect.SKILL_ULTIMATE else SoundEffect.SKILL_GREEN)
            val isCrit = Random.nextInt(100) < player.totalCritPercent
            val mult = skill.damagePercent / 100f
            val baseDmg = (player.totalAtk * mult).roundToInt().coerceAtLeast(1)
            val finalDmg = if (isCrit) baseDmg * 2 else baseDmg

            simSlashes += SlashEffect(
                id = nextEffectId++,
                x = player.x + dir * 70f,
                y = player.y + 56f,
                facingRight = player.facingRight,
                isSword = true,
                isBossDemon = player.cultivatorClass == CultivatorClass.MA_TU,
                isGreenSkill = player.cultivatorClass == CultivatorClass.KIEM_TU,
                maxAgeMs = if (isUlt) 420L else 320L,
            )

            val hitRes = applyPlayerHitInRadius(
                monsters = simMonsters,
                currentMap = world.currentMap,
                hitCenterX = if (isUlt) player.x + dir * 40f else player.x + dir * 100f,
                hitRadius = if (isUlt) 280f else 175f,
                damage = finalDmg,
                isCrit = isCrit,
                player = player.copy(
                    currentKi = (player.currentKi - skill.kiCost).coerceAtLeast(0),
                    actionState = PlayerActionState.ATTACK_SLASH,
                    attackAnimTimerMs = 380L,
                    attackCooldownMs = 300L,
                ),
                quest = quest,
                dir = dir,
                maxTargets = if (isUlt) 6 else 3,
            )
            simMonsters = hitRes.monsters
            player = hitRes.player
            quest = hitRes.quest

            if (isUlt) {
                simSkillBursts += SkillBurstEffect(
                    id = nextEffectId++,
                    x = player.x + dir * 90f,
                    y = player.y + 54f,
                    maxAgeMs = 420L,
                )
            } else {
                simProjectiles += ProjectileEffect(
                    id = nextEffectId++,
                    x = player.x + dir * 68f,
                    y = player.y + 58f,
                    vx = dir * 920f,
                    isSwordWave = player.cultivatorClass == CultivatorClass.KIEM_TU,
                    isSkill1GreenWave = false,
                    damage = (finalDmg * 0.6f).roundToInt().coerceAtLeast(1),
                    isCrit = isCrit,
                    lifeMs = 760L,
                )
            }
            spawnQiBurst(
                player.x + dir * 64f,
                player.y + 56f,
                count = if (isUlt) 22 else 14,
                colorArgb = if (player.cultivatorClass == CultivatorClass.KIEM_TU) 0xFF38BDF8 else 0xFFC026D3,
            )
        }

        val updatedSkills = state.lockedSkills.mapIndexed { i, sk ->
            if (i == slotIndex) sk.copy(masteryPercent = (sk.masteryPercent + 12).coerceAtMost(100)) else sk
        }

        _worldState.value = world.copy(
            player = player,
            monsters = simMonsters,
            projectiles = simProjectiles.toList(),
            slashEffects = simSlashes.toList(),
            skillBursts = simSkillBursts.toList(),
            particles = simParticles.toList(),
            floatingTexts = simFloatingTexts.toList(),
            shieldActive = player.shieldBuffMs > 0L,
        )
        _uiState.update {
            it.copy(
                player = player,
                quest = quest,
                monsters = simMonsters,
                lockedSkills = updatedSkills,
                projectiles = simProjectiles.toList(),
                slashEffects = simSlashes.toList(),
                floatingTexts = simFloatingTexts.toList(),
                skillCooldownsMs = simSkillCooldownsMs.toList(),
            )
        }
    }

    fun learnOrUpgradeSkill(skillId: String) {
        val state = _uiState.value
        val idx = state.lockedSkills.indexOfFirst { it.id == skillId }
        if (idx < 0) return
        val skill = state.lockedSkills[idx]
        val player = _worldState.value.player

        if (skill.level >= skill.maxLevel) {
            showBanner("${skill.name} đã đạt cấp tối đa (${skill.maxLevel})!")
            return
        }
        if (skill.isLocked && player.sucManh < skill.requiredSucManh) {
            showBanner("Cần ${skill.requiredSucManh} Sức Mạnh để lĩnh ngộ ${skill.name}!")
            return
        }
        val cost = if (skill.isLocked) skill.learnCostKhiVan else skill.learnCostKhiVan + skill.level * 100L
        if (player.khiVan < cost) {
            showBanner("Không đủ Khí Vận! Cần $cost Khí Vận để ${if (skill.isLocked) "học" else "nâng cấp"} ${skill.name}.")
            return
        }

        soundEngine.play(SoundEffect.UPGRADE)
        val nextLevel = if (skill.isLocked) 1 else skill.level + 1
        val nextDmg = if (skill.isShieldBuff) 0 else skill.damagePercent + if (skill.isLocked) 0 else 15
        val updatedSkill = skill.copy(
            isLocked = false,
            level = nextLevel,
            damagePercent = nextDmg,
            masteryPercent = 0,
            unlockHint = if (skill.isShieldBuff) {
                "Cấp $nextLevel · +20 Giáp & hồi ${80 + nextLevel * 25} Máu · Hồi ${skill.cooldownSeconds}s"
            } else {
                "Cấp $nextLevel · $nextDmg% Sức Đánh · Hồi ${skill.cooldownSeconds}s"
            },
        )
        val updatedSkills = state.lockedSkills.toMutableList().apply { set(idx, updatedSkill) }
        val updatedPlayer = player.copy(khiVan = player.khiVan - cost)

        _worldState.value = _worldState.value.copy(player = updatedPlayer)
        _uiState.update {
            it.copy(
                player = updatedPlayer,
                lockedSkills = updatedSkills,
            )
        }
        showBanner(
            if (skill.isLocked) "Đã lĩnh ngộ tuyệt học ${skill.name}!"
            else "Đã nâng ${skill.name} lên Cấp $nextLevel!",
        )
        markDirtyAndSave(immediate = true)
    }

    fun toggleQuestMinimized() {
        soundEngine.play(SoundEffect.UI_CLICK)
        _uiState.update { state ->
            state.copy(quest = state.quest.copy(isMinimized = !state.quest.isMinimized))
        }
        markDirtyAndSave(immediate = false)
    }

    fun openProfile(initialTab: Int = 0) {
        soundEngine.play(SoundEffect.UI_CLICK)
        moveLeftHeld = false
        moveRightHeld = false
        flyHeld = false
        val p = _worldState.value.player
        _uiState.update {
            it.copy(
                showProfileModal = true,
                profileInitialTab = initialTab.coerceIn(0, 3),
                player = p,
            )
        }
    }

    fun closeProfile() {
        soundEngine.play(SoundEffect.UI_CLICK)
        _uiState.update { it.copy(showProfileModal = false) }
    }

    fun upgradeStat(statType: StatUpgradeType, times: Int = 1) {
        val count = times.coerceAtLeast(1)
        val p = _worldState.value.player
        val totalCost = statType.costPerStep * count
        if (p.khiVan < totalCost) {
            showBanner("Không đủ Điểm Khí Vận! Cần $totalCost Khí Vận để nâng ${statType.label}.")
            return
        }

        if (statType == StatUpgradeType.CRIT && p.baseCritPercent >= 100) {
            showBanner("Chí Mạng cơ bản đã đạt tối đa 100%!")
            return
        }

        val updatedPlayer = when (statType) {
            StatUpgradeType.HP -> {
                val gain = statType.stepAmount * count
                p.copy(
                    khiVan = p.khiVan - totalCost,
                    baseMaxHp = p.baseMaxHp + gain,
                    currentHp = (p.currentHp + gain).coerceAtMost(p.maxHp + gain),
                    hpUpgrades = p.hpUpgrades + count,
                )
            }
            StatUpgradeType.KI -> {
                val gain = statType.stepAmount * count
                p.copy(
                    khiVan = p.khiVan - totalCost,
                    baseMaxKi = p.baseMaxKi + gain,
                    currentKi = (p.currentKi + gain).coerceAtMost(p.maxKi + gain),
                    kiUpgrades = p.kiUpgrades + count,
                )
            }
            StatUpgradeType.ATK -> {
                p.copy(
                    khiVan = p.khiVan - totalCost,
                    baseAtk = p.baseAtk + statType.stepAmount * count,
                    atkUpgrades = p.atkUpgrades + count,
                )
            }
            StatUpgradeType.DEF -> {
                p.copy(
                    khiVan = p.khiVan - totalCost,
                    baseDef = p.baseDef + statType.stepAmount * count,
                    defUpgrades = p.defUpgrades + count,
                )
            }
            StatUpgradeType.CRIT -> {
                val actualSteps = count.coerceAtMost(100 - p.baseCritPercent)
                val actualCost = statType.costPerStep * actualSteps
                p.copy(
                    khiVan = p.khiVan - actualCost,
                    baseCritPercent = (p.baseCritPercent + actualSteps).coerceAtMost(100),
                    critUpgrades = p.critUpgrades + actualSteps,
                )
            }
        }

        soundEngine.play(SoundEffect.UPGRADE)
        _worldState.value = _worldState.value.copy(player = updatedPlayer)
        _uiState.update { it.copy(player = updatedPlayer) }
        showBanner("Đã nâng ${statType.label} (+${statType.stepAmount * count})!")
        markDirtyAndSave(immediate = true)
    }

    fun onLockedSkillClicked(skill: SkillSlotInfo) {
        soundEngine.play(SoundEffect.UI_CLICK)
        showBanner("Ô kỹ năng \"${skill.name}\" chưa mở · ${skill.unlockHint}")
    }

    fun switchMap(targetMap: GameMapId) {
        soundEngine.play(SoundEffect.JUMP)
        moveLeftHeld = false
        moveRightHeld = false
        flyHeld = false
        val currentMap = _worldState.value.currentMap
        val spawnX = when (targetMap) {
            GameMapId.TIEN_GIA -> if (currentMap == GameMapId.NUI_PHONG_CHAU) PORTAL_RIGHT_TIEN_GIA_X - 130f else 380f
            GameMapId.NUI_PHONG_CHAU -> if (currentMap == GameMapId.QUY_VUC) PORTAL_RIGHT_PHONG_CHAU_X - 130f else PORTAL_LEFT_PHONG_CHAU_X + 130f
            GameMapId.QUY_VUC -> PORTAL_LEFT_QUY_VUC_X + 140f
        }
        val movedPlayer = _worldState.value.player.copy(
            x = spawnX,
            y = 0f,
            vx = 0f,
            vy = 0f,
            actionState = PlayerActionState.IDLE,
        )
        simProjectiles.clear()
        simEnemyProjectiles.clear()
        simSlashes.clear()
        simParticles.clear()
        simCameraX = (spawnX - viewportWidthPx * 0.42f).coerceIn(0f, (targetMap.worldWidth - viewportWidthPx).coerceAtLeast(0f))

        _worldState.value = _worldState.value.copy(
            currentMap = targetMap,
            player = movedPlayer,
            cameraX = simCameraX,
            projectiles = emptyList(),
            enemyProjectiles = emptyList(),
            slashEffects = emptyList(),
            particles = emptyList(),
        )
        _uiState.update { state ->
            state.copy(
                currentMap = targetMap,
                player = movedPlayer,
                projectiles = emptyList(),
                enemyProjectiles = emptyList(),
                slashEffects = emptyList(),
                npcDialog = null,
            )
        }
        showBanner("Đã dịch chuyển đến ${targetMap.mapName}")
        markDirtyAndSave(immediate = true)
    }

    fun interactNearest() {
        val state = _uiState.value
        if (state.nearPortal && state.portalDestination != null) {
            switchMap(state.portalDestination)
            return
        }
        if (state.nearNpc && state.currentMap == GameMapId.TIEN_GIA) {
            openNpcDialog()
            return
        }
        if (state.nearShrine && state.currentMap == GameMapId.TIEN_GIA) {
            healAtShrine()
        }
    }

    fun healAtShrine() {
        val p = _worldState.value.player
        val healedPlayer = p.copy(
            currentHp = p.maxHp,
            currentKi = p.maxKi,
            actionState = PlayerActionState.MEDITATE,
            attackAnimTimerMs = 450L,
        )
        simFloatingTexts += FloatingText(
            id = nextEffectId++,
            x = p.x,
            y = p.y + 115f,
            text = "Hồi phục toàn phần!",
            type = FloatingTextType.HEAL,
        )
        spawnQiBurst(p.x, p.y + 40f, count = 12, colorArgb = 0xFF34D399)
        _worldState.value = _worldState.value.copy(
            player = healedPlayer,
            particles = simParticles.toList(),
            floatingTexts = simFloatingTexts.toList(),
        )
        _uiState.update { it.copy(player = healedPlayer) }
        showBanner("Tiên Tuyền linh khí đã hồi đầy Máu và Linh Khí!")
    }

    fun openNpcDialog() {
        moveLeftHeld = false
        moveRightHeld = false
        flyHeld = false
        _uiState.update { state ->
            val quest = state.quest
            val dialog = when (quest.stage) {
                QuestStage.NOT_ACCEPTED_1 -> NpcDialogData(
                    npcName = "Thanh Vân Trưởng Lão",
                    npcTitle = "Sư Phụ Tiên Gia",
                    message = "Đồ nhi mới nhập môn! Ngoài bìa rừng phía Đông có bầy Lợn Rừng (25 máu) đang quấy phá linh điền. Hãy đi tiêu diệt 3 con rồi quay lại báo cho ta.",
                    primaryActionLabel = "Nhận Nhiệm Vụ (3 Lợn Rừng)",
                )
                QuestStage.KILL_BOARS_1 -> NpcDialogData(
                    npcName = "Thanh Vân Trưởng Lão",
                    npcTitle = "Sư Phụ Tiên Gia",
                    message = "Con đã hạ được ${quest.boarsKilled}/${quest.boarsRequired} con Lợn Rừng rồi. Hãy đi sang phía phải của Tiên Gia để tiêu diệt nốt nhé!",
                    primaryActionLabel = "Đã Hiểu",
                )
                QuestStage.TURN_IN_1 -> NpcDialogData(
                    npcName = "Thanh Vân Trưởng Lão",
                    npcTitle = "Sư Phụ Tiên Gia",
                    message = "Khá lắm! Hãy nhận Thanh Ngọc Bội (+15% SM/KV) và tiến vào Cổng Dịch Chuyển sang Núi Phong Châu tiêu diệt 5 con Quỷ Cẩu (200 máu)!",
                    primaryActionLabel = "Nhận Thưởng & Nhận Nhiệm Vụ 2",
                )
                QuestStage.KILL_HOUNDS_2 -> NpcDialogData(
                    npcName = "Thanh Vân Trưởng Lão",
                    npcTitle = "Sư Phụ Tiên Gia",
                    message = "Quỷ Cẩu tại Núi Phong Châu có 200 máu và khá hung dữ (${quest.houndsKilled}/${quest.houndsRequired}). Đừng quên dùng Điểm Khí Vận nâng chỉ số!",
                    primaryActionLabel = "Tiếp Tục Lên Đường",
                )
                QuestStage.TURN_IN_2 -> NpcDialogData(
                    npcName = "Thanh Vân Trưởng Lão",
                    npcTitle = "Sư Phụ Tiên Gia",
                    message = "Xuất sắc! Nhưng hiểm họa lớn hơn đang trỗi dậy tại Quỷ Vực phía Đông Núi Phong Châu: Boss Ma Tôn (1000 Máu, 50 Sức Đánh, 100% Chí Mạng). Hãy nhận Đạp Vân Hài và đi chinh phục Quỷ Vực!",
                    primaryActionLabel = "Nhận Thưởng & Khiêu Chiến Ma Tôn",
                )
                QuestStage.KILL_BOSS_3 -> NpcDialogData(
                    npcName = "Thanh Vân Trưởng Lão",
                    npcTitle = "Sư Phụ Tiên Gia",
                    message = "Boss Ma Tôn tại Quỷ Vực có cả chiêu Chém Cận Chiến và Chưởng Pháp tầm xa với 100% chí mạng! Hãy nhảy hoặc bay để né chưởng lực và tiêu diệt hắn.",
                    primaryActionLabel = "Đi Quỷ Vực Ngay",
                )
                QuestStage.TURN_IN_3 -> NpcDialogData(
                    npcName = "Thanh Vân Trưởng Lão",
                    npcTitle = "Sư Phụ Tiên Gia",
                    message = "Không hổ danh đệ tử chân truyền! Con đã đánh bại Boss Ma Tôn, chấn hưng Tiên Môn. Ta ban thưởng 2.000 Điểm Khí Vận để con tiếp tục đột phá!",
                    primaryActionLabel = "Nhận Đại Thưởng",
                )
                QuestStage.COMPLETED_ALL -> NpcDialogData(
                    npcName = "Thanh Vân Trưởng Lão",
                    npcTitle = "Sư Phụ Tiên Gia",
                    message = "Tu tiên không ngừng nghỉ! Con đạt cảnh giới ${state.player.realmName}. Hãy tích lũy 1.500.000 Sức Mạnh để khai mở Hào Quang Vô Thượng!",
                    primaryActionLabel = "Đa Tạ Sư Phụ",
                )
            }
            state.copy(npcDialog = dialog)
        }
    }

    fun confirmNpcDialogAction() {
        _uiState.update { state ->
            val quest = state.quest
            var player = _worldState.value.player.copy(
                currentHp = _worldState.value.player.maxHp,
                currentKi = _worldState.value.player.maxKi,
            )
            var nextQuest = quest
            var banner: String? = null

            when (quest.stage) {
                QuestStage.NOT_ACCEPTED_1 -> {
                    nextQuest = quest.copy(stage = QuestStage.KILL_BOARS_1, boarsKilled = 0)
                    banner = "Đã nhận nhiệm vụ: Đánh 3 con Lợn Rừng (25 máu) ở phía phải!"
                }
                QuestStage.TURN_IN_1 -> {
                    val rewardRing = GameItem(
                        id = "reward_jade_pendant",
                        name = "Thanh Ngọc Bội",
                        description = "Tăng 5 ATK, +2% Chí Mạng và +15% Sức Mạnh & Khí Vận.",
                        slot = EquipSlot.NGOC_BOI,
                        bonusHp = 50,
                        bonusKi = 50,
                        bonusAtk = 5,
                        bonusCrit = 2,
                        bonusSmKvPercent = 15,
                    )
                    player = grantExpAndItem(player, expGain = 80, linhThachGain = 50, newItem = rewardRing)
                    nextQuest = quest.copy(stage = QuestStage.KILL_HOUNDS_2, houndsKilled = 0)
                    banner = "Nhận Thanh Ngọc Bội (+15% SM/KV)! Nhiệm vụ mới: Đánh 5 Quỷ Cẩu!"
                }
                QuestStage.TURN_IN_2 -> {
                    val rewardBoots = GameItem(
                        id = "reward_cloud_boots",
                        name = "Đạp Vân Hài",
                        description = "Tăng 80 Máu, 6 Giáp, 3% Chí Mạng và +20% Sức Mạnh & Khí Vận.",
                        slot = EquipSlot.GIAY,
                        bonusHp = 80,
                        bonusDef = 6,
                        bonusCrit = 3,
                        bonusSmKvPercent = 20,
                    )
                    player = grantExpAndItem(player, expGain = 180, linhThachGain = 150, newItem = rewardBoots)
                    nextQuest = quest.copy(stage = QuestStage.KILL_BOSS_3, bossKilled = 0)
                    banner = "Nhận Đạp Vân Hài (+20% SM/KV)! Tiến vào Quỷ Vực hạ Boss Ma Tôn!"
                }
                QuestStage.TURN_IN_3 -> {
                    player = grantExpAndItem(player, expGain = 400, linhThachGain = 500, newItem = null)
                        .let { it.copy(khiVan = it.khiVan + 2000L) }
                    nextQuest = quest.copy(stage = QuestStage.COMPLETED_ALL)
                    banner = "Hoàn thành Quỷ Vực! Nhận +2.000 Điểm Khí Vận!"
                }
                else -> Unit
            }

            if (banner != null) {
                bannerClearAtMs = System.currentTimeMillis() + 4500L
            }

            _worldState.value = _worldState.value.copy(
                player = player,
                questActionable = nextQuest.isActionableTurnIn,
            )

            state.copy(
                player = player,
                quest = nextQuest,
                npcDialog = null,
                bannerMessage = banner ?: state.bannerMessage,
            )
        }
        markDirtyAndSave(immediate = true)
    }

    fun dismissNpcDialog() {
        _uiState.update { it.copy(npcDialog = null) }
    }

    fun equipItem(item: GameItem) {
        val slot = item.slot ?: return
        val p = _worldState.value.player
        val previousEquipped = p.equippedItems[slot]
        val newBag = p.bagItems.toMutableList()
        val idx = newBag.indexOfFirst { it.id == item.id }
        if (idx >= 0) {
            if (newBag[idx].quantity > 1) {
                newBag[idx] = newBag[idx].copy(quantity = newBag[idx].quantity - 1)
            } else {
                newBag.removeAt(idx)
            }
        }
        if (previousEquipped != null) {
            newBag.add(previousEquipped.copy(quantity = 1))
        }
        val newEquipped = p.equippedItems.toMutableMap().apply { put(slot, item.copy(quantity = 1)) }
        val updatedPlayer = p.copy(
            equippedItems = newEquipped,
            bagItems = newBag,
        ).let { up ->
            up.copy(
                currentHp = up.currentHp.coerceAtMost(up.maxHp),
                currentKi = up.currentKi.coerceAtMost(up.maxKi),
            )
        }
        soundEngine.play(SoundEffect.EQUIP)
        _worldState.value = _worldState.value.copy(player = updatedPlayer)
        _uiState.update { it.copy(player = updatedPlayer) }
        showBanner("Đã trang bị ${item.name}")
        markDirtyAndSave(immediate = true)
    }

    fun unequipSlot(slot: EquipSlot) {
        val p = _worldState.value.player
        val existing = p.equippedItems[slot] ?: return
        val newEquipped = p.equippedItems.toMutableMap().apply { remove(slot) }
        val newBag = p.bagItems.toMutableList().apply { add(existing.copy(quantity = 1)) }
        val updatedPlayer = p.copy(
            equippedItems = newEquipped,
            bagItems = newBag,
        ).let { up ->
            up.copy(
                currentHp = up.currentHp.coerceAtMost(up.maxHp),
                currentKi = up.currentKi.coerceAtMost(up.maxKi),
            )
        }
        soundEngine.play(SoundEffect.EQUIP)
        _worldState.value = _worldState.value.copy(player = updatedPlayer)
        _uiState.update { it.copy(player = updatedPlayer) }
        showBanner("Đã tháo ${existing.name} vào Hành Trang")
        markDirtyAndSave(immediate = true)
    }

    fun discardBagItem(item: GameItem) {
        val p = _worldState.value.player
        val newBag = p.bagItems.toMutableList()
        val idx = newBag.indexOfFirst { it.id == item.id }
        if (idx < 0) return
        if (newBag[idx].quantity > 1) {
            newBag[idx] = newBag[idx].copy(quantity = newBag[idx].quantity - 1)
        } else {
            newBag.removeAt(idx)
        }
        val updatedPlayer = p.copy(bagItems = newBag)
        soundEngine.play(SoundEffect.UI_CLICK)
        _worldState.value = _worldState.value.copy(player = updatedPlayer)
        _uiState.update { it.copy(player = updatedPlayer) }
        showBanner("Đã bỏ ${item.name} khỏi Hành Trang")
        markDirtyAndSave(immediate = true)
    }

    fun useConsumable(item: GameItem) {
        if (!item.isConsumable) return
        val p = _worldState.value.player
        val newBag = p.bagItems.toMutableList()
        val idx = newBag.indexOfFirst { it.id == item.id }
        if (idx < 0) return
        if (newBag[idx].quantity > 1) {
            newBag[idx] = newBag[idx].copy(quantity = newBag[idx].quantity - 1)
        } else {
            newBag.removeAt(idx)
        }
        val newHp = (p.currentHp + item.healHp).coerceAtMost(p.maxHp)
        val newKi = (p.currentKi + item.healKi).coerceAtMost(p.maxKi)
        val updatedPlayer = p.copy(currentHp = newHp, currentKi = newKi, bagItems = newBag)

        soundEngine.play(SoundEffect.REWARD)
        simFloatingTexts += FloatingText(
            id = nextEffectId++,
            x = p.x,
            y = p.y + 100f,
            text = "+${item.healHp} Máu",
            type = FloatingTextType.HEAL,
        )
        _worldState.value = _worldState.value.copy(
            player = updatedPlayer,
            floatingTexts = simFloatingTexts.toList(),
        )
        _uiState.update { it.copy(player = updatedPlayer) }
        markDirtyAndSave(immediate = true)
    }

    fun useQuickPotion() {
        val potion = _worldState.value.player.bagItems.firstOrNull { it.isConsumable }
        if (potion != null) {
            useConsumable(potion)
        } else {
            showBanner("Hết Hồi Huyết Đan! Có thể hồi phục tại Tiên Tuyền ở Tiên Gia.")
        }
    }

    private fun showBanner(message: String) {
        bannerClearAtMs = System.currentTimeMillis() + 3600L
        _uiState.update { it.copy(bannerMessage = message) }
    }

    fun stepFrame(dtSecRaw: Float) {
        val dtSec = dtSecRaw.coerceIn(0.001f, 0.045f)
        val dtMs = (dtSec * 1000f).toLong().coerceAtLeast(1L)
        stepSimulation(dtSec, dtMs)
    }

    internal fun advanceTickForTest(ticks: Int = 1) {
        repeat(ticks) {
            if (_uiState.value.hasSelectedClass) {
                stepSimulation(TICK_MS / 1000f, TICK_MS)
            }
        }
    }

    internal fun grantSucManhAndKhiVanForTest(sucManh: Long, khiVan: Long) {
        val p = _worldState.value.player.copy(
            sucManh = sucManh,
            khiVan = khiVan,
        )
        _worldState.value = _worldState.value.copy(player = p)
        _uiState.update { it.copy(player = p) }
    }

    private fun stepSimulation(dtSec: Float, dtMs: Long) {
        val hud = _uiState.value
        if (!hud.hasSelectedClass) return
        val now = System.currentTimeMillis()

        if (hud.showProfileModal || hud.npcDialog != null) {
            if (hud.bannerMessage != null && now > bannerClearAtMs) {
                _uiState.update { it.copy(bannerMessage = null) }
            }
            return
        }

        val world = _worldState.value
        var player = world.player
        var quest = hud.quest
        var currentMap = world.currentMap
        simAnimTimeSec += dtSec

        // 1. Grounded walking vs explicit jump/fly physics
        val moveInput = when {
            moveLeftHeld && !moveRightHeld -> -1f
            moveRightHeld && !moveLeftHeld -> 1f
            else -> 0f
        }
        val isAirborne = player.y > 2f || flyHeld
        val targetVx = moveInput * (if (isAirborne) FLY_MOVE_SPEED else GROUND_MOVE_SPEED)
        val accelFactor = 1f - exp(-14f * dtSec)
        val newVx = player.vx + (targetVx - player.vx) * accelFactor
        val cleanedVx = if (abs(newVx) < 4f && moveInput == 0f) 0f else newVx

        val maxWorldX = currentMap.worldWidth - 70f
        val newX = (player.x + cleanedVx * dtSec).coerceIn(70f, maxWorldX)
        val newFacing = when {
            moveInput > 0f -> true
            moveInput < 0f -> false
            else -> player.facingRight
        }

        var newVy = player.vy
        var curKi = player.currentKi
        var curHp = player.currentHp

        if (flyHeld && player.y > 1f) {
            val targetFlyVy = if (player.y < MAX_FLY_HEIGHT) FLY_ASCEND_SPEED else 0f
            newVy += (targetFlyVy - newVy) * (1f - exp(-10f * dtSec))
            flyParticleAccumulatorSec += dtSec
            if (flyParticleAccumulatorSec >= 0.055f) {
                flyParticleAccumulatorSec = 0f
                val qiColor = if (player.cultivatorClass == CultivatorClass.KIEM_TU) 0xFF38BDF8 else 0xFFD8B4FE
                simParticles += ParticleEffect(
                    id = nextEffectId++,
                    x = newX - (if (newFacing) 14f else -14f),
                    y = player.y + 8f,
                    vx = -cleanedVx * 0.25f + Random.nextFloat() * 40f - 20f,
                    vy = -60f - Random.nextFloat() * 40f,
                    radius = 5.5f,
                    colorArgb = qiColor,
                    maxAgeMs = 320L,
                )
            }
        } else {
            newVy -= GRAVITY * dtSec
        }

        var newY = (player.y + newVy * dtSec).coerceAtMost(MAX_FLY_HEIGHT + 24f)
        if (newY <= 0f) {
            newY = 0f
            newVy = 0f
        }

        val nextAttackAnimTimer = (player.attackAnimTimerMs - dtMs).coerceAtLeast(0L)
        val nextAttackCooldown = (player.attackCooldownMs - dtMs).coerceAtLeast(0L)
        val nextHitFlash = (player.hitFlashMs - dtMs).coerceAtLeast(0L)
        val nextShieldBuff = (player.shieldBuffMs - dtMs).coerceAtLeast(0L)

        var skillSecChanged = false
        for (i in simSkillCooldownsMs.indices) {
            val prevSec = ceil(simSkillCooldownsMs[i] / 1000.0).toInt()
            simSkillCooldownsMs[i] = (simSkillCooldownsMs[i] - dtMs).coerceAtLeast(0L)
            val newSec = ceil(simSkillCooldownsMs[i] / 1000.0).toInt()
            if (prevSec != newSec) skillSecChanged = true
        }
        simSkill1CooldownMs = simSkillCooldownsMs[0]

        // Smooth grounded 5-frame walk cycle when feet are on the ground
        var walkFrame = player.walkFrameIndex
        if (abs(cleanedVx) > 25f && newY <= 2f) {
            walkAnimAccumulatorSec += dtSec * (abs(cleanedVx) / GROUND_MOVE_SPEED).coerceIn(0.65f, 1.4f)
            if (walkAnimAccumulatorSec >= 0.085f) {
                walkAnimAccumulatorSec = 0f
                walkFrame = (walkFrame + 1) % 5
            }
        } else {
            walkAnimAccumulatorSec = 0f
            walkFrame = 0
        }

        val nextActionState = when {
            nextAttackAnimTimer > 0L -> player.actionState
            newY > 4f && (flyHeld || abs(cleanedVx) > 85f) -> PlayerActionState.FLYING
            newY > 2f -> PlayerActionState.JUMPING
            abs(cleanedVx) > 25f -> PlayerActionState.WALKING
            else -> PlayerActionState.IDLE
        }

        val maxCam = (currentMap.worldWidth - viewportWidthPx).coerceAtLeast(0f)
        val targetCam = (newX - viewportWidthPx * 0.42f).coerceIn(0f, maxCam)
        simCameraX += (targetCam - simCameraX) * (1f - exp(-9f * dtSec))

        var hudStatsChanged = skillSecChanged
        regenAccumulatorMs += dtMs
        if (regenAccumulatorMs >= 450L) {
            regenAccumulatorMs = 0L
            val nearShrineNow = currentMap == GameMapId.TIEN_GIA && abs(newX - SHRINE_X) < 130f
            val hpGain = if (nearShrineNow) 25 else 2
            val kiGain = if (nearShrineNow) 35 else 6
            val nextHp = (curHp + hpGain).coerceAtMost(player.maxHp)
            val nextKi = (curKi + kiGain).coerceAtMost(player.maxKi)
            if (nextHp != curHp || nextKi != curKi) {
                curHp = nextHp
                curKi = nextKi
                hudStatsChanged = true
            }
        }

        player = player.copy(
            x = newX,
            y = newY,
            vx = cleanedVx,
            vy = newVy,
            facingRight = newFacing,
            actionState = nextActionState,
            walkFrameIndex = walkFrame,
            attackAnimTimerMs = nextAttackAnimTimer,
            attackCooldownMs = nextAttackCooldown,
            hitFlashMs = nextHitFlash,
            shieldBuffMs = nextShieldBuff,
            currentHp = curHp,
            currentKi = curKi,
        )

        // 2. Step Floating Texts, Slashes, Skill Bursts, Particles
        val ftIterator = simFloatingTexts.listIterator()
        while (ftIterator.hasNext()) {
            val ft = ftIterator.next()
            val aged = ft.ageMs + dtMs
            if (aged >= ft.maxAgeMs) ftIterator.remove()
            else ftIterator.set(ft.copy(ageMs = aged))
        }

        val slashIterator = simSlashes.listIterator()
        while (slashIterator.hasNext()) {
            val sl = slashIterator.next()
            val aged = sl.ageMs + dtMs
            if (aged >= sl.maxAgeMs) slashIterator.remove()
            else slashIterator.set(sl.copy(ageMs = aged))
        }

        val burstIterator = simSkillBursts.listIterator()
        while (burstIterator.hasNext()) {
            val sb = burstIterator.next()
            val aged = sb.ageMs + dtMs
            if (aged >= sb.maxAgeMs) burstIterator.remove()
            else burstIterator.set(sb.copy(ageMs = aged))
        }

        val partIterator = simParticles.listIterator()
        while (partIterator.hasNext()) {
            val pt = partIterator.next()
            val aged = pt.ageMs + dtMs
            if (aged >= pt.maxAgeMs) {
                partIterator.remove()
            } else {
                partIterator.set(
                    pt.copy(
                        x = pt.x + pt.vx * dtSec,
                        y = (pt.y + pt.vy * dtSec).coerceAtLeast(0f),
                        ageMs = aged,
                    ),
                )
            }
        }

        // 3a. Step Player Projectiles & Collision
        val projIterator = simProjectiles.listIterator()
        while (projIterator.hasNext()) {
            val proj = projIterator.next()
            val movedProj = proj.copy(
                x = proj.x + proj.vx * dtSec,
                lifeMs = proj.lifeMs - dtMs,
            )
            if (movedProj.lifeMs <= 0L || movedProj.x < 0f || movedProj.x > currentMap.worldWidth) {
                projIterator.remove()
                continue
            }
            val dir = if (movedProj.vx >= 0f) 1f else -1f
            val hitRes = applyPlayerHitInRadius(
                monsters = simMonsters,
                currentMap = currentMap,
                hitCenterX = movedProj.x,
                hitRadius = if (movedProj.isSkill1GreenWave) 92f else 68f,
                damage = movedProj.damage,
                isCrit = movedProj.isCrit,
                player = player,
                quest = quest,
                dir = dir,
                maxTargets = if (movedProj.isSkill1GreenWave) 3 else 1,
            )
            simMonsters = hitRes.monsters
            if (hitRes.didHitAny) {
                player = hitRes.player
                quest = hitRes.quest
                hudStatsChanged = true
                if (movedProj.isSkill1GreenWave) {
                    simSkillBursts += SkillBurstEffect(
                        id = nextEffectId++,
                        x = movedProj.x,
                        y = movedProj.y,
                        maxAgeMs = 360L,
                    )
                    spawnQiBurst(movedProj.x, movedProj.y, count = 16, colorArgb = 0xFF4ADE80)
                } else {
                    spawnQiBurst(
                        movedProj.x,
                        movedProj.y,
                        count = 10,
                        colorArgb = if (movedProj.isSwordWave) 0xFF38BDF8 else 0xFFA855F7,
                    )
                }
                projIterator.remove()
            } else {
                projIterator.set(movedProj)
            }
        }

        // 3b. Step Boss Ma Tôn Enemy Projectiles (Skill Chưởng - 100% Chí Mạng)
        val enemyProjIterator = simEnemyProjectiles.listIterator()
        while (enemyProjIterator.hasNext()) {
            val ep = enemyProjIterator.next()
            val movedEp = ep.copy(
                x = ep.x + ep.vx * dtSec,
                lifeMs = ep.lifeMs - dtMs,
            )
            if (movedEp.lifeMs <= 0L || movedEp.x < 0f || movedEp.x > currentMap.worldWidth) {
                enemyProjIterator.remove()
                continue
            }
            if (abs(movedEp.x - player.x) <= 44f && abs(movedEp.y - (player.y + 52f)) <= 54f) {
                val dmgTaken = (movedEp.damage - player.totalDef).coerceAtLeast(1)
                val remainingHp = (player.currentHp - dmgTaken).coerceAtLeast(0)
                player = player.copy(currentHp = remainingHp, hitFlashMs = 220L)
                hudStatsChanged = true
                simFloatingTexts += FloatingText(
                    id = nextEffectId++,
                    x = player.x,
                    y = player.y + 114f,
                    text = "CHÍ MẠNG -$dmgTaken!",
                    type = FloatingTextType.PLAYER_DMG,
                )
                spawnQiBurst(movedEp.x, movedEp.y, count = 12, colorArgb = 0xFFC026D3)
                enemyProjIterator.remove()
            } else {
                enemyProjIterator.set(movedEp)
            }
        }

        // 4. Step Monster & Boss Ma Tôn AI
        simMonsters = simMonsters.map { m ->
            val phase = m.animPhase + dtSec * 4.5f
            if (m.mapId != currentMap) {
                if (m.isDead) {
                    val rem = (m.respawnTimerMs - dtMs).coerceAtLeast(0L)
                    if (rem == 0L) m.copy(isDead = false, hp = m.maxHp, x = m.homeX, respawnTimerMs = 0L, knockbackVx = 0f, animPhase = phase)
                    else m.copy(respawnTimerMs = rem, animPhase = phase)
                } else m
            } else if (m.isDead) {
                val rem = (m.respawnTimerMs - dtMs).coerceAtLeast(0L)
                if (rem == 0L) {
                    m.copy(
                        isDead = false,
                        hp = m.maxHp,
                        x = m.homeX,
                        respawnTimerMs = 0L,
                        hitFlashMs = 0L,
                        knockbackVx = 0f,
                        actionState = MonsterActionState.IDLE,
                        attackAnimTimerMs = 0L,
                        animPhase = phase,
                    )
                } else {
                    m.copy(respawnTimerMs = rem, animPhase = phase)
                }
            } else if (m.type == MonsterType.MA_TON) {
                // Boss Ma Tôn AI: Melee Slash + Ranged Chưởng Pháp, 100% Chí Mạng, 50 Sức Đánh
                val kbDecay = exp(-14f * dtSec)
                val nextKb = if (abs(m.knockbackVx) > 5f) m.knockbackVx * kbDecay else 0f
                val kbMovedX = (m.x + nextKb * dtSec).coerceIn(220f, currentMap.worldWidth - 140f)

                val distToPlayer = player.x - kbMovedX
                val absDist = abs(distToPlayer)
                val dir = if (distToPlayer >= 0f) 1f else -1f
                val flash = (m.hitFlashMs - dtMs).coerceAtLeast(0L)
                val cd = (m.attackCooldownMs - dtMs).coerceAtLeast(0L)
                val skillCd = (m.skillCooldownMs - dtMs).coerceAtLeast(0L)
                val animTimer = (m.attackAnimTimerMs - dtMs).coerceAtLeast(0L)

                val critRoll = Random.nextInt(100) < m.type.critPercent
                val bossRawDamage = if (critRoll) m.type.atk * 2 else m.type.atk

                when {
                    absDist <= 118f && player.y < 95f && cd == 0L -> {
                        // Đánh Thường (Cận chiến)
                        val dmgTaken = (bossRawDamage - player.totalDef).coerceAtLeast(1)
                        val remainingHp = (player.currentHp - dmgTaken).coerceAtLeast(0)
                        player = player.copy(currentHp = remainingHp, hitFlashMs = 220L)
                        hudStatsChanged = true
                        simSlashes += SlashEffect(
                            id = nextEffectId++,
                            x = kbMovedX + dir * 68f,
                            y = 58f,
                            facingRight = dir > 0f,
                            isSword = true,
                            isBossDemon = true,
                            maxAgeMs = 300L,
                        )
                        simFloatingTexts += FloatingText(
                            id = nextEffectId++,
                            x = player.x,
                            y = player.y + 114f,
                            text = if (critRoll) "CHÍ MẠNG -$dmgTaken!" else "-$dmgTaken",
                            type = FloatingTextType.PLAYER_DMG,
                        )
                        spawnQiBurst(player.x, player.y + 52f, count = 10, colorArgb = 0xFFA855F7)
                        m.copy(
                            x = kbMovedX,
                            knockbackVx = nextKb,
                            facingRight = dir > 0f,
                            hitFlashMs = flash,
                            attackCooldownMs = 1350L,
                            skillCooldownMs = skillCd,
                            actionState = MonsterActionState.SLASH,
                            attackAnimTimerMs = 360L,
                            animPhase = phase,
                        )
                    }
                    absDist in 125f..660f && skillCd == 0L -> {
                        // Skill Chưởng (Tầm xa)
                        simEnemyProjectiles += EnemyProjectile(
                            id = nextEffectId++,
                            x = kbMovedX + dir * 64f,
                            y = 62f,
                            vx = dir * 560f,
                            damage = bossRawDamage,
                            isCrit = critRoll,
                            lifeMs = 1400L,
                        )
                        spawnQiBurst(kbMovedX + dir * 64f, 62f, count = 10, colorArgb = 0xFFC084FC)
                        m.copy(
                            x = kbMovedX,
                            knockbackVx = nextKb,
                            facingRight = dir > 0f,
                            hitFlashMs = flash,
                            attackCooldownMs = cd.coerceAtLeast(950L),
                            skillCooldownMs = 2600L,
                            actionState = MonsterActionState.BLAST,
                            attackAnimTimerMs = 420L,
                            animPhase = phase,
                        )
                    }
                    animTimer > 0L -> {
                        m.copy(
                            x = kbMovedX,
                            knockbackVx = nextKb,
                            facingRight = dir > 0f,
                            hitFlashMs = flash,
                            attackCooldownMs = cd,
                            skillCooldownMs = skillCd,
                            attackAnimTimerMs = animTimer,
                            animPhase = phase,
                        )
                    }
                    absDist < 780f -> {
                        val chaseSpeed = 195f
                        val walkFrame = ((phase * 2.2f).toInt()) % 5
                        m.copy(
                            x = (kbMovedX + dir * chaseSpeed * dtSec).coerceIn(260f, currentMap.worldWidth - 140f),
                            knockbackVx = nextKb,
                            facingRight = dir > 0f,
                            hitFlashMs = flash,
                            attackCooldownMs = cd,
                            skillCooldownMs = skillCd,
                            actionState = MonsterActionState.WALK,
                            attackAnimTimerMs = 0L,
                            walkFrameIndex = walkFrame,
                            animPhase = phase,
                        )
                    }
                    else -> {
                        val patrolSpeed = 70f
                        var nextDir = m.patrolDir
                        var nextMx = kbMovedX + nextDir * patrolSpeed * dtSec
                        if (nextMx > m.homeX + 180f) {
                            nextMx = m.homeX + 180f
                            nextDir = -1f
                        } else if (nextMx < m.homeX - 180f) {
                            nextMx = m.homeX - 180f
                            nextDir = 1f
                        }
                        val walkFrame = ((phase * 1.6f).toInt()) % 5
                        m.copy(
                            x = nextMx,
                            knockbackVx = nextKb,
                            patrolDir = nextDir,
                            facingRight = nextDir > 0f,
                            hitFlashMs = flash,
                            attackCooldownMs = cd,
                            skillCooldownMs = skillCd,
                            actionState = MonsterActionState.WALK,
                            attackAnimTimerMs = 0L,
                            walkFrameIndex = walkFrame,
                            animPhase = phase,
                        )
                    }
                }
            } else {
                // Regular Monsters: Lợn Rừng & Quỷ Cẩu
                val kbDecay = exp(-12f * dtSec)
                val nextKb = if (abs(m.knockbackVx) > 5f) m.knockbackVx * kbDecay else 0f
                val kbMovedX = (m.x + nextKb * dtSec).coerceIn(100f, currentMap.worldWidth - 100f)

                val distToPlayer = player.x - kbMovedX
                val absDist = abs(distToPlayer)
                val flash = (m.hitFlashMs - dtMs).coerceAtLeast(0L)
                val cd = (m.attackCooldownMs - dtMs).coerceAtLeast(0L)
                val aggroRange = if (m.type == MonsterType.QUY_CAU) 320f else 220f
                val attackRange = 86f

                if (absDist <= attackRange && player.y < 85f) {
                    if (cd == 0L) {
                        val dmgTaken = (m.type.atk - player.totalDef).coerceAtLeast(1)
                        val remainingHp = (player.currentHp - dmgTaken).coerceAtLeast(0)
                        player = player.copy(currentHp = remainingHp, hitFlashMs = 180L)
                        hudStatsChanged = true
                        simFloatingTexts += FloatingText(
                            id = nextEffectId++,
                            x = player.x,
                            y = player.y + 108f,
                            text = "-$dmgTaken",
                            type = FloatingTextType.PLAYER_DMG,
                        )
                        m.copy(
                            x = kbMovedX,
                            knockbackVx = nextKb,
                            facingRight = distToPlayer > 0f,
                            hitFlashMs = flash,
                            attackCooldownMs = if (m.type == MonsterType.QUY_CAU) 1250L else 1500L,
                            animPhase = phase,
                        )
                    } else {
                        m.copy(x = kbMovedX, knockbackVx = nextKb, facingRight = distToPlayer > 0f, hitFlashMs = flash, attackCooldownMs = cd, animPhase = phase)
                    }
                } else if (absDist < aggroRange && abs(player.x - m.homeX) < 380f) {
                    val chaseSpeed = if (m.type == MonsterType.QUY_CAU) 170f else 115f
                    val dir = if (distToPlayer > 0f) 1f else -1f
                    m.copy(
                        x = (kbMovedX + dir * chaseSpeed * dtSec).coerceIn(120f, currentMap.worldWidth - 120f),
                        knockbackVx = nextKb,
                        facingRight = dir > 0f,
                        hitFlashMs = flash,
                        attackCooldownMs = cd,
                        animPhase = phase,
                    )
                } else {
                    val patrolSpeed = 58f
                    var nextDir = m.patrolDir
                    var nextMx = kbMovedX + nextDir * patrolSpeed * dtSec
                    if (nextMx > m.homeX + 120f) {
                        nextMx = m.homeX + 120f
                        nextDir = -1f
                    } else if (nextMx < m.homeX - 120f) {
                        nextMx = m.homeX - 120f
                        nextDir = 1f
                    }
                    m.copy(
                        x = nextMx,
                        knockbackVx = nextKb,
                        patrolDir = nextDir,
                        facingRight = nextDir > 0f,
                        hitFlashMs = flash,
                        attackCooldownMs = cd,
                        animPhase = phase,
                    )
                }
            }
        }

        // 5. Death recovery
        var bannerMsg = hud.bannerMessage
        var bannerExpired = false
        if (bannerMsg != null && now > bannerClearAtMs) {
            bannerMsg = null
            bannerExpired = true
        }
        if (player.currentHp <= 0) {
            currentMap = GameMapId.TIEN_GIA
            simEnemyProjectiles.clear()
            player = player.copy(
                currentHp = player.maxHp,
                currentKi = player.maxKi,
                x = 380f,
                y = 0f,
                vx = 0f,
                vy = 0f,
                actionState = PlayerActionState.IDLE,
            )
            bannerMsg = "Trọng thương! Được Tiên Đan hộ mệnh đưa về Tiên Gia hồi phục."
            bannerClearAtMs = now + 4500L
            hudStatsChanged = true
        }

        // 6. Push fast 60fps WorldRenderState every frame (Canvas only!)
        _worldState.value = WorldRenderState(
            currentMap = currentMap,
            player = player,
            cameraX = simCameraX,
            animTimeSec = simAnimTimeSec,
            questActionable = quest.isActionableTurnIn,
            monsters = simMonsters,
            projectiles = simProjectiles.toList(),
            enemyProjectiles = simEnemyProjectiles.toList(),
            slashEffects = simSlashes.toList(),
            skillBursts = simSkillBursts.toList(),
            particles = simParticles.toList(),
            floatingTexts = simFloatingTexts.toList(),
            shieldActive = player.shieldBuffMs > 0L,
        )

        // 7. Push slow HUD StateFlow ONLY when HUD elements actually change
        val nearNpc = currentMap == GameMapId.TIEN_GIA && abs(player.x - NPC_X) < 125f
        val nearShrine = currentMap == GameMapId.TIEN_GIA && abs(player.x - SHRINE_X) < 125f
        val portalDest = when (currentMap) {
            GameMapId.TIEN_GIA -> if (abs(player.x - PORTAL_RIGHT_TIEN_GIA_X) < 130f) GameMapId.NUI_PHONG_CHAU else null
            GameMapId.NUI_PHONG_CHAU -> when {
                abs(player.x - PORTAL_LEFT_PHONG_CHAU_X) < 130f -> GameMapId.TIEN_GIA
                abs(player.x - PORTAL_RIGHT_PHONG_CHAU_X) < 130f -> GameMapId.QUY_VUC
                else -> null
            }
            GameMapId.QUY_VUC -> if (abs(player.x - PORTAL_LEFT_QUY_VUC_X) < 130f) GameMapId.NUI_PHONG_CHAU else null
        }
        val nearPortal = portalDest != null

        hudSyncAccumulatorMs += dtMs
        val nearChanged = nearNpc != hud.nearNpc ||
            nearPortal != hud.nearPortal ||
            portalDest != hud.portalDestination ||
            nearShrine != hud.nearShrine
        if (hudStatsChanged || nearChanged || bannerExpired || quest != hud.quest || currentMap != hud.currentMap) {
            hudSyncAccumulatorMs = 0L
            hasUnsavedChanges = true
            _uiState.update {
                it.copy(
                    currentMap = currentMap,
                    player = player,
                    quest = quest,
                    monsters = simMonsters,
                    projectiles = simProjectiles.toList(),
                    enemyProjectiles = simEnemyProjectiles.toList(),
                    slashEffects = simSlashes.toList(),
                    floatingTexts = simFloatingTexts.toList(),
                    skill1CooldownMs = simSkill1CooldownMs,
                    skillCooldownsMs = simSkillCooldownsMs.toList(),
                    bannerMessage = bannerMsg,
                    nearNpc = nearNpc,
                    nearPortal = nearPortal,
                    portalDestination = portalDest,
                    nearShrine = nearShrine,
                )
            }
        }

        if (abs(cleanedVx) > 25f) {
            hasUnsavedChanges = true
        }
        periodicSaveAccumulatorMs += dtMs
        if (periodicSaveAccumulatorMs >= 8000L) {
            periodicSaveAccumulatorMs = 0L
            if (hasUnsavedChanges && saveRepository != null && !currentUserId.isNullOrBlank()) {
                launchSave(isInitialCreate = false)
            }
        }
    }

    private fun spawnQiBurst(x: Float, y: Float, count: Int, colorArgb: Long) {
        repeat(count) {
            val angle = Random.nextFloat() * 6.283f
            val speed = 60f + Random.nextFloat() * 140f
            simParticles += ParticleEffect(
                id = nextEffectId++,
                x = x,
                y = y,
                vx = kotlin.math.cos(angle) * speed,
                vy = kotlin.math.sin(angle) * speed,
                radius = 3.5f + Random.nextFloat() * 3.5f,
                colorArgb = colorArgb,
                maxAgeMs = 260L + Random.nextLong(160L),
            )
        }
    }

    private data class HitBatchResult(
        val monsters: List<MonsterEntity>,
        val player: PlayerState,
        val quest: QuestState,
        val didHitAny: Boolean,
    )

    private fun applyPlayerHitInRadius(
        monsters: List<MonsterEntity>,
        currentMap: GameMapId,
        hitCenterX: Float,
        hitRadius: Float,
        damage: Int,
        isCrit: Boolean,
        player: PlayerState,
        quest: QuestState,
        dir: Float,
        maxTargets: Int = 3,
    ): HitBatchResult {
        var updatedPlayer = player
        var updatedQuest = quest
        var hitsCount = 0

        val updatedMonsters = monsters.map { m ->
            if (hitsCount >= maxTargets || m.mapId != currentMap || m.isDead) {
                m
            } else if (abs(m.x - hitCenterX) <= (if (m.type.isBoss) hitRadius + 24f else hitRadius)) {
                hitsCount++
                val remainingHp = (m.hp - damage).coerceAtLeast(0)

                // Gain Sức Mạnh & Điểm Khí Vận equal to damage dealt (+ % bonus gear)
                val oldRealm = updatedPlayer.realmName
                val wasAuraUnlocked = updatedPlayer.hasAura
                val smKvGain = (damage * (100.0 + updatedPlayer.bonusSmKvPercent) / 100.0)
                    .roundToLong()
                    .coerceAtLeast(1L)
                updatedPlayer = updatedPlayer.copy(
                    sucManh = updatedPlayer.sucManh + smKvGain,
                    khiVan = updatedPlayer.khiVan + smKvGain,
                )
                val newRealm = updatedPlayer.realmName
                if (newRealm != oldRealm) {
                    showBanner("Đột phá cảnh giới: $newRealm!")
                } else if (!wasAuraUnlocked && updatedPlayer.hasAura) {
                    showBanner("Chúc mừng đạt 1.500.000 Sức Mạnh! Khai mở Hào Quang Tu Tiên!")
                }

                simFloatingTexts += FloatingText(
                    id = nextEffectId++,
                    x = m.x,
                    y = if (m.type.isBoss) 136f else 98f,
                    text = if (isCrit) "CHÍ MẠNG -$damage!" else "-$damage",
                    type = if (isCrit) FloatingTextType.CRIT_DMG else FloatingTextType.NORMAL_DMG,
                )
                simFloatingTexts += FloatingText(
                    id = nextEffectId++,
                    x = updatedPlayer.x,
                    y = updatedPlayer.y + 128f,
                    text = "+$smKvGain SM · +$smKvGain KV",
                    type = FloatingTextType.SUC_MANH,
                )
                spawnQiBurst(m.x, 48f, count = if (isCrit) 12 else 6, colorArgb = if (isCrit) 0xFFFBBF24 else 0xFFFDE047)
                soundEngine.play(if (isCrit) SoundEffect.HIT_CRIT else SoundEffect.HIT_NORMAL)

                if (remainingHp == 0) {
                    soundEngine.play(SoundEffect.REWARD)
                    val drop = rollMonsterDrop(m.type)
                    updatedPlayer = grantExpAndItem(
                        player = updatedPlayer,
                        expGain = m.type.expReward,
                        linhThachGain = m.type.linhThachReward,
                        newItem = drop,
                    )
                    simFloatingTexts += FloatingText(
                        id = nextEffectId++,
                        x = m.x,
                        y = if (m.type.isBoss) 168f else 132f,
                        text = "+${m.type.expReward} Tu Vi · +${m.type.linhThachReward} Linh Thạch",
                        type = FloatingTextType.REWARD,
                    )
                    if (drop != null) {
                        simFloatingTexts += FloatingText(
                            id = nextEffectId++,
                            x = m.x,
                            y = if (m.type.isBoss) 196f else 160f,
                            text = "Nhặt: ${drop.name}",
                            type = FloatingTextType.NOTICE,
                        )
                    }
                    updatedQuest = advanceQuestOnKill(updatedQuest, m.type)
                    hasUnsavedChanges = true
                    m.copy(
                        hp = 0,
                        isDead = true,
                        respawnTimerMs = if (m.type.isBoss) 7500L else 4500L,
                        hitFlashMs = 0L,
                        knockbackVx = 0f,
                    )
                } else {
                    m.copy(
                        hp = remainingHp,
                        hitFlashMs = 160L,
                        knockbackVx = if (m.type.isBoss) dir * 90f else dir * 210f,
                    )
                }
            } else {
                m
            }
        }

        return HitBatchResult(
            monsters = updatedMonsters,
            player = updatedPlayer,
            quest = updatedQuest,
            didHitAny = hitsCount > 0,
        )
    }

    private fun advanceQuestOnKill(quest: QuestState, monsterType: MonsterType): QuestState {
        return when {
            quest.stage == QuestStage.KILL_BOARS_1 && monsterType == MonsterType.LON_RUNG -> {
                val killed = (quest.boarsKilled + 1).coerceAtMost(quest.boarsRequired)
                if (killed >= quest.boarsRequired) {
                    showBanner("Đã đủ 3 Lợn Rừng! Quay lại gặp Sư Phụ nhận thưởng.")
                    quest.copy(boarsKilled = killed, stage = QuestStage.TURN_IN_1)
                } else {
                    quest.copy(boarsKilled = killed)
                }
            }
            quest.stage == QuestStage.KILL_HOUNDS_2 && monsterType == MonsterType.QUY_CAU -> {
                val killed = (quest.houndsKilled + 1).coerceAtMost(quest.houndsRequired)
                if (killed >= quest.houndsRequired) {
                    showBanner("Đã đủ 5 Quỷ Cẩu! Quay về Tiên Gia báo cáo Sư Phụ.")
                    quest.copy(houndsKilled = killed, stage = QuestStage.TURN_IN_2)
                } else {
                    quest.copy(houndsKilled = killed)
                }
            }
            quest.stage == QuestStage.KILL_BOSS_3 && monsterType == MonsterType.MA_TON -> {
                val killed = (quest.bossKilled + 1).coerceAtMost(quest.bossRequired)
                if (killed >= quest.bossRequired) {
                    showBanner("Đã hạ gục Boss Ma Tôn! Về Tiên Gia báo tin vui cho Sư Phụ.")
                    quest.copy(bossKilled = killed, stage = QuestStage.TURN_IN_3)
                } else {
                    quest.copy(bossKilled = killed)
                }
            }
            else -> quest
        }
    }

    private fun rollMonsterDrop(type: MonsterType): GameItem? {
        val roll = Random.nextInt(100)
        return when (type) {
            MonsterType.LON_RUNG -> when {
                roll < 28 -> GameItem(
                    id = "potion_small",
                    name = "Hồi Huyết Đan",
                    description = "Khôi phục ngay 150 Máu và 100 Linh Khí.",
                    isConsumable = true,
                    healHp = 150,
                    healKi = 100,
                )
                roll < 44 -> GameItem(
                    id = "boar_tusk_charm",
                    name = "Nanh Lợn Rừng",
                    description = "Ngọc bội sơ cấp: +3 Sức Đánh, +20 Máu, +10% SM/KV.",
                    slot = EquipSlot.NGOC_BOI,
                    bonusAtk = 3,
                    bonusHp = 20,
                    bonusSmKvPercent = 10,
                )
                else -> null
            }
            MonsterType.QUY_CAU -> when {
                roll < 30 -> GameItem(
                    id = "potion_small",
                    name = "Hồi Huyết Đan",
                    description = "Khôi phục ngay 150 Máu và 100 Linh Khí.",
                    isConsumable = true,
                    healHp = 150,
                    healKi = 100,
                )
                roll < 54 -> GameItem(
                    id = "demon_fang_weapon",
                    name = "Huyết Cẩu Pháp Khí",
                    description = "+8 Sức Đánh, +3% Chí Mạng, +15% SM/KV.",
                    slot = EquipSlot.VU_KHI,
                    bonusAtk = 8,
                    bonusCrit = 3,
                    bonusSmKvPercent = 15,
                )
                roll < 74 -> GameItem(
                    id = "black_scale_robe",
                    name = "Hắc Lân Đạo Bào",
                    description = "+5 Giáp, +60 Máu, +10% SM/KV.",
                    slot = EquipSlot.AO_GIAP,
                    bonusDef = 5,
                    bonusHp = 60,
                    bonusSmKvPercent = 10,
                )
                roll < 90 -> GameItem(
                    id = "spirit_gather_jade",
                    name = "Ngọc Bội Tụ Linh",
                    description = "+4 Sức Đánh, +40 Linh Khí, +25% Sức Mạnh & Khí Vận.",
                    slot = EquipSlot.NGOC_BOI,
                    bonusAtk = 4,
                    bonusKi = 40,
                    bonusSmKvPercent = 25,
                )
                else -> null
            }
            MonsterType.MA_TON -> when {
                roll < 35 -> GameItem(
                    id = "boss_blood_seal",
                    name = "Ma Tôn Huyết Ấn",
                    description = "Báu vật Quỷ Vực: +15 ATK, +10% Crit, +150 HP, +50% SM/KV.",
                    slot = EquipSlot.NGOC_BOI,
                    bonusAtk = 15,
                    bonusCrit = 10,
                    bonusHp = 150,
                    bonusSmKvPercent = 50,
                )
                roll < 68 -> GameItem(
                    id = "boss_demon_armor",
                    name = "Áo Giáp Ma Thần",
                    description = "Ma giáp thượng cổ: +14 Giáp, +220 HP, +120 KI, +30% SM/KV.",
                    slot = EquipSlot.AO_GIAP,
                    bonusDef = 14,
                    bonusHp = 220,
                    bonusKi = 120,
                    bonusSmKvPercent = 30,
                )
                else -> GameItem(
                    id = "boss_blood_blade",
                    name = "Huyết Ma Thần Khí",
                    description = "Thần binh Ma Tôn: +22 ATK, +8% Crit, +25% SM/KV.",
                    slot = EquipSlot.VU_KHI,
                    bonusAtk = 22,
                    bonusCrit = 8,
                    bonusSmKvPercent = 25,
                )
            }
        }
    }

    private fun grantExpAndItem(
        player: PlayerState,
        expGain: Int,
        linhThachGain: Int,
        newItem: GameItem?,
    ): PlayerState {
        var newExp = player.exp + expGain
        var newLevel = player.level
        var newExpToNext = player.expToNext
        var baseHp = player.baseMaxHp
        var baseKi = player.baseMaxKi
        var baseAtk = player.baseAtk

        while (newExp >= newExpToNext) {
            newExp -= newExpToNext
            newLevel++
            newExpToNext = (newExpToNext * 1.45f).toInt()
            baseHp += 40
            baseKi += 30
            baseAtk += 3
        }

        val updatedBag = if (newItem == null) {
            player.bagItems
        } else {
            val list = player.bagItems.toMutableList()
            val existingIdx = list.indexOfFirst { it.id == newItem.id && it.isConsumable }
            if (existingIdx >= 0) {
                val cur = list[existingIdx]
                list[existingIdx] = cur.copy(quantity = cur.quantity + 1)
            } else if (list.none { it.id == newItem.id } && player.equippedItems.values.none { it.id == newItem.id }) {
                list.add(newItem)
            }
            list
        }

        return player.copy(
            level = newLevel,
            exp = newExp,
            expToNext = newExpToNext,
            linhThach = player.linhThach + linhThachGain,
            baseMaxHp = baseHp,
            baseMaxKi = baseKi,
            baseAtk = baseAtk,
            bagItems = updatedBag,
        )
    }
}

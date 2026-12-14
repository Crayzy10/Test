package com.example.game.model

import androidx.compose.runtime.Immutable

enum class CultivatorClass(
    val displayName: String,
    val title: String,
    val weaponType: String,
    val description: String,
) {
    KIEM_TU(
        displayName = "Kiếm Tu",
        title = "Thanh Vân Kiếm Tông",
        weaponType = "Kiếm Pháp",
        description = "Ngự kiếm xuất chiêu nhanh bén, chém cận chiến kèm phóng Kiếm Khí xuyên phá.",
    ),
    MA_TU(
        displayName = "Ma Tu",
        title = "U Minh Ma Cung",
        weaponType = "Ma Chưởng",
        description = "Vận linh khí tung Chưởng Lực tầm xa giống Ngọc Rồng, bạo phát ma hỏa.",
    ),
}

enum class CharacterGender(val displayName: String) {
    NAM("Nam"),
    NU("Nữ"),
}

enum class GameMapId(
    val mapName: String,
    val subtitle: String,
    val worldWidth: Float,
) {
    TIEN_GIA(
        mapName = "Tiên Gia (Nhà)",
        subtitle = "Cổng Tiên Giới · Nhận Nhiệm Vụ",
        worldWidth = 2200f,
    ),
    NUI_PHONG_CHAU(
        mapName = "Núi Phong Châu",
        subtitle = "Hắc Phong Lĩnh · Quỷ Cẩu Hoành Hành",
        worldWidth = 2400f,
    ),
    QUY_VUC(
        mapName = "Quỷ Vực",
        subtitle = "Vực Sâu Ma Tộc · Boss Ma Tôn",
        worldWidth = 2400f,
    ),
}

enum class MonsterType(
    val displayName: String,
    val maxHp: Int,
    val atk: Int,
    val critPercent: Int,
    val expReward: Int,
    val linhThachReward: Int,
    val isBoss: Boolean = false,
) {
    LON_RUNG(
        displayName = "Lợn Rừng",
        maxHp = 25,
        atk = 12,
        critPercent = 0,
        expReward = 25,
        linhThachReward = 15,
    ),
    QUY_CAU(
        displayName = "Quỷ Cẩu",
        maxHp = 200,
        atk = 28,
        critPercent = 0,
        expReward = 80,
        linhThachReward = 65,
    ),
    MA_TON(
        displayName = "Boss Ma Tôn",
        maxHp = 1000,
        atk = 50,
        critPercent = 100,
        expReward = 500,
        linhThachReward = 350,
        isBoss = true,
    ),
}

enum class MonsterActionState {
    IDLE,
    WALK,
    SLASH,
    BLAST,
}

enum class EquipSlot(val label: String) {
    VU_KHI("Vũ Khí"),
    AO_GIAP("Đạo Bào"),
    NGOC_BOI("Ngọc Bội"),
    GIAY("Hài Tu Tiên"),
}

enum class StatUpgradeType(
    val label: String,
    val bonusDesc: String,
    val costPerStep: Long,
    val stepAmount: Int,
) {
    HP("Máu", "+20 Máu tối đa", costPerStep = 40L, stepAmount = 20),
    KI("Linh Khí", "+20 Linh Khí tối đa", costPerStep = 40L, stepAmount = 20),
    ATK("Sức Đánh", "+1 Sức Đánh", costPerStep = 60L, stepAmount = 1),
    DEF("Giáp", "+1 Giáp", costPerStep = 50L, stepAmount = 1),
    CRIT("Chí Mạng", "+1% Chí Mạng", costPerStep = 120L, stepAmount = 1),
}

@Immutable
data class GameItem(
    val id: String,
    val name: String,
    val description: String,
    val slot: EquipSlot? = null,
    val isConsumable: Boolean = false,
    val healHp: Int = 0,
    val healKi: Int = 0,
    val bonusHp: Int = 0,
    val bonusKi: Int = 0,
    val bonusAtk: Int = 0,
    val bonusCrit: Int = 0,
    val bonusDef: Int = 0,
    val bonusSmKvPercent: Int = 0,
    val quantity: Int = 1,
)

@Immutable
data class SkillSlotInfo(
    val id: String,
    val name: String,
    val unlockHint: String,
    val isLocked: Boolean = true,
    val damagePercent: Int = 100,
    val cooldownSeconds: Int = 0,
    val level: Int = if (isLocked) 0 else 1,
    val maxLevel: Int = 7,
    val masteryPercent: Int = 0,
    val kiCost: Int = 15,
    val learnCostKhiVan: Long = 150L,
    val requiredSucManh: Long = 0L,
    val description: String = unlockHint,
    val isShieldBuff: Boolean = false,
)

enum class QuestStage {
    NOT_ACCEPTED_1,
    KILL_BOARS_1,
    TURN_IN_1,
    KILL_HOUNDS_2,
    TURN_IN_2,
    KILL_BOSS_3,
    TURN_IN_3,
    COMPLETED_ALL,
}

@Immutable
data class QuestState(
    val stage: QuestStage = QuestStage.NOT_ACCEPTED_1,
    val boarsKilled: Int = 0,
    val boarsRequired: Int = 3,
    val houndsKilled: Int = 0,
    val houndsRequired: Int = 5,
    val bossKilled: Int = 0,
    val bossRequired: Int = 1,
    val isMinimized: Boolean = false,
) {
    val title: String
        get() = when (stage) {
            QuestStage.NOT_ACCEPTED_1 -> "Khởi Đầu Tu Tiên"
            QuestStage.KILL_BOARS_1 -> "Trừ Hại Lợn Rừng"
            QuestStage.TURN_IN_1 -> "Báo Cáo Sư Phụ"
            QuestStage.KILL_HOUNDS_2 -> "Thí Luyện Phong Châu"
            QuestStage.TURN_IN_2 -> "Báo Cáo Phong Châu"
            QuestStage.KILL_BOSS_3 -> "Chinh Phục Quỷ Vực"
            QuestStage.TURN_IN_3 -> "Hoàn Thành Quỷ Vực"
            QuestStage.COMPLETED_ALL -> "Tự Do Tu Luyện"
        }

    val objectiveText: String
        get() = when (stage) {
            QuestStage.NOT_ACCEPTED_1 -> "Nói chuyện với Sư Phụ tại Tiên Gia để nhận nhiệm vụ"
            QuestStage.KILL_BOARS_1 -> "Đánh Lợn Rừng (25 Máu): $boarsKilled / $boarsRequired"
            QuestStage.TURN_IN_1 -> "Quay về Tiên Gia gặp Sư Phụ nhận thưởng"
            QuestStage.KILL_HOUNDS_2 -> "Qua Núi Phong Châu đánh Quỷ Cẩu (200 Máu): $houndsKilled / $houndsRequired"
            QuestStage.TURN_IN_2 -> "Về Tiên Gia gặp Sư Phụ nhận nhiệm vụ Quỷ Vực"
            QuestStage.KILL_BOSS_3 -> "Tiến vào Quỷ Vực hạ Boss Ma Tôn (1000 Máu): $bossKilled / $bossRequired"
            QuestStage.TURN_IN_3 -> "Về Tiên Gia báo cáo Sư Phụ hoàn tất đại thí luyện"
            QuestStage.COMPLETED_ALL -> "Đã phá giải Quỷ Vực! Tiếp tục luyện Sức Mạnh đạt 1.500.000 mở Hào Quang"
        }

    val isActionableTurnIn: Boolean
        get() = stage == QuestStage.NOT_ACCEPTED_1 ||
            stage == QuestStage.TURN_IN_1 ||
            stage == QuestStage.TURN_IN_2 ||
            stage == QuestStage.TURN_IN_3
}

enum class PlayerActionState {
    IDLE,
    WALKING,
    JUMPING,
    FLYING,
    ATTACK_SLASH,
    ATTACK_BLAST,
    MEDITATE,
}

@Immutable
data class PlayerState(
    val name: String = "Lam Ngọc Tiên Tử",
    val cultivatorClass: CultivatorClass = CultivatorClass.KIEM_TU,
    val gender: CharacterGender = CharacterGender.NAM,
    val level: Int = 1,
    val exp: Int = 0,
    val expToNext: Int = 100,
    val linhThach: Int = 50,
    // Cultivation power & Luck points (1 Sức Mạnh = 1 Khí Vận, + % gear bonus)
    val sucManh: Long = 0L,
    val khiVan: Long = 0L,
    val hpUpgrades: Int = 0,
    val kiUpgrades: Int = 0,
    val atkUpgrades: Int = 0,
    val defUpgrades: Int = 0,
    val critUpgrades: Int = 0,
    // Base stats requested: 500 HP, 20 ATK, 1% Crit, 10 DEF, 500 Linh Khi
    val baseMaxHp: Int = 500,
    val baseMaxKi: Int = 500,
    val baseAtk: Int = 20,
    val baseCritPercent: Int = 1,
    val baseDef: Int = 10,
    val currentHp: Int = 500,
    val currentKi: Int = 500,
    // Physics & Pose (grounded by default, y = 0f)
    val x: Float = 360f,
    val y: Float = 0f,
    val vx: Float = 0f,
    val vy: Float = 0f,
    val facingRight: Boolean = true,
    val actionState: PlayerActionState = PlayerActionState.IDLE,
    val walkFrameIndex: Int = 0,
    val attackAnimTimerMs: Long = 0L,
    val attackCooldownMs: Long = 0L,
    val hitFlashMs: Long = 0L,
    val shieldBuffMs: Long = 0L,
    // Equipment & Bag
    val equippedItems: Map<EquipSlot, GameItem> = emptyMap(),
    val bagItems: List<GameItem> = emptyList(),
) {
    val bonusHp: Int get() = equippedItems.values.sumOf { it.bonusHp }
    val bonusKi: Int get() = equippedItems.values.sumOf { it.bonusKi }
    val bonusAtk: Int get() = equippedItems.values.sumOf { it.bonusAtk }
    val bonusCrit: Int get() = equippedItems.values.sumOf { it.bonusCrit }
    val bonusDef: Int get() = equippedItems.values.sumOf { it.bonusDef }
    val bonusSmKvPercent: Int get() = equippedItems.values.sumOf { it.bonusSmKvPercent }

    val maxHp: Int get() = baseMaxHp + bonusHp
    val maxKi: Int get() = baseMaxKi + bonusKi
    val totalAtk: Int get() = baseAtk + bonusAtk
    val totalCritPercent: Int get() = (baseCritPercent + bonusCrit).coerceAtMost(100)
    val totalDef: Int get() = baseDef + bonusDef + if (shieldBuffMs > 0L) 20 else 0

    // Aura is hidden until reaching 1,500,000 Sức Mạnh
    val hasAura: Boolean get() = sucManh >= AURA_UNLOCK_SUC_MANH

    val realmName: String get() = realmForSucManh(sucManh)

    companion object {
        const val AURA_UNLOCK_SUC_MANH: Long = 1_500_000L
        const val REALM_STEP_SUC_MANH: Long = 10_000L

        fun realmForSucManh(sucManh: Long): String {
            return if (sucManh < REALM_STEP_SUC_MANH) {
                "Nhập Môn"
            } else {
                val tier = (sucManh / REALM_STEP_SUC_MANH).coerceIn(1L, 10L)
                "Luyện Khí Kỳ Tầng $tier"
            }
        }
    }
}

@Immutable
data class MonsterEntity(
    val id: String,
    val type: MonsterType,
    val mapId: GameMapId,
    val homeX: Float,
    val x: Float,
    val facingRight: Boolean = false,
    val hp: Int,
    val maxHp: Int,
    val isDead: Boolean = false,
    val respawnTimerMs: Long = 0L,
    val hitFlashMs: Long = 0L,
    val attackCooldownMs: Long = 0L,
    val skillCooldownMs: Long = 0L,
    val actionState: MonsterActionState = MonsterActionState.WALK,
    val attackAnimTimerMs: Long = 0L,
    val walkFrameIndex: Int = 0,
    val patrolDir: Float = 1f,
    val knockbackVx: Float = 0f,
    val animPhase: Float = 0f,
)

@Immutable
data class ProjectileEffect(
    val id: Long,
    val x: Float,
    val y: Float,
    val vx: Float,
    val isSwordWave: Boolean,
    val isSkill1GreenWave: Boolean = false,
    val damage: Int,
    val isCrit: Boolean,
    val lifeMs: Long = 850L,
)

@Immutable
data class EnemyProjectile(
    val id: Long,
    val x: Float,
    val y: Float,
    val vx: Float,
    val damage: Int,
    val isCrit: Boolean = true,
    val lifeMs: Long = 1350L,
)

@Immutable
data class SlashEffect(
    val id: Long,
    val x: Float,
    val y: Float,
    val facingRight: Boolean,
    val isSword: Boolean,
    val isBossDemon: Boolean = false,
    val isGreenSkill: Boolean = false,
    val ageMs: Long = 0L,
    val maxAgeMs: Long = 260L,
)

@Immutable
data class SkillBurstEffect(
    val id: Long,
    val x: Float,
    val y: Float,
    val ageMs: Long = 0L,
    val maxAgeMs: Long = 340L,
)

@Immutable
data class ParticleEffect(
    val id: Long,
    val x: Float,
    val y: Float,
    val vx: Float,
    val vy: Float,
    val radius: Float,
    val colorArgb: Long,
    val ageMs: Long = 0L,
    val maxAgeMs: Long = 380L,
)

enum class FloatingTextType {
    NORMAL_DMG,
    CRIT_DMG,
    PLAYER_DMG,
    REWARD,
    HEAL,
    NOTICE,
    SUC_MANH,
}

@Immutable
data class FloatingText(
    val id: Long,
    val x: Float,
    val y: Float,
    val text: String,
    val type: FloatingTextType,
    val ageMs: Long = 0L,
    val maxAgeMs: Long = 950L,
)

@Immutable
data class NpcDialogData(
    val npcName: String,
    val npcTitle: String,
    val message: String,
    val primaryActionLabel: String,
    val canHeal: Boolean = true,
)

@Immutable
data class WorldRenderState(
    val currentMap: GameMapId = GameMapId.TIEN_GIA,
    val player: PlayerState = PlayerState(),
    val cameraX: Float = 0f,
    val animTimeSec: Float = 0f,
    val questActionable: Boolean = true,
    val monsters: List<MonsterEntity> = emptyList(),
    val projectiles: List<ProjectileEffect> = emptyList(),
    val enemyProjectiles: List<EnemyProjectile> = emptyList(),
    val slashEffects: List<SlashEffect> = emptyList(),
    val skillBursts: List<SkillBurstEffect> = emptyList(),
    val particles: List<ParticleEffect> = emptyList(),
    val floatingTexts: List<FloatingText> = emptyList(),
    val shieldActive: Boolean = false,
)

@Immutable
data class GameUiState(
    val hasSelectedClass: Boolean = false,
    val selectedDraftClass: CultivatorClass = CultivatorClass.KIEM_TU,
    val selectedDraftGender: CharacterGender = CharacterGender.NAM,
    val draftCharacterName: String = "Lam Ngọc",
    val currentMap: GameMapId = GameMapId.TIEN_GIA,
    val player: PlayerState = PlayerState(),
    val quest: QuestState = QuestState(),
    val monsters: List<MonsterEntity> = emptyList(),
    val projectiles: List<ProjectileEffect> = emptyList(),
    val enemyProjectiles: List<EnemyProjectile> = emptyList(),
    val slashEffects: List<SlashEffect> = emptyList(),
    val floatingTexts: List<FloatingText> = emptyList(),
    val lockedSkills: List<SkillSlotInfo> = emptyList(),
    val skill1CooldownMs: Long = 0L,
    val skill1MaxCooldownMs: Long = 10_000L,
    val skillCooldownsMs: List<Long> = listOf(0L, 0L, 0L, 0L),
    val skillMaxCooldownsMs: List<Long> = listOf(10_000L, 12_000L, 18_000L, 22_000L),
    val showProfileModal: Boolean = false,
    val profileInitialTab: Int = 0,
    val npcDialog: NpcDialogData? = null,
    val bannerMessage: String? = null,
    val nearNpc: Boolean = false,
    val nearPortal: Boolean = false,
    val portalDestination: GameMapId? = null,
    val nearShrine: Boolean = false,
    val soundEnabled: Boolean = true,
    val musicEnabled: Boolean = true,
    val isLoadingSave: Boolean = false,
    val saveLoadError: String? = null,
    val isSaving: Boolean = false,
    val lastSavedText: String? = null,
    val accountEmail: String? = null,
)

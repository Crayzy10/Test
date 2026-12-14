package com.example

import com.example.game.GameViewModel
import com.example.game.model.CharacterGender
import com.example.game.model.CultivatorClass
import com.example.game.model.EquipSlot
import com.example.game.model.GameItem
import com.example.game.model.GameMapId
import com.example.game.model.MonsterActionState
import com.example.game.model.MonsterType
import com.example.game.model.PlayerActionState
import com.example.game.model.PlayerState
import com.example.game.model.QuestStage
import com.example.game.model.StatUpgradeType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class GameLogicUnitTest {
    private val testDispatcher = StandardTestDispatcher()

    @Before
    fun setup() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun baseStatsAndClassesMatchSpecification() {
        val vm = GameViewModel()
        vm.confirmClassAndStart(CultivatorClass.KIEM_TU)
        val state = vm.uiState.value

        assertTrue(state.hasSelectedClass)
        assertEquals(CultivatorClass.KIEM_TU, state.player.cultivatorClass)
        assertEquals(500, state.player.maxHp)
        assertEquals(500, state.player.currentHp)
        assertEquals(500, state.player.maxKi)
        assertEquals(500, state.player.currentKi)
        assertEquals(20, state.player.totalAtk)
        assertEquals(1, state.player.totalCritPercent)
        assertEquals(10, state.player.totalDef)
        assertEquals(0L, state.player.sucManh)
        assertEquals(0L, state.player.khiVan)
        assertFalse(state.player.hasAura)
        assertEquals("Nhập Môn", state.player.realmName)
        assertEquals(GameMapId.TIEN_GIA, state.currentMap)
        assertEquals(4, state.lockedSkills.size)
        assertFalse(state.lockedSkills[0].isLocked)
        assertEquals(140, state.lockedSkills[0].damagePercent)
        assertEquals(10, state.lockedSkills[0].cooldownSeconds)
        assertTrue(state.lockedSkills.drop(1).all { it.isLocked })
    }

    @Test
    fun groundedWalkingKeepsFeetOnGroundAndAuraUnlocksAt1500000() {
        val vm = GameViewModel()
        vm.confirmClassAndStart(CultivatorClass.KIEM_TU)

        vm.setMoveRight(true)
        repeat(15) {
            vm.stepFrame(1f / 60f)
        }
        val walking = vm.worldState.value.player
        assertEquals(0f, walking.y, 0.01f)
        assertEquals(PlayerActionState.WALKING, walking.actionState)
        assertFalse("No aura should show below 1,500,000 Sức Mạnh", walking.hasAura)
        vm.setMoveRight(false)

        vm.grantSucManhAndKhiVanForTest(sucManh = 1_499_999L, khiVan = 0L)
        assertFalse(vm.uiState.value.player.hasAura)

        vm.grantSucManhAndKhiVanForTest(sucManh = 1_500_000L, khiVan = 0L)
        assertTrue(vm.uiState.value.player.hasAura)
    }

    @Test
    fun sucManhRealmTiersAndKhiVanUpgradesWork() {
        assertEquals("Nhập Môn", PlayerState.realmForSucManh(9_999L))
        assertEquals("Luyện Khí Kỳ Tầng 1", PlayerState.realmForSucManh(10_000L))
        assertEquals("Luyện Khí Kỳ Tầng 2", PlayerState.realmForSucManh(20_000L))
        assertEquals("Luyện Khí Kỳ Tầng 5", PlayerState.realmForSucManh(55_000L))
        assertEquals("Luyện Khí Kỳ Tầng 10", PlayerState.realmForSucManh(100_000L))

        val vm = GameViewModel()
        vm.confirmClassAndStart(CultivatorClass.MA_TU)
        vm.switchMap(GameMapId.NUI_PHONG_CHAU)

        // Move toward Quỷ Cẩu and attack with base 20 ATK -> gain 20 SM & 20 KV (or 40 if crit)
        vm.setMoveRight(true)
        vm.advanceTickForTest(ticks = 25)
        vm.setMoveRight(false)
        vm.attack()
        vm.advanceTickForTest(ticks = 45)

        val afterHit = vm.uiState.value.player
        assertTrue("Expected Sức Mạnh >= 20 from hitting Quỷ Cẩu", afterHit.sucManh >= 20L)
        assertEquals(afterHit.sucManh, afterHit.khiVan)

        // Equip +50% SM/KV gear and verify boosted gain
        vm.equipItem(
            GameItem(
                id = "test_jade_sm",
                name = "Ngọc Bội +50%",
                description = "+50% SM/KV",
                slot = EquipSlot.NGOC_BOI,
                bonusSmKvPercent = 50,
            ),
        )
        assertEquals(50, vm.uiState.value.player.bonusSmKvPercent)

        val prevSm = vm.uiState.value.player.sucManh
        vm.attack()
        vm.advanceTickForTest(ticks = 50)
        val deltaSm = vm.uiState.value.player.sucManh - prevSm
        assertTrue("Expected >= 30 SM/KV with +50% gear bonus (got $deltaSm)", deltaSm >= 30L)

        // Spend Khí Vận to upgrade ATK & HP
        vm.grantSucManhAndKhiVanForTest(sucManh = 20_000L, khiVan = 500L)
        vm.upgradeStat(StatUpgradeType.ATK, times = 2)
        vm.upgradeStat(StatUpgradeType.HP, times = 1)
        val upgraded = vm.uiState.value.player
        assertEquals(22, upgraded.totalAtk)
        assertEquals(520, upgraded.maxHp)
        assertEquals(500L - 120L - 40L, upgraded.khiVan)
    }

    @Test
    fun monstersAndQuestToggleWorkProperly() {
        val vm = GameViewModel()
        vm.confirmClassAndStart(CultivatorClass.MA_TU)

        val boars = vm.uiState.value.monsters.filter { it.mapId == GameMapId.TIEN_GIA }
        val hounds = vm.uiState.value.monsters.filter { it.mapId == GameMapId.NUI_PHONG_CHAU }
        val boss = vm.uiState.value.monsters.firstOrNull { it.mapId == GameMapId.QUY_VUC }

        assertEquals(4, boars.size)
        assertEquals(4, hounds.size)
        assertNotNull(boss)
        assertEquals(MonsterType.MA_TON, boss!!.type)
        assertEquals(1000, boss.maxHp)
        assertEquals(50, boss.type.atk)
        assertEquals(100, boss.type.critPercent)
        assertTrue(boars.all { it.type == MonsterType.LON_RUNG && it.maxHp == 25 })
        assertTrue(hounds.all { it.type == MonsterType.QUY_CAU && it.maxHp == 200 })

        assertFalse(vm.uiState.value.quest.isMinimized)
        vm.toggleQuestMinimized()
        assertTrue(vm.uiState.value.quest.isMinimized)

        vm.openNpcDialog()
        vm.confirmNpcDialogAction()
        assertEquals(QuestStage.KILL_BOARS_1, vm.uiState.value.quest.stage)
    }

    @Test
    fun quyVucBossMaTonHasRangedChuongAndMeleeCritAttacks() {
        val vm = GameViewModel()
        vm.confirmClassAndStart(CultivatorClass.KIEM_TU)
        vm.switchMap(GameMapId.QUY_VUC)
        assertEquals(GameMapId.QUY_VUC, vm.uiState.value.currentMap)

        // Move within Boss Ma Tôn ranged skill zone (~500px away from homeX=1520f)
        vm.setMoveRight(true)
        vm.advanceTickForTest(ticks = 95)
        vm.setMoveRight(false)

        // Boss should fire Skill Chưởng (EnemyProjectile)
        var sawBossBlast = false
        repeat(40) {
            vm.advanceTickForTest(ticks = 2)
            if (vm.worldState.value.enemyProjectiles.isNotEmpty() ||
                vm.worldState.value.monsters.first { it.type == MonsterType.MA_TON }.actionState == MonsterActionState.BLAST
            ) {
                sawBossBlast = true
            }
        }
        assertTrue("Expected Boss Ma Tôn to cast Skill Chưởng", sawBossBlast)

        // Wait for projectile / melee strike to deal 100% crit damage (50 * 2 - 10 DEF = 90)
        vm.setMoveRight(true)
        vm.advanceTickForTest(ticks = 75)
        vm.setMoveRight(false)
        assertTrue(
            "Expected Boss Ma Tôn 100% crit attacks to damage player",
            vm.uiState.value.player.currentHp < 500,
        )
    }

    @Test
    fun movementAndKiemTuCombatKillsWildBoarsAndAdvancesQuest() {
        val vm = GameViewModel()
        vm.confirmClassAndStart(CultivatorClass.KIEM_TU)

        vm.openNpcDialog()
        vm.confirmNpcDialogAction()
        assertEquals(QuestStage.KILL_BOARS_1, vm.uiState.value.quest.stage)

        vm.setMoveRight(true)
        vm.advanceTickForTest(ticks = 110)
        vm.setMoveRight(false)
        assertTrue(vm.uiState.value.player.x > 900f)

        var attacks = 0
        while (vm.uiState.value.quest.boarsKilled < 1 && attacks < 40) {
            vm.setMoveRight(true)
            vm.advanceTickForTest(ticks = 12)
            vm.setMoveRight(false)
            vm.attack()
            vm.advanceTickForTest(ticks = 25)
            attacks++
        }
        assertTrue("Expected at least 1 wild boar killed", vm.uiState.value.quest.boarsKilled >= 1)
    }

    @Test
    fun maTuRangedBlastDamagesDemonHoundInPhongChau() {
        val vm = GameViewModel()
        vm.confirmClassAndStart(CultivatorClass.MA_TU)

        vm.switchMap(GameMapId.NUI_PHONG_CHAU)
        assertEquals(GameMapId.NUI_PHONG_CHAU, vm.uiState.value.currentMap)

        vm.setMoveRight(true)
        vm.advanceTickForTest(ticks = 30)
        vm.setMoveRight(false)

        vm.attack()
        assertTrue(vm.uiState.value.projectiles.isNotEmpty())

        vm.advanceTickForTest(ticks = 45)
        val damagedHounds = vm.uiState.value.monsters.filter {
            it.mapId == GameMapId.NUI_PHONG_CHAU && it.hp < 200
        }
        assertTrue("Expected Ma Tu blast to damage Quỷ Cẩu", damagedHounds.isNotEmpty())
    }

    @Test
    fun equipmentAndPotionUpdatePlayerStatsCorrectly() {
        val vm = GameViewModel()
        vm.confirmClassAndStart(CultivatorClass.KIEM_TU)

        val bonusWeapon = GameItem(
            id = "test_sword",
            name = "Thiên Thanh Kiếm",
            description = "Tăng công kích và chí mạng",
            slot = EquipSlot.VU_KHI,
            bonusAtk = 15,
            bonusCrit = 5,
            bonusHp = 50,
        )
        vm.equipItem(bonusWeapon)

        val p = vm.uiState.value.player
        assertEquals(35, p.totalAtk)
        assertEquals(6, p.totalCritPercent)
        assertEquals(550, p.maxHp)
    }

    @Test
    fun flyingAndSmoothFrameSteppingWorkAt60Fps() {
        val vm = GameViewModel()
        vm.confirmClassAndStart(CultivatorClass.KIEM_TU)

        vm.setFlyHeld(true)
        vm.setMoveRight(true)
        repeat(25) {
            vm.stepFrame(1f / 60f)
        }
        val flyingPlayer = vm.worldState.value.player
        assertTrue("Expected player to ascend while holding fly", flyingPlayer.y > 40f)
        assertTrue("Expected player to move horizontally while flying", flyingPlayer.x > 400f)
        assertTrue("Expected flying qi particles", vm.worldState.value.particles.isNotEmpty())

        vm.setFlyHeld(false)
        vm.setMoveRight(false)
    }

    @Test
    fun skill1Deals140PercentGreenWaveAndHas10SecondCooldown() {
        val vm = GameViewModel()
        vm.confirmClassAndStart(CultivatorClass.KIEM_TU)
        vm.switchMap(GameMapId.NUI_PHONG_CHAU)

        // Move toward Quỷ Cẩu (200 HP)
        vm.setMoveRight(true)
        vm.advanceTickForTest(ticks = 30)
        vm.setMoveRight(false)

        // Base ATK = 20 -> 140% = 28 damage (or 56 if 1% crit rolls)
        vm.useSkill1()
        val afterCast = vm.uiState.value
        assertEquals(10_000L, afterCast.skill1CooldownMs)
        assertTrue(afterCast.projectiles.any { it.isSkill1GreenWave && (it.damage == 28 || it.damage == 56) })
        assertTrue(afterCast.slashEffects.any { it.isGreenSkill })

        // Immediate recast should be blocked by 10s cooldown
        vm.useSkill1()
        assertTrue(vm.uiState.value.bannerMessage?.contains("hồi chiêu") == true)

        // Advance so green wave hits Quỷ Cẩu
        vm.advanceTickForTest(ticks = 45)
        val damagedHounds = vm.uiState.value.monsters.filter {
            it.mapId == GameMapId.NUI_PHONG_CHAU && (it.hp == 172 || it.hp == 144)
        }
        assertTrue("Expected Quỷ Cẩu to take 140% Skill 1 damage (28 or 56 crit)", damagedHounds.isNotEmpty())

        // Advance full 10s cooldown
        repeat(255) {
            vm.stepFrame(0.04f)
        }
        assertEquals(0L, vm.uiState.value.skill1CooldownMs)

        // Can fire Skill 1 again after 10s cooldown finishes
        vm.useSkill1()
        assertEquals(10_000L, vm.uiState.value.skill1CooldownMs)
    }

    @Test
    fun skillLearningShieldBuffCustomNameAndUnequipWork() {
        val vm = GameViewModel()
        vm.setDraftName("Thanh Long")
        vm.confirmClassAndStart(CultivatorClass.KIEM_TU)
        assertEquals("Thanh Long", vm.uiState.value.player.name)

        // Grant enough SM & KV to learn Skill 2 & Skill 3
        vm.grantSucManhAndKhiVanForTest(sucManh = 3_000L, khiVan = 1_000L)
        vm.learnOrUpgradeSkill("k2")
        vm.learnOrUpgradeSkill("k3")

        val skills = vm.uiState.value.lockedSkills
        assertFalse(skills[1].isLocked)
        assertEquals(1, skills[1].level)
        assertFalse(skills[2].isLocked)
        assertEquals(1, skills[2].level)

        // Cast Skill 3 (Hộ Thể) -> boosts DEF by +20 while shield is active
        val baseDef = vm.uiState.value.player.totalDef
        vm.useSkillSlot(2)
        assertTrue(vm.uiState.value.player.shieldBuffMs > 0L)
        assertEquals(baseDef + 20, vm.uiState.value.player.totalDef)

        // Unequip weapon moves it to bag
        val prevBagCount = vm.uiState.value.player.bagItems.size
        vm.unequipSlot(EquipSlot.VU_KHI)
        assertEquals(prevBagCount + 1, vm.uiState.value.player.bagItems.size)
        assertEquals(null, vm.uiState.value.player.equippedItems[EquipSlot.VU_KHI])
    }

    @Test
    fun classSelectionIsLockedAfterConfirmation() {
        val vm = GameViewModel()
        vm.setDraftName("Kiếm Khách")
        vm.setDraftGender(CharacterGender.NU)
        vm.confirmClassAndStart(CultivatorClass.KIEM_TU)
        assertEquals(CultivatorClass.KIEM_TU, vm.uiState.value.player.cultivatorClass)
        assertEquals(CharacterGender.NU, vm.uiState.value.player.gender)

        // Attempting to change draft class/gender or re-confirm MA_TU must be ignored
        vm.setDraftClass(CultivatorClass.MA_TU)
        vm.setDraftGender(CharacterGender.NAM)
        vm.confirmClassAndStart(CultivatorClass.MA_TU, customName = "Đổi Tên")
        assertEquals(CultivatorClass.KIEM_TU, vm.uiState.value.player.cultivatorClass)
        assertEquals(CharacterGender.NU, vm.uiState.value.player.gender)
        assertEquals("Kiếm Khách", vm.uiState.value.player.name)
        assertTrue(vm.uiState.value.bannerMessage?.contains("cố định") == true)
    }
}

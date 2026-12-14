package com.example.game.data

import android.content.Context
import com.example.R
import com.example.game.model.CharacterGender
import com.example.game.model.CultivatorClass
import com.example.game.model.EquipSlot
import com.example.game.model.GameItem
import com.example.game.model.GameMapId
import com.example.game.model.GameUiState
import com.example.game.model.PlayerState
import com.example.game.model.QuestStage
import com.example.game.model.QuestState
import com.example.game.model.SkillSlotInfo
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.tasks.await

data class SavedSkillProgress(
    val id: String,
    val locked: Boolean,
    val level: Int,
    val damagePercent: Int,
    val masteryPercent: Int,
    val unlockHint: String,
)

data class LoadedCharacterData(
    val player: PlayerState,
    val currentMap: GameMapId,
    val quest: QuestState,
    val skillProgress: List<SavedSkillProgress>,
    val soundEnabled: Boolean,
    val musicEnabled: Boolean,
)

class GameSaveRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth,
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id),
        ),
    )

    companion object {
        const val CHARACTER_DOC_ID = "main"
        private const val MAX_BAG_ITEMS = 100
        private const val MAX_SKILLS = 10
    }

    private fun requireUserId(): String {
        return auth.currentUser?.uid?.takeIf { it.isNotBlank() }
            ?: throw IllegalStateException("Người chơi cần đăng nhập Google trước khi truy cập dữ liệu lưu trữ.")
    }

    suspend fun loadCharacter(userId: String): Result<LoadedCharacterData?> {
        val path = "users/$userId/characters/$CHARACTER_DOC_ID"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Tài khoản đăng nhập đã thay đổi." }
            val snapshot = db.collection("users")
                .document(uid)
                .collection("characters")
                .document(CHARACTER_DOC_ID)
                .get()
                .await()

            if (!snapshot.exists()) {
                return Result.success(null)
            }

            val data = snapshot.data ?: return Result.success(null)
            val parsed = parseCharacterData(data)
            Result.success(parsed)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, path)
            Result.failure(e)
        }
    }

    suspend fun createCharacter(userId: String, state: GameUiState): Result<Unit> {
        val path = "users/$userId/characters/$CHARACTER_DOC_ID"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Tài khoản đăng nhập đã thay đổi." }
            val docRef = db.collection("users")
                .document(uid)
                .collection("characters")
                .document(CHARACTER_DOC_ID)

            val payload = buildCreatePayload(uid, state)
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun saveProgress(userId: String, state: GameUiState): Result<Unit> {
        val path = "users/$userId/characters/$CHARACTER_DOC_ID"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Tài khoản đăng nhập đã thay đổi." }
            val docRef = db.collection("users")
                .document(uid)
                .collection("characters")
                .document(CHARACTER_DOC_ID)

            val updatePayload = buildUpdatePayload(state)
            try {
                docRef.update(updatePayload).await()
            } catch (e: FirebaseFirestoreException) {
                if (e.code == FirebaseFirestoreException.Code.NOT_FOUND) {
                    docRef.set(buildCreatePayload(uid, state)).await()
                } else {
                    throw e
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    private fun buildCreatePayload(uid: String, state: GameUiState): Map<String, Any> {
        val mutable = buildUpdatePayload(state).toMutableMap()
        mutable["userId"] = uid
        mutable["cultivatorClass"] = state.player.cultivatorClass.name
        mutable["gender"] = state.player.gender.name
        mutable["createdAt"] = FieldValue.serverTimestamp()
        return mutable
    }

    private fun buildUpdatePayload(state: GameUiState): Map<String, Any> {
        val p = state.player
        val q = state.quest
        val safeName = p.name.trim().ifEmpty { "Lam Ngọc" }.take(30)
        val equippedMap = p.equippedItems.entries
            .take(4)
            .associate { (slot, item) -> slot.name to itemToMap(item) }
        val bagList = p.bagItems.take(MAX_BAG_ITEMS).map { itemToMap(it) }
        val skillList = state.lockedSkills.take(MAX_SKILLS).map { skillToMap(it) }

        return mapOf(
            "name" to safeName,
            "currentMap" to state.currentMap.name,
            "level" to p.level.coerceAtLeast(1).toLong(),
            "exp" to p.exp.coerceAtLeast(0).toLong(),
            "expToNext" to p.expToNext.coerceAtLeast(1).toLong(),
            "linhThach" to p.linhThach.coerceAtLeast(0).toLong(),
            "sucManh" to p.sucManh.coerceAtLeast(0L),
            "khiVan" to p.khiVan.coerceAtLeast(0L),
            "hpUpgrades" to p.hpUpgrades.coerceAtLeast(0).toLong(),
            "kiUpgrades" to p.kiUpgrades.coerceAtLeast(0).toLong(),
            "atkUpgrades" to p.atkUpgrades.coerceAtLeast(0).toLong(),
            "defUpgrades" to p.defUpgrades.coerceAtLeast(0).toLong(),
            "critUpgrades" to p.critUpgrades.coerceAtLeast(0).toLong(),
            "baseMaxHp" to p.baseMaxHp.coerceAtLeast(1).toLong(),
            "baseMaxKi" to p.baseMaxKi.coerceAtLeast(1).toLong(),
            "baseAtk" to p.baseAtk.coerceAtLeast(1).toLong(),
            "baseCritPercent" to p.baseCritPercent.coerceIn(0, 100).toLong(),
            "baseDef" to p.baseDef.coerceAtLeast(0).toLong(),
            "currentHp" to p.currentHp.coerceAtLeast(0).toLong(),
            "currentKi" to p.currentKi.coerceAtLeast(0).toLong(),
            "posX" to p.x.toDouble().coerceIn(0.0, 5000.0),
            "posY" to p.y.toDouble().coerceIn(0.0, 1000.0),
            "questStage" to q.stage.name,
            "boarsKilled" to q.boarsKilled.coerceIn(0, 100).toLong(),
            "houndsKilled" to q.houndsKilled.coerceIn(0, 100).toLong(),
            "bossKilled" to q.bossKilled.coerceIn(0, 100).toLong(),
            "questMinimized" to q.isMinimized,
            "soundEnabled" to state.soundEnabled,
            "musicEnabled" to state.musicEnabled,
            "equippedItems" to equippedMap,
            "bagItems" to bagList,
            "skills" to skillList,
            "updatedAt" to FieldValue.serverTimestamp(),
        )
    }

    @Suppress("UNCHECKED_CAST")
    private fun itemToMap(item: GameItem): Map<String, Any> {
        return mapOf(
            "id" to item.id,
            "name" to item.name,
            "description" to item.description,
            "slot" to item.slot?.name,
            "consumable" to item.isConsumable,
            "healHp" to item.healHp.toLong(),
            "healKi" to item.healKi.toLong(),
            "bonusHp" to item.bonusHp.toLong(),
            "bonusKi" to item.bonusKi.toLong(),
            "bonusAtk" to item.bonusAtk.toLong(),
            "bonusCrit" to item.bonusCrit.toLong(),
            "bonusDef" to item.bonusDef.toLong(),
            "bonusSmKvPercent" to item.bonusSmKvPercent.toLong(),
            "quantity" to item.quantity.toLong(),
        ).filterValues { it != null } as Map<String, Any>
    }

    private fun skillToMap(skill: SkillSlotInfo): Map<String, Any> {
        return mapOf(
            "id" to skill.id,
            "locked" to skill.isLocked,
            "level" to skill.level.toLong(),
            "damagePercent" to skill.damagePercent.toLong(),
            "masteryPercent" to skill.masteryPercent.toLong(),
            "unlockHint" to skill.unlockHint,
        )
    }

    private fun parseCharacterData(data: Map<String, Any?>): LoadedCharacterData {
        val rawClass = data["cultivatorClass"] as? String
        val cultivatorClass = enumValues<CultivatorClass>().firstOrNull { it.name == rawClass }
            ?: CultivatorClass.KIEM_TU

        val rawGender = data["gender"] as? String
        val gender = enumValues<CharacterGender>().firstOrNull { it.name == rawGender }
            ?: CharacterGender.NAM

        val rawMap = data["currentMap"] as? String
        val currentMap = enumValues<GameMapId>().firstOrNull { it.name == rawMap }
            ?: GameMapId.TIEN_GIA

        val rawQuest = data["questStage"] as? String
        val questStage = enumValues<QuestStage>().firstOrNull { it.name == rawQuest }
            ?: QuestStage.NOT_ACCEPTED_1

        val equippedRaw = data["equippedItems"] as? Map<*, *> ?: emptyMap<Any, Any>()
        val equippedMap = mutableMapOf<EquipSlot, GameItem>()
        for ((slotKey, itemVal) in equippedRaw) {
            val slot = enumValues<EquipSlot>().firstOrNull { it.name == slotKey as? String } ?: continue
            val itemMap = itemVal as? Map<*, *> ?: continue
            parseItem(itemMap)?.let { equippedMap[slot] = it }
        }

        val bagRaw = data["bagItems"] as? List<*> ?: emptyList<Any>()
        val bagList = bagRaw.mapNotNull { entry ->
            (entry as? Map<*, *>)?.let { parseItem(it) }
        }

        val skillsRaw = data["skills"] as? List<*> ?: emptyList<Any>()
        val skillProgress = skillsRaw.mapNotNull { entry ->
            val map = entry as? Map<*, *> ?: return@mapNotNull null
            val id = map["id"] as? String ?: return@mapNotNull null
            SavedSkillProgress(
                id = id,
                locked = (map["locked"] as? Boolean) ?: true,
                level = (map["level"] as? Number)?.toInt() ?: 0,
                damagePercent = (map["damagePercent"] as? Number)?.toInt() ?: 100,
                masteryPercent = (map["masteryPercent"] as? Number)?.toInt() ?: 0,
                unlockHint = (map["unlockHint"] as? String) ?: "",
            )
        }

        val baseMaxHp = ((data["baseMaxHp"] as? Number)?.toInt() ?: 500).coerceAtLeast(1)
        val baseMaxKi = ((data["baseMaxKi"] as? Number)?.toInt() ?: 500).coerceAtLeast(1)

        val player = PlayerState(
            name = (data["name"] as? String)?.takeIf { it.isNotBlank() } ?: "Lam Ngọc",
            cultivatorClass = cultivatorClass,
            gender = gender,
            level = ((data["level"] as? Number)?.toInt() ?: 1).coerceAtLeast(1),
            exp = ((data["exp"] as? Number)?.toInt() ?: 0).coerceAtLeast(0),
            expToNext = ((data["expToNext"] as? Number)?.toInt() ?: 100).coerceAtLeast(1),
            linhThach = ((data["linhThach"] as? Number)?.toInt() ?: 50).coerceAtLeast(0),
            sucManh = ((data["sucManh"] as? Number)?.toLong() ?: 0L).coerceAtLeast(0L),
            khiVan = ((data["khiVan"] as? Number)?.toLong() ?: 0L).coerceAtLeast(0L),
            hpUpgrades = ((data["hpUpgrades"] as? Number)?.toInt() ?: 0).coerceAtLeast(0),
            kiUpgrades = ((data["kiUpgrades"] as? Number)?.toInt() ?: 0).coerceAtLeast(0),
            atkUpgrades = ((data["atkUpgrades"] as? Number)?.toInt() ?: 0).coerceAtLeast(0),
            defUpgrades = ((data["defUpgrades"] as? Number)?.toInt() ?: 0).coerceAtLeast(0),
            critUpgrades = ((data["critUpgrades"] as? Number)?.toInt() ?: 0).coerceAtLeast(0),
            baseMaxHp = baseMaxHp,
            baseMaxKi = baseMaxKi,
            baseAtk = ((data["baseAtk"] as? Number)?.toInt() ?: 20).coerceAtLeast(1),
            baseCritPercent = ((data["baseCritPercent"] as? Number)?.toInt() ?: 1).coerceIn(0, 100),
            baseDef = ((data["baseDef"] as? Number)?.toInt() ?: 10).coerceAtLeast(0),
            currentHp = ((data["currentHp"] as? Number)?.toInt() ?: baseMaxHp).coerceAtLeast(1),
            currentKi = ((data["currentKi"] as? Number)?.toInt() ?: baseMaxKi).coerceAtLeast(0),
            x = ((data["posX"] as? Number)?.toFloat() ?: 380f).coerceIn(70f, currentMap.worldWidth - 70f),
            y = ((data["posY"] as? Number)?.toFloat() ?: 0f).coerceIn(0f, 300f),
            equippedItems = equippedMap,
            bagItems = bagList,
        )

        val quest = QuestState(
            stage = questStage,
            boarsKilled = ((data["boarsKilled"] as? Number)?.toInt() ?: 0).coerceAtLeast(0),
            houndsKilled = ((data["houndsKilled"] as? Number)?.toInt() ?: 0).coerceAtLeast(0),
            bossKilled = ((data["bossKilled"] as? Number)?.toInt() ?: 0).coerceAtLeast(0),
            isMinimized = (data["questMinimized"] as? Boolean) ?: false,
        )

        val soundEnabled = (data["soundEnabled"] as? Boolean) ?: true
        val musicEnabled = (data["musicEnabled"] as? Boolean) ?: true

        return LoadedCharacterData(
            player = player,
            currentMap = currentMap,
            quest = quest,
            skillProgress = skillProgress,
            soundEnabled = soundEnabled,
            musicEnabled = musicEnabled,
        )
    }

    private fun parseItem(map: Map<*, *>): GameItem? {
        val id = map["id"] as? String ?: return null
        val name = map["name"] as? String ?: return null
        val description = map["description"] as? String ?: ""
        val rawSlot = map["slot"] as? String
        val slot = enumValues<EquipSlot>().firstOrNull { it.name == rawSlot }
        return GameItem(
            id = id,
            name = name,
            description = description,
            slot = slot,
            isConsumable = (map["consumable"] as? Boolean) ?: false,
            healHp = (map["healHp"] as? Number)?.toInt() ?: 0,
            healKi = (map["healKi"] as? Number)?.toInt() ?: 0,
            bonusHp = (map["bonusHp"] as? Number)?.toInt() ?: 0,
            bonusKi = (map["bonusKi"] as? Number)?.toInt() ?: 0,
            bonusAtk = (map["bonusAtk"] as? Number)?.toInt() ?: 0,
            bonusCrit = (map["bonusCrit"] as? Number)?.toInt() ?: 0,
            bonusDef = (map["bonusDef"] as? Number)?.toInt() ?: 0,
            bonusSmKvPercent = (map["bonusSmKvPercent"] as? Number)?.toInt() ?: 0,
            quantity = ((map["quantity"] as? Number)?.toInt() ?: 1).coerceAtLeast(1),
        )
    }
}

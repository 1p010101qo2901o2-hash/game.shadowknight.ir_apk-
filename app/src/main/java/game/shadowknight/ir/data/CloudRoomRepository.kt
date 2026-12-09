package game.shadowknight.ir.data

import android.content.Context
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import game.shadowknight.ir.R
import java.util.UUID

/**
 * Cloud Firestore repository for independent Game Rooms under `/users/{userId}/rooms/{roomId}`.
 * Always targets the provisioned named Firestore database via `R.string.firestore_database_id`.
 */
class CloudRoomRepository(context: Context) {
    private val db: FirebaseFirestore = FirebaseFirestore.getInstance(
        context.getString(R.string.firestore_database_id)
    )

    private fun requireUserId(): String =
        Firebase.auth.currentUser?.uid
            ?: throw IllegalStateException("کاربر وارد حساب گوگل نشده است.")

    private fun roomsCollection(userId: String) =
        db.collection("users").document(userId).collection("rooms")

    private fun sanitizeRoomId(raw: String): String {
        val cleaned = raw.replace(Regex("[^a-zA-Z0-9_\\-]"), "_").take(60)
        return if (cleaned.isNotEmpty()) cleaned else "room_${UUID.randomUUID().toString().take(8)}"
    }

    fun observeRooms(userId: String): Flow<List<GameRoomSlot>> {
        val path = "users/$userId/rooms"
        return roomsCollection(userId)
            .orderBy("updatedAt", Query.Direction.DESCENDING)
            .snapshots()
            .map { snapshot ->
                snapshot.documents.mapNotNull { doc -> docToRoomSlot(doc) }
            }
            .catch { cause ->
                val unwrapped = if (cause is CancellationException) cause.cause else cause
                if (cause is CancellationException && unwrapped == null) throw cause
                handleFirestoreError(unwrapped ?: cause, OperationType.LIST, path)
                throw (unwrapped ?: cause)
            }
    }

    suspend fun createRoom(rawName: String): Result<GameRoomSlot> {
        val uid = try {
            requireUserId()
        } catch (e: Throwable) {
            return Result.failure(e)
        }
        val roomId = "room_${UUID.randomUUID().toString().take(8)}"
        val cleanName = rawName.trim().take(28).ifBlank { "اتاق جدید" }
        val nowMs = System.currentTimeMillis()
        val initialSave = SaveState()
        val path = "users/$uid/rooms/$roomId"
        return try {
            val payload = buildCreatePayload(uid, cleanName, initialSave)
            roomsCollection(uid).document(roomId).set(payload).await()
            Result.success(
                GameRoomSlot(
                    id = roomId,
                    name = cleanName,
                    createdAtMs = nowMs,
                    lastPlayedAtMs = nowMs,
                    save = initialSave
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Throwable) {
            Result.failure(handleFirestoreError(e, OperationType.CREATE, path))
        }
    }

    suspend fun saveRoom(roomId: String, roomName: String, state: SaveState): Result<Unit> {
        val uid = try {
            requireUserId()
        } catch (e: Throwable) {
            return Result.failure(e)
        }
        val safeId = sanitizeRoomId(roomId)
        val cleanName = roomName.trim().take(28).ifBlank { "اتاق سایه" }
        val path = "users/$uid/rooms/$safeId"
        return try {
            val ref = roomsCollection(uid).document(safeId)
            val existing = ref.get().await()
            if (existing.exists()) {
                ref.update(buildUpdatePayload(cleanName, state)).await()
            } else {
                ref.set(buildCreatePayload(uid, cleanName, state)).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Throwable) {
            Result.failure(handleFirestoreError(e, OperationType.UPDATE, path))
        }
    }

    suspend fun renameRoom(roomId: String, newName: String): Result<Unit> {
        val uid = try {
            requireUserId()
        } catch (e: Throwable) {
            return Result.failure(e)
        }
        val safeId = sanitizeRoomId(roomId)
        val clean = newName.trim().take(28)
        if (clean.isEmpty()) return Result.success(Unit)
        val path = "users/$uid/rooms/$safeId"
        return try {
            roomsCollection(uid).document(safeId).update(
                mapOf(
                    "name" to clean,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Throwable) {
            Result.failure(handleFirestoreError(e, OperationType.UPDATE, path))
        }
    }

    suspend fun deleteRoom(roomId: String): Result<Unit> {
        val uid = try {
            requireUserId()
        } catch (e: Throwable) {
            return Result.failure(e)
        }
        val safeId = sanitizeRoomId(roomId)
        val path = "users/$uid/rooms/$safeId"
        return try {
            roomsCollection(uid).document(safeId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Throwable) {
            Result.failure(handleFirestoreError(e, OperationType.DELETE, path))
        }
    }

    /**
     * Migrates pre-existing local SaveStore rooms to Firestore on first Google Sign-In
     * if a document with the same ID does not already exist in the cloud.
     */
    suspend fun uploadLocalRoomsIfMissing(localRooms: List<GameRoomSlot>) {
        val uid = runCatching { requireUserId() }.getOrNull() ?: return
        for (slot in localRooms) {
            val safeId = sanitizeRoomId(slot.id)
            val path = "users/$uid/rooms/$safeId"
            try {
                val ref = roomsCollection(uid).document(safeId)
                if (!ref.get().await().exists()) {
                    val cleanName = slot.name.trim().take(28).ifBlank { "اتاق سایه" }
                    ref.set(buildCreatePayload(uid, cleanName, slot.save)).await()
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Throwable) {
                handleFirestoreError(e, OperationType.CREATE, path)
            }
        }
    }

    private fun buildCreatePayload(userId: String, name: String, state: SaveState): Map<String, Any> {
        val map = buildUpdatePayload(name, state).toMutableMap()
        map["userId"] = userId
        map["createdAt"] = FieldValue.serverTimestamp()
        return map
    }

    private fun buildUpdatePayload(name: String, state: SaveState): Map<String, Any> {
        val shadowsMap = buildMap<String, Int> {
            for ((k, v) in state.capturedShadows) {
                if (v > 0) put(k.name, v.coerceAtMost(99999))
            }
        }
        return mapOf(
            "name" to name.take(32),
            "updatedAt" to FieldValue.serverTimestamp(),
            "level" to state.level.coerceIn(1, 999),
            "exp" to state.exp.coerceIn(0, 100_000_000),
            "statPoints" to state.statPoints.coerceIn(0, 9999),
            "vitalityPts" to state.vitalityPts.coerceIn(0, 9999),
            "strengthPts" to state.strengthPts.coerceIn(0, 9999),
            "shadowPts" to state.shadowPts.coerceIn(0, 9999),
            "soulShards" to state.soulShards.coerceIn(0, 100_000_000),
            "potions" to state.potions.coerceIn(0, 999),
            "swordUpgrade" to state.swordUpgrade.coerceIn(0, 99),
            "armorUpgrade" to state.armorUpgrade.coerceIn(0, 99),
            "shadowCapacityLevel" to state.shadowCapacityLevel.coerceIn(0, 99),
            "shadowPowerLevel" to state.shadowPowerLevel.coerceIn(0, 99),
            "bestTowerFloor" to state.bestTowerFloor.coerceIn(0, 9999),
            "activeRelic" to (state.activeRelic?.id ?: ""),
            "unlockedRelics" to state.unlockedRelics.map { it.id }.take(16),
            "equippedTrinket" to (state.equippedTrinket?.id ?: ""),
            "unlockedTrinkets" to state.unlockedTrinkets.map { it.id }.take(16),
            "clearedStages" to state.clearedStages.toList().take(128),
            "openedChests" to state.openedChests.toList().take(512),
            "claimedContracts" to state.claimedContracts.toList().take(128),
            "capturedShadows" to shadowsMap,
            "introSeen" to state.introSeen,
            "endingSeen" to state.endingSeen
        )
    }

    private fun docToRoomSlot(doc: DocumentSnapshot): GameRoomSlot? {
        val data = doc.data ?: return null
        val name = (data["name"] as? String)?.ifBlank { "اتاق سایه" } ?: "اتاق سایه"
        val createdTs = doc.getTimestamp("createdAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
        val updatedTs = doc.getTimestamp("updatedAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
        val createdMs = createdTs?.toDate()?.time ?: System.currentTimeMillis()
        val updatedMs = updatedTs?.toDate()?.time ?: createdMs

        val rawRelics = (data["unlockedRelics"] as? List<*>)?.mapNotNull { it as? String }.orEmpty()
        val relics = rawRelics.mapNotNull { RelicWeapon.fromId(it) }.toSet()
        val activeRelic = RelicWeapon.fromId(data["activeRelic"] as? String)
            ?.takeIf { it in relics }
            ?: relics.firstOrNull()

        val rawTrinkets = (data["unlockedTrinkets"] as? List<*>)?.mapNotNull { it as? String }.orEmpty()
        val trinkets = rawTrinkets.mapNotNull { ShadowTrinket.fromId(it) }.toSet()
        val equippedTrinket = ShadowTrinket.fromId(data["equippedTrinket"] as? String)
            ?.takeIf { it in trinkets }

        val cleared = (data["clearedStages"] as? List<*>)?.mapNotNull { it as? String }?.toSet().orEmpty()
        val chests = (data["openedChests"] as? List<*>)?.mapNotNull { it as? String }?.toSet().orEmpty()
        val contracts = (data["claimedContracts"] as? List<*>)?.mapNotNull { it as? String }?.toSet().orEmpty()

        val shadows = mutableMapOf<EnemyKind, Int>()
        val rawShadows = data["capturedShadows"] as? Map<*, *>
        if (rawShadows != null) {
            for (kind in EnemyKind.entries) {
                val cnt = (rawShadows[kind.name] as? Number)?.toInt() ?: 0
                if (cnt > 0) shadows[kind] = cnt
            }
        }

        val save = SaveState(
            level = ((data["level"] as? Number)?.toInt() ?: 1).coerceAtLeast(1),
            exp = ((data["exp"] as? Number)?.toInt() ?: 0).coerceAtLeast(0),
            statPoints = ((data["statPoints"] as? Number)?.toInt() ?: 0).coerceAtLeast(0),
            vitalityPts = ((data["vitalityPts"] as? Number)?.toInt() ?: 0).coerceAtLeast(0),
            strengthPts = ((data["strengthPts"] as? Number)?.toInt() ?: 0).coerceAtLeast(0),
            shadowPts = ((data["shadowPts"] as? Number)?.toInt() ?: 0).coerceAtLeast(0),
            soulShards = ((data["soulShards"] as? Number)?.toInt() ?: 60).coerceAtLeast(0),
            potions = ((data["potions"] as? Number)?.toInt() ?: 2).coerceAtLeast(0),
            swordUpgrade = ((data["swordUpgrade"] as? Number)?.toInt() ?: 0).coerceAtLeast(0),
            armorUpgrade = ((data["armorUpgrade"] as? Number)?.toInt() ?: 0).coerceAtLeast(0),
            shadowCapacityLevel = ((data["shadowCapacityLevel"] as? Number)?.toInt() ?: 0).coerceAtLeast(0),
            shadowPowerLevel = ((data["shadowPowerLevel"] as? Number)?.toInt() ?: 0).coerceAtLeast(0),
            capturedShadows = shadows,
            bestTowerFloor = ((data["bestTowerFloor"] as? Number)?.toInt() ?: 0).coerceAtLeast(0),
            unlockedRelics = relics,
            activeRelic = activeRelic,
            unlockedTrinkets = trinkets,
            equippedTrinket = equippedTrinket,
            clearedStages = cleared,
            openedChests = chests,
            claimedContracts = contracts,
            introSeen = (data["introSeen"] as? Boolean) ?: false,
            endingSeen = (data["endingSeen"] as? Boolean) ?: false
        )

        return GameRoomSlot(
            id = doc.id,
            name = name,
            createdAtMs = createdMs,
            lastPlayedAtMs = updatedMs,
            save = save
        )
    }
}

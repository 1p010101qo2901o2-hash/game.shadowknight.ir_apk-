package game.shadowknight.ir.data

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.UUID

/**
 * 100% offline atomic JSON persistence for multiple completely independent Game Rooms
 * ("اتاق‌های بازی"). Every room has its own editable name and isolated SaveState.
 */
class SaveStore(context: Context) {
    private val roomsFile: File = File(context.filesDir, "shadow_knight_rooms_v2.json")
    private val legacyFile: File = File(context.filesDir, "shadow_knight_save_v1.json")

    fun loadRooms(): List<GameRoomSlot> {
        if (!roomsFile.exists() && legacyFile.exists() && legacyFile.length() > 2L) {
            val migrated = runCatching {
                parseSaveState(JSONObject(legacyFile.readText(Charsets.UTF_8)))
            }.getOrNull()
            if (migrated != null) {
                val now = System.currentTimeMillis()
                val slot = GameRoomSlot(
                    id = "room_${UUID.randomUUID().toString().take(8)}",
                    name = "اتاق ۱",
                    createdAtMs = now,
                    lastPlayedAtMs = now,
                    save = migrated
                )
                writeRooms(listOf(slot))
                return listOf(slot)
            }
        }
        if (!roomsFile.exists()) return emptyList()
        return runCatching {
            val arr = JSONArray(roomsFile.readText(Charsets.UTF_8))
            buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    val id = obj.optString("id").ifBlank { "room_$i" }
                    val name = obj.optString("name").ifBlank { "اتاق ${PersianDigits.format(i + 1)}" }
                    val created = obj.optLong("createdAtMs", 0L)
                    val lastPlayed = obj.optLong("lastPlayedAtMs", created)
                    val saveObj = obj.optJSONObject("save") ?: JSONObject()
                    add(GameRoomSlot(id, name, created, lastPlayed, parseSaveState(saveObj)))
                }
            }.sortedByDescending { it.lastPlayedAtMs }
        }.getOrElse { emptyList() }
    }

    fun createRoom(rawName: String? = null): GameRoomSlot {
        val current = loadRooms().toMutableList()
        val nextNum = current.size + 1
        val cleanName = rawName?.trim()?.take(28).orEmpty()
            .ifBlank { "اتاق ${PersianDigits.format(nextNum)}" }
        val now = System.currentTimeMillis()
        val created = GameRoomSlot(
            id = "room_${UUID.randomUUID().toString().take(8)}",
            name = cleanName,
            createdAtMs = now,
            lastPlayedAtMs = now,
            save = SaveState()
        )
        current.add(0, created)
        writeRooms(current)
        return created
    }

    fun saveRoom(roomId: String, state: SaveState): List<GameRoomSlot> {
        val now = System.currentTimeMillis()
        val updated = loadRooms().map { slot ->
            if (slot.id == roomId) slot.copy(save = state, lastPlayedAtMs = now) else slot
        }.sortedByDescending { it.lastPlayedAtMs }
        writeRooms(updated)
        return updated
    }

    fun renameRoom(roomId: String, newName: String): List<GameRoomSlot> {
        val clean = newName.trim().take(28)
        if (clean.isEmpty()) return loadRooms()
        val updated = loadRooms().map { slot ->
            if (slot.id == roomId) slot.copy(name = clean) else slot
        }
        writeRooms(updated)
        return updated
    }

    fun deleteRoom(roomId: String): List<GameRoomSlot> {
        val updated = loadRooms().filterNot { it.id == roomId }
        writeRooms(updated)
        return updated
    }

    fun replaceAllRooms(rooms: List<GameRoomSlot>) {
        writeRooms(rooms.sortedByDescending { it.lastPlayedAtMs })
    }

    fun clearAll() {
        runCatching { roomsFile.delete() }
        runCatching { legacyFile.delete() }
    }

    private fun writeRooms(rooms: List<GameRoomSlot>) {
        runCatching {
            val arr = JSONArray()
            for (r in rooms) {
                arr.put(
                    JSONObject().apply {
                        put("id", r.id)
                        put("name", r.name)
                        put("createdAtMs", r.createdAtMs)
                        put("lastPlayedAtMs", r.lastPlayedAtMs)
                        put("save", encodeSaveState(r.save))
                    }
                )
            }
            val tmp = File(roomsFile.parentFile, "${roomsFile.name}.tmp")
            tmp.writeText(arr.toString(), Charsets.UTF_8)
            tmp.renameTo(roomsFile)
        }
    }

    private fun parseSaveState(obj: JSONObject): SaveState {
        val relics = mutableSetOf<RelicWeapon>()
        obj.optJSONArray("unlockedRelics")?.let { arr ->
            for (i in 0 until arr.length()) {
                RelicWeapon.fromId(arr.optString(i))?.let { relics.add(it) }
            }
        }
        val cleared = mutableSetOf<String>()
        obj.optJSONArray("clearedStages")?.let { arr ->
            for (i in 0 until arr.length()) cleared.add(arr.optString(i))
        }
        val chests = mutableSetOf<String>()
        obj.optJSONArray("openedChests")?.let { arr ->
            for (i in 0 until arr.length()) chests.add(arr.optString(i))
        }
        val contracts = mutableSetOf<String>()
        obj.optJSONArray("claimedContracts")?.let { arr ->
            for (i in 0 until arr.length()) contracts.add(arr.optString(i))
        }
        val activeRelic = RelicWeapon.fromId(obj.optString("activeRelic", ""))
            ?.takeIf { it in relics }
            ?: relics.firstOrNull()

        val trinkets = mutableSetOf<ShadowTrinket>()
        obj.optJSONArray("unlockedTrinkets")?.let { arr ->
            for (i in 0 until arr.length()) {
                ShadowTrinket.fromId(arr.optString(i))?.let { trinkets.add(it) }
            }
        }
        val equippedTrinket = ShadowTrinket.fromId(obj.optString("equippedTrinket", ""))
            ?.takeIf { it in trinkets }

        val shadows = mutableMapOf<EnemyKind, Int>()
        val shObj = obj.optJSONObject("capturedShadows")
        if (shObj != null) {
            for (kind in EnemyKind.entries) {
                val cnt = shObj.optInt(kind.name, 0)
                if (cnt > 0) shadows[kind] = cnt
            }
        }

        return SaveState(
            level = obj.optInt("level", 1).coerceAtLeast(1),
            exp = obj.optInt("exp", 0).coerceAtLeast(0),
            statPoints = obj.optInt("statPoints", 0).coerceAtLeast(0),
            vitalityPts = obj.optInt("vitalityPts", 0).coerceAtLeast(0),
            strengthPts = obj.optInt("strengthPts", 0).coerceAtLeast(0),
            shadowPts = obj.optInt("shadowPts", 0).coerceAtLeast(0),
            soulShards = obj.optInt("soulShards", 60).coerceAtLeast(0),
            potions = obj.optInt("potions", 2).coerceAtLeast(0),
            swordUpgrade = obj.optInt("swordUpgrade", 0).coerceAtLeast(0),
            armorUpgrade = obj.optInt("armorUpgrade", 0).coerceAtLeast(0),
            shadowCapacityLevel = obj.optInt("shadowCapacityLevel", 0).coerceAtLeast(0),
            shadowPowerLevel = obj.optInt("shadowPowerLevel", 0).coerceAtLeast(0),
            capturedShadows = shadows,
            bestTowerFloor = obj.optInt("bestTowerFloor", 0).coerceAtLeast(0),
            unlockedRelics = relics,
            activeRelic = activeRelic,
            unlockedTrinkets = trinkets,
            equippedTrinket = equippedTrinket,
            clearedStages = cleared,
            openedChests = chests,
            claimedContracts = contracts,
            introSeen = obj.optBoolean("introSeen", false),
            endingSeen = obj.optBoolean("endingSeen", false)
        )
    }

    private fun encodeSaveState(state: SaveState): JSONObject {
        val shObj = JSONObject().apply {
            for ((k, v) in state.capturedShadows) {
                if (v > 0) put(k.name, v)
            }
        }
        return JSONObject().apply {
            put("level", state.level)
            put("exp", state.exp)
            put("statPoints", state.statPoints)
            put("vitalityPts", state.vitalityPts)
            put("strengthPts", state.strengthPts)
            put("shadowPts", state.shadowPts)
            put("soulShards", state.soulShards)
            put("potions", state.potions)
            put("swordUpgrade", state.swordUpgrade)
            put("armorUpgrade", state.armorUpgrade)
            put("shadowCapacityLevel", state.shadowCapacityLevel)
            put("shadowPowerLevel", state.shadowPowerLevel)
            put("capturedShadows", shObj)
            put("bestTowerFloor", state.bestTowerFloor)
            put("unlockedRelics", JSONArray(state.unlockedRelics.map { it.id }))
            put("activeRelic", state.activeRelic?.id ?: "")
            put("unlockedTrinkets", JSONArray(state.unlockedTrinkets.map { it.id }))
            put("equippedTrinket", state.equippedTrinket?.id ?: "")
            put("clearedStages", JSONArray(state.clearedStages.toList()))
            put("openedChests", JSONArray(state.openedChests.toList()))
            put("claimedContracts", JSONArray(state.claimedContracts.toList()))
            put("introSeen", state.introSeen)
            put("endingSeen", state.endingSeen)
        }
    }
}

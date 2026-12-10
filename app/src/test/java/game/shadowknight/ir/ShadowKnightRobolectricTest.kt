package game.shadowknight.ir

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import game.shadowknight.ir.data.EnemyKind
import game.shadowknight.ir.data.GateKind
import game.shadowknight.ir.data.RelicWeapon
import game.shadowknight.ir.data.SaveState
import game.shadowknight.ir.data.SaveStore
import game.shadowknight.ir.data.StatChoice
import game.shadowknight.ir.data.WorldCatalog
import game.shadowknight.ir.engine.EnemyState
import game.shadowknight.ir.engine.GameEngine
import game.shadowknight.ir.engine.InputControls
import game.shadowknight.ir.engine.ProjectileKind
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "land")
class ShadowKnightRobolectricTest {

    @get:Rule
    val composeTestRule = createAndroidComposeRule<MainActivity>()

    @Test
    fun `app name matches Shadow Knight Persian title`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        assertEquals("شوالیه‌ی سایه", context.getString(R.string.app_name))
    }

    @Test
    fun `all four legendary Tianshang relics are properly defined`() {
        val relics = RelicWeapon.entries
        assertEquals(4, relics.size)
        assertTrue(RelicWeapon.GAUNTLET in relics)
        assertTrue(RelicWeapon.WHIP in relics)
        assertTrue(RelicWeapon.HELM in relics)
        assertTrue(RelicWeapon.WHEELS in relics)
        for (relic in relics) {
            assertTrue(relic.nameFa.isNotBlank())
            assertTrue(relic.elementFa.isNotBlank())
            assertTrue(relic.combatDescFa.isNotBlank())
            assertTrue(relic.gateDescFa.isNotBlank())
            assertTrue(relic.iconRes != 0)
        }
    }

    @Test
    fun `sixteen story stages unlock sequentially and gate shadow altar`() {
        val fresh = SaveState()
        val storyStages = WorldCatalog.stages.filter { it.realmId !in setOf("realm_dungeons", "realm_trials") }
        assertEquals(16, storyStages.size)
        assertTrue(WorldCatalog.isStageUnlocked("china_meadow", fresh))
        assertFalse(WorldCatalog.isStageUnlocked("china_pass", fresh))
        assertFalse(WorldCatalog.isStageUnlocked("shadow_altar", fresh))

        val afterMeadow = fresh.copy(clearedStages = setOf("china_meadow"))
        assertTrue(WorldCatalog.isStageUnlocked("china_pass", afterMeadow))

        val altarRealm = WorldCatalog.realms.first { it.id == "realm_altar" }
        assertFalse(WorldCatalog.isRealmUnlocked(altarRealm, afterMeadow))

        val allRelics = fresh.copy(unlockedRelics = RelicWeapon.entries.toSet())
        assertTrue(allRelics.hasAllFourRelics)
        assertTrue(WorldCatalog.isStageUnlocked("shadow_altar", allRelics))
        assertTrue(WorldCatalog.isRealmUnlocked(altarRealm, allRelics))
    }

    @Test
    fun `rpg save state starts strong and levels up with stat choices`() {
        val start = SaveState()
        assertTrue("Hero should start strong with Shadow Sword", start.swordDamage >= 30)

        val leveled = start.gainExp(start.expToNextLevel + 10)
        assertEquals(2, leveled.level)
        assertEquals(1, leveled.statPoints)

        val boostedStr = leveled.applyStatChoice(StatChoice.STRENGTH)
        assertEquals(0, boostedStr.statPoints)
        assertTrue(boostedStr.swordDamage > leveled.swordDamage)

        val multi = start.gainExp(1200)
        val vit = multi.applyStatChoice(StatChoice.VITALITY)
        val shd = vit.applyStatChoice(StatChoice.SHADOW)
        assertTrue(vit.maxHp > multi.maxHp)
        assertTrue(shd.maxShadow > vit.maxShadow)
    }

    @Test
    fun `save store manages completely independent renameable game rooms`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val store = SaveStore(context)
        store.clearAll()
        assertTrue(store.loadRooms().isEmpty())

        val roomA = store.createRoom("سفر اول")
        val roomB = store.createRoom("سفر دوم")
        assertEquals(2, store.loadRooms().size)

        val progressA = SaveState(
            level = 5,
            exp = 42,
            soulShards = 310,
            potions = 4,
            swordUpgrade = 2,
            unlockedRelics = setOf(RelicWeapon.GAUNTLET, RelicWeapon.WHIP),
            activeRelic = RelicWeapon.WHIP,
            clearedStages = setOf("china_meadow", "china_pass"),
            openedChests = setOf("ch_cm_1"),
            introSeen = true
        )
        store.saveRoom(roomA.id, progressA)
        store.renameRoom(roomA.id, "شوالیه‌ی افسانه‌ای")

        val reloaded = store.loadRooms()
        val loadedA = reloaded.first { it.id == roomA.id }
        val loadedB = reloaded.first { it.id == roomB.id }

        assertEquals("شوالیه‌ی افسانه‌ای", loadedA.name)
        assertEquals(5, loadedA.save.level)
        assertEquals(310, loadedA.save.soulShards)
        assertEquals(progressA.unlockedRelics, loadedA.save.unlockedRelics)

        // Room B must stay completely isolated from Room A
        assertEquals("سفر دوم", loadedB.name)
        assertEquals(1, loadedB.save.level)
        assertEquals(SaveState().soulShards, loadedB.save.soulShards)
        assertTrue(loadedB.save.unlockedRelics.isEmpty())

        store.deleteRoom(roomA.id)
        assertEquals(1, store.loadRooms().size)
        store.clearAll()
    }

    @Test
    fun `swordigo rolling hills, breakable grass, switches, and relic gates work`() {
        val meadow = WorldCatalog.stageById("china_meadow")
        assertTrue("Meadow should have rolling hill elevation", meadow.hills.isNotEmpty())
        val firstHill = meadow.hills.first()
        assertTrue(
            "Rolling hill peak should rise above base groundY",
            meadow.groundYAt(firstHill.centerX) < meadow.groundY
        )

        val save = SaveState(
            unlockedRelics = setOf(RelicWeapon.GAUNTLET, RelicWeapon.HELM),
            activeRelic = RelicWeapon.GAUNTLET
        )
        val engine = GameEngine(meadow, save, sfx = null)
        val startX = engine.heroX

        // Move right
        val moveInput = InputControls(right = true)
        repeat(10) { engine.step(0.016f, moveInput, 16f / 9f) }
        assertTrue("Hero should move right", engine.heroX > startX)

        // Spawn Shadow Wave projectile
        engine.step(0.016f, InputControls(shadowWavePressed = true), 16f / 9f)
        assertTrue(
            "Shadow Wave projectile should spawn",
            engine.projectiles.any { it.fromPlayer && it.kind == ProjectileKind.SHADOW_WAVE }
        )

        // Cut a breakable prop with sword slash
        if (engine.props.isNotEmpty()) {
            val prop = engine.props.first()
            engine.heroX = prop.x - 42f
            engine.heroY = prop.y
            engine.heroFacingRight = true
            engine.step(0.016f, InputControls(attackPressed = true), 16f / 9f)
            assertTrue("Sword slash should cut nearby grass/crate prop", prop.broken)
        }

        // Hit crystal puzzle switch to open linked RUNE_DOOR
        if (engine.switches.isNotEmpty()) {
            val sw = engine.switches.first()
            val door = engine.gates.firstOrNull { it.id == sw.targetGateId }
            repeat(30) { engine.step(0.02f, InputControls(), 16f / 9f) }
            engine.heroX = sw.x - 42f
            engine.heroY = sw.y + 44f
            engine.heroVy = 0f
            engine.onGround = true
            engine.heroFacingRight = true
            engine.step(0.016f, InputControls(attackPressed = true), 16f / 9f)
            repeat(8) { engine.step(0.016f, InputControls(), 16f / 9f) }
            assertTrue("Crystal switch should activate on sword strike", sw.activated)
            if (door != null) {
                assertTrue("Linked RUNE_DOOR should open", door.opened)
            }
        }

        // Double jump unlocked by Helm of Winds
        engine.heroX = 200f
        engine.heroY = meadow.groundYAt(200f)
        engine.onGround = true
        engine.step(0.016f, InputControls(jumpPressed = true), 16f / 9f)
        assertFalse(engine.onGround)
        repeat(8) { engine.step(0.016f, InputControls(), 16f / 9f) }
        engine.step(0.016f, InputControls(jumpPressed = true), 16f / 9f)
        assertTrue("Double jump should send hero upward again", engine.heroVy < -400f)

        // Break CRACKED_WALL with Wugao Gauntlet
        val chinaPass = WorldCatalog.stageById("china_pass")
        val passEngine = GameEngine(chinaPass, save, sfx = null)
        val wall = passEngine.gates.first { it.kind == GateKind.CRACKED_WALL }
        assertFalse(wall.opened)
        passEngine.heroX = wall.x - 50f
        passEngine.heroY = chinaPass.groundYAt(wall.x - 50f)
        passEngine.heroFacingRight = true
        passEngine.heroShadow = passEngine.heroMaxShadow
        passEngine.relicCooldownTimer = 0f
        passEngine.step(0.016f, InputControls(relicPressed = true), 16f / 9f)
        assertTrue("Gauntlet should shatter cracked wall", wall.opened)
    }

    @Test
    fun `tougher dodging enemies, slash arc trail, boss intro, and package id work`() {
        assertEquals("game.shadowknight.ir", BuildConfig.APPLICATION_ID)

        val bossStage = WorldCatalog.stageById("china_shrine")
        val engine = GameEngine(bossStage, SaveState(), sfx = null)
        assertTrue("Boss stage should start with entrance banner timer", engine.bossIntroTimer > 0f)

        engine.step(0.016f, InputControls(attackPressed = true), 16f / 9f)
        assertTrue("Sword swing should activate slash arc trail", engine.slashArcTimer > 0f)

        val boss = engine.activeBoss()!!
        assertTrue(
            "Bosses should have boosted hardcore HP scaling",
            boss.maxHp >= EnemyKind.BOSS_KLAUS.baseHp * 2
        )

        // When an enemy is dodging (DODGE + invuln frames), incoming hits miss cleanly
        boss.state = EnemyState.DODGE
        boss.dodgeInvulnTimer = 0.25f
        val hpBeforeDodge = boss.hp
        engine.heroX = boss.x - 160f
        engine.heroY = boss.y
        engine.heroFacingRight = true
        engine.step(0.016f, InputControls(shadowWavePressed = true), 16f / 9f)
        repeat(10) { engine.step(0.016f, InputControls(), 16f / 9f) }
        assertEquals("Dodging enemy must evade damage during dodge i-frames", hpBeforeDodge, boss.hp)
    }

    @Test
    fun `own shadow twin strictly holds one charge until used and slain foes seal in sword`() {
        val stage = WorldCatalog.stageById("china_meadow")
        val engine = GameEngine(stage, SaveState(), sfx = null)
        assertEquals("Hero starts with 0 sealed souls in sword", 0, engine.totalStoredShadows)
        assertEquals("Shadow twin starts strictly at 1 max stored charge", 1, engine.shadowTwinCharges)
        repeat(20) { engine.step(0.03f, InputControls(), 16f / 9f) }
        assertEquals("Shadow twin must never charge above 1 stored charge while unused", 1, engine.shadowTwinCharges)
        assertEquals(0f, engine.shadowTwinCooldownTimer, 0.01f)

        val x0 = engine.heroX
        repeat(6) { engine.step(0.016f, InputControls(moveAxis = 0.85f), 16f / 9f) }
        assertTrue("Joystick axis should move hero right", engine.heroX > x0)

        assertEquals(90f, engine.shadowTwinMaxCooldown, 0.01f)
        engine.step(0.016f, InputControls(summonPressed = true), 16f / 9f)
        assertTrue("Own Shadow Twin should be active", engine.isShadowTwinActive)
        assertEquals("Using twin consumes the single stored charge", 0, engine.shadowTwinCharges)
        assertEquals("Refill timer waits until active twin finishes", 0f, engine.shadowTwinCooldownTimer, 0.01f)
        val twin = engine.shadowTwin!!
        assertEquals(3.0f, twin.maxLife, 0.01f)

        twin.life = 0.01f
        engine.step(0.02f, InputControls(), 16f / 9f)
        assertFalse("Twin should expire after 3s duration ends", engine.isShadowTwinActive)
        assertTrue("Twin cooldown should start at 90s after expiry", engine.shadowTwinCooldownTimer > 89f)

        val enemy = engine.enemies.first { it.alive }
        enemy.hp = 1
        enemy.dodgeCooldown = 99f
        enemy.dodgeInvulnTimer = 0f
        engine.heroX = enemy.x - 45f
        engine.heroY = enemy.y
        engine.heroFacingRight = true
        engine.heroShadow = engine.heroMaxShadow
        engine.step(0.016f, InputControls(shadowWavePressed = true), 16f / 9f)
        repeat(4) { engine.step(0.016f, InputControls(), 16f / 9f) }
        assertTrue("Slain foe's soul should be sealed inside sword", engine.totalStoredShadows >= 1)
        assertTrue("Soul extraction orb should spawn", engine.soulOrbs.isNotEmpty())

        val f1 = WorldCatalog.stageById("tower_floor_1")
        val f2 = WorldCatalog.stageById("tower_floor_2")
        val f3 = WorldCatalog.stageById("tower_floor_3")
        assertTrue("Every 3rd tower floor should contain a rival boss", f3.enemies.any { it.kind.isBoss })
        assertEquals(3, setOf(f1.bgRes, f2.bgRes, f3.bgRes).size)

        val bossPortraits = listOf(
            EnemyKind.BOSS_KLAUS.portraitRes,
            EnemyKind.BOSS_RUKHMINI.portraitRes,
            EnemyKind.BOSS_KYLE.portraitRes,
            EnemyKind.BOSS_ALFRED.portraitRes
        )
        assertEquals("Each rival boss has a unique custom portrait", 4, bossPortraits.toSet().size)
    }

    @Test
    fun `google cloud auth gate is shown at launch and enters clean Game Rooms title screen`() {
        composeTestRule.mainClock.autoAdvance = false
        composeTestRule.mainClock.advanceTimeBy(64L)
        composeTestRule.onNodeWithTag("cloud_auth_gate_screen").assertIsDisplayed()
        composeTestRule.onNodeWithTag("btn_google_sign_in").assertIsDisplayed()
        composeTestRule.onNodeWithTag("btn_continue_offline").assertIsDisplayed().performClick()
        composeTestRule.mainClock.advanceTimeBy(64L)
        composeTestRule.onNodeWithTag("title_screen").assertIsDisplayed()
        composeTestRule.onNodeWithTag("btn_open_rooms").assertIsDisplayed()
        composeTestRule.onNodeWithTag("btn_open_settings").assertDoesNotExist()
    }

    @Test
    fun `upgrade shop spends collected souls to boost sword damage and armor defense`() {
        val base = SaveState(soulShards = 500)
        val afterSword = base.copy(
            soulShards = base.soulShards - base.swordUpgradeCost,
            swordUpgrade = base.swordUpgrade + 1
        )
        assertTrue("Sword damage must rise after forge upgrade", afterSword.swordDamage > base.swordDamage)
        assertEquals(500 - base.swordUpgradeCost, afterSword.soulShards)

        val afterArmor = afterSword.copy(
            soulShards = afterSword.soulShards - afterSword.armorUpgradeCost,
            armorUpgrade = afterSword.armorUpgrade + 1
        )
        assertTrue("Armor defense % must increase after upgrade", afterArmor.armorDefensePercent > base.armorDefensePercent)
        assertTrue("Armor upgrade must also raise maxHp", afterArmor.maxHp > base.maxHp)
        assertTrue("Armor damage multiplier must decrease below 1.0", afterArmor.armorDamageMult < 1f)

        val stage = WorldCatalog.stageById("china_meadow")
        val baseEngine = GameEngine(stage, base, sfx = null)
        val armoredEngine = GameEngine(stage, afterArmor, sfx = null)
        assertTrue("Upgraded sword damage applies inside GameEngine", armoredEngine.heroSwordDamage > baseEngine.heroSwordDamage)
        assertTrue("Upgraded armor damage multiplier applies inside GameEngine", armoredEngine.heroArmorDamageMult < baseEngine.heroArmorDamageMult)

        // Verify frame-by-frame crouch & jump/fall HeroAnim transitions without distortion
        baseEngine.step(0.016f, InputControls(crouch = true), 16f / 9f)
        assertTrue(
            "Crouch input must switch to dedicated CROUCH sprite frame",
            baseEngine.heroAnim == game.shadowknight.ir.engine.HeroAnim.CROUCH1 ||
                baseEngine.heroAnim == game.shadowknight.ir.engine.HeroAnim.CROUCH2
        )
        baseEngine.step(0.016f, InputControls(jumpPressed = true), 16f / 9f)
        assertEquals(game.shadowknight.ir.engine.HeroAnim.JUMP1, baseEngine.heroAnim)

        val res = ApplicationProvider.getApplicationContext<Context>().resources
        val heroResIds = game.shadowknight.ir.engine.HeroAnim.entries.map {
            game.shadowknight.ir.engine.StageRenderer.heroDrawableRes(it)
        }
        assertEquals(28, heroResIds.size)
        assertEquals("All 28 HeroAnim poses must have distinct drawables", 28, heroResIds.toSet().size)
        for (id in heroResIds) {
            assertTrue("Missing hero drawable $id", game.shadowknight.ir.engine.BitmapBank.get(res, id, 256) != null)
        }
    }
}

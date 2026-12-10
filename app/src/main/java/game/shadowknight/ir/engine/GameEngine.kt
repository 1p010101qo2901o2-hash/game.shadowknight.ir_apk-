package game.shadowknight.ir.engine

import androidx.compose.ui.graphics.Color
import game.shadowknight.ir.audio.ShadowSfx
import game.shadowknight.ir.data.EnemyKind
import game.shadowknight.ir.data.GateKind
import game.shadowknight.ir.data.PersianDigits
import game.shadowknight.ir.data.PlatformDef
import game.shadowknight.ir.data.RelicWeapon
import game.shadowknight.ir.data.SaveState
import game.shadowknight.ir.data.ShadowTrinket
import game.shadowknight.ir.data.SpikeTrapDef
import game.shadowknight.ir.data.StageDef
import game.shadowknight.ir.data.BreakableKind
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sign
import kotlin.math.sin
import kotlin.random.Random

enum class HeroAnim {
    IDLE, IDLE2, IDLE3,
    RUN1, RUN2, RUN3, RUN4, RUN5, RUN6,
    CROUCH1, CROUCH2,
    SLASH1, SLASH1B, SLASH2, SLASH2B, SLASH3A, SLASH3B,
    JUMP1, JUMP2, JUMP3, FALL1,
    GUARD, GUARD2,
    DASH, DASH2,
    ABSORB, ABSORB2, ABSORB3
}

private val IDLE_SEQUENCE = arrayOf(
    HeroAnim.IDLE,
    HeroAnim.IDLE2,
    HeroAnim.IDLE3,
    HeroAnim.IDLE2
)

private val RUN_SEQUENCE = arrayOf(
    HeroAnim.RUN1,
    HeroAnim.RUN3,
    HeroAnim.RUN4,
    HeroAnim.RUN2,
    HeroAnim.RUN5,
    HeroAnim.RUN6
)

data class InputControls(
    var left: Boolean = false,
    var right: Boolean = false,
    /** Smooth analog horizontal axis (-1..+1) from the pro virtual joystick; overrides left/right when non-zero. */
    var moveAxis: Float = 0f,
    var crouch: Boolean = false,
    var guard: Boolean = false,
    var jumpPressed: Boolean = false,
    var attackPressed: Boolean = false,
    var dashPressed: Boolean = false,
    var shadowWavePressed: Boolean = false,
    var relicPressed: Boolean = false,
    var healPressed: Boolean = false,
    var summonPressed: Boolean = false
) {
    fun clearOneShots() {
        jumpPressed = false
        attackPressed = false
        dashPressed = false
        shadowWavePressed = false
        relicPressed = false
        healPressed = false
        summonPressed = false
    }
}

data class ActivePlatform(
    val def: PlatformDef,
    var x: Float = def.x,
    var prevX: Float = def.x,
    var y: Float = def.y,
    var prevY: Float = def.y
)

data class ActiveProp(
    val id: String,
    val kind: BreakableKind,
    val x: Float,
    val y: Float,
    val shardDrop: Int,
    val expDrop: Int,
    var broken: Boolean = false
)

data class ActiveSwitch(
    val id: String,
    val x: Float,
    val y: Float,
    val targetGateId: String,
    val timedSeconds: Float = 0f,
    var activated: Boolean = false,
    var pulseTimer: Float = 0f,
    var remainTimer: Float = 0f
)

data class ActivePedestal(
    val id: String,
    val x: Float,
    val y: Float,
    val targetGateId: String? = null,
    val shardBonus: Int = 25,
    val grantsPotion: Boolean = false,
    var activated: Boolean = false,
    var glowTimer: Float = 0f
)

data class ActiveGate(
    val id: String,
    val kind: GateKind,
    val x: Float,
    val y: Float,
    val width: Float,
    val height: Float,
    var opened: Boolean = false,
    var hitShake: Float = 0f
)

data class ActiveChest(
    val id: String,
    val x: Float,
    val y: Float,
    val shardReward: Int,
    val grantsPotion: Boolean,
    var opened: Boolean = false
)

enum class EnemyState { IDLE, PATROL, TELEGRAPH, ATTACK, COOLDOWN, HANGING, DROPPING, HURT, DODGE }

data class ActiveEnemy(
    val id: Int,
    val kind: EnemyKind,
    val homeX: Float,
    val homeY: Float,
    val patrolHalfRange: Float,
    var x: Float,
    var y: Float,
    var vx: Float = 0f,
    var vy: Float = 0f,
    var facingRight: Boolean = false,
    var hp: Int = kind.baseHp,
    val maxHp: Int = kind.baseHp,
    val damage: Int = kind.baseDamage,
    var state: EnemyState = if (kind == EnemyKind.SPIDER) EnemyState.HANGING else EnemyState.PATROL,
    var stateTimer: Float = 0f,
    var hurtFlash: Float = 0f,
    var burnTimer: Float = 0f,
    var burnTick: Float = 0f,
    var alive: Boolean = true,
    var attackDidHit: Boolean = false,
    var phaseTwo: Boolean = false,
    var phaseThree: Boolean = false,
    var shieldBrokenTimer: Float = 0f,
    var specialCd: Float = 0f,
    var dodgeCooldown: Float = 0f,
    var dodgeInvulnTimer: Float = 0f,
    var dodgeDir: Float = 1f
)

enum class ProjectileKind { SHADOW_WAVE, MAGE_ORB, WIND_BOLT, FLAME_WAVE, LIGHTNING_ARC, STORM_WHEEL }

data class ActiveProjectile(
    val kind: ProjectileKind,
    val fromPlayer: Boolean,
    var x: Float,
    var y: Float,
    var vx: Float,
    var vy: Float,
    val radius: Float,
    val damage: Int,
    var life: Float,
    val color: Color,
    var returning: Boolean = false,
    var angle: Float = 0f,
    val hitEnemyIds: MutableSet<Int> = mutableSetOf()
)

data class SmokeParticle(
    var x: Float,
    var y: Float,
    var vx: Float,
    var vy: Float,
    var radius: Float,
    var life: Float,
    val maxLife: Float,
    val color: Color
)

data class AfterImage(
    val x: Float,
    val y: Float,
    val facingRight: Boolean,
    val anim: HeroAnim,
    var alpha: Float
)

data class FloatingNumber(
    val text: String,
    var x: Float,
    var y: Float,
    var vy: Float,
    var life: Float,
    val color: Color,
    val big: Boolean = false
)

data class WhipVisual(
    val startX: Float,
    val startY: Float,
    val dir: Float,
    val length: Float,
    var timer: Float
)

data class ScreenSlashLine(
    val x1: Float,
    val y1: Float,
    val x2: Float,
    val y2: Float,
    val thickness: Float,
    var life: Float,
    val maxLife: Float
)

data class SoulExtractOrb(
    val kind: EnemyKind,
    var x: Float,
    var y: Float,
    var vx: Float,
    var vy: Float,
    var age: Float = 0f,
    val delay: Float = 0f,
    val scale: Float = 1f,
    var angle: Float = 0f,
    val trail: MutableList<Pair<Float, Float>> = mutableListOf()
)

data class PhantomSoulEcho(
    val kind: EnemyKind,
    val x: Float,
    val y: Float,
    val facingRight: Boolean,
    var age: Float = 0f,
    val maxAge: Float = 0.62f
)

/**
 * The hero's OWN living shadow fighting beside him for a limited time.
 * Full Shadow Army summoning of captured enemies/bosses happens ONLY at the final Shadow Altar!
 */
data class ActiveShadowTwin(
    var x: Float,
    var y: Float,
    var vx: Float = 0f,
    var facingRight: Boolean = true,
    var anim: HeroAnim = HeroAnim.IDLE,
    var runCycle: Float = 0f,
    var life: Float,
    val maxLife: Float,
    var attackCooldown: Float = 0.18f,
    var slashTimer: Float = 0f,
    var slashStep: Int = 1,
    var dashFlash: Float = 0f
)

data class StageResult(
    val victory: Boolean,
    val stageId: String,
    val expGained: Int,
    val shardsGained: Int,
    val potionsUsed: Int,
    val potionsFound: Int,
    val newlyOpenedChests: Set<String>,
    val rewardRelic: RelicWeapon?,
    val newlyCapturedShadows: Map<EnemyKind, Int> = emptyMap()
)

/**
 * Brand-new 60fps Swordigo-inspired 2D action-platformer engine for Shadow Knight.
 * Pure pitch-black shadow VFX (ZERO purple).
 */
class GameEngine(
    val stage: StageDef,
    save: SaveState,
    private val sfx: ShadowSfx?
) {
    companion object {
        const val GRAVITY = 1580f
        const val HERO_W = 54f
        const val HERO_H = 112f
        const val HERO_SPEED = 370f
        const val JUMP_VEL = -690f
        const val DASH_SPEED = 840f
        const val DASH_DURATION = 0.19f
        const val DASH_COOLDOWN = 0.62f
        const val SHADOW_WAVE_COST = 24f
        const val SHADOW_TWIN_COST = 0f
        const val SHADOW_TWIN_COOLDOWN = 90f
        const val VIRTUAL_HEIGHT = 720f
    }

    private val rng = Random(stage.order * 919 + 17)
    private val towerFloor: Int = if (stage.id.startsWith("tower_floor_")) {
        stage.id.removePrefix("tower_floor_").toIntOrNull()?.coerceAtLeast(1) ?: 1
    } else 0
    /** Punishing hardcore RPG difficulty curve across all 24 handcrafted stages + infinite tower. */
    private val enemyHpScale: Float = if (towerFloor > 0) {
        (2.15f + (towerFloor - 1) * 0.36f)
    } else {
        (2.08f + (stage.order - 1).coerceAtLeast(0) * 0.26f)
    }
    private val enemyDmgScale: Float = if (towerFloor > 0) {
        (1.85f + (towerFloor - 1) * 0.22f)
    } else {
        (1.78f + (stage.order - 1).coerceAtLeast(0) * 0.16f)
    }
    private val rewardScale: Float = if (towerFloor > 0) {
        (1f + (towerFloor - 1) * 0.09f)
    } else {
        (1f + (stage.order - 1).coerceAtLeast(0) * 0.08f)
    }
    private var unlockedRelics: Set<RelicWeapon> = save.unlockedRelics
    var activeRelic: RelicWeapon? = save.activeRelic ?: save.unlockedRelics.firstOrNull()

    // Hero stats (strong from frame 1 with Shadow Sword!)
    var heroMaxHp: Int = save.maxHp
    var heroHp: Int = save.maxHp
    var heroMaxShadow: Float = save.maxShadow
    var heroShadow: Float = save.maxShadow
    var heroSwordDamage: Int = save.swordDamage
    var heroArmorDamageMult: Float = save.armorDamageMult
    var heroPotions: Int = save.potions
    private var potionsUsed = 0
    private var potionsFound = 0

    // Hero physics & combat state
    var heroX: Float = 150f
    var heroY: Float = stage.groundYAt(150f)
    var heroVx: Float = 0f
    var heroVy: Float = 0f
    var heroFacingRight: Boolean = true
    var onGround: Boolean = true
    var onRollingTerrain: Boolean = stage.hasContinuousTerrain
    private var lastRunStepIdx: Int = -1
    private var coyoteTimer: Float = 0f
    private var jumpBufferTimer: Float = 0f
    private var jumpsRemaining: Int = maxJumps()
    private var airDashUsed: Boolean = false

    private var runCycle: Float = 0f
    var heroAnim: HeroAnim = HeroAnim.IDLE
    var attackTimer: Float = 0f
    var attackDurationMax: Float = 0.19f
    private var attackComboStep: Int = 0
    private var comboWindowTimer: Float = 0f
    private var attackHitDone: Boolean = false
    private var attackCooldown: Float = 0f

    var isGuarding: Boolean = false
    var isCrouching: Boolean = false
    private var sprintHoldTimer: Float = 0f
    private var lastSprintDir: Int = 0
    private var parryWindowTimer: Float = 0f
    var dashTimer: Float = 0f
    var dashCooldownTimer: Float = 0f
    var relicCooldownTimer: Float = 0f
    var waveCooldownTimer: Float = 0f
    var invulnTimer: Float = 0f
    var hurtFlashTimer: Float = 0f
    var comboCount: Int = 0
    private var comboDecayTimer: Float = 0f

    // Sword slash crescent arc visual state
    var slashArcTimer: Float = 0f
    var slashArcMax: Float = 0.22f
    var slashArcStep: Int = 1
    var slashArcFacingRight: Boolean = true

    // Screen flash & dramatic boss entrance
    var screenFlashTimer: Float = 0f
    var screenFlashMax: Float = 0.25f
    var screenFlashColor: Color = Color(0xFFF8FAFC)
    var bossIntroTimer: Float = if (stage.isBossStage) 2.35f else 0f
    val shadowSlashes = mutableListOf<ScreenSlashLine>()

    // World time & juice
    var time: Float = 0f
    private var hitstopTimer: Float = 0f
    var shakeTimer: Float = 0f
    var shakeMagnitude: Float = 0f
    var cameraX: Float = 0f
    var bannerText: String = stage.hintFa
    var bannerTimer: Float = 5.0f

    // Entities
    val platforms: List<ActivePlatform> = stage.platforms.map { ActivePlatform(it) }
    val gates: List<ActiveGate> = stage.gates.map {
        ActiveGate(it.id, it.kind, it.x, it.y, it.width, it.height)
    }
    val chests: List<ActiveChest> = stage.chests.map {
        ActiveChest(it.id, it.x, it.y, it.shardReward, it.grantsPotion, opened = it.id in save.openedChests)
    }
    val props: List<ActiveProp> = stage.props.map {
        ActiveProp(it.id, it.kind, it.x, it.y, it.shardDrop, it.expDrop)
    }
    val switches: List<ActiveSwitch> = stage.switches.map {
        ActiveSwitch(it.id, it.x, it.y, it.targetGateId, it.timedSeconds)
    }
    val spikes: List<SpikeTrapDef> = stage.spikes
    val pedestals: List<ActivePedestal> = stage.pedestals.map {
        ActivePedestal(it.id, it.x, it.y, it.targetGateId, it.shardBonus, it.grantsPotion)
    }
    val enemies: MutableList<ActiveEnemy> = stage.enemies.mapIndexed { idx, sp ->
        val scaledHp = (sp.kind.baseHp * enemyHpScale).toInt().coerceAtLeast(10)
        val scaledDmg = (sp.kind.baseDamage * enemyDmgScale).toInt().coerceAtLeast(4)
        ActiveEnemy(
            id = idx + 1,
            kind = sp.kind,
            homeX = sp.x,
            homeY = if (sp.kind == EnemyKind.SPIDER) sp.ceilingY else sp.y,
            patrolHalfRange = sp.patrolHalfRange,
            x = sp.x,
            y = if (sp.kind == EnemyKind.SPIDER) sp.ceilingY else sp.y,
            hp = scaledHp,
            maxHp = scaledHp,
            damage = scaledDmg
        )
    }.toMutableList()

    val projectiles = mutableListOf<ActiveProjectile>()
    val particles = mutableListOf<SmokeParticle>()
    val afterImages = mutableListOf<AfterImage>()
    val floatingNumbers = mutableListOf<FloatingNumber>()
    var whipVisual: WhipVisual? = null
    var shockwaveX: Float = 0f
    var shockwaveY: Float = 0f
    var shockwaveTimer: Float = 0f
    var shockwaveColor: Color = Color(0xFFD4A359)

    // Shadow-Blade Soul Extraction (sealed inside the sword until the final Shadow Altar summoning!)
    val soulOrbs = mutableListOf<SoulExtractOrb>()
    val phantomEchoes = mutableListOf<PhantomSoulEcho>()
    var swordAbsorbTimer: Float = 0f
    var swordAbsorbScale: Float = 1f
    private val capturedPool = save.capturedShadows.toMutableMap()
    private val newlyCaptured = mutableMapOf<EnemyKind, Int>()
    val totalStoredShadows: Int get() = capturedPool.values.sum()

    var soulAbsorbPoseTimer: Float = 0f

    fun swordTipX(): Float = if (heroAnim == HeroAnim.ABSORB) {
        heroX + (if (heroFacingRight) 20f else -20f)
    } else {
        heroX + (if (heroFacingRight) 46f else -46f)
    }

    fun swordTipY(): Float = if (heroAnim == HeroAnim.ABSORB) {
        heroY - HERO_H * 1.56f
    } else {
        heroY - HERO_H * 0.62f
    }

    // Hero's OWN living Shadow Twin — strictly single charge (1/1 max); must be used before refill starts!
    var shadowTwin: ActiveShadowTwin? = null
    var shadowTwinMaxLife: Float = save.shadowTwinDurationSec
    var shadowTwinPowerMult: Float = save.shadowTwinPowerMult
    var shadowTwinCharges: Int = 1
    var shadowTwinCooldownTimer: Float = 0f
    val shadowTwinMaxCooldown: Float = SHADOW_TWIN_COOLDOWN
    val isShadowTwinReady: Boolean get() = shadowTwin == null && shadowTwinCharges >= 1 && shadowTwinCooldownTimer <= 0f
    val isShadowTwinActive: Boolean get() = shadowTwin != null

    // Tracking rewards
    var expGained: Int = 0
    var shardsGained: Int = 0
    private val newlyOpenedChests = mutableSetOf<String>()
    var result: StageResult? = null
    var bossDefeated: Boolean = !stage.isBossStage

    var equippedTrinket: ShadowTrinket? = save.equippedTrinket

    // Swordigo-style mid-stage Checkpoint Rune for long rolling-terrain exploration stages
    val hasCheckpoint: Boolean = stage.worldWidth >= 2200f && !stage.isBossStage && !stage.hasPitHazard
    val checkpointX: Float = stage.worldWidth * 0.50f
    val checkpointY: Float = stage.groundYAt(checkpointX)
    var checkpointActivated: Boolean = false
    var checkpointReviveUsed: Boolean = false

    // Last safe grounded spot for pit respawn
    private var safeX: Float = 150f
    private var safeY: Float = stage.groundYAt(150f)

    private fun maxJumps(): Int = if (RelicWeapon.HELM in unlockedRelics) 2 else 1

    fun syncUpgrades(save: SaveState) {
        val hpBonus = save.maxHp - heroMaxHp
        heroMaxHp = save.maxHp
        heroHp = (heroHp + hpBonus.coerceAtLeast(0)).coerceAtMost(heroMaxHp)
        heroMaxShadow = save.maxShadow
        heroShadow = heroShadow.coerceAtMost(heroMaxShadow)
        heroSwordDamage = save.swordDamage
        heroArmorDamageMult = save.armorDamageMult
        shadowTwinMaxLife = save.shadowTwinDurationSec
        shadowTwinPowerMult = save.shadowTwinPowerMult
        unlockedRelics = save.unlockedRelics
        equippedTrinket = save.equippedTrinket
        if (activeRelic == null) activeRelic = save.unlockedRelics.firstOrNull()
    }

    fun cycleRelic() {
        val owned = RelicWeapon.entries.filter { it in unlockedRelics }
        if (owned.isEmpty()) return
        val cur = owned.indexOf(activeRelic)
        activeRelic = owned[(cur + 1) % owned.size]
        showBanner("سلاح فعال: ${activeRelic!!.nameFa}", 2.1f)
        sfx?.playClick()
    }

    fun showBanner(text: String, duration: Float = 2.6f) {
        bannerText = text
        bannerTimer = duration
    }

    fun step(rawDt: Float, input: InputControls, viewAspect: Float) {
        if (result != null) {
            input.clearOneShots()
            return
        }
        val dt = rawDt.coerceIn(0f, 0.04f)
        time += dt

        if (bannerTimer > 0f) bannerTimer = (bannerTimer - dt).coerceAtLeast(0f)
        if (shakeTimer > 0f) shakeTimer = (shakeTimer - dt).coerceAtLeast(0f)
        if (shockwaveTimer > 0f) shockwaveTimer = (shockwaveTimer - dt).coerceAtLeast(0f)
        if (slashArcTimer > 0f) slashArcTimer = (slashArcTimer - dt).coerceAtLeast(0f)
        if (screenFlashTimer > 0f) screenFlashTimer = (screenFlashTimer - dt).coerceAtLeast(0f)
        if (bossIntroTimer > 0f) bossIntroTimer = (bossIntroTimer - dt).coerceAtLeast(0f)
        val sit = shadowSlashes.iterator()
        while (sit.hasNext()) {
            val sl = sit.next()
            sl.life -= dt
            if (sl.life <= 0f) sit.remove()
        }
        whipVisual?.let {
            it.timer -= dt
            if (it.timer <= 0f) whipVisual = null
        }

        if (hitstopTimer > 0f) {
            hitstopTimer = (hitstopTimer - dt).coerceAtLeast(0f)
            updateParticles(dt * 0.35f)
            input.clearOneShots()
            return
        }

        // Update horizontal & vertical moving platforms
        for (p in platforms) {
            p.prevX = p.x
            p.prevY = p.y
            if (p.def.movingAmpY > 0.1f) {
                p.y = p.def.y + sin(time * p.def.movingSpeed + p.def.x * 0.01f) * p.def.movingAmpY
            }
            if (p.def.movingAmpX > 0.1f) {
                p.x = p.def.x + sin(time * p.def.movingSpeed + p.def.y * 0.01f) * p.def.movingAmpX
            }
        }
        for (sw in switches) {
            if (sw.pulseTimer > 0f) sw.pulseTimer = (sw.pulseTimer - dt).coerceAtLeast(0f)
            if (sw.activated && sw.timedSeconds > 0f) {
                val gateOpen = gates.firstOrNull { it.id == sw.targetGateId }?.opened == true
                if (!gateOpen) {
                    sw.remainTimer -= dt
                    if (sw.remainTimer <= 0f) {
                        sw.activated = false
                        sw.remainTimer = 0f
                        showBanner("زمان کلید کریستالی تمام شد!", 1.8f)
                    }
                }
            }
        }
        for (ped in pedestals) {
            if (ped.glowTimer > 0f) ped.glowTimer = (ped.glowTimer - dt).coerceAtLeast(0f)
        }
        if (swordAbsorbTimer > 0f) swordAbsorbTimer = (swordAbsorbTimer - dt).coerceAtLeast(0f)

        // Passive shadow energy regeneration
        heroShadow = (heroShadow + 9.5f * dt).coerceAtMost(heroMaxShadow)

        // Timers
        if (attackCooldown > 0f) attackCooldown -= dt
        if (comboWindowTimer > 0f) comboWindowTimer -= dt else attackComboStep = 0
        if (dashCooldownTimer > 0f) dashCooldownTimer -= dt
        if (relicCooldownTimer > 0f) relicCooldownTimer -= dt
        if (waveCooldownTimer > 0f) waveCooldownTimer -= dt
        // Strict 1-charge rule: refill runs ONLY when charges == 0 and twin is finished, and stops once full at 1/1
        if (shadowTwin == null && shadowTwinCharges < 1 && shadowTwinCooldownTimer > 0f) {
            shadowTwinCooldownTimer = (shadowTwinCooldownTimer - dt).coerceAtLeast(0f)
            if (shadowTwinCooldownTimer <= 0f) {
                shadowTwinCooldownTimer = 0f
                shadowTwinCharges = 1
            }
        }
        if (invulnTimer > 0f) invulnTimer -= dt
        if (hurtFlashTimer > 0f) hurtFlashTimer -= dt
        if (parryWindowTimer > 0f) parryWindowTimer -= dt
        if (comboDecayTimer > 0f) comboDecayTimer -= dt else comboCount = 0

        handleHeroInput(dt, input)
        updateHeroPhysics(dt)
        updateHeroAttacks()
        updateEnemies(dt)
        updateShadowTwin(dt)
        updateSoulOrbs(dt)
        updateProjectiles(dt)
        updateHazardsAndPedestals(dt)
        updateGatesAndChests(dt)
        updateParticles(dt)
        updateAmbientSmoke()
        checkPortalExit()

        // Smooth camera follow clamped to world bounds
        val viewWidth = VIRTUAL_HEIGHT * viewAspect.coerceIn(1.2f, 2.6f)
        val targetCam = (heroX - viewWidth * 0.38f).coerceIn(0f, (stage.worldWidth - viewWidth).coerceAtLeast(0f))
        cameraX += (targetCam - cameraX) * (dt * 8.5f).coerceAtMost(1f)

        input.clearOneShots()
    }

    private fun handleHeroInput(dt: Float, input: InputControls) {
        // Potion heal
        if (input.healPressed) {
            if (heroPotions > 0 && heroHp < heroMaxHp) {
                heroPotions--
                potionsUsed++
                val heal = (heroMaxHp * 0.55f).toInt().coerceAtLeast(45)
                heroHp = (heroHp + heal).coerceAtMost(heroMaxHp)
                spawnFloating("+${PersianDigits.format(heal)}", heroX, heroY - HERO_H - 12f, Color(0xFF4ADE80), big = true)
                sfx?.playChest()
            } else if (heroPotions == 0) {
                showBanner("معجونی نداری! از فروشگاه دهکده بخر.", 2.0f)
            }
        }

        // Jump buffer
        if (input.jumpPressed) jumpBufferTimer = 0.13f
        else if (jumpBufferTimer > 0f) jumpBufferTimer -= dt

        // Guard & tight timed parry window (hardcore timing)
        val wasGuarding = isGuarding
        isGuarding = input.guard && dashTimer <= 0f && attackTimer <= 0f
        if (isGuarding && !wasGuarding) {
            parryWindowTimer = 0.18f
        }
        // Downward joystick crouch / ready stance (ducks under high projectiles, lowers posture)
        isCrouching = input.crouch && onGround && dashTimer <= 0f && attackTimer <= 0f && !isGuarding

        // Shadow Dash (with air-dash allowed when Helm of Winds is owned)
        if (input.dashPressed && dashCooldownTimer <= 0f && dashTimer <= 0f) {
            val canAirDash = onGround || (RelicWeapon.HELM in unlockedRelics && !airDashUsed)
            if (canAirDash) {
                dashTimer = DASH_DURATION
                dashCooldownTimer = DASH_COOLDOWN
                invulnTimer = invulnTimer.coerceAtLeast(DASH_DURATION + 0.08f)
                if (!onGround) airDashUsed = true
                val dir = when {
                    input.right -> 1f
                    input.left -> -1f
                    else -> if (heroFacingRight) 1f else -1f
                }
                heroFacingRight = dir > 0f
                heroVx = dir * DASH_SPEED
                heroVy = 0f
                attackTimer = 0f
                spawnShadowBurst(heroX, heroY - HERO_H * 0.5f, 12)
                sfx?.playDash()
            }
        }

        // Manifest the hero's OWN living Shadow Twin to fight alongside him for a limited time
        if (input.summonPressed) {
            triggerShadowTwin()
        }

        // Primary 3-hit Shadow Sword combo
        if (input.attackPressed && attackCooldown <= 0f && dashTimer <= 0f) {
            isGuarding = false
            attackComboStep = if (comboWindowTimer > 0f) (attackComboStep % 3) + 1 else 1
            comboWindowTimer = 0.72f
            attackDurationMax = if (attackComboStep == 3) 0.27f else 0.19f
            attackTimer = attackDurationMax
            attackCooldown = if (attackComboStep == 3) 0.31f else 0.18f
            attackHitDone = false
            slashArcMax = if (attackComboStep == 3) 0.28f else 0.20f
            slashArcTimer = slashArcMax
            slashArcStep = attackComboStep
            slashArcFacingRight = heroFacingRight
            val dir = if (heroFacingRight) 1f else -1f
            heroVx = dir * (if (attackComboStep == 3) 210f else 115f)
            if (attackComboStep == 3) {
                sfx?.playHeavySlash()
                // Finisher releases a short ink-black crescent wave!
                projectiles += ActiveProjectile(
                    kind = ProjectileKind.SHADOW_WAVE,
                    fromPlayer = true,
                    x = heroX + dir * 42f,
                    y = heroY - HERO_H * 0.55f,
                    vx = dir * 610f,
                    vy = 0f,
                    radius = 28f,
                    damage = (heroSwordDamage * 0.85f).toInt(),
                    life = 0.36f,
                    color = Color(0xFF0A0A0E)
                )
            } else {
                sfx?.playSlash()
            }
        }

        // Dedicated Shadow Wave special (available from second 1!)
        if (input.shadowWavePressed && waveCooldownTimer <= 0f && dashTimer <= 0f) {
            if (heroShadow >= SHADOW_WAVE_COST) {
                heroShadow -= SHADOW_WAVE_COST
                waveCooldownTimer = 0.85f
                attackDurationMax = 0.24f
                attackTimer = 0.24f
                attackComboStep = 3
                attackHitDone = true
                val dir = if (heroFacingRight) 1f else -1f
                projectiles += ActiveProjectile(
                    kind = ProjectileKind.SHADOW_WAVE,
                    fromPlayer = true,
                    x = heroX + dir * 48f,
                    y = heroY - HERO_H * 0.54f,
                    vx = dir * 700f,
                    vy = 0f,
                    radius = 38f,
                    damage = (heroSwordDamage * 1.45f).toInt(),
                    life = 0.72f,
                    color = Color(0xFF060608)
                )
                spawnShadowBurst(heroX + dir * 32f, heroY - HERO_H * 0.54f, 14)
                triggerShake(0.14f, 6f)
                sfx?.playHeavySlash()
            } else {
                showBanner("انرژی سایه کافی نیست!", 1.4f)
            }
        }

        // Active Legendary Tianshang Relic Skill
        if (input.relicPressed && relicCooldownTimer <= 0f && dashTimer <= 0f) {
            val relic = activeRelic
            if (relic == null) {
                showBanner("هنوز سلاح افسانه‌ای پیدا نکرده‌ای — باس فصل ۱ را شکست بده!", 2.2f)
            } else if (heroShadow < relic.shadowCost) {
                showBanner("انرژی سایه برای ${relic.nameFa} کافی نیست!", 1.4f)
            } else {
                triggerRelicSkill(relic)
            }
        }

        // Horizontal movement with continuous hold-to-sprint speed boost
        if (dashTimer > 0f) {
            dashTimer -= dt
            sprintHoldTimer = 0f
            if (rng.nextFloat() < 0.7f) {
                afterImages += AfterImage(heroX, heroY, heroFacingRight, HeroAnim.DASH, 0.58f)
            }
        } else if (attackTimer > 0f) {
            attackTimer -= dt
            sprintHoldTimer = 0f
            heroVx *= (1f - 9f * dt).coerceAtLeast(0f)
        } else if (isCrouching) {
            sprintHoldTimer = 0f
            lastSprintDir = 0
            heroVx *= (1f - 20f * dt).coerceAtLeast(0f)
            if (abs(heroVx) < 8f) heroVx = 0f
        } else {
            val moveDir = when {
                abs(input.moveAxis) > 0.08f -> input.moveAxis.coerceIn(-1f, 1f)
                else -> (if (input.right) 1f else 0f) - (if (input.left) 1f else 0f)
            }
            val dirSign = when {
                moveDir > 0.65f -> 1
                moveDir < -0.65f -> -1
                else -> 0
            }
            if (dirSign != 0 && dirSign == lastSprintDir && !isGuarding) {
                sprintHoldTimer = (sprintHoldTimer + dt).coerceAtMost(2.2f)
            } else {
                sprintHoldTimer = 0f
                lastSprintDir = dirSign
            }
            // Gently gain up to +26% momentum after holding left/right continuously for 0.85s
            val sprintFrac = ((sprintHoldTimer - 0.85f) / 0.90f).coerceIn(0f, 1f)
            val sprintMult = 1f + sprintFrac * 0.26f
            val trinketSpeedMult = if (equippedTrinket == ShadowTrinket.WIND_FEATHER) 1.14f else 1f
            val speedMult = (if (isGuarding) 0.30f else sprintMult) * trinketSpeedMult
            if (abs(moveDir) > 0.05f) {
                heroFacingRight = moveDir > 0f
                heroVx = moveDir * HERO_SPEED * speedMult
                if (sprintFrac > 0.45f && onGround && rng.nextFloat() < 0.28f && particles.size < 130) {
                    particles += SmokeParticle(
                        x = heroX + (if (heroFacingRight) -18f else 18f),
                        y = heroY - 5f,
                        vx = -heroVx * 0.22f,
                        vy = -12f - rng.nextFloat() * 18f,
                        radius = 3.2f + rng.nextFloat() * 2.5f,
                        life = 0.22f,
                        maxLife = 0.22f,
                        color = Color(0xFFCBD5E1)
                    )
                }
            } else {
                heroVx *= (1f - 16f * dt).coerceAtLeast(0f)
                if (abs(heroVx) < 8f) heroVx = 0f
            }
        }

        // Jump execution (coyote time + double jump with Helm of Winds)
        if (jumpBufferTimer > 0f && dashTimer <= 0f) {
            if (coyoteTimer > 0f || jumpsRemaining > 0) {
                val isDouble = coyoteTimer <= 0f
                heroVy = if (isDouble) JUMP_VEL * 0.94f else JUMP_VEL
                onGround = false
                onRollingTerrain = false
                coyoteTimer = 0f
                jumpBufferTimer = 0f
                jumpsRemaining = (jumpsRemaining - 1).coerceAtLeast(0)
                if (isDouble) {
                    spawnRingParticles(heroX, heroY - 12f, Color(0xFFE2E8F0), 10)
                } else {
                    spawnShadowBurst(heroX, heroY - 4f, 5)
                }
                sfx?.playJump()
            }
        }

        // Advance smooth 6-frame run cycle proportional to actual speed & emit footstep dust puffs
        val speedRatio = (abs(heroVx) / HERO_SPEED).coerceIn(0f, 1.3f)
        if (onGround && abs(heroVx) > 26f && dashTimer <= 0f && attackTimer <= 0f) {
            runCycle += dt * (4.2f + speedRatio * 5.8f)
            val stepIdx = (runCycle.toInt() % RUN_SEQUENCE.size + RUN_SEQUENCE.size) % RUN_SEQUENCE.size
            if (stepIdx != lastRunStepIdx) {
                lastRunStepIdx = stepIdx
                if ((stepIdx == 0 || stepIdx == 3) && particles.size < 130) {
                    val puffCol = when (stage.style) {
                        game.shadowknight.ir.data.PlatformStyle.STONE_CHINA -> Color(0xFF4D7C0F)
                        game.shadowknight.ir.data.PlatformStyle.SANDSTONE_INDIA -> Color(0xFFD4A359)
                        game.shadowknight.ir.data.PlatformStyle.BASALT_VOLCANO -> Color(0xFFEA580C)
                        else -> Color(0xFF94A3B8)
                    }
                    particles += SmokeParticle(
                        x = heroX + (if (heroFacingRight) -10f else 10f),
                        y = heroY - 3f,
                        vx = -heroVx * 0.16f + (rng.nextFloat() - 0.5f) * 40f,
                        vy = -22f - rng.nextFloat() * 28f,
                        radius = 3.5f + rng.nextFloat() * 3.5f,
                        life = 0.28f,
                        maxLife = 0.28f,
                        color = puffCol
                    )
                }
            }
        } else if (!onGround || abs(heroVx) <= 26f) {
            lastRunStepIdx = -1
        }

        if (soulAbsorbPoseTimer > 0f) soulAbsorbPoseTimer = (soulAbsorbPoseTimer - dt).coerceAtLeast(0f)

        // Pure frame-by-frame illustrated animation selection (ZERO code scaling/rotation/squashing)
        heroAnim = when {
            dashTimer > 0f -> {
                if (dashTimer > DASH_DURATION * 0.52f) HeroAnim.DASH else HeroAnim.DASH2
            }
            attackTimer > 0f -> {
                val p = 1f - (attackTimer / attackDurationMax.coerceAtLeast(0.01f)).coerceIn(0f, 1f)
                when (attackComboStep) {
                    2 -> if (p < 0.48f) HeroAnim.SLASH2 else HeroAnim.SLASH2B
                    3 -> if (p < 0.44f) HeroAnim.SLASH3A else HeroAnim.SLASH3B
                    else -> if (p < 0.48f) HeroAnim.SLASH1 else HeroAnim.SLASH1B
                }
            }
            isCrouching -> if (((time * 4.5f).toInt() and 1) == 0) HeroAnim.CROUCH1 else HeroAnim.CROUCH2
            isGuarding -> if (((time * 5.0f).toInt() and 1) == 0) HeroAnim.GUARD else HeroAnim.GUARD2
            !onGround -> when {
                heroVy < -430f -> HeroAnim.JUMP1
                heroVy < -115f -> HeroAnim.JUMP2
                heroVy <= 115f -> HeroAnim.JUMP3
                else -> HeroAnim.FALL1
            }
            abs(heroVx) > 36f -> {
                sfx?.playFootstep()
                val idx = (runCycle.toInt() % RUN_SEQUENCE.size + RUN_SEQUENCE.size) % RUN_SEQUENCE.size
                RUN_SEQUENCE[idx]
            }
            soulAbsorbPoseTimer > 0f || phantomEchoes.isNotEmpty() -> when (((time * 7.5f).toInt() % 3)) {
                0 -> HeroAnim.ABSORB
                1 -> HeroAnim.ABSORB2
                else -> HeroAnim.ABSORB3
            }
            else -> IDLE_SEQUENCE[((time * 4.2f).toInt() % IDLE_SEQUENCE.size + IDLE_SEQUENCE.size) % IDLE_SEQUENCE.size]
        }
    }

    private fun triggerRelicSkill(relic: RelicWeapon) {
        heroShadow -= relic.shadowCost
        relicCooldownTimer = relic.cooldownSec
        val dir = if (heroFacingRight) 1f else -1f
        sfx?.playRelic(relic)

        when (relic) {
            RelicWeapon.GAUNTLET -> {
                attackDurationMax = 0.28f
                attackTimer = 0.28f
                attackComboStep = 3
                attackHitDone = true
                shockwaveX = heroX + dir * 56f
                shockwaveY = heroY
                shockwaveColor = relic.accent
                shockwaveTimer = 0.42f
                triggerShake(0.26f, 12f)
                spawnRingParticles(shockwaveX, heroY - 14f, relic.accent, 18)
                // Break nearby cracked walls
                for (g in gates) {
                    if (!g.opened && g.kind == GateKind.CRACKED_WALL && abs((g.x + g.width * 0.5f) - heroX) < 190f && abs((g.y + g.height) - heroY) < 110f) {
                        g.opened = true
                        spawnRingParticles(g.x + g.width * 0.5f, g.y + g.height * 0.5f, relic.accent, 22)
                        showBanner("دیوار سنگی با دستکش وُگائو خرد شد!", 2.4f)
                        sfx?.playChest()
                    }
                }
                // Heavy AoE earth smash damage
                for (e in enemies) {
                    if (e.alive && abs(e.x - shockwaveX) < 195f && abs(e.y - heroY) < 110f) {
                        damageEnemy(e, (heroSwordDamage * 1.9f).toInt(), dir * 320f, isCrit = true, accent = relic.accent)
                    }
                }
            }

            RelicWeapon.WHIP -> {
                attackDurationMax = 0.24f
                attackTimer = 0.24f
                attackComboStep = 1
                attackHitDone = true
                val reach = 270f
                whipVisual = WhipVisual(heroX + dir * 24f, heroY - HERO_H * 0.55f, dir, reach, 0.26f)
                triggerShake(0.14f, 6f)
                for (i in 0..12) {
                    val t = i / 12f
                    particles += SmokeParticle(
                        x = heroX + dir * (30f + reach * t),
                        y = heroY - HERO_H * 0.55f + sin(t * 7f) * 16f,
                        vx = dir * 60f,
                        vy = -45f - rng.nextFloat() * 50f,
                        radius = 7f + rng.nextFloat() * 5f,
                        life = 0.36f,
                        maxLife = 0.36f,
                        color = relic.accent
                    )
                }
                // Burn nearby dark roots
                for (g in gates) {
                    if (!g.opened && g.kind == GateKind.DARK_ROOTS) {
                        val dx = (g.x + g.width * 0.5f) - heroX
                        if (dx * dir > -20f && abs(dx) < reach + 30f && abs((g.y + g.height) - heroY) < 120f) {
                            g.opened = true
                            spawnRingParticles(g.x + g.width * 0.5f, g.y + g.height * 0.5f, relic.accent, 22)
                            showBanner("ریشه‌های تاریک در شعله سوختند!", 2.4f)
                            sfx?.playChest()
                        }
                    }
                }
                // Strike & ignite enemies in front
                for (e in enemies) {
                    if (!e.alive) continue
                    val dx = e.x - heroX
                    if (dx * dir > -10f && abs(dx) < reach + e.kind.width * 0.4f && abs((e.y - e.kind.height * 0.5f) - (heroY - HERO_H * 0.5f)) < 88f) {
                        e.burnTimer = 3.2f
                        e.burnTick = 0.6f
                        damageEnemy(e, (heroSwordDamage * 1.45f).toInt(), dir * 180f, isCrit = false, accent = relic.accent)
                    }
                }
            }

            RelicWeapon.HELM -> {
                heroVy = JUMP_VEL * 0.96f
                onGround = false
                jumpsRemaining = 1
                airDashUsed = false
                shockwaveX = heroX
                shockwaveY = heroY - HERO_H * 0.4f
                shockwaveColor = relic.accent
                shockwaveTimer = 0.35f
                spawnRingParticles(heroX, heroY - HERO_H * 0.4f, relic.accent, 18)
                for (e in enemies) {
                    if (e.alive && hypot(e.x - heroX, e.y - heroY) < 210f) {
                        val push = sign(e.x - heroX).takeIf { it != 0f } ?: dir
                        damageEnemy(e, (heroSwordDamage * 1.15f).toInt(), push * 420f, isCrit = false, accent = relic.accent)
                    }
                }
            }

            RelicWeapon.WHEELS -> {
                attackDurationMax = 0.2f
                attackTimer = 0.2f
                attackComboStep = 1
                attackHitDone = true
                projectiles += ActiveProjectile(
                    kind = ProjectileKind.STORM_WHEEL,
                    fromPlayer = true,
                    x = heroX + dir * 36f,
                    y = heroY - HERO_H * 0.54f,
                    vx = dir * 680f,
                    vy = 0f,
                    radius = 30f,
                    damage = (heroSwordDamage * 1.35f).toInt(),
                    life = 1.45f,
                    color = relic.accent
                )
            }
        }
    }

    private fun updateHeroPhysics(dt: Float) {
        val prevY = heroY
        val wasOnGround = onGround

        if (dashTimer <= 0f) {
            heroVy = (heroVy + GRAVITY * dt).coerceAtMost(1020f)
        }

        heroX = (heroX + heroVx * dt).coerceIn(36f, stage.worldWidth - 36f)

        // Horizontal collision against closed gates
        for (g in gates) {
            if (g.opened) continue
            val overlapsY = heroY > g.y + 8f && (heroY - HERO_H) < g.y + g.height - 8f
            if (overlapsY) {
                val halfW = HERO_W * 0.5f
                if (heroX + halfW > g.x && heroX - halfW < g.x + g.width) {
                    if (heroX < g.x + g.width * 0.5f) heroX = g.x - halfW
                    else heroX = g.x + g.width + halfW
                    g.hitShake = 0.25f
                    showBanner(g.kind.labelFa, 2.2f)
                }
            }
        }

        heroY += heroVy * dt
        val wasOnTerrain = onRollingTerrain
        onGround = false
        onRollingTerrain = false

        // One-way / top-surface platform landing (supports both horizontal & vertical moving lifts!)
        if (heroVy >= 0f) {
            for (p in platforms) {
                val withinX = heroX + HERO_W * 0.36f >= p.x && heroX - HERO_W * 0.36f <= p.x + p.def.width
                if (withinX && prevY <= p.prevY + 16f && heroY >= p.y) {
                    heroY = p.y
                    heroX = (heroX + (p.x - p.prevX)).coerceIn(36f, stage.worldWidth - 36f)
                    heroVy = 0f
                    onGround = true
                    coyoteTimer = 0.11f
                    jumpsRemaining = maxJumps()
                    airDashUsed = false
                    if (!wasOnGround) {
                        sfx?.playLand()
                        spawnShadowBurst(heroX, heroY - 2f, 4)
                    }
                    if (p.def.movingAmpY < 1f && p.def.movingAmpX < 1f && p.def.width >= 200f) {
                        safeX = heroX.coerceIn(p.x + 48f, p.x + p.def.width - 48f)
                        safeY = p.y
                    }
                    break
                }
            }
        }

        // Continuous Swordigo organic rolling hill ground landing & downhill sticky follow!
        if (!onGround && stage.hasContinuousTerrain) {
            val groundAtHero = stage.groundYAt(heroX)
            val stickyDownhill = wasOnTerrain && heroVy >= 0f && abs(heroY - groundAtHero) <= 28f
            if (heroY >= groundAtHero || stickyDownhill) {
                heroY = groundAtHero
                heroVy = 0f
                onGround = true
                onRollingTerrain = true
                coyoteTimer = 0.12f
                jumpsRemaining = maxJumps()
                airDashUsed = false
                safeX = heroX
                safeY = groundAtHero
                if (!wasOnGround) {
                    sfx?.playLand()
                    spawnShadowBurst(heroX, heroY - 2f, 5)
                }
            }
        }

        if (!onGround && coyoteTimer > 0f) coyoteTimer -= dt

        // Pit hazard (Storm Islands & Volcano Temple)
        if (heroY > VIRTUAL_HEIGHT + 120f) {
            if (stage.hasPitHazard) {
                applyHeroDamage(22, 0f, bypassGuard = true)
                if (heroHp > 0) {
                    heroX = safeX
                    heroY = safeY - 8f
                    heroVx = 0f
                    heroVy = -180f
                    invulnTimer = 1.0f
                    spawnShadowBurst(heroX, heroY - 40f, 14)
                }
            } else {
                val gy = stage.groundYAt(heroX)
                heroY = gy
                heroVy = 0f
                onGround = true
                onRollingTerrain = true
            }
        }
    }

    private fun updateHeroAttacks() {
        if (attackTimer <= 0f || attackHitDone) return
        val strikeThreshold = if (attackComboStep == 3) 0.16f else 0.11f
        if (attackTimer > strikeThreshold) return
        attackHitDone = true

        val dir = if (heroFacingRight) 1f else -1f
        val reach = if (attackComboStep == 3) 136f else 112f
        val hitCenterX = heroX + dir * (reach * 0.55f)
        val hitCenterY = heroY - HERO_H * 0.52f
        val dmgMult = when (attackComboStep) {
            2 -> 1.15f
            3 -> 1.55f
            else -> 1.0f
        }
        val flameBonus = if (attackComboStep == 3 && equippedTrinket == ShadowTrinket.FLAME_SIGIL) 1.35f else 1.0f
        val dmg = (heroSwordDamage * dmgMult * flameBonus).toInt()

        var hitAny = false
        for (e in enemies) {
            if (!e.alive) continue
            val ex = e.x
            val ey = e.y - e.kind.height * 0.5f
            if (abs(ex - hitCenterX) <= reach * 0.55f + e.kind.width * 0.45f && abs(ey - hitCenterY) <= 78f + e.kind.height * 0.35f) {
                val isFlameFinisher = attackComboStep == 3 && equippedTrinket == ShadowTrinket.FLAME_SIGIL
                damageEnemy(
                    e,
                    dmg,
                    dir * (if (attackComboStep == 3) 260f else 145f),
                    isCrit = attackComboStep == 3,
                    accent = if (isFlameFinisher) Color(0xFFF97316) else Color(0xFFF8FAFC)
                )
                if (isFlameFinisher) e.burnTimer = maxOf(e.burnTimer, 2.4f)
                hitAny = true
            }
        }

        // Open chests by slashing them too!
        for (c in chests) {
            if (!c.opened && abs(c.x - hitCenterX) < 88f && abs(c.y - heroY) < 76f) {
                openChest(c)
            }
        }

        // Swordigo signature: slice cuttable tall grass, bushes, crates, pots & ember crystals!
        if (strikePropsAndSwitches(hitCenterX, hitCenterY, reach * 0.62f, 84f)) {
            hitAny = true
        }

        // Automatically channel unlocked legendary relic weapons when slashing elemental gates!
        for (g in gates) {
            if (g.opened) continue
            val gx = g.x + g.width * 0.5f
            if (abs(gx - hitCenterX) <= reach * 0.72f + g.width * 0.5f && abs((g.y + g.height) - heroY) < 120f) {
                val req = g.kind.requiredRelic
                if (req != null && req in unlockedRelics) {
                    g.opened = true
                    hitAny = true
                    spawnRingParticles(gx, g.y + g.height * 0.5f, req.accent, 24)
                    showBanner("مانع با ${req.nameFa} درهم شکست!", 2.2f)
                    sfx?.playChest()
                } else if (g.kind != GateKind.RUNE_DOOR) {
                    g.hitShake = 0.25f
                }
            }
        }

        // 3rd heavy combo finisher launches a free Shadow Wave crescent when shadow energy is charged
        if (attackComboStep == 3 && heroShadow >= SHADOW_WAVE_COST) {
            heroShadow -= SHADOW_WAVE_COST
            projectiles += ActiveProjectile(
                x = heroX + dir * 48f,
                y = heroY - HERO_H * 0.55f,
                vx = dir * 680f,
                vy = 0f,
                damage = (heroSwordDamage * 1.15f).toInt(),
                fromPlayer = true,
                kind = ProjectileKind.SHADOW_WAVE,
                color = Color(0xFFF8FAFC),
                radius = 28f,
                life = 0.85f
            )
        }

        if (hitAny) {
            heroShadow = (heroShadow + 9f).coerceAtMost(heroMaxShadow)
            hitstopTimer = if (attackComboStep == 3) 0.062f else 0.036f
            triggerShake(if (attackComboStep == 3) 0.18f else 0.10f, if (attackComboStep == 3) 9f else 4.5f)
            sfx?.playHit()
        }
    }

    private fun strikePropsAndSwitches(cx: Float, cy: Float, rx: Float, ry: Float): Boolean {
        var struck = false
        for (pr in props) {
            if (pr.broken) continue
            if (abs(pr.x - cx) <= rx + 26f && abs((pr.y - 24f) - cy) <= ry + 26f) {
                pr.broken = true
                struck = true
                val shardGain = pr.shardDrop
                shardsGained += shardGain
                expGained += pr.expDrop
                val leafColor = when (pr.kind) {
                    BreakableKind.TALL_GRASS -> Color(0xFF22C55E)
                    BreakableKind.BUSH -> Color(0xFF15803D)
                    BreakableKind.WOOD_CRATE -> Color(0xFFB45309)
                    BreakableKind.CLAY_POT -> Color(0xFFD97706)
                    BreakableKind.EMBER_CRYSTAL -> Color(0xFFF97316)
                }
                for (i in 0 until 7) {
                    if (particles.size < 145) {
                        particles += SmokeParticle(
                            x = pr.x + (rng.nextFloat() - 0.5f) * 24f,
                            y = pr.y - 10f - rng.nextFloat() * 28f,
                            vx = (rng.nextFloat() - 0.5f) * 210f,
                            vy = -90f - rng.nextFloat() * 140f,
                            radius = 4f + rng.nextFloat() * 4f,
                            life = 0.44f,
                            maxLife = 0.44f,
                            color = leafColor
                        )
                    }
                }
                // Occasional Swordigo heart orb drop from sliced grass/pots!
                if (heroHp < heroMaxHp && rng.nextFloat() < 0.22f) {
                    val heal = (heroMaxHp * 0.10f).toInt().coerceAtLeast(12)
                    heroHp = (heroHp + heal).coerceAtMost(heroMaxHp)
                    spawnFloating("+${PersianDigits.format(heal)} ❤", pr.x, pr.y - 46f, Color(0xFF22C55E), big = false)
                } else {
                    spawnFloating("+${PersianDigits.format(shardGain)}", pr.x, pr.y - 42f, Color(0xFFEAB308), big = false)
                }
            }
        }
        for (sw in switches) {
            if (sw.activated) continue
            if (abs(sw.x - cx) <= rx + 34f && abs(sw.y - cy) <= ry + 34f) {
                activateSwitch(sw)
                struck = true
            }
        }
        return struck
    }

    private fun activateSwitch(sw: ActiveSwitch) {
        sw.activated = true
        sw.pulseTimer = 0.8f
        if (sw.timedSeconds > 0f) sw.remainTimer = sw.timedSeconds
        spawnRingParticles(sw.x, sw.y, Color(0xFF22C55E), 20)
        val linked = switches.filter { it.targetGateId == sw.targetGateId }
        val allActive = linked.all { it.activated }
        val target = gates.firstOrNull { it.id == sw.targetGateId }
        if (allActive && target != null && !target.opened) {
            target.opened = true
            spawnRingParticles(target.x + target.width * 0.5f, target.y + target.height * 0.5f, Color(0xFFF8FAFC), 26)
            triggerShake(0.24f, 9f)
            showBanner("درِ سنگی باز شد!", 2.4f)
            sfx?.playChest()
        } else if (!allActive) {
            val left = linked.count { !it.activated }
            showBanner("کلید فعال شد! ${PersianDigits.format(left)} کلید دیگر باقی مانده", 2.1f)
            sfx?.playParry()
        }
    }

    private fun tryReactiveEnemyDodgeOrGuard(e: ActiveEnemy, amount: Int, knockVx: Float, isCrit: Boolean): Boolean {
        if (!e.alive || knockVx == 0f) return false
        if (e.dodgeInvulnTimer > 0f || e.state == EnemyState.DODGE) {
            spawnFloating("جاخالی!", e.x, e.y - e.kind.height - 16f, Color(0xFFE2E8F0), big = false)
            return true
        }
        val canDodge = e.dodgeCooldown <= 0f && e.state != EnemyState.ATTACK && e.state != EnemyState.HURT
        if (canDodge) {
            val dodgeChance = when (e.kind) {
                EnemyKind.ASSASSIN -> if (isCrit) 0.35f else 0.54f
                EnemyKind.MAGE -> if (isCrit) 0.30f else 0.48f
                EnemyKind.BAT -> if (isCrit) 0.28f else 0.42f
                EnemyKind.GUARD -> if (isCrit) 0.20f else 0.36f
                EnemyKind.BOSS_KLAUS,
                EnemyKind.BOSS_RUKHMINI,
                EnemyKind.BOSS_KYLE,
                EnemyKind.BOSS_ALFRED -> {
                    val base = if (e.phaseTwo) 0.50f else 0.38f
                    if (isCrit) base * 0.55f else base
                }
                else -> 0f
            }
            if (dodgeChance > 0f && rng.nextFloat() < dodgeChance) {
                val cd = when {
                    e.kind == EnemyKind.ASSASSIN -> 2.4f
                    e.kind.isBoss && e.phaseTwo -> 2.4f
                    e.kind.isBoss -> 3.2f
                    else -> 3.0f
                }
                triggerEnemyDodge(e, cd)
                return true
            }
        }
        return false
    }

    private fun triggerEnemyDodge(e: ActiveEnemy, cooldown: Float) {
        val away = if (heroX >= e.x) -1f else 1f
        val dir = if (e.kind == EnemyKind.ASSASSIN && rng.nextFloat() < 0.45f) -away else away
        e.dodgeDir = dir
        e.dodgeCooldown = cooldown
        e.dodgeInvulnTimer = 0.30f
        e.state = EnemyState.DODGE
        e.stateTimer = 0.34f
        e.facingRight = heroX > e.x
        when (e.kind) {
            EnemyKind.BAT -> {
                e.vx = dir * 320f
                e.vy = -240f
            }
            EnemyKind.ASSASSIN, EnemyKind.BOSS_RUKHMINI -> {
                e.vx = dir * 430f
                e.vy = -260f
            }
            EnemyKind.MAGE, EnemyKind.BOSS_KYLE -> {
                spawnShadowBurst(e.x, e.y - e.kind.height * 0.5f, 10)
                e.vx = dir * 390f
            }
            else -> {
                e.vx = dir * 310f
            }
        }
        spawnShadowBurst(e.x, e.y - 18f, 8)
        spawnFloating("جاخالی!", e.x, e.y - e.kind.height - 18f, Color(0xFFF8FAFC), big = false)
        sfx?.playDash()
    }

    private fun damageEnemy(
        e: ActiveEnemy,
        amount: Int,
        knockVx: Float,
        isCrit: Boolean = false,
        accent: Color = Color(0xFFF8FAFC)
    ) {
        if (!e.alive) return
        if (tryReactiveEnemyDodgeOrGuard(e, amount, knockVx, isCrit)) return

        // Tactical frontal shield-guard for BRUTE colossus & disciplined GUARDS!
        if (e.kind == EnemyKind.BRUTE && e.shieldBrokenTimer <= 0f && e.state != EnemyState.ATTACK && e.state != EnemyState.COOLDOWN) {
            val hitFromFront = (heroX > e.x && e.facingRight) || (heroX < e.x && !e.facingRight)
            if (hitFromFront) {
                if (isCrit) {
                    e.shieldBrokenTimer = 3.0f
                    spawnRingParticles(e.x, e.y - e.kind.height * 0.55f, Color(0xFFF8FAFC), 18)
                    spawnFloating("سپر شکست!", e.x, e.y - e.kind.height - 28f, Color(0xFFEAB308), big = true)
                    triggerShake(0.22f, 10f)
                    sfx?.playParry()
                } else {
                    val chip = (amount * 0.14f).toInt().coerceAtLeast(2)
                    e.hp = (e.hp - chip).coerceAtLeast(1)
                    e.vx = knockVx * 0.2f
                    spawnRingParticles(e.x + (if (e.facingRight) 36f else -36f), e.y - e.kind.height * 0.5f, Color(0xFFCBD5E1), 8)
                    spawnFloating("دفع سپر!", e.x, e.y - e.kind.height - 14f, Color(0xFFCBD5E1), big = false)
                    sfx?.playParry()
                    return
                }
            }
        }
        var adjustedAmount = amount
        if (e.kind == EnemyKind.GUARD && !isCrit && knockVx != 0f && e.state != EnemyState.ATTACK && e.state != EnemyState.COOLDOWN && e.specialCd <= 0f) {
            val hitFromFront = (heroX > e.x && e.facingRight) || (heroX < e.x && !e.facingRight)
            if (hitFromFront && rng.nextFloat() < 0.42f) {
                e.specialCd = 2.6f
                adjustedAmount = (amount * 0.42f).toInt().coerceAtLeast(4)
                spawnRingParticles(e.x + (if (e.facingRight) 26f else -26f), e.y - e.kind.height * 0.55f, Color(0xFFCBD5E1), 9)
                spawnFloating("دفاع دشمن!", e.x, e.y - e.kind.height - 16f, Color(0xFFCBD5E1), big = false)
                sfx?.playShieldBlock()
            }
        }

        e.hp -= adjustedAmount
        e.hurtFlash = 0.16f
        e.vx = if (e.kind.isBoss || e.kind == EnemyKind.BRUTE) knockVx * 0.25f else knockVx * 0.78f
        comboCount++
        comboDecayTimer = 2.6f
        spawnFloating(
            text = PersianDigits.format(adjustedAmount) + if (isCrit) "!" else "",
            x = e.x + rng.nextFloat() * 24f - 12f,
            y = e.y - e.kind.height - 6f,
            color = if (isCrit) Color(0xFFEAB308) else accent,
            big = isCrit
        )
        spawnShadowBurst(e.x, e.y - e.kind.height * 0.5f, if (isCrit) 14 else 7)

        if (e.kind.isBoss && !e.phaseTwo && e.hp > 0 && e.hp <= e.maxHp * 0.55f) {
            e.phaseTwo = true
            showBanner("${e.kind.nameFa} خشمگین شد! (فاز ۲)", 2.6f)
            triggerShake(0.28f, 11f)
            triggerScreenFlash(Color(0x99DC2626), 0.24f)
            spawnRingParticles(e.x, e.y - e.kind.height * 0.5f, Color(0xFFF8FAFC), 20)
        }
        if (e.kind.isBoss && !e.phaseThree && e.hp > 0 && e.hp <= e.maxHp * 0.25f) {
            e.phaseThree = true
            showBanner("${e.kind.nameFa} دیوانه‌وار حمله می‌کند! (فاز پایانی)", 2.8f)
            triggerShake(0.36f, 14f)
            triggerScreenFlash(Color(0xBBDC2626), 0.30f)
            spawnRingParticles(e.x, e.y - e.kind.height * 0.5f, Color(0xFFEF4444), 26)
        }

        if (e.hp <= 0) {
            e.hp = 0
            e.alive = false
            val magnetMult = if (equippedTrinket == ShadowTrinket.SOUL_MAGNET) 1.35f else 1.0f
            val expGain = (e.kind.expReward * rewardScale * magnetMult).toInt().coerceAtLeast(e.kind.expReward)
            val shardGain = (e.kind.shardReward * rewardScale * magnetMult).toInt().coerceAtLeast(e.kind.shardReward)
            expGained += expGain
            shardsGained += shardGain
            // Extract slain enemy's soul straight into the Shadow Sword with rising phantom echo + spiraling wisps!
            capturedPool[e.kind] = (capturedPool[e.kind] ?: 0) + 1
            newlyCaptured[e.kind] = (newlyCaptured[e.kind] ?: 0) + 1
            // Raise the Shadow Sword toward the sky as the defeated foe's actual spirit enters the blade!
            soulAbsorbPoseTimer = maxOf(soulAbsorbPoseTimer, if (e.kind.isBoss) 1.25f else 0.78f)
            phantomEchoes += PhantomSoulEcho(
                kind = e.kind,
                x = e.x,
                y = e.y,
                facingRight = e.facingRight,
                maxAge = if (e.kind.isBoss) 1.38f else 0.96f
            )
            val wispCount = if (e.kind.isBoss) 7 else 4
            for (wi in 0 until wispCount) {
                val spreadAng = (wi - (wispCount - 1) * 0.5f) * 0.68f
                soulOrbs += SoulExtractOrb(
                    kind = e.kind,
                    x = e.x + sin(spreadAng) * 26f,
                    y = e.y - e.kind.height * (0.42f + wi * 0.08f),
                    vx = sin(spreadAng) * 220f + (rng.nextFloat() * 100f - 50f),
                    vy = -250f - wi * 52f - rng.nextFloat() * 65f,
                    delay = 0.06f + wi * 0.09f,
                    scale = if (wi == 0) (if (e.kind.isBoss) 1.65f else 1.22f) else 0.76f + rng.nextFloat() * 0.28f
                )
            }
            hitstopTimer = maxOf(hitstopTimer, if (e.kind.isBoss) 0.14f else 0.055f)
            spawnShadowBurst(e.x, e.y - e.kind.height * 0.5f, if (e.kind.isBoss) 42 else 18)
            spawnFloating("+${PersianDigits.format(shardGain)} روح", e.x, e.y - e.kind.height - 26f, Color(0xFFEAB308))
            sfx?.playSoulAbsorb()
            if (e.kind.isBoss) {
                val allDone = if (stage.realmId == "realm_trials") {
                    enemies.none { it.alive }
                } else {
                    enemies.none { it.alive && it.kind.isBoss }
                }
                if (allDone) bossDefeated = true
                triggerShake(0.48f, 15f)
                triggerScreenFlash(Color(0xCCF8FAFC), 0.38f)
                sfx?.playVictory()
                val relicText = stage.rewardRelic?.let { " — ${it.nameFa}" } ?: ""
                showBanner(
                    if (allDone) "${e.kind.nameFa} به شمشیر پیوست!$relicText"
                    else "${e.kind.nameFa} شکست خورد! دشمنان باقی‌مانده را نابود کن",
                    3.4f
                )
            } else if ((stage.realmId == "realm_tower" || stage.realmId == "realm_trials") && enemies.none { it.alive }) {
                bossDefeated = true
                sfx?.playVictory()
                showBanner("آزمون با پیروزی پاک‌سازی شد! به سوی پورتال برو", 3.2f)
            }
        }
    }

    private fun applyHeroDamage(rawDamage: Int, knockVx: Float, bypassGuard: Boolean = false): Boolean {
        if (invulnTimer > 0f && !bypassGuard) return false
        if (isGuarding && !bypassGuard) {
            if (parryWindowTimer > 0f) {
                // Perfect Parry!
                heroShadow = (heroShadow + 24f).coerceAtMost(heroMaxShadow)
                hitstopTimer = 0.065f
                triggerShake(0.16f, 7f)
                triggerScreenFlash(Color(0xB8F8FAFC), 0.18f)
                spawnFloating("دفع کامل!", heroX, heroY - HERO_H - 18f, Color(0xFFF8FAFC), big = true)
                spawnRingParticles(heroX + (if (heroFacingRight) 28f else -28f), heroY - HERO_H * 0.55f, Color(0xFFF8FAFC), 14)
                sfx?.playParry()
                return false
            }
            val reduced = (rawDamage * 0.30f * heroArmorDamageMult).toInt().coerceAtLeast(2)
            heroHp = (heroHp - reduced).coerceAtLeast(1)
            heroVx = knockVx * 0.45f
            invulnTimer = 0.36f
            spawnFloating("دفاع -${PersianDigits.format(reduced)}", heroX, heroY - HERO_H - 10f, Color(0xFF9CA3AF))
            sfx?.playShieldBlock()
            return true
        }
        val crouchMult = if (isCrouching && !bypassGuard) 0.80f else 1.0f
        val wardMult = if (equippedTrinket == ShadowTrinket.IRON_WARD) 0.80f else 1.0f
        val finalDamage = (rawDamage * crouchMult * wardMult * heroArmorDamageMult).toInt().coerceAtLeast(3)
        heroHp = (heroHp - finalDamage).coerceAtLeast(0)
        heroVx = if (isCrouching) knockVx * 0.65f else knockVx
        invulnTimer = 0.58f
        hurtFlashTimer = 0.25f
        comboCount = 0
        triggerShake(0.22f, 9.5f)
        spawnFloating("-${PersianDigits.format(finalDamage)}", heroX, heroY - HERO_H - 12f, Color(0xFFEF4444), big = true)
        sfx?.playHurt()
        if (heroHp <= 0) {
            if (hasCheckpoint && checkpointActivated && !checkpointReviveUsed) {
                checkpointReviveUsed = true
                heroHp = (heroMaxHp * 0.60f).toInt().coerceAtLeast(40)
                heroX = checkpointX
                heroY = checkpointY
                heroVx = 0f
                heroVy = 0f
                invulnTimer = 2.0f
                triggerScreenFlash(Color(0xAAF8FAFC), 0.35f)
                spawnRingParticles(checkpointX, checkpointY - 48f, Color(0xFFEAB308), 22)
                showBanner("بازگشت در سنگِ نشان!", 2.4f)
                sfx?.playPortal()
                return true
            }
            sfx?.playDefeat()
            result = StageResult(
                victory = false,
                stageId = stage.id,
                expGained = expGained,
                shardsGained = shardsGained,
                potionsUsed = potionsUsed,
                potionsFound = potionsFound,
                newlyOpenedChests = newlyOpenedChests.toSet(),
                rewardRelic = null,
                newlyCapturedShadows = newlyCaptured.toMap()
            )
        }
        return true
    }

    private fun updateEnemies(dt: Float) {
        for (e in enemies) {
            if (!e.alive) continue
            if (e.hurtFlash > 0f) e.hurtFlash -= dt

            // Fire whip burn damage-over-time
            if (e.burnTimer > 0f) {
                e.burnTimer -= dt
                e.burnTick -= dt
                if (e.burnTick <= 0f) {
                    e.burnTick = 0.65f
                    damageEnemy(e, (heroSwordDamage * 0.28f).toInt().coerceAtLeast(6), 0f, accent = Color(0xFFF97316))
                    if (!e.alive) continue
                }
            }

            if (e.shieldBrokenTimer > 0f) e.shieldBrokenTimer = (e.shieldBrokenTimer - dt).coerceAtLeast(0f)
            if (e.specialCd > 0f) e.specialCd = (e.specialCd - dt).coerceAtLeast(0f)
            if (e.dodgeCooldown > 0f) e.dodgeCooldown = (e.dodgeCooldown - dt).coerceAtLeast(0f)
            if (e.dodgeInvulnTimer > 0f) e.dodgeInvulnTimer = (e.dodgeInvulnTimer - dt).coerceAtLeast(0f)

            // Reactive dodge against incoming player projectiles!
            if (e.dodgeCooldown <= 0f && e.state != EnemyState.ATTACK && e.state != EnemyState.DODGE &&
                e.kind != EnemyKind.BRUTE && e.kind != EnemyKind.SPIDER
            ) {
                val threat = projectiles.any {
                    it.fromPlayer &&
                        abs(it.x - e.x) < 165f &&
                        abs(it.y - (e.y - e.kind.height * 0.5f)) < 84f &&
                        ((it.x < e.x && it.vx > 0f) || (it.x > e.x && it.vx < 0f))
                }
                if (threat && rng.nextFloat() < 0.65f) {
                    triggerEnemyDodge(e, if (e.kind.isBoss) 3.0f else 3.2f)
                }
            }

            val dx = heroX - e.x
            val dy = heroY - e.y
            val dist = hypot(dx, dy)
            val speedScale = when {
                e.phaseThree -> 1.62f
                e.phaseTwo -> 1.34f
                else -> 1.0f
            }

            when (e.kind) {
                EnemyKind.BAT -> updateBatAi(e, dt, dx, dy, dist)
                EnemyKind.SPIDER -> updateSpiderAi(e, dt, dx, dist)
                EnemyKind.MAGE -> updateMageAi(e, dt, dx, dist)
                EnemyKind.GUARD -> updateGuardAi(e, dt, dx, dy, dist)
                EnemyKind.ASSASSIN -> updateAssassinAi(e, dt, dx, dy, dist)
                EnemyKind.BRUTE -> updateBruteAi(e, dt, dx, dy, dist)
                EnemyKind.BOSS_KLAUS,
                EnemyKind.BOSS_RUKHMINI,
                EnemyKind.BOSS_KYLE,
                EnemyKind.BOSS_ALFRED -> updateBossAi(e, dt, dx, dy, dist, speedScale)
            }
        }
    }

    /** Shadow-Stalker Assassin: high-speed pursuit, overhead flanking leap, twin-dagger dash, and tactical backstep. */
    private fun updateAssassinAi(e: ActiveEnemy, dt: Float, dx: Float, dy: Float, dist: Float) {
        e.stateTimer -= dt
        val dir = if (dx >= 0f) 1f else -1f
        when (e.state) {
            EnemyState.PATROL -> {
                if (dist < 460f && abs(dy) < 160f) {
                    e.facingRight = dx > 0f
                    if (dist < 220f && e.specialCd <= 0f) {
                        // Overhead flanking leap behind hero!
                        e.state = EnemyState.DROPPING
                        e.vy = -590f
                        e.vx = dir * 360f
                        e.specialCd = 4.2f
                        e.stateTimer = 0.72f
                        spawnShadowBurst(e.x, e.y - 36f, 8)
                    } else if (dist < 175f) {
                        e.state = EnemyState.TELEGRAPH
                        e.stateTimer = 0.36f
                        e.vx = 0f
                    } else {
                        e.vx = dir * 245f
                    }
                } else {
                    e.vx = if (e.facingRight) 128f else -128f
                    if (e.x > e.homeX + e.patrolHalfRange) e.facingRight = false
                    if (e.x < e.homeX - e.patrolHalfRange) e.facingRight = true
                }
            }
            EnemyState.DROPPING -> {
                e.vy += GRAVITY * dt
                e.y += e.vy * dt
                val gy = stage.groundYAt(e.x)
                if (e.y >= gy && e.vy > 0f) {
                    e.y = gy
                    e.vy = 0f
                    e.facingRight = heroX > e.x
                    e.state = EnemyState.TELEGRAPH
                    e.stateTimer = 0.24f
                    e.vx = 0f
                }
            }
            EnemyState.TELEGRAPH -> {
                e.facingRight = dx > 0f
                e.vx *= 0.8f
                if (e.stateTimer <= 0f) {
                    e.state = EnemyState.ATTACK
                    e.stateTimer = 0.38f
                    e.attackDidHit = false
                    e.vx = dir * 480f
                }
            }
            EnemyState.ATTACK -> {
                if (!e.attackDidHit && abs(heroX - e.x) < 66f && abs(heroY - e.y) < 76f) {
                    e.attackDidHit = true
                    applyHeroDamage(e.damage, dir * 240f)
                }
                if (e.stateTimer <= 0f) {
                    // Quick tactical backstep!
                    e.state = EnemyState.COOLDOWN
                    e.stateTimer = 0.58f
                    e.vx = -dir * 260f
                }
            }
            EnemyState.DODGE -> {
                e.vx *= 0.90f
                e.vy += GRAVITY * dt
                e.y += e.vy * dt
                val gy = stage.groundYAt(e.x)
                if (e.y >= gy && e.vy >= 0f) {
                    e.y = gy
                    e.vy = 0f
                }
                if (e.stateTimer <= 0f) {
                    e.facingRight = dx > 0f
                    e.state = EnemyState.TELEGRAPH
                    e.stateTimer = 0.26f
                }
            }
            else -> {
                e.vx *= 0.86f
                if (e.stateTimer <= 0f) e.state = EnemyState.PATROL
            }
        }
        e.x = (e.x + e.vx * dt).coerceIn(e.homeX - e.patrolHalfRange - 150f, e.homeX + e.patrolHalfRange + 150f)
        if (e.state != EnemyState.DROPPING && e.state != EnemyState.DODGE && stage.hasContinuousTerrain && abs(e.y - stage.groundYAt(e.x)) < 68f) {
            e.y = stage.groundYAt(e.x)
        }
    }

    /** Armored Tower-Shield Brute: blocks frontal light hits, executes telegraphed ground-slam shockwaves! */
    private fun updateBruteAi(e: ActiveEnemy, dt: Float, dx: Float, dy: Float, dist: Float) {
        e.stateTimer -= dt
        val dir = if (dx >= 0f) 1f else -1f
        when (e.state) {
            EnemyState.PATROL -> {
                if (dist < 430f && abs(dy) < 120f) {
                    e.facingRight = dx > 0f
                    if (dist < 145f || (dist < 320f && e.specialCd <= 0f)) {
                        e.state = EnemyState.TELEGRAPH
                        e.stateTimer = 0.72f
                        e.vx = 0f
                    } else {
                        e.vx = dir * 78f
                    }
                } else {
                    e.vx = if (e.facingRight) 58f else -58f
                    if (e.x > e.homeX + e.patrolHalfRange) e.facingRight = false
                    if (e.x < e.homeX - e.patrolHalfRange) e.facingRight = true
                }
            }
            EnemyState.TELEGRAPH -> {
                e.vx *= 0.8f
                if (e.stateTimer <= 0f) {
                    e.state = EnemyState.ATTACK
                    e.stateTimer = 0.46f
                    e.attackDidHit = false
                    // Heavy mace slam sends a low ground-shockwave across the floor (jump over it!)
                    triggerShake(0.16f, 6.5f)
                    spawnRingParticles(e.x + dir * 40f, e.y - 10f, Color(0xFFD4A359), 14)
                    if (e.specialCd <= 0f) {
                        e.specialCd = 3.8f
                        projectiles += ActiveProjectile(
                            kind = ProjectileKind.FLAME_WAVE,
                            fromPlayer = false,
                            x = e.x + dir * 44f,
                            y = e.y - 22f,
                            vx = dir * 395f,
                            vy = 0f,
                            radius = 20f,
                            damage = (e.damage * 0.85f).toInt(),
                            life = 1.45f,
                            color = Color(0xFFD4A359)
                        )
                    } else {
                        e.vx = dir * 210f
                    }
                }
            }
            EnemyState.ATTACK -> {
                if (!e.attackDidHit && abs(heroX - e.x) < 84f && abs(heroY - e.y) < 88f) {
                    e.attackDidHit = true
                    applyHeroDamage(e.damage, dir * 340f)
                }
                if (e.stateTimer <= 0f) {
                    e.state = EnemyState.COOLDOWN
                    e.stateTimer = 1.05f
                    e.vx = 0f
                }
            }
            else -> {
                e.vx *= 0.85f
                if (e.stateTimer <= 0f) e.state = EnemyState.PATROL
            }
        }
        e.x = (e.x + e.vx * dt).coerceIn(e.homeX - e.patrolHalfRange - 90f, e.homeX + e.patrolHalfRange + 90f)
        if (stage.hasContinuousTerrain && abs(e.y - stage.groundYAt(e.x)) < 68f) {
            e.y = stage.groundYAt(e.x)
        }
    }

    private fun updateGuardAi(e: ActiveEnemy, dt: Float, dx: Float, dy: Float, dist: Float) {
        e.stateTimer -= dt
        when (e.state) {
            EnemyState.PATROL -> {
                val patrolSpeed = 88f
                e.vx = if (e.facingRight) patrolSpeed else -patrolSpeed
                if (e.x > e.homeX + e.patrolHalfRange) e.facingRight = false
                if (e.x < e.homeX - e.patrolHalfRange) e.facingRight = true
                if (dist < 320f && abs(dy) < 90f) {
                    e.facingRight = dx > 0f
                    e.state = EnemyState.TELEGRAPH
                    e.stateTimer = 0.55f
                    e.vx = 0f
                }
            }
            EnemyState.TELEGRAPH -> {
                e.facingRight = dx > 0f
                e.vx *= 0.85f
                if (e.stateTimer <= 0f) {
                    e.state = EnemyState.ATTACK
                    e.stateTimer = 0.52f
                    e.attackDidHit = false
                    e.vx = (if (e.facingRight) 1f else -1f) * 320f
                }
            }
            EnemyState.ATTACK -> {
                if (!e.attackDidHit && abs(heroX - e.x) < 62f && abs(heroY - e.y) < 76f) {
                    e.attackDidHit = true
                    applyHeroDamage(e.damage, sign(dx.takeIf { it != 0f } ?: 1f) * 240f)
                }
                if (e.stateTimer <= 0f) {
                    e.state = EnemyState.COOLDOWN
                    e.stateTimer = 0.78f
                    e.vx = 0f
                }
            }
            EnemyState.DODGE -> {
                e.facingRight = dx > 0f
                e.vx *= 0.88f
                if (e.stateTimer <= 0f) {
                    e.state = EnemyState.TELEGRAPH
                    e.stateTimer = 0.34f
                    e.vx = 0f
                }
            }
            else -> {
                e.vx *= 0.86f
                if (e.stateTimer <= 0f) e.state = EnemyState.PATROL
            }
        }
        e.x = (e.x + e.vx * dt).coerceIn(e.homeX - e.patrolHalfRange - 70f, e.homeX + e.patrolHalfRange + 70f)
        if (stage.hasContinuousTerrain && abs(e.y - stage.groundYAt(e.x)) < 58f) {
            e.y = stage.groundYAt(e.x)
        }
    }

    private fun updateMageAi(e: ActiveEnemy, dt: Float, dx: Float, dist: Float) {
        e.stateTimer -= dt
        e.facingRight = dx > 0f
        e.vx *= 0.85f
        // Smart shadow blink-teleport away when hero rushes too close!
        if (dist < 130f && e.specialCd <= 0f) {
            e.specialCd = 4.6f
            spawnShadowBurst(e.x, e.y - e.kind.height * 0.5f, 12)
            val away = if (dx >= 0f) -1f else 1f
            e.x = (e.x + away * 210f).coerceIn(
                (e.homeX - e.patrolHalfRange - 80f).coerceAtLeast(100f),
                (e.homeX + e.patrolHalfRange + 80f).coerceAtMost(stage.worldWidth - 100f)
            )
            if (stage.hasContinuousTerrain && abs(e.y - stage.groundYAt(e.x)) < 75f) {
                e.y = stage.groundYAt(e.x)
            }
            spawnShadowBurst(e.x, e.y - e.kind.height * 0.5f, 12)
            e.state = EnemyState.TELEGRAPH
            e.stateTimer = 0.52f
            return
        }
        when (e.state) {
            EnemyState.PATROL -> {
                if (dist < 580f) {
                    e.state = EnemyState.TELEGRAPH
                    e.stateTimer = 0.64f
                }
            }
            EnemyState.TELEGRAPH -> {
                if (e.stateTimer <= 0f) {
                    val dir = if (e.facingRight) 1f else -1f
                    val baseVy = ((heroY - HERO_H * 0.5f) - (e.y - e.kind.height * 0.62f)).coerceIn(-120f, 120f) * 0.45f
                    for (bi in -1..1) {
                        if (bi == 0 || dist < 440f) {
                            projectiles += ActiveProjectile(
                                kind = ProjectileKind.MAGE_ORB,
                                fromPlayer = false,
                                x = e.x + dir * 28f,
                                y = e.y - e.kind.height * 0.62f,
                                vx = dir * (365f - abs(bi) * 24f),
                                vy = baseVy + bi * 72f,
                                radius = 14f,
                                damage = e.damage,
                                life = 2.6f,
                                color = Color(0xFFE2E8F0)
                            )
                        }
                    }
                    e.state = EnemyState.COOLDOWN
                    e.stateTimer = 1.55f
                }
            }
            EnemyState.DODGE -> {
                if (e.stateTimer <= 0f) {
                    e.state = EnemyState.TELEGRAPH
                    e.stateTimer = 0.42f
                }
            }
            else -> {
                if (dist < 165f) e.vx = -sign(dx.takeIf { it != 0f } ?: 1f) * 125f
                if (e.stateTimer <= 0f) e.state = EnemyState.PATROL
            }
        }
        e.x = (e.x + e.vx * dt).coerceIn(e.homeX - e.patrolHalfRange, e.homeX + e.patrolHalfRange)
    }

    private fun updateBatAi(e: ActiveEnemy, dt: Float, dx: Float, dy: Float, dist: Float) {
        e.stateTimer -= dt
        when (e.state) {
            EnemyState.PATROL -> {
                e.vx = cos(time * 1.9f + e.id) * 115f
                e.y = e.homeY + sin(time * 3.4f + e.id) * 28f
                e.facingRight = e.vx > 0f
                if (dist < 380f) {
                    e.state = EnemyState.TELEGRAPH
                    e.stateTimer = 0.42f
                }
            }
            EnemyState.TELEGRAPH -> {
                e.facingRight = dx > 0f
                e.vx *= 0.85f
                if (e.stateTimer <= 0f) {
                    val len = hypot(dx, dy - 40f).coerceAtLeast(1f)
                    e.vx = (dx / len) * 390f
                    e.vy = ((dy - 40f) / len) * 390f
                    e.attackDidHit = false
                    e.state = EnemyState.ATTACK
                    e.stateTimer = 0.72f
                }
            }
            EnemyState.ATTACK -> {
                e.y += e.vy * dt
                if (!e.attackDidHit && abs(heroX - e.x) < 52f && abs((heroY - HERO_H * 0.5f) - (e.y - 24f)) < 54f) {
                    e.attackDidHit = true
                    applyHeroDamage(e.damage, sign(dx.takeIf { it != 0f } ?: 1f) * 180f)
                }
                if (e.stateTimer <= 0f || e.y > stage.groundY - 12f) {
                    e.state = EnemyState.COOLDOWN
                    e.stateTimer = 0.9f
                }
            }
            EnemyState.DODGE -> {
                e.y += e.vy * dt
                e.vy *= 0.90f
                e.vx *= 0.92f
                if (e.stateTimer <= 0f) {
                    e.vy = 0f
                    e.state = EnemyState.TELEGRAPH
                    e.stateTimer = 0.32f
                }
            }
            else -> {
                e.y += (e.homeY - e.y) * dt * 2.8f
                e.vx *= 0.9f
                if (e.stateTimer <= 0f) e.state = EnemyState.PATROL
            }
        }
        e.x = (e.x + e.vx * dt).coerceIn(e.homeX - e.patrolHalfRange - 120f, e.homeX + e.patrolHalfRange + 120f)
    }

    private fun updateSpiderAi(e: ActiveEnemy, dt: Float, dx: Float, dist: Float) {
        e.stateTimer -= dt
        when (e.state) {
            EnemyState.HANGING -> {
                e.y = e.homeY + sin(time * 2.4f + e.id) * 5f
                if (abs(dx) < 165f) {
                    e.state = EnemyState.DROPPING
                    e.vy = 180f
                }
            }
            EnemyState.DROPPING -> {
                e.vy += GRAVITY * 0.85f * dt
                e.y += e.vy * dt
                if (abs(heroX - e.x) < 54f && abs(heroY - e.y) < 70f) {
                    applyHeroDamage(e.damage, sign(dx.takeIf { it != 0f } ?: 1f) * 200f)
                }
                val gy = stage.groundYAt(e.x)
                val landY = platforms.firstOrNull {
                    e.x >= it.x && e.x <= it.x + it.def.width && e.y >= it.y && e.y <= it.y + 42f
                }?.y ?: if (e.y >= gy) gy else null
                if (landY != null) {
                    e.y = landY
                    e.vy = 0f
                    e.state = EnemyState.PATROL
                    e.stateTimer = 0.35f
                }
            }
            else -> {
                val chaseDir = sign(dx.takeIf { it != 0f } ?: 1f)
                e.facingRight = chaseDir > 0f
                e.vx = if (dist < 340f) chaseDir * 175f else e.vx * 0.9f
                e.x = (e.x + e.vx * dt).coerceIn(e.homeX - e.patrolHalfRange - 60f, e.homeX + e.patrolHalfRange + 60f)
                if (stage.hasContinuousTerrain && abs(e.y - stage.groundYAt(e.x)) < 58f) {
                    e.y = stage.groundYAt(e.x)
                }
                if (e.stateTimer <= 0f && abs(heroX - e.x) < 52f && abs(heroY - e.y) < 64f) {
                    e.stateTimer = 0.95f
                    applyHeroDamage(e.damage, chaseDir * 210f)
                }
            }
        }
    }

    private fun updateBossAi(e: ActiveEnemy, dt: Float, dx: Float, dy: Float, dist: Float, speedScale: Float) {
        e.stateTimer -= dt
        val dir = if (dx >= 0f) 1f else -1f

        when (e.state) {
            EnemyState.PATROL -> {
                e.facingRight = dx > 0f
                if (dist > 190f) e.vx = dir * 135f * speedScale else e.vx *= 0.85f
                if (e.stateTimer <= 0f && dist < 760f) {
                    e.state = EnemyState.TELEGRAPH
                    e.stateTimer = (0.62f / speedScale).coerceAtLeast(0.36f)
                    e.vx = 0f
                }
            }
            EnemyState.TELEGRAPH -> {
                e.facingRight = dx > 0f
                e.vx *= 0.8f
                if (e.stateTimer <= 0f) {
                    e.state = EnemyState.ATTACK
                    e.attackDidHit = false
                    val rangedRoll = rng.nextFloat() < (if (e.kind == EnemyKind.BOSS_KYLE) 0.72f else 0.48f)
                    if (rangedRoll) {
                        e.stateTimer = 0.45f
                        fireBossProjectile(e, dir)
                    } else {
                        e.stateTimer = 0.56f
                        e.vx = dir * 430f * speedScale
                    }
                }
            }
            EnemyState.ATTACK -> {
                if (!e.attackDidHit && abs(heroX - e.x) < e.kind.width * 0.62f && abs(heroY - e.y) < 92f) {
                    e.attackDidHit = true
                    applyHeroDamage(e.damage, dir * 320f)
                }
                if (e.stateTimer <= 0f) {
                    e.state = EnemyState.COOLDOWN
                    e.stateTimer = (0.95f / speedScale).coerceAtLeast(0.52f)
                    e.vx = 0f
                }
            }
            EnemyState.DODGE -> {
                e.facingRight = dx > 0f
                e.vx *= 0.90f
                if (e.stateTimer <= 0f) {
                    e.state = EnemyState.TELEGRAPH
                    e.stateTimer = (0.36f / speedScale).coerceAtLeast(0.24f)
                    e.vx = 0f
                }
            }
            else -> {
                e.vx *= 0.86f
                if (e.stateTimer <= 0f) {
                    e.state = EnemyState.PATROL
                    e.stateTimer = (0.55f / speedScale).coerceAtLeast(0.28f)
                }
            }
        }

        e.x = (e.x + e.vx * dt).coerceIn(110f, stage.worldWidth - 130f)
        val bossGround = stage.groundYAt(e.x)
        // Kyle floats slightly above the rolling terrain!
        if (e.kind == EnemyKind.BOSS_KYLE) {
            e.y = bossGround - 24f + sin(time * 3.1f) * 18f
        } else {
            e.y = bossGround
        }
    }

    private fun fireBossProjectile(e: ActiveEnemy, dir: Float) {
        val bonus = (if (e.phaseTwo) 1 else 0) + (if (e.phaseThree) 1 else 0)
        val (kind, color, speed, count) = when (e.kind) {
            EnemyKind.BOSS_KLAUS -> Quad(ProjectileKind.MAGE_ORB, Color(0xFFD4A359), 425f, 1 + bonus)
            EnemyKind.BOSS_RUKHMINI -> Quad(ProjectileKind.FLAME_WAVE, Color(0xFFF97316), 475f, 2 + bonus)
            EnemyKind.BOSS_KYLE -> Quad(ProjectileKind.WIND_BOLT, Color(0xFFE2E8F0), 495f, 2 + bonus)
            else -> Quad(ProjectileKind.LIGHTNING_ARC, Color(0xFFBAE6FD), 530f, 2 + bonus)
        }
        for (i in 0 until count) {
            val spreadY = (i - (count - 1) * 0.5f) * 82f
            projectiles += ActiveProjectile(
                kind = kind,
                fromPlayer = false,
                x = e.x + dir * 48f,
                y = e.y - e.kind.height * 0.54f - (i % 3) * 14f,
                vx = dir * (speed - i * 22f),
                vy = spreadY * 0.28f,
                radius = 20f,
                damage = e.damage,
                life = 2.9f,
                color = color
            )
        }
        // In Phase 2/3, bosses also slam a low ground-wave right toward the hero!
        if (e.phaseTwo) {
            triggerShake(0.16f, 7f)
            projectiles += ActiveProjectile(
                kind = ProjectileKind.FLAME_WAVE,
                fromPlayer = false,
                x = e.x + dir * 38f,
                y = e.y - 20f,
                vx = dir * (speed * 0.92f),
                vy = 0f,
                radius = 22f,
                damage = e.damage,
                life = 2.2f,
                color = color
            )
        }
    }

    private data class Quad<A, B, C, D>(val a: A, val b: B, val c: C, val d: D)

    private fun updateProjectiles(dt: Float) {
        val it = projectiles.iterator()
        while (it.hasNext()) {
            val p = it.next()
            p.life -= dt
            p.angle += dt * 16f

            if (p.kind == ProjectileKind.STORM_WHEEL && !p.returning && p.life < 0.82f) {
                p.returning = true
                p.hitEnemyIds.clear()
            }
            if (p.kind == ProjectileKind.STORM_WHEEL && p.returning) {
                val tx = heroX - p.x
                val ty = (heroY - HERO_H * 0.5f) - p.y
                val len = hypot(tx, ty).coerceAtLeast(1f)
                p.vx = (tx / len) * 760f
                p.vy = (ty / len) * 760f
                if (len < 40f) {
                    it.remove()
                    continue
                }
            }

            p.x += p.vx * dt
            p.y += p.vy * dt

            if (p.life <= 0f || p.x < -80f || p.x > stage.worldWidth + 80f) {
                it.remove()
                continue
            }

            // Storm Wheel activates ancient lightning pylons!
            if (p.kind == ProjectileKind.STORM_WHEEL) {
                for (g in gates) {
                    if (!g.opened && g.kind == GateKind.STORM_PYLON &&
                        p.x + p.radius > g.x && p.x - p.radius < g.x + g.width &&
                        p.y + p.radius > g.y && p.y - p.radius < g.y + g.height
                    ) {
                        g.opened = true
                        spawnRingParticles(g.x + g.width * 0.5f, g.y + g.height * 0.5f, p.color, 22)
                        showBanner("ستون رعد با چرخ طوفان روشن شد!", 2.4f)
                        sfx?.playChest()
                    }
                }
            }

            if (p.fromPlayer) {
                var remove = false
                // Shadow Wave & Storm Wheel can slice grass/crates & trigger distant crystal switches (classic Swordigo!)
                strikePropsAndSwitches(p.x, p.y, p.radius + 14f, p.radius + 18f)
                for (e in enemies) {
                    if (!e.alive || e.id in p.hitEnemyIds) continue
                    val ex = e.x
                    val ey = e.y - e.kind.height * 0.5f
                    if (abs(p.x - ex) < p.radius + e.kind.width * 0.44f && abs(p.y - ey) < p.radius + e.kind.height * 0.44f) {
                        p.hitEnemyIds.add(e.id)
                        damageEnemy(e, p.damage, sign(p.vx.takeIf { it != 0f } ?: 1f) * 160f, accent = p.color)
                        sfx?.playHit()
                        if (p.kind == ProjectileKind.MAGE_ORB) remove = true
                    }
                }
                if (remove) it.remove()
            } else {
                // Enemy projectile vs player (crouching ducks under high bolts; PARRY reflects straight back!)
                val heroHitCenterY = if (isCrouching) heroY - HERO_H * 0.30f else heroY - HERO_H * 0.50f
                val heroHitHalfH = if (isCrouching) HERO_H * 0.26f else HERO_H * 0.42f
                if (abs(p.x - heroX) < p.radius + HERO_W * 0.42f && abs(p.y - heroHitCenterY) < p.radius + heroHitHalfH) {
                    if (isGuarding && parryWindowTimer > 0f) {
                        // Reflect bolt back at enemy!
                        projectiles += p.copy(
                            fromPlayer = true,
                            vx = -p.vx * 1.45f,
                            vy = -p.vy * 0.5f,
                            damage = (p.damage * 2.2f).toInt(),
                            life = 1.8f,
                            color = Color(0xFFF8FAFC),
                            hitEnemyIds = mutableSetOf()
                        )
                        heroShadow = (heroShadow + 22f).coerceAtMost(heroMaxShadow)
                        spawnFloating("بازتاب!", heroX, heroY - HERO_H - 18f, Color(0xFFF8FAFC), big = true)
                        sfx?.playParry()
                        it.remove()
                        break
                    } else {
                        applyHeroDamage(p.damage, sign(p.vx.takeIf { it != 0f } ?: 1f) * 200f)
                        it.remove()
                    }
                }
            }
        }
    }

    private fun updateGatesAndChests(dt: Float) {
        for (g in gates) {
            if (g.hitShake > 0f) g.hitShake = (g.hitShake - dt).coerceAtLeast(0f)
        }
        for (c in chests) {
            if (!c.opened && abs(heroX - c.x) < 58f && abs(heroY - c.y) < 62f) {
                openChest(c)
            }
        }
    }

    private fun openChest(c: ActiveChest) {
        c.opened = true
        newlyOpenedChests.add(c.id)
        shardsGained += c.shardReward
        if (c.grantsPotion) {
            heroPotions++
            potionsFound++
        }
        spawnRingParticles(c.x, c.y - 24f, Color(0xFFEAB308), 16)
        val bonus = if (c.grantsPotion) " + ۱ معجون جان!" else ""
        spawnFloating("+${PersianDigits.format(c.shardReward)} خرده روح$bonus", c.x, c.y - 52f, Color(0xFFEAB308), big = true)
        sfx?.playChest()
    }

    private fun checkPortalExit() {
        if (hasCheckpoint && !checkpointActivated && abs(heroX - checkpointX) < 62f && abs(heroY - checkpointY) < 92f) {
            checkpointActivated = true
            val heal = (heroMaxHp * 0.25f).toInt().coerceAtLeast(20)
            heroHp = (heroHp + heal).coerceAtMost(heroMaxHp)
            spawnRingParticles(checkpointX, checkpointY - 52f, Color(0xFFEAB308), 18)
            spawnFloating("نقطه‌ی ذخیره فعال شد +${PersianDigits.format(heal)}", checkpointX, checkpointY - 94f, Color(0xFFEAB308), big = true)
            sfx?.playCheckpoint()
        }
        if (abs(heroX - stage.portalX) < 64f && abs(heroY - stage.portalY) < 88f) {
            if (!bossDefeated) {
                showBanner("ابتدا باس مرحله را شکست بده!", 1.8f)
                return
            }
            sfx?.playVictory()
            result = StageResult(
                victory = true,
                stageId = stage.id,
                expGained = expGained + if (stage.isBossStage) 60 else 35,
                shardsGained = shardsGained + if (stage.isBossStage) 45 else 20,
                potionsUsed = potionsUsed,
                potionsFound = potionsFound,
                newlyOpenedChests = newlyOpenedChests.toSet(),
                rewardRelic = stage.rewardRelic?.takeIf { it !in unlockedRelics },
                newlyCapturedShadows = newlyCaptured.toMap()
            )
        }
    }

    private fun updateParticles(dt: Float) {
        val pit = particles.iterator()
        while (pit.hasNext()) {
            val pt = pit.next()
            pt.life -= dt
            if (pt.life <= 0f) {
                pit.remove()
            } else {
                pt.x += pt.vx * dt
                pt.y += pt.vy * dt
                pt.radius *= (1f - 0.55f * dt)
            }
        }
        val ait = afterImages.iterator()
        while (ait.hasNext()) {
            val ai = ait.next()
            ai.alpha -= dt * 3.2f
            if (ai.alpha <= 0f) ait.remove()
        }
        val fit = floatingNumbers.iterator()
        while (fit.hasNext()) {
            val fn = fit.next()
            fn.life -= dt
            fn.y += fn.vy * dt
            if (fn.life <= 0f) fit.remove()
        }
    }

    private fun updateAmbientSmoke() {
        // Subtle living pitch-black shadow wisps drifting off the Shadow Knight!
        if (rng.nextFloat() < 0.24f && particles.size < 95) {
            particles += SmokeParticle(
                x = heroX + (rng.nextFloat() * 34f - 17f),
                y = heroY - HERO_H * (0.25f + rng.nextFloat() * 0.65f),
                vx = -heroVx * 0.08f + (rng.nextFloat() * 18f - 9f),
                vy = -26f - rng.nextFloat() * 28f,
                radius = 5f + rng.nextFloat() * 6f,
                life = 0.55f,
                maxLife = 0.55f,
                color = if (rng.nextFloat() < 0.14f) Color(0xFFD1D5DB) else Color(0xFF050507)
            )
        }
    }

    private fun spawnShadowBurst(x: Float, y: Float, count: Int) {
        repeat(count) {
            val ang = rng.nextFloat() * 6.283f
            val spd = 60f + rng.nextFloat() * 190f
            particles += SmokeParticle(
                x = x,
                y = y,
                vx = cos(ang) * spd,
                vy = sin(ang) * spd - 35f,
                radius = 6f + rng.nextFloat() * 8f,
                life = 0.36f + rng.nextFloat() * 0.24f,
                maxLife = 0.6f,
                color = if (it % 4 == 0) Color(0xFFE5E7EB) else Color(0xFF050507)
            )
        }
    }

    private fun spawnRingParticles(x: Float, y: Float, color: Color, count: Int) {
        repeat(count) { i ->
            val ang = (i.toFloat() / count) * 6.283f
            val spd = 110f + rng.nextFloat() * 160f
            particles += SmokeParticle(
                x = x,
                y = y,
                vx = cos(ang) * spd,
                vy = sin(ang) * spd - 40f,
                radius = 6f + rng.nextFloat() * 6f,
                life = 0.42f,
                maxLife = 0.42f,
                color = color
            )
        }
    }

    private fun spawnFloating(text: String, x: Float, y: Float, color: Color, big: Boolean = false) {
        floatingNumbers += FloatingNumber(text, x, y, vy = -58f, life = 0.85f, color = color, big = big)
    }

    /**
     * Separates the hero's OWN living shadow from his body to fight beside him for a limited time.
     * Strict 1-charge capacity: cannot accumulate another charge until this charge has been used!
     */
    fun triggerShadowTwin() {
        if (shadowTwin != null) {
            showBanner("سایه‌ی خودت در حال نبرد است!", 1.2f)
            return
        }
        if (shadowTwinCharges < 1 || shadowTwinCooldownTimer > 0f) {
            val sec = PersianDigits.format(kotlin.math.ceil(shadowTwinCooldownTimer.toDouble()).toInt().coerceAtLeast(1))
            showBanner("بازیابی سایه: $sec ثانیه", 1.2f)
            return
        }
        if (heroShadow < SHADOW_TWIN_COST) {
            showBanner("انرژی سایه کافی نیست!", 1.3f)
            return
        }
        shadowTwinCharges = 0
        shadowTwinCooldownTimer = 0f
        heroShadow -= SHADOW_TWIN_COST
        val dir = if (heroFacingRight) 1f else -1f
        val sx = (heroX + dir * 74f).coerceIn(56f, stage.worldWidth - 56f)
        shadowTwin = ActiveShadowTwin(
            x = sx,
            y = heroY,
            facingRight = heroFacingRight,
            anim = HeroAnim.DASH,
            life = shadowTwinMaxLife,
            maxLife = shadowTwinMaxLife,
            attackCooldown = 0.14f,
            dashFlash = 0.25f
        )
        spawnShadowBurst(sx, heroY - HERO_H * 0.5f, 24)
        spawnRingParticles(sx, heroY - HERO_H * 0.45f, Color(0xFFE2E8F0), 14)
        triggerShake(0.18f, 6f)
        triggerScreenFlash(Color(0x55040406), 0.18f)
        val durSec = PersianDigits.format(shadowTwinMaxLife.toInt())
        spawnFloating("سایه‌ی همرزم ($durSec ثانیه)", sx, heroY - HERO_H - 22f, Color(0xFFF8FAFC), big = true)
        sfx?.playTwinSummon()
    }

    private fun updateHazardsAndPedestals(dt: Float) {
        // Deadly iron floor spikes
        for (sp in spikes) {
            if (heroX >= sp.x + 8f && heroX <= sp.x + sp.width - 8f &&
                heroY >= sp.y - 26f && heroY <= sp.y + 16f
            ) {
                val pushDir = if (heroVx >= 0f) -1f else 1f
                if (applyHeroDamage((sp.damage * enemyDmgScale).toInt().coerceAtLeast(16), pushDir * 240f, bypassGuard = true)) {
                    heroVy = -460f
                }
            }
        }
        // Ancient runic pressure pedestals (step on or jump onto top plate to unlock secrets!)
        for (ped in pedestals) {
            if (ped.activated) continue
            if (abs(heroX - ped.x) < 42f && abs(heroY - ped.y) < 54f) {
                ped.activated = true
                ped.glowTimer = 1.2f
                val reward = (ped.shardBonus * rewardScale).toInt().coerceAtLeast(ped.shardBonus)
                shardsGained += reward
                spawnRingParticles(ped.x, ped.y - 36f, Color(0xFFF8FAFC), 22)
                spawnFloating("+${PersianDigits.format(reward)} روح مخفی", ped.x, ped.y - 78f, Color(0xFFEAB308), big = true)
                if (ped.grantsPotion) {
                    heroPotions++
                    potionsFound++
                    spawnFloating("+۱ معجون جان!", ped.x, ped.y - 108f, Color(0xFF22C55E), big = true)
                }
                ped.targetGateId?.let { gid ->
                    val g = gates.firstOrNull { it.id == gid }
                    if (g != null && !g.opened) {
                        g.opened = true
                        showBanner("محراب رونی فعال شد! درِ مخفی باز شد", 2.4f)
                    }
                } ?: showBanner("محراب رونی کشف شد!", 2.0f)
                triggerShake(0.18f, 6f)
                sfx?.playChest()
            }
        }
    }

    private fun updateSoulOrbs(dt: Float) {
        // Update rising spectral phantom echoes of slain enemies
        val peIt = phantomEchoes.iterator()
        while (peIt.hasNext()) {
            val pe = peIt.next()
            pe.age += dt
            if (pe.age >= pe.maxAge) peIt.remove()
        }

        // Update homing ghostly soul wisps curving straight into the hero's greatsword blade!
        val tx = swordTipX()
        val ty = swordTipY()
        val it = soulOrbs.iterator()
        while (it.hasNext()) {
            val orb = it.next()
            orb.age += dt
            if (orb.age < orb.delay) continue
            val activeAge = orb.age - orb.delay
            val dx = tx - orb.x
            val dy = ty - orb.y
            val dist = hypot(dx, dy).coerceAtLeast(1f)
            // Initial upward spectral arc followed by relentless magnetic spiral into the sword tip
            val pull = 520f + activeAge * 1380f
            val swirl = if (activeAge < 0.35f) 180f * (1f - activeAge / 0.35f) else 0f
            val perpX = -dy / dist
            val perpY = dx / dist
            orb.vx += ((dx / dist) * pull + perpX * swirl) * dt * 3.1f
            orb.vy += ((dy / dist) * pull + perpY * swirl) * dt * 3.1f
            val speed = hypot(orb.vx, orb.vy).coerceAtLeast(1f)
            val maxSpd = 760f + activeAge * 520f
            if (speed > maxSpd) {
                orb.vx = orb.vx / speed * maxSpd
                orb.vy = orb.vy / speed * maxSpd
            }
            orb.x += orb.vx * dt
            orb.y += orb.vy * dt
            orb.angle = kotlin.math.atan2(orb.vy, orb.vx) * (180f / kotlin.math.PI.toFloat())
            orb.trail += (orb.x to orb.y)
            if (orb.trail.size > 14) orb.trail.removeAt(0)

            if (rng.nextFloat() < 0.55f && particles.size < 140) {
                val pCol = if (rng.nextFloat() < 0.45f) Color(0xFFE2E8F0) else Color(0xFF040406)
                particles += SmokeParticle(orb.x, orb.y, -orb.vx * 0.08f, -22f, 3.8f + orb.scale * 2f, 0.28f, 0.28f, pCol)
            }
            if (dist < 42f || activeAge > 1.85f) {
                // Soul violently seals inside the greatsword blade!
                swordAbsorbTimer = 0.42f
                swordAbsorbScale = maxOf(swordAbsorbScale * 0.7f, if (orb.kind.isBoss) 1.55f else 1.05f)
                spawnRingParticles(tx, ty, Color(0xFFF8FAFC), if (orb.kind.isBoss) 16 else 10)
                if (orb.scale >= 1.05f) {
                    triggerShake(0.08f, 3.2f)
                    sfx?.playParry()
                }
                it.remove()
            }
        }
    }

    private fun updateShadowTwin(dt: Float) {
        val t = shadowTwin ?: return
        t.life -= dt
        if (t.slashTimer > 0f) t.slashTimer = (t.slashTimer - dt).coerceAtLeast(0f)
        if (t.attackCooldown > 0f) t.attackCooldown = (t.attackCooldown - dt).coerceAtLeast(0f)
        if (t.dashFlash > 0f) t.dashFlash = (t.dashFlash - dt).coerceAtLeast(0f)

        if (t.life <= 0f) {
            spawnShadowBurst(t.x, t.y - HERO_H * 0.5f, 20)
            spawnRingParticles(heroX, heroY - HERO_H * 0.45f, Color(0xFFCBD5E1), 8)
            shadowTwin = null
            shadowTwinCooldownTimer = shadowTwinMaxCooldown
            showBanner("سایه‌ات به بدنت بازگشت", 1.3f)
            return
        }

        // Living pitch-black smoke trail from the hero's shadow twin
        if (rng.nextFloat() < 0.45f && particles.size < 125) {
            particles += SmokeParticle(
                x = t.x + (rng.nextFloat() * 34f - 17f),
                y = t.y - HERO_H * (0.18f + rng.nextFloat() * 0.72f),
                vx = -t.vx * 0.12f,
                vy = -34f - rng.nextFloat() * 24f,
                radius = 5.5f + rng.nextFloat() * 5f,
                life = 0.36f,
                maxLife = 0.36f,
                color = if (rng.nextFloat() < 0.16f) Color(0xFFE2E8F0) else Color(0xFF030305)
            )
        }

        // Target only nearby enemies within 390px of hero so twin fights naturally beside you (not teleporting across the map!)
        val target = enemies.filter { it.alive && abs(it.x - heroX) <= 390f }
            .minByOrNull { abs(it.x - t.x) + abs(it.y - t.y) * 0.75f }

        if (target == null) {
            // Stay loyally beside the hero on the ground
            val followX = heroX + (if (heroFacingRight) -76f else 76f)
            val dx = followX - t.x
            if (abs(dx) > 22f) {
                t.facingRight = dx > 0f
                t.vx = sign(dx) * 290f
                t.x += t.vx * dt
                t.runCycle += dt * 8.5f
                t.anim = RUN_SEQUENCE[(t.runCycle.toInt() % RUN_SEQUENCE.size + RUN_SEQUENCE.size) % RUN_SEQUENCE.size]
            } else {
                t.vx = 0f
                t.facingRight = heroFacingRight
                t.anim = IDLE_SEQUENCE[((time * 4.2f).toInt() % IDLE_SEQUENCE.size + IDLE_SEQUENCE.size) % IDLE_SEQUENCE.size]
            }
            val groundY = if (stage.hasContinuousTerrain) stage.groundYAt(t.x) else heroY
            t.y += (groundY - t.y) * (dt * 7.5f).coerceAtMost(1f)
            t.x = t.x.coerceIn(46f, stage.worldWidth - 46f)
            return
        }

        val dx = target.x - t.x
        val targetFootY = if (stage.hasContinuousTerrain && target.kind != EnemyKind.BAT) {
            stage.groundYAt(t.x)
        } else if (target.kind == EnemyKind.BAT) {
            (target.y + 44f).coerceAtMost(stage.groundY)
        } else {
            target.y
        }
        val dy = targetFootY - t.y
        val distX = abs(dx)
        t.facingRight = dx >= 0f

        // Organic, human-like spacing & movement (NO robotic instant teleporting!)
        val desiredReach = 88f + target.kind.width * 0.25f
        val retreating = t.dashFlash > 0f
        if (retreating) {
            // Brief natural step-back after a strike before committing again
            t.vx = -sign(dx.takeIf { it != 0f } ?: 1f) * 145f
            t.x += t.vx * dt
            t.runCycle += dt * 6f
        } else if (distX > desiredReach * 0.88f) {
            val runSpd = 315f
            t.vx += (sign(dx) * runSpd - t.vx) * (dt * 8.5f).coerceAtMost(1f)
            t.x += t.vx * dt
            t.runCycle += dt * 10.5f
        } else {
            t.vx *= (1f - 10f * dt).coerceAtLeast(0f)
        }

        // Smooth terrain follow
        t.y += dy * (dt * 8.5f).coerceAtMost(1f)

        // Balanced, measured companion strikes (~3-4 swings total during 3s — supportive, never melts enemies!)
        if (!retreating && distX <= desiredReach + 18f && abs(target.y - t.y) < 105f && t.attackCooldown <= 0f) {
            t.slashStep = (t.slashStep % 3) + 1
            t.slashTimer = if (t.slashStep == 3) 0.24f else 0.19f
            // Slight randomized human-like cadence so twin doesn't feel mechanical
            t.attackCooldown = (if (t.slashStep == 3) 0.84f else 0.64f) + rng.nextFloat() * 0.16f
            val stepMult = if (t.slashStep == 3) 0.48f else 0.34f
            val dmg = (heroSwordDamage * stepMult).toInt().coerceAtLeast(8)
            val push = sign(dx.takeIf { it != 0f } ?: 1f) * (if (t.slashStep == 3) 120f else 65f)
            damageEnemy(target, dmg, push, isCrit = false, accent = Color(0xFFCBD5E1))
            if (t.slashStep == 2) {
                t.dashFlash = 0.22f // tactical step-back breath
            }
            sfx?.playSlash()
        }

        t.anim = when {
            t.slashTimer > 0f -> {
                val maxT = if (t.slashStep == 3) 0.24f else 0.19f
                val p = 1f - (t.slashTimer / maxT).coerceIn(0f, 1f)
                when (t.slashStep) {
                    2 -> if (p < 0.48f) HeroAnim.SLASH2 else HeroAnim.SLASH2B
                    3 -> if (p < 0.44f) HeroAnim.SLASH3A else HeroAnim.SLASH3B
                    else -> if (p < 0.48f) HeroAnim.SLASH1 else HeroAnim.SLASH1B
                }
            }
            retreating -> HeroAnim.GUARD2
            abs(t.vx) > 32f -> RUN_SEQUENCE[(t.runCycle.toInt() % RUN_SEQUENCE.size + RUN_SEQUENCE.size) % RUN_SEQUENCE.size]
            else -> IDLE_SEQUENCE[((time * 4.2f).toInt() % IDLE_SEQUENCE.size + IDLE_SEQUENCE.size) % IDLE_SEQUENCE.size]
        }
        t.x = t.x.coerceIn(46f, stage.worldWidth - 46f)
    }

    private fun triggerScreenFlash(color: Color, duration: Float) {
        screenFlashColor = color
        screenFlashMax = duration
        screenFlashTimer = duration
    }

    private fun triggerShake(duration: Float, magnitude: Float) {
        shakeTimer = maxOf(shakeTimer, duration)
        shakeMagnitude = maxOf(shakeMagnitude, magnitude)
    }

    fun activeBoss(): ActiveEnemy? = enemies.firstOrNull { it.alive && it.kind.isBoss }
}

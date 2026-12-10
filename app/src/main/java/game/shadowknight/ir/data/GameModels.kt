package game.shadowknight.ir.data

import androidx.annotation.DrawableRes
import androidx.compose.ui.graphics.Color
import game.shadowknight.ir.R
import game.shadowknight.ir.ui.theme.EarthBronze
import game.shadowknight.ir.ui.theme.FlameAmber
import game.shadowknight.ir.ui.theme.StormIce
import game.shadowknight.ir.ui.theme.WindMist
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

object PersianDigits {
    private val map = charArrayOf('۰', '۱', '۲', '۳', '۴', '۵', '۶', '۷', '۸', '۹')
    fun format(value: Int): String = format(value.toString())
    fun format(text: String): String = buildString(text.length) {
        for (ch in text) {
            if (ch in '0'..'9') append(map[ch - '0']) else append(ch)
        }
    }
}

/** Exact 4 legendary elemental Tianshang weapons from Kung Fu Panda: The Dragon Knight. */
enum class RelicWeapon(
    val id: String,
    val nameFa: String,
    val elementFa: String,
    val combatDescFa: String,
    val gateDescFa: String,
    val loreFa: String,
    val accent: Color,
    val shadowCost: Float,
    val cooldownSec: Float,
    @DrawableRes val iconRes: Int
) {
    GAUNTLET(
        id = "relic_gauntlet",
        nameFa = "دستکشِ وُگائو",
        elementFa = "خاک",
        combatDescFa = "کوبش زمین‌لرزه‌ای که سپر و زره دشمنان را در هم می‌شکند.",
        gateDescFa = "شکستن دیوارهای سنگی ترک‌خورده و باز کردن مسیرهای مخفی",
        loreFa = "نگهداری‌شده در معبد روستای وانکون؛ نخستین سلاحی که کلاوس و وروکا ربودند.",
        accent = EarthBronze,
        shadowCost = 22f,
        cooldownSec = 1.6f,
        iconRes = R.drawable.img_wpn_gauntlet
    ),
    WHIP(
        id = "relic_whip",
        nameFa = "شلاقِ شعله‌ی بی‌پایان",
        elementFa = "آتش",
        combatDescFa = "ضربه‌ی بلند و آتشین که چند دشمن را هم‌زمان می‌سوزاند.",
        gateDescFa = "سوزاندن ریشه‌ها و موانع تاریک شهر گمشده",
        loreFa = "قرن‌ها پیش درون شهر گمشده پنهان شد و زیر نگاه تیز روخمینی باقی ماند.",
        accent = FlameAmber,
        shadowCost = 20f,
        cooldownSec = 1.3f,
        iconRes = R.drawable.img_wpn_whip
    ),
    HELM(
        id = "relic_helm",
        nameFa = "کلاه‌خودِ بادها",
        elementFa = "باد",
        combatDescFa = "گردباد دفع‌کننده‌ی دشمنان + پرش مضاعف و جهش هوایی دائمی.",
        gateDescFa = "عبور از پرتگاه‌های عریض و رسیدن به سکوهای معلق",
        loreFa = "ساخته‌ی استاد باد در جزایر طوفانی؛ نیرویش سنگ‌ها و کشتی‌ها را شناور می‌کند.",
        accent = WindMist,
        shadowCost = 18f,
        cooldownSec = 1.2f,
        iconRes = R.drawable.img_wpn_helm
    ),
    WHEELS(
        id = "relic_wheels",
        nameFa = "چرخ‌های طوفان",
        elementFa = "رعدوبرق",
        combatDescFa = "پرتاب چرخ رعدوبرق رفت‌وبرگشتی با آسیب شوک الکتریکی.",
        gateDescFa = "فعال‌سازی ستون‌های رعد باستانی و باز کردن دروازه‌های قلعه",
        loreFa = "در ویرانه‌های آتشفشانی تیکال یافت شد و قطعه‌اش در قلعه به سپر سر آلفرد بدل گردید.",
        accent = StormIce,
        shadowCost = 26f,
        cooldownSec = 1.7f,
        iconRes = R.drawable.img_wpn_wheels
    );

    companion object {
        fun fromId(id: String?): RelicWeapon? = entries.firstOrNull { it.id == id }
    }
}

/**
 * Swordigo-inspired passive elemental trinkets purchasable at the Village Forge.
 * Persisted in both local SaveStore and cloud Firestore rooms.
 */
enum class ShadowTrinket(
    val id: String,
    val nameFa: String,
    val effectFa: String,
    val costShards: Int,
    val accent: Color
) {
    IRON_WARD(
        id = "IRON_WARD",
        nameFa = "مهر سپرِ فولادین",
        effectFa = "کاهش ۲۰٪ آسیب همه‌ی ضربات دشمنان",
        costShards = 120,
        accent = EarthBronze
    ),
    FLAME_SIGIL(
        id = "FLAME_SIGIL",
        nameFa = "نشانِ اخگرِ تیان‌شانگ",
        effectFa = "ضربه‌ی سوم کمبو ۳۵٪ آسیب آتشین اضافه می‌زند",
        costShards = 160,
        accent = FlameAmber
    ),
    WIND_FEATHER(
        id = "WIND_FEATHER",
        nameFa = "پرِ طوفان‌نورد",
        effectFa = "افزایش ۱۴٪ سرعت دویدن و جهش روان‌تر",
        costShards = 140,
        accent = WindMist
    ),
    SOUL_MAGNET(
        id = "SOUL_MAGNET",
        nameFa = "طلسمِ جاذبِ ارواح",
        effectFa = "۳۵٪ تکه‌ی روح و تجربه‌ی بیشتر از هر دشمن",
        costShards = 190,
        accent = StormIce
    );

    companion object {
        fun fromId(id: String?): ShadowTrinket? = entries.firstOrNull { it.id == id }
    }
}

enum class GateKind(val requiredRelic: RelicWeapon?, val labelFa: String) {
    CRACKED_WALL(RelicWeapon.GAUNTLET, "دیوار سنگی (دستکش وُگائو)"),
    DARK_ROOTS(RelicWeapon.WHIP, "ریشه‌های تاریک (شلاق شعله)"),
    STORM_PYLON(RelicWeapon.WHEELS, "ستون رعد (چرخ‌های طوفان)"),
    RUNE_DOOR(null, "درِ سنگی (کلید کریستالی را بزن!)")
}

enum class BreakableKind { TALL_GRASS, BUSH, WOOD_CRATE, CLAY_POT, EMBER_CRYSTAL }

data class TerrainHill(
    val centerX: Float,
    val halfWidth: Float,
    /** Positive = rolling hill rising UP; negative = dipped valley/hollow going DOWN. */
    val height: Float
)

data class BreakablePropDef(
    val id: String,
    val kind: BreakableKind,
    val x: Float,
    val y: Float,
    val shardDrop: Int = 4,
    val expDrop: Int = 5
)

data class CrystalSwitchDef(
    val id: String,
    val x: Float,
    val y: Float,
    val targetGateId: String,
    val timedSeconds: Float = 0f
)

data class SpikeTrapDef(
    val x: Float,
    val y: Float,
    val width: Float = 96f,
    val damage: Int = 22
)

data class PressurePedestalDef(
    val id: String,
    val x: Float,
    val y: Float,
    val targetGateId: String? = null,
    val shardBonus: Int = 25,
    val grantsPotion: Boolean = false
)

enum class EnemyKind(
    val nameFa: String,
    val titleFa: String,
    val isBoss: Boolean,
    val baseHp: Int,
    val baseDamage: Int,
    val expReward: Int,
    val shardReward: Int,
    val width: Float,
    val height: Float,
    val spriteFacesRight: Boolean,
    @DrawableRes val spriteRes: Int,
    @DrawableRes val spriteRes2: Int = spriteRes,
    @DrawableRes val portraitRes: Int = spriteRes,
    val idleFrames: List<Int> = listOf(spriteRes),
    val moveFrames: List<Int> = listOf(spriteRes, spriteRes2),
    val telegraphFrames: List<Int> = listOf(spriteRes2),
    val attackFrames: List<Int> = listOf(spriteRes2),
    val dodgeFrames: List<Int> = listOf(spriteRes)
) {
    GUARD(
        nameFa = "نگهبان فاسد",
        titleFa = "سرباز سپردار",
        isBoss = false,
        baseHp = 78,
        baseDamage = 15,
        expReward = 26,
        shardReward = 14,
        width = 74f,
        height = 104f,
        spriteFacesRight = true,
        spriteRes = R.drawable.spr_enemy_guard,
        spriteRes2 = R.drawable.spr_enemy_guard2,
        idleFrames = listOf(R.drawable.spr_enemy_guard),
        moveFrames = listOf(R.drawable.spr_enemy_guard, R.drawable.spr_enemy_guard2),
        telegraphFrames = listOf(R.drawable.spr_enemy_guard, R.drawable.spr_enemy_guard2),
        attackFrames = listOf(R.drawable.spr_enemy_guard2),
        dodgeFrames = listOf(R.drawable.spr_enemy_guard)
    ),
    MAGE(
        nameFa = "ساحر تاریک",
        titleFa = "جادوگر دورزن",
        isBoss = false,
        baseHp = 64,
        baseDamage = 17,
        expReward = 32,
        shardReward = 18,
        width = 72f,
        height = 108f,
        spriteFacesRight = true,
        spriteRes = R.drawable.spr_enemy_mage,
        spriteRes2 = R.drawable.spr_enemy_mage2,
        idleFrames = listOf(R.drawable.spr_enemy_mage, R.drawable.spr_enemy_mage3),
        moveFrames = listOf(R.drawable.spr_enemy_mage, R.drawable.spr_enemy_mage3),
        telegraphFrames = listOf(R.drawable.spr_enemy_mage4, R.drawable.spr_enemy_mage2),
        attackFrames = listOf(R.drawable.spr_enemy_mage2, R.drawable.spr_enemy_mage5),
        dodgeFrames = listOf(R.drawable.spr_enemy_mage6)
    ),
    BAT(
        nameFa = "خفاش سایه",
        titleFa = "شکارچی پرنده",
        isBoss = false,
        baseHp = 48,
        baseDamage = 12,
        expReward = 22,
        shardReward = 12,
        width = 78f,
        height = 64f,
        spriteFacesRight = false,
        spriteRes = R.drawable.spr_enemy_bat,
        spriteRes2 = R.drawable.spr_enemy_bat2,
        idleFrames = listOf(R.drawable.spr_enemy_bat, R.drawable.spr_enemy_bat2),
        moveFrames = listOf(R.drawable.spr_enemy_bat, R.drawable.spr_enemy_bat2),
        telegraphFrames = listOf(R.drawable.spr_enemy_bat2),
        attackFrames = listOf(R.drawable.spr_enemy_bat2, R.drawable.spr_enemy_bat),
        dodgeFrames = listOf(R.drawable.spr_enemy_bat2)
    ),
    SPIDER(
        nameFa = "عنکبوت غار",
        titleFa = "کمین‌کننده‌ی سقفی",
        isBoss = false,
        baseHp = 68,
        baseDamage = 16,
        expReward = 28,
        shardReward = 16,
        width = 82f,
        height = 68f,
        spriteFacesRight = false,
        spriteRes = R.drawable.spr_enemy_spider,
        spriteRes2 = R.drawable.spr_enemy_spider2,
        idleFrames = listOf(R.drawable.spr_enemy_spider),
        moveFrames = listOf(R.drawable.spr_enemy_spider, R.drawable.spr_enemy_spider2),
        telegraphFrames = listOf(R.drawable.spr_enemy_spider2),
        attackFrames = listOf(R.drawable.spr_enemy_spider2),
        dodgeFrames = listOf(R.drawable.spr_enemy_spider)
    ),
    ASSASSIN(
        nameFa = "قاتل سایه‌رو",
        titleFa = "خنجرزن چابک و پرنده",
        isBoss = false,
        baseHp = 82,
        baseDamage = 21,
        expReward = 44,
        shardReward = 26,
        width = 76f,
        height = 108f,
        spriteFacesRight = true,
        spriteRes = R.drawable.spr_enemy_assassin,
        spriteRes2 = R.drawable.spr_enemy_assassin2,
        idleFrames = listOf(R.drawable.spr_enemy_assassin),
        moveFrames = listOf(R.drawable.spr_enemy_assassin, R.drawable.spr_enemy_assassin2),
        telegraphFrames = listOf(R.drawable.spr_enemy_assassin, R.drawable.spr_enemy_assassin2),
        attackFrames = listOf(R.drawable.spr_enemy_assassin2),
        dodgeFrames = listOf(R.drawable.spr_enemy_assassin)
    ),
    BRUTE(
        nameFa = "غول سپرآهنین",
        titleFa = "نگهبان سنگین — دفع ضربه از روبه‌رو",
        isBoss = false,
        baseHp = 152,
        baseDamage = 26,
        expReward = 64,
        shardReward = 38,
        width = 96f,
        height = 132f,
        spriteFacesRight = true,
        spriteRes = R.drawable.spr_enemy_brute,
        spriteRes2 = R.drawable.spr_enemy_brute2,
        idleFrames = listOf(R.drawable.spr_enemy_brute, R.drawable.spr_enemy_brute6),
        moveFrames = listOf(R.drawable.spr_enemy_brute, R.drawable.spr_enemy_brute3, R.drawable.spr_enemy_brute6, R.drawable.spr_enemy_brute3),
        telegraphFrames = listOf(R.drawable.spr_enemy_brute4, R.drawable.spr_enemy_brute2),
        attackFrames = listOf(R.drawable.spr_enemy_brute2, R.drawable.spr_enemy_brute5),
        dodgeFrames = listOf(R.drawable.spr_enemy_brute6)
    ),
    BOSS_KLAUS(
        nameFa = "کلاوس (همراه وروکا)",
        titleFa = "دوقلوهای ساحر — سارقان دستکش وُگائو",
        isBoss = true,
        baseHp = 420,
        baseDamage = 23,
        expReward = 180,
        shardReward = 100,
        width = 116f,
        height = 146f,
        spriteFacesRight = false,
        spriteRes = R.drawable.spr_boss_klaus,
        spriteRes2 = R.drawable.spr_boss_klaus2,
        portraitRes = R.drawable.img_port_klaus,
        idleFrames = listOf(R.drawable.spr_boss_klaus, R.drawable.spr_boss_klaus3),
        moveFrames = listOf(R.drawable.spr_boss_klaus, R.drawable.spr_boss_klaus3),
        telegraphFrames = listOf(R.drawable.spr_boss_klaus4, R.drawable.spr_boss_klaus2),
        attackFrames = listOf(R.drawable.spr_boss_klaus2, R.drawable.spr_boss_klaus5),
        dodgeFrames = listOf(R.drawable.spr_boss_klaus6)
    ),
    BOSS_RUKHMINI(
        nameFa = "روخمینی",
        titleFa = "نگهبان زیرک شهر گمشده",
        isBoss = true,
        baseHp = 560,
        baseDamage = 27,
        expReward = 240,
        shardReward = 135,
        width = 122f,
        height = 142f,
        spriteFacesRight = false,
        spriteRes = R.drawable.spr_boss_rukhmini,
        spriteRes2 = R.drawable.spr_boss_rukhmini2,
        portraitRes = R.drawable.img_port_rukhmini,
        idleFrames = listOf(R.drawable.spr_boss_rukhmini, R.drawable.spr_boss_rukhmini3),
        moveFrames = listOf(R.drawable.spr_boss_rukhmini, R.drawable.spr_boss_rukhmini3),
        telegraphFrames = listOf(R.drawable.spr_boss_rukhmini4, R.drawable.spr_boss_rukhmini2),
        attackFrames = listOf(R.drawable.spr_boss_rukhmini2, R.drawable.spr_boss_rukhmini5),
        dodgeFrames = listOf(R.drawable.spr_boss_rukhmini6)
    ),
    BOSS_KYLE(
        nameFa = "کایل",
        titleFa = "ساحر طوفان و باد",
        isBoss = true,
        baseHp = 710,
        baseDamage = 31,
        expReward = 310,
        shardReward = 175,
        width = 118f,
        height = 150f,
        spriteFacesRight = false,
        spriteRes = R.drawable.spr_boss_kyle,
        spriteRes2 = R.drawable.spr_boss_kyle2,
        portraitRes = R.drawable.img_port_kyle,
        idleFrames = listOf(R.drawable.spr_boss_kyle, R.drawable.spr_boss_kyle3),
        moveFrames = listOf(R.drawable.spr_boss_kyle, R.drawable.spr_boss_kyle3),
        telegraphFrames = listOf(R.drawable.spr_boss_kyle4, R.drawable.spr_boss_kyle2),
        attackFrames = listOf(R.drawable.spr_boss_kyle2, R.drawable.spr_boss_kyle5),
        dodgeFrames = listOf(R.drawable.spr_boss_kyle6)
    ),
    BOSS_ALFRED(
        nameFa = "سر آلفرد",
        titleFa = "شوالیه‌ی سقوط‌کرده‌ی قلعه‌ی طوفان",
        isBoss = true,
        baseHp = 920,
        baseDamage = 36,
        expReward = 440,
        shardReward = 260,
        width = 132f,
        height = 164f,
        spriteFacesRight = false,
        spriteRes = R.drawable.spr_boss_alfred,
        spriteRes2 = R.drawable.spr_boss_alfred2,
        portraitRes = R.drawable.img_port_alfred,
        idleFrames = listOf(R.drawable.spr_boss_alfred, R.drawable.spr_boss_alfred3),
        moveFrames = listOf(R.drawable.spr_boss_alfred, R.drawable.spr_boss_alfred3),
        telegraphFrames = listOf(R.drawable.spr_boss_alfred4, R.drawable.spr_boss_alfred2),
        attackFrames = listOf(R.drawable.spr_boss_alfred2, R.drawable.spr_boss_alfred5),
        dodgeFrames = listOf(R.drawable.spr_boss_alfred6)
    )
}

enum class PlatformStyle { STONE_CHINA, SANDSTONE_INDIA, FLOATING_ISLAND, BASALT_VOLCANO, GOTHIC_CASTLE }

data class PlatformDef(
    val x: Float,
    val y: Float,
    val width: Float,
    val height: Float = 28f,
    val movingAmpY: Float = 0f,
    val movingAmpX: Float = 0f,
    val movingSpeed: Float = 1.4f,
    val isBridge: Boolean = false
)

data class GateDef(
    val id: String,
    val kind: GateKind,
    val x: Float,
    val y: Float,
    val width: Float = 44f,
    val height: Float = 148f
)

data class ChestDef(
    val id: String,
    val x: Float,
    val y: Float,
    val shardReward: Int,
    val grantsPotion: Boolean = false
)

data class EnemySpawnDef(
    val kind: EnemyKind,
    val x: Float,
    val y: Float,
    val patrolHalfRange: Float = 160f,
    val ceilingY: Float = 120f
)

data class StageDef(
    val id: String,
    val realmId: String,
    val order: Int,
    val nameFa: String,
    val subtitleFa: String,
    val hintFa: String,
    val worldWidth: Float,
    val groundY: Float,
    val hasPitHazard: Boolean,
    val style: PlatformStyle,
    @DrawableRes val bgRes: Int,
    val platforms: List<PlatformDef>,
    val gates: List<GateDef>,
    val chests: List<ChestDef>,
    val enemies: List<EnemySpawnDef>,
    val portalX: Float,
    val portalY: Float,
    val rewardRelic: RelicWeapon? = null,
    val isBossStage: Boolean = false,
    val objectiveFa: String = "",
    val routesNoteFa: String = "",
    /** Organic Swordigo-style rolling hills & valleys along the continuous ground. */
    val hills: List<TerrainHill> = emptyList(),
    val rollingAmp: Float = 0f,
    /** Cuttable tall grass, bushes, wooden crates, clay pots & ember crystals. */
    val props: List<BreakablePropDef> = emptyList(),
    /** Environmental crystal puzzle switches linked to RUNE_DOOR gates. */
    val switches: List<CrystalSwitchDef> = emptyList(),
    /** Deadly forged iron spike traps punishing careless platforming. */
    val spikes: List<SpikeTrapDef> = emptyList(),
    /** Ancient carved runic pressure pedestals rewarding exploration & solving puzzles. */
    val pedestals: List<PressurePedestalDef> = emptyList()
) {
    /** True when this stage uses continuous organic rolling terrain instead of pit islands. */
    val hasContinuousTerrain: Boolean get() = !hasPitHazard

    /** Smooth Swordigo ground elevation Y at world coordinate [x] (smaller Y = higher hill). */
    fun groundYAt(x: Float): Float {
        if (hasPitHazard) return groundY
        var y = groundY
        if (rollingAmp > 0.1f) {
            // Smoothly flatten near start (x < 180) and exit portal so spawn & portal sit cleanly
            val edgeFade = ((x - 80f) / 140f).coerceIn(0f, 1f) *
                (((worldWidth - 110f) - x) / 160f).coerceIn(0f, 1f)
            y -= (sin(x * 0.0062f) * rollingAmp + sin(x * 0.0145f + 1.3f) * (rollingAmp * 0.35f)) * edgeFade
        }
        for (h in hills) {
            val dx = abs(x - h.centerX)
            if (dx < h.halfWidth) {
                val t = 0.5f * (1f + cos((PI * dx / h.halfWidth).toFloat()))
                y -= h.height * t
            }
        }
        return y.coerceIn(270f, 650f)
    }

    /** Derivative dy/dx for natural knight tilt while sprinting up and down rolling hills. */
    fun groundSlopeAt(x: Float): Float {
        if (hasPitHazard) return 0f
        val d = 14f
        val y1 = groundYAt((x - d).coerceAtLeast(0f))
        val y2 = groundYAt((x + d).coerceAtMost(worldWidth))
        return (y2 - y1) / (2f * d)
    }
}

data class RealmDef(
    val id: String,
    val chapterFa: String,
    val nameFa: String,
    val locationFa: String,
    val relic: RelicWeapon?,
    val summaryFa: String,
    @DrawableRes val bgRes: Int,
    val stageIds: List<String>
)

data class BountyContractDef(
    val id: String,
    val titleFa: String,
    val rewardShards: Int,
    val rewardPotions: Int = 0,
    val target: Int,
    val progress: (SaveState) -> Int
)

enum class StatChoice { VITALITY, STRENGTH, SHADOW }

/** Completely independent save slot ("اتاق بازی") with its own editable name & isolated progress. */
data class GameRoomSlot(
    val id: String,
    val name: String,
    val createdAtMs: Long,
    val lastPlayedAtMs: Long,
    val save: SaveState
)

data class SaveState(
    val level: Int = 1,
    val exp: Int = 0,
    val statPoints: Int = 0,
    val vitalityPts: Int = 0,
    val strengthPts: Int = 0,
    val shadowPts: Int = 0,
    val soulShards: Int = 60,
    val potions: Int = 2,
    val swordUpgrade: Int = 0,
    val armorUpgrade: Int = 0,
    val shadowCapacityLevel: Int = 0,
    val shadowPowerLevel: Int = 0,
    /** Souls sealed inside the hero's Shadow Sword — summoned as one army ONLY at the final Shadow Altar. */
    val capturedShadows: Map<EnemyKind, Int> = emptyMap(),
    val bestTowerFloor: Int = 0,
    val unlockedRelics: Set<RelicWeapon> = emptySet(),
    val activeRelic: RelicWeapon? = null,
    val unlockedTrinkets: Set<ShadowTrinket> = emptySet(),
    val equippedTrinket: ShadowTrinket? = null,
    val clearedStages: Set<String> = emptySet(),
    val openedChests: Set<String> = emptySet(),
    val claimedContracts: Set<String> = emptySet(),
    val introSeen: Boolean = false,
    val endingSeen: Boolean = false
) {
    /** Hero starts strong right away with the Shadow Sword & Shadow Armor! */
    val maxHp: Int get() = 140 + vitalityPts * 24 + armorUpgrade * 30 + (level - 1) * 12
    val maxShadow: Float get() = (100 + shadowPts * 16 + (level - 1) * 6).toFloat()
    val swordDamage: Int get() = 34 + strengthPts * 6 + swordUpgrade * 11 + (level - 1) * 3
    /** Each armor forge tier grants +6% physical & elemental defense (up to 48% damage reduction). */
    val armorDefensePercent: Int get() = (armorUpgrade * 6).coerceAtMost(48)
    val armorDamageMult: Float get() = 1f - armorDefensePercent / 100f

    /** Deep, long-term RPG progression curve built for weeks of mastery. */
    val expToNextLevel: Int get() = 135 + (level - 1) * 85 + (level - 1) * (level - 1) * 5
    val swordUpgradeCost: Int get() = 55 + swordUpgrade * 55 + swordUpgrade * swordUpgrade * 10
    val armorUpgradeCost: Int get() = 50 + armorUpgrade * 48 + armorUpgrade * armorUpgrade * 9
    val shadowCapUpgradeCost: Int get() = 65 + shadowCapacityLevel * 65 + shadowCapacityLevel * shadowCapacityLevel * 12
    val shadowPowUpgradeCost: Int get() = 60 + shadowPowerLevel * 58 + shadowPowerLevel * shadowPowerLevel * 10

    /** Duration (seconds) that the hero's OWN living shadow twin fights beside him (strictly 3s fierce burst). */
    val shadowTwinDurationSec: Float get() = 3.0f
    /** Damage multiplier of the hero's OWN living shadow twin relative to swordDamage. */
    val shadowTwinPowerMult: Float get() = 1.65f + (shadowPowerLevel + shadowCapacityLevel) * 0.25f
    val totalCapturedShadows: Int get() = capturedShadows.values.sum()
    val hasAllFourRelics: Boolean get() = unlockedRelics.size == RelicWeapon.entries.size

    fun completionPercent(totalStages: Int, totalChests: Int): Int {
        val denom = (totalStages + totalChests + 4).coerceAtLeast(1)
        val num = clearedStages.size.coerceAtMost(totalStages) +
            openedChests.size.coerceAtMost(totalChests) +
            unlockedRelics.size
        return ((num * 100f) / denom).toInt().coerceIn(0, 100)
    }

    fun mergeCapturedShadows(added: Map<EnemyKind, Int>): SaveState {
        if (added.isEmpty()) return this
        val next = capturedShadows.toMutableMap()
        for ((k, v) in added) {
            if (v > 0) next[k] = (next[k] ?: 0) + v
        }
        return copy(capturedShadows = next)
    }

    fun gainExp(amount: Int): SaveState {
        var lvl = level
        var curExp = exp + amount
        var pts = statPoints
        while (true) {
            val need = 135 + (lvl - 1) * 85 + (lvl - 1) * (lvl - 1) * 5
            if (curExp < need) break
            curExp -= need
            lvl++
            pts++
        }
        return copy(level = lvl, exp = curExp, statPoints = pts)
    }

    fun applyStatChoice(choice: StatChoice): SaveState {
        if (statPoints <= 0) return this
        return when (choice) {
            StatChoice.VITALITY -> copy(vitalityPts = vitalityPts + 1, statPoints = statPoints - 1)
            StatChoice.STRENGTH -> copy(strengthPts = strengthPts + 1, statPoints = statPoints - 1)
            StatChoice.SHADOW -> copy(shadowPts = shadowPts + 1, statPoints = statPoints - 1)
        }
    }
}

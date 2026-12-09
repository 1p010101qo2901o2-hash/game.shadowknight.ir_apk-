package game.shadowknight.ir.data

import game.shadowknight.ir.R
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

/**
 * 16 sprawling, Swordigo-inspired handcrafted story stages across 4 grand chapters
 * following Kung Fu Panda: The Dragon Knight's 4-relic global quest, PLUS infinite
 * escalating Endless Shadow Tower floors for weeks/months of progression.
 *
 * Features organic rolling hills & dipped valleys, wooden bridges, horizontal & vertical
 * moving platforms, cuttable grass/bushes/crates/pots/crystals, crystal puzzle switches,
 * elemental relic gates, secret treasure chests, and 4 iconic rival bosses.
 */
object WorldCatalog {

    const val GROUND_Y = 568f

    private fun evalGround(
        x: Float,
        worldW: Float,
        baseY: Float,
        rollingAmp: Float,
        hills: List<TerrainHill>
    ): Float {
        var y = baseY
        if (rollingAmp > 0.1f) {
            val edgeFade = ((x - 80f) / 140f).coerceIn(0f, 1f) *
                (((worldW - 110f) - x) / 160f).coerceIn(0f, 1f)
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

    private fun scatterGroundProps(
        prefix: String,
        worldW: Float,
        rollingAmp: Float,
        hills: List<TerrainHill>,
        primary: BreakableKind,
        secondary: BreakableKind,
        crate: BreakableKind,
        step: Float = 138f,
        shardBase: Int = 5
    ): List<BreakablePropDef> = buildList {
        var idx = 0
        var x = 220f
        while (x < worldW - 220f) {
            val kind = when {
                idx % 5 == 2 -> crate
                idx % 2 == 0 -> primary
                else -> secondary
            }
            val jitter = sin(idx * 2.7f) * 28f
            val px = (x + jitter).coerceIn(200f, worldW - 200f)
            val py = evalGround(px, worldW, GROUND_Y, rollingAmp, hills)
            val isCrate = kind == crate
            add(
                BreakablePropDef(
                    id = "${prefix}_p_$idx",
                    kind = kind,
                    x = px,
                    y = py,
                    shardDrop = if (isCrate) shardBase + 8 else shardBase,
                    expDrop = if (isCrate) 12 else 6
                )
            )
            idx++
            x += step
        }
    }

    private fun scatterPlatformProps(
        prefix: String,
        platforms: List<PlatformDef>,
        kind: BreakableKind,
        shardBase: Int = 7
    ): List<BreakablePropDef> = buildList {
        platforms.forEachIndexed { idx, p ->
            if (p.movingAmpX == 0f && p.movingAmpY == 0f && p.width >= 200f && idx > 0) {
                add(
                    BreakablePropDef(
                        id = "${prefix}_pp_$idx",
                        kind = kind,
                        x = p.x + p.width * 0.25f,
                        y = p.y,
                        shardDrop = shardBase + 4,
                        expDrop = 9
                    )
                )
                if (p.width >= 280f) {
                    add(
                        BreakablePropDef(
                            id = "${prefix}_pp2_$idx",
                            kind = kind,
                            x = p.x + p.width * 0.78f,
                            y = p.y,
                            shardDrop = shardBase + 6,
                            expDrop = 10
                        )
                    )
                }
            }
        }
    }

    val realms: List<RealmDef> = listOf(
        RealmDef(
            id = "realm_china",
            chapterFa = "فصل اول",
            nameFa = "کوهستان وانکون",
            locationFa = "چین",
            relic = RelicWeapon.GAUNTLET,
            summaryFa = "کلاوس و وروکا دستکش وُگائو را ربوده‌اند. از تپه‌های سبز و غارهای بامبو بگذر.",
            bgRes = R.drawable.img_bg_china,
            stageIds = listOf("china_meadow", "china_pass", "china_cavern", "china_shrine")
        ),
        RealmDef(
            id = "realm_india",
            chapterFa = "فصل دوم",
            nameFa = "شهر گمشده",
            locationFa = "هند",
            relic = RelicWeapon.WHIP,
            summaryFa = "در دل تپه‌های شنی و دخمه‌های آتش، روخمینی نگهبان شلاق شعله‌ی بی‌پایان است.",
            bgRes = R.drawable.img_bg_india,
            stageIds = listOf("india_dunes", "india_ruins", "india_catacombs", "india_vault")
        ),
        RealmDef(
            id = "realm_islands",
            chapterFa = "فصل سوم",
            nameFa = "جزایر طوفانی",
            locationFa = "اقیانوس",
            relic = RelicWeapon.HELM,
            summaryFa = "صخره‌ها در هوا شناورند و کایل با قدرت کلاه‌خود بادها در قله کمین کرده است.",
            bgRes = R.drawable.img_bg_islands,
            stageIds = listOf("islands_harbor", "islands_cliffs", "islands_bridge", "islands_peak")
        ),
        RealmDef(
            id = "realm_castle",
            chapterFa = "فصل چهارم",
            nameFa = "تیکال و قلعه‌ی طوفان",
            locationFa = "آتشفشان / انگلستان",
            relic = RelicWeapon.WHEELS,
            summaryFa = "از جنگل و گدازه‌های تیکال تا برج‌های قلعه‌ی سر آلفرد؛ آخرین سلاح اینجاست.",
            bgRes = R.drawable.img_bg_castle,
            stageIds = listOf("tikal_jungle", "volcano_temple", "castle_courtyard", "castle_keep")
        ),
        RealmDef(
            id = "realm_dungeons",
            chapterFa = "جهان مخفی",
            nameFa = "دخمه‌های فراموش‌شده",
            locationFa = "معما و گنج",
            relic = null,
            summaryFa = "۴ دخمه‌ی پیچیده با کلیدهای زمان‌دار، تله‌های مرگبار، آسانسورهای سنگی و صندوق‌های کمیاب.",
            bgRes = R.drawable.img_bg_cursed_forest,
            stageIds = listOf("dungeon_cursed_forest", "dungeon_sunken_crypt", "dungeon_frost_citadel", "dungeon_abyss_labyrinth")
        ),
        RealmDef(
            id = "realm_trials",
            chapterFa = "چالش سخت",
            nameFa = "گودالِ آزمون سایه",
            locationFa = "کولوسئوم کهن",
            relic = null,
            summaryFa = "۴ نبرد بی‌رحمانه در میدان باستانی؛ از محاصره‌ی قاتلان تا رویارویی هم‌زمان با دو باس!",
            bgRes = R.drawable.img_bg_shadow_arena,
            stageIds = listOf("trial_blades", "trial_iron", "trial_rivals", "trial_monarch")
        ),
        RealmDef(
            id = "realm_altar",
            chapterFa = "فصل پایانی",
            nameFa = "محراب لشکر سایه",
            locationFa = "مرز تاریکی",
            relic = null,
            summaryFa = "هر چهار سلاح کامل شد. مُهر شمشیر سایه را بشکن، لشکر سایه را آزاد کن و با سلاح‌ها بر آن فرمان بران.",
            bgRes = R.drawable.img_bg_altar_hall,
            stageIds = listOf("shadow_altar")
        )
    )

    /** Crisp Dragon Knight mission goal & branching route hint for every stage. */
    private val stageObjectivesAndRoutes: Map<String, Pair<String, String>> = mapOf(
        "china_meadow" to ("ردگیری کلاوس و وروکا و گشودن دروازه‌ی معبد" to "مسیر بالا: پل‌های چوبی و صندوق مخفی • مسیر پایین: دره‌های تپه‌ای"),
        "china_pass" to ("پیدا کردن کلید رونی و شکستن دیوار مخفی گردنه" to "مسیر بالا: پل‌های مه‌آلود • مسیر پایین: دیوار ترک‌خورده و کُنج صندوق"),
        "china_cavern" to ("آزاد کردن هر ۲ قفل غار بامبو در دو سطح" to "مسیر بالا: طاق غار و آسانسور • مسیر پایین: گذرگاه عنکبوت‌ها"),
        "china_shrine" to ("شکست دادن کلاوس و وروکا و بازپس‌گیری دستکش وُگائو" to "آرنا سه‌سکویی برای جاخالی دادن از موج خاک"),
        "india_dunes" to ("عبور از تپه‌های شنی و فتح دروازه‌ی شهر گمشده" to "مسیر بالا: تاج شن‌زار و پل • مسیر پایین: معدن کوزه‌ها"),
        "india_ruins" to ("باز کردن سه مانع کهن در دل ویرانه‌های هند" to "مسیر بالا: طاق سنگی و کلید • مسیر پایین: تالار دیوارهای سنگی"),
        "india_catacombs" to ("یافتن کلید شعله در دو طبقه‌ی دخمه‌های روخمینی" to "مسیر بالا: گذرگاه مشعل‌ها • مسیر پایین: راهروی نگهبانان"),
        "india_vault" to ("مغلوب کردن روخمینی و تصاحب شلاق شعله‌ی بی‌پایان" to "سکوهای جانبی برای فرار از شلاق آتشین"),
        "islands_harbor" to ("سوزاندن ریشه‌های تاریک و گشودن اسکله‌ی فروزان" to "مسیر بالا: دکل‌ها و پل معلق • مسیر پایین: ساحل طوفانی"),
        "islands_cliffs" to ("عبور از صخره‌های شناور بر فراز گرداب اقیانوس" to "مسیر بالا: صخره‌های مرتفع • مسیر پایین: جزایر متحرک"),
        "islands_bridge" to ("بیدار کردن کلید طوفان روی بلندترین پل ابری" to "مسیر بالا: پل‌های طوفانی • مسیر پایین: پرتگاه باد"),
        "islands_peak" to ("دفع طوفان‌های کایل و آزادسازی کلاه‌خود بادها" to "سکوهای متحرک برای حمله در ارتفاع"),
        "tikal_jungle" to ("شکافتن جنگل تیکال و رسیدن به دامنه‌ی آتشفشان" to "مسیر بالا: تاج درختان کهن • مسیر پایین: مرداب خاکستر"),
        "volcano_temple" to ("عبور از دریاچه‌ی مذاب و فعال‌سازی ستون رعد" to "مسیر بالا: تاق‌های بازالت • مسیر پایین: سنگ‌فرش مذاب"),
        "castle_courtyard" to ("زدن ۲ کلید رونی در برج‌های دوقلوی قلعه‌ی طوفان" to "مسیر بالا: برجک‌های نگهبانی • مسیر پایین: حیاط دژ"),
        "castle_keep" to ("نبرد سرنوشت با سر آلفرد و گرفتن چرخ‌های طوفان" to "تالار تخت‌گاه با سه ارتفاع نبرد"),
        "dungeon_cursed_forest" to ("فعال کردن هر ۲ کلید رونی جنگل و گشودن گنجینه" to "مسیر بالا: شاخسار تاریک • مسیر پایین: پل تله‌های نیزه‌ای"),
        "dungeon_sunken_crypt" to ("زدن ۲ کلید زمان‌دار ظرف ۱۸ ثانیه پیش از قفل مجدد" to "مسیر بالا: آسانسور سنگی • مسیر پایین: سردابه‌ی نیزه‌دار"),
        "dungeon_frost_citadel" to ("فتح ۲ کلید رونی روی پل‌های یخ‌زده بدون سقوط" to "مسیر بالا: تاج دژ یخی • مسیر پایین: گذرگاه پرتگاهی"),
        "dungeon_abyss_labyrinth" to ("یافتن هر ۳ کلید هزارتوی ژرفا در بلندترین نقاط" to "مسیر بالا: قله‌های هزارتو • مسیر پایین: تالار تله‌ها"),
        "trial_blades" to ("پاک‌سازی موج قاتلان و ساحران کولوسئوم" to "میدان سه‌طبقه‌ی آزمایش"),
        "trial_iron" to ("درهم شکستن صف غول‌های سپرآهنین از پشت یا هوا" to "میدان سه‌طبقه‌ی آزمایش"),
        "trial_rivals" to ("شکست هم‌زمان کلاوس و روخمینی در آرنا" to "میدان سه‌طبقه‌ی آزمایش"),
        "trial_monarch" to ("پیروزی بر کایل و سر آلفرد برای لقب فرمانروای سایه" to "سخت‌ترین آرنای بازی")
    )

    val stages: List<StageDef> = buildList {
        // ==================== CHAPTER 1: CHINA (Lush Rolling Grass Hills) ====================
        run {
            val w = 4200f
            val hills = listOf(
                TerrainHill(640f, 340f, 88f),
                TerrainHill(1260f, 290f, -46f),
                TerrainHill(1920f, 410f, 124f),
                TerrainHill(2680f, 320f, -52f),
                TerrainHill(3320f, 380f, 108f)
            )
            fun gy(x: Float) = evalGround(x, w, GROUND_Y, 16f, hills)
            val plats = listOf(
                PlatformDef(960f, 470f, 280f, 22f, isBridge = true),
                PlatformDef(1420f, 410f, 220f),
                PlatformDef(1760f, 320f, 250f),
                PlatformDef(2290f, 445f, 210f, movingAmpY = 32f, movingSpeed = 1.4f),
                PlatformDef(2560f, 495f, 260f, 22f, isBridge = true),
                PlatformDef(2940f, 360f, 220f),
                PlatformDef(3220f, 295f, 210f),
                PlatformDef(3680f, 430f, 220f)
            )
            add(
                StageDef(
                    id = "china_meadow", realmId = "realm_china", order = 1,
                    nameFa = "تپه‌های سبز وانکون", subtitleFa = "آغاز تعقیب",
                    hintFa = "علف‌ها را با شمشیر بزن تا روح و جان پیدا کنی؛ کلید کریستالی در را باز می‌کند.",
                    worldWidth = w, groundY = GROUND_Y, hasPitHazard = false,
                    style = PlatformStyle.STONE_CHINA, bgRes = R.drawable.img_bg_china,
                    hills = hills, rollingAmp = 16f,
                    platforms = plats,
                    gates = listOf(
                        GateDef("gate_meadow_rune", GateKind.RUNE_DOOR, 2980f, gy(2980f) - 150f)
                    ),
                    switches = listOf(
                        CrystalSwitchDef("sw_meadow_1", 2990f, 360f - 44f, "gate_meadow_rune")
                    ),
                    chests = listOf(
                        ChestDef("ch_meadow_1", 1880f, 320f, shardReward = 45),
                        ChestDef("ch_meadow_2", 3120f, gy(3120f), shardReward = 80, grantsPotion = true),
                        ChestDef("ch_meadow_3", 3325f, 295f, shardReward = 65)
                    ),
                    enemies = listOf(
                        EnemySpawnDef(EnemyKind.GUARD, 560f, gy(560f), 140f),
                        EnemySpawnDef(EnemyKind.BAT, 900f, 280f, 170f),
                        EnemySpawnDef(EnemyKind.GUARD, 1240f, gy(1240f), 160f),
                        EnemySpawnDef(EnemyKind.MAGE, 1520f, 410f, 80f),
                        EnemySpawnDef(EnemyKind.GUARD, 1950f, gy(1950f), 170f),
                        EnemySpawnDef(EnemyKind.BAT, 2400f, 250f, 180f),
                        EnemySpawnDef(EnemyKind.GUARD, 2720f, gy(2720f), 150f),
                        EnemySpawnDef(EnemyKind.MAGE, 3320f, gy(3320f), 120f),
                        EnemySpawnDef(EnemyKind.GUARD, 3760f, gy(3760f), 140f)
                    ),
                    props = scatterGroundProps("cm", w, 16f, hills, BreakableKind.TALL_GRASS, BreakableKind.BUSH, BreakableKind.WOOD_CRATE, 130f, 5),
                    portalX = w - 160f, portalY = gy(w - 160f)
                )
            )
        }

        run {
            val w = 4600f
            val hills = listOf(
                TerrainHill(540f, 300f, 110f),
                TerrainHill(1180f, 360f, 145f),
                TerrainHill(1820f, 300f, -58f),
                TerrainHill(2540f, 420f, 130f),
                TerrainHill(3380f, 360f, 95f),
                TerrainHill(3960f, 310f, -40f)
            )
            fun gy(x: Float) = evalGround(x, w, GROUND_Y, 20f, hills)
            add(
                StageDef(
                    id = "china_pass", realmId = "realm_china", order = 2,
                    nameFa = "گردنه‌ی مه‌آلود وانکون", subtitleFa = "تعقیب سارقان دستکش وُگائو",
                    hintFa = "مسیرهای بالایی و دیوار ترک‌خورده پر از صندوقچه‌ی مخفی‌اند.",
                    worldWidth = w, groundY = GROUND_Y, hasPitHazard = false,
                    style = PlatformStyle.STONE_CHINA, bgRes = R.drawable.img_bg_china,
                    hills = hills, rollingAmp = 20f,
                    platforms = listOf(
                        PlatformDef(380f, 385f, 220f),
                        PlatformDef(740f, 310f, 240f, isBridge = true),
                        PlatformDef(1490f, 370f, 210f, movingAmpX = 75f, movingSpeed = 1.2f),
                        PlatformDef(1830f, 455f, 240f, isBridge = true),
                        PlatformDef(2140f, 330f, 220f),
                        PlatformDef(2960f, 395f, 220f, movingAmpY = 38f, movingSpeed = 1.5f),
                        PlatformDef(3320f, 315f, 260f),
                        PlatformDef(3860f, 420f, 240f)
                    ),
                    gates = listOf(
                        GateDef("gate_china_secret", GateKind.CRACKED_WALL, 1890f, gy(1890f) - 148f),
                        GateDef("gate_pass_rune", GateKind.RUNE_DOOR, 3620f, gy(3620f) - 148f)
                    ),
                    switches = listOf(
                        CrystalSwitchDef("sw_pass_1", 3450f, 315f - 44f, "gate_pass_rune")
                    ),
                    chests = listOf(
                        ChestDef("ch_china_1", 830f, 310f, shardReward = 55),
                        ChestDef("ch_china_secret", 2010f, gy(2010f), shardReward = 110, grantsPotion = true),
                        ChestDef("ch_china_3", 3740f, gy(3740f), shardReward = 95, grantsPotion = true)
                    ),
                    enemies = listOf(
                        EnemySpawnDef(EnemyKind.GUARD, 560f, gy(560f), 140f),
                        EnemySpawnDef(EnemyKind.BAT, 860f, 240f, 180f),
                        EnemySpawnDef(EnemyKind.MAGE, 1180f, gy(1180f), 100f),
                        EnemySpawnDef(EnemyKind.GUARD, 1680f, gy(1680f), 150f),
                        EnemySpawnDef(EnemyKind.SPIDER, 2250f, 130f, 120f, ceilingY = 110f),
                        EnemySpawnDef(EnemyKind.GUARD, 2560f, gy(2560f), 170f),
                        EnemySpawnDef(EnemyKind.MAGE, 3390f, 315f, 90f),
                        EnemySpawnDef(EnemyKind.BAT, 3680f, 230f, 190f),
                        EnemySpawnDef(EnemyKind.GUARD, 4120f, gy(4120f), 160f)
                    ),
                    props = scatterGroundProps("cp", w, 20f, hills, BreakableKind.TALL_GRASS, BreakableKind.BUSH, BreakableKind.WOOD_CRATE, 140f, 6),
                    portalX = w - 160f, portalY = gy(w - 160f)
                )
            )
        }

        run {
            val w = 4800f
            val hills = listOf(
                TerrainHill(720f, 360f, -68f),
                TerrainHill(1480f, 380f, 115f),
                TerrainHill(2240f, 400f, -72f),
                TerrainHill(3060f, 390f, 138f),
                TerrainHill(3880f, 360f, -54f)
            )
            fun gy(x: Float) = evalGround(x, w, GROUND_Y, 18f, hills)
            add(
                StageDef(
                    id = "china_cavern", realmId = "realm_china", order = 3,
                    nameFa = "غار بامبو و آبشار", subtitleFa = "دره‌های پنهان وانکون",
                    hintFa = "عنکبوت‌های سقفی و دو کلید کریستالی در مسیر معبدند.",
                    worldWidth = w, groundY = GROUND_Y, hasPitHazard = false,
                    style = PlatformStyle.STONE_CHINA, bgRes = R.drawable.img_bg_crypt_deep,
                    hills = hills, rollingAmp = 18f,
                    platforms = listOf(
                        PlatformDef(460f, 470f, 260f, isBridge = true),
                        PlatformDef(860f, 390f, 220f, movingAmpY = 44f, movingSpeed = 1.6f),
                        PlatformDef(1220f, 315f, 240f),
                        PlatformDef(1920f, 450f, 280f, isBridge = true),
                        PlatformDef(2280f, 355f, 210f, movingAmpX = 95f, movingSpeed = 1.3f),
                        PlatformDef(2760f, 300f, 220f),
                        PlatformDef(3440f, 410f, 240f),
                        PlatformDef(3860f, 320f, 250f, movingAmpY = 34f, movingSpeed = 1.7f),
                        PlatformDef(4240f, 430f, 230f)
                    ),
                    gates = listOf(
                        GateDef("gate_cav_1", GateKind.RUNE_DOOR, 1680f, gy(1680f) - 150f),
                        GateDef("gate_cav_2", GateKind.RUNE_DOOR, 3580f, gy(3580f) - 150f)
                    ),
                    switches = listOf(
                        CrystalSwitchDef("sw_cav_1", 1330f, 315f - 44f, "gate_cav_1"),
                        CrystalSwitchDef("sw_cav_2", 2870f, 300f - 44f, "gate_cav_2")
                    ),
                    chests = listOf(
                        ChestDef("ch_cav_1", 720f, gy(720f), shardReward = 70),
                        ChestDef("ch_cav_2", 1775f, gy(1775f), shardReward = 115, grantsPotion = true),
                        ChestDef("ch_cav_3", 3695f, gy(3695f), shardReward = 125, grantsPotion = true)
                    ),
                    enemies = listOf(
                        EnemySpawnDef(EnemyKind.SPIDER, 680f, 130f, 130f, 110f),
                        EnemySpawnDef(EnemyKind.GUARD, 1020f, gy(1020f), 150f),
                        EnemySpawnDef(EnemyKind.MAGE, 1480f, gy(1480f), 120f),
                        EnemySpawnDef(EnemyKind.BAT, 2050f, 230f, 190f),
                        EnemySpawnDef(EnemyKind.SPIDER, 2440f, 120f, 140f, 105f),
                        EnemySpawnDef(EnemyKind.GUARD, 2720f, gy(2720f), 180f),
                        EnemySpawnDef(EnemyKind.MAGE, 3100f, gy(3100f), 130f),
                        EnemySpawnDef(EnemyKind.GUARD, 3890f, gy(3890f), 170f),
                        EnemySpawnDef(EnemyKind.SPIDER, 4120f, 125f, 120f, 105f),
                        EnemySpawnDef(EnemyKind.MAGE, 4340f, 430f, 90f)
                    ),
                    props = scatterGroundProps("cc", w, 18f, hills, BreakableKind.BUSH, BreakableKind.WOOD_CRATE, BreakableKind.CLAY_POT, 150f, 7),
                    portalX = w - 160f, portalY = gy(w - 160f)
                )
            )
        }

        add(
            StageDef(
                id = "china_shrine", realmId = "realm_china", order = 4,
                nameFa = "معبد کوهستان وانکون", subtitleFa = "نبرد با کلاوس و وروکا",
                hintFa = "وقتی کلاوس با دستکش وُگائو یورش آورد، با جهش سایه‌ای عبور کن!",
                worldWidth = 1760f, groundY = GROUND_Y, hasPitHazard = false,
                style = PlatformStyle.STONE_CHINA, bgRes = R.drawable.img_bg_china_shrine,
                hills = listOf(TerrainHill(880f, 520f, 34f)),
                platforms = listOf(
                    PlatformDef(240f, 415f, 220f),
                    PlatformDef(760f, 325f, 240f, isBridge = true),
                    PlatformDef(1260f, 415f, 220f)
                ),
                gates = emptyList(),
                chests = listOf(ChestDef("ch_china_boss", 1540f, GROUND_Y, shardReward = 110, grantsPotion = true)),
                enemies = listOf(EnemySpawnDef(EnemyKind.BOSS_KLAUS, 1140f, GROUND_Y, 420f)),
                props = listOf(
                    BreakablePropDef("cb_1", BreakableKind.CLAY_POT, 290f, 415f, 12, 10),
                    BreakablePropDef("cb_2", BreakableKind.CLAY_POT, 1410f, 415f, 12, 10)
                ),
                portalX = 1620f, portalY = GROUND_Y,
                rewardRelic = RelicWeapon.GAUNTLET, isBossStage = true
            )
        )

        // ==================== CHAPTER 2: INDIA (Golden Dunes & Lost City) ====================
        run {
            val w = 4800f
            val hills = listOf(
                TerrainHill(650f, 420f, 118f),
                TerrainHill(1440f, 380f, -52f),
                TerrainHill(2240f, 460f, 142f),
                TerrainHill(3080f, 350f, -60f),
                TerrainHill(3860f, 440f, 128f)
            )
            fun gy(x: Float) = evalGround(x, w, GROUND_Y, 22f, hills)
            add(
                StageDef(
                    id = "india_dunes", realmId = "realm_india", order = 5,
                    nameFa = "تپه‌های شنی طلایی", subtitleFa = "دروازه‌ی شهر گمشده",
                    hintFa = "کوزه‌های سفالی را بشکن و دیوارهای سنگی را با دستکش وُگائو خرد کن.",
                    worldWidth = w, groundY = GROUND_Y, hasPitHazard = false,
                    style = PlatformStyle.SANDSTONE_INDIA, bgRes = R.drawable.img_bg_india,
                    hills = hills, rollingAmp = 22f,
                    platforms = listOf(
                        PlatformDef(420f, 380f, 230f),
                        PlatformDef(1080f, 420f, 260f, isBridge = true),
                        PlatformDef(1620f, 345f, 230f, movingAmpX = 85f, movingSpeed = 1.3f),
                        PlatformDef(2140f, 295f, 240f),
                        PlatformDef(2760f, 445f, 270f, isBridge = true),
                        PlatformDef(3220f, 360f, 220f, movingAmpY = 40f, movingSpeed = 1.6f),
                        PlatformDef(3720f, 305f, 250f),
                        PlatformDef(4220f, 415f, 230f)
                    ),
                    gates = listOf(
                        GateDef("gate_dunes_wall", GateKind.CRACKED_WALL, 2600f, gy(2600f) - 150f)
                    ),
                    chests = listOf(
                        ChestDef("ch_dunes_1", 1210f, 420f, shardReward = 80),
                        ChestDef("ch_dunes_2", 2710f, gy(2710f), shardReward = 130, grantsPotion = true),
                        ChestDef("ch_dunes_3", 3845f, 305f, shardReward = 105)
                    ),
                    enemies = listOf(
                        EnemySpawnDef(EnemyKind.GUARD, 620f, gy(620f), 160f),
                        EnemySpawnDef(EnemyKind.BAT, 980f, 240f, 180f),
                        EnemySpawnDef(EnemyKind.MAGE, 1420f, gy(1420f), 130f),
                        EnemySpawnDef(EnemyKind.GUARD, 1960f, gy(1960f), 160f),
                        EnemySpawnDef(EnemyKind.MAGE, 2250f, 295f, 80f),
                        EnemySpawnDef(EnemyKind.GUARD, 2980f, gy(2980f), 170f),
                        EnemySpawnDef(EnemyKind.BAT, 3480f, 220f, 200f),
                        EnemySpawnDef(EnemyKind.MAGE, 3820f, gy(3820f), 140f),
                        EnemySpawnDef(EnemyKind.GUARD, 4340f, gy(4340f), 160f)
                    ),
                    props = scatterGroundProps("id", w, 22f, hills, BreakableKind.CLAY_POT, BreakableKind.TALL_GRASS, BreakableKind.WOOD_CRATE, 148f, 8),
                    portalX = w - 160f, portalY = gy(w - 160f)
                )
            )
        }

        run {
            val w = 5000f
            val hills = listOf(
                TerrainHill(600f, 320f, 92f),
                TerrainHill(1380f, 380f, -64f),
                TerrainHill(2180f, 360f, 118f),
                TerrainHill(3020f, 400f, -58f),
                TerrainHill(3840f, 380f, 134f),
                TerrainHill(4420f, 300f, 64f)
            )
            fun gy(x: Float) = evalGround(x, w, GROUND_Y, 17f, hills)
            add(
                StageDef(
                    id = "india_ruins", realmId = "realm_india", order = 6,
                    nameFa = "خرابه‌های شهر گمشده", subtitleFa = "تله‌های معبد زیرزمینی",
                    hintFa = "دیوارهای ترک‌خورده را بشکن و با موج سایه کلید کریستالی را بزن!",
                    worldWidth = w, groundY = GROUND_Y, hasPitHazard = false,
                    style = PlatformStyle.SANDSTONE_INDIA, bgRes = R.drawable.img_bg_india,
                    hills = hills, rollingAmp = 17f,
                    platforms = listOf(
                        PlatformDef(340f, 420f, 230f),
                        PlatformDef(740f, 340f, 240f),
                        PlatformDef(1240f, 440f, 260f, isBridge = true),
                        PlatformDef(1660f, 355f, 240f, movingAmpY = 38f, movingSpeed = 1.5f),
                        PlatformDef(2060f, 285f, 240f),
                        PlatformDef(2580f, 415f, 240f, movingAmpX = 90f, movingSpeed = 1.4f),
                        PlatformDef(3040f, 340f, 250f),
                        PlatformDef(3520f, 410f, 230f),
                        PlatformDef(3920f, 290f, 240f)
                    ),
                    gates = listOf(
                        GateDef("gate_india_wall", GateKind.CRACKED_WALL, 1010f, gy(1010f) - 148f),
                        GateDef("gate_india_roots", GateKind.DARK_ROOTS, 2420f, gy(2420f) - 148f),
                        GateDef("gate_india_rune", GateKind.RUNE_DOOR, 4220f, gy(4220f) - 148f)
                    ),
                    switches = listOf(
                        CrystalSwitchDef("sw_india_1", 4040f, 290f - 44f, "gate_india_rune")
                    ),
                    chests = listOf(
                        ChestDef("ch_india_1", 1110f, gy(1110f), shardReward = 95, grantsPotion = true),
                        ChestDef("ch_india_2", 2525f, gy(2525f), shardReward = 140, grantsPotion = true),
                        ChestDef("ch_india_3", 4340f, gy(4340f), shardReward = 135)
                    ),
                    enemies = listOf(
                        EnemySpawnDef(EnemyKind.SPIDER, 540f, 130f, 120f, 110f),
                        EnemySpawnDef(EnemyKind.GUARD, 660f, gy(660f), 150f),
                        EnemySpawnDef(EnemyKind.MAGE, 840f, 340f, 90f),
                        EnemySpawnDef(EnemyKind.SPIDER, 1380f, 130f, 130f, 110f),
                        EnemySpawnDef(EnemyKind.MAGE, 1740f, gy(1740f), 120f),
                        EnemySpawnDef(EnemyKind.BAT, 2140f, 210f, 190f),
                        EnemySpawnDef(EnemyKind.GUARD, 2980f, gy(2980f), 170f),
                        EnemySpawnDef(EnemyKind.MAGE, 3140f, 340f, 90f),
                        EnemySpawnDef(EnemyKind.SPIDER, 3620f, 120f, 130f, 105f),
                        EnemySpawnDef(EnemyKind.GUARD, 4480f, gy(4480f), 170f)
                    ),
                    props = scatterGroundProps("ir", w, 17f, hills, BreakableKind.CLAY_POT, BreakableKind.BUSH, BreakableKind.WOOD_CRATE, 152f, 9),
                    portalX = w - 160f, portalY = gy(w - 160f)
                )
            )
        }

        run {
            val w = 5200f
            val hills = listOf(
                TerrainHill(780f, 350f, -70f),
                TerrainHill(1560f, 400f, 132f),
                TerrainHill(2420f, 380f, -66f),
                TerrainHill(3260f, 420f, 148f),
                TerrainHill(4120f, 380f, -58f)
            )
            fun gy(x: Float) = evalGround(x, w, GROUND_Y, 19f, hills)
            add(
                StageDef(
                    id = "india_catacombs", realmId = "realm_india", order = 7,
                    nameFa = "دخمه‌های آتشین", subtitleFa = "گذرگاه مخفی روخمینی",
                    hintFa = "نبردهای سنگین در دو طبقه‌ی بالا و پایین!",
                    worldWidth = w, groundY = GROUND_Y, hasPitHazard = false,
                    style = PlatformStyle.SANDSTONE_INDIA, bgRes = R.drawable.img_bg_india_vault,
                    hills = hills, rollingAmp = 19f,
                    platforms = listOf(
                        PlatformDef(420f, 440f, 260f),
                        PlatformDef(820f, 350f, 240f, movingAmpY = 42f, movingSpeed = 1.7f),
                        PlatformDef(1240f, 280f, 250f, isBridge = true),
                        PlatformDef(1920f, 415f, 240f),
                        PlatformDef(2320f, 330f, 240f, movingAmpX = 100f, movingSpeed = 1.5f),
                        PlatformDef(2840f, 405f, 250f, isBridge = true),
                        PlatformDef(3320f, 285f, 260f),
                        PlatformDef(3840f, 420f, 250f),
                        PlatformDef(4280f, 335f, 240f, movingAmpY = 38f, movingSpeed = 1.8f)
                    ),
                    gates = listOf(
                        GateDef("gate_cat_1", GateKind.CRACKED_WALL, 1780f, gy(1780f) - 150f),
                        GateDef("gate_cat_2", GateKind.RUNE_DOOR, 3700f, gy(3700f) - 150f)
                    ),
                    switches = listOf(
                        CrystalSwitchDef("sw_cat_1", 3450f, 285f - 44f, "gate_cat_2")
                    ),
                    chests = listOf(
                        ChestDef("ch_cat_1", 1365f, 280f, shardReward = 110),
                        ChestDef("ch_cat_2", 1885f, gy(1885f), shardReward = 145, grantsPotion = true),
                        ChestDef("ch_cat_3", 3810f, gy(3810f), shardReward = 160, grantsPotion = true)
                    ),
                    enemies = listOf(
                        EnemySpawnDef(EnemyKind.GUARD, 560f, gy(560f), 160f),
                        EnemySpawnDef(EnemyKind.SPIDER, 920f, 120f, 130f, 100f),
                        EnemySpawnDef(EnemyKind.MAGE, 1340f, 280f, 90f),
                        EnemySpawnDef(EnemyKind.GUARD, 1560f, gy(1560f), 170f),
                        EnemySpawnDef(EnemyKind.BAT, 2120f, 220f, 200f),
                        EnemySpawnDef(EnemyKind.GUARD, 2480f, gy(2480f), 170f),
                        EnemySpawnDef(EnemyKind.MAGE, 2940f, 405f, 100f),
                        EnemySpawnDef(EnemyKind.SPIDER, 3380f, 120f, 140f, 100f),
                        EnemySpawnDef(EnemyKind.GUARD, 4080f, gy(4080f), 180f),
                        EnemySpawnDef(EnemyKind.MAGE, 4480f, gy(4480f), 130f),
                        EnemySpawnDef(EnemyKind.GUARD, 4720f, gy(4720f), 160f)
                    ),
                    props = scatterGroundProps("ic", w, 19f, hills, BreakableKind.CLAY_POT, BreakableKind.EMBER_CRYSTAL, BreakableKind.WOOD_CRATE, 156f, 10),
                    portalX = w - 160f, portalY = gy(w - 160f)
                )
            )
        }

        add(
            StageDef(
                id = "india_vault", realmId = "realm_india", order = 8,
                nameFa = "تالار شعله‌ی کهن", subtitleFa = "رویارویی با روخمینی",
                hintFa = "روخمینی سریع است؛ از سکوها برای فرار از موج آتش کمک بگیر.",
                worldWidth = 1800f, groundY = GROUND_Y, hasPitHazard = false,
                style = PlatformStyle.SANDSTONE_INDIA, bgRes = R.drawable.img_bg_india_vault,
                hills = listOf(TerrainHill(900f, 540f, 38f)),
                platforms = listOf(
                    PlatformDef(240f, 415f, 230f),
                    PlatformDef(760f, 320f, 260f, isBridge = true),
                    PlatformDef(1290f, 415f, 230f)
                ),
                gates = emptyList(),
                chests = listOf(ChestDef("ch_india_boss", 1580f, GROUND_Y, shardReward = 150, grantsPotion = true)),
                enemies = listOf(EnemySpawnDef(EnemyKind.BOSS_RUKHMINI, 1180f, GROUND_Y, 440f)),
                props = listOf(
                    BreakablePropDef("ib_1", BreakableKind.CLAY_POT, 310f, 415f, 15, 12),
                    BreakablePropDef("ib_2", BreakableKind.CLAY_POT, 1440f, 415f, 15, 12)
                ),
                portalX = 1660f, portalY = GROUND_Y,
                rewardRelic = RelicWeapon.WHIP, isBossStage = true
            )
        )

        // ==================== CHAPTER 3: STORM ISLANDS ====================
        run {
            val w = 4900f
            val hills = listOf(
                TerrainHill(640f, 380f, 104f),
                TerrainHill(1460f, 340f, -52f),
                TerrainHill(2280f, 440f, 136f),
                TerrainHill(3180f, 360f, -48f),
                TerrainHill(4020f, 400f, 118f)
            )
            fun gy(x: Float) = evalGround(x, w, GROUND_Y, 21f, hills)
            add(
                StageDef(
                    id = "islands_harbor", realmId = "realm_islands", order = 9,
                    nameFa = "بندر مه‌آلود کشتی‌ها", subtitleFa = "ساحل طوفانی",
                    hintFa = "ریشه‌های تاریک را با شلاق شعله بسوزان!",
                    worldWidth = w, groundY = GROUND_Y, hasPitHazard = false,
                    style = PlatformStyle.FLOATING_ISLAND, bgRes = R.drawable.img_bg_islands,
                    hills = hills, rollingAmp = 21f,
                    platforms = listOf(
                        PlatformDef(460f, 410f, 260f, isBridge = true),
                        PlatformDef(1160f, 445f, 290f, isBridge = true),
                        PlatformDef(1680f, 355f, 230f, movingAmpY = 38f, movingSpeed = 1.6f),
                        PlatformDef(2160f, 290f, 250f),
                        PlatformDef(2760f, 430f, 280f, isBridge = true),
                        PlatformDef(3340f, 345f, 230f, movingAmpX = 95f, movingSpeed = 1.4f),
                        PlatformDef(3920f, 305f, 250f)
                    ),
                    gates = listOf(
                        GateDef("gate_harbor_roots", GateKind.DARK_ROOTS, 2620f, gy(2620f) - 150f)
                    ),
                    chests = listOf(
                        ChestDef("ch_harbor_1", 1290f, 445f, shardReward = 115),
                        ChestDef("ch_harbor_2", 2740f, gy(2740f), shardReward = 165, grantsPotion = true),
                        ChestDef("ch_harbor_3", 4040f, 305f, shardReward = 140)
                    ),
                    enemies = listOf(
                        EnemySpawnDef(EnemyKind.GUARD, 600f, gy(600f), 160f),
                        EnemySpawnDef(EnemyKind.BAT, 980f, 220f, 190f),
                        EnemySpawnDef(EnemyKind.MAGE, 1460f, gy(1460f), 130f),
                        EnemySpawnDef(EnemyKind.GUARD, 1980f, gy(1980f), 160f),
                        EnemySpawnDef(EnemyKind.BAT, 2380f, 210f, 200f),
                        EnemySpawnDef(EnemyKind.GUARD, 3040f, gy(3040f), 170f),
                        EnemySpawnDef(EnemyKind.MAGE, 3580f, gy(3580f), 140f),
                        EnemySpawnDef(EnemyKind.BAT, 4120f, 200f, 200f),
                        EnemySpawnDef(EnemyKind.GUARD, 4440f, gy(4440f), 160f)
                    ),
                    props = scatterGroundProps("ih", w, 21f, hills, BreakableKind.TALL_GRASS, BreakableKind.WOOD_CRATE, BreakableKind.BUSH, 150f, 10),
                    portalX = w - 160f, portalY = gy(w - 160f)
                )
            )
        }

        run {
            val plats = listOf(
                PlatformDef(0f, GROUND_Y, 460f, 160f),
                PlatformDef(540f, 490f, 250f, movingAmpY = 32f, movingSpeed = 1.5f),
                PlatformDef(880f, 415f, 290f),
                PlatformDef(1260f, 465f, 240f, movingAmpX = 75f, movingSpeed = 1.3f),
                PlatformDef(1640f, 405f, 340f),
                PlatformDef(2070f, 340f, 240f, movingAmpY = 36f, movingSpeed = 1.6f),
                PlatformDef(2400f, 445f, 290f),
                PlatformDef(2780f, 375f, 230f, movingAmpX = 85f, movingSpeed = 1.4f),
                PlatformDef(3160f, 320f, 300f),
                PlatformDef(3560f, 430f, 250f, movingAmpY = 30f, movingSpeed = 1.6f),
                PlatformDef(3900f, GROUND_Y, 480f, 160f)
            )
            add(
                StageDef(
                    id = "islands_cliffs", realmId = "realm_islands", order = 10,
                    nameFa = "صخره‌های شناور اقیانوس", subtitleFa = "میدان نیروی کلاه‌خود بادها",
                    hintFa = "روی صخره‌های متحرک بپر و مواظب پرتگاه دریا باش!",
                    worldWidth = 4380f, groundY = GROUND_Y, hasPitHazard = true,
                    style = PlatformStyle.FLOATING_ISLAND, bgRes = R.drawable.img_bg_islands,
                    platforms = plats,
                    gates = listOf(
                        GateDef("gate_islands_roots", GateKind.DARK_ROOTS, 1870f, 405f - 148f)
                    ),
                    chests = listOf(
                        ChestDef("ch_islands_1", 1010f, 415f, shardReward = 120),
                        ChestDef("ch_islands_2", 1930f, 405f, shardReward = 175, grantsPotion = true),
                        ChestDef("ch_islands_3", 3310f, 320f, shardReward = 160)
                    ),
                    enemies = listOf(
                        EnemySpawnDef(EnemyKind.BAT, 660f, 270f, 170f),
                        EnemySpawnDef(EnemyKind.MAGE, 1020f, 415f, 95f),
                        EnemySpawnDef(EnemyKind.BAT, 1420f, 230f, 190f),
                        EnemySpawnDef(EnemyKind.GUARD, 1740f, 405f, 95f),
                        EnemySpawnDef(EnemyKind.BAT, 2200f, 200f, 180f),
                        EnemySpawnDef(EnemyKind.MAGE, 2530f, 445f, 95f),
                        EnemySpawnDef(EnemyKind.BAT, 2940f, 210f, 190f),
                        EnemySpawnDef(EnemyKind.GUARD, 3290f, 320f, 105f),
                        EnemySpawnDef(EnemyKind.MAGE, 4040f, GROUND_Y, 100f)
                    ),
                    props = scatterPlatformProps("icf", plats, BreakableKind.WOOD_CRATE, 11),
                    portalX = 4230f, portalY = GROUND_Y
                )
            )
        }

        run {
            val plats = listOf(
                PlatformDef(0f, GROUND_Y, 450f, 160f),
                PlatformDef(540f, 465f, 290f, isBridge = true),
                PlatformDef(920f, 380f, 240f, movingAmpY = 44f, movingSpeed = 1.7f),
                PlatformDef(1260f, 315f, 310f),
                PlatformDef(1660f, 425f, 290f, isBridge = true),
                PlatformDef(2040f, 355f, 240f, movingAmpX = 95f, movingSpeed = 1.5f),
                PlatformDef(2440f, 440f, 340f),
                PlatformDef(2880f, 350f, 250f, movingAmpY = 40f, movingSpeed = 1.8f),
                PlatformDef(3220f, 285f, 310f),
                PlatformDef(3620f, 410f, 300f, isBridge = true),
                PlatformDef(4020f, GROUND_Y, 520f, 160f)
            )
            add(
                StageDef(
                    id = "islands_bridge", realmId = "realm_islands", order = 11,
                    nameFa = "پل طوفان و ابرها", subtitleFa = "ارتفاعات قله‌ی گردباد",
                    hintFa = "کلید کریستالی پل نهایی را باز می‌کند!",
                    worldWidth = 4540f, groundY = GROUND_Y, hasPitHazard = true,
                    style = PlatformStyle.FLOATING_ISLAND, bgRes = R.drawable.img_bg_citadel_sky,
                    platforms = plats,
                    gates = listOf(
                        GateDef("gate_bridge_rune", GateKind.RUNE_DOOR, 4190f, GROUND_Y - 150f)
                    ),
                    switches = listOf(
                        CrystalSwitchDef("sw_bridge_1", 3375f, 285f - 44f, "gate_bridge_rune")
                    ),
                    chests = listOf(
                        ChestDef("ch_bridge_1", 1410f, 315f, shardReward = 145),
                        ChestDef("ch_bridge_2", 2610f, 440f, shardReward = 165, grantsPotion = true),
                        ChestDef("ch_bridge_3", 4290f, GROUND_Y, shardReward = 200, grantsPotion = true)
                    ),
                    enemies = listOf(
                        EnemySpawnDef(EnemyKind.GUARD, 680f, 465f, 100f),
                        EnemySpawnDef(EnemyKind.BAT, 1060f, 220f, 190f),
                        EnemySpawnDef(EnemyKind.MAGE, 1400f, 315f, 100f),
                        EnemySpawnDef(EnemyKind.GUARD, 1800f, 425f, 105f),
                        EnemySpawnDef(EnemyKind.BAT, 2200f, 210f, 200f),
                        EnemySpawnDef(EnemyKind.MAGE, 2580f, 440f, 110f),
                        EnemySpawnDef(EnemyKind.BAT, 3020f, 190f, 200f),
                        EnemySpawnDef(EnemyKind.GUARD, 3360f, 285f, 100f),
                        EnemySpawnDef(EnemyKind.MAGE, 3770f, 410f, 110f),
                        EnemySpawnDef(EnemyKind.GUARD, 4110f, GROUND_Y, 60f)
                    ),
                    props = scatterPlatformProps("ibr", plats, BreakableKind.WOOD_CRATE, 13),
                    portalX = 4400f, portalY = GROUND_Y
                )
            )
        }

        add(
            StageDef(
                id = "islands_peak", realmId = "realm_islands", order = 12,
                nameFa = "قله‌ی گردباد", subtitleFa = "نبرد با کایل، ساحر باد",
                hintFa = "با دفاع دقیق گلوله‌های بادی کایل را به خودش برگردان!",
                worldWidth = 1820f, groundY = GROUND_Y, hasPitHazard = false,
                style = PlatformStyle.FLOATING_ISLAND, bgRes = R.drawable.img_bg_islands_peak,
                hills = listOf(TerrainHill(910f, 540f, 42f)),
                platforms = listOf(
                    PlatformDef(240f, 410f, 240f, movingAmpY = 26f, movingSpeed = 1.4f),
                    PlatformDef(770f, 315f, 260f),
                    PlatformDef(1300f, 410f, 240f, movingAmpY = 26f, movingSpeed = 1.4f)
                ),
                gates = emptyList(),
                chests = listOf(ChestDef("ch_islands_boss", 1600f, GROUND_Y, shardReward = 190, grantsPotion = true)),
                enemies = listOf(EnemySpawnDef(EnemyKind.BOSS_KYLE, 1190f, GROUND_Y, 440f)),
                props = listOf(
                    BreakablePropDef("ip_1", BreakableKind.WOOD_CRATE, 890f, 315f, 18, 15)
                ),
                portalX = 1680f, portalY = GROUND_Y,
                rewardRelic = RelicWeapon.HELM, isBossStage = true
            )
        )

        // ==================== CHAPTER 4: TIKAL & STORM CASTLE ====================
        run {
            val w = 5200f
            val hills = listOf(
                TerrainHill(680f, 400f, 128f),
                TerrainHill(1520f, 360f, -66f),
                TerrainHill(2380f, 450f, 152f),
                TerrainHill(3320f, 380f, -62f),
                TerrainHill(4220f, 440f, 134f)
            )
            fun gy(x: Float) = evalGround(x, w, GROUND_Y, 22f, hills)
            add(
                StageDef(
                    id = "tikal_jungle", realmId = "realm_castle", order = 13,
                    nameFa = "جنگل مه‌آلود تیکال", subtitleFa = "راه آتشفشان کهن",
                    hintFa = "با پرش دوم کلاه‌خود بادها به سکوهای مرتفع برس!",
                    worldWidth = w, groundY = GROUND_Y, hasPitHazard = false,
                    style = PlatformStyle.STONE_CHINA, bgRes = R.drawable.img_bg_volcano,
                    hills = hills, rollingAmp = 22f,
                    platforms = listOf(
                        PlatformDef(420f, 370f, 240f),
                        PlatformDef(860f, 285f, 230f, isBridge = true),
                        PlatformDef(1420f, 430f, 260f, movingAmpY = 44f, movingSpeed = 1.6f),
                        PlatformDef(1920f, 320f, 240f),
                        PlatformDef(2420f, 265f, 250f),
                        PlatformDef(2960f, 410f, 270f, isBridge = true),
                        PlatformDef(3440f, 325f, 230f, movingAmpX = 100f, movingSpeed = 1.5f),
                        PlatformDef(4060f, 280f, 260f),
                        PlatformDef(4560f, 395f, 240f)
                    ),
                    gates = listOf(
                        GateDef("gate_tikal_roots", GateKind.DARK_ROOTS, 1780f, gy(1780f) - 150f),
                        GateDef("gate_tikal_wall", GateKind.CRACKED_WALL, 3860f, gy(3860f) - 150f)
                    ),
                    chests = listOf(
                        ChestDef("ch_tikal_1", 975f, 285f, shardReward = 150),
                        ChestDef("ch_tikal_2", 1890f, gy(1890f), shardReward = 185, grantsPotion = true),
                        ChestDef("ch_tikal_3", 3975f, gy(3975f), shardReward = 210, grantsPotion = true)
                    ),
                    enemies = listOf(
                        EnemySpawnDef(EnemyKind.GUARD, 620f, gy(620f), 170f),
                        EnemySpawnDef(EnemyKind.SPIDER, 1080f, 120f, 140f, 100f),
                        EnemySpawnDef(EnemyKind.MAGE, 1520f, gy(1520f), 130f),
                        EnemySpawnDef(EnemyKind.BAT, 2060f, 200f, 210f),
                        EnemySpawnDef(EnemyKind.GUARD, 2400f, gy(2400f), 170f),
                        EnemySpawnDef(EnemyKind.MAGE, 2520f, 265f, 90f),
                        EnemySpawnDef(EnemyKind.SPIDER, 3120f, 120f, 140f, 100f),
                        EnemySpawnDef(EnemyKind.GUARD, 3560f, gy(3560f), 170f),
                        EnemySpawnDef(EnemyKind.BAT, 4220f, 190f, 210f),
                        EnemySpawnDef(EnemyKind.GUARD, 4640f, gy(4640f), 170f)
                    ),
                    props = scatterGroundProps("tj", w, 22f, hills, BreakableKind.TALL_GRASS, BreakableKind.BUSH, BreakableKind.EMBER_CRYSTAL, 146f, 12),
                    portalX = w - 160f, portalY = gy(w - 160f)
                )
            )
        }

        run {
            val plats = listOf(
                PlatformDef(0f, GROUND_Y, 470f, 160f),
                PlatformDef(570f, 465f, 290f),
                PlatformDef(960f, 380f, 280f),
                PlatformDef(1340f, 480f, 340f),
                PlatformDef(1780f, 395f, 270f, movingAmpY = 36f, movingSpeed = 1.7f),
                PlatformDef(2160f, 315f, 280f),
                PlatformDef(2540f, 420f, 260f, movingAmpX = 95f, movingSpeed = 1.5f),
                PlatformDef(2940f, 345f, 320f),
                PlatformDef(3360f, 455f, 270f, movingAmpY = 34f, movingSpeed = 1.8f),
                PlatformDef(3730f, 360f, 290f),
                PlatformDef(4120f, GROUND_Y, 560f, 160f)
            )
            add(
                StageDef(
                    id = "volcano_temple", realmId = "realm_castle", order = 14,
                    nameFa = "معبد آتشفشانی تیکال", subtitleFa = "میان گدازه‌های سوزان",
                    hintFa = "از پرش مضاعف و جهش هوایی برای عبور از گدازه استفاده کن!",
                    worldWidth = 4680f, groundY = GROUND_Y, hasPitHazard = true,
                    style = PlatformStyle.BASALT_VOLCANO, bgRes = R.drawable.img_bg_volcano,
                    platforms = plats,
                    gates = listOf(
                        GateDef("gate_volcano_wall", GateKind.CRACKED_WALL, 1590f, 480f - 148f),
                        GateDef("gate_volcano_pylon", GateKind.STORM_PYLON, 4340f, GROUND_Y - 148f)
                    ),
                    chests = listOf(
                        ChestDef("ch_volc_1", 1090f, 380f, shardReward = 155),
                        ChestDef("ch_volc_2", 4445f, GROUND_Y, shardReward = 240, grantsPotion = true),
                        ChestDef("ch_volc_3", 3100f, 345f, shardReward = 185)
                    ),
                    enemies = listOf(
                        EnemySpawnDef(EnemyKind.GUARD, 690f, 465f, 100f),
                        EnemySpawnDef(EnemyKind.SPIDER, 1090f, 120f, 110f, 100f),
                        EnemySpawnDef(EnemyKind.MAGE, 1450f, 480f, 95f),
                        EnemySpawnDef(EnemyKind.BAT, 1690f, 210f, 190f),
                        EnemySpawnDef(EnemyKind.MAGE, 1910f, 395f, 90f),
                        EnemySpawnDef(EnemyKind.BAT, 2290f, 185f, 180f),
                        EnemySpawnDef(EnemyKind.GUARD, 3080f, 345f, 110f),
                        EnemySpawnDef(EnemyKind.MAGE, 3870f, 360f, 105f),
                        EnemySpawnDef(EnemyKind.GUARD, 4230f, GROUND_Y, 70f)
                    ),
                    props = scatterPlatformProps("vt", plats, BreakableKind.EMBER_CRYSTAL, 14),
                    portalX = 4540f, portalY = GROUND_Y
                )
            )
        }

        run {
            val w = 5400f
            val hills = listOf(
                TerrainHill(740f, 360f, 96f),
                TerrainHill(1620f, 380f, -52f),
                TerrainHill(2560f, 420f, 138f),
                TerrainHill(3480f, 360f, -58f),
                TerrainHill(4380f, 420f, 124f)
            )
            fun gy(x: Float) = evalGround(x, w, GROUND_Y, 14f, hills)
            add(
                StageDef(
                    id = "castle_courtyard", realmId = "realm_castle", order = 15,
                    nameFa = "حیاط و برج‌های قلعه", subtitleFa = "دروازه‌ی سر آلفرد",
                    hintFa = "دو کلید کریستالی در برج‌های بالایی دروازه‌ی تالار اصلی را می‌گشایند!",
                    worldWidth = w, groundY = GROUND_Y, hasPitHazard = false,
                    style = PlatformStyle.GOTHIC_CASTLE, bgRes = R.drawable.img_bg_castle,
                    hills = hills, rollingAmp = 14f,
                    platforms = listOf(
                        PlatformDef(420f, 415f, 260f),
                        PlatformDef(840f, 320f, 250f, isBridge = true),
                        PlatformDef(1260f, 250f, 240f),
                        PlatformDef(1860f, 425f, 260f, movingAmpY = 42f, movingSpeed = 1.7f),
                        PlatformDef(2360f, 300f, 280f, isBridge = true),
                        PlatformDef(2940f, 390f, 250f, movingAmpX = 105f, movingSpeed = 1.6f),
                        PlatformDef(3440f, 305f, 260f),
                        PlatformDef(3960f, 410f, 280f, isBridge = true),
                        PlatformDef(4420f, 285f, 260f)
                    ),
                    gates = listOf(
                        GateDef("gate_cc_1", GateKind.RUNE_DOOR, 1720f, gy(1720f) - 150f),
                        GateDef("gate_cc_2", GateKind.RUNE_DOOR, 4820f, gy(4820f) - 150f)
                    ),
                    switches = listOf(
                        CrystalSwitchDef("sw_cc_1", 1380f, 250f - 44f, "gate_cc_1"),
                        CrystalSwitchDef("sw_cc_2", 4550f, 285f - 44f, "gate_cc_2")
                    ),
                    chests = listOf(
                        ChestDef("ch_cc_1", 1830f, gy(1830f), shardReward = 190, grantsPotion = true),
                        ChestDef("ch_cc_2", 3570f, 305f, shardReward = 195),
                        ChestDef("ch_cc_3", 4940f, gy(4940f), shardReward = 260, grantsPotion = true)
                    ),
                    enemies = listOf(
                        EnemySpawnDef(EnemyKind.GUARD, 580f, gy(580f), 170f),
                        EnemySpawnDef(EnemyKind.MAGE, 960f, 320f, 95f),
                        EnemySpawnDef(EnemyKind.BAT, 1480f, 195f, 210f),
                        EnemySpawnDef(EnemyKind.GUARD, 2060f, gy(2060f), 180f),
                        EnemySpawnDef(EnemyKind.MAGE, 2490f, 300f, 100f),
                        EnemySpawnDef(EnemyKind.SPIDER, 2860f, 115f, 140f, 95f),
                        EnemySpawnDef(EnemyKind.GUARD, 3320f, gy(3320f), 180f),
                        EnemySpawnDef(EnemyKind.MAGE, 3560f, 305f, 95f),
                        EnemySpawnDef(EnemyKind.GUARD, 4120f, gy(4120f), 180f),
                        EnemySpawnDef(EnemyKind.BAT, 4640f, 195f, 210f),
                        EnemySpawnDef(EnemyKind.GUARD, 5020f, gy(5020f), 160f)
                    ),
                    props = scatterGroundProps("ct", w, 14f, hills, BreakableKind.WOOD_CRATE, BreakableKind.EMBER_CRYSTAL, BreakableKind.CLAY_POT, 165f, 14),
                    portalX = w - 160f, portalY = gy(w - 160f)
                )
            )
        }

        add(
            StageDef(
                id = "castle_keep", realmId = "realm_castle", order = 16,
                nameFa = "قلعه‌ی طوفان", subtitleFa = "نبرد نهایی با سر آلفرد",
                hintFa = "سر آلفرد تیغه‌ی چرخ طوفان را دارد. در فاز دوم رعدهایش سریع‌تر می‌شوند!",
                worldWidth = 1880f, groundY = GROUND_Y, hasPitHazard = false,
                style = PlatformStyle.GOTHIC_CASTLE, bgRes = R.drawable.img_bg_castle,
                hills = listOf(TerrainHill(940f, 580f, 36f)),
                platforms = listOf(
                    PlatformDef(240f, 415f, 240f),
                    PlatformDef(810f, 310f, 260f, isBridge = true),
                    PlatformDef(1380f, 415f, 240f)
                ),
                gates = emptyList(),
                chests = listOf(ChestDef("ch_castle_boss", 1660f, GROUND_Y, shardReward = 300, grantsPotion = true)),
                enemies = listOf(EnemySpawnDef(EnemyKind.BOSS_ALFRED, 1240f, GROUND_Y, 460f)),
                props = listOf(
                    BreakablePropDef("ck_1", BreakableKind.EMBER_CRYSTAL, 340f, 415f, 22, 18),
                    BreakablePropDef("ck_2", BreakableKind.EMBER_CRYSTAL, 1490f, 415f, 22, 18)
                ),
                portalX = 1740f, portalY = GROUND_Y,
                rewardRelic = RelicWeapon.WHEELS, isBossStage = true
            )
        )

        // ==================== BONUS REALM: 4 SPRAWLING SECRET PUZZLE DUNGEONS ====================
        run {
            val w = 4800f
            val hills = listOf(
                TerrainHill(720f, 360f, 118f),
                TerrainHill(1480f, 320f, -64f),
                TerrainHill(2320f, 440f, 142f),
                TerrainHill(3280f, 340f, -68f),
                TerrainHill(4080f, 380f, 116f)
            )
            fun gy(x: Float) = evalGround(x, w, GROUND_Y, 18f, hills)
            val plats = listOf(
                PlatformDef(520f, 410f, 210f),
                PlatformDef(860f, 305f, 220f, movingAmpY = 46f, movingSpeed = 1.4f),
                PlatformDef(1240f, 470f, 290f, 22f, isBridge = true),
                PlatformDef(1660f, 355f, 220f),
                PlatformDef(2020f, 255f, 230f),
                PlatformDef(2620f, 390f, 200f, movingAmpX = 95f, movingSpeed = 1.35f),
                PlatformDef(3090f, 485f, 310f, 22f, isBridge = true),
                PlatformDef(3480f, 340f, 220f),
                PlatformDef(3860f, 250f, 250f),
                PlatformDef(4240f, 405f, 210f)
            )
            add(
                StageDef(
                    id = "dungeon_cursed_forest", realmId = "realm_dungeons", order = 21,
                    nameFa = "جنگلِ نفرین‌شده", subtitleFa = "دخمه‌ی اول • ۲ کلید رونی",
                    hintFa = "هر ۲ کلید کریستالی (بالای درختان و زیر پل) را بزن تا درِ گنجینه باز شود!",
                    worldWidth = w, groundY = GROUND_Y, hasPitHazard = false,
                    style = PlatformStyle.STONE_CHINA, bgRes = R.drawable.img_bg_cursed_forest,
                    hills = hills, rollingAmp = 18f,
                    platforms = plats,
                    gates = listOf(GateDef("gate_cf_vault", GateKind.RUNE_DOOR, 3580f, gy(3580f) - 156f, 48f, 156f)),
                    switches = listOf(
                        CrystalSwitchDef("sw_cf_1", 2130f, 210f, "gate_cf_vault"),
                        CrystalSwitchDef("sw_cf_2", 3240f, gy(3240f) - 42f, "gate_cf_vault")
                    ),
                    chests = listOf(
                        ChestDef("ch_cf_1", 620f, 410f, 55),
                        ChestDef("ch_cf_2", 2120f, 255f, 80, grantsPotion = true),
                        ChestDef("ch_cf_3", 3740f, gy(3740f), 115, grantsPotion = true),
                        ChestDef("ch_cf_4", 3980f, 250f, 130)
                    ),
                    enemies = listOf(
                        EnemySpawnDef(EnemyKind.ASSASSIN, 760f, gy(760f), 190f),
                        EnemySpawnDef(EnemyKind.SPIDER, 1360f, 110f, 150f, 95f),
                        EnemySpawnDef(EnemyKind.MAGE, 1760f, 355f, 90f),
                        EnemySpawnDef(EnemyKind.BRUTE, 2240f, gy(2240f), 160f),
                        EnemySpawnDef(EnemyKind.BAT, 2680f, 210f, 240f),
                        EnemySpawnDef(EnemyKind.ASSASSIN, 3150f, gy(3150f), 190f),
                        EnemySpawnDef(EnemyKind.BRUTE, 3840f, gy(3840f), 170f),
                        EnemySpawnDef(EnemyKind.MAGE, 4340f, 405f, 90f),
                        EnemySpawnDef(EnemyKind.ASSASSIN, 4440f, gy(4440f), 180f)
                    ),
                    props = scatterGroundProps("dcf", w, 18f, hills, BreakableKind.TALL_GRASS, BreakableKind.BUSH, BreakableKind.WOOD_CRATE, 130f, 8) +
                        scatterPlatformProps("dcf", plats, BreakableKind.CLAY_POT, 10),
                    spikes = listOf(
                        SpikeTrapDef(1320f, gy(1380f), 120f, 24),
                        SpikeTrapDef(2960f, gy(3020f), 110f, 26),
                        SpikeTrapDef(3360f, gy(3420f), 110f, 26)
                    ),
                    portalX = 4660f, portalY = gy(4660f)
                )
            )
        }
        run {
            val w = 5000f
            val hills = listOf(
                TerrainHill(840f, 360f, -58f),
                TerrainHill(1720f, 400f, 96f),
                TerrainHill(2640f, 380f, -72f),
                TerrainHill(3580f, 420f, 112f),
                TerrainHill(4420f, 300f, -40f)
            )
            fun gy(x: Float) = evalGround(x, w, GROUND_Y, 14f, hills)
            val plats = listOf(
                PlatformDef(620f, 460f, 280f, 22f, isBridge = true),
                PlatformDef(1080f, 360f, 210f, movingAmpY = 62f, movingSpeed = 1.6f),
                PlatformDef(1420f, 270f, 250f),
                PlatformDef(1960f, 385f, 220f, movingAmpX = 110f, movingSpeed = 1.45f),
                PlatformDef(2440f, 480f, 310f, 22f, isBridge = true),
                PlatformDef(2880f, 355f, 220f),
                PlatformDef(3260f, 265f, 240f),
                PlatformDef(3780f, 375f, 210f, movingAmpY = 58f, movingSpeed = 1.65f),
                PlatformDef(4160f, 310f, 250f)
            )
            add(
                StageDef(
                    id = "dungeon_sunken_crypt", realmId = "realm_dungeons", order = 22,
                    nameFa = "سردابِ فراموش‌شدگان", subtitleFa = "دخمه‌ی دوم • معمای زمان‌دار",
                    hintFa = "۲ کلید زمان‌دار (۱۸ ثانیه) را سریع بزن تا دروازه‌ی سرداب باز شود!",
                    worldWidth = w, groundY = GROUND_Y, hasPitHazard = false,
                    style = PlatformStyle.GOTHIC_CASTLE, bgRes = R.drawable.img_bg_sunken_crypt,
                    hills = hills, rollingAmp = 14f,
                    platforms = plats,
                    gates = listOf(GateDef("gate_sc_1", GateKind.RUNE_DOOR, 3660f, gy(3660f) - 160f, 48f, 160f)),
                    switches = listOf(
                        CrystalSwitchDef("sw_sc_1", 2990f, 310f, "gate_sc_1", timedSeconds = 18f),
                        CrystalSwitchDef("sw_sc_2", 3380f, 220f, "gate_sc_1", timedSeconds = 18f)
                    ),
                    chests = listOf(
                        ChestDef("ch_sc_1", 1540f, 270f, 95, grantsPotion = true),
                        ChestDef("ch_sc_2", 2600f, 480f, 85),
                        ChestDef("ch_sc_3", 3920f, gy(3920f), 140, grantsPotion = true),
                        ChestDef("ch_sc_4", 4290f, 310f, 155)
                    ),
                    enemies = listOf(
                        EnemySpawnDef(EnemyKind.SPIDER, 760f, 105f, 160f, 95f),
                        EnemySpawnDef(EnemyKind.BRUTE, 1220f, gy(1220f), 160f),
                        EnemySpawnDef(EnemyKind.MAGE, 1520f, 270f, 90f),
                        EnemySpawnDef(EnemyKind.ASSASSIN, 1940f, gy(1940f), 200f),
                        EnemySpawnDef(EnemyKind.SPIDER, 2580f, 100f, 160f, 90f),
                        EnemySpawnDef(EnemyKind.BRUTE, 2920f, gy(2920f), 160f),
                        EnemySpawnDef(EnemyKind.BAT, 3260f, 185f, 240f),
                        EnemySpawnDef(EnemyKind.ASSASSIN, 3960f, gy(3960f), 210f),
                        EnemySpawnDef(EnemyKind.BRUTE, 4380f, gy(4380f), 170f),
                        EnemySpawnDef(EnemyKind.MAGE, 4280f, 310f, 90f)
                    ),
                    props = scatterGroundProps("dsc", w, 14f, hills, BreakableKind.CLAY_POT, BreakableKind.EMBER_CRYSTAL, BreakableKind.WOOD_CRATE, 165f, 10),
                    spikes = listOf(
                        SpikeTrapDef(720f, gy(790f), 140f, 28),
                        SpikeTrapDef(2520f, gy(2590f), 140f, 30),
                        SpikeTrapDef(4350f, gy(4410f), 115f, 30)
                    ),
                    portalX = 4860f, portalY = gy(4860f)
                )
            )
        }
        run {
            val w = 5200f
            val plats = listOf(
                PlatformDef(0f, GROUND_Y, 440f, 180f),
                PlatformDef(540f, 495f, 230f),
                PlatformDef(880f, 415f, 210f, movingAmpY = 64f, movingSpeed = 1.55f),
                PlatformDef(1210f, 330f, 280f),
                PlatformDef(1610f, 445f, 220f, movingAmpX = 115f, movingSpeed = 1.45f),
                PlatformDef(1980f, 480f, 320f, 22f, isBridge = true),
                PlatformDef(2410f, 390f, 250f),
                PlatformDef(2760f, 285f, 250f),
                PlatformDef(3130f, 445f, 210f, movingAmpY = 72f, movingSpeed = 1.65f),
                PlatformDef(3460f, 375f, 300f),
                PlatformDef(3880f, 465f, 230f, movingAmpX = 100f, movingSpeed = 1.5f),
                PlatformDef(4240f, 340f, 260f),
                PlatformDef(4610f, GROUND_Y, 590f, 180f)
            )
            add(
                StageDef(
                    id = "dungeon_frost_citadel", realmId = "realm_dungeons", order = 23,
                    nameFa = "قلعه‌ی یخ‌زده‌ی شمال", subtitleFa = "دخمه‌ی سوم • سکوهای پرتگاهی",
                    hintFa = "از پل‌های یخی و آسانسورهای سنگی عبور کن؛ سقوط مرگبار است!",
                    worldWidth = w, groundY = GROUND_Y, hasPitHazard = true,
                    style = PlatformStyle.FLOATING_ISLAND, bgRes = R.drawable.img_bg_frost_citadel,
                    platforms = plats,
                    gates = listOf(GateDef("gate_fc_1", GateKind.RUNE_DOOR, 4740f, GROUND_Y - 160f, 48f, 160f)),
                    switches = listOf(
                        CrystalSwitchDef("sw_fc_1", 2880f, 240f, "gate_fc_1"),
                        CrystalSwitchDef("sw_fc_2", 4360f, 295f, "gate_fc_1")
                    ),
                    chests = listOf(
                        ChestDef("ch_fc_1", 1340f, 330f, 110),
                        ChestDef("ch_fc_2", 2860f, 285f, 130, grantsPotion = true),
                        ChestDef("ch_fc_3", 3610f, 375f, 145),
                        ChestDef("ch_fc_4", 4910f, GROUND_Y, 190, grantsPotion = true)
                    ),
                    enemies = listOf(
                        EnemySpawnDef(EnemyKind.BAT, 760f, 240f, 210f),
                        EnemySpawnDef(EnemyKind.ASSASSIN, 1340f, 330f, 105f),
                        EnemySpawnDef(EnemyKind.BAT, 1790f, 210f, 220f),
                        EnemySpawnDef(EnemyKind.MAGE, 2530f, 390f, 95f),
                        EnemySpawnDef(EnemyKind.ASSASSIN, 2880f, 285f, 95f),
                        EnemySpawnDef(EnemyKind.BAT, 3260f, 195f, 230f),
                        EnemySpawnDef(EnemyKind.BRUTE, 3580f, 375f, 105f),
                        EnemySpawnDef(EnemyKind.MAGE, 4340f, 340f, 95f),
                        EnemySpawnDef(EnemyKind.BRUTE, 4680f, GROUND_Y, 60f)
                    ),
                    props = scatterPlatformProps("dfc", plats, BreakableKind.EMBER_CRYSTAL, 14),
                    portalX = 5070f, portalY = GROUND_Y
                )
            )
        }
        run {
            val w = 5400f
            val hills = listOf(
                TerrainHill(760f, 350f, 130f),
                TerrainHill(1620f, 360f, -72f),
                TerrainHill(2580f, 440f, 145f),
                TerrainHill(3540f, 360f, -74f),
                TerrainHill(4520f, 400f, 120f)
            )
            fun gy(x: Float) = evalGround(x, w, GROUND_Y, 18f, hills)
            val plats = listOf(
                PlatformDef(540f, 380f, 220f),
                PlatformDef(920f, 265f, 230f),
                PlatformDef(1420f, 480f, 320f, 22f, isBridge = true),
                PlatformDef(1880f, 360f, 200f, movingAmpY = 72f, movingSpeed = 1.75f),
                PlatformDef(2260f, 245f, 260f),
                PlatformDef(2880f, 375f, 220f, movingAmpX = 120f, movingSpeed = 1.6f),
                PlatformDef(3340f, 485f, 330f, 22f, isBridge = true),
                PlatformDef(3780f, 320f, 220f),
                PlatformDef(4140f, 240f, 240f),
                PlatformDef(4620f, 370f, 220f)
            )
            add(
                StageDef(
                    id = "dungeon_abyss_labyrinth", realmId = "realm_dungeons", order = 24,
                    nameFa = "هزارتویِ ژرفایِ سایه", subtitleFa = "دخمه‌ی نهایی • ۳ کلید رونی",
                    hintFa = "هر ۳ کلید کریستالی هزارتو را پیدا کن تا دروازه‌ی بزرگ باز شود!",
                    worldWidth = w, groundY = GROUND_Y, hasPitHazard = false,
                    style = PlatformStyle.BASALT_VOLCANO, bgRes = R.drawable.img_bg_crypt_deep,
                    hills = hills, rollingAmp = 18f,
                    platforms = plats,
                    gates = listOf(GateDef("gate_al_1", GateKind.RUNE_DOOR, 4740f, gy(4740f) - 165f, 52f, 165f)),
                    switches = listOf(
                        CrystalSwitchDef("sw_al_1", 1030f, 220f, "gate_al_1"),
                        CrystalSwitchDef("sw_al_2", 2390f, 200f, "gate_al_1"),
                        CrystalSwitchDef("sw_al_3", 4260f, 195f, "gate_al_1")
                    ),
                    chests = listOf(
                        ChestDef("ch_al_1", 1020f, 265f, 130),
                        ChestDef("ch_al_2", 2380f, 245f, 155, grantsPotion = true),
                        ChestDef("ch_al_3", 3500f, 485f, 150),
                        ChestDef("ch_al_4", 4250f, 240f, 185, grantsPotion = true),
                        ChestDef("ch_al_5", 4980f, gy(4980f), 260, grantsPotion = true)
                    ),
                    enemies = listOf(
                        EnemySpawnDef(EnemyKind.ASSASSIN, 780f, gy(780f), 200f),
                        EnemySpawnDef(EnemyKind.BRUTE, 1260f, gy(1260f), 170f),
                        EnemySpawnDef(EnemyKind.SPIDER, 1580f, 100f, 160f, 90f),
                        EnemySpawnDef(EnemyKind.MAGE, 2360f, 245f, 90f),
                        EnemySpawnDef(EnemyKind.BRUTE, 2680f, gy(2680f), 180f),
                        EnemySpawnDef(EnemyKind.BAT, 3060f, 195f, 240f),
                        EnemySpawnDef(EnemyKind.ASSASSIN, 3480f, gy(3480f), 210f),
                        EnemySpawnDef(EnemyKind.MAGE, 3890f, 320f, 90f),
                        EnemySpawnDef(EnemyKind.BRUTE, 4440f, gy(4440f), 180f),
                        EnemySpawnDef(EnemyKind.ASSASSIN, 4620f, gy(4620f), 190f),
                        EnemySpawnDef(EnemyKind.MAGE, 4720f, 370f, 80f)
                    ),
                    props = scatterGroundProps("dal", w, 18f, hills, BreakableKind.EMBER_CRYSTAL, BreakableKind.CLAY_POT, BreakableKind.WOOD_CRATE, 160f, 14),
                    spikes = listOf(
                        SpikeTrapDef(1500f, gy(1580f), 150f, 32),
                        SpikeTrapDef(3420f, gy(3500f), 150f, 34),
                        SpikeTrapDef(4020f, gy(4080f), 120f, 34)
                    ),
                    portalX = 5260f, portalY = gy(5260f)
                )
            )
        }

        // ==================== BONUS REALM: 4 BRUTAL COLOSSEUM SHADOW TRIALS ====================
        fun buildArenaPlats(w: Float) = listOf(
            PlatformDef(240f, 415f, 220f, movingAmpY = 38f, movingSpeed = 1.4f),
            PlatformDef(w * 0.5f - 140f, 310f, 280f, 22f, isBridge = true),
            PlatformDef(w - 460f, 415f, 220f, movingAmpY = 38f, movingSpeed = 1.4f)
        )
        add(
            StageDef(
                id = "trial_blades", realmId = "realm_trials", order = 25,
                nameFa = "آزمونِ تیغ‌های سایه", subtitleFa = "محاصره‌ی قاتلان و ساحران",
                hintFa = "همه‌ی دشمنان میدان را نابود کن!",
                worldWidth = 1920f, groundY = GROUND_Y, hasPitHazard = false,
                style = PlatformStyle.GOTHIC_CASTLE, bgRes = R.drawable.img_bg_shadow_arena,
                platforms = buildArenaPlats(1920f),
                gates = emptyList(),
                chests = listOf(ChestDef("ch_tr_1", 1720f, GROUND_Y, 175, grantsPotion = true)),
                enemies = listOf(
                    EnemySpawnDef(EnemyKind.ASSASSIN, 640f, GROUND_Y, 420f),
                    EnemySpawnDef(EnemyKind.ASSASSIN, 1080f, GROUND_Y, 420f),
                    EnemySpawnDef(EnemyKind.MAGE, 960f, 310f, 110f),
                    EnemySpawnDef(EnemyKind.BAT, 820f, 210f, 340f),
                    EnemySpawnDef(EnemyKind.BAT, 1280f, 220f, 340f),
                    EnemySpawnDef(EnemyKind.ASSASSIN, 1460f, GROUND_Y, 420f),
                    EnemySpawnDef(EnemyKind.BRUTE, 1320f, GROUND_Y, 360f)
                ),
                spikes = listOf(SpikeTrapDef(890f, GROUND_Y, 140f, 26)),
                portalX = 1810f, portalY = GROUND_Y, isBossStage = true
            )
        )
        add(
            StageDef(
                id = "trial_iron", realmId = "realm_trials", order = 26,
                nameFa = "آزمونِ دیوارِ آهنین", subtitleFa = "لشکر غول‌های سپردار",
                hintFa = "از پشت به غول‌ها حمله کن یا با ضربه‌ی سوم سپرشان را بشکن!",
                worldWidth = 1960f, groundY = GROUND_Y, hasPitHazard = false,
                style = PlatformStyle.GOTHIC_CASTLE, bgRes = R.drawable.img_bg_shadow_arena,
                platforms = buildArenaPlats(1960f),
                gates = emptyList(),
                chests = listOf(ChestDef("ch_tr_2", 1760f, GROUND_Y, 240, grantsPotion = true)),
                enemies = listOf(
                    EnemySpawnDef(EnemyKind.BRUTE, 680f, GROUND_Y, 400f),
                    EnemySpawnDef(EnemyKind.BRUTE, 1180f, GROUND_Y, 400f),
                    EnemySpawnDef(EnemyKind.BRUTE, 1520f, GROUND_Y, 380f),
                    EnemySpawnDef(EnemyKind.MAGE, 350f, 415f, 80f),
                    EnemySpawnDef(EnemyKind.MAGE, 1610f, 415f, 80f),
                    EnemySpawnDef(EnemyKind.SPIDER, 980f, 100f, 260f, 90f)
                ),
                portalX = 1850f, portalY = GROUND_Y, isBossStage = true
            )
        )
        add(
            StageDef(
                id = "trial_rivals", realmId = "realm_trials", order = 27,
                nameFa = "نبردِ دو رقیب", subtitleFa = "کلاوس + روخمینی هم‌زمان!",
                hintFa = "هر دو فرمانده را در میدان شکست بده!",
                worldWidth = 2040f, groundY = GROUND_Y, hasPitHazard = false,
                style = PlatformStyle.GOTHIC_CASTLE, bgRes = R.drawable.img_bg_shadow_arena,
                platforms = buildArenaPlats(2040f),
                gates = emptyList(),
                chests = listOf(ChestDef("ch_tr_3", 1830f, GROUND_Y, 360, grantsPotion = true)),
                enemies = listOf(
                    EnemySpawnDef(EnemyKind.BOSS_KLAUS, 940f, GROUND_Y, 520f),
                    EnemySpawnDef(EnemyKind.BOSS_RUKHMINI, 1460f, GROUND_Y, 520f)
                ),
                portalX = 1920f, portalY = GROUND_Y, isBossStage = true
            )
        )
        add(
            StageDef(
                id = "trial_monarch", realmId = "realm_trials", order = 28,
                nameFa = "آزمونِ فرمانروای سایه", subtitleFa = "کایل + سر آلفرد هم‌زمان!",
                hintFa = "سخت‌ترین نبرد کل بازی!",
                worldWidth = 2120f, groundY = GROUND_Y, hasPitHazard = false,
                style = PlatformStyle.GOTHIC_CASTLE, bgRes = R.drawable.img_bg_shadow_arena,
                platforms = buildArenaPlats(2120f),
                gates = emptyList(),
                chests = listOf(ChestDef("ch_tr_4", 1910f, GROUND_Y, 550, grantsPotion = true)),
                enemies = listOf(
                    EnemySpawnDef(EnemyKind.BOSS_KYLE, 1020f, GROUND_Y, 560f),
                    EnemySpawnDef(EnemyKind.BOSS_ALFRED, 1540f, GROUND_Y, 560f),
                    EnemySpawnDef(EnemyKind.ASSASSIN, 1280f, GROUND_Y, 480f)
                ),
                portalX = 2000f, portalY = GROUND_Y, isBossStage = true
            )
        )
    }.map { enrichStage(it) }



    /**
     * Enriches every stage with Swordigo-style verticality & multi-path exploration:
     * upper sky-bridges vs. lower valleys, iron spike traps, secret runic pressure pedestals,
     * tactical ASSASSIN/BRUTE squads, and clear Persian mission objectives & route notes.
     */
    private fun enrichStage(s: StageDef): StageDef {
        val (goalFa, routeFa) = stageObjectivesAndRoutes[s.id] ?: (s.subtitleFa to "")
        val withMeta = s.copy(
            objectiveFa = s.objectiveFa.ifBlank { goalFa },
            routesNoteFa = s.routesNoteFa.ifBlank { routeFa }
        )
        if (withMeta.isBossStage || withMeta.id == "shadow_altar") return withMeta

        val upgradedEnemies = withMeta.enemies.mapIndexed { idx, sp ->
            when {
                sp.kind == EnemyKind.GUARD && idx % 3 == 1 -> sp.copy(kind = EnemyKind.ASSASSIN)
                sp.kind == EnemyKind.GUARD && idx % 3 == 2 && withMeta.order >= 2 -> sp.copy(kind = EnemyKind.BRUTE)
                sp.kind == EnemyKind.GUARD && idx >= 4 && withMeta.order == 1 -> sp.copy(kind = EnemyKind.BRUTE)
                else -> sp
            }
        }
        val spikes = buildList {
            addAll(withMeta.spikes)
            if (withMeta.hasContinuousTerrain) {
                withMeta.platforms.filter { it.isBridge && it.x > 460f && it.x + it.width < withMeta.portalX - 240f }
                    .forEach { br ->
                        val sx = br.x + br.width * 0.22f
                        val sw = (br.width * 0.56f).coerceIn(72f, 150f)
                        add(SpikeTrapDef(sx, withMeta.groundYAt(sx + sw * 0.5f), sw, damage = 20 + withMeta.order * 2))
                    }
                withMeta.hills.filter { it.height < -25f && it.centerX > 520f && it.centerX < withMeta.portalX - 280f }
                    .forEachIndexed { hi, h ->
                        val sx = h.centerX - 52f
                        if (none { abs(it.x - sx) < 180f } && hi < 2) {
                            add(SpikeTrapDef(sx, withMeta.groundYAt(h.centerX), 104f, damage = 22 + withMeta.order * 2))
                        }
                    }
            }
        }

        // Guarantee distinct upper sky-bridge paths alongside lower cavern/valley paths
        val extraChests = mutableListOf<ChestDef>().apply { addAll(withMeta.chests) }
        val extraPlatforms = buildList {
            addAll(withMeta.platforms)
            val movingCount = withMeta.platforms.count { it.movingAmpX > 0.1f || it.movingAmpY > 0.1f }
            if (movingCount < 2 && withMeta.worldWidth >= 3400f) {
                add(
                    PlatformDef(
                        x = withMeta.worldWidth * 0.56f,
                        y = 355f,
                        width = 185f,
                        height = 28f,
                        movingAmpY = 58f,
                        movingSpeed = 1.55f
                    )
                )
            }
            if (!withMeta.hasPitHazard && withMeta.worldWidth >= 3600f) {
                val skyX1 = (withMeta.worldWidth * 0.29f).coerceIn(700f, withMeta.worldWidth - 900f)
                val skyY1 = 278f
                if (withMeta.platforms.none { it.y <= 300f && abs(it.x - skyX1) < 340f }) {
                    add(PlatformDef(x = skyX1 - 210f, y = 378f, width = 175f, height = 26f))
                    add(PlatformDef(x = skyX1, y = skyY1, width = 265f, height = 22f, isBridge = true))
                    if (extraChests.none { abs(it.x - (skyX1 + 132f)) < 260f }) {
                        extraChests += ChestDef(
                            id = "${withMeta.id}_sky_ch",
                            x = skyX1 + 132f,
                            y = skyY1,
                            shardReward = 75 + withMeta.order * 10,
                            grantsPotion = (withMeta.order % 2 == 1)
                        )
                    }
                }
            }
        }

        val pedestals = buildList {
            addAll(withMeta.pedestals)
            val highPlats = extraPlatforms
                .filter { !it.movingAmpX.let { ax -> ax > 0f } && it.movingAmpY == 0f && it.y <= 345f && it.width >= 180f }
                .take(2)
            highPlats.forEachIndexed { pi, hp ->
                add(
                    PressurePedestalDef(
                        id = "${withMeta.id}_ped_$pi",
                        x = hp.x + hp.width * 0.5f,
                        y = hp.y,
                        shardBonus = 32 + withMeta.order * 10,
                        grantsPotion = (pi == 1)
                    )
                )
            }
        }

        return withMeta.copy(
            platforms = extraPlatforms,
            chests = extraChests,
            enemies = upgradedEnemies,
            spikes = spikes,
            pedestals = pedestals
        )
    }

    val totalStoryChests: Int by lazy { stages.sumOf { it.chests.size } }

    fun stageById(id: String): StageDef {
        if (id.startsWith("tower_floor_")) {
            val floor = id.removePrefix("tower_floor_").toIntOrNull()?.coerceAtLeast(1) ?: 1
            return buildTowerFloor(floor)
        }
        return stages.first { it.id == id }
    }

    /** Generates infinite escalating Endless Shadow Tower floors for weeks/months of replayability. */
    fun buildTowerFloor(floor: Int): StageDef {
        val f = floor.coerceAtLeast(1)
        val isBossFloor = (f % 3 == 0)
        val worldW = if (isBossFloor) 1820f else 2480f
        val hills = if (isBossFloor) {
            listOf(TerrainHill(worldW * 0.5f, 520f, 32f))
        } else {
            listOf(
                TerrainHill(worldW * 0.30f, 340f, 74f),
                TerrainHill(worldW * 0.68f, 360f, -44f)
            )
        }
        fun gy(x: Float) = evalGround(x, worldW, GROUND_Y, if (isBossFloor) 0f else 12f, hills)
        val enemies = mutableListOf<EnemySpawnDef>()
        if (isBossFloor) {
            val bossPool = listOf(
                EnemyKind.BOSS_KLAUS,
                EnemyKind.BOSS_RUKHMINI,
                EnemyKind.BOSS_KYLE,
                EnemyKind.BOSS_ALFRED
            )
            val bossKind = bossPool[((f / 3) - 1) % bossPool.size]
            enemies += EnemySpawnDef(bossKind, 1200f, gy(1200f), 440f)
            if (f >= 6) enemies += EnemySpawnDef(EnemyKind.MAGE, 1420f, 390f, 110f)
            if (f >= 9) enemies += EnemySpawnDef(EnemyKind.BAT, 920f, 240f, 220f)
        } else {
            val count = (6 + f).coerceAtMost(16)
            val pool = listOf(EnemyKind.GUARD, EnemyKind.ASSASSIN, EnemyKind.MAGE, EnemyKind.BRUTE, EnemyKind.BAT, EnemyKind.SPIDER)
            for (i in 0 until count) {
                val kind = pool[(i + f) % pool.size]
                val sx = 460f + i * ((worldW - 680f) / count.coerceAtLeast(1))
                val sy = when (kind) {
                    EnemyKind.BAT -> 240f + (i % 2) * 55f
                    EnemyKind.SPIDER -> 120f
                    EnemyKind.MAGE -> if (i % 2 == 0) 390f else gy(sx)
                    else -> gy(sx)
                }
                enemies += EnemySpawnDef(kind, sx, sy, 195f, ceilingY = 120f)
            }
        }
        val towerBgs = listOf(
            R.drawable.img_room_tower,
            R.drawable.img_bg_crypt_deep,
            R.drawable.img_bg_citadel_sky
        )
        val towerSpikes = if (!isBossFloor) {
            listOf(
                SpikeTrapDef(worldW * 0.34f, gy(worldW * 0.34f + 52f), 104f, damage = 24 + f * 3),
                SpikeTrapDef(worldW * 0.66f, gy(worldW * 0.66f + 52f), 104f, damage = 24 + f * 3)
            )
        } else emptyList()
        return StageDef(
            id = "tower_floor_$f",
            realmId = "realm_tower",
            order = 100 + f,
            nameFa = "برج سایه • طبقه‌ی ${PersianDigits.format(f)}",
            subtitleFa = if (isBossFloor) "نبرد فرمانده" else "موج بی‌پایان",
            hintFa = "",
            objectiveFa = if (isBossFloor) "شکست فرمانده‌ی طبقه‌ی ${PersianDigits.format(f)} و خروج از پورتال" else "نابودی موج دشمنان و صعود به طبقه‌ی بعد",
            routesNoteFa = "مسیر بالا: پل چوبی برج • مسیر پایین: میدان نبرد",
            worldWidth = worldW,
            groundY = GROUND_Y,
            hasPitHazard = false,
            style = PlatformStyle.GOTHIC_CASTLE,
            bgRes = towerBgs[(f - 1) % towerBgs.size],
            hills = hills,
            rollingAmp = if (isBossFloor) 0f else 12f,
            platforms = listOf(
                PlatformDef(320f, 415f, 220f, movingAmpY = 42f, movingSpeed = 1.4f),
                PlatformDef(worldW * 0.43f, 330f, 260f, isBridge = true),
                PlatformDef(worldW - 560f, 405f, 220f, movingAmpX = 54f, movingSpeed = 1.3f)
            ),
            gates = emptyList(),
            chests = listOf(
                ChestDef("tower_ch_${f}_1", worldW - 240f, gy(worldW - 240f), shardReward = 35 + f * 14, grantsPotion = (f % 2 == 0))
            ),
            enemies = enemies,
            props = scatterGroundProps("tf$f", worldW, if (isBossFloor) 0f else 12f, hills, BreakableKind.EMBER_CRYSTAL, BreakableKind.WOOD_CRATE, BreakableKind.CLAY_POT, 280f, 6 + f),
            spikes = towerSpikes,
            pedestals = listOf(
                PressurePedestalDef("tf_ped_$f", worldW * 0.43f + 130f, 330f, shardBonus = 30 + f * 12, grantsPotion = (f % 3 == 1))
            ),
            portalX = worldW - 120f,
            portalY = gy(worldW - 120f),
            rewardRelic = null,
            isBossStage = true
        )
    }

    fun isStageUnlocked(stageId: String, save: SaveState): Boolean {
        if (stageId == "shadow_altar") return save.hasAllFourRelics
        if (stageId.startsWith("tower_floor_")) return true
        // Bonus Secret Dungeons unlock sequentially independently so players can explore freely!
        val dungeonOrder = listOf("dungeon_cursed_forest", "dungeon_sunken_crypt", "dungeon_frost_citadel", "dungeon_abyss_labyrinth")
        val dIdx = dungeonOrder.indexOf(stageId)
        if (dIdx >= 0) return dIdx == 0 || dungeonOrder[dIdx - 1] in save.clearedStages
        // Brutal Shadow Arena Trials unlock sequentially independently!
        val trialOrder = listOf("trial_blades", "trial_iron", "trial_rivals", "trial_monarch")
        val tIdx = trialOrder.indexOf(stageId)
        if (tIdx >= 0) return (tIdx == 0 && (save.clearedStages.size >= 2 || save.level >= 2)) || (tIdx > 0 && trialOrder[tIdx - 1] in save.clearedStages)

        val storyStages = stages.filter { it.realmId !in setOf("realm_dungeons", "realm_trials") }
        val idx = storyStages.indexOfFirst { it.id == stageId }
        if (idx <= 0) return true
        return storyStages[idx - 1].id in save.clearedStages
    }

    fun isRealmUnlocked(realm: RealmDef, save: SaveState): Boolean {
        if (realm.id == "realm_altar") return save.hasAllFourRelics
        val first = realm.stageIds.firstOrNull() ?: return false
        return isStageUnlocked(first, save)
    }

    fun nextRecommendedStageId(save: SaveState): String {
        if (save.hasAllFourRelics) return "shadow_altar"
        val storyStages = stages.filter { it.realmId !in setOf("realm_dungeons", "realm_trials") }
        return storyStages.firstOrNull { it.id !in save.clearedStages }?.id ?: storyStages.last().id
    }

    /** Multi-day Swordigo-style hunting, treasure & mastery contracts inside the Village Shrine. */
    val contracts: List<BountyContractDef> = listOf(
        BountyContractDef(
            id = "c_souls_20", titleFa = "مهر ۲۰ روح در شمشیر سایه",
            rewardShards = 120, rewardPotions = 1, target = 20,
            progress = { it.totalCapturedShadows }
        ),
        BountyContractDef(
            id = "c_chests_8", titleFa = "گشودن ۸ صندوقچه‌ی مخفی",
            rewardShards = 160, rewardPotions = 1, target = 8,
            progress = { it.openedChests.size }
        ),
        BountyContractDef(
            id = "c_assassins_8", titleFa = "شکار ۸ قاتل سایه‌رو",
            rewardShards = 190, rewardPotions = 1, target = 8,
            progress = { it.capturedShadows[EnemyKind.ASSASSIN] ?: 0 }
        ),
        BountyContractDef(
            id = "c_brutes_6", titleFa = "درهم شکستن ۶ غول سپرآهنین",
            rewardShards = 230, rewardPotions = 2, target = 6,
            progress = { it.capturedShadows[EnemyKind.BRUTE] ?: 0 }
        ),
        BountyContractDef(
            id = "c_dungeons_2", titleFa = "فتح ۲ دخمه‌ی فراموش‌شده",
            rewardShards = 280, rewardPotions = 2, target = 2,
            progress = { it.clearedStages.count { id -> id.startsWith("dungeon_") } }
        ),
        BountyContractDef(
            id = "c_tower_5", titleFa = "رسیدن به طبقه‌ی ۵ برج سایه",
            rewardShards = 320, rewardPotions = 2, target = 5,
            progress = { it.bestTowerFloor }
        ),
        BountyContractDef(
            id = "c_trials_2", titleFa = "پیروزی در ۲ آزمونِ کولوسئوم",
            rewardShards = 420, rewardPotions = 3, target = 2,
            progress = { it.clearedStages.count { id -> id.startsWith("trial_") } }
        ),
        BountyContractDef(
            id = "c_souls_120", titleFa = "جمع‌آوری ۱۲۰ روح در شمشیر",
            rewardShards = 650, rewardPotions = 4, target = 120,
            progress = { it.totalCapturedShadows }
        )
    )

    fun elderGuidanceFa(save: SaveState): Pair<String, String> = when {
        RelicWeapon.GAUNTLET !in save.unlockedRelics ->
            "دستکشِ وُگائو • چین" to "کلاوس و وروکا را از تپه‌های سبز تا معبد وانکون تعقیب کن."
        RelicWeapon.WHIP !in save.unlockedRelics ->
            "شلاقِ شعله • هند" to "روخمینی در شهر گمشده نگهبان دومین سلاح است."
        RelicWeapon.HELM !in save.unlockedRelics ->
            "کلاه‌خودِ بادها • اقیانوس" to "کایل را در جزایر طوفانی شکست بده."
        RelicWeapon.WHEELS !in save.unlockedRelics ->
            "چرخ‌های طوفان • قلعه" to "آخرین سلاح در سپر سر آلفرد نهفته است."
        !save.endingSeen ->
            "محراب لشکر سایه" to "هر چهار سلاح کامل شد. لشکر سایه را از شمشیر آزاد کن!"
        else ->
            "ادامه دارد..." to "برج بی‌پایان و صندوقچه‌های مخفی منتظر تو هستند."
    }
}

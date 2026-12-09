package game.shadowknight.ir.ui

import androidx.activity.compose.BackHandler
import androidx.annotation.DrawableRes
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import game.shadowknight.ir.R
import game.shadowknight.ir.audio.ShadowSfx
import game.shadowknight.ir.data.RelicWeapon
import game.shadowknight.ir.engine.BitmapBank
import game.shadowknight.ir.ui.theme.AshMuted
import game.shadowknight.ir.ui.theme.BoneSilver
import game.shadowknight.ir.ui.theme.CharcoalDepth
import game.shadowknight.ir.ui.theme.DisplayFontFamily
import game.shadowknight.ir.ui.theme.MoonlitWhite
import game.shadowknight.ir.ui.theme.ObsidianVoid
import game.shadowknight.ir.ui.theme.SteelBorder
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

sealed class CutsceneKind {
    data object OpeningTheft : CutsceneKind()
    data class ChapterIntro(val realmId: String) : CutsceneKind()
    data class StoryInterlude(val interludeId: String) : CutsceneKind()
    data class RelicFound(val relic: RelicWeapon) : CutsceneKind()
    data object ShadowArmyEnding : CutsceneKind()
}

private enum class ShotAtmosphere {
    ASH, EMBER, GOLD_DUST, STORM, SOUL_MIST
}

private enum class ShotSfx {
    NONE, BEAT, BOSS_HORN, SWORD, SOUL, VICTORY
}

private data class StoryFrame(
    @DrawableRes val imageRes: Int,
    val captionFa: String,
    val durationSec: Float = 2.6f,
    val zoomFrom: Float = 1.04f,
    val zoomTo: Float = 1.18f,
    val panXFrom: Float = -0.015f,
    val panXTo: Float = 0.018f,
    val panYFrom: Float = 0.0f,
    val panYTo: Float = -0.010f,
    val flashWhite: Boolean = false,
    val impactShake: Float = 0f,
    val atmosphere: ShotAtmosphere = ShotAtmosphere.ASH,
    val sfxCue: ShotSfx = ShotSfx.NONE
)

internal fun allCutsceneKinds(): List<CutsceneKind> = listOf(
    CutsceneKind.OpeningTheft,
    CutsceneKind.ChapterIntro("realm_china"),
    CutsceneKind.StoryInterlude("china_mid"),
    CutsceneKind.StoryInterlude("boss_klaus"),
    CutsceneKind.RelicFound(RelicWeapon.GAUNTLET),
    CutsceneKind.ChapterIntro("realm_india"),
    CutsceneKind.StoryInterlude("india_mid"),
    CutsceneKind.StoryInterlude("boss_rukhmini"),
    CutsceneKind.RelicFound(RelicWeapon.WHIP),
    CutsceneKind.ChapterIntro("realm_islands"),
    CutsceneKind.StoryInterlude("islands_mid"),
    CutsceneKind.StoryInterlude("boss_kyle"),
    CutsceneKind.RelicFound(RelicWeapon.HELM),
    CutsceneKind.ChapterIntro("realm_castle"),
    CutsceneKind.StoryInterlude("castle_mid"),
    CutsceneKind.StoryInterlude("boss_alfred"),
    CutsceneKind.RelicFound(RelicWeapon.WHEELS),
    CutsceneKind.ChapterIntro("realm_dungeons"),
    CutsceneKind.StoryInterlude("dungeon_crypt"),
    CutsceneKind.StoryInterlude("dungeon_frost"),
    CutsceneKind.StoryInterlude("dungeon_abyss"),
    CutsceneKind.ChapterIntro("realm_trials"),
    CutsceneKind.StoryInterlude("trial_rivals"),
    CutsceneKind.StoryInterlude("trial_monarch"),
    CutsceneKind.StoryInterlude("fallback"),
    CutsceneKind.ShadowArmyEnding
)

internal fun cutsceneImageIds(kind: CutsceneKind): List<Int> = buildFrames(kind).map { it.imageRes }

internal fun cutsceneNarrations(kind: CutsceneKind): List<String> = buildFrames(kind).map { it.captionFa }

private fun buildFrames(kind: CutsceneKind): List<StoryFrame> = when (kind) {
    is CutsceneKind.OpeningTheft -> listOf(
        StoryFrame(
            R.drawable.img_cut_four_weapons_forge,
            "در روزگار کهن، چهار سلاح عنصری تیان‌شانگ با قدرتِ خالص زمین، آتش، باد و آذرخش آفریده شدند...",
            durationSec = 3.2f, zoomFrom = 1.02f, zoomTo = 1.14f, panXFrom = -0.02f, panXTo = 0.015f,
            atmosphere = ShotAtmosphere.GOLD_DUST, sfxCue = ShotSfx.BEAT
        ),
        StoryFrame(
            R.drawable.img_cut_weapons_origin,
            "دستکشِ وُگائو، شلاقِ شعله‌ی بی‌پایان، کلاه‌خودِ بادها و چرخ‌هایِ طوفان!",
            durationSec = 3.6f, zoomFrom = 1.08f, zoomTo = 1.24f, panXFrom = 0.01f, panXTo = -0.022f, panYFrom = 0.01f, panYTo = -0.018f,
            flashWhite = true, impactShake = 5f, atmosphere = ShotAtmosphere.EMBER, sfxCue = ShotSfx.SWORD
        ),
        StoryFrame(
            R.drawable.img_cut_weapons_sealed,
            "هر کس هر چهار سلاح را به دست آورد، قدرت گشودنِ مُهر شمشیرِ سایه و فرمانروایی بر لشکرِ سایه را خواهد داشت!",
            durationSec = 3.4f, zoomFrom = 1.18f, zoomTo = 1.03f, panXFrom = 0.02f, panXTo = -0.02f,
            atmosphere = ShotAtmosphere.STORM, sfxCue = ShotSfx.BEAT
        ),
        StoryFrame(
            R.drawable.img_cut_dragon_scroll,
            "برای همین، آن چهار سلاح در چهار گوشه‌ی جهان پنهان و زیر نگهبانی جنگجویانِ بی‌رحم قفل شدند.",
            durationSec = 2.9f, zoomFrom = 1.03f, zoomTo = 1.17f, panXFrom = -0.015f, panXTo = 0.02f,
            atmosphere = ShotAtmosphere.GOLD_DUST
        ),
        StoryFrame(
            R.drawable.img_bg_village,
            "شوالیه‌ی سایه در انزوا و سکوت، روحِ هر حریف شکست‌خورده را درونِ تیغه‌ی سیاه خود مُهر می‌کرد...",
            durationSec = 2.9f, zoomFrom = 1.02f, zoomTo = 1.15f, panXFrom = -0.022f, panXTo = 0.015f,
            atmosphere = ShotAtmosphere.ASH, sfxCue = ShotSfx.BEAT
        ),
        StoryFrame(
            R.drawable.img_cut_theft,
            "تا اینکه کلاوس و وروکا دومونت در شبی بارانی دستکش وُگائو را ربودند تا پیش از او به قدرت برسند!",
            durationSec = 2.9f, zoomFrom = 1.04f, zoomTo = 1.22f, panXFrom = 0.02f, panXTo = -0.022f,
            flashWhite = true, impactShake = 7f, atmosphere = ShotAtmosphere.EMBER, sfxCue = ShotSfx.BOSS_HORN
        ),
        StoryFrame(
            R.drawable.img_cut_luthera_ally,
            "بی‌هیچ یار و همراهی — تنها با سایه‌ی خود که از تاریکی برمی‌خیزد — شوالیه شکارِ سلاح‌ها را آغاز کرد.",
            durationSec = 3.0f, zoomFrom = 1.16f, zoomTo = 1.03f, panXFrom = 0.024f, panXTo = -0.018f,
            atmosphere = ShotAtmosphere.ASH
        ),
        StoryFrame(
            R.drawable.img_cut_vow,
            "هر چهار سلاح باید تصاحب شوند؛ تنها آن‌گاه لشکرِ سایه از شمشیر آزاد و فرمانبردار خواهد شد.",
            durationSec = 3.1f, zoomFrom = 1.03f, zoomTo = 1.18f, panYFrom = 0.014f, panYTo = -0.02f,
            atmosphere = ShotAtmosphere.SOUL_MIST, sfxCue = ShotSfx.BEAT
        )
    )

    is CutsceneKind.ChapterIntro -> when (kind.realmId) {
        "realm_india" -> listOf(
            StoryFrame(R.drawable.img_cut_mr_ping_caravan, "فصل دوم • شوالیه‌ی سایه تنها با سایه‌ی خود از شن‌زارهای سوزان هند می‌گذرد...", 2.6f, 1.02f, 1.16f, -0.022f, 0.016f, atmosphere = ShotAtmosphere.GOLD_DUST, sfxCue = ShotSfx.BEAT),
            StoryFrame(R.drawable.img_cut_india_gate, "دروازه‌ی شهر گمشده زیر شن‌های طلایی سر برآورده است!", 2.7f, 1.04f, 1.20f, 0.02f, -0.015f, atmosphere = ShotAtmosphere.GOLD_DUST),
            StoryFrame(R.drawable.img_bg_india, "دومین سلاح تیان‌شانگ — شلاق شعله‌ی بی‌پایان — در چنگال روخمینی پنهان است.", 2.6f, 1.14f, 1.03f, -0.018f, 0.018f, atmosphere = ShotAtmosphere.EMBER, sfxCue = ShotSfx.SWORD)
        )
        "realm_islands" -> listOf(
            StoryFrame(R.drawable.img_cut_islands_voyage, "فصل سوم • قایقِ سیاه شوالیه تنها به سوی دریاهای طوفانی به راه افتاد.", 2.6f, 1.02f, 1.16f, -0.024f, 0.02f, atmosphere = ShotAtmosphere.STORM, sfxCue = ShotSfx.BEAT),
            StoryFrame(R.drawable.img_cut_wind_archipelago, "صخره‌های اقیانوس زیر جادوی کلاه‌خود بادها در آسمان شناورند!", 2.6f, 1.05f, 1.22f, 0.022f, -0.018f, atmosphere = ShotAtmosphere.STORM),
            StoryFrame(R.drawable.img_bg_islands, "کایل بر بلندترین جزیره‌های معلق با سومین سلاح کمین کرده است.", 2.5f, 1.15f, 1.03f, -0.015f, 0.018f, atmosphere = ShotAtmosphere.SOUL_MIST, sfxCue = ShotSfx.BOSS_HORN)
        )
        "realm_castle" -> listOf(
            StoryFrame(R.drawable.img_cut_tikal_lava, "فصل چهارم • ویرانه‌های آتشفشانی تیکال در دود و خاکستر می‌سوزد...", 2.5f, 1.03f, 1.16f, -0.022f, 0.018f, atmosphere = ShotAtmosphere.EMBER, sfxCue = ShotSfx.BEAT),
            StoryFrame(R.drawable.img_cut_akna_tikal, "شوالیه‌ی سایه تنها از پلِ گدازه‌ها می‌گذرد تا راه پنهان به قلعه را بگشاید.", 2.6f, 1.05f, 1.21f, 0.018f, -0.018f, atmosphere = ShotAtmosphere.EMBER),
            StoryFrame(R.drawable.img_cut_tikal_obsidian_forge, "در دل سنگ‌های بازالتی، ردپای آخرین سلاح — چرخ‌های طوفان — پدیدار شد!", 2.6f, 1.14f, 1.03f, -0.016f, 0.016f, flashWhite = true, impactShake = 6f, atmosphere = ShotAtmosphere.EMBER, sfxCue = ShotSfx.BOSS_HORN)
        )
        "realm_dungeons" -> listOf(
            StoryFrame(R.drawable.img_bg_cursed_forest, "در اعماق جنگل نفرین‌شده، دروازه‌ی دخمه‌های فراموش‌شده سر برآورده است...", 2.5f, 1.02f, 1.16f, -0.02f, 0.02f, atmosphere = ShotAtmosphere.SOUL_MIST, sfxCue = ShotSfx.BEAT),
            StoryFrame(R.drawable.img_cut_mastodon_puzzle, "کلیدهای کریستالی دخمه تنها با سرعت و مهارت شوالیه و سایه‌اش گشوده می‌شوند.", 2.6f, 1.06f, 1.22f, 0.018f, -0.018f, flashWhite = true, atmosphere = ShotAtmosphere.SOUL_MIST, sfxCue = ShotSfx.SOUL)
        )
        "realm_trials" -> listOf(
            StoryFrame(R.drawable.img_bg_shadow_arena, "گودالِ آزمون سایه — میدان بی‌رحمانه‌ی نبرد تن‌به‌تن!", 2.4f, 1.02f, 1.16f, -0.02f, 0.018f, atmosphere = ShotAtmosphere.ASH, sfxCue = ShotSfx.BEAT),
            StoryFrame(R.drawable.img_cut_colosseum_torches, "مشعل‌های کولوسئوم روشن شدند؛ رقیبان افسانه‌ای در تاریکی چشم‌به‌راه‌اند.", 2.6f, 1.05f, 1.23f, 0.018f, -0.018f, flashWhite = true, impactShake = 6f, atmosphere = ShotAtmosphere.EMBER, sfxCue = ShotSfx.BOSS_HORN)
        )
        else -> listOf(
            StoryFrame(R.drawable.img_bg_china, "فصل اول • کوهستان وانکون در مه سحرگاهی", 2.4f, 1.02f, 1.15f, -0.022f, 0.018f, atmosphere = ShotAtmosphere.ASH, sfxCue = ShotSfx.BEAT),
            StoryFrame(R.drawable.img_cut_twins_ambush, "ردپای دوقلوهای دومونت در شکستن دروازه‌ی معبد پیداست!", 2.6f, 1.05f, 1.21f, 0.018f, -0.018f, impactShake = 5f, atmosphere = ShotAtmosphere.EMBER, sfxCue = ShotSfx.SWORD),
            StoryFrame(R.drawable.img_cut_luthera_trial, "در خلوت شب، شوالیه و سایه‌اش برای تصاحب نخستین سلاح تیان‌شانگ آماده می‌شوند.", 2.6f, 1.15f, 1.03f, -0.016f, 0.018f, flashWhite = true, atmosphere = ShotAtmosphere.SOUL_MIST)
        )
    }

    is CutsceneKind.StoryInterlude -> when (kind.interludeId) {
        "china_mid" -> listOf(
            StoryFrame(R.drawable.img_cut_veruca_spell, "وروکا دومونت با جادوی تاریک، مُهر غار بامبو را برابر شوالیه بسته است!", 2.5f, 1.04f, 1.20f, 0.018f, -0.018f, flashWhite = true, impactShake = 6f, atmosphere = ShotAtmosphere.EMBER, sfxCue = ShotSfx.BOSS_HORN),
            StoryFrame(R.drawable.img_bg_china_shrine, "قفل‌های کریستالی مسیر بالا و پایین غار را بشکن و به معبد برس.", 2.4f, 1.14f, 1.03f, -0.015f, 0.018f, atmosphere = ShotAtmosphere.ASH)
        )
        "boss_klaus" -> listOf(
            StoryFrame(R.drawable.img_cut_china_chase, "شوالیه‌ی سایه بر فراز بام‌های وانکون راه گریز را می‌بندد...", 2.2f, 1.03f, 1.15f, -0.02f, 0.015f, atmosphere = ShotAtmosphere.ASH, sfxCue = ShotSfx.BEAT),
            StoryFrame(R.drawable.img_cut_klaus_escape, "کلاوس دستکش وُگائو را به دست کرده و قصد فرار با کشتی هوایی را دارد!", 2.6f, 1.06f, 1.25f, 0.02f, -0.018f, flashWhite = true, impactShake = 7f, atmosphere = ShotAtmosphere.GOLD_DUST, sfxCue = ShotSfx.BOSS_HORN)
        )
        "india_mid" -> listOf(
            StoryFrame(R.drawable.img_cut_diya_vault, "شوالیه مشعل‌به‌دست تنها به دخمه‌های زیرزمینی شهر گمشده قدم می‌گذارد...", 2.5f, 1.04f, 1.18f, -0.018f, 0.018f, atmosphere = ShotAtmosphere.GOLD_DUST, sfxCue = ShotSfx.BEAT),
            StoryFrame(R.drawable.img_cut_rukhmini_bazaar, "مراقب کمین مأموران روخمینی در راهروهای بازار و آتش‌کده باش!", 2.4f, 1.15f, 1.03f, 0.016f, -0.016f, atmosphere = ShotAtmosphere.EMBER)
        )
        "boss_rukhmini" -> listOf(
            StoryFrame(R.drawable.img_bg_india_vault, "مشعل‌های تالار خزانه‌ی شعله‌ی کهن ناگهان زبانه کشیدند...", 2.2f, 1.02f, 1.15f, -0.016f, 0.018f, atmosphere = ShotAtmosphere.EMBER, sfxCue = ShotSfx.BEAT),
            StoryFrame(R.drawable.img_cut_rukhmini_duel, "روخمینی با شلاق شعله‌ور در برابر شوالیه می‌ایستد — دوئل افسانه‌ای!", 2.6f, 1.05f, 1.26f, 0.02f, -0.02f, flashWhite = true, impactShake = 8f, atmosphere = ShotAtmosphere.EMBER, sfxCue = ShotSfx.BOSS_HORN)
        )
        "islands_mid" -> listOf(
            StoryFrame(R.drawable.img_cut_ping_forouzan_meet, "شوالیه یک‌تنه بر سینه‌ی موج‌های طوفانی به سوی دژ دریایی پیش می‌تازد...", 2.5f, 1.03f, 1.17f, -0.02f, 0.018f, atmosphere = ShotAtmosphere.STORM, sfxCue = ShotSfx.BEAT),
            StoryFrame(R.drawable.img_cut_forouzan_fleet, "ناوگان سیاه و آذرخش اقیانوس پل‌های ابری جزایر را در محاصره گرفته‌اند!", 2.5f, 1.06f, 1.24f, 0.02f, -0.018f, flashWhite = true, impactShake = 6f, atmosphere = ShotAtmosphere.STORM, sfxCue = ShotSfx.BOSS_HORN)
        )
        "boss_kyle" -> listOf(
            StoryFrame(R.drawable.img_bg_islands_peak, "باد بر بلندترین قله‌ی جزایر طوفانی زوزه می‌کشد...", 2.1f, 1.03f, 1.15f, -0.018f, 0.018f, atmosphere = ShotAtmosphere.STORM, sfxCue = ShotSfx.BEAT),
            StoryFrame(R.drawable.img_cut_kyle_storm, "کایل بر فراز گرداب فرمان طوفان می‌دهد؛ کلاه‌خود بادها روی سر اوست!", 2.6f, 1.05f, 1.26f, 0.018f, -0.018f, flashWhite = true, impactShake = 7f, atmosphere = ShotAtmosphere.STORM, sfxCue = ShotSfx.BOSS_HORN)
        )
        "castle_mid" -> listOf(
            StoryFrame(R.drawable.img_cut_akna_sabotage, "شوالیه مُهر زمردین معبد آتشفشانی را با تیغه‌ی سیاه می‌شکند!", 2.5f, 1.04f, 1.20f, -0.02f, 0.018f, impactShake = 5f, atmosphere = ShotAtmosphere.EMBER, sfxCue = ShotSfx.BEAT),
            StoryFrame(R.drawable.img_bg_volcano, "از فراز دریاچه‌های مِذابه بگذر و خودت را به قلعه‌ی سر آلفرد برسان!", 2.3f, 1.15f, 1.03f, 0.018f, -0.018f, atmosphere = ShotAtmosphere.EMBER)
        )
        "boss_alfred" -> listOf(
            StoryFrame(R.drawable.img_cut_alfred_betrayal, "سر آلفرد تالار تاج‌وتخت را در رعدوبرق و آذرخش محاصره کرده است!", 2.6f, 1.02f, 1.16f, -0.018f, 0.018f, atmosphere = ShotAtmosphere.STORM, sfxCue = ShotSfx.BEAT),
            StoryFrame(R.drawable.img_bg_castle, "تاریکی و صاعقه بر برج‌های قلعه‌ی طوفان فرود آمده است...", 2.2f, 1.15f, 1.04f, 0.016f, -0.016f, atmosphere = ShotAtmosphere.ASH),
            StoryFrame(R.drawable.img_cut_alfred_throne, "چهارمین سلاح تیان‌شانگ در سپر سر آلفرد می‌درخشد — آخرین مانع پیش از لشکر سایه!", 2.6f, 1.05f, 1.26f, -0.014f, 0.016f, flashWhite = true, impactShake = 8f, atmosphere = ShotAtmosphere.STORM, sfxCue = ShotSfx.BOSS_HORN)
        )
        "dungeon_crypt" -> listOf(
            StoryFrame(R.drawable.img_bg_sunken_crypt, "سردابه‌ی غرق‌شده پر از تله و کلیدهای زمان‌دار ۱۸ ثانیه‌ای است...", 2.3f, 1.03f, 1.16f, -0.018f, 0.016f, atmosphere = ShotAtmosphere.SOUL_MIST, sfxCue = ShotSfx.BEAT),
            StoryFrame(R.drawable.img_room_vault, "هر کلید رونی، گنجینه‌ای پنهان را در تاریکی آشکار می‌کند.", 2.2f, 1.14f, 1.04f, 0.016f, -0.016f, atmosphere = ShotAtmosphere.ASH, sfxCue = ShotSfx.SOUL)
        )
        "dungeon_frost" -> listOf(
            StoryFrame(R.drawable.img_bg_frost_citadel, "پل‌های یخ‌زده‌ی دژ شمالی، کوچک‌ترین لغزش یعنی سقوط در پرتگاه!", 2.3f, 1.03f, 1.16f, 0.018f, -0.018f, atmosphere = ShotAtmosphere.ASH, sfxCue = ShotSfx.BEAT),
            StoryFrame(R.drawable.img_bg_citadel_sky, "باد سوزان بر فراز ابرهای دژ یخی زوزه می‌کشد.", 2.2f, 1.15f, 1.03f, -0.016f, 0.016f, atmosphere = ShotAtmosphere.STORM)
        )
        "dungeon_abyss" -> listOf(
            StoryFrame(R.drawable.img_cut_knight_abyss_gate, "دروازه‌ی هزارتوی ژرفای سایه با سه قفل باستانی بسته شده است...", 2.4f, 1.03f, 1.18f, -0.018f, 0.018f, atmosphere = ShotAtmosphere.SOUL_MIST, sfxCue = ShotSfx.BEAT),
            StoryFrame(R.drawable.img_bg_crypt_deep, "هر سه کلید هزارتو را در بلندترین سکوها بیاب.", 2.3f, 1.14f, 1.03f, 0.016f, -0.016f, atmosphere = ShotAtmosphere.ASH, sfxCue = ShotSfx.SOUL)
        )
        "trial_rivals" -> listOf(
            StoryFrame(R.drawable.img_cut_rivals_clash, "کلاوس و روخمینی هم‌زمان در برابر شوالیه‌ی تنها وارد کولوسئوم می‌شوند!", 2.5f, 1.05f, 1.24f, 0.018f, -0.018f, flashWhite = true, impactShake = 7f, atmosphere = ShotAtmosphere.EMBER, sfxCue = ShotSfx.BOSS_HORN),
            StoryFrame(R.drawable.img_cut_twin_shadow, "تنها همزادِ سایه‌ی خودت را در لحظه‌ی سرنوشت‌ساز احضار کن.", 2.2f, 1.15f, 1.04f, -0.015f, 0.015f, atmosphere = ShotAtmosphere.SOUL_MIST)
        )
        "trial_monarch" -> listOf(
            StoryFrame(R.drawable.img_room_tower, "سخت‌ترین آزمون آغاز شد — کایل و سر آلفرد هم‌زمان پیش می‌آیند!", 2.5f, 1.04f, 1.22f, -0.016f, 0.016f, flashWhite = true, impactShake = 7f, atmosphere = ShotAtmosphere.SOUL_MIST, sfxCue = ShotSfx.BOSS_HORN),
            StoryFrame(R.drawable.img_sk_title, "ثابت کن شایسته‌ی فرمانروایی بر لشکر سایه هستی!", 2.3f, 1.14f, 1.04f, 0.0f, 0.0f, impactShake = 5f, atmosphere = ShotAtmosphere.ASH, sfxCue = ShotSfx.SWORD)
        )
        else -> listOf(
            StoryFrame(R.drawable.img_shop_shrine, "شوالیه در تنهایی تاریکی پیش می‌رود...", 2.2f, 1.03f, 1.16f, -0.015f, 0.015f, atmosphere = ShotAtmosphere.ASH, sfxCue = ShotSfx.BEAT),
            StoryFrame(R.drawable.img_shop_potion, "توشه‌ات را آماده کن و به نبرد بعدی بتاز.", 2.2f, 1.14f, 1.04f, 0.015f, -0.015f, atmosphere = ShotAtmosphere.SOUL_MIST)
        )
    }

    is CutsceneKind.RelicFound -> when (kind.relic) {
        RelicWeapon.GAUNTLET -> listOf(
            StoryFrame(R.drawable.img_cut_gauntlet_claim, "نخستین سلاح — دستکش وُگائو — به چنگ شوالیه‌ی سایه افتاد!", 2.6f, 1.04f, 1.22f, -0.016f, 0.016f, flashWhite = true, impactShake = 6f, atmosphere = ShotAtmosphere.GOLD_DUST, sfxCue = ShotSfx.VICTORY),
            StoryFrame(R.drawable.img_cut_gauntlet_shockwave, "۱ از ۴ سلاح گرد آمد؛ دیوارهای سنگی در هم می‌شکنند — مقصد بعدی: هند!", 2.6f, 1.14f, 1.03f, 0.016f, -0.016f, atmosphere = ShotAtmosphere.GOLD_DUST, sfxCue = ShotSfx.SOUL)
        )
        RelicWeapon.WHIP -> listOf(
            StoryFrame(R.drawable.img_cut_whip_flame_unleashed, "دومین سلاح — شلاق شعله‌ی بی‌پایان — تصاحب شد!", 2.6f, 1.04f, 1.22f, 0.018f, -0.016f, flashWhite = true, impactShake = 6f, atmosphere = ShotAtmosphere.EMBER, sfxCue = ShotSfx.VICTORY),
            StoryFrame(R.drawable.img_room_relics, "۲ از ۴ سلاح گرد آمد؛ ریشه‌های تاریک می‌سوزند — مقصد بعدی: جزایر طوفانی!", 2.5f, 1.15f, 1.03f, -0.016f, 0.016f, atmosphere = ShotAtmosphere.STORM, sfxCue = ShotSfx.SOUL)
        )
        RelicWeapon.HELM -> listOf(
            StoryFrame(R.drawable.img_cut_helm_wind_flight, "سومین سلاح — کلاه‌خود بادها — به دست آمد و طوفان رام شد!", 2.6f, 1.04f, 1.22f, -0.016f, 0.016f, flashWhite = true, impactShake = 6f, atmosphere = ShotAtmosphere.STORM, sfxCue = ShotSfx.VICTORY),
            StoryFrame(R.drawable.img_room_forge, "۳ از ۴ سلاح گرد آمد؛ تنها یک سلاح مانده تا لشکر سایه از شمشیر آزاد شود!", 2.5f, 1.15f, 1.03f, 0.016f, -0.016f, atmosphere = ShotAtmosphere.EMBER, sfxCue = ShotSfx.SOUL)
        )
        RelicWeapon.WHEELS -> listOf(
            StoryFrame(R.drawable.img_cut_wheels_lightning_cast, "چهارمین سلاح — چرخ‌های طوفان — تصاحب شد!", 2.6f, 1.04f, 1.22f, 0.016f, -0.016f, flashWhite = true, impactShake = 7f, atmosphere = ShotAtmosphere.STORM, sfxCue = ShotSfx.VICTORY),
            StoryFrame(R.drawable.img_cut_pangaea_rift, "هر چهار سلاح کامل شدند... وقت آزاد کردنِ لشکر سایه از شمشیر و فرمانروایی بر آن است!", 2.9f, 1.04f, 1.20f, -0.012f, 0.012f, atmosphere = ShotAtmosphere.GOLD_DUST, sfxCue = ShotSfx.BEAT)
        )
    }

    is CutsceneKind.ShadowArmyEnding -> listOf(
        StoryFrame(R.drawable.img_bg_altar_hall, "شوالیه‌ی سایه با هر چهار سلاحِ تیان‌شانگ بر محرابِ پایانی می‌ایستد...", 2.6f, 1.02f, 1.14f, -0.018f, 0.014f, atmosphere = ShotAtmosphere.SOUL_MIST, sfxCue = ShotSfx.BEAT),
        StoryFrame(R.drawable.img_cut_four_relics_altar, "نیروی هر چهار سلاح گرد آمد تا مُهرِ شمشیر سایه شکسته شود.", 2.8f, 1.04f, 1.20f, 0.016f, -0.016f, atmosphere = ShotAtmosphere.GOLD_DUST, sfxCue = ShotSfx.SOUL),
        StoryFrame(R.drawable.img_cut_blade_souls, "هزاران روحِ اسیر درون تیغه‌ی سیاه برای آزادی به لرزه افتادند...", 2.6f, 1.06f, 1.22f, -0.016f, 0.016f, atmosphere = ShotAtmosphere.SOUL_MIST, sfxCue = ShotSfx.SOUL),
        StoryFrame(R.drawable.img_cut_summon, "مُهرِ شمشیر سایه از هم شکافت...", 2.8f, 1.04f, 1.22f, 0.0f, 0.0f, panYFrom = 0.015f, panYTo = -0.025f, impactShake = 5f, atmosphere = ShotAtmosphere.SOUL_MIST, sfxCue = ShotSfx.BOSS_HORN),
        StoryFrame(R.drawable.img_cut_blade_slam, "لشکرِ سایه، از شمشیر آزاد شوید — با قدرتِ این چهار سلاح بر شما فرمان می‌رانم!", 3.1f, 1.02f, 1.25f, 0.0f, 0.0f, flashWhite = true, impactShake = 11f, atmosphere = ShotAtmosphere.ASH, sfxCue = ShotSfx.SWORD),
        // Silent cliffhanger emergence of the freed Shadow Army
        StoryFrame(R.drawable.img_cut_army, "", 2.5f, 1.03f, 1.16f, -0.022f, 0.02f, atmosphere = ShotAtmosphere.SOUL_MIST, sfxCue = ShotSfx.BEAT),
        StoryFrame(R.drawable.img_cut_army_eyes, "", 2.6f, 1.16f, 1.02f, 0.02f, -0.018f, atmosphere = ShotAtmosphere.SOUL_MIST),
        StoryFrame(R.drawable.img_cut_army_unknown_1, "", 3.4f, 1.02f, 1.18f, -0.022f, 0.018f, atmosphere = ShotAtmosphere.SOUL_MIST, sfxCue = ShotSfx.SOUL),
        StoryFrame(R.drawable.img_cut_army_unknown_2, "", 3.6f, 1.18f, 1.02f, 0.02f, -0.02f, atmosphere = ShotAtmosphere.SOUL_MIST),
        StoryFrame(R.drawable.img_cut_monarch_throne, "ادامه دارد...", 3.8f, 1.03f, 1.16f, -0.012f, 0.012f, atmosphere = ShotAtmosphere.ASH, sfxCue = ShotSfx.VICTORY)
    )
}

/**
 * Pure auto-play cinematic film player:
 * Smooth 60fps Ken Burns multi-shot choreography, handheld impact shake, atmospheric embers/ash/mist,
 * light sweep flares, synced procedural sound cues — ZERO progress bars, ZERO skip or continue buttons.
 */
@Composable
fun CutsceneOverlay(
    kind: CutsceneKind,
    largeText: Boolean,
    sfx: ShadowSfx? = null,
    onDone: () -> Unit
) {
    // Pure cinema — back button does not interrupt playback
    BackHandler(enabled = true) {}

    val frames = remember(kind) { buildFrames(kind) }
    val starts = remember(frames) {
        var acc = 0f
        frames.map { f -> val s = acc; acc += f.durationSec; s }
    }
    val totalDuration = remember(frames) { frames.sumOf { it.durationSec.toDouble() }.toFloat() }

    var showRelicCard by remember(kind) { mutableStateOf(false) }
    if (kind is CutsceneKind.RelicFound && showRelicCard) {
        RelicAcquiredCard(relic = kind.relic, onDone = onDone)
        return
    }

    val resources = LocalContext.current.resources
    var elapsed by remember(kind) { mutableFloatStateOf(0f) }
    var lastPlayedCueIdx by remember(kind) { mutableIntStateOf(-1) }

    LaunchedEffect(kind) {
        var lastNs = 0L
        while (elapsed < totalDuration) {
            withFrameNanos { now ->
                if (lastNs != 0L) {
                    elapsed += ((now - lastNs) / 1_000_000_000f).coerceIn(0f, 0.05f)
                }
                lastNs = now
            }
        }
        when (kind) {
            is CutsceneKind.RelicFound -> showRelicCard = true
            is CutsceneKind.ShadowArmyEnding -> {
                delay(4200L)
                onDone()
            }
            else -> onDone()
        }
    }

    val currentIdx = remember(elapsed, starts) {
        var idx = 0
        for (i in starts.indices) {
            if (elapsed >= starts[i]) idx = i
        }
        idx
    }

    // Trigger procedural cinematic SFX cue once per shot
    LaunchedEffect(currentIdx, kind) {
        if (currentIdx != lastPlayedCueIdx) {
            lastPlayedCueIdx = currentIdx
            when (frames[currentIdx].sfxCue) {
                ShotSfx.BEAT -> sfx?.playCutsceneBeat()
                ShotSfx.BOSS_HORN -> sfx?.playBossRoar()
                ShotSfx.SWORD -> sfx?.playHeavySlash()
                ShotSfx.SOUL -> sfx?.playSoulAbsorb()
                ShotSfx.VICTORY -> sfx?.playVictory()
                ShotSfx.NONE -> Unit
            }
        }
    }

    val currentFrame = frames[currentIdx]
    val frameLocalT = (elapsed - starts[currentIdx]).coerceAtLeast(0f)
    val frameProgress = (frameLocalT / currentFrame.durationSec.coerceAtLeast(0.1f)).coerceIn(0f, 1f)
    val isEndingFinalHold = kind is CutsceneKind.ShadowArmyEnding && elapsed >= totalDuration - 0.15f

    // Smooth caption fade-in / fade-out per shot
    val captionAlpha = (
        (frameLocalT / 0.35f).coerceIn(0f, 1f) *
        ((currentFrame.durationSec - frameLocalT) / 0.30f).coerceIn(0f, 1f)
    ).coerceIn(0f, 1f)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianVoid)
            .testTag("cutscene_overlay")
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val crossfade = 0.55f
            val globalFadeIn = (elapsed / 0.40f).coerceIn(0f, 1f)
            val globalFadeOut = if (kind is CutsceneKind.ShadowArmyEnding) 1f
            else ((totalDuration - elapsed) / 0.35f).coerceIn(0f, 1f)
            val masterAlpha = globalFadeIn * globalFadeOut

            // Subtle organic camera breathing + impact shake on dramatic beats
            val shakeEnv = if (currentFrame.impactShake > 0f && frameLocalT < 0.45f) {
                (1f - frameLocalT / 0.45f) * currentFrame.impactShake
            } else 0f
            val shakeX = (sin(elapsed * 47f) * shakeEnv + sin(elapsed * 1.3f) * 2.2f) / size.width.coerceAtLeast(1f)
            val shakeY = (cos(elapsed * 53f) * shakeEnv + cos(elapsed * 1.1f) * 1.8f) / size.height.coerceAtLeast(1f)

            // Draw outgoing previous shot during smooth cross-fade
            if (currentIdx > 0 && frameLocalT < crossfade) {
                val prev = frames[currentIdx - 1]
                val outAlpha = (1f - frameLocalT / crossfade).coerceIn(0f, 1f) * masterAlpha
                drawKenBurns(
                    bmp = BitmapBank.get(resources, prev.imageRes, 1280),
                    zoom = prev.zoomTo,
                    panX = prev.panXTo,
                    panY = prev.panYTo,
                    alpha = outAlpha
                )
            }

            // Smooth ease-in-out curve for natural cinema camera glide
            val eased = frameProgress * frameProgress * (3f - 2f * frameProgress)
            val inAlpha = (if (currentIdx == 0) 1f else (frameLocalT / crossfade).coerceIn(0f, 1f)) * masterAlpha
            val zoom = currentFrame.zoomFrom + (currentFrame.zoomTo - currentFrame.zoomFrom) * eased
            val px = currentFrame.panXFrom + (currentFrame.panXTo - currentFrame.panXFrom) * eased + shakeX
            val py = currentFrame.panYFrom + (currentFrame.panYTo - currentFrame.panYFrom) * eased + shakeY

            drawKenBurns(
                bmp = BitmapBank.get(resources, currentFrame.imageRes, 1280),
                zoom = zoom,
                panX = px,
                panY = py,
                alpha = inAlpha
            )

            // Subtle sweeping diagonal cinematic light beam across the frame
            val beamX = size.width * (0.15f + 0.70f * eased)
            drawRect(
                Brush.linearGradient(
                    colorStops = arrayOf(
                        0.0f to Color.Transparent,
                        0.45f to Color(0x0CF8FAFC),
                        0.50f to Color(0x16F8FAFC),
                        0.55f to Color(0x0CF8FAFC),
                        1.0f to Color.Transparent
                    ),
                    start = Offset(beamX - size.width * 0.28f, 0f),
                    end = Offset(beamX + size.width * 0.28f, size.height)
                )
            )

            // Drifting atmospheric particles using painted sprite textures (zero code-drawn shapes!)
            drawCutsceneAtmosphere(resources, elapsed, currentFrame.atmosphere, masterAlpha)

            // Dramatic white impact flash on key story beats
            if (currentFrame.flashWhite && frameLocalT < 0.34f) {
                val fa = (1f - frameLocalT / 0.34f) * 0.56f
                drawRect(Color(0xFFF8FAFC).copy(alpha = fa))
            }

            // Theatrical obsidian vignette
            drawRect(
                Brush.radialGradient(
                    colorStops = arrayOf(
                        0.0f to Color.Transparent,
                        0.58f to Color(0x2E000000),
                        1.0f to Color(0xD2000000)
                    ),
                    center = Offset(size.width * 0.5f, size.height * 0.5f),
                    radius = size.maxDimension * 0.64f
                )
            )
        }

        // Top & bottom cinema letterbox bars
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.095f)
                .background(Color.Black)
                .align(Alignment.TopCenter)
        )
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.095f)
                .background(Color.Black)
                .align(Alignment.BottomCenter)
        )

        // Final "ادامه دارد..." title card (auto-exits, no buttons) or multi-line cinematic caption
        if (isEndingFinalHold) {
            Column(
                modifier = Modifier
                    .align(Alignment.Center)
                    .clip(RoundedCornerShape(18.dp))
                    .background(Color(0xD8050608))
                    .border(1.5.dp, BoneSilver.copy(alpha = 0.75f), RoundedCornerShape(18.dp))
                    .padding(horizontal = 42.dp, vertical = 26.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "فرمانروای لشکر سایه",
                    style = MaterialTheme.typography.titleMedium,
                    color = AshMuted
                )
                Text(
                    text = "ادامه دارد...",
                    style = MaterialTheme.typography.displayLarge.copy(
                        fontFamily = DisplayFontFamily,
                        fontSize = 52.sp
                    ),
                    color = MoonlitWhite,
                    modifier = Modifier.testTag("ending_to_be_continued_text")
                )
            }
        } else if (currentFrame.captionFa.isNotBlank()) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(horizontal = 42.dp, vertical = 38.dp)
                    .alpha(captionAlpha)
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color(0xD2050608))
                    .border(1.dp, SteelBorder.copy(alpha = 0.70f), RoundedCornerShape(12.dp))
                    .padding(horizontal = 24.dp, vertical = 10.dp)
            ) {
                Text(
                    text = currentFrame.captionFa,
                    style = if (largeText) MaterialTheme.typography.titleMedium.copy(fontSize = 18.sp, lineHeight = 25.sp)
                    else MaterialTheme.typography.titleSmall.copy(fontSize = 15.sp, lineHeight = 22.sp),
                    color = MoonlitWhite,
                    textAlign = TextAlign.Center,
                    maxLines = 3
                )
            }
        }
    }
}

private fun DrawScope.drawCutsceneAtmosphere(
    resources: android.content.res.Resources,
    time: Float,
    atmosphere: ShotAtmosphere,
    alphaScale: Float
) {
    val dropBmp = BitmapBank.get(resources, R.drawable.spr_vfx_ember_drop, 64)
    val blobBmp = BitmapBank.get(resources, R.drawable.spr_vfx_glow_blob, 96)
    val count = if (atmosphere == ShotAtmosphere.STORM) 34 else 24
    for (i in 0 until count) {
        val seed = i * 173.3f + 41f
        when (atmosphere) {
            ShotAtmosphere.EMBER -> if (dropBmp != null) {
                val x = ((seed * 13f + sin(time * 1.8f + i) * 26f + time * (16f + (i % 4) * 7f)) % size.width + size.width) % size.width
                val y = size.height - ((seed * 9f + time * (46f + (i % 5) * 14f)) % size.height)
                val col = if (i % 3 == 0) Color(0xFFFDE047) else Color(0xFFEA580C)
                val sz = (9 + (i % 3) * 4)
                drawImage(
                    image = dropBmp,
                    dstOffset = IntOffset((x - sz * 0.5f).roundToInt(), (y - sz * 0.5f).roundToInt()),
                    dstSize = IntSize(sz, (sz * 1.25f).roundToInt()),
                    alpha = (0.65f * alphaScale).coerceIn(0f, 1f),
                    colorFilter = ColorFilter.tint(col, BlendMode.Modulate),
                    filterQuality = FilterQuality.Low
                )
            }
            ShotAtmosphere.GOLD_DUST -> if (blobBmp != null) {
                val x = ((seed * 11f + sin(time * 0.9f + i) * 20f) % size.width + size.width) % size.width
                val y = size.height - ((seed * 7f + time * (20f + (i % 3) * 9f)) % size.height)
                val pulse = 0.35f + 0.35f * sin(time * 2.4f + i * 1.7f)
                val sz = (8 + (i % 2) * 5)
                drawImage(
                    image = blobBmp,
                    dstOffset = IntOffset((x - sz * 0.5f).roundToInt(), (y - sz * 0.5f).roundToInt()),
                    dstSize = IntSize(sz, sz),
                    alpha = (pulse * alphaScale).coerceIn(0f, 1f),
                    colorFilter = ColorFilter.tint(Color(0xFFFBBF24), BlendMode.Modulate),
                    filterQuality = FilterQuality.Low
                )
            }
            ShotAtmosphere.STORM -> if (dropBmp != null) {
                val x = ((seed * 19f - time * (240f + (i % 4) * 60f)) % size.width + size.width) % size.width
                val y = ((seed * 23f + time * (460f + (i % 3) * 90f)) % size.height)
                rotate(degrees = 22f, pivot = Offset(x, y)) {
                    drawImage(
                        image = dropBmp,
                        dstOffset = IntOffset((x - 3f).roundToInt(), (y - 12f).roundToInt()),
                        dstSize = IntSize(6, 24),
                        alpha = (0.34f * alphaScale).coerceIn(0f, 1f),
                        colorFilter = ColorFilter.tint(Color(0xFFCBD5E1), BlendMode.Modulate),
                        filterQuality = FilterQuality.Low
                    )
                }
            }
            ShotAtmosphere.SOUL_MIST -> if (blobBmp != null) {
                val x = ((seed * 11f + cos(time * 0.8f + i) * 32f) % size.width + size.width) % size.width
                val y = size.height - ((seed * 13f + time * (24f + (i % 4) * 8f)) % size.height)
                val pulse = 0.25f + 0.28f * sin(time * 2.0f + i)
                val sz = (10 + (i % 3) * 4)
                drawImage(
                    image = blobBmp,
                    dstOffset = IntOffset((x - sz * 0.5f).roundToInt(), (y - sz * 0.5f).roundToInt()),
                    dstSize = IntSize(sz, sz),
                    alpha = (pulse * alphaScale).coerceIn(0f, 1f),
                    colorFilter = ColorFilter.tint(Color(0xFFE2E8F0), BlendMode.Modulate),
                    filterQuality = FilterQuality.Low
                )
            }
            ShotAtmosphere.ASH -> if (blobBmp != null) {
                val x = ((seed * 11f - time * (28f + (i % 4) * 8f) + sin(time + i) * 14f) % size.width + size.width) % size.width
                val y = ((seed * 13f + time * (32f + (i % 3) * 10f)) % size.height)
                val sz = (8 + (i % 3) * 3)
                drawImage(
                    image = blobBmp,
                    dstOffset = IntOffset((x - sz * 0.5f).roundToInt(), (y - sz * 0.5f).roundToInt()),
                    dstSize = IntSize(sz, sz),
                    alpha = (0.34f * alphaScale).coerceIn(0f, 1f),
                    colorFilter = ColorFilter.tint(Color(0xFFCBD5E1), BlendMode.Modulate),
                    filterQuality = FilterQuality.Low
                )
            }
        }
    }
}

@Composable
private fun RelicAcquiredCard(relic: RelicWeapon, onDone: () -> Unit) {
    LaunchedEffect(relic) {
        delay(3200L)
        onDone()
    }
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xF0050608))
            .safeDrawingPadding()
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(
            modifier = Modifier
                .width(540.dp)
                .clip(RoundedCornerShape(20.dp))
                .background(CharcoalDepth)
                .border(2.dp, relic.accent, RoundedCornerShape(20.dp))
                .padding(22.dp),
            horizontalArrangement = Arrangement.spacedBy(22.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Image(
                painter = painterResource(relic.iconRes),
                contentDescription = relic.nameFa,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(164.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .border(1.8.dp, relic.accent, RoundedCornerShape(16.dp))
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = relic.elementFa,
                    style = MaterialTheme.typography.labelLarge,
                    color = relic.accent,
                    fontWeight = FontWeight.ExtraBold
                )
                Text(
                    text = relic.nameFa,
                    style = MaterialTheme.typography.displaySmall.copy(fontFamily = DisplayFontFamily),
                    color = MoonlitWhite
                )
                Text(
                    text = relic.combatDescFa,
                    style = MaterialTheme.typography.bodySmall,
                    color = BoneSilver,
                    maxLines = 2
                )
            }
        }
    }
}

private fun DrawScope.drawKenBurns(
    bmp: ImageBitmap?,
    zoom: Float,
    panX: Float = 0f,
    panY: Float = 0f,
    alpha: Float = 1f
) {
    if (bmp == null || alpha <= 0.01f) return
    val srcAspect = bmp.width.toFloat() / bmp.height.coerceAtLeast(1)
    val dstAspect = size.width / size.height.coerceAtLeast(1f)
    val baseW: Float
    val baseH: Float
    if (srcAspect > dstAspect) {
        baseH = size.height
        baseW = baseH * srcAspect
    } else {
        baseW = size.width
        baseH = baseW / srcAspect
    }
    val w = baseW * zoom
    val h = baseH * zoom
    val ox = (size.width - w) * 0.5f + panX * size.width
    val oy = (size.height - h) * 0.5f + panY * size.height
    drawImage(
        image = bmp,
        dstOffset = IntOffset(ox.roundToInt(), oy.roundToInt()),
        dstSize = IntSize(w.roundToInt(), h.roundToInt()),
        alpha = alpha.coerceIn(0f, 1f),
        filterQuality = FilterQuality.Medium
    )
}

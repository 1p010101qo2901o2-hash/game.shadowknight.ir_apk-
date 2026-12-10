package game.shadowknight.ir.engine

import android.content.res.Resources
import android.graphics.BitmapFactory
import android.graphics.BitmapShader
import android.graphics.Matrix
import android.graphics.Shader
import androidx.annotation.DrawableRes
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.asImageBitmap
import game.shadowknight.ir.R
import java.util.concurrent.ConcurrentHashMap

/**
 * Thread-safe decoded ImageBitmap & tiled ShaderBrush cache preloaded on Dispatchers.IO.
 */
object BitmapBank {
    private val cache = ConcurrentHashMap<Int, ImageBitmap>()
    private val shaderCache = ConcurrentHashMap<Long, ShaderBrush>()

    fun get(resources: Resources, @DrawableRes resId: Int, maxDim: Int = 1024): ImageBitmap? {
        cache[resId]?.let { return it }
        return runCatching {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeResource(resources, resId, bounds)
            var sample = 1
            while (bounds.outWidth / sample > maxDim || bounds.outHeight / sample > maxDim) {
                sample *= 2
            }
            val opts = BitmapFactory.Options().apply { inSampleSize = sample }
            val bmp = BitmapFactory.decodeResource(resources, resId, opts) ?: return null
            bmp.asImageBitmap().also { cache[resId] = it }
        }.getOrNull()
    }

    /** Returns a cached repeating ShaderBrush for seamless hand-painted world textures. */
    fun getTileShader(
        resources: Resources,
        @DrawableRes resId: Int,
        tileScale: Float = 0.55f
    ): ShaderBrush? {
        val scaleKey = (tileScale * 100f).toInt().toLong() and 0xFFFFFFFFL
        val key = (resId.toLong() shl 32) or scaleKey
        shaderCache[key]?.let { return it }
        val img = get(resources, resId, 512) ?: return null
        val androidBmp = img.asAndroidBitmap()
        val shader = BitmapShader(androidBmp, Shader.TileMode.REPEAT, Shader.TileMode.REPEAT)
        if (tileScale != 1f) {
            val m = Matrix()
            m.setScale(tileScale, tileScale)
            shader.setLocalMatrix(m)
        }
        return ShaderBrush(shader).also { shaderCache[key] = it }
    }

    fun preloadAll(resources: Resources) {
        val sprites = listOf(
            R.drawable.spr_hero_idle,
            R.drawable.spr_hero_idle2,
            R.drawable.spr_hero_idle3,
            R.drawable.spr_hero_run1,
            R.drawable.spr_hero_run2,
            R.drawable.spr_hero_run3,
            R.drawable.spr_hero_run4,
            R.drawable.spr_hero_run5,
            R.drawable.spr_hero_run6,
            R.drawable.spr_hero_crouch1,
            R.drawable.spr_hero_crouch2,
            R.drawable.spr_hero_slash1,
            R.drawable.spr_hero_slash1b,
            R.drawable.spr_hero_slash2,
            R.drawable.spr_hero_slash2b,
            R.drawable.spr_hero_slash3a,
            R.drawable.spr_hero_slash3b,
            R.drawable.spr_hero_jump,
            R.drawable.spr_hero_jump1,
            R.drawable.spr_hero_jump2,
            R.drawable.spr_hero_jump3,
            R.drawable.spr_hero_fall1,
            R.drawable.spr_hero_guard,
            R.drawable.spr_hero_guard2,
            R.drawable.spr_hero_dash,
            R.drawable.spr_hero_dash2,
            R.drawable.spr_hero_absorb,
            R.drawable.spr_hero_absorb2,
            R.drawable.spr_hero_absorb3,
            R.drawable.spr_checkpoint_unlit,
            R.drawable.spr_checkpoint_lit,
            R.drawable.spr_enemy_guard,
            R.drawable.spr_enemy_guard2,
            R.drawable.spr_enemy_mage,
            R.drawable.spr_enemy_mage2,
            R.drawable.spr_enemy_mage3,
            R.drawable.spr_enemy_mage4,
            R.drawable.spr_enemy_mage5,
            R.drawable.spr_enemy_mage6,
            R.drawable.spr_enemy_bat,
            R.drawable.spr_enemy_bat2,
            R.drawable.spr_enemy_spider,
            R.drawable.spr_enemy_spider2,
            R.drawable.spr_enemy_assassin,
            R.drawable.spr_enemy_assassin2,
            R.drawable.spr_enemy_brute,
            R.drawable.spr_enemy_brute2,
            R.drawable.spr_enemy_brute3,
            R.drawable.spr_enemy_brute4,
            R.drawable.spr_enemy_brute5,
            R.drawable.spr_enemy_brute6,
            R.drawable.spr_boss_klaus,
            R.drawable.spr_boss_klaus2,
            R.drawable.spr_boss_klaus3,
            R.drawable.spr_boss_klaus4,
            R.drawable.spr_boss_klaus5,
            R.drawable.spr_boss_klaus6,
            R.drawable.spr_boss_rukhmini,
            R.drawable.spr_boss_rukhmini2,
            R.drawable.spr_boss_rukhmini3,
            R.drawable.spr_boss_rukhmini4,
            R.drawable.spr_boss_rukhmini5,
            R.drawable.spr_boss_rukhmini6,
            R.drawable.spr_boss_kyle,
            R.drawable.spr_boss_kyle2,
            R.drawable.spr_boss_kyle3,
            R.drawable.spr_boss_kyle4,
            R.drawable.spr_boss_kyle5,
            R.drawable.spr_boss_kyle6,
            R.drawable.spr_boss_alfred,
            R.drawable.spr_boss_alfred2,
            R.drawable.spr_boss_alfred3,
            R.drawable.spr_boss_alfred4,
            R.drawable.spr_boss_alfred5,
            R.drawable.spr_boss_alfred6,
            R.drawable.spr_prop_grass,
            R.drawable.spr_prop_grass2,
            R.drawable.spr_prop_bush,
            R.drawable.spr_prop_bush2,
            R.drawable.spr_prop_crate,
            R.drawable.spr_prop_pot,
            R.drawable.spr_prop_crystal,
            R.drawable.spr_crystal_switch,
            R.drawable.spr_chest_closed,
            R.drawable.spr_chest_open,
            R.drawable.spr_gate_rune,
            R.drawable.spr_vfx_soul_wisp_1,
            R.drawable.spr_vfx_soul_wisp_2,
            R.drawable.spr_vfx_soul_wisp_3,
            R.drawable.spr_vfx_vortex_1,
            R.drawable.spr_vfx_vortex_2,
            R.drawable.spr_vfx_vortex_3,
            R.drawable.spr_vfx_vortex_4,
            R.drawable.spr_vfx_slash_1,
            R.drawable.spr_vfx_slash_2,
            R.drawable.spr_vfx_slash_3,
            R.drawable.spr_vfx_slash_4,
            R.drawable.spr_vfx_slash_up_1,
            R.drawable.spr_vfx_slash_up_2,
            R.drawable.spr_vfx_slash_up_3,
            R.drawable.spr_vfx_slash_up_4,
            R.drawable.spr_hazard_spikes,
            R.drawable.spr_puzzle_pedestal,
            R.drawable.spr_platform_moving,
            R.drawable.spr_arch_china,
            R.drawable.spr_arch_india,
            R.drawable.spr_arch_totem,
            R.drawable.spr_arch_ruin,
            R.drawable.spr_arch_brazier,
            R.drawable.spr_portal_locked,
            R.drawable.spr_portal_active,
            R.drawable.spr_bridge_span,
            R.drawable.spr_spider_web,
            R.drawable.spr_ui_hp_bar,
            R.drawable.spr_proj_shadow_wave_1,
            R.drawable.spr_proj_shadow_wave_2,
            R.drawable.spr_proj_shadow_wave_3,
            R.drawable.spr_proj_storm_wheel_1,
            R.drawable.spr_proj_storm_wheel_2,
            R.drawable.spr_proj_storm_wheel_3,
            R.drawable.spr_proj_storm_wheel_4,
            R.drawable.spr_proj_mage_1,
            R.drawable.spr_proj_mage_2,
            R.drawable.spr_proj_mage_3,
            R.drawable.spr_proj_wind_1,
            R.drawable.spr_proj_wind_2,
            R.drawable.spr_proj_wind_3,
            R.drawable.spr_proj_flame_1,
            R.drawable.spr_proj_flame_2,
            R.drawable.spr_proj_flame_3,
            R.drawable.spr_proj_lightning_1,
            R.drawable.spr_proj_lightning_2,
            R.drawable.spr_proj_lightning_3,
            R.drawable.spr_vfx_danger_mark,
            R.drawable.spr_vfx_shield_1,
            R.drawable.spr_vfx_shield_2,
            R.drawable.spr_vfx_whip_1,
            R.drawable.spr_vfx_whip_2,
            R.drawable.spr_vfx_whip_3,
            R.drawable.spr_vfx_whip_4,
            R.drawable.spr_vfx_shock_earth_1,
            R.drawable.spr_vfx_shock_earth_2,
            R.drawable.spr_vfx_shock_earth_3,
            R.drawable.spr_vfx_shock_wind_1,
            R.drawable.spr_vfx_shock_wind_2,
            R.drawable.spr_vfx_shock_wind_3,
            R.drawable.spr_vfx_shock_crimson_1,
            R.drawable.spr_vfx_shock_crimson_2,
            R.drawable.spr_vfx_shock_crimson_3,
            R.drawable.spr_vfx_shock_jade_1,
            R.drawable.spr_vfx_shock_jade_2,
            R.drawable.spr_vfx_shock_jade_3,
            R.drawable.spr_vfx_shock_silver_1,
            R.drawable.spr_vfx_shock_silver_2,
            R.drawable.spr_vfx_shock_silver_3,
            R.drawable.spr_vfx_glow_shadow,
            R.drawable.spr_vfx_glow_silver,
            R.drawable.spr_vfx_glow_gold,
            R.drawable.spr_vfx_glow_flame,
            R.drawable.spr_vfx_glow_emerald,
            R.drawable.spr_vfx_glow_crimson,
            R.drawable.spr_vfx_glow_sky,
            R.drawable.spr_vfx_glow_leaf,
            R.drawable.spr_vfx_glow_wood,
            R.drawable.spr_vfx_glow_ash,
            R.drawable.spr_vfx_drop_flame_1,
            R.drawable.spr_vfx_drop_flame_2,
            R.drawable.spr_vfx_drop_gold_1,
            R.drawable.spr_vfx_drop_gold_2,
            R.drawable.spr_vfx_drop_silver_1,
            R.drawable.spr_vfx_drop_silver_2,
            R.drawable.spr_vfx_drop_leaf_1,
            R.drawable.spr_vfx_drop_leaf_2,
            R.drawable.spr_vfx_drop_wood_1,
            R.drawable.spr_vfx_drop_wood_2,
            R.drawable.spr_vfx_drop_rain_1,
            R.drawable.spr_vfx_drop_rain_2
        )
        sprites.forEach { get(resources, it, 384) }

        val tiles = listOf(
            R.drawable.tex_ground_china,
            R.drawable.tex_ground_india,
            R.drawable.tex_ground_islands,
            R.drawable.tex_ground_volcano,
            R.drawable.tex_ground_castle,
            R.drawable.tex_bridge_wood,
            R.drawable.img_btn_sword,
            R.drawable.img_btn_twin,
            R.drawable.img_btn_jump,
            R.drawable.img_btn_shield
        )
        tiles.forEach { get(resources, it, 512) }

        val bgs = listOf(
            R.drawable.img_sk_title,
            R.drawable.img_bg_village,
            R.drawable.img_bg_china,
            R.drawable.img_bg_china_shrine,
            R.drawable.img_bg_india,
            R.drawable.img_bg_india_vault,
            R.drawable.img_bg_islands,
            R.drawable.img_bg_islands_peak,
            R.drawable.img_bg_volcano,
            R.drawable.img_bg_castle,
            R.drawable.img_bg_citadel_sky,
            R.drawable.img_bg_cursed_forest,
            R.drawable.img_bg_crypt_deep,
            R.drawable.img_bg_frost_citadel,
            R.drawable.img_bg_sunken_crypt,
            R.drawable.img_bg_shadow_arena,
            R.drawable.img_bg_altar_hall,
            R.drawable.img_cut_theft,
            R.drawable.img_cut_vow,
            R.drawable.img_cut_summon,
            R.drawable.img_cut_army,
            R.drawable.img_cut_army_unknown_1,
            R.drawable.img_cut_army_unknown_2,
            R.drawable.img_wpn_gauntlet,
            R.drawable.img_wpn_whip,
            R.drawable.img_wpn_helm,
            R.drawable.img_wpn_wheels
        )
        bgs.forEach { get(resources, it, 1024) }
    }
}

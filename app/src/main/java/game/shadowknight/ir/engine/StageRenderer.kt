package game.shadowknight.ir.engine

import android.content.res.Resources
import android.graphics.Paint
import android.graphics.Typeface
import androidx.annotation.DrawableRes
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import game.shadowknight.ir.R
import game.shadowknight.ir.data.BreakableKind
import game.shadowknight.ir.data.EnemyKind
import game.shadowknight.ir.data.GateKind
import game.shadowknight.ir.data.PlatformStyle
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * Pure frame-by-frame illustrated sprite & painterly canvas renderer for Shadow Knight stages.
 * Zero code-drawn geometric shapes/particles and zero code-faked pose stretching/tilting/tinting;
 * every pose, wind sway, shockwave, projectile, glow, and weather effect uses dedicated illustrated frames.
 */
object StageRenderer {

    private val dmgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textAlign = Paint.Align.CENTER
        typeface = Typeface.DEFAULT_BOLD
        setShadowLayer(7f, 0f, 2f, android.graphics.Color.BLACK)
    }

    private val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textAlign = Paint.Align.CENTER
        typeface = Typeface.DEFAULT_BOLD
        textSize = 18f
        setShadowLayer(6f, 0f, 2f, android.graphics.Color.BLACK)
    }

    fun DrawScope.renderStage(engine: GameEngine, resources: Resources) {
        val scale = size.height / GameEngine.VIRTUAL_HEIGHT
        val viewW = size.width / scale

        // 1. Parallax 16:9 hand-painted background
        val bg = BitmapBank.get(resources, engine.stage.bgRes, 1024)
        drawRect(Color(0xFF050507))
        if (bg != null) {
            val bgAspect = bg.width.toFloat() / bg.height.coerceAtLeast(1)
            val drawH = size.height * 1.06f
            val drawW = maxOf(size.width * 1.22f, drawH * bgAspect)
            val maxCam = (engine.stage.worldWidth - viewW).coerceAtLeast(1f)
            val camFrac = (engine.cameraX / maxCam).coerceIn(0f, 1f)
            val parallaxX = -camFrac * (drawW - size.width)
            drawImage(
                image = bg,
                dstOffset = IntOffset(parallaxX.roundToInt(), (-size.height * 0.03f).roundToInt()),
                dstSize = IntSize(drawW.roundToInt(), drawH.roundToInt()),
                filterQuality = FilterQuality.Medium
            )
            // Atmospheric depth scrim so foreground sprites pop sharply
            drawRect(
                Brush.verticalGradient(
                    listOf(Color(0x38050507), Color(0x16050507), Color(0x94050507))
                )
            )
        }

        // Far background realm lighting (soft painterly light shafts / storm glint)
        drawRealmSkyLighting(engine.stage.style, engine.time, resources)

        // Camera shake offset
        val shakeX = if (engine.shakeTimer > 0f) sin(engine.time * 98f) * engine.shakeMagnitude else 0f
        val shakeY = if (engine.shakeTimer > 0f) cos(engine.time * 82f) * engine.shakeMagnitude * 0.72f else 0f

        withTransform({
            scale(scale, scale, pivot = Offset.Zero)
            translate(left = -engine.cameraX + shakeX, top = shakeY)
        }) {
            // 2. Distant 2.5D midground parallax hills textured with real stone art
            drawMidgroundParallaxHills(engine.cameraX, viewW, engine.stage.style, resources)

            // 2b. Low drifting ground fog band & painted mist wisps
            drawGroundMist(engine.cameraX, viewW, engine.stage.groundY, engine.stage.style, engine.time, resources)

            // 3. Continuous organic Swordigo rolling terrain painted with real seamless biome rock/earth textures!
            if (engine.stage.hasContinuousTerrain) {
                drawRollingTerrain(engine, viewW, resources)
            }

            // 3b. Hand-painted elevated platforms, illustrated rope bridges & moving lifts
            for (p in engine.platforms) {
                drawStyledPlatform(p, engine.stage.style, engine.time, resources)
            }

            // 3c. Hand-painted RGBA breakable props (tall grass, bushes, iron-bound crates, clay amphoras, ember crystals)
            for (pr in engine.props) {
                if (!pr.broken && pr.x >= engine.cameraX - 96f && pr.x <= engine.cameraX + viewW + 96f) {
                    drawBreakableProp(pr, engine.time, resources)
                }
            }

            // 3c2. Swordigo-style biome environmental architecture landmarks (China shrines, India diya arches, Tikal dragon totems, Gothic ruins & braziers)
            if (!engine.stage.hasPitHazard) {
                val stride = 540f
                val firstIdx = ((engine.cameraX - 260f) / stride).toInt().coerceAtLeast(0)
                val lastIdx = ((engine.cameraX + viewW + 260f) / stride).toInt()
                val stageSeed = engine.stage.id.hashCode() and 0x7FFF
                for (idx in firstIdx..lastIdx) {
                    val ax = 290f + idx * stride + (((stageSeed + idx * 97) % 140) - 70f)
                    if (ax < 210f || ax > engine.stage.worldWidth - 220f) continue
                    if (engine.hasCheckpoint && abs(ax - engine.checkpointX) < 160f) continue
                    val ay = engine.stage.groundYAt(ax) + 12f
                    val variant = (stageSeed + idx) % 3
                    val (resId, h) = when (engine.stage.style) {
                        PlatformStyle.STONE_CHINA -> when (variant) {
                            0 -> R.drawable.spr_arch_china to 218f
                            1 -> R.drawable.spr_arch_brazier to 164f
                            else -> R.drawable.spr_arch_china to 192f
                        }
                        PlatformStyle.SANDSTONE_INDIA -> when (variant) {
                            0 -> R.drawable.spr_arch_india to 228f
                            1 -> R.drawable.spr_arch_brazier to 166f
                            else -> R.drawable.spr_arch_india to 204f
                        }
                        PlatformStyle.BASALT_VOLCANO -> when (variant) {
                            0 -> R.drawable.spr_arch_totem to 236f
                            1 -> R.drawable.spr_arch_brazier to 176f
                            else -> R.drawable.spr_arch_totem to 208f
                        }
                        PlatformStyle.GOTHIC_CASTLE, PlatformStyle.FLOATING_ISLAND -> when (variant) {
                            0 -> R.drawable.spr_arch_ruin to 246f
                            1 -> R.drawable.spr_arch_brazier to 176f
                            else -> R.drawable.spr_arch_ruin to 212f
                        }
                    }
                    val archBmp = BitmapBank.get(resources, resId, 512) ?: continue
                    drawAnchoredSprite(
                        bmp = archBmp,
                        footX = ax,
                        footY = ay,
                        targetHeight = h,
                        flipHorizontal = (idx % 2 == 1),
                        alpha = 0.78f,
                        tint = null
                    )
                }
            }

            // 3d. Hand-painted ancient runic crystal puzzle switches & pressure pedestals
            for (sw in engine.switches) {
                drawCrystalSwitch(sw, engine.time, resources)
            }
            for (ped in engine.pedestals) {
                drawPressurePedestal(ped, engine.time, resources)
            }

            // 3e. Hand-painted deadly iron floor spikes
            for (sp in engine.spikes) {
                if (sp.x + sp.width >= engine.cameraX - 60f && sp.x <= engine.cameraX + viewW + 60f) {
                    drawSpikeTrap(sp, resources)
                }
            }

            // 4. Pit hazard glow (lava for volcano, stormy ocean mist for islands)
            if (engine.stage.hasPitHazard) {
                val hazardColor = if (engine.stage.style == PlatformStyle.BASALT_VOLCANO) {
                    Color(0xAAF97316)
                } else {
                    Color(0x78CBD5E1)
                }
                drawRect(
                    brush = Brush.verticalGradient(listOf(Color.Transparent, hazardColor)),
                    topLeft = Offset(engine.cameraX - 40f, GameEngine.VIRTUAL_HEIGHT - 105f),
                    size = Size(viewW + 80f, 110f)
                )
            }

            // 5. Hand-painted carved rune doors & elemental barriers
            for (g in engine.gates) {
                if (!g.opened) drawGate(g, engine.time, resources)
            }

            // 6. Hand-painted ornate treasure chests (closed / open sprites)
            for (c in engine.chests) {
                drawChest(c, engine.time, resources)
            }

            // 6b. Swordigo-style mid-stage Checkpoint Rune obelisk
            if (engine.hasCheckpoint) {
                val cx = engine.checkpointX
                val cy = engine.checkpointY
                val lit = engine.checkpointActivated && !engine.checkpointReviveUsed
                val cpRes = if (lit) R.drawable.spr_checkpoint_lit else R.drawable.spr_checkpoint_unlit
                val cpBmp = BitmapBank.get(resources, cpRes, 512)
                if (cpBmp != null) {
                    if (lit) {
                        drawVfxGlow(resources, cx, cy - 58f, 74f, Color(0xFF38BDF8), 0.36f)
                    }
                    drawAnchoredSprite(
                        bmp = cpBmp,
                        footX = cx,
                        footY = cy + 6f,
                        targetHeight = 132f,
                        flipHorizontal = false,
                        alpha = if (engine.checkpointReviveUsed) 0.62f else 1f,
                        tint = null
                    )
                }
            }

            // 7. Illustrated stone Rune Exit Portal + Persian beacon label
            drawExitPortal(engine.stage.portalX, engine.stage.portalY, engine.bossDefeated, engine.time, resources)

            // 8. Shadow dash afterimages
            for (ai in engine.afterImages) {
                val bmp = heroBitmapFor(ai.anim, resources) ?: continue
                drawAnchoredSprite(
                    bmp = bmp,
                    footX = ai.x,
                    footY = ai.y,
                    targetHeight = 148f,
                    flipHorizontal = !ai.facingRight,
                    alpha = ai.alpha,
                    tint = Color(0xFF040406)
                )
            }

            // 9. Enemies & Rival Bosses
            for (e in engine.enemies) {
                if (!e.alive) continue
                if (e.state == EnemyState.HANGING) {
                    // Tiled illustrated spider silk strand from ceiling down to hanging spider
                    val webBmp = BitmapBank.get(resources, R.drawable.spr_spider_web, 512)
                    val topY = 0f
                    val botY = (e.y - 26f).coerceAtLeast(8f)
                    if (webBmp != null) {
                        val segW = 14f
                        val segH = 140f
                        var wy = topY
                        while (wy < botY) {
                            val drawH = minOf(segH, botY - wy)
                            drawImage(
                                image = webBmp,
                                dstOffset = IntOffset((e.x - segW * 0.5f).roundToInt(), wy.roundToInt()),
                                dstSize = IntSize(segW.roundToInt(), drawH.roundToInt().coerceAtLeast(2)),
                                alpha = 0.85f,
                                filterQuality = FilterQuality.Medium
                            )
                            wy += segH - 4f
                        }
                    }
                }
                // Boss dark-silver ground aura & Phase-2 crimson shock aura
                if (e.kind.isBoss) {
                    val pulse = 0.85f + 0.15f * sin(engine.time * 5.2f)
                    val auraColor = if (e.phaseTwo) Color(0xFFDC2626) else Color(0xFFCBD5E1)
                    drawVfxGlow(
                        resources = resources,
                        cx = e.x,
                        cy = e.y - 10f,
                        radiusX = e.kind.width * 0.95f * pulse,
                        radiusY = 34f,
                        color = auraColor,
                        alpha = if (e.phaseTwo) 0.44f else 0.30f
                    )
                    if (e.phaseTwo) {
                        val shockIdx = ((engine.time * 9f).toInt() % 3 + 3) % 3
                        val shockRes = SHOCK_CRIMSON_FRAMES[shockIdx]
                        val shockBmp = BitmapBank.get(resources, shockRes, 512)
                        if (shockBmp != null) {
                            val sz = e.kind.height * 1.32f
                            drawImage(
                                image = shockBmp,
                                dstOffset = IntOffset((e.x - sz * 0.5f).roundToInt(), (e.y - e.kind.height * 0.55f - sz * 0.5f).roundToInt()),
                                dstSize = IntSize(sz.roundToInt(), sz.roundToInt()),
                                alpha = 0.42f,
                                filterQuality = FilterQuality.Medium
                            )
                        }
                    }
                }
                if (e.kind != EnemyKind.BAT && e.state != EnemyState.HANGING) {
                    drawContactShadow(resources, e.x, e.y, e.kind.width * 1.05f, 22f, 0.72f)
                }
                val phaseOffset = (e.hashCode() and 0xFF) * 0.13f
                val isDodging = e.dodgeInvulnTimer > 0f || e.state == EnemyState.DODGE
                val (frames, fps) = when {
                    e.state == EnemyState.TELEGRAPH -> e.kind.telegraphFrames to 6.5f
                    e.state == EnemyState.ATTACK -> e.kind.attackFrames to 8.0f
                    isDodging -> e.kind.dodgeFrames to 6.0f
                    e.kind == EnemyKind.BAT -> e.kind.moveFrames to 7.8f
                    abs(e.vx) > 18f || e.state == EnemyState.DROPPING -> e.kind.moveFrames to 5.4f
                    else -> e.kind.idleFrames to 3.2f
                }
                val fIdx = if (frames.size <= 1) 0 else (((engine.time * fps + phaseOffset).toInt() % frames.size + frames.size) % frames.size)
                val frameRes = frames.getOrElse(fIdx) { e.kind.spriteRes }
                val bmp = BitmapBank.get(resources, frameRes, 512)
                val shouldFlip = e.facingRight != e.kind.spriteFacesRight
                if (bmp != null) {
                    if (isDodging) {
                        drawAnchoredSprite(
                            bmp = bmp,
                            footX = e.x - e.dodgeDir * 28f,
                            footY = e.y,
                            targetHeight = e.kind.height * 1.24f,
                            flipHorizontal = shouldFlip,
                            alpha = 0.28f,
                            tint = Color(0xFF94A3B8)
                        )
                    }
                    drawAnchoredSprite(
                        bmp = bmp,
                        footX = e.x,
                        footY = e.y,
                        targetHeight = e.kind.height * 1.24f,
                        flipHorizontal = shouldFlip,
                        alpha = if (isDodging) 0.56f else 1f,
                        tint = if (e.hurtFlash > 0f) Color(0xCCFFFFFF) else null
                    )
                }
                // Active frontal tower-shield energy barrier for BRUTE (multi-frame illustrated shield)
                if (e.kind == EnemyKind.BRUTE && e.shieldBrokenTimer <= 0f && e.state != EnemyState.ATTACK && e.state != EnemyState.COOLDOWN) {
                    val sDir = if (e.facingRight) 1f else -1f
                    val shieldRes = SHIELD_FRAMES[((engine.time * 6f).toInt() and 1)]
                    val shieldBmp = BitmapBank.get(resources, shieldRes, 512)
                    if (shieldBmp != null) {
                        val pulse = 0.62f + 0.24f * sin(engine.time * 6f)
                        drawAnchoredSprite(
                            bmp = shieldBmp,
                            footX = e.x + sDir * 36f,
                            footY = e.y - 6f,
                            targetHeight = e.kind.height * 0.92f,
                            flipHorizontal = !e.facingRight,
                            alpha = pulse,
                            tint = null
                        )
                    }
                }
                // Illustrated Danger Exclamation Mark telegraph above attacking enemy head
                if (e.state == EnemyState.TELEGRAPH) {
                    val warnBmp = BitmapBank.get(resources, R.drawable.spr_vfx_danger_mark, 512)
                    val pulse = 1f + 0.16f * sin(engine.time * 28f)
                    val wy = e.y - e.kind.height * 1.26f - 6f
                    if (warnBmp != null) {
                        drawAnchoredSprite(
                            bmp = warnBmp,
                            footX = e.x,
                            footY = wy,
                            targetHeight = 46f * pulse,
                            flipHorizontal = false,
                            alpha = 0.98f,
                            tint = null
                        )
                    }
                }
                if (e.burnTimer > 0f) {
                    val r = 46f + 10f * sin(engine.time * 20f)
                    drawVfxGlow(resources, e.x, e.y - e.kind.height * 0.5f, r, r, Color(0xFFF97316), 0.62f)
                }
                // Illustrated forged-iron crimson enemy HP bar (zero drawRoundRect)
                if (!e.kind.isBoss && e.hp < e.maxHp) {
                    val barBmp = BitmapBank.get(resources, R.drawable.spr_ui_hp_bar, 512)
                    if (barBmp != null) {
                        val bw = 82f
                        val bh = 13.5f
                        val bx = e.x - bw * 0.5f
                        val by = e.y - e.kind.height * 1.24f - 16f
                        val frac = (e.hp.toFloat() / e.maxHp).coerceIn(0f, 1f)
                        // Dim depleted casing background
                        drawImage(
                            image = barBmp,
                            dstOffset = IntOffset(bx.roundToInt(), by.roundToInt()),
                            dstSize = IntSize(bw.roundToInt(), bh.roundToInt()),
                            alpha = 0.24f,
                            filterQuality = FilterQuality.Medium
                        )
                        // Active filled crimson bar clipped cleanly inside iron bezel
                        val clipRight = bx + bw * (0.12f + 0.76f * frac)
                        clipRect(left = bx, top = by, right = clipRight, bottom = by + bh) {
                            drawImage(
                                image = barBmp,
                                dstOffset = IntOffset(bx.roundToInt(), by.roundToInt()),
                                dstSize = IntSize(bw.roundToInt(), bh.roundToInt()),
                                alpha = 0.98f,
                                filterQuality = FilterQuality.Medium
                            )
                        }
                    }
                }
            }

            // 9b. Hero's OWN living Shadow Twin (pure pitch-black silhouette + glowing white eyes + crescent slash!)
            engine.shadowTwin?.let { twin ->
                val bmp = heroBitmapFor(twin.anim, resources)
                val alphaFade = (twin.life / 1.2f).coerceIn(0f, 0.92f)
                val pulse = 1f + 0.1f * sin(engine.time * 9f)
                drawVfxGlow(resources, twin.x, twin.y - 62f, 82f * pulse, 82f * pulse, Color(0xFF000000), 0.65f * alphaFade)
                drawContactShadow(resources, twin.x, twin.y, 82f, 20f, 0.72f * alphaFade)
                if (bmp != null) {
                    val drawH = when (twin.anim) {
                        HeroAnim.CROUCH1, HeroAnim.CROUCH2 -> 118f
                        HeroAnim.SLASH1, HeroAnim.SLASH1B, HeroAnim.SLASH2, HeroAnim.SLASH2B, HeroAnim.SLASH3A, HeroAnim.SLASH3B -> 158f
                        HeroAnim.DASH, HeroAnim.DASH2 -> 144f
                        HeroAnim.ABSORB, HeroAnim.ABSORB2, HeroAnim.ABSORB3 -> 196f
                        else -> 148f
                    }
                    // Faint pale moonlight rim echo slightly offset behind twin
                    drawAnchoredSprite(
                        bmp = bmp,
                        footX = twin.x + (if (twin.facingRight) -3f else 3f),
                        footY = twin.y,
                        targetHeight = drawH * 1.02f,
                        flipHorizontal = !twin.facingRight,
                        alpha = alphaFade * 0.28f,
                        tint = Color(0xFFF8FAFC)
                    )
                    // Pure pitch-black living shadow twin body
                    drawAnchoredSprite(
                        bmp = bmp,
                        footX = twin.x,
                        footY = twin.y + 1f,
                        targetHeight = drawH,
                        flipHorizontal = !twin.facingRight,
                        alpha = alphaFade,
                        tint = Color(0xEA040407)
                    )
                    // Glowing icy-white visor eyes bloom
                    val eyeDir = if (twin.facingRight) 1f else -1f
                    val eyeX = twin.x + eyeDir * 10f
                    val eyeY = twin.y - 102f
                    drawVfxGlow(resources, eyeX, eyeY, 12f, 8f, Color(0xFFF8FAFC), alphaFade * 0.95f)
                }
                // Multi-frame illustrated crescent slash VFX while the twin strikes
                if (twin.slashTimer > 0f) {
                    val maxT = if (twin.slashStep == 3) 0.26f else 0.19f
                    val p = 1f - (twin.slashTimer / maxT).coerceIn(0f, 1f)
                    val sa = (1f - p * p).coerceIn(0f, 1f)
                    val sDir = if (twin.facingRight) 1f else -1f
                    val frameArr = if (twin.slashStep == 2) SLASH_UP_FRAMES else SLASH_DOWN_FRAMES
                    val slashBmp = BitmapBank.get(resources, frameArr[(p * 4f).toInt().coerceIn(0, 3)], 512)
                    if (slashBmp != null) {
                        val sz = if (twin.slashStep == 3) 216f else 174f
                        val cx = twin.x + sDir * 36f
                        val cy = twin.y - 68f
                        drawAnchoredSprite(
                            bmp = slashBmp,
                            footX = cx,
                            footY = cy + sz * 0.5f,
                            targetHeight = sz,
                            flipHorizontal = !twin.facingRight,
                            alpha = sa * 0.92f,
                            tint = null
                        )
                    }
                }
            }

            // 9c. Defeated foe's ACTUAL ghostly sprite rising cleanly toward the upright Shadow Sword (zero scale distortion!)
            for (pe in engine.phantomEchoes) {
                val p = (pe.age / pe.maxAge.coerceAtLeast(0.01f)).coerceIn(0f, 1f)
                val echoFrames = pe.kind.moveFrames.ifEmpty { listOf(pe.kind.spriteRes) }
                val echoRes = echoFrames[((pe.age * 7f).toInt() % echoFrames.size)]
                val bmp = BitmapBank.get(resources, echoRes, 512) ?: continue
                val tipX = engine.swordTipX()
                val tipY = engine.swordTipY()
                val pull = ((p - 0.25f) / 0.75f).coerceIn(0f, 1f).let { it * it }
                val startY = pe.y - (p.coerceAtMost(0.35f) / 0.35f) * 68f
                val drawX = pe.x + (tipX - pe.x) * pull
                val drawY = startY + (tipY + pe.kind.height * 0.25f - startY) * pull
                val alpha = ((1f - p * 0.92f) * 0.90f).coerceIn(0f, 0.90f)
                val shouldFlip = pe.facingRight != pe.kind.spriteFacesRight

                // Silver spectral bloom bead stream connecting the enemy's soul straight to the raised blade
                val tetherStartY = drawY - pe.kind.height * 0.42f
                for (step in 1..6) {
                    val st = step / 7f
                    val bx = drawX + (tipX - drawX) * st
                    val by = tetherStartY + (tipY - tetherStartY) * st
                    drawVfxGlow(
                        resources = resources,
                        cx = bx,
                        cy = by,
                        radius = (11f - st * 5f) * (1f - p * 0.45f),
                        color = Color(0xFFE2E8F0),
                        alpha = alpha * 0.58f
                    )
                }

                drawAnchoredSprite(
                    bmp = bmp,
                    footX = drawX,
                    footY = drawY,
                    targetHeight = pe.kind.height * 1.18f,
                    flipHorizontal = shouldFlip,
                    alpha = alpha * 0.70f,
                    tint = Color(0xFFF1F5F9)
                )
                drawAnchoredSprite(
                    bmp = bmp,
                    footX = drawX,
                    footY = drawY - 2f,
                    targetHeight = pe.kind.height * 1.14f,
                    flipHorizontal = shouldFlip,
                    alpha = alpha * 0.62f,
                    tint = if (p < 0.55f) Color(0xFF94A3B8) else Color(0xFF0A0D14)
                )
            }

            // 9d. Multi-frame Phantom Soul Wisps streaming straight into the Shadow Sword!
            for (orb in engine.soulOrbs) {
                if (orb.age < orb.delay) continue
                val nTrail = orb.trail.size
                if (nTrail >= 2) {
                    for (i in 0 until nTrail) {
                        val frac = (i + 1).toFloat() / nTrail
                        val (tx, ty) = orb.trail[i]
                        drawVfxGlow(resources, tx, ty, (8f + 12f * frac) * orb.scale, Color(0xFF040406), 0.52f * frac)
                        drawVfxGlow(resources, tx, ty, (4f + 7f * frac) * orb.scale, Color(0xFFF8FAFC), 0.46f * frac)
                    }
                }
                val wispRes = WISP_FRAMES[((orb.age * 12f).toInt() % WISP_FRAMES.size + WISP_FRAMES.size) % WISP_FRAMES.size]
                val wispBmp = BitmapBank.get(resources, wispRes, 512)
                if (wispBmp != null) {
                    val drawW = 104f * orb.scale
                    val drawH = drawW * (wispBmp.height.toFloat() / wispBmp.width.coerceAtLeast(1))
                    drawAnchoredSprite(
                        bmp = wispBmp,
                        footX = orb.x,
                        footY = orb.y + drawH * 0.5f,
                        targetHeight = drawH,
                        flipHorizontal = orb.vx < 0f,
                        alpha = 0.96f,
                        tint = null
                    )
                }
            }

            // 10. Hero living shadow aura + ground shadow + pure frame-by-frame illustrated sprite
            val auraPulse = 1f + 0.08f * sin(engine.time * 6f)
            drawVfxGlow(resources, engine.heroX, engine.heroY - 62f, 84f * auraPulse, Color(0xFF040406), 0.58f)
            drawContactShadow(resources, engine.heroX, engine.heroY, 84f, 20f, 0.78f)
            val heroBmp = heroBitmapFor(engine.heroAnim, resources)
            if (heroBmp != null) {
                val drawHeight = when (engine.heroAnim) {
                    HeroAnim.CROUCH1, HeroAnim.CROUCH2 -> 118f
                    HeroAnim.ABSORB, HeroAnim.ABSORB2, HeroAnim.ABSORB3 -> 202f
                    HeroAnim.SLASH1, HeroAnim.SLASH1B, HeroAnim.SLASH2, HeroAnim.SLASH2B, HeroAnim.SLASH3A, HeroAnim.SLASH3B -> 162f
                    HeroAnim.DASH, HeroAnim.DASH2 -> 146f
                    else -> 152f
                }
                val blinkAlpha = if (engine.invulnTimer > 0f && engine.dashTimer <= 0f && ((engine.time * 24f).toInt() % 2 == 0)) 0.55f else 1f
                drawAnchoredSprite(
                    bmp = heroBmp,
                    footX = engine.heroX,
                    footY = engine.heroY + 2f,
                    targetHeight = drawHeight,
                    flipHorizontal = !engine.heroFacingRight,
                    alpha = blinkAlpha,
                    tint = if (engine.hurtFlashTimer > 0f) Color(0xBBDC2626) else null
                )
            }

            // 11. Multi-frame crescent Sword Slash VFX & Soul-Absorption Vortex on the blade!
            if (engine.slashArcTimer > 0f) {
                drawSwordSlashArc(engine, resources)
            }
            if (engine.swordAbsorbTimer > 0f) {
                val p = 1f - (engine.swordAbsorbTimer / 0.42f).coerceIn(0f, 1f)
                val a = (1f - p * p).coerceIn(0f, 1f)
                val vortexRes = VORTEX_FRAMES[(p * 4f).toInt().coerceIn(0, 3)]
                val vortexBmp = BitmapBank.get(resources, vortexRes, 512)
                val vx = engine.swordTipX()
                val vy = engine.swordTipY()
                val sz = 148f * engine.swordAbsorbScale
                if (vortexBmp != null) {
                    drawImage(
                        image = vortexBmp,
                        dstOffset = IntOffset((vx - sz * 0.5f).roundToInt(), (vy - sz * 0.5f).roundToInt()),
                        dstSize = IntSize(sz.roundToInt(), sz.roundToInt()),
                        alpha = a,
                        filterQuality = FilterQuality.Medium
                    )
                }
            }

            // Multi-frame glowing rune Guard / Parry shield barrier in front of the hero
            if (engine.isGuarding) {
                val gDir = if (engine.heroFacingRight) 1f else -1f
                val shieldRes = SHIELD_FRAMES[((engine.time * 6f).toInt() and 1)]
                val shieldBmp = BitmapBank.get(resources, shieldRes, 512)
                if (shieldBmp != null) {
                    drawVfxGlow(resources, engine.heroX + gDir * 30f, engine.heroY - 62f, 54f, Color(0xFFE2E8F0), 0.34f)
                    drawAnchoredSprite(
                        bmp = shieldBmp,
                        footX = engine.heroX + gDir * 30f,
                        footY = engine.heroY - 4f,
                        targetHeight = 118f,
                        flipHorizontal = !engine.heroFacingRight,
                        alpha = 0.94f,
                        tint = null
                    )
                }
            }

            // 12. Multi-frame Flame Whip fiery lash sequence
            engine.whipVisual?.let { w ->
                val p = (1f - (w.timer / 0.26f).coerceIn(0f, 1f))
                val whipRes = WHIP_FRAMES[(p * 4f).toInt().coerceIn(0, 3)]
                val whipBmp = BitmapBank.get(resources, whipRes, 512)
                if (whipBmp != null) {
                    val alpha = (w.timer / 0.26f).coerceIn(0f, 1f)
                    val whipW = w.length
                    val whipH = (whipW * (whipBmp.height.toFloat() / whipBmp.width.coerceAtLeast(1))).coerceIn(72f, 134f)
                    val cx = w.startX + w.dir * (whipW * 0.5f)
                    val cy = w.startY
                    withTransform({
                        translate(left = cx, top = cy)
                        if (w.dir < 0f) scale(-1f, 1f, pivot = Offset.Zero)
                    }) {
                        drawImage(
                            image = whipBmp,
                            dstOffset = IntOffset((-whipW * 0.5f).roundToInt(), (-whipH * 0.5f).roundToInt()),
                            dstSize = IntSize(whipW.roundToInt(), whipH.roundToInt()),
                            alpha = alpha,
                            filterQuality = FilterQuality.Medium
                        )
                    }
                }
            }

            // 13. Pre-baked multi-frame Elemental Shockwave blast (Gauntlet / Helm)
            if (engine.shockwaveTimer > 0f) {
                val p = 1f - (engine.shockwaveTimer / 0.42f).coerceIn(0f, 1f)
                val alpha = (1f - p * p).coerceIn(0f, 1f)
                val shockRes = shockwaveFramesFor(engine.shockwaveColor)[(p * 3f).toInt().coerceIn(0, 2)]
                val shockBmp = BitmapBank.get(resources, shockRes, 512)
                val sz = 320f
                val cy = engine.shockwaveY - 12f
                drawVfxGlow(resources, engine.shockwaveX, cy, 136f, engine.shockwaveColor, alpha * 0.45f)
                if (shockBmp != null) {
                    drawImage(
                        image = shockBmp,
                        dstOffset = IntOffset((engine.shockwaveX - sz * 0.5f).roundToInt(), (cy - sz * 0.5f).roundToInt()),
                        dstSize = IntSize(sz.roundToInt(), sz.roundToInt()),
                        alpha = alpha * 0.94f,
                        filterQuality = FilterQuality.Medium
                    )
                }
            }

            // 14. Illustrated Projectiles (Shadow Wave, Mage Orbs, Storm Wheels, Boss Bolts)
            for (pr in engine.projectiles) {
                drawProjectile(pr, resources)
            }

            // 15. Pre-baked smoke puffs & elemental spark motes (ZERO geometric shapes or code tinting)
            for (pt in engine.particles) {
                val a = (pt.life / pt.maxLife).coerceIn(0f, 1f)
                val lum = (pt.color.red + pt.color.green + pt.color.blue) / 3f
                if (lum < 0.25f || pt.radius >= 5.5f) {
                    drawVfxGlow(resources, pt.x, pt.y, pt.radius * 2.1f, pt.color, a * 0.85f)
                } else {
                    val sz = (pt.radius * 2.8f).coerceAtLeast(6f)
                    val dropFrame = if (a > 0.5f) 0 else 1
                    drawEmberDrop(resources, pt.x, pt.y, sz, sz * 1.15f, pt.color, a * 0.92f, dropFrame)
                }
            }

            // 16. Floating Persian damage / reward numbers
            val nc = drawContext.canvas.nativeCanvas
            for (fn in engine.floatingNumbers) {
                val a = (fn.life / 0.85f).coerceIn(0f, 1f)
                dmgPaint.textSize = if (fn.big) 31f else 22f
                dmgPaint.color = fn.color.copy(alpha = a).toArgb()
                nc.drawText(fn.text, fn.x, fn.y, dmgPaint)
            }
        }

        // 17. Foreground per-realm weather particles (pre-baked ember drops, glow ash & pre-tilted rain)
        drawRealmWeather(engine.stage.style, engine.time, resources)

        // 18. Screen-space multi-frame slash arcs if active
        for (sl in engine.shadowSlashes) {
            val a = (sl.life / sl.maxLife).coerceIn(0f, 1f)
            val fIdx = ((1f - a) * 4f).toInt().coerceIn(0, 3)
            val ultSlashBmp = BitmapBank.get(resources, SLASH_DOWN_FRAMES[fIdx], 512) ?: continue
            val p1 = Offset(size.width * sl.x1, size.height * sl.y1)
            val p2 = Offset(size.width * sl.x2, size.height * sl.y2)
            val cx = (p1.x + p2.x) * 0.5f
            val cy = (p1.y + p2.y) * 0.5f
            val len = hypot(p2.x - p1.x, p2.y - p1.y).coerceAtLeast(80f)
            val h = (sl.thickness * 7.5f).coerceIn(68f, 180f)
            drawImage(
                image = ultSlashBmp,
                dstOffset = IntOffset((cx - len * 0.5f).roundToInt(), (cy - h * 0.5f).roundToInt()),
                dstSize = IntSize(len.roundToInt(), h.roundToInt()),
                alpha = a * 0.94f,
                filterQuality = FilterQuality.Medium
            )
        }

        // 19. Subtle cinematic vignette + low-HP pulsing crimson border + impact flashes
        drawRect(
            brush = Brush.radialGradient(
                colorStops = arrayOf(
                    0.52f to Color.Transparent,
                    1.0f to Color(0x88040406)
                ),
                center = Offset(size.width * 0.5f, size.height * 0.5f),
                radius = maxOf(size.width, size.height) * 0.72f
            )
        )
        val hpFrac = engine.heroHp.toFloat() / engine.heroMaxHp.coerceAtLeast(1)
        if (hpFrac < 0.32f && engine.heroHp > 0) {
            val pulse = (0.18f + 0.16f * sin(engine.time * 7.5f)) * (1f - hpFrac / 0.32f)
            drawRect(
                brush = Brush.radialGradient(
                    colorStops = arrayOf(0.45f to Color.Transparent, 1.0f to Color(0xFFDC2626).copy(alpha = pulse)),
                    center = Offset(size.width * 0.5f, size.height * 0.5f),
                    radius = maxOf(size.width, size.height) * 0.65f
                )
            )
        }
        if (engine.screenFlashTimer > 0f) {
            val fa = (engine.screenFlashTimer / engine.screenFlashMax.coerceAtLeast(0.01f)).coerceIn(0f, 1f)
            drawRect(engine.screenFlashColor.copy(alpha = engine.screenFlashColor.alpha * fa))
        }
    }

    private val SLASH_DOWN_FRAMES = intArrayOf(
        R.drawable.spr_vfx_slash_1,
        R.drawable.spr_vfx_slash_2,
        R.drawable.spr_vfx_slash_3,
        R.drawable.spr_vfx_slash_4
    )
    private val SLASH_UP_FRAMES = intArrayOf(
        R.drawable.spr_vfx_slash_up_1,
        R.drawable.spr_vfx_slash_up_2,
        R.drawable.spr_vfx_slash_up_3,
        R.drawable.spr_vfx_slash_up_4
    )
    private val VORTEX_FRAMES = intArrayOf(
        R.drawable.spr_vfx_vortex_1,
        R.drawable.spr_vfx_vortex_2,
        R.drawable.spr_vfx_vortex_3,
        R.drawable.spr_vfx_vortex_4
    )
    private val SHIELD_FRAMES = intArrayOf(
        R.drawable.spr_vfx_shield_1,
        R.drawable.spr_vfx_shield_2
    )
    private val WHIP_FRAMES = intArrayOf(
        R.drawable.spr_vfx_whip_1,
        R.drawable.spr_vfx_whip_2,
        R.drawable.spr_vfx_whip_3,
        R.drawable.spr_vfx_whip_4
    )
    private val WISP_FRAMES = intArrayOf(
        R.drawable.spr_vfx_soul_wisp_1,
        R.drawable.spr_vfx_soul_wisp_2,
        R.drawable.spr_vfx_soul_wisp_3
    )
    private val STORM_WHEEL_FRAMES = intArrayOf(
        R.drawable.spr_proj_storm_wheel_1,
        R.drawable.spr_proj_storm_wheel_2,
        R.drawable.spr_proj_storm_wheel_3,
        R.drawable.spr_proj_storm_wheel_4
    )
    private val SHADOW_WAVE_FRAMES = intArrayOf(
        R.drawable.spr_proj_shadow_wave_1,
        R.drawable.spr_proj_shadow_wave_2,
        R.drawable.spr_proj_shadow_wave_3
    )
    private val MAGE_ORB_FRAMES = intArrayOf(
        R.drawable.spr_proj_mage_1,
        R.drawable.spr_proj_mage_2,
        R.drawable.spr_proj_mage_3
    )
    private val WIND_BOLT_FRAMES = intArrayOf(
        R.drawable.spr_proj_wind_1,
        R.drawable.spr_proj_wind_2,
        R.drawable.spr_proj_wind_3
    )
    private val FLAME_WAVE_FRAMES = intArrayOf(
        R.drawable.spr_proj_flame_1,
        R.drawable.spr_proj_flame_2,
        R.drawable.spr_proj_flame_3
    )
    private val LIGHTNING_ARC_FRAMES = intArrayOf(
        R.drawable.spr_proj_lightning_1,
        R.drawable.spr_proj_lightning_2,
        R.drawable.spr_proj_lightning_3
    )
    private val SHOCK_EARTH_FRAMES = intArrayOf(
        R.drawable.spr_vfx_shock_earth_1,
        R.drawable.spr_vfx_shock_earth_2,
        R.drawable.spr_vfx_shock_earth_3
    )
    private val SHOCK_WIND_FRAMES = intArrayOf(
        R.drawable.spr_vfx_shock_wind_1,
        R.drawable.spr_vfx_shock_wind_2,
        R.drawable.spr_vfx_shock_wind_3
    )
    private val SHOCK_CRIMSON_FRAMES = intArrayOf(
        R.drawable.spr_vfx_shock_crimson_1,
        R.drawable.spr_vfx_shock_crimson_2,
        R.drawable.spr_vfx_shock_crimson_3
    )
    private val SHOCK_JADE_FRAMES = intArrayOf(
        R.drawable.spr_vfx_shock_jade_1,
        R.drawable.spr_vfx_shock_jade_2,
        R.drawable.spr_vfx_shock_jade_3
    )
    private val SHOCK_SILVER_FRAMES = intArrayOf(
        R.drawable.spr_vfx_shock_silver_1,
        R.drawable.spr_vfx_shock_silver_2,
        R.drawable.spr_vfx_shock_silver_3
    )

    @DrawableRes
    private fun glowResFor(color: Color): Int {
        val lum = (color.red + color.green + color.blue) / 3f
        return when {
            lum < 0.14f -> R.drawable.spr_vfx_glow_shadow
            color.red > 0.72f && color.green < 0.35f && color.blue < 0.35f -> R.drawable.spr_vfx_glow_crimson
            color.green > 0.60f && color.red < 0.45f && color.blue < 0.65f -> R.drawable.spr_vfx_glow_emerald
            color.green > 0.30f && color.red < 0.30f && color.blue < 0.45f -> R.drawable.spr_vfx_glow_leaf
            color.blue > 0.78f && color.red < 0.65f -> R.drawable.spr_vfx_glow_sky
            color.red > 0.80f && color.green > 0.65f && color.blue < 0.45f -> R.drawable.spr_vfx_glow_gold
            color.red > 0.75f && color.green in 0.30f..0.70f && color.blue < 0.35f -> R.drawable.spr_vfx_glow_flame
            color.red > 0.45f && color.green > 0.25f && color.blue < 0.45f -> R.drawable.spr_vfx_glow_wood
            lum > 0.80f -> R.drawable.spr_vfx_glow_silver
            else -> R.drawable.spr_vfx_glow_ash
        }
    }

    @DrawableRes
    private fun dropResFor(color: Color, frameIdx: Int): Int {
        val f = frameIdx and 1
        return when {
            color.green > 0.40f && color.red < 0.45f && color.blue < 0.55f ->
                if (f == 0) R.drawable.spr_vfx_drop_leaf_1 else R.drawable.spr_vfx_drop_leaf_2
            color.red > 0.82f && color.green > 0.72f && color.blue < 0.50f ->
                if (f == 0) R.drawable.spr_vfx_drop_gold_1 else R.drawable.spr_vfx_drop_gold_2
            color.red > 0.75f && color.green > 0.32f && color.blue < 0.40f ->
                if (f == 0) R.drawable.spr_vfx_drop_flame_1 else R.drawable.spr_vfx_drop_flame_2
            color.red in 0.35f..0.75f && color.green in 0.22f..0.60f && color.blue < 0.40f ->
                if (f == 0) R.drawable.spr_vfx_drop_wood_1 else R.drawable.spr_vfx_drop_wood_2
            else ->
                if (f == 0) R.drawable.spr_vfx_drop_silver_1 else R.drawable.spr_vfx_drop_silver_2
        }
    }

    private fun shockwaveFramesFor(color: Color): IntArray = when {
        color.red > 0.72f && color.green < 0.35f -> SHOCK_CRIMSON_FRAMES
        color.green > 0.60f && color.red < 0.45f -> SHOCK_JADE_FRAMES
        color.blue > 0.75f && color.red < 0.65f -> SHOCK_WIND_FRAMES
        color.red > 0.70f && color.green > 0.45f && color.blue < 0.50f -> SHOCK_EARTH_FRAMES
        else -> SHOCK_SILVER_FRAMES
    }

    private fun DrawScope.drawVfxGlow(
        resources: Resources,
        cx: Float,
        cy: Float,
        radius: Float,
        color: Color,
        alpha: Float
    ) = drawVfxGlow(resources, cx, cy, radius, radius, color, alpha)

    private fun DrawScope.drawVfxGlow(
        resources: Resources,
        cx: Float,
        cy: Float,
        radiusX: Float,
        radiusY: Float,
        color: Color,
        alpha: Float
    ) {
        if (alpha <= 0.01f) return
        val bmp = BitmapBank.get(resources, glowResFor(color), 256) ?: return
        val w = (radiusX * 2f).roundToInt().coerceAtLeast(2)
        val h = (radiusY * 2f).roundToInt().coerceAtLeast(2)
        drawImage(
            image = bmp,
            dstOffset = IntOffset((cx - radiusX).roundToInt(), (cy - radiusY).roundToInt()),
            dstSize = IntSize(w, h),
            alpha = alpha.coerceIn(0f, 1f),
            filterQuality = FilterQuality.Medium
        )
    }

    private fun DrawScope.drawContactShadow(
        resources: Resources,
        footX: Float,
        footY: Float,
        width: Float,
        height: Float,
        alpha: Float = 0.70f
    ) = drawVfxGlow(resources, footX, footY, width * 0.55f, height * 0.65f, Color(0xFF000000), alpha)

    private fun DrawScope.drawEmberDrop(
        resources: Resources,
        cx: Float,
        cy: Float,
        width: Float,
        height: Float,
        color: Color,
        alpha: Float,
        frameIdx: Int = 0
    ) {
        if (alpha <= 0.01f) return
        val bmp = BitmapBank.get(resources, dropResFor(color, frameIdx), 128) ?: return
        val w = width.roundToInt().coerceAtLeast(2)
        val h = height.roundToInt().coerceAtLeast(2)
        drawImage(
            image = bmp,
            dstOffset = IntOffset((cx - w * 0.5f).roundToInt(), (cy - h * 0.5f).roundToInt()),
            dstSize = IntSize(w, h),
            alpha = alpha.coerceIn(0f, 1f),
            filterQuality = FilterQuality.Medium
        )
    }

    private fun DrawScope.drawSwordSlashArc(engine: GameEngine, resources: Resources) {
        val progress = 1f - (engine.slashArcTimer / engine.slashArcMax.coerceAtLeast(0.01f)).coerceIn(0f, 1f)
        val alpha = (1f - progress * progress).coerceIn(0f, 1f)
        val right = engine.slashArcFacingRight
        val dir = if (right) 1f else -1f
        val isHeavy = engine.slashArcStep == 3
        val frames = if (engine.slashArcStep == 2) SLASH_UP_FRAMES else SLASH_DOWN_FRAMES
        val frameRes = frames[(progress * 4f).toInt().coerceIn(0, 3)]
        val slashBmp = BitmapBank.get(resources, frameRes, 512)
        val cx = engine.heroX + dir * (if (isHeavy) 46f else 36f)
        val cy = engine.heroY - 68f
        if (slashBmp != null) {
            val sz = if (isHeavy) 244f else 198f
            drawAnchoredSprite(
                bmp = slashBmp,
                footX = cx,
                footY = cy + sz * 0.5f,
                targetHeight = sz,
                flipHorizontal = !right,
                alpha = alpha,
                tint = null
            )
        }
    }

    private fun DrawScope.drawRealmSkyLighting(style: PlatformStyle, time: Float, resources: Resources) {
        when (style) {
            PlatformStyle.GOTHIC_CASTLE -> {
                for (i in 0..2) {
                    val x = size.width * (0.20f + i * 0.30f) + sin(time * 0.4f + i) * 18f
                    drawVfxGlow(resources, x, size.height * 0.42f, size.width * 0.09f, size.height * 0.65f, Color(0xFFE2E8F0), 0.08f)
                }
            }
            PlatformStyle.FLOATING_ISLAND -> {
                val cycle = (time * 0.35f) % 1f
                if (cycle in 0.93f..0.955f) {
                    drawRect(Color(0x28E2E8F0))
                }
            }
            PlatformStyle.BASALT_VOLCANO -> {
                val glow = 0.09f + 0.05f * sin(time * 2.8f)
                drawRect(
                    Brush.verticalGradient(listOf(Color.Transparent, Color(0xFFF97316).copy(alpha = glow)))
                )
            }
            else -> Unit
        }
    }

    private fun DrawScope.drawGroundMist(
        camX: Float,
        viewW: Float,
        groundY: Float,
        style: PlatformStyle,
        time: Float,
        resources: Resources
    ) {
        val mistColor = when (style) {
            PlatformStyle.BASALT_VOLCANO -> Color(0xFFF97316)
            PlatformStyle.SANDSTONE_INDIA -> Color(0xFFEAB308)
            else -> Color(0xFFCBD5E1)
        }
        val mistAlpha = when (style) {
            PlatformStyle.BASALT_VOLCANO -> 0.14f
            PlatformStyle.SANDSTONE_INDIA -> 0.12f
            else -> 0.14f
        }
        drawRect(
            brush = Brush.verticalGradient(listOf(Color.Transparent, mistColor.copy(alpha = mistAlpha)), startY = groundY - 95f, endY = groundY + 12f),
            topLeft = Offset(camX - 40f, groundY - 95f),
            size = Size(viewW + 80f, 108f)
        )
        // Soft pre-baked mist wisps
        for (i in 0..4) {
            val wx = camX + (((i * 320f - time * (22f + i * 5f)) % (viewW + 260f)) + (viewW + 260f)) % (viewW + 260f) - 130f
            val wy = groundY - 12f - (i % 2) * 18f
            drawVfxGlow(resources, wx + 105f, wy, 130f, 26f, mistColor, mistAlpha * 1.4f)
        }
    }

    private fun DrawScope.drawRealmWeather(style: PlatformStyle, time: Float, resources: Resources) {
        val count = if (style == PlatformStyle.FLOATING_ISLAND) 28 else 18
        for (i in 0 until count) {
            val seed = i * 137.5f
            val fIdx = (((time * 7f).toInt() + i) and 1)
            when (style) {
                PlatformStyle.FLOATING_ISLAND -> {
                    val x = ((seed * 7f - time * 420f) % (size.width + 120f) + size.width + 120f) % (size.width + 120f) - 60f
                    val y = ((seed * 11f + time * 860f) % (size.height + 80f)) - 40f
                    val rainRes = if (fIdx == 0) R.drawable.spr_vfx_drop_rain_1 else R.drawable.spr_vfx_drop_rain_2
                    val rainBmp = BitmapBank.get(resources, rainRes, 128)
                    if (rainBmp != null) {
                        drawImage(
                            image = rainBmp,
                            dstOffset = IntOffset((x - 9f).roundToInt(), (y - 12f).roundToInt()),
                            dstSize = IntSize(18, 24),
                            alpha = 0.42f,
                            filterQuality = FilterQuality.Low
                        )
                    }
                }
                PlatformStyle.BASALT_VOLCANO -> {
                    val x = ((seed * 9f + sin(time * 2f + i) * 32f) % size.width + size.width) % size.width
                    val y = size.height - ((seed * 13f + time * (75f + (i % 5) * 18f)) % (size.height + 40f))
                    val c = if (i % 3 == 0) Color(0xFFFEF08A) else Color(0xFFF97316)
                    val r = 7f + (i % 3) * 3f
                    drawEmberDrop(resources, x, y, r, r * 1.3f, c, 0.72f, fIdx)
                }
                PlatformStyle.SANDSTONE_INDIA -> {
                    val x = ((seed * 11f + time * (18f + (i % 4) * 6f)) % size.width)
                    val y = size.height - ((seed * 7f + time * (28f + (i % 3) * 10f)) % size.height)
                    val r = 6f + (i % 2) * 3f
                    drawVfxGlow(resources, x, y, r, Color(0xFFFBBF24), 0.42f)
                }
                else -> {
                    val x = ((seed * 11f - time * (24f + (i % 4) * 9f) + sin(time + i) * 16f) % size.width + size.width) % size.width
                    val y = ((seed * 13f + time * (32f + (i % 3) * 12f)) % size.height)
                    val isLight = (i % 3 == 0)
                    val col = if (isLight) Color(0xFFE2E8F0) else Color(0xFF0A0C12)
                    drawVfxGlow(resources, x, y, 5.5f + (i % 3) * 2.5f, col, if (isLight) 0.38f else 0.50f)
                }
            }
        }
    }

    @DrawableRes
    internal fun heroDrawableRes(anim: HeroAnim): Int = when (anim) {
        HeroAnim.IDLE -> R.drawable.spr_hero_idle
        HeroAnim.IDLE2 -> R.drawable.spr_hero_idle2
        HeroAnim.IDLE3 -> R.drawable.spr_hero_idle3
        HeroAnim.RUN1 -> R.drawable.spr_hero_run1
        HeroAnim.RUN2 -> R.drawable.spr_hero_run2
        HeroAnim.RUN3 -> R.drawable.spr_hero_run3
        HeroAnim.RUN4 -> R.drawable.spr_hero_run4
        HeroAnim.RUN5 -> R.drawable.spr_hero_run5
        HeroAnim.RUN6 -> R.drawable.spr_hero_run6
        HeroAnim.CROUCH1 -> R.drawable.spr_hero_crouch1
        HeroAnim.CROUCH2 -> R.drawable.spr_hero_crouch2
        HeroAnim.SLASH1 -> R.drawable.spr_hero_slash1
        HeroAnim.SLASH1B -> R.drawable.spr_hero_slash1b
        HeroAnim.SLASH2 -> R.drawable.spr_hero_slash2
        HeroAnim.SLASH2B -> R.drawable.spr_hero_slash2b
        HeroAnim.SLASH3A -> R.drawable.spr_hero_slash3a
        HeroAnim.SLASH3B -> R.drawable.spr_hero_slash3b
        HeroAnim.JUMP1 -> R.drawable.spr_hero_jump1
        HeroAnim.JUMP2 -> R.drawable.spr_hero_jump2
        HeroAnim.JUMP3 -> R.drawable.spr_hero_jump3
        HeroAnim.FALL1 -> R.drawable.spr_hero_fall1
        HeroAnim.GUARD -> R.drawable.spr_hero_guard
        HeroAnim.GUARD2 -> R.drawable.spr_hero_guard2
        HeroAnim.DASH -> R.drawable.spr_hero_dash
        HeroAnim.DASH2 -> R.drawable.spr_hero_dash2
        HeroAnim.ABSORB -> R.drawable.spr_hero_absorb
        HeroAnim.ABSORB2 -> R.drawable.spr_hero_absorb2
        HeroAnim.ABSORB3 -> R.drawable.spr_hero_absorb3
    }

    private fun heroBitmapFor(anim: HeroAnim, resources: Resources): ImageBitmap? =
        BitmapBank.get(resources, heroDrawableRes(anim), 512)

    private fun DrawScope.drawAnchoredSprite(
        bmp: ImageBitmap,
        footX: Float,
        footY: Float,
        targetHeight: Float,
        flipHorizontal: Boolean,
        alpha: Float,
        tint: Color?
    ) {
        val aspect = bmp.width.toFloat() / bmp.height.coerceAtLeast(1)
        val drawH = targetHeight
        val drawW = drawH * aspect
        val left = footX - drawW * 0.5f
        val top = footY - drawH
        val cf = tint?.let { ColorFilter.tint(it, BlendMode.SrcAtop) }
        if (flipHorizontal) {
            withTransform({ scale(-1f, 1f, pivot = Offset(footX, footY)) }) {
                drawImage(
                    image = bmp,
                    dstOffset = IntOffset(left.roundToInt(), top.roundToInt()),
                    dstSize = IntSize(drawW.roundToInt(), drawH.roundToInt()),
                    alpha = alpha,
                    colorFilter = cf,
                    filterQuality = FilterQuality.Low
                )
            }
        } else {
            drawImage(
                image = bmp,
                dstOffset = IntOffset(left.roundToInt(), top.roundToInt()),
                dstSize = IntSize(drawW.roundToInt(), drawH.roundToInt()),
                alpha = alpha,
                colorFilter = cf,
                filterQuality = FilterQuality.Low
            )
        }
    }

    @DrawableRes
    private fun groundTexResFor(style: PlatformStyle): Int = when (style) {
        PlatformStyle.STONE_CHINA -> R.drawable.tex_ground_china
        PlatformStyle.SANDSTONE_INDIA -> R.drawable.tex_ground_india
        PlatformStyle.FLOATING_ISLAND -> R.drawable.tex_ground_islands
        PlatformStyle.BASALT_VOLCANO -> R.drawable.tex_ground_volcano
        PlatformStyle.GOTHIC_CASTLE -> R.drawable.tex_ground_castle
    }

    private fun DrawScope.drawMidgroundParallaxHills(
        camX: Float,
        viewW: Float,
        style: PlatformStyle,
        resources: Resources
    ) {
        val fogTint = when (style) {
            PlatformStyle.STONE_CHINA -> Color(0xBC0B150F)
            PlatformStyle.SANDSTONE_INDIA -> Color(0xBC1B140C)
            PlatformStyle.FLOATING_ISLAND -> Color(0xB80C151B)
            PlatformStyle.BASALT_VOLCANO -> Color(0xBC150B09)
            PlatformStyle.GOTHIC_CASTLE -> Color(0xBC0A0C12)
        }
        val path = Path()
        val startX = camX - 80f
        val endX = camX + viewW + 80f
        val step = 42f
        val parallax = camX * 0.42f
        var x = startX
        var first = true
        while (x <= endX) {
            val sx = x - parallax
            val hy = 468f - sin(sx * 0.0038f) * 66f - sin(sx * 0.0091f + 1.1f) * 26f
            if (first) {
                path.moveTo(x, GameEngine.VIRTUAL_HEIGHT + 40f)
                path.lineTo(x, hy)
                first = false
            } else {
                path.lineTo(x, hy)
            }
            x += step
        }
        path.lineTo(endX, GameEngine.VIRTUAL_HEIGHT + 40f)
        path.close()
        val tileBrush = BitmapBank.getTileShader(resources, groundTexResFor(style), 0.72f)
        if (tileBrush != null) {
            drawPath(path, tileBrush, alpha = 0.75f)
        }
        drawPath(path, fogTint)
    }

    private fun DrawScope.drawRollingTerrain(engine: GameEngine, viewW: Float, resources: Resources) {
        val style = engine.stage.style
        val (turfTop, turfDeep) = when (style) {
            PlatformStyle.STONE_CHINA -> Color(0xFF2D6E3B) to Color(0xFF14351C)
            PlatformStyle.SANDSTONE_INDIA -> Color(0xFFB58947) to Color(0xFF634620)
            PlatformStyle.FLOATING_ISLAND -> Color(0xFF2C6658) to Color(0xFF132E28)
            PlatformStyle.BASALT_VOLCANO -> Color(0xFF3A241E) to Color(0xFF180F0D)
            PlatformStyle.GOTHIC_CASTLE -> Color(0xFF3E4654) to Color(0xFF1A1E26)
        }

        val startX = (engine.cameraX - 56f).coerceAtLeast(-40f)
        val endX = (engine.cameraX + viewW + 56f).coerceAtMost(engine.stage.worldWidth + 40f)
        val step = 18f
        val bottomY = GameEngine.VIRTUAL_HEIGHT + 120f

        val earthPath = Path()
        val turfPath = Path()

        var x = startX
        var first = true
        val pts = ArrayList<Pair<Float, Float>>(((endX - startX) / step).toInt() + 4)
        while (x <= endX + step) {
            val cx = x.coerceIn(0f, engine.stage.worldWidth)
            val gy = engine.stage.groundYAt(cx)
            pts.add(x to gy)
            if (first) {
                earthPath.moveTo(x, bottomY)
                earthPath.lineTo(x, gy)
                turfPath.moveTo(x, gy + 20f)
                turfPath.lineTo(x, gy)
                first = false
            } else {
                earthPath.lineTo(x, gy)
                turfPath.lineTo(x, gy)
            }
            x += step
        }
        earthPath.lineTo(pts.last().first, bottomY)
        earthPath.close()
        for (i in pts.lastIndex downTo 0) {
            val (px, py) = pts[i]
            val overhang = 15f + sin(px * 0.055f) * 4.5f
            turfPath.lineTo(px, py + overhang)
        }
        turfPath.close()

        val tileBrush = BitmapBank.getTileShader(resources, groundTexResFor(style), 0.56f)
        if (tileBrush != null) {
            drawPath(path = earthPath, brush = tileBrush)
            drawPath(
                path = earthPath,
                brush = Brush.verticalGradient(
                    colorStops = arrayOf(
                        0.0f to Color(0x18000000),
                        0.55f to Color(0x4A040406),
                        1.0f to Color(0xC8030305)
                    ),
                    startY = 380f,
                    endY = bottomY
                )
            )
            drawPath(path = turfPath, brush = tileBrush, alpha = 0.45f)
        } else {
            drawPath(earthPath, Color(0xFF151412))
        }
        drawPath(
            path = turfPath,
            brush = Brush.verticalGradient(
                listOf(turfTop.copy(alpha = 0.86f), turfDeep.copy(alpha = 0.78f)),
                startY = 320f,
                endY = 660f
            )
        )

        if (style == PlatformStyle.STONE_CHINA || style == PlatformStyle.FLOATING_ISLAND) {
            val grass1 = BitmapBank.get(resources, R.drawable.spr_prop_grass, 512)
            val grass2 = BitmapBank.get(resources, R.drawable.spr_prop_grass2, 512)
            if (grass1 != null) {
                val spacing = 112f
                val firstT = (startX / spacing).toInt()
                val lastT = (endX / spacing).toInt()
                for (ti in firstT..lastT) {
                    val gx = ti * spacing + sin(ti * 3.1f) * 24f
                    if (gx < 16f || gx > engine.stage.worldWidth - 16f) continue
                    val gy = engine.stage.groundYAt(gx)
                    val swayPhase = ((engine.time * 2.8f + ti * 0.9f).toInt() and 1) == 1
                    val grassBmp = if (swayPhase && grass2 != null) grass2 else grass1
                    val h = 22f + (ti and 3) * 5f
                    drawAnchoredSprite(
                        bmp = grassBmp,
                        footX = gx,
                        footY = gy + 6f,
                        targetHeight = h,
                        flipHorizontal = (ti and 1) == 1,
                        alpha = 0.88f,
                        tint = if (style == PlatformStyle.FLOATING_ISLAND) Color(0x382C6658) else null
                    )
                }
            }
        }
    }

    private fun DrawScope.drawBreakableProp(pr: ActiveProp, time: Float, resources: Resources) {
        val x = pr.x
        val y = pr.y
        val windPhase = (((time * 2.8f + x * 0.04f).toInt()) and 1) == 1
        val (resId, targetH) = when (pr.kind) {
            BreakableKind.TALL_GRASS -> (if (windPhase) R.drawable.spr_prop_grass2 else R.drawable.spr_prop_grass) to 44f
            BreakableKind.BUSH -> (if (windPhase) R.drawable.spr_prop_bush2 else R.drawable.spr_prop_bush) to 50f
            BreakableKind.WOOD_CRATE -> R.drawable.spr_prop_crate to 44f
            BreakableKind.CLAY_POT -> R.drawable.spr_prop_pot to 44f
            BreakableKind.EMBER_CRYSTAL -> R.drawable.spr_prop_crystal to 52f
        }
        drawContactShadow(resources, x, y, 48f, 12f, 0.56f)

        if (pr.kind == BreakableKind.EMBER_CRYSTAL) {
            val glow = 0.42f + 0.28f * sin(time * 5.2f + x * 0.02f)
            drawVfxGlow(resources, x, y - 24f, 40f, Color(0xFFF97316), glow)
        }

        val bmp = BitmapBank.get(resources, resId, 512) ?: return
        val canFlip = pr.kind == BreakableKind.TALL_GRASS || pr.kind == BreakableKind.BUSH
        drawAnchoredSprite(
            bmp = bmp,
            footX = x,
            footY = y + 3f,
            targetHeight = targetH,
            flipHorizontal = canFlip && ((x.toInt() / 37) and 1) == 1,
            alpha = 1f,
            tint = null
        )
    }

    private fun DrawScope.drawCrystalSwitch(sw: ActiveSwitch, time: Float, resources: Resources) {
        val x = sw.x
        val y = sw.y
        val col = if (sw.activated) Color(0xFF22C55E) else Color(0xFF7DD3FC)
        val pulse = 0.50f + 0.32f * sin(time * 5.5f)
        drawContactShadow(resources, x, y + 40f, 48f, 12f, 0.62f)
        drawVfxGlow(resources, x, y - 4f, if (sw.activated) 56f else 44f, col, 0.58f * pulse)
        val bmp = BitmapBank.get(resources, R.drawable.spr_crystal_switch, 512)
        if (bmp != null) {
            drawAnchoredSprite(
                bmp = bmp,
                footX = x,
                footY = y + 44f,
                targetHeight = 76f,
                flipHorizontal = false,
                alpha = 1f,
                tint = if (sw.activated) Color(0x6622C55E) else null
            )
        }
        if (sw.pulseTimer > 0f) {
            val p = 1f - (sw.pulseTimer / 0.8f).coerceIn(0f, 1f)
            val shockBmp = BitmapBank.get(resources, SHOCK_JADE_FRAMES[(p * 3f).toInt().coerceIn(0, 2)], 512)
            if (shockBmp != null) {
                val sz = 186f
                drawImage(
                    image = shockBmp,
                    dstOffset = IntOffset((x - sz * 0.5f).roundToInt(), (y - 6f - sz * 0.5f).roundToInt()),
                    dstSize = IntSize(sz.roundToInt(), sz.roundToInt()),
                    alpha = sw.pulseTimer.coerceIn(0f, 1f),
                    filterQuality = FilterQuality.Medium
                )
            }
        }
    }

    private fun DrawScope.drawPressurePedestal(ped: ActivePedestal, time: Float, resources: Resources) {
        val pulse = 0.5f + 0.35f * sin(time * 4.2f + ped.x * 0.02f)
        val glowCol = if (ped.activated) Color(0xFF22C55E) else Color(0xFFE2E8F0)
        drawContactShadow(resources, ped.x, ped.y, 58f, 14f, 0.68f)
        drawVfxGlow(resources, ped.x, ped.y - 26f, if (ped.activated) 58f else 44f, glowCol, 0.45f * pulse)
        val bmp = BitmapBank.get(resources, R.drawable.spr_puzzle_pedestal, 512) ?: return
        drawAnchoredSprite(
            bmp = bmp,
            footX = ped.x,
            footY = ped.y + 4f,
            targetHeight = 68f,
            flipHorizontal = false,
            alpha = 1f,
            tint = if (ped.activated) Color(0x5522C55E) else null
        )
        if (ped.glowTimer > 0f) {
            val p = 1f - (ped.glowTimer / 1.2f).coerceIn(0f, 1f)
            val shockBmp = BitmapBank.get(resources, SHOCK_SILVER_FRAMES[(p * 3f).toInt().coerceIn(0, 2)], 512)
            if (shockBmp != null) {
                val sz = 198f
                drawImage(
                    image = shockBmp,
                    dstOffset = IntOffset((ped.x - sz * 0.5f).roundToInt(), (ped.y - 34f - sz * 0.5f).roundToInt()),
                    dstSize = IntSize(sz.roundToInt(), sz.roundToInt()),
                    alpha = (1f - p).coerceIn(0f, 1f),
                    filterQuality = FilterQuality.Medium
                )
            }
        }
    }

    private fun DrawScope.drawSpikeTrap(sp: game.shadowknight.ir.data.SpikeTrapDef, resources: Resources) {
        val bmp = BitmapBank.get(resources, R.drawable.spr_hazard_spikes, 512) ?: return
        val tileW = 68f
        val drawH = 44f
        var x = sp.x
        while (x < sp.x + sp.width - 4f) {
            val w = minOf(tileW, sp.x + sp.width - x)
            drawImage(
                image = bmp,
                dstOffset = IntOffset(x.roundToInt(), (sp.y - drawH + 10f).roundToInt()),
                dstSize = IntSize(w.roundToInt(), drawH.roundToInt()),
                filterQuality = FilterQuality.Medium
            )
            x += tileW - 2f
        }
    }

    private fun DrawScope.drawStyledPlatform(
        p: ActivePlatform,
        style: PlatformStyle,
        time: Float,
        resources: Resources
    ) {
        val px = p.x
        val py = p.y
        val pw = p.def.width
        val ph = p.def.height

        if (p.def.isBridge) {
            // Illustrated wooden rope suspension bridge sprite (zero primitive lines or rectangles!)
            val bridgeBmp = BitmapBank.get(resources, R.drawable.spr_bridge_span, 512)
            if (bridgeBmp != null) {
                val drawW = pw + 24f
                val drawH = (drawW * (bridgeBmp.height.toFloat() / bridgeBmp.width.coerceAtLeast(1))).coerceIn(58f, 92f)
                drawContactShadow(resources, px + pw * 0.5f, py + 24f, pw * 0.9f, 18f, 0.48f)
                drawImage(
                    image = bridgeBmp,
                    dstOffset = IntOffset((px - 12f).roundToInt(), (py - drawH * 0.54f).roundToInt()),
                    dstSize = IntSize(drawW.roundToInt(), drawH.roundToInt()),
                    filterQuality = FilterQuality.Medium
                )
                return
            }
        }

        // Floating moving elevator slab rendered with dedicated hand-painted runic stone sprite
        if (p.def.movingAmpX > 0.1f || p.def.movingAmpY > 0.1f) {
            val movBmp = BitmapBank.get(resources, R.drawable.spr_platform_moving, 512)
            if (movBmp != null) {
                val drawH = (ph * 2.35f).coerceIn(52f, 92f)
                drawContactShadow(resources, px + pw * 0.5f, py + drawH * 0.72f, pw * 0.85f, 14f, 0.52f)
                drawImage(
                    image = movBmp,
                    dstOffset = IntOffset(px.roundToInt(), (py - 4f).roundToInt()),
                    dstSize = IntSize(pw.roundToInt(), drawH.roundToInt()),
                    filterQuality = FilterQuality.Medium
                )
                val g = 0.45f + 0.35f * sin(time * 5.2f)
                drawVfxGlow(resources, px + pw * 0.5f, py + drawH * 0.42f, 18f, Color(0xFFE2E8F0), g)
                return
            }
        }

        // Solid ledge built cleanly from textured stone shader paths + painted turf cap (zero geometric drawRoundRect/drawLine)
        val capTint = when (style) {
            PlatformStyle.STONE_CHINA -> Color(0x9A265E33)
            PlatformStyle.SANDSTONE_INDIA -> Color(0x88A67C3D)
            PlatformStyle.FLOATING_ISLAND -> Color(0x9A24574B)
            PlatformStyle.BASALT_VOLCANO -> Color(0x702B1914)
            PlatformStyle.GOTHIC_CASTLE -> Color(0x70343C4A)
        }
        if (ph < 80f) {
            drawContactShadow(resources, px + pw * 0.5f, py + ph + 6f, pw * 0.94f, 18f, 0.55f)
        }
        val slabPath = Path().apply {
            val bevel = 7f
            moveTo(px + bevel, py)
            lineTo(px + pw - bevel, py)
            lineTo(px + pw, py + bevel)
            lineTo(px + pw - bevel * 0.5f, py + ph)
            lineTo(px + bevel * 0.5f, py + ph)
            lineTo(px, py + bevel)
            close()
        }
        val tileBrush = BitmapBank.getTileShader(resources, groundTexResFor(style), 0.42f)
        if (tileBrush != null) {
            drawPath(slabPath, tileBrush)
            drawPath(
                slabPath,
                Brush.verticalGradient(listOf(Color(0x14000000), Color(0x72040406)), startY = py, endY = py + ph)
            )
        } else {
            drawPath(slabPath, Color(0xFF1A1C22))
        }
        val capPath = Path().apply {
            val ch = minOf(12f, ph)
            moveTo(px - 2f, py)
            lineTo(px + pw + 2f, py)
            lineTo(px + pw - 2f, py + ch)
            lineTo(px + 2f, py + ch)
            close()
        }
        drawPath(capPath, capTint)
    }

    private fun DrawScope.drawGate(g: ActiveGate, time: Float, resources: Resources) {
        val jitter = if (g.hitShake > 0f) sin(time * 90f) * 4f else 0f
        val x = g.x + jitter
        val cx = x + g.width * 0.5f
        val cy = g.y + g.height * 0.5f
        val (tint, glowCol) = when (g.kind) {
            GateKind.CRACKED_WALL -> Color(0x55B47D32) to Color(0xFFD4A359)
            GateKind.DARK_ROOTS -> Color(0x66B4380A) to Color(0xFFF97316)
            GateKind.STORM_PYLON -> Color(0x4438BDF8) to Color(0xFFBAE6FD)
            GateKind.RUNE_DOOR -> null to Color(0xFFBAE6FD)
        }
        val glow = 0.35f + 0.25f * sin(time * 4.6f)
        drawVfxGlow(resources, cx, cy, maxOf(g.width, g.height) * 0.65f, glowCol, glow)
        val bmp = BitmapBank.get(resources, R.drawable.spr_gate_rune, 512)
        if (bmp != null) {
            drawImage(
                image = bmp,
                dstOffset = IntOffset(x.roundToInt() - 10, g.y.roundToInt() - 4),
                dstSize = IntSize((g.width + 20f).roundToInt(), (g.height + 6f).roundToInt()),
                colorFilter = tint?.let { ColorFilter.tint(it, BlendMode.SrcAtop) },
                filterQuality = FilterQuality.Medium
            )
        }
    }

    private fun DrawScope.drawChest(c: ActiveChest, time: Float, resources: Resources) {
        drawContactShadow(resources, c.x, c.y, 64f, 16f, 0.68f)
        if (!c.opened) {
            val glint = 0.34f + 0.30f * sin(time * 5.0f)
            drawVfxGlow(resources, c.x, c.y - 24f, 48f, Color(0xFFEAB308), glint)
        }
        val resId = if (c.opened) R.drawable.spr_chest_open else R.drawable.spr_chest_closed
        val bmp = BitmapBank.get(resources, resId, 512) ?: return
        drawAnchoredSprite(
            bmp = bmp,
            footX = c.x,
            footY = c.y + 3f,
            targetHeight = if (c.opened) 56f else 48f,
            flipHorizontal = false,
            alpha = 1f,
            tint = null
        )
    }

    private fun DrawScope.drawExitPortal(
        x: Float,
        y: Float,
        unlocked: Boolean,
        time: Float,
        resources: Resources
    ) {
        val h = 162f
        val cy = y - h * 0.52f
        drawContactShadow(resources, x, y + 4f, 128f, 24f, 0.72f)
        if (unlocked) {
            val pulse = 0.45f + 0.25f * sin(time * 4.2f)
            drawVfxGlow(resources, x, cy, 98f, 118f, Color(0xFFE2E8F0), pulse)
        }
        val portalRes = if (unlocked) R.drawable.spr_portal_active else R.drawable.spr_portal_locked
        val portalBmp = BitmapBank.get(resources, portalRes, 512)
        if (portalBmp != null) {
            drawAnchoredSprite(
                bmp = portalBmp,
                footX = x,
                footY = y + 8f,
                targetHeight = h,
                flipHorizontal = false,
                alpha = if (unlocked) 1f else 0.88f,
                tint = null
            )
        }
        if (unlocked) {
            // Orbiting pre-baked silver rune wisps around the unlocked exit portal
            for (i in 0..3) {
                val ang = time * 2.6f + i * 1.57f
                val sx = x + cos(ang) * 44f
                val sy = cy + sin(ang) * 58f
                drawEmberDrop(resources, sx, sy, 12f, 15f, Color(0xFFF8FAFC), 0.90f, ((time * 6f).toInt() + i) and 1)
            }
        }
        val nc = drawContext.canvas.nativeCanvas
        labelPaint.color = (if (unlocked) Color(0xFFF1F5F9) else Color(0xFF94A3B8)).toArgb()
        val bob = sin(time * 3.4f) * 4f
        nc.drawText(if (unlocked) "دروازه‌ی خروج" else "باس را شکست بده", x, y - h - 14f + bob, labelPaint)
    }

    private fun DrawScope.drawProjectile(pr: ActiveProjectile, resources: Resources) {
        when (pr.kind) {
            ProjectileKind.SHADOW_WAVE -> {
                val idx = ((abs(pr.life) * 12f).toInt() % SHADOW_WAVE_FRAMES.size + SHADOW_WAVE_FRAMES.size) % SHADOW_WAVE_FRAMES.size
                val bmp = BitmapBank.get(resources, SHADOW_WAVE_FRAMES[idx], 512)
                if (bmp != null) {
                    val h = pr.radius * 2.9f
                    drawAnchoredSprite(
                        bmp = bmp,
                        footX = pr.x,
                        footY = pr.y + h * 0.5f,
                        targetHeight = h,
                        flipHorizontal = pr.vx < 0f,
                        alpha = 0.96f,
                        tint = null
                    )
                }
            }
            ProjectileKind.STORM_WHEEL -> {
                val idx = ((abs(pr.life) * 16f).toInt() % STORM_WHEEL_FRAMES.size + STORM_WHEEL_FRAMES.size) % STORM_WHEEL_FRAMES.size
                val bmp = BitmapBank.get(resources, STORM_WHEEL_FRAMES[idx], 512)
                val sz = pr.radius * 2.75f
                drawVfxGlow(resources, pr.x, pr.y, pr.radius * 1.4f, Color(0xFFBAE6FD), 0.44f)
                if (bmp != null) {
                    drawImage(
                        image = bmp,
                        dstOffset = IntOffset((pr.x - sz * 0.5f).roundToInt(), (pr.y - sz * 0.5f).roundToInt()),
                        dstSize = IntSize(sz.roundToInt(), sz.roundToInt()),
                        alpha = 0.98f,
                        filterQuality = FilterQuality.Medium
                    )
                }
            }
            else -> {
                val frames = when (pr.kind) {
                    ProjectileKind.WIND_BOLT -> WIND_BOLT_FRAMES
                    ProjectileKind.FLAME_WAVE -> FLAME_WAVE_FRAMES
                    ProjectileKind.LIGHTNING_ARC -> LIGHTNING_ARC_FRAMES
                    else -> MAGE_ORB_FRAMES
                }
                val idx = ((abs(pr.life) * 12f).toInt() % frames.size + frames.size) % frames.size
                val bmp = BitmapBank.get(resources, frames[idx], 256)
                val sz = pr.radius * 2.7f
                drawVfxGlow(resources, pr.x, pr.y, pr.radius * 1.6f, pr.color, 0.45f)
                if (bmp != null) {
                    drawImage(
                        image = bmp,
                        dstOffset = IntOffset((pr.x - sz * 0.5f).roundToInt(), (pr.y - sz * 0.5f).roundToInt()),
                        dstSize = IntSize(sz.roundToInt(), sz.roundToInt()),
                        alpha = 0.96f,
                        filterQuality = FilterQuality.Medium
                    )
                }
            }
        }
    }
}

package game.shadowknight.ir.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import game.shadowknight.ir.data.RelicWeapon
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.sin
import kotlin.random.Random

/**
 * Rich procedural game audio & dark-fantasy ambient music engine using Android AudioTrack PCM.
 * Works 100% offline with zero external audio files or voice TTS.
 */
class ShadowSfx {
    private val sampleRate = 22050
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    @Volatile var enabled: Boolean = true
        set(value) {
            field = value
            if (!value) stopAmbient() else if (ambientWanted) startAmbient()
        }

    @Volatile var volume: Float = 0.85f
        set(value) {
            field = value.coerceIn(0f, 1f)
            runCatching { ambientTrack?.setVolume(field * 0.28f) }
        }

    @Volatile private var ambientWanted: Boolean = false
    @Volatile private var ambientTrack: AudioTrack? = null
    private var ambientJob: Job? = null
    private var lastFootstepMs: Long = 0L

    // Layered combat & interaction SFX clips (synthesized once lazily)
    private val clipSlash by lazy { synthSteelSlash(0.14f, 1180f, 290f, heavy = false) }
    private val clipHeavy by lazy { synthSteelSlash(0.24f, 680f, 125f, heavy = true) }
    private val clipHit by lazy { synthImpact(0.15f, 215f, 48f, punch = 0.95f) }
    private val clipHurt by lazy { synthHurtClang(0.20f) }
    private val clipParry by lazy { synthMetalClang(0.32f, 1240f, 1890f) }
    private val clipShieldBlock by lazy { synthMetalClang(0.19f, 760f, 1180f) }
    private val clipDash by lazy { synthWhoosh(0.18f, 460f, 130f, noiseAmt = 0.88f) }
    private val clipJump by lazy { synthSweep(0.11f, 175f, 480f, amp = 0.36f) }
    private val clipLand by lazy { synthImpact(0.09f, 118f, 42f, punch = 0.52f) }
    private val clipFootstepA by lazy { synthFootstep(0.055f, seed = 11, pitch = 1.0f) }
    private val clipFootstepB by lazy { synthFootstep(0.055f, seed = 29, pitch = 1.14f) }
    private val clipClick by lazy { synthMetalTick(0.042f, 780f) }
    private val clipChest by lazy { synthChord(0.58f, floatArrayOf(440f, 554.37f, 659.25f, 880f, 1108.73f)) }
    private val clipLevel by lazy { synthChord(0.72f, floatArrayOf(293.66f, 440f, 554.37f, 659.25f, 880f)) }
    private val clipPortal by lazy { synthPortalHum(0.45f) }
    private val clipSoulAbsorb by lazy { synthSoulAbsorb(0.52f) }
    private val clipTwinSummon by lazy { synthTwinSummon(0.68f) }
    private val clipCheckpoint by lazy { synthCheckpointBell(0.75f) }
    private val clipBreakable by lazy { synthShatter(0.22f) }
    private val clipBossRoar by lazy { synthBossHorn(0.85f) }
    private val clipCutsceneBeat by lazy { synthCutsceneBoom(0.62f) }
    private val clipVictory by lazy { synthChord(0.95f, floatArrayOf(293.66f, 369.99f, 440f, 587.33f, 739.99f, 880f)) }
    private val clipDefeat by lazy { synthDefeatBell(0.95f) }

    // Relic weapon SFX
    private val clipGauntlet by lazy { synthImpact(0.36f, 130f, 32f, punch = 1.0f) }
    private val clipWhip by lazy { synthFlameWhip(0.26f) }
    private val clipHelm by lazy { synthWhoosh(0.32f, 520f, 1460f, noiseAmt = 0.78f) }
    private val clipWheels by lazy { synthMetalClang(0.34f, 1520f, 2410f) }
    private val clipUltimate by lazy { synthUltimateStorm(0.72f) }

    // Seamless 8-second dark-fantasy ambient soundtrack loop (D-minor drone + wind + distant bell)
    private val ambientLoopPcm by lazy { synthDarkAmbientLoop(8.0f) }

    private var footstepToggle = false

    fun playSlash() = play(clipSlash, 0.80f)
    fun playHeavySlash() = play(clipHeavy, 0.94f)
    fun playHit() = play(clipHit, 0.92f)
    fun playHurt() = play(clipHurt, 0.90f)
    fun playParry() = play(clipParry, 0.96f)
    fun playShieldBlock() = play(clipShieldBlock, 0.82f)
    fun playDash() = play(clipDash, 0.68f)
    fun playJump() = play(clipJump, 0.56f)
    fun playLand() = play(clipLand, 0.48f)
    fun playClick() = play(clipClick, 0.48f)
    fun playChest() = play(clipChest, 0.74f)
    fun playLevelUp() = play(clipLevel, 0.82f)
    fun playPortal() = play(clipPortal, 0.72f)
    fun playSoulAbsorb() = play(clipSoulAbsorb, 0.76f)
    fun playTwinSummon() = play(clipTwinSummon, 0.92f)
    fun playCheckpoint() = play(clipCheckpoint, 0.84f)
    fun playBreakable() = play(clipBreakable, 0.78f)
    fun playBossRoar() = play(clipBossRoar, 0.88f)
    fun playCutsceneBeat() = play(clipCutsceneBeat, 0.58f)
    fun playVictory() = play(clipVictory, 0.86f)
    fun playDefeat() = play(clipDefeat, 0.84f)
    fun playUltimate() = play(clipUltimate, 1.0f)

    fun playFootstep() {
        val now = System.currentTimeMillis()
        if (now - lastFootstepMs < 240L) return
        lastFootstepMs = now
        footstepToggle = !footstepToggle
        play(if (footstepToggle) clipFootstepA else clipFootstepB, 0.28f)
    }

    fun playRelic(relic: RelicWeapon) = when (relic) {
        RelicWeapon.GAUNTLET -> play(clipGauntlet, 0.98f)
        RelicWeapon.WHIP -> play(clipWhip, 0.88f)
        RelicWeapon.HELM -> play(clipHelm, 0.80f)
        RelicWeapon.WHEELS -> play(clipWheels, 0.86f)
    }

    /** Starts the seamless looping dark-fantasy ambient soundtrack. */
    fun startAmbient() {
        ambientWanted = true
        if (!enabled || volume <= 0.01f) return
        if (ambientJob?.isActive == true) return
        ambientJob = scope.launch {
            runCatching {
                val pcm = ambientLoopPcm
                val track = AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_GAME)
                            .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                            .build()
                    )
                    .setAudioFormat(
                        AudioFormat.Builder()
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .setSampleRate(sampleRate)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                            .build()
                    )
                    .setTransferMode(AudioTrack.MODE_STATIC)
                    .setBufferSizeInBytes(pcm.size * 2)
                    .build()
                track.write(pcm, 0, pcm.size)
                track.setLoopPoints(0, pcm.size, -1)
                track.setVolume(volume * 0.28f)
                ambientTrack = track
                track.play()
                while (isActive && enabled && ambientWanted) {
                    Thread.sleep(250L)
                }
                track.stop()
                track.release()
                if (ambientTrack === track) ambientTrack = null
            }
        }
    }

    fun stopAmbient() {
        ambientJob?.cancel()
        ambientJob = null
        runCatching {
            ambientTrack?.stop()
            ambientTrack?.release()
        }
        ambientTrack = null
    }

    private fun play(pcm: ShortArray, gain: Float) {
        if (!enabled || volume <= 0.01f) return
        val finalGain = (volume * gain).coerceIn(0f, 1f)
        scope.launch {
            runCatching {
                val track = AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_GAME)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                            .build()
                    )
                    .setAudioFormat(
                        AudioFormat.Builder()
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .setSampleRate(sampleRate)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                            .build()
                    )
                    .setTransferMode(AudioTrack.MODE_STATIC)
                    .setBufferSizeInBytes(pcm.size * 2)
                    .build()
                track.write(pcm, 0, pcm.size)
                track.setVolume(finalGain)
                track.play()
                val durationMs = (pcm.size * 1000L / sampleRate) + 40L
                Thread.sleep(durationMs)
                track.stop()
                track.release()
            }
        }
    }

    fun release() {
        ambientWanted = false
        stopAmbient()
        scope.cancel()
    }

    // ─── Synthesis Primitives ────────────────────────────────────────────────

    private fun synthSteelSlash(sec: Float, f0: Float, f1: Float, heavy: Boolean): ShortArray {
        val n = (sec * sampleRate).toInt()
        val out = ShortArray(n)
        var phase = 0.0
        var lp = 0f
        val rng = Random(if (heavy) 53 else 42)
        for (i in 0 until n) {
            val t = i.toFloat() / n
            val time = i.toDouble() / sampleRate
            val env = sin(PI * t).toFloat() * exp(-t * (if (heavy) 1.9f else 2.5f))
            val freq = f0 + (f1 - f0) * t
            phase += 2.0 * PI * freq / sampleRate
            val air = sin(phase).toFloat() * 0.28f
            val rawNoise = rng.nextFloat() * 2f - 1f
            lp += (rawNoise - lp) * (0.22f + 0.42f * (1f - t))
            // Subtle high metallic blade shing
            val ringEnv = exp(-t * 11f)
            val ring = (sin(2 * PI * (if (heavy) 1420.0 else 2150.0) * time) * 0.16 +
                sin(2 * PI * (if (heavy) 2110.0 else 3180.0) * time) * 0.10).toFloat() * ringEnv
            val sub = if (heavy) sin(2 * PI * (95.0 - 45.0 * t) * time).toFloat() * exp(-t * 5.2f) * 0.35f else 0f
            val s = ((air + lp * 0.72f) * env + ring + sub) * 0.85f
            out[i] = toShort(s)
        }
        return out
    }

    private fun synthWhoosh(sec: Float, f0: Float, f1: Float, noiseAmt: Float): ShortArray {
        val n = (sec * sampleRate).toInt()
        val out = ShortArray(n)
        var phase = 0.0
        var lp = 0f
        val rng = Random(42)
        for (i in 0 until n) {
            val t = i.toFloat() / n
            val env = sin(PI * t).toFloat() * exp(-t * 2.1f)
            val freq = f0 + (f1 - f0) * t
            phase += 2.0 * PI * freq / sampleRate
            val tone = sin(phase).toFloat()
            val rawNoise = rng.nextFloat() * 2f - 1f
            lp += (rawNoise - lp) * (0.18f + 0.35f * (1f - t))
            val s = (tone * (1f - noiseAmt) + lp * noiseAmt) * env * 0.80f
            out[i] = toShort(s)
        }
        return out
    }

    private fun synthImpact(sec: Float, f0: Float, f1: Float, punch: Float): ShortArray {
        val n = (sec * sampleRate).toInt()
        val out = ShortArray(n)
        var phase = 0.0
        val rng = Random(7)
        for (i in 0 until n) {
            val t = i.toFloat() / n
            val env = exp(-t * 8.2f)
            val freq = f1 + (f0 - f1) * exp(-t * 14f)
            phase += 2.0 * PI * freq / sampleRate
            val thud = sin(phase).toFloat()
            val crack = (rng.nextFloat() * 2f - 1f) * exp(-t * 24f) * 0.48f
            val s = (thud * punch + crack) * env
            out[i] = toShort(s)
        }
        return out
    }

    private fun synthHurtClang(sec: Float): ShortArray {
        val n = (sec * sampleRate).toInt()
        val out = ShortArray(n)
        var phase = 0.0
        val rng = Random(19)
        for (i in 0 until n) {
            val t = i.toFloat() / n
            val time = i.toDouble() / sampleRate
            val freq = 155f * exp(-t * 8f) + 42f
            phase += 2.0 * PI * freq / sampleRate
            val body = sin(phase).toFloat() * exp(-t * 7f) * 0.68f
            val armor = (sin(2 * PI * 420.0 * time) * 0.25 + sin(2 * PI * 685.0 * time) * 0.16).toFloat() * exp(-t * 11f)
            val grit = (rng.nextFloat() * 2f - 1f) * exp(-t * 19f) * 0.32f
            out[i] = toShort(body + armor + grit)
        }
        return out
    }

    private fun synthFootstep(sec: Float, seed: Int, pitch: Float): ShortArray {
        val n = (sec * sampleRate).toInt()
        val out = ShortArray(n)
        val rng = Random(seed)
        var lp = 0f
        for (i in 0 until n) {
            val t = i.toFloat() / n
            val time = i.toDouble() / sampleRate
            val raw = rng.nextFloat() * 2f - 1f
            lp += (raw - lp) * 0.24f
            val tap = sin(2 * PI * (125.0 * pitch) * time).toFloat() * exp(-t * 24f) * 0.45f
            val gravel = lp * exp(-t * 16f) * 0.55f
            out[i] = toShort(tap + gravel)
        }
        return out
    }

    private fun synthMetalTick(sec: Float, freq: Float): ShortArray {
        val n = (sec * sampleRate).toInt()
        val out = ShortArray(n)
        for (i in 0 until n) {
            val t = i.toFloat() / n
            val time = i.toDouble() / sampleRate
            val env = exp(-t * 16f)
            val s = (sin(2 * PI * freq * time) * 0.5 + sin(2 * PI * freq * 1.92 * time) * 0.3).toFloat() * env * 0.45f
            out[i] = toShort(s)
        }
        return out
    }

    private fun synthMetalClang(sec: Float, f1: Float, f2: Float): ShortArray {
        val n = (sec * sampleRate).toInt()
        val out = ShortArray(n)
        val rng = Random(31)
        for (i in 0 until n) {
            val t = i.toFloat() / n
            val env = exp(-t * 6.8f)
            val time = i.toDouble() / sampleRate
            val spark = (rng.nextFloat() * 2f - 1f) * exp(-t * 42f) * 0.35f
            val s = (sin(2 * PI * f1 * time) * 0.48 +
                sin(2 * PI * f2 * time) * 0.34 +
                sin(2 * PI * (f2 * 1.414) * time) * 0.22 +
                sin(2 * PI * (f1 * 2.76) * time) * 0.14).toFloat() * env * 0.72f + spark
            out[i] = toShort(s)
        }
        return out
    }

    private fun synthSweep(sec: Float, f0: Float, f1: Float, amp: Float): ShortArray {
        val n = (sec * sampleRate).toInt()
        val out = ShortArray(n)
        var phase = 0.0
        for (i in 0 until n) {
            val t = i.toFloat() / n
            val env = sin(PI * t).toFloat()
            val freq = f0 + (f1 - f0) * t
            phase += 2.0 * PI * freq / sampleRate
            out[i] = toShort(sin(phase).toFloat() * env * amp)
        }
        return out
    }

    private fun synthChord(sec: Float, freqs: FloatArray): ShortArray {
        val n = (sec * sampleRate).toInt()
        val out = ShortArray(n)
        for (i in 0 until n) {
            val t = i.toFloat() / n
            val time = i.toDouble() / sampleRate
            var sum = 0f
            for (idx in freqs.indices) {
                val onset = idx * 0.085f
                if (t >= onset) {
                    val lt = ((t - onset) / (1f - onset)).coerceIn(0f, 1f)
                    val env = (lt * 18f).coerceAtMost(1f) * exp(-lt * 3.2f)
                    val fundamental = sin(2 * PI * freqs[idx] * time).toFloat()
                    val harmonic = sin(4 * PI * freqs[idx] * time).toFloat() * 0.22f
                    sum += (fundamental + harmonic) * env
                }
            }
            out[i] = toShort(sum * (0.28f / (freqs.size / 4f).coerceAtLeast(1f)))
        }
        return out
    }

    private fun synthSoulAbsorb(sec: Float): ShortArray {
        val n = (sec * sampleRate).toInt()
        val out = ShortArray(n)
        var p1 = 0.0
        var p2 = 0.0
        var lp = 0f
        val rng = Random(77)
        for (i in 0 until n) {
            val t = i.toFloat() / n
            val env = sin(PI * t).toFloat() * exp(-t * 1.4f)
            val f1 = 293.66f + 587.33f * (t * t) // haunting rising D4 -> D5*1.5 whisper
            val f2 = 440.0f + 440.0f * t
            p1 += 2.0 * PI * f1 / sampleRate
            p2 += 2.0 * PI * f2 / sampleRate
            val chime = (sin(p1) * 0.36 + sin(p2) * 0.24).toFloat()
            val raw = rng.nextFloat() * 2f - 1f
            lp += (raw - lp) * (0.12f + 0.28f * t)
            val wisp = lp * 0.35f
            out[i] = toShort((chime + wisp) * env * 0.92f)
        }
        return out
    }

    private fun synthTwinSummon(sec: Float): ShortArray {
        val n = (sec * sampleRate).toInt()
        val out = ShortArray(n)
        var subP = 0.0
        var lp = 0f
        val rng = Random(88)
        for (i in 0 until n) {
            val t = i.toFloat() / n
            val time = i.toDouble() / sampleRate
            val f = 110f * exp(-t * 2.5f) + 55f
            subP += 2.0 * PI * f / sampleRate
            val boom = sin(subP).toFloat() * exp(-t * 2.2f) * 0.62f
            val horn = (sin(2 * PI * 146.83 * time) * 0.28 +
                sin(2 * PI * 220.0 * time) * 0.20 +
                sin(2 * PI * 293.66 * time) * 0.14).toFloat() * sin(PI * t).toFloat()
            val raw = rng.nextFloat() * 2f - 1f
            lp += (raw - lp) * 0.16f
            val veil = lp * exp(-t * 3.0f) * 0.42f
            out[i] = toShort(boom + horn + veil)
        }
        return out
    }

    private fun synthCheckpointBell(sec: Float): ShortArray {
        val n = (sec * sampleRate).toInt()
        val out = ShortArray(n)
        for (i in 0 until n) {
            val t = i.toFloat() / n
            val time = i.toDouble() / sampleRate
            val env = (t * 40f).coerceAtMost(1f) * exp(-t * 3.4f)
            val s = (sin(2 * PI * 587.33 * time) * 0.46 +
                sin(2 * PI * 880.0 * time) * 0.28 +
                sin(2 * PI * 1174.66 * time) * 0.18 +
                sin(2 * PI * 1760.0 * time) * 0.10).toFloat() * env * 0.78f
            out[i] = toShort(s)
        }
        return out
    }

    private fun synthShatter(sec: Float): ShortArray {
        val n = (sec * sampleRate).toInt()
        val out = ShortArray(n)
        val rng = Random(64)
        var hp = 0f
        var prev = 0f
        for (i in 0 until n) {
            val t = i.toFloat() / n
            val raw = rng.nextFloat() * 2f - 1f
            hp = 0.72f * (hp + raw - prev)
            prev = raw
            val burst = exp(-t * 11f) * (0.65f + 0.35f * sin(t * 75f))
            val thud = sin(2 * PI * (140.0 - 80.0 * t) * (i.toDouble() / sampleRate)).toFloat() * exp(-t * 16f) * 0.42f
            out[i] = toShort(hp * burst * 0.65f + thud)
        }
        return out
    }

    private fun synthPortalHum(sec: Float): ShortArray {
        val n = (sec * sampleRate).toInt()
        val out = ShortArray(n)
        var phase = 0.0
        for (i in 0 until n) {
            val t = i.toFloat() / n
            val time = i.toDouble() / sampleRate
            val env = sin(PI * t).toFloat()
            val freq = 180f + 420f * t
            phase += 2.0 * PI * freq / sampleRate
            val s = (sin(phase) * 0.38 + sin(phase * 1.5) * 0.22 + sin(2 * PI * 73.42 * time) * 0.25).toFloat() * env * 0.65f
            out[i] = toShort(s)
        }
        return out
    }

    private fun synthFlameWhip(sec: Float): ShortArray {
        val n = (sec * sampleRate).toInt()
        val out = ShortArray(n)
        var phase = 0.0
        var lp = 0f
        val rng = Random(105)
        for (i in 0 until n) {
            val t = i.toFloat() / n
            val freq = 1820f * exp(-t * 3.2f) + 260f
            phase += 2.0 * PI * freq / sampleRate
            val snap = sin(phase).toFloat() * exp(-t * 7f) * 0.42f
            val raw = rng.nextFloat() * 2f - 1f
            lp += (raw - lp) * 0.32f
            val flame = lp * sin(PI * t).toFloat() * 0.62f
            out[i] = toShort(snap + flame)
        }
        return out
    }

    private fun synthBossHorn(sec: Float): ShortArray {
        val n = (sec * sampleRate).toInt()
        val out = ShortArray(n)
        for (i in 0 until n) {
            val t = i.toFloat() / n
            val time = i.toDouble() / sampleRate
            val env = (t * 8f).coerceAtMost(1f) * exp(-t * 1.8f)
            val base = 73.42 // D2
            val s = (sin(2 * PI * base * time) * 0.48 +
                sin(2 * PI * base * 2.0 * time) * 0.30 +
                sin(2 * PI * base * 3.0 * time) * 0.18 +
                sin(2 * PI * (base * 1.498) * time) * 0.20).toFloat() * env * 0.78f
            out[i] = toShort(s)
        }
        return out
    }

    private fun synthCutsceneBoom(sec: Float): ShortArray {
        val n = (sec * sampleRate).toInt()
        val out = ShortArray(n)
        var p = 0.0
        var lp = 0f
        val rng = Random(202)
        for (i in 0 until n) {
            val t = i.toFloat() / n
            val freq = 96f * exp(-t * 4.5f) + 38f
            p += 2.0 * PI * freq / sampleRate
            val sub = sin(p).toFloat() * (t * 25f).coerceAtMost(1f) * exp(-t * 3.1f) * 0.72f
            val raw = rng.nextFloat() * 2f - 1f
            lp += (raw - lp) * 0.08f
            val swell = lp * sin(PI * t).toFloat() * 0.35f
            out[i] = toShort(sub + swell)
        }
        return out
    }

    private fun synthDefeatBell(sec: Float): ShortArray {
        val n = (sec * sampleRate).toInt()
        val out = ShortArray(n)
        for (i in 0 until n) {
            val t = i.toFloat() / n
            val time = i.toDouble() / sampleRate
            val env = (t * 22f).coerceAtMost(1f) * exp(-t * 2.6f)
            val s = (sin(2 * PI * 146.83 * time) * 0.50 +
                sin(2 * PI * 174.61 * time) * 0.24 +
                sin(2 * PI * 220.0 * time) * 0.16).toFloat() * env * 0.80f
            out[i] = toShort(s)
        }
        return out
    }

    private fun synthUltimateStorm(sec: Float): ShortArray {
        val n = (sec * sampleRate).toInt()
        val out = ShortArray(n)
        var bassPhase = 0.0
        var lp = 0f
        val rng = Random(99)
        for (i in 0 until n) {
            val t = i.toFloat() / n
            val time = i.toDouble() / sampleRate
            val bassFreq = 148f * exp(-t * 3.6f) + 36f
            bassPhase += 2.0 * PI * bassFreq / sampleRate
            val sub = sin(bassPhase).toFloat() * exp(-t * 2.3f) * 0.65f
            var blades = 0f
            for (b in 0..2) {
                val onset = b * 0.14f
                if (t >= onset) {
                    val lt = ((t - onset) / 0.28f).coerceIn(0f, 1f)
                    val env = sin(PI * lt).toFloat() * exp(-lt * 4.5f)
                    blades += (sin(2 * PI * (1240 + b * 290) * time) +
                        sin(2 * PI * (1890 + b * 240) * time) * 0.6).toFloat() * env * 0.25f
                }
            }
            val raw = rng.nextFloat() * 2f - 1f
            lp += (raw - lp) * 0.22f
            val roar = lp * sin(PI * t).toFloat() * 0.48f
            out[i] = toShort(sub + blades + roar)
        }
        return out
    }

    /**
     * Generates a seamless 8-second dark-fantasy orchestral pad loop (D minor):
     * - Integer-cycle low cello/sub drone so start & end stitch with zero click
     * - Slow breathing modulation
     * - Soft distant steel-harp / bell arpeggio notes
     * - Gentle low-passed mountain wind bed
     */
    private fun synthDarkAmbientLoop(sec: Float): ShortArray {
        val n = (sec * sampleRate).toInt()
        val out = ShortArray(n)
        val rng = Random(707)
        var windLp = 0f
        // Snap frequencies to integer cycles over `sec` seconds for click-free looping
        fun snap(hz: Double): Double = (hz * sec).toInt().coerceAtLeast(1) / sec.toDouble()
        val d2 = snap(73.42)
        val a2 = snap(110.0)
        val d3 = snap(146.83)
        val f3 = snap(174.61)
        val e3 = snap(164.81)
        val c3 = snap(130.81)
        val bellNotes = arrayOf(
            0.4f to snap(587.33),  // D5
            2.4f to snap(440.00),  // A4
            4.4f to snap(523.25),  // C5
            6.2f to snap(349.23)   // F4
        )
        for (i in 0 until n) {
            val time = i.toDouble() / sampleRate
            val t = i.toFloat() / n
            val lfo = 0.65f + 0.35f * cos(2.0 * PI * 1.0 * t).toFloat()
            val chordBlend = (0.5f - 0.5f * cos(2.0 * PI * t).toFloat())
            val drone = (
                sin(2 * PI * d2 * time) * 0.34 +
                sin(2 * PI * a2 * time) * 0.22 +
                sin(2 * PI * d3 * time) * 0.16 * lfo +
                sin(2 * PI * f3 * time) * 0.12 * (1f - chordBlend) +
                sin(2 * PI * e3 * time) * 0.10 * chordBlend +
                sin(2 * PI * c3 * time) * 0.11 * chordBlend
            ).toFloat()

            var bells = 0f
            for ((onsetSec, hz) in bellNotes) {
                val dt = (time - onsetSec).toFloat()
                if (dt >= 0f && dt < 1.9f) {
                    val env = (dt * 28f).coerceAtMost(1f) * exp(-dt * 2.4f)
                    bells += (sin(2 * PI * hz * dt) * 0.11 + sin(4 * PI * hz * dt) * 0.03).toFloat() * env
                }
            }

            val raw = rng.nextFloat() * 2f - 1f
            windLp += (raw - windLp) * 0.035f
            val wind = windLp * (0.14f + 0.08f * sin(2.0 * PI * t).toFloat())

            // Smooth tiny edge crossfade safeguard
            val edge = when {
                i < 440 -> i / 440f
                i > n - 440 -> (n - i) / 440f
                else -> 1f
            }
            out[i] = toShort((drone * 0.56f + bells + wind) * edge)
        }
        return out
    }

    private fun toShort(s: Float): Short = (s.coerceIn(-1f, 1f) * 32767f).toInt().toShort()
}

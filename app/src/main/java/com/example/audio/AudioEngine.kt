package com.example.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import java.util.concurrent.Executors
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.pow
import kotlin.math.sin
import kotlin.random.Random

enum class MusicMode {
    MENU,
    DARK,
    EPIC_DAWN,
    SILENT
}

/**
 * Procedural native Android AudioEngine synthesizing dark atmospheric music,
 * wind ambience, shadow whispers, footsteps, combat/movement SFX, and the
 * triumphant Golden Orb soundtrack with zero external audio asset dependencies.
 */
class AudioEngine(context: Context) {

    private val appContext = context.applicationContext
    private val sampleRate = 22050
    private val twoPi = 2.0 * PI

    @Volatile
    private var musicVolume = 0.70f

    @Volatile
    private var sfxVolume = 0.85f

    @Volatile
    private var vibrationEnabled = true

    @Volatile
    private var targetMode = MusicMode.MENU

    @Volatile
    private var running = false

    @Volatile
    private var paused = false

    @Volatile
    private var nearShadowIntensity = 0f

    private var musicThread: Thread? = null
    private val sfxExecutor = Executors.newCachedThreadPool { r ->
        Thread(r, "ShadowSfx").apply { isDaemon = true }
    }

    // Pre-synthesized crisp PCM sound effects
    private val footstepA: ShortArray by lazy { synthFootstep(105.0, 0.085) }
    private val footstepB: ShortArray by lazy { synthFootstep(130.0, 0.08) }
    private val jumpSfx: ShortArray by lazy { synthWhoosh(180.0, 480.0, 0.16, 0.55) }
    private val doubleJumpSfx: ShortArray by lazy { synthWhoosh(320.0, 740.0, 0.18, 0.65) }
    private val landSfx: ShortArray by lazy { synthLand(0.14) }
    private val coinSfx: ShortArray by lazy { synthCoin() }
    private val relicSfx: ShortArray by lazy { synthRelic() }
    private val checkpointSfx: ShortArray by lazy { synthCheckpoint() }
    private val hideSfx: ShortArray by lazy { synthRustle(0.16, false) }
    private val unhideSfx: ShortArray by lazy { synthRustle(0.14, true) }
    private val shadowGrowlSfx: ShortArray by lazy { synthShadowGrowl() }
    private val shadowDetectSfx: ShortArray by lazy { synthShadowDetect() }
    private val damageSfx: ShortArray by lazy { synthDamage() }
    private val orbActivateSfx: ShortArray by lazy { synthOrbActivation() }
    private val uiClickSfx: ShortArray by lazy { synthUiClick() }
    private val slashSfx: ShortArray by lazy { synthSlash() }
    private val specialDashSfx: ShortArray by lazy { synthSpecialDash() }
    private val enemyDefeatSfx: ShortArray by lazy { synthEnemyDefeat() }

    private var footstepToggle = false
    private var lastGrowlTimeMs = 0L

    fun start() {
        if (running) return
        running = true
        musicThread = Thread(::runMusicLoop, "ShadowMusicLoop").apply {
            isDaemon = true
            priority = Thread.NORM_PRIORITY
            start()
        }
    }

    fun release() {
        running = false
        musicThread?.interrupt()
        musicThread = null
        sfxExecutor.shutdownNow()
    }

    fun setPaused(isPaused: Boolean) {
        paused = isPaused
    }

    fun setMusicMode(mode: MusicMode) {
        targetMode = mode
    }

    fun setNearShadowIntensity(intensity: Float) {
        nearShadowIntensity = intensity.coerceIn(0f, 1f)
    }

    fun updateSettings(musicVol: Float, sfxVol: Float, vibEnabled: Boolean) {
        musicVolume = musicVol.coerceIn(0f, 1f)
        sfxVolume = sfxVol.coerceIn(0f, 1f)
        vibrationEnabled = vibEnabled
    }

    fun playFootstep() {
        footstepToggle = !footstepToggle
        playSfx(if (footstepToggle) footstepA else footstepB, 0.36f)
    }

    fun playJump() = playSfx(jumpSfx, 0.50f)

    fun playDoubleJump() = playSfx(doubleJumpSfx, 0.55f)

    fun playLand(intensity: Float = 0.7f) = playSfx(landSfx, (0.35f + intensity * 0.35f).coerceAtMost(0.8f))

    fun playCoin() {
        playSfx(coinSfx, 0.62f)
        vibrateLight(14L)
    }

    fun playRelic() {
        playSfx(relicSfx, 0.78f)
        vibratePattern(longArrayOf(0L, 24L, 40L, 42L))
    }

    fun playCheckpoint() {
        playSfx(checkpointSfx, 0.78f)
        vibrateLight(32L)
    }

    fun playHide(entering: Boolean) = playSfx(if (entering) hideSfx else unhideSfx, 0.42f)

    fun playShadowGrowl() {
        val now = System.currentTimeMillis()
        if (now - lastGrowlTimeMs < 2400L) return
        lastGrowlTimeMs = now
        playSfx(shadowGrowlSfx, 0.48f)
    }

    fun playShadowDetect() {
        playSfx(shadowDetectSfx, 0.72f)
        vibratePattern(longArrayOf(0L, 35L, 28L, 55L))
    }

    fun playDamage() {
        playSfx(damageSfx, 0.85f)
        vibratePattern(longArrayOf(0L, 90L, 35L, 60L))
    }

    fun playOrbActivate() {
        playSfx(orbActivateSfx, 0.92f)
        vibratePattern(longArrayOf(0L, 60L, 40L, 90L, 50L, 140L))
    }

    fun playUiClick() = playSfx(uiClickSfx, 0.40f)

    fun playSlash() {
        playSfx(slashSfx, 0.65f)
        vibrateLight(18L)
    }

    fun playSpecialDash() {
        playSfx(specialDashSfx, 0.85f)
        vibratePattern(longArrayOf(0L, 28L, 25L, 55L))
    }

    fun playEnemyDefeat() {
        playSfx(enemyDefeatSfx, 0.72f)
        vibrateLight(36L)
    }

    private fun playSfx(samples: ShortArray, gain: Float) {
        val vol = sfxVolume * gain
        if (vol <= 0.01f || !running) return
        try {
            sfxExecutor.execute {
                var track: AudioTrack? = null
                try {
                    val byteSize = samples.size * 2
                    val attrs = AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_GAME)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build()
                    val format = AudioFormat.Builder()
                        .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                        .setSampleRate(sampleRate)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                        .build()
                    track = AudioTrack.Builder()
                        .setAudioAttributes(attrs)
                        .setAudioFormat(format)
                        .setTransferMode(AudioTrack.MODE_STATIC)
                        .setBufferSizeInBytes(byteSize.coerceAtLeast(256))
                        .build()
                    track.write(samples, 0, samples.size)
                    track.setVolume(vol.coerceIn(0f, 1f))
                    track.play()
                    val durationMs = (samples.size * 1000L) / sampleRate + 60L
                    Thread.sleep(durationMs)
                } catch (_: Throwable) {
                    // Gracefully ignore audio hardware limits in headless/test containers
                } finally {
                    try {
                        track?.stop()
                    } catch (_: Throwable) {
                    }
                    try {
                        track?.release()
                    } catch (_: Throwable) {
                    }
                }
            }
        } catch (_: Throwable) {
        }
    }

    private fun runMusicLoop() {
        var track: AudioTrack? = null
        try {
            val chunkSamples = 1024
            val minBuf = AudioTrack.getMinBufferSize(
                sampleRate,
                AudioFormat.CHANNEL_OUT_MONO,
                AudioFormat.ENCODING_PCM_16BIT
            ).coerceAtLeast(chunkSamples * 4)

            val attrs = AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_GAME)
                .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                .build()
            val format = AudioFormat.Builder()
                .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                .setSampleRate(sampleRate)
                .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                .build()

            track = AudioTrack.Builder()
                .setAudioAttributes(attrs)
                .setAudioFormat(format)
                .setTransferMode(AudioTrack.MODE_STREAM)
                .setBufferSizeInBytes(minBuf)
                .build()
            track.play()

            val buffer = ShortArray(chunkSamples)
            var phase = 0.0
            var epicBlend = 0.0 // 0 = dark, 1 = epic dawn
            var menuBlend = 1.0
            var windLp = 0.0
            var bellTimer = 0.0
            var bellFreq = 293.66
            var bellAge = 99.0
            var arpTimer = 0.0
            var arpStep = 0
            var arpFreq = 587.33
            var arpAge = 99.0
            val dt = 1.0 / sampleRate
            val rng = Random(42)

            // Epic dawn chord progression (D major -> G major -> B minor -> A major)
            val epicRoots = doubleArrayOf(146.83, 196.00, 123.47, 110.00)
            val epicThirds = doubleArrayOf(185.00, 246.94, 146.83, 138.59)
            val epicFifths = doubleArrayOf(220.00, 293.66, 185.00, 164.81)
            val epicArpNotes = doubleArrayOf(
                293.66, 369.99, 440.00, 587.33, 440.00, 369.99,
                392.00, 493.88, 587.33, 783.99, 587.33, 493.88,
                246.94, 293.66, 369.99, 493.88, 369.99, 293.66,
                220.00, 277.18, 329.63, 440.00, 554.37, 659.25
            )
            // Dark atmospheric scale (D minor / Phrygian hints)
            val darkBells = doubleArrayOf(293.66, 311.13, 220.00, 261.63, 349.23, 233.08)

            while (running) {
                val mode = targetMode
                val targetEpic = if (mode == MusicMode.EPIC_DAWN) 1.0 else 0.0
                val targetMenu = if (mode == MusicMode.MENU) 1.0 else 0.0
                val volTarget = if (paused || mode == MusicMode.SILENT) 0.14 else musicVolume.toDouble()
                val tension = nearShadowIntensity.toDouble()

                for (i in 0 until chunkSamples) {
                    phase += dt
                    epicBlend += (targetEpic - epicBlend) * 0.00009
                    menuBlend += (targetMenu - menuBlend) * 0.0002

                    // Soft filtered wind ambience
                    val noise = rng.nextDouble() * 2.0 - 1.0
                    val windRate = 0.025 + 0.015 * sin(phase * 0.27) + tension * 0.03
                    windLp += (noise - windLp) * windRate
                    val windSwell = 0.55 + 0.45 * sin(phase * 0.19)
                    val wind = windLp * windSwell * (0.28 - 0.14 * epicBlend)

                    // DARK soundscape (D1/D2 drone + minor third whisper + eerie bell)
                    val darkDrone =
                        0.28 * sin(twoPi * 73.42 * phase) +
                            0.18 * sin(twoPi * 110.00 * phase + 0.12 * sin(phase * 0.4)) +
                            0.12 * sin(twoPi * 87.31 * phase) * (0.5 + 0.5 * sin(phase * 0.23)) +
                            0.09 * tension * sin(twoPi * 77.78 * phase) * (0.5 + 0.5 * sin(phase * 5.2))
                    val darkPulse = (0.72 + 0.28 * sin(phase * (1.2 + tension * 2.0))) * (1.0 - 0.35 * menuBlend)

                    bellTimer += dt
                    bellAge += dt
                    if (bellTimer > 4.2 - tension * 1.4 && epicBlend < 0.35) {
                        bellTimer = 0.0
                        bellAge = 0.0
                        bellFreq = darkBells[rng.nextInt(darkBells.size)]
                    }
                    val bellEnv = exp(-bellAge * 0.85)
                    val darkBell = (sin(twoPi * bellFreq * phase) + 0.35 * sin(twoPi * bellFreq * 2.75 * phase)) *
                        bellEnv * 0.16 * (1.0 - epicBlend)

                    val darkMix = (darkDrone * darkPulse + darkBell) * (1.0 - epicBlend)

                    // EPIC DAWN soundtrack (warm soaring chord progression + golden harp arpeggio)
                    val chordIdx = ((phase / 3.6).toInt()) % epicRoots.size
                    val rFreq = epicRoots[chordIdx]
                    val tFreq = epicThirds[chordIdx]
                    val fFreq = epicFifths[chordIdx]
                    val vibrato = 1.0 + 0.0022 * sin(phase * 4.5)
                    val epicPad = (
                        0.28 * sin(twoPi * (rFreq * 0.5) * phase) +
                            0.22 * sin(twoPi * rFreq * vibrato * phase) +
                            0.18 * sin(twoPi * tFreq * vibrato * phase) +
                            0.18 * sin(twoPi * fFreq * phase) +
                            0.12 * sin(twoPi * (rFreq * 2.0) * phase) * (0.55 + 0.45 * sin(phase * 0.9))
                        ) * (0.78 + 0.22 * sin(phase * 0.55))

                    arpTimer += dt
                    arpAge += dt
                    if (arpTimer > 0.30 && epicBlend > 0.15) {
                        arpTimer = 0.0
                        arpAge = 0.0
                        arpFreq = epicArpNotes[arpStep % epicArpNotes.size]
                        arpStep++
                    }
                    val arpEnv = exp(-arpAge * 3.4)
                    val epicArp = (sin(twoPi * arpFreq * phase) + 0.30 * sin(twoPi * arpFreq * 2.0 * phase)) *
                        arpEnv * 0.22

                    val epicMix = (epicPad + epicArp) * epicBlend

                    val raw = (darkMix + epicMix + wind) * volTarget * 0.72
                    val clamped = raw.coerceIn(-0.98, 0.98)
                    buffer[i] = (clamped * 32767.0).toInt().toShort()
                }
                track.write(buffer, 0, chunkSamples)
            }
        } catch (_: Throwable) {
            // Gracefully silence when audio output isn't available
        } finally {
            try {
                track?.stop()
            } catch (_: Throwable) {
            }
            try {
                track?.release()
            } catch (_: Throwable) {
            }
        }
    }

    private fun vibrateLight(durationMs: Long) {
        if (!vibrationEnabled) return
        try {
            val vib = getVibrator() ?: return
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vib.vibrate(VibrationEffect.createOneShot(durationMs, VibrationEffect.DEFAULT_AMPLITUDE))
            } else {
                @Suppress("DEPRECATION")
                vib.vibrate(durationMs)
            }
        } catch (_: Throwable) {
        }
    }

    private fun vibratePattern(pattern: LongArray) {
        if (!vibrationEnabled) return
        try {
            val vib = getVibrator() ?: return
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vib.vibrate(VibrationEffect.createWaveform(pattern, -1))
            } else {
                @Suppress("DEPRECATION")
                vib.vibrate(pattern, -1)
            }
        } catch (_: Throwable) {
        }
    }

    private fun getVibrator(): Vibrator? {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            appContext.getSystemService(VibratorManager::class.java)?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            appContext.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        }
    }

    // --- Procedural PCM Sound Effect Builders ---

    private fun synthFootstep(baseFreq: Double, duration: Double): ShortArray {
        val n = (sampleRate * duration).toInt()
        val out = ShortArray(n)
        val rng = Random(baseFreq.toInt())
        var lp = 0.0
        for (i in 0 until n) {
            val t = i.toDouble() / sampleRate
            val env = exp(-t * 42.0)
            val noise = rng.nextDouble() * 2.0 - 1.0
            lp += (noise - lp) * 0.25
            val thud = sin(twoPi * baseFreq * (1.0 - t * 3.0).coerceAtLeast(0.4) * t)
            out[i] = ((thud * 0.55 + lp * 0.65) * env * 0.7 * 32767.0).toInt().toShort()
        }
        return out
    }

    private fun synthWhoosh(startHz: Double, endHz: Double, duration: Double, vol: Double): ShortArray {
        val n = (sampleRate * duration).toInt()
        val out = ShortArray(n)
        val rng = Random(123)
        var lp = 0.0
        for (i in 0 until n) {
            val u = i.toDouble() / n
            val env = sin(PI * u).pow(0.75)
            val freq = startHz + (endHz - startHz) * u
            val tone = sin(twoPi * freq * (i.toDouble() / sampleRate))
            val noise = rng.nextDouble() * 2.0 - 1.0
            lp += (noise - lp) * (0.12 + 0.35 * u)
            out[i] = ((tone * 0.32 + lp * 0.78) * env * vol * 32767.0).toInt().toShort()
        }
        return out
    }

    private fun synthLand(duration: Double): ShortArray {
        val n = (sampleRate * duration).toInt()
        val out = ShortArray(n)
        val rng = Random(77)
        var lp = 0.0
        for (i in 0 until n) {
            val t = i.toDouble() / sampleRate
            val env = exp(-t * 24.0)
            val freq = 95.0 * exp(-t * 10.0) + 38.0
            val noise = rng.nextDouble() * 2.0 - 1.0
            lp += (noise - lp) * 0.18
            out[i] = ((sin(twoPi * freq * t) * 0.75 + lp * 0.55) * env * 0.85 * 32767.0).toInt().toShort()
        }
        return out
    }

    private fun synthCoin(): ShortArray {
        val n = (sampleRate * 0.28).toInt()
        val out = ShortArray(n)
        for (i in 0 until n) {
            val t = i.toDouble() / sampleRate
            val env = exp(-t * 11.0)
            val freq = if (t < 0.065) 1174.66 else 1567.98
            val s = sin(twoPi * freq * t) + 0.35 * sin(twoPi * freq * 2.0 * t)
            out[i] = (s * env * 0.42 * 32767.0).toInt().toShort()
        }
        return out
    }

    private fun synthRelic(): ShortArray {
        val n = (sampleRate * 0.85).toInt()
        val out = ShortArray(n)
        val notes = doubleArrayOf(587.33, 739.99, 880.00, 1174.66)
        for (i in 0 until n) {
            val t = i.toDouble() / sampleRate
            var s = 0.0
            notes.forEachIndexed { idx, hz ->
                val start = idx * 0.08
                if (t >= start) {
                    val lt = t - start
                    s += sin(twoPi * hz * lt) * exp(-lt * 4.5) * 0.28
                }
            }
            out[i] = (s.coerceIn(-0.98, 0.98) * 32767.0).toInt().toShort()
        }
        return out
    }

    private fun synthCheckpoint(): ShortArray {
        val n = (sampleRate * 1.1).toInt()
        val out = ShortArray(n)
        for (i in 0 until n) {
            val t = i.toDouble() / sampleRate
            val env = exp(-t * 2.9)
            val gong = sin(twoPi * 220.0 * t) * 0.45 +
                sin(twoPi * 329.63 * t) * 0.30 +
                sin(twoPi * 440.0 * t) * 0.22 +
                sin(twoPi * 659.25 * t) * 0.10 * exp(-t * 5.0)
            out[i] = (gong * env * 0.65 * 32767.0).toInt().toShort()
        }
        return out
    }

    private fun synthRustle(duration: Double, reverse: Boolean): ShortArray {
        val n = (sampleRate * duration).toInt()
        val out = ShortArray(n)
        val rng = Random(99)
        var prev = 0.0
        for (i in 0 until n) {
            val u = if (reverse) 1.0 - (i.toDouble() / n) else i.toDouble() / n
            val env = sin(PI * u) * 0.55
            val noise = rng.nextDouble() * 2.0 - 1.0
            val hp = noise - prev * 0.85
            prev = noise
            out[i] = (hp * env * 0.5 * 32767.0).toInt().toShort()
        }
        return out
    }

    private fun synthShadowGrowl(): ShortArray {
        val n = (sampleRate * 0.65).toInt()
        val out = ShortArray(n)
        val rng = Random(51)
        var lp = 0.0
        for (i in 0 until n) {
            val u = i.toDouble() / n
            val t = i.toDouble() / sampleRate
            val env = sin(PI * u).pow(0.8)
            val freq = 86.0 + 18.0 * sin(t * 17.0)
            val noise = rng.nextDouble() * 2.0 - 1.0
            lp += (noise - lp) * 0.09
            val s = sin(twoPi * freq * t) * 0.55 + sin(twoPi * freq * 1.48 * t) * 0.25 + lp * 0.6
            out[i] = (s * env * 0.55 * 32767.0).toInt().toShort()
        }
        return out
    }

    private fun synthShadowDetect(): ShortArray {
        val n = (sampleRate * 0.45).toInt()
        val out = ShortArray(n)
        for (i in 0 until n) {
            val t = i.toDouble() / sampleRate
            val env = exp(-t * 4.5) * (t * 45.0).coerceAtMost(1.0)
            val f1 = 233.08 + t * 240.0
            val f2 = 246.94 + t * 260.0 // dissonant minor second sting
            val s = sin(twoPi * f1 * t) * 0.45 + sin(twoPi * f2 * t) * 0.42 +
                sin(twoPi * f1 * 2.0 * t) * 0.22
            out[i] = (s.coerceIn(-0.98, 0.98) * env * 0.68 * 32767.0).toInt().toShort()
        }
        return out
    }

    private fun synthDamage(): ShortArray {
        val n = (sampleRate * 0.36).toInt()
        val out = ShortArray(n)
        val rng = Random(33)
        for (i in 0 until n) {
            val t = i.toDouble() / sampleRate
            val env = exp(-t * 9.0)
            val freq = 140.0 * exp(-t * 7.0) + 42.0
            val noise = rng.nextDouble() * 2.0 - 1.0
            val s = sin(twoPi * freq * t) * 0.72 + noise * 0.38 * exp(-t * 14.0)
            out[i] = (s.coerceIn(-0.98, 0.98) * env * 0.8 * 32767.0).toInt().toShort()
        }
        return out
    }

    private fun synthOrbActivation(): ShortArray {
        val n = (sampleRate * 2.2).toInt()
        val out = ShortArray(n)
        val chord = doubleArrayOf(146.83, 220.00, 293.66, 369.99, 440.00, 587.33, 880.00)
        for (i in 0 until n) {
            val t = i.toDouble() / sampleRate
            val env = (t / 0.22).coerceAtMost(1.0) * exp(-abs(t - 0.22) * 1.15)
            var s = 0.0
            chord.forEachIndexed { idx, hz ->
                val wobble = 1.0 + 0.003 * sin(t * (3.5 + idx * 0.5))
                s += sin(twoPi * hz * wobble * t) * (1.0 / (idx * 0.35 + 1.0))
            }
            out[i] = ((s * 0.28).coerceIn(-0.98, 0.98) * env * 32767.0).toInt().toShort()
        }
        return out
    }

    private fun synthUiClick(): ShortArray {
        val n = (sampleRate * 0.05).toInt()
        val out = ShortArray(n)
        for (i in 0 until n) {
            val t = i.toDouble() / sampleRate
            val env = exp(-t * 80.0)
            out[i] = (sin(twoPi * 620.0 * t) * env * 0.45 * 32767.0).toInt().toShort()
        }
        return out
    }

    private fun synthSlash(): ShortArray {
        val n = (sampleRate * 0.16).toInt()
        val out = ShortArray(n)
        val rng = Random(404)
        var prev = 0.0
        for (i in 0 until n) {
            val u = i.toDouble() / n
            val env = (u / 0.18).coerceAtMost(1.0) * exp(-u * 5.2)
            val noise = rng.nextDouble() * 2.0 - 1.0
            val hp = noise - prev * 0.72
            prev = noise
            val ring = sin(twoPi * (1450.0 - u * 980.0) * (i.toDouble() / sampleRate)) * 0.35
            out[i] = ((hp * 0.82 + ring) * env * 0.72 * 32767.0).toInt().toShort()
        }
        return out
    }

    private fun synthSpecialDash(): ShortArray {
        val n = (sampleRate * 0.42).toInt()
        val out = ShortArray(n)
        val rng = Random(707)
        var lp = 0.0
        for (i in 0 until n) {
            val t = i.toDouble() / sampleRate
            val u = i.toDouble() / n
            val env = (t / 0.04).coerceAtMost(1.0) * exp(-t * 5.4)
            val noise = rng.nextDouble() * 2.0 - 1.0
            lp += (noise - lp) * (0.28 - 0.18 * u)
            val sub = sin(twoPi * (220.0 * exp(-t * 4.0) + 55.0) * t) * 0.65
            val chime = sin(twoPi * (587.33 + 220.0 * (1.0 - u)) * t) * 0.32
            out[i] = ((sub + chime + lp * 0.55) * env * 0.78 * 32767.0).toInt().toShort()
        }
        return out
    }

    private fun synthEnemyDefeat(): ShortArray {
        val n = (sampleRate * 0.38).toInt()
        val out = ShortArray(n)
        for (i in 0 until n) {
            val t = i.toDouble() / sampleRate
            val env = exp(-t * 6.5)
            val f = 440.0 * exp(-t * 4.2) + 88.0
            val s = sin(twoPi * f * t) * 0.55 + sin(twoPi * f * 1.5 * t) * 0.25
            out[i] = (s * env * 0.65 * 32767.0).toInt().toShort()
        }
        return out
    }
}

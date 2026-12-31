package com.example.audio

import android.media.MediaPlayer
import android.media.audiofx.LoudnessEnhancer
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.roundToLong

enum class AudioCurveStyle {
    ADHAN,
    DHIKR_SALAWAT
}

data class TtsCurveClause(
    val text: String,
    val volume: Float,
    val pitchMultiplier: Float,
    val rateMultiplier: Float
)

/**
 * Computes and drives a natural cosine bell-curve audio envelope:
 * starts gently ("يبدأ براحة"), swells smoothly to peak ("يعلى"),
 * breathes naturally on longer recitations, and tapers gently at the end ("يوطى تاني").
 */
object AudioEnvelopeController {

    const val START_FLOOR_GAIN = 0.14f
    const val END_FLOOR_GAIN_ADHAN = 0.14f
    const val END_FLOOR_GAIN_DHIKR = 0.15f
    private const val FRAME_STEP_MS = 40L
    private val CLAUSE_SPLIT_REGEX = Regex("(?<=[،.;؛!؟\\n])\\s+")

    fun computeGain(
        elapsedMs: Long,
        totalDurationMs: Long,
        style: AudioCurveStyle
    ): Float {
        val elapsed = elapsedMs.coerceAtLeast(0L)
        return when (style) {
            AudioCurveStyle.DHIKR_SALAWAT -> computeDhikrGain(elapsed, totalDurationMs)
            AudioCurveStyle.ADHAN -> computeAdhanGain(elapsed, totalDurationMs)
        }
    }

    private fun computeDhikrGain(elapsedMs: Long, totalDurationMs: Long): Float {
        val duration = if (totalDurationMs > 0L) totalDurationMs else 3600L
        var attackMs = (duration * 0.28f).roundToLong().coerceIn(450L, 1800L)
        var releaseMs = (duration * 0.32f).roundToLong().coerceIn(550L, 2400L)
        val maxCombined = (duration * 0.88f).roundToLong().coerceAtLeast(200L)
        if (attackMs + releaseMs > maxCombined) {
            val scale = maxCombined.toFloat() / (attackMs + releaseMs).toFloat()
            attackMs = (attackMs * scale).roundToLong().coerceAtLeast(100L)
            releaseMs = (releaseMs * scale).roundToLong().coerceAtLeast(100L)
        }

        val attackGain = if (elapsedMs < attackMs) {
            val u = (elapsedMs.toFloat() / attackMs.toFloat()).coerceIn(0f, 1f)
            START_FLOOR_GAIN + (1f - START_FLOOR_GAIN) * cosineEase(u)
        } else {
            1f
        }

        val releaseGain = if (totalDurationMs > 0L && elapsedMs > duration - releaseMs) {
            val remaining = (duration - elapsedMs).coerceAtLeast(0L)
            val v = (remaining.toFloat() / releaseMs.toFloat()).coerceIn(0f, 1f)
            END_FLOOR_GAIN_DHIKR + (1f - END_FLOOR_GAIN_DHIKR) * cosineEase(v)
        } else {
            1f
        }

        return min(attackGain, releaseGain).coerceIn(START_FLOOR_GAIN, 1f)
    }

    private fun computeAdhanGain(elapsedMs: Long, totalDurationMs: Long): Float {
        if (totalDurationMs <= 0L) {
            val attackMs = 3200L
            return if (elapsedMs < attackMs) {
                val u = (elapsedMs.toFloat() / attackMs.toFloat()).coerceIn(0f, 1f)
                START_FLOOR_GAIN + (1f - START_FLOOR_GAIN) * cosineEase(u)
            } else {
                val wave = 0.90f + 0.10f * cos(2.0 * PI * (elapsedMs - attackMs) / 9500.0).toFloat()
                wave.coerceIn(0.78f, 1f)
            }
        }

        val duration = totalDurationMs.coerceAtLeast(400L)
        var attackMs = (duration * 0.14f).roundToLong().coerceIn(1100L, 4800L)
        var releaseMs = (duration * 0.16f).roundToLong().coerceIn(1300L, 5500L)
        val maxCombined = (duration * 0.86f).roundToLong().coerceAtLeast(200L)
        if (attackMs + releaseMs > maxCombined) {
            val scale = maxCombined.toFloat() / (attackMs + releaseMs).toFloat()
            attackMs = (attackMs * scale).roundToLong().coerceAtLeast(100L)
            releaseMs = (releaseMs * scale).roundToLong().coerceAtLeast(100L)
        }

        val attackGain = if (elapsedMs < attackMs) {
            val u = (elapsedMs.toFloat() / attackMs.toFloat()).coerceIn(0f, 1f)
            START_FLOOR_GAIN + (1f - START_FLOOR_GAIN) * cosineEase(u)
        } else {
            1f
        }

        val releaseGain = if (elapsedMs > duration - releaseMs) {
            val remaining = (duration - elapsedMs).coerceAtLeast(0L)
            val v = (remaining.toFloat() / releaseMs.toFloat()).coerceIn(0f, 1f)
            END_FLOOR_GAIN_ADHAN + (1f - END_FLOOR_GAIN_ADHAN) * cosineEase(v)
        } else {
            1f
        }

        val baseEnv = min(attackGain, releaseGain)
        if (duration <= 16_000L) {
            return baseEnv.coerceIn(START_FLOOR_GAIN, 1f)
        }

        val transitionMs = 2000f
        val inBody = ((elapsedMs - attackMs).toFloat() / transitionMs).coerceIn(0f, 1f)
        val outBody = (((duration - releaseMs) - elapsedMs).toFloat() / transitionMs).coerceIn(0f, 1f)
        val breathDepth = cosineEase(inBody) * cosineEase(outBody)
        val dip = 0.5f - 0.5f * cos(2.0 * PI * (elapsedMs - attackMs) / 9500.0).toFloat()
        val modulated = baseEnv * (1f - 0.18f * breathDepth * dip)
        return modulated.coerceIn(START_FLOOR_GAIN, 1f)
    }

    fun enhancerGainForEnvelope(envelopeGain: Float, peakGainMb: Int): Int {
        if (peakGainMb <= 0) return 0
        val normalized = ((envelopeGain - 0.30f) / 0.70f).coerceIn(0f, 1f)
        return (peakGainMb * cosineEase(normalized)).roundToInt()
    }

    fun applyInitialEnvelope(
        player: MediaPlayer,
        enhancer: LoudnessEnhancer? = null
    ) {
        runCatching { player.setVolume(START_FLOOR_GAIN, START_FLOOR_GAIN) }
        runCatching { enhancer?.setTargetGain(0) }
    }

    fun launchMediaPlayerCurve(
        scope: CoroutineScope,
        player: MediaPlayer,
        style: AudioCurveStyle,
        enhancer: LoudnessEnhancer? = null,
        peakGainMb: Int = 0
    ): Job {
        applyInitialEnvelope(player, enhancer)
        return scope.launch(Dispatchers.Main) {
            var waitedForStartMs = 0L
            while (isActive) {
                val playing = runCatching { player.isPlaying }.getOrDefault(false)
                if (!playing) {
                    if (waitedForStartMs < 450L) {
                        delay(25L)
                        waitedForStartMs += 25L
                        continue
                    }
                    break
                }
                val posMs = runCatching { player.currentPosition.toLong() }.getOrDefault(0L)
                val durMs = runCatching { player.duration.toLong() }.getOrDefault(-1L)
                val gain = computeGain(posMs, durMs, style)
                val setOk = runCatching {
                    player.setVolume(gain, gain)
                    if (enhancer != null && peakGainMb > 0) {
                        enhancer.setTargetGain(enhancerGainForEnvelope(gain, peakGainMb))
                    }
                }.isSuccess
                if (!setOk) break
                delay(FRAME_STEP_MS)
            }
        }
    }

    /**
     * Shapes multi-clause TTS alerts/dhikr when fallback direct TTS speech is used,
     * easing in softly, peaking on middle clauses, and tapering softly on the closing clause.
     */
    fun buildClauseCurveSegments(rawText: String): List<TtsCurveClause> {
        val cleaned = rawText.trim()
        if (cleaned.isEmpty()) return emptyList()
        val parts = cleaned.split(CLAUSE_SPLIT_REGEX)
            .map { it.trim() }
            .filter { it.isNotEmpty() }

        if (parts.size <= 1) {
            return listOf(
                TtsCurveClause(
                    text = cleaned,
                    volume = 0.88f,
                    pitchMultiplier = 1.0f,
                    rateMultiplier = 0.96f
                )
            )
        }

        val lastIdx = parts.lastIndex
        return parts.mapIndexed { idx, clause ->
            val progress = idx.toFloat() / lastIdx.toFloat()
            val arc = kotlin.math.sin(PI * progress).toFloat().coerceIn(0f, 1f)
            val volume = (0.46f + 0.54f * arc).coerceIn(0.45f, 1.0f)
            val pitchMult = (0.93f + 0.11f * arc).coerceIn(0.90f, 1.06f)
            val rateMult = (0.92f + 0.08f * arc).coerceIn(0.88f, 1.02f)
            TtsCurveClause(
                text = clause,
                volume = volume,
                pitchMultiplier = pitchMult,
                rateMultiplier = rateMult
            )
        }
    }

    private fun cosineEase(t: Float): Float {
        val clamped = t.coerceIn(0f, 1f)
        return (0.5f * (1f - cos(PI * clamped).toFloat())).coerceIn(0f, 1f)
    }
}

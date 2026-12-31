package com.example

import com.example.audio.AudioCurveStyle
import com.example.audio.AudioEnvelopeController
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AudioEnvelopeCurveTest {

    @Test
    fun `dhikr salawat curve starts softly rises to full peak and tapers smoothly down`() {
        val duration = 4_000L
        val start = AudioEnvelopeController.computeGain(0L, duration, AudioCurveStyle.DHIKR_SALAWAT)
        val rising = AudioEnvelopeController.computeGain(560L, duration, AudioCurveStyle.DHIKR_SALAWAT)
        val middle = AudioEnvelopeController.computeGain(2_000L, duration, AudioCurveStyle.DHIKR_SALAWAT)
        val tapering = AudioEnvelopeController.computeGain(3_360L, duration, AudioCurveStyle.DHIKR_SALAWAT)
        val end = AudioEnvelopeController.computeGain(duration, duration, AudioCurveStyle.DHIKR_SALAWAT)

        assertEquals(AudioEnvelopeController.START_FLOOR_GAIN, start, 0.01f)
        assertTrue("Expected rising gain ($rising) > start ($start)", rising > start)
        assertTrue("Expected rising gain ($rising) < peak ($middle)", rising < middle)
        assertEquals(1.0f, middle, 0.02f)
        assertTrue("Expected tapering gain ($tapering) < peak ($middle)", tapering < middle)
        assertTrue("Expected tapering gain ($tapering) > end ($end)", tapering > end)
        assertEquals(AudioEnvelopeController.END_FLOOR_GAIN_DHIKR, end, 0.01f)
    }

    @Test
    fun `adhan curve starts softly swells to full volume breathes in middle and fades out softly`() {
        val duration = 120_000L
        val start = AudioEnvelopeController.computeGain(0L, duration, AudioCurveStyle.ADHAN)
        val attackMid = AudioEnvelopeController.computeGain(2_400L, duration, AudioCurveStyle.ADHAN)
        val peakStart = AudioEnvelopeController.computeGain(5_000L, duration, AudioCurveStyle.ADHAN)
        val midBreath = AudioEnvelopeController.computeGain(40_000L, duration, AudioCurveStyle.ADHAN)
        val tail = AudioEnvelopeController.computeGain(117_500L, duration, AudioCurveStyle.ADHAN)
        val end = AudioEnvelopeController.computeGain(duration, duration, AudioCurveStyle.ADHAN)

        assertEquals(AudioEnvelopeController.START_FLOOR_GAIN, start, 0.01f)
        assertTrue(attackMid in (start + 0.1f)..0.95f)
        assertTrue(peakStart > 0.95f)
        assertTrue(midBreath in 0.78f..1.0f)
        assertTrue(tail in (end + 0.1f)..0.90f)
        assertEquals(AudioEnvelopeController.END_FLOOR_GAIN_ADHAN, end, 0.01f)
    }

    @Test
    fun `enhancer gain stays zero during gentle attack and swells at peak`() {
        assertEquals(0, AudioEnvelopeController.enhancerGainForEnvelope(0.14f, 1450))
        assertEquals(0, AudioEnvelopeController.enhancerGainForEnvelope(0.28f, 1450))
        val midEnhancer = AudioEnvelopeController.enhancerGainForEnvelope(0.65f, 1450)
        assertTrue(midEnhancer in 400..1100)
        assertEquals(1450, AudioEnvelopeController.enhancerGainForEnvelope(1.0f, 1450))
    }

    @Test
    fun `clause curve segments arc up in middle and soften at beginning and end`() {
        val text = "الله أكبر، الله أكبر، أشهد أن لا إله إلا الله، حي على الصلاة، لا إله إلا الله."
        val clauses = AudioEnvelopeController.buildClauseCurveSegments(text)
        assertTrue(clauses.size >= 4)
        assertTrue(clauses.first().volume < clauses[clauses.size / 2].volume)
        assertTrue(clauses.last().volume < clauses[clauses.size / 2].volume)
        assertTrue(clauses[clauses.size / 2].volume > 0.9f)
    }
}

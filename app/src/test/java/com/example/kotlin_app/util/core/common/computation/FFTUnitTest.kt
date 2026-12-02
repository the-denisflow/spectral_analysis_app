package com.example.kotlin_app.util.core.common.computation

import org.junit.Assert.assertEquals
import org.junit.Test
import kotlin.math.PI
import kotlin.math.roundToInt
import kotlin.math.sin

class FFTUnitTest {

    /** A pure sine wave of [frequency] Hz, as 16-bit samples like the microphone gives. */
    private fun sine(frequency: Double, sampleRate: Double, size: Int): ShortArray =
        ShortArray(size) { i ->
            (sin(2.0 * PI * frequency * i / sampleRate) * 0.8 * Short.MAX_VALUE).roundToInt().toShort()
        }

    @Test
    fun computeFFT_findsFrequencyExactlyOnABin() {
        // 50 Hz with fs = 1024 and n = 1024 falls exactly on bin 50.
        val spectrum = computeFFT(sine(50.0, 1024.0, 1024), 1024.0)

        assertEquals(50.0, findPeakFrequency(spectrum), 0.01)
    }

    @Test
    fun findPeakFrequency_1000HzBetweenTwoBins_isWithin1Hz() {
        // Same setup as the app: 44 100 Hz, 2048 samples -> bins every ~21.53 Hz.
        // 1000 Hz falls between bin 46 (990.5 Hz) and bin 47 (1012.1 Hz).
        val sampleRate = 44_100.0
        val calculator = FftCalculator(2048)

        val spectrum = calculator.compute(sine(1000.0, sampleRate, 2048), sampleRate)

        assertEquals(1000.0, findPeakFrequency(spectrum), 1.0)
    }

    @Test
    fun findPeakFrequency_variousFrequencies_areWithin1Hz() {
        val sampleRate = 44_100.0
        val calculator = FftCalculator(2048)

        for (frequency in listOf(220.0, 440.0, 1000.0, 2500.0, 5000.0)) {
            val spectrum = calculator.compute(sine(frequency, sampleRate, 2048), sampleRate)
            assertEquals("for $frequency Hz", frequency, findPeakFrequency(spectrum), 1.0)
        }
    }
}

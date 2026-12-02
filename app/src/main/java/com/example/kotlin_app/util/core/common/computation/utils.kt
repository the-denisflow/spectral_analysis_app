package com.example.kotlin_app.util.core.common.computation

import com.example.kotlin_app.domain.model.Spectrum
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.ln
import kotlin.math.log10
import kotlin.math.max

/**
 * One-off FFT. Creates a new calculator on every call, so it is slow:
 * for repeated frames, keep one [FftCalculator] and call [FftCalculator.compute] instead.
 */
fun computeFFT(input: ShortArray, samplingRate: Double): Spectrum =
    FftCalculator(input.size).compute(input, samplingRate)

/** Applies a Hann window to reduce spectral leakage. */
fun hannWindow(samples: ShortArray): DoubleArray {
    val n = samples.size
    return DoubleArray(n) { i ->
        val w = 0.5 * (1 - cos(2.0 * PI * i / (n - 1)))
        samples[i] / 32768.0 * w
    }
}

/**
 * Finds the peak frequency, with a precision better than one FFT bin.
 *
 * The FFT only gives values at fixed "boxes" (bins) every sampleRate / size Hz
 * (≈ 21.5 Hz for 44 100 Hz / 2048). A 1000 Hz tone falls between two boxes, so the
 * loudest box alone would say 990.5 Hz. Here we fit a parabola through the loudest box
 * and its two neighbours (on a log scale, which suits the Hann window) and take its top.
 */
fun findPeakFrequency(spectrum: Spectrum): Double {
    val mags = spectrum.magnitudes
    require(mags.size >= 3) { "Need at least 3 bins" }

    // 1. Loudest box. Skip box 0 (DC offset, not a real frequency) and the last box,
    //    so that both neighbours always exist.
    var k = 1
    for (i in 2 until mags.size - 1) {
        if (mags[i] > mags[k]) k = i
    }

    // 2. Log of the box and its two neighbours (+1e-12 avoids ln(0) = -infinity).
    val left = ln(mags[k - 1] + 1e-12)
    val center = ln(mags[k] + 1e-12)
    val right = ln(mags[k + 1] + 1e-12)

    // 3. Top of the parabola through the 3 points: a shift between -0.5 and +0.5 box.
    val denominator = left - 2 * center + right
    val shift = if (denominator != 0.0) 0.5 * (left - right) / denominator else 0.0

    // 4. Position (k + shift) converted to Hz.
    val binWidth = spectrum.frequencies[1] - spectrum.frequencies[0]
    return (k + shift) * binWidth
}
/**
 * Converts FFT magnitudes to decibels, for display.
 *
 * 0 dB = a full-scale sine wave. With a Hann window, such a sine gives a magnitude of
 * fftSize / 4 (fftSize / 2 for the FFT, × 0.5 for the window), so we divide by that.
 * Quieter sounds are negative (e.g. -40 dB), and everything below [floorDb] is clamped to it.
 */
fun magnitudesToDb(magnitudes: List<Double>, fftSize: Int, floorDb: Float = -100f): FloatArray {
    val fullScale = fftSize / 4.0
    return FloatArray(magnitudes.size) { i ->
        val relative = magnitudes[i] / fullScale
        if (relative <= 0.0) floorDb else max(floorDb, (20 * log10(relative)).toFloat())
    }
}

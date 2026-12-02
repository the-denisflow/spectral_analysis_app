package com.example.kotlin_app.util.core.common.computation

import com.example.kotlin_app.domain.model.Spectrum
import org.jtransforms.fft.DoubleFFT_1D
import kotlin.math.sqrt

/**
 * Computes the FFT of audio frames of a fixed [size].
 *
 * The JTransforms calculator ([DoubleFFT_1D]) prepares internal tables when it is created.
 * Those tables only depend on [size], so we create it ONCE here and reuse it for every frame,
 * instead of creating a new one every 46 ms.
 *
 * Not thread-safe: use one instance per flow / thread.
 */
class FftCalculator(private val size: Int) {

    init {
        require(size > 1 && size % 128 == 0) { "Input size must be a multiple of 128" }
    }

    private val fft = DoubleFFT_1D(size.toLong())

    fun compute(input: ShortArray, samplingRate: Double): Spectrum {
        require(input.size == size) { "Expected $size samples, got ${input.size}" }

        val windowedInput = hannWindow(input)
        fft.realForward(windowedInput)

        val mags = ArrayList<Double>()

        for (k in 0 until size / 2) {
            val re = windowedInput[2 * k]
            val im = windowedInput[2 * k + 1]
            val mag = sqrt(re * re + im * im)
            mags.add(mag)
        }

        val frequencies = (0 until size / 2).map { it * samplingRate / size }.toDoubleArray()

        return Spectrum(mags, frequencies)
    }
}

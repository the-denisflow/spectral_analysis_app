package com.example.kotlin_app.presentation.fft_spectrum.state

data class FrequencyUiState(
    val isRecording: Boolean = false,
    val frequecy: Double? = null,
    val error: String? = null,
    /** Loudness of each FFT bin in dB (0 dB = full scale), or null before the first frame. */
    val spectrumDb: FloatArray? = null,
    /** Width of one FFT bin in Hz (bin k is at k * binWidthHz). */
    val binWidthHz: Double = 0.0,
)

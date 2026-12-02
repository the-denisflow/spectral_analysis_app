package com.example.kotlin_app.presentation.fft_spectrum.viewmodel

import androidx.lifecycle.viewModelScope
import com.example.kotlin_app.data.datasource.audio.AudioRecorderImpl
import com.example.kotlin_app.util.core.common.resource.RecordResource
import com.example.kotlin_app.domain.repository.MicBufferRepository
import com.example.kotlin_app.presentation.fft_spectrum.state.FrequencyUiState
import com.example.kotlin_app.util.core.common.computation.FftCalculator
import com.example.kotlin_app.util.core.common.computation.findPeakFrequency
import com.example.kotlin_app.util.core.common.computation.magnitudesToDb
import com.example.kotlin_app.util.core.logging.Logger
import com.example.kotlin_app.util.core.perf.PerfStats
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.filterIsInstance
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.withContext
import javax.inject.Inject

@HiltViewModel
class FftTransformViewModelImpl @Inject constructor(
    private val micBufferRepository: MicBufferRepository,
    logger: Logger,
) : FftTransformViewModel() {
    private val _isRecording = MutableStateFlow<Boolean>(false)
    private val _uiState = MutableStateFlow<FrequencyUiState>(FrequencyUiState())
    override val uiState: StateFlow<FrequencyUiState> = _uiState.asStateFlow()
    private val perf = PerfStats(logger)
    private val fftCalculator = FftCalculator(AudioRecorderImpl.sampleSize)

    init {
        getTransformedData()
    }

    private fun getTransformedData() {
        // todo implement the fft transform in use case
        micBufferRepository.getMicBuffer()
            .filterIsInstance<RecordResource.Success>()
            .map { it.data }
            .map { data ->
                withContext(Dispatchers.IO) {
                    val t0 = System.nanoTime()
                    val spectrum = fftCalculator.compute(data, AudioRecorderImpl.sampleRate.toDouble())
                    perf.addFft(System.nanoTime() - t0)
                    // Converted here, off the main thread, so the UI only has to draw it.
                    val spectrumDb = magnitudesToDb(spectrum.magnitudes, AudioRecorderImpl.sampleSize)
                    spectrum to spectrumDb
                }
            }
            .onEach { (spectrum, spectrumDb) ->
                val t0 = System.nanoTime()
                val peak = findPeakFrequency(spectrum)
                perf.addPeak(System.nanoTime() - t0)

                _uiState.value = FrequencyUiState(
                    isRecording = true,
                    frequecy = peak,
                    spectrumDb = spectrumDb,
                    binWidthHz = spectrum.frequencies[1] - spectrum.frequencies[0],
                )
                perf.frameDone()
            }
            .launchIn(viewModelScope)
    }

    override fun toggleRecordingState() {
        _isRecording.update {
            !it
        }

        micBufferRepository.isRecording.value = _isRecording.value

        _uiState.update {
            it.copy(isRecording = _isRecording.value)
        }
    }
}
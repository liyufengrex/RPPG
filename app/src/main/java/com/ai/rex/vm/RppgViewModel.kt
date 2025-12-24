package com.ai.rex.vm

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ai.rex.utils.RppgProcessor
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class RppgUiState(
    val heartRate: String = "--",
    val respirationRate: String = "--",
    val hrv: String = "--",
    val progress: Float = 0f,
    val isRunning: Boolean = false,
    val faceDetected: Boolean = false,
    val signalData: List<Float> = emptyList() // For Chart
)

class RppgViewModel : ViewModel() {
    private val _uiState = MutableStateFlow(RppgUiState())
    val uiState = _uiState.asStateFlow()

    private val processor = RppgProcessor()

    fun onFaceDetected(isDetected: Boolean) {
        _uiState.update { it.copy(faceDetected = isDetected) }
    }

    fun addRgbSample(r: Float, g: Float, b: Float) {
        if (_uiState.value.isRunning) {
            processor.addSample(r, g, b)

            // Calculate progress
            val progress = processor.getProgress()

            // Process every X frames or just let the UI observe state
            val result = processor.process()

            _uiState.update { state ->
                val newProgress = progress
                val isFinished = newProgress >= 1.0f

                state.copy(
                    progress = newProgress,
                    heartRate = result?.heartRate?.let { "%.0f".format(it) } ?: state.heartRate,
                    respirationRate = result?.respirationRate?.let { "%.0f".format(it) } ?: state.respirationRate,
                    hrv = result?.hrv?.let { "%.0f".format(it) } ?: state.hrv,
                    signalData = result?.bvpSignal?.map { it.toFloat() } ?: state.signalData,
                    isRunning = if (isFinished) false else state.isRunning // Auto-stop
                )
            }
        }
    }

    fun toggleMeasurement() {
        val currentState = _uiState.value.isRunning
        if (currentState) {
            // Stop
            _uiState.update { it.copy(isRunning = false) }
        } else {
            // Start
            processor.clear()
            _uiState.update {
                it.copy(
                    isRunning = true,
                    progress = 0f,
                    heartRate = "--",
                    respirationRate = "--",
                    hrv = "--",
                    signalData = emptyList()
                )
            }
        }
    }
}

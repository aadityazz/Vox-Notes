package com.example.learnign.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.learnign.audio.AudioRecorder.AudioRecorder
import com.example.learnign.repository.RecorderRepository
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

class AudioRecorderViewModel (
    private val audioRecorder : AudioRecorder,
    private val recorderRepository: RecorderRepository
) : ViewModel() {

    private var elapsedSeconds = 0
    private var timerJob: Job? = null

    sealed class RecorderState {
        object Idle : RecorderState()
        object Recording : RecorderState()
        object StopRecording : RecorderState()
        object PauseRecording : RecorderState()
        object ResumeRecording : RecorderState()
    }

    private val _state = MutableStateFlow<RecorderState>(RecorderState.Idle)
    val state = _state.asStateFlow()

    private val _recordedFiles = MutableStateFlow<List<String>>(emptyList())
    val recordedFiles = _recordedFiles.asStateFlow()

    private val _timer = MutableStateFlow<String>("00:00")
    val timer = _timer.asStateFlow()

    // Preserve the last recording duration when the recorder is stopped
    private val _lastDuration = MutableStateFlow<String?>(null)
    val lastDuration = _lastDuration.asStateFlow()

    private val _imageUploadStatus = MutableStateFlow<String?>(null)
    val imageUploadStatus = _imageUploadStatus.asStateFlow()

    private val _imageDBStatus = MutableStateFlow<String?>(null)
    val imageDBStatus = _imageDBStatus.asStateFlow()

    fun startTimer() {
        elapsedSeconds = 0

        timerJob = viewModelScope.launch {
            while (isActive) {
                delay(1000)

                if (_state.value is RecorderState.Recording ||
                    _state.value is RecorderState.ResumeRecording) {
                    elapsedSeconds++

                    val minutes = elapsedSeconds / 60
                    val seconds = elapsedSeconds % 60

                    val formattedTime = String.format("%02d:%02d", minutes, seconds)
                    _timer.value = formattedTime

                }
            }
        }
    }

    fun saveRecording(uid : String,
                      recordingName : String,
                      lastRecordedFile : String,
                      duration: String,
                      date: String){
        viewModelScope.launch {
            _imageUploadStatus.value = "Uploading recording..."
            _imageDBStatus.value = null

            val uploadedRecording = recorderRepository.uploadRecordings(uid, lastRecordedFile)
            uploadedRecording.onSuccess{ recordUrl ->
                _imageUploadStatus.value = "Upload complete"
                _imageDBStatus.value = "Saving to database..."


                val addRecording = recorderRepository.addRecording(uid, recordingName, recordUrl, duration, date)
                addRecording.onSuccess {
                    _imageDBStatus.value = "Saved successfully"
                }
                addRecording.onFailure { error ->
                    _imageDBStatus.value = "Failed to save: ${error.message}"
                }
            }
            uploadedRecording.onFailure { error ->
                _imageUploadStatus.value = "Upload failed: ${error.message}"
                _imageDBStatus.value = null
            }
        }
    }

    fun resetStatusMessages(){
        _imageUploadStatus.value = null
        _imageDBStatus.value = null
    }

    fun pauseTimer(){
//        timerJob?.cancel()
    }

    fun resumeTimer() {
//        timerJob?.start()
    }

    fun stopTimer(){
        timerJob?.cancel()
        timerJob = null
        elapsedSeconds = 0

        _timer.value = "00:00"
    }

    fun startRecording() {
        audioRecorder.startRecording()
        _state.value = RecorderState.Recording
        startTimer()
    }

    fun stopRecording() {
        val file = audioRecorder.stopRecording()
        _recordedFiles.value = _recordedFiles.value.toMutableList().apply { add(file) }
        _state.value = RecorderState.StopRecording
        // capture the final duration before we reset the timer
        _lastDuration.value = _timer.value
        stopTimer()
    }

    fun resumeRecording() {
        audioRecorder.resumeRecording()
        _state.value = RecorderState.ResumeRecording
        resumeTimer()
    }

    fun pauseRecording() {
        audioRecorder.pauseRecording()
        _state.value = RecorderState.PauseRecording
        pauseTimer()
    }

    // Clear preserved last duration after UI handled it (optional)
    fun clearLastDuration() {
        _lastDuration.value = null
    }
}
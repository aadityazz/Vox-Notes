package com.example.learnign.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.example.learnign.audio.AudioRecorder.AudioRecorder
import com.example.learnign.repository.RecorderRepository

class MainViewModelFactory (
    private val audioRecorder: AudioRecorder,
    private val recorderRepository: RecorderRepository
) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if(modelClass.isAssignableFrom(AudioRecorderViewModel::class.java)){
            return AudioRecorderViewModel(audioRecorder, recorderRepository) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}
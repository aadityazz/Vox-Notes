package com.example.learnign.viewmodel

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.example.learnign.data.PreferenceManager
import com.example.learnign.repository.RecorderRepository

class AudioFragmentViewModelFactory (
    private val RecordingRespository: RecorderRepository,
    private val preferenceManager: PreferenceManager,
    private val context: Context
) : ViewModelProvider.Factory {

    override fun <T: ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(AudioFragmentViewModel::class.java)) {
            return AudioFragmentViewModel(RecordingRespository, preferenceManager, context) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }

}
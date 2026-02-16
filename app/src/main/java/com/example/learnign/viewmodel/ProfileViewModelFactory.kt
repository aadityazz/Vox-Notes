package com.example.learnign.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.example.learnign.repository.AuthRepository
import com.example.learnign.repository.RecorderRepository
import com.example.learnign.repository.UserRepository

class ProfileViewModelFactory(
    private val userRepository: UserRepository,
    private val recordingRepository: RecorderRepository
) : ViewModelProvider.Factory {

    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(ProfileViewModel::class.java)) {
            return ProfileViewModel(userRepository, recordingRepository) as T
        }

        throw IllegalArgumentException("Unknown ViewModel class")
    }
}
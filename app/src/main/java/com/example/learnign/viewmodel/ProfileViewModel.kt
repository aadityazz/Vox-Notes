package com.example.learnign.viewmodel

import android.net.Uri
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.learnign.data.PreferenceManager
import com.example.learnign.model.UserDetails
import com.example.learnign.repository.AuthRepository
import com.example.learnign.repository.RecorderRepository
import com.example.learnign.repository.UserRepository
import kotlinx.coroutines.launch
import java.security.PrivateKey

class ProfileViewModel (
    private val userRepository: UserRepository,
    private val recorderRepository: RecorderRepository
) : ViewModel() {

    private val _userDetails = MutableLiveData<UserDetails?>()
    val userDetails : LiveData<UserDetails?> = _userDetails

    private val _numberOfUploads = MutableLiveData<Int>()
    val numberOfUploads : LiveData<Int> = _numberOfUploads

    fun getUserDetails(uid : String) {
        viewModelScope.launch {
            val res = userRepository.getUserDetails(uid)
            val numberOfUploads = recorderRepository.getNumberOfRecordings(uid)

            res.onSuccess {
                _userDetails.value = it
            }
            res.onFailure {
                _userDetails.value = null
            }

            numberOfUploads.onSuccess {
                _numberOfUploads.value = it
            }
            numberOfUploads.onFailure {
                _numberOfUploads.value = 0
            }
        }
    }
}
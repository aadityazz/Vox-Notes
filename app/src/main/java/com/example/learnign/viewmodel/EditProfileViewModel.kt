package com.example.learnign.viewmodel

import android.net.Uri
import android.widget.Toast
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.learnign.model.UserDetails
import com.example.learnign.repository.AuthRepository
import com.example.learnign.repository.UserRepository
import com.example.learnign.ui.editprofile.EditProfileActivity
import kotlinx.coroutines.launch

class EditProfileViewModel (
    private val userRepository: UserRepository,
    private val authRepository: AuthRepository
) : ViewModel() {

    private val _userDetails = MutableLiveData<UserDetails?>()
    val userDetails : LiveData<UserDetails?> = _userDetails

    private val _userImageUrl = MutableLiveData<Unit?>()
    val userImageUrl : LiveData<Unit?> = _userImageUrl

    private val _userName = MutableLiveData<Unit?>()
    val userName : LiveData<Unit?> = _userName

    private val _userEmail = MutableLiveData<Unit?>()
    val userEmail : LiveData<Unit?> = _userEmail

    private val _userPassword = MutableLiveData<Unit?>()
    val userPassword : LiveData<Unit?> = _userPassword

    fun getUserDetails(uid : String) {
        viewModelScope.launch {
            val res = userRepository.getUserDetails(uid)
            res.onSuccess {
                _userDetails.value = it
            }
            res.onFailure {
                _userDetails.value = null
            }
        }
    }

    fun uploadProfileImage(uid: String, uri: Uri) {
         viewModelScope.launch {
             val uploadResult = userRepository.uploadProfileImage(uid, uri)
             uploadResult.onSuccess { imageUrl ->
                 val updateImageResult = userRepository.updateProfileImage(uid, imageUrl)
                 updateImageResult.onSuccess {
                     _userImageUrl.value = Unit
                 }
                 updateImageResult.onFailure {
                     _userImageUrl.value = null
                 }
             }
             uploadResult.onFailure {
                 _userImageUrl.value = null
             }
         }
    }

    fun updateUserName(uid: String, name: String){
        viewModelScope.launch {
            val res = userRepository.updateUserName(uid, name)
            res.onSuccess {
                _userName.value = Unit
            }
            res.onFailure {
                _userName.value = null
            }
        }
    }

    fun updateUserEmail(uid: String, email: String){
        viewModelScope.launch {
            val res = userRepository.updateUserEmail(uid, email)
            res.onSuccess {
                _userEmail.value = Unit
            }
            res.onFailure {
                _userEmail.value = null
            }
        }
    }

    fun updateUserPassword(uid: String, password: String){
        viewModelScope.launch {
            val res = authRepository.updatePassword(uid, password)
            res.onSuccess {
                val resAuth = userRepository.updatePassword(uid, password)
                resAuth.onSuccess {
                    _userPassword.value = Unit
                }
                resAuth.onFailure {
                    _userPassword.value = null
                }
            }
            res.onFailure {
                _userPassword.value = null
            }
        }
    }



}

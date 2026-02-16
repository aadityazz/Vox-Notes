package com.example.learnign.viewmodel

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.learnign.repository.AuthRepository
import com.example.learnign.repository.UserRepository
import com.google.firebase.auth.FirebaseUser
import kotlinx.coroutines.launch

class SignInViewModel(
    private val authRepository: AuthRepository
) : ViewModel() {

    private val _user = MutableLiveData<FirebaseUser?>()
    val user : LiveData<FirebaseUser?> = _user

    private val _error = MutableLiveData<String?>()
    val error : LiveData<String?> = _error

    private val _email = MutableLiveData<String>()
    val email : LiveData<String> = _email

    private val _password = MutableLiveData<String>()
    val password : LiveData<String> = _password

    fun signIn(email: String, password: String) {
        _email.value = email
        _password.value = password

        viewModelScope.launch {
            val res = authRepository.signIn(email, password)
            res.onSuccess{ firebaseUser ->
                _user.value = firebaseUser
            }
            res.onFailure { e ->
                _error.value = e.message.toString()
            }
        }
    }
}

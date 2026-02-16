package com.example.learnign.viewmodel

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.learnign.repository.AuthRepository
import com.example.learnign.repository.UserRepository
import com.google.firebase.auth.FirebaseUser
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch

class SignUpViewModel(
    private val authRepository: AuthRepository,
    private val userRepository: UserRepository
) : ViewModel() {

    private val _user = MutableLiveData<FirebaseUser>()
    val user: LiveData<FirebaseUser> = _user

    private val _userCreated = MutableLiveData<Unit>()
    val userCreated: LiveData<Unit> = _userCreated

    private val _error = MutableLiveData<String?>()
    val error: LiveData<String?> = _error

    private val _name = MutableLiveData<String>()
    val name: LiveData<String> = _name

    private val _password = MutableLiveData<String>()
    val password: LiveData<String> = _password

    private val _email = MutableLiveData<String>()
    val email : LiveData<String> = _email

    fun signUp(name: String, email: String, password: String){
        _name.value = name
        _email.value = email
        _password.value = password

        viewModelScope.launch {
            val res = authRepository.signUp(name, email, password)
            res.onSuccess { firebaseUser ->
                _user.value = firebaseUser

                val userRes = userRepository.createUser(firebaseUser.uid.toString(), name, email)
                userRes.onSuccess {
                    _userCreated.value = Unit
                }
                userRes.onFailure { e ->
                    _error.value = e.message.toString()
                }
            }
            res.onFailure { e ->
                _error.value = e.message.toString()
            }
        }
    }
}

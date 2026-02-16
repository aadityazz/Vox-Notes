package com.example.learnign.repository

import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import kotlinx.coroutines.suspendCancellableCoroutine

class AuthRepository {
    private val auth : FirebaseAuth = FirebaseAuth.getInstance()

    suspend fun signUp(name: String, email : String, password : String) : Result<FirebaseUser> =
        suspendCancellableCoroutine { cont->
            auth.createUserWithEmailAndPassword(email, password)
                .addOnCompleteListener { task ->
                    if(task.isSuccessful){
                        cont.resume(Result.success(auth.currentUser!!), null)
                    } else {
                        cont.resume(Result.failure(task.exception!!), null)
                    }
                }
        }

    suspend fun signIn(email : String, password : String) : Result<FirebaseUser> =
        suspendCancellableCoroutine { cont ->
            auth.signInWithEmailAndPassword(email, password)
                .addOnCompleteListener { task ->
                    if (task.isSuccessful) {
                        cont.resume(Result.success(auth.currentUser!!), null)
                    } else {
                        cont.resume(Result.failure(task.exception!!), null)
                    }
                }
        }

    suspend fun updatePassword(uid : String, password : String) : Result<Unit> =
        suspendCancellableCoroutine { cont ->
            val currentUser = auth.currentUser
            if (currentUser == null) {
                cont.resume(Result.failure(Exception("No user is currently signed in")), null)
                return@suspendCancellableCoroutine
            }

            currentUser.updatePassword(password)
                .addOnCompleteListener { task ->
                    if (task.isSuccessful) {
                        cont.resume(Result.success(Unit), null)
                    } else {
                        val exception = task.exception ?: Exception("Unknown error updating password")
                        cont.resume(Result.failure(exception), null)
                    }
                }
        }

}
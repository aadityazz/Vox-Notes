package com.example.learnign.repository

import android.net.Uri
import com.cloudinary.android.MediaManager
import com.cloudinary.android.callback.ErrorInfo
import com.cloudinary.android.callback.UploadCallback
import com.example.learnign.model.UserDetails
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import kotlin.jvm.java

class UserRepository {
    private val userDB : FirebaseFirestore = FirebaseFirestore.getInstance()

    suspend fun createUser(uid : String, name : String, email : String): Result<Unit> {
        val user = hashMapOf(
            "uid" to uid,
            "name" to name,
            "email" to email,
            "createdAt" to System.currentTimeMillis()
        )
        return try{
            userDB.collection("user").document(uid).set(user).await()
            Result.success(Unit)
        } catch (e : Exception){
            Result.failure(e)
        }
    }

    suspend fun getUserDetails(uid : String) : Result<UserDetails>{
        return try {
            val snapshot = userDB.collection("user").document(uid).get().await()
            val userDetails = snapshot.toObject(UserDetails::class.java)
            Result.success(userDetails!!)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun uploadProfileImage(uid: String, imageUri: Uri): Result<String> = withContext(Dispatchers.IO) {


         try {
             suspendCancellableCoroutine { res ->   // Convert callback-based async code into a suspend function

                 MediaManager.get().upload(imageUri)
                     .option("resource_type", "image")
                     .option("folder", "profile_images")
                     .callback(object : UploadCallback {

                         override fun onSuccess(requestId: String?, resultData: Map<*, *>?) {
                             val result_url = resultData?.get("secure_url")
                             if(result_url != null){
                                 res.resume(Result.success(result_url.toString()), null)
                             }
                         }

                         override fun onError(requestId: String?, error: ErrorInfo?) {
                             res.resume(Result.failure(Exception(error?.description)), null)
                         }

                         override fun onStart(requestId: String?) {}
                         override fun onProgress(requestId: String?, bytes: Long, totalBytes: Long) {}
                         override fun onReschedule(requestId: String?, error: ErrorInfo?) {}
                     })
                     .dispatch()
             }

        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun updateProfileImage(uid: String, imageUrl: String): Result<Unit> {
        return try {
            userDB.collection("user").document(uid)
                .update("profileImage", imageUrl).await()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun updateUserName(uid: String, name: String): Result<Unit> {
        return try {
            userDB.collection("user").document(uid)
                .update("name", name).await()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun updateUserEmail(uid: String, email: String): Result<Unit> {
        return try {
            userDB.collection("user").document(uid)
                .update("email", email).await()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun updatePassword(uid: String, password: String): Result<Unit> {
        return try {
            userDB.collection("user").document(uid)
                .update("password", password).await()
            Result.success(Unit)
        } catch (e: Exception){
            Result.failure(e)
        }
    }

    suspend fun updateProfile(uid: String, name: String, email: String): Result<Unit> {
        return try {
            val updates = hashMapOf<String, Any>(
                "name" to name,
                "email" to email
            )
            userDB.collection("user").document(uid)
                .update(updates).await()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
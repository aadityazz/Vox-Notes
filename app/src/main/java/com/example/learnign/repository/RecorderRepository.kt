package com.example.learnign.repository

import com.cloudinary.android.MediaManager
import com.cloudinary.android.callback.ErrorInfo
import com.cloudinary.android.callback.UploadCallback
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import android.util.Log
import com.example.learnign.model.Recordings
import java.net.URI

class RecorderRepository {
    private val recorderDB : FirebaseFirestore = FirebaseFirestore.getInstance()

    suspend fun addRecording(uid : String, title : String, recording: String, duration: String, date: String): Result<Unit> {

        val rid = recorderDB.collection("recordings").document().id

        val recording = hashMapOf(
            "uid" to uid,
            "rid" to rid,
            "title" to title,
            "recording" to recording,
            "duration" to duration,
            "date" to date
        )

        return try {
            recorderDB.collection("recordings").document(rid)
                .set(recording).await()
            Result.success(Unit)
        } catch (e : Exception){
            Result.failure(e)
        }
    }

    suspend fun deleteUploadedRecording(uid: String, recordingUrl: String): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            val publicId = extractCloudinaryPublicId(recordingUrl) ?: recordingUrl

            val res = MediaManager.get().cloudinary.uploader().destroy(
                publicId,
                mapOf("resource_type" to "video")
            )

            var resultValue = res["result"]?.toString()
            if(resultValue == "ok") {
                Log.d("RecorderRepository", "Successfully deleted recording from Cloudinary: $recordingUrl (public_id=$publicId)")
                return@withContext Result.success(Unit)
            }

            if (resultValue?.contains("not found", ignoreCase = true) == true) {
                try {
                    val filename = publicId.substringAfterLast('/', publicId)
                    val filenameWithoutExt = filename.substringBeforeLast('.', filename)
                    val fallbackPublicId = "recordings/$uid/$filenameWithoutExt"
                    val res2 = MediaManager.get().cloudinary.uploader().destroy(
                        fallbackPublicId,
                        mapOf("resource_type" to "video")
                    )
                    val resultValue2 = res2["result"]?.toString()
                    if (resultValue2 == "ok") {
                        Log.d("RecorderRepository", "Successfully deleted recording from Cloudinary with fallback public_id: $fallbackPublicId for url=$recordingUrl")
                        return@withContext Result.success(Unit)
                    } else {
                        Log.d("RecorderRepository", "Fallback delete also failed: $recordingUrl (fallback_public_id=$fallbackPublicId) result=$resultValue2")
                    }
                } catch (e: Exception) {
                    Log.d("RecorderRepository", "Fallback Cloudinary delete threw: $e")
                }
            }

            Log.d("RecorderRepository", "Un-successfully deleted recording from Cloudinary: $recordingUrl (public_id=$publicId) result=$resultValue")
            return@withContext Result.failure(Exception("Failed to delete recording from Cloudinary: $resultValue"))
        } catch (e: Exception) {
            Log.d("RecorderRepository", "Unsuccessfully deleted recording from Cloudinary: $e")
            Result.failure(e)
        }
    }

    private fun extractCloudinaryPublicId(url: String?): String? {
        if (url.isNullOrBlank()) return null
        return try {
            val uri = URI(url)
            val segments = uri.path.split("/").filter { it.isNotBlank() }
            val uploadIdx = segments.indexOf("upload")
            if (uploadIdx == -1) return null
            val after = segments.subList(uploadIdx + 1, segments.size)
            // Drop version segment if present (e.g., v123456789)
            val startIndex = if (after.isNotEmpty() && after[0].matches(Regex("^v\\d+$"))) 1 else 0
            val idSegments = after.subList(startIndex, after.size)
            if (idSegments.isEmpty()) return null
            val last = idSegments.last()
            val lastWithoutExt = last.substringBeforeLast('.', last)
            val finalSegments = if (idSegments.size == 1) listOf(lastWithoutExt) else idSegments.dropLast(1) + lastWithoutExt
            finalSegments.joinToString("/")
        } catch (e: Exception) {
            Log.d("RecorderRepository", "Failed to extract Cloudinary public_id from URL: $url - ${e.message}")
            null
        }
    }

    suspend fun uploadRecordings(uid: String, uri: String) : Result<String> = withContext(Dispatchers.IO) {

        try {
            val uploadedUrl = suspendCancellableCoroutine<String> { cont ->

                val request = MediaManager.get().upload(uri)
                    .option("resource_type", "video")
                    .option("folder", "recordings/$uid")
                    .callback(object : UploadCallback{
                        override fun onSuccess(requestId: String?, resultData: Map<*, *>?) {
                            val result_url = resultData?.get("secure_url")
                            if (result_url != null) {
                                cont.resumeWith(Result.success(result_url.toString()))
                            } else {
                                cont.resumeWith(Result.failure(Exception("No secure_url in upload result")))
                            }
                        }

                        override fun onError(requestId: String?, error: ErrorInfo?) {
                            cont.resumeWith(Result.failure(Exception(error?.description)))
                        }

                        override fun onStart(requestId: String?) {}
                        override fun onProgress(requestId: String?, bytes: Long, totalBytes: Long) {}
                        override fun onReschedule(requestId: String?, error: ErrorInfo?) {}
                    })

                request.dispatch()

                cont.invokeOnCancellation {
                    try {
                    } catch (_: Exception) {
                    }
                }
            }

            Result.success(uploadedUrl)

        } catch (e: Exception){
            Result.failure(e)
        }
    }

    suspend fun getNumberOfRecordings(uid: String) : Result<Int> {
        return try {
            val snapshot = recorderDB.collection("recordings").whereEqualTo("uid", uid.toString()).get().await()
            Result.success(snapshot.size())
        } catch (e: Exception) {
            Log.e("RecorderRepository", "Error fetching number of recordings: ${e.message}")
            Result.failure(e)
        }
    }

    suspend fun getRecordings(uid: String) : List<Recordings> {
        try {
            val recordings = mutableListOf<Recordings>()
            val snapshot = recorderDB.collection("recordings").whereEqualTo("uid", uid.toString()).get().await()
            for (doc in snapshot.documents) {
                // Manually extract fields to handle mixed types in Firestore documents
                val map = doc.data
                if (map != null) {
                    val ridValue = map["rid"]?.toString() ?: doc.id
                    val uidValue = map["uid"]?.toString() ?: ""
                    val titleValue = map["title"]?.toString() ?: ""

                    val recordingValue = (map["recording"] ?: map["url"])?.toString() ?: ""

                    val durationRaw = map["duration"]
                    val durationValue = when (durationRaw) {
                        is Number -> durationRaw.toLong().toString()
                        else -> durationRaw?.toString() ?: ""
                    }

                    val dateRaw = map["date"]
                    val dateValue = when (dateRaw) {
                        is Number -> dateRaw.toLong().toString()
                        else -> dateRaw?.toString() ?: ""
                    }

                    val rec = Recordings(
                        uid = uidValue,
                        rid = ridValue,
                        title = titleValue,
                        recording = recordingValue,
                        duration = durationValue,
                        date = dateValue
                    )

                    recordings.add(rec)
                }
            }
            return recordings
        } catch (e: Exception) {
            Log.e("RecorderRepository", "Error fetching recordings: ${e.message}")
            return emptyList()
        }
    }

    suspend fun deleteRecording(uid: String, recording: Recordings) : Result<Unit> {
        try {
            val recordingUrl = recording.recording
            if (recordingUrl.isNotBlank()) {
                val cloudDeleteResult = deleteUploadedRecording(uid, recordingUrl)
                if (cloudDeleteResult.isFailure) {
                    return cloudDeleteResult
                }
            } else {
                Log.d("RecorderRepository", "No recording URL present; skipping Cloudinary deletion for rid=${recording.rid}")
            }

            recorderDB.collection("recordings").document(recording.rid.toString()).delete().await()
            return Result.success(Unit)
        } catch (e: Exception) {
            Log.e("RecorderRepository", "Error deleting recording: ${e.message}")
            return Result.failure(e)
        }
    }

}
package com.example.learnign.viewmodel

import android.content.Context
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.learnign.audio.AudioController.AudioController
import com.example.learnign.data.AppUtils
import com.example.learnign.data.PreferenceManager
import com.example.learnign.model.Recordings
import com.example.learnign.repository.RecorderRepository
import kotlinx.coroutines.launch

class AudioFragmentViewModel (
    private val RecordingRespository: RecorderRepository,
    private val preferenceManager: PreferenceManager,
    private val context: Context
) : ViewModel() {

    val uid : String = preferenceManager.getString(AppUtils.LOGGED_IN_UID, "").toString()

    val exo = AudioController(context)

    val _recordings = MutableLiveData<List<Recordings>>()
    val recordings : LiveData<List<Recordings>> = _recordings

    val _deleteStatus = MutableLiveData<Boolean>()
    val deleteStatus : LiveData<Boolean> = _deleteStatus

    val _playRecords = MutableLiveData<Recordings>()
    val playRecords : LiveData<Recordings> = _playRecords

    init {
        exo.connect(null)
    }

    fun getRecordings() {
        viewModelScope.launch{
            _recordings.value = RecordingRespository.getRecordings(uid)
        }
    }

    fun playRecording(recording: Recordings) {
        exo.play(recording.title, recording.recording.toString())
    }

    fun pauseRecording(recording: Recordings) {
        exo.pause()
    }


    fun deleteRecording(uid: String, recording: Recordings) {

        exo.stop()

        viewModelScope.launch {
            val deleteResult = RecordingRespository.deleteRecording(uid, recording)
            if(deleteResult.isSuccess){
                _deleteStatus.value = true
                getRecordings()
            } else {
                _deleteStatus.value = false
            }
        }
    }
}
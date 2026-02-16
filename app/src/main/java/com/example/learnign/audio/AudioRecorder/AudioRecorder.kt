package com.example.learnign.audio.AudioRecorder

import android.content.Context
import android.media.MediaRecorder
import android.os.Build
import java.io.File

class AudioRecorder(private val context: Context) {

    private lateinit var outputFile: String
    private var recorder: MediaRecorder? = null

    fun startRecording(){
        val file = File(context.getExternalFilesDir(null), "record_${System.currentTimeMillis()}.m4a")
        outputFile = file.absolutePath

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            recorder = MediaRecorder(context).apply {
                setAudioSource(MediaRecorder.AudioSource.MIC)
                setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
                setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
                setOutputFile(outputFile)
                prepare()
                start()
            }
        }

    }

    fun pauseRecording() {
        recorder?.apply {
            pause()
        }
    }

    fun resumeRecording() {
        recorder?.apply {
            resume()
        }
    }

    fun stopRecording() : String {
        recorder?.apply {
            stop()
            release()
        }
        recorder = null
        return outputFile
    }

}
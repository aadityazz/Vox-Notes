package com.example.learnign.ui.home

import android.Manifest
import android.annotation.SuppressLint
import android.content.pm.PackageManager
import android.os.Bundle
import android.util.Log
import androidx.fragment.app.Fragment
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.EditText
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import androidx.core.content.ContextCompat
import androidx.fragment.app.activityViewModels
import androidx.lifecycle.lifecycleScope
import com.example.learnign.R
import com.example.learnign.audio.AudioRecorder.AudioRecorder
import com.example.learnign.data.AppUtils
import com.example.learnign.data.PreferenceManager
import com.example.learnign.repository.RecorderRepository
import com.example.learnign.viewmodel.AudioRecorderViewModel
import com.example.learnign.viewmodel.MainViewModelFactory
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Date
import java.util.Locale

class RecorderFragment : Fragment() {

    private lateinit var etRecordingName : EditText
    private lateinit var tvTimer : TextView
    private lateinit var btnRecord : Button
    private lateinit var btnStop : Button
    private lateinit var btnPause : Button
    private lateinit var btnSave : Button
    private lateinit var waveformView : View
    private lateinit var audioRecorder: AudioRecorder
    private lateinit var preferenceManager: PreferenceManager

    private var progressDialog: AlertDialog? = null

    private val recorderRepository by lazy { RecorderRepository() }

    private val viewModel : AudioRecorderViewModel by activityViewModels(){
        MainViewModelFactory(audioRecorder, recorderRepository)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
    }

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        return inflater.inflate(R.layout.fragment_recorder, container, false)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        audioRecorder = AudioRecorder(requireContext())
        preferenceManager = PreferenceManager(requireContext())

        etRecordingName = view.findViewById(R.id.etRecordingName)
        tvTimer = view.findViewById(R.id.tvTimer)
        btnRecord = view.findViewById(R.id.btnRecord)
        btnStop = view.findViewById(R.id.btnStop)
        btnPause = view.findViewById(R.id.btnPause)
        btnSave = view.findViewById(R.id.btnSave)
        waveformView = view.findViewById(R.id.waveformView)

        setupClickListeners()
        viewModelObservers()
    }

    private fun viewModelObservers(){
        lifecycleScope.launch {
            viewModel.state.collect { state ->
                updateButtonStates(state)
            }
        }

        lifecycleScope.launch {
            viewModel.recordedFiles.collect { files ->
                btnSave.isEnabled = files.isNotEmpty()
            }
        }

        lifecycleScope.launch {
            viewModel.timer.collect { time ->
                tvTimer.text = time.toString()
            }
        }

        lifecycleScope.launch {
            viewModel.imageUploadStatus.collect { status ->
                status?.let { updateProgressDialog(it, viewModel.imageDBStatus.value) }
            }
        }

        lifecycleScope.launch {
            viewModel.imageDBStatus.collect { status ->
                status?.let {
                    updateProgressDialog(viewModel.imageUploadStatus.value ?: "", it)
                    if (it.contains("successfully", ignoreCase = true)) {
                        lifecycleScope.launch {
                            delay(1000)
                            dismissProgressDialog()
                            resetAfterSave()
                            Toast.makeText(requireContext(), "Recording saved successfully", Toast.LENGTH_SHORT).show()
                        }
                    } else if (it.contains("Failed", ignoreCase = true)) {
                        // Keep dialog open to show error; log for debugging
                        Log.e("RecorderFragment", "Failed to save recording: $it")
                    }
                }
            }
        }
    }

    private fun updateButtonStates(state: AudioRecorderViewModel.RecorderState) {
        when (state) {
            AudioRecorderViewModel.RecorderState.Idle -> {
                // Initial state - ready to record
                btnRecord.isEnabled = true
                btnStop.isEnabled = false
                btnPause.isEnabled = false
                btnPause.text = "Pause"
                btnPause.setTextColor(ContextCompat.getColor(requireContext(), android.R.color.white))
                tvTimer.text = "00:00"
            }
            AudioRecorderViewModel.RecorderState.Recording -> {
                // Recording in progress
                btnRecord.isEnabled = false
                btnStop.isEnabled = true
                btnPause.isEnabled = true
                btnSave.isEnabled = false
                btnPause.text = "Pause"
                btnPause.setTextColor(ContextCompat.getColor(requireContext(), android.R.color.black))
            }
            AudioRecorderViewModel.RecorderState.StopRecording -> {
                // Recording stopped
                btnRecord.isEnabled = true
                btnStop.isEnabled = false
                btnPause.isEnabled = false
                btnPause.text = "Pause"
                btnPause.setTextColor(ContextCompat.getColor(requireContext(), android.R.color.white))
            }
            AudioRecorderViewModel.RecorderState.PauseRecording -> {
                // Recording paused
                btnRecord.isEnabled = false
                btnStop.isEnabled = true
                btnPause.isEnabled = true
                btnSave.isEnabled = false
                btnPause.text = "Resume"
                btnPause.setTextColor(ContextCompat.getColor(requireContext(), android.R.color.black))
                // Timer continues but doesn't increment (handled in timer logic)
            }
            AudioRecorderViewModel.RecorderState.ResumeRecording -> {
                // Recording resumed
                btnRecord.isEnabled = false
                btnStop.isEnabled = true
                btnPause.isEnabled = true
                btnSave.isEnabled = false
                btnPause.text = "Pause"
                btnPause.setTextColor(ContextCompat.getColor(requireContext(), android.R.color.black))
                // Timer continues incrementing
            }
        }
    }

    private fun setupClickListeners(){
        btnRecord.setOnClickListener {
            val currentState = viewModel.state.value
            if (currentState is AudioRecorderViewModel.RecorderState.Idle || 
                currentState is AudioRecorderViewModel.RecorderState.StopRecording) {
                checkPermissionsAndStartRecording()
            }
        }

        btnStop.setOnClickListener {
            val currentState = viewModel.state.value
            if (currentState is AudioRecorderViewModel.RecorderState.Recording ||
                currentState is AudioRecorderViewModel.RecorderState.ResumeRecording ||
                currentState is AudioRecorderViewModel.RecorderState.PauseRecording) {
                stopRecording()
            }
        }

        btnPause.setOnClickListener {
            val currentState = viewModel.state.value
            when (currentState) {
                is AudioRecorderViewModel.RecorderState.Recording,
                is AudioRecorderViewModel.RecorderState.ResumeRecording -> {
                    togglePauseResume()
                }
                is AudioRecorderViewModel.RecorderState.PauseRecording -> {
                    togglePauseResume()
                }
                else -> {
                    // Do nothing
                }
            }
        }

        btnSave.setOnClickListener {
            val currentState = viewModel.state.value
            val hasRecordedFiles = viewModel.recordedFiles.value.isNotEmpty()

            if (currentState is AudioRecorderViewModel.RecorderState.Recording ||
                currentState is AudioRecorderViewModel.RecorderState.ResumeRecording ||
                currentState is AudioRecorderViewModel.RecorderState.PauseRecording) {
                val durationToSave = viewModel.timer.value

                stopRecording()

                lifecycleScope.launch {
                    var attempts = 0
                    while (viewModel.recordedFiles.value.isEmpty() && attempts < 20) {
                        delay(50)
                        attempts++
                    }

                    if (viewModel.recordedFiles.value.isNotEmpty()) {
                        saveRecording(durationToSave)
                    } else {
                        Toast.makeText(requireContext(), "No recording file found to save", Toast.LENGTH_SHORT).show()
                    }
                }
            } else if (hasRecordedFiles) {
                val durationToUse = viewModel.lastDuration.value ?: viewModel.timer.value
                saveRecording(durationToUse)
            } else {
                Toast.makeText(
                    requireContext(),
                    "No recording to save",
                    Toast.LENGTH_SHORT
                ).show()
            }
        }
    }

    private fun checkPermissionsAndStartRecording() {
        val permissions = mutableListOf<String>()

        if (ContextCompat.checkSelfPermission(requireContext(), Manifest.permission.RECORD_AUDIO)
            != PackageManager.PERMISSION_GRANTED
        ) {
            permissions.add(Manifest.permission.RECORD_AUDIO)
        }

        if (permissions.isEmpty()) {
            startRecording()
        } else {
            permissionLauncher.launch(permissions.toTypedArray())
        }
    }

    private fun startRecording() {
        try {
            viewModel.startRecording()
            Toast.makeText(
                requireContext(),
                "Recording started",
                Toast.LENGTH_SHORT
            ).show()
        } catch (e: Exception) {
            Toast.makeText(
                requireContext(),
                "Failed to start recording: ${e.message}",
                Toast.LENGTH_SHORT
            ).show()
        }
    }

    private fun stopRecording() {
        try {
            viewModel.stopRecording()
            Toast.makeText(
                requireContext(),
                "Recording stopped",
                Toast.LENGTH_SHORT
            ).show()
        } catch (e: Exception) {
            Toast.makeText(
                requireContext(),
                "Failed to stop recording: ${e.message}",
                Toast.LENGTH_SHORT
            ).show()
        }
    }

    private fun togglePauseResume() {
        val currentState = viewModel.state.value
        try {
            when (currentState) {
                is AudioRecorderViewModel.RecorderState.Recording,
                is AudioRecorderViewModel.RecorderState.ResumeRecording -> {
                    viewModel.pauseRecording()
                    Toast.makeText(
                        requireContext(),
                        "Recording paused",
                        Toast.LENGTH_SHORT
                    ).show()
                }
                is AudioRecorderViewModel.RecorderState.PauseRecording -> {
                    viewModel.resumeRecording()
                    Toast.makeText(
                        requireContext(),
                        "Recording resumed",
                        Toast.LENGTH_SHORT
                    ).show()
                }
                else -> {
                    // Do nothing
                }
            }
        } catch (e: Exception) {
            Toast.makeText(
                requireContext(),
                "Failed to ${if (currentState is AudioRecorderViewModel.RecorderState.PauseRecording) "resume" else "pause"} recording: ${e.message}",
                Toast.LENGTH_SHORT
            ).show()
        }
    }

    private fun saveRecording(overrideDuration: String? = null) {
        val recordingName = etRecordingName.text.toString().trim()
        val recordedFiles = viewModel.recordedFiles.value

        val recordingDuration = overrideDuration ?: viewModel.timer.value

        Log.d("RecorderFragment", "Attempting to save recording with durations: '$recordingDuration' and files:")
        
        if (recordingName.isEmpty()) {
            Toast.makeText(
                requireContext(),
                "Please enter a recording name",
                Toast.LENGTH_SHORT
            ).show()
            etRecordingName.requestFocus()
            return
        }

        val lastRecordedFile = recordedFiles.lastOrNull()
        if (lastRecordedFile == null) {
            Toast.makeText(
                requireContext(),
                "No recording file found",
                Toast.LENGTH_SHORT
            ).show()
            return
        }

        val uid = preferenceManager.getString(AppUtils.LOGGED_IN_UID)

        viewModel.saveRecording(
            uid.toString(),
            recordingName,
            lastRecordedFile,
            recordingDuration,
            getTodaysDate()
        )

        Toast.makeText(
            requireContext(),
            "Recording saved: $recordingName",
            Toast.LENGTH_SHORT
        ).show()

        resetAfterSave()
    }

    @SuppressLint("SetTextI18n")
    private fun resetAfterSave() {
        viewModel.resetStatusMessages()
        // clear preserved lastDuration so it doesn't affect future saves
        viewModel.clearLastDuration()
        etRecordingName.text?.clear()
        tvTimer.text = "00:00"
    }

    private val permissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        if (permissions.all { it.value }) {
            startRecording()
        } else {
            Toast.makeText(requireContext(), "Permission denied", Toast.LENGTH_SHORT).show()
        }
    }

    private fun showProgressDialog(message: String) {
        if (progressDialog?.isShowing == true) {
            progressDialog?.setMessage(message)
            return
        }

        progressDialog = AlertDialog.Builder(requireContext())
            .setTitle("Saving Recording")
            .setMessage(message)
            .setCancelable(false)
            .create()
        progressDialog?.show()
    }

    private fun updateProgressDialog(uploadStatus: String, dbStatus: String?) {
        val message = buildString {
            append(uploadStatus)
            if (dbStatus != null) {
                append("\n")
                append(dbStatus)
            }
        }

        if (progressDialog?.isShowing == true) {
            progressDialog?.setMessage(message)
        } else {
            showProgressDialog(message)
        }
    }

    private fun dismissProgressDialog() {
        progressDialog?.dismiss()
        progressDialog = null
    }

    fun getTodaysDate(): String {
        val formatter = SimpleDateFormat("dd-MM-yyyy", Locale.getDefault())
        return formatter.format(Date())
    }

    override fun onDestroyView() {
        super.onDestroyView()
    }

    companion object {
        @JvmStatic
        fun newInstance() = RecorderFragment()
    }
}
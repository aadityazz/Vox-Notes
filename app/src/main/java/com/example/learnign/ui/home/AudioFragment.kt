package com.example.learnign.ui.home

import android.os.Bundle
import android.util.Log
import androidx.fragment.app.Fragment
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import androidx.lifecycle.ViewModelProvider
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.learnign.R
import com.example.learnign.adapters.RecordsAdapter
import com.example.learnign.data.AppUtils
import com.example.learnign.data.PreferenceManager
import com.example.learnign.repository.RecorderRepository
import com.example.learnign.viewmodel.AudioFragmentViewModel
import com.example.learnign.viewmodel.AudioFragmentViewModelFactory


class AudioFragment : Fragment() {

    private lateinit var recyclerViewRecordings : RecyclerView
    private lateinit var emptyStateLayout : LinearLayout
    private val recorderRepository by lazy { RecorderRepository() }
    private lateinit var preferenceManager : PreferenceManager
    private lateinit var viewModel: AudioFragmentViewModel

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
    }

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        return inflater.inflate(R.layout.fragment_audio, container, false)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        recyclerViewRecordings = view.findViewById(R.id.recyclerViewRecordings)
        emptyStateLayout = view.findViewById(R.id.emptyStateLayout)

        preferenceManager = PreferenceManager(requireContext())

        recyclerViewRecordings.layoutManager = LinearLayoutManager(requireContext())

        val factory = AudioFragmentViewModelFactory(recorderRepository, preferenceManager, requireContext())
        viewModel = ViewModelProvider(requireActivity(), factory).get(AudioFragmentViewModel::class.java)

        viewModel.getRecordings()
        observersRecordings()
    }


    fun observersRecordings(){
        viewModel.recordings.observe(viewLifecycleOwner){
            if(it.isEmpty()){
                recyclerViewRecordings.visibility = View.GONE
                emptyStateLayout.visibility = View.VISIBLE
            } else {
                recyclerViewRecordings.visibility = View.VISIBLE
                emptyStateLayout.visibility = View.GONE

                val recordAdapter = RecordsAdapter(
                    it,
                    onPlayClick = { record ->
                        viewModel.playRecording(record)
                    },
                    onPauseClick = { record ->
                        viewModel.pauseRecording(record)
                    },
                    onDeleteClick = { record ->
                        viewModel.deleteRecording(preferenceManager.getString(AppUtils.LOGGED_IN_UID, "").toString(), record)
                    }
                )
                recyclerViewRecordings.adapter = recordAdapter
            }
        }

        viewModel.deleteStatus.observe(viewLifecycleOwner) {
            if(it){
                Log.d("AudioFragment", "Recording deleted successfully")
            } else {
                Log.d("AudioFragment", "Failed to delete recording")
            }
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
    }

    companion object {
        @JvmStatic
        fun newInstance() = AudioFragment()
    }
}
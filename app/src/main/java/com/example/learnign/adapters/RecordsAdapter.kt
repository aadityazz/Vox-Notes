package com.example.learnign.adapters

import android.R.drawable.ic_media_pause
import android.R.drawable.ic_media_play
import android.os.Handler
import android.os.Looper
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageButton
import android.widget.SeekBar
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.example.learnign.R
import com.example.learnign.model.Recordings

class RecordsAdapter(
    private val records: List<Recordings>,
    private val onPlayClick: (Recordings) -> Unit,
    private val onPauseClick: (Recordings) -> Unit,
    private val onDeleteClick: (Recordings) -> Unit
) : RecyclerView.Adapter<RecordsAdapter.RecordViewHolder>() {

    private var currentlyPlaying : String = ""

    private val handler = Handler(Looper.getMainLooper())
    private val updateSeekBar = object : Runnable {
        override fun run() {
            notifyItemChanged(records.indexOfFirst { it.rid == currentlyPlaying })
            handler.postDelayed(this, 1000)
        }
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RecordViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_recording, parent, false)

        return RecordViewHolder(view)
    }

    override fun onBindViewHolder(holder: RecordViewHolder, position: Int) {
        val record = records[position]
        holder.tvRecordingName.text = record.title
        holder.tvRecordingDate.text = record.date
        holder.tvRecordingDuration.text = record.duration

        holder.btnPlay.tag = "paused"
        holder.btnPlay.setImageResource(ic_media_play)

        holder.btnPlay.setOnClickListener {
            val isPlaying = holder.btnPlay.tag == "playing"

            if(currentlyPlaying.isNotEmpty() && currentlyPlaying != record.rid){
                notifyItemChanged(records.indexOfFirst { it.rid == currentlyPlaying })
            }

            currentlyPlaying = record.rid

            if (isPlaying) {
                holder.btnPlay.tag = "paused"
                holder.btnPlay.setImageResource(ic_media_play)
                holder.playerSeekBar.visibility = View.VISIBLE
                onPauseClick(record)
            } else {
                holder.btnPlay.tag = "playing"
                holder.btnPlay.setImageResource(ic_media_pause)
                holder.playerSeekBar.visibility = View.VISIBLE
                onPlayClick(record)
            }
        }

        holder.playerSeekBar.setOnSeekBarChangeListener(
            object : SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(seekBar: SeekBar?, progress: Int, fromUser: Boolean) {
                    // Handle progress change if needed
                }

                override fun onStartTrackingTouch(seekBar: SeekBar?) {
                    // Handle start of touch if needed
                }

                override fun onStopTrackingTouch(seekBar: SeekBar?) {
                    // Handle stop of touch if needed
                }
            }
        )

        holder.btnDelete.setOnClickListener {
            onDeleteClick(record)
        }
    }

    override fun getItemCount(): Int {
        return records.size
    }

    class RecordViewHolder(
        view: View
    ) : RecyclerView.ViewHolder(view) {
        val tvRecordingName: TextView = view.findViewById(R.id.tvRecordingName)
        val tvRecordingDate: TextView = view.findViewById(R.id.tvRecordingDate)
        val tvRecordingDuration: TextView = view.findViewById(R.id.tvRecordingDuration)
        val btnPlay : ImageButton = view.findViewById(R.id.btnPlay)
        val playerSeekBar : SeekBar = view.findViewById(R.id.playerSeekBar)
        val btnDelete : ImageButton = view.findViewById(R.id.btnDelete)
    }
}
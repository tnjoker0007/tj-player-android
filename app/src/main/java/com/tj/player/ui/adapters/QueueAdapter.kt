package com.tj.player.ui.adapters

import android.graphics.Color
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.tj.player.R
import com.tj.player.data.Song

class QueueAdapter(
    private var songs: MutableList<Song>,
    private var currentIndex: Int,
    private val onSongClicked: (Int) -> Unit,
    private val onRemoveClicked: (Int) -> Unit
) : RecyclerView.Adapter<QueueAdapter.QueueViewHolder>() {

    fun updateQueue(newSongs: List<Song>, newCurrentIndex: Int) {
        this.songs = newSongs.toMutableList()
        this.currentIndex = newCurrentIndex
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): QueueViewHolder {
        val view = LayoutInflater.from(parent.context).inflate(R.layout.item_queue, parent, false)
        return QueueViewHolder(view)
    }

    override fun onBindViewHolder(holder: QueueViewHolder, position: Int) {
        holder.bind(songs[position], position, position == currentIndex)
    }

    override fun getItemCount(): Int = songs.size

    inner class QueueViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        private val txtIndex: TextView = itemView.findViewById(R.id.txtQueueIndex)
        private val txtTitle: TextView = itemView.findViewById(R.id.txtQueueTitle)
        private val txtArtist: TextView = itemView.findViewById(R.id.txtQueueArtist)
        private val btnRemove: ImageView = itemView.findViewById(R.id.btnQueueRemove)

        fun bind(song: Song, position: Int, isPlaying: Boolean) {
            txtIndex.text = (position + 1).toString()
            txtTitle.text = song.title
            txtArtist.text = song.artist

            if (isPlaying) {
                txtTitle.setTextColor(Color.parseColor("#06b6d4"))
                txtIndex.setTextColor(Color.parseColor("#06b6d4"))
            } else {
                txtTitle.setTextColor(Color.parseColor("#f8fafc"))
                txtIndex.setTextColor(Color.parseColor("#64748b"))
            }

            itemView.setOnClickListener {
                onSongClicked(adapterPosition)
            }

            btnRemove.setOnClickListener {
                onRemoveClicked(adapterPosition)
            }
        }
    }
}

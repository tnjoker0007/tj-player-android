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
import java.util.Locale

class SongAdapter(
    private var allSongs: List<Song>,
    private val onSongClicked: (Song, Int) -> Unit,
    private val onMoreClicked: (Song) -> Unit
) : RecyclerView.Adapter<SongAdapter.SongViewHolder>() {

    private var filteredSongs: MutableList<Song> = allSongs.toMutableList()
    private var currentPlayingId: Long = -1

    fun updateSongs(songs: List<Song>) {
        this.allSongs = songs
        this.filteredSongs = songs.toMutableList()
        notifyDataSetChanged()
    }

    fun setCurrentPlayingId(songId: Long) {
        val prevId = currentPlayingId
        currentPlayingId = songId
        for (i in filteredSongs.indices) {
            if (filteredSongs[i].id == prevId || filteredSongs[i].id == songId) {
                notifyItemChanged(i)
            }
        }
    }

    fun filter(query: String) {
        val q = query.trim().lowercase(Locale.ROOT)
        filteredSongs = if (q.isEmpty()) {
            allSongs.toMutableList()
        } else {
            allSongs.filter {
                it.title.lowercase(Locale.ROOT).contains(q) ||
                it.artist.lowercase(Locale.ROOT).contains(q) ||
                it.album.lowercase(Locale.ROOT).contains(q)
            }.toMutableList()
        }
        notifyDataSetChanged()
    }

    fun getCurrentList(): List<Song> = filteredSongs

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): SongViewHolder {
        val view = LayoutInflater.from(parent.context).inflate(R.layout.item_song, parent, false)
        return SongViewHolder(view)
    }

    override fun onBindViewHolder(holder: SongViewHolder, position: Int) {
        val song = filteredSongs[position]
        holder.bind(song, song.id == currentPlayingId)
    }

    override fun getItemCount(): Int = filteredSongs.size

    inner class SongViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        private val imgSongArt: ImageView = itemView.findViewById(R.id.imgSongArt)
        private val indicatorPlaying: View = itemView.findViewById(R.id.indicatorPlaying)
        private val txtSongTitle: TextView = itemView.findViewById(R.id.txtSongTitle)
        private val txtSongDetails: TextView = itemView.findViewById(R.id.txtSongDetails)
        private val btnSongMore: ImageView = itemView.findViewById(R.id.btnSongMore)

        fun bind(song: Song, isPlaying: Boolean) {
            txtSongTitle.text = song.title

            val minutes = (song.duration / 1000) / 60
            val seconds = (song.duration / 1000) % 60
            val durationStr = String.format(Locale.getDefault(), "%02d:%02d", minutes, seconds)
            txtSongDetails.text = "${song.artist} • $durationStr"

            if (isPlaying) {
                txtSongTitle.setTextColor(Color.parseColor("#06b6d4"))
                indicatorPlaying.visibility = View.VISIBLE
            } else {
                txtSongTitle.setTextColor(Color.parseColor("#f8fafc"))
                indicatorPlaying.visibility = View.GONE
            }

            itemView.setOnClickListener {
                val pos = adapterPosition
                if (pos != RecyclerView.NO_POSITION) {
                    onSongClicked(filteredSongs[pos], pos)
                }
            }

            btnSongMore.setOnClickListener {
                onMoreClicked(song)
            }
        }
    }
}

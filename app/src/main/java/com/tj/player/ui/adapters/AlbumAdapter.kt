package com.tj.player.ui.adapters

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.tj.player.R
import com.tj.player.data.Album
import java.util.Locale

class AlbumAdapter(
    private var allAlbums: List<Album>,
    private val onAlbumClicked: (Album) -> Unit
) : RecyclerView.Adapter<AlbumAdapter.AlbumViewHolder>() {

    private var filteredAlbums: MutableList<Album> = allAlbums.toMutableList()

    fun updateAlbums(albums: List<Album>) {
        this.allAlbums = albums
        this.filteredAlbums = albums.toMutableList()
        notifyDataSetChanged()
    }

    fun filter(query: String) {
        val q = query.trim().lowercase(Locale.ROOT)
        filteredAlbums = if (q.isEmpty()) {
            allAlbums.toMutableList()
        } else {
            allAlbums.filter {
                it.title.lowercase(Locale.ROOT).contains(q) ||
                it.artist.lowercase(Locale.ROOT).contains(q)
            }.toMutableList()
        }
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): AlbumViewHolder {
        val view = LayoutInflater.from(parent.context).inflate(R.layout.item_album, parent, false)
        return AlbumViewHolder(view)
    }

    override fun onBindViewHolder(holder: AlbumViewHolder, position: Int) {
        holder.bind(filteredAlbums[position])
    }

    override fun getItemCount(): Int = filteredAlbums.size

    inner class AlbumViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        private val imgAlbumArt: ImageView = itemView.findViewById(R.id.imgAlbumArt)
        private val txtAlbumTrackCount: TextView = itemView.findViewById(R.id.txtAlbumTrackCount)
        private val txtAlbumTitle: TextView = itemView.findViewById(R.id.txtAlbumTitle)
        private val txtAlbumArtist: TextView = itemView.findViewById(R.id.txtAlbumArtist)

        fun bind(album: Album) {
            txtAlbumTitle.text = album.title
            txtAlbumArtist.text = album.artist
            txtAlbumTrackCount.text = "${album.songCount} songs"

            itemView.setOnClickListener {
                onAlbumClicked(album)
            }
        }
    }
}

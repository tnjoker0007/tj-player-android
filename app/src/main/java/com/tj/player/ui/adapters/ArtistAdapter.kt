package com.tj.player.ui.adapters

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.tj.player.R
import com.tj.player.data.Artist
import java.util.Locale

class ArtistAdapter(
    private var allArtists: List<Artist>,
    private val onArtistClicked: (Artist) -> Unit
) : RecyclerView.Adapter<ArtistAdapter.ArtistViewHolder>() {

    private var filteredArtists: MutableList<Artist> = allArtists.toMutableList()

    fun updateArtists(artists: List<Artist>) {
        this.allArtists = artists
        this.filteredArtists = artists.toMutableList()
        notifyDataSetChanged()
    }

    fun filter(query: String) {
        val q = query.trim().lowercase(Locale.ROOT)
        filteredArtists = if (q.isEmpty()) {
            allArtists.toMutableList()
        } else {
            allArtists.filter { it.name.lowercase(Locale.ROOT).contains(q) }.toMutableList()
        }
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ArtistViewHolder {
        val view = LayoutInflater.from(parent.context).inflate(R.layout.item_artist, parent, false)
        return ArtistViewHolder(view)
    }

    override fun onBindViewHolder(holder: ArtistViewHolder, position: Int) {
        holder.bind(filteredArtists[position])
    }

    override fun getItemCount(): Int = filteredArtists.size

    inner class ArtistViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        private val txtArtistName: TextView = itemView.findViewById(R.id.txtArtistName)
        private val txtArtistTrackCount: TextView = itemView.findViewById(R.id.txtArtistTrackCount)

        fun bind(artist: Artist) {
            txtArtistName.text = artist.name
            txtArtistTrackCount.text = "${artist.songCount} tracks"

            itemView.setOnClickListener {
                onArtistClicked(artist)
            }
        }
    }
}

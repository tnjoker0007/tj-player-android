package com.tj.player.ui.adapters

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.tj.player.R
import com.tj.player.data.Folder
import java.util.Locale

class FolderAdapter(
    private var allFolders: List<Folder>,
    private val onFolderClicked: (Folder) -> Unit
) : RecyclerView.Adapter<FolderAdapter.FolderViewHolder>() {

    private var filteredFolders: MutableList<Folder> = allFolders.toMutableList()

    fun updateFolders(folders: List<Folder>) {
        this.allFolders = folders
        this.filteredFolders = folders.toMutableList()
        notifyDataSetChanged()
    }

    fun filter(query: String) {
        val q = query.trim().lowercase(Locale.ROOT)
        filteredFolders = if (q.isEmpty()) {
            allFolders.toMutableList()
        } else {
            allFolders.filter { it.name.lowercase(Locale.ROOT).contains(q) }.toMutableList()
        }
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): FolderViewHolder {
        val view = LayoutInflater.from(parent.context).inflate(R.layout.item_folder, parent, false)
        return FolderViewHolder(view)
    }

    override fun onBindViewHolder(holder: FolderViewHolder, position: Int) {
        holder.bind(filteredFolders[position])
    }

    override fun getItemCount(): Int = filteredFolders.size

    inner class FolderViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        private val txtFolderName: TextView = itemView.findViewById(R.id.txtFolderName)
        private val txtFolderPath: TextView = itemView.findViewById(R.id.txtFolderPath)

        fun bind(folder: Folder) {
            txtFolderName.text = folder.name
            txtFolderPath.text = "${folder.path} • ${folder.songCount} tracks"

            itemView.setOnClickListener {
                onFolderClicked(folder)
            }
        }
    }
}

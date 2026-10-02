package com.tj.player.data

import android.content.Context
import android.content.SharedPreferences

class FavoritesManager(context: Context) {

    private val prefs: SharedPreferences = context.getSharedPreferences("tj_favorites", Context.MODE_PRIVATE)

    fun isFavorite(songId: Long): Boolean {
        return prefs.getBoolean("fav_$songId", false)
    }

    fun toggleFavorite(songId: Long): Boolean {
        val newState = !isFavorite(songId)
        prefs.edit().putBoolean("fav_$songId", newState).apply()
        return newState
    }

    fun setFavorite(songId: Long, favorite: Boolean) {
        prefs.edit().putBoolean("fav_$songId", favorite).apply()
    }

    fun filterFavorites(songs: List<Song>): List<Song> {
        return songs.filter { isFavorite(it.id) }
    }
}

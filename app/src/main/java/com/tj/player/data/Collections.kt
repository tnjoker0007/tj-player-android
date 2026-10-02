package com.tj.player.data

import android.net.Uri

data class Album(
    val id: Long,
    val title: String,
    val artist: String,
    val year: Int,
    val albumArtUri: Uri?,
    val songCount: Int,
    val songs: List<Song>
)

data class Artist(
    val name: String,
    val songCount: Int,
    val songs: List<Song>
)

data class Folder(
    val name: String,
    val path: String,
    val songCount: Int,
    val songs: List<Song>
)

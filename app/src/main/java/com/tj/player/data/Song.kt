package com.tj.player.data

import android.net.Uri

data class Song(
    val id: Long,
    val title: String,
    val artist: String,
    val album: String,
    val duration: Long,
    val uri: Uri,
    val albumArtUri: Uri?,
    val dataPath: String,
    val trackNumber: Int = 0,
    val year: Int = 0
)

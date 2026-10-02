package com.tj.player.data

import android.content.ContentUris
import android.content.Context
import android.net.Uri
import android.provider.MediaStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

object MediaScanner {

    private val cachedSongs = mutableListOf<Song>()
    private val cachedAlbums = mutableListOf<Album>()
    private val cachedArtists = mutableListOf<Artist>()
    private val cachedFolders = mutableListOf<Folder>()

    var isScanning = false
        private set

    fun getSongs(): List<Song> = cachedSongs.toList()
    fun getAlbums(): List<Album> = cachedAlbums.toList()
    fun getArtists(): List<Artist> = cachedArtists.toList()
    fun getFolders(): List<Folder> = cachedFolders.toList()

    suspend fun scanMedia(context: Context): List<Song> = withContext(Dispatchers.IO) {
        isScanning = true
        val songsList = mutableListOf<Song>()
        val collection = if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.Q) {
            MediaStore.Audio.Media.getContentUri(MediaStore.VOLUME_EXTERNAL)
        } else {
            MediaStore.Audio.Media.EXTERNAL_CONTENT_URI
        }

        val projection = arrayOf(
            MediaStore.Audio.Media._ID,
            MediaStore.Audio.Media.TITLE,
            MediaStore.Audio.Media.ARTIST,
            MediaStore.Audio.Media.ALBUM,
            MediaStore.Audio.Media.DURATION,
            MediaStore.Audio.Media.DATA,
            MediaStore.Audio.Media.TRACK,
            MediaStore.Audio.Media.YEAR,
            MediaStore.Audio.Media.ALBUM_ID
        )

        val selection = "${MediaStore.Audio.Media.IS_MUSIC} != 0 AND ${MediaStore.Audio.Media.DURATION} >= 5000"
        val sortOrder = "${MediaStore.Audio.Media.TITLE} ASC"

        try {
            context.contentResolver.query(
                collection,
                projection,
                selection,
                null,
                sortOrder
            )?.use { cursor ->
                val idCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media._ID)
                val titleCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.TITLE)
                val artistCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ARTIST)
                val albumCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM)
                val durationCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DURATION)
                val dataCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DATA)
                val trackCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.TRACK)
                val yearCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.YEAR)
                val albumIdCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM_ID)

                val artworkBaseUri = Uri.parse("content://media/external/audio/albumart")

                while (cursor.moveToNext()) {
                    val id = cursor.getLong(idCol)
                    val title = cursor.getString(titleCol) ?: "Unknown Title"
                    val artist = cursor.getString(artistCol) ?: "Unknown Artist"
                    val album = cursor.getString(albumCol) ?: "Unknown Album"
                    val duration = cursor.getLong(durationCol)
                    val dataPath = cursor.getString(dataCol) ?: ""
                    val track = cursor.getInt(trackCol)
                    val year = cursor.getInt(yearCol)
                    val albumId = cursor.getLong(albumIdCol)

                    val contentUri = ContentUris.withAppendedId(MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, id)
                    val albumArt = ContentUris.withAppendedId(artworkBaseUri, albumId)

                    songsList.add(
                        Song(
                            id = id,
                            title = title,
                            artist = if (artist == "<unknown>") "Unknown Artist" else artist,
                            album = album,
                            duration = duration,
                            uri = contentUri,
                            albumArtUri = albumArt,
                            dataPath = dataPath,
                            trackNumber = track,
                            year = year
                        )
                    )
                }
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }

        // 1. Group into Albums
        val albumGroups = songsList.groupBy { it.album }
        val albums = albumGroups.map { (albumTitle, tracks) ->
            val firstTrack = tracks.first()
            Album(
                id = firstTrack.id,
                title = albumTitle,
                artist = firstTrack.artist,
                year = firstTrack.year,
                albumArtUri = firstTrack.albumArtUri,
                songCount = tracks.size,
                songs = tracks
            )
        }.sortedBy { it.title.lowercase() }

        // 2. Group into Artists
        val artistGroups = songsList.groupBy { it.artist }
        val artists = artistGroups.map { (artistName, tracks) ->
            Artist(
                name = artistName,
                songCount = tracks.size,
                songs = tracks
            )
        }.sortedBy { it.name.lowercase() }

        // 3. Group into Folders
        val folderGroups = songsList.groupBy { song ->
            try {
                val f = File(song.dataPath)
                f.parentFile?.name ?: "Unknown Folder"
            } catch (e: Exception) {
                "Unknown Folder"
            }
        }
        val folders = folderGroups.map { (folderName, tracks) ->
            val parentPath = try { File(tracks.first().dataPath).parent ?: "" } catch (e: Exception) { "" }
            Folder(
                name = folderName,
                path = parentPath,
                songCount = tracks.size,
                songs = tracks
            )
        }.sortedBy { it.name.lowercase() }

        cachedSongs.clear()
        cachedSongs.addAll(songsList)

        cachedAlbums.clear()
        cachedAlbums.addAll(albums)

        cachedArtists.clear()
        cachedArtists.addAll(artists)

        cachedFolders.clear()
        cachedFolders.addAll(folders)

        isScanning = false
        songsList
    }
}

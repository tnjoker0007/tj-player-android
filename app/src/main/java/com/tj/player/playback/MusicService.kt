package com.tj.player.playback

import android.app.PendingIntent
import android.content.Intent
import android.os.Binder
import android.os.IBinder
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService
import com.tj.player.MainActivity
import com.tj.player.audiofx.EqualizerManager
import com.tj.player.data.Song

class MusicService : MediaSessionService() {

    private var player: ExoPlayer? = null
    private var mediaSession: MediaSession? = null
    lateinit var equalizerManager: EqualizerManager
        private set

    val playlist = mutableListOf<Song>()
    var currentIndex: Int = -1
        private set

    private val binder = MusicBinder()

    inner class MusicBinder : Binder() {
        fun getService(): MusicService = this@MusicService
    }

    override fun onCreate() {
        super.onCreate()
        equalizerManager = EqualizerManager(this)

        val audioAttributes = AudioAttributes.Builder()
            .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC)
            .setUsage(C.USAGE_MEDIA)
            .build()

        player = ExoPlayer.Builder(this)
            .setAudioAttributes(audioAttributes, true)
            .setHandleAudioBecomingNoisy(true)
            .build().apply {
                repeatMode = Player.REPEAT_MODE_OFF
                addListener(object : Player.Listener {
                    override fun onPlaybackStateChanged(playbackState: Int) {
                        if (playbackState == Player.STATE_READY) {
                            equalizerManager.init(audioSessionId)
                        }
                    }

                    override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
                        val newIndex = player?.currentMediaItemIndex ?: -1
                        if (newIndex in playlist.indices) {
                            currentIndex = newIndex
                        }
                    }
                })
            }

        val sessionActivityIntent = Intent(this, MainActivity::class.java)
        val pendingIntent = PendingIntent.getActivity(
            this,
            0,
            sessionActivityIntent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        player?.let { p ->
            mediaSession = MediaSession.Builder(this, p)
                .setSessionActivity(pendingIntent)
                .build()
        }
    }

    fun playSongList(songs: List<Song>, startIndex: Int) {
        playlist.clear()
        playlist.addAll(songs)
        currentIndex = startIndex.coerceIn(0, songs.size - 1)

        val mediaItems = songs.map { song ->
            MediaItem.Builder()
                .setMediaId(song.id.toString())
                .setUri(song.uri)
                .build()
        }

        player?.let { p ->
            p.setMediaItems(mediaItems, currentIndex, 0)
            p.prepare()
            p.play()
        }
    }

    fun playPause() {
        player?.let { p ->
            if (p.isPlaying) p.pause() else p.play()
        }
    }

    fun next() {
        player?.let { p ->
            if (p.hasNextMediaItem()) {
                p.seekToNextMediaItem()
            }
        }
    }

    fun previous() {
        player?.let { p ->
            if (p.currentPosition > 3000) {
                p.seekTo(0)
            } else if (p.hasPreviousMediaItem()) {
                p.seekToPreviousMediaItem()
            }
        }
    }

    fun seekTo(positionMs: Long) {
        player?.seekTo(positionMs)
    }

    fun getCurrentSong(): Song? {
        return if (currentIndex in playlist.indices) playlist[currentIndex] else null
    }

    fun playNext(song: Song) {
        val targetIndex = (currentIndex + 1).coerceIn(0, playlist.size)
        playlist.add(targetIndex, song)
        val mediaItem = MediaItem.Builder()
            .setMediaId(song.id.toString())
            .setUri(song.uri)
            .build()
        player?.addMediaItem(targetIndex, mediaItem)
    }

    fun addToQueue(song: Song) {
        playlist.add(song)
        val mediaItem = MediaItem.Builder()
            .setMediaId(song.id.toString())
            .setUri(song.uri)
            .build()
        player?.addMediaItem(mediaItem)
    }

    fun reorderQueue(fromIndex: Int, toIndex: Int) {
        if (fromIndex in playlist.indices && toIndex in playlist.indices) {
            val item = playlist.removeAt(fromIndex)
            playlist.add(toIndex, item)
            player?.moveMediaItem(fromIndex, toIndex)
            if (currentIndex == fromIndex) {
                currentIndex = toIndex
            }
        }
    }

    fun removeFromQueue(index: Int) {
        if (index in playlist.indices && index != currentIndex) {
            playlist.removeAt(index)
            player?.removeMediaItem(index)
            if (index < currentIndex) {
                currentIndex--
            }
        }
    }

    fun fadeStop() {
        val p = player ?: return
        android.animation.ValueAnimator.ofFloat(1f, 0f).apply {
            duration = 1500
            addUpdateListener { animator ->
                p.volume = animator.animatedValue as Float
            }
            addListener(object : android.animation.AnimatorListenerAdapter() {
                override fun onAnimationEnd(animation: android.animation.Animator) {
                    p.pause()
                    p.volume = 1f
                }
            })
            start()
        }
    }

    fun isPlaying(): Boolean = player?.isPlaying == true
    fun getCurrentPosition(): Long = player?.currentPosition ?: 0
    fun getDuration(): Long = player?.duration ?: 0

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaSession? {
        return mediaSession
    }

    override fun onBind(intent: Intent?): IBinder {
        super.onBind(intent)
        return binder
    }

    override fun onDestroy() {
        equalizerManager.release()
        mediaSession?.run {
            player.release()
            release()
            mediaSession = null
        }
        player = null
        super.onDestroy()
    }
}

package com.tj.player

import android.Manifest
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.ServiceConnection
import android.content.pm.PackageManager
import android.graphics.Color
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.text.Editable
import android.text.TextWatcher
import android.view.LayoutInflater
import android.view.View
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.bottomsheet.BottomSheetDialog
import com.tj.player.audiofx.EqualizerManager
import com.tj.player.data.Album
import com.tj.player.data.Artist
import com.tj.player.data.FavoritesManager
import com.tj.player.data.Folder
import com.tj.player.data.MediaScanner
import com.tj.player.data.Song
import com.tj.player.playback.MusicService
import com.tj.player.timer.SleepTimerManager
import com.tj.player.ui.adapters.AlbumAdapter
import com.tj.player.ui.adapters.ArtistAdapter
import com.tj.player.ui.adapters.FolderAdapter
import com.tj.player.ui.adapters.QueueAdapter
import com.tj.player.ui.adapters.SongAdapter
import com.tj.player.ui.views.EqualizerCurveView
import com.tj.player.ui.views.RotaryKnobView
import com.tj.player.ui.views.VerticalSliderView
import com.tj.player.ui.views.WaveformSeekBar
import kotlinx.coroutines.launch
import java.util.Locale

class MainActivity : AppCompatActivity() {

    private var musicService: MusicService? = null
    private var isBound = false

    private lateinit var favoritesManager: FavoritesManager

    private lateinit var viewFlipper: ViewFlipper
    private lateinit var bottomNav: LinearLayout
    private lateinit var tabLibrary: LinearLayout
    private lateinit var tabNowPlaying: LinearLayout
    private lateinit var tabEqualizer: LinearLayout

    private lateinit var iconTabLibrary: ImageView
    private lateinit var textTabLibrary: TextView
    private lateinit var iconTabNowPlaying: ImageView
    private lateinit var textTabNowPlaying: TextView
    private lateinit var iconTabEqualizer: ImageView
    private lateinit var textTabEqualizer: TextView

    // Top Bar Actions
    private lateinit var btnSleepTimer: ImageView
    private lateinit var btnQueue: ImageView

    // Mini Player
    private lateinit var layoutMiniPlayer: LinearLayout
    private lateinit var imgMiniArt: ImageView
    private lateinit var txtMiniTitle: TextView
    private lateinit var txtMiniArtist: TextView
    private lateinit var btnMiniPlayPause: ImageView
    private lateinit var btnMiniNext: ImageView

    // Now Playing Views
    private lateinit var imgPlayerArt: ImageView
    private lateinit var txtPlayerTitle: TextView
    private lateinit var txtPlayerArtist: TextView
    private lateinit var txtAudioBadge: TextView
    private lateinit var btnPlayerFavorite: ImageView
    private lateinit var btnPlayerTimer: ImageView
    private lateinit var btnPlayerQueue: ImageView
    private lateinit var waveformSeekBar: WaveformSeekBar
    private lateinit var txtCurrentTime: TextView
    private lateinit var txtTotalTime: TextView
    private lateinit var btnPlayPause: ImageView
    private lateinit var btnPrevious: ImageView
    private lateinit var btnNext: ImageView
    private lateinit var btnShuffle: ImageView
    private lateinit var btnRepeat: ImageView
    private lateinit var btnJumpToEq: Button
    private lateinit var txtEqSummary: TextView

    // Equalizer Views
    private lateinit var btnEqPower: LinearLayout
    private lateinit var iconEqPower: ImageView
    private lateinit var txtEqPower: TextView
    private lateinit var spinnerPresets: Spinner
    private lateinit var btnEqReset: TextView
    private lateinit var eqCurveView: EqualizerCurveView
    private lateinit var knobBass: RotaryKnobView
    private lateinit var txtBassValue: TextView
    private lateinit var knobTreble: RotaryKnobView
    private lateinit var txtTrebleValue: TextView
    private lateinit var layoutEqBands: LinearLayout

    // Library Views & Category Tabs
    private lateinit var editSearch: EditText
    private lateinit var txtSongCount: TextView
    private lateinit var btnRescan: TextView
    private lateinit var recyclerSongs: RecyclerView
    private lateinit var chipSongs: TextView
    private lateinit var chipAlbums: TextView
    private lateinit var chipArtists: TextView
    private lateinit var chipFolders: TextView
    private lateinit var chipFavorites: TextView

    // Adapters
    private lateinit var songAdapter: SongAdapter
    private lateinit var albumAdapter: AlbumAdapter
    private lateinit var artistAdapter: ArtistAdapter
    private lateinit var folderAdapter: FolderAdapter
    private var currentCategory: String = "SONGS"

    private val bandSliders = mutableListOf<VerticalSliderView>()
    private val bandGainTexts = mutableListOf<TextView>()

    private val progressHandler = Handler(Looper.getMainLooper())
    private var isSeeking = false

    private val serviceConnection = object : ServiceConnection {
        override fun onServiceConnected(name: ComponentName?, service: IBinder?) {
            val binder = service as MusicService.MusicBinder
            musicService = binder.getService()
            isBound = true
            initEqualizerUI()
            updatePlayerUI()
        }

        override fun onServiceDisconnected(name: ComponentName?) {
            musicService = null
            isBound = false
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        favoritesManager = FavoritesManager(this)

        initViews()
        setupNavigation()
        setupLibrary()
        setupPlaybackControls()

        // Handle system window insets for status bar and navigation bar
        androidx.core.view.ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.topBar)) { v, insets ->
            val statusBar = insets.getInsets(androidx.core.view.WindowInsetsCompat.Type.statusBars())
            v.setPadding(v.paddingLeft, statusBar.top, v.paddingRight, v.paddingBottom)
            insets
        }

        androidx.core.view.ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.bottomNav)) { v, insets ->
            val navBar = insets.getInsets(androidx.core.view.WindowInsetsCompat.Type.navigationBars())
            v.setPadding(v.paddingLeft, v.paddingTop, v.paddingRight, navBar.bottom)
            insets
        }

        checkPermissionsAndStart()
    }

    private fun initViews() {
        viewFlipper = findViewById(R.id.viewFlipper)
        bottomNav = findViewById(R.id.bottomNav)
        tabLibrary = findViewById(R.id.tabLibrary)
        tabNowPlaying = findViewById(R.id.tabNowPlaying)
        tabEqualizer = findViewById(R.id.tabEqualizer)

        iconTabLibrary = findViewById(R.id.iconTabLibrary)
        textTabLibrary = findViewById(R.id.textTabLibrary)
        iconTabNowPlaying = findViewById(R.id.iconTabNowPlaying)
        textTabNowPlaying = findViewById(R.id.textTabNowPlaying)
        iconTabEqualizer = findViewById(R.id.iconTabEqualizer)
        textTabEqualizer = findViewById(R.id.textTabEqualizer)

        btnSleepTimer = findViewById(R.id.btnSleepTimer)
        btnQueue = findViewById(R.id.btnQueue)

        layoutMiniPlayer = findViewById(R.id.layoutMiniPlayer)
        imgMiniArt = findViewById(R.id.imgMiniArt)
        txtMiniTitle = findViewById(R.id.txtMiniTitle)
        txtMiniArtist = findViewById(R.id.txtMiniArtist)
        btnMiniPlayPause = findViewById(R.id.btnMiniPlayPause)
        btnMiniNext = findViewById(R.id.btnMiniNext)

        imgPlayerArt = findViewById(R.id.imgPlayerArt)
        txtPlayerTitle = findViewById(R.id.txtPlayerTitle)
        txtPlayerArtist = findViewById(R.id.txtPlayerArtist)
        txtAudioBadge = findViewById(R.id.txtAudioBadge)
        btnPlayerFavorite = findViewById(R.id.btnPlayerFavorite)
        btnPlayerTimer = findViewById(R.id.btnPlayerTimer)
        btnPlayerQueue = findViewById(R.id.btnPlayerQueue)
        waveformSeekBar = findViewById(R.id.waveformSeekBar)
        txtCurrentTime = findViewById(R.id.txtCurrentTime)
        txtTotalTime = findViewById(R.id.txtTotalTime)
        btnPlayPause = findViewById(R.id.btnPlayPause)
        btnPrevious = findViewById(R.id.btnPrevious)
        btnNext = findViewById(R.id.btnNext)
        btnShuffle = findViewById(R.id.btnShuffle)
        btnRepeat = findViewById(R.id.btnRepeat)
        btnJumpToEq = findViewById(R.id.btnJumpToEq)
        txtEqSummary = findViewById(R.id.txtEqSummary)

        btnEqPower = findViewById(R.id.btnEqPower)
        iconEqPower = findViewById(R.id.iconEqPower)
        txtEqPower = findViewById(R.id.txtEqPower)
        spinnerPresets = findViewById(R.id.spinnerPresets)
        btnEqReset = findViewById(R.id.btnEqReset)
        eqCurveView = findViewById(R.id.eqCurveView)
        knobBass = findViewById(R.id.knobBass)
        txtBassValue = findViewById(R.id.txtBassValue)
        knobTreble = findViewById(R.id.knobTreble)
        txtTrebleValue = findViewById(R.id.txtTrebleValue)
        layoutEqBands = findViewById(R.id.layoutEqBands)

        editSearch = findViewById(R.id.editSearch)
        txtSongCount = findViewById(R.id.txtSongCount)
        btnRescan = findViewById(R.id.btnRescan)
        recyclerSongs = findViewById(R.id.recyclerSongs)

        chipSongs = findViewById(R.id.chipSongs)
        chipAlbums = findViewById(R.id.chipAlbums)
        chipArtists = findViewById(R.id.chipArtists)
        chipFolders = findViewById(R.id.chipFolders)
        chipFavorites = findViewById(R.id.chipFavorites)
    }

    private fun setupNavigation() {
        tabLibrary.setOnClickListener { switchTab(0) }
        tabNowPlaying.setOnClickListener { switchTab(1) }
        tabEqualizer.setOnClickListener { switchTab(2) }

        btnJumpToEq.setOnClickListener { switchTab(2) }

        layoutMiniPlayer.setOnClickListener {
            switchTab(1)
        }

        btnSleepTimer.setOnClickListener {
            showSleepTimerDialog()
        }

        btnQueue.setOnClickListener {
            showQueueSheet()
        }

        btnPlayerTimer.setOnClickListener {
            showSleepTimerDialog()
        }

        btnPlayerQueue.setOnClickListener {
            showQueueSheet()
        }

        btnPlayerFavorite.setOnClickListener {
            val song = musicService?.getCurrentSong() ?: return@setOnClickListener
            val nowFav = favoritesManager.toggleFavorite(song.id)
            updatePlayerUI()
            if (currentCategory == "FAVORITES") {
                selectCategory("FAVORITES")
            }
            val msg = if (nowFav) "Added to Favorites" else "Removed from Favorites"
            Toast.makeText(this, msg, Toast.LENGTH_SHORT).show()
        }
    }

    private fun switchTab(tabIndex: Int) {
        viewFlipper.displayedChild = tabIndex

        val activeColor = Color.parseColor("#06b6d4")
        val inactiveColor = Color.parseColor("#64748b")

        iconTabLibrary.setColorFilter(if (tabIndex == 0) activeColor else inactiveColor)
        textTabLibrary.setTextColor(if (tabIndex == 0) activeColor else inactiveColor)

        iconTabNowPlaying.setColorFilter(if (tabIndex == 1) activeColor else inactiveColor)
        textTabNowPlaying.setTextColor(if (tabIndex == 1) activeColor else inactiveColor)

        iconTabEqualizer.setColorFilter(if (tabIndex == 2) activeColor else inactiveColor)
        textTabEqualizer.setTextColor(if (tabIndex == 2) activeColor else inactiveColor)

        val currentSong = musicService?.getCurrentSong()
        if (currentSong != null && tabIndex != 1) {
            layoutMiniPlayer.visibility = View.VISIBLE
        } else {
            layoutMiniPlayer.visibility = View.GONE
        }
    }

    private fun setupLibrary() {
        songAdapter = SongAdapter(
            allSongs = emptyList(),
            onSongClicked = { song, index ->
                musicService?.playSongList(songAdapter.getCurrentList(), index)
                updatePlayerUI()
                switchTab(1)
            },
            onMoreClicked = { song ->
                showSongOptionsSheet(song)
            }
        )

        albumAdapter = AlbumAdapter(
            allAlbums = emptyList(),
            onAlbumClicked = { album ->
                if (album.songs.isNotEmpty()) {
                    musicService?.playSongList(album.songs, 0)
                    updatePlayerUI()
                    switchTab(1)
                    Toast.makeText(this, "Playing: ${album.title}", Toast.LENGTH_SHORT).show()
                }
            }
        )

        artistAdapter = ArtistAdapter(
            allArtists = emptyList(),
            onArtistClicked = { artist ->
                if (artist.songs.isNotEmpty()) {
                    musicService?.playSongList(artist.songs, 0)
                    updatePlayerUI()
                    switchTab(1)
                    Toast.makeText(this, "Playing: ${artist.name}", Toast.LENGTH_SHORT).show()
                }
            }
        )

        folderAdapter = FolderAdapter(
            allFolders = emptyList(),
            onFolderClicked = { folder ->
                if (folder.songs.isNotEmpty()) {
                    musicService?.playSongList(folder.songs, 0)
                    updatePlayerUI()
                    switchTab(1)
                    Toast.makeText(this, "Playing: ${folder.name}", Toast.LENGTH_SHORT).show()
                }
            }
        )

        chipSongs.setOnClickListener { selectCategory("SONGS") }
        chipAlbums.setOnClickListener { selectCategory("ALBUMS") }
        chipArtists.setOnClickListener { selectCategory("ARTISTS") }
        chipFolders.setOnClickListener { selectCategory("FOLDERS") }
        chipFavorites.setOnClickListener { selectCategory("FAVORITES") }

        recyclerSongs.layoutManager = LinearLayoutManager(this)
        recyclerSongs.adapter = songAdapter

        editSearch.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                val q = s?.toString() ?: ""
                when (currentCategory) {
                    "SONGS", "FAVORITES" -> songAdapter.filter(q)
                    "ALBUMS" -> albumAdapter.filter(q)
                    "ARTISTS" -> artistAdapter.filter(q)
                    "FOLDERS" -> folderAdapter.filter(q)
                }
            }
            override fun afterTextChanged(s: Editable?) {}
        })

        btnRescan.setOnClickListener {
            loadLibrary()
        }
    }

    private fun selectCategory(category: String) {
        currentCategory = category

        val activeBg = R.drawable.bg_pill_active
        val inactiveBg = R.drawable.bg_pill
        val activeColor = Color.parseColor("#06b6d4")
        val inactiveColor = Color.parseColor("#94a3b8")

        chipSongs.setBackgroundResource(if (category == "SONGS") activeBg else inactiveBg)
        chipSongs.setTextColor(if (category == "SONGS") activeColor else inactiveColor)

        chipAlbums.setBackgroundResource(if (category == "ALBUMS") activeBg else inactiveBg)
        chipAlbums.setTextColor(if (category == "ALBUMS") activeColor else inactiveColor)

        chipArtists.setBackgroundResource(if (category == "ARTISTS") activeBg else inactiveBg)
        chipArtists.setTextColor(if (category == "ARTISTS") activeColor else inactiveColor)

        chipFolders.setBackgroundResource(if (category == "FOLDERS") activeBg else inactiveBg)
        chipFolders.setTextColor(if (category == "FOLDERS") activeColor else inactiveColor)

        chipFavorites.setBackgroundResource(if (category == "FAVORITES") activeBg else inactiveBg)
        chipFavorites.setTextColor(if (category == "FAVORITES") activeColor else inactiveColor)

        when (category) {
            "SONGS" -> {
                recyclerSongs.layoutManager = LinearLayoutManager(this)
                recyclerSongs.adapter = songAdapter
                songAdapter.updateSongs(MediaScanner.getSongs())
                txtSongCount.text = "${MediaScanner.getSongs().size} tracks"
            }
            "ALBUMS" -> {
                recyclerSongs.layoutManager = GridLayoutManager(this, 2)
                recyclerSongs.adapter = albumAdapter
                albumAdapter.updateAlbums(MediaScanner.getAlbums())
                txtSongCount.text = "${MediaScanner.getAlbums().size} albums"
            }
            "ARTISTS" -> {
                recyclerSongs.layoutManager = LinearLayoutManager(this)
                recyclerSongs.adapter = artistAdapter
                artistAdapter.updateArtists(MediaScanner.getArtists())
                txtSongCount.text = "${MediaScanner.getArtists().size} artists"
            }
            "FOLDERS" -> {
                recyclerSongs.layoutManager = LinearLayoutManager(this)
                recyclerSongs.adapter = folderAdapter
                folderAdapter.updateFolders(MediaScanner.getFolders())
                txtSongCount.text = "${MediaScanner.getFolders().size} folders"
            }
            "FAVORITES" -> {
                recyclerSongs.layoutManager = LinearLayoutManager(this)
                recyclerSongs.adapter = songAdapter
                val favs = favoritesManager.filterFavorites(MediaScanner.getSongs())
                songAdapter.updateSongs(favs)
                txtSongCount.text = "${favs.size} favorite tracks"
            }
        }
    }

    private fun showSongOptionsSheet(song: Song) {
        val dialog = BottomSheetDialog(this)
        val view = layoutInflater.inflate(R.layout.sheet_song_options, null)
        dialog.setContentView(view)

        val txtTitle = view.findViewById<TextView>(R.id.txtMenuSongTitle)
        val txtArtist = view.findViewById<TextView>(R.id.txtMenuSongArtist)
        val actionPlayNext = view.findViewById<LinearLayout>(R.id.actionPlayNext)
        val actionAddToQueue = view.findViewById<LinearLayout>(R.id.actionAddToQueue)
        val actionFavorite = view.findViewById<LinearLayout>(R.id.actionFavorite)
        val iconFavorite = view.findViewById<ImageView>(R.id.iconActionFavorite)
        val txtFavorite = view.findViewById<TextView>(R.id.txtActionFavorite)

        txtTitle.text = song.title
        txtArtist.text = song.artist

        val isFav = favoritesManager.isFavorite(song.id)
        iconFavorite.setImageResource(if (isFav) R.drawable.ic_favorite else R.drawable.ic_favorite_border)
        iconFavorite.setColorFilter(if (isFav) Color.parseColor("#ec4899") else Color.parseColor("#a855f7"))
        txtFavorite.text = if (isFav) "Remove from Favorites" else "Add to Favorites"

        actionPlayNext.setOnClickListener {
            musicService?.playNext(song)
            Toast.makeText(this, "Playing next: ${song.title}", Toast.LENGTH_SHORT).show()
            dialog.dismiss()
        }

        actionAddToQueue.setOnClickListener {
            musicService?.addToQueue(song)
            Toast.makeText(this, "Added to queue: ${song.title}", Toast.LENGTH_SHORT).show()
            dialog.dismiss()
        }

        actionFavorite.setOnClickListener {
            val nowFav = favoritesManager.toggleFavorite(song.id)
            updatePlayerUI()
            if (currentCategory == "FAVORITES") {
                selectCategory("FAVORITES")
            }
            val msg = if (nowFav) "Added to Favorites" else "Removed from Favorites"
            Toast.makeText(this, msg, Toast.LENGTH_SHORT).show()
            dialog.dismiss()
        }

        dialog.show()
    }

    private fun showSleepTimerDialog() {
        val dialog = BottomSheetDialog(this)
        val view = layoutInflater.inflate(R.layout.dialog_sleep_timer, null)
        dialog.setContentView(view)

        val txtStatus = view.findViewById<TextView>(R.id.txtTimerStatus)
        val btn15 = view.findViewById<TextView>(R.id.btnTimer15)
        val btn30 = view.findViewById<TextView>(R.id.btnTimer30)
        val btn45 = view.findViewById<TextView>(R.id.btnTimer45)
        val btn60 = view.findViewById<TextView>(R.id.btnTimer60)
        val seekMinutes = view.findViewById<SeekBar>(R.id.seekCustomMinutes)
        val txtMinutes = view.findViewById<TextView>(R.id.txtCustomMinutes)
        val chkFinishSong = view.findViewById<CheckBox>(R.id.chkFinishSong)
        val btnStart = view.findViewById<Button>(R.id.btnStartTimer)
        val btnStop = view.findViewById<Button>(R.id.btnStopTimer)

        var selectedMinutes = 30
        seekMinutes.progress = selectedMinutes
        txtMinutes.text = "$selectedMinutes min"
        chkFinishSong.isChecked = SleepTimerManager.finishCurrentSongFirst

        fun updateStatusUI() {
            if (SleepTimerManager.isTimerActive) {
                txtStatus.text = "Active: stops in ${SleepTimerManager.getRemainingFormatted()}"
                txtStatus.setTextColor(Color.parseColor("#06b6d4"))
                btnStop.visibility = View.VISIBLE
                btnStart.text = "Update Timer"
            } else {
                txtStatus.text = "Timer is not running"
                txtStatus.setTextColor(Color.parseColor("#94a3b8"))
                btnStop.visibility = View.GONE
                btnStart.text = "Start Timer"
            }
        }
        updateStatusUI()

        fun selectPreset(mins: Int) {
            selectedMinutes = mins
            seekMinutes.progress = mins
            txtMinutes.text = "$mins min"

            val activeBg = R.drawable.bg_pill_active
            val inactiveBg = R.drawable.bg_pill
            val cyan = Color.parseColor("#06b6d4")
            val white = Color.parseColor("#f8fafc")

            btn15.setBackgroundResource(if (mins == 15) activeBg else inactiveBg)
            btn15.setTextColor(if (mins == 15) cyan else white)

            btn30.setBackgroundResource(if (mins == 30) activeBg else inactiveBg)
            btn30.setTextColor(if (mins == 30) cyan else white)

            btn45.setBackgroundResource(if (mins == 45) activeBg else inactiveBg)
            btn45.setTextColor(if (mins == 45) cyan else white)

            btn60.setBackgroundResource(if (mins == 60) activeBg else inactiveBg)
            btn60.setTextColor(if (mins == 60) cyan else white)
        }

        btn15.setOnClickListener { selectPreset(15) }
        btn30.setOnClickListener { selectPreset(30) }
        btn45.setOnClickListener { selectPreset(45) }
        btn60.setOnClickListener { selectPreset(60) }

        seekMinutes.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(seekBar: SeekBar?, progress: Int, fromUser: Boolean) {
                val mins = progress.coerceAtLeast(1)
                selectedMinutes = mins
                txtMinutes.text = "$mins min"
            }
            override fun onStartTrackingTouch(seekBar: SeekBar?) {}
            override fun onStopTrackingTouch(seekBar: SeekBar?) {}
        })

        btnStart.setOnClickListener {
            SleepTimerManager.startTimer(selectedMinutes, chkFinishSong.isChecked) {
                musicService?.fadeStop()
                runOnUiThread {
                    updatePlayPauseButton()
                    Toast.makeText(this@MainActivity, "Sleep Timer: audio stopped", Toast.LENGTH_LONG).show()
                }
            }
            Toast.makeText(this, "Sleep timer set for $selectedMinutes minutes", Toast.LENGTH_SHORT).show()
            dialog.dismiss()
        }

        btnStop.setOnClickListener {
            SleepTimerManager.cancelTimer()
            Toast.makeText(this, "Sleep timer cancelled", Toast.LENGTH_SHORT).show()
            dialog.dismiss()
        }

        dialog.show()
    }

    private fun showQueueSheet() {
        val service = musicService ?: return
        val dialog = BottomSheetDialog(this)
        val view = layoutInflater.inflate(R.layout.sheet_queue, null)
        dialog.setContentView(view)

        val txtCount = view.findViewById<TextView>(R.id.txtQueueTrackCount)
        val btnClear = view.findViewById<TextView>(R.id.btnClearQueue)
        val recyclerQueue = view.findViewById<RecyclerView>(R.id.recyclerQueue)

        txtCount.text = "${service.playlist.size} tracks"
        recyclerQueue.layoutManager = LinearLayoutManager(this)

        lateinit var queueAdapter: QueueAdapter
        queueAdapter = QueueAdapter(
            songs = service.playlist,
            currentIndex = service.currentIndex,
            onSongClicked = { pos ->
                service.playSongList(service.playlist, pos)
                queueAdapter.updateQueue(service.playlist, pos)
                updatePlayerUI()
            },
            onRemoveClicked = { pos ->
                service.removeFromQueue(pos)
                queueAdapter.updateQueue(service.playlist, service.currentIndex)
                txtCount.text = "${service.playlist.size} tracks"
            }
        )
        recyclerQueue.adapter = queueAdapter

        btnClear.setOnClickListener {
            if (service.playlist.isNotEmpty()) {
                val current = service.getCurrentSong()
                service.playlist.clear()
                if (current != null) {
                    service.playlist.add(current)
                }
                queueAdapter.updateQueue(service.playlist, 0)
                txtCount.text = "${service.playlist.size} tracks"
                Toast.makeText(this, "Queue cleared", Toast.LENGTH_SHORT).show()
            }
        }

        dialog.show()
    }

    private fun setupPlaybackControls() {
        btnPlayPause.setOnClickListener {
            musicService?.playPause()
            updatePlayPauseButton()
        }

        btnMiniPlayPause.setOnClickListener {
            musicService?.playPause()
            updatePlayPauseButton()
        }

        btnNext.setOnClickListener {
            musicService?.next()
            updatePlayerUI()
        }

        btnMiniNext.setOnClickListener {
            musicService?.next()
            updatePlayerUI()
        }

        btnPrevious.setOnClickListener {
            musicService?.previous()
            updatePlayerUI()
        }

        btnShuffle.setOnClickListener {
            Toast.makeText(this, "Shuffle: Random On", Toast.LENGTH_SHORT).show()
        }

        btnRepeat.setOnClickListener {
            Toast.makeText(this, "Repeat: All Tracks", Toast.LENGTH_SHORT).show()
        }

        waveformSeekBar.onSeekTracking = { seeking ->
            isSeeking = seeking
        }

        waveformSeekBar.onSeekListener = { progress ->
            musicService?.let { service ->
                val duration = service.getDuration()
                if (duration > 0) {
                    val seekPosition = (progress * duration).toLong()
                    service.seekTo(seekPosition)
                    txtCurrentTime.text = formatTime(seekPosition)
                }
            }
        }
    }

    private fun initEqualizerUI() {
        val eq = musicService?.equalizerManager ?: return

        fun updatePowerButton() {
            val enabled = eq.isEnabled
            val c = if (enabled) Color.parseColor("#06b6d4") else Color.parseColor("#64748b")
            iconEqPower.setColorFilter(c)
            txtEqPower.setTextColor(c)
            txtEqPower.text = if (enabled) "EQ ON" else "EQ OFF"
        }
        updatePowerButton()

        btnEqPower.setOnClickListener {
            eq.setEnabled(!eq.isEnabled)
            updatePowerButton()
            updateEqSummary()
        }

        knobBass.value = eq.bassPercent
        txtBassValue.text = "${eq.bassPercent}%"
        knobBass.onValueChanged = { v ->
            eq.setBass(v)
            txtBassValue.text = "$v%"
            updateEqSummary()
        }

        knobTreble.value = eq.treblePercent
        txtTrebleValue.text = "${eq.treblePercent}%"
        knobTreble.onValueChanged = { v ->
            eq.setTreble(v)
            txtTrebleValue.text = "$v%"
            updateEqSummary()
        }

        eqCurveView.setBandLevels(eq.uiBandLevels)

        val bandFreqs = arrayOf("31Hz", "62Hz", "125Hz", "250Hz", "500Hz", "1kHz", "2kHz", "4kHz", "8kHz", "16kHz")
        layoutEqBands.removeAllViews()
        bandSliders.clear()
        bandGainTexts.clear()

        val inflater = LayoutInflater.from(this)
        for (i in bandFreqs.indices) {
            val bandView = inflater.inflate(R.layout.item_eq_band, layoutEqBands, false)
            val txtGain = bandView.findViewById<TextView>(R.id.txtBandGain)
            val slider = bandView.findViewById<VerticalSliderView>(R.id.sliderBand)
            val txtFreq = bandView.findViewById<TextView>(R.id.txtBandFreq)

            txtFreq.text = bandFreqs[i]
            slider.value = eq.uiBandLevels[i]
            val gainDb = (slider.value * 12).toInt()
            txtGain.text = if (gainDb > 0) "+$gainDb dB" else "$gainDb dB"

            slider.onValueChanged = { v ->
                val currentDb = (v * 12).toInt()
                txtGain.text = if (currentDb > 0) "+$currentDb dB" else "$currentDb dB"
                eq.setUIBandLevel(i, v)
                eqCurveView.setBandLevel(i, v)
                updateEqSummary()
            }

            bandSliders.add(slider)
            bandGainTexts.add(txtGain)
            layoutEqBands.addView(bandView)
        }

        val adapter = ArrayAdapter(this, R.layout.item_spinner_dropdown, eq.presetNames)
        adapter.setDropDownViewResource(R.layout.item_spinner_dropdown)
        spinnerPresets.adapter = adapter

        spinnerPresets.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>?, view: View?, position: Int, id: Long) {
                val preset = eq.presetNames[position]
                eq.applyPreset(preset)
                for (b in bandSliders.indices) {
                    bandSliders[b].value = eq.uiBandLevels[b]
                    val db = (eq.uiBandLevels[b] * 12).toInt()
                    bandGainTexts[b].text = if (db > 0) "+$db dB" else "$db dB"
                }
                eqCurveView.setBandLevels(eq.uiBandLevels)
                updateEqSummary()
            }
            override fun onNothingSelected(parent: AdapterView<*>?) {}
        }

        btnEqReset.setOnClickListener {
            eq.reset()
            knobBass.value = 0
            knobTreble.value = 0
            txtBassValue.text = "0%"
            txtTrebleValue.text = "0%"
            for (b in bandSliders.indices) {
                bandSliders[b].value = 0f
                bandGainTexts[b].text = "0 dB"
            }
            eqCurveView.setBandLevels(eq.uiBandLevels)
            updateEqSummary()
            spinnerPresets.setSelection(0)
            Toast.makeText(this, "Equalizer reset to Flat", Toast.LENGTH_SHORT).show()
        }

        updateEqSummary()
    }

    private fun updateEqSummary() {
        val eq = musicService?.equalizerManager ?: return
        val state = if (eq.isEnabled) "ON" else "BYPASS"
        txtEqSummary.text = "EQ $state • Bass ${eq.bassPercent}% • Treble ${eq.treblePercent}%"
    }

    private fun updatePlayerUI() {
        val service = musicService ?: return
        val song = service.getCurrentSong() ?: return

        txtPlayerTitle.text = song.title
        txtPlayerArtist.text = "${song.artist} • ${song.album}"
        txtMiniTitle.text = song.title
        txtMiniArtist.text = song.artist

        val isFav = favoritesManager.isFavorite(song.id)
        btnPlayerFavorite.setImageResource(if (isFav) R.drawable.ic_favorite else R.drawable.ic_favorite_border)
        btnPlayerFavorite.setColorFilter(if (isFav) Color.parseColor("#ec4899") else Color.parseColor("#64748b"))

        songAdapter.setCurrentPlayingId(song.id)

        val ext = song.dataPath.substringAfterLast('.', "MP3").uppercase(Locale.ROOT)
        txtAudioBadge.text = "$ext • Hi-Res 24-bit"

        updatePlayPauseButton()
    }

    private fun updatePlayPauseButton() {
        val isPlaying = musicService?.isPlaying() == true
        val icon = if (isPlaying) R.drawable.ic_pause else R.drawable.ic_play
        btnPlayPause.setImageResource(icon)
        btnMiniPlayPause.setImageResource(icon)
    }

    private val progressRunnable = object : Runnable {
        override fun run() {
            musicService?.let { service ->
                if (!isSeeking && service.isPlaying()) {
                    val pos = service.getCurrentPosition()
                    val dur = service.getDuration()

                    if (dur > 0) {
                        waveformSeekBar.progress = pos.toFloat() / dur
                        txtCurrentTime.text = formatTime(pos)
                        txtTotalTime.text = formatTime(dur)
                    }
                    updatePlayPauseButton()
                }
            }
            progressHandler.postDelayed(this, 300)
        }
    }

    private fun formatTime(millis: Long): String {
        val totalSec = millis / 1000
        val m = totalSec / 60
        val s = totalSec % 60
        return String.format(Locale.getDefault(), "%02d:%02d", m, s)
    }

    private fun checkPermissionsAndStart() {
        val permissions = mutableListOf<String>()

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.READ_MEDIA_AUDIO) != PackageManager.PERMISSION_GRANTED) {
                permissions.add(Manifest.permission.READ_MEDIA_AUDIO)
            }
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
                permissions.add(Manifest.permission.POST_NOTIFICATIONS)
            }
        } else {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.READ_EXTERNAL_STORAGE) != PackageManager.PERMISSION_GRANTED) {
                permissions.add(Manifest.permission.READ_EXTERNAL_STORAGE)
            }
        }

        if (permissions.isNotEmpty()) {
            ActivityCompat.requestPermissions(this, permissions.toTypedArray(), 101)
        } else {
            startPlayerService()
            loadLibrary()
        }
    }

    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<out String>, grantResults: IntArray) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        startPlayerService()
        loadLibrary()
    }

    private fun startPlayerService() {
        val intent = Intent(this, MusicService::class.java)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            ContextCompat.startForegroundService(this, intent)
        } else {
            startService(intent)
        }
        bindService(intent, serviceConnection, Context.BIND_AUTO_CREATE)
    }

    private fun loadLibrary() {
        txtSongCount.text = "Scanning music library..."
        lifecycleScope.launch {
            val songs = MediaScanner.scanMedia(this@MainActivity)
            selectCategory(currentCategory)
        }
    }

    override fun onResume() {
        super.onResume()
        progressHandler.post(progressRunnable)
    }

    override fun onPause() {
        progressHandler.removeCallbacks(progressRunnable)
        super.onPause()
    }

    override fun onDestroy() {
        progressHandler.removeCallbacks(progressRunnable)
        if (isBound) {
            unbindService(serviceConnection)
            isBound = false
        }
        super.onDestroy()
    }
}

package com.lyy.music

import android.Manifest
import android.app.Activity
import android.os.Build
import android.os.Bundle
import android.content.pm.PackageManager
import android.provider.MediaStore
import android.media.MediaPlayer
import android.graphics.BitmapFactory
import android.graphics.Bitmap
import android.graphics.Color
import android.view.Gravity
import android.view.View
import android.widget.*
import android.content.ContentUris

data class Song(
    val id: Long,
    val title: String,
    val artist: String,
    val album: String
)

class MainActivity : Activity() {

    private val songs = mutableListOf<Song>()
    private var player: MediaPlayer? = null
    private var current = 0
    private var shuffle = false
    private var repeat = false

    private lateinit var title: TextView
    private lateinit var artist: TextView
    private lateinit var cover: ImageView
    private lateinit var status: TextView
    private lateinit var list: LinearLayout
    private lateinit var shuffleButton: Button
    private lateinit var repeatButton: Button

    private val purple = Color.rgb(174, 105, 255)
    private val dark = Color.rgb(12, 10, 18)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        buildScreen()
        checkPermission()
    }

    private fun buildScreen() {
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(22, 28, 22, 16)
            setBackgroundColor(dark)
        }

        val logo = TextView(this).apply {
            text = "L"
            textSize = 46f
            gravity = Gravity.CENTER
            setTextColor(purple)
        }
        root.addView(logo)

        val heading = TextView(this).apply {
            text = "LYY"
            textSize = 25f
            gravity = Gravity.CENTER
            setTextColor(Color.WHITE)
        }
        root.addView(heading)

        status = TextView(this).apply {
            text = "Tu música, a tu manera"
            textSize = 13f
            gravity = Gravity.CENTER
            setTextColor(Color.LTGRAY)
        }
        root.addView(status)

        cover = ImageView(this).apply {
            scaleType = ImageView.ScaleType.CENTER_CROP
            setBackgroundColor(Color.rgb(45, 25, 65))
        }

        val coverBox = FrameLayout(this).apply {
            addView(cover, FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT
            ))
        }

        root.addView(coverBox, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, 260
        ).apply {
            setMargins(12, 25, 12, 20)
        })

        title = TextView(this).apply {
            text = "Selecciona una canción"
            textSize = 21f
            gravity = Gravity.CENTER
            setTextColor(Color.WHITE)
        }
        root.addView(title)

        artist = TextView(this).apply {
            text = "Tu biblioteca musical"
            textSize = 14f
            gravity = Gravity.CENTER
            setTextColor(Color.LTGRAY)
        }
        root.addView(artist)

        val controls = LinearLayout(this).apply {
            gravity = Gravity.CENTER
            orientation = LinearLayout.HORIZONTAL
        }

        shuffleButton = Button(this).apply {
            text = "🔀"
            setOnClickListener {
                shuffle = !shuffle
                text = if (shuffle) "🔀 ON" else "🔀"
            }
        }

        val previous = Button(this).apply {
            text = "⏮"
            setOnClickListener { previousSong() }
        }

        val play = Button(this).apply {
            text = "▶"
            setOnClickListener { playSong(current) }
        }

        val next = Button(this).apply {
            text = "⏭"
            setOnClickListener { nextSong() }
        }

        repeatButton = Button(this).apply {
            text = "🔁"
            setOnClickListener {
                repeat = !repeat
                text = if (repeat) "🔂 ON" else "🔁"
            }
        }

        controls.addView(shuffleButton)
        controls.addView(previous)
        controls.addView(play)
        controls.addView(next)
        controls.addView(repeatButton)
        root.addView(controls)

        val libraryTitle = TextView(this).apply {
            text = "MI BIBLIOTECA"
            textSize = 16f
            setTextColor(purple)
            setPadding(4, 20, 4, 10)
        }
        root.addView(libraryTitle)

        val scroll = ScrollView(this)
        list = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
        }
        scroll.addView(list)

        root.addView(scroll, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f
        ))

        setContentView(root)
    }

    private fun checkPermission() {
        val permission = if (Build.VERSION.SDK_INT >= 33) {
            Manifest.permission.READ_MEDIA_AUDIO
        } else {
            Manifest.permission.READ_EXTERNAL_STORAGE
        }

        if (checkSelfPermission(permission) == PackageManager.PERMISSION_GRANTED) {
            loadSongs()
        } else {
            requestPermissions(arrayOf(permission), 100)
        }
    }

    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<out String>,
        grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == 100 &&
            grantResults.isNotEmpty() &&
            grantResults[0] == PackageManager.PERMISSION_GRANTED
        ) {
            loadSongs()
        } else {
            status.text = "Necesitamos permiso para encontrar tu música"
        }
    }

    private fun loadSongs() {
        songs.clear()
        list.removeAllViews()

        val projection = arrayOf(
            MediaStore.Audio.Media._ID,
            MediaStore.Audio.Media.TITLE,
            MediaStore.Audio.Media.ARTIST,
            MediaStore.Audio.Media.ALBUM
        )

        val selection = "${MediaStore.Audio.Media.IS_MUSIC} != 0"

        contentResolver.query(
            MediaStore.Audio.Media.EXTERNAL_CONTENT_URI,
            projection,
            selection,
            null,
            "${MediaStore.Audio.Media.TITLE} ASC"
        )?.use { cursor ->
            while (cursor.moveToNext()) {
                songs.add(
                    Song(
                        cursor.getLong(0),
                        cursor.getString(1) ?: "Sin título",
                        cursor.getString(2) ?: "Artista desconocido",
                        cursor.getString(3) ?: "Álbum desconocido"
                    )
                )
            }
        }

        status.text = "${songs.size} canciones encontradas"

        songs.forEachIndexed { index, song ->
            val item = TextView(this).apply {
                text = "${song.title}\n${song.artist}"
                textSize = 15f
                setTextColor(Color.WHITE)
                setPadding(12, 14, 12, 14)
                setOnClickListener { playSong(index) }
            }
            list.addView(item)
        }
    }

    private fun playSong(index: Int) {
        if (songs.isEmpty()) return

        current = index.coerceIn(0, songs.lastIndex)
        val song = songs[current]
        val uri = ContentUris.withAppendedId(
            MediaStore.Audio.Media.EXTERNAL_CONTENT_URI,
            song.id
        )

        try {
            player?.release()
            player = MediaPlayer().apply {
                setDataSource(this@MainActivity, uri)
                setOnCompletionListener {
                    if (repeat) {
                        seekTo(0)
                        start()
                    } else {
                        nextSong()
                    }
                }
                prepare()
                start()
            }

            title.text = song.title
            artist.text = "${song.artist} • ${song.album}"
            loadCover(song.id)
            status.text = "Reproduciendo"
        } catch (e: Exception) {
            status.text = "No se pudo reproducir esta canción"
        }
    }

    private fun loadCover(id: Long) {
        cover.setImageDrawable(null)
        val uri = ContentUris.withAppendedId(
            MediaStore.Audio.Media.EXTERNAL_CONTENT_URI,
            id
        )

        try {
            val retriever = android.media.MediaMetadataRetriever()
            retriever.setDataSource(this, uri)
            val bytes = retriever.embeddedPicture
            if (bytes != null) {
                val bitmap = BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
                cover.setImageBitmap(bitmap)
            }
            retriever.release()
        } catch (_: Exception) {
            cover.setBackgroundColor(Color.rgb(55, 25, 85))
        }
    }

    private fun nextSong() {
        if (songs.isEmpty()) return
        val next = if (shuffle) {
            songs.indices.random()
        } else {
            (current + 1) % songs.size
        }
        playSong(next)
    }

    private fun previousSong() {
        if (songs.isEmpty()) return
        val previous = if (player?.currentPosition ?: 0 > 3000) {
            current
        } else {
            (current - 1 + songs.size) % songs.size
        }
        playSong(previous)
    }

    override fun onDestroy() {
        player?.release()
        player = null
        super.onDestroy()
    }
}
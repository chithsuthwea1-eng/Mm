package com.example.musicplayer

import android.Manifest
import android.content.ContentUris
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.MediaStore
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer

private val Black = Color(0xFF050505)
private val Panel = Color(0xFF151515)
private val Purple = Color(0xFFB69CFF)
private val Gray = Color(0xFF9B9B9B)

data class Track(val title: String, val artist: String, val uri: Uri)

class MainActivity : ComponentActivity() {
    private lateinit var player: ExoPlayer

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        player = ExoPlayer.Builder(this).build()
        setContent {
            MaterialTheme(colorScheme = darkColorScheme(
                background = Black, surface = Panel, primary = Purple,
                onBackground = Color.White, onSurface = Color.White
            )) {
                MusicPlayerScreen(player = player, loadTracks = { loadLocalTracks() })
            }
        }
    }

    private fun loadLocalTracks(): List<Track> {
        val result = mutableListOf<Track>()
        val collection = MediaStore.Audio.Media.EXTERNAL_CONTENT_URI
        val projection = arrayOf(
            MediaStore.Audio.Media._ID,
            MediaStore.Audio.Media.TITLE,
            MediaStore.Audio.Media.ARTIST
        )
        contentResolver.query(
            collection, projection, "${MediaStore.Audio.Media.IS_MUSIC} != 0",
            null, "${MediaStore.Audio.Media.TITLE} COLLATE NOCASE ASC"
        )?.use { cursor ->
            val idCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media._ID)
            val titleCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.TITLE)
            val artistCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ARTIST)
            while (cursor.moveToNext()) {
                val id = cursor.getLong(idCol)
                val title = cursor.getString(titleCol) ?: "Unknown title"
                val artist = cursor.getString(artistCol)?.takeUnless { it == "<unknown>" } ?: "Unknown artist"
                result += Track(title, artist, ContentUris.withAppendedId(collection, id))
            }
        }
        return result
    }

    override fun onDestroy() {
        player.release()
        super.onDestroy()
    }
}

@Composable
private fun MusicPlayerScreen(player: ExoPlayer, loadTracks: () -> List<Track>) {
    val context = LocalContext.current
    val permission = if (Build.VERSION.SDK_INT >= 33)
        Manifest.permission.READ_MEDIA_AUDIO else Manifest.permission.READ_EXTERNAL_STORAGE
    var tracks by remember { mutableStateOf(emptyList<Track>()) }
    var selected by remember { mutableIntStateOf(-1) }
    var playing by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf("Scan your device to find music.") }
    var showUrlDialog by remember { mutableStateOf(false) }
    var streamUrl by remember { mutableStateOf("") }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            tracks = loadTracks()
            message = "${tracks.size} songs found"
        } else message = "Permission is needed to scan local audio."
    }

    DisposableEffect(player) {
        val listener = object : Player.Listener {
            override fun onIsPlayingChanged(isPlaying: Boolean) { playing = isPlaying }
        }
        player.addListener(listener)
        onDispose { player.removeListener(listener) }
    }

    fun scanLibrary() {
        val granted = ContextCompat.checkSelfPermission(context, permission) == PackageManager.PERMISSION_GRANTED
        if (granted) {
            tracks = loadTracks()
            message = "${tracks.size} songs found"
        } else permissionLauncher.launch(permission)
    }

    fun playTrack(index: Int) {
        if (index in tracks.indices) {
            selected = index
            player.setMediaItem(MediaItem.fromUri(tracks[index].uri))
            player.prepare()
            player.play()
        }
    }

    Column(Modifier.fillMaxSize().background(Black).statusBarsPadding().padding(horizontal = 20.dp)) {
        Spacer(Modifier.height(20.dp))
        Text("MUSIC PLAYER", color = Purple, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 2.sp)
        Text("Your sound.", color = Color.White, fontSize = 31.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(20.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Button(onClick = { scanLibrary() }, colors = ButtonDefaults.buttonColors(containerColor = Purple, contentColor = Color.Black)) {
                Icon(Icons.Default.MusicNote, null)
                Spacer(Modifier.width(6.dp))
                Text("Scan library")
            }
            OutlinedButton(onClick = { showUrlDialog = true }) { Text("Play URL") }
        }
        Spacer(Modifier.height(10.dp))
        Text(message, color = Gray, fontSize = 13.sp)
        Spacer(Modifier.height(18.dp))
        Text("YOUR LIBRARY", color = Color.White, fontWeight = FontWeight.Bold, letterSpacing = 1.3.sp)
        Spacer(Modifier.height(10.dp))
        if (tracks.isEmpty()) {
            Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(Icons.Default.MusicNote, null, tint = Color.DarkGray, modifier = Modifier.size(52.dp))
                    Spacer(Modifier.height(8.dp))
                    Text("No songs loaded", color = Gray)
                    Text("Tap Scan library to begin", color = Color.Gray, fontSize = 12.sp)
                }
            }
        } else {
            LazyColumn(Modifier.weight(1f), contentPadding = PaddingValues(bottom = 12.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                itemsIndexed(tracks) { index, track ->
                    Row(
                        Modifier.fillMaxWidth().background(
                            if (selected == index) Color(0xFF282238) else Panel,
                            RoundedCornerShape(14.dp)
                        ).clickable { playTrack(index) }.padding(13.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(Modifier.size(42.dp).background(Color(0xFF282238), RoundedCornerShape(10.dp)), contentAlignment = Alignment.Center) {
                            Icon(Icons.Default.MusicNote, null, tint = Purple)
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(track.title, color = Color.White, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(track.artist, color = Gray, fontSize = 12.sp, maxLines = 1)
                        }
                        if (selected == index && playing) Text("PLAYING", color = Purple, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
        Surface(color = Panel, shape = RoundedCornerShape(20.dp), modifier = Modifier.fillMaxWidth().padding(bottom = 18.dp)) {
            Column(Modifier.padding(16.dp)) {
                Text("NOW PLAYING", color = Purple, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.5.sp)
                Spacer(Modifier.height(5.dp))
                Text(if (selected in tracks.indices) tracks[selected].title else "Choose a song", color = Color.White, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(if (selected in tracks.indices) tracks[selected].artist else "Offline library / online stream", color = Gray, fontSize = 12.sp)
                Spacer(Modifier.height(10.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = { if (tracks.isNotEmpty()) playTrack(if (selected > 0) selected - 1 else tracks.lastIndex) }) {
                        Icon(Icons.Default.SkipPrevious, null, tint = Color.White, modifier = Modifier.size(30.dp))
                    }
                    FilledIconButton(
                        onClick = {
                            if (player.isPlaying) player.pause()
                            else if (player.mediaItemCount > 0) player.play()
                        },
                        colors = IconButtonDefaults.filledIconButtonColors(containerColor = Purple, contentColor = Color.Black),
                        modifier = Modifier.size(54.dp)
                    ) { Icon(if (playing) Icons.Default.Pause else Icons.Default.PlayArrow, null, modifier = Modifier.size(32.dp)) }
                    IconButton(onClick = { if (tracks.isNotEmpty()) playTrack(if (selected < tracks.lastIndex) selected + 1 else 0) }) {
                        Icon(Icons.Default.SkipNext, null, tint = Color.White, modifier = Modifier.size(30.dp))
                    }
                }
            }
        }
    }

    if (showUrlDialog) {
        AlertDialog(
            onDismissRequest = { showUrlDialog = false },
            title = { Text("Play online audio") },
            text = {
                OutlinedTextField(
                    value = streamUrl, onValueChange = { streamUrl = it },
                    label = { Text("Direct audio URL") }, singleLine = true
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    val url = streamUrl.trim()
                    if (url.startsWith("https://") || url.startsWith("http://")) {
                        player.setMediaItem(MediaItem.fromUri(url))
                        player.prepare()
                        player.play()
                        selected = -1
                        message = "Online stream"
                        showUrlDialog = false
                    } else message = "Enter a valid HTTP(S) audio URL."
                }) { Text("PLAY") }
            },
            dismissButton = { TextButton(onClick = { showUrlDialog = false }) { Text("CANCEL") } },
            containerColor = Panel
        )
    }
}

package com.nanomusic.app

import android.net.Uri
import android.os.Bundle
import android.provider.OpenableColumns
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.LibraryMusic
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.*
import androidx.compose.runtime.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.media3.common.MediaItem
import androidx.media3.exoplayer.ExoPlayer

private val Background = Color(0xFF090D0B)
private val SurfaceDark = Color(0xFF151C18)
private val Accent = Color(0xFF28D17C)
private val MainText = Color(0xFFF4F7F5)
private val MutedText = Color(0xFF9AA69F)

private data class LocalTrack(val uri: Uri, val title: String)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { NanoMusicApp() }
    }
}

@Composable
private fun NanoMusicApp() {
    val context = LocalContext.current
    val tracks = remember { mutableStateListOf<LocalTrack>() }
    var libraryLoaded by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        val saved = context.getSharedPreferences("nano_music_library", android.content.Context.MODE_PRIVATE)
            .getString("tracks", "[]") ?: "[]"
        val restored = withContext(Dispatchers.IO) {
            runCatching {
                val array = JSONArray(saved)
                buildList {
                    for (index in 0 until array.length()) {
                        val item = array.optJSONObject(index) ?: continue
                        val uri = Uri.parse(item.optString("uri"))
                        val title = item.optString("title", "Unknown audio")
                        val accessible = runCatching {
                            context.contentResolver.openFileDescriptor(uri, "r")?.use { true } ?: false
                        }.getOrDefault(false)
                        if (accessible) add(LocalTrack(uri, title))
                    }
                }
            }.getOrDefault(emptyList())
        }
        tracks.addAll(restored)
        libraryLoaded = true
    }

    LaunchedEffect(tracks.size, libraryLoaded) {
        if (libraryLoaded) {
            val array = JSONArray()
            tracks.forEach { track ->
                array.put(JSONObject().put("uri", track.uri.toString()).put("title", track.title))
            }
            context.getSharedPreferences("nano_music_library", android.content.Context.MODE_PRIVATE)
                .edit().putString("tracks", array.toString()).apply()
        }
    }
    var selectedTrack by remember { mutableStateOf<LocalTrack?>(null) }
    var isPlaying by remember { mutableStateOf(false) }
    val player = remember { ExoPlayer.Builder(context).build() }

    DisposableEffect(player) {
        onDispose { player.release() }
    }

    val picker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenMultipleDocuments()
    ) { uris ->
        uris.forEach { uri ->
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            }
            val title = context.contentResolver.query(
                uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null
            )?.use { cursor ->
                if (cursor.moveToFirst()) {
                    cursor.getString(cursor.getColumnIndexOrThrow(OpenableColumns.DISPLAY_NAME))
                } else null
            } ?: "Unknown audio"
            if (tracks.none { it.uri == uri }) tracks.add(LocalTrack(uri, title))
        }
    }

    fun playTrack(track: LocalTrack) {
        selectedTrack = track
        player.setMediaItem(MediaItem.fromUri(track.uri))
        player.prepare()
        player.play()
        isPlaying = true
    }

    MaterialTheme(
        colorScheme = darkColorScheme(
            primary = Accent,
            background = Background,
            surface = SurfaceDark,
            onBackground = MainText,
            onSurface = MainText
        )
    ) {
        Scaffold(
            containerColor = Background,
            bottomBar = {
                if (selectedTrack != null) {
                    Row(
                        modifier = Modifier.fillMaxWidth().background(SurfaceDark).padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Default.MusicNote, contentDescription = null, tint = Accent)
                        Spacer(Modifier.width(10.dp))
                        Column(Modifier.weight(1f)) {
                            Text(selectedTrack?.title.orEmpty(), color = MainText, maxLines = 1)
                            Text("Now playing", color = MutedText, style = MaterialTheme.typography.labelSmall)
                        }
                        IconButton(onClick = {
                            if (isPlaying) player.pause() else player.play()
                            isPlaying = !isPlaying
                        }) {
                            Icon(
                                if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                                contentDescription = if (isPlaying) "Pause" else "Play",
                                tint = Accent
                            )
                        }
                    }
                }
            }
        ) { padding ->
            Column(
                modifier = Modifier.fillMaxSize().padding(padding).padding(horizontal = 20.dp)
            ) {
                Spacer(Modifier.height(28.dp))
                Text("NANO", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Black, color = MainText)
                Text("M U S I C", style = MaterialTheme.typography.labelMedium, color = Accent)
                Spacer(Modifier.height(28.dp))
                Text("Your music. Your space.", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold, color = MainText)
                Text("Put your own music library in one place.", color = MutedText)
                Spacer(Modifier.height(22.dp))
                Button(
                    onClick = { picker.launch(arrayOf("audio/*")) },
                    modifier = Modifier.fillMaxWidth().height(54.dp),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Icon(Icons.Default.Add, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("Upload Music")
                }
                Spacer(Modifier.height(26.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.LibraryMusic, contentDescription = null, tint = Accent)
                    Spacer(Modifier.width(8.dp))
                    Text("Your Library", color = MainText, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.weight(1f))
                    Text("${tracks.size} tracks", color = MutedText, style = MaterialTheme.typography.labelMedium)
                }
                Spacer(Modifier.height(10.dp))
                if (tracks.isEmpty()) {
                    Box(
                        modifier = Modifier.fillMaxWidth().weight(1f).background(SurfaceDark, RoundedCornerShape(18.dp)).padding(24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(Icons.Default.MusicNote, contentDescription = null, tint = MutedText, modifier = Modifier.size(36.dp))
                            Spacer(Modifier.height(10.dp))
                            Text("Your library is empty", color = MainText, fontWeight = FontWeight.SemiBold)
                            Text("Tap Upload Music to choose audio files.", color = MutedText)
                        }
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(tracks, key = { it.uri.toString() }) { track ->
                            Row(
                                modifier = Modifier.fillMaxWidth().background(SurfaceDark, RoundedCornerShape(14.dp))
                                    .clickable { playTrack(track) }.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Default.MusicNote, contentDescription = null, tint = Accent)
                                Spacer(Modifier.width(12.dp))
                                Text(track.title, color = MainText, maxLines = 1, modifier = Modifier.weight(1f))
                                Icon(Icons.Default.PlayArrow, contentDescription = "Play", tint = Accent)
                                IconButton(onClick = {
                                    if (selectedTrack?.uri == track.uri) {
                                        player.pause()
                                        selectedTrack = null
                                        isPlaying = false
                                    }
                                    tracks.remove(track)
                                }) {
                                    Icon(Icons.Default.Delete, contentDescription = "Remove from library", tint = MutedText)
                                }
                            }
                        }
                    }
                }
                Spacer(Modifier.height(12.dp))
            }
        }
    }
}

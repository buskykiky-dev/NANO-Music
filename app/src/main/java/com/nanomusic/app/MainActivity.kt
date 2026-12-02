package com.nanomusic.app

import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Album
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.LibraryMusic
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer

private val NanoGreen = Color(0xFF1DB954)
private val NanoBackground = Color(0xFF101010)
private val NanoSurface = Color(0xFF1B1B1B)
private val NanoMuted = Color(0xFFAAAAAA)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { NanoMusicApp() }
    }
}

@Composable
private fun NanoMusicApp() {
    val context = androidx.compose.ui.platform.LocalContext.current
    val player = remember {
        ExoPlayer.Builder(context).build().apply {
            repeatMode = Player.REPEAT_MODE_OFF
        }
    }
    var selectedTab by remember { mutableIntStateOf(0) }
    data class LocalTrack(val uri: Uri, val name: String)
    val tracks = remember { mutableStateListOf<LocalTrack>() }
    var selectedUri by remember { mutableStateOf<Uri?>(null) }
    var trackName by remember { mutableStateOf("Pilih musik untuk mulai") }
    var isPlaying by remember { mutableStateOf(false) }

    DisposableEffect(player) {
        val listener = object : Player.Listener {
            override fun onIsPlayingChanged(playing: Boolean) {
                isPlaying = playing
            }
        }
        player.addListener(listener)
        onDispose {
            player.removeListener(listener)
            player.release()
        }
    }

    val audioPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenMultipleDocuments()
    ) { uris ->
        uris.forEach { uri ->
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            }
            val displayName = runCatching {
                context.contentResolver.query(uri, arrayOf(android.provider.OpenableColumns.DISPLAY_NAME), null, null, null)
                    ?.use { cursor ->
                        if (cursor.moveToFirst()) cursor.getString(0) else null
                    }
            }.getOrNull() ?: uri.lastPathSegment?.substringAfterLast('/') ?: "Audio pilihan"
            if (tracks.none { it.uri == uri }) tracks.add(LocalTrack(uri, displayName))
        }
        uris.firstOrNull()?.let { uri ->
            val track = tracks.firstOrNull { it.uri == uri }
            selectedUri = uri
            trackName = track?.name ?: "Audio pilihan"
            player.setMediaItem(MediaItem.fromUri(uri))
            player.prepare()
            player.play()
        }
    }
    val browseAudio: () -> Unit = { audioPicker.launch(arrayOf("audio/*")) }

    MaterialTheme {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = NanoBackground,
            contentColor = Color.White
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 22.dp, vertical = 20.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .clip(RoundedCornerShape(13.dp))
                            .background(NanoGreen),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("N", color = Color.Black, fontSize = 25.sp, fontWeight = FontWeight.Black)
                    }
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Text("NANO", fontSize = 21.sp, fontWeight = FontWeight.Black, letterSpacing = 2.sp)
                        Text("MUSIC", color = NanoGreen, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 3.sp)
                    }
                    Spacer(Modifier.weight(1f))
                    Icon(Icons.Default.Favorite, contentDescription = "Favorites", tint = NanoGreen)
                }

                when (selectedTab) {
                    0 -> HomeScreen(
                        trackName = trackName,
                        tracks = tracks,
                        onPlayTrack = { track ->
                            selectedUri = track.uri
                            trackName = track.name
                            player.setMediaItem(MediaItem.fromUri(track.uri))
                            player.prepare()
                            player.play()
                        },
                        onBrowse = browseAudio
                    )
                    1 -> SearchScreen(onBrowse = browseAudio)
                    else -> LibraryScreen(
                        trackName = if (selectedUri == null) null else trackName,
                        onBrowse = { audioPicker.launch(arrayOf("audio/*")) }
                    )
                }

                if (selectedUri != null) {
                    MiniPlayer(
                        title = trackName,
                        isPlaying = isPlaying,
                        onPlayPause = {
                            if (player.isPlaying) player.pause() else player.play()
                        }
                    )
                }

                NavigationBar(containerColor = Color(0xFF080808), contentColor = NanoGreen) {
                    NavigationBarItem(
                        selected = selectedTab == 0,
                        onClick = { selectedTab = 0 },
                        icon = { Icon(Icons.Default.Home, contentDescription = "Home") },
                        label = { Text("Home") }
                    )
                    NavigationBarItem(
                        selected = selectedTab == 1,
                        onClick = { selectedTab = 1 },
                        icon = { Icon(Icons.Default.Search, contentDescription = "Search") },
                        label = { Text("Search") }
                    )
                    NavigationBarItem(
                        selected = selectedTab == 2,
                        onClick = { selectedTab = 2 },
                        icon = { Icon(Icons.Default.LibraryMusic, contentDescription = "Library") },
                        label = { Text("Library") }
                    )
                }
            }
        }
    }
}

@Composable
private fun HomeScreen(trackName: String, tracks: List<LocalTrack>, onPlayTrack: (LocalTrack) -> Unit, onBrowse: () -> Unit) {
    LazyColumn(
        modifier = Modifier.fillMaxWidth().weight(1f),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 20.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        item {
            Text("Selamat datang", color = NanoMuted, fontSize = 14.sp)
            Text("Temukan musikmu.", fontSize = 29.sp, fontWeight = FontWeight.Bold)
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                FeatureTile("Playlist", Icons.Default.Album, Modifier.weight(1f))
                FeatureTile("Favorit", Icons.Default.Favorite, Modifier.weight(1f))
            }
        }
        item {
            Text("Mulai mendengarkan", fontSize = 20.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(NanoSurface).padding(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                MusicArtwork()
                Spacer(Modifier.width(14.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text("Musik dari perangkat", fontWeight = FontWeight.SemiBold)
                    Text("Putar koleksi audio milikmu", color = NanoMuted, fontSize = 12.sp)
                }
                Icon(Icons.Default.FolderOpen, contentDescription = null, tint = NanoGreen)
            }
        }
        item {
            Button(
                onClick = onBrowse,
                modifier = Modifier.fillMaxWidth().height(54.dp),
                colors = ButtonDefaults.buttonColors(containerColor = NanoGreen, contentColor = Color.Black),
                shape = RoundedCornerShape(28.dp)
            ) {
                Icon(Icons.Default.FolderOpen, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("Upload Music", fontWeight = FontWeight.Bold)
            }
        }
        item {
            Text("Lagu di perangkat (${tracks.size})", fontSize = 20.sp, fontWeight = FontWeight.Bold)
        }
        items(tracks.size) { index ->
            val track = tracks[index]
            Row(modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(NanoSurface).clickable { onPlayTrack(track) }.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                MusicArtwork()
                Spacer(Modifier.width(12.dp))
                Text(track.name, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                Icon(Icons.Default.PlayArrow, contentDescription = "Putar ${track.name}", tint = NanoGreen)
            }
        }
        item {
            Text("Sedang dipilih", color = NanoMuted, fontSize = 13.sp)
            Text(trackName, fontSize = 16.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
private fun SearchScreen(onBrowse: () -> Unit) {
    Column(
        modifier = Modifier.fillMaxSize().padding(22.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        Text("Cari musik", fontSize = 29.sp, fontWeight = FontWeight.Bold)
        Text("Pilih lagu dari penyimpanan perangkat untuk mulai mendengarkan.", color = NanoMuted)
        Button(
            onClick = onBrowse,
            colors = ButtonDefaults.buttonColors(containerColor = NanoGreen, contentColor = Color.Black)
        ) {
            Icon(Icons.Default.Search, contentDescription = null)
            Spacer(Modifier.width(8.dp))
            Text("Telusuri file audio")
        }
    }
}

@Composable
private fun LibraryScreen(tracks: List<LocalTrack>, onPlayTrack: (LocalTrack) -> Unit, onBrowse: () -> Unit) {
    Column(
        modifier = Modifier.fillMaxWidth().weight(1f).padding(22.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text("Koleksi kamu", fontSize = 29.sp, fontWeight = FontWeight.Bold)
        Row(
            modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(NanoSurface)
                .clickable(onClick = onBrowse).padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            MusicArtwork()
            Spacer(Modifier.width(14.dp))
            Column {
                Text("File musik", fontWeight = FontWeight.SemiBold)
                Text("${tracks.size} lagu ditambahkan", color = NanoMuted, fontSize = 12.sp)
            }
        }
        tracks.forEach { track ->
            Row(modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(NanoSurface).clickable { onPlayTrack(track) }.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                MusicArtwork()
                Spacer(Modifier.width(12.dp))
                Text(track.name, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                Icon(Icons.Default.PlayArrow, contentDescription = "Putar", tint = NanoGreen)
            }
        }
        Text("Lagu yang dipilih akan tersedia selama akses file tetap diizinkan.", color = NanoMuted, fontSize = 13.sp)
    }
}

@Composable
private fun FeatureTile(title: String, icon: androidx.compose.ui.graphics.vector.ImageVector, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier.clip(RoundedCornerShape(14.dp)).background(NanoSurface).padding(14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = null, tint = NanoGreen)
        Spacer(Modifier.width(9.dp))
        Text(title, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
    }
}

@Composable
private fun MusicArtwork() {
    Box(
        modifier = Modifier.size(54.dp).clip(RoundedCornerShape(12.dp))
            .background(Color(0xFF263B30)),
        contentAlignment = Alignment.Center
    ) {
        Icon(Icons.Default.MusicNote, contentDescription = null, tint = NanoGreen, modifier = Modifier.size(30.dp))
    }
}

@Composable
private fun MiniPlayer(title: String, isPlaying: Boolean, onPlayPause: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp)
            .clip(RoundedCornerShape(14.dp)).background(Color(0xFF252525)).padding(horizontal = 12.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        MusicArtwork()
        Spacer(Modifier.width(11.dp))
        Text(title, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis, fontSize = 13.sp)
        IconButton(onClick = onPlayPause) {
            Icon(
                if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                contentDescription = if (isPlaying) "Pause" else "Play",
                tint = NanoGreen
            )
        }
    }
}

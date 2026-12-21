package com.suui67music.app

import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.media3.common.MediaItem
import androidx.media3.exoplayer.ExoPlayer

class MainActivity : ComponentActivity() {
    private var player: ExoPlayer? = null
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        player = ExoPlayer.Builder(this).build()
        setContent { MusicHome(player!!) }
    }
    override fun onDestroy() { player?.release(); player = null; super.onDestroy() }
}

@Composable
private fun MusicHome(player: ExoPlayer) {
    var track by remember { mutableStateOf("Choose something to play") }
    var playing by remember { mutableStateOf(false) }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        uri?.let {
            track = it.lastPathSegment?.substringAfterLast('/') ?: "Selected audio"
            player.setMediaItem(MediaItem.fromUri(it))
            player.prepare()
            player.play()
            playing = true
        }
    }
    val ink = Color(0xFFF7F3FF)
    val muted = Color(0xFFAAA4BB)
    Box(Modifier.fillMaxSize().background(Brush.linearGradient(listOf(Color(0xFF171322), Color(0xFF080A12), Color(0xFF21163B))))) {
        Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().padding(horizontal = 22.dp)) {
            Row(Modifier.fillMaxWidth().padding(top = 18.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("YOUR SOUND,", color = muted, fontSize = 11.sp, letterSpacing = 2.sp)
                    Text("unfiltered.", color = ink, fontSize = 27.sp, fontWeight = FontWeight.Bold)
                }
                Surface(color = Color.White.copy(alpha = .09f), shape = RoundedCornerShape(50)) {
                    Icon(Icons.Rounded.GraphicEq, null, tint = Color(0xFFD7B8FF), modifier = Modifier.padding(13.dp))
                }
            }
            Spacer(Modifier.height(30.dp))
            Text("LISTEN NOW", color = Color(0xFFD4B8FF), fontSize = 11.sp, letterSpacing = 2.sp, fontWeight = FontWeight.Bold)
            Text("Your library.\nYour atmosphere.", color = ink, fontSize = 34.sp, lineHeight = 39.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(top = 10.dp))
            Spacer(Modifier.height(24.dp))
            Surface(color = Color.White.copy(alpha = .075f), shape = RoundedCornerShape(28.dp), modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(20.dp)) {
                    Box(Modifier.fillMaxWidth().height(185.dp).background(Brush.linearGradient(listOf(Color(0xFF5B3A86), Color(0xFF171A34))), RoundedCornerShape(20.dp)), contentAlignment = Alignment.Center) {
                        Icon(Icons.Rounded.Album, null, tint = Color.White.copy(alpha = .8f), modifier = Modifier.size(78.dp))
                    }
                    Spacer(Modifier.height(18.dp))
                    Text("NOW PLAYING", color = muted, fontSize = 10.sp, letterSpacing = 2.sp)
                    Text(track, color = ink, fontSize = 17.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
                    Spacer(Modifier.height(14.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = { if (playing) player.pause() else player.play(); playing = !playing }) {
                            Icon(if (playing) Icons.Rounded.PauseCircleFilled else Icons.Rounded.PlayCircleFilled, null, tint = ink, modifier = Modifier.size(54.dp))
                        }
                        Spacer(Modifier.width(8.dp))
                        Text(if (playing) "Playing" else "Ready when you are", color = muted, fontSize = 13.sp)
                    }
                }
            }
            Spacer(Modifier.height(18.dp))
            Surface(color = Color.White.copy(alpha = .07f), shape = RoundedCornerShape(22.dp), modifier = Modifier.fillMaxWidth().clickable { picker.launch(arrayOf("audio/*")) }) {
                Row(Modifier.padding(18.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.FolderOpen, null, tint = Color(0xFFD7B8FF))
                    Spacer(Modifier.width(13.dp))
                    Column(Modifier.weight(1f)) {
                        Text("Import music", color = ink, fontWeight = FontWeight.SemiBold)
                        Text("Play audio stored on your phone", color = muted, fontSize = 12.sp)
                    }
                    Icon(Icons.Rounded.ChevronRight, null, tint = muted)
                }
            }
            Spacer(Modifier.weight(1f))
            Text("suuui67Music  •  YOUR PERSONAL PLAYER", color = muted, fontSize = 10.sp, letterSpacing = 1.sp, modifier = Modifier.align(Alignment.CenterHorizontally).padding(bottom = 14.dp))
        }
    }
}

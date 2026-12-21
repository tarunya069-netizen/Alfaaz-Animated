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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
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
        setContent { MusicHome(player!!) { action -> runOnUiThread { action() } } }
    }
    override fun onDestroy() { player?.release(); player = null; super.onDestroy() }
}

@Composable
private fun MusicHome(player: ExoPlayer, onMain: (() -> Unit) -> Unit) {
    var track by remember { mutableStateOf("Choose something to play") }
    var playing by remember { mutableStateOf(false) }
    var aiInput by remember { mutableStateOf("") }
    var aiBusy by remember { mutableStateOf(false) }
    var aiOpen by remember { mutableStateOf(false) }
    val aiMessages = remember { mutableStateListOf<AiChatClient.Message>() }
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
    val accent = Color(0xFFD7B8FF)
    Box(Modifier.fillMaxSize().background(Brush.linearGradient(listOf(Color(0xFF171322), Color(0xFF080A12), Color(0xFF21163B))))) {
        Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().padding(horizontal = 22.dp)) {
            Row(Modifier.fillMaxWidth().padding(top = 18.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("YOUR SOUND,", color = muted, fontSize = 11.sp, letterSpacing = 2.sp)
                    Text("unfiltered.", color = ink, fontSize = 27.sp, fontWeight = FontWeight.Bold)
                }
                Surface(color = Color.White.copy(alpha = .09f), shape = RoundedCornerShape(50)) {
                    Icon(Icons.Rounded.GraphicEq, null, tint = accent, modifier = Modifier.padding(13.dp))
                }
            }
            Spacer(Modifier.height(30.dp))
            Text("LISTEN NOW", color = accent, fontSize = 11.sp, letterSpacing = 2.sp, fontWeight = FontWeight.Bold)
            Text("Your library.\nYour atmosphere.", color = ink, fontSize = 34.sp, lineHeight = 39.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(top = 10.dp))
            Spacer(Modifier.height(24.dp))
            Surface(color = Color.White.copy(alpha = .075f), shape = RoundedCornerShape(28.dp), modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(20.dp)) {
                    Box(Modifier.fillMaxWidth().height(150.dp).background(Brush.linearGradient(listOf(Color(0xFF5B3A86), Color(0xFF171A34))), RoundedCornerShape(20.dp)), contentAlignment = Alignment.Center) {
                        Icon(Icons.Rounded.Album, null, tint = Color.White.copy(alpha = .8f), modifier = Modifier.size(70.dp))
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
            Spacer(Modifier.height(14.dp))
            Surface(color = Color.White.copy(alpha = .07f), shape = RoundedCornerShape(22.dp), modifier = Modifier.fillMaxWidth().clickable { picker.launch(arrayOf("audio/*")) }) {
                Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.FolderOpen, null, tint = accent)
                    Spacer(Modifier.width(13.dp))
                    Column(Modifier.weight(1f)) {
                        Text("Import music", color = ink, fontWeight = FontWeight.SemiBold)
                        Text("Play audio stored on your phone", color = muted, fontSize = 12.sp)
                    }
                    Icon(Icons.Rounded.ChevronRight, null, tint = muted)
                }
            }
            Spacer(Modifier.height(14.dp))
            Surface(color = Color.White.copy(alpha = .085f), shape = RoundedCornerShape(22.dp), modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.AutoAwesome, null, tint = accent)
                        Spacer(Modifier.width(9.dp))
                        Column(Modifier.weight(1f)) {
                            Text("AI MUSIC COMPANION", color = ink, fontWeight = FontWeight.Bold, fontSize = 12.sp, letterSpacing = 1.sp)
                            Text("Ask for playlists, moods and music ideas", color = muted, fontSize = 11.sp)
                        }
                        IconButton(onClick = { aiOpen = !aiOpen }) {
                            Icon(if (aiOpen) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore, null, tint = ink)
                        }
                    }
                    if (aiOpen) {
                        if (aiMessages.isNotEmpty()) {
                            LazyColumn(Modifier.fillMaxWidth().heightIn(max = 190.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                items(aiMessages) { message ->
                                    val isUser = message.role == "user"
                                    Surface(
                                        color = if (isUser) Color(0xFF493365).copy(alpha = .8f) else Color.White.copy(alpha = .07f),
                                        shape = RoundedCornerShape(14.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text(message.content, color = ink, fontSize = 13.sp, modifier = Modifier.padding(11.dp))
                                    }
                                }
                            }
                            Spacer(Modifier.height(8.dp))
                        }
                        OutlinedTextField(
                            value = aiInput,
                            onValueChange = { aiInput = it.take(4000) },
                            modifier = Modifier.fillMaxWidth(),
                            placeholder = { Text("What should I listen to?", color = muted) },
                            enabled = !aiBusy,
                            shape = RoundedCornerShape(16.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedTextColor = ink,
                                unfocusedTextColor = ink,
                                focusedBorderColor = accent,
                                unfocusedBorderColor = Color.White.copy(alpha = .18f),
                                cursorColor = accent
                            ),
                            maxLines = 3
                        )
                        Spacer(Modifier.height(8.dp))
                        Button(
                            onClick = {
                                val prompt = aiInput.trim()
                                if (prompt.isNotEmpty() && !aiBusy) {
                                    aiInput = ""
                                    aiMessages.add(AiChatClient.Message("user", prompt))
                                    while (aiMessages.size > 12) aiMessages.removeAt(0)
                                    aiBusy = true
                                    AiChatClient.send(aiMessages.toList()) { result ->
                                        onMain {
                                            result.onSuccess { reply -> aiMessages.add(AiChatClient.Message("assistant", reply)) }
                                                .onFailure { error -> aiMessages.add(AiChatClient.Message("assistant", error.message ?: "AI is unavailable right now. Please try again.")) }
                                            while (aiMessages.size > 12) aiMessages.removeAt(0)
                                            aiBusy = false
                                        }
                                    }
                                }
                            },
                            enabled = !aiBusy && aiInput.isNotBlank(),
                            modifier = Modifier.fillMaxWidth(),
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF76539D), contentColor = Color.White)
                        ) {
                            if (aiBusy) {
                                CircularProgressIndicator(Modifier.size(17.dp), color = Color.White, strokeWidth = 2.dp)
                                Spacer(Modifier.width(9.dp))
                                Text("Thinking…")
                            } else {
                                Icon(Icons.Rounded.Send, null, modifier = Modifier.size(17.dp))
                                Spacer(Modifier.width(8.dp))
                                Text("Ask AI")
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.weight(1f))
            Text("suuui67Music  •  YOUR PERSONAL PLAYER", color = muted, fontSize = 10.sp, letterSpacing = 1.sp, modifier = Modifier.align(Alignment.CenterHorizontally).padding(bottom = 14.dp))
        }
    }
}

package com.suui67music.app

import android.net.Uri
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.media3.common.MediaItem
import androidx.media3.exoplayer.ExoPlayer
import com.suui67music.app.glass.GlassEffectConfig
import com.suui67music.app.glass.GlassComponent
import com.suui67music.app.glass.LocalAppBackdrop
import com.suui67music.app.glass.LocalGlassEffectConfig
import com.suui67music.app.glass.liquidGlass
import com.suui67music.app.glass.isGlassSupported
import com.suui67music.app.glass.backdrop.backdrops.layerBackdrop
import com.suui67music.app.glass.backdrop.backdrops.rememberLayerBackdrop

private data class LocalTrack(val uri: Uri, val title: String)

private val Background = Color(0xFF08090B)
private val Panel = Color(0xFF17191D)
private val Glass = Color(0xB826292F)
private val TextMain = Color(0xFFF5F5F3)
private val TextMuted = Color(0xFF9A9DA3)
private val Accent = Color(0xFFE8E8E5)
private val Line = Color(0x2FFFFFFF)

class MainActivity : ComponentActivity() {
    private var player: ExoPlayer? = null
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        player = ExoPlayer.Builder(this).build()
        setContent { MusicApp(player!!) }
    }
    override fun onDestroy() {
        player?.release()
        player = null
        super.onDestroy()
    }
}

@Composable
private fun MusicApp(player: ExoPlayer) {
    var tab by remember { mutableStateOf("Home") }
    var currentTrack by remember { mutableStateOf<LocalTrack?>(null) }
    var isPlaying by remember { mutableStateOf(false) }
    var showPlayer by remember { mutableStateOf(false) }
    var search by remember { mutableStateOf("") }
    var libraryFilter by remember { mutableStateOf("Playlists") }
    val tracks = remember { mutableStateListOf<LocalTrack>() }
    var aiInput by remember { mutableStateOf("") }
    var aiBusy by remember { mutableStateOf(false) }
    val mainHandler = remember { Handler(Looper.getMainLooper()) }
    val aiMessages = remember { mutableStateListOf<AiChatClient.Message>() }

    // Echo Music's real backdrop pipeline is shared by the screen layer and glass overlays.
    val backdrop = rememberLayerBackdrop { drawRect(Background); drawContent() }
    var glassConfig by remember {
        mutableStateOf(
            GlassEffectConfig(
                globalEnabled = true,
                vibrancy = 1f,
                blurRadius = 8f,
                lensHeight = 0.5f,
                lensAmount = 0.5f,
                chromaticAberration = true,
                depthEffect = true,
                surfaceOpacity = 0.22f,
                surfaceTintColor = Color(0xFF121212),
                playerEnabled = true,
                miniPlayerEnabled = true,
                navBarEnabled = true
            )
        )
    }

    BackHandler(enabled = showPlayer || tab != "Home") {
        if (showPlayer) showPlayer = false else tab = "Home"
    }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { uris ->
        uris.forEach { uri ->
            val name = uri.lastPathSegment?.substringAfterLast('/')?.substringAfterLast(':') ?: "Imported audio"
            if (tracks.none { it.uri == uri }) tracks.add(LocalTrack(uri, name))
        }
    }

    fun play(track: LocalTrack) {
        currentTrack = track
        player.setMediaItem(MediaItem.fromUri(track.uri))
        player.prepare()
        player.play()
        isPlaying = true
        showPlayer = true
    }

    MaterialTheme(colorScheme = darkColorScheme()) {
    CompositionLocalProvider(
        LocalAppBackdrop provides backdrop,
        LocalGlassEffectConfig provides glassConfig
    ) {
        Box(Modifier.fillMaxSize().background(Background)) {
            // Everything behind the mini-player and navigation is recorded into the backdrop.
            Box(Modifier.fillMaxSize().layerBackdrop(backdrop)) {
                Box(
                    Modifier.align(Alignment.TopEnd).size(250.dp)
                        .offset(x = 90.dp, y = 30.dp).blur(90.dp)
                        .background(Color(0xFF777B80).copy(alpha = .12f), CircleShape)
                )
                Column(Modifier.fillMaxSize().statusBarsPadding()) {
                    AnimatedContent(
                        targetState = tab,
                        modifier = Modifier.weight(1f).fillMaxWidth(),
                        transitionSpec = { fadeIn(tween(240)) togetherWith fadeOut(tween(180)) },
                        label = "musicScreenTransition"
                    ) { destination ->
                        when {
                            showPlayer -> Unit
                            destination == "Home" -> HomeScreen(
                                tracks = tracks,
                                currentTrack = currentTrack,
                                onPlay = ::play,
                                onOpenPlayer = { showPlayer = true },
                                onImport = { picker.launch(arrayOf("audio/*")) },
                                onTab = { tab = it }
                            )
                            destination == "Search" -> SearchScreen(
                                search, { search = it }, tracks, ::play,
                                onImport = { picker.launch(arrayOf("audio/*")) }
                            )
                            destination == "Settings" -> GlassSettingsScreen(glassConfig, onConfigChange = { glassConfig = it })
                            destination == "Library" -> LibraryScreen(
                                tracks, libraryFilter, { libraryFilter = it }, ::play,
                                onImport = { picker.launch(arrayOf("audio/*")) }
                            )
                            else -> AiScreen(aiInput, { aiInput = it }, aiMessages, aiBusy, onSend = {
                                val prompt = aiInput.trim()
                                if (prompt.isNotEmpty() && !aiBusy) {
                                    aiInput = ""
                                    aiMessages.add(AiChatClient.Message("user", prompt))
                                    aiBusy = true
                                    AiChatClient.send(aiMessages.toList()) { result ->
                                        mainHandler.post {
                                            result.onSuccess { reply -> aiMessages.add(AiChatClient.Message("assistant", reply)) }
                                                .onFailure { error -> aiMessages.add(AiChatClient.Message("assistant", "Couldn't send: ${error.message ?: "Please try again."}")) }
                                            while (aiMessages.size > 30) aiMessages.removeAt(0)
                                            aiBusy = false
                                        }
                                    }
                                }
                            })
                        }
                    }
                }
            }

            if (!showPlayer) {
                Column(Modifier.align(Alignment.BottomCenter).fillMaxWidth()) {
                    currentTrack?.let { track ->
                        MiniPlayer(track.title, isPlaying, onOpen = { showPlayer = true }, onToggle = {
                            if (isPlaying) player.pause() else player.play()
                            isPlaying = !isPlaying
                        })
                    }
                    BottomNavigation(tab, onSelect = { tab = it })
                }
            } else {
                FullPlayer(currentTrack, isPlaying, onBack = { showPlayer = false }, onToggle = {
                    if (isPlaying) player.pause() else player.play()
                    isPlaying = !isPlaying
                })
            }
        }
    }
    }
}
@Composable
private fun HomeScreen(
    tracks: List<LocalTrack>,
    currentTrack: LocalTrack?,
    onPlay: (LocalTrack) -> Unit,
    onOpenPlayer: () -> Unit,
    onImport: () -> Unit,
    onTab: (String) -> Unit
) {
    LazyColumn(contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 18.dp, bottom = 22.dp), verticalArrangement = Arrangement.spacedBy(24.dp)) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("suuui67Music", color = TextMain, fontSize = 25.sp, fontWeight = FontWeight.Bold)
                    Text("A little more music in your day.", color = TextMuted, fontSize = 13.sp)
                }
                GlassIcon(Icons.Rounded.Settings) { onTab("Settings") }
            }
        }
        item {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("LISTEN AGAIN", color = TextMuted, fontSize = 11.sp, letterSpacing = 1.8.sp, fontWeight = FontWeight.Bold)
                if (tracks.isEmpty()) {
                    GlassPanel(Modifier.fillMaxWidth().clickable { onImport() }) {
                        Row(Modifier.padding(18.dp), verticalAlignment = Alignment.CenterVertically) {
                            Artwork("♫", Modifier.size(62.dp))
                            Spacer(Modifier.width(14.dp))
                            Column(Modifier.weight(1f)) {
                                Text("Bring your music", color = TextMain, fontWeight = FontWeight.SemiBold)
                                Text("Import audio stored on this phone", color = TextMuted, fontSize = 12.sp)
                            }
                            Icon(Icons.Rounded.Add, null, tint = TextMain)
                        }
                    }
                } else {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        items(tracks.take(12)) { track ->
                            Column(Modifier.width(138.dp).clickable { onPlay(track) }) {
                                Artwork("♫", Modifier.fillMaxWidth().height(128.dp))
                                Spacer(Modifier.height(8.dp))
                                Text(track.title, color = TextMain, fontSize = 13.sp, maxLines = 1)
                                Text("On this device", color = TextMuted, fontSize = 11.sp)
                            }
                        }
                    }
                }
            }
        }
        item {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                SectionHeader("Made for your mood", "MIXES")
                LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    items(listOf("Easy listening", "Focus mode", "Late night", "Feel good")) { name ->
                        MoodCard(name)
                    }
                }
            }
        }
        item {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                SectionHeader("Explore music", "DISCOVER")
                LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(listOf("Charts", "New releases", "Hindi", "English", "Ghazal", "Sufi", "Instrumental", "Podcasts")) { name ->
                        GlassPanel(Modifier.clickable { onTab("Search") }) {
                            Text(name, color = TextMain, fontSize = 13.sp, modifier = Modifier.padding(horizontal = 17.dp, vertical = 13.dp))
                        }
                    }
                }
            }
        }
        item {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                SectionHeader("Your music, your way", "COLLECTION")
                GlassPanel(Modifier.fillMaxWidth().clickable { onTab("Library") }) {
                    Row(Modifier.padding(17.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.LibraryMusic, null, tint = TextMain, modifier = Modifier.size(25.dp))
                        Spacer(Modifier.width(13.dp))
                        Column(Modifier.weight(1f)) {
                            Text("Open your library", color = TextMain, fontWeight = FontWeight.SemiBold)
                            Text("Playlists, liked music and downloads", color = TextMuted, fontSize = 12.sp)
                        }
                        Icon(Icons.Rounded.ChevronRight, null, tint = TextMuted)
                    }
                }
            }
        }
        item {
            GlassPanel(Modifier.fillMaxWidth().clickable { onTab("AI") }) {
                Row(Modifier.padding(17.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.AutoAwesome, null, tint = TextMain)
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text("Ask your music companion", color = TextMain, fontWeight = FontWeight.SemiBold)
                        Text("Discover music by mood, artist or genre", color = TextMuted, fontSize = 12.sp)
                    }
                    Icon(Icons.Rounded.ArrowForward, null, tint = TextMuted)
                }
            }
        }
    }
}

@Composable
private fun SearchScreen(
    query: String,
    onQuery: (String) -> Unit,
    tracks: List<LocalTrack>,
    onPlay: (LocalTrack) -> Unit,
    onImport: () -> Unit
) {
    val results = tracks.filter { it.title.contains(query, ignoreCase = true) }
    LazyColumn(contentPadding = PaddingValues(20.dp), verticalArrangement = Arrangement.spacedBy(18.dp)) {
        item {
            Text("Search", color = TextMain, fontSize = 30.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(14.dp))
            OutlinedTextField(
                value = query, onValueChange = onQuery, modifier = Modifier.fillMaxWidth(),
                placeholder = { Text("Songs, artists, albums…", color = TextMuted) },
                leadingIcon = { Icon(Icons.Rounded.Search, null, tint = TextMuted) },
                trailingIcon = { if (query.isNotEmpty()) IconButton(onClick = { onQuery("") }) { Icon(Icons.Rounded.Close, null) } },
                singleLine = true, shape = RoundedCornerShape(18.dp),
                colors = OutlinedTextFieldDefaults.colors(focusedTextColor = TextMain, unfocusedTextColor = TextMain, focusedBorderColor = Color.White.copy(.65f), unfocusedBorderColor = Line, cursorColor = TextMain)
            )
        }
        item { Text(if (query.isBlank()) "BROWSE CATEGORIES" else "ON THIS DEVICE", color = TextMuted, fontSize = 11.sp, letterSpacing = 1.5.sp, fontWeight = FontWeight.Bold) }
        if (query.isBlank()) {
            items(listOf("Pop", "Hip-Hop", "Hindi", "Indie", "Classical", "Ghazal & Sufi", "Electronic", "Podcasts")) { genre ->
                GlassPanel(Modifier.fillMaxWidth()) {
                    Row(Modifier.padding(15.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(genre, color = TextMain, modifier = Modifier.weight(1f))
                        Icon(Icons.Rounded.ArrowOutward, null, tint = TextMuted)
                    }
                }
            }
        } else if (results.isEmpty()) {
            item {
                Text("No matching imported tracks yet.", color = TextMuted)
                Text("Online catalogue search can be added when a licensed music provider is connected.", color = TextMuted, fontSize = 12.sp)
            }
        } else {
            items(results) { track -> TrackRow(track.title, "On this device", onClick = { onPlay(track) }) }
        }
        item {
            TextButton(onClick = onImport) { Icon(Icons.Rounded.Add, null); Spacer(Modifier.width(8.dp)); Text("Import music from phone") }
        }
    }
}

@Composable
private fun LibraryScreen(
    tracks: List<LocalTrack>,
    filter: String,
    onFilter: (String) -> Unit,
    onPlay: (LocalTrack) -> Unit,
    onImport: () -> Unit
) {
    Column(Modifier.fillMaxSize().padding(horizontal = 20.dp)) {
        Spacer(Modifier.height(18.dp))
        Text("Your Library", color = TextMain, fontSize = 30.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(16.dp))
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(listOf("Playlists", "Songs", "Albums", "Artists", "Downloads")) { item ->
                FilterChip(selected = filter == item, onClick = { onFilter(item) }, label = { Text(item) })
            }
        }
        Spacer(Modifier.height(14.dp))
        when (filter) {
            "Songs", "Downloads" -> {
                if (tracks.isEmpty()) EmptyLibrary("No music imported yet", "Import audio files from your phone to see them here.", onImport)
                else LazyColumn(verticalArrangement = Arrangement.spacedBy(5.dp)) { items(tracks) { TrackRow(it.title, "On this device", { onPlay(it) }) } }
            }
            "Playlists" -> EmptyLibrary("Your playlists will live here", "Create and organise your own collections as you add music.", onImport)
            "Albums" -> EmptyLibrary("No albums yet", "Imported tracks will appear in your music collection.", onImport)
            else -> EmptyLibrary("No artists yet", "Artist collections will appear as your library grows.", onImport)
        }
    }
}

@Composable
private fun AiScreen(
    input: String,
    onInput: (String) -> Unit,
    messages: List<AiChatClient.Message>,
    busy: Boolean,
    onSend: () -> Unit
) {
    Column(Modifier.fillMaxSize().padding(horizontal = 18.dp)) {
        Spacer(Modifier.height(16.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("Music Companion", color = TextMain, fontSize = 26.sp, fontWeight = FontWeight.Bold)
                Text("Ask about songs, moods and discoveries", color = TextMuted, fontSize = 12.sp)
            }
            Icon(Icons.Rounded.AutoAwesome, null, tint = TextMain, modifier = Modifier.size(25.dp))
        }
        Spacer(Modifier.height(16.dp))
        if (messages.isEmpty()) {
            GlassPanel(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("What are you in the mood for?", color = TextMain, fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
                    Text("Try “Suggest calm Hindi songs for studying” or “Make me a late-night playlist.”", color = TextMuted, fontSize = 13.sp)
                }
            }
        }
        LazyColumn(Modifier.weight(1f).fillMaxWidth(), contentPadding = PaddingValues(vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            items(messages) { message ->
                val mine = message.role == "user"
                Row(Modifier.fillMaxWidth(), horizontalArrangement = if (mine) Arrangement.End else Arrangement.Start) {
                    Surface(color = if (mine) Color(0xFF34383D) else Glass, shape = RoundedCornerShape(18.dp), modifier = Modifier.widthIn(max = 310.dp)) {
                        Text(message.content, color = TextMain, fontSize = 14.sp, modifier = Modifier.padding(14.dp))
                    }
                }
            }
            if (busy) item {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    CircularProgressIndicator(Modifier.size(16.dp), color = TextMain, strokeWidth = 2.dp)
                    Spacer(Modifier.width(9.dp))
                    Text("Thinking…", color = TextMuted, fontSize = 12.sp)
                }
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(bottom = 12.dp, top = 8.dp)) {
            OutlinedTextField(
                value = input, onValueChange = onInput, modifier = Modifier.weight(1f),
                placeholder = { Text("Message your companion", color = TextMuted, fontSize = 13.sp) },
                enabled = !busy, shape = RoundedCornerShape(24.dp), maxLines = 4,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                keyboardActions = KeyboardActions(onSend = { onSend() }),
                colors = OutlinedTextFieldDefaults.colors(focusedTextColor = TextMain, unfocusedTextColor = TextMain, focusedBorderColor = Color.White.copy(.55f), unfocusedBorderColor = Line, cursorColor = TextMain)
            )
            Spacer(Modifier.width(8.dp))
            FilledIconButton(onClick = onSend, enabled = input.isNotBlank() && !busy, modifier = Modifier.size(52.dp), colors = IconButtonDefaults.filledIconButtonColors(containerColor = Color(0xFFE8E8E5), contentColor = Background, disabledContainerColor = Color(0xFF45474B))) {
                Icon(Icons.Rounded.Send, contentDescription = "Send message")
            }
        }
    }
}

@Composable
private fun FullPlayer(track: LocalTrack?, playing: Boolean, onBack: () -> Unit, onToggle: () -> Unit) {
    Column(
        Modifier.fillMaxSize()
            .then(
                if (LocalGlassEffectConfig.current.isEnabledFor(GlassComponent.PLAYER) && isGlassSupported()) {
                    Modifier.liquidGlass(
                        config = LocalGlassEffectConfig.current,
                        shape = RoundedCornerShape(0.dp),
                        applyEdgeEffects = false,
                        blurRadiusDp = LocalGlassEffectConfig.current.blurRadius * 4f
                    )
                } else Modifier.background(Background)
            )
            .padding(22.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) { Icon(Icons.Rounded.KeyboardArrowDown, "Close player", tint = TextMain) }
            Text("NOW PLAYING", color = TextMuted, fontSize = 11.sp, letterSpacing = 2.sp, modifier = Modifier.weight(1f))
            Icon(Icons.Rounded.MoreHoriz, null, tint = TextMain)
        }
        Spacer(Modifier.weight(1f))
        Artwork("♫", Modifier.fillMaxWidth().aspectRatio(1f).clip(RoundedCornerShape(24.dp)))
        Spacer(Modifier.height(28.dp))
        Text(track?.title ?: "Nothing playing", color = TextMain, fontSize = 21.sp, fontWeight = FontWeight.Bold, maxLines = 1)
        Text("Local music", color = TextMuted, fontSize = 13.sp)
        Spacer(Modifier.height(25.dp))
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
            IconButton(onClick = {}, enabled = false) { Icon(Icons.Rounded.SkipPrevious, null, tint = TextMuted, modifier = Modifier.size(32.dp)) }
            IconButton(onClick = onToggle) { Icon(if (playing) Icons.Rounded.PauseCircleFilled else Icons.Rounded.PlayCircleFilled, null, tint = TextMain, modifier = Modifier.size(66.dp)) }
            IconButton(onClick = {}, enabled = false) { Icon(Icons.Rounded.SkipNext, null, tint = TextMuted, modifier = Modifier.size(32.dp)) }
        }
        Spacer(Modifier.weight(1f))
    }
}

@Composable
private fun MiniPlayer(title: String, playing: Boolean, onOpen: () -> Unit, onToggle: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 5.dp)
            .clip(RoundedCornerShape(18.dp))
            .then(
                if (LocalGlassEffectConfig.current.isEnabledFor(GlassComponent.MINI_PLAYER) && isGlassSupported()) {
                    Modifier.liquidGlass(config = LocalGlassEffectConfig.current, shape = RoundedCornerShape(18.dp))
                } else Modifier.background(Glass, RoundedCornerShape(18.dp))
            )
            .border(1.dp, Color.White.copy(alpha = 0.16f), RoundedCornerShape(18.dp))
            .clickable { onOpen() }
            .padding(start = 10.dp, end = 5.dp, top = 7.dp, bottom = 7.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Artwork("♫", Modifier.size(39.dp))
        Spacer(Modifier.width(10.dp))
        Text(title, color = TextMain, fontSize = 12.sp, maxLines = 1, modifier = Modifier.weight(1f))
        IconButton(onClick = onToggle) { Icon(if (playing) Icons.Rounded.Pause else Icons.Rounded.PlayArrow, null, tint = TextMain) }
    }
}

@Composable
private fun BottomNavigation(selected: String, onSelect: (String) -> Unit) {
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp)
            .clip(RoundedCornerShape(26.dp))
            .then(
                if (LocalGlassEffectConfig.current.isEnabledFor(GlassComponent.NAV_BAR) && isGlassSupported()) {
                    Modifier.liquidGlass(config = LocalGlassEffectConfig.current, shape = RoundedCornerShape(26.dp))
                } else Modifier.background(Glass, RoundedCornerShape(26.dp))
            )
            .border(1.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(26.dp)),
        horizontalArrangement = Arrangement.SpaceEvenly
    ) {
        listOf(Triple("Home", Icons.Rounded.Home, "Home"), Triple("Search", Icons.Rounded.Search, "Search"), Triple("Library", Icons.Rounded.LibraryMusic, "Library"), Triple("AI", Icons.Rounded.AutoAwesome, "AI")).forEach { (label, icon, key) ->
            Column(Modifier.weight(1f).clickable { onSelect(key) }.padding(vertical = 8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(icon, null, tint = if (selected == key) TextMain else TextMuted, modifier = Modifier.size(21.dp))
                Text(label, color = if (selected == key) TextMain else TextMuted, fontSize = 10.sp)
            }
        }
    }
}

@Composable
private fun GlassSettingsScreen(
    config: GlassEffectConfig,
    onConfigChange: (GlassEffectConfig) -> Unit
) {
    LazyColumn(
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 22.dp, bottom = 36.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        item {
            Text("Settings", color = TextMain, fontSize = 29.sp, fontWeight = FontWeight.Bold)
            Text("Shape the sound and feel of your player.", color = TextMuted, fontSize = 13.sp)
        }
        item {
            GlassPanel(Modifier.fillMaxWidth()) {
                Row(
                    Modifier.fillMaxWidth().padding(17.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(Modifier.weight(1f)) {
                        Text("Liquid Glass", color = TextMain, fontWeight = FontWeight.SemiBold)
                        Text("Echo Music's real refraction and backdrop engine", color = TextMuted, fontSize = 12.sp)
                    }
                    Switch(
                        checked = config.globalEnabled,
                        onCheckedChange = { onConfigChange(config.copy(globalEnabled = it)) }
                    )
                }
            }
        }
        item {
            GlassPanel(Modifier.fillMaxWidth()) {
                Column(Modifier.fillMaxWidth().padding(17.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Backdrop blur", color = TextMain, fontWeight = FontWeight.SemiBold)
                    Text("${config.blurRadius.toInt()} dp", color = TextMuted, fontSize = 12.sp)
                    Slider(
                        value = config.blurRadius,
                        onValueChange = { onConfigChange(config.copy(blurRadius = it)) },
                        valueRange = 0f..20f,
                        enabled = config.globalEnabled
                    )
                    Text("Vibrancy", color = TextMain, fontWeight = FontWeight.SemiBold)
                    Text(String.format("%.1f", config.vibrancy), color = TextMuted, fontSize = 12.sp)
                    Slider(
                        value = config.vibrancy,
                        onValueChange = { onConfigChange(config.copy(vibrancy = it)) },
                        valueRange = 0f..2f,
                        enabled = config.globalEnabled
                    )
                    Text("Lens refraction height", color = TextMain, fontWeight = FontWeight.SemiBold)
                    Text("${(config.lensHeight * 100).toInt()}%", color = TextMuted, fontSize = 12.sp)
                    Slider(
                        value = config.lensHeight,
                        onValueChange = { onConfigChange(config.copy(lensHeight = it)) },
                        valueRange = 0f..1f,
                        enabled = config.globalEnabled
                    )
                    Text("Lens refraction amount", color = TextMain, fontWeight = FontWeight.SemiBold)
                    Text("${(config.lensAmount * 100).toInt()}%", color = TextMuted, fontSize = 12.sp)
                    Slider(
                        value = config.lensAmount,
                        onValueChange = { onConfigChange(config.copy(lensAmount = it)) },
                        valueRange = 0f..1f,
                        enabled = config.globalEnabled
                    )
                    Text("Surface tint opacity", color = TextMain, fontWeight = FontWeight.SemiBold)
                    Text("${(config.surfaceOpacity * 100).toInt()}%", color = TextMuted, fontSize = 12.sp)
                    Slider(
                        value = config.surfaceOpacity,
                        onValueChange = { onConfigChange(config.copy(surfaceOpacity = it)) },
                        valueRange = 0f..0.65f,
                        enabled = config.globalEnabled
                    )
                    HorizontalDivider(color = Line)
                    GlassSettingSwitch("Depth effect", "Adds dimensional lens depth", config.depthEffect, config.globalEnabled) {
                        onConfigChange(config.copy(depthEffect = it))
                    }
                    GlassSettingSwitch("Chromatic aberration", "Subtle colour separation at glass edges", config.chromaticAberration, config.globalEnabled) {
                        onConfigChange(config.copy(chromaticAberration = it))
                    }
                    GlassSettingSwitch("Full player glass", "Use Liquid Glass on the now-playing screen", config.playerEnabled, config.globalEnabled) {
                        onConfigChange(config.copy(playerEnabled = it))
                    }
                    GlassSettingSwitch("Mini-player glass", "Use Liquid Glass on the floating mini-player", config.miniPlayerEnabled, config.globalEnabled) {
                        onConfigChange(config.copy(miniPlayerEnabled = it))
                    }
                    GlassSettingSwitch("Navigation glass", "Use Liquid Glass on the bottom navigation", config.navBarEnabled, config.globalEnabled) {
                        onConfigChange(config.copy(navBarEnabled = it))
                    }
                }
            }
        }
        item {
            GlassPanel(Modifier.fillMaxWidth()) {
                Column(Modifier.fillMaxWidth().padding(17.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    Text("About suuui67Music", color = TextMain, fontWeight = FontWeight.SemiBold)
                    Text("A personal music space with a carefully tuned Liquid Glass interface.", color = TextMuted, fontSize = 12.sp)
                    Text("Built by Tarunya", color = TextMuted, fontSize = 11.sp)
                }
            }
        }
    }
}

@Composable
private fun GlassSettingSwitch(
    title: String,
    description: String,
    checked: Boolean,
    enabled: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        Modifier.fillMaxWidth().padding(vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, color = TextMain, fontWeight = FontWeight.Medium, fontSize = 14.sp)
            Text(description, color = TextMuted, fontSize = 11.sp)
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange, enabled = enabled)
    }
}

@Composable
private fun SectionHeader(title: String, eyebrow: String) {
    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
        Text(eyebrow, color = TextMuted, fontSize = 10.sp, letterSpacing = 1.7.sp, fontWeight = FontWeight.Bold)
        Text(title, color = TextMain, fontSize = 20.sp, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun MoodCard(name: String) {
    GlassPanel(Modifier.width(154.dp).height(116.dp)) {
        Column(Modifier.fillMaxSize().padding(13.dp), verticalArrangement = Arrangement.SpaceBetween) {
            Icon(Icons.Rounded.GraphicEq, null, tint = TextMuted)
            Text(name, color = TextMain, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
        }
    }
}

@Composable
private fun TrackRow(title: String, subtitle: String, onClick: () -> Unit) {
    Row(Modifier.fillMaxWidth().clickable { onClick() }.padding(vertical = 9.dp), verticalAlignment = Alignment.CenterVertically) {
        Artwork("♫", Modifier.size(48.dp))
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(title, color = TextMain, fontSize = 14.sp, maxLines = 1)
            Text(subtitle, color = TextMuted, fontSize = 11.sp)
        }
        Icon(Icons.Rounded.PlayArrow, null, tint = TextMain)
    }
}

@Composable
private fun EmptyLibrary(title: String, subtitle: String, onImport: () -> Unit) {
    Column(Modifier.fillMaxWidth().padding(top = 65.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Icon(Icons.Rounded.LibraryMusic, null, tint = TextMuted, modifier = Modifier.size(42.dp))
        Text(title, color = TextMain, fontWeight = FontWeight.SemiBold)
        Text(subtitle, color = TextMuted, fontSize = 12.sp)
        TextButton(onClick = onImport) { Text("Import music") }
    }
}

@Composable
private fun Artwork(label: String, modifier: Modifier = Modifier) {
    Box(modifier.clip(RoundedCornerShape(14.dp)).background(Brush.linearGradient(listOf(Color(0xFF383B3E), Color(0xFF17191C)))), contentAlignment = Alignment.Center) {
        Text(label, color = Color(0xFFD7D9DA), fontSize = 34.sp, fontWeight = FontWeight.Light)
    }
}

@Composable
private fun GlassPanel(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    val shape = RoundedCornerShape(20.dp)
    val config = LocalGlassEffectConfig.current
    Box(
        modifier.clip(shape)
            .then(
                if (config.globalEnabled && isGlassSupported()) {
                    Modifier.liquidGlass(config = config, shape = shape)
                } else Modifier.background(Glass, shape)
            )
            .border(1.dp, Color.White.copy(alpha = .14f), shape)
    ) {
        content()
    }
}

@Composable
private fun GlassIcon(icon: androidx.compose.ui.graphics.vector.ImageVector, onClick: () -> Unit) {
    Box(
        Modifier.size(44.dp).clip(CircleShape)
            .then(
                if (LocalGlassEffectConfig.current.globalEnabled && isGlassSupported()) {
                    Modifier.liquidGlass(config = LocalGlassEffectConfig.current, shape = CircleShape)
                } else Modifier.background(Glass, CircleShape)
            )
            .border(1.dp, Color.White.copy(alpha = 0.18f), CircleShape)
            .clickable { onClick() },
        contentAlignment = Alignment.Center
    ) {
        Icon(icon, null, tint = TextMain)
    }
}

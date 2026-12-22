package com.vibra.app

import android.content.Intent
import android.content.ClipData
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
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Upload
import androidx.compose.material3.*
import androidx.compose.runtime.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import coil.compose.AsyncImage
import androidx.media3.common.MediaItem
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.PlayerView
import androidx.compose.ui.viewinterop.AndroidView
import java.io.File
import java.util.concurrent.Executors

private val Bg = Color(0xFF090511)
private val Panel = Color(0xFF171022)
private val Purple = Color(0xFF9B35FF)
private val Pink = Color(0xFFE34DFF)
private val Muted = Color(0xFFBBAACB)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val api = Supabase(this)
        setContent { VibraApp(api) }
    }
}

@Composable
fun VibraApp(api: Supabase) {
    var signedIn by remember { mutableStateOf(api.isSignedIn) }
    var refresh by remember { mutableIntStateOf(0) }
    var message by remember { mutableStateOf("") }
    val context = LocalContext.current
    val executor = remember { Executors.newSingleThreadExecutor() }
    var selectedType by remember { mutableStateOf("short") }
    var pendingUri by remember { mutableStateOf<Uri?>(null) }
    var showUpload by remember { mutableStateOf(false) }
    var title by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var videos by remember { mutableStateOf<List<Video>>(emptyList()) }
    var logoTaps by remember { mutableIntStateOf(0) }
    var showAdmin by remember { mutableStateOf(false) }
    var adminVideos by remember { mutableStateOf<List<Video>>(emptyList()) }
    var adminMessage by remember { mutableStateOf("") }

    val pickVideo = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri -> if (uri != null) { pendingUri = uri; showUpload = true } }
    val camera = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        if (result.resultCode == android.app.Activity.RESULT_OK && pendingUri != null) showUpload = true
        else message = "Recording cancelled."
    }

    LaunchedEffect(signedIn, refresh) {
        if (signedIn) {
            busy = true
            try { videos = withContext(Dispatchers.IO) { api.loadVideos() }; message = "" } catch (e: Exception) { message = e.message ?: "Could not load videos" }
            busy = false
        }
    }

    MaterialTheme(colorScheme = darkColorScheme(primary = Purple, secondary = Pink, background = Bg, surface = Panel)) {
        Surface(Modifier.fillMaxSize(), color = Bg) {
            if (!signedIn) {
                AuthScreen(message, busy, onSignIn = { email, pass ->
                    busy = true; executor.execute { try { api.signIn(email, pass); signedIn = true; message = "Welcome to VIBRA" } catch (e: Exception) { message = e.message ?: "Sign in failed" }; busy = false }
                }, onSignUp = { email, pass ->
                    busy = true; executor.execute { try { message = api.signUp(email, pass); if (api.isSignedIn) signedIn = true } catch (e: Exception) { message = e.message ?: "Sign up failed" }; busy = false }
                })
            } else {
                Column(Modifier.fillMaxSize()) {
                    Row(Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 14.dp), verticalAlignment = Alignment.CenterVertically) {
                        AsyncImage(model = R.drawable.vibra_logo, contentDescription = "VIBRA logo - tap seven times for admin", modifier = Modifier.size(44.dp).clip(RoundedCornerShape(12.dp)).clickable {
                            logoTaps++
                            if (logoTaps >= 7) {
                                logoTaps = 0
                                busy = true
                                executor.execute {
                                    try {
                                        if (api.isAdmin()) {
                                            adminVideos = api.loadAdminVideos()
                                            showAdmin = true
                                            adminMessage = "Admin access granted"
                                        } else {
                                            adminMessage = "এই অ্যাকাউন্টে Admin অনুমতি নেই। আগে SQL Editor-এ আপনার অ্যাকাউন্টকে Admin করুন।"
                                        }
                                    } catch (e: Exception) { adminMessage = e.message ?: "Admin check failed" }
                                    busy = false
                                }
                            }
                        })
                        Spacer(Modifier.width(10.dp))
                        Column(Modifier.weight(1f)) {
                            Text("VIBRA", color = Color.White, fontSize = 25.sp, fontWeight = FontWeight.Black)
                            Text("Short Video • Full Video • Music", color = Muted, fontSize = 11.sp)
                        }
                        Text("Sign out", color = Pink, modifier = Modifier.clickable { api.signOut(); signedIn = false })
                    }
                    if (showAdmin) {
                        AdminPanel(
                            videos = adminVideos,
                            message = adminMessage,
                            busy = busy,
                            onRefresh = { executor.execute { try { adminVideos = api.loadAdminVideos(); adminMessage = "Admin data refreshed" } catch (e: Exception) { adminMessage = e.message ?: "Refresh failed" } } },
                            onDelete = { video ->
                                busy = true
                                executor.execute { try { api.adminDeleteVideo(video); adminVideos = api.loadAdminVideos(); adminMessage = "Video deleted" } catch (e: Exception) { adminMessage = e.message ?: "Delete failed" }; busy = false }
                            },
                            onClose = { showAdmin = false; adminMessage = "" }
                        )
                    } else {
                    Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(selected = selectedType == "short", onClick = { selectedType = "short" }, label = { Text("Short videos") })
                        FilterChip(selected = selectedType == "full", onClick = { selectedType = "full" }, label = { Text("Full videos") })
                        Spacer(Modifier.weight(1f))
                        IconButton(onClick = { refresh++ }) { Icon(Icons.Default.Home, null, tint = Purple) }
                    }
                    Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(onClick = {
                            val dir = File(context.cacheDir, "camera").apply { mkdirs() }
                            val file = File(dir, "vibra_${System.currentTimeMillis()}.mp4")
                            pendingUri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
                            val intent = Intent(android.provider.MediaStore.ACTION_VIDEO_CAPTURE).apply {
                                putExtra(android.provider.MediaStore.EXTRA_OUTPUT, pendingUri)
                                putExtra(android.provider.MediaStore.EXTRA_VIDEO_QUALITY, 1)
                                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION)
                                clipData = ClipData.newRawUri("VIBRA video", pendingUri)
                            }
                            camera.launch(intent)
                        }, colors = ButtonDefaults.buttonColors(containerColor = Purple), modifier = Modifier.weight(1f)) { Icon(Icons.Default.CameraAlt, null); Spacer(Modifier.width(6.dp)); Text("Record") }
                        OutlinedButton(onClick = { pickVideo.launch("video/*") }, modifier = Modifier.weight(1f)) { Icon(Icons.Default.Upload, null); Spacer(Modifier.width(6.dp)); Text("Upload") }
                    }
                    if (message.isNotBlank()) Text(message, color = Pink, modifier = Modifier.padding(horizontal = 16.dp), fontSize = 12.sp)
                    if (busy) LinearProgressIndicator(modifier = Modifier.fillMaxWidth(), color = Purple)
                    if (videos.isEmpty() && !busy) Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { Text("No videos yet. Record or upload the first VIBRA video!", color = Muted) }
                    else LazyColumn(Modifier.weight(1f), contentPadding = PaddingValues(12.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        items(videos.filter { it.type == selectedType }) { video -> VideoCard(video) }
                    }
                    Row(Modifier.fillMaxWidth().background(Panel).padding(10.dp), horizontalArrangement = Arrangement.SpaceEvenly) {
                        Text("⌂  Home", color = Purple); Text("♫  Music", color = Muted); Text("＋  Create", color = Muted); Text("♙  Profile", color = Muted)
                    }
                    }
                }
                if (adminMessage.isNotBlank() && !showAdmin) {
                    AlertDialog(onDismissRequest = { adminMessage = "" }, containerColor = Panel,
                        title = { Text("VIBRA Admin", color = Color.White) },
                        text = { Text(adminMessage, color = Muted) },
                        confirmButton = { TextButton(onClick = { adminMessage = "" }) { Text("OK", color = Pink) } })
                }
            }
            if (showUpload && pendingUri != null) {
                AlertDialog(onDismissRequest = { showUpload = false }, containerColor = Panel,
                    title = { Text("Publish to VIBRA", color = Color.White) },
                    text = { Column {
                        OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Video title") })
                        Spacer(Modifier.height(8.dp))
                        OutlinedTextField(value = description, onValueChange = { description = it }, label = { Text("Description") })
                        Spacer(Modifier.height(8.dp))
                        Text("Video type", color = Muted)
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            RadioButton(selected = selectedType == "short", onClick = { selectedType = "short" }); Text("Short", color = Color.White)
                            Spacer(Modifier.width(14.dp))
                            RadioButton(selected = selectedType == "full", onClick = { selectedType = "full" }); Text("Full", color = Color.White)
                        }
                    } },
                    confirmButton = { TextButton(enabled = !busy, onClick = {
                        busy = true; showUpload = false; val uri = pendingUri!!
                        executor.execute { try { api.uploadVideo(uri, title, description, selectedType); message = "Video published successfully!"; refresh++ } catch (e: Exception) { message = e.message ?: "Upload failed" }; busy = false }
                    }) { Text("Publish", color = Pink) } },
                    dismissButton = { TextButton(onClick = { showUpload = false }) { Text("Cancel") } })
            }
        }
    }
}

@Composable
private fun AdminPanel(
    videos: List<Video>,
    message: String,
    busy: Boolean,
    onRefresh: () -> Unit,
    onDelete: (Video) -> Unit,
    onClose: () -> Unit
) {
    Column(Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text("ADMIN PANEL", color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Black, modifier = Modifier.weight(1f))
            TextButton(onClick = onRefresh) { Text("Refresh", color = Pink) }
            TextButton(onClick = onClose) { Text("Close", color = Muted) }
        }
        Text("Video moderation • ${videos.size} latest records", color = Muted, fontSize = 12.sp)
        if (message.isNotBlank()) Text(message, color = Pink, fontSize = 12.sp, modifier = Modifier.padding(vertical = 6.dp))
        if (busy) LinearProgressIndicator(Modifier.fillMaxWidth(), color = Purple)
        if (videos.isEmpty()) Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { Text("No videos found", color = Muted) }
        else LazyColumn(Modifier.weight(1f), contentPadding = PaddingValues(vertical = 10.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            items(videos, key = { it.id }) { video ->
                Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(Panel).padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(video.title.ifBlank { "Untitled video" }, color = Color.White, fontWeight = FontWeight.Bold)
                        Text("${video.type.uppercase()} • ${video.userId.take(8)}", color = Muted, fontSize = 11.sp)
                    }
                    TextButton(onClick = { onDelete(video) }, enabled = !busy) { Text("Delete", color = Pink) }
                }
            }
        }
    }
}

@Composable
private fun AuthScreen(message: String, busy: Boolean, onSignIn: (String, String) -> Unit, onSignUp: (String, String) -> Unit) {
    var email by remember { mutableStateOf("") }; var password by remember { mutableStateOf("") }
    var create by remember { mutableStateOf(false) }
    Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color(0xFF260044), Bg, Bg))), contentAlignment = Alignment.Center) {
        Column(Modifier.fillMaxWidth().padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            AsyncImage(model = R.drawable.vibra_logo, contentDescription = "VIBRA", modifier = Modifier.size(150.dp))
            Text(if (create) "Create your VIBRA account" else "Welcome to VIBRA", color = Color.White, fontSize = 24.sp, fontWeight = FontWeight.Bold)
            Text("Create • Watch • Share", color = Muted, modifier = Modifier.padding(bottom = 18.dp))
            OutlinedTextField(value = email, onValueChange = { email = it }, label = { Text("Email") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            Spacer(Modifier.height(10.dp))
            OutlinedTextField(value = password, onValueChange = { password = it }, label = { Text("Password") }, visualTransformation = PasswordVisualTransformation(), singleLine = true, modifier = Modifier.fillMaxWidth())
            if (message.isNotBlank()) Text(message, color = Pink, modifier = Modifier.padding(8.dp))
            Button(onClick = { if (create) onSignUp(email.trim(), password) else onSignIn(email.trim(), password) }, enabled = !busy && email.contains("@") && password.length >= 6, modifier = Modifier.fillMaxWidth().padding(top = 16.dp), colors = ButtonDefaults.buttonColors(containerColor = Purple)) { Text(if (create) "Sign up" else "Sign in") }
            TextButton(onClick = { create = !create }) { Text(if (create) "Already have an account? Sign in" else "New here? Create account", color = Pink) }
        }
    }
}

@Composable
private fun VideoCard(video: Video) {
    val context = LocalContext.current
    val player = remember(video.url) { ExoPlayer.Builder(context).build().apply { setMediaItem(MediaItem.fromUri(video.url)); prepare() } }
    DisposableEffect(player) { onDispose { player.release() } }
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(Panel)) {
        AndroidView(factory = { ctx -> PlayerView(ctx).apply { this.player = player; useController = true } }, modifier = Modifier.fillMaxWidth().heightIn(min = 210.dp, max = 420.dp))
        Column(Modifier.padding(14.dp)) {
            Text(video.title.ifBlank { "VIBRA video" }, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 17.sp)
            if (video.description.isNotBlank()) Text(video.description, color = Muted, fontSize = 13.sp)
            Text(if (video.type == "short") "SHORT VIDEO" else "FULL VIDEO", color = Pink, fontSize = 10.sp, modifier = Modifier.padding(top = 6.dp))
        }
    }
}

package com.kyoko.downloader

import android.os.Bundle
import android.os.Environment
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.unit.dp
import com.yausername.ffmpeg.FFmpeg
import com.yausername.youtubedl_android.YoutubeDL
import com.yausername.youtubedl_android.YoutubeDLRequest
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        YoutubeDL.getInstance().init(application)
        FFmpeg.getInstance().init(application)

        setContent {
            MaterialTheme {
                KyokoDownloaderApp()
            }
        }
    }
}

@Composable
fun KyokoDownloaderApp() {
    var selectedTab by remember { mutableIntStateOf(0) }
    var url by remember { mutableStateOf("") }
    var isAudioOnly by remember { mutableStateOf(false) }
    var statusText by remember { mutableStateOf("Siap mengunduh dari berbagai platform") }
    var isLoading by remember { mutableStateOf(false) }
    val clipboard = LocalClipboardManager.current
    val scope = rememberCoroutineScope()

    Box(modifier = Modifier.fillMaxSize()) {
        // Konten Utama
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 20.dp, vertical = 32.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text(
                text = "KyokoDownloader",
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onBackground
            )

            // Search / Input Bar Ala Google
            OutlinedTextField(
                value = url,
                onValueChange = { url = it },
                placeholder = { Text("Tempel tautan video atau musik...") },
                singleLine = true,
                shape = CircleShape,
                modifier = Modifier.fillMaxWidth(),
                trailingIcon = {
                    IconButton(onClick = {
                        clipboard.getText()?.text?.let { url = it }
                    }) {
                        Icon(Icons.Rounded.ContentPaste, contentDescription = "Tempel")
                    }
                }
            )

            // Pilihan Format (Chips)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = !isAudioOnly,
                    onClick = { isAudioOnly = false },
                    label = { Text("Video (MP4)") },
                    leadingIcon = { Icon(Icons.Rounded.VideoFile, null) }
                )
                FilterChip(
                    selected = isAudioOnly,
                    onClick = { isAudioOnly = true },
                    label = { Text("Audio (MP3)") },
                    leadingIcon = { Icon(Icons.Rounded.MusicNote, null) }
                )
            }

            // Tombol Download
            Button(
                onClick = {
                    if (url.isBlank() || isLoading) return@Button
                    isLoading = true
                    statusText = "Memproses unduhan..."
                    scope.launch {
                        val result = withContext(Dispatchers.IO) {
                            runCatching {
                                val dir = File(
                                    Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS),
                                    "KyokoDownloader"
                                ).apply { mkdirs() }

                                val request = YoutubeDLRequest(url)
                                request.addOption("-o", "${dir.absolutePath}/%(title)s.%(ext)s")
                                if (isAudioOnly) {
                                    request.addOption("-x")
                                    request.addOption("--audio-format", "mp3")
                                }
                                YoutubeDL.getInstance().execute(request)
                            }
                        }
                        isLoading = false
                        statusText = if (result.isSuccess) {
                            "Berhasil! Tersimpan di Download/KyokoDownloader"
                        } else {
                            "Gagal: ${result.exceptionOrNull()?.message}"
                        }
                    }
                },
                enabled = !isLoading,
                shape = CircleShape,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
            ) {
                if (isLoading) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.onPrimary
                    )
                } else {
                    Text("Mulai Unduh")
                }
            }

            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceVariant
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = statusText,
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.padding(16.dp)
                )
            }
        }

        // Floating Bottom Navigation Bar Ala Google
        Surface(
            shape = CircleShape,
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 24.dp, start = 24.dp, end = 24.dp)
                .shadow(elevation = 10.dp, shape = CircleShape)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(24.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                FloatingNavItem(Icons.Rounded.Download, "Unduh", selectedTab == 0) { selectedTab = 0 }
                FloatingNavItem(Icons.Rounded.History, "Riwayat", selectedTab == 1) { selectedTab = 1 }
                FloatingNavItem(Icons.Rounded.Settings, "Setelan", selectedTab == 2) { selectedTab = 2 }
            }
        }
    }
}

@Composable
fun FloatingNavItem(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    FilledTonalIconButton(
        onClick = onClick,
        colors = IconButtonDefaults.filledTonalIconButtonColors(
            containerColor = if (selected) MaterialTheme.colorScheme.primaryContainer
            else MaterialTheme.colorScheme.surfaceContainerHigh
        )
    ) {
        Icon(icon, contentDescription = label)
    }
}

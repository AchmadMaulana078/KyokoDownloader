package id.kyoko.downloader

import android.app.DownloadManager
import android.content.Context
import android.net.Uri
import android.os.Bundle
import android.os.Environment
import android.webkit.URLUtil
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.VideoLibrary
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.dp
import java.net.URL

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            val dark = androidx.compose.foundation.isSystemInDarkTheme()
            val scheme = if (android.os.Build.VERSION.SDK_INT >= 31) {
                if (dark) dynamicDarkColorScheme(this) else dynamicLightColorScheme(this)
            } else {
                if (dark) androidx.compose.material3.darkColorScheme() else androidx.compose.material3.lightColorScheme()
            }
            MaterialTheme(colorScheme = scheme) {
                KyokoDownloaderApp()
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun KyokoDownloaderApp() {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    var url by remember { mutableStateOf("") }
    var status by remember { mutableStateOf("Tempel tautan video atau URL file media langsung.") }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text("Kyoko Downloader")
                        Text("Download manager", style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState())
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            ElevatedCard(
                shape = RoundedCornerShape(28.dp),
                colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
            ) {
                Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Default.VideoLibrary, contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimaryContainer)
                    Text("Video, tersimpan dengan mudah.", style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer)
                    Text("Masukkan tautan yang menyediakan file unduhan langsung dan kamu punya izin untuk menyimpannya.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onPrimaryContainer)
                }
            }

            Text("Tautan unduhan", style = MaterialTheme.typography.titleMedium)
            OutlinedTextField(
                value = url,
                onValueChange = { url = it },
                modifier = Modifier.fillMaxWidth(),
                placeholder = { Text("https://example.com/video.mp4") },
                leadingIcon = { Icon(Icons.Default.Link, contentDescription = null) },
                minLines = 2,
                shape = RoundedCornerShape(18.dp)
            )
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Button(
                    onClick = {
                        val copied = clipboard.getText()?.text.orEmpty()
                        if (copied.isNotBlank()) {
                            url = copied
                            status = "Tautan ditempel dari clipboard."
                        } else status = "Clipboard masih kosong."
                    },
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Default.ContentPaste, contentDescription = null)
                    Text(" Tempel")
                }
                Button(
                    onClick = { startDirectDownload(context, url) { status = it } },
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Default.Download, contentDescription = null)
                    Text(" Unduh")
                }
            }

            Card(shape = RoundedCornerShape(18.dp)) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Default.History, contentDescription = null)
                        Text("Status", style = MaterialTheme.typography.titleMedium)
                    }
                    Text(status, style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }

            Text("Catatan versi awal", style = MaterialTheme.typography.titleMedium)
            Text(
                "Versi 0.1.0 sudah menyiapkan antarmuka Material You dan unduhan URL file langsung melalui Android DownloadManager. Tautan halaman TikTok, Instagram, YouTube, dan platform lain belum diekstrak otomatis; integrasi tiap platform perlu ditambahkan secara terpisah dan harus mengikuti izin serta ketentuan layanannya.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

private fun startDirectDownload(context: Context, rawUrl: String, report: (String) -> Unit) {
    val cleaned = rawUrl.trim()
    if (cleaned.isEmpty()) {
        report("Masukkan tautan terlebih dahulu.")
        return
    }

    val parsed = runCatching { URL(cleaned) }.getOrNull()
    if (parsed == null || (parsed.protocol != "http" && parsed.protocol != "https")) {
        report("URL tidak valid. Gunakan tautan http atau https.")
        return
    }

    val fileName = URLUtil.guessFileName(cleaned, null, null)
    val request = DownloadManager.Request(Uri.parse(cleaned))
        .setTitle(fileName)
        .setDescription("Diunduh oleh Kyoko Downloader")
        .setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
        .setDestinationInExternalPublicDir(Environment.DIRECTORY_DOWNLOADS, fileName)
        .setAllowedOverMetered(true)
        .setAllowedOverRoaming(false)

    runCatching {
        val manager = context.getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager
        manager.enqueue(request)
        report("Unduhan dimasukkan ke antrean Android. Periksa notifikasi atau folder Downloads.")
    }.onFailure {
        report("Gagal memulai unduhan: ${it.localizedMessage ?: "kesalahan tidak diketahui"}")
    }
}

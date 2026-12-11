package io.github.aedev.flow.hmengine

import android.widget.Toast
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.vidgrab.app.core.data.LibraryRepository
import com.vidgrab.app.core.model.DownloadStatus
import com.vidgrab.app.core.model.DownloadTask
import com.vidgrab.app.core.model.VideoDetails
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.launch
import org.koin.core.context.GlobalContext

private sealed interface HmLoad {
    data object Loading : HmLoad
    data class Ready(val details: VideoDetails) : HmLoad
    data class Failed(val message: String) : HmLoad
}

/** "Download with HM engine": lists the formats of a video; tapping one queues it. */
@Composable
fun HmDownloadDialog(videoId: String, onDismiss: () -> Unit) {
    val context = LocalContext.current
    val openList = LocalHmDownloadsOpener.current
    var state by remember { mutableStateOf<HmLoad>(HmLoad.Loading) }

    LaunchedEffect(videoId) {
        state =
            try {
                HmLoad.Ready(HmEngine.details("https://www.youtube.com/watch?v=$videoId"))
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                HmLoad.Failed(e.message ?: "ফরম্যাট আনা যায়নি")
            }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("HM ডাউনলোড") },
        text = {
            when (val s = state) {
                HmLoad.Loading -> Box(Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
                is HmLoad.Failed -> Text(s.message)
                is HmLoad.Ready -> {
                    val options = s.details.options
                    if (options.isEmpty()) {
                        Text("এই ভিডিওর কোনো ফরম্যাট পাওয়া যায়নি")
                    } else {
                        LazyColumn(Modifier.heightIn(max = 380.dp)) {
                            itemsIndexed(options) { index, option ->
                                Column(
                                    Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            HmEngine.submit(s.details, option)
                                            Toast.makeText(context, "ডাউনলোড তালিকায় যোগ হয়েছে", Toast.LENGTH_SHORT).show()
                                            onDismiss()
                                        }
                                        .padding(vertical = 10.dp),
                                ) {
                                    Text(option.title, style = MaterialTheme.typography.bodyLarge)
                                    if (option.info.isNotBlank()) {
                                        Text(
                                            option.info,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                }
                                if (index < options.lastIndex) HorizontalDivider()
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                onDismiss()
                openList()
            }) { Text("ডাউনলোড তালিকা") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("বন্ধ") } },
    )
}

private fun DownloadStatus.label(): String =
    when (this) {
        DownloadStatus.QUEUED -> "অপেক্ষায়"
        DownloadStatus.RUNNING -> "চলছে"
        DownloadStatus.PAUSED -> "থেমে আছে"
        DownloadStatus.WAITING_NETWORK -> "নেটের অপেক্ষায়"
        DownloadStatus.MERGING -> "জোড়া লাগছে"
        DownloadStatus.COMPLETED -> "সম্পূর্ণ"
        DownloadStatus.FAILED -> "ব্যর্থ"
    }

/** The HM engine's own download list: progress, pause / resume, remove. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HmDownloadsScreen(onBack: () -> Unit) {
    val library = remember { runCatching { GlobalContext.get().get<LibraryRepository>() }.getOrNull() }
    val tasks by (library?.downloads ?: emptyFlow()).collectAsStateWithLifecycle(initialValue = emptyList<DownloadTask>())
    val scope = rememberCoroutineScope()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("HM ডাউনলোড") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "ফিরে যান")
                    }
                },
            )
        },
    ) { padding ->
        if (tasks.isEmpty()) {
            Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                Text("এখনো কোনো ডাউনলোড নেই", color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        } else {
            LazyColumn(Modifier.fillMaxSize().padding(padding)) {
                itemsIndexed(tasks) { _, task ->
                    Row(
                        Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(task.title, maxLines = 2, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.bodyLarge)
                            Text(
                                listOfNotNull(task.quality, task.status.label()).joinToString(" • "),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            if (task.status != DownloadStatus.COMPLETED) {
                                LinearProgressIndicator(
                                    progress = { task.progress },
                                    modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
                                )
                            }
                        }
                        when (task.status) {
                            DownloadStatus.RUNNING, DownloadStatus.QUEUED, DownloadStatus.WAITING_NETWORK ->
                                IconButton(onClick = { HmEngine.downloads.pause(task.id) }) {
                                    Icon(Icons.Filled.Pause, contentDescription = "থামান")
                                }
                            DownloadStatus.PAUSED, DownloadStatus.FAILED ->
                                IconButton(onClick = { HmEngine.downloads.resume(task.id) }) {
                                    Icon(Icons.Filled.PlayArrow, contentDescription = "চালু করুন")
                                }
                            else -> Unit
                        }
                        IconButton(onClick = { scope.launch { HmEngine.downloads.remove(listOf(task.id)) } }) {
                            Icon(Icons.Filled.Delete, contentDescription = "মুছুন")
                        }
                    }
                    HorizontalDivider()
                }
            }
        }
    }
}

package io.github.aedev.flow.hmengine

import android.app.Application
import androidx.compose.runtime.staticCompositionLocalOf
import com.vidgrab.app.core.data.MediaRepository
import com.vidgrab.app.core.model.DownloadOption
import com.vidgrab.app.core.model.DownloadRequest
import com.vidgrab.app.core.model.FormatKind
import com.vidgrab.app.core.model.VideoDetails
import kotlinx.coroutines.withContext
import com.vidgrab.app.core.analytics.analyticsModule
import com.vidgrab.app.core.data.dataModule
import com.vidgrab.app.core.download.DownloadManager
import com.vidgrab.app.core.download.downloadModule
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import org.koin.android.ext.koin.androidContext
import org.koin.core.context.GlobalContext
import org.koin.core.context.startKoin

/**
 * Entry point of the HM download engine. It runs beside Flow's own download system (its own database,
 * settings file and notifications) and uses Koin internally, so it does not touch Flow's Hilt graph.
 */
object HmEngine {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    fun init(app: Application) {
        if (GlobalContext.getOrNull() != null) return
        startKoin {
            androidContext(app)
            modules(analyticsModule, dataModule, downloadModule)
        }
        // Resume anything that was still queued when the app was last closed.
        scope.launch { runCatching { downloads.start() } }
    }

    val downloads: DownloadManager
        get() = GlobalContext.get().get()

    /** Formats the engine can download for a YouTube video. */
    suspend fun details(url: String): VideoDetails =
        withContext(Dispatchers.IO) { GlobalContext.get().get<MediaRepository>().details(url) }

    /** Queues one chosen format; runs inside the engine, so it finishes even if the dialog closes. */
    fun submit(details: VideoDetails, option: DownloadOption) {
        downloads.submit(
            DownloadRequest(
                title = details.item.title.ifBlank { "video" },
                url = option.url,
                audioUrl = option.audioUrl,
                ext = option.ext,
                mimeType = option.mimeType,
                pageUrl = details.item.url,
                thumbnail = details.item.thumbnail,
                quality = when {
                    option.kind == FormatKind.IMAGE -> null
                    option.kind == FormatKind.VIDEO && option.height > 0 -> "${option.height}p"
                    option.kind == FormatKind.VIDEO -> "Video"
                    else -> option.ext.uppercase() + if (option.bitrate > 0) " ${option.bitrate}K" else ""
                },
                sizeBytes = option.sizeBytes,
                audioSizeBytes = option.audioSizeBytes,
                durationSec = details.item.durationSec,
                protocol = option.protocol,
                extractAudio = option.extractAudio,
                subtitle = null,
            ),
        )
    }
}

/** Opens the HM downloads list; provided by FlowApp where the NavController lives. */
val LocalHmDownloadsOpener = staticCompositionLocalOf<() -> Unit> { {} }

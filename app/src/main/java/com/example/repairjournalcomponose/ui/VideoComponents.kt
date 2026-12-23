package com.example.repairjournalcomponose.ui

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.util.Log
import android.view.ViewGroup
import android.widget.VideoView
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream

private const val VIDEO_TAG = "VideoMedia"

data class VideoPreviewInfo(
    val thumbnail: Bitmap? = null,
    val durationMs: Long = 0L,
    val sizeBytes: Long = 0L,
    val exists: Boolean = false
)

fun createVideoCaptureFileAndUri(context: Context, prefix: String): Pair<File, Uri> {
    val videosDir = File(context.filesDir, "videos").apply { mkdirs() }
    val file = File(videosDir, "${prefix}_${System.currentTimeMillis()}.mp4")
    val uri = FileProvider.getUriForFile(
        context,
        "${context.packageName}.fileprovider",
        file
    )
    return file to uri
}

suspend fun copyVideoUriToInternalStorage(
    context: Context,
    uri: Uri,
    prefix: String
): String? = withContext(Dispatchers.IO) {
    val videosDir = File(context.filesDir, "videos").apply { mkdirs() }
    val file = File(videosDir, "${prefix}_${System.currentTimeMillis()}.mp4")
    try {
        val inputStream = context.contentResolver.openInputStream(uri) ?: return@withContext null
        inputStream.use { input ->
            FileOutputStream(file).use { output ->
                input.copyTo(output)
            }
        }
        if (file.length() > 0L) file.absolutePath else {
            runCatching { file.delete() }
            null
        }
    } catch (e: Exception) {
        Log.e(VIDEO_TAG, "Ошибка копирования видео: ${e.message}", e)
        runCatching { if (file.exists()) file.delete() }
        null
    }
}

suspend fun loadVideoPreviewInfo(path: String): VideoPreviewInfo = withContext(Dispatchers.IO) {
    val file = File(path)
    if (!file.exists() || file.length() == 0L) {
        return@withContext VideoPreviewInfo(exists = false)
    }
    val retriever = MediaMetadataRetriever()
    try {
        retriever.setDataSource(path)
        val duration = retriever
            .extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)
            ?.toLongOrNull()
            ?: 0L
        val frame = retriever.getFrameAtTime(0L, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
        VideoPreviewInfo(
            thumbnail = frame,
            durationMs = duration,
            sizeBytes = file.length(),
            exists = true
        )
    } catch (e: Exception) {
        Log.e(VIDEO_TAG, "Ошибка чтения метаданных видео: ${e.message}", e)
        VideoPreviewInfo(
            thumbnail = null,
            durationMs = 0L,
            sizeBytes = file.length(),
            exists = true
        )
    } finally {
        runCatching { retriever.release() }
    }
}

fun shareVideoFile(
    context: Context,
    videoPath: String,
    subject: String,
    messageText: String
): Boolean {
    return runCatching {
        val file = File(videoPath)
        if (!file.exists()) return false
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )
        val sendIntent = Intent(Intent.ACTION_SEND).apply {
            type = "video/mp4"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, subject)
            putExtra(Intent.EXTRA_TEXT, messageText)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        val chooser = Intent.createChooser(sendIntent, "Отправить видеоотчёт")
        chooser.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(chooser)
        true
    }.onFailure {
        Log.e(VIDEO_TAG, "Не удалось поделиться видео", it)
    }.getOrDefault(false)
}

suspend fun saveVideoToDeviceGallery(
    context: Context,
    videoPath: String,
    titlePrefix: String
): Boolean = withContext(Dispatchers.IO) {
    val sourceFile = File(videoPath)
    if (!sourceFile.exists() || sourceFile.length() == 0L) return@withContext false

    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) {
        return@withContext false
    }

    val displayName = "${titlePrefix}_${System.currentTimeMillis()}.mp4"
    val resolver = context.contentResolver
    val values = ContentValues().apply {
        put(MediaStore.Video.Media.DISPLAY_NAME, displayName)
        put(MediaStore.Video.Media.MIME_TYPE, "video/mp4")
        put(MediaStore.Video.Media.RELATIVE_PATH, "${Environment.DIRECTORY_MOVIES}/RepairJournal")
        put(MediaStore.Video.Media.IS_PENDING, 1)
    }

    val collection = MediaStore.Video.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)
    val itemUri = resolver.insert(collection, values) ?: return@withContext false

    try {
        resolver.openOutputStream(itemUri)?.use { output ->
            FileInputStream(sourceFile).use { input ->
                input.copyTo(output)
            }
        } ?: return@withContext false

        values.clear()
        values.put(MediaStore.Video.Media.IS_PENDING, 0)
        resolver.update(itemUri, values, null, null)
        true
    } catch (e: Exception) {
        Log.e(VIDEO_TAG, "Ошибка сохранения видео в галерею: ${e.message}", e)
        runCatching { resolver.delete(itemUri, null, null) }
        false
    }
}

fun formatDuration(ms: Long): String {
    val totalSeconds = (ms / 1000L).coerceAtLeast(0L)
    val minutes = totalSeconds / 60L
    val seconds = totalSeconds % 60L
    return String.format("%d:%02d", minutes, seconds)
}

fun formatFileSizeMb(bytes: Long): String {
    if (bytes <= 0L) return ""
    val mb = bytes / (1024.0 * 1024.0)
    return if (mb >= 0.1) String.format("%.1f МБ", mb) else "${(bytes / 1024L).coerceAtLeast(1L)} КБ"
}

@Composable
fun VideoPreviewCard(
    videoPath: String,
    label: String,
    modifier: Modifier = Modifier,
    onDelete: (() -> Unit)? = null,
    onShare: (() -> Unit)? = null,
    onSaveToGallery: (() -> Unit)? = null
) {
    var preview by remember(videoPath) { mutableStateOf(VideoPreviewInfo()) }
    var showPlayer by remember { mutableStateOf(false) }

    LaunchedEffect(videoPath) {
        preview = loadVideoPreviewInfo(videoPath)
    }

    if (showPlayer) {
        VideoPlayerDialog(
            videoPath = videoPath,
            title = label,
            onDismiss = { showPlayer = false },
            onShare = onShare,
            onSaveToGallery = onSaveToGallery
        )
    }

    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(190.dp)
                    .background(Color(0xFF14161A))
                    .clickable(enabled = preview.exists) { showPlayer = true },
                contentAlignment = Alignment.Center
            ) {
                val bmp = preview.thumbnail
                if (bmp != null) {
                    Image(
                        bitmap = bmp.asImageBitmap(),
                        contentDescription = label,
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Crop
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Color.Black.copy(alpha = 0.28f))
                    )
                } else {
                    Icon(
                        imageVector = Icons.Default.Videocam,
                        contentDescription = null,
                        tint = Color.White.copy(alpha = 0.4f),
                        modifier = Modifier.size(48.dp)
                    )
                }

                // Кнопка Play по центру
                Box(
                    modifier = Modifier
                        .size(58.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.92f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.PlayArrow,
                        contentDescription = "Воспроизвести видео",
                        tint = Color.White,
                        modifier = Modifier.size(34.dp)
                    )
                }

                // Метка длительности и размера
                if (preview.exists) {
                    Row(
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(10.dp)
                            .background(Color.Black.copy(alpha = 0.65f), RoundedCornerShape(8.dp))
                            .padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Videocam,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(14.dp)
                        )
                        val infoText = buildString {
                            if (preview.durationMs > 0L) append(formatDuration(preview.durationMs))
                            val sizeLabel = formatFileSizeMb(preview.sizeBytes)
                            if (sizeLabel.isNotEmpty()) {
                                if (isNotEmpty()) append(" • ")
                                append(sizeLabel)
                            }
                            if (isEmpty()) append("Видео")
                        }
                        Text(
                            text = infoText,
                            color = Color.White,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }

                if (onDelete != null) {
                    IconButton(
                        onClick = onDelete,
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(8.dp)
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(Color.Black.copy(alpha = 0.6f))
                    ) {
                        Icon(
                            imageVector = Icons.Default.Delete,
                            contentDescription = "Удалить видео",
                            tint = Color.White,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            if (onShare != null || onSaveToGallery != null) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (onSaveToGallery != null) {
                        TextButton(
                            onClick = onSaveToGallery,
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("В галерею", fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }
                    if (onShare != null) {
                        TextButton(
                            onClick = onShare,
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Поделиться", fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun VideoPlayerDialog(
    videoPath: String,
    title: String,
    onDismiss: () -> Unit,
    onShare: (() -> Unit)? = null,
    onSaveToGallery: (() -> Unit)? = null
) {
    var videoViewRef by remember { mutableStateOf<VideoView?>(null) }
    var isPlaying by remember { mutableStateOf(false) }
    var isFinished by remember { mutableStateOf(false) }
    var durationMs by remember { mutableIntStateOf(0) }
    var positionMs by remember { mutableIntStateOf(0) }

    LaunchedEffect(isPlaying, videoViewRef) {
        while (isPlaying) {
            val view = videoViewRef
            if (view != null) {
                positionMs = runCatching { view.currentPosition }.getOrDefault(positionMs)
            }
            delay(200L)
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            shape = RoundedCornerShape(16.dp),
            color = Color(0xFF101216)
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = title,
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp,
                        modifier = Modifier.weight(1f)
                    )
                    if (onSaveToGallery != null) {
                        IconButton(onClick = onSaveToGallery) {
                            Icon(Icons.Default.Download, contentDescription = "Сохранить", tint = Color.White)
                        }
                    }
                    if (onShare != null) {
                        IconButton(onClick = onShare) {
                            Icon(Icons.Default.Share, contentDescription = "Поделиться", tint = Color.White)
                        }
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, contentDescription = "Закрыть", tint = Color.White)
                    }
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(340.dp)
                        .background(Color.Black),
                    contentAlignment = Alignment.Center
                ) {
                    key(videoPath) {
                        AndroidView(
                            modifier = Modifier.fillMaxSize(),
                            factory = { ctx ->
                                VideoView(ctx).apply {
                                    layoutParams = ViewGroup.LayoutParams(
                                        ViewGroup.LayoutParams.MATCH_PARENT,
                                        ViewGroup.LayoutParams.MATCH_PARENT
                                    )
                                    setVideoPath(videoPath)
                                    setOnPreparedListener { mp ->
                                        durationMs = mp.duration.coerceAtLeast(1)
                                        isFinished = false
                                        start()
                                        isPlaying = true
                                    }
                                    setOnCompletionListener {
                                        isPlaying = false
                                        isFinished = true
                                        positionMs = durationMs
                                    }
                                    setOnErrorListener { _, _, _ ->
                                        isPlaying = false
                                        true
                                    }
                                    videoViewRef = this
                                }
                            },
                            onRelease = { view ->
                                videoViewRef = null
                                runCatching { view.stopPlayback() }
                            }
                        )
                    }
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp)
                ) {
                    if (durationMs > 0) {
                        Slider(
                            value = positionMs.coerceIn(0, durationMs).toFloat(),
                            onValueChange = { newPos ->
                                positionMs = newPos.toInt()
                                videoViewRef?.seekTo(positionMs)
                                isFinished = false
                            },
                            valueRange = 0f..durationMs.toFloat(),
                            colors = SliderDefaults.colors(
                                thumbColor = MaterialTheme.colorScheme.primary,
                                activeTrackColor = MaterialTheme.colorScheme.primary
                            )
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "${formatDuration(positionMs.toLong())} / ${formatDuration(durationMs.toLong())}",
                            color = Color.White.copy(alpha = 0.8f),
                            fontSize = 12.sp
                        )

                        FilledIconButton(
                            onClick = {
                                val view = videoViewRef ?: return@FilledIconButton
                                if (isPlaying) {
                                    view.pause()
                                    isPlaying = false
                                } else {
                                    if (isFinished) {
                                        view.seekTo(0)
                                        positionMs = 0
                                        isFinished = false
                                    }
                                    view.start()
                                    isPlaying = true
                                }
                            },
                            colors = IconButtonDefaults.filledIconButtonColors(
                                containerColor = MaterialTheme.colorScheme.primary,
                                contentColor = Color.White
                            )
                        ) {
                            Icon(
                                imageVector = when {
                                    isPlaying -> Icons.Default.Pause
                                    isFinished -> Icons.Default.Replay
                                    else -> Icons.Default.PlayArrow
                                },
                                contentDescription = if (isPlaying) "Пауза" else "Играть"
                            )
                        }
                    }
                }
            }
        }
    }
}

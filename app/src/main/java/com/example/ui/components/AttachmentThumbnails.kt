package com.example.ui.components

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.pdf.PdfRenderer
import android.media.MediaPlayer
import android.os.ParcelFileDescriptor
import android.util.LruCache
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Pause
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.data.model.AttachmentKind
import com.example.data.model.IdeaAttachment
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import java.io.File

/**
 * Memory-bounded thumbnail cache for attached images and PDF page 1 previews.
 */
object AttachmentThumbnailCache {
    private val maxBytes = 4 * 1024 * 1024 // 4 MB cap
    private val cache = object : LruCache<String, Bitmap>(maxBytes) {
        override fun sizeOf(key: String, value: Bitmap): Int = value.byteCount
    }

    suspend fun getOrLoad(file: File, kind: AttachmentKind, maxDimPx: Int = 180): Bitmap? {
        if (kind != AttachmentKind.IMAGE && kind != AttachmentKind.PDF) return null
        val key = "${file.absolutePath}|${file.lastModified()}|$maxDimPx"
        cache.get(key)?.let { return it }
        return withContext(Dispatchers.IO) {
            val decoded = when (kind) {
                AttachmentKind.IMAGE -> decodeImageThumb(file, maxDimPx)
                AttachmentKind.PDF -> decodePdfPageOneThumb(file, maxDimPx)
                AttachmentKind.VIDEO,
                AttachmentKind.AUDIO,
                AttachmentKind.TEXT,
                AttachmentKind.OTHER -> null
            }
            if (decoded != null) {
                cache.put(key, decoded)
            }
            decoded
        }
    }

    private fun decodeImageThumb(file: File, maxDimPx: Int): Bitmap? = runCatching {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(file.absolutePath, bounds)
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
        var sample = 1
        while (bounds.outWidth / sample > maxDimPx * 2 || bounds.outHeight / sample > maxDimPx * 2) {
            sample *= 2
        }
        val opts = BitmapFactory.Options().apply {
            inSampleSize = sample
            inPreferredConfig = Bitmap.Config.RGB_565
        }
        BitmapFactory.decodeFile(file.absolutePath, opts)
    }.getOrNull()

    private fun decodePdfPageOneThumb(file: File, maxDimPx: Int): Bitmap? = runCatching {
        ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY).use { pfd ->
            PdfRenderer(pfd).use { renderer ->
                if (renderer.pageCount <= 0) return null
                renderer.openPage(0).use { page ->
                    val ratio = page.height.toFloat() / page.width.toFloat().coerceAtLeast(1f)
                    val w = maxDimPx.coerceAtLeast(64)
                    val h = (w * ratio).toInt().coerceIn(64, maxDimPx * 2)
                    val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
                    bmp.eraseColor(android.graphics.Color.WHITE)
                    page.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                    bmp
                }
            }
        }
    }.getOrNull()
}

@Composable
fun AttachmentThumbnailBox(
    attachment: IdeaAttachment,
    file: File?,
    size: Dp,
    modifier: Modifier = Modifier
) {
    var bitmap by remember(attachment.id, file?.absolutePath) { mutableStateOf<Bitmap?>(null) }
    val supportsThumb = file != null && (attachment.kind == AttachmentKind.IMAGE || attachment.kind == AttachmentKind.PDF)

    LaunchedEffect(file?.absolutePath, attachment.kind) {
        if (supportsThumb && file.exists()) {
            bitmap = AttachmentThumbnailCache.getOrLoad(file, attachment.kind)
        }
    }

    val shape = RoundedCornerShape(if (size >= 36.dp) 10.dp else 6.dp)
    Box(
        modifier = modifier
            .size(size)
            .clip(shape)
            .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)),
        contentAlignment = Alignment.Center
    ) {
        val bmp = bitmap
        if (bmp != null) {
            Image(
                bitmap = bmp.asImageBitmap(),
                contentDescription = attachment.kind.labelEs,
                contentScale = ContentScale.Crop,
                modifier = Modifier.matchParentSize()
            )
        } else {
            Icon(
                imageVector = attachmentIcon(attachment.kind, attachment.extension),
                contentDescription = attachment.kind.labelEs,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(size * 0.56f)
            )
        }
    }
}

@Composable
fun InlineAudioMiniPlayer(
    file: File,
    modifier: Modifier = Modifier
) {
    var isPlaying by remember(file.absolutePath) { mutableStateOf(false) }
    var isPreparing by remember(file.absolutePath) { mutableStateOf(false) }
    var progress by remember(file.absolutePath) { mutableFloatStateOf(0f) }
    var durationLabel by remember(file.absolutePath) { mutableStateOf("") }
    var activePlayer by remember(file.absolutePath) { mutableStateOf<MediaPlayer?>(null) }

    DisposableEffect(file.absolutePath) {
        onDispose {
            runCatching {
                activePlayer?.let { p ->
                    if (p.isPlaying) p.stop()
                    p.release()
                }
            }
            activePlayer = null
        }
    }

    LaunchedEffect(isPlaying, activePlayer) {
        while (isPlaying) {
            val p = activePlayer ?: break
            val pos = runCatching { p.currentPosition }.getOrDefault(0)
            val dur = runCatching { p.duration }.getOrDefault(1).coerceAtLeast(1)
            progress = (pos.toFloat() / dur.toFloat()).coerceIn(0f, 1f)
            durationLabel = formatMiniTime(pos)
            delay(250L)
        }
    }

    Row(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.65f))
            .padding(end = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        IconButton(
            onClick = {
                val existing = activePlayer
                if (existing != null) {
                    if (isPlaying) {
                        runCatching { existing.pause() }
                        isPlaying = false
                    } else {
                        runCatching { existing.start() }
                        isPlaying = true
                    }
                    return@IconButton
                }
                if (isPreparing) return@IconButton
                isPreparing = true
                runCatching {
                    MediaPlayer().apply {
                        setDataSource(file.absolutePath)
                        setOnPreparedListener { mp ->
                            isPreparing = false
                            durationLabel = formatMiniTime(mp.duration)
                            mp.start()
                            isPlaying = true
                        }
                        setOnCompletionListener {
                            isPlaying = false
                            progress = 1f
                        }
                        setOnErrorListener { mp, _, _ ->
                            isPreparing = false
                            isPlaying = false
                            runCatching { mp.release() }
                            activePlayer = null
                            true
                        }
                        activePlayer = this
                        prepareAsync()
                    }
                }.onFailure {
                    isPreparing = false
                }
            }
        ) {
            when {
                isPreparing -> CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                isPlaying -> Icon(
                    imageVector = Icons.Outlined.Pause,
                    contentDescription = "Pausar audio",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp)
                )
                else -> Icon(
                    imageVector = Icons.Outlined.PlayArrow,
                    contentDescription = "Reproducir audio",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp)
                )
            }
        }

        LinearProgressIndicator(
            progress = { progress },
            modifier = Modifier
                .weight(1f)
                .height(4.dp)
                .clip(RoundedCornerShape(50))
        )

        if (durationLabel.isNotBlank()) {
            Text(
                text = durationLabel,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

private fun formatMiniTime(ms: Int): String {
    val total = (ms / 1000).coerceAtLeast(0)
    return "%d:%02d".format(total / 60, total % 60)
}

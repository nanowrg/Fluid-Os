package com.example.ui.components

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.pdf.PdfRenderer
import android.media.MediaPlayer
import android.media.PlaybackParams
import android.net.Uri
import android.os.Build
import android.os.ParcelFileDescriptor
import android.widget.MediaController
import android.widget.VideoView
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import android.content.ClipData
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.InsertDriveFile
import androidx.compose.material.icons.outlined.AudioFile
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Pause
import androidx.compose.material.icons.outlined.PictureAsPdf
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.ZoomIn
import androidx.compose.material.icons.outlined.ZoomOut
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.ClipEntry
import androidx.compose.ui.platform.LocalClipboard
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.launch
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.model.AttachmentKind
import com.example.data.model.IdeaAttachment
import com.example.data.model.isCodeOrPineExtension
import com.example.data.model.isMarkdownExtension
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileInputStream
import java.nio.charset.StandardCharsets

private const val MAX_TEXT_PREVIEW_BYTES = 512 * 1024

@Composable
fun AttachmentViewerDialog(
    attachment: IdeaAttachment,
    file: File?,
    onDismiss: () -> Unit,
    canAnalyzeWithAi: Boolean = false,
    isAnalyzingAi: Boolean = false,
    aiResultText: String? = null,
    aiErrorText: String? = null,
    onSummarizeWithAi: (() -> Unit)? = null,
    onExtractTasksWithAi: (() -> Unit)? = null,
    onOpenSettings: (() -> Unit)? = null
) {
    val clipboard = LocalClipboard.current
    val scope = rememberCoroutineScope()
    var copiedNotice by remember { mutableStateOf(false) }
    var loadedTextForCopy by remember(attachment.id) { mutableStateOf<String?>(null) }
    val supportsAi = canAnalyzeWithAi && (
        attachment.kind == AttachmentKind.TEXT ||
            attachment.kind == AttachmentKind.IMAGE ||
            attachment.kind == AttachmentKind.PDF ||
            attachment.kind == AttachmentKind.OTHER
        )

    LaunchedEffect(copiedNotice) {
        if (copiedNotice) {
            delay(1800L)
            copiedNotice = false
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            dismissOnBackPress = true,
            dismissOnClickOutside = false
        )
    ) {
        Surface(
            modifier = Modifier
                .fillMaxSize()
                .testTag("attachment_viewer_dialog"),
            color = if (attachment.kind == AttachmentKind.IMAGE || attachment.kind == AttachmentKind.VIDEO) {
                Color.Black
            } else {
                MaterialTheme.colorScheme.background
            }
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
            ) {
                val isDarkCanvas = attachment.kind == AttachmentKind.IMAGE || attachment.kind == AttachmentKind.VIDEO
                val headerFg = if (isDarkCanvas) Color.White else MaterialTheme.colorScheme.onSurface
                val headerSub = if (isDarkCanvas) Color(0xFFBDBDBD) else MaterialTheme.colorScheme.onSurfaceVariant

                // Top Viewer Header
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(if (isDarkCanvas) Color.Black.copy(alpha = 0.8f) else MaterialTheme.colorScheme.surface)
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("close_attachment_viewer_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Close,
                            contentDescription = "Cerrar visor",
                            tint = headerFg
                        )
                    }

                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .padding(horizontal = 6.dp)
                    ) {
                        Text(
                            text = attachment.displayName,
                            style = MaterialTheme.typography.titleSmall,
                            color = headerFg,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${attachment.kind.labelEs}${if (attachment.extension.isNotBlank()) " · .${attachment.extension}" else ""} · ${attachment.formattedSize}" +
                                if (copiedNotice) " · Copiado" else "",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (copiedNotice) MaterialTheme.colorScheme.primary else headerSub,
                            maxLines = 1
                        )
                    }

                    if (!loadedTextForCopy.isNullOrEmpty()) {
                        IconButton(
                            onClick = {
                                val text = loadedTextForCopy.orEmpty()
                                scope.launch {
                                    clipboard.setClipEntry(
                                        ClipEntry(ClipData.newPlainText("attachment_text", text))
                                    )
                                }
                                copiedNotice = true
                            }
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.ContentCopy,
                                contentDescription = "Copiar contenido",
                                tint = headerFg
                            )
                        }
                    } else {
                        Spacer(Modifier.width(48.dp))
                    }
                }

                // Content Body
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentAlignment = Alignment.Center
                ) {
                    if (file == null || !file.exists()) {
                        ViewerStatusMessage(
                            icon = Icons.AutoMirrored.Outlined.InsertDriveFile,
                            title = "Archivo no disponible",
                            subtitle = "No se encontró el archivo guardado en este dispositivo."
                        )
                    } else {
                        when (attachment.kind) {
                            AttachmentKind.IMAGE -> ZoomableImageViewer(file = file)
                            AttachmentKind.VIDEO -> InAppVideoPlayer(file = file)
                            AttachmentKind.AUDIO -> InAppAudioPlayer(file = file, displayName = attachment.displayName)
                            AttachmentKind.PDF -> InAppPdfViewer(file = file)
                            AttachmentKind.TEXT -> InAppTextCodeViewer(
                                file = file,
                                extension = attachment.extension,
                                onTextLoaded = { loadedTextForCopy = it }
                            )
                            AttachmentKind.OTHER -> FallbackFileViewer(
                                file = file,
                                attachment = attachment,
                                onTextLoaded = { loadedTextForCopy = it }
                            )
                        }
                    }
                }

                // Optional Gemini intelligence bar for Text / Markdown / Pine / Image / PDF
                if (supportsAi && file != null && file.exists() && (onSummarizeWithAi != null || onExtractTasksWithAi != null)) {
                    Surface(
                        color = if (isDarkCanvas) Color(0xFF14161D) else MaterialTheme.colorScheme.surfaceContainerLow,
                        tonalElevation = 2.dp,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            if (!aiResultText.isNullOrBlank()) {
                                Text(
                                    text = aiResultText,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (isDarkCanvas) Color(0xFFE5E7EB) else MaterialTheme.colorScheme.onSurface,
                                    maxLines = 4,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            if (!aiErrorText.isNullOrBlank()) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = aiErrorText,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.error,
                                        modifier = Modifier.weight(1f)
                                    )
                                    if (aiErrorText.contains("Ajustes", ignoreCase = true) && onOpenSettings != null) {
                                        TextButton(onClick = {
                                            onDismiss()
                                            onOpenSettings()
                                        }) {
                                            Text("Ajustes")
                                        }
                                    }
                                }
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                if (onSummarizeWithAi != null) {
                                    Button(
                                        onClick = onSummarizeWithAi,
                                        enabled = !isAnalyzingAi,
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(48.dp)
                                            .testTag("viewer_ai_summarize_button")
                                    ) {
                                        if (isAnalyzingAi) {
                                            CircularProgressIndicator(
                                                modifier = Modifier.size(16.dp),
                                                color = MaterialTheme.colorScheme.onPrimary,
                                                strokeWidth = 2.dp
                                            )
                                        } else {
                                            Icon(
                                                imageVector = Icons.Outlined.AutoAwesome,
                                                contentDescription = null,
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Spacer(Modifier.width(6.dp))
                                            Text("Resumir IA", maxLines = 1)
                                        }
                                    }
                                }
                                if (onExtractTasksWithAi != null) {
                                    OutlinedButton(
                                        onClick = onExtractTasksWithAi,
                                        enabled = !isAnalyzingAi,
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(48.dp)
                                            .testTag("viewer_ai_extract_tasks_button")
                                    ) {
                                        Text("Extraer tareas", maxLines = 1)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ZoomableImageViewer(file: File) {
    var bitmap by remember(file.absolutePath) { mutableStateOf<Bitmap?>(null) }
    var failed by remember(file.absolutePath) { mutableStateOf(false) }
    var scale by remember { mutableFloatStateOf(1f) }
    var offset by remember { mutableStateOf(Offset.Zero) }

    LaunchedEffect(file.absolutePath) {
        val decoded = withContext(Dispatchers.IO) {
            decodeSampledBitmap(file, maxDimPx = 2048)
        }
        if (decoded != null) {
            bitmap = decoded
        } else {
            failed = true
        }
    }

    val currentBitmap = bitmap
    when {
        failed -> ViewerStatusMessage(
            icon = Icons.AutoMirrored.Outlined.InsertDriveFile,
            title = "No se pudo abrir la imagen",
            subtitle = "El formato puede estar dañado o no soportado.",
            darkSurface = true
        )
        currentBitmap == null -> CircularProgressIndicator(color = Color.White)
        else -> {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(Unit) {
                        detectTapGestures(
                            onDoubleTap = {
                                if (scale > 1.2f) {
                                    scale = 1f
                                    offset = Offset.Zero
                                } else {
                                    scale = 2.5f
                                }
                            }
                        )
                    }
                    .pointerInput(Unit) {
                        detectTransformGestures { _, pan, zoom, _ ->
                            val nextScale = (scale * zoom).coerceIn(1f, 5f)
                            scale = nextScale
                            offset = if (nextScale > 1.02f) offset + pan else Offset.Zero
                        }
                    },
                contentAlignment = Alignment.Center
            ) {
                Image(
                    bitmap = currentBitmap.asImageBitmap(),
                    contentDescription = file.name,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            scaleX = scale
                            scaleY = scale
                            translationX = offset.x
                            translationY = offset.y
                        }
                )
            }
        }
    }
}

@Composable
private fun InAppVideoPlayer(file: File) {
    var errorMessage by remember(file.absolutePath) { mutableStateOf<String?>(null) }
    var videoViewRef by remember { mutableStateOf<VideoView?>(null) }

    DisposableEffect(file.absolutePath) {
        onDispose {
            runCatching { videoViewRef?.stopPlayback() }
            videoViewRef = null
        }
    }

    if (errorMessage != null) {
        ViewerStatusMessage(
            icon = Icons.AutoMirrored.Outlined.InsertDriveFile,
            title = "No se pudo reproducir el video",
            subtitle = errorMessage.orEmpty(),
            darkSurface = true
        )
    } else {
        AndroidView(
            modifier = Modifier.fillMaxSize(),
            factory = { ctx ->
                VideoView(ctx).apply {
                    videoViewRef = this
                    val controller = MediaController(ctx)
                    controller.setAnchorView(this)
                    setMediaController(controller)
                    setVideoURI(Uri.fromFile(file))
                    setOnPreparedListener { mp ->
                        mp.isLooping = false
                        start()
                    }
                    setOnErrorListener { _, _, _ ->
                        errorMessage = "El códec o formato de video no es compatible con este dispositivo."
                        true
                    }
                }
            }
        )
    }
}

@Composable
private fun InAppAudioPlayer(file: File, displayName: String) {
    var isPrepared by remember(file.absolutePath) { mutableStateOf(false) }
    var isPlaying by remember(file.absolutePath) { mutableStateOf(false) }
    var durationMs by remember(file.absolutePath) { mutableIntStateOf(0) }
    var positionMs by remember(file.absolutePath) { mutableIntStateOf(0) }
    var speed by remember { mutableFloatStateOf(1f) }
    var errorMsg by remember(file.absolutePath) { mutableStateOf<String?>(null) }

    val player = remember(file.absolutePath) { MediaPlayer() }

    DisposableEffect(file.absolutePath) {
        try {
            player.setDataSource(file.absolutePath)
            player.setOnPreparedListener { mp ->
                durationMs = mp.duration.coerceAtLeast(1)
                isPrepared = true
                mp.start()
                isPlaying = true
            }
            player.setOnCompletionListener {
                isPlaying = false
                positionMs = durationMs
            }
            player.setOnErrorListener { _, _, _ ->
                errorMsg = "El archivo de audio no pudo reproducirse."
                true
            }
            player.prepareAsync()
        } catch (_: Exception) {
            errorMsg = "No se pudo abrir el archivo de audio."
        }
        onDispose {
            runCatching {
                if (player.isPlaying) player.stop()
                player.release()
            }
        }
    }

    LaunchedEffect(isPlaying, isPrepared) {
        while (isPlaying && isPrepared) {
            positionMs = runCatching { player.currentPosition }.getOrDefault(positionMs)
            delay(250L)
        }
    }

    if (errorMsg != null) {
        ViewerStatusMessage(
            icon = Icons.Outlined.AudioFile,
            title = "Audio no reproducible",
            subtitle = errorMsg.orEmpty()
        )
        return
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        Box(
            modifier = Modifier
                .size(120.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.primaryContainer),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Outlined.AudioFile,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                modifier = Modifier.size(56.dp)
            )
        }

        Text(
            text = displayName,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )

        if (!isPrepared) {
            CircularProgressIndicator()
        } else {
            Column(modifier = Modifier.fillMaxWidth()) {
                Slider(
                    value = positionMs.toFloat().coerceIn(0f, durationMs.toFloat()),
                    onValueChange = { next ->
                        positionMs = next.toInt()
                        runCatching { player.seekTo(positionMs) }
                    },
                    valueRange = 0f..durationMs.toFloat().coerceAtLeast(1f)
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(formatDurationMs(positionMs), style = MaterialTheme.typography.labelSmall)
                    Text(formatDurationMs(durationMs), style = MaterialTheme.typography.labelSmall)
                }
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                FilledIconButton(
                    onClick = {
                        if (isPlaying) {
                            runCatching { player.pause() }
                            isPlaying = false
                        } else {
                            runCatching {
                                if (positionMs >= durationMs - 200) player.seekTo(0)
                                player.start()
                            }
                            isPlaying = true
                        }
                    },
                    modifier = Modifier.size(64.dp)
                ) {
                    Icon(
                        imageVector = if (isPlaying) Icons.Outlined.Pause else Icons.Outlined.PlayArrow,
                        contentDescription = if (isPlaying) "Pausar" else "Reproducir",
                        modifier = Modifier.size(32.dp)
                    )
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(1f, 1.25f, 1.5f, 2f).forEach { candidate ->
                    FilterChip(
                        selected = speed == candidate,
                        onClick = {
                            speed = candidate
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                                runCatching {
                                    player.playbackParams = PlaybackParams().setSpeed(candidate)
                                }
                            }
                        },
                        label = {
                            Text(if (candidate == 1f) "1x" else "${candidate}x")
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun InAppPdfViewer(file: File) {
    val context = LocalContext.current
    var pageCount by remember(file.absolutePath) { mutableIntStateOf(0) }
    var zoomed by remember { mutableStateOf(false) }
    var errorMsg by remember(file.absolutePath) { mutableStateOf<String?>(null) }

    val rendererHolder = remember(file.absolutePath) {
        runCatching {
            val pfd = ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY)
            val renderer = PdfRenderer(pfd)
            pageCount = renderer.pageCount
            pfd to renderer
        }.onFailure {
            errorMsg = "No se pudo leer este PDF (puede estar cifrado o dañado)."
        }.getOrNull()
    }

    DisposableEffect(rendererHolder) {
        onDispose {
            runCatching { rendererHolder?.second?.close() }
            runCatching { rendererHolder?.first?.close() }
        }
    }

    if (errorMsg != null || rendererHolder == null) {
        ViewerStatusMessage(
            icon = Icons.Outlined.PictureAsPdf,
            title = "PDF no disponible",
            subtitle = errorMsg ?: "No se pudo abrir el documento PDF."
        )
        return
    }

    val renderer = rendererHolder.second
    val targetWidthPx = remember(zoomed) {
        val density = context.resources.displayMetrics.density
        ((if (zoomed) 980 else 600) * density).toInt().coerceIn(720, 2200)
    }

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.surfaceContainerLow)
                .padding(horizontal = 16.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "$pageCount ${if (pageCount == 1) "página" else "páginas"}",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            IconButton(onClick = { zoomed = !zoomed }) {
                Icon(
                    imageVector = if (zoomed) Icons.Outlined.ZoomOut else Icons.Outlined.ZoomIn,
                    contentDescription = if (zoomed) "Ajustar PDF" else "Ampliar PDF"
                )
            }
        }

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .then(if (zoomed) Modifier.horizontalScroll(rememberScrollState()) else Modifier),
            contentPadding = PaddingValues(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(pageCount, key = { it }) { index ->
                PdfPageItem(renderer = renderer, pageIndex = index, renderWidthPx = targetWidthPx, zoomed = zoomed)
            }
        }
    }
}

@Composable
private fun PdfPageItem(
    renderer: PdfRenderer,
    pageIndex: Int,
    renderWidthPx: Int,
    zoomed: Boolean
) {
    var pageBitmap by remember(renderer, pageIndex, renderWidthPx) { mutableStateOf<Bitmap?>(null) }

    LaunchedEffect(renderer, pageIndex, renderWidthPx) {
        withContext(Dispatchers.IO) {
            synchronized(renderer) {
                runCatching {
                    renderer.openPage(pageIndex).use { page ->
                        val ratio = page.height.toFloat() / page.width.toFloat().coerceAtLeast(1f)
                        val w = renderWidthPx
                        val h = (w * ratio).toInt().coerceIn(200, 3200)
                        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
                        bmp.eraseColor(android.graphics.Color.WHITE)
                        page.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                        bmp
                    }
                }.getOrNull()
            }?.let { pageBitmap = it }
        }
    }

    Surface(
        shape = RoundedCornerShape(10.dp),
        color = Color.White,
        shadowElevation = 2.dp,
        modifier = if (zoomed) Modifier.width(640.dp) else Modifier.fillMaxWidth()
    ) {
        Column {
            val bmp = pageBitmap
            if (bmp != null) {
                Image(
                    bitmap = bmp.asImageBitmap(),
                    contentDescription = "Página ${pageIndex + 1}",
                    contentScale = ContentScale.FillWidth,
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(bmp.width.toFloat() / bmp.height.toFloat().coerceAtLeast(1f))
                )
            } else {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(320.dp),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(strokeWidth = 2.dp)
                }
            }
            Text(
                text = "Página ${pageIndex + 1}",
                style = MaterialTheme.typography.labelSmall,
                color = Color.DarkGray,
                modifier = Modifier
                    .align(Alignment.End)
                    .padding(horizontal = 10.dp, vertical = 4.dp)
            )
        }
    }
}

@Composable
private fun InAppTextCodeViewer(
    file: File,
    extension: String,
    onTextLoaded: (String) -> Unit
) {
    var content by remember(file.absolutePath) { mutableStateOf<String?>(null) }
    var truncated by remember(file.absolutePath) { mutableStateOf(false) }
    var errorMsg by remember(file.absolutePath) { mutableStateOf<String?>(null) }

    val isMarkdown = remember(extension) { isMarkdownExtension(extension) }
    val isCode = remember(extension) { isCodeOrPineExtension(extension) }
    var showRawMarkdown by remember { mutableStateOf(false) }

    LaunchedEffect(file.absolutePath) {
        withContext(Dispatchers.IO) {
            runCatching {
                val (text, wasTruncated) = readBoundedUtf8Text(file, MAX_TEXT_PREVIEW_BYTES)
                content = text
                truncated = wasTruncated
                onTextLoaded(text)
            }.onFailure {
                errorMsg = "No se pudo leer este archivo de texto."
            }
        }
    }

    if (errorMsg != null) {
        ViewerStatusMessage(Icons.Outlined.Description, "Error de lectura", errorMsg.orEmpty())
        return
    }
    val raw = content
    if (raw == null) {
        CircularProgressIndicator()
        return
    }

    val primaryColor = MaterialTheme.colorScheme.primary
    val secondaryColor = MaterialTheme.colorScheme.tertiary
    val commentColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.72f)
    val codeBg = MaterialTheme.colorScheme.surfaceContainerHigh

    val formatted = remember(raw, isMarkdown, isCode, showRawMarkdown, primaryColor, secondaryColor, commentColor, codeBg) {
        when {
            isMarkdown && !showRawMarkdown -> renderSimpleMarkdown(raw, primaryColor, codeBg)
            isCode -> renderSimpleCodeHighlight(raw, primaryColor, secondaryColor, commentColor)
            else -> AnnotatedString(raw)
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        if (isMarkdown || isCode) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.surfaceContainerLow)
                    .padding(horizontal = 16.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = if (isCode) Icons.Outlined.Code else Icons.Outlined.Description,
                    contentDescription = null,
                    tint = primaryColor,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = if (isCode) "Vista de código (.${extension})" else if (showRawMarkdown) "Markdown sin formato" else "Vista Markdown",
                    style = MaterialTheme.typography.labelMedium,
                    modifier = Modifier.weight(1f)
                )
                if (isMarkdown) {
                    FilterChip(
                        selected = showRawMarkdown,
                        onClick = { showRawMarkdown = !showRawMarkdown },
                        label = { Text(if (showRawMarkdown) "Formatear" else "Ver raw") }
                    )
                }
            }
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .then(if (isCode) Modifier.horizontalScroll(rememberScrollState()) else Modifier)
                .padding(16.dp)
        ) {
            Text(
                text = formatted,
                style = if (isCode || (isMarkdown && showRawMarkdown)) {
                    MaterialTheme.typography.bodySmall.copy(
                        fontFamily = FontFamily.Monospace,
                        lineHeight = 20.sp
                    )
                } else {
                    MaterialTheme.typography.bodyMedium.copy(lineHeight = 22.sp)
                },
                color = MaterialTheme.colorScheme.onBackground
            )
            if (truncated) {
                Spacer(Modifier.height(14.dp))
                Text(
                    text = "Vista previa limitada a los primeros 512 KB.",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun FallbackFileViewer(
    file: File,
    attachment: IdeaAttachment,
    onTextLoaded: (String) -> Unit
) {
    var looksLikeText by remember(file.absolutePath) { mutableStateOf<Boolean?>(null) }

    LaunchedEffect(file.absolutePath) {
        withContext(Dispatchers.IO) {
            looksLikeText = isPrintableTextSample(file)
        }
    }

    when (looksLikeText) {
        null -> CircularProgressIndicator()
        true -> InAppTextCodeViewer(file = file, extension = attachment.extension, onTextLoaded = onTextLoaded)
        false -> ViewerStatusMessage(
            icon = Icons.AutoMirrored.Outlined.InsertDriveFile,
            title = attachment.displayName,
            subtitle = "Archivo binario guardado (${attachment.mimeType} · ${attachment.formattedSize}). " +
                "Puedes visualizar fotos, videos, audios, PDF y archivos de texto/código directamente dentro de Fluid OS."
        )
    }
}

@Composable
private fun ViewerStatusMessage(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String,
    darkSurface: Boolean = false
) {
    Column(
        modifier = Modifier.padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (darkSurface) Color.White else MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(48.dp)
        )
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            color = if (darkSurface) Color.White else MaterialTheme.colorScheme.onSurface
        )
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodySmall,
            color = if (darkSurface) Color(0xFFCCCCCC) else MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

private fun decodeSampledBitmap(file: File, maxDimPx: Int): Bitmap? = runCatching {
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    BitmapFactory.decodeFile(file.absolutePath, bounds)
    if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
    var sample = 1
    while (bounds.outWidth / sample > maxDimPx || bounds.outHeight / sample > maxDimPx) {
        sample *= 2
    }
    val opts = BitmapFactory.Options().apply { inSampleSize = sample }
    BitmapFactory.decodeFile(file.absolutePath, opts)
}.getOrNull()

private fun readBoundedUtf8Text(file: File, maxBytes: Int): Pair<String, Boolean> {
    FileInputStream(file).use { input ->
        val buf = ByteArray(minOf(file.length().coerceAtLeast(1L), maxBytes.toLong()).toInt())
        var offset = 0
        while (offset < buf.size) {
            val read = input.read(buf, offset, buf.size - offset)
            if (read <= 0) break
            offset += read
        }
        val wasTruncated = file.length() > maxBytes.toLong()
        return String(buf, 0, offset, StandardCharsets.UTF_8) to wasTruncated
    }
}

private fun isPrintableTextSample(file: File): Boolean = runCatching {
    FileInputStream(file).use { input ->
        val sample = ByteArray(minOf(file.length().toInt().coerceAtLeast(0), 2048))
        val read = input.read(sample)
        if (read <= 0) return true
        var controlCount = 0
        for (i in 0 until read) {
            val b = sample[i].toInt() and 0xFF
            if (b == 0) return false
            if (b < 9 || (b in 14..31)) controlCount++
        }
        controlCount <= read / 10
    }
}.getOrDefault(false)

private fun renderSimpleMarkdown(
    source: String,
    accent: Color,
    codeBg: Color
): AnnotatedString = buildAnnotatedString {
    var inCodeBlock = false
    source.lines().forEachIndexed { idx, line ->
        if (idx > 0) append('\n')
        val trimmed = line.trimStart()
        if (trimmed.startsWith("```")) {
            inCodeBlock = !inCodeBlock
            return@forEachIndexed
        }
        if (inCodeBlock) {
            val start = length
            append(line)
            addStyle(SpanStyle(fontFamily = FontFamily.Monospace, background = codeBg), start, length)
            return@forEachIndexed
        }
        when {
            trimmed.startsWith("### ") -> {
                val start = length
                append(trimmed.removePrefix("### "))
                addStyle(SpanStyle(fontWeight = FontWeight.SemiBold, fontSize = 16.sp, color = accent), start, length)
            }
            trimmed.startsWith("## ") -> {
                val start = length
                append(trimmed.removePrefix("## "))
                addStyle(SpanStyle(fontWeight = FontWeight.Bold, fontSize = 18.sp, color = accent), start, length)
            }
            trimmed.startsWith("# ") -> {
                val start = length
                append(trimmed.removePrefix("# "))
                addStyle(SpanStyle(fontWeight = FontWeight.Bold, fontSize = 21.sp, color = accent), start, length)
            }
            trimmed.startsWith("- ") || trimmed.startsWith("* ") -> {
                append("• ")
                appendInlineMarkdown(trimmed.substring(2), codeBg)
            }
            else -> appendInlineMarkdown(line, codeBg)
        }
    }
}

private fun AnnotatedString.Builder.appendInlineMarkdown(text: String, codeBg: Color) {
    var i = 0
    while (i < text.length) {
        if (text.startsWith("**", i)) {
            val end = text.indexOf("**", i + 2)
            if (end > i + 2) {
                val start = length
                append(text.substring(i + 2, end))
                addStyle(SpanStyle(fontWeight = FontWeight.Bold), start, length)
                i = end + 2
                continue
            }
        }
        if (text[i] == '`') {
            val end = text.indexOf('`', i + 1)
            if (end > i + 1) {
                val start = length
                append(text.substring(i + 1, end))
                addStyle(SpanStyle(fontFamily = FontFamily.Monospace, background = codeBg), start, length)
                i = end + 1
                continue
            }
        }
        append(text[i])
        i++
    }
}

private val CODE_KEYWORDS = Regex(
    "\\b(indicator|strategy|study|plot|plotshape|plotchar|alertcondition|var|varip|input|if|else|for|while|switch|return|fun|val|class|data|object|def|function|const|let|import|export|true|false|na|and|or|not|ta|math|str|array|matrix|label|line|box|color)\\b"
)

private fun renderSimpleCodeHighlight(
    source: String,
    keywordColor: Color,
    stringColor: Color,
    commentColor: Color
): AnnotatedString = buildAnnotatedString {
    val lines = source.lines()
    val padWidth = lines.size.toString().length
    lines.forEachIndexed { idx, line ->
        if (idx > 0) append('\n')
        val lineNumStart = length
        append("${(idx + 1).toString().padStart(padWidth)} │ ")
        addStyle(SpanStyle(color = commentColor.copy(alpha = 0.55f)), lineNumStart, length)

        val lineStart = length
        append(line)

        val commentIdx = when {
            line.contains("//") -> line.indexOf("//")
            line.trimStart().startsWith("#") -> line.indexOf('#')
            else -> -1
        }
        val codeEnd = if (commentIdx >= 0) commentIdx else line.length
        if (commentIdx >= 0) {
            addStyle(SpanStyle(color = commentColor), lineStart + commentIdx, lineStart + line.length)
        }
        val activeSlice = line.substring(0, codeEnd)
        CODE_KEYWORDS.findAll(activeSlice).forEach { match ->
            addStyle(
                SpanStyle(color = keywordColor, fontWeight = FontWeight.SemiBold),
                lineStart + match.range.first,
                lineStart + match.range.last + 1
            )
        }
        Regex("\"[^\"]*\"|'[^']*'").findAll(activeSlice).forEach { match ->
            addStyle(
                SpanStyle(color = stringColor),
                lineStart + match.range.first,
                lineStart + match.range.last + 1
            )
        }
    }
}

private fun formatDurationMs(ms: Int): String {
    val totalSecs = (ms / 1000).coerceAtLeast(0)
    val mins = totalSecs / 60
    val secs = totalSecs % 60
    return "%02d:%02d".format(mins, secs)
}

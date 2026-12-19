package com.example.data.model

import java.util.Locale

enum class AttachmentKind(val labelEs: String) {
    IMAGE("Imagen"),
    VIDEO("Video"),
    AUDIO("Audio"),
    PDF("PDF"),
    TEXT("Texto"),
    OTHER("Archivo")
}

data class IdeaAttachment(
    val id: String,
    val ideaId: String,
    val displayName: String,
    val mimeType: String,
    val extension: String,
    val kind: AttachmentKind,
    val localFileName: String,
    val sizeBytes: Long,
    val addedAtMillis: Long
) {
    val formattedSize: String
        get() = formatAttachmentSize(sizeBytes)
}

fun formatAttachmentSize(bytes: Long): String {
    val safe = bytes.coerceAtLeast(0L)
    return when {
        safe < 1024L -> "$safe B"
        safe < 1024L * 1024L -> String.format(Locale.US, "%.0f KB", safe / 1024.0)
        else -> String.format(Locale.US, "%.1f MB", safe / (1024.0 * 1024.0))
    }
}

private val IMAGE_EXTS = setOf("jpg", "jpeg", "png", "webp", "gif", "bmp", "heic", "heif")
private val VIDEO_EXTS = setOf("mp4", "webm", "mkv", "mov", "3gp", "m4v", "avi")
private val AUDIO_EXTS = setOf("mp3", "wav", "m4a", "ogg", "aac", "flac", "opus", "wma")
private val TEXT_EXTS = setOf(
    "txt", "md", "markdown", "pine", "pinescript", "json", "csv", "xml",
    "kt", "kts", "java", "py", "js", "ts", "tsx", "jsx", "html", "htm",
    "css", "scss", "yml", "yaml", "toml", "ini", "cfg", "conf", "log",
    "sql", "sh", "bash", "c", "h", "cpp", "hpp", "cs", "go", "rs", "php",
    "rb", "swift", "dart", "gradle", "properties", "env", "svg"
)

fun resolveAttachmentKind(mimeType: String, extension: String): AttachmentKind {
    val ext = extension.lowercase(Locale.ROOT).trimStart('.')
    val mime = mimeType.lowercase(Locale.ROOT).substringBefore(';').trim()
    return when {
        ext == "pdf" || mime == "application/pdf" -> AttachmentKind.PDF
        ext in IMAGE_EXTS || mime.startsWith("image/") -> AttachmentKind.IMAGE
        ext in VIDEO_EXTS || mime.startsWith("video/") -> AttachmentKind.VIDEO
        ext in AUDIO_EXTS || mime.startsWith("audio/") -> AttachmentKind.AUDIO
        ext in TEXT_EXTS || mime.startsWith("text/") ||
            mime == "application/json" ||
            mime == "application/xml" ||
            mime == "application/javascript" -> AttachmentKind.TEXT
        else -> AttachmentKind.OTHER
    }
}

fun isMarkdownExtension(extension: String): Boolean {
    val ext = extension.lowercase(Locale.ROOT).trimStart('.')
    return ext == "md" || ext == "markdown"
}

fun isCodeOrPineExtension(extension: String): Boolean {
    val ext = extension.lowercase(Locale.ROOT).trimStart('.')
    return ext in setOf(
        "pine", "pinescript", "kt", "kts", "java", "py", "js", "ts", "tsx", "jsx",
        "json", "xml", "html", "htm", "css", "yml", "yaml", "sql", "sh", "c", "cpp",
        "cs", "go", "rs", "php", "rb", "swift", "dart", "gradle"
    )
}

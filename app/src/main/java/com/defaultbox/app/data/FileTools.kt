package com.defaultbox.app.data

import android.content.ContentUris
import android.content.Context
import android.graphics.BitmapFactory
import android.net.Uri
import android.provider.MediaStore
import android.provider.OpenableColumns
import android.util.Base64
import androidx.documentfile.provider.DocumentFile
import java.io.ByteArrayOutputStream
import java.io.InputStream
import java.security.MessageDigest
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class LocalFileItem(
    val name: String,
    val uri: Uri,
    val size: Long,
    val mime: String,
    val modified: Long = 0L,
    val path: String = "",
    val isDirectory: Boolean = false,
    val childCount: Int = 0,
)

object FileTools {
    fun queryNameAndSize(context: Context, uri: Uri): Pair<String, Long> {
        var name = uri.lastPathSegment ?: "未命名文件"
        var size = 0L
        runCatching {
            context.contentResolver.query(uri, null, null, null, null)?.use { c ->
                val nameIdx = c.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                val sizeIdx = c.getColumnIndex(OpenableColumns.SIZE)
                if (c.moveToFirst()) {
                    if (nameIdx >= 0) name = c.getString(nameIdx) ?: name
                    if (sizeIdx >= 0 && !c.isNull(sizeIdx)) size = c.getLong(sizeIdx)
                }
            }
        }
        return name to size
    }

    fun readText(context: Context, uri: Uri, maxChars: Int = 200_000): String {
        val stream = context.contentResolver.openInputStream(uri) ?: return ""
        return stream.use { readText(it, maxChars) }
    }

    fun readText(input: InputStream, maxChars: Int = 200_000): String {
        val bytes = input.readBytes(limit = 2 * 1024 * 1024)
        val text = String(bytes, Charsets.UTF_8)
        return if (text.length > maxChars) text.take(maxChars) + "\n\n…（内容过长，已截断）" else text
    }

    private fun InputStream.readBytes(limit: Int): ByteArray {
        val out = ByteArrayOutputStream()
        val buf = ByteArray(8192)
        var total = 0
        while (true) {
            val n = read(buf)
            if (n <= 0) break
            val allow = minOf(n, limit - total)
            if (allow > 0) out.write(buf, 0, allow)
            total += n
            if (total >= limit) break
        }
        return out.toByteArray()
    }

    fun readBytes(context: Context, uri: Uri, limit: Int = 8 * 1024 * 1024): ByteArray {
        val stream = context.contentResolver.openInputStream(uri) ?: return ByteArray(0)
        return stream.use { it.readBytes(limit) }
    }

    fun isLikelyText(mime: String, name: String): Boolean {
        if (mime.startsWith("text/")) return true
        val lower = name.lowercase(Locale.ROOT)
        return lower.endsWith(".json") || lower.endsWith(".xml") || lower.endsWith(".kt") ||
            lower.endsWith(".java") || lower.endsWith(".py") || lower.endsWith(".md") ||
            lower.endsWith(".csv") || lower.endsWith(".log") || lower.endsWith(".html") ||
            lower.endsWith(".css") || lower.endsWith(".js") || lower.endsWith(".ts") ||
            lower.endsWith(".sh") || lower.endsWith(".yaml") || lower.endsWith(".yml") ||
            lower.endsWith(".ini") || lower.endsWith(".toml") || lower.endsWith(".gradle") ||
            lower.endsWith(".txt") || lower.endsWith(".sql")
    }

    fun isImage(mime: String, name: String): Boolean =
        mime.startsWith("image/") || name.lowercase(Locale.ROOT).let {
            it.endsWith(".png") || it.endsWith(".jpg") || it.endsWith(".jpeg") ||
                it.endsWith(".webp") || it.endsWith(".gif") || it.endsWith(".bmp")
        }

    fun imageToDataUrl(context: Context, uri: Uri): String? = runCatching {
        val bytes = readBytes(context, uri, 6 * 1024 * 1024)
        val bmp = BitmapFactory.decodeByteArray(bytes, 0, bytes.size) ?: return null
        val maxSide = 1024
        val scale = minOf(1f, maxSide.toFloat() / maxOf(bmp.width, bmp.height))
        val scaled = if (scale < 1f) {
            android.graphics.Bitmap.createScaledBitmap(
                bmp, (bmp.width * scale).toInt().coerceAtLeast(1),
                (bmp.height * scale).toInt().coerceAtLeast(1), true
            )
        } else bmp
        val out = ByteArrayOutputStream()
        scaled.compress(android.graphics.Bitmap.CompressFormat.JPEG, 82, out)
        if (scaled != bmp) scaled.recycle()
        if (bmp != scaled) bmp.recycle()
        "data:image/jpeg;base64," + Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP)
    }.getOrNull()

    fun hash(context: Context, uri: Uri, algorithm: String): String {
        val digest = MessageDigest.getInstance(algorithm)
        val stream = context.contentResolver.openInputStream(uri) ?: return ""
        stream.use { inp ->
            val buf = ByteArray(16384)
            while (true) {
                val n = inp.read(buf)
                if (n <= 0) break
                digest.update(buf, 0, n)
            }
        }
        return digest.digest().joinToString("") { "%02x".format(it) }
    }

    fun hashText(text: String, algorithm: String): String {
        val d = MessageDigest.getInstance(algorithm)
        return d.digest(text.toByteArray(Charsets.UTF_8)).joinToString("") { "%02x".format(it) }
    }

    fun listDirectory(context: Context, treeUri: Uri, subPath: String = ""): List<LocalFileItem> {
        var root = DocumentFile.fromTreeUri(context, treeUri) ?: return emptyList()
        if (subPath.isNotBlank()) {
            for (segment in subPath.split("/").filter { it.isNotBlank() }) {
                val next = root.findFile(segment) ?: return emptyList()
                if (!next.isDirectory) return emptyList()
                root = next
            }
        }
        return root.listFiles().map { doc ->
            LocalFileItem(
                name = doc.name ?: "未命名",
                uri = doc.uri,
                size = doc.length(),
                mime = doc.type ?: if (doc.isDirectory) "vnd.android.document/directory" else "application/octet-stream",
                modified = doc.lastModified(),
                path = listOf(subPath, doc.name ?: "").filter { it.isNotBlank() }.joinToString("/"),
                isDirectory = doc.isDirectory,
                childCount = if (doc.isDirectory) doc.listFiles().size else 0,
            )
        }.sortedWith(compareBy<LocalFileItem> { !it.isDirectory }.thenBy { it.name.lowercase(Locale.ROOT) })
    }

    /** 读取 MediaStore 中的图片/音视频/文档 */
    fun listMedia(context: Context, kind: String, limit: Int = 200): List<LocalFileItem> {
        val collection = when (kind) {
            "images" -> MediaStore.Images.Media.EXTERNAL_CONTENT_URI
            "video" -> MediaStore.Video.Media.EXTERNAL_CONTENT_URI
            "audio" -> MediaStore.Audio.Media.EXTERNAL_CONTENT_URI
            "downloads" -> MediaStore.Downloads.EXTERNAL_CONTENT_URI
            else -> MediaStore.Files.getContentUri("external")
        }
        val projection = arrayOf(
            MediaStore.Files.FileColumns._ID,
            MediaStore.Files.FileColumns.DISPLAY_NAME,
            MediaStore.Files.FileColumns.SIZE,
            MediaStore.Files.FileColumns.MIME_TYPE,
            MediaStore.Files.FileColumns.DATE_MODIFIED,
            MediaStore.Files.FileColumns.RELATIVE_PATH,
        )
        val selection = when (kind) {
            "all" -> "${MediaStore.Files.FileColumns.MIME_TYPE} IS NOT NULL AND ${MediaStore.Files.FileColumns.SIZE} > 0"
            "downloads" -> null
            else -> null
        }
        val result = mutableListOf<LocalFileItem>()
        runCatching {
            context.contentResolver.query(
                collection, projection, selection, null,
                "${MediaStore.Files.FileColumns.DATE_MODIFIED} DESC LIMIT $limit"
            )?.use { c ->
                while (c.moveToNext()) {
                    val id = c.getLong(0)
                    val name = c.getString(1) ?: continue
                    val size = c.getLong(2)
                    val mime = c.getString(3) ?: "application/octet-stream"
                    val modified = c.getLong(4) * 1000L
                    val rel = c.getString(5) ?: ""
                    result.add(
                        LocalFileItem(
                            name = name,
                            uri = ContentUris.withAppendedId(collection, id),
                            size = size,
                            mime = mime,
                            modified = modified,
                            path = rel,
                        )
                    )
                }
            }
        }
        return result
    }

    fun listAppFiles(context: Context): List<LocalFileItem> {
        val result = mutableListOf<LocalFileItem>()
        listOf("应用私有文件" to context.filesDir, "缓存目录" to context.cacheDir).forEach { (_, dir) ->
            dir.listFiles()?.forEach { f ->
                result.add(
                    LocalFileItem(
                        name = "${dir.name}/${f.name}",
                        uri = Uri.fromFile(f),
                        size = f.length(),
                        mime = if (f.isDirectory) "vnd.android.document/directory" else "application/octet-stream",
                        modified = f.lastModified(),
                        path = f.absolutePath,
                        isDirectory = f.isDirectory,
                    )
                )
            }
        }
        return result.sortedBy { it.name }
    }

    fun formatTime(ts: Long): String = if (ts <= 0) "-" else
        SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.CHINA).format(Date(ts))
}

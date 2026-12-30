package com.defaultbox.app.data

import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.net.InetAddress
import java.net.URL
import java.security.SecureRandom
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

object UtilityTools {

    fun base64Encode(input: String): String =
        android.util.Base64.encodeToString(input.toByteArray(Charsets.UTF_8), android.util.Base64.NO_WRAP)

    fun base64Decode(input: String): String = String(
        android.util.Base64.decode(input.trim(), android.util.Base64.DEFAULT), Charsets.UTF_8
    )

    fun urlEncode(input: String): String = java.net.URLEncoder.encode(input, "UTF-8")
    fun urlDecode(input: String): String = java.net.URLDecoder.decode(input, "UTF-8")

    fun hexEncode(input: String): String = input.toByteArray(Charsets.UTF_8).joinToString("") { "%02x".format(it) }

    fun hexDecode(input: String): String {
        val clean = input.filter { !it.isWhitespace() }
        require(clean.length % 2 == 0) { "十六进制字符数必须为偶数" }
        val bytes = ByteArray(clean.length / 2)
        for (i in bytes.indices) {
            bytes[i] = clean.substring(i * 2, i * 2 + 2).toInt(16).toByte()
        }
        return String(bytes, Charsets.UTF_8)
    }

    fun unicodeEscape(input: String): String = buildString {
        input.forEach { c ->
            if (c.code > 127) append("\\u%04x".format(c.code)) else append(c)
        }
    }

    fun unicodeUnescape(input: String): String {
        val regex = Regex("\\\\u([0-9a-fA-F]{4})")
        return regex.replace(input) { match ->
            match.groupValues[1].toInt(16).toChar().toString()
        }
    }

    fun jsonPretty(input: String, indent: Int = 2): String {
        val trimmed = input.trim()
        return when {
            trimmed.startsWith("{") -> JSONObject(trimmed).toString(indent)
            trimmed.startsWith("[") -> JSONArray(trimmed).toString(indent)
            else -> throw IllegalArgumentException("不是有效的 JSON 对象或数组")
        }
    }

    fun jsonCompact(input: String): String {
        val trimmed = input.trim()
        return when {
            trimmed.startsWith("{") -> JSONObject(trimmed).toString()
            trimmed.startsWith("[") -> JSONArray(trimmed).toString()
            else -> throw IllegalArgumentException("不是有效的 JSON 对象或数组")
        }
    }

    fun textStats(input: String): String {
        val chars = input.length
        val noSpace = input.count { !it.isWhitespace() }
        val lines = input.split("\n").size
        val words = Regex("[\\p{L}\\p{N}_]+").findAll(input).count()
        val bytes = input.toByteArray(Charsets.UTF_8).size
        return "字符数: $chars\n非空白字符: $noSpace\n词/字数: $words\n行数: $lines\nUTF-8 字节: $bytes\nMD5: ${FileTools.hashText(input, "MD5")}\nSHA-256: ${FileTools.hashText(input, "SHA-256")}"
    }

    fun regexMatch(input: String, pattern: String, flags: String): String {
        require(pattern.isNotEmpty()) { "请输入正则表达式" }
        var opts = setOf<RegexOption>()
        if ("i" in flags) opts += RegexOption.IGNORE_CASE
        if ("m" in flags) opts += RegexOption.MULTILINE
        if ("s" in flags) opts += RegexOption.DOT_MATCHES_ALL
        val regex = Regex(pattern, opts)
        val matches = regex.findAll(input).toList()
        if (matches.isEmpty()) return "未找到匹配项"
        return buildString {
            append("共匹配 ${matches.size} 处：\n")
            matches.take(50).forEachIndexed { idx, m ->
                append("#${idx + 1} [${m.range.first}-${m.range.last}] ${m.value}\n")
                if (m.groupValues.size > 1) {
                    append("   分组: ${m.groupValues.drop(1).joinToString(" | ")}\n")
                }
            }
        }
    }

    fun timestampNow(): Long = System.currentTimeMillis()

    fun formatTimestamp(ts: Long, unit: String = "auto"): String {
        val millis = when (unit) {
            "s" -> ts * 1000
            "us" -> ts / 1000
            "ns" -> ts / 1_000_000
            "ms" -> ts
            else -> if (ts < 100_000_000_000L) ts * 1000 else ts
        }
        val date = Date(millis)
        return "本地时间: " + SimpleDateFormat("yyyy-MM-dd HH:mm:ss.SSS", Locale.CHINA).format(date) +
            "\nUTC: " + SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US).apply { timeZone = java.util.TimeZone.getTimeZone("UTC") }.format(date) +
            "\nUnix 秒: ${millis / 1000}\nUnix 毫秒: $millis"
    }

    fun parseTime(input: String): Long = runCatching {
        val s = input.trim()
        when {
            s.toLongOrNull() != null -> {
                val n = s.toLong()
                if (n < 100_000_000_000L) n * 1000 else n
            }
            s.contains("-") -> SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.CHINA).parse(s.replace("T", " "))?.time
                ?: throw IllegalArgumentException("时间格式无法解析")
            else -> throw IllegalArgumentException("请输入时间戳或 yyyy-MM-dd HH:mm:ss")
        }
    }.getOrElse { throw IllegalArgumentException(it.message ?: "解析失败") }

    fun randomUuid(): String = UUID.randomUUID().toString()

    fun randomPassword(length: Int, upper: Boolean, lower: Boolean, digits: Boolean, symbols: Boolean): String {
        val pool = StringBuilder()
        if (upper) pool.append("ABCDEFGHJKLMNPQRSTUVWXYZ")
        if (lower) pool.append("abcdefghijkmnopqrstuvwxyz")
        if (digits) pool.append("23456789")
        if (symbols) pool.append("!@#$%^&*-_=+?")
        require(pool.isNotEmpty()) { "至少选择一种字符集" }
        val rnd = SecureRandom()
        return (0 until length.coerceIn(4, 128)).map { pool[rnd.nextInt(pool.length)] }.joinToString("")
    }

    fun hexToRgb(hex: String): Triple<Int, Int, Int> {
        val clean = hex.trim().removePrefix("#")
        require(clean.length == 6) { "请输入 6 位 HEX 颜色，如 #6655CC" }
        return Triple(
            clean.substring(0, 2).toInt(16),
            clean.substring(2, 4).toInt(16),
            clean.substring(4, 6).toInt(16),
        )
    }

    fun rgbToHex(r: Int, g: Int, b: Int): String =
        "#%02X%02X%02X".format(r.coerceIn(0, 255), g.coerceIn(0, 255), b.coerceIn(0, 255))

    fun rgbToHsl(r: Int, g: Int, b: Int): Triple<Float, Float, Float> {
        val rf = r / 255f; val gf = g / 255f; val bf = b / 255f
        val max = maxOf(rf, gf, bf); val min = minOf(rf, gf, bf)
        val l = (max + min) / 2f
        val d = max - min
        if (d == 0f) return Triple(0f, 0f, l)
        val s = if (l > 0.5f) d / (2f - max - min) else d / (max + min)
        val h = when (max) {
            rf -> ((gf - bf) / d + (if (gf < bf) 6 else 0)) / 6f
            gf -> ((bf - rf) / d + 2) / 6f
            else -> ((rf - gf) / d + 4) / 6f
        }
        return Triple(h * 360f, s, l)
    }

    fun deviceInfo(): String = buildString {
        append("Android ${android.os.Build.VERSION.RELEASE} (API ${android.os.Build.VERSION.SDK_INT})\n")
        append("厂商: ${android.os.Build.MANUFACTURER}\n")
        append("型号: ${android.os.Build.MODEL}\n")
        append("硬件: ${android.os.Build.HARDWARE}\n")
        append("架构: ${android.os.Build.SUPPORTED_ABIS.joinToString(", ")}\n")
        append("语言: ${Locale.getDefault()}\n")
    }

    suspend fun resolveHost(host: String): String = withContext(Dispatchers.IO) {
        val clean = host.trim().replace(Regex("^https?://"), "").substringBefore("/")
        require(clean.isNotBlank()) { "请输入域名或 IP" }
        val addrs = InetAddress.getAllByName(clean)
        addrs.joinToString("\n") { "${it.hostName} -> ${it.hostAddress}" }
    }

    data class HttpProbeResult(
        val url: String, val status: Int, val latencyMs: Long,
        val contentType: String, val bodyPreview: String, val headers: String,
    )

    suspend fun httpProbe(url: String, method: String = "GET", body: String = ""): HttpProbeResult =
        withContext(Dispatchers.IO) {
            require(url.startsWith("http://") || url.startsWith("https://")) { "URL 需以 http:// 或 https:// 开头" }
            val client = OkHttpClient.Builder()
                .connectTimeout(10, TimeUnit.SECONDS)
                .readTimeout(10, TimeUnit.SECONDS)
                .followRedirects(true)
                .build()
            val reqBuilder = Request.Builder().url(url)
                .header("User-Agent", "DefaultBox/1.0 (Android)")
            val req = if (method == "POST") {
                reqBuilder.post(body.toRequestBody("application/json; charset=utf-8".toMediaType())).build()
            } else reqBuilder.get().build()
            val start = System.currentTimeMillis()
            client.newCall(req).execute().use { resp ->
                val text = resp.body?.string()?.take(4000) ?: ""
                HttpProbeResult(
                    url = resp.request.url.toString(),
                    status = resp.code,
                    latencyMs = System.currentTimeMillis() - start,
                    contentType = resp.header("Content-Type") ?: "-",
                    bodyPreview = text,
                    headers = resp.headers.toString(),
                )
            }
        }

    fun parseUrl(url: String): String = runCatching {
        val u = URL(url.trim())
        buildString {
            append("协议: ${u.protocol}\n主机: ${u.host}\n端口: ${if (u.port == -1) u.defaultPort else u.port}\n")
            append("路径: ${u.path.ifBlank { "/" }}\n查询: ${u.query ?: "-"}\n片段: ${u.ref ?: "-"}\n")
            append("完整 URI: ${u.toURI()}")
        }
    }.getOrElse { throw IllegalArgumentException("URL 无效: ${it.message}") }
}

package com.defaultbox.app.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.TimeUnit

object AiClient {
    private fun client(timeoutSeconds: Int): OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(timeoutSeconds.toLong(), TimeUnit.SECONDS)
        .readTimeout(timeoutSeconds.toLong(), TimeUnit.SECONDS)
        .writeTimeout(timeoutSeconds.toLong(), TimeUnit.SECONDS)
        .build()

    private fun endpoint(baseUrl: String): String {
        val trimmed = baseUrl.trim().trimEnd('/')
        return when {
            trimmed.endsWith("/chat/completions") -> trimmed
            trimmed.endsWith("/v1") || trimmed.endsWith("/v2") || trimmed.endsWith("/v4") ||
                trimmed.endsWith("/openai") || trimmed.contains("/api/paas") ||
                trimmed.contains("/compatible-mode") -> "$trimmed/chat/completions"
            else -> "$trimmed/v1/chat/completions"
        }
    }

    private fun buildMessages(
        systemPrompt: String,
        history: List<ChatMessage>,
        attachment: AttachedFile?,
    ): JSONArray {
        val arr = JSONArray()
        if (systemPrompt.isNotBlank()) {
            arr.put(JSONObject().put("role", "system").put("content", systemPrompt))
        }
        history.filter { !it.error && it.content.isNotBlank() }.forEach { msg ->
            arr.put(JSONObject().put("role", msg.role).put("content", msg.content))
        }
        if (attachment != null) {
            val text = attachment.textContent
            val image = attachment.imageDataUrl
            val content = when {
                image != null -> JSONArray()
                    .put(JSONObject().put("type", "text").put("text", "请结合我附带的图片文件「${attachment.name}」回答："))
                    .put(JSONObject().put("type", "image_url").put("image_url", JSONObject().put("url", image)))
                text != null -> "以下是本地文件「${attachment.name}」的内容，请结合它回答：\n\n```\n${text.take(60000)}\n```"
                else -> "我附带了文件「${attachment.name}」（${attachment.mime}，${formatBytes(attachment.size)}），请说明可以如何处理该文件。"
            }
            // 若刚追加的 user 消息已包含附件说明，则不再重复
            val last = arr.optJSONObject(arr.length() - 1)
            if (last == null || last.optString("role") != "user" ||
                !last.optString("content").contains(attachment.name)
            ) {
                arr.put(JSONObject().put("role", "user").put("content", content))
            }
        }
        return arr
    }

    private fun requestJson(
        provider: AiProvider,
        apiKey: String,
        model: String,
        systemPrompt: String,
        history: List<ChatMessage>,
        attachment: AttachedFile?,
        prefs: Prefs,
        stream: Boolean,
    ): JSONObject {
        val root = JSONObject()
        root.put("model", model)
        root.put("messages", buildMessages(systemPrompt, history, attachment))
        root.put("stream", stream)
        if (stream) {
            root.put("stream_options", JSONObject().put("include_usage", true))
        }
        if (model != "o1" && model != "o3-mini") {
            root.put("temperature", prefs.temperature)
        }
        root.put("max_tokens", prefs.maxTokens)
        return root
    }

    private fun makeRequest(
        provider: AiProvider,
        apiKey: String,
        body: String,
        prefs: Prefs,
    ): Request {
        val builder = Request.Builder()
            .url(endpoint(provider.baseUrl))
            .header("Content-Type", "application/json")
            .header("Accept", "text/event-stream, application/json")
            .header("User-Agent", "DefaultBox/1.0 (Android)")
        provider.headers.forEach { (k, v) ->
            if (k.lowercase() != "authorization" && k.lowercase() != "content-type") {
                builder.header(k, v)
            }
        }
        if (apiKey.isNotBlank()) {
            if (provider.id == "qianfan" && !apiKey.startsWith("Bearer ")) {
                builder.header("Authorization", "Bearer $apiKey")
            } else {
                builder.header("Authorization", "Bearer $apiKey")
            }
        }
        builder.post(body.toRequestBody("application/json; charset=utf-8".toMediaType()))
        return builder.build()
    }

    /** 流式返回增量文本，异常与 HTTP 错误以文本形式抛出给调用方 */
    fun streamChat(
        provider: AiProvider,
        apiKey: String,
        model: String,
        systemPrompt: String,
        history: List<ChatMessage>,
        attachment: AttachedFile?,
        prefs: Prefs,
    ): Flow<String> = flow {
        val body = requestJson(provider, apiKey, model, systemPrompt, history, attachment, prefs, true)
        val req = makeRequest(provider, apiKey, body.toString(), prefs)
        client(prefs.timeoutSeconds).newCall(req).execute().use { resp ->
            val respBody = resp.body ?: throw IllegalStateException("响应体为空")
            if (!resp.isSuccessful) {
                val err = respBody.string().take(600)
                throw IllegalStateException("HTTP ${resp.code}: $err")
            }
            val source = respBody.source()
            while (true) {
                val line = source.readUtf8Line() ?: break
                if (line.isBlank()) continue
                if (!line.startsWith("data:")) continue
                val data = line.removePrefix("data:").trim()
                if (data == "[DONE]") break
                runCatching {
                    val obj = JSONObject(data)
                    val apiErr = obj.optJSONObject("error")
                    if (apiErr != null) throw IllegalStateException(apiErr.optString("message", data))
                    val choices = obj.optJSONArray("choices")
                    if (choices != null && choices.length() > 0) {
                        val delta = choices.getJSONObject(0).optJSONObject("delta")
                            ?: choices.getJSONObject(0).optJSONObject("message")
                        val chunk = delta?.optString("content", "") ?: ""
                        val reasoning = delta?.optString("reasoning_content", "") ?: ""
                        val text = chunk.ifBlank { reasoning }
                        if (text.isNotEmpty()) emit(text)
                    }
                }.onFailure { e ->
                    if (e is IllegalStateException && e.message?.startsWith("HTTP ") == false) throw e
                }
            }
        }
    }.flowOn(Dispatchers.IO)

    /** 非流式请求 */
    suspend fun completeChat(
        provider: AiProvider,
        apiKey: String,
        model: String,
        systemPrompt: String,
        history: List<ChatMessage>,
        attachment: AttachedFile?,
        prefs: Prefs,
    ): String {
        val body = requestJson(provider, apiKey, model, systemPrompt, history, attachment, prefs, false)
        val req = makeRequest(provider, apiKey, body.toString(), prefs)
        return kotlinx.coroutines.withContext(Dispatchers.IO) {
            client(prefs.timeoutSeconds).newCall(req).execute().use { resp ->
                val raw = resp.body?.string() ?: throw IllegalStateException("响应体为空")
                if (!resp.isSuccessful) throw IllegalStateException("HTTP ${resp.code}: ${raw.take(600)}")
                val obj = JSONObject(raw)
                obj.optJSONObject("error")?.let { throw IllegalStateException(it.optString("message", raw)) }
                val choices = obj.optJSONArray("choices")
                if (choices != null && choices.length() > 0) {
                    val msg = choices.getJSONObject(0).optJSONObject("message")
                    val content = msg?.optString("content", "") ?: ""
                    if (content.isNotBlank()) return@withContext content
                    val reasoning = msg?.optString("reasoning_content", "") ?: ""
                    if (reasoning.isNotBlank()) return@withContext reasoning
                }
                raw.take(2000)
            }
        }
    }

    /** 连通性测试：发送极短请求 */
    suspend fun testConnection(
        provider: AiProvider,
        apiKey: String,
        model: String,
        prefs: Prefs,
    ): String = completeChat(
        provider = provider,
        apiKey = apiKey,
        model = model,
        systemPrompt = "Reply with OK only.",
        history = listOf(ChatMessage("user", "ping")),
        attachment = null,
        prefs = prefs,
    )

    fun formatBytes(bytes: Long): String = when {
        bytes < 1024 -> "$bytes B"
        bytes < 1024 * 1024 -> "%.1f KB".format(bytes / 1024.0)
        bytes < 1024 * 1024 * 1024 -> "%.1f MB".format(bytes / (1024.0 * 1024.0))
        else -> "%.2f GB".format(bytes / (1024.0 * 1024.0 * 1024.0))
    }
}

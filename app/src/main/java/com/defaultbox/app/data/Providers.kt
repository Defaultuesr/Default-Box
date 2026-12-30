package com.defaultbox.app.data

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

/** 内置免费额度 / 免费模型的大厂与开放平台，均采用 OpenAI 兼容协议 */
data class AiProvider(
    val id: String,
    val name: String,
    val vendor: String,
    val baseUrl: String,
    val defaultModel: String,
    val models: List<String>,
    val apiKeyUrl: String,
    val requiresKey: Boolean = true,
    val note: String = "",
    val custom: Boolean = false,
    val headers: Map<String, String> = emptyMap(),
)

object BuiltInProviders {
    val ALL = listOf(
        AiProvider(
            id = "deepseek",
            name = "DeepSeek",
            vendor = "深度求索",
            baseUrl = "https://api.deepseek.com/v1",
            defaultModel = "deepseek-chat",
            models = listOf("deepseek-chat", "deepseek-reasoner"),
            apiKeyUrl = "https://platform.deepseek.com/api_keys",
            note = "高性价比，兼容 OpenAI 接口，需注册获取 API Key",
        ),
        AiProvider(
            id = "qwen",
            name = "通义千问",
            vendor = "阿里云 DashScope",
            baseUrl = "https://dashscope.aliyuncs.com/compatible-mode/v1",
            defaultModel = "qwen-plus",
            models = listOf("qwen-plus", "qwen-turbo", "qwen-max", "qwen3-235b-a22b"),
            apiKeyUrl = "https://bailian.console.aliyun.com/",
            note = "阿里云百炼提供新用户免费额度",
        ),
        AiProvider(
            id = "glm",
            name = "智谱 GLM",
            vendor = "智谱 AI",
            baseUrl = "https://open.bigmodel.cn/api/paas/v4",
            defaultModel = "glm-4-flash",
            models = listOf("glm-4-flash", "glm-4-flash-250414", "glm-4-plus", "glm-4.5-flash"),
            apiKeyUrl = "https://open.bigmodel.cn/usercenter/apikeys",
            note = "glm-4-flash 系列永久免费",
        ),
        AiProvider(
            id = "hunyuan",
            name = "腾讯混元",
            vendor = "腾讯云",
            baseUrl = "https://api.hunyuan.cloud.tencent.com/v1",
            defaultModel = "hunyuan-lite",
            models = listOf("hunyuan-lite", "hunyuan-turbo", "hunyuan-standard"),
            apiKeyUrl = "https://console.cloud.tencent.com/hunyuan/api-key",
            note = "hunyuan-lite 免费使用",
        ),
        AiProvider(
            id = "qianfan",
            name = "百度千帆",
            vendor = "百度智能云",
            baseUrl = "https://qianfan.baidubce.com/v2",
            defaultModel = "ernie-speed-128k",
            models = listOf("ernie-speed-128k", "ernie-lite-8k", "ernie-x1-turbo-32k"),
            apiKeyUrl = "https://console.bce.baidu.com/qianfan/ais/console/applicationConsole/application",
            note = "轻量模型提供免费额度",
        ),
        AiProvider(
            id = "spark",
            name = "讯飞星火",
            vendor = "科大讯飞",
            baseUrl = "https://spark-api-open.xf-yun.com/v1",
            defaultModel = "lite",
            models = listOf("lite", "generalv3", "4.0Ultra"),
            apiKeyUrl = "https://console.xfyun.cn/services/bm35",
            note = "Spark OpenAI 兼容端点，lite 有免费额度",
        ),
        AiProvider(
            id = "moonshot",
            name = "Kimi",
            vendor = "月之暗面",
            baseUrl = "https://api.moonshot.cn/v1",
            defaultModel = "moonshot-v1-8k",
            models = listOf("moonshot-v1-8k", "moonshot-v1-32k", "kimi-k2-0711-preview"),
            apiKeyUrl = "https://platform.moonshot.cn/console/api-keys",
            note = "注册赠送代金券，长文本能力突出",
        ),
        AiProvider(
            id = "minimax",
            name = "MiniMax",
            vendor = "稀宇科技",
            baseUrl = "https://api.minimax.chat/v1",
            defaultModel = "MiniMax-Text-01",
            models = listOf("MiniMax-Text-01", "abab6.5s-chat"),
            apiKeyUrl = "https://platform.minimaxi.com/user-center/basic-information/interface-key",
            note = "兼容 OpenAI 协议",
        ),
        AiProvider(
            id = "doubao",
            name = "豆包方舟",
            vendor = "字节跳动",
            baseUrl = "https://ark.cn-beijing.volces.com/api/v3",
            defaultModel = "doubao-lite-32k-char",
            models = listOf("doubao-lite-32k-char", "doubao-seed-1-6-250615"),
            apiKeyUrl = "https://console.volcengine.com/ark",
            note = "需填写推理接入点 ID 或模型名，新用户有免费额度",
        ),
        AiProvider(
            id = "gemini",
            name = "Gemini",
            vendor = "Google",
            baseUrl = "https://generativelanguage.googleapis.com/v1beta/openai/",
            defaultModel = "gemini-2.0-flash",
            models = listOf("gemini-2.0-flash", "gemini-2.5-flash", "gemini-2.5-pro"),
            apiKeyUrl = "https://aistudio.google.com/app/apikey",
            note = "Google AI Studio 免费层，支持多模态",
        ),
        AiProvider(
            id = "groq",
            name = "Groq",
            vendor = "Groq Inc.",
            baseUrl = "https://api.groq.com/openai/v1",
            defaultModel = "llama-3.3-70b-versatile",
            models = listOf("llama-3.3-70b-versatile", "llama-3.1-8b-instant", "gemma2-9b-it"),
            apiKeyUrl = "https://console.groq.com/keys",
            note = "极速推理，开发者免费额度",
        ),
        AiProvider(
            id = "openrouter",
            name = "OpenRouter Free",
            vendor = "OpenRouter",
            baseUrl = "https://openrouter.ai/api/v1",
            defaultModel = "deepseek/deepseek-chat-v3-0324:free",
            models = listOf(
                "deepseek/deepseek-chat-v3-0324:free",
                "google/gemma-3-27b-it:free",
                "qwen/qwen3-235b-a22b:free",
                "meta-llama/llama-3.3-70b-instruct:free",
            ),
            apiKeyUrl = "https://openrouter.ai/keys",
            note = "选择带 :free 后缀的模型可免费调用",
            headers = mapOf(
                "HTTP-Referer" to "https://github.com/Defaultuesr/Default-Box",
                "X-Title" to "Default Box",
            ),
        ),
        AiProvider(
            id = "pollinations",
            name = "Pollinations",
            vendor = "Pollinations AI",
            baseUrl = "https://text.pollinations.ai/openai",
            defaultModel = "openai",
            models = listOf("openai", "mistral", "llama"),
            apiKeyUrl = "https://pollinations.ai/",
            requiresKey = false,
            note = "完全免费、无需 API Key 的开放推理服务",
        ),
        AiProvider(
            id = "ollama",
            name = "Ollama 本地",
            vendor = "本地模型",
            baseUrl = "http://10.0.2.2:11434/v1",
            defaultModel = "qwen2.5:3b",
            models = listOf("qwen2.5:3b", "llama3.2:3b", "deepseek-r1:7b"),
            apiKeyUrl = "https://ollama.com/",
            requiresKey = false,
            note = "本机运行 Ollama 时可用；真机请改为电脑局域网 IP",
        ),
    )
}

data class ChatMessage(
    val role: String, // system / user / assistant
    val content: String,
    val timestamp: Long = System.currentTimeMillis(),
    val error: Boolean = false,
)

data class AttachedFile(
    val name: String,
    val mime: String,
    val textContent: String? = null,
    val imageDataUrl: String? = null,
    val size: Long = 0,
)

/** 本地偏好设置与自定义 AI 持久化 */
class Prefs(context: Context) {
    private val sp = context.getSharedPreferences("default_box_prefs", Context.MODE_PRIVATE)

    var selectedProviderId: String
        get() = sp.getString("selected_provider", "pollinations") ?: "pollinations"
        set(value) = sp.edit().putString("selected_provider", value).apply()

    var colorMode: String
        get() = sp.getString("color_mode", "System") ?: "System"
        set(value) = sp.edit().putString("color_mode", value).apply()

    var temperature: Float
        get() = sp.getFloat("temperature", 0.7f)
        set(value) = sp.edit().putFloat("temperature", value).apply()

    var maxTokens: Int
        get() = sp.getInt("max_tokens", 2048)
        set(value) = sp.edit().putInt("max_tokens", value).apply()

    var timeoutSeconds: Int
        get() = sp.getInt("timeout_seconds", 60)
        set(value) = sp.edit().putInt("timeout_seconds", value).apply()

    var streamResponse: Boolean
        get() = sp.getBoolean("stream", true)
        set(value) = sp.edit().putBoolean("stream", value).apply()

    var systemPrompt: String
        get() = sp.getString("system_prompt", "你是 Default Box 中的智能助手，请用简洁清晰的中文回答。") ?: ""
        set(value) = sp.edit().putString("system_prompt", value).apply()

    var glassMode: Boolean
        get() = sp.getBoolean("glass_mode", false)
        set(value) = sp.edit().putBoolean("glass_mode", value).apply()

    var treeUri: String?
        get() = sp.getString("tree_uri", null)
        set(value) = sp.edit().putString("tree_uri", value).apply()

    fun getApiKey(providerId: String): String = sp.getString("key_$providerId", "") ?: ""
    fun setApiKey(providerId: String, key: String) {
        sp.edit().putString("key_$providerId", key.trim()).apply()
    }

    fun getModel(providerId: String, fallback: String): String =
        sp.getString("model_$providerId", fallback) ?: fallback

    fun setModel(providerId: String, model: String) {
        sp.edit().putString("model_$providerId", model.trim()).apply()
    }

    var customProvidersJson: String
        get() = sp.getString("custom_providers", "[]") ?: "[]"
        set(value) = sp.edit().putString("custom_providers", value).apply()

    fun customProviders(): List<AiProvider> {
        val result = mutableListOf<AiProvider>()
        runCatching {
            val arr = JSONArray(customProvidersJson)
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                val headers = mutableMapOf<String, String>()
                o.optJSONObject("headers")?.let { h ->
                    h.keys().forEach { k -> headers[k] = h.getString(k) }
                }
                val modelList = mutableListOf<String>()
                o.optJSONArray("models")?.let { ma ->
                    for (j in 0 until ma.length()) modelList.add(ma.getString(j))
                }
                val model = o.optString("model", "").ifBlank { modelList.firstOrNull() ?: "" }
                if (model.isNotBlank() && model !in modelList) modelList.add(0, model)
                result.add(
                    AiProvider(
                        id = o.optString("id"),
                        name = o.optString("name", "自定义 AI"),
                        vendor = o.optString("vendor", "自定义"),
                        baseUrl = o.optString("baseUrl", ""),
                        defaultModel = model,
                        models = modelList.ifEmpty { listOf(model) },
                        apiKeyUrl = o.optString("apiKeyUrl", ""),
                        requiresKey = o.optBoolean("requiresKey", false),
                        note = o.optString("note", "自定义 OpenAI 兼容接口"),
                        custom = true,
                        headers = headers,
                    )
                )
            }
        }
        return result
    }

    fun saveCustomProviders(providers: List<AiProvider>) {
        val arr = JSONArray()
        providers.filter { it.custom }.forEach { p ->
            val o = JSONObject()
            o.put("id", p.id)
            o.put("name", p.name)
            o.put("vendor", p.vendor)
            o.put("baseUrl", p.baseUrl)
            o.put("model", p.defaultModel)
            o.put("apiKeyUrl", p.apiKeyUrl)
            o.put("requiresKey", p.requiresKey)
            o.put("note", p.note)
            val ma = JSONArray()
            p.models.forEach { ma.put(it) }
            o.put("models", ma)
            val h = JSONObject()
            p.headers.forEach { (k, v) -> h.put(k, v) }
            o.put("headers", h)
            arr.put(o)
        }
        customProvidersJson = arr.toString()
    }

    fun allProviders(): List<AiProvider> = BuiltInProviders.ALL + customProviders()

    fun providerById(id: String): AiProvider? = allProviders().firstOrNull { it.id == id }

    var chatHistoryJson: String
        get() = sp.getString("chat_history", "[]") ?: "[]"
        set(value) = sp.edit().putString("chat_history", value).apply()

    fun loadChat(): List<ChatMessage> {
        val result = mutableListOf<ChatMessage>()
        runCatching {
            val arr = JSONArray(chatHistoryJson)
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                result.add(
                    ChatMessage(
                        role = o.optString("role", "user"),
                        content = o.optString("content", ""),
                        timestamp = o.optLong("timestamp", 0L),
                        error = o.optBoolean("error", false),
                    )
                )
            }
        }
        return result
    }

    fun saveChat(messages: List<ChatMessage>) {
        val arr = JSONArray()
        messages.takeLast(80).forEach { m ->
            val o = JSONObject()
            o.put("role", m.role)
            o.put("content", m.content)
            o.put("timestamp", m.timestamp)
            o.put("error", m.error)
            arr.put(o)
        }
        chatHistoryJson = arr.toString()
    }
}

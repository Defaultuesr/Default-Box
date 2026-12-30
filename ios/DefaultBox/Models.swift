import Foundation

struct AiProvider: Identifiable, Codable, Equatable {
    var id: String
    var name: String
    var vendor: String
    var baseUrl: String
    var defaultModel: String
    var models: [String]
    var apiKeyUrl: String
    var requiresKey: Bool = true
    var note: String = ""
    var custom: Bool = false
    var headers: [String: String] = [:]
}

enum BuiltInProviders {
    static let all: [AiProvider] = [
        AiProvider(id: "deepseek", name: "DeepSeek", vendor: "深度求索", baseUrl: "https://api.deepseek.com/v1",
                   defaultModel: "deepseek-chat", models: ["deepseek-chat", "deepseek-reasoner"],
                   apiKeyUrl: "https://platform.deepseek.com/api_keys", note: "高性价比，兼容 OpenAI 接口"),
        AiProvider(id: "qwen", name: "通义千问", vendor: "阿里云 DashScope", baseUrl: "https://dashscope.aliyuncs.com/compatible-mode/v1",
                   defaultModel: "qwen-plus", models: ["qwen-plus", "qwen-turbo", "qwen-max", "qwen3-235b-a22b"],
                   apiKeyUrl: "https://bailian.console.aliyun.com/", note: "阿里云百炼提供新用户免费额度"),
        AiProvider(id: "glm", name: "智谱 GLM", vendor: "智谱 AI", baseUrl: "https://open.bigmodel.cn/api/paas/v4",
                   defaultModel: "glm-4-flash", models: ["glm-4-flash", "glm-4-flash-250414", "glm-4-plus", "glm-4.5-flash"],
                   apiKeyUrl: "https://open.bigmodel.cn/usercenter/apikeys", note: "glm-4-flash 系列永久免费"),
        AiProvider(id: "hunyuan", name: "腾讯混元", vendor: "腾讯云", baseUrl: "https://api.hunyuan.cloud.tencent.com/v1",
                   defaultModel: "hunyuan-lite", models: ["hunyuan-lite", "hunyuan-turbo", "hunyuan-standard"],
                   apiKeyUrl: "https://console.cloud.tencent.com/hunyuan/api-key", note: "hunyuan-lite 免费使用"),
        AiProvider(id: "qianfan", name: "百度千帆", vendor: "百度智能云", baseUrl: "https://qianfan.baidubce.com/v2",
                   defaultModel: "ernie-speed-128k", models: ["ernie-speed-128k", "ernie-lite-8k", "ernie-x1-turbo-32k"],
                   apiKeyUrl: "https://console.bce.baidu.com/qianfan/", note: "轻量模型提供免费额度"),
        AiProvider(id: "spark", name: "讯飞星火", vendor: "科大讯飞", baseUrl: "https://spark-api-open.xf-yun.com/v1",
                   defaultModel: "lite", models: ["lite", "generalv3", "4.0Ultra"],
                   apiKeyUrl: "https://console.xfyun.cn/services/bm35", note: "Spark OpenAI 兼容端点"),
        AiProvider(id: "moonshot", name: "Kimi", vendor: "月之暗面", baseUrl: "https://api.moonshot.cn/v1",
                   defaultModel: "moonshot-v1-8k", models: ["moonshot-v1-8k", "moonshot-v1-32k", "kimi-k2-0711-preview"],
                   apiKeyUrl: "https://platform.moonshot.cn/console/api-keys", note: "长文本能力突出"),
        AiProvider(id: "minimax", name: "MiniMax", vendor: "稀宇科技", baseUrl: "https://api.minimax.chat/v1",
                   defaultModel: "MiniMax-Text-01", models: ["MiniMax-Text-01", "abab6.5s-chat"],
                   apiKeyUrl: "https://platform.minimaxi.com/", note: "兼容 OpenAI 协议"),
        AiProvider(id: "doubao", name: "豆包方舟", vendor: "字节跳动", baseUrl: "https://ark.cn-beijing.volces.com/api/v3",
                   defaultModel: "doubao-lite-32k-char", models: ["doubao-lite-32k-char", "doubao-seed-1-6-250615"],
                   apiKeyUrl: "https://console.volcengine.com/ark", note: "需填写推理接入点 ID 或模型名"),
        AiProvider(id: "gemini", name: "Gemini", vendor: "Google", baseUrl: "https://generativelanguage.googleapis.com/v1beta/openai/",
                   defaultModel: "gemini-2.0-flash", models: ["gemini-2.0-flash", "gemini-2.5-flash", "gemini-2.5-pro"],
                   apiKeyUrl: "https://aistudio.google.com/app/apikey", note: "Google AI Studio 免费层"),
        AiProvider(id: "groq", name: "Groq", vendor: "Groq Inc.", baseUrl: "https://api.groq.com/openai/v1",
                   defaultModel: "llama-3.3-70b-versatile", models: ["llama-3.3-70b-versatile", "llama-3.1-8b-instant", "gemma2-9b-it"],
                   apiKeyUrl: "https://console.groq.com/keys", note: "极速推理，开发者免费额度"),
        AiProvider(id: "openrouter", name: "OpenRouter Free", vendor: "OpenRouter", baseUrl: "https://openrouter.ai/api/v1",
                   defaultModel: "deepseek/deepseek-chat-v3-0324:free",
                   models: ["deepseek/deepseek-chat-v3-0324:free", "google/gemma-3-27b-it:free", "qwen/qwen3-235b-a22b:free", "meta-llama/llama-3.3-70b-instruct:free"],
                   apiKeyUrl: "https://openrouter.ai/keys", note: "选择带 :free 后缀的模型可免费调用",
                   headers: ["HTTP-Referer": "https://github.com/Defaultuesr/Default-Box", "X-Title": "Default Box"]),
        AiProvider(id: "pollinations", name: "Pollinations", vendor: "Pollinations AI", baseUrl: "https://text.pollinations.ai/openai",
                   defaultModel: "openai", models: ["openai", "mistral", "llama"],
                   apiKeyUrl: "https://pollinations.ai/", requiresKey: false, note: "完全免费、无需 API Key"),
        AiProvider(id: "ollama", name: "Ollama 本地", vendor: "本地模型", baseUrl: "http://localhost:11434/v1",
                   defaultModel: "qwen2.5:3b", models: ["qwen2.5:3b", "llama3.2:3b", "deepseek-r1:7b"],
                   apiKeyUrl: "https://ollama.com/", requiresKey: false, note: "本机 Ollama 或局域网模型服务"),
    ]
}

struct ChatMessage: Identifiable, Codable, Equatable {
    var id = UUID()
    var role: String
    var content: String
    var timestamp: Date = Date()
    var error: Bool = false
}

struct AttachedFile: Identifiable, Equatable {
    var id = UUID()
    var name: String
    var mime: String
    var textContent: String?
    var imageDataUrl: String?
    var size: Int64
}

struct LocalFileEntry: Identifiable, Equatable {
    var id: String { url.absoluteString }
    var name: String
    var url: URL
    var size: Int64
    var mime: String
    var modified: Date?
    var isText: Bool
    var isImage: Bool
}

import Foundation
import SwiftUI

final class Store: ObservableObject {
    @Published var selectedProviderId: String = "pollinations"
    @Published var customProviders: [AiProvider] = []
    @Published var apiKeys: [String: String] = [:]
    @Published var models: [String: String] = [:]
    @Published var messages: [ChatMessage] = []
    @Published var systemPrompt: String = "你是 Default Box 中的智能助手，请用简洁清晰的中文回答。"
    @Published var temperature: Double = 0.7
    @Published var maxTokens: Int = 2048
    @Published var timeoutSeconds: Int = 60
    @Published var streamResponse: Bool = true
    @Published var colorMode: String = "System"
    @Published var toast: String?
    @Published var pendingAttachment: AttachedFile?

    private let defaults = UserDefaults.standard
    private let encoder = JSONEncoder()
    private let decoder = JSONDecoder()

    init() {
        load()
    }

    var allProviders: [AiProvider] { BuiltInProviders.all + customProviders }

    func provider(_ id: String) -> AiProvider? {
        allProviders.first { $0.id == id } ?? allProviders.first
    }

    var selectedProvider: AiProvider {
        provider(selectedProviderId) ?? BuiltInProviders.all[0]
    }

    func model(for p: AiProvider) -> String {
        models[p.id] ?? p.defaultModel
    }

    func setModel(_ model: String, for p: AiProvider) {
        models[p.id] = model
        save()
    }

    func apiKey(for p: AiProvider) -> String {
        apiKeys[p.id] ?? ""
    }

    func setApiKey(_ key: String, for p: AiProvider) {
        apiKeys[p.id] = key.trimmingCharacters(in: .whitespacesAndNewlines)
        save()
    }

    func showToast(_ message: String) {
        DispatchQueue.main.async { self.toast = message }
    }

    func saveCustomProviders() {
        save()
    }

    func clearAll() {
        defaults.removePersistentDomain(forName: Bundle.main.bundleIdentifier ?? "com.defaultbox.app")
        selectedProviderId = "pollinations"
        customProviders = []
        apiKeys = [:]
        models = [:]
        messages = []
        systemPrompt = "你是 Default Box 中的智能助手，请用简洁清晰的中文回答。"
        temperature = 0.7
        maxTokens = 2048
        timeoutSeconds = 60
        streamResponse = true
        colorMode = "System"
        showToast("已清空全部本地数据")
    }

    private func load() {
        if let raw = defaults.string(forKey: "selected_provider") { selectedProviderId = raw }
        if let data = defaults.data(forKey: "custom_providers"),
           let list = try? decoder.decode([AiProvider].self, from: data) { customProviders = list }
        if let data = defaults.data(forKey: "api_keys"),
           let map = try? decoder.decode([String: String].self, from: data) { apiKeys = map }
        if let data = defaults.data(forKey: "models"),
           let map = try? decoder.decode([String: String].self, from: data) { models = map }
        if let data = defaults.data(forKey: "messages"),
           let list = try? decoder.decode([ChatMessage].self, from: data) { messages = list }
        if let raw = defaults.string(forKey: "system_prompt") { systemPrompt = raw }
        if defaults.object(forKey: "temperature") != nil { temperature = defaults.double(forKey: "temperature") }
        if defaults.object(forKey: "max_tokens") != nil { maxTokens = defaults.integer(forKey: "max_tokens") }
        if defaults.object(forKey: "timeout_seconds") != nil { timeoutSeconds = defaults.integer(forKey: "timeout_seconds") }
        if defaults.object(forKey: "stream") != nil { streamResponse = defaults.bool(forKey: "stream") }
        if let raw = defaults.string(forKey: "color_mode") { colorMode = raw }
    }

    func save() {
        defaults.set(selectedProviderId, forKey: "selected_provider")
        if let data = try? encoder.encode(customProviders) { defaults.set(data, forKey: "custom_providers") }
        if let data = try? encoder.encode(apiKeys) { defaults.set(data, forKey: "api_keys") }
        if let data = try? encoder.encode(models) { defaults.set(data, forKey: "models") }
        if let data = try? encoder.encode(Array(messages.suffix(80))) { defaults.set(data, forKey: "messages") }
        defaults.set(systemPrompt, forKey: "system_prompt")
        defaults.set(temperature, forKey: "temperature")
        defaults.set(maxTokens, forKey: "max_tokens")
        defaults.set(timeoutSeconds, forKey: "timeout_seconds")
        defaults.set(streamResponse, forKey: "stream")
        defaults.set(colorMode, forKey: "color_mode")
    }
}

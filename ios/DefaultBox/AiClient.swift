import Foundation

enum AiClient {
    static func buildRequestBody(
        provider: AiProvider,
        model: String,
        systemPrompt: String,
        history: [ChatMessage],
        attachment: AttachedFile?,
        temperature: Double,
        maxTokens: Int,
        stream: Bool
    ) -> [String: Any] {
        var messages: [[String: Any]] = []
        if !systemPrompt.trimmingCharacters(in: .whitespacesAndNewlines).isEmpty {
            messages.append(["role": "system", "content": systemPrompt])
        }
        for msg in history where !msg.error {
            if let att = attachment, msg.id == history.last?.id, msg.role == "user" {
                messages.append(userMessage(text: msg.content, attachment: att))
            } else {
                messages.append(["role": msg.role, "content": msg.content])
            }
        }
        return [
            "model": model,
            "messages": messages,
            "temperature": temperature,
            "max_tokens": maxTokens,
            "stream": stream,
        ]
    }

    private static func userMessage(text: String, attachment: AttachedFile) -> [String: Any] {
        if let image = attachment.imageDataUrl {
            return [
                "role": "user",
                "content": [
                    ["type": "text", "text": text.isEmpty ? "请分析这张图片" : text],
                    ["type": "image_url", "image_url": ["url": image]],
                ],
            ]
        }
        var body = text
        if let t = attachment.textContent, !t.isEmpty {
            body += "\n\n--- 附件：\(attachment.name) ---\n\(t)\n--- 附件结束 ---"
        }
        return ["role": "user", "content": body]
    }

    private static func makeRequest(
        provider: AiProvider,
        apiKey: String,
        body: [String: Any]
    ) throws -> URLRequest {
        let base = provider.baseUrl.trimmingCharacters(in: CharacterSet(charactersIn: "/"))
        guard let url = URL(string: base + "/chat/completions") else {
            throw NSError(domain: "DefaultBox", code: 1, userInfo: [NSLocalizedDescriptionKey: "Base URL 无效"])
        }
        var req = URLRequest(url: url)
        req.httpMethod = "POST"
        req.setValue("application/json", forHTTPHeaderField: "Content-Type")
        if !apiKey.isEmpty {
            req.setValue("Bearer \(apiKey)", forHTTPHeaderField: "Authorization")
        }
        for (k, v) in provider.headers { req.setValue(v, forHTTPHeaderField: k) }
        req.httpBody = try JSONSerialization.data(withJSONObject: body, options: [])
        return req
    }

    static func complete(
        provider: AiProvider,
        apiKey: String,
        model: String,
        systemPrompt: String,
        history: [ChatMessage],
        attachment: AttachedFile?,
        store: Store
    ) async throws -> String {
        let body = buildRequestBody(
            provider: provider, model: model, systemPrompt: systemPrompt,
            history: history, attachment: attachment,
            temperature: store.temperature, maxTokens: store.maxTokens, stream: false
        )
        let req = try makeRequest(provider: provider, apiKey: apiKey, body: body)
        let (data, response) = try await URLSession.shared.data(for: req)
        if let http = response as? HTTPURLResponse, http.statusCode >= 400 {
            let text = String(data: data, encoding: .utf8) ?? ""
            throw NSError(domain: "DefaultBox", code: http.statusCode,
                          userInfo: [NSLocalizedDescriptionKey: "HTTP \(http.statusCode): \(text.prefix(300))"])
        }
        guard let json = try JSONSerialization.jsonObject(with: data) as? [String: Any],
              let choices = json["choices"] as? [[String: Any]],
              let first = choices.first,
              let message = first["message"] as? [String: Any],
              let content = message["content"] as? String else {
            throw NSError(domain: "DefaultBox", code: 2,
                          userInfo: [NSLocalizedDescriptionKey: "响应格式异常：\(String(data: data, encoding: .utf8)?.prefix(300) ?? "")"])
        }
        return content
    }

    static func stream(
        provider: AiProvider,
        apiKey: String,
        model: String,
        systemPrompt: String,
        history: [ChatMessage],
        attachment: AttachedFile?,
        store: Store
    ) -> AsyncThrowingStream<String, Error> {
        let body = buildRequestBody(
            provider: provider, model: model, systemPrompt: systemPrompt,
            history: history, attachment: attachment,
            temperature: store.temperature, maxTokens: store.maxTokens, stream: true
        )
        return AsyncThrowingStream { continuation in
            do {
                let req = try makeRequest(provider: provider, apiKey: apiKey, body: body)
                let delegate = SSEDelegate(
                    onDelta: { continuation.yield($0) },
                    onFinish: { error in
                        if let error { continuation.finish(throwing: error) }
                        else { continuation.finish() }
                    }
                )
                let session = URLSession(configuration: .default, delegate: delegate, delegateQueue: nil)
                let task = session.dataTask(with: req)
                continuation.onTermination = { _ in
                    withExtendedLifetime(delegate) {}
                    task.cancel()
                }
                task.resume()
            } catch {
                continuation.finish(throwing: error)
            }
        }
    }
}

private final class SSEDelegate: NSObject, URLSessionDataDelegate {
    private let onDelta: (String) -> Void
    private let onFinish: (Error?) -> Void
    private var buffer = ""
    private var finished = false

    init(onDelta: @escaping (String) -> Void, onFinish: @escaping (Error?) -> Void) {
        self.onDelta = onDelta
        self.onFinish = onFinish
    }

    func urlSession(_ session: URLSession, dataTask: URLSessionDataTask,
                    didReceive data: Data) {
        buffer += String(data: data, encoding: .utf8) ?? ""
        while let idx = buffer.firstIndex(of: "\n") {
            let line = String(buffer[..<idx]).trimmingCharacters(in: .whitespacesAndNewlines)
            buffer = String(buffer[buffer.index(after: idx)...])
            if line.isEmpty || line.hasPrefix(":") { continue }
            guard line.hasPrefix("data:") else { continue }
            let payload = String(line.dropFirst(5)).trimmingCharacters(in: .whitespaces)
            if payload == "[DONE]" {
                complete(nil)
                return
            }
            guard let json = try? JSONSerialization.jsonObject(with: Data(payload.utf8)) as? [String: Any],
                  let choices = json["choices"] as? [[String: Any]],
                  let delta = choices.first?["delta"] as? [String: Any],
                  let content = delta["content"] as? String, !content.isEmpty else { continue }
            onDelta(content)
        }
    }

    func urlSession(_ session: URLSession, task: URLSessionTask,
                    didCompleteWithError error: Error?) {
        if !finished {
            if let error {
                complete(error)
            } else if let resp = task.response as? HTTPURLResponse, resp.statusCode >= 400 {
                complete(NSError(domain: "DefaultBox", code: resp.statusCode,
                                 userInfo: [NSLocalizedDescriptionKey: "HTTP \(resp.statusCode)"]))
            } else {
                complete(nil)
            }
        }
    }

    private func complete(_ error: Error?) {
        guard !finished else { return }
        finished = true
        onFinish(error)
    }
}

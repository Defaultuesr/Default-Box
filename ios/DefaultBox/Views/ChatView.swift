import SwiftUI
import UniformTypeIdentifiers

struct ChatView: View {
    @ObservedObject var store: Store
    let onOpenSettings: () -> Void
    @State private var input = ""
    @State private var attachment: AttachedFile?
    @State private var showProviderPicker = false
    @State private var showClearConfirm = false
    @State private var showFileImporter = false
    @State private var generating = false
    @State private var showExport = false
    @State private var exportedText = ""
    private var provider: AiProvider { store.selectedProvider }
    private var model: String { store.model(for: provider) }

    var body: some View {
        VStack(spacing: 0) {
            HStack {
                Button {
                    showProviderPicker = true
                } label: {
                    HStack(spacing: 4) {
                        Text(provider.name).font(.subheadline.weight(.semibold))
                        Text("· \(model)").font(.caption).foregroundColor(.secondary)
                        Image(systemName: "chevron.down").font(.caption2)
                    }
                    .padding(.horizontal, 10).padding(.vertical, 6)
                    .background(Color.primary.opacity(0.06), in: Capsule())
                }
                .buttonStyle(.plain)
                Spacer()
                Button {
                    exportedText = buildExportText()
                    showExport = true
                } label: { Image(systemName: "square.and.arrow.up") }
                Button { showClearConfirm = true } label: { Image(systemName: "trash") }
                Button(action: onOpenSettings) { Image(systemName: "gearshape") }
            }
            .padding(.horizontal, 16).padding(.vertical, 8)
            Divider()

            ScrollViewReader { proxy in
                ScrollView {
                    LazyVStack(spacing: 12) {
                        if store.messages.isEmpty {
                            VStack(spacing: 10) {
                                Image(systemName: "sparkles.rectangle.stack")
                                    .font(.system(size: 46))
                                    .foregroundColor(Color(0xFF6655CC))
                                Text("Default Box").font(.title2.bold())
                                Text("14 家免费 AI · 自定义接口 · 本地文件分析")
                                    .font(.subheadline).foregroundColor(.secondary)
                                MiuixButton(title: "选择 AI 模型") { showProviderPicker = true }
                            }
                            .padding(.top, 70)
                        }
                        ForEach(store.messages) { msg in
                            messageBubble(msg)
                        }
                    }
                    .padding(12)
                }
                .onChange(of: store.messages.count) { _ in
                    if let last = store.messages.last {
                        withAnimation { proxy.scrollTo(last.id, anchor: .bottom) }
                    }
                }
                .onChange(of: store.messages.last?.content.count) { _ in
                    if let last = store.messages.last {
                        proxy.scrollTo(last.id, anchor: .bottom)
                    }
                }
            }

            if let att = attachment {
                HStack {
                    Image(systemName: "paperclip")
                    Text("\(att.name) (\(FileAccess.formatBytes(att.size)))")
                        .font(.caption).lineLimit(1)
                    Spacer()
                    Button { attachment = nil } label: { Image(systemName: "xmark.circle.fill") }
                }
                .padding(.horizontal, 16).padding(.vertical, 6)
                .background(Color.primary.opacity(0.05))
            }

            HStack(alignment: .bottom, spacing: 8) {
                Button { showFileImporter = true } label: {
                    Image(systemName: "paperclip").font(.title3)
                }.buttonStyle(.plain)
                TextEditor(text: $input)
                    .frame(minHeight: 40, maxHeight: 110)
                    .padding(6)
                    .background(Color.primary.opacity(0.06), in: RoundedRectangle(cornerRadius: 14))
                if generating {
                    Button { generating = false } label: {
                        Image(systemName: "stop.circle.fill").font(.title2).foregroundColor(.red)
                    }.buttonStyle(.plain)
                } else {
                    Button(action: { Task { await send() } }) {
                        Image(systemName: "paperplane.circle.fill")
                            .font(.title2).foregroundColor(Color(0xFF6655CC))
                    }.buttonStyle(.plain)
                }
            }
            .padding(.horizontal, 12).padding(.vertical, 8)
            .background(.bar)
        }
        .onChange(of: store.pendingAttachment) { new in
            if let new { attachment = new; store.pendingAttachment = nil }
        }
        .sheet(isPresented: $showProviderPicker) { providerSheet }
        .fileImporter(isPresented: $showFileImporter, allowedContentTypes: [.item], allowsMultipleSelection: false) { result in
            handleFile(result)
        }
        .alert("清空对话", isPresented: $showClearConfirm) {
            Button("取消", role: .cancel) {}
            Button("确定清空", role: .destructive) {
                store.messages = []
                store.save()
            }
        } message: { Text("确定删除当前全部聊天记录吗？") }
        .sheet(isPresented: $showExport) {
            ShareSheet(items: [exportedText])
        }
    }

    @ViewBuilder
    private func messageBubble(_ msg: ChatMessage) -> some View {
        let isUser = msg.role == "user"
        HStack {
            if isUser { Spacer(minLength: 36) }
            VStack(alignment: .leading, spacing: 4) {
                Text(isUser ? "我" : (msg.error ? "请求异常" : provider.name))
                    .font(.caption2.weight(.medium)).foregroundColor(.secondary)
                Text(msg.content.isEmpty && generating && msg.id == store.messages.last?.id ? "正在生成…" : msg.content)
                    .font(.system(size: 14))
                    .textSelection(.enabled)
            }
            .padding(11)
            .background(
                (isUser ? Color(0xFF6655CC).opacity(0.15) : Color.primary.opacity(0.06)),
                in: RoundedRectangle(cornerRadius: 14, style: .continuous)
            )
            if !isUser { Spacer(minLength: 36) }
        }
    }

    private var providerSheet: some View {
        NavigationStack {
            List {
                Section("提供商（\(store.allProviders.count)）") {
                    ForEach(store.allProviders) { p in
                        Button {
                            store.selectedProviderId = p.id
                            store.save()
                            showProviderPicker = false
                        } label: {
                            HStack {
                                VStack(alignment: .leading) {
                                    Text("\(p.name) · \(p.vendor)").font(.body)
                                    Text(p.note).font(.caption).foregroundColor(.secondary)
                                }
                                Spacer()
                                if p.id == provider.id { Image(systemName: "checkmark") }
                            }
                        }
                    }
                }
                Section("模型") {
                    ForEach(Array(Set(provider.models + [model])), id: \.self) { m in
                        Button {
                            store.setModel(m, for: provider)
                            showProviderPicker = false
                        } label: {
                            HStack {
                                Text(m)
                                Spacer()
                                if m == model { Image(systemName: "checkmark") }
                            }
                        }
                    }
                }
            }
            .navigationTitle("选择 AI 模型")
            .toolbar { ToolbarItem(placement: .topBarTrailing) { Button("完成") { showProviderPicker = false } } }
        }
    }

    private func buildExportText() -> String {
        var md = "# Default Box 对话记录\n\n模型：\(provider.name) / \(model)\n\n"
        for m in store.messages {
            let role = m.role == "user" ? "用户" : (m.role == "assistant" ? "助手" : "系统")
            md += "## \(role)\n\n\(m.content)\n\n---\n\n"
        }
        return md
    }

    private func handleFile(_ result: Result<[URL], Error>) {
        guard let url = (try? result.get())?.first else { return }
        guard url.startAccessingSecurityScopedResource() else {
            store.showToast("无法访问所选文件")
            return
        }
        defer { url.stopAccessingSecurityScopedResource() }
        let name = url.lastPathComponent
        let mime = UTType(filenameExtension: url.pathExtension)?.identifier ?? "application/octet-stream"
        do {
            let attributes = try FileManager.default.attributesOfItem(atPath: url.path)
            let size = attributes[.size] as? Int64 ?? 0
            let text = FileAccess.isText(mime: mime, name: name) ? try? FileAccess.readText(url: url) : nil
            let image = FileAccess.isImage(mime: mime, name: name) ? FileAccess.imageDataUrl(url: url) : nil
            attachment = AttachedFile(name: name, mime: mime, textContent: text, imageDataUrl: image, size: size)
            store.showToast("已附加文件：\(name)")
        } catch {
            store.showToast("读取失败：\(error.localizedDescription)")
        }
    }

    @MainActor
    private func send() async {
        let text = input.trimmingCharacters(in: .whitespacesAndNewlines)
        guard (!text.isEmpty || attachment != nil) && !generating else { return }
        let key = store.apiKey(for: provider)
        if provider.requiresKey && key.isEmpty {
            store.showToast("请先在「模型」页为 \(provider.name) 配置 API Key")
            return
        }
        let currentAttachment = attachment
        input = ""
        attachment = nil
        let userText = text.isEmpty ? "请分析附带的文件「\(currentAttachment?.name ?? "")」" : text
        store.messages.append(ChatMessage(role: "user", content: userText))
        store.messages.append(ChatMessage(role: "assistant", content: ""))
        store.save()
        generating = true
        let history = Array(store.messages.dropLast())
        let idx = store.messages.count - 1
        do {
            if store.streamResponse {
                var acc = ""
                for try await delta in AiClient.stream(
                    provider: provider, apiKey: key, model: model,
                    systemPrompt: store.systemPrompt, history: history,
                    attachment: currentAttachment, store: store
                ) {
                    acc += delta
                    store.messages[idx].content = acc
                    store.objectWillChange.send()
                }
                if acc.isEmpty {
                    store.messages[idx].content = "（模型返回空内容，请检查模型名称或额度）"
                }
            } else {
                store.messages[idx].content = try await AiClient.complete(
                    provider: provider, apiKey: key, model: model,
                    systemPrompt: store.systemPrompt, history: history,
                    attachment: currentAttachment, store: store
                )
            }
        } catch {
            store.messages[idx].content = "请求失败：\(error.localizedDescription)\n\n可在「模型」页检查 Key、模型名称、网络或自定义接口。"
            store.messages[idx].error = true
            store.objectWillChange.send()
        }
        store.save()
        generating = false
    }
}

struct ShareSheet: UIViewControllerRepresentable {
    let items: [Any]
    func makeUIViewController(context: Context) -> UIActivityViewController {
        UIActivityViewController(activityItems: items, applicationActivities: nil)
    }
    func updateUIViewController(_ uiViewController: UIActivityViewController, context: Context) {}
}

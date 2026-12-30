import SwiftUI
import UniformTypeIdentifiers

struct ModelsView: View {
    @ObservedObject var store: Store
    @State private var tab = 0
    @State private var query = ""
    @State private var editing: AiProvider?
    @State private var showEditor = false
    @State private var testingId: String?
    @State private var testResult: String?

    private var filtered: [AiProvider] {
        store.allProviders.filter { p in
            (tab == 0 ? !p.custom : p.custom) &&
            (query.isEmpty || p.name.localizedCaseInsensitiveContains(query) ||
             p.vendor.localizedCaseInsensitiveContains(query) ||
             p.note.localizedCaseInsensitiveContains(query) ||
             p.defaultModel.localizedCaseInsensitiveContains(query))
        }
    }

    var body: some View {
        NavigationStack {
            VStack(spacing: 0) {
                Picker("分类", selection: $tab) {
                    Text("内置免费 AI (\(store.allProviders.filter { !$0.custom }.count))").tag(0)
                    Text("自定义 AI (\(store.customProviders.count))").tag(1)
                }
                .pickerStyle(.segmented)
                .padding(.horizontal, 16).padding(.vertical, 8)

                HStack {
                    TextField("搜索提供商 / 模型", text: $query)
                        .textFieldStyle(.roundedBorder)
                    Button { editing = nil; showEditor = true } label: {
                        Image(systemName: "plus.circle.fill").font(.title2)
                    }.buttonStyle(.plain)
                }
                .padding(.horizontal, 16)

                ScrollView {
                    LazyVStack(spacing: 8) {
                        ForEach(filtered) { p in
                            providerCard(p)
                        }
                        SectionHeader("推理参数")
                        MiuixCard {
                            MiuixToggleRow(title: "流式输出", summary: "逐字显示生成内容",
                                           value: Binding(get: { store.streamResponse },
                                                          set: { store.streamResponse = $0; store.save() }))
                            VStack(alignment: .leading) {
                                Text("Temperature：\(String(format: "%.2f", store.temperature))").font(.caption)
                                Slider(value: $store.temperature, in: 0...2, step: 0.05)
                                    .onChange(of: store.temperature) { _ in store.save() }
                            }
                            VStack(alignment: .leading) {
                                Text("最大输出 Token：\(store.maxTokens)").font(.caption)
                                Slider(value: Binding(get: { Double(store.maxTokens) },
                                                      set: { store.maxTokens = Int($0); store.save() }),
                                       in: 128...8192, step: 128)
                            }
                        }
                    }
                    .padding(.bottom, 20)
                }
            }
            .navigationTitle("模型")
            .sheet(isPresented: $showEditor) {
                ProviderEditor(store: store, existing: editing) { showEditor = false }
            }
            .alert("连接测试", isPresented: Binding(get: { testResult != nil },
                                                   set: { if !$0 { testResult = nil } })) {
                Button("确定") { testResult = nil }
            } message: {
                Text(testResult ?? "")
            }
        }
    }

    @ViewBuilder
    private func providerCard(_ p: AiProvider) -> some View {
        let isSelected = p.id == store.selectedProviderId
        let model = store.model(for: p)
        MiuixCard {
            Button {
                store.selectedProviderId = p.id
                store.save()
            } label: {
                HStack {
                    VStack(alignment: .leading, spacing: 3) {
                        HStack {
                            Text(p.name).font(.headline)
                            if isSelected {
                                Text("当前使用").font(.caption2)
                                    .padding(.horizontal, 6).padding(.vertical, 2)
                                    .background(Color(0xFF6655CC).opacity(0.16), in: Capsule())
                            }
                        }
                        Text("\(p.vendor) · \(model)").font(.caption).foregroundColor(.secondary)
                        Text(p.note).font(.caption).foregroundColor(.secondary)
                        Text(p.baseUrl).font(.caption2).foregroundColor(.secondary)
                    }
                    Spacer()
                    if isSelected { Image(systemName: "checkmark.circle.fill").foregroundColor(Color(0xFF6655CC)) }
                }
            }
            .buttonStyle(.plain)

            if isSelected {
                Divider()
                Picker("模型", selection: Binding(
                    get: { store.model(for: p) },
                    set: { store.setModel($0, for: p) }
                )) {
                    ForEach(Array(Set(p.models + [model])), id: \.self) { Text($0).tag($0) }
                }
                .pickerStyle(.menu)
                MiuixField(label: "API Key（本地保存）",
                           value: Binding(get: { store.apiKey(for: p) },
                                          set: { store.setApiKey($0, for: p) }),
                           singleLine: true)
                HStack {
                    MiuixButton(title: testingId == p.id ? "测试中…" : "测试连接", primary: false) {
                        Task { await test(p) }
                    }
                    if p.custom {
                        MiuixButton(title: "编辑", primary: false) { editing = p; showEditor = true }
                    }
                    if let url = URL(string: p.apiKeyUrl), !p.apiKeyUrl.isEmpty {
                        Link("获取 Key", destination: url).font(.subheadline)
                    }
                }
            }
        }
    }

    private func test(_ p: AiProvider) async {
        testingId = p.id
        do {
            let reply = try await AiClient.complete(
                provider: p, apiKey: store.apiKey(for: p), model: store.model(for: p),
                systemPrompt: "回复一个字：好",
                history: [ChatMessage(role: "user", content: "你好")],
                attachment: nil, store: store
            )
            testResult = "连接成功：\(reply.prefix(80))"
        } catch {
            testResult = "连接失败：\(error.localizedDescription)"
        }
        testingId = nil
    }
}

struct ProviderEditor: View {
    @ObservedObject var store: Store
    let existing: AiProvider?
    let onDismiss: () -> Void
    @State private var name = ""
    @State private var vendor = "自定义"
    @State private var baseUrl = "https://api.example.com/v1"
    @State private var model = ""
    @State private var apiKey = ""
    @State private var note = "OpenAI 兼容接口"
    @State private var requiresKey = true

    var body: some View {
        NavigationStack {
            Form {
                Section("基本信息") {
                    TextField("显示名称 *", text: $name)
                    TextField("厂商 / 分组", text: $vendor)
                    TextField("Base URL *（如 https://xxx/v1）", text: $baseUrl)
                    TextField("模型名称 *", text: $model)
                    TextField("备注", text: $note)
                }
                Section("认证") {
                    TextField("API Key（可选）", text: $apiKey)
                    Toggle("需要 API Key", isOn: $requiresKey)
                }
            }
            .navigationTitle(existing == nil ? "添加自定义 AI" : "编辑自定义 AI")
            .toolbar {
                ToolbarItem(placement: .topBarLeading) { Button("取消", action: onDismiss) }
                ToolbarItem(placement: .topBarTrailing) { Button("保存", action: save) }
            }
            .onAppear {
                if let existing {
                    name = existing.name; vendor = existing.vendor; baseUrl = existing.baseUrl
                    model = existing.defaultModel; note = existing.note; requiresKey = existing.requiresKey
                }
            }
        }
    }

    private func save() {
        guard !name.trimmingCharacters(in: .whitespaces).isEmpty,
              !baseUrl.trimmingCharacters(in: .whitespaces).isEmpty,
              !model.trimmingCharacters(in: .whitespaces).isEmpty else {
            store.showToast("请填写名称、Base URL 和模型名称")
            return
        }
        let p = AiProvider(
            id: existing?.id ?? "custom_\(Int(Date().timeIntervalSince1970))",
            name: name.trimmingCharacters(in: .whitespaces),
            vendor: vendor.trimmingCharacters(in: .whitespaces),
            baseUrl: baseUrl.trimmingCharacters(in: .whitespaces),
            defaultModel: model.trimmingCharacters(in: .whitespaces),
            models: [model.trimmingCharacters(in: .whitespaces)],
            apiKeyUrl: "",
            requiresKey: requiresKey,
            note: note,
            custom: true,
            headers: existing?.headers ?? [:]
        )
        if let idx = store.customProviders.firstIndex(where: { $0.id == p.id }) {
            store.customProviders[idx] = p
        } else {
            store.customProviders.append(p)
        }
        if !apiKey.isEmpty { store.setApiKey(apiKey, for: p) }
        store.selectedProviderId = p.id
        store.saveCustomProviders()
        store.showToast("已保存自定义 AI：\(p.name)")
        onDismiss()
    }
}

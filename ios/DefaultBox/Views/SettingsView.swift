import SwiftUI

struct SettingsView: View {
    @ObservedObject var store: Store
    @Environment(\.dismiss) private var dismiss
    @State private var showClear = false

    var body: some View {
        NavigationStack {
            Form {
                Section("外观") {
                    Picker("主题模式", selection: $store.colorMode) {
                        Text("跟随系统").tag("System")
                        Text("浅色").tag("Light")
                        Text("深色").tag("Dark")
                    }
                    .pickerStyle(.menu)
                    .onChange(of: store.colorMode) { _ in store.save() }
                }
                Section("AI 推理") {
                    MiuixToggleRow(title: "流式输出", summary: "逐字显示生成内容", value: $store.streamResponse)
                        .onChange(of: store.streamResponse) { _ in store.save() }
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
                    Picker("请求超时", selection: $store.timeoutSeconds) {
                        ForEach([30, 60, 120, 180], id: \.self) { Text("\($0) 秒").tag($0) }
                    }
                    .onChange(of: store.timeoutSeconds) { _ in store.save() }
                    MiuixField(label: "系统提示词", value: $store.systemPrompt)
                        .onChange(of: store.systemPrompt) { _ in store.save() }
                }
                Section("关于") {
                    Text("Default Box 1.0.0").font(.body)
                    Text("14 家免费 AI · 自定义 OpenAI 兼容接口 · 本地文件访问 · 工具箱")
                        .font(.caption).foregroundColor(.secondary)
                    Link("开源仓库", destination: URL(string: "https://github.com/Defaultuesr/Default-Box")!)
                    Button("清空所有本地数据", role: .destructive) { showClear = true }
                }
            }
            .navigationTitle("设置")
            .toolbar { ToolbarItem(placement: .topBarTrailing) { Button("完成") { dismiss() } } }
            .alert("清空所有数据", isPresented: $showClear) {
                Button("取消", role: .cancel) {}
                Button("确定清空", role: .destructive) { store.clearAll() }
            } message: { Text("将删除对话记录、API Key、自定义模型与设置，此操作不可撤销。") }
        }
    }
}

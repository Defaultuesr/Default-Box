import SwiftUI

@main
struct DefaultBoxApp: App {
    @StateObject private var store = Store()
    @State private var showSettings = false
    @Environment(\.colorScheme) private var scheme

    var body: some Scene {
        WindowGroup {
            TabView {
                ChatView(store: store, onOpenSettings: { showSettings = true })
                    .tabItem { Label("对话", systemImage: "bubble.left.and.bubble.right") }
                ModelsView(store: store)
                    .tabItem { Label("模型", systemImage: "sparkles") }
                FilesView(store: store)
                    .tabItem { Label("文件", systemImage: "folder") }
                ToolsView()
                    .tabItem { Label("工具", systemImage: "wrench.and.screwdriver") }
                GalleryView()
                    .tabItem { Label("组件", systemImage: "square.grid.2x2") }
            }
            .tint(Color(0xFF6655CC))
            .preferredColorScheme(colorScheme)
            .sheet(isPresented: $showSettings) { SettingsView(store: store) }
            .overlay(alignment: .bottom) {
                if let toast = store.toast {
                    Text(toast)
                        .font(.subheadline)
                        .foregroundColor(.white)
                        .padding(.horizontal, 16)
                        .padding(.vertical, 10)
                        .background(Color.black.opacity(0.82), in: Capsule())
                        .padding(.bottom, 90)
                        .transition(.opacity)
                        .onAppear {
                            DispatchQueue.main.asyncAfter(deadline: .now() + 2.4) {
                                withAnimation { store.toast = nil }
                            }
                        }
                }
            }
            .environmentObject(store)
            .onOpenURL { url in
                if let text = ShareExtensionHelper.extractText(from: url) {
                    store.showToast("已接收分享文本：\(text.prefix(24))")
                }
            }
        }
    }

    private var colorScheme: ColorScheme? {
        switch store.colorMode {
        case "Light": return .light
        case "Dark": return .dark
        default: return nil
        }
    }
}

enum ShareExtensionHelper {
    static func extractText(from url: URL) -> String? {
        guard let comps = URLComponents(url: url, resolvingAgainstBaseURL: false),
              comps.host == "share", comps.path == "/text" else { return nil }
        return comps.queryItems?.first { $0.name == "q" }?.value
    }
}

import SwiftUI
import UniformTypeIdentifiers

struct FilesView: View {
    @ObservedObject var store: Store
    @State private var files: [LocalFileEntry] = []
    @State private var query = ""
    @State private var showImporter = false
    @State private var selected: LocalFileEntry?
    @State private var previewText: String?
    @State private var sha256: String?

    private var filtered: [LocalFileEntry] {
        query.isEmpty ? files : files.filter { $0.name.localizedCaseInsensitiveContains(query) }
    }

    var body: some View {
        NavigationStack {
            VStack(spacing: 0) {
                HStack {
                    TextField("搜索已授权文件", text: $query).textFieldStyle(.roundedBorder)
                    Button { showImporter = true } label: {
                        Label("导入", systemImage: "folder.badge.plus")
                    }.buttonStyle(.borderedProminent)
                }
                .padding(.horizontal, 16).padding(.vertical, 8)

                ScrollView {
                    if filtered.isEmpty {
                        VStack(spacing: 12) {
                            Image(systemName: "folder").font(.system(size: 48)).foregroundColor(.secondary)
                            Text("点击「导入」选择本地文件").font(.subheadline)
                            Text("支持文本、代码、图片、PDF 等任意格式；文本与图片可直接发送给 AI 分析")
                                .font(.caption).foregroundColor(.secondary)
                                .multilineTextAlignment(.center)
                        }
                        .padding(.top, 80).padding(.horizontal, 32)
                    } else {
                        LazyVStack(spacing: 6) {
                            ForEach(filtered) { item in
                                fileRow(item)
                            }
                        }
                        .padding(.horizontal, 16)
                    }
                }
            }
            .navigationTitle("本地文件")
            .fileImporter(isPresented: $showImporter, allowedContentTypes: [.item], allowsMultipleSelection: true) { result in
                importFiles(result)
            }
            .sheet(item: $selected) { item in fileDetail(item) }
        }
    }

    @ViewBuilder
    private func fileRow(_ item: LocalFileEntry) -> some View {
        MiuixCard {
            HStack {
                Image(systemName: icon(for: item))
                    .font(.title3)
                    .foregroundColor(Color.brand)
                VStack(alignment: .leading) {
                    Text(item.name).font(.subheadline.weight(.medium)).lineLimit(1)
                    Text("\(FileAccess.formatBytes(item.size)) · \(item.mime)")
                        .font(.caption2).foregroundColor(.secondary).lineLimit(1)
                }
                Spacer()
                Button { sendToChat(item) } label: {
                    Image(systemName: "sparkles")
                }.buttonStyle(.plain)
            }
            .contentShape(Rectangle())
            .onTapGesture { selected = item }
        }
    }

    private func icon(for item: LocalFileEntry) -> String {
        if item.isImage { return "photo" }
        if item.isText { return "doc.text" }
        if item.mime.hasPrefix("video/") { return "video" }
        if item.mime.hasPrefix("audio/") { return "music.note" }
        return "doc"
    }

    @ViewBuilder
    private func fileDetail(_ item: LocalFileEntry) -> some View {
        NavigationStack {
            ScrollView {
                VStack(alignment: .leading, spacing: 10) {
                    ResultCard(title: "文件信息", value: """
                    名称: \(item.name)
                    大小: \(FileAccess.formatBytes(item.size))
                    类型: \(item.mime)
                    路径: \(item.url.path)
                    SHA-256: \(sha256 ?? "计算中…")
                    """)
                    if let text = previewText {
                        ResultCard(title: "文本内容预览", value: String(text.prefix(12_000)))
                    }
                    HStack {
                        MiuixButton(title: "发给 AI 分析") { sendToChat(item); selected = nil }
                        MiuixButton(title: "打开系统分享", action: {
                            if let data = try? Data(contentsOf: item.url) {
                                let tmp = FileManager.default.temporaryDirectory.appendingPathComponent(item.name)
                                try? data.write(to: tmp)
                                let vc = UIActivityViewController(activityItems: [tmp], applicationActivities: nil)
                                UIApplication.shared.topViewController?.present(vc, animated: true)
                            }
                        }, primary: false)
                    }
                }
                .padding()
            }
            .navigationTitle(item.name)
            .toolbar { ToolbarItem(placement: .topBarTrailing) { Button("完成") { selected = nil } } }
            .onAppear { loadDetail(item) }
        }
    }

    private func loadDetail(_ item: LocalFileEntry) {
        guard item.url.startAccessingSecurityScopedResource() else { return }
        defer { item.url.stopAccessingSecurityScopedResource() }
        sha256 = FileAccess.sha256(url: item.url)
        if item.isText {
            previewText = try? FileAccess.readText(url: item.url, maxBytes: 200_000)
        }
    }

    private func sendToChat(_ item: LocalFileEntry) {
        guard item.url.startAccessingSecurityScopedResource() else {
            store.showToast("文件授权已失效，请重新导入")
            return
        }
        defer { item.url.stopAccessingSecurityScopedResource() }
        let text = item.isText ? try? FileAccess.readText(url: item.url) : nil
        let image = item.isImage ? FileAccess.imageDataUrl(url: item.url) : nil
        store.pendingAttachment = AttachedFile(
            name: item.name, mime: item.mime, textContent: text,
            imageDataUrl: image, size: item.size
        )
        store.showToast("已发送至 AI 对话：\(item.name)")
    }

    private func importFiles(_ result: Result<[URL], Error>) {
        guard let urls = try? result.get() else { return }
        var added: [LocalFileEntry] = []
        for url in urls {
            guard url.startAccessingSecurityScopedResource() else { continue }
            let name = url.lastPathComponent
            let mime = UTType(filenameExtension: url.pathExtension)?.identifier ?? "application/octet-stream"
            let size = (try? FileManager.default.attributesOfItem(atPath: url.path)[.size] as? Int64) ?? 0
            added.append(LocalFileEntry(name: name, url: url, size: size, mime: mime,
                                        isText: FileAccess.isText(mime: mime, name: name),
                                        isImage: FileAccess.isImage(mime: mime, name: name)))
            url.stopAccessingSecurityScopedResource()
        }
        files.append(contentsOf: added)
        store.showToast("已导入 \(added.count) 个文件")
    }
}

private extension UIApplication {
    var topViewController: UIViewController? {
        guard let scene = connectedScenes.first as? UIWindowScene,
              let root = scene.windows.first?.rootViewController else { return nil }
        var vc = root
        while let presented = vc.presentedViewController { vc = presented }
        return vc
    }
}

import Foundation
import UIKit
import CryptoKit

enum FileAccess {
    static func isText(mime: String?, name: String) -> Bool {
        if let mime, mime.hasPrefix("text/") { return true }
        let lower = name.lowercased()
        let exts = [".json", ".xml", ".kt", ".java", ".py", ".md", ".csv", ".log", ".html",
                    ".css", ".js", ".ts", ".sh", ".yaml", ".yml", ".ini", ".toml", ".txt", ".sql", ".swift"]
        return exts.contains { lower.hasSuffix($0) }
    }

    static func isImage(mime: String?, name: String) -> Bool {
        if let mime, mime.hasPrefix("image/") { return true }
        let lower = name.lowercased()
        return [".png", ".jpg", ".jpeg", ".webp", ".gif", ".bmp", ".heic"].contains { lower.hasSuffix($0) }
    }

    static func readText(url: URL, maxBytes: Int = 2 * 1024 * 1024) throws -> String {
        let data = try Data(contentsOf: url)
        let prefix = data.prefix(maxBytes)
        let text = String(data: prefix, encoding: .utf8) ?? String(decoding: prefix, as: UTF8.self)
        return text.count > 200_000 ? String(text.prefix(200_000)) + "\n\n…（内容过长，已截断）" : text
    }

    static func imageDataUrl(url: URL) -> String? {
        guard let data = try? Data(contentsOf: url),
              let image = UIImage(data: data) else { return nil }
        let maxSide: CGFloat = 1024
        let scale = min(1, maxSide / max(image.size.width, image.size.height))
        let target = CGSize(width: max(1, image.size.width * scale), height: max(1, image.size.height * scale))
        let resized: UIImage
        if scale < 1 {
            resized = UIGraphicsImageRenderer(size: target).image { _ in
                image.draw(in: CGRect(origin: .zero, size: target))
            }
        } else {
            resized = image
        }
        guard let jpeg = resized.jpegData(compressionQuality: 0.82) else { return nil }
        return "data:image/jpeg;base64," + jpeg.base64EncodedString()
    }

    static func sha256(url: URL) -> String {
        guard let data = try? Data(contentsOf: url) else { return "" }
        return SHA256.hash(data: data).map { String(format: "%02x", $0) }.joined()
    }

    static func formatBytes(_ bytes: Int64) -> String {
        if bytes < 1024 { return "\(bytes) B" }
        if bytes < 1024 * 1024 { return String(format: "%.1f KB", Double(bytes) / 1024) }
        if bytes < 1024 * 1024 * 1024 { return String(format: "%.1f MB", Double(bytes) / (1024 * 1024)) }
        return String(format: "%.2f GB", Double(bytes) / (1024 * 1024 * 1024))
    }
}

private extension NSObject {
    func also(_ block: (Self) -> Void) { block(self) }
}

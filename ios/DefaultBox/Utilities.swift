import Foundation
import CryptoKit
import Darwin
import UIKit

enum UtilityTools {
    static func base64Encode(_ s: String) -> String { Data(s.utf8).base64EncodedString() }

    static func base64Decode(_ s: String) throws -> String {
        guard let data = Data(base64Encoded: s.trimmingCharacters(in: .whitespacesAndNewlines)) else {
            throw NSError(domain: "DefaultBox", code: 1, userInfo: [NSLocalizedDescriptionKey: "Base64 格式无效"])
        }
        return String(data: data, encoding: .utf8) ?? String(decoding: data, as: UTF8.self)
    }

    static func urlEncode(_ s: String) -> String {
        s.addingPercentEncoding(withAllowedCharacters: .alphanumerics) ?? s
    }

    static func urlDecode(_ s: String) -> String {
        s.removingPercentEncoding ?? s
    }

    static func hexEncode(_ s: String) -> String {
        Data(s.utf8).map { String(format: "%02x", $0) }.joined()
    }

    static func hexDecode(_ s: String) throws -> String {
        let clean = s.filter { !$0.isWhitespace }
        guard clean.count % 2 == 0 else {
            throw NSError(domain: "DefaultBox", code: 2, userInfo: [NSLocalizedDescriptionKey: "十六进制字符数必须为偶数"])
        }
        var bytes = [UInt8]()
        var i = clean.startIndex
        while i < clean.endIndex {
            let next = clean.index(i, offsetBy: 2)
            guard let b = UInt8(clean[i..<next], radix: 16) else {
                throw NSError(domain: "DefaultBox", code: 3, userInfo: [NSLocalizedDescriptionKey: "包含非法十六进制字符"])
            }
            bytes.append(b)
            i = next
        }
        return String(decoding: Data(bytes), as: UTF8.self)
    }

    static func unicodeEscape(_ s: String) -> String {
        s.unicodeScalars.map { $0.value > 127 ? String(format: "\\u%04x", $0.value) : String($0) }.joined()
    }

    static func unicodeUnescape(_ s: String) -> String {
        let regex = try! NSRegularExpression(pattern: "\\\\u([0-9a-fA-F]{4})")
        let ns = s as NSString
        var result = ""
        var pos = 0
        for match in regex.matches(in: s, range: NSRange(location: 0, length: ns.length)) {
            let r = match.range
            if r.location > pos {
                result += ns.substring(with: NSRange(location: pos, length: r.location - pos))
            }
            let hex = ns.substring(with: match.range(at: 1))
            if let code = UInt32(hex, radix: 16), let scalar = UnicodeScalar(code) {
                result.unicodeScalars.append(scalar)
            }
            pos = r.location + r.length
        }
        if pos < ns.length { result += ns.substring(from: pos) }
        return result
    }

    static func jsonPretty(_ s: String, indent: Int = 2) throws -> String {
        let trimmed = s.trimmingCharacters(in: .whitespacesAndNewlines)
        guard trimmed.hasPrefix("{") || trimmed.hasPrefix("[") else {
            throw NSError(domain: "DefaultBox", code: 4, userInfo: [NSLocalizedDescriptionKey: "不是有效的 JSON 对象或数组"])
        }
        let obj = try JSONSerialization.jsonObject(with: Data(trimmed.utf8))
        let opts: JSONSerialization.WritingOptions = indent > 0 ? [.prettyPrinted, .sortedKeys] : [.sortedKeys]
        let data = try JSONSerialization.data(withJSONObject: obj, options: opts)
        return String(data: data, encoding: .utf8) ?? ""
    }

    static func textStats(_ s: String) -> String {
        let chars = s.count
        let noSpace = s.filter { !$0.isWhitespace }.count
        let lines = s.split(separator: "\n", omittingEmptySubsequences: false).count
        let words = s.components(separatedBy: CharacterSet.alphanumerics.inverted).filter { !$0.isEmpty }.count
        let bytes = s.utf8.count
        let sha = SHA256.hash(data: Data(s.utf8)).map { String(format: "%02x", $0) }.joined()
        return "字符数: \(chars)\n非空白字符: \(noSpace)\n词/字数: \(words)\n行数: \(lines)\nUTF-8 字节: \(bytes)\nSHA-256: \(sha)"
    }

    static func regexMatch(_ text: String, pattern: String, options: String) throws -> String {
        guard !pattern.isEmpty else {
            throw NSError(domain: "DefaultBox", code: 5, userInfo: [NSLocalizedDescriptionKey: "请输入正则表达式"])
        }
        var opts: NSRegularExpression.Options = []
        if options.contains("i") { opts.insert(.caseInsensitive) }
        if options.contains("m") { opts.insert(.anchorsMatchLines) }
        if options.contains("s") { opts.insert(.dotMatchesLineSeparators) }
        let regex = try NSRegularExpression(pattern: pattern, options: opts)
        let matches = regex.matches(in: text, range: NSRange(text.startIndex..., in: text))
        if matches.isEmpty { return "未找到匹配项" }
        return "共匹配 \(matches.count) 处：\n" + matches.prefix(50).enumerated().map { idx, m in
            let value = (text as NSString).substring(with: m.range)
            return "#\(idx + 1) [\(m.range.location)-\(m.range.location + m.range.length)] \(value)"
        }.joined(separator: "\n")
    }

    static func formatTimestamp(_ ts: Int64, unit: String = "auto") -> String {
        let millis: Int64
        switch unit {
        case "s": millis = ts * 1000
        case "us": millis = ts / 1000
        case "ns": millis = ts / 1_000_000
        default: millis = ts < 100_000_000_000 ? ts * 1000 : ts
        }
        let date = Date(timeIntervalSince1970: Double(millis) / 1000)
        let f = DateFormatter()
        f.dateFormat = "yyyy-MM-dd HH:mm:ss.SSS"
        f.timeZone = TimeZone.current
        let local = f.string(from: date)
        f.timeZone = TimeZone(secondsFromGMT: 0)
        let utc = f.string(from: date)
        return "本地时间: \(local)\nUTC: \(utc)\nUnix 秒: \(millis / 1000)\nUnix 毫秒: \(millis)"
    }

    static func parseTime(_ s: String) throws -> Int64 {
        let trimmed = s.trimmingCharacters(in: .whitespacesAndNewlines)
        if let n = Int64(trimmed) {
            return n < 100_000_000_000 ? n * 1000 : n
        }
        let f = DateFormatter()
        f.dateFormat = "yyyy-MM-dd HH:mm:ss"
        guard let date = f.date(from: trimmed) else {
            throw NSError(domain: "DefaultBox", code: 6, userInfo: [NSLocalizedDescriptionKey: "请输入时间戳或 yyyy-MM-dd HH:mm:ss"])
        }
        return Int64(date.timeIntervalSince1970 * 1000)
    }

    static func randomPassword(length: Int, upper: Bool, lower: Bool, digits: Bool, symbols: Bool) throws -> String {
        var pool = ""
        if upper { pool += "ABCDEFGHJKLMNPQRSTUVWXYZ" }
        if lower { pool += "abcdefghijkmnopqrstuvwxyz" }
        if digits { pool += "23456789" }
        if symbols { pool += "!@#$%^&*-_=+?" }
        guard !pool.isEmpty else {
            throw NSError(domain: "DefaultBox", code: 7, userInfo: [NSLocalizedDescriptionKey: "至少选择一种字符集"])
        }
        let chars = Array(pool)
        return (0..<max(4, min(128, length))).map { _ in String(chars.randomElement()!) }.joined()
    }

    static func hexToRgb(_ hex: String) throws -> (Int, Int, Int) {
        let clean = hex.trimmingCharacters(in: .whitespacesAndNewlines).replacingOccurrences(of: "#", with: "")
        guard clean.count == 6, let value = Int(clean, radix: 16) else {
            throw NSError(domain: "DefaultBox", code: 8, userInfo: [NSLocalizedDescriptionKey: "请输入 6 位 HEX 颜色"])
        }
        return ((value >> 16) & 0xFF, (value >> 8) & 0xFF, value & 0xFF)
    }

    static func rgbToHex(_ r: Int, _ g: Int, _ b: Int) -> String {
        String(format: "#%02X%02X%02X", r, g, b)
    }

    static func rgbToHsl(_ r: Int, _ g: Int, _ b: Int) -> (Double, Double, Double) {
        let rf = Double(r) / 255, gf = Double(g) / 255, bf = Double(b) / 255
        let max = max(rf, gf, bf), min = min(rf, gf, bf)
        let l = (max + min) / 2
        let d = max - min
        if d == 0 { return (0, 0, l) }
        let s = l > 0.5 ? d / (2 - max - min) : d / (max + min)
        var h: Double
        switch max {
        case rf: h = ((gf - bf) / d + (gf < bf ? 6 : 0)) / 6
        case gf: h = ((bf - rf) / d + 2) / 6
        default: h = ((rf - gf) / d + 4) / 6
        }
        return (h * 360, s, l)
    }

    static func deviceInfo() -> String {
        let os = UIDevice.current
        var info = "系统: \(os.systemName) \(os.systemVersion)\n"
        info += "型号: \(os.model)\n"
        info += "名称: \(os.name)\n"
        info += "屏幕: \(UIScreen.main.bounds.size)\n"
        info += "语言: \(Locale.current.identifier)\n"
        #if targetEnvironment(simulator)
        info += "环境: iOS 模拟器\n"
        #else
        info += "环境: 真机\n"
        #endif
        return info
    }

    static func resolveHost(_ host: String) throws -> String {
        let clean = host.trimmingCharacters(in: CharacterSet(charactersIn: "https://")).components(separatedBy: "/").first ?? ""
        guard !clean.isEmpty else {
            throw NSError(domain: "DefaultBox", code: 9, userInfo: [NSLocalizedDescriptionKey: "请输入域名或 IP"])
        }
        var res: UnsafeMutablePointer<addrinfo>?
        guard getaddrinfo(clean, nil, nil, &res) == 0, let ptr = res else {
            throw NSError(domain: "DefaultBox", code: 10, userInfo: [NSLocalizedDescriptionKey: "DNS 解析失败"])
        }
        defer { freeaddrinfo(ptr) }
        var results: [String] = []
        var cur: UnsafeMutablePointer<addrinfo>? = ptr
        while let p = cur {
            var hostBuf = [CChar](repeating: 0, count: Int(NI_MAXHOST))
            if let addr = p.pointee.ai_addr {
                getnameinfo(addr, socklen_t(addr.pointee.sa_len), &hostBuf, socklen_t(hostBuf.count), nil, 0, NI_NUMERICHOST)
                results.append(String(cString: hostBuf))
            }
            cur = p.pointee.ai_next
        }
        return Array(Set(results)).joined(separator: "\n")
    }

    static func httpProbe(url: String, method: String = "GET", body: String = "") async throws -> String {
        guard url.hasPrefix("http://") || url.hasPrefix("https://") else {
            throw NSError(domain: "DefaultBox", code: 11, userInfo: [NSLocalizedDescriptionKey: "URL 需以 http:// 或 https:// 开头"])
        }
        var req = URLRequest(url: URL(string: url)!)
        req.httpMethod = method
        req.setValue("DefaultBox/1.0 (iOS)", forHTTPHeaderField: "User-Agent")
        if method == "POST" {
            req.setValue("application/json", forHTTPHeaderField: "Content-Type")
            req.httpBody = Data(body.utf8)
        }
        let start = Date()
        let (data, resp) = try await URLSession.shared.data(for: req)
        let ms = Int(Date().timeIntervalSince(start) * 1000)
        let status = (resp as? HTTPURLResponse)?.statusCode ?? 0
        let preview = String(data: data.prefix(4000), encoding: .utf8) ?? ""
        return "状态: \(status) · 耗时 \(ms) ms\n响应片段:\n\(preview)"
    }
}

import SwiftUI

struct ToolsView: View {
    @State private var tab = 0
    private let tabs = ["编码", "文本", "时间", "颜色", "网络", "设备"]
    var body: some View {
        VStack(spacing: 0) {
            Picker("工具分类", selection: $tab) {
                ForEach(0..<tabs.count, id: \.self) { Text(tabs[$0]).tag($0) }
            }
            .pickerStyle(.segmented)
            .padding(.horizontal, 12).padding(.vertical, 8)
            Divider()
            switch tab {
            case 0: EncodingTools()
            case 1: TextTools()
            case 2: TimeTools()
            case 3: ColorTools()
            case 4: NetworkTools()
            default: DeviceTools()
            }
        }
    }
}

private struct EncodingTools: View {
    @State private var input = "Default Box 免费 AI 工具箱"
    @State private var output = ""
    @State private var mode = 0
    private let modes = ["Base64 编码", "Base64 解码", "URL 编码", "URL 解码", "HEX 编码", "HEX 解码", "Unicode 转义", "Unicode 反转义"]

    var body: some View {
        ScrollView {
            SectionHeader("编码 / 解码")
            MiuixCard {
                Picker("转换模式", selection: $mode) {
                    ForEach(0..<modes.count, id: \.self) { Text(modes[$0]).tag($0) }
                }
                .pickerStyle(.menu)
                MiuixField(label: "输入内容", value: $input)
                HStack {
                    MiuixButton(title: "转换") { convert() }
                    MiuixButton(title: "结果填入输入", primary: false) { if !output.isEmpty { input = output } }
                    MiuixButton(title: "清空", primary: false) { input = ""; output = "" }
                }
            }
            if !output.isEmpty { ResultCard(title: "转换结果", value: output) }
        }
    }

    private func convert() {
        do {
            switch mode {
            case 0: output = UtilityTools.base64Encode(input)
            case 1: output = try UtilityTools.base64Decode(input)
            case 2: output = UtilityTools.urlEncode(input)
            case 3: output = UtilityTools.urlDecode(input)
            case 4: output = UtilityTools.hexEncode(input)
            case 5: output = try UtilityTools.hexDecode(input)
            case 6: output = UtilityTools.unicodeEscape(input)
            default: output = UtilityTools.unicodeUnescape(input)
            }
        } catch { output = "转换失败：\(error.localizedDescription)" }
    }
}

private struct TextTools: View {
    @State private var input = ""
    @State private var result = ""
    @State private var pattern = "\\d+"
    @State private var flags = ""
    @State private var json = "{\"name\":\"Default Box\",\"free\":true}"
    @State private var jsonResult = ""

    var body: some View {
        ScrollView {
            statsSection
            regexSection
            jsonSection
        }
    }

    private var statsSection: some View {
        VStack {
            SectionHeader("文本统计 / 哈希")
            MiuixCard {
                MiuixField(label: "待分析文本", value: $input)
                MiuixButton(title: "统计") { result = UtilityTools.textStats(input) }
            }
            if !result.isEmpty { ResultCard(title: "统计结果", value: result) }
        }
    }

    private var regexSection: some View {
        VStack {
            SectionHeader("正则表达式")
            MiuixCard {
                MiuixField(label: "正则表达式", value: $pattern, singleLine: true)
                HStack {
                    ForEach(["i", "m", "s"] as [String], id: \.self) { f in
                        Button(f) {
                            if flags.contains(f) { flags.removeAll { String($0) == f } }
                            else { flags.append(f) }
                        }
                        .buttonStyle(.bordered)
                    }
                    Spacer()
                    MiuixButton(title: "匹配") {
                        do { result = try UtilityTools.regexMatch(input, pattern: pattern, options: flags) }
                        catch { result = "正则错误：\(error.localizedDescription)" }
                    }
                }
            }
        }
    }

    private var jsonSection: some View {
        VStack {
            SectionHeader("JSON 格式化")
            MiuixCard {
                MiuixField(label: "JSON 文本", value: $json)
                HStack {
                    MiuixButton(title: "美化") {
                        jsonResult = (try? UtilityTools.jsonPretty(json)) ?? "解析失败"
                    }
                    MiuixButton(title: "压缩", primary: false) {
                        jsonResult = (try? UtilityTools.jsonPretty(json, indent: 0)) ?? "解析失败"
                    }
                }
            }
            if !jsonResult.isEmpty { ResultCard(title: "JSON 结果", value: jsonResult) }
        }
    }
}

private struct TimeTools: View {
    @State private var ts = String(Int(Date().timeIntervalSince1970 * 1000))
    @State private var unit = "自动"
    @State private var result = UtilityTools.formatTimestamp(Int64(Date().timeIntervalSince1970 * 1000))

    var body: some View {
        ScrollView {
            SectionHeader("时间戳转换")
            MiuixCard {
                MiuixField(label: "Unix 时间戳或 yyyy-MM-dd HH:mm:ss", value: $ts, singleLine: true)
                Picker("单位", selection: $unit) {
                    ForEach(["自动", "ms", "s", "us", "ns"], id: \.self) { Text($0).tag($0) }
                }.pickerStyle(.menu)
                HStack {
                    MiuixButton(title: "格式化") {
                        let v = Int64(ts) ?? 0
                        result = UtilityTools.formatTimestamp(v, unit: unit)
                    }
                    MiuixButton(title: "解析时间", primary: false) {
                        result = ((try? UtilityTools.parseTime(ts)).map { "解析结果（毫秒）: \($0)" }) ?? "解析失败"
                    }
                    MiuixButton(title: "当前", primary: false) {
                        ts = String(Int(Date().timeIntervalSince1970 * 1000))
                        result = UtilityTools.formatTimestamp(Int64(ts) ?? 0)
                    }
                }
            }
            ResultCard(title: "结果", value: result)
        }
    }
}

private struct ColorTools: View {
    @State private var hex = "#6655CC"
    @State private var color = Color.brand
    @State private var r: Double = 102
    @State private var g: Double = 85
    @State private var b: Double = 204

    var body: some View {
        ScrollView {
            SectionHeader("颜色转换与拾取")
            MiuixCard {
                MiuixField(label: "HEX 颜色", value: $hex, singleLine: true)
                HStack {
                    MiuixButton(title: "解析 HEX") { parseHex() }
                    ColorPicker("选择颜色", selection: $color)
                }
                VStack(alignment: .leading) {
                    Text("RGB: \(Int(r)), \(Int(g)), \(Int(b)) → \(UtilityTools.rgbToHex(Int(r), Int(g), Int(b)))")
                    let hsl = UtilityTools.rgbToHsl(Int(r), Int(g), Int(b))
                    Text(String(format: "HSL: %.1f°, %.1f%%, %.1f%%", hsl.0, hsl.1 * 100, hsl.2 * 100))
                        .font(.caption).foregroundColor(.secondary)
                }
                sliderRow("R", $r); sliderRow("G", $g); sliderRow("B", $b)
                RoundedRectangle(cornerRadius: 10).fill(color).frame(height: 40)
            }
        }
    }

    private func sliderRow(_ label: String, _ value: Binding<Double>) -> some View {
        VStack(alignment: .leading) {
            Text("\(label) (\(Int(value.wrappedValue)))").font(.caption)
            Slider(value: value, in: 0...255, step: 1)
                .onChange(of: value.wrappedValue) { _ in syncFromRGB() }
        }
    }

    private func parseHex() {
        guard let rgb = try? UtilityTools.hexToRgb(hex) else { return }
        r = Double(rgb.0); g = Double(rgb.1); b = Double(rgb.2)
        color = Color(red: Double(rgb.0) / 255.0, green: Double(rgb.1) / 255.0, blue: Double(rgb.2) / 255.0)
    }

    private func syncFromRGB() {
        hex = UtilityTools.rgbToHex(Int(r), Int(g), Int(b))
        color = Color(red: r / 255, green: g / 255, blue: b / 255)
    }
}

private struct NetworkTools: View {
    @State private var host = "api.deepseek.com"
    @State private var url = "https://text.pollinations.ai/openai"
    @State private var method = "GET"
    @State private var requestBody = ""
    @State private var output = ""
    @State private var busy = false

    var body: some View {
        ScrollView {
            SectionHeader("URL 解析 / DNS")
            MiuixCard {
                MiuixField(label: "URL", value: $url, singleLine: true)
                MiuixButton(title: "解析 URL") { output = "\(url)" }
                MiuixField(label: "域名或 IP", value: $host, singleLine: true)
                MiuixButton(title: "DNS 查询") {
                    busy = true
                    Task {
                        output = (try? UtilityTools.resolveHost(host)) ?? "DNS 解析失败"
                        busy = false
                    }
                }
            }
            SectionHeader("HTTP 探测")
            MiuixCard {
                Picker("方法", selection: $method) {
                    Text("GET").tag("GET"); Text("POST").tag("POST")
                }.pickerStyle(.segmented)
                if method == "POST" { MiuixField(label: "JSON Body", value: $requestBody) }
                MiuixButton(title: busy ? "请求中…" : "发送 \(method)") {
                    busy = true
                    Task {
                        output = (try? await UtilityTools.httpProbe(url: url, method: method, body: requestBody)) ?? "请求失败"
                        busy = false
                    }
                }
            }
            if !output.isEmpty { ResultCard(title: "结果", value: output) }
        }
    }
}

private struct DeviceTools: View {
    @State private var password = ""
    @State private var length = 16.0
    @State private var upper = true
    @State private var lower = true
    @State private var digits = true
    @State private var symbols = true

    var body: some View {
        ScrollView {
            SectionHeader("设备信息")
            ResultCard(value: UtilityTools.deviceInfo())
            SectionHeader("密码生成")
            MiuixCard {
                Text("长度: \(Int(length))").font(.caption)
                Slider(value: $length, in: 4...64, step: 1)
                MiuixToggleRow(title: "大写字母", value: $upper)
                MiuixToggleRow(title: "小写字母", value: $lower)
                MiuixToggleRow(title: "数字", value: $digits)
                MiuixToggleRow(title: "特殊符号", value: $symbols)
                HStack {
                    MiuixButton(title: "生成密码") {
                        password = (try? UtilityTools.randomPassword(length: Int(length),
                            upper: upper, lower: lower, digits: digits, symbols: symbols)) ?? "生成失败"
                    }
                    MiuixButton(title: "生成 UUID", primary: false) { password = UUID().uuidString }
                }
            }
            if !password.isEmpty { ResultCard(title: "结果", value: password) }
        }
    }
}

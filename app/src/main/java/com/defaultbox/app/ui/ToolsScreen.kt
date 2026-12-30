package com.defaultbox.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.defaultbox.app.data.Prefs
import com.defaultbox.app.data.SnackbarBus
import com.defaultbox.app.data.UtilityTools
import kotlinx.coroutines.launch
import top.yukonga.miuix.kmp.basic.Button
import top.yukonga.miuix.kmp.basic.Checkbox
import top.yukonga.miuix.kmp.basic.ColorPalette
import top.yukonga.miuix.kmp.basic.ColorPicker
import top.yukonga.miuix.kmp.basic.DropdownEntry
import top.yukonga.miuix.kmp.basic.DropdownItem
import top.yukonga.miuix.kmp.basic.HorizontalDivider
import top.yukonga.miuix.kmp.basic.LinearProgressIndicator
import top.yukonga.miuix.kmp.basic.NumberPicker
import top.yukonga.miuix.kmp.menu.OverlayDropdownMenu
import top.yukonga.miuix.kmp.basic.Slider
import top.yukonga.miuix.kmp.basic.SmallTitle
import top.yukonga.miuix.kmp.basic.Switch
import top.yukonga.miuix.kmp.basic.TabRow
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.basic.TextField
import top.yukonga.miuix.kmp.preference.SwitchPreference

private val TOOL_TABS = listOf("编码转换", "文本工具", "时间", "颜色", "网络", "设备")

@Composable
fun ToolsScreen(prefs: Prefs) {
    var tab by remember { mutableStateOf(0) }
    val scope = rememberCoroutineScope()

    Column(Modifier.fillMaxSize()) {
        TabRow(
            tabs = TOOL_TABS,
            selectedTabIndex = tab,
            onTabSelected = { tab = it },
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp),
        )
        HorizontalDivider()
        when (tab) {
            0 -> EncodingTools()
            1 -> TextTools()
            2 -> TimeTools(scope)
            3 -> ColorTools()
            4 -> NetworkTools(scope)
            5 -> DeviceTools()
        }
    }
}

@Composable
private fun ToolInput(label: String, value: String, onValueChange: (String) -> Unit) {
    TextField(
        value = value,
        onValueChange = onValueChange,
        label = label,
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
    )
}

@Composable
private fun EncodingTools() {
    var input by remember { mutableStateOf("Default Box 免费 AI 工具箱") }
    var output by remember { mutableStateOf("") }
    var mode by remember { mutableStateOf(0) }
    val modes = listOf("Base64 编码", "Base64 解码", "URL 编码", "URL 解码", "HEX 编码", "HEX 解码", "Unicode 转义", "Unicode 反转义")

    LazyColumn(Modifier.fillMaxSize()) {
        item {
            SectionHeader("编码 / 解码")
            OverlayDropdownMenu(
                title = "转换模式",
                entries = listOf(
                    DropdownEntry(modes.mapIndexed { idx, m ->
                        DropdownItem(text = m, selected = idx == mode, onClick = { mode = idx })
                    })
                ),
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
            )
            Spacer(Modifier.height(8.dp))
            ToolInput("输入内容", input) { input = it }
            Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp)) {
                Button(onClick = {
                    output = runCatching {
                        when (mode) {
                            0 -> UtilityTools.base64Encode(input)
                            1 -> UtilityTools.base64Decode(input)
                            2 -> UtilityTools.urlEncode(input)
                            3 -> UtilityTools.urlDecode(input)
                            4 -> UtilityTools.hexEncode(input)
                            5 -> UtilityTools.hexDecode(input)
                            6 -> UtilityTools.unicodeEscape(input)
                            else -> UtilityTools.unicodeUnescape(input)
                        }
                    }.getOrElse { "转换失败：${it.message}" }
                }) { Text("立即转换") }
                Spacer(Modifier.width(8.dp))
                TextButton(text = "结果填入输入", onClick = { if (output.isNotBlank()) input = output })
                Spacer(Modifier.width(8.dp))
                TextButton(text = "清空", onClick = { input = ""; output = "" })
            }
            if (output.isNotEmpty()) ResultCard(title = "转换结果", value = output)
        }
    }
}

@Composable
private fun TextTools() {
    var input by remember { mutableStateOf("") }
    var result by remember { mutableStateOf("") }
    var pattern by remember { mutableStateOf("\\d+") }
    var flags by remember { mutableStateOf("") }
    var jsonIndent by remember { mutableStateOf(2) }
    var jsonText by remember { mutableStateOf("{\"name\":\"Default Box\",\"free\":true}") }
    var jsonResult by remember { mutableStateOf("") }

    LazyColumn(Modifier.fillMaxSize()) {
        item {
            SectionHeader("文本统计 / 哈希")
            ToolInput("待分析文本", input) { input = it }
            Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp)) {
                Button(onClick = { result = UtilityTools.textStats(input) }) { Text("统计") }
                Spacer(Modifier.width(8.dp))
                TextButton(text = "复制结果", onClick = {
                    SnackbarBus.show(if (result.isNotBlank()) "结果已生成（可在组件页体验剪贴板）" else "请先统计")
                })
            }
            if (result.isNotBlank()) ResultCard(title = "统计结果", value = result)

            SectionHeader("正则表达式")
            ToolInput("文本", input) { input = it }
            ToolInput("正则表达式", pattern) { pattern = it }
            Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp)) {
                listOf("i", "m", "s").forEach { f ->
                    Checkbox(checked = f in flags, onCheckedChange = { on ->
                        flags = if (on) flags + f else flags.replace(f, "")
                    })
                    Text(f, fontSize = 13.sp, modifier = Modifier.padding(end = 12.dp))
                }
                Spacer(Modifier.weight(1f))
                Button(onClick = {
                    result = runCatching { UtilityTools.regexMatch(input, pattern, flags) }
                        .getOrElse { "正则错误：${it.message}" }
                }) { Text("匹配") }
            }
            if (result.isNotBlank()) ResultCard(title = "匹配结果", value = result)

            SectionHeader("JSON 格式化")
            ToolInput("JSON 文本", jsonText) { jsonText = it }
            Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp)) {
                Text("缩进", fontSize = 13.sp, modifier = Modifier.align(Alignment.CenterVertically))
                NumberPicker(value = jsonIndent, onValueChange = { jsonIndent = it }, range = 0..8)
                Spacer(Modifier.width(12.dp))
                Button(onClick = {
                    jsonResult = runCatching { UtilityTools.jsonPretty(jsonText, jsonIndent) }
                        .getOrElse { "解析失败：${it.message}" }
                }) { Text("美化") }
                Spacer(Modifier.width(8.dp))
                TextButton(text = "压缩", onClick = {
                    jsonResult = runCatching { UtilityTools.jsonCompact(jsonText) }
                        .getOrElse { "解析失败：${it.message}" }
                })
            }
            if (jsonResult.isNotBlank()) ResultCard(title = "JSON 结果", value = jsonResult)
        }
    }
}

@Composable
private fun TimeTools(scope: kotlinx.coroutines.CoroutineScope) {
    var ts by remember { mutableStateOf(UtilityTools.timestampNow().toString()) }
    var unit by remember { mutableStateOf("自动") }
    var result by remember { mutableStateOf(UtilityTools.formatTimestamp(UtilityTools.timestampNow())) }
    var progress by remember { mutableStateOf(false) }

    LazyColumn(Modifier.fillMaxSize()) {
        item {
            SectionHeader("时间戳转换")
            ToolInput("Unix 时间戳或 yyyy-MM-dd HH:mm:ss", ts) { ts = it }
            OverlayDropdownMenu(
                title = "单位",
                entries = listOf(
                    DropdownEntry(listOf("自动", "ms", "s", "us", "ns").map {
                        DropdownItem(text = it, selected = it == unit, onClick = { unit = it })
                    })
                ),
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
            )
            Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp)) {
                Button(onClick = {
                    result = runCatching {
                        UtilityTools.formatTimestamp(ts.toLongOrNull() ?: 0L, when (unit) {
                            "ms" -> "ms"; "s" -> "s"; "us" -> "us"; "ns" -> "ns"; else -> "auto"
                        })
                    }.getOrElse { "解析失败：${it.message}" }
                }) { Text("格式化") }
                Spacer(Modifier.width(8.dp))
                Button(onClick = {
                    result = runCatching { "解析结果（毫秒）: ${UtilityTools.parseTime(ts)}" }
                        .getOrElse { "解析失败：${it.message}" }
                }) { Text("解析时间") }
                Spacer(Modifier.width(8.dp))
                TextButton(text = "当前时间", onClick = {
                    ts = UtilityTools.timestampNow().toString()
                    result = UtilityTools.formatTimestamp(UtilityTools.timestampNow())
                })
            }
            if (progress) {
                LinearProgressIndicator(modifier = Modifier.fillMaxWidth().padding(16.dp))
            }
            ResultCard(title = "转换结果", value = result)
        }
    }
}

@Composable
private fun ColorTools() {
    var hex by remember { mutableStateOf("#6655CC") }
    var color by remember { mutableStateOf(Color(0xFF6655CC)) }
    var r by remember { mutableStateOf(102) }
    var g by remember { mutableStateOf(85) }
    var b by remember { mutableStateOf(204) }
    var showPalette by remember { mutableStateOf(false) }

    LazyColumn(Modifier.fillMaxSize()) {
        item {
            SectionHeader("颜色转换与拾取")
            ToolInput("HEX 颜色（如 #6655CC）", hex) { v ->
                hex = v
                runCatching {
                    val (rr, gg, bb) = UtilityTools.hexToRgb(v)
                    r = rr; g = gg; b = bb
                    color = Color(rr, gg, bb)
                }
            }
            Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp)) {
                Button(onClick = {
                    runCatching {
                        val (rr, gg, bb) = UtilityTools.hexToRgb(hex)
                        r = rr; g = gg; b = bb
                        color = Color(rr, gg, bb)
                    }.onFailure { SnackbarBus.show("颜色格式无效") }
                }) { Text("解析 HEX") }
                Spacer(Modifier.width(8.dp))
                TextButton(text = "色板", onClick = { showPalette = true })
            }
            Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp)) {
                Text("RGB: $r, $g, $b   →   ${UtilityTools.rgbToHex(r, g, b)}", fontWeight = FontWeight.Medium)
                val (h, s, l) = UtilityTools.rgbToHsl(r, g, b)
                Text("HSL: ${"%.1f".format(h)}°, ${"%.1f".format(s * 100)}%, ${"%.1f".format(l * 100)}%", fontSize = 13.sp)
                Spacer(Modifier.height(8.dp))
                Text("R ($r)", fontSize = 12.sp)
                Slider(value = r.toFloat(), onValueChange = {
                    r = it.toInt(); hex = UtilityTools.rgbToHex(r, g, b); color = Color(r, g, b)
                }, valueRange = 0f..255f)
                Text("G ($g)", fontSize = 12.sp)
                Slider(value = g.toFloat(), onValueChange = {
                    g = it.toInt(); hex = UtilityTools.rgbToHex(r, g, b); color = Color(r, g, b)
                }, valueRange = 0f..255f)
                Text("B ($b)", fontSize = 12.sp)
                Slider(value = b.toFloat(), onValueChange = {
                    b = it.toInt(); hex = UtilityTools.rgbToHex(r, g, b); color = Color(r, g, b)
                }, valueRange = 0f..255f)
                Spacer(Modifier.height(8.dp))
                Spacer(Modifier.fillMaxWidth().height(36.dp).background(color, androidx.compose.ui.graphics.RectangleShape))
                Spacer(Modifier.height(12.dp))
                ColorPicker(color = color, onColorChanged = { c ->
                    color = c
                    r = (c.red * 255).toInt()
                    g = (c.green * 255).toInt()
                    b = (c.blue * 255).toInt()
                    hex = UtilityTools.rgbToHex(r, g, b)
                })
                if (showPalette) {
                    Spacer(Modifier.height(12.dp))
                    ColorPalette(color = color, onColorChanged = { c ->
                        color = c
                        hex = "#%02X%02X%02X".format((c.red * 255).toInt(), (c.green * 255).toInt(), (c.blue * 255).toInt())
                    })
                    TextButton(text = "收起色板", onClick = { showPalette = false })
                }
            }
        }
    }
}

@Composable
private fun NetworkTools(scope: kotlinx.coroutines.CoroutineScope) {
    var host by remember { mutableStateOf("api.deepseek.com") }
    var url by remember { mutableStateOf("https://text.pollinations.ai/openai") }
    var method by remember { mutableStateOf("GET") }
    var body by remember { mutableStateOf("") }
    var output by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }

    LazyColumn(Modifier.fillMaxSize()) {
        item {
            SectionHeader("URL 解析")
            ToolInput("URL", url) { url = it }
            Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
                Button(onClick = {
                    output = runCatching { UtilityTools.parseUrl(url) }.getOrElse { "解析失败：${it.message}" }
                }) { Text("解析 URL") }
            }
            if (output.isNotBlank()) ResultCard(title = "URL 信息", value = output)

            SectionHeader("DNS 解析")
            ToolInput("域名或 IP", host) { host = it }
            Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
                Button(onClick = {
                    busy = true
                    scope.launch {
                        output = runCatching { UtilityTools.resolveHost(host) }.getOrElse { "解析失败：${it.message}" }
                        busy = false
                    }
                }, enabled = !busy) { Text(if (busy) "查询中…" else "DNS 查询") }
            }
            if (output.isNotBlank()) ResultCard(title = "DNS 结果", value = output)

            SectionHeader("HTTP 请求探测")
            ToolInput("请求地址", url) { url = it }
            Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp)) {
                Switch(checked = method == "POST", onCheckedChange = { method = if (it) "POST" else "GET" })
                Spacer(Modifier.width(8.dp))
                Text("POST 请求", fontSize = 13.sp, modifier = Modifier.align(Alignment.CenterVertically))
                Spacer(Modifier.width(12.dp))
                Button(onClick = {
                    busy = true
                    scope.launch {
                        output = runCatching {
                            val res = UtilityTools.httpProbe(url, method, body)
                            "状态: ${res.status} · 耗时 ${res.latencyMs} ms\n类型: ${res.contentType}\n最终地址: ${res.url}\n\n响应片段:\n${res.bodyPreview}"
                        }.getOrElse { "请求失败：${it.message}" }
                        busy = false
                    }
                }, enabled = !busy) { Text(if (busy) "请求中…" else "发送 $method") }
            }
            if (method == "POST") ToolInput("JSON Body", body) { body = it }
            if (output.isNotBlank()) ResultCard(title = "响应", value = output)
        }
    }
}

@Composable
private fun DeviceTools() {
    var info by remember { mutableStateOf(UtilityTools.deviceInfo()) }
    var pwdLen by remember { mutableStateOf(16) }
    var upper by remember { mutableStateOf(true) }
    var lower by remember { mutableStateOf(true) }
    var digits by remember { mutableStateOf(true) }
    var symbols by remember { mutableStateOf(true) }
    var password by remember { mutableStateOf("") }

    LazyColumn(Modifier.fillMaxSize()) {
        item {
            SectionHeader("设备信息")
            ResultCard(value = info)
            SectionHeader("密码生成")
            Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
                Text("长度: $pwdLen", fontSize = 13.sp)
                NumberPicker(value = pwdLen, onValueChange = { pwdLen = it }, range = 4..64)
                SwitchPreference(checked = upper, onCheckedChange = { upper = it }, title = "大写字母")
                SwitchPreference(checked = lower, onCheckedChange = { lower = it }, title = "小写字母")
                SwitchPreference(checked = digits, onCheckedChange = { digits = it }, title = "数字")
                SwitchPreference(checked = symbols, onCheckedChange = { symbols = it }, title = "特殊符号")
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(onClick = {
                        password = runCatching { UtilityTools.randomPassword(pwdLen, upper, lower, digits, symbols) }
                            .getOrElse { "生成失败：${it.message}" }
                    }) { Text("生成密码") }
                    TextButton(text = "生成 UUID", onClick = { password = UtilityTools.randomUuid() })
                }
                Spacer(Modifier.height(6.dp))
                if (password.isNotBlank()) ResultCard(title = "结果", value = password)
            }
        }
    }
}

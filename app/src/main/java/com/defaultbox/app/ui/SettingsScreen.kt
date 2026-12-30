package com.defaultbox.app.ui

import android.content.Intent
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
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.defaultbox.app.data.Prefs
import com.defaultbox.app.data.SnackbarBus
import top.yukonga.miuix.kmp.basic.Button
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.DropdownEntry
import top.yukonga.miuix.kmp.basic.DropdownItem
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.basic.TopAppBar
import top.yukonga.miuix.kmp.basic.TooltipBox
import top.yukonga.miuix.kmp.basic.rememberTooltipState
import top.yukonga.miuix.kmp.overlay.OverlayDialog
import top.yukonga.miuix.kmp.preference.ArrowPreference
import top.yukonga.miuix.kmp.preference.CheckboxPreference
import top.yukonga.miuix.kmp.preference.OverlayDropdownPreference
import top.yukonga.miuix.kmp.preference.OverlaySpinnerPreference
import top.yukonga.miuix.kmp.preference.RangeSliderPreference
import top.yukonga.miuix.kmp.preference.SliderPreference
import top.yukonga.miuix.kmp.preference.SwitchPreference
import top.yukonga.miuix.kmp.preference.TextFieldPreference
import top.yukonga.miuix.kmp.preference.WindowDropdownPreference

@Composable
fun SettingsScreen(
    prefs: Prefs,
    onBack: () -> Unit,
    onColorModeChange: (String) -> Unit,
) {
    val context = LocalContext.current
    var showClearDialog by remember { mutableStateOf(false) }
    var showAbout by remember { mutableStateOf(false) }
    var fontScale by remember { mutableStateOf(1.0f..1.0f) }
    val promptState = rememberTextFieldState(prefs.systemPrompt)

    Scaffold(
        topBar = {
            TopAppBar(
                title = "设置",
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.Rounded.ArrowBack, contentDescription = "返回")
                    }
                },
            )
        },
    ) { padding ->
        LazyColumn(
            Modifier.fillMaxSize().padding(padding),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            item {
                SectionHeader("外观")
                Card(Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
                    OverlayDropdownPreference(
                        title = "主题模式",
                        summary = "跟随系统 / 浅色 / 深色",
                        entries = listOf(
                            DropdownEntry(
                                listOf("System", "Light", "Dark").map { m ->
                                    DropdownItem(
                                        text = when (m) {
                                            "System" -> "跟随系统"
                                            "Light" -> "浅色"
                                            else -> "深色"
                                        },
                                        selected = m == prefs.colorMode,
                                        onClick = {
                                            onColorModeChange(m)
                                            SnackbarBus.show("主题已切换")
                                        },
                                    )
                                }
                            )
                        ),
                    )
                    SwitchPreference(
                        checked = prefs.glassMode,
                        onCheckedChange = {
                            prefs.glassMode = it
                            val hint = if (it) "已开启（组件页可体验）" else "已关闭"
                            SnackbarBus.show("玻璃模式$hint")
                        },
                        title = "玻璃材质模式",
                        summary = "在组件展示页启用 MIUIX Glass 扩展组件",
                    )
                }
            }
            item {
                SectionHeader("AI 推理")
                Card(Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
                    SwitchPreference(
                        checked = prefs.streamResponse,
                        onCheckedChange = { prefs.streamResponse = it },
                        title = "流式输出",
                        summary = "逐字显示模型回复",
                    )
                    SliderPreference(
                        value = prefs.temperature,
                        onValueChange = { prefs.temperature = it },
                        title = "Temperature",
                        summary = "越高回答越有创造性",
                        valueRange = 0f..2f,
                        valueText = "%.2f".format(prefs.temperature),
                    )
                    SliderPreference(
                        value = prefs.maxTokens.toFloat(),
                        onValueChange = { prefs.maxTokens = it.toInt() },
                        title = "最大输出 Token",
                        valueRange = 128f..8192f,
                        valueText = "${prefs.maxTokens}",
                    )
                    OverlaySpinnerPreference(
                        title = "请求超时",
                        entries = listOf(
                            DropdownEntry(
                                listOf(30, 60, 120, 180).map { s ->
                                    DropdownItem(
                                        text = "$s 秒",
                                        selected = s == prefs.timeoutSeconds,
                                        onClick = { prefs.timeoutSeconds = s },
                                    )
                                }
                            )
                        ),
                        dialogButtonString = "确定",
                    )
                    TextFieldPreference(
                        state = promptState,
                        title = "系统提示词",
                        placeholder = "输入自定义 System Prompt",
                    )
                    Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp)) {
                        TextButton(text = "保存提示词", onClick = {
                            prefs.systemPrompt = promptState.text.toString()
                            SnackbarBus.show("系统提示词已保存")
                        })
                        Spacer(Modifier.width(8.dp))
                        TextButton(text = "恢复默认", onClick = {
                            prefs.systemPrompt = "你是 Default Box 中的智能助手，请用简洁清晰的中文回答。"
                            SnackbarBus.show("已恢复默认提示词")
                        })
                    }
                }
            }
            item {
                SectionHeader("偏好扩展")
                Card(Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
                    CheckboxPreference(
                        title = "允许外部应用分享文本到 Default Box",
                        summary = "接收 ACTION_SEND 文本并填入对话框",
                        checked = true,
                        onCheckedChange = { SnackbarBus.show("需在系统设置中管理分享权限") },
                    )
                    RangeSliderPreference(
                        value = fontScale,
                        onValueChange = { fontScale = it },
                        title = "显示比例（演示）",
                        valueRange = 0.75f..1.5f,
                        valueText = "%.2fx - %.2fx".format(fontScale.start, fontScale.endInclusive),
                    )
                    WindowDropdownPreference(
                        title = "默认文件视图",
                        entries = listOf(
                            DropdownEntry(
                                listOf("网格", "列表", "自动").map { v ->
                                    DropdownItem(text = v, onClick = { SnackbarBus.show("已选择：$v") })
                                }
                            )
                        ),
                    )
                    ArrowPreference(
                        title = "MIUIX 组件展示",
                        summary = "浏览本应用集成的全部 MIUIX 组件与扩展",
                        onClick = { onBack() },
                    )
                }
            }
            item {
                SectionHeader("数据与关于")
                Card(Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
                    ArrowPreference(
                        title = "关于 Default Box",
                        summary = "版本 1.0.0 · MIUIX 0.9.5-rc08",
                        onClick = { showAbout = true },
                    )
                    ArrowPreference(
                        title = "开源仓库",
                        summary = "github.com/Defaultuesr/Default-Box",
                        onClick = {
                            runCatching {
                                context.startActivity(Intent(Intent.ACTION_VIEW, android.net.Uri.parse("https://github.com/Defaultuesr/Default-Box")))
                            }.onFailure { SnackbarBus.show("无法打开浏览器") }
                        },
                    )
                    ArrowPreference(
                        title = "清空所有本地数据",
                        summary = "删除对话记录、API Key、自定义模型与目录授权",
                        onClick = { showClearDialog = true },
                    )
                }
                Row(Modifier.fillMaxWidth().padding(16.dp)) {
                    TooltipBox(
                        text = "所有 Key 仅保存在本机 SharedPreferences 中",
                        state = rememberTooltipState(),
                    ) {
                        TextButton(text = "隐私说明", onClick = {})
                    }
                }
                Spacer(Modifier.height(24.dp))
            }
        }
    }

    OverlayDialog(
        show = showClearDialog,
        title = "清空所有数据",
        summary = "此操作不可撤销，确定继续吗？",
        onDismissRequest = { showClearDialog = false },
    ) {
        Row(Modifier.fillMaxWidth().padding(16.dp), horizontalArrangement = Arrangement.End) {
            TextButton(text = "取消", onClick = { showClearDialog = false })
            Spacer(Modifier.width(8.dp))
            Button(onClick = {
                context.getSharedPreferences("default_box_prefs", android.content.Context.MODE_PRIVATE)
                    .edit().clear().apply()
                SnackbarBus.show("已清空本地数据，请重启应用")
                showClearDialog = false
            }) { Text("确定清空") }
        }
    }

    OverlayDialog(
        show = showAbout,
        title = "Default Box",
        summary = "安卓端免费 AI 与全能工具箱\n基于 Kotlin + Jetpack Compose + MIUIX 构建\n支持 14 家免费/开放 AI 与任意自定义 OpenAI 兼容接口、本地文件访问与工具集合。",
        onDismissRequest = { showAbout = false },
    ) {
        Row(Modifier.fillMaxWidth().padding(16.dp), horizontalArrangement = Arrangement.End) {
            TextButton(text = "关闭", onClick = { showAbout = false })
        }
    }
}

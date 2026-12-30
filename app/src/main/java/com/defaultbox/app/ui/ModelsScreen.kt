package com.defaultbox.app.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.defaultbox.app.data.AiClient
import com.defaultbox.app.data.AiProvider
import com.defaultbox.app.data.Prefs
import com.defaultbox.app.data.SnackbarBus
import kotlinx.coroutines.launch
import top.yukonga.miuix.kmp.basic.Button
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.Checkbox
import top.yukonga.miuix.kmp.basic.DropdownEntry
import top.yukonga.miuix.kmp.basic.DropdownItem
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.ProgressIndicatorDefaults
import top.yukonga.miuix.kmp.basic.SearchBar
import top.yukonga.miuix.kmp.basic.SmallTitle
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.basic.TextField
import top.yukonga.miuix.kmp.basic.TabRow
import top.yukonga.miuix.kmp.preference.OverlayDropdownPreference
import top.yukonga.miuix.kmp.preference.SwitchPreference
import top.yukonga.miuix.kmp.preference.TextFieldPreference
import top.yukonga.miuix.kmp.window.WindowDialog
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*

@Composable
fun ModelsScreen(prefs: Prefs, onOpenChat: () -> Unit) {
    val scope = rememberCoroutineScope()
    val providers = prefs.allProviders()
    var tab by remember { mutableStateOf(0) }
    var query by remember { mutableStateOf("") }
    var expanded by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf<AiProvider?>(null) }
    var showEditor by remember { mutableStateOf(false) }
    var deleting by remember { mutableStateOf<AiProvider?>(null) }
    var testing by remember { mutableStateOf(false) }
    var selectedId by remember { mutableStateOf(prefs.selectedProviderId) }
    val selected = providers.firstOrNull { it.id == selectedId } ?: providers.first()

    val filtered = providers.filter { p ->
        (if (tab == 0) !p.custom else p.custom) &&
            (query.isBlank() || p.name.contains(query, true) || p.vendor.contains(query, true) ||
                p.note.contains(query, true) || p.defaultModel.contains(query, true))
    }

    Column(Modifier.fillMaxSize()) {
        SearchBar(
            inputField = {
                TextField(
                    value = query,
                    onValueChange = { query = it },
                    modifier = Modifier.fillMaxWidth(),
                    label = "搜索提供商 / 模型",
                )
            },
            onExpandedChange = { expanded = it },
            expanded = expanded,
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp),
            content = {},
        )
        TabRow(
            tabs = listOf("内置免费 AI (${providers.count { !it.custom }})", "自定义 AI (${providers.count { it.custom }})"),
            selectedTabIndex = tab,
            onTabSelected = { tab = it },
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp),
        )
        Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp)) {
            TextButton(
                text = "+ 添加自定义 AI",
                onClick = { editing = null; showEditor = true },
            )
            Spacer(Modifier.weight(1f))
            if (selected.custom) {
                TextButton(text = "删除所选", onClick = { deleting = selected })
            }
        }

        LazyColumn(
            Modifier.weight(1f).fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(12.dp, 4.dp, 12.dp, 24.dp),
        ) {
            items(filtered, key = { it.id }) { p ->
                val isSelected = p.id == selectedId
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    onClick = {
                        selectedId = p.id
                        prefs.selectedProviderId = p.id
                    },
                ) {
                    Column(Modifier.padding(14.dp)) {
                        Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                            Text(
                                "${p.name}  ",
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.weight(1f),
                            )
                            if (isSelected) {
                                Text("当前使用", fontSize = 12.sp, fontWeight = FontWeight.Medium)
                            }
                        }
                        Text("${p.vendor} · ${p.defaultModel}", fontSize = 12.sp)
                        Spacer(Modifier.height(4.dp))
                        Text(p.note, fontSize = 12.sp)
                        Text(p.baseUrl, fontSize = 11.sp)
                        if (isSelected) {
                            Spacer(Modifier.height(10.dp))
                            HorizontalDividerCompat()
                            Spacer(Modifier.height(6.dp))
                            val model = prefs.getModel(p.id, p.defaultModel)
                            OverlayDropdownPreference(
                                title = "模型",
                                entries = listOf(
                                    DropdownEntry(
                                        (p.models + model).distinct().map { m ->
                                            DropdownItem(
                                                text = m,
                                                selected = m == model,
                                                onClick = { prefs.setModel(p.id, m) },
                                            )
                                        }
                                    )
                                ),
                            )
                            ApiKeyRow(prefs = prefs, provider = p)
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(
                                    onClick = {
                                        testing = true
                                        scope.launch {
                                            val key = prefs.getApiKey(p.id)
                                            val m = prefs.getModel(p.id, p.defaultModel)
                                            runCatching {
                                                val reply = AiClient.testConnection(p, key, m, prefs)
                                                SnackbarBus.show("连接成功：${reply.take(80)}")
                                            }.onFailure {
                                                SnackbarBus.show("连接失败：${it.message?.take(160)}")
                                            }
                                            testing = false
                                        }
                                    },
                                    enabled = !testing,
                                ) {
                                    Text(if (testing) "测试中…" else "测试连接")
                                }
                                if (p.custom) {
                                    TextButton(text = "编辑", onClick = { editing = p; showEditor = true })
                                }
                                TextButton(text = "去对话", onClick = onOpenChat)
                            }
                        }
                    }
                }
            }
            item {
                Spacer(Modifier.height(12.dp))
                SmallTitle("推理参数", modifier = Modifier.padding(horizontal = 4.dp))
                Card(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(horizontal = 12.dp, vertical = 4.dp)) {
                        SwitchPreference(
                            checked = prefs.streamResponse,
                            onCheckedChange = { prefs.streamResponse = it },
                            title = "流式输出",
                            summary = "逐字显示生成内容",
                        )
                        top.yukonga.miuix.kmp.preference.SliderPreference(
                            value = prefs.temperature,
                            onValueChange = { prefs.temperature = it },
                            title = " Temperature（创造性）",
                            valueRange = 0f..2f,
                            valueText = "%.2f".format(prefs.temperature),
                        )
                        top.yukonga.miuix.kmp.preference.SliderPreference(
                            value = prefs.maxTokens.toFloat(),
                            onValueChange = { prefs.maxTokens = it.toInt() },
                            title = "最大输出 Token",
                            valueRange = 128f..8192f,
                            valueText = "${prefs.maxTokens}",
                        )
                    }
                }
            }
        }
    }

    if (showEditor) {
        CustomProviderEditor(
            prefs = prefs,
            existing = editing,
            onDismiss = { showEditor = false },
            onSave = { p ->
                val list = prefs.customProviders().toMutableList()
                val idx = list.indexOfFirst { it.id == p.id }
                if (idx >= 0) list[idx] = p else list.add(p)
                prefs.saveCustomProviders(list)
                prefs.selectedProviderId = p.id
                selectedId = p.id
                showEditor = false
                SnackbarBus.show("已保存自定义 AI：${p.name}")
            },
        )
    }

    WindowDialog(
        show = deleting != null,
        title = "删除自定义 AI",
        summary = "确定删除「${deleting?.name}」吗？其 API Key 仍会保留在设置中。",
        onDismissRequest = { deleting = null },
    ) {
        Row(Modifier.fillMaxWidth().padding(16.dp), horizontalArrangement = Arrangement.End) {
            TextButton(text = "取消", onClick = { deleting = null })
            Spacer(Modifier.width(8.dp))
            Button(onClick = {
                deleting?.let { p ->
                    prefs.saveCustomProviders(prefs.customProviders().filter { it.id != p.id })
                    if (selectedId == p.id) selectedId = prefs.allProviders().first().id
                    SnackbarBus.show("已删除 ${p.name}")
                }
                deleting = null
            }) { Text("删除") }
        }
    }
}

@Composable
private fun HorizontalDividerCompat() {
    top.yukonga.miuix.kmp.basic.HorizontalDivider()
}

@Composable
private fun ApiKeyRow(prefs: Prefs, provider: AiProvider) {
    var key by remember(provider.id) { mutableStateOf(prefs.getApiKey(provider.id)) }
    Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
        TextField(
            value = key,
            onValueChange = {
                key = it
                prefs.setApiKey(provider.id, it)
            },
            modifier = Modifier.weight(1f),
            label = "API Key（本地保存）",
            singleLine = true,
        )
    }
}

@Composable
private fun CustomProviderEditor(
    prefs: Prefs,
    existing: AiProvider?,
    onDismiss: () -> Unit,
    onSave: (AiProvider) -> Unit,
) {
    var name by remember { mutableStateOf(existing?.name ?: "") }
    var vendor by remember { mutableStateOf(existing?.vendor ?: "自定义") }
    var baseUrl by remember { mutableStateOf(existing?.baseUrl ?: "https://api.example.com/v1") }
    var model by remember { mutableStateOf(existing?.defaultModel ?: "") }
    var apiKey by remember { mutableStateOf(existing?.let { "" }) }
    var requiresKey by remember { mutableStateOf(existing?.requiresKey ?: true) }
    var note by remember { mutableStateOf(existing?.note ?: "OpenAI 兼容接口") }

    top.yukonga.miuix.kmp.overlay.OverlayDialog(
        show = true,
        title = if (existing == null) "添加自定义 AI" else "编辑自定义 AI",
        summary = "支持任何 OpenAI Chat Completions 兼容服务（本地 Ollama、自建中转、各类 API 等）",
        onDismissRequest = onDismiss,
    ) {
        Column(
            Modifier.fillMaxWidth().heightIn(max = 520.dp).padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            TextField(value = name, onValueChange = { name = it }, label = "显示名称 *", modifier = Modifier.fillMaxWidth())
            TextField(value = vendor, onValueChange = { vendor = it }, label = "厂商 / 分组", modifier = Modifier.fillMaxWidth())
            TextField(value = baseUrl, onValueChange = { baseUrl = it }, label = "Base URL *（如 https://xxx/v1）", modifier = Modifier.fillMaxWidth())
            TextField(value = model, onValueChange = { model = it }, label = "模型名称 *", modifier = Modifier.fillMaxWidth())
            TextField(value = apiKey ?: "", onValueChange = { apiKey = it }, label = "API Key", modifier = Modifier.fillMaxWidth())
            TextField(value = note, onValueChange = { note = it }, label = "备注", modifier = Modifier.fillMaxWidth())
            Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                Checkbox(checked = requiresKey, onCheckedChange = { requiresKey = it })
                Spacer(Modifier.width(8.dp))
                Text("需要 API Key", fontSize = 13.sp)
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                TextButton(text = "取消", onClick = onDismiss)
                Spacer(Modifier.width(8.dp))
                Button(onClick = {
                    if (name.isBlank() || baseUrl.isBlank() || model.isBlank()) {
                        SnackbarBus.show("请填写名称、Base URL 和模型名称")
                        return@Button
                    }
                    val p = AiProvider(
                        id = existing?.id ?: "custom_${System.currentTimeMillis()}",
                        name = name.trim(),
                        vendor = vendor.trim().ifBlank { "自定义" },
                        baseUrl = baseUrl.trim(),
                        defaultModel = model.trim(),
                        models = listOf(model.trim()),
                        apiKeyUrl = existing?.apiKeyUrl ?: "",
                        requiresKey = requiresKey,
                        note = note.trim(),
                        custom = true,
                        headers = existing?.headers ?: emptyMap(),
                    )
                    if (!apiKey.isNullOrBlank()) prefs.setApiKey(p.id, apiKey!!)
                    onSave(p)
                }) { Text("保存") }
            }
        }
    }
}

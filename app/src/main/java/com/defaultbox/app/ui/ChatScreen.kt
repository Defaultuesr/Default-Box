package com.defaultbox.app.ui

import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.defaultbox.app.data.AiClient
import com.defaultbox.app.data.AttachedFile
import com.defaultbox.app.data.ChatMessage
import com.defaultbox.app.data.ChatScreenEventBus
import com.defaultbox.app.data.FileAttachBus
import com.defaultbox.app.data.FileTools
import com.defaultbox.app.data.Prefs
import com.defaultbox.app.data.SnackbarBus
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import top.yukonga.miuix.kmp.basic.Button
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.Checkbox
import top.yukonga.miuix.kmp.basic.CircularProgressIndicator
import top.yukonga.miuix.kmp.basic.DropdownEntry
import top.yukonga.miuix.kmp.basic.DropdownItem
import top.yukonga.miuix.kmp.basic.HorizontalDivider
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.SmallTitle
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.basic.TextField
import top.yukonga.miuix.kmp.overlay.OverlayBottomSheet as OverlaySheet
import top.yukonga.miuix.kmp.overlay.OverlayDialog
import top.yukonga.miuix.kmp.preference.RadioButtonPreference
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*

@Composable
fun ChatScreen(prefs: Prefs, initialSharedText: String? = null) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val clipboard = LocalClipboardManager.current
    val messages = remember { mutableStateListOf<ChatMessage>().apply { addAll(prefs.loadChat()) } }
    var input by remember { mutableStateOf("") }
    var providerId by remember { mutableStateOf(prefs.selectedProviderId) }
    var generating by remember { mutableStateOf(false) }
    var showProviderSheet by remember { mutableStateOf(false) }
    var showClearDialog by remember { mutableStateOf(false) }
    var attachment by remember { mutableStateOf<AttachedFile?>(null) }
    var job by remember { mutableStateOf<Job?>(null) }
    val listState = rememberLazyListState()
    val providers = remember(prefs.customProvidersJson) { prefs.allProviders() }
    val provider = providers.firstOrNull { it.id == providerId } ?: providers.first()
    var model by remember(provider.id) { mutableStateOf(prefs.getModel(provider.id, provider.defaultModel)) }

    val attachLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        val (name, size) = FileTools.queryNameAndSize(context, uri)
        val mime = context.contentResolver.getType(uri) ?: "application/octet-stream"
        val text = if (FileTools.isLikelyText(mime, name)) FileTools.readText(context, uri) else null
        val image = if (FileTools.isImage(mime, name)) FileTools.imageToDataUrl(context, uri) else null
        attachment = AttachedFile(name, mime, text, image, size)
        SnackbarBus.show("已附加文件：$name")
    }

    val exportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/markdown")) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        val md = buildString {
            append("# Default Box 对话记录\n\n")
            append("模型：${provider.name} / $model\n\n")
            messages.forEach { m ->
                append("## ${when (m.role) { "user" -> "用户"; "assistant" -> "助手"; else -> "系统" }}\n\n")
                append(m.content).append("\n\n---\n\n")
            }
        }
        runCatching {
            context.contentResolver.openOutputStream(uri)?.use { it.write(md.toByteArray(Charsets.UTF_8)) }
            SnackbarBus.show("对话已导出")
        }.onFailure { SnackbarBus.show("导出失败：${it.message}") }
    }

    fun clearChat() {
        job?.cancel()
        generating = false
        messages.clear()
        prefs.saveChat(emptyList())
        showClearDialog = false
        SnackbarBus.show("已清空对话")
    }

    fun send() {
        val text = input.trim()
        if (text.isBlank() && attachment == null) return
        if (generating) return
        val apiKey = prefs.getApiKey(provider.id)
        if (provider.requiresKey && apiKey.isBlank()) {
            SnackbarBus.show("请先在「模型」页面为 ${provider.name} 配置 API Key")
            return
        }
        val userText = if (attachment != null && text.isBlank()) {
            "请分析附带的文件「${attachment!!.name}」"
        } else text
        input = ""
        val currentAttachment = attachment
        attachment = null
        messages.add(ChatMessage("user", userText))
        messages.add(ChatMessage("assistant", ""))
        prefs.saveChat(messages.toList())
        generating = true
        job = scope.launch {
            val history = messages.dropLast(1).toList()
            val index = messages.lastIndex
            try {
                if (prefs.streamResponse) {
                    var accumulated = ""
                    AiClient.streamChat(
                        provider = provider, apiKey = apiKey, model = model,
                        systemPrompt = prefs.systemPrompt, history = history,
                        attachment = currentAttachment, prefs = prefs,
                    ).collect { delta ->
                        accumulated += delta
                        messages[index] = messages[index].copy(content = accumulated)
                    }
                    if (accumulated.isBlank()) {
                        messages[index] = messages[index].copy(content = "（模型返回空内容，请检查模型名称或额度）")
                    }
                } else {
                    val result = AiClient.completeChat(
                        provider = provider, apiKey = apiKey, model = model,
                        systemPrompt = prefs.systemPrompt, history = history,
                        attachment = currentAttachment, prefs = prefs,
                    )
                    messages[index] = messages[index].copy(content = result)
                }
            } catch (e: Exception) {
                messages[index] = messages[index].copy(
                    content = "请求失败：${e.message ?: e.javaClass.simpleName}\n\n可在「模型」页检查 Key、模型名称、网络或自定义接口地址。",
                    error = true,
                )
            } finally {
                generating = false
                prefs.saveChat(messages.toList())
            }
        }
    }

    LaunchedEffect(Unit) {
        ChatScreenEventBus.newChat.collect {
            job?.cancel()
            generating = false
            messages.clear()
            prefs.saveChat(emptyList())
            attachment = null
            SnackbarBus.show("已新建对话")
        }
    }

    LaunchedEffect(Unit) {
        FileAttachBus.files.collect { file ->
            attachment = file
            SnackbarBus.show("已载入附件：${file.name}，可直接发送")
        }
    }

    LaunchedEffect(initialSharedText) {
        if (!initialSharedText.isNullOrBlank()) {
            input = initialSharedText
            SnackbarBus.show("已接收外部分享文本，可直接发送或分析")
        }
    }

    LaunchedEffect(messages.size, messages.lastOrNull()?.content?.length) {
        if (messages.isNotEmpty()) runCatching { listState.animateScrollToItem(messages.lastIndex) }
    }

    DisposableEffect(Unit) { onDispose { job?.cancel() } }

    Column(Modifier.fillMaxSize()) {
        // 当前模型条
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            TextButton(text = "${provider.name} · $model", onClick = { showProviderSheet = true })
            Spacer(Modifier.weight(1f))
            TextButton(text = "导出", onClick = { exportLauncher.launch("default-box-chat.md") })
            TextButton(text = "清空", onClick = { showClearDialog = true })
        }
        HorizontalDivider()

        LazyColumn(
            state = listState,
            modifier = Modifier.weight(1f).fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(12.dp, 10.dp, 12.dp, 16.dp),
        ) {
            if (messages.isEmpty()) {
                item {
                    Column(
                        Modifier.fillMaxWidth().padding(top = 48.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(56.dp))
                        Spacer(Modifier.height(12.dp))
                        Text("Default Box", fontSize = 24.sp, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.height(6.dp))
                        Text(
                            "接入 14 家免费 AI + 自定义模型\n支持附加本地文本与图片文件",
                            fontSize = 13.sp, textAlign = TextAlign.Center,
                        )
                        Spacer(Modifier.height(18.dp))
                        TextButton(text = "选择 AI 模型", onClick = { showProviderSheet = true })
                    }
                }
            }
            itemsIndexed(messages) { idx, msg ->
                val isUser = msg.role == "user"
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = if (isUser) Arrangement.End else Arrangement.Start,
                ) {
                    Card(
                        modifier = Modifier.fillMaxWidth(0.88f),
                        cornerRadius = 16.dp,
                    ) {
                        Column(Modifier.padding(12.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = if (isUser) "我" else if (msg.error) "请求异常" else provider.name,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Medium,
                                    modifier = Modifier.weight(1f),
                                )
                                if (!isUser && msg.content.isNotEmpty()) {
                                    IconButton(onClick = {
                                        clipboard.setText(AnnotatedString(msg.content))
                                        SnackbarBus.show("已复制回复")
                                    }) {
                                        Icon(Icons.Rounded.ContentCopy, contentDescription = "复制", modifier = Modifier.size(18.dp))
                                    }
                                }
                            }
                            Spacer(Modifier.height(4.dp))
                            if (msg.content.isEmpty() && generating && idx == messages.lastIndex) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    CircularProgressIndicator(modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(8.dp))
                                    Text("正在生成…", fontSize = 13.sp)
                                }
                            } else {
                                Text(text = msg.content, fontSize = 14.sp, lineHeight = 21.sp)
                            }
                        }
                    }
                }
            }
        }

        if (attachment != null) {
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(Icons.Rounded.AttachFile, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text(
                    "${attachment!!.name} (${AiClient.formatBytes(attachment!!.size)})",
                    fontSize = 12.sp, modifier = Modifier.weight(1f),
                )
                IconButton(onClick = { attachment = null }) {
                    Icon(Icons.Rounded.Close, contentDescription = "移除附件", modifier = Modifier.size(16.dp))
                }
            }
        }

        Row(
            Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.Bottom,
        ) {
            IconButton(onClick = {
                attachLauncher.launch(arrayOf("*/*"))
            }) {
                Icon(Icons.Rounded.AttachFile, contentDescription = "附加本地文件")
            }
            TextField(
                value = input,
                onValueChange = { input = it },
                modifier = Modifier.weight(1f).heightIn(min = 52.dp),
                label = "输入消息，支持附带本地文件…",
            )
            Spacer(Modifier.width(8.dp))
            if (generating) {
                Button(onClick = { job?.cancel(); generating = false }) {
                    Icon(Icons.Rounded.Stop, contentDescription = "停止生成")
                }
            } else {
                Button(onClick = { send() }) {
                    Icon(Icons.Rounded.Send, contentDescription = "发送")
                }
            }
        }
    }

    // 模型与提供商切换抽屉
    OverlaySheet(
        show = showProviderSheet,
        title = "选择 AI 模型",
        onDismissRequest = { showProviderSheet = false },
    ) {
        Column(Modifier.fillMaxWidth().heightIn(max = 560.dp)) {
            SmallTitle(text = "可用提供商（${providers.size}）", modifier = Modifier.padding(horizontal = 16.dp))
            providers.forEach { p ->
                RadioButtonPreference(
                    title = "${p.name} · ${p.vendor}",
                    summary = p.note,
                    selected = p.id == provider.id,
                    onClick = {
                        providerId = p.id
                        prefs.selectedProviderId = p.id
                        model = prefs.getModel(p.id, p.defaultModel)
                        showProviderSheet = false
                        SnackbarBus.show("已切换至 ${p.name}")
                    },
                )
            }
            HorizontalDivider()
            SmallTitle(text = "模型", modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp))
            provider.models.forEach { m ->
                RadioButtonPreference(
                    title = m,
                    selected = m == model,
                    onClick = {
                        model = m
                        prefs.setModel(provider.id, m)
                        showProviderSheet = false
                    },
                )
            }
            if (model !in provider.models) {
                RadioButtonPreference(title = model, selected = true, onClick = { showProviderSheet = false })
            }
        }
    }

    OverlayDialog(
        show = showClearDialog,
        title = "清空对话",
        summary = "确定要删除当前全部聊天记录吗？此操作不可撤销。",
        onDismissRequest = { showClearDialog = false },
    ) {
        Row(Modifier.fillMaxWidth().padding(16.dp), horizontalArrangement = Arrangement.End) {
            TextButton(text = "取消", onClick = { showClearDialog = false })
            Spacer(Modifier.width(8.dp))
            Button(onClick = { clearChat() }) { Text("确定清空") }
        }
    }
}

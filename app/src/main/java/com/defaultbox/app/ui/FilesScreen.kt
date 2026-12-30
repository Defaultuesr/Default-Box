package com.defaultbox.app.ui

import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import com.defaultbox.app.data.AiClient
import com.defaultbox.app.data.AttachedFile
import com.defaultbox.app.data.FileAttachBus
import com.defaultbox.app.data.FileTools
import com.defaultbox.app.data.LocalFileItem
import com.defaultbox.app.data.Prefs
import com.defaultbox.app.data.SnackbarBus
import kotlinx.coroutines.launch
import top.yukonga.miuix.kmp.basic.BreadcrumbBar
import top.yukonga.miuix.kmp.basic.BreadcrumbItem
import top.yukonga.miuix.kmp.basic.Button
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.Checkbox
import top.yukonga.miuix.kmp.basic.CircularProgressIndicator
import top.yukonga.miuix.kmp.basic.DropdownEntry
import top.yukonga.miuix.kmp.basic.DropdownItem
import top.yukonga.miuix.kmp.basic.HorizontalDivider
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.PullToRefresh
import top.yukonga.miuix.kmp.basic.SearchBar
import top.yukonga.miuix.kmp.basic.SmallTitle
import top.yukonga.miuix.kmp.basic.TabRow
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.basic.TextField
import top.yukonga.miuix.kmp.basic.rememberPullToRefreshState
import top.yukonga.miuix.kmp.menu.OverlayIconDropdownMenu
import top.yukonga.miuix.kmp.overlay.OverlayBottomSheet
import top.yukonga.miuix.kmp.preference.CheckboxPreference
import top.yukonga.miuix.kmp.window.WindowDialog

private val SOURCES = listOf("图片", "视频", "音频", "下载", "全部媒体", "选择目录", "应用文件")

@Composable
fun FilesScreen(prefs: Prefs, onSendToChat: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var source by remember { mutableStateOf(0) }
    var query by remember { mutableStateOf("") }
    var expanded by remember { mutableStateOf(false) }
    var refreshing by remember { mutableStateOf(false) }
    var files by remember { mutableStateOf<List<LocalFileItem>>(emptyList()) }
    var subPath by remember { mutableStateOf("") }
    var detail by remember { mutableStateOf<LocalFileItem?>(null) }
    var detailText by remember { mutableStateOf<String?>(null) }
    var detailHash by remember { mutableStateOf<String?>(null) }
    var hashAlgo by remember { mutableStateOf("MD5") }
    var showHash by remember { mutableStateOf(false) }
    var treeUri by remember { mutableStateOf(prefs.treeUri?.let { android.net.Uri.parse(it) }) }
    val pullState = rememberPullToRefreshState()

    fun loadFiles(kind: Int) {
        scope.launch {
            refreshing = true
            val result = runCatching {
                when (kind) {
                    0 -> FileTools.listMedia(context, "images")
                    1 -> FileTools.listMedia(context, "video")
                    2 -> FileTools.listMedia(context, "audio")
                    3 -> FileTools.listMedia(context, "downloads")
                    4 -> FileTools.listMedia(context, "all")
                    5 -> if (treeUri != null) FileTools.listDirectory(context, treeUri!!, subPath) else emptyList()
                    else -> FileTools.listAppFiles(context)
                }
            }.getOrElse { emptyList() }
            files = result
            refreshing = false
        }
    }

    val mediaPermissions = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { results ->
        if (results.values.any { it }) loadFiles(source)
        else SnackbarBus.show("未授予媒体权限，可使用「选择目录」或「应用文件」访问本地文件")
    }

    val pickDir = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri ->        if (uri != null) {
            treeUri = uri
            prefs.treeUri = uri.toString()
            try {
                context.contentResolver.takePersistableUriPermission(
                    uri, Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            } catch (_: Exception) {
            }
            subPath = ""
            source = 5
            loadFiles(5)
            SnackbarBus.show("已授权目录访问")
        }
    }

    androidx.compose.runtime.LaunchedEffect(source, treeUri, subPath) {
        if (source in 0..4) {
            val needed = if (android.os.Build.VERSION.SDK_INT >= 33) {
                arrayOf(
                    android.Manifest.permission.READ_MEDIA_IMAGES,
                    android.Manifest.permission.READ_MEDIA_VIDEO,
                    android.Manifest.permission.READ_MEDIA_AUDIO,
                )
            } else {
                arrayOf(android.Manifest.permission.READ_EXTERNAL_STORAGE)
            }
            val missing = needed.filter {
                androidx.core.content.ContextCompat.checkSelfPermission(context, it) !=
                    android.content.pm.PackageManager.PERMISSION_GRANTED
            }
            if (missing.isNotEmpty()) mediaPermissions.launch(missing.toTypedArray())
            else loadFiles(source)
        } else {
            loadFiles(source)
        }
    }

    fun refreshDetail(item: LocalFileItem) {
        detail = item
        detailText = null
        detailHash = null
        val mime = item.mime
        val name = item.name
        if (FileTools.isLikelyText(mime, name)) {
            scope.launch {
                detailText = runCatching { FileTools.readText(context, item.uri, 30_000) }.getOrNull()
            }
        }
    }

    fun attachToChat(item: LocalFileItem) {
        val mime = item.mime
        val name = item.name
        val text = if (FileTools.isLikelyText(mime, name)) FileTools.readText(context, item.uri) else null
        val image = if (FileTools.isImage(mime, name)) FileTools.imageToDataUrl(context, item.uri) else null
        FileAttachBus.emit(
            AttachedFile(name = name, mime = mime, textContent = text, imageDataUrl = image, size = item.size)
        )
        onSendToChat()
    }

    fun openFile(item: LocalFileItem) {
        runCatching {
            val intent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(item.uri, item.mime.ifBlank { "*/*" })
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(Intent.createChooser(intent, "打开文件"))
        }.onFailure { SnackbarBus.show("无法打开：${it.message}") }
    }

    val filtered = files.filter { f ->
        query.isBlank() || f.name.contains(query, true) || f.path.contains(query, true)
    }

    Column(Modifier.fillMaxSize()) {
        SearchBar(
            inputField = {
                TextField(
                    value = query,
                    onValueChange = { query = it },
                    modifier = Modifier.fillMaxWidth(),
                    label = "搜索本地文件（名称 / 路径）",
                )
            },
            onExpandedChange = { expanded = it },
            expanded = expanded,
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp),
            content = {},
        )
        TabRow(
            tabs = SOURCES,
            selectedTabIndex = source,
            onTabSelected = { source = it },
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp),
        )
        Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp)) {
            Text("共 ${filtered.size} 项", fontSize = 12.sp, modifier = Modifier.weight(1f))
            if (source == 5 && subPath.isNotBlank()) {
                TextButton(text = "上级目录", onClick = { subPath = subPath.substringBeforeLast("/", "") })
            }
            OverlayIconDropdownMenu(
                entries = listOf(
                    DropdownEntry(
                        listOf(
                            DropdownItem(text = "授权文件夹", onClick = { pickDir.launch(null) }),
                            DropdownItem(text = "刷新列表", onClick = { loadFiles(source) }),
                            DropdownItem(text = "支持文本 / 图片 / 任意格式", onClick = {}),
                        )
                    )
                ),
            ) {
                Icon(Icons.Rounded.MoreVert, contentDescription = "更多")
            }
        }
        if (source == 5) {
            val crumbs = buildList {
                add(BreadcrumbItem("", "根目录"))
                var acc = ""
                subPath.split("/").filter { it.isNotBlank() }.forEach { seg ->
                    acc = if (acc.isEmpty()) seg else "$acc/$seg"
                    add(BreadcrumbItem(acc, seg))
                }
            }
            BreadcrumbBar(
                items = crumbs,
                onItemClick = { idx -> subPath = crumbs[idx].path },
                highlightIndex = crumbs.lastIndex,
                modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp),
            )
        }
        HorizontalDivider()

        PullToRefresh(
            isRefreshing = refreshing,
            onRefresh = { loadFiles(source) },
            pullToRefreshState = pullState,
            modifier = Modifier.fillMaxSize(),
        ) {
            LazyColumn(
                Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(6.dp),
                contentPadding = androidx.compose.foundation.layout.PaddingValues(12.dp, 8.dp, 12.dp, 24.dp),
            ) {
                if (filtered.isEmpty() && !refreshing) {
                    item {
                        Column(
                            Modifier.fillMaxWidth().padding(top = 48.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Icon(Icons.Rounded.FolderOpen, contentDescription = null, modifier = Modifier.size(52.dp))
                            Spacer(Modifier.height(10.dp))
                            Text(
                                if (source == 5 && treeUri == null) "点击右上角「授权文件夹」选择要访问的本地目录"
                                else "暂无文件",
                                fontSize = 13.sp,
                            )
                            if (source == 5 && treeUri == null) {
                                Spacer(Modifier.height(12.dp))
                                Button(onClick = { pickDir.launch(null) }) { Text("选择目录") }
                            }
                        }
                    }
                }
                items(filtered, key = { it.uri.toString() }) { item ->
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        onClick = {
                            if (item.isDirectory) {
                                subPath = item.path
                            } else refreshDetail(item)
                        },
                    ) {
                        Row(
                            Modifier.fillMaxWidth().padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                when {
                                    item.isDirectory -> Icons.Rounded.Folder
                                    FileTools.isImage(item.mime, item.name) -> Icons.Rounded.Image
                                    item.mime.startsWith("video/") -> Icons.Rounded.VideoFile
                                    item.mime.startsWith("audio/") -> Icons.Rounded.AudioFile
                                    else -> Icons.Rounded.Description
                                },
                                contentDescription = null,
                                modifier = Modifier.size(24.dp),
                            )
                            Spacer(Modifier.width(10.dp))
                            Column(Modifier.weight(1f)) {
                                Text(item.name, fontSize = 14.sp, fontWeight = FontWeight.Medium, maxLines = 1)
                                Text(
                                    "${AiClient.formatBytes(item.size)} · ${FileTools.formatTime(item.modified)}" +
                                        if (item.isDirectory) " · ${item.childCount} 项" else "",
                                    fontSize = 11.sp,
                                    maxLines = 1,
                                )
                                if (item.path.isNotBlank()) {
                                    Text(item.path, fontSize = 10.sp, maxLines = 1)
                                }
                            }
                            if (!item.isDirectory) {
                                IconButton(onClick = { attachToChat(item) }) {
                                    Icon(Icons.Rounded.AutoAwesome, contentDescription = "发送给 AI")
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    OverlayBottomSheet(
        show = detail != null,
        title = detail?.name,
        onDismissRequest = { detail = null },
    ) {
        val item = detail ?: return@OverlayBottomSheet
        Column(Modifier.fillMaxWidth().heightIn(max = 560.dp).padding(horizontal = 16.dp, vertical = 8.dp)) {
            Text("大小: ${AiClient.formatBytes(item.size)}", fontSize = 12.sp)
            Text("类型: ${item.mime}", fontSize = 12.sp)
            Text("修改时间: ${FileTools.formatTime(item.modified)}", fontSize = 12.sp)
            Text("路径: ${item.path.ifBlank { "-" }}", fontSize = 12.sp)
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Button(onClick = { attachToChat(item) }) { Text("发给 AI 分析") }
                TextButton(text = "打开", onClick = { openFile(item) })
                TextButton(text = "哈希", onClick = { showHash = true })
            }
            if (detailText != null) {
                SectionHeader("文本内容预览")
                ResultCard(value = detailText!!.take(12_000))
            } else if (FileTools.isLikelyText(item.mime, item.name)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    CircularProgressIndicator(modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("读取中…", fontSize = 12.sp)
                }
            }
        }
    }

    WindowDialog(
        show = showHash,
        title = "文件哈希",
        summary = "选择摘要算法计算本地文件校验值",
        onDismissRequest = { showHash = false },
    ) {
        detail?.let { item ->
            Column(Modifier.fillMaxWidth().padding(16.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = hashAlgo == "SHA-256", onCheckedChange = { hashAlgo = if (it) "SHA-256" else "MD5" })
                    Spacer(Modifier.width(8.dp))
                    Text("使用 SHA-256（否则 MD5）", fontSize = 13.sp)
                }
                if (detailHash == null) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        CircularProgressIndicator(modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("计算中…", fontSize = 12.sp)
                    }
                } else {
                    ResultCard(title = hashAlgo, value = detailHash!!)
                }
                androidx.compose.runtime.LaunchedEffect(hashAlgo) {
                    detailHash = runCatching { FileTools.hash(context, item.uri, hashAlgo) }.getOrNull()
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    TextButton(text = "关闭", onClick = { showHash = false })
                }
            }
        }
    }
}

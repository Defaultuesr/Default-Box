package com.defaultbox.app.ui

import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.defaultbox.app.data.ChatScreenEventBus
import com.defaultbox.app.data.Prefs
import com.defaultbox.app.data.SnackbarBus
import kotlinx.coroutines.launch
import top.yukonga.miuix.kmp.basic.Badge
import top.yukonga.miuix.kmp.basic.DropdownEntry
import top.yukonga.miuix.kmp.basic.DropdownItem
import top.yukonga.miuix.kmp.basic.FloatingActionButton
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.NavigationBar
import top.yukonga.miuix.kmp.basic.NavigationBarItem
import top.yukonga.miuix.kmp.basic.NavigationRail
import top.yukonga.miuix.kmp.basic.NavigationRailItem
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.basic.SnackbarHost
import top.yukonga.miuix.kmp.basic.SnackbarHostState
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TopAppBar
import top.yukonga.miuix.kmp.menu.OverlayIconDropdownMenu
import top.yukonga.miuix.kmp.theme.ColorSchemeMode
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.theme.ThemeController

private val TABS = listOf(
    Triple("AI 对话", Icons.Rounded.ChatBubbleOutline) { "对话" },
    Triple("模型", Icons.Rounded.AutoAwesome) { "模型" },
    Triple("文件", Icons.Rounded.FolderOpen) { "文件" },
    Triple("工具", Icons.Rounded.BuildCircle) { "工具" },
    Triple("组件", Icons.Rounded.Widgets) { "组件" },
)

@Composable
fun DefaultBoxApp(initialSharedText: String? = null) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val prefs = remember(context) { Prefs(context) }
    var colorMode by remember { mutableStateOf(prefs.colorMode) }
    val mode = runCatching { ColorSchemeMode.valueOf(colorMode) }
        .getOrDefault(ColorSchemeMode.System)
    val controller = ThemeController(mode)

    MiuixTheme(controller = controller) {
        var currentTab by remember { mutableIntStateOf(0) }
        var showSettings by remember { mutableStateOf(false) }
        val snackbarHostState = remember { SnackbarHostState() }
        val scope = rememberCoroutineScope()

        LaunchedEffect(Unit) {
            SnackbarBus.messages.collect { msg ->
                scope.launch { snackbarHostState.showSnackbar(msg) }
            }
        }

        if (showSettings) {
            SettingsScreen(
                prefs = prefs,
                onBack = { showSettings = false },
                onColorModeChange = { mode ->
                    colorMode = mode
                    prefs.colorMode = mode
                },
            )
            return@MiuixTheme
        }

        BoxWithConstraints(Modifier.fillMaxSize()) {
            val wide = maxWidth >= 600.dp
            Scaffold(
                modifier = Modifier.fillMaxSize(),
                topBar = {
                    TopAppBar(
                        title = if (currentTab == 0) "Default Box" else TABS[currentTab].first,
                        subtitle = if (currentTab == 0) "免费 AI · 本地文件 · 全能工具箱" else "",
                        actions = {
                            IconButton(onClick = { showSettings = true }) {
                                Icon(Icons.Rounded.Settings, contentDescription = "设置")
                            }
                            OverlayIconDropdownMenu(
                                entries = listOf(
                                    DropdownEntry(
                                        listOf(
                                            DropdownItem(text = "新建对话", onClick = { currentTab = 0 }),
                                            DropdownItem(text = "管理模型", onClick = { currentTab = 1 }),
                                            DropdownItem(text = "打开本地文件", onClick = { currentTab = 2 }),
                                            DropdownItem(text = "MIUIX 组件库", onClick = { currentTab = 4 }),
                                            DropdownItem(text = "设置", onClick = { showSettings = true }),
                                        )
                                    )
                                ),
                            ) {
                                Icon(Icons.Rounded.MoreVert, contentDescription = "更多")
                            }
                        },
                    )
                },
                bottomBar = {
                    if (!wide) {
                        NavigationBar {
                            TABS.forEachIndexed { index, (label, icon, _) ->
                                NavigationBarItem(
                                    selected = currentTab == index,
                                    onClick = { currentTab = index },
                                    icon = icon,
                                    label = label,
                                    badge = if (index == 0) {
                                        { Text("AI") }
                                    } else null,
                                )
                            }
                        }
                    }
                },
                floatingActionButton = if (currentTab == 0) {
                    {
                        FloatingActionButton(onClick = { ChatScreenEventBus.newChat() }) {
                            Icon(Icons.Rounded.Add, contentDescription = "新对话")
                        }
                    }
                } else { {} },
                snackbarHost = { SnackbarHost(snackbarHostState) },
            ) { padding ->
                Row(Modifier.fillMaxSize().padding(padding)) {
                    if (wide) {
                        NavigationRail(expanded = true) {
                            TABS.forEachIndexed { index, (label, icon, _) ->
                                NavigationRailItem(
                                    selected = currentTab == index,
                                    onClick = { currentTab = index },
                                    icon = icon,
                                    label = label,
                                )
                            }
                        }
                    }
                    when (currentTab) {
                        0 -> ChatScreen(prefs = prefs, initialSharedText = initialSharedText)
                        1 -> ModelsScreen(prefs = prefs, onOpenChat = { currentTab = 0 })
                        2 -> FilesScreen(prefs = prefs, onSendToChat = { currentTab = 0 })
                        3 -> ToolsScreen(prefs = prefs)
                        4 -> ComponentsGallery(prefs = prefs, onOpenSettings = { showSettings = true })
                    }
                }
            }
        }
    }
}

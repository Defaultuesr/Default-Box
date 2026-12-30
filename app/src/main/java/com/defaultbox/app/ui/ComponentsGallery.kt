package com.defaultbox.app.ui

import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.defaultbox.app.data.Prefs
import com.defaultbox.app.data.SnackbarBus
import top.yukonga.miuix.kmp.basic.Badge
import top.yukonga.miuix.kmp.basic.BadgedBox
import top.yukonga.miuix.kmp.basic.BreadcrumbBar
import top.yukonga.miuix.kmp.basic.BreadcrumbItem
import top.yukonga.miuix.kmp.basic.Button
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.Checkbox
import top.yukonga.miuix.kmp.basic.CircularProgressIndicator
import top.yukonga.miuix.kmp.basic.ColorPalette
import top.yukonga.miuix.kmp.basic.ColorPicker
import top.yukonga.miuix.kmp.basic.DropdownEntry
import top.yukonga.miuix.kmp.basic.DropdownItem
import top.yukonga.miuix.kmp.basic.FloatingActionButton
import top.yukonga.miuix.kmp.basic.FloatingToolbar
import top.yukonga.miuix.kmp.basic.HorizontalDivider
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.LinearProgressIndicator
import top.yukonga.miuix.kmp.basic.NavigationBar
import top.yukonga.miuix.kmp.basic.NavigationBarItem
import top.yukonga.miuix.kmp.basic.NumberPicker
import top.yukonga.miuix.kmp.basic.PullToRefresh
import top.yukonga.miuix.kmp.basic.RadioButton
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.basic.SearchBar
import top.yukonga.miuix.kmp.basic.Slider
import top.yukonga.miuix.kmp.basic.SmallTitle
import top.yukonga.miuix.kmp.basic.SnackbarHost
import top.yukonga.miuix.kmp.basic.SnackbarHostState
import top.yukonga.miuix.kmp.basic.Switch
import top.yukonga.miuix.kmp.basic.TabRow
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.basic.TextField
import top.yukonga.miuix.kmp.basic.TooltipBox
import top.yukonga.miuix.kmp.basic.TopAppBar
import top.yukonga.miuix.kmp.basic.VerticalDivider
import top.yukonga.miuix.kmp.basic.rememberPullToRefreshState
import top.yukonga.miuix.kmp.basic.rememberTooltipState
import top.yukonga.miuix.kmp.blur.layerBackdrop
import top.yukonga.miuix.kmp.blur.rememberLayerBackdrop
import top.yukonga.miuix.kmp.glass.GlassCard
import top.yukonga.miuix.kmp.glass.GlassDialog
import top.yukonga.miuix.kmp.glass.GlassFloatingActionButton
import top.yukonga.miuix.kmp.glass.GlassFloatingToolbar
import top.yukonga.miuix.kmp.glass.GlassIconButton
import top.yukonga.miuix.kmp.glass.GlassNavigationBar
import top.yukonga.miuix.kmp.glass.GlassNavigationItem
import top.yukonga.miuix.kmp.glass.GlassTabRow
import top.yukonga.miuix.kmp.glass.GlassTextField
import top.yukonga.miuix.kmp.glass.GlassBottomSheet
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.symbol.Ai
import top.yukonga.miuix.kmp.menu.OverlayDropdownMenu
import top.yukonga.miuix.kmp.menu.OverlayIconCascadingDropdownMenu
import top.yukonga.miuix.kmp.menu.OverlayIconDropdownMenu
import top.yukonga.miuix.kmp.menu.WindowDropdownMenu
import top.yukonga.miuix.kmp.menu.WindowIconDropdownMenu
import top.yukonga.miuix.kmp.overlay.OverlayBottomSheet
import top.yukonga.miuix.kmp.overlay.OverlayCascadingListPopup
import top.yukonga.miuix.kmp.overlay.OverlayDialog
import top.yukonga.miuix.kmp.overlay.OverlayListPopup
import top.yukonga.miuix.kmp.preference.ArrowPreference
import top.yukonga.miuix.kmp.preference.CheckboxPreference
import top.yukonga.miuix.kmp.preference.OverlayDropdownPreference
import top.yukonga.miuix.kmp.preference.OverlaySpinnerPreference
import top.yukonga.miuix.kmp.preference.RadioButtonPreference
import top.yukonga.miuix.kmp.preference.RangeSliderPreference
import top.yukonga.miuix.kmp.preference.SliderPreference
import top.yukonga.miuix.kmp.preference.SwitchPreference
import top.yukonga.miuix.kmp.preference.TextFieldPreference
import top.yukonga.miuix.kmp.preference.WindowDropdownPreference
import top.yukonga.miuix.kmp.preference.WindowSpinnerPreference
import top.yukonga.miuix.kmp.squircle.rememberSquircleShape
import top.yukonga.miuix.kmp.squircle.squircleBackground
import top.yukonga.miuix.kmp.symbol.Symbol
import top.yukonga.miuix.kmp.window.WindowBottomSheet
import top.yukonga.miuix.kmp.window.WindowDialog
import top.yukonga.miuix.kmp.window.WindowListPopup

@Composable
fun ComponentsGallery(prefs: Prefs, onOpenSettings: () -> Unit) {
    var tab by remember { mutableStateOf(0) }
    Column(Modifier.fillMaxSize()) {
        TabRow(
            tabs = listOf("基础组件", "扩展与菜单", "玻璃与弹窗"),
            selectedTabIndex = tab,
            onTabSelected = { tab = it },
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp),
        )
        HorizontalDivider()
        when (tab) {
            0 -> BasicGallery(onOpenSettings)
            1 -> ExtendedGallery(onOpenSettings)
            2 -> GlassGallery(prefs)
        }
    }
}

@Composable
private fun BasicGallery(onOpenSettings: () -> Unit) {
    var check by remember { mutableStateOf(true) }
    var radio by remember { mutableStateOf(0) }
    var switch by remember { mutableStateOf(true) }
    var slider by remember { mutableFloatStateOf(0.5f) }
    var number by remember { mutableStateOf(3) }
    var text by remember { mutableStateOf("MIUIX Compose") }
    var query by remember { mutableStateOf("") }
    var expanded by remember { mutableStateOf(false) }
    var selectedTab by remember { mutableStateOf(0) }
    var pickerColor by remember { mutableStateOf(Color(0xFF6655CC)) }
    var refreshing by remember { mutableStateOf(false) }
    var crumb by remember { mutableStateOf(1) }
    val snackState = remember { SnackbarHostState() }
    val pullState = rememberPullToRefreshState()

    LazyColumn(Modifier.fillMaxSize()) {
        item {
            SectionHeader("Button / TextButton / IconButton / FAB")
            Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(onClick = { SnackbarBus.show("Button 点击") }) { Text("主按钮") }
                    TextButton(text = "文字按钮", onClick = { SnackbarBus.show("TextButton 点击") })
                    IconButton(onClick = { SnackbarBus.show("IconButton") }) {
                        Icon(Icons.Rounded.Favorite, contentDescription = "收藏")
                    }
                    FloatingActionButton(onClick = { SnackbarBus.show("FAB") }) {
                        Icon(Icons.Rounded.Add, contentDescription = "新增")
                    }
                }
                FloatingToolbar {
                    Row(Modifier.padding(horizontal = 12.dp, vertical = 4.dp)) {
                        IconButton(onClick = { SnackbarBus.show("工具栏 1") }) { Icon(Icons.Rounded.Home, null) }
                        IconButton(onClick = { SnackbarBus.show("工具栏 2") }) { Icon(Icons.Rounded.Search, null) }
                        IconButton(onClick = { SnackbarBus.show("工具栏 3") }) { Icon(Icons.Rounded.Settings, null) }
                    }
                }
            }
            SectionHeader("Card / SmallTitle / Divider / Badge / Symbol")
            Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
                Card(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(12.dp)) {
                        SmallTitle("卡片标题")
                        Text("BasicComponent / Card / Text / HorizontalDivider", fontSize = 13.sp)
                        HorizontalDivider()
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("横向分割与徽章", modifier = Modifier.weight(1f))
                            VerticalDivider(Modifier.height(20.dp))
                            BadgedBox(badge = { Badge { Text("9") } }) {
                                Icon(Icons.Rounded.Notifications, contentDescription = "通知")
                            }
                        }
                    }
                }
                Spacer(Modifier.height(8.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Symbol(MiuixIcons.Symbol.Ai, contentDescription = "MIUIX Symbol 图标", modifier = Modifier.size(28.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("miuix-icons-symbol 可变字重图标", fontSize = 13.sp)
                }
                Spacer(Modifier.height(6.dp))
                Box(
                    Modifier.fillMaxWidth().height(36.dp)
                        .squircleBackground(MaterialColors.primary(), 12.dp)
                        .padding(horizontal = 12.dp),
                    contentAlignment = Alignment.CenterStart,
                ) {
                    Text("Squircle 连续圆角（miuix-squircle）", fontSize = 12.sp, color = Color.White)
                }
            }
            SectionHeader("Switch / Checkbox / RadioButton / Slider / NumberPicker")
            Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Switch(checked = switch, onCheckedChange = { switch = it })
                    Spacer(Modifier.width(8.dp)); Text("Switch", fontSize = 13.sp)
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = check, onCheckedChange = { check = it })
                    Spacer(Modifier.width(8.dp)); Text("Checkbox", fontSize = 13.sp)
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    RadioButton(selected = radio == 0, onClick = { radio = 0 })
                    Spacer(Modifier.width(4.dp)); Text("选项 A", fontSize = 13.sp)
                    Spacer(Modifier.width(12.dp))
                    RadioButton(selected = radio == 1, onClick = { radio = 1 })
                    Spacer(Modifier.width(4.dp)); Text("选项 B", fontSize = 13.sp)
                }
                Text("Slider: ${"%.2f".format(slider)}", fontSize = 12.sp)
                Slider(value = slider, onValueChange = { slider = it })
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("NumberPicker:", fontSize = 12.sp)
                    NumberPicker(value = number, onValueChange = { number = it }, range = 0..10)
                }
            }
            SectionHeader("TextField / SearchBar / TabRow / BreadcrumbBar")
            TextField(value = text, onValueChange = { text = it }, label = "TextField", modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp))
            SearchBar(
                inputField = {
                    TextField(value = query, onValueChange = { query = it }, label = "SearchBar", modifier = Modifier.fillMaxWidth())
                },
                onExpandedChange = { expanded = it },
                expanded = expanded,
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp),
                content = {},
            )
            TabRow(
                tabs = listOf("标签一", "标签二", "标签三"),
                selectedTabIndex = selectedTab,
                onTabSelected = { selectedTab = it },
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
            )
            BreadcrumbBar(
                items = listOf(BreadcrumbItem("", "根"), BreadcrumbItem("a", "目录 A"), BreadcrumbItem("a/b", "目录 B")),
                onItemClick = { crumb = it },
                highlightIndex = crumb,
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
            )
            SectionHeader("ProgressIndicator / PullToRefresh / TooltipBox")
            Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
                LinearProgressIndicator(progress = slider, modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(8.dp))
                CircularProgressIndicator()
                Spacer(Modifier.height(8.dp))
                TooltipBox(text = "MIUIX TooltipBox", state = rememberTooltipState()) {
                    TextButton(text = "长按 / 点击显示提示", onClick = {})
                }
            }
            PullToRefresh(
                isRefreshing = refreshing,
                onRefresh = {
                    refreshing = true
                    refreshing = false
                    SnackbarBus.show("已刷新")
                },
                pullToRefreshState = pullState,
                modifier = Modifier.fillMaxWidth().height(80.dp),
            ) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text("下拉体验 PullToRefresh", fontSize = 12.sp)
                }
            }
            SectionHeader("ColorPicker / ColorPalette")
            Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
                ColorPicker(color = pickerColor, onColorChanged = { pickerColor = it })
                ColorPalette(color = pickerColor, onColorChanged = { pickerColor = it })
            }
            SectionHeader("NavigationBar / TopAppBar / Scaffold / SnackbarHost")
            NavigationBar {
                NavigationBarItem(selected = true, onClick = { SnackbarBus.show("导航") }, icon = Icons.Rounded.Home, label = "首页", badge = { Text("3") })
                NavigationBarItem(selected = false, onClick = {}, icon = Icons.Rounded.Settings, label = "设置")
            }
            SnackbarHost(snackState)
            Spacer(Modifier.height(20.dp))
        }
    }
}

@Composable
private fun ExtendedGallery(onOpenSettings: () -> Unit) {
    var sw by remember { mutableStateOf(true) }
    var cb by remember { mutableStateOf(false) }
    var radio by remember { mutableStateOf(1) }
    var slider by remember { mutableFloatStateOf(0.6f) }
    var range by remember { mutableStateOf(0.2f..0.8f) }
    var rangeExpanded by remember { mutableStateOf(false) }
    var showDialog by remember { mutableStateOf(false) }
    var showSheet by remember { mutableStateOf(false) }
    var showWindowDialog by remember { mutableStateOf(false) }
    var showWindowSheet by remember { mutableStateOf(false) }
    var showListPopup by remember { mutableStateOf(false) }
    var showCascadePopup by remember { mutableStateOf(false) }
    var showWindowPopup by remember { mutableStateOf(false) }
    val entries = listOf(
        DropdownEntry(
            listOf(
                DropdownItem(text = "复制", onClick = { SnackbarBus.show("复制") }),
                DropdownItem(text = "分享", onClick = { SnackbarBus.show("分享") }),
                DropdownItem(text = "删除", onClick = { SnackbarBus.show("删除") }),
            )
        )
    )
    val cascade = listOf(
        DropdownEntry(
            listOf(
                DropdownItem(text = "AI 模型", children = listOf(DropdownItem(text = "免费模型", onClick = {}), DropdownItem(text = "自定义模型", onClick = {}))),
                DropdownItem(text = "工具", onClick = {}),
            )
        )
    )

    LazyColumn(Modifier.fillMaxSize()) {
        item {
            SectionHeader("miuix-preference 扩展")
            Card(Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
                ArrowPreference(title = "ArrowPreference", summary = "点击进入设置", onClick = onOpenSettings)
                SwitchPreference(checked = sw, onCheckedChange = { sw = it }, title = "SwitchPreference", summary = "开关偏好")
                CheckboxPreference(title = "CheckboxPreference", checked = cb, onCheckedChange = { cb = it })
                RadioButtonPreference(title = "RadioButtonPreference A", selected = radio == 0, onClick = { radio = 0 })
                RadioButtonPreference(title = "RadioButtonPreference B", selected = radio == 1, onClick = { radio = 1 })
                SliderPreference(value = slider, onValueChange = { slider = it }, title = "SliderPreference", valueRange = 0f..1f, valueText = "%.2f".format(slider))
                RangeSliderPreference(value = range, onValueChange = { range = it }, title = "RangeSliderPreference", valueText = "%.2f - %.2f".format(range.start, range.endInclusive))
                TextFieldPreference(state = rememberTextFieldState(""), title = "TextFieldPreference", placeholder = "输入内容")
                OverlayDropdownPreference(title = "OverlayDropdownPreference", entries = entries)
                OverlaySpinnerPreference(title = "OverlaySpinnerPreference", entries = entries, dialogButtonString = "确定")
                WindowDropdownPreference(title = "WindowDropdownPreference", entries = entries)
                WindowSpinnerPreference(title = "WindowSpinnerPreference", entries = entries, dialogButtonString = "确定")
            }
            SectionHeader("miuix-menu 菜单")
            Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                OverlayDropdownMenu(title = "OverlayDropdownMenu", entries = entries)
                WindowDropdownMenu(title = "WindowDropdownMenu", entries = entries)
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    OverlayIconDropdownMenu(entries = entries) { Icon(Icons.Rounded.MoreVert, "菜单") }
                    OverlayIconCascadingDropdownMenu(entries = cascade) { Icon(Icons.Rounded.Menu, "级联") }
                    WindowIconDropdownMenu(entries = entries) { Icon(Icons.Rounded.MoreHoriz, "窗口菜单") }
                }
            }
            SectionHeader("Overlay / Window 弹窗与浮层")
            Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(onClick = { showDialog = true }) { Text("OverlayDialog") }
                    Button(onClick = { showSheet = true }) { Text("OverlayBottomSheet") }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TextButton(text = "OverlayListPopup", onClick = { showListPopup = true })
                    TextButton(text = "OverlayCascadingPopup", onClick = { showCascadePopup = true })
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(onClick = { showWindowDialog = true }) { Text("WindowDialog") }
                    Button(onClick = { showWindowSheet = true }) { Text("WindowBottomSheet") }
                }
                TextButton(text = "WindowListPopup", onClick = { showWindowPopup = true })
            }
            Spacer(Modifier.height(24.dp))
        }
    }

    OverlayDialog(show = showDialog, title = "OverlayDialog", summary = "MIUIX 覆盖层对话框", onDismissRequest = { showDialog = false }) {
        Row(Modifier.fillMaxWidth().padding(16.dp), horizontalArrangement = Arrangement.End) {
            TextButton(text = "关闭", onClick = { showDialog = false })
        }
    }
    OverlayBottomSheet(show = showSheet, title = "OverlayBottomSheet", onDismissRequest = { showSheet = false }) {
        Column(Modifier.fillMaxWidth().padding(16.dp)) {
            Text("MIUIX 底部抽屉内容", fontSize = 14.sp)
            TextButton(text = "关闭", onClick = { showSheet = false })
        }
    }
    OverlayListPopup(show = showListPopup, onDismissRequest = { showListPopup = false }) {
        Column(Modifier.padding(8.dp)) {
            Text("OverlayListPopup 内容", fontSize = 13.sp)
            TextButton(text = "关闭", onClick = { showListPopup = false })
        }
    }
    OverlayCascadingListPopup(show = showCascadePopup, entries = cascade, onDismissRequest = { showCascadePopup = false })
    WindowDialog(show = showWindowDialog, title = "WindowDialog", summary = "独立窗口级对话框", onDismissRequest = { showWindowDialog = false }) {
        Row(Modifier.fillMaxWidth().padding(16.dp), horizontalArrangement = Arrangement.End) {
            TextButton(text = "关闭", onClick = { showWindowDialog = false })
        }
    }
    WindowBottomSheet(show = showWindowSheet, title = "WindowBottomSheet", onDismissRequest = { showWindowSheet = false }) {
        Column(Modifier.fillMaxWidth().padding(16.dp)) {
            Text("窗口级底部抽屉", fontSize = 14.sp)
            TextButton(text = "关闭", onClick = { showWindowSheet = false })
        }
    }
    WindowListPopup(show = showWindowPopup, onDismissRequest = { showWindowPopup = false }) {
        Column(Modifier.padding(8.dp)) { Text("WindowListPopup", fontSize = 13.sp) }
    }
}

@Composable
private fun GlassGallery(prefs: Prefs) {
    val backdrop = rememberLayerBackdrop()
    var glassTab by remember { mutableStateOf(0) }
    var showGlassDialog by remember { mutableStateOf(false) }
    var showGlassSheet by remember { mutableStateOf(false) }
    val glassItems = listOf(
        GlassNavigationItem(Icons.Rounded.Home, "首页", "首页"),
        GlassNavigationItem(Icons.Rounded.AutoAwesome, "AI", "AI"),
        GlassNavigationItem(Icons.Rounded.FolderOpen, "文件", "文件"),
    )

    if (Build.VERSION.SDK_INT < 33) {
        Column(Modifier.fillMaxSize().padding(24.dp)) {
            Text("MIUIX Glass 扩展需要 Android 13 (API 33) 及以上版本。", fontSize = 14.sp)
            Spacer(Modifier.height(8.dp))
            Text("当前设备为 API ${Build.VERSION.SDK_INT}，其他 MIUIX 组件均可正常使用。", fontSize = 13.sp)
        }
        return
    }

    Box(Modifier.fillMaxSize().layerBackdrop(backdrop)) {
        LazyColumn(Modifier.fillMaxSize()) {
            item {
                SectionHeader("miuix-glass 玻璃扩展")
                Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    GlassCard(Modifier.fillMaxWidth()) {
                        Text("GlassCard", fontSize = 14.sp, fontWeight = FontWeight.Medium)
                        Text("基于 miuix-material 与 miuix-blur 的折射材质", fontSize = 12.sp)
                    }
                    GlassTabRow(tabs = listOf("玻璃一", "玻璃二", "玻璃三"), selectedIndex = glassTab, onSelect = { glassTab = it }, backdrop = backdrop)
                    GlassTextField(state = rememberTextFieldState("GlassTextField"), label = "玻璃输入框", modifier = Modifier.fillMaxWidth())
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        GlassIconButton(onClick = { SnackbarBus.show("GlassIconButton") }, backdrop = backdrop) {
                            Icon(Icons.Rounded.AutoAwesome, contentDescription = "玻璃图标按钮")
                        }
                        GlassFloatingActionButton(onClick = { SnackbarBus.show("GlassFAB") }, backdrop = backdrop) {
                            Icon(Icons.Rounded.Add, contentDescription = "玻璃悬浮按钮")
                        }
                        GlassFloatingToolbar(backdrop = backdrop) {
                            Row(Modifier.padding(horizontal = 8.dp)) {
                                Icon(Icons.Rounded.Home, contentDescription = null)
                            }
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(onClick = { showGlassDialog = true }) { Text("GlassDialog") }
                        Button(onClick = { showGlassSheet = true }) { Text("GlassBottomSheet") }
                    }
                    GlassNavigationBar(
                        items = glassItems,
                        selectedIndex = glassTab % 3,
                        onSelect = { glassTab = it },
                        backdrop = backdrop,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Spacer(Modifier.height(20.dp))
                }
            }
        }
        GlassDialog(
            show = showGlassDialog,
            onDismissRequest = { showGlassDialog = false },
            backdrop = backdrop,
            title = "GlassDialog",
            summary = "毛玻璃折射对话框",
        ) {
            Row(Modifier.fillMaxWidth().padding(16.dp), horizontalArrangement = Arrangement.End) {
                TextButton(text = "关闭", onClick = { showGlassDialog = false })
            }
        }
        GlassBottomSheet(
            show = showGlassSheet,
            onDismissRequest = { showGlassSheet = false },
            backdrop = backdrop,
            title = "GlassBottomSheet",
        ) {
            Column(Modifier.fillMaxWidth().padding(16.dp)) {
                Text("玻璃材质底部抽屉", fontSize = 14.sp)
                TextButton(text = "关闭", onClick = { showGlassSheet = false })
            }
        }
    }
}

private object MaterialColors {
    @Composable
    fun primary(): Color = Color(0xFF6655CC)
}

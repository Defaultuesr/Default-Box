import SwiftUI

struct GalleryView: View {
    @State private var toggle = true
    @State private var slider = 0.5
    @State private var selection = 0
    @State private var text = "MIUIX 风格"
    @State private var showAlert = false
    @State private var showSheet = false
    @State private var color = Color(0xFF6655CC)

    var body: some View {
        NavigationStack {
            ScrollView {
                SectionHeader("基础组件")
                MiuixCard {
                    Text("Buttons / Badges / Dividers").font(.caption).foregroundColor(.secondary)
                    HStack {
                        MiuixButton(title: "主按钮") { showAlert = true }
                        MiuixButton(title: "次按钮", primary: false) { showSheet = true }
                        Spacer()
                        Image(systemName: "bell.badge.fill").foregroundColor(Color(0xFF6655CC))
                    }
                    Divider()
                    MiuixToggleRow(title: "Switch", summary: "开关组件", value: $toggle)
                    VStack(alignment: .leading) {
                        Text("Slider \(String(format: "%.2f", slider))").font(.caption)
                        Slider(value: $slider)
                    }
                    Picker("Segmented", selection: $selection) {
                        Text("一").tag(0); Text("二").tag(1); Text("三").tag(2)
                    }.pickerStyle(.segmented)
                }

                SectionHeader("输入与颜色")
                MiuixCard {
                    MiuixField(label: "TextField", value: $text, singleLine: true)
                    ColorPicker("ColorPicker / ColorPalette", selection: $color)
                    RoundedRectangle(cornerRadius: 10).fill(color).frame(height: 32)
                }

                SectionHeader("弹窗与浮层")
                MiuixCard {
                    HStack {
                        MiuixButton(title: "Alert") { showAlert = true }
                        MiuixButton(title: "BottomSheet", primary: false) { showSheet = true }
                    }
                    Text("iOS 端采用与 MIUIX 一致的圆角卡片、分组与材质风格；Android 端完整集成了 MIUIX 0.9.5-rc08 全部基础、扩展、菜单、弹窗与玻璃组件。")
                        .font(.caption).foregroundColor(.secondary)
                }
            }
            .navigationTitle("组件")
            .alert("MIUIX 风格弹窗", isPresented: $showAlert) {
                Button("确定", role: .cancel) {}
            } message: { Text("Android 端对应 OverlayDialog / WindowDialog") }
            .sheet(isPresented: $showSheet) {
                NavigationStack {
                    VStack(alignment: .leading, spacing: 12) {
                        Text("底部抽屉").font(.title2.bold())
                        Text("Android 端对应 OverlayBottomSheet / GlassBottomSheet")
                            .font(.subheadline).foregroundColor(.secondary)
                        Spacer()
                    }
                    .padding()
                    .toolbar { ToolbarItem(placement: .topBarTrailing) { Button("完成") { showSheet = false } } }
                }
                .presentationDetents([.medium])
            }
        }
    }
}

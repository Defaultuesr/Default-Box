# Default Box

> 安卓 & iOS 端免费 AI 聚合、自定义模型、本地文件访问与全能工具箱。类似暮光工具箱，支持自添加任意 OpenAI 兼容 AI。

## 功能特性

- **多家免费 / 开放 AI**：内置 14 家大厂与开放平台（DeepSeek、通义千问、智谱 GLM、腾讯混元、百度千帆、讯飞星火、Kimi、MiniMax、豆包方舟、Gemini、Groq、OpenRouter Free、Pollinations 免 Key、Ollama 本地），支持流式输出、模型切换、连接测试。
- **自添加 AI**：任意 OpenAI Chat Completions 兼容接口（自建中转、局域网模型、私有部署），可配置 Base URL、模型名、API Key、自定义请求头。
- **本地文件访问**：Android 端通过 SAF / MediaStore / 应用私有目录访问本地文件；iOS 端通过系统文件选择器导入。支持文本预览、图片压缩、SHA-256/MD5 校验、打开文件、附加到 AI 对话（文本与图片多模态）。
- **全能工具箱**：Base64 / URL / HEX / Unicode 编解码、文本统计与哈希、正则匹配、JSON 格式化、时间戳转换、颜色拾取与 RGB/HSL 转换、DNS 与 HTTP 探测、设备信息、密码/UUID 生成。
- **MIUIX 全量 UI**：Android 端基于 [MIUIX 0.9.5-rc08](https://compose-miuix-ui.github.io/miuix/zh_CN/components/) 全模块（`miuix-ui`、`miuix-preference`、`miuix-glass`、`miuix-icons-symbol`、`miuix-material`、`miuix-blur`、`miuix-squircle`、`miuix-nav`），内置「组件」展示页覆盖基础、扩展、菜单、弹窗、窗口与玻璃组件。
- **主题**：跟随系统 / 浅色 / 深色；所有 API Key 与数据仅保存在本机。

## 目录结构

```
app/                       Android 原生应用（Kotlin + Compose + MIUIX）
ios/                       iOS 应用（SwiftUI + XcodeGen project.yml）
.github/workflows/         GitHub Actions：构建 APK 与 IPA 并发布 Release
```

## 构建

### Android APK

要求 JDK 21、Android SDK Platform `37.2`、Build-Tools `37.0.0`：

```bash
./gradlew assembleRelease
# 输出：app/build/outputs/apk/release/app-release.apk
```

### iOS IPA（GitHub Actions）

Linux 环境无法编译 iOS，因此 IPA 由 GitHub Actions 的 macOS 运行器构建：

1. 推送代码并点击 Actions → **Build Release (APK + IPA)** → **Run workflow**；或推送 `v*` 标签自动触发。
2. Workflow 会：
   - `ubuntu-latest` 构建 Android Release APK；
   - `macos-15-intel` 使用 `xcodegen` 生成工程并执行 `xcodebuild archive`，产出 `DefaultBox.ipa`；
   - 将两个安装包以 `DefaultBox-v1.0.0-android.apk` / `DefaultBox-v1.0.0-ios.ipa` 名称上传到同一个 GitHub Release。

**真机安装所需的 Apple 签名（可选）**  
未配置签名密钥时，Actions 会产出**未签名 IPA**（可用于重签名分发）。如需可直接安装到真机的 IPA，请在仓库 **Settings → Secrets and variables → Actions** 中添加：

| Secret | 说明 |
| --- | --- |
| `IOS_CERTIFICATE_P12` | 开发者证书 `.p12` 的 Base64 |
| `IOS_CERTIFICATE_PASSWORD` | `.p12` 密码 |
| `IOS_PROVISION_PROFILE` | Ad Hoc / Development `.mobileprovision` 的 Base64 |
| `IOS_TEAM_ID` | Apple Developer Team ID |

配置后 Workflow 会自动导入钥匙串并使用 `ad-hoc` 方式签名导出 IPA。

## 下载

前往 [Releases](https://github.com/Defaultuesr/Default-Box/releases/tag/v1.0.0) 下载 `DefaultBox-v1.0.0-android.apk` 与 `DefaultBox-v1.0.0-ios.ipa`。

## 许可

Apache-2.0

<p align="center">
  <img src="Design/AppIcon/renders/orbit.png" alt="Mote App" width="96">
</p>

<h1 align="center">Mote 全平台客户端</h1>

<!-- no-claude-badge:start -->
<p align="center">
  <a href="https://github.com/usxs/mote-app/releases/latest"><img src="https://img.shields.io/github/v/release/usxs/mote-app?label=release&color=9B3520" alt="Latest release"></a>
  <a href="./LICENSE"><img src="https://img.shields.io/badge/License-MITNC--1.0-dc2626.svg" alt="License: MITNC-1.0"></a>
  <a href="./CLAUDE.md"><img src="https://img.shields.io/badge/Anthropic_Claude-Prohibited-111827.svg" alt="Anthropic Claude: Prohibited"></a>
</p>
<p align="center">
  <img src="https://img.shields.io/badge/iOS%2017%2B%20%7C%20iPadOS-111827?logo=apple&logoColor=white" alt="iOS 17+ / iPadOS">
  <img src="https://img.shields.io/badge/Android%208.0%2B-3DDC84?logo=android&logoColor=white" alt="Android 8.0+">
  <img src="https://img.shields.io/badge/Swift%206%20%7C%20Kotlin%202.1-F05138?logo=swift&logoColor=white" alt="Swift 6 / Kotlin 2.1">
  <a href="https://github.com/usxs/mote"><img src="https://img.shields.io/badge/server-Mote-9B3520" alt="Mote server"></a>
</p>
<!-- no-claude-badge:end -->

<p align="center"><a href="#中文">中文</a> · <a href="#english">English</a></p>

Mote 自托管博客的原生多端管理客户端。iOS / iPadOS 使用 SwiftUI，Android 使用 Jetpack Compose，两端共享同一套 Mote Admin API。网络请求仍由各自内置的 URLSession / HttpURLConnection 完成；Android 额外使用 Coil 加载需要鉴权的远端图片。

**当前版本：0.4.1 全平台 Beta** · iOS 17.0+ · iPadOS 17.0+ · Android 8.0 (API 26)+ · Swift 6 / Kotlin 2.1

> 需要服务端支持 `POST /api/admin/mobile/bind`，并在后台「系统 → 移动端 App」中生成绑定二维码。

<p align="center">
  <img src="docs/screenshots/editor.png" width="220" alt="iOS Markdown editor">
  <img src="docs/screenshots/more.png" width="220" alt="iOS More">
  <img src="docs/screenshots/android-dashboard.png" width="220" alt="Android dashboard">
  <img src="docs/screenshots/android-dark.png" width="220" alt="Android dark mode">
  <img src="docs/screenshots/android-editor.png" width="220" alt="Android Markdown editor">
  <img src="docs/screenshots/android-moments.png" width="220" alt="Android moments">
</p>

## 中文

### 平台支持

| 平台 | 状态 | 说明 |
| --- | --- | --- |
| iPhone | Beta | iOS 17+，竖屏手机布局，原生键盘 Markdown 工具栏 |
| iPadOS | Beta | 自适应宽屏布局、四列统计、横竖屏 |
| iPhone Duo / 折叠屏 iPhone | Beta | 按可用宽度自适应，展开后自动使用宽屏布局 |
| Android 手机 | Beta | Android 8.0+，Material 3，深色模式 + 液态玻璃底栏 |
| Android 折叠屏 / 平板 | Beta | 宽屏内容居中限宽 760dp；暂未提供 iPad 式侧栏双栏 |
| HarmonyOS | 暂未提供 | 当前环境没有 DevEco Studio / HarmonyOS SDK，按计划取消 |

Android 与 iOS 使用同一套信息架构和视觉语言：扫码优先绑定、启动门控、概览仪表盘、五项底栏（仪表盘 / 内容 / 瞬间 / 审核 / 更多）与详情页。两端都提供完整的文章 / 瞬间 / 审核 / 媒体 / 页面 / 导航管理流程，不再区分“只读端”和“创作端”。HarmonyOS 因当前环境没有 DevEco Studio / HarmonyOS SDK，按计划取消。

### 功能

- **统一启动门控**：读取 Keychain / Android Keystore、校验站点、拉取仪表盘完整快照后才显示主界面；正常连接时不会渲染默认域名或半成品卡片，断网时改用带“未连接”横幅的离线主界面。
- **超时与离线**：启动最多等待 20 秒；超时或断网时进入主界面并显示“未连接”横幅，可随时重试；身份校验连续失败 3 次会回到扫码页并弹窗提示。
- **扫码绑定**：VisionKit / CameraX 扫描后台生成的二维码，校验 `GET /api/auth/me` 的 `scope == "write"` 后加密保存；兼容 `mote://bind?url=...&key=...` 与手动输入。
- **仪表盘**：站点信息、文章 / 瞬间 / 评论 / 媒体统计、发布趋势、最近动态；iPad 使用自适应侧栏 + 多列，Android 宽屏居中限宽。
- **内容创作（双端）**：文章分类筛选、Markdown 编辑器、本地草稿、服务端渲染预览、封面与正文图片上传、分类 / 标签 / 定时发布 / 置顶 / 评论开关 / 隐藏 / 加密；文章删除会移入回收站，支持恢复、彻底删除、清空与修订历史查看 / 恢复。
- **瞬间 / 页面 / 导航（双端）**：瞬间支持快速发布、草稿、多图、置顶与隐藏，以及回收站恢复 / 彻底删除；页面支持编辑、回收站与修订历史；导航支持分组与排序。
- **审核与友链（双端）**：底栏「审核」合并评论审核与友链审核，展示待审核总数角标（iOS 原生角标 / Android 同款红色角标）；支持评论通过 / 拒绝 / 删除与回复，友链通过 / 拒绝（可填拒绝原因）/ 删除 / 详情。
- **媒体库（双端）**：上传、删除、分组管理与分组筛选、移动分组、批量选择 / 移动 / 删除、ALT 编辑，并支持复制链接与 Markdown。
- **瞬间互动（双端）**：查看点赞数 / 评论数 / 待审数，展开评论并回复；站长回复显示认证徽章。
- **深色与动效（双端）**：跟随系统或手动切换浅色 / 深色；采用更克制的 Apple 风格浅色 / 深色配色与连续曲率圆角，页面切换、卡片入场与按钮按压使用更短时长、更小位移的原生动效，并支持系统「减弱动态效果」。
- **关于与更新（双端）**：展示当前版本与 GitHub 最新 Release；发现新版本时 Android 可直接下载 APK，iOS 跳转 Release 页面。
- **启动快照保护**：App 进入后台时覆盖为品牌奶油色，避免系统启动快照泄露旧页面或造成冷启动闪烁。

### 下载

从 [Releases](https://github.com/usxs/mote-app/releases/latest) 下载：

- `Mote-0.4.1-unsigned.ipa`：iOS / iPadOS 通用包，**未签名**，需自行重签。
- `Mote-Android-0.4.1.apk`：Android Beta，使用本地 debug key 签名，可直接侧载。
- `Mote-0.4.1-source.zip`：双端源码快照。
- `SHA256SUMS-0.4.1.txt`：校验和。

#### iOS / iPadOS

未签名 IPA 不包含开发者证书，需要：

1. 使用 Sideloadly / AltStore 等工具，以你自己的 Apple ID 重签；或
2. 使用 Xcode 打开源码，在 `Signing & Capabilities` 中选择 Team 后真机运行。

#### Android

1. 允许浏览器或文件管理器“安装未知应用”。
2. 安装 APK；如系统提示“Play Protect 未知来源”，选择仍要安装。
3. 扫描后台生成的绑定二维码，或手动输入站点地址与 `msk_` 写入 Key。

> Release APK 使用 debug key 签名，仅用于 Beta 侧载，不适合直接上架。

### 冷启动数据流

iOS 与 Android 都采用同一套状态机：

```text
启动
  → loading（品牌加载页，不挂载主界面）
  → 读取本地凭据
      ├─ 无凭据 → unbound（绑定页）
      └─ 有凭据 → 校验 me + site + 完整仪表盘快照
            ├─ 全部成功 → ready（淡入主界面）
            └─ 超时 / 失败 → error（重试或解绑）
```

关键约束：

- `dashboard.hasLoaded` 只在 `stats`、`insights`、最近文章 / 瞬间 / 评论全部落定后置为 `true`。
- `AppRootView` 在 `hasLoaded == false` 时只渲染加载页，不挂载 `MainTabView`。
- 重试与切换站点会递增 generation，旧请求即使晚到也不能写回新页面。
- iOS 启动屏只保留 `#F7F4EE` 背景，避免默认卡片或旧页面快照；SwiftUI 加载页再显示品牌图标、旋转弧线与提示文案。

### 安全

- iOS API Key 仅保存在系统 Keychain；Android 使用 Android Keystore AES-GCM 加密后保存在私有 SharedPreferences。
- 绑定二维码等同于超级管理员凭证。每次生成都会创建新的 `write` Key，明文只展示一次。
- 绑定前必须校验 `authenticated == true` 与 `scope == "write"`。
- 解绑只清除本机凭据；服务端对应的 API Key 仍需在后台手动删除。
- 私有站点媒体通过带 `X-API-Key` 的请求加载；iOS 使用 `URLRequest`，Android 使用自带的 `MoteImage`，不使用无法附加 Header 的默认图片组件。
- Android 允许自托管场景下的局域网 HTTP（Manifest 显式开启 cleartext），公网部署仍建议使用 HTTPS。

### 构建

#### iOS / iPadOS

```bash
xcodebuild -project Mote.xcodeproj \
  -scheme Mote \
  -sdk iphonesimulator \
  -destination 'generic/platform=iOS Simulator' \
  -derivedDataPath build build
```

#### Android

```bash
cd android
./gradlew assembleRelease
```

需要 JDK 17、Android SDK 36。产物位于 `android/app/build/outputs/apk/release/app-release.apk`。

### 主题

- 浅色：背景 `#FAF6F0`，卡片 `#FFFFFF`，强调色 `#9B3520`，正文 `#1F1D1B`，分割线 `#EAE2D6`。
- 深色：背景 `#161513`，卡片 `#22201D`，强调色 `#EFA078`，正文 `#F4EFE6`，分割线 `#2E2B27`。
- 启动页使用 `#F7F4EE`。
- 字体：标题统一使用内置的得意黑（Smiley Sans Oblique，400，中英文同一字体，不做合成加粗）；正文、按钮与控件继续使用系统字体。

### 目录

```text
Mote.xcodeproj
Mote/                  iOS / iPadOS SwiftUI 客户端
  App/                 应用入口、启动门控与根视图
  Models/              Response DTO、Request DTO 与会话模型
  Services/            APIClient、Keychain、二维码解析、图片处理、草稿存储
  ViewModels/          绑定、仪表盘、内容、瞬间、评论、媒体、页面、导航
  Views/               绑定、仪表盘、内容/编辑器、瞬间、评论、媒体、页面、导航、更多
  Theme/               暖纸张 + 陶土红动态主题与通用组件
  Assets.xcassets      AppIcon、LaunchLogo 与 AccentColor
Support/               Info.plist 与本地化
android/               Android Jetpack Compose 客户端
  app/src/main/java/com/usxs/mote/android/
    data/              MoteApi、SessionStore（Keystore AES-GCM）
    ui/theme/          MoteTheme
Design/AppIcon/        AppIcon 概念、源文件与成品
```

### 版本

- `0.4.1`：双端视觉与交互刷新，采用更克制的 Apple 风格浅色 / 深色配色、连续曲率圆角与统一的卡片 / 按钮 / 输入框 / 弹窗样式；缩短页面与控件动效时长、减小位移并支持系统「减弱动态效果」；补齐字体回退与深色模式对比度；同步版本号 0.4.1。
- `0.4.0`：适配 Mote 1.0.6，移除专题功能与相关 API 调用，文章筛选改为分类；底栏「评论」升级为「审核」，合并评论审核与友链审核并展示待审核总数角标（iOS 原生角标 / Android 同款红色角标）；新增友链审核、媒体库分组 / 移动 / 批量删除 / ALT 编辑、文章与瞬间及页面回收站、文章与页面修订历史；瞬间支持置顶与隐藏；「更多」页补齐媒体库、回收站、页面与导航入口；「关于」页新增 GitHub 最新版本检测与下载入口；标题字体改用内置得意黑（Smiley Sans Oblique，OFL）。
- `0.3.7`：瞬间图片改为应用内全屏灯箱：iOS 支持双击 / 捏合缩放、拖动和下滑关闭；Android 支持双击 / 捏合缩放与拖动，列表和详情页不再跳出独立预览页。
- `0.3.6`：继续压缩 Android 顶栏图标按钮：可见圆从 30dp 缩到 26dp，图标 15–16dp，但外层保留 44dp 触控热区，点按范围不跟着缩小；Material `IconButton` 的固定布局留白改为只扩大点击区域，不再把可见按钮撑大。
- `0.3.5`：修复 Android 版本号仍硬编码显示 0.3.3 的问题：更多页、关于页与请求 User-Agent 全部改为读取 `BuildConfig.VERSION_NAME`；站点信息页不再用客户端版本做兜底。iOS 同步版本号。
- `0.3.4`：Android 仪表盘补齐发布趋势、内容洞察与最近动态，移除底部的下拉 / 刷新提示；启动改为完整快照门禁，彻底消除进入时闪现有默认数据的问题；扫码绑定与重新绑定按 iOS 重新设计，拉开右上角扫码和刷新按钮的间距；补齐 `mote://bind` 深链；启动错误页与 iOS 对齐。iOS 同步版本号。
- `0.3.3`：Android 新增深色模式、液态玻璃五项底栏与页面动效；补齐文章编辑、瞬间发布 / 编辑 / 草稿 / 多图、评论审核与回复、媒体上传、页面和导航管理，与 iOS 使用同一套业务逻辑；修正仪表盘把连接状态误写成“已发布”的问题；瞬间图标与 iOS 对齐为横向闪电。
- `0.3.2`：修复瞬间列表图片溢出卡片的问题：单图保持 240pt 上限，宽图 / 竖图 / 多图网格均按内容区裁切，不再侵入卡片内边距或越过卡片边界。
- `0.3.1`：修复瞬间列表在待审数为 0 时因缺少 `pending_comment_count` 导致的“无法解析数据”；启动页改为本地化“Mote / 正在连接站点…”，支持系统浅色 / 深色；启动最多等待 20 秒，超时或断网进入主界面并显示“未连接”横幅；身份校验连续失败 3 次回到扫码页并弹窗提示。
- `0.3.0`：瞬间支持点赞与评论；双端显示点赞 / 评论 / 待审数量，支持查看评论与站长回复；站长回复显示认证徽章；评论列表标注目标文章或瞬间。
- `0.2.2`：Android 端按 iOS 端完整移植绑定流程、五项底栏、仪表盘、内容 / 瞬间 / 评论页面与视觉语言；新增 CameraX + ZXing 扫码与深链绑定。
- `0.2.1`：Android 端统一使用 iOS 品牌图标，移除绑定页底部多余的平台文案；更新 Android 截图与全平台说明。
- `0.2.0`：全平台 Beta。新增 Android / 折叠屏客户端与 iPadOS 自适应布局；iOS 与 Android 均加入“加载完成前不挂载主界面”的启动门控、5 秒超时、完整快照判定、启动快照保护与错误重试；iPad 支持四列统计与横屏；Android 支持宽度 / 折痕驱动的双栏。
- `0.1.7`：移除仪表盘快捷操作区，精简首屏内容；键盘 Markdown 工具栏恢复更明显的液态玻璃质感，增加玻璃高光描边与柔和投影。
- `0.1.6`：进一步完善键盘液态玻璃工具栏：底部指针改为更尖的水滴，修正玻璃层宽度未参与布局导致的弹出跳变；修复点击工具栏按钮误收键盘、图片选择弹窗不出现的问题。
- `0.1.5`：键盘 Markdown 工具栏升级为 iOS 液态玻璃风格。
- `0.1.4`：文章正文编辑器改为原生 SwiftUI TextEditor，恢复键盘上方 Markdown 快捷键。
- `0.1.3`：修复瞬间页超宽图片撑破卡片；支持点击输入框外收起键盘。
- `0.1.2`：扫码绑定成功后自动关闭扫码页；绑定请求上报设备型号与系统版本。
- `0.1.1`：统一 App 内外 Logo，AppIcon 去除 alpha 通道。
- `0.1.0`：首个 iOS 公开版本。
- Release 页面：<https://github.com/usxs/mote-app/releases>

## English

### Overview

Native multi-platform admin clients for self-hosted [Mote](https://github.com/usxs/mote) blogs. iOS/iPadOS is built with SwiftUI; Android uses Jetpack Compose. Both share the Mote Admin API. Networking stays on URLSession / HttpURLConnection; Android additionally uses Coil for authenticated remote images.

**Version 0.4.1 Multi-platform Beta** · iOS 17.0+ · iPadOS 17.0+ · Android 8.0 (API 26)+ · Swift 6 / Kotlin 2.1

> Requires a Mote server with `POST /api/admin/mobile/bind` and the “System → Mobile App” pairing entry.

### Platforms

| Platform | Status | Notes |
| --- | --- | --- |
| iPhone | Beta | iOS 17+, native Liquid Glass Markdown keyboard toolbar |
| iPadOS | Beta | Adaptive wide layout, four-column metrics, portrait + landscape |
| iPhone Duo / foldable iPhone | Beta | Responds to available width; wide layout when unfolded |
| Android phones | Beta | Android 8.0+, Material 3, dark mode, Liquid Glass bottom bar |
| Android foldables / tablets | Beta | Content centered at a 760dp max width; no iPad-style sidebar yet |
| HarmonyOS | Not available | No DevEco Studio / HarmonyOS SDK in the build environment; cancelled by design |

The Android client mirrors the iOS information architecture and visual system: QR-first pairing, launch gating, the overview dashboard, a five-tab bottom bar (Dashboard / Content / Moments / Review / More), and full detail flows. Both clients now support the complete authoring and moderation workflow for posts, moments, review, media, pages, and navigation.

### Highlights

- **Launch gate:** credentials, site metadata, and the complete dashboard snapshot must be ready before the main UI mounts; on a dead connection the app opens a dedicated offline screen with retry. No default hostname or half-filled cards are rendered during loading.
- **Timeout + offline:** launch waits up to 20 seconds; on timeout or network failure the shell opens with an “Offline” banner and retry. Three failed identity checks return to pairing with an alert.
- **Pairing:** QR scan with `GET /api/auth/me` scope validation, Keychain on Apple platforms, Android Keystore AES-GCM on Android.
- **Adaptive layout:** iPad four-column metrics and landscape; Android centers wide content at a 760dp max width.
- **Authoring on both platforms:** category filters, Markdown editor, preview, covers and inline images, categories/tags, scheduling, pinning, comments, visibility, and encryption; deleted posts go to the recycle bin with restore, permanent delete, empty-all, and post revision history.
- **Moments, pages, navigation:** moments support quick publishing, drafts, multi-image posts, pin/hide, and recycle bin; pages support editing, recycle bin, and revision history; navigation supports groups and ordering.
- **Review + friend links:** the Review tab combines comment moderation and friend-link review with a total pending badge (native iOS badge / matching red badge on Android); approve, reject (with optional reason), delete, and view details.
- **Media library:** upload, delete, group management and filtering, move between groups, batch select/move/delete, ALT editing, and copy link/Markdown.
- **About + updates:** shows the current version and the latest GitHub release; Android can download the APK directly while iOS opens the release page.
- **Dark mode + motion:** system or manual light/dark appearance; a calmer Apple-inspired light/dark palette and continuous squircle corners, with shorter, subtler page, card, and press animations that respect the system Reduce Motion setting.
- **Snapshot privacy:** the app covers itself with the brand canvas when backgrounded, so launch snapshots never expose an old screen.

### Downloads

From [Releases](https://github.com/usxs/mote-app/releases/latest):

- `Mote-0.4.1-unsigned.ipa` — universal iOS/iPadOS build, unsigned; re-sign before installing.
- `Mote-Android-0.4.1.apk` — debug-signed Android beta for sideloading.
- `Mote-0.4.1-source.zip` — source snapshot for both clients.
- `SHA256SUMS-0.4.1.txt` — checksums.

### Build

```bash
# iOS / iPadOS
xcodebuild -project Mote.xcodeproj \
  -scheme Mote \
  -sdk iphonesimulator \
  -destination 'generic/platform=iOS Simulator' \
  -derivedDataPath build build

# Android
cd android
./gradlew assembleRelease
```

Android requires JDK 17 and Android SDK 36.

### Theme

- Light: canvas `#FAF6F0`, card `#FFFFFF`, accent `#9B3520`, text `#1F1D1B`, separator `#EAE2D6`.
- Dark: canvas `#161513`, card `#22201D`, accent `#EFA078`, text `#F4EFE6`, separator `#2E2B27`.
- Launch screen: follows the system light/dark appearance (cream `#FAF6F0` / ink `#161513`).

### Changelog

- `0.4.1` — Visual and interaction refresh on both clients: a calmer Apple-inspired light/dark palette, continuous squircle corners and unified card/button/input/dialog styling; shorter, smaller-travel animations with Reduce Motion support; completed font fallbacks and dark-mode contrast; version synced to 0.4.1.
- `0.4.0` — Adapted for Mote 1.0.6: removed the topics feature and its API calls, switched post filtering to categories; renamed the Comments tab to Review, merging comment moderation and friend-link review with a total pending badge (native iOS badge / matching red badge on Android); added friend-link review, media groups / move / batch delete / ALT editing, recycle bins for posts, moments, and pages, and revision history for posts and pages; moments now support pinning and hiding; More now includes Media, Recycle Bin, Pages, and Navigation; About checks the latest GitHub release and offers a download entry; headings now use bundled Smiley Sans Oblique (OFL).
- `0.3.7` — Moment images now open in an in-app full-screen lightbox. iOS adds double-tap/pinch zoom, panning, and swipe-down dismiss; Android adds double-tap/pinch zoom and panning from both the list and detail screens instead of a separate preview page.
- `0.3.6` — Further shrank the Android top-bar icon buttons to a 26dp visible circle with 15–16dp glyphs, while keeping a 44dp touch target. The fixed Material `IconButton` layout padding no longer inflates the visible button.
- `0.3.5` — Fixed Android still displaying 0.3.3: the More page, About page, and request User-Agent now read `BuildConfig.VERSION_NAME`; the site info page no longer falls back to the client version. iOS version synced.
- `0.3.4` — Android dashboard now includes publishing trends, insights, and recent activity; removed the pull-to-refresh hint; launch waits for a complete snapshot so placeholder data never flashes; pairing and re-pairing were rebuilt against the iOS flow with better spacing between the QR and refresh buttons; added `mote://bind` deep links; aligned the launch error screen with iOS. iOS version synced.
- `0.3.3` — Android gained dark mode, a Liquid Glass five-tab bar, and page transitions; added full post editor, moment composer/editor/drafts/multi-image upload, comment moderation and replies, media upload, pages, and navigation management with the same business logic as iOS; fixed the dashboard showing a hard-coded “Published” state; aligned the Moments bolt icon with iOS.
- `0.3.2` — Fixed Moment images overflowing their card: single images stay capped at 240pt, while wide, tall, and multi-image grids are clipped to the content column and never cross the card padding or bounds.
- `0.3.1` — Fixed the Moments list failing to decode when `pending_comment_count` is omitted (zero pending); localized launch screen (“Mote / Connecting…”), dynamic light/dark launch colors, 20-second timeout with an offline shell and retry banner, and three failed identity checks returning to pairing with an alert.
- `0.3.0` — Moments now support likes and comments; both clients show like/comment/pending counts, comment lists, and owner replies with a verified badge; comment rows label their target post or moment.
- `0.2.2` — Ported the iOS pairing flow, five-tab shell, dashboard, content/moments/comments pages, and visual language to Android; added CameraX + ZXing QR scanning and deep-link pairing.
- `0.2.1` — Unified the Android brand mark with the iOS AppIcon and removed the extra platform footer from the Android pairing screen; refreshed Android screenshots.
- `0.2.0` — Multi-platform beta: Android foldable client, iPadOS adaptive layout, launch gating on both platforms, 5-second timeout, full-snapshot readiness, and snapshot privacy.

### Structure

`Mote/` contains the SwiftUI client (`App`, `Models`, `Services`, `ViewModels`, `Views`, `Theme`, `Assets.xcassets`), `Support/` holds Info.plist and localizations, and `android/` contains the Compose client with `data/` (API + encrypted session store), `ui/theme/`, and the dashboard/bind UI.

### Releases

<https://github.com/usxs/mote-app/releases>

## License

[MITNC-1.0](LICENSE) © 2026 StarSpace

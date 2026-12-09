# Mote iOS

[中文](#中文) · [English](#english)

<img src="Design/AppIcon/renders/orbit.png" width="96" align="right" alt="Mote iOS icon">

Mote 自托管博客的原生 iOS 管理端。单站点、竖屏、零第三方依赖，面向随时记录与移动端站点管理。

**当前版本：0.1.7 (8)** · 最低 iOS 17.0 · Swift 6 · SwiftUI

> 需要服务端支持 `POST /api/admin/mobile/bind`，并在后台「系统 → 移动端 App」中生成绑定二维码。

<p align="center">
  <img src="docs/screenshots/editor.png" width="240" alt="Markdown editor">
  <img src="docs/screenshots/more.png" width="240" alt="More">
</p>

## 中文

### 功能

- **扫码绑定**：VisionKit 扫描后台生成的二维码，校验 `GET /api/auth/me` 的 `scope == "write"` 后写入 Keychain；兼容 `mote://bind?url=...&key=...`，并提供手动输入兜底。
- **仪表盘**：站点信息、文章 / 瞬间 / 评论 / 媒体统计、发布趋势和最近动态。
- **内容创作**：文章分页与筛选、Markdown 编辑器、本地草稿、服务端渲染预览、封面与正文图片上传；全量更新时保留状态、发布时间与加密文章密文。
- **瞬间**：快捷图文发布、本地搜索与状态筛选、多图网格与全屏预览、编辑与删除。
- **评论审核**：待审核 / 已通过 / 垃圾 / 已拒绝筛选，左滑与详情页审核操作，Tab 待审核红点。
- **媒体库**：缩略图网格、搜索与分页、相册选图转 JPEG 上传、详情、复制链接 / Markdown、删除。
- **独立页面与导航**：页面编辑、分组与条目增删改、排序。
- **App 信息**：版本、更新内容、更新提醒与 GitHub Release 检查。

### 安全

- API Key 仅保存在系统 Keychain，不写入 `UserDefaults`，也不参与日志输出。
- 绑定二维码等同于超级管理员凭证。每次生成都会创建新的 `write` Key，明文只展示一次。
- 绑定前必须调用 `GET /api/auth/me` 校验 `authenticated == true` 与 `scope == "write"`，通过后才写入 Keychain。
- 解绑只清除本机 Keychain；服务端对应的 API Key 仍需在后台手动删除。
- 私有站点媒体通过带 `X-API-Key` 的 `URLRequest` 加载，不使用无法附加 Header 的 `AsyncImage`。

### 安装

#### 从 Release 安装

下载 `Mote-0.1.7-unsigned.ipa`。该构建**未签名**，不包含任何开发者证书，需要自行签名后安装：

1. 使用 Sideloadly / AltStore 等工具，以你自己的 Apple ID 重签；或
2. 使用 Xcode 打开源码，在 `Signing & Capabilities` 中选择你的 Team，连接 iPhone 后运行。

> 未签名 IPA 无法直接双击安装，这是 iOS 的签名机制决定的。

#### 从源码构建

```bash
xcodebuild -project Mote.xcodeproj \
  -scheme Mote \
  -sdk iphonesimulator \
  -destination 'generic/platform=iOS Simulator' \
  -derivedDataPath build build
```

真机运行请在 Xcode 中配置 Team。工程仅使用 Apple 原生框架：SwiftUI、Swift Charts、VisionKit、PhotosUI、WebKit。

### 绑定站点

1. 启动 Mote 服务端并登录后台。
2. 打开「系统 → 移动端 App」，生成绑定二维码。
3. App 首次启动时扫码，或使用“手动输入站点与 Key”。
4. 绑定成功后，站点信息会写入 Keychain，后续启动自动恢复。

局域网 HTTP 调试已通过 `NSAppTransportSecurity.NSAllowsLocalNetworking = YES` 放行；公网部署请使用 HTTPS。

### 主题

- 浅色：背景 `#FAF6F0`，卡片 `#FFFFFF`，强调色 `#9B3520`，正文 `#1F1D1B`，分割线 `#EAE2D6`。
- 深色：背景 `#161513`，卡片 `#22201D`，强调色 `#EFA078`，正文 `#F4EFE6`，分割线 `#2E2B27`。
- 颜色集中在 `Mote/Theme/AppTheme.swift`，由动态 `UIColor` 自动适配深浅色；Tab、导航、按钮、卡片、状态标签与 Markdown 预览共用同一套变量。

### 目录

```text
Mote.xcodeproj
Mote/
  App/            应用入口与根视图
  Models/         Response DTO、Request DTO 与会话模型
  Services/       APIClient、Keychain、二维码解析、图片处理、草稿存储
  ViewModels/     绑定、仪表盘、内容、瞬间、评论、媒体、页面、导航
  Views/          绑定、仪表盘、内容/编辑器、瞬间、评论、媒体、页面、导航、更多
  Theme/          暖纸张 + 陶土红动态主题与通用组件
  Assets.xcassets AppIcon 与 AccentColor
Support/          Info.plist 与本地化
Design/AppIcon/   AppIcon 概念、源文件与成品
```

### 版本

- `0.1.7`：移除仪表盘快捷操作区，精简首屏内容；键盘 Markdown 工具栏恢复更明显的液态玻璃质感，增加玻璃高光描边与柔和投影，并继续使用原生 Liquid Glass / 超薄材质降级、自定义“更多”菜单和横向展开动画。
- `0.1.6`：进一步完善键盘液态玻璃工具栏：底部指针改为更尖的水滴，修正玻璃层宽度未参与布局导致的弹出跳变，重新分配“先浮起水滴、再横向铺展”的两段弹簧；同时修复点击工具栏按钮会误收键盘、导致图片选择弹窗不出现的问题。H1/H2、加粗、斜体、链接、图片、引用、列表及“更多”菜单功能保持不变。
- `0.1.5`：键盘 Markdown 工具栏升级为 iOS 液态玻璃风格，聚焦时从键盘上方正中冒出水滴并横向铺展，失焦时收拢成水滴后沉入键盘；iOS 26 使用原生 Liquid Glass，低版本降级为超薄材质，并加入按压缩放与轻触觉反馈。同步优化「重新绑定站点」弹窗的间距、文案与双胶囊按钮。
- `0.1.4`：重写文章正文编辑器为原生 SwiftUI TextEditor，恢复 iOS 原生键盘上方的 Markdown 快捷键浮层；H1/H2、加粗、斜体、链接、图片、引用、列表直接显示，行内代码、代码块、撤销/重做收进“更多”菜单，避免按钮被屏幕边缘裁切。
- `0.1.3`：修复瞬间页超宽图片撑破卡片的问题；文章编辑器正文恢复 Markdown 快捷键工具栏（H1/H2、加粗、斜体、链接、图片、行内代码、代码块、引用、列表、撤销/重做）；支持点击输入框外的任意位置收起键盘，并完善列表与编辑页的滚动收键盘体验；精简绑定页布局并重新平衡页面留白。
- `0.1.2`：扫码绑定成功后自动关闭扫码页；绑定请求上报设备型号与系统版本，配合服务端 v0.6.1 查看设备 IP、最近访问时间并一键移除。
- `0.1.1`：App 内外 Logo 统一使用同一套「暖纸张 + 陶土红 orbit」图形，并为 AppIcon 去除 alpha 通道。
- `0.1.0`：首个公开版本，覆盖仪表盘、内容/瞬间创作、Markdown 预览、媒体库、评论审核、独立页面与导航管理。
- Release 页面：<https://github.com/usxs/mote-app/releases>

## English

### Overview

A native iOS admin app for self-hosted [Mote](https://github.com/usxs/mote) blogs. Single-site, portrait-only, built with SwiftUI and Swift 6, with zero third-party dependencies.

**Version 0.1.7 (8)** · iOS 17.0+ · Swift 6 · SwiftUI

> Requires a Mote server with `POST /api/admin/mobile/bind` and the “System → Mobile App” pairing entry.

### Features

- **QR pairing** with VisionKit, validated against `GET /api/auth/me` (`scope == "write"`) and stored in the Keychain. Supports `mote://bind?url=...&key=...` and manual entry.
- **Dashboard** with site status, content metrics, publishing insights, and recent activity.
- **Posts**: paginated filtering, Markdown editor, local drafts, server-rendered preview, cover/body image upload, and full-update safety (status, publish date, encrypted content preserved).
- **Moments**: quick text/image publishing, local search and status filters, multi-image grid, full-screen preview, edit and delete.
- **Comments**: pending/approved/spam/rejected filters, swipe actions, detail moderation sheet, and a pending badge.
- **Media library**: thumbnail grid, search and pagination, photo-to-JPEG upload, details, copy link/Markdown, delete.
- **Pages & navigation**: page editing, nav group/item CRUD, and reordering.
- **App info**: version, release notes, update reminders, and GitHub Release check.

### Security

- API keys live in the system Keychain only; never in `UserDefaults` or logs.
- A pairing QR code is equivalent to a super-admin credential. Each generation creates a new write-scoped API key, shown once.
- The app verifies `authenticated == true` and `scope == "write"` via `GET /api/auth/me` before storing the key.
- Unbinding clears local Keychain data only; revoke the server-side key in Mote separately.
- Private-site media is loaded with an authorized `URLRequest`; `AsyncImage` is intentionally not used.

### Installation

Download `Mote-0.1.7-unsigned.ipa` from the Releases page. The build is **unsigned** and contains no developer certificate. Re-sign it with your Apple ID using Sideloadly/AltStore, or build from source with your Xcode team configured.

```bash
xcodebuild -project Mote.xcodeproj \
  -scheme Mote \
  -sdk iphonesimulator \
  -destination 'generic/platform=iOS Simulator' \
  -derivedDataPath build build
```

### Pairing

1. Start the Mote server and open the admin UI.
2. Go to “System → Mobile App” and generate a pairing QR code.
3. Scan it on first launch, or use “Enter site URL and API key”.
4. The site and key are stored in the Keychain and restored on subsequent launches.

### Theme

- Light: canvas `#FAF6F0`, card `#FFFFFF`, accent `#9B3520`, text `#1F1D1B`, separator `#EAE2D6`.
- Dark: canvas `#161513`, card `#22201D`, accent `#EFA078`, text `#F4EFE6`, separator `#2E2B27`.
- All tokens live in `Mote/Theme/AppTheme.swift` and adapt automatically.

### Structure

`Mote/App`, `Mote/Models`, `Mote/Services`, `Mote/ViewModels`, `Mote/Views`, `Mote/Theme`, `Support`, and `Design/AppIcon`.

### Releases

<https://github.com/usxs/mote-app/releases>

## License

MIT © 2026 StarSpace

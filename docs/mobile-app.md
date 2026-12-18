# 火火火论坛 · 手机 APP 使用与打包指南

本项目的 Web 前端已经同时具备三种交付形态，共用同一份 Vue 代码：

| 形态 | 产出位置 | 能不能直接装 | 本机能否产出 | 适用场景 |
|---|---|---|---|---|
| **PWA**（网页应用） | `frontend/dist/` | 手机浏览器「添加到主屏幕」，全屏运行 | ✅ 能 | 最快，今天就能在手机上用；不需要应用商店 |
| **Android APP** | `frontend/android/app/build/outputs/apk/debug/app-debug.apk` | 可直接安装 `.apk` | ✅ 已构建（25 MB） | 真机安装、上架应用商店 |
| **iOS APP** | `frontend/ios/`（Capacitor 工程） | 可装 `.ipa` | ❌ 需要 Mac + Xcode | iPhone / iPad |

> 本机已安装 Android SDK 到 `D:\Android\Sdk` 并成功构建出 debug APK。
> iOS 仍只能在 Mac + Xcode 上签名打包，Windows 无法产出 iPA。

---

## 0. 最关键的一步：先让手机能连到后端

手机 APP 里没有 Vite 开发代理，所有接口、WebSocket、上传资源都必须指向一个手机能访问到的地址。

**先分清两条路径，不要混淆：**

- **手机浏览器访问 PWA（局域网，最省事）**：手机打开 `http://<电脑IP>:5173`，页面里的 `/api` 由 Vite 在**电脑本机**代理转发到 `localhost:8082`，手机不需要直连 8082，只需防火墙放行 5173；且同源，没有 CORS / Mixed Content 问题。当前开发机已按此方式启动，地址是 `http://10.212.164.131:5173`。
- **原生 APP（Capacitor）**：WebView 里没有代理，必须直接请求 `http://<电脑IP>:8082/api`，因此需放行 8082，且构建时要填 `VITE_API_BASE_URL`。

配置步骤（原生 APP / 线上 PWA 必做）：

1. 确认后端已按 `start.md` 启动（需要设置 `DB_USERNAME` / `DB_PASSWORD` / `JWT_SECRET`）。
2. 确认后端监听所有网卡：Spring Boot 默认绑定 `0.0.0.0`，但 **Windows 防火墙需放行 8082 端口**。
3. 查电脑的局域网 IP（本机实测为 `10.212.164.131`，换网络后会变）。
4. 在 `frontend/` 下创建 `.env.local`（不要提交）：

```bash
# frontend/.env.local
VITE_API_BASE_URL=http://10.212.164.131:8082/api
```

5. 重新构建并同步：

```bash
cd frontend
npm run build          # 配置会编译进产物，改 IP 后必须重新 build
cp -r dist/. android/app/src/main/assets/public/
cp -r dist/. ios/App/App/public/
# 或（若沙箱允许删除）：npm run cap:copy
```

`VITE_API_BASE_URL` 可省略 `http://` 前缀，但**必须包含 `/api`**。
地址逻辑集中在 `frontend/src/config/runtime.js`：axios baseURL、SockJS 端点、头像与上传资源路径都从它派生，不要再硬编码 `/api`。

**未设置时的表现**：构建会打印警告，产物仍用相对 `/api`，浏览器开发（Vite 代理）正常，但装到手机后接口全部 404。

### 网络范围说明

- 手机与电脑必须在**同一 WiFi / 局域网**；离开这个网络就访问不到后端。
- 若前端页面是 **HTTPS**（发布到线上域名），而后端是局域网 **HTTP**，浏览器会因 Mixed Content 拦截请求。
  要公网使用，需要给后端也配 HTTPS 域名/反向代理，或把前后端放到同一 HTTPS 域名下。
- 局域网 HTTP 下 Service Worker 不会注册（非安全上下文），但「添加到主屏幕」仍可用；PWA 的离线能力需要 HTTPS。

---

## 1. PWA：手机浏览器直接安装

不需要编译，也不需要应用商店。

1. 让手机能访问前端：
   - 局域网：`npm run dev -- --host 0.0.0.0` 后访问 `http://<电脑IP>:5173`；或
   - 把 `frontend/dist/` 发布成 HTTPS 在线链接（推荐，PWA 功能完整）。
2. 手机浏览器打开页面：
   - **Android Chrome**：菜单 → 「安装应用」/「添加到主屏幕」
   - **iPhone Safari**：分享 → 「添加到主屏幕」
3. 之后从桌面图标启动，会以 `standalone` 全屏模式运行，隐藏浏览器地址栏。

已配置的内容：

- `public/manifest.webmanifest`：名称、品牌红 `#C20806`、竖屏、standalone、192/512 图标（含 maskable）
- `public/sw.js`：静态资源 stale-while-revalidate、页面导航 network-first + 离线回退；**API 与跨域资源不缓存**
- `public/icons/`：PWA 图标 `icon-180.png`、`icon-192.png`、`icon-512.png`、`icon-maskable-512.png`
- `src/main.js`：仅生产构建且非 Capacitor 原生壳时注册 SW；原生壳与 HTTP 局域网下静默跳过
- `index.html`：`viewport-fit=cover`、theme-color、apple-touch-icon 等

**APP 图标统一使用站内官方 logo** `public/images/logo.png`（米白底 + 红金火焰 +「火火火论坛」字样）。运行 `npm run icons` 会由 `scripts/make-icons.mjs`（纯 Node，自解码 PNG，无第三方依赖）一次性重新生成：

- PWA：`public/icons/` 下 180 / 192 / 512 / maskable-512
- Android：`android/app/src/main/res/mipmap-*/` 的 `ic_launcher.png`、`ic_launcher_round.png`、`ic_launcher_foreground.png`，以及 `drawable*/splash.png` 启动屏
- iOS：`ios/App/App/Assets.xcassets/AppIcon.appiconset/AppIcon-512@2x.png`

自适应图标的背景色定义在 `android/app/src/main/res/values/ic_launcher_background.xml`（`#F9F6EC`），与 logo 底色一致；`drawable` 与 `drawable-v24` 里 Capacitor 模板自带的青色网格/蓝色 X 矢量已置空，避免旧图案残留。换了 logo 后重新执行 `npm run icons` 再出包即可。

> 离线只覆盖已缓存的页面骨架与静态资源；登录、帖子、消息等数据仍需联网。

---

## 2. Android APP（Capacitor 8）

工程：`frontend/android/`，`applicationId = com.huohuohuo.forum`，应用名「火火火论坛」。

**本机已装好 SDK，可直接出包：**

```bash
cd frontend/android
./gradlew.bat assembleDebug          # Windows；macOS/Linux 用 ./gradlew
# 产物：app/build/outputs/apk/debug/app-debug.apk
```

安装到手机：

```bash
adb install app/build/outputs/apk/debug/app-debug.apk
# 或把 APK 传到手机直接点开（需允许「未知来源」）
```

当前 APK 已验证：`com.huohuohuo.forum`、minSdk 24 / targetSdk 36、INTERNET 权限，
内置 42 个 Web JS chunk 与 manifest/图标，API 指向构建时 `VITE_API_BASE_URL` 指定的地址。
**后端地址变了要重新 `npm run build` + `cp -r dist/. android/app/src/main/assets/public/` + 重新出包。**

已为局域网 HTTP 后端做过适配：

- `capacitor.config.json`：`androidScheme: "http"` + `cleartext: true`
- `android/app/src/main/AndroidManifest.xml`：`android:usesCleartextTraffic="true"`
- `MainActivity` 包名、Gradle `namespace` / `applicationId`、`strings.xml` 均已改为正式值

### 本机 Android SDK 安装情况（`D:\Android\Sdk`）

`dl.google.com/android/repository` 在当前网络不可达，因此组件均从**腾讯云 Android SDK 镜像**手动下载解压：

| 组件 | 版本 | 路径 |
|---|---|---|
| command line tools | 16111833 | `cmdline-tools/latest/` |
| platform-tools | 37.0.2 | `platform-tools/`（含 adb） |
| Android platform | API 36 | `platforms/android-36/` |
| build-tools | 35.0.0 / 36.0.0 | `build-tools/35.0.0/`、`36.0.0/` |

- 用户级环境变量：`ANDROID_HOME` / `ANDROID_SDK_ROOT` = `D:\Android\Sdk`；PATH 追加了 `platform-tools`、`cmdline-tools\latest\bin`、`build-tools\36.0.0`。
- `android/local.properties` 写入 `sdk.dir=D\:\\Android\\Sdk`；许可证哈希写入 `D:\Android\Sdk\licenses\`。
- `gradle-wrapper.properties` 的发行版地址改为腾讯云镜像（原 `services.gradle.org` 不可达）。
- 安装包缓存留在 `D:\Android\Sdk\_downloads\`（约 330 MB），可自行删除。

> **踩坑记录**：AGP 8.13 默认要求 **build-tools 35.0.0**（只装 36 会报 license 未接受并尝试自动安装）；
> 许可文件需包含 3 个 hash。两个条件补齐后 `BUILD SUCCESSFUL in 32s`。

---

## 3. iOS APP（Capacitor 8）

工程：`frontend/ios/`，Bundle ID `com.huohuohuo.forum`。

已配置：

- `capacitor.config.json`：`iosScheme: "http"`（与 Android 保持同一协议，便于访问 HTTP 后端）
- `ios/App/App/Info.plist`：`NSAppTransportSecurity` 允许任意/本地网络加载，避免 ATS 拦截局域网 HTTP

在 **Mac + Xcode** 上：

```bash
cd frontend/ios/App
# Capacitor 8 使用 Swift Package Manager，无需 CocoaPods
open App.xcworkspace   # 或 App.xcodeproj
```

在 Xcode 里选择开发团队（Signing & Capabilities）→ 选真机或模拟器 → Run；
分发用 Product → Archive → Distribute App。

> Windows 无法编译 iOS 工程，也无法签名；需要 Mac 与 Apple 开发者账号。
> 如果只是想在 iPhone 上用，PWA 的「添加到主屏幕」不需要开发者账号。

---

## 4. 移动端适配做了什么

- 自定义红点光标改为**只在 `pointer: fine`（鼠标）设备生效**，触屏保留系统行为；触屏下隐藏光标元素。
- 新增小屏底部 Tab 栏（首页 / 探索 / 发帖 / 消息 / 我的），替代桌面端横排导航；顶栏在 ≤768px 时精简。
- `viewport-fit=cover` + `env(safe-area-inset-*)`：适配刘海屏与 iPhone 底部安全区。
- 内置头像统一走前端 `public/images/avatar/`，APP 离线也能显示；用户上传的 `/api/uploads/**` 在 APP 模式自动补全后端 origin。

---

## 5. 常见问题

| 现象 | 原因 / 处理 |
|---|---|
| APP 里所有接口 404 | 构建时没设 `VITE_API_BASE_URL`，重新 build 并同步 dist |
| HTTPS 页面里接口被拦 | Mixed Content；给后端配 HTTPS 或让前后端同域 |
| 接口报 CORS / WS 连不上 | 后端 `WebConfig` 与 `WebSocketConfig` 已允许任意 Origin；检查防火墙与 IP 是否正确 |
| 图片裂图 | 外链图片（小红书 CDN）需手机能上网；上传图片检查 `API_ORIGIN` 拼接 |
| 桌面图标点开是白屏 | 清掉 Service Worker 缓存或改 `sw.js` 里的 `CACHE_NAME` 重新发布 |
| `npx cap sync` 报删除失败 | 当前沙箱禁止删除目录；工程文件已生成，用 `cp -r dist/. <工程>/public/` 手动同步即可 |
| 换 WiFi 后 IP 变了 | 改 `frontend/.env.local` 的 `VITE_API_BASE_URL` → `npm run build` → 重新同步两个工程 |

---

## 6. 相关文件

```
frontend/
├── .env.example                 # 地址配置模板
├── src/config/runtime.js        # 统一 API / WS / 资源地址
├── scripts/make-icons.mjs       # 由官方 logo 生成 PWA / Android / iOS 全套图标
├── public/images/logo.png       # 图标源（站内官方 logo）
├── public/manifest.webmanifest
├── public/sw.js
├── public/icons/
├── capacitor.config.json
├── android/                     # Android Studio 工程
└── ios/                         # Xcode 工程
```

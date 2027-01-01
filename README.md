# dntea2

一款灵感源自番茄 ToDo 的**极简 Android 锁屏专注应用**。去掉了繁杂的待办、统计、自习室等社交功能，只保留最核心的「严格锁屏专注」与「白名单应用」能力。

## 核心功能

- **极简定时锁屏**：预设 `15 / 25 / 45 / 60 / 90 / 120` 分钟快捷档位，也支持滑块微调 `1 ~ 240` 分钟，可选填单行专注目标。
- **应用白名单**：按名称或包名搜索并勾选允许在锁屏期间使用的应用；系统电话、输入法、权限弹窗与锁屏组件默认放行；自动放行非可启动系统浮层，并仅拦截可启动的非白名单应用与系统设置。
- **Google Gemini 兼容**：将 Gemini（`com.google.android.apps.bard`）加入白名单时，自动放行其宿主包 Google App（`com.google.android.googlequicksearchbox`）以及 Google Play 服务，避免切入后被误拦。
- **锁屏快捷 Dock**：锁屏界面底部直接展示白名单应用图标，点击即可打开（超过 4 个时自动收纳到「更多」面板），并带有 2 秒应用切换宽限期；切换到非白名单应用时立即拉回锁屏。
- **防小窗 / 分屏绕过**：锁屏页禁止缩放与画中画，检测到系统强行小窗或分屏时立即弹出全屏悬浮保护层并销毁小窗重建全屏，同时拦截非白名单应用时自动踢回桌面。
- **标准严格模式 + 紧急退出**：
  - 默认「**输入口令解锁**」（隐藏粘贴菜单，完整兼容中文输入法拼写与上屏，口令可自定义）。
  - 弹窗内内置「切换为长按解锁」兜底入口，也可在设置中默认切换为「**长按按钮解锁**」（连续按住 5 秒或 10 秒，松开即重置）。
- **状态持久化**：倒计时状态同步写入本地存储，支持「重启后自动恢复锁屏」和「锁屏页保持常亮」。
- **隐私与低功耗**：无障碍服务仅监听 `TYPE_WINDOW_STATE_CHANGED` 的前台包名（`canRetrieveWindowContent="false"`），不读取任何屏幕文字或内容；未锁屏时零轮询，几乎不耗电。

## 安装与授权

1. 从 [Releases](https://github.com/dntea/dntea2/releases) 下载最新 APK 并安装到 Android 手机（最低支持 Android 8.0 / API 26）。
2. 首次打开后，根据主页提示依次开启：
   - **无障碍服务**（核心）：在 `无障碍 → 已下载的服务` 中找到 **`dntea2`** 并开启。
   - **悬浮窗 / 显示在其他应用上层**（核心）：用于即时拉回锁屏界面。
   - **通知权限**（推荐）：在通知栏显示剩余倒计时，点击可快速回到锁屏界面。
   - **忽略电池优化**（推荐，在右上角「设置与权限」中开启）。

### vivo（OriginOS）等国产系统防掉权限设置

- **允许受限制的设置**（Android 13+ 手动安装 APK 首次开启无障碍若受限）：桌面长按 `dntea2` → **应用信息** → 右上角 `⋮` → **允许受限制的设置**（验证锁屏密码后即可开启无障碍）。
- **最近任务加锁**：在多任务卡片页给 `dntea2` **加锁 🔒**，避免被一键清理后连带关闭无障碍开关。
- **允许后台高耗电**：`应用信息 → 耗电管理 / 电池` → 选择 **「允许后台高耗电」**。
- **自启动与关联启动**：`应用信息 → 权限` → 开启 **「自启动」**、**「后台弹出界面」** 与 **「关联启动 / 允许打开其他应用」**。

## 项目结构

```text
dntea2/
├── app/src/main/java/com/focuslock/app/
│   ├── FocusLockApp.kt                 # Application 入口，初始化仓库
│   ├── core/
│   │   ├── LockSessionCalculator.kt    # 纯 Kotlin 倒计时/进度/口令计算
│   │   ├── LockPolicyEngine.kt         # 纯 Kotlin 白名单、伴生包与系统放行判定
│   │   ├── WindowGuardPolicy.kt        # 纯 Kotlin 小窗 / 分屏尺寸与多窗口判定
│   │   ├── LockRepository.kt           # SharedPreferences + StateFlow 状态管理与切换宽限期
│   │   ├── PermissionHelper.kt         # 权限状态检查与设置跳转
│   │   └── InstalledAppsProvider.kt    # 已安装应用扫描、桌面包识别、图标缓存与启动
│   ├── service/
│   │   ├── FocusLockService.kt         # 前台倒计时服务（适配 Android 14/15 specialUse）
│   │   ├── LockAccessibilityService.kt # 无障碍前台应用监控与防抖拉回
│   │   ├── LockOverlayGuard.kt         # 全屏悬浮保护层（防小窗 / 分屏绕过）
│   │   └── BootReceiver.kt             # 开机自动恢复未结束锁屏
│   └── ui/
│       ├── MainActivity.kt             # 主入口与导航
│       ├── LockScreenActivity.kt       # 沉浸式全屏锁屏容器
│       ├── theme/Theme.kt              # 暖白主界面与暗黑锁屏配色
│       └── screens/
│           ├── HomeScreen.kt           # 主页（时长设置、白名单入口、开始锁屏）
│           ├── WhitelistScreen.kt      # 白名单选择与搜索
│           ├── SettingsScreen.kt       # 紧急退出方式、锁屏行为与权限检查
│           └── LockScreen.kt           # 倒计时圆环、白名单 Dock 与紧急解锁弹窗
└── app/src/test/java/com/focuslock/app/core/
    ├── LockPolicyEngineTest.kt         # 白名单、系统组件与 Gemini 伴生包单元测试
    ├── LockSessionCalculatorTest.kt    # 倒计时与口令校验单元测试
    └── WindowGuardPolicyTest.kt        # 小窗 / 分屏判定策略单元测试
```

## 本地构建

本项目使用 JDK 17、Android SDK 35（Build-Tools `35.0.0`）、Gradle `8.9`、AGP `8.7.3`、Kotlin `2.0.21` 与 Jetpack Compose 构建。

在项目根目录创建 `local.properties` 指向本机 Android SDK（例如 `sdk.dir=C\:\\Users\\<User>\\AppData\\Local\\Android\\Sdk`），然后执行：

```powershell
.\gradlew.bat testDebugUnitTest
.\gradlew.bat assembleDebug
```

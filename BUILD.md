# BUILD.md — 这个仓库怎么变成 APK

> 本仓库是**源码参考**：有 `src/`、`res/`、`AndroidManifest.xml` 与文档，**没有**可直接运行的 Gradle 工程骨架、依赖料仓、二进制工具链与签名钥匙。下面写清两条出包路径，以及一定会卡在哪。

## 0 先说结论

- **手机上就能出包**：应用内的 `gradle` 工具会就地装好 JDK、Android SDK 与 Gradle，摊建或导入工程、执行构建，`install` 把产物装回本机。这条路是实测过的。
- **自己用 Gradle 搭**：源码放进去就能编，但要自备 JDK、SDK、依赖与签名钥匙。作者机上没有走这条，属「原理上可行」。
- 缺件不会静默失败：`gradle` 工具的 `action=check` 一条命令点名缺什么、从哪拿；`action=probe` 查缺料，`action=fetch` 补料。

## 1 手机内那一路（推荐）

`gradle` 工具的 action：

| action | 干什么 |
|---|---|
| `check` | 看构建环境就绪没，缺哪几个、从哪拿 |
| `probe` | 查缺料清单 |
| `fetch` | 按清单补料（下载 JDK、platform、Gradle 依赖，带 sha256 校验） |
| `new` | 摊一个新工程（给应用名与包名） |
| `import` | 导入既有源码 |
| `rename` | 改工程身份（包名、应用名） |
| `adopt` | 体检一个陌生工程 |
| `start` | 出包 |
| `status` | 看工程状态 |

出包后用 `install` 装回本机。全程在设备上完成，不需要电脑，也不需要另一台构建机。

## 2 自己搭 Gradle

作者机上的版本参数（2026-12 实测）：

| 件 | 版本 |
|---|---|
| JDK | 21（作者机 21.0.12） |
| Gradle | 9.9.1 |
| AGP | 9.5.1（AGP 9 自带 Kotlin 支持，不要再挂 `kotlin.android`） |
| Kotlin | 2.4.21 ＋ `org.jetbrains.kotlin.plugin.compose` |
| compileSdk／targetSdk／minSdk | 37／36／30 |
| ABI | `arm64-v8a` |

要点：

- **`AndroidManifest.xml` 里没有 `versionCode`**。它由 `versionName` 派生：`major × 10000 + minor × 100 + patch`（`2.0.0-alpha` ⇒ `20000`）。自己搭工程时，把 `versionCode` 在 `defaultConfig` 里按同一公式给上，或直接写一个更大的整数。
- **依赖**：AndroidX、Compose、Kotlin 标准库、ML Kit 文字识别、RapidOCR 模型、Shizuku-API。第三方组件与许可见 `NOTICE`。
- **签名**：不带钥匙只能出未签名 APK，装不上。自己生成一份 p12，`apksigner` 或 Gradle 的 `signingConfigs` 都行。
- **源码目录**：`src/`、`res/`、`AndroidManifest.xml` 三项放进你的模块即可；`Docs.java` 是应用内三页文档的正文，不需要额外资源。

## 3 fork 时要改的身份

不改会与原包撞名、互相覆盖安装：

1. `AndroidManifest.xml` 的 `package`
2. `src/` 里的 `app.reticle` 常量（包名判断、FileProvider authority 等）
3. 端口 `8770`（`McpServer` 与界面文案里都有）
4. 运行目录 `/sdcard/Reticle`

## 4 会卡在哪

- **没有签名钥匙**：一路能编到 `unsigned`，停在签名那一步。
- **compileSdk 37**：AGP 8.x 配 37 会报「找不到 android-37」，要用 AGP 9 这一代。
- **只测过 arm64**：作者机是 arm64-v8a，其他 ABI 没验。
- **PC 路线没实测**：本文件 §2 的参数来自作者机，命令没在 PC 上跑通过，照抄不一定成。
- **设备侧工具依赖 shell 身份**：`shell` 工具需要 Shizuku 或 adb shell，否则点按与命令都跑不动；截图与读屏只要无障碍即可。

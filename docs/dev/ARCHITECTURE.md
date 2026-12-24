# 架构总览与代码地图

> 状态：现行 · 适用 3.4.0（versionCode 75）· 核对 commit 08d26be + 本次工作区 · 改行为须同步本文件

本文回答四个问题：代码怎么分层、启动怎么走、数据存在哪、一次播放经过谁。细节在各模块文档里。

## 0. 一句话边界

本地单机听书 + 阅读器：书在本机解析入库，正文片段发给用户配置的 TTS，音频缓存在本机，播放走前台服务。

**不做**：账号、云同步、服务端、在线书源、PDF、iOS / 桌面端、应用商店上架、付费订阅、多用户。

应用显示名 PageLilt 由 `@string/app_name` 提供，`AppInfo.name(context)` 供通知、设置与导出复用。安装身份是 `io.github.muzimi2.pagelilt`；`bookvoice.db`、`bookvoice_*` 偏好与 `app=bookvoice` 备份标识仍沿用旧名。详见 [ADR 0002](../adr/0002-compatibility.md) 与 [ADR 0006](../adr/0006-install-identity.md)。

## 1. 分层

```
┌──────────────────────── ui/（Compose） ────────────────────────┐
│ AppRoot：三 tab 宿主 + 全屏播放 overlay + 目录 overlay + 返回    │
│ Shelf / Bookmarks / Settings / ChapterList / Player          │
│ 支撑：theme（设计令牌）· glass · morph · nav · components    │
└──────────┬──────────────────────────────────────────────────┘
           │ StateFlow / suspend
┌──────────▼──────────┐   ┌─────────────────────────────────────┐
│ playback/           │──▶│ tts/                                │
│ SpeechPlayer（单例）│   │ TtsProvider SPI + ProviderRegistry   │
│ PlaybackService     │   │ ChunkPlanner · RulesEngine          │
│ AudioCache · StreamingAudio │ MiMo / MiniMax / OpenAI / Deepgram / 系统 TTS │
└──────────┬──────────┘   └─────────────────────────────────────┘
           │
┌──────────▼───────────────────────────────────────────────────┐
│ data/  Db(SQLite v4) · Library(门面) · parse · settings · backup · Metrics │
└──────────────────────────────────────────────────────────────┘
```

依赖方向单向：`ui → playback / data / tts`，`playback → tts / data`，`tts` 不反向依赖 `ui`。

## 2. 包地图

| 目录（`app/src/main/java/io/github/muzimi2/pagelilt/`） | 职责 | 关键入口 |
|---|---|---|
| `App.kt` / `MainActivity.kt` | 初始化顺序、主题、启动入口 | `App.onCreate`、`MainActivity` |
| `ui/AppRoot.kt` | tab 宿主、overlay、返回、玻璃订阅、变形转场 | `AppRoot`、`dispatchBack` |
| `ui/nav/` | 页面状态提升、返回策略、转场、预测性返回 | `SceneStates`、`BackPolicy`、`BackGate` |
| `ui/player/` | 阅读页、顶栏/底栏、正文行、点句与跟随策略 | `PlayerScreen`、`PlayerChrome`、`ReaderRows`、`TapPolicy`、`FollowPolicy` |
| `ui/settings/` | 设置首页与子页、TTS 配置列表/编辑/目录、规则包 | `SettingsScene`、`TtsConfigListScreen`、`TtsConfigEditScreen` |
| `ui/shelf/` `ui/bookmarks/` `ui/book/` | 书架、书签、目录 | `ShelfScreen`、`BookmarksScreen`、`ChapterListScreen` |
| `ui/theme/` | 设计令牌、排版、主题、动效、外观设置 | `BookVoiceDesign`、`Tokens`、`AppearanceSettings` |
| `ui/glass/` `ui/morph/` `ui/components/` | 液态玻璃、页面变形、胶囊与镜头、通用组件 | `resolveGlassTier`、`MorphOverlayHost`、`BookVoiceTabBar` |
| `ui/onboarding/` `ui/startup/` | 引导流程、启动闸门 | `StartupGate`、`OnboardingFlow` |
| `playback/` | 播放内核、前台服务、缓存、流式 PCM | `SpeechPlayer`、`PlaybackService`、`AudioCache`、`StreamingAudio` |
| `tts/` | SPI、注册表、分块、规则、各家供应商 | `TtsProvider`、`ProviderRegistry`、`ChunkPlanner` |
| `data/db/` | SQLite 建表/迁移/读写 | `Db`、`Models` |
| `data/parse/` | TXT / EPUB 解析与编码探测 | `TxtParser`、`EpubParser`、`TextDecode`、`TextSplit` |
| `data/repo/` | 书库门面（导入、读取、进度、删除） | `Library` |
| `data/settings/` | 设置与启动状态持久化 | `Settings`、`StartupSettings`、`CurrentBook`、`Metrics` |
| `data/backup/` | 备份导出 / 合并导入 | `BackupManager` |

## 3. 启动与路由

### 3.1 进程初始化（`App.onCreate`，顺序敏感）

`Db.init` → `SystemTtsLog.init` → `ProviderRegistry.init` → `Settings.init` → `StartupSettings.init` → `CurrentBook.init` → `Speech.init`。

新增需要 Context 的单例，一律在这里初始化，并且保持“先存储、后业务”的顺序。

### 3.2 启动闸门（`ui/startup/StartupGate.kt`）

状态机是纯函数 `startupStage(state)`，四个阶段：

| 阶段 | 条件 | 界面 |
|---|---|---|
| `Loading` | `StartupSettings.state == null`（还没读完） | 居中 loading；读失败显示「重试」，**绝不先闪主界面** |
| `Disclaimer` | `disclaimerAccepted == false` | 免责声明 |
| `Onboarding` | `onboardingCompleted == false` | 5 步引导（`StartupSettings.STEP_COUNT = 5`） |
| `Main` | 以上都完成 | `AppRoot` |

规则：

- 引导每一步写盘走 `StartupSettings.saveStep` / `commit`，**返回 false 不许前进**；重启从中断的 `onboardingStep` 恢复。
- 通知权限在进入主界面后申请一次，并持久化 `notificationAsked`。
- 免责 / 引导状态与外观、TTS 配置**分文件存**（`bookvoice_startup`），任一写坏不会把用户卡死在启动页。

### 3.3 主界面宿主（`ui/AppRoot.kt`）

没有引入 navigation-compose，路由是手写的：

- **三个 tab**：书架 / 书签 / 设置，`AnimatedContent` 交叉淡化，不做横滑。
- **播放页不是路由**，是盖在宿主上的全屏 overlay（从胶囊或书卡变形长出来）；收起后原 tab 与列表位置都还在。
- **目录是 overlay**，不是新页面；设置子页在 `SettingsScene` 内互斥渲染。
- **TTS 配置编辑是跨 scene 全屏页**（有自己的未保存确认），离开前记录列表 index/offset。
- **返回唯一入口** `dispatchBack`：顶栏箭头、系统返回、返回手势都走它，由 `BackPolicy` 决定优先级；`BackGate` 在 350ms 转场窗口内吞掉重复返回。
- **状态提升**：每页的 `LazyListState` / `TopAppBarState` 存在 `AppRoot`，页面只接收；`SaveableStateProvider` 按 tab 保存/恢复场景。

## 4. 数据与持久化

### 4.1 SQLite（`data/db/Db.kt`，`bookvoice.db` v4）

| 表 | 主键 | 用途 | 备注 |
|---|---|---|---|
| `books` | `id` | 书名、作者、格式、文件路径、封面、字数、进度 | 进度存 `lastChapterIdx` / `lastBlockIdx` / `lastOffsetMs` |
| `chapters` | `(bookId, idx)` | 章节标题与卷名 | `volume` 可空（v4 新增） |
| `blocks` | `(bookId, chapterIdx, idx)` | 正文段落（TTS 最小单位） | 超长段落按句切 |
| `chapter_images` | `(bookId, chapterIdx, idx)` | 插图位置 | `afterBlockIdx` 决定插在第几段后 |
| `failures` | `(bookId, chapterIdx, blockIdx)` | 合成失败记录（待补） | 成功后清除 |
| `bookmarks` | `id` | 书签（章 + 段 + 偏移） | 跨书聚合查询走 LEFT JOIN |
| `clips` | `cacheKey` | **预留**的缓存索引 | 当前不写入，缓存靠文件名寻址 |
| `rule_packs` | `id` | 导入的规则包 JSON | 可启停 |

迁移规则：`onUpgrade` 用 `if (oldVersion < N)` 就地改，只增不删；v2 修 `chapter_images` 主键冲突，v3 加 `failures`，v4 给 `chapters` 加 `volume`。

### 4.2 SharedPreferences（四份，别混）

| 文件 | 内容 | 谁写 |
|---|---|---|
| `bookvoice_settings` | TTS 配置列表与当前启用项、语速/停顿、缓存上限、阅读排版、点击朗读、主题模式 | `Settings` |
| `bookvoice_startup` | 免责、引导完成、语言、书架来源、跳静音、睡眠分钟、引导步、通知已问 | `StartupSettings` |
| `bookvoice_appearance` | 液态玻璃开关、镜头颜色、玻璃色调 | `AppearanceSettings` |
| `bookvoice_current_book` | 最近打开的书（底部胶囊主键） | `CurrentBook` |

Key 存在 `bookvoice_settings` 的 `configs` JSON 里，不加密（设备锁屏兜底），但**不进日志、备份、诊断导出**。

### 4.3 应用私有目录

```
files/books/<bookId>/source.txt | source.epub   导入的原始文件
files/books/<bookId>/images/                     EPUB 插图与封面
files/audio/<sha1>.<ext>                         音频缓存（内容寻址）
```

缓存 key 组成见 [ADR 0004](../adr/0004-synthesis.md)；删除书会递归删 `files/books/<id>/`。

## 5. 一次播放的数据流

```
Library.blocks(bookId, chapter)                              （IO）
   └─▶ ChunkPlanner.plan(...)   跨段合并 + 规则规整 + 位置映射
         └─▶ 队列（chunk 列表）
               ├─ 流式供应商：streamPcm 边收边播（PCM → StreamingAudio → ExoPlayer）
               └─ 整块供应商：查缓存 → 命中直接播 / 未命中 synthesize → 写缓存 → 播
                     └─ 播放位置 tick（200ms）→ 高亮 + 进度落库（防抖 700ms）
```

- 分块参数：首块 ≤150 字，后续目标 400 字，单片上限 600 字（`ChunkPlanner`）。
- 预取：整块路径的窗口上界为 `currentIndex + 3`（不含），章末另取下一章头 2 块。流式只衔接下一块，详见 [PLAYBACK §3.2](PLAYBACK.md)。
- 进度与高亮都是**估算**（≈196ms/字），不是逐字时间戳。

## 6. 线程模型

| 位置 | 线程 | 说明 |
|---|---|---|
| Compose 重组、`SpeechPlayer` 状态 | 主线程（`Dispatchers.Main.immediate`） | 只做状态更新，不做 IO |
| 导入解析、数据库、文件 | `Dispatchers.IO` | `Library` 全部方法要求 IO 调用 |
| 合成 | 协程 + `synthMutex` 串行 | 退避等待在锁外 |
| 流式读 | 独立读线程 + `StreamingAudio` 缓冲 | 读不到数据最多阻塞 200ms 一轮 |

## 7. 测试布局

- `app/src/test/java/...`：纯 JVM 单测，31 个文件；覆盖解析、分块、规则、数学、策略（`*Policy` / `*Math`）、设置读写、玻璃策略、返回策略。
- 无 `androidTest`：没有仪器化测试，UI 靠手动清单 + 截图自查。
- 新增可测逻辑时，先抽纯函数再写测试；测试里不要用 `Context` / `SharedPreferences`。
- CI 只跑 `testDebugUnitTest` + `assembleDebug`。

## 8. 依赖与构建约束

| 依赖 | 版本 | 为什么 |
|---|---|---|
| Compose BOM | 2024.10.01 | 全部 UI |
| activity-compose | 1.9.3 | `enableEdgeToEdge`、`PredictiveBackHandler` |
| lifecycle-* | 2.8.7 | `collectAsStateWithLifecycle`、`viewModel` |
| kotlinx-coroutines-android | 1.8.1 | 协程 |
| jsoup | 1.18.1 | EPUB XHTML 解析 |
| media3-exoplayer / common | 1.5.0 | 播放（会话使用 Android 平台 `MediaSession`） |
| junit | 4.13.2 | 单测 |

构建：AGP 8.7.3 / Gradle 8.9 / JDK 17；release 无 `keystore.properties` 时回退 debug 签名。依赖取舍见 [ADR 0001](../adr/0001-local-first.md)。

## 9. 常见改动该看哪篇

| 改动 | 文档 |
|---|---|
| 供应商、配置页、Key、目录 | [TTS-CONFIG.md](TTS-CONFIG.md) |
| 队列、预取、流式、缓存、失败与通知 | [PLAYBACK.md](PLAYBACK.md) |
| 排版、高亮、点句、跟随、进度、目录 | [READER.md](READER.md) |
| 颜色、动效、玻璃、胶囊、导航、无障碍 | [UI.md](UI.md) |
| 构建、发版、真机验证 | [BUILD.md](BUILD.md) |

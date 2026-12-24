# PageLilt

> 翻开一本书，随时读给你听。

**PageLilt** 是一款 Android 本地阅读器。把 TXT 或 EPUB 导入书架，滚动阅读正文和插图，点选段落就能切换到朗读。你可以使用手机上的系统语音，也可以配置自己的云端 TTS。

没有账号，没有服务端，没有云同步。书只在本机解析、保存，只有待朗读的文字片段会发送给你选择的 TTS 供应商。

<p align="center">
  <a href="https://github.com/Muzimi2/BookVoice/releases/latest"><img src="https://img.shields.io/github/v/release/Muzimi2/BookVoice?label=%E4%B8%8B%E8%BD%BD%20APK" alt="下载 APK"></a>
  <a href="https://github.com/Muzimi2/BookVoice/actions/workflows/android.yml"><img src="https://github.com/Muzimi2/BookVoice/actions/workflows/android.yml/badge.svg" alt="Android CI"></a>
  <a href="LICENSE"><img src="https://img.shields.io/badge/license-MIT-blue.svg" alt="MIT"></a>
</p>

<p align="center"><img src="assets/icon/pagelilt-512.png" width="96" alt="PageLilt 图标"></p>

## 它是什么

- **听书**：四家云端 TTS（MiMo / MiniMax / OpenAI 兼容 / Deepgram）加系统 TTS，按段落连续朗读，支持后台播放、锁屏控制、定时关闭。
- **阅读器**：TXT / EPUB 排版成连续正文，保留插图；当前朗读段高亮，点击段落朗读。
- **本地书库**：导入、封面、书签、进度、缓存都在本机；API Key 只存在应用私有目录。
- **纸感界面**：Jetpack Compose、动态取色、浮动导航胶囊、液态玻璃与页面变形。

## 界面

<p align="center">
  <img src="docs/screenshots/shelf.png" width="46%" alt="书架">
  <img src="docs/screenshots/reader.png" width="46%" alt="阅读页与操作栏">
</p>
<p align="center"><sub>书架 · 阅读页与操作栏（点击段落朗读、目录、书签、Aa、菜单）</sub></p>

<p align="center">
  <img src="docs/screenshots/toc.png" width="46%" alt="分卷目录">
  <img src="docs/screenshots/playback.png" width="46%" alt="播放设置">
</p>
<p align="center"><sub>分卷目录 · 播放设置（紧凑封面头、传输键、语速、音色、定时、离线缓存）</sub></p>

## 功能

### 导入与书库

- TXT（UTF-8 / GBK 自动识别）与 EPUB（按 spine 解析，保留插图与封面）。
- 单本导入；引导页可选择整个文件夹批量导入。导入过程是一张可操作的任务卡：`n/m` 进度、当前文件名、失败原因、逐本重试、停止导入。
- 书架按最近阅读排列，长按删除有二次确认；找不到书时可以直接从空态导入。
- 书签跨书聚合，点一条从原段继续；删除后可在 Snackbar 里撤销。
- 每个 tab 各自保留滚动位置。

### 阅读与目录

- 全书一个连续列表，章与章之间直接滑过去，不用退出再进。
- 目录页是一张完整的书页：顶部封面、书名、作者、章节数；有分卷时按卷折叠，当前卷自动展开，当前章高亮并滚动到可见位置。
- EPUB 优先读 EPUB3 `nav` / EPUB2 `NCX` 的层级目录；没有目录信息时从章节标题兜底。TXT 识别「第 X 卷 / 部 / 篇 / 集」等卷标题。
- 阅读进度按章、段记录；暂停或纯手动阅读 700ms 后也会落库，下次从上次的位置继续。
- 阅读设置可调字号、行距、段间距、左右边距和字体（系统 / 衬线 / 无衬线）；开启点读并显示控制栏后，点击正文中部可从所选段落开头朗读。

### 朗读

- 当前内置四家云端 TTS：**小米 MiMo**（wav，支持 PCM 流式）、**MiniMax**（mp3）、**OpenAI 兼容**（mp3，可填 OpenAI / 兼容网关的 `/audio/speech` 地址）与 **Deepgram**（mp3，Flux 中文 / 英文与 Aura 音色）；另支持 **系统 TTS**，直接使用设备已安装引擎与离线音色。每家可存多套配置，在阅读页的音色面板里切换使用。
- 每个配置可保存多个模型 / 音色；支持内置目录和账号在线目录，在线获取失败自动回落到内置列表。
- 合成按块进行：首块 ≤150 字，后续目标 400 字，跨段合并，对话体不会一段一停。
- MiMo 每块边收边播，首包通常 1 秒左右到达；MiniMax、OpenAI 兼容、Deepgram 与系统 TTS 走整块合成。
- 整块合成会提前准备后续内容和下一章开头。流式播放使用单独的下一块衔接逻辑。
- 断网不跳段：进入等待（最多 10 分钟），网络恢复后继续；合成失败会区分 Key 错误、限流、超长，Key 错不反复重试。
- 整块合成失败时，播放器会停下并提示重试。记录在「待补段落」中的内容可以逐条跳转或删除。
- 朗读规则内置省略号、破折号、百分号、摄氏度等清理；支持导入自定义 JSON 规则包。
- 语速、音色、定时关闭在播放面板里调；睡眠支持 1 分钟到 8 小时或「本章结束」，倒计时实时更新。

### 播放与缓存

- Media3 ExoPlayer 前台服务播放，通知栏 / 锁屏控制播放暂停、上一段、下一段。
- 进度按段落记录，退出重进回到上次位置。
- 音频按内容寻址缓存，重听不再请求；默认上限 512 MB，可在设置里调，按最久未使用清理。
- 「缓存本章」显示 `n/m` 进度，可随时停止；完成后提示成功或失败段数，失败的段下次仍可重试。

### 备份与诊断

- 备份导出 / 导入：阅读进度、书签、朗读规则、阅读排版与设置；**不含**书文件和 API Key。
- 导入是合并式的：只更新本机已有的书，本机没有的书跳过并提示，不会清空现有书库。
- 设置 → 诊断：结构化播放事件（等级 / 标签），可按播放、合成、网络、问题筛选；顶部有设备、版本、供应商、模型、缓存等概览。
- 诊断支持复制摘要、导出文本、记录标记、清空；导出内容经过脱敏，不含 API Key、服务地址、书名和正文。

### 界面

- 动态取色，取不到时用墨蓝主色兜底；暖白 / 墨黑纸感主题。
- 底部浮动胶囊（书架 / 书签 / 设置），选中态 260ms 平移，点按 haptic。
- 液态玻璃三档降级：边缘折射 / 毛玻璃 / 纯色。
- 可拖拽 tab 镜头：按住选中的胶囊拖动切换 tab，松手弹到最近的 tab。
- 页面变形转场、返回手势预览、设置搜索、引导页。

## 路线图

[下一轮开发建议](docs/ROADMAP.md#下一轮开发) 优先简化阅读标记与设置子页，增加只读 Debug 调试面板，统一播放与缓存的数据流，再接入[多角色朗读](docs/ROADMAP.md#多角色朗读)。[六项配套任务](docs/ROADMAP.md#六项配套任务) 包括精准点句、常用设置、调试模拟、出错直达修复、听前检查和对白纠错。这些功能仍在规划中。

以下是[中长期候选](docs/ROADMAP.md#中长期候选)，版本号仅供讨论。

| 建议阶段 | 想解决的问题 | 候选功能 |
|---|---|---|
| 3.5 找回位置 | 翻到前文后，怎样回到刚才听的地方？ | 临时查阅、回听上一句、睡前书签、书架与本章搜索 |
| 3.6 出门前准备 | 上地铁后还能连续听多久？ | 离线覆盖检查、按行程缓存、补齐缺段、按书清理 |
| 3.7 每本书自己的读法 | 切书时怎样保留各自的读音和速度？ | 本书发音词典、独立语速和音色、中英混读、精听循环 |

## 版本与环境

| 项 | 值 |
|---|---|
| 当前版本 | 3.4.0（versionCode 75） |
| 最低系统 | Android 8.0（API 26） |
| 编译 / 目标 SDK | 35 |
| 语言 / UI | Kotlin + Jetpack Compose（BOM 2024.10.01） |
| 播放 | Media3 ExoPlayer 1.5.0 |
| 存储 | 原生 SQLite（SQLiteOpenHelper） |
| 许可 | MIT |

## 下载

到 [GitHub Releases](https://github.com/Muzimi2/BookVoice/releases/latest) 下载最新 APK。

- PageLilt 的包名是 `io.github.muzimi2.pagelilt`，与旧版「书声 / BookVoice」（`io.github.mungbean2435.bookvoice`）和更早的「听书」（`io.github.mungbean2435.tingshu`）都不同，可以并存。迁移方式：在旧版「备份导出」→ 在 PageLilt「备份导入」，进度 / 书签 / 设置可以搬过来，书文件需要重新导入。签名、版本号与 `bookvoice.db` / `bookvoice_*` 存储标识沿用不变。
- 覆盖安装需要与已装版本使用同一签名。仓库默认的 release 构建在没有 `keystore.properties` 时会回退 debug 签名。
- 当前版本的目录支持分卷，但**旧书库里的书没有卷信息**；需要重新导入才能在目录里看到分卷。旧版 TXT 导入时被丢弃的空卷标题也无法恢复。

## 从源码构建

需要 JDK 17 与 Android SDK（platform 35 / build-tools 35）。

```bash
export JAVA_HOME=/path/to/jdk17
export ANDROID_HOME=/path/to/android-sdk

./gradlew testDebugUnitTest      # 单元测试
./gradlew assembleDebug          # app/build/outputs/apk/debug/app-debug.apk
./gradlew assembleRelease        # app/build/outputs/apk/release/
```

国内网络建议走镜像；仓库的 `settings.gradle.kts` 已配置阿里云 Maven 镜像，Google / MavenCentral 作为兜底。

**签名**：`release` 会读取仓库根目录的 `keystore.properties`；没有这个文件时自动回退 debug 签名，方便本地覆盖安装、保留数据。要分发请自己生成 keystore：

```properties
# keystore.properties（不要提交）
storeFile=/path/to/release.jks
storePassword=******
keyAlias=bookvoice
keyPassword=******
```

在 arm64 Linux 上构建会遇到 aapt2 无法执行的问题，处理方式见 [docs/dev/BUILD.md](docs/dev/BUILD.md) 附录。

## 项目结构

```
app/src/main/java/io/github/muzimi2/pagelilt/
├─ ui/         Compose 界面：书架、正文、目录、播放、书签、设置、导航、液态玻璃
├─ data/       SQLite、TXT / EPUB 解析（含分卷）、书库仓储、设置、备份、诊断
├─ tts/        TTS 供应商（MiMo / MiniMax / OpenAI 兼容 / Deepgram / 系统 TTS）、分块、规则包、音色目录
└─ playback/   前台服务、ExoPlayer 播放内核、流式音频、进度与缓存
```

包名 `io.github.muzimi2.pagelilt`。从「书声 / BookVoice」（`io.github.mungbean2435.bookvoice`）或更早的「听书」（`io.github.mungbean2435.tingshu`）迁过来时 applicationId 变了，是独立 App：数据不会自动继承，在旧版里「备份导出」，到新版「备份导入」，进度 / 书签 / 设置可以搬过来（书文件要重新导入）。

## 数据与隐私

- 书籍内容只在本机解析与存储，不上传服务器；没有账号，也没有统计 SDK。
- 文字片段会发送到你**自己配置**的云端 TTS 供应商（MiniMax / 小米 MiMo / OpenAI 兼容 / Deepgram），用你自己的 Key 计费，请阅读对应服务条款；选择系统 TTS 时，文字由设备本地引擎朗读。
- TTS Key 存在本机私有目录（SharedPreferences），不进日志、不进备份、不进仓库。
- `android:allowBackup="false"`，应用数据不进系统备份。
- 诊断导出只含版本、设备、配置名和播放事件，不含 Key、服务地址、书名和正文。
- release 签名文件与 `keystore.properties` 已在 `.gitignore` 中。

## 已知限制

- 云端 TTS 需要联网；系统 TTS 依赖设备已安装的引擎与音色，离线能力由该引擎决定。本地模型包、整书下载队列尚未实现，见[路线图](#路线图)。
- 不支持 DRM EPUB、固定版式（fixed-layout）EPUB 和 PDF。
- 目录分卷依赖导入时解析出的卷信息；旧书需要重新导入。
- 目前只有 Android 端，没有 iOS / 桌面端，也不在应用商店上架。
- 朗读高亮按播放进度估算，和真实发音位置可能有约一秒误差。

## 文档

开发文档（现行，与代码一致）：

- [文档地图](docs/README.md)
- [架构总览](docs/dev/ARCHITECTURE.md)：分层、数据模型、线程模型、启动流程
- [TTS 配置](docs/dev/TTS-CONFIG.md)：多套配置、模型/音色、目录回落、Key 边界
- [听书播放](docs/dev/PLAYBACK.md)：队列、预取、流式、缓存、失败与重试
- [阅读界面](docs/dev/READER.md)：排版、高亮、点读、跟随、进度
- [UI 约束](docs/dev/UI.md)：令牌、动效、玻璃、胶囊、导航与无障碍
- [构建与验收](docs/dev/BUILD.md)

其它：

- [Agent 入口](AGENTS.md) · [主题技能](.agents/skills/) · [技术决策 ADR](docs/adr/README.md)
- [路线图](docs/ROADMAP.md)：3.5–3.7 的计划（不代表已支持）
- [版本历史](docs/CHANGELOG.md)
- [规则包格式](docs/reference/RULES.md)
- [图标规范](docs/reference/ICON-SPEC.md)
- [历史文档归档](docs/archive/README.md)

`docs/archive/` 是历史快照（旧版本报告、设计笔记、给 AI 的提示词），只用于追溯取舍来源，不代表现状。

## 致谢

- [Jetpack Compose](https://developer.android.com/jetpack/compose)、[Media3](https://github.com/androidx/media)、[jsoup](https://jsoup.org/)
- 阅读页的部分交互思路来自开源阅读器 [Readest](https://github.com/readest/readest)，仓库中不含其代码

## 许可

[MIT](LICENSE) © 2026 Muzimi2

只用于导入你有权使用的内容；TTS 服务由各自的供应商提供，与本项目无关。

---

## English

**PageLilt** is a local-first Android audiobook player and reader. Import TXT or EPUB, and it reads the book aloud through a TTS provider you configure (Xiaomi MiMo, MiniMax, an OpenAI-compatible endpoint, Deepgram, or the system TTS engine). The reader keeps the whole book in one continuous scroll, highlights the estimated playback position, and lets you tap a paragraph to start listening from its beginning.

- **Library** — TXT (UTF-8/GBK) and EPUB with covers and images; cancellable batch import with per-file retry; bookmarks with undo.
- **Contents** — cover/title/author header, collapsible volume groups parsed from EPUB nav/NCX or TXT volume headings, current chapter highlighted and scrolled into view.
- **Playback** — MiMo PCM streaming per chunk, prefetch for non-streaming providers, background playback and lock-screen controls, sleep timer (including end-of-chapter), resume by paragraph, content-addressed audio cache with a configurable limit.
- **Reading** — adjustable font size, line height, paragraph spacing, side margins and font family.
- **Resilience** — network waits instead of skipping, per-chunk retry, a persistent error banner with manual retry, and a diagnostics panel with sanitized export.
- **Privacy** — books stay on device; only text chunks go to the TTS provider you choose, billed to your own key. No accounts, no analytics, `allowBackup="false"`.

Requires Android 8.0+ (API 26). Build with JDK 17 and Android SDK 35:

```bash
./gradlew testDebugUnitTest
./gradlew assembleDebug
```

License: MIT. See [Releases](https://github.com/Muzimi2/BookVoice/releases/latest) for the latest APK.

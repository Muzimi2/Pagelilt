# 阅读界面

> 状态：试验改动（`experiment/design-md`，未合并）· 适用 3.4.0（versionCode 75）· 基线 commit 85c0bb8 · 改行为须同步本文件

阅读界面是「听书页」的另一面：全书一个连续列表，可以滚、可以点击段落开始朗读，当前朗读段有高亮。它不是一个独立路由，而是盖在主界面上的全屏 overlay。

## 0. 职责与边界

- **负责**：正文渲染与排版、连续跨章滚动、首屏定位、点击段落起听、播放跟随、高亮、阅读进度记录、章间留白与插图、目录页（分卷/当前章）。
- **不负责**：合成与队列（[PLAYBACK.md](PLAYBACK.md)）、颜色/动效令牌（[UI.md](UI.md)）、正文解析（`data/parse`）。
- **对外接口**：`PlayerScreen`（overlay 内容）、`PlayerChrome`（顶栏/底栏/设置 Sheet）、`ChapterListScreen`（目录 overlay）。

## 1. 关键文件

| 文件 | 职责 | 可单测 |
|---|---|---|
| `ui/player/PlayerScreen.kt` | 列表、首屏、窗口化加载、跟随、点击分区、进度落库 | ❌ |
| `ui/player/ReaderRows.kt` | 行模型 `DisplayRow`、`ChapterLayout`、`buildRows` / `buildChapterRows` | ✅ |
| `ui/player/PlayerChrome.kt` | 顶栏 48dp 槽、迷你播放条、阅读设置 Sheet、错误条 | ❌ |
| `ui/player/PlayerOverlay.kt`、`MorphOverlayHost` | overlay 的展开/收起与变形 | ❌ |
| `ui/player/TapPolicy.kt` | 点击分区与滑动手势的纯函数 | ✅ |
| `ui/player/FollowPolicy.kt` | 播放是否应把正文拽到新章节 | ✅ |
| `ui/player/PlayerSheets.kt` | 播放设置、音色选择、目录内的子面板 | ❌ |
| `ui/book/ChapterListScreen.kt`、`ChapterSections.kt` | 目录页与分卷分组 | ✅ 分组逻辑 |

## 2. 数据与排版

### 2.1 排版设置（`TtsSettings`）

| 项 | 字段 | 范围 | 默认 |
|---|---|---|---|
| 字号 | `fontSizeSp` | 12–24 sp | 17 |
| 行距 | `readingLineHeight` | 1.3–2.2 | 1.7 |
| 段间距 | `readingParagraphSpacingDp` | 0–24 dp | 10 |
| 左右边距 | `readingHorizontalPaddingDp` | 12–36 dp | 20 |
| 字体 | `readingFontFamily` | `system` / `serif` / `sans` | `system` |

**没有**：背景色、屏幕常亮、两端对齐。背景色和常亮仍在[计划](../ROADMAP.md)中。

### 2.2 行模型

```
DisplayRow（整本书一个 LazyColumn）
  Text(block)                正文段
  Stub(chapterIdx, blockIdx) 正文未加载的占位，键与 Text 相同
  Picture(chapterIdx, idx, path) 插图，按 afterBlockIdx 插在第 N 段后
  Break(chapterIdx)          章与章之间的留白
```

- `Stub` 与 `Text` 的 key 都是 `t<章>:<段>`：换入正文只改内容，不改行数与键序，所以**不会跳位**。
- `ChapterLayout` 是全书骨架：章顺序、每章段数、每章插图；首屏一次查询建好。

### 2.3 进度

- 阅读进度 = `books.lastChapterIdx` / `lastBlockIdx`；`lastOffsetMs` 恒 0。
- 播放中由 `SpeechPlayer.tickPlayback` 写；**不朗读时**由阅读页在静止 700ms 后写。
- 两者互斥：`audioActive`（播放/缓冲）为真时阅读页不写，避免互相覆盖。

## 3. 主流程

### 3.1 打开一本书

```
P0 首屏（5 个查询，IO）
  book + chapters + 每章段数 + 全书插图 + 起始章正文
    └─ buildSkeletonRows：先出「骨架行」（其余章是 Stub）
P1 定位（只做一次）
  回到 lastBlockIdx 的段 → scrollToItem → 撤骨架、loading=false
P2 窗口化
  只为「当前章 ±1 + 正在播放的章」加载 Block；切章后 delay(120) 再加载
```

- 骨架行高度随字号变化，滚动长度不会突变。
- 用户已经开始拖动时，P1 不再抢滚动位置。
- 打开耗时记 `Metrics`（查询 / 构建 / 首帧），诊断页可见。

### 3.2 跟随播放

`shouldFollowChapter(playingChapter, displayedChapter, followPlayback, previousPlayingChapter)`：

- 用户点读或点「回到朗读」→ `followPlayback = true`，播放跳到哪章就跟到哪章。
- 没有显式跟随时，只有「播放从当前正在看的章继续往下」才跟；用户翻到别章看不会被拽走。
- 手指拖动 → `autoFollow = false`（不跟，但仍显示高亮）；重新点读/回朗读再打开。

### 3.3 点击段落朗读与翻页

`TapPolicy` 三件事：

| 手势 | 行为 |
|---|---|
| 左/右边缘（各 18% 宽） | 翻页（上一页/下一页） |
| 中部点击，控制栏隐藏 | 唤出控制栏 |
| 中部点击，控制栏显示 + 点读开启 + 点在正文上 | 从该段开头朗读 |
| 中部点击，其它情况 | 收起控制栏 |
| 上下滑（超过 24dp） | 收起控制栏 |

点读开关在顶栏（书签旁）；开启时图标高亮。`PlayerScreen.handleTap` 在 `TapAction.ReadBlock` 中只传章号和段号，`startPlayback` 的段内偏移默认为 0。`SpeechPlayer.playFrom` 可接收 `charOffset`，当前点击路径没有传入触点对应的字符位置。

### 3.4 高亮

- `SpeechPlayer` 每 200ms 按 `播放位置 / 时长` 换算块内字符，再映射回段；
- 高亮从**段首填充到当前字**（`start = 0`, `end = offset + 1`），不按标点切句；
- 这是**估算**，误差约 1 秒；供应商不给时间戳。

## 4. UI 契约

| 区域 | 规格 |
|---|---|
| 顶栏槽 | 固定高度；收起态只有小号章节名 + 右侧状态（网络/缓冲/缓存）；展开态是 48dp 操作行（返回 / 目录 / 书签 / 点读 / Aa / 更多 / 收起）。系统字体 ≥1.3× 或可用宽度不足 344dp 时目录、书签改用带描述的等宽图标键；紧凑模式可用宽度不足 336dp 时省略独立收起键，仍可上下滑或点空白收起 |
| 正文 | 从顶栏槽下方开始；当前段 3dp 竖条 + 淡底；非当前段保持完整对比度（不再用 alpha 衰减） |
| 迷你播放条 | 封面 / 书名+章节 / 上一段 / 播放 / 下一段 / 收起 + 进度线；点中部显隐，上下滑 >24dp 收起。系统字体 ≥1.3× 时只保留单行书名主标题、隐藏章节副行，避免 64dp 高度裁切；完整章节在播放设置里查看 |
| 阅读设置 Sheet | 字号 A-/A+、行距、段间距、左右边距、字体三选一；调整即时预览，关闭保存 |
| 目录 overlay | 顶部封面/书名/作者/章节数；有分卷按卷折叠，当前卷自动展开，当前章高亮并滚到可见 |
| 错误条 | 播放失败在正文上方常驻，带「重试 / 关闭」，不用 Toast 当唯一反馈 |

无障碍：A-/A+、返回、更多、点读、书签、目录等图标按钮必须有 `contentDescription`；字号放大到 200% 时展开/收起顶栏、底部迷你播放条与 Sheet 不裁切。

## 5. 失败与边界

| 情况 | 行为 |
|---|---|
| 书被删除 / 打开失败 | 收起 overlay，回书架并提示 |
| 章没有正文（只有插图） | 仍然渲染该章的插图行，不跳过 |
| 插图文件缺失 | 显示占位，不崩、不留白块 |
| 首屏慢 | 先出骨架，骨架覆盖到定位完成 |
| 读到哪一章的进度缺失 | 回落第 0 章第 0 段 |

## 6. 测试与验收

- 已有单测：`ReaderRowsTest`（行构建/键序）、`TapPolicyTest`、`FollowPolicyTest`、`ChapterSectionsTest`。
- 必补：`buildChapterRows` 的 Stub/Text 键一致、`shouldFollowChapter` 的四类组合。
- 手动清单：
  1. 打开一本读完到一半的书 → 回到上次段，不闪到开头。
  2. 从本章末尾继续往下滑 → 自然进入下一章，章间有留白。
  3. 播放中滚动 → 手指拖动停止跟随；点「回到朗读」恢复。
  4. 点读开关开 → 显示控制栏后点长段中部，从该段开头起读；关 → 点中部只显隐控制栏。
  5. 字号 24 + 边距 36 + 行距 2.2 → 不裁切、不横滚。
  6. 目录页：当前卷展开、当前章高亮在可见区；点章跳转正确。
  7. 纯手动阅读退出再进 → 进度是最后停下的那段（700ms 后才写）。

## 7. 改动指引

- **加排版项**：`TtsSettings` 字段 → 阅读设置 Sheet → `ReaderRows` 应用 → 骨架行高度也要跟着变（否则滚动长度会跳）。
- **改行模型**：`DisplayRow` 的 key 一旦变化，列表会重建并跳位；新增行类型要保证「同 key 同位置」。
- **改窗口大小**：现在是 ±1；加大只会更吃内存，不改善手感。
- **改高亮算法**：先想清楚「供应商没有时间戳」这个前提，别写出看起来精确的假同步。

## 8. 已知取舍与坑

- **全书一个列表**而不是一章一页：为了跨章连续滑动，代价是内存里只保留窗口内的正文（其余是 Stub）。
- **骨架行**是首屏体验的关键：它让列表长度在正文到达前就是最终值，避免「先短后长」的跳位。
- **高亮从段首填充**是刻意简化：按标点切句会产生「读半句跳一下」的抖动，且供应商没有时间戳。
- **进度只到段**：`lastOffsetMs` 恒 0，重进会从该段开头播。

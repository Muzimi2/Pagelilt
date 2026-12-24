# 听书播放内核

> 状态：现行 · 适用 3.4.0（versionCode 75）· 核对 commit 08d26be + 本次工作区 · 改行为须同步本文件

播放内核负责一件事：把一本书的正文变成连续的、出错也能走下去的声音。

## 0. 职责与边界

- **负责**：分块计划、合成排队、预取、流式边收边播、音频缓存、播放/暂停/跳段、进度与高亮、失败分类与重试、睡眠定时、前台服务与通知。
- **不负责**：供应商协议（[TTS-CONFIG.md](TTS-CONFIG.md)）、阅读页排版与手势（[READER.md](READER.md)）、正文解析（`data/parse`）。
- **对外接口**：`Speech.get()`（单例 `SpeechPlayer`）的 `state` / `progress` / `highlight` / `waitingNetwork` / `sleepMinutes` 等 StateFlow，以及 `playFrom` / `togglePause` / `nextBlock` / `previousBlock` / `skipToBlock` / `cacheChapter`。

## 1. 关键文件

| 文件 | 职责 | 可单测 |
|---|---|---|
| `playback/SpeechPlayer.kt` | 播放内核：队列、预取、流式、缓存、进度、睡眠、诊断事件 | ⚠️ 依赖 Context |
| `playback/PlaybackService.kt` | 前台服务、`MediaSession`、通知栏与锁屏键 | ❌ |
| `playback/AudioCache.kt` | 内容寻址缓存文件、LRU 清理、统计 | ✅ 逻辑简单 |
| `playback/StreamingAudio.kt` | PCM 环形缓冲 → ExoPlayer 数据源（24kHz/单声道/16bit） | ✅ |
| `playback/Diagnostics.kt` | 诊断事件模型（等级/标签/时间） | ✅ |
| `tts/ChunkPlanner.kt` | 跨段合并 + 块内 `spans` 位置映射 | ✅ |
| `tts/PlaybackMath.kt` | 时长估算与格式化 | ✅ |
| `tts/SentenceSplitter.kt` | 超长段落的句子切分 | ✅ |

## 2. 数据与状态

### 2.1 播放状态

```
PlayerState
  Idle                               未播放 / 已停止
  Buffering(chapterIdx, blockIdx)    正在合成或等网络，期间可暂停
  Playing(chapterIdx, blockIdx, chunk, totalChunks)
  Paused(chapterIdx, blockIdx)
  Error(message)                     常驻提示，可手动重试或关闭（clearError）
```

### 2.2 对外状态流

| 流 | 内容 |
|---|---|
| `state` | 上面五种状态 |
| `progress` | `BookProgress(bookId, chapterIdx, blockIdx, charsBefore, totalChars)` |
| `highlight` | `Highlight(chapterIdx, blockIdx, start=0, end)`，段内从段首填充到当前字 |
| `waitingNetwork` | 是否处于「等网络恢复」 |
| `sleepMinutes` / `sleepAtChapterEnd` | 定时器剩余与「播完本章」 |
| `cacheProgress` / `cacheRunning` / `cacheFailed` / `cacheChapterIdx` | 「缓存本章」进度 |
| `diagnostics` | 最近 300 条事件（URL 已脱敏） |

### 2.3 进度落库

- **播放中**：每跨过一段写一次 `books.lastChapterIdx/lastBlockIdx`（在 `tickPlayback` 里，块变才写）。
- **纯手动阅读**：阅读页滚动停 700ms 后写（见 [READER.md](READER.md)）。
- `lastOffsetMs` 目前恒写 0：恢复位置到段，不到块内秒数。

## 3. 主流程

```
playFrom(bookId, chapter, block, charOffset)
  └─ Library.blocks(章)  →  ChunkPlanner.plan(跨段合并 + 规则规整)
        └─ runQueue：逐块播放
              ├─ 流式供应商且缓存未命中 → playChunkStreamed（边收边播）
              └─ 否则 → ensureFile（查缓存 / 合成 / 写缓存）→ playAndWait
                    ├─ 播放前 startPrefetch（整块路径才开）
                    └─ 播放中 tickPlayback（200ms）：高亮 + 进度
```

### 3.1 分块

| 参数 | 值 | 来源 |
|---|---|---|
| 首块上限 | 150 字 | `ChunkPlanner.FIRST_MAX` |
| 后续目标 | 400 字 | `ChunkPlanner.TARGET` |
| 单片上限 | 600 字 | `ChunkPlanner.MAX_PIECE` |
| 超长处理 | 先按句切再合并 | `SentenceSplitter` |

块内保留 `spans`，用于把「第几块第几个字」映射回「第几段第几个字」。

### 3.2 预取

- **整块供应商**：`startPrefetch` 维持 上界为 `currentIndex + 3`（不含）的窗口；预取失败只等 30s 就 `break`，不反复撞限流。
- **章末**：当前块 index ≥ `chunks.size - 2` 时，预取下一章头 2 块（30s 等待）。
- **流式供应商**：`streamPlayback` 时**不调** `startPrefetch`；现有 `prefetchNextChunk` 只为下一块准备音频，包括当前块命中缓存时。
- 预取与正式播放共用 `synthMutex`：拿锁只发一次请求，失败释放锁再等。

### 3.3 合成与重试

```
ensureFile(text, ..., waitMs = 10 分钟)
  loop:
    查缓存命中 → 清 failures 记录 → 返回
    synthesize（持锁一次）
    成功 → 写缓存 → cache.trim(limit) → 返回
    失败：
      Auth / TooLong / Quota / 其它配置类 → 立即抛，不重试
      Network / RateLimited → waitingNetwork = true
        退避 1s * 2^attempt（上限 15s），直到超过 deadline
```

- 退避序列实际为 2s / 4s / 8s / 15s，后续 15s 封顶（`attempt` 从 1 起）。
- 播放等待上限 10 分钟；试听 20s；预取 30s；流式断网重播用 120s。

### 3.4 流式（MiMo）

- 首包超时 10s（`FIRST_PCM_TIMEOUT_MS`）；中途 12s 无新数据（`STREAM_IDLE_TIMEOUT_MS`）算断流。
- 首包失败最多重试 2 次（`MAX_STREAM_RETRIES`），间隔 1.5s；仍无数据按 `Network` 抛，不退回整块白等。
- 中途断流：在线 → 记失败、跳过本块；离线 → 等网络恢复后**整块重播本块**（已播部分会重复，但不丢字）。
- 流式协程 3s 未退出（阻塞读）→ 强制取消并继续，避免整条队列卡死。

### 3.5 缓存本章

- `cacheChapter(bookId, chapterIdx)`：整章 `plan` 后逐块 `ensureFile`，已有缓存直接命中。
- 进度 `n/m`；单块失败计数进 `cacheFailed`，不中断；用户可 `cancelCache`，已写入的保留。
- 每次合成后按上限 `trim`（默认 512MB，删到 80%）。

## 4. 失败与用户可见行为

| 情况 | 行为 | 用户看到 |
|---|---|---|
| 网络错误 / 429 | 退避重试，最多 10 分钟 | 「网络中断，等待恢复…」，恢复后自动续播 |
| 流式首包 10s 未到 | 先重试流式 2 次，再按网络错误处理 | Buffering + 状态文案 |
| 流式中途 12s 无数据 | 在线记待补并跳过；离线等网络后重播本块 | 同上 |
| Key 无效 / 超长 / 额度耗尽 | 立即失败，不重试 | 常驻错误条 + 可重试/关闭；Quota 停止整本 |
| 整块合成最终失败（除 Auth、Quota） | `ensureFile` 的调用方记录 `failures` 并抛出异常，避免连续跳过多章 | 停在错误态，用户可重试 |
| 播放 3s 不前进且合成已结束 | 强制结束本块继续 | 无感 |
| 文件播放失败 | `playAndWait` 的异常向上层传播 | 检查错误提示，不能假设已记待补 |

## 5. 前台服务与通知

- `PlaybackService` 是 `mediaPlayback` 前台服务，只做三件事：保活、通知栏、锁屏/蓝牙媒体键。
- 播放器本体是进程内单例 `Speech`；服务通过 `MediaSession` 回调 `togglePause` / `nextBlock` / `previousBlock` / `stop`。
- 通知以书名为标题，正文显示章节和播放状态。三个操作为上一段、播放或暂停、下一段。系统媒体会话以章节为标题、书名为艺术家，另支持停止。占位通知、空标题和通知渠道描述使用 `AppInfo.name`（PageLilt）。
- `onStartCommand` 返回 `START_STICKY`。播放循环结束处于 `Idle` 或 `Error` 时调用 `PlaybackService.stop(context)`。

## 6. 睡眠定时

- `startSleepTimer(minutes)`：每 60s 递减 `sleepMinutes`，归零 `stop()`。
- `startSleepAtChapterEnd()` 置 `sleepAtChapterEnd`，章末复位并进入 `Idle`，不进入下一章。
- 两个入口互斥，开启一个会清掉另一个。

## 7. 测试与验收

- 已有单测：`ChunkPlannerTest`、`PlaybackMathTest`、`SentenceSplitterTest`、`StreamingAudioTest`。
- 必补：重试退避序列、预取窗口边界、`ChunkPlanner.locate` 的块内映射。
- 手动清单（每次改播放都要跑）：
  1. 首声时间（MiMo 流式应 ~1s 级）与跨块无长空档。
  2. 从中间段开始听、上一段/下一段、跨章继续。
  3. 飞行模式 30s 后恢复网络 → 自动续播，不跳段。
  4. 无效 Key → 立刻报错，不无限重试。
  5. 缓存本章 `n/m` → 停止 → 再开，已缓存块直接命中。
  6. 锁屏/通知栏控制；定时 1 分钟后停止；「播完本章」在章末停。
  7. 杀进程重进 → 回到上次段。

## 8. 改动指引

- **改分块参数**：只动 `ChunkPlanner` 常量；改动会影响供应商上下文上限（MiMo 8192 token）与请求量，需重测首声与断网。
- **改预取窗口**：`startPrefetch` 的 `+3` 与 `maybePrefetchNextChapter` 的 `-2` 是一对；窗口越大越吃额度和内存，不会更快。
- **改缓存 key**：先看 [ADR 0004](../adr/0004-synthesis.md)，明确旧缓存影响并获得确认。
- **改状态文案**：`PlayerState` 到文案的映射在阅读页/顶栏，改一处要顺带看通知栏与迷你播放条。

## 9. 已知取舍与坑

- **流式不启用整块预取窗口**：预取会抢合成锁，网络抖动时把队列堵过 10 分钟，表现为「读几句后不读了」。
- **退避在锁外**：拿锁只发一次请求，否则预取协程会抱着锁睡觉。
- **流式断网重播整块**：宁可重复几秒，也不丢字。
- **高亮仍是估算**：供应商不给时间戳，按 `播放位置/时长` 换算，误差约 1 秒；不要写成「逐字同步」。
- **`lastOffsetMs` 恒 0**：恢复粒度到段；想做到块内秒级需要供应商时间戳，目前没有。
- **诊断事件上限 300 条**且 URL 已脱敏；不要把 Key 拼进 event message。

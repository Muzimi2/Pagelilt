---
name: playback
description: 在 PageLilt 中修改播放队列、重试、预取、音频缓存、睡眠定时、媒体通知或诊断。
---

读 [PLAYBACK](../../../docs/dev/PLAYBACK.md) 对应流程，从 `SpeechPlayer` 的调用点核对流式、整块两条路径。改调度或缓存先看 [ADR 0004](../../../docs/adr/0004-synthesis.md)。

- 状态用 `Dispatchers.Main.immediate`，网络、数据库和文件放 IO。合成锁内只发一次请求，释放后再退避。保留系统引擎独立锁。流式不启用整块预取窗口，也不新增自动预取。
- `Auth / TooLong / Quota` 不重试，额度耗尽停整本。`Network / RateLimited` 按现有上限退避，等网络时不跳段。孤立的坏块应记入 `failures` 后继续，成功再清记录。当前整块路径实际会停下等重试（PLAYBACK §4），改策略前用连续失败场景验证不会跳完整本。取消不能算作失败。
- `AudioCache` 管文件与淘汰，`SpeechPlayer` 管时机。改键、供应商标识或规则指纹须先获确认，在 CHANGELOG 说明影响范围。勿假设预留的 `clips` 有数据。
- 可测逻辑放 `PlaybackMath` 或策略类，界面标明「时长估算」。诊断、错误和日志排除 Key、完整服务地址、书名与正文。
- 按 PLAYBACK §7 分测流式与整块的首声、跨块、切章、断网重连、杀进程重进。改缓存另测命中和取消，改通知另测锁屏与媒体键。无真实引擎或授权配置时注明缺口。

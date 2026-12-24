---
name: tts
description: 在 PageLilt 中接入 TTS 供应商，修改模型、音色、配置迁移、试听或朗读规则。
---

配置先读 [TTS-CONFIG](../../../docs/dev/TTS-CONFIG.md)，从 `ProviderRegistry` 和使用方反查实现。只改规则时直接看 [规则包规范](../../../docs/reference/RULES.md)。

- 新供应商实现 `TtsProvider`，在注册表注册。核对稳定 id、名称、默认配置、音频格式与扩展名、Key 要求、内置音色、在线目录和合成。在线失败回落内置并给可读原因。沿用 HttpURLConnection。
- 把请求构造、音频解码、业务错误码映射抽为纯函数并配 JUnit。HTTP 成功也要检查业务状态。映射到 `TtsException`，接续 [播放失败策略](../playback/SKILL.md)。不要记录凭据、完整 URL、请求体或原始错误响应。
- 新配置字段给默认值，更新 `TtsConfigJson` 和归一逻辑。旧选中项能恢复，`configsUnreadable` 时保留原串。备份明确排除密钥。系统引擎回调按 utteranceId 配对，迟到的回调不得改变下一次请求。
- 规则只作用于送合成的文字，保留原文和位置映射。补 `RulesEngineTest`，更改指纹算法先确认旧缓存影响。
- 按 TTS-CONFIG §6 验证保存、试听、目录失败、切换与删除当前配置，检查备份脱敏。仅做静态或模拟测试时标明未实测供应商。

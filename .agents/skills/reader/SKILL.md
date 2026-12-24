---
name: reader
description: 在 PageLilt 中修改正文、排版、插图、目录、点读、跟随或阅读进度。
---

先读 [READER](../../../docs/dev/READER.md) 相应章节，从 `PlayerScreen` 追到行模型或策略。可见改动同时遵循 [ui](../ui/SKILL.md)。

- 排版从 `TtsSettings` 经 `PlayerChrome` 阅读设置到 `ReaderRows`，沿用 [data](../data/SKILL.md) 的设置兼容流程。同步骨架行高度，保持占位和真行的 key 与索引一致，保留无正文的插图章。
- 点句、翻页、跟随的分支分别进 `TapPolicy`、`FollowPolicy` 等纯函数。手动滚动后停止跟随，回到朗读时再恢复。高亮按播放位置估算，勿宣称逐字同步。
- 区分手动阅读和播放写入。保留滚动落库防抖，避免预览、重排和程序定位覆盖真实进度。
- 按 READER §6，测最大字号、边距与行距组合，换字体后原段仍在视野内。覆盖跨章滚动、点读开关、暂停重进和当前卷定位。

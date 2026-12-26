---
name: ui
description: 在 PageLilt 中维护 Compose 界面、导航、动效和中英文文案，延续 PageLilt 的纸感风格。
---

先读 [DESIGN.md](../../../DESIGN.md)（`experiment/design-md` 试验接入）确认视觉身份与令牌，再从 [UI](../../../docs/dev/UI.md) 的对应页面和同类组件入手。对照 [书架](../../../docs/screenshots/shelf.png)、[阅读](../../../docs/screenshots/reader.png)、[目录](../../../docs/screenshots/toc.png) 或 [播放抽屉](../../../docs/screenshots/playback.png) 中最接近的一张。设计取舍见 [ADR 0003](../../../docs/adr/0003-paper-ui.md)。

- 复用 `BookVoiceDesign.tokens`、主题色与现有字阶。Material 和 Clean 同步维护。沿用无外框的书架网格、分组设置行、淡底竖线高亮、底部浮动胶囊。避开阴影、渐变、发光、M3 默认紫和额外玻璃层。
- 新控件先找现有行、Sheet、按钮的实现。交互用 primary，错误用 error。动效沿用对应令牌，默认 260ms，超过 400ms 在代码注释说明理由。不要用动画模拟进度。
- 新页面由 `AppRoot` 和 `SceneStates` 持有列表、折叠状态。设置子页接入 `SettingsPage`、`isKnown`、`SettingsScene`。返回统一走 `dispatchBack` 和 `BackPolicy`，补 `BackPolicyTest`，复用现有手势预览。
- 新文案跟随 `LocalAppLanguage`，同时给中英文。图标标明用途，选中态另有字重或标记。触控至少 48dp，正文对比度至少 4.5:1。
- 按 UI §11 检查受影响页面，截图看浅色、深色、200% 字体的裁切和遮挡。改导航时另测连按返回、拖动取消和玻璃降级。

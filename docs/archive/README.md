# 历史快照（只读）

> **这里不是现状。** 这些文件保留的是某个版本当时的方案、报告与提示词，用于追溯「当时为什么这么做」。
> 判断当前行为请读 [../dev/](../dev/) 下的现行文档；两者冲突时，以 `docs/dev/` 和代码为准。

## 为什么保留原文

这些文档里有大量当时真实测过的数值、被否掉的方案和踩坑记录（例如 2.4.0 报告里的对比度实测、TAB-LENS 的镜头几何推导）。改写会丢信息，所以一律 `git mv` 原样保存，不做编辑。

## 映射表

| 归档文件 | 当时版本 | 现行替代 |
|---|---|---|
| `PROJECT.md` | 2.9.5 | [ARCHITECTURE.md](../dev/ARCHITECTURE.md)、[TTS-CONFIG.md](../dev/TTS-CONFIG.md)、[PLAYBACK.md](../dev/PLAYBACK.md) |
| `UI-REFACTOR-2.4.md` | 2.4.0 | 设计判断 → [UI.md](../dev/UI.md)、[READER.md](../dev/READER.md)；④「代码」是旧源码粘贴，已无参考价值 |
| `UI-SETTINGS-2.5.md` | 2.5.0 | [UI.md](../dev/UI.md) 的设置页规格 |
| `NAV-GLASS-2.6.md` | 2.6.0 | [UI.md](../dev/UI.md) 的玻璃三档 |
| `NAV-STATE.md` | 2.6.0 | [UI.md](../dev/UI.md) 的导航与返回；宿主结构见 [ARCHITECTURE.md](../dev/ARCHITECTURE.md) |
| `TAB-LENS-2.7.md` | 2.7 / 2.8 | [UI.md](../dev/UI.md) 的浮动胶囊与可拖拽镜头 |
| `BUILD-ON-DEVICE.md` | 2.x | [BUILD.md](../dev/BUILD.md)（aarch64 方案作为附录保留） |
| `design/*.md` | 2.4–3.0 | 数值并入 [READER.md](../dev/READER.md) 与 [UI.md](../dev/UI.md)；提示词本身仅作过程记录 |

## 已知的过期信息（别被带偏）

- 版本号停在 2.9.5 / 3.4 之前，README 与 ROADMAP 里的 versionCode 也可能是旧的。
- 项目旧名「听书 / Tingshu」已统一为「书声 / BookVoice」，包名 `io.github.mungbean2435.bookvoice`。
- 归档内文档之间的相对链接仍有效；指向 `docs/` 根旧路径的链接（如 `../PROJECT.md`）可能已失效，属预期。

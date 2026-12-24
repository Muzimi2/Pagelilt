# PageLilt 文档地图

> 状态：现行 · 适用 3.4.0（versionCode 75）· 核对 commit 08d26be + 本次工作区

按问题选择一处入口，避免把整套文档加载到上下文。

| 要回答的问题 | 入口 |
|---|---|
| 这次任务怎么做、怎么验？ | [AGENTS.md](../AGENTS.md) 与对应技能 [ui](../.agents/skills/ui/SKILL.md) · [reader](../.agents/skills/reader/SKILL.md) · [playback](../.agents/skills/playback/SKILL.md) · [tts](../.agents/skills/tts/SKILL.md) · [data](../.agents/skills/data/SKILL.md) · [verify](../.agents/skills/verify/SKILL.md) |
| 为什么保留这些约束？ | [架构决策记录](adr/README.md) |
| 现在如何运行？ | 下方模块文档，行为以代码和测试为准 |
| 下一步做什么？ | [三批开发计划](ROADMAP.md#下一轮开发) · [六项配套任务](ROADMAP.md#六项配套任务) · [中长期候选](ROADMAP.md#中长期候选)，均为提案 |
| 以前做过什么？ | [版本历史](CHANGELOG.md) 与 [只读快照](archive/README.md) |

## 现行开发文档

| 文档 | 管什么 | 什么时候必读 |
|---|---|---|
| [ARCHITECTURE.md](dev/ARCHITECTURE.md) | 分层、包结构、数据模型、线程模型、启动流程、依赖策略 | 跨模块、启动、数据或线程改动 |
| [TTS-CONFIG.md](dev/TTS-CONFIG.md) | TTS 配置（多套配置、模型/音色、目录、Key、迁移）、供应商 SPI | 改供应商、配置页、Key 存储、目录回落 |
| [PLAYBACK.md](dev/PLAYBACK.md) | 播放内核：队列、分块、预取、流式、缓存、失败与重试、前台服务、睡眠 | 改听书行为、出错提示、缓存、通知栏 |
| [READER.md](dev/READER.md) | 阅读界面：连续正文、排版、段内高亮、点击段落朗读、跟随、进度、目录页 | 改阅读页、正文样式、高亮、滚动与进度 |
| [UI.md](dev/UI.md) | UI 约束：令牌、纸感原则、玻璃三档、浮动胶囊与镜头、转场与返回、无障碍 | 任何界面改动；新增控件/页面/动效 |
| [BUILD.md](dev/BUILD.md) | 构建、测试、CI、签名、真机/模拟器验收 | 第一次构建、发版、排查构建失败 |
| [TEMPLATE.md](dev/TEMPLATE.md) | 新增模块文档的骨架 | 要写新的一篇时 |

## 规范文档

| 文档 | 内容 |
|---|---|
| [RULES.md](reference/RULES.md) | 朗读规则包的 JSON 格式与行为（用户可见） |
| [ICON-SPEC.md](reference/ICON-SPEC.md) | 应用图标的画布、安全区与交付要求 |

## 归档（只读）

[`archive/README.md`](archive/README.md) 有完整的「旧文档 → 现文档」映射。归档里比较有用的几篇：

- `PROJECT.md` —— 2.9.5 时代的全景文档，现已被 ARCHITECTURE / PLAYBACK / TTS-CONFIG 取代。
- `UI-REFACTOR-2.4.md` —— 2.4.0 界面重构报告；设计判断仍可读，其中 3000 行是旧源码粘贴，不要当现状。
- `NAV-STATE.md` / `NAV-GLASS-2.6.md` / `TAB-LENS-2.7.md` / `UI-SETTINGS-2.5.md` —— 导航、玻璃、镜头、设置页的版本快照，现行结论已并入 UI.md。
- `design/` —— 当时给 AI 的提示词与参考笔记（readest、NeriPlayer），保留是为了记住取舍来源。

## 写作规则

1. 模块文档只写现状。操作放主题技能，长期取舍放 ADR，版本演进放 CHANGELOG。
2. 引用代码写「仓库相对路径 + 符号名」，**不写行号**（行号必然过期）。
3. 每个数值注明来源文件；不确定的写成「边界 / 未验证」，不要猜。
4. 现行模块文档标题下带状态块：`> 状态：现行 · 适用 <版本>（versionCode <n>）· 核对 commit <sha>`。
5. 改了行为就改文档；文档与代码冲突时以代码为准，并当场修文档。
6. 计划写在 ROADMAP，不写进 dev 文档里当已实现。

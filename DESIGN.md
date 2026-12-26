---
version: alpha
name: PageLilt
description: "A quiet, paper-like local reading and listening space: warm paper, dark ink, one emphasis color, and glass reserved for the floating bottom capsule."
colors:
  primary: "#1C4E7A"
  on-primary: "#FFFFFF"
  background: "#FAF9F6"
  surface: "#FAF9F6"
  surface-card: "#FFFFFF"
  on-surface: "#191C1E"
  on-surface-variant: "#41484D"
  outline-variant: "#C1C7CC"
  error: "#B3261E"
  primary-dark: "#9CCBF8"
  on-primary-dark: "#003355"
  background-dark: "#101416"
  surface-dark: "#101416"
  surface-card-dark: "#161A1C"
  on-surface-dark: "#E0E3E5"
  on-surface-variant-dark: "#BFC8CE"
  outline-variant-dark: "#3F484F"
  error-dark: "#F2B8B5"
typography:
  headline-medium:
    fontFamily: "sans-serif"
    fontSize: "28px"
    fontWeight: 600
    lineHeight: "36px"
  headline-small:
    fontFamily: "sans-serif"
    fontSize: "24px"
    fontWeight: 600
    lineHeight: "32px"
  title-large:
    fontFamily: "sans-serif"
    fontSize: "20px"
    fontWeight: 600
    lineHeight: "28px"
  title-medium:
    fontFamily: "sans-serif"
    fontSize: "16px"
    fontWeight: 500
    lineHeight: "24px"
  title-small:
    fontFamily: "sans-serif"
    fontSize: "14px"
    fontWeight: 500
    lineHeight: "20px"
  body-large:
    fontFamily: "sans-serif"
    fontSize: "16px"
    fontWeight: 400
    lineHeight: "24px"
  body-medium:
    fontFamily: "sans-serif"
    fontSize: "14px"
    fontWeight: 400
    lineHeight: "20px"
  body-small:
    fontFamily: "sans-serif"
    fontSize: "12px"
    fontWeight: 400
    lineHeight: "18px"
  label-large:
    fontFamily: "sans-serif"
    fontSize: "14px"
    fontWeight: 500
    lineHeight: "20px"
  label-medium:
    fontFamily: "sans-serif"
    fontSize: "12px"
    fontWeight: 500
    lineHeight: "16px"
  label-small:
    fontFamily: "sans-serif"
    fontSize: "12px"
    fontWeight: 400
    lineHeight: "16px"
rounded:
  card: "16px"
  group: "24px"
  control: "16px"
  chip: "12px"
  cover-small: "10px"
  cover-large: "16px"
  dialog: "28px"
  menu: "16px"
  mini-player: "22px"
  full: "9999px"
spacing:
  xs: "8px"
  sm: "16px"
  md: "24px"
  lg: "32px"
  touch-min: "48px"
  grid-gap: "12px"
  list-row-min-height: "72px"
  reading-horizontal: "20px"
components:
  shelf-import:
    backgroundColor: "{colors.primary}"
    textColor: "{colors.on-primary}"
    rounded: "{rounded.card}"
    height: "48px"
    padding: "12px 24px"
  settings-group:
    backgroundColor: "{colors.surface-card}"
    textColor: "{colors.on-surface}"
    rounded: "{rounded.group}"
    padding: "0px"
  settings-row:
    textColor: "{colors.on-surface}"
    rounded: "0px"
    padding: "12px 16px"
  mini-player:
    backgroundColor: "{colors.surface}"
    textColor: "{colors.on-surface}"
    rounded: "{rounded.mini-player}"
    height: "64px"
    padding: "0px 4px 0px 12px"
  bottom-navigation:
    backgroundColor: "{colors.surface}"
    textColor: "{colors.on-surface}"
    rounded: "{rounded.full}"
    height: "64px"
    padding: "8px 16px"
  dialog:
    backgroundColor: "{colors.surface-card}"
    textColor: "{colors.on-surface}"
    rounded: "{rounded.dialog}"
    padding: "24px"
---

# PageLilt DESIGN.md

> 状态：**试验接入**（分支 `experiment/design-md`）。本文把 PageLilt 的纸感视觉身份整理为适合编码代理读取的设计说明，并把关键约束落到界面（见 §11）。数值以代码和 [UI 约束](docs/dev/UI.md) 为最终依据，发现不一致时先修代码事实，再同步本文。
>
> 上游格式：[google-labs-code/design.md](https://github.com/google-labs-code/design.md)。本次没有复制上游代码、资源或示例文案。frontmatter 用 CSS 兼容的 `px` 记录逻辑数值；在 Android 中数值相等地映射为 `sp`（字号）或 `dp`（几何与间距）。

## 1. 视觉主题与氛围（Visual Theme & Atmosphere）

PageLilt 是一个安静、适合长时间停留的本地听读空间。视觉身份是**暖白 / 墨黑纸面 + 单一主色 + 克制留白**，而不是工具型仪表盘。

- 纸面负责承托内容：浅色接近暖白，深色接近墨黑；不要用大面积动态背景、贴图、渐变或发光。
- 主色只负责强调：按钮、滑杆、焦点、当前进度与选中提示。一次只保留一个强调色。
- 阅读正文是主角。当前朗读段用淡底和左侧竖线标示，其余段落保持正常文字对比度，不靠降低透明度制造层级。
- 控件以分组行、无卡片书架网格和底部浮动胶囊建立秩序；装饰少，因此选中态还必须同时依靠字重、图标或标记。
- 默认是 `Clean` 风格与动态取色优先；两条分支必须同时成立：`Clean`（连续圆角、轻微染色）与 `Material`（常规圆角），以及浅色、深色、跟随系统。

## 2. 颜色与角色（Color Palette & Roles）

frontmatter 记录品牌兜底色板。Android 12 及以上且用户未关闭动态取色时，Material You 动态色可以替换强调色角色；关闭动态取色后按所选色板推导，最终回退到品牌色。`BrandLightColors` / `BrandDarkColors` 位于 `ui/theme/Color.kt`。

| 角色 | 浅色兜底 | 深色兜底 | 用途 |
|---|---|---|---|
| `primary` / `on-primary` | `#1C4E7A` / `#FFFFFF` | `#9CCBF8` / `#003355` | 主要操作、激活态、滑杆、焦点、进度线 |
| `background` | `#FAF9F6` | `#101416` | 书架 / 阅读等纸面底色 |
| `surface` | `#FAF9F6` | `#101416` | 普通纸面与底部浮动胶囊的基底 |
| `surface-card` | `#FFFFFF` | `#161A1C` | 设置页分组卡片、弹出内容表面 |
| `on-surface` | `#191C1E` | `#E0E3E5` | 标题、正文、主要图标 |
| `on-surface-variant` | `#41484D` | `#BFC8CE` | 次要说明、未选中导航、章节状态 |
| `outline-variant` | `#C1C7CC` | `#3F484F` | 分隔线、细描边；轻量使用 |
| `error` | `#B3261E` | `#F2B8B5` | 仅表示错误与失败 |

补充规则：

- **一个强调色**：不额外引入语义外的品牌色。设置图标的五种 `SettingsTone`（紫、蓝、青、琥珀、玫红）只用于分类识别，不承载状态含义，白色图形对比度均需 ≥ 4.5:1。
- **Clean 的中性面**：中性色只做 1%（浅色）/ 1.6%（深色）的主色染色；选中容器染 12% / 20%，`surfaceTint` 透明。强调色留在交互件上，不把整页染蓝。
- **正文对比度 ≥ 4.5:1**。不要用 `alpha` 衰减普通正文来区分主次；次要文字使用 `onSurfaceVariant`，不能把主要文字做半透明。
- **交互态不靠变淡**：关闭态的点读等工具图标使用完整的 `onSurfaceVariant`，缓冲中的主播放钮保持 `primary`；状态由文案、图标或语义说明，不把可操作按钮淡成不可读。
- **自绘底板的内容色**：`GlassSurface` 这类没有 Material `Surface` 推导的底板必须显式提供 `LocalContentColor = onSurface`；否则深色模式会继承根节点黑色，标题和按钮失去对比度。
- **阅读高亮**：当前段底色为主色 6%，当前句再叠主色 18%，左侧 3px 竖条放在 9px 槽内；非当前段保持原色。
- **玻璃色**：默认玻璃/镜头底色为中性灰 `#8E8E8E`，避免整块随主色发蓝；可选择跟随主题主色。最终内容色按明暗压深或提亮，需保持可读。
- **禁止**：让未覆盖的 M3 默认紫色泄漏到界面；在设置页、书架、阅读页大面积加模糊；用颜色作为唯一状态信息。

## 3. 字体与排版（Typography Rules）

中文优先的无衬线系统字，气质克制、清晰。标题比正文更紧、更重，长文行高更松。Material 与 Clean 各有字阶；frontmatter 记录 Material 字阶，Clean 微调如下。

| 角色 | Material（字号 / 行高 / 字重） | Clean（字号 / 行高 / 字重） |
|---|---|---|
| `headline-medium` | 28 / 36 / 600 | 26 / 32 / 700 |
| `headline-small` | 24 / 32 / 600 | 22 / 28 / 600 |
| `title-large` | 20 / 28 / 600 | 20 / 26 / 600 |
| `title-medium` | 16 / 24 / 500 | 16.5 / 22 / 600 |
| `title-small` | 14 / 20 / 500 | 14.5 / 20 / 500 |
| `body-large` | 16 / 24 / 400 | 16 / 23 / 400 |
| `body-medium` | 14 / 20 / 400 | 14 / 20 / 400 |
| `body-small` | 12 / 18 / 400 | 12.5 / 17 / 400 |
| `label-large` | 14 / 20 / 500 | 14.5 / 20 / 600 |
| `label-medium` | 12 / 16 / 500 | 12.5 / 16 / 500 |
| `label-small` | 12 / 16 / 400 | 11 / 14 / 500 |

来源：`ui/theme/Type.kt`。Clean 还使用轻微负字距；字号一律通过字阶或阅读设置读取，不手写任意字号。

**阅读正文是独立排版系统**：由 `TtsSettings` 控制，默认 17sp、行高 1.7、段距 10dp、左右边距 20dp，无两端对齐。用户可在 12–24sp、行高 1.3–2.2、段距 0–24dp、边距 12–36dp 内调整，并可选系统 / 衬线 / 无衬线；应用不为阅读页另设背景色或强制常亮。正文从固定 48dp 顶栏槽下方开始，顶部再留 8dp 呼吸，底部 32dp。

**文案与断行**：中文为默认语言，英文随 `LocalAppLanguage` 提供；日文等其他语言回退中文。不要新增只有中文的可见文案。分区标签、数量（含英文单复数）也要随语言切换。标题可换行，不靠固定高度裁切；书架书名与设定页书页头最多两行，长英文标题使用 `LineBreak.Heading` + `Hyphens.Auto`，优先在连字符/词边界换行，不能把最后一个字母孤零零甩到下一行。

## 4. 组件样式（Component Stylings）

| 组件 | 视觉与行为约束 |
|---|---|
| 书架 | 无外层卡片的封面网格，按最近阅读排序；有封面显示封面，缺失才回退格式块。页面标题是唯一主标题，分区「全部书籍 / All books」用从属的 `titleMedium` + `onSurfaceVariant`，数量用 `labelMedium`。书名最多两行、作者与进度最多两行，英文使用正确单复数。有书时导入是分区标题行内的主色实心按钮，随网格首项滚动，不在网格上悬浮压字；空态直接给导入入口。网格最小单元格宽 150px、间距 12px。 |
| 设置分组 | 大圆角（24px）卡片配分组行，无阴影；行最小高 72px，图标底 40px、圆角 12px；分隔线从文字起点开始，而不是贯穿图标。子页顶栏 48px 高，返回箭头 + 标题。 |
| 阅读页 | 固定 48px 顶栏槽，收起态是小章节名 + 状态，展开态是操作行；正文不被顶栏盖住。当前段淡底 + 左侧竖线；无卡片外框。书页头长标题使用标题断行策略；封面格式块在大字模式下按图标式徽标封顶。系统字体 ≥1.3× 或可用宽度不足 344px 时，展开操作行改为 7 个等宽图标键（目录用列表图标、书签用书签图标，均有 `contentDescription`），可用宽度不足 336px 时省略独立收起键，保留 6 个核心操作，仍可上下滑或点空白收起。 |
| 迷你播放条 | 64px 高的底部浮动胶囊，左右留白 16px、底部 6px；内含封面、书名/章节、播放控制与底部 2px 进度线。常规字号显示主标题 + 章节副行；字体 ≥1.3× 时只保留单行主标题，隐藏副行避免被 64px 高度裁掉半行。封面格式徽标不随字体无限放大，保持单行居中。播放/暂停键必须有本地化的 `contentDescription`。列表底部需为它和导航预留空间。 |
| 底部导航 | 64px 高、50% 圆角的浮动胶囊，左右和底部各留 16px；三个 tab（书架 / 书签 / 设置）。选中态是一枚可按下涨起、拖动跟手、松手回弹的镜头，并放大对应图标和标签；轻点不进入拖拽态。 |
| 对话框 / Sheet | 对话框圆角 28px；底部 Sheet 顶部圆角 28px，底部直角；使用 `surfaceContainer*` 色，无投影。 |
| 图标按钮 | 点击区至少 48px；视觉较小的图标用 padding 补足。每个图标按钮都有 `contentDescription`；选中态除颜色外必须有字重、图标或标记变化。 |

所有新控件先从 `BookVoiceDesign.tokens` 或已有行、Sheet、按钮拼装；不要复制一份近似样式。Material 与 Clean 的几何差异由令牌提供，不在调用点写 `16.dp` 一类魔法数。

## 5. 布局与间距（Layout Principles）

- 公共布局栅格是 **8px 基准**：`xs = 8`、`sm = 16`、`md = 24`、`lg = 32`。需要其它尺寸时使用已有的页面/组件令牌，不临时发明数值。
- 卡片圆角 16px、分组 24px、对话框 / Sheet 28px、迷你播放条 22px、底部导航胶囊 50%；Clean 使用连续圆角，Material 使用常规圆角。
- 书架左右留白：Material 16px / Clean 20px；阅读页使用排版设置中的边距。触控目标最小 48px，列表行最小 72px。
- 首屏和长列表保持稳定：不要用跳动的进度条或假百分比掩盖加载；骨架、占位和真实状态分开表达。
- 主体内容不得被底部浮动胶囊或悬浮按钮遮挡；宿主通过 `LocalFloatingChromeReserve` 暴露占位，书架导入入口进入内容流。
- 新页面或浮层先判断能否复用现有 tab、全屏 overlay、Sheet 或设置子页；不要为一次性功能新建一套导航。

## 6. 层级与玻璃（Depth & Elevation）

这套界面用**表面明度、描边和留白**做层级，而不是阴影。

- 普通页面、卡片、对话框、阅读页与设置页：**无阴影、无渐变背景、无发光、无贴图背景**。
- 底部浮动胶囊是唯一允许的玻璃区域；它使用 64px 胶囊形体、边缘折射或降级为模糊/纯色。迷你播放条的底部浮动表面也复用 `GlassSurface`。底部胶囊的轻微投影与玻璃高光只服务于这个受控区域，不能扩散成通用卡片阴影。
- 液态玻璃三档由 `resolveGlassTier` 决定：
  - `Solid`：Android 11 及以下，纯色 + 描边。
  - `Blur`：API 31–32，或 API 33+ 但用户关闭 / 不可用 / 已回落；实时背板 + 28px 模糊 + tint。
  - `Liquid`：API 33+ 且用户开启且设备可用；在模糊上叠加边缘折射（导航折射 0.42、边缘带 14px；镜头折射 4px、边缘带 12px）。
- 液态不可用必须能解释原因（系统版本、省电模式、低内存等）。`LiquidGlassFrameWatcher` 连续掉帧时，本次会话降回 `Blur` 并只提示一次，不反复重试。
- 默认关闭液态；动态取色、玻璃、降级都是一等状态，不是事后装饰。

## 7. 动效（Motion Rules）

动效只解释状态变化，不模拟进度，也不拖延操作。默认时长 **260ms**；超过 400ms 的动效必须在代码注释中写明理由。

| 场景 | 规格 |
|---|---|
| 页面进入 / 退出 | 进入 300ms，`CubicBezier(0, 0, 0, 1)` + spring(1.0, 400)；退出 160ms，scale 0.99 |
| Tab 切换 | 交叉淡化：进 180ms / 出 120ms；不做横滑 |
| Sheet 内分页 | 300ms |
| 底部胶囊选中 / 镜头回弹 | 260ms `FastOutSlowIn`；回弹 spring(0.62, MediumLow) |
| 按压反馈 | 按下 spring(1.0, 1000)，抬起 spring(0.82, 420)；Clean 才启用 press-scale |
| 容器变形 | 展开 spring(0.9, 260)，关闭 250ms；底层缩到 0.94、圆角到 28px |
| 主题揭示 | 展开 640ms / 收起 560ms，图标转动 56°；这是覆盖全屏的刻意例外，需保留注释 |

先有状态，再有过渡；不要在状态未确定时用动画伪造完成或进度。转场期间由 `BackGate` 处理重复返回，玻璃掉帧降级不反复尝试。

## 8. Do's and Don'ts

### Do

- 先读 [UI 约束](docs/dev/UI.md)、[ADR 0003](docs/adr/0003-paper-ui.md) 和 [ui 技能](.agents/skills/ui/SKILL.md)，再从最接近的现有页面和组件开始改。
- 用 `BookVoiceDesign`、`MaterialTheme.colorScheme` 与既有组件，保持 Material / Clean 两套令牌同步。
- 用字重、图标和文案补足非颜色线索；提供中英文文案与 `contentDescription`。
- 为深色底的自绘浮层显式下发 `onSurface`；在 200% 字体下检查展开/收起顶栏、迷你胶囊、设置行与 Sheet 的裁切和触控。
- 大字体下用「图标键 + 完整语义」或收起次要信息腾空间，不缩小核心操作的字号来硬塞。
- 触及导航时走 `AppRoot.dispatchBack` 与 `BackPolicy`；保持预测性返回与手势预览可用。
- 改令牌、圆角、字阶或玻璃策略时，同步更新本文件的 frontmatter / 正文和对应测试。

### Don't

- 不要新增普通阴影、渐变、发光、贴图背景或 M3 默认紫残留。
- 不要让正文靠低透明度变淡；不要把装饰色当错误/成功语义。
- 不要用黑色默认内容色直接绘制深色浮层，也不要靠降低 alpha 把仍在工作的播放/点读控件变灰。
- 不要在设置页、书架或阅读页加大面积玻璃 / 模糊。
- 不要在书架上固定一个悬浮按钮压在网格上；它会在滚动或偶数本书时盖住右列书名、作者和进度。
- 不要在页面里绕开 `dispatchBack` 自行 pop，或用动画掩盖加载。
- 不要引入未确认的新依赖或更换主题栈来复刻其它产品的风格。

## 9. 适配与降级（Responsive Behavior & Fallbacks）

- **明暗与取色**：浅色、深色、跟随系统都要成立；动态取色关闭后两套品牌兜底都必须通过对比度检查（`ThemeContrastTest`）。
- **深色浮层**：`GlassSurface` 下发 `onSurface`；底部胶囊的标题在浅色和深色都保持足够对比度，不能只在浅色碰巧可用。
- **字体缩放**：系统字体放大到 200% 时，顶栏、设置行、Sheet、底部迷你胶囊不裁切。用 `heightIn(min = …)` 和可换行文本，不用锁死单行高度。阅读页允许用户从 12sp 调到 24sp，同时保持边距、行高、段距可调。
- **底部胶囊的大字策略**：常规字号保留书名 + 章节两行；1.3× 起只保留书名主行，封面格式文字保持图标式单行大小。阅读页迷你条同样只保留主行，完整章节可在播放设置里查看。
- **阅读顶栏的紧凑策略**：宽屏常规字号保留「目录 / 书签」文字；字体 ≥1.3× 或可用宽度不足 344dp 时改成等宽图标键，避免 7 个带字按钮挤出屏幕。紧凑模式下宽度不足 336dp 时隐藏独立收起键，其余 6 个操作仍有 48dp 触控区。
- **触控**：最小目标 48px；镜头拖动越界最多 6% 宽度并回弹，松手落到最近 tab，不传非法索引。
- **玻璃降级**：API ≤ 30 走 `Solid`；API 31–32 走 `Blur`；API 33+ 才可能 `Liquid`。省电模式 / 低内存 / 掉帧时自动降级，界面不能因此失去操作。
- **长内容与无障碍**：图标按钮均有描述；文字支持 Wrap / Ellipsis 时保证关键信息通过语义仍可读；纯阅读进度按段落记录，不显示虚假的逐字精确进度。

## 10. 给编码代理的接入提示（Agent Prompt Guide）

在 PageLilt 中做界面任务时，可以把下面这段作为起点：

> 你正在修改 PageLilt（Android / Jetpack Compose）的界面。先读取仓库根 `DESIGN.md`、`docs/dev/UI.md` 与 `.agents/skills/ui/SKILL.md`。沿用暖白 / 墨黑纸面、单一主色、克制留白；普通页面不加阴影、渐变、发光或贴图背景，只有底部浮动胶囊使用玻璃及三档降级。控件先复用 `BookVoiceDesign` 令牌和已有行、Sheet、按钮，同时保持 Material 与 Clean、浅色与深色、动态取色关闭路径。正文保持 ≥4.5:1 对比度，触控 ≥48dp，并检查 200% 字体。任何令牌变更都要更新 `DESIGN.md` 与本分支的契约测试。

实现前核对：

1. 是否会改变既有用户数据、包名、签名、依赖或版本？若是，先停下确认，不要随视觉试验夹带。
2. 是否能在现有页面 / 抽屉内完成，而不是新增路由或大块玻璃？
3. 两套风格、明暗、200% 字体与返回路径是否都覆盖？

## 11. 试验验收（Trial Verification）

试验已从说明落到以下界面改动，仍未合并、未升版本、未改依赖或持久化：

- `DesignMdContractTest` 读取根 [DESIGN.md](DESIGN.md) 的 YAML frontmatter，核对其中的关键颜色、Material 字阶和组件尺寸仍与源码一致；它不是上游官方校验器，不能替代对上游 schema 的验证。
- `GlassSurface` 为子内容提供 `onSurface`，修复深色模式迷你胶囊标题发黑；`MiniPlayer` 标题显式用 `onSurface`，播放/暂停键补本地化 `contentDescription`。
- 书架分区标题降为从属字阶并同步中英文/数量单复数；书名与作者/进度允许两行，英文长标题按标题边界换行。新增 `ShelfCopyTest`。
- 书架导入入口从悬浮按钮移入分区标题行（随网格滚动）；网格不再被任何浮动按钮遮挡，`LocalFloatingChromeReserve` 只负责底部导航/迷你播放条。
- 阅读页书页头长标题不再留下孤立尾字；点读关闭态改为完整 `onSurfaceVariant` 并把触控槽补到 48dp；缓冲中的播放钮保持主色。
- 系统字体 ≥1.3× 起，底部迷你胶囊只保留主标题、封面格式块封顶字号；阅读顶栏改用图标操作键，不小于 336dp 时保留全部 7 个操作，更窄时收起独立关闭键。新增 `CompactChromePolicyTest` 覆盖阈值、非法输入、宽度和双语标签。
- 运行 `.\gradlew.bat testDebugUnitTest` 与 `.\gradlew.bat assembleDebug`，并在本地 Android 15 模拟器核对浅色 / 深色、200% 字体与 320dp 窄屏下的书架、设置、迷你胶囊和展开 / 收起阅读顶栏；未在实体机做本试验回归。
- 若将来决定采用：把本分支改动并入主分支前，需要按上游最新 schema 复核 frontmatter，再决定是否将本文件接入 `docs/README.md` 和正式 UI 技能；不采用时直接丢弃本分支即可，不影响 `main`。

# UI 与交互约束

> 状态：试验改动（`experiment/design-md`，未合并）· 适用 3.4.0（versionCode 75）· 基线 commit 85c0bb8 · 改行为须同步本文件

界面方向是「纸感阅读器 + 克制的浮层」：暖白/墨黑底、单一主色、无阴影无渐变；只有底部导航允许液态玻璃，并且必须能降级。

品牌显示名为 PageLilt，关于页的标题和说明随 `LocalAppLanguage` 切换。内部 `BookVoice*` 符号沿用原名。新功能的视觉基准见 [ADR 0003](../adr/0003-paper-ui.md) 与 [ui 技能](../../.agents/skills/ui/SKILL.md)。

启动器图标由墨蓝书页、琥珀声波和米白底组成，分层与导出见 [图标规范](../reference/ICON-SPEC.md)。

## 0. 职责与边界

- **负责**：设计令牌、配色与主题、形状与间距、动效时长、玻璃三档、浮动胶囊与可拖拽镜头、导航结构与返回、各页面视觉规格、无障碍。
- **不负责**：正文排版数值与阅读交互（[READER.md](READER.md)）、播放状态机（[PLAYBACK.md](PLAYBACK.md)）。
- **对外接口**：`BookVoiceTheme` / `BookVoiceDesign`（令牌）/ `BookVoiceTabBar` / `resolveGlassTier` / `AppRoot.dispatchBack`。

## 1. 关键文件

| 文件 | 职责 |
|---|---|
| `ui/theme/Tokens.kt` | `BookVoiceTokens`（几何/间距/描边）、`BookVoiceReadingTokens`、`BookVoiceMotionTokens`；Material / Clean 两套 |
| `ui/theme/Theme.kt` | 动态取色、`BrandLightColors` / `BrandDarkColors`、Clean 风格染色、`LocalBookVoiceTokens` |
| `ui/theme/Dimens.kt` | 8dp 栅格 `Spacing.xs/sm/md/lg` |
| `ui/theme/Type.kt`、`ContinuousShape.kt`、`PressIndication.kt` | 字阶、连续圆角、按压反馈 |
| `ui/glass/LiquidGlassPolicy.kt` | 三档判定、不可用原因、tint alpha、折射权重 |
| `ui/glass/NavGlassEffect.kt`、`NavGlassBackdrop.kt`、`LiquidGlassFrameWatcher.kt` | 玻璃渲染、实时背板、掉帧降级 |
| `ui/components/TingshuTabBar.kt` | `BookVoiceTabBar`：64dp 胶囊、镜头、折射（文件名是历史遗留，类名已是 BookVoice） |
| `ui/components/TabBarLensState.kt`、`TabBarLensMath.kt`、`TabLensRefraction.kt` | 镜头几何/手势/回弹与折射 |
| `ui/nav/NavigationTransitions.kt`、`BackPolicy.kt`、`BackGate.kt`、`SeekableBackTransition.kt` | 页面转场、返回优先级、转场去重、可预测返回 |
| `ui/morph/MorphOverlayHost.kt` | 胶囊/书卡 → 阅读页的容器变形 |

## 2. 令牌与风格

- 两套风格：`Material`（常规圆角）与 `Clean`（连续圆角、中性面轻染色）。由外观设置切换，行为一致。
- 布局间距只取 8dp 栅格的整数倍（`Spacing.xs=8 / sm=16 / md=24 / lg=32`）。
- 常用几何（Material 套）：触控最小 48dp、迷你播放条 64dp、阅读顶栏槽 48dp、列表行最小 72dp、卡片圆角 16dp、分组 24dp、Sheet 顶部 28dp、胶囊 22dp。
- 阅读专属：正文左右边距默认 20dp、顶部呼吸 8dp、底部 32dp、高亮竖条 3dp（左槽 9dp）、高亮底色 alpha 0.06、句子高亮 0.18。

**规则**：新控件从 `BookVoiceDesign.tokens` 取值和形状，不写 `16.dp` 这类魔法数；新增一套风格时两套令牌都要补齐。

## 3. 颜色与主题

- 动态取色优先（Android 12 / API 31+），可在外观里关闭；关闭后按调色板回落，最后兜底品牌色 `BrandLightColors` / `BrandDarkColors`。
- Clean 风格只对中性面做 1% / 1.6% 的品牌色染色，强调色只留在交互件上。
- 语义色只保留 **primary** 与 **error**；其余装饰色必须能通过对比度检查（`ThemeContrastTest`）。
- 正文对比度 ≥ **4.5:1**；不用 `alpha` 衰减非重点正文（2.4 报告里 0.5/0.35/0.28 的衰减实测只有 3.29/2.17/1.83）。
- 主题切换走 `ThemeRevealHost`（圆形揭示），启动窗口底色按实际明暗预先设置，避免闪白。

## 4. 动效

| 场景 | 时长 / 曲线 | 来源 |
|---|---|---|
| 页面进入 | 300ms，`CubicBezier(0,0,0,1)` + spring(1.0, 400) | `MotionTokens.pageEnter*` |
| 页面退出 | 160ms，scale 0.99 | 同上 |
| 设置子页（手机） | spring(noBouncy, mediumLow)，闸门 350ms | `NavigationTransitions` / `BackGate` |
| tab 交叉淡化 | 进 180ms / 出 120ms | `TAB_FADE_*` |
| Sheet 内分页 | 300ms | `SHEET_PAGE_SLIDE_MILLIS` |
| 胶囊选中滑动 | 260ms `FastOutSlowIn` | `LensSlideSpec` |
| 胶囊拖动回弹 | spring(0.62, MediumLow) | `LensSettleSpec` |
| 按压 | 按下 spring(1.0, 1000) / 抬起 spring(0.82, 420) | `PressIn/OutSpec` |
| 引导步骤 | 进 360ms / 出 300ms，淡入 280 / 淡出 220 | `OnboardingFlow` |
| 容器变形 | spring(0.9, 260)，关闭 250ms，底层缩到 0.94、圆角 28dp | `MotionTokens.morph*` |
| 主题揭示 | 展开 640ms / 收起 560ms，图标转 56° | `MotionTokens.reveal*` |

**规则**：默认 260ms；超过 400ms 的动效必须在代码注释里写理由。「先有状态、后有过渡」，不要用动画掩盖加载。

## 5. 液态玻璃

三档，由四个事实决定（`resolveGlassTier`）：系统版本、用户开关、设备可用性、本次进程是否已回落。

| 档 | 条件 | 表现 |
|---|---|---|
| `Solid` | Android 11 及以下（API ≤30） | 纯色 + 描边 |
| `Blur` | API 31–32，或 API 33+ 液态关闭/不可用/已回落 | 实时页面快照 + 28dp 模糊 + tint |
| `Liquid` | API 33+ 且开启且可用 | 模糊层 + 边缘折射（中间按 `(1-depth)^2` 归零） |

- 玻璃 tint alpha：Solid 1.0（自定义背景 0.62）/ Blur 0.75 / Liquid 暗 0.48、亮 0.56。
- 折射参数：导航 `REFRACTION=0.42`、边缘带 14dp、内描边 1.6dp；镜头折射 4dp、边缘带 12dp。
- 不可用原因要能解释：需要 Android 13、省电模式、低内存。
- **掉帧降级**：`LiquidGlassFrameWatcher` 采样 120 帧，慢帧（>21ms）超过 30 次就本次会话关闭液态、回 Blur，并 Toast 一次；不反复重试。
- 玻璃只在底部导航出现；设置页、书架、阅读页**不要**加玻璃与阴影。

## 6. 导航与返回

```
AppRoot
  ├─ 三个 tab：书架 / 书签 / 设置（AnimatedContent 交叉淡化）
  ├─ 播放页：全屏 overlay（变形长出来，不是路由）
  ├─ 目录：播放页内的浮层
  └─ TTS 配置编辑：跨 scene 全屏页（自己处理未保存确认）
```

- 返回唯一入口 `dispatchBack`；优先级在 `BackPolicy.resolve`（纯函数，有测试）：

| 优先级 | 当前 | 动作 |
|---|---|---|
| 1 | TTS 编辑页 | 页面自己处理 |
| 2 | 目录浮层 | 关闭目录 |
| 3 | 播放 overlay | 收起播放页 |
| 4 | 设置子页 | 回设置首页 |
| 5 | 设置首页 / 书签 | 切回书架，不退出 |
| 6 | 其它 | 系统默认 |

- `BackGate` 在 350ms 转场窗口内吞掉重复返回，连点不会连续 pop。
- 手势预览：`PredictiveBackHandler` 拖动时下层页面实时垫在下面（子页→首页、首页→书架、目录→阅读页），松手才切。
- 页面状态由宿主提升保存（`SceneStates` + `SaveableStateProvider`）；页面内不要自己建 `LazyListState`。

## 7. 浮动胶囊与可拖拽镜头

- 容器：64dp 高胶囊，贴底 + 侧边留白，内容为三个 tab；`LocalFloatingChromeReserve` 向页面暴露占位高度，避免列表被遮。
- 选中态由一枚镜头绘制：按下即涨起（不等长按），拖动跟手，松手 spring 回弹到最近 tab。
- 越界拖拽最多 6% 宽度（`LensRubberBandFraction`），松手回弹，不回传非法 index。
- 跨 tab 时触发 haptic；轻点仍走普通 click，不经过拖拽状态机。
- 镜头颜色默认中性灰，可跟随主题或自定义（`AppearanceSettings`）；玻璃开启时叠加边缘折射。
- 镜头放大下方 tab 图标与文字；收边时不得溢出胶囊（2.7 版本修过这个问题，别回退）。

## 8. 页面视觉规格

| 页面 | 要点 |
|---|---|
| 书架 | 无卡片容器；网格按最近阅读排序；EPUB 显示封面，缺失回退格式块；分区标题用从属的 `titleMedium`、数量用 `labelMedium`，不抢页面标题；书名与作者/进度组各最多两行，长英文书名优先在连字符处换行，不只留一个孤字；分区标题和本数随 `LocalAppLanguage` 中英文切换；有书时导入是分区标题行内的主色实心按钮，随网格首项滚动，不悬浮于封面/文字上；空态直接给导入入口 |
| 设置首页 | 大标题 + 圆形外观按钮 + 搜索框；白色/深色大圆角分组卡片（24dp）；行最小 56dp，图标 40dp、圆角 12dp；分隔线从文字起点开始 |
| 设置子页 | 顶栏 48dp，返回箭头 + 标题；滚动位置与大标题折叠由宿主持有 |
| 阅读页 | 顶栏固定 48dp 槽（收起=小章节名+状态，展开=操作行）；正文从槽下开始；当前段 3dp 竖条 + 淡底。书页头长标题用 `LineBreak.Heading` + `Hyphens.Auto`，避免英文长词只剩一个尾字母换行。系统字体 ≥1.3× 或可用宽度不足 344dp 时，展开操作行改为等宽图标键（目录/书签带 `contentDescription`），可用宽度不足 336dp 时省略独立收起键，仍可上下滑或点空白收起；点读关闭态用完整 `onSurfaceVariant`，触控槽 48dp |
| 迷你播放条 | 64dp 浮动胶囊，常规字号显示主标题 + 章节副行；系统字体 ≥1.3× 时只保留单行主标题，隐藏副行避免被 64dp 高度裁切；40dp 封面格式块按图标式徽标封顶视觉字号且不换行；播放/暂停按钮有本地化的 `contentDescription`。深色模式下底板由 `GlassSurface` 下发 `onSurface`，正文不能继承根节点的黑色默认值 |
| 目录 | 顶部封面/书名/作者/章节数；分卷折叠，当前卷展开，当前章高亮并滚到可见 |
| 对话框 / Sheet | 圆角 28dp / 顶部 28dp；无阴影；颜色取 surfaceContainer 系列 |

## 9. 无障碍

- 所有图标按钮必须有 `contentDescription`（返回、更多、搜索、删除、A-、A+、书签、目录）。
- 触控目标 ≥ 48dp（含视觉上更小的图标，用 padding 补足）。
- 字体放大到 200%：阅读顶栏、设置行、Sheet 与底部迷你胶囊不裁切；标题行高允许增长（`heightIn` 而非固定高度）。迷你胶囊从 1.3× 起收起副行；阅读顶栏在字体 ≥1.3× 或宽度不足 344dp 时改用等宽图标键；紧凑模式下窄于 336dp 时省掉独立收起键，不能靠缩小字号硬塞。
- 颜色不是唯一信息载体：选中态除颜色外要有图标或字重变化。
- 动态取色关闭后仍要满足对比度下限（`ThemeContrastTest` 覆盖两套主题）。
- 深色底上面的自绘浮层必须显式提供内容色（`GlassSurface` 下发 `onSurface`）；不能依赖根节点默认黑色，否则胶囊、底部条里的标题会失去对比度。
- 交互态的关闭/缓冲不能靠降低关键控件的 alpha 来表达：点读关闭态用完整 `onSurfaceVariant`，缓冲中的主播放钮保持主色，状态另由文案与语义承载。

## 10. 禁止清单

- 新增阴影（`elevation > 0`）、渐变、发光、贴图背景。
- 露出 M3 默认紫（未覆盖的 color role）。
- 在设置页 / 书架 / 阅读页加玻璃或模糊。
- 在书架上用固定悬浮按钮盖住网格的书名/作者；导入入口放进内容流。
- 用 alpha 衰减正文来区分重点/非重点。
- 页面里自己 `BackHandler` 做 pop，绕过 `dispatchBack`。
- 用虚构进度误导用户（加载中显示确定进度百分比）。
- 新增用户可见文案只写中文。

## 11. 验收清单

1. 浅色 / 深色 / 跟随系统三种外观下，书架、设置、阅读页、目录都无紫色残留、无阴影。
2. 正文对比度 ≥4.5:1（截图取样或 `ThemeContrastTest`）。
3. 胶囊拖动：按下涨起、跟手、越界回弹、松手落到最近 tab；只轻点不触发拖拽。
4. 玻璃：API 33 设备开启后边缘有折射；开启省电模式 → 提示不可用并回 Blur；快速滑动时掉帧会回落且只提示一次。
5. 返回：子页连按 5 次只逐级回退；手势拖动能看到下层页面。
6. 字体 200% + 最大字号阅读：展开/收起顶栏、主播放钮与封面格式块不裁切；迷你胶囊只显示单行主标题；设置行不裁切。360dp 宽时展开顶栏保留 7 个操作键，320dp 窄屏自动省去独立收起键。

## 12. 已知取舍与坑

- **不做实时模糊 + 封面取色**：换中低端机稳定帧率与 0 新依赖。
- **玻璃只给导航**：阅读页大面积模糊会拖帧，且纸感主题不需要。
- **两套令牌**：Material/Clean 各一份，改一处要同步另一处，否则切换风格时错位。
- **紧凑顶栏**：字体 ≥1.3× 或宽度不足 344dp 时，图标键牺牲「目录 / 书签」的文字可见性，换来大字 / 小屏不裁切；`contentDescription` 保留语义。紧凑模式窄于 336dp 时收起改走上下滑或点空白，不再硬挤第 7 个 48dp 键。
- **迷你胶囊的自适应**：字体 ≥1.3× 隐藏章节副行是 64dp 胶囊高度下的取舍；要同时显示两行就得加高胶囊并重算底部占位，留作后续再评估。
- **文件名历史遗留**：`TingshuTabBar.kt` 里是 `BookVoiceTabBar`，改名会动 import，收益不大。
- **`BackGate` 的 350ms** 比转场（300 进 / 160 退）略宽，调小会让连点穿透。

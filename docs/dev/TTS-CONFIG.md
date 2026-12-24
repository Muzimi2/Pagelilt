# TTS 配置与供应商

> 状态：现行 · 适用 3.4.0（versionCode 75）· 核对 commit 08d26be + 本次工作区 · 改行为须同步本文件

TTS 配置是「一套能发声的账号/端点/模型/音色的组合」。同一个供应商可以有多条配置，阅读时用其中一条。

## 0. 职责与边界

- **负责**：配置的增删改查、Key 与端点存储、模型/音色库、在线目录拉取与回落、试听、供应商 SPI 与注册。
- **不负责**：分块与队列（[PLAYBACK.md](PLAYBACK.md)）、音频缓存文件管理（同左）、朗读规则实现（`tts/rules`）、阅读页排版（[READER.md](READER.md)）。
- **对外接口**：`Settings.state`（含 `configs` / `activeConfigId`）、`ProviderRegistry`、`TtsProvider`、`Speech.speakPreview`。

## 1. 关键文件

| 文件 | 职责 | 可单测 |
|---|---|---|
| `data/settings/TtsConfig.kt` | `TtsConfig` 模型 + `TtsConfigs` 纯函数（模板/复制/归一/删后顺延/旧数据迁移） | ✅ |
| `data/settings/TtsConfigJson.kt` | 配置 JSON 编解码，`Settings` 与备份共用 | ✅ |
| `data/settings/Settings.kt` | 持久化、默认值、`normalizeActive` / `normalizeConfig`、坏串保护 | ⚠️ 依赖 prefs |
| `tts/TtsProvider.kt` | SPI：`ProviderConfig` / `Voice` / `TtsCatalog` / `SynthRequest` / `TtsException` | ✅ |
| `tts/ProviderRegistry.kt` | 注册表与回落（`active(id)` 找不到就用第一家） | ✅ |
| `ui/settings/TtsConfigListScreen.kt` | 配置列表：搜索、新增模板、复制、删除确认 | ❌ UI |
| `ui/settings/TtsConfigEditScreen.kt` | 编辑页：名称/Key/端点、模型与音色库、试听、保存/删除/未保存确认 | ❌ UI |
| `ui/settings/TtsCatalogSheet.kt` | 「可用模型与音色」弹层：在线目录、内置回落、手动添加 | ❌ UI |
| `ui/settings/TtsModelVoiceTab.kt`、`TtsConfigUi.kt` | 模型/音色分区与供应商头像 | ❌ UI |
| `ui/player/PlayerSheets.kt` | 阅读页音色面板：切配置、切音色、手填音色 ID | ❌ UI |
| `tts/system/*` | 系统 TTS：供应商、设置跳转、状态与日志 | 部分 ✅ |

## 2. 数据与持久化

### 2.1 模型

```
TtsConfig
  id          UUID，创建后不变
  name        显示名；默认取供应商名，重名自动加「 2 / 3」
  providerId  mimo | minimax | openai | deepgram | system
  apiKey      system 用不到，其余可空（本地网关）
  baseUrl     空则用供应商 defaultConfig.baseUrl
  model       当前选中模型
  voice       当前选中音色 ID（Deepgram 存完整 model 名）
  models      这个配置导入过的模型库
  voices      音色库：id / label / hint
```

`TtsConfigs.normalizeLibrary` 是所有写路径的收口：选中值必须落在库里、去重、只有 ID 的旧音色补显示名。

### 2.2 存储

- 位置：`bookvoice_settings`（SharedPreferences）里的 `configs` JSON 数组 + `activeConfigId`。
- 写：`Settings.update` / `commit` → `normalizeActive`（选中项失效就顺延到第一条）→ 落盘 → 更新 `StateFlow`。
- 读：`readConfigs()` 成功则用；失败走 `migrateLegacy()`（2.0.x 的 `providers` 每家一份 + `activeProvider`）。
- **坏串保护**：`configs` 解不开时置 `configsUnreadable`，在用户新建配置前不写回空列表，避免把原始串覆盖掉。
- 备份：`BackupManager` 用 `TtsConfigJson.encode(config, includeApiKey = false)`，导入时 `apiKey` 一律清空（`copy(apiKey = "")`）。

### 2.3 当前配置的语义

- 新增/编辑**不抢占**当前朗读配置；只有当前配置失效（被删）时才自动接管到第一条。
- 切换当前配置发生在**阅读页的音色面板**（`VoicePickerContent` → `onSelectConfig`），配置列表页没有「启用」开关。
- 一条配置都没有时，`activeConfigOrDefault()` 回落到 MiMo 模板，播放不崩。

## 3. 主流程

### 3.1 新增一条配置

```
列表页 ⊕ → 选供应商（注册表顺序）
   └─ TtsConfigEditScreen(templateId = providerId)
        ├─ TtsConfigs.template(...)  取 defaultConfig + 默认音色，建库
        ├─ 用户填 Key / 端点，或从目录导入模型与音色
        └─ 保存：TtsConfigs.replace(configs, draft)
```

- 保存时若当前没有有效配置，新配置成为当前；否则保持原当前配置，Toast 提示「可在阅读页音色里切换使用」。
- 没有改动时主按钮是「完成」，直接返回，不写盘、不谎报已保存。

### 3.2 在线目录

- 编辑页「添加模型与音色」打开 `TtsCatalogSheet`，用**草稿里的 Key/baseUrl** 调 `provider.fetchCatalog(...)`。
- 失败回落 `builtinCatalog()` 并在 note 里写原因；已存在的模型/音色不出现在可导入列表里。
- `requiresApiKey = false` 的供应商（系统 TTS）即使没 Key 也走 `fetchCatalog`，否则拿不到引擎真实音色。
- 目录只增不减：导入是并入库，不会删掉用户手填项。

### 3.3 试听

- 编辑页底部「试听」调 `Speech.speakPreview(text, config = draft)`，合成结果不写缓存、不推进阅读进度。
- 停止 = `Speech.stop()`；离开页面、保存、删除都会先停掉试听，避免声音继续播而页面已无停止入口。

## 4. 状态与 UI 契约

| 位置 | 必须表现 |
|---|---|
| 列表页 | 按供应商分组；搜索匹配「名称 / 供应商 / 模型 / 音色」；未知 `providerId` 单独显示且可删；删除需二次确认 |
| 编辑页 | Key 默认遮住，可切换明文；保存按钮在无改动时是「完成」；返回时有未保存确认 |
| 目录弹层 | 加载中显示进度；失败显示 note 且仍可导入内置项；可手填模型/音色 ID |
| 阅读页音色面板 | 横向配置胶囊（当前高亮）+ 音色列表 + 手填音色 ID + 「管理配置」入口；无配置时给空态与「去添加配置」 |
| 系统 TTS | 显示引擎状态；失败给「打开系统 TTS 设置」入口；提供引擎日志对话框 |

无障碍：图标按钮必须有 `contentDescription`（返回、更多、删除、搜索）；对话框标题可读。

## 5. 失败、降级与文案

| 情况 | 行为 | 用户看到 |
|---|---|---|
| 目录接口失败 / 超时 | 回落内置目录 | 「在线获取失败：…；已使用内置目录」+ 重试 |
| 未填 Key | 用内置目录，不请求网络 | 「未填 Key，使用内置目录；填 Key 后可自动获取账号音色」 |
| Key 无效（401/403） | `TtsException.Auth`，**不重试** | 「Key 无效或已过期」 |
| 余额/额度耗尽（如 Deepgram 402） | `TtsException.Quota`，停止整本朗读 | 「账户额度不足」+ 停止，不跳段 |
| 系统 TTS 初始化失败 | 不崩；给设置入口 | 「系统 TTS 不可用，请检查引擎」 |
| 系统引擎不支持文件合成 | 合成失败但有可读原因 | 「该音色不支持导出音频，请换一个系统音色」 |
| `configs` JSON 损坏 | 不覆盖原串，标记不可读 | 列表为空但提示；新建后恢复正常写入 |

## 6. 测试与验收

- 已有单测：`TtsConfigsTest`、`TtsConfigJson` 相关断言、`TtsCatalogTest`、`ProviderRegistryTest`、`DeepgramProviderTest`、`MiniMaxHexTest`、`MiniMaxStatusTest`、`SystemTtsLogTest`。
- 必补：新增供应商的协议解析纯函数、错误码映射；`activeIdAfterDelete` 的边界（删当前 / 删非当前 / 删空）。
- 手动清单：
  1. 新增一条配置 → 填 Key → 拉目录 → 导入模型/音色 → 保存 → 阅读页切换 → 能出声。
  2. 无 Key 拉目录 → 出现内置列表与提示。
  3. 删掉当前使用的配置 → 自动顺延到第一条，播放不断。
  4. 编辑页返回 → 未保存确认出现；丢弃后列表不变。
  5. 导出备份 → 文本里搜不到 `apiKey`；导入后配置还在但 Key 为空。

## 7. 改动指引

- **加字段**：`TtsConfig` 加参数 → `TtsConfigJson.encode/decode` 同步（decode 必须可缺省）→ `TtsConfigs.normalizeLibrary` 决定是否要归一 → 核对 `BackupManager` 导出、合并与密钥排除。
- **改归一规则**：会影响已有配置的选中值，改前先想「用户的选中音色会不会被换掉」。
- **改当前配置语义**：`Settings.normalizeActive` 是唯一入口，不要在 UI 里直接改 `activeConfigId` 的值而不走 `update`。
- **加供应商**：见 §8 与 [tts 技能](../../.agents/skills/tts/SKILL.md)。

## 8. 供应商一览

| id | 显示名 | 格式 | 流式 | 需要 Key | 默认端点 | 默认模型 / 音色 |
|---|---|---|---|---|---|---|
| `mimo` | 小米 MiMo | wav | ✅ | ✅ | `https://api.xiaomimimo.com/v1/chat/completions` | `mimo-v2.5-tts` / `mimo_default` |
| `minimax` | MiniMax | mp3 | ❌ | ✅ | `https://api.minimax.cn/v1/t2a_v2` | `speech-2.8-hd` / 空（需拉目录或手填） |
| `openai` | OpenAI 兼容 | mp3 | ❌ | ✅ | `https://api.openai.com/v1/audio/speech` | `gpt-4o-mini-tts` / `alloy` |
| `deepgram` | Deepgram | mp3 | ❌ | ✅ | `https://api.deepgram.com` | `Flux TTS` / `flux-wenjing-zh` |
| `system` | 系统 TTS | wav | ❌ | ❌ | 本机引擎 | `系统引擎` / 引擎默认音色 |

协议要点（加供应商前先读）：

- **MiMo**：`api-key` 头；SSE 流式返回 24kHz / 单声道 / 16-bit LE PCM，无 WAV 头，需本地拼；输入与音频共用 8192 token，块上限压到 600 字。
- **MiniMax**：`data.audio` 是 **hex**；HTTP 200 也可能是失败，必须查 `base_resp.status_code`；语速由服务端处理，播放端不再叠加变速。
- **OpenAI 兼容**：响应按 `Content-Type` 决定扩展名；401/403→Auth，429→RateLimited，400+超长→TooLong，5xx→Server。
- **Deepgram**：`Authorization: Token <KEY>`；音色即 model，`flux-*` 走 `/v2/speak`、`aura-*` 走 `/v1/speak`；402 余额不足必须停整本；中文 Flux 属 Early Access，数字/日期需规则包兜底。
- **系统 TTS**：`synthesizeToFile` 虽已废弃但仍是唯一文件合成入口；引擎差异大；用独立 `synthMutex`，不与云端共用；切换引擎后 `cacheKeyId` 变化会让旧缓存自然失效。

## 9. 已知取舍与坑

- 配置列表**不设启用开关**：早期有，后来统一到阅读页音色面板，避免「列表以为启用、实际播放另一条」的错位。
- Key 不加密（设备锁屏兜底），但 `allowBackup=false` + 不进日志/备份/诊断导出，这是开源红线。
- 「目录只增不减」是刻意的：在线目录经常缺项，删用户的库会让人以为配置丢了。
- Deepgram 不做流式：流式要走 WebSocket，本项目没有该依赖，整块 + 预取已够用。
- 旧配置迁移只做一次（`providers` → `configs`）；迁移后旧的 `providers` 字段不再写回。

# 0002 应用身份与数据兼容

> 状态：已采纳；安装身份一项由 [ADR 0006](0006-install-identity.md) 修订，其余仍适用

## 背景

桌面名称、安装身份、私有文件名和备份标识的寿命不同。改包名会产生独立安装，改存储名会让原有数据看似消失。

## 决定

- 中英文统一显示 **PageLilt**。名称来自 `@string/app_name`，Kotlin 通过 `AppInfo.name` 读取。导出建议文件名可随品牌变更。
- 保留 `io.github.mungbean2435.bookvoice`、签名配置、`bookvoice.db`、`bookvoice_*` 偏好文件、媒体会话和缓存寻址。保留内部主题、设计令牌、工程名与仓库地址。改名本身不升版本。
- `BackupManager` 继续写入 `app=bookvoice`，接受 `bookvoice` 与 `tingshu`。由内容识别格式。旧应用 `io.github.mungbean2435.tingshu` 仍需手动迁移。

2026-12-24 修订：用户明确授权后，`applicationId`、`namespace` 与 Kotlin 包路径已迁至 `io.github.muzimi2.pagelilt`，见 [ADR 0006](0006-install-identity.md)。签名、`bookvoice.db`、`bookvoice_*` 偏好、媒体会话、缓存寻址、`app=bookvoice` 备份标识与内部 `BookVoice*` 符号继续保留。
- 数据库就地增量升级，新增设置和备份字段允许缺省。备份按本地已有书合并，保留设备上的 Key。配置解析失败时保留原串。

## 代价

搜索代码仍会看到旧名称。批量替换会破坏升级或互操作。修改安装身份、签名、版本、已有列或备份字段语义、删除表之前须先获确认。迁移步骤见 [data](../../.agents/skills/data/SKILL.md)，安装检查见 [BUILD](../dev/BUILD.md)。

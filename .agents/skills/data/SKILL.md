---
name: data
description: 在 PageLilt 中维护书库导入、SQLite 迁移、设置、启动引导、备份和本地数据兼容。
---

先查 [架构](../../../docs/dev/ARCHITECTURE.md) 对应数据流和 [ADR 0002](../../../docs/adr/0002-compatibility.md)。从调用方追到读写两端，网络、解析、文件、数据库走 `Dispatchers.IO`。UI 经 `Library` 访问书库。

- 导入改动分别用 TXT 与 EPUB 样例覆盖编码、分卷、空章及插图。失败可见且可重试，保留已有书和进度。
- 改库同步 `Models`、`Db.onCreate`、`DB_VERSION` 与逐级 `if (oldVersion < N)`。只做幂等增量迁移，核对新建和旧库升级结果。删表或改列语义须先确认。
- 加设置同步 `TtsSettings` 默认值、`Settings.read/update/commit` 与备份取舍。行组件用 `SettingsComponents`，关键词放对应的 `SettingsRowSpec`，用 `SettingsSearchTest` 验证。引导必须等 `saveStep` 写盘成功再前进，失败留在原步提示重试。
- 备份仅保存进度、书签、规则与允许的设置和外观。排除书文件、Key、缓存和日志。旧字段缺失回落，合并只更新本机已有书，保留本机密钥。改备份字段含义先确认。
- 验收覆盖同签名升级、旧 JSON 和损坏配置、旧备份合并与重复导入。对比升级前后的书数、进度、书签和选中项，避免输出私人内容。

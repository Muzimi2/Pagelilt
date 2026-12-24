# 0006 安装身份迁到 io.github.muzimi2.pagelilt

> 状态：已采纳 · 2026-12-24 · 修订 [0002](0002-compatibility.md) 的安装身份一项

## 背景

品牌已由「书声 / BookVoice」改为 PageLilt，原包名 `io.github.mungbean2435.bookvoice` 仍带旧品牌。用户明确要求把包名一起换掉，并选定 `io.github.muzimi2.pagelilt`。Android 的 `applicationId` 是安装身份：改了就会被系统当成另一个 App。

## 决定

- `applicationId`、`namespace` 与 Kotlin 源码根包统一为 `io.github.muzimi2.pagelilt`；通知动作常量随之改到新包名前缀。
- 只改安装身份与源码包路径：签名配置、`versionName` / `versionCode`、`bookvoice.db`、`bookvoice_*` SharedPreferences、MediaSession id、缓存寻址、`app=bookvoice` 备份标识与内部 `BookVoice*` 设计符号保持不变。
- 新包与「书声 / BookVoice」（`io.github.mungbean2435.bookvoice`）及「听书」（`io.github.mungbean2435.tingshu`）是三个可并存的独立 App。跨包迁移仍走「备份导出 → 备份导入」，书文件需要重新导入。
- 包名变更不升版本（仍 3.4.0 / 75），随下一次发版生效。

## 代价

- 已安装旧版的用户无法覆盖升级到新包名，必须按备份流程迁移；旧版留在设备上的数据不会自动消失。
- 不保留旧包名的兼容入口或跨包共享私有数据：不同 `applicationId` 无法继承应用私有目录。
- 以后若再改 `applicationId`，同样需要用户明确授权。

## 相关

- [ADR 0002](0002-compatibility.md)：数据兼容与持久化名称
- [data 技能](../../.agents/skills/data/SKILL.md)、[verify 技能](../../.agents/skills/verify/SKILL.md)
- `app/build.gradle.kts`、`app/src/main/AndroidManifest.xml`

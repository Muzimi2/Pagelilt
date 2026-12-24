---
name: verify
description: 在 PageLilt 中验证 Android 改动、构建 APK、检查发版条件，或维护项目文档与 ADR。
---

- 行为分支优先抽纯函数并加 JVM JUnit，不在单测依赖 Android 框架。查 [BUILD](../../../docs/dev/BUILD.md)，用 JDK 17 和 SDK 35，先运行 `./gradlew testDebugUnitTest`，通过后运行 `./gradlew assembleDebug`。Windows 用 `.\gradlew.bat`。按受影响模块的验收清单补设备验证，列明失败和未测路径。
- 发布前核对签名与覆盖安装。版本、包名、applicationId、签名配置以及新增依赖或更换技术栈，均须已有明确授权。无正式签名的 release 会回退 debug。不得用卸载清数据掩盖升级失败。
- 遵守 [仓库入口](../../../AGENTS.md) 的 GitHub 限制。开发、测试、构建、本地提交均不授权访问远端。先检查可能联系 GitHub 的脚本、钩子和下载步骤，优先用本地缓存。授权只覆盖用户指定的范围，读取不含写入，推送不含发布。遇限流、风控或账号限制，停止并告知用户，不重试、不换账号或通道绕过。
- 行为变化同步对应 `docs/dev/` 和 [CHANGELOG](../../../docs/CHANGELOG.md)，核对提交标记使用真实基线，尚未提交的改动注明工作区。规划只进 [路线图](../../../docs/ROADMAP.md)。归档只读，未验证的能力不得写成已支持。
- 交付前由 agent 判断是否产生长期技术取舍。符合条件时按 [ADR 索引](../../../docs/adr/README.md) 主动写入并更新索引，交付时附链接。沿用已有决策、普通功能、修复或文案调整无需逐项建档。
- 只有可复用的操作步骤、约束或验收方式发生变化时，才由 agent 同步更新对应技能。现有主题无法覆盖且流程会反复使用时再新增技能并更新入口。一次性实现细节留在模块文档。
- 纯文档改动检查相对链接、过期章节引用和 `git diff --check`。改技能时核对目录名、frontmatter 和触发范围。

# PageLilt

默认只用本地 Git，未经用户明确授权具体仓库和操作，禁止访问 GitHub（含只读查询、网页、CLI、API、脚本及远程 Git），遇到限流或账号限制立即停止相关操作。
书库与 Key 留在本机，升级保留旧数据，只向选定的 TTS 发送待朗读片段。
界面复用 `BookVoiceDesign`，延续纸感与单主色，玻璃仅用于底部浮动胶囊；界面任务先读 [DESIGN.md](DESIGN.md)（试验接入），行为约束以 [UI](docs/dev/UI.md) 和 ui 技能为准。
按任务读 `.agents/skills/<主题>/SKILL.md`（ui、reader、playback、tts、data），改兼容性、依赖、签名或版本先确认，交付按 [verify](.agents/skills/verify/SKILL.md) 验证并主动记录 [ADR](docs/adr/README.md)。

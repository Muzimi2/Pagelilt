@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package io.github.muzimi2.pagelilt.ui.settings

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.TopAppBarState
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.muzimi2.pagelilt.data.settings.AppInfo
import io.github.muzimi2.pagelilt.data.settings.AppLanguage
import io.github.muzimi2.pagelilt.data.settings.Settings
import io.github.muzimi2.pagelilt.data.settings.ThemeMode
import io.github.muzimi2.pagelilt.playback.AudioCache
import io.github.muzimi2.pagelilt.tts.ProviderRegistry
import io.github.muzimi2.pagelilt.tts.system.SystemTtsSettings
import io.github.muzimi2.pagelilt.ui.components.LocalFloatingChromeReserve
import io.github.muzimi2.pagelilt.ui.components.BookVoicePageScaffold
import io.github.muzimi2.pagelilt.ui.nav.PageChromeState
import io.github.muzimi2.pagelilt.ui.nav.rememberPageChromeState
import io.github.muzimi2.pagelilt.ui.onboarding.LocalAppLanguage
import io.github.muzimi2.pagelilt.ui.theme.AppearanceSettings
import io.github.muzimi2.pagelilt.ui.theme.SettingsTone
import io.github.muzimi2.pagelilt.ui.theme.BookVoiceDesign
import io.github.muzimi2.pagelilt.ui.theme.BookVoiceStyle
import io.github.muzimi2.pagelilt.ui.theme.BookVoiceTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.Locale

private data class SettingsRowSpec(
    val title: String,
    val subtitle: String?,
    val glyph: SettingsGlyph,
    val tone: SettingsTone,
    val keywords: String,
    val onClick: () -> Unit
)

@Composable
fun SettingsScreen(
    onBack: () -> Unit,
    state: PageChromeState,
    onOpenRules: () -> Unit,
    onOpenTtsConfig: () -> Unit,
    onOpenPlayback: () -> Unit,
    onOpenStorage: () -> Unit,
    onOpenDiagnostics: () -> Unit,
    onOpenAppearance: () -> Unit = {},
    onOpenBackup: () -> Unit = {}
) {
    val context = LocalContext.current
    val current by Settings.state.collectAsStateWithLifecycle()
    val appearance by AppearanceSettings.state.collectAsStateWithLifecycle()
    var query by rememberSaveable { mutableStateOf("") }
    var showAbout by remember { mutableStateOf(false) }

    var cacheMb by remember { mutableLongStateOf(0L) }
    var cacheFiles by remember { mutableIntStateOf(0) }

    suspend fun refreshCache() {
        val cache = AudioCache(context)
        cacheMb = withContext(Dispatchers.IO) { cache.totalBytes() } / (1024 * 1024)
        cacheFiles = withContext(Dispatchers.IO) { cache.fileCount() }
    }

    LaunchedEffect(Unit) { refreshCache() }

    val active = current.activeConfigOrNull()
    val activeSummary = if (active == null) {
        "还没有配置，点这里添加"
    } else {
        val provider = ProviderRegistry.get(active.providerId)
        val providerName = provider?.displayName ?: active.providerId
        // 系统 TTS 本来就不需要 Key，别把「未填 Key」当成异常提示。
        val keyHint = if (provider?.requiresApiKey == true && active.apiKey.isBlank()) {
            " · 未填 Key"
        } else {
            ""
        }
        "${active.name} · $providerName$keyHint"
    }
    val english = LocalAppLanguage.current == AppLanguage.En
    val appName = AppInfo.name(context)
    val aboutTitle = if (english) "About $appName" else "关于 $appName"
    val versionName = remember(context) { AppInfo.versionName(context) }

    val versionLabel = if (english) "Version $versionName" else "版本 $versionName"
    val groups = listOf(
        listOf(
            SettingsRowSpec(
                title = "界面风格",
                subtitle = buildString {
                    append(if (appearance.style == BookVoiceStyle.Clean) "Clean" else "Material")
                    append(" · ")
                    append(if (appearance.dynamicColor) "动态取色" else appearance.palette.label)
                },
                glyph = SettingsGlyph.Sun,
                tone = SettingsTone.Blue,
                keywords = "界面 风格 主题 颜色 深浅 取色 动态 外观 液态 玻璃 模糊 折射 毛玻璃",
                onClick = onOpenAppearance
            )
        ),
        listOf(
            SettingsRowSpec(
                title = "TTS 配置",
                subtitle = activeSummary,
                glyph = SettingsGlyph.Voice,
                tone = SettingsTone.Violet,
                keywords = "语音 音色 模型 供应商 TTS 云端 配置",
                onClick = onOpenTtsConfig
            ),
            SettingsRowSpec(
                title = "系统语音设置",
                subtitle = "打开手机的 TTS 引擎 / 离线语音包设置",
                glyph = SettingsGlyph.Voice,
                tone = SettingsTone.Violet,
                keywords = "系统 语音 TTS 引擎 离线 音色 语音包 朗读 无障碍",
                onClick = {
                    if (!SystemTtsSettings.open(context)) {
                        // 个别 ROM 把入口藏得很深：至少把用户带到应用详情页，而不是没反应。
                        val intent = Intent(
                            android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                            Uri.fromParts("package", context.packageName, null)
                        )
                        runCatching { context.startActivity(intent) }
                    }
                }
            ),
            SettingsRowSpec(
                title = "播放设置",
                subtitle = "语速 ${String.format(Locale.US, "%.2f×", current.speed)} · " +
                    "段落间停顿 ${current.gapParagraphMs} ms",
                glyph = SettingsGlyph.Playback,
                tone = SettingsTone.Blue,
                keywords = "语速 停顿 播放 朗读 速度 声音",
                onClick = onOpenPlayback
            ),
            SettingsRowSpec(
                title = "朗读规则",
                subtitle = "省略号、破折号、百分号与自定义 JSON 规则包",
                glyph = SettingsGlyph.Rules,
                tone = SettingsTone.Teal,
                keywords = "规则 标点 省略号 破折号 百分号 JSON 规则包",
                onClick = onOpenRules
            )
        ),
        listOf(
            SettingsRowSpec(
                title = "存储与缓存",
                subtitle = "已用 $cacheMb MB · $cacheFiles 个文件 · 上限 ${current.cacheLimitMb} MB",
                glyph = SettingsGlyph.Storage,
                tone = SettingsTone.Amber,
                keywords = "缓存 存储 空间 清理 上限 用量 文件",
                onClick = onOpenStorage
            ),
            SettingsRowSpec(
                title = "备份与恢复",
                subtitle = "本地 JSON；历史、GitHub、WebDAV、消息通道未接入",
                glyph = SettingsGlyph.BackupOut,
                tone = SettingsTone.Rose,
                keywords = "备份 导出 导入 恢复 数据 JSON 加密 WebDAV GitHub 消息",
                onClick = onOpenBackup
            )
        ),
        listOf(
            SettingsRowSpec(
                title = "诊断信息",
                subtitle = "导入耗时、首声与缓存命中",
                glyph = SettingsGlyph.Diagnostics,
                tone = SettingsTone.Violet,
                keywords = "诊断 首声 导入耗时 缓存命中 性能",
                onClick = onOpenDiagnostics
            ),
            SettingsRowSpec(
                title = "后台保活",
                subtitle = "锁屏被清理？去系统设置允许后台运行 / 自启动",
                glyph = SettingsGlyph.KeepAlive,
                tone = SettingsTone.Amber,
                keywords = "后台 保活 自启动 电池 通知 锁屏",
                onClick = {
                    val intent = Intent(
                        android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                        Uri.fromParts("package", context.packageName, null)
                    )
                    runCatching { context.startActivity(intent) }
                }
            ),
            SettingsRowSpec(
                title = aboutTitle,
                subtitle = if (english) "$versionLabel · Local-first · MIT" else "$versionLabel · 本地优先 · MIT",
                glyph = SettingsGlyph.About,
                tone = SettingsTone.Teal,
                keywords = "关于 版本 许可 MIT 隐私 About Version License Privacy",
                onClick = { showAbout = true }
            )
        )
    )

    val visibleGroups = groups
        .map { group ->
            group.filter {
                matchesSettingsQuery(query, it.title, it.subtitle, it.keywords)
            }
        }
        .filter { it.isNotEmpty() }

    SettingsContent(
        themeMode = current.themeMode,
        query = query,
        onQueryChange = { query = it },
        groups = visibleGroups,
        onBack = onBack,
        listState = state.list,
        topBarState = state.topBar,
        onThemeModeChange = { mode ->
            Settings.update { it.copy(themeMode = mode) }
        }
    )

    if (showAbout) {
        AlertDialog(
            onDismissRequest = { showAbout = false },
            title = { Text(aboutTitle) },
            text = {
                Column {
                    Text(versionLabel)
                    Spacer(Modifier.height(8.dp))
                    Text(
                        if (english) {
                            "Books, progress and settings stay on this device. Cloud narration sends text passages to the provider you choose."
                        } else {
                            "书籍、进度和设置保存在本机。使用云端朗读时，待朗读的文字片段会发给你选择的服务商。"
                        },
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        "MIT License",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = { showAbout = false }) { Text(if (english) "Close" else "关闭") }
            }
        )
    }
}

@Composable
private fun SettingsContent(
    themeMode: ThemeMode,
    query: String,
    onQueryChange: (String) -> Unit,
    groups: List<List<SettingsRowSpec>>,
    onBack: () -> Unit,
    listState: LazyListState,
    topBarState: TopAppBarState,
    onThemeModeChange: (ThemeMode) -> Unit
) {
    val tokens = BookVoiceDesign.tokens
    val chromeReserve = LocalFloatingChromeReserve.current
    val language = LocalAppLanguage.current

    BookVoicePageScaffold(
        title = if (language == AppLanguage.En) "Settings" else "设置",
        state = topBarState,
        onBack = onBack,
        actions = { ThemeModeButton(themeMode, onThemeModeChange) }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .imePadding(),
            state = listState,
            contentPadding = PaddingValues(
                start = tokens.pageHorizontalPadding,
                end = tokens.pageHorizontalPadding,
                top = 8.dp,
                bottom = 32.dp + chromeReserve
            )
        ) {
            item {
                SettingsSearchBar(
                    query = query,
                    onQueryChange = onQueryChange
                )
            }

            if (query.isNotBlank() && groups.isEmpty()) {
                item { SettingsEmptySearch() }
            }

            groups.forEach { rows ->
                item { Spacer(Modifier.height(tokens.sectionSpacing)) }
                item {
                    SettingsCard {
                        rows.forEachIndexed { index, row ->
                            SettingsRow(
                                title = row.title,
                                subtitle = row.subtitle,
                                glyph = row.glyph,
                                tone = row.tone,
                                onClick = row.onClick
                            )
                            if (index != rows.lastIndex) {
                                SettingsDivider()
                            }
                        }
                    }
                }
            }

            item { Spacer(Modifier.height(32.dp)) }
        }
    }
}


@Preview(showBackground = true, widthDp = 390, heightDp = 844, name = "设置 · Clean")
@Composable
private fun SettingsScreenPreview() {
    BookVoiceTheme(darkTheme = false, dynamicColor = false) {
        SettingsContent(
            themeMode = ThemeMode.FollowSystem,
            query = "",
            onQueryChange = {},
            groups = previewSettingsGroups(AppInfo.name(LocalContext.current)),
            onBack = {},
            listState = rememberLazyListState(),
            topBarState = rememberPageChromeState().topBar,
            onThemeModeChange = {}
        )
    }
}

private fun previewSettingsGroups(appName: String) = listOf(
    listOf(
        SettingsRowSpec(
            title = "界面风格",
            subtitle = "Clean · 动态取色",
            glyph = SettingsGlyph.Sun,
            tone = SettingsTone.Blue,
            keywords = "",
            onClick = {}
        )
    ),
    listOf(
        SettingsRowSpec(
            title = "TTS 配置",
            subtitle = "MiMo · 未填 Key",
            glyph = SettingsGlyph.Voice,
            tone = SettingsTone.Violet,
            keywords = "",
            onClick = {}
        ),
        SettingsRowSpec(
            title = "播放设置",
            subtitle = "语速 1.00× · 段落间停顿 300 ms",
            glyph = SettingsGlyph.Playback,
            tone = SettingsTone.Blue,
            keywords = "",
            onClick = {}
        ),
        SettingsRowSpec(
            title = "朗读规则",
            subtitle = "省略号、破折号与自定义 JSON 规则包",
            glyph = SettingsGlyph.Rules,
            tone = SettingsTone.Teal,
            keywords = "",
            onClick = {}
        )
    ),
    listOf(
        SettingsRowSpec(
            title = "存储与缓存",
            subtitle = "已用 128 MB · 42 个文件 · 上限 512 MB",
            glyph = SettingsGlyph.Storage,
            tone = SettingsTone.Amber,
            keywords = "",
            onClick = {}
        ),
        SettingsRowSpec(
            title = "备份与恢复",
            subtitle = "本地 JSON；历史、GitHub、WebDAV、消息通道未接入",
            glyph = SettingsGlyph.BackupOut,
            tone = SettingsTone.Rose,
            keywords = "",
            onClick = {}
        )
    ),
    listOf(
        SettingsRowSpec(
            title = "诊断信息",
            subtitle = "导入耗时、首声与缓存命中",
            glyph = SettingsGlyph.Diagnostics,
            tone = SettingsTone.Violet,
            keywords = "",
            onClick = {}
        ),
        SettingsRowSpec(
            title = "关于 $appName",
            subtitle = "版本 2.5.0 · 本地优先 · MIT",
            glyph = SettingsGlyph.About,
            tone = SettingsTone.Teal,
            keywords = "",
            onClick = {}
        )
    )
)

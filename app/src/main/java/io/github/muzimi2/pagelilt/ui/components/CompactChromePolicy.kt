package io.github.muzimi2.pagelilt.ui.components

import io.github.muzimi2.pagelilt.data.settings.AppLanguage

/**
 * 底部迷你胶囊的字体适配阈值：两行小字在 64dp 胶囊内到 1.3 倍开始挤压，
 * 此时只保留主行，把空间让给标题，避免第二行被裁掉半行。
 */
internal const val COMPACT_CHROME_SECONDARY_MIN_FONT_SCALE = 1.3f

internal fun compactChromeShowsSecondary(fontScale: Float): Boolean {
    val scale = if (fontScale.isFinite() && fontScale > 0f) fontScale else 1f
    return scale < COMPACT_CHROME_SECONDARY_MIN_FONT_SCALE
}

/**
 * 带字操作栏至少需要约 344dp；字体达到 1.3× 或屏幕更窄时改为等宽图标键，
 * 避免 7 个带字按钮把末尾的收起键挤出屏幕。
 */
internal const val COMPACT_CHROME_TEXT_ACTION_MIN_WIDTH_DP = 344f

internal fun compactChromeUsesIconActions(
    fontScale: Float,
    availableWidthDp: Float = Float.MAX_VALUE
): Boolean {
    if (!compactChromeShowsSecondary(fontScale)) return true
    val width = if (availableWidthDp.isFinite() && availableWidthDp >= 0f) {
        availableWidthDp
    } else {
        0f
    }
    return width < COMPACT_CHROME_TEXT_ACTION_MIN_WIDTH_DP
}

/** 大字体模式 7 枚 48dp 操作键所需的最小可用宽度。 */
internal const val COMPACT_CHROME_ACTION_WIDTH_DP = 48f * 7f

/** 可用宽度不足时省略独立的「收起」键，保留 6 个核心操作，仍可上下滑或点空白收起。 */
internal fun compactChromeShowsCloseAction(availableWidthDp: Float): Boolean {
    val width = if (availableWidthDp.isFinite() && availableWidthDp >= 0f) {
        availableWidthDp
    } else {
        0f
    }
    return width >= COMPACT_CHROME_ACTION_WIDTH_DP
}

/**
 * 封面格式块只是 40dp 图标式徽标，不跟随系统字号无限放大；
 * 返回相对当前 sp 的反向比例，让视觉字号在上述情况下封顶在 1 倍。
 */
internal fun compactChromeBadgeScale(fontScale: Float): Float {
    val scale = if (fontScale.isFinite() && fontScale > 0f) fontScale else 1f
    return 1f / scale.coerceAtLeast(1f)
}

internal fun miniPlayerToggleLabel(isPlaying: Boolean, language: AppLanguage): String =
    if (language == AppLanguage.En) {
        if (isPlaying) "Pause" else "Play"
    } else {
        if (isPlaying) "暂停" else "播放"
    }

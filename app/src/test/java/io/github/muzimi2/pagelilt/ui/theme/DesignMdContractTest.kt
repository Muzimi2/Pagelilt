package io.github.muzimi2.pagelilt.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.Paths

/**
 * DESIGN.md 试验接入的漂移检查。
 *
 * 只验证文档 frontmatter 与现有主题 token 的同步，不依赖 Android 框架或第三方 YAML 解析器。
 * 这不是上游 design.md 官方校验器；正式采用前仍需按上游 schema 复核。
 */
class DesignMdContractTest {

    @Test
    fun frontmatterIsParseableAndIdentifiesPageLilt() {
        val doc = parseFrontmatter()
        assertEquals("alpha", doc["version"])
        assertEquals("PageLilt", doc["name"])
        assertTrue(doc["description"].orEmpty().isNotBlank())
    }

    @Test
    fun fallbackPaletteMatchesBrandColors() {
        val doc = parseFrontmatter()

        assertColor(doc, "colors.primary", BrandLightColors.primary)
        assertColor(doc, "colors.on-primary", BrandLightColors.onPrimary)
        assertColor(doc, "colors.background", BrandLightColors.background)
        assertColor(doc, "colors.surface", BrandLightColors.surface)
        assertColor(doc, "colors.surface-card", BrandLightColors.surfaceContainerLowest)
        assertColor(doc, "colors.on-surface", BrandLightColors.onSurface)
        assertColor(doc, "colors.on-surface-variant", BrandLightColors.onSurfaceVariant)
        assertColor(doc, "colors.outline-variant", BrandLightColors.outlineVariant)
        assertColor(doc, "colors.error", BrandLightColors.error)

        assertColor(doc, "colors.primary-dark", BrandDarkColors.primary)
        assertColor(doc, "colors.on-primary-dark", BrandDarkColors.onPrimary)
        assertColor(doc, "colors.background-dark", BrandDarkColors.background)
        assertColor(doc, "colors.surface-dark", BrandDarkColors.surface)
        assertColor(doc, "colors.surface-card-dark", BrandDarkColors.surfaceContainerLow)
        assertColor(doc, "colors.on-surface-dark", BrandDarkColors.onSurface)
        assertColor(doc, "colors.on-surface-variant-dark", BrandDarkColors.onSurfaceVariant)
        assertColor(doc, "colors.outline-variant-dark", BrandDarkColors.outlineVariant)
        assertColor(doc, "colors.error-dark", BrandDarkColors.error)
    }

    @Test
    fun materialTypographyMatchesCode() {
        val doc = parseFrontmatter()

        assertTextStyle(doc, "headline-medium", BookVoiceTypography.headlineMedium)
        assertTextStyle(doc, "headline-small", BookVoiceTypography.headlineSmall)
        assertTextStyle(doc, "title-large", BookVoiceTypography.titleLarge)
        assertTextStyle(doc, "title-medium", BookVoiceTypography.titleMedium)
        assertTextStyle(doc, "title-small", BookVoiceTypography.titleSmall)
        assertTextStyle(doc, "body-large", BookVoiceTypography.bodyLarge)
        assertTextStyle(doc, "body-medium", BookVoiceTypography.bodyMedium)
        assertTextStyle(doc, "body-small", BookVoiceTypography.bodySmall)
        assertTextStyle(doc, "label-large", BookVoiceTypography.labelLarge)
        assertTextStyle(doc, "label-medium", BookVoiceTypography.labelMedium)
        assertTextStyle(doc, "label-small", BookVoiceTypography.labelSmall)
    }

    @Test
    fun spacingAndPrimaryActionMatchTokens() {
        val doc = parseFrontmatter()

        assertEquals("${Spacing.xs.value.toInt()}px", doc["spacing.xs"])
        assertEquals("${Spacing.sm.value.toInt()}px", doc["spacing.sm"])
        assertEquals("${Spacing.md.value.toInt()}px", doc["spacing.md"])
        assertEquals("${Spacing.lg.value.toInt()}px", doc["spacing.lg"])
        assertEquals("${MaterialDesignTokens.touchTargetMin.value.toInt()}px", doc["spacing.touch-min"])
        assertEquals("${MaterialDesignTokens.touchTargetMin.value.toInt()}px", doc["components.shelf-import.height"])
    }

    @Test
    fun agentEntryPointsPointToDesignDoc() {
        val agents = readRepoFile("AGENTS.md")
        val uiSkill = readRepoFile(".agents/skills/ui/SKILL.md")
        assertTrue("AGENTS.md 应引导代理阅读 DESIGN.md", agents.contains("[DESIGN.md](DESIGN.md)"))
        assertTrue("ui 技能应引导代理阅读 DESIGN.md", uiSkill.contains("[DESIGN.md](../../../DESIGN.md)"))
    }

    private fun assertColor(doc: Map<String, String>, path: String, expected: Color) {
        val actual = doc[path] ?: error("DESIGN.md 缺少 $path")
        assertEquals(path, expected, parseHexColor(actual))
    }

    private fun assertTextStyle(doc: Map<String, String>, role: String, style: TextStyle) {
        val prefix = "typography.$role"
        val size = style.fontSize.value.toInt()
        val lineHeight = style.lineHeight.value.toInt()
        val weight = style.fontWeight?.weight ?: 400
        assertEquals("$prefix.fontSize", "${size}px", doc["$prefix.fontSize"])
        assertEquals("$prefix.lineHeight", "${lineHeight}px", doc["$prefix.lineHeight"])
        assertEquals("$prefix.fontWeight", weight.toString(), doc["$prefix.fontWeight"])
    }

    private fun parseHexColor(text: String): Color {
        assertTrue("非法颜色值：$text", Regex("^#[0-9A-Fa-f]{6}$").matches(text))
        return Color(0xFF000000L or text.removePrefix("#").toLong(16))
    }

    private fun readRepoFile(name: String): String =
        String(Files.readAllBytes(repoFile(name)), Charsets.UTF_8)

    private fun parseFrontmatter(): Map<String, String> {
        val lines = readRepoFile("DESIGN.md").lines()
        assertEquals("DESIGN.md 必须从 YAML frontmatter 开始", "---", lines.first().trim())
        val end = lines.drop(1).indexOfFirst { it.trim() == "---" }
        assertTrue("DESIGN.md frontmatter 未闭合", end >= 0)

        val values = mutableMapOf<String, String>()
        val parents = ArrayDeque<Pair<Int, String>>()
        for (raw in lines.subList(1, end + 1)) {
            if (raw.isBlank() || raw.trimStart().startsWith("#")) continue
            val indent = raw.indexOfFirst { !it.isWhitespace() }
            val line = raw.trim()
            val key = line.substringBefore(":").trim()
            val rest = line.substringAfter(":", "").trim()
            assertTrue("DESIGN.md frontmatter 键为空：$raw", key.isNotEmpty())
            while (parents.isNotEmpty() && parents.last().first >= indent) {
                parents.removeLast()
            }
            if (rest.isEmpty()) {
                parents.addLast(indent to key)
            } else {
                val path = (parents.map { it.second } + key).joinToString(".")
                values[path] = unquote(rest)
            }
        }
        return values
    }

    private fun unquote(value: String): String {
        if (value.length >= 2) {
            val first = value.first()
            val last = value.last()
            if ((first == '"' && last == '"') || (first == '\'' && last == '\'')) {
                return value.substring(1, value.length - 1)
            }
        }
        return value
    }

    private fun repoFile(name: String): Path {
        val cwd = Paths.get("").toAbsolutePath().normalize()
        val candidates = listOf(
            cwd.resolve(name),
            cwd.resolve("..").resolve(name).normalize()
        )
        return candidates.firstOrNull { Files.exists(it) }
            ?: error("找不到仓库文件 $name；已检查：$candidates")
    }
}

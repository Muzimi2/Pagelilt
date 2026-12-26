package io.github.muzimi2.pagelilt.ui.components

import io.github.muzimi2.pagelilt.data.settings.AppLanguage
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CompactChromePolicyTest {

    @Test
    fun showsSecondaryLineBelowLargeFontThreshold() {
        assertTrue(compactChromeShowsSecondary(1f))
        assertTrue(compactChromeShowsSecondary(1.29f))
        assertFalse(compactChromeShowsSecondary(1.3f))
        assertFalse(compactChromeShowsSecondary(2f))
    }

    @Test
    fun invalidFontScaleFallsBackToDefaultLayout() {
        assertTrue(compactChromeShowsSecondary(Float.NaN))
        assertTrue(compactChromeShowsSecondary(-1f))
        assertEquals(1f, compactChromeBadgeScale(Float.POSITIVE_INFINITY), 0f)
    }

    @Test
    fun largeFontOrNarrowWidthUsesIconActionsAndDropsCloseOnlyWhenTooNarrow() {
        assertFalse(compactChromeUsesIconActions(1f))
        assertTrue(compactChromeUsesIconActions(1f, 320f))
        assertTrue(compactChromeUsesIconActions(1f, 343f))
        assertFalse(compactChromeUsesIconActions(1f, 344f))
        assertFalse(compactChromeUsesIconActions(1f, 360f))
        assertTrue(compactChromeUsesIconActions(1.3f))
        assertTrue(compactChromeUsesIconActions(2f))
        assertTrue(compactChromeShowsCloseAction(COMPACT_CHROME_ACTION_WIDTH_DP))
        assertTrue(compactChromeShowsCloseAction(360f))
        assertFalse(compactChromeShowsCloseAction(320f))
        assertFalse(compactChromeShowsCloseAction(Float.NaN))
    }

    @Test
    fun badgeScaleCapsVisualSizeOnlyWhenFontIsLarger() {
        assertEquals(1f, compactChromeBadgeScale(0.85f), 0f)
        assertEquals(1f, compactChromeBadgeScale(1f), 0f)
        assertEquals(0.5f, compactChromeBadgeScale(2f), 0f)
    }

    @Test
    fun toggleLabelFollowsPlaybackStateAndLanguage() {
        assertEquals("暂停", miniPlayerToggleLabel(isPlaying = true, AppLanguage.Zh))
        assertEquals("播放", miniPlayerToggleLabel(isPlaying = false, AppLanguage.Zh))
        assertEquals("Pause", miniPlayerToggleLabel(isPlaying = true, AppLanguage.En))
        assertEquals("Play", miniPlayerToggleLabel(isPlaying = false, AppLanguage.En))
    }
}

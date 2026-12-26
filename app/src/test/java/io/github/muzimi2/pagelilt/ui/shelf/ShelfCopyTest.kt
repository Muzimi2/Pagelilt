package io.github.muzimi2.pagelilt.ui.shelf

import io.github.muzimi2.pagelilt.data.settings.AppLanguage
import org.junit.Assert.assertEquals
import org.junit.Test

class ShelfCopyTest {

    @Test
    fun sectionTitleFollowsLanguage() {
        assertEquals("全部书籍", shelfSectionTitle(AppLanguage.Zh))
        assertEquals("All books", shelfSectionTitle(AppLanguage.En))
    }

    @Test
    fun importActionFollowsLanguage() {
        assertEquals("导入", shelfImportActionLabel(AppLanguage.Zh))
        assertEquals("Import", shelfImportActionLabel(AppLanguage.En))
    }

    @Test
    fun englishBookCountUsesSingularAndPlural() {
        assertEquals("0 books", shelfBookCountLabel(0, AppLanguage.En))
        assertEquals("1 book", shelfBookCountLabel(1, AppLanguage.En))
        assertEquals("2 books", shelfBookCountLabel(2, AppLanguage.En))
    }

    @Test
    fun chineseCountKeepsCounterAndClampsNegativeInput() {
        assertEquals("0 本", shelfBookCountLabel(-3, AppLanguage.Zh))
        assertEquals("1 本", shelfBookCountLabel(1, AppLanguage.Zh))
        assertEquals("12 本", shelfBookCountLabel(12, AppLanguage.Zh))
    }
}

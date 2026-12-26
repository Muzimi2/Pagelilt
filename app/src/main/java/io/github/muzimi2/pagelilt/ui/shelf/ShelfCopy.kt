package io.github.muzimi2.pagelilt.ui.shelf

import io.github.muzimi2.pagelilt.data.settings.AppLanguage

internal fun shelfSectionTitle(language: AppLanguage): String =
    if (language == AppLanguage.En) "All books" else "全部书籍"

internal fun shelfImportActionLabel(language: AppLanguage): String =
    if (language == AppLanguage.En) "Import" else "导入"

internal fun shelfBookCountLabel(count: Int, language: AppLanguage): String {
    val safeCount = count.coerceAtLeast(0)
    return if (language == AppLanguage.En) {
        "$safeCount ${if (safeCount == 1) "book" else "books"}"
    } else {
        "$safeCount 本"
    }
}

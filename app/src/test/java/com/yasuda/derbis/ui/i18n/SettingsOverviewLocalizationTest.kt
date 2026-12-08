package com.yasuda.derbis.ui.i18n

import com.yasuda.derbis.domain.DerbisLanguageCatalog
import com.yasuda.derbis.ui.settings.SettingsOverview
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SettingsOverviewLocalizationTest {
    @Test
    fun everyAppLanguageHasAllSixOverviewLabels() {
        assertEquals(DerbisLanguageCatalog.languages.map { it.code }.toSet(), settingsOverviewLocalizationCodes())
        assertTrue(settingsOverviewIncompleteLocalizationCodes().toString(), settingsOverviewIncompleteLocalizationCodes().isEmpty())
        DerbisStrings.all().forEach { strings ->
            val labels = SettingsOverview.entries.map { settingsOverviewTitle(it, strings.code) }
            assertTrue(strings.code, labels.all { it.isNotBlank() })
            assertEquals(strings.code, labels.size, labels.toSet().size)
        }
    }

    @Test
    fun unknownLanguageSafelyUsesEnglish() {
        SettingsOverview.entries.forEach {
            assertEquals(settingsOverviewTitle(it, "en"), settingsOverviewTitle(it, "unknown"))
        }
    }

    @Test
    fun traditionalChineseAndFilipinoKeepTheirOwnLabels() {
        assertEquals("下載與儲存", settingsOverviewTitle(SettingsOverview.Downloads, "zh-Hant"))
        assertEquals("Mga Koneksyon", settingsOverviewTitle(SettingsOverview.Connections, "fil"))
    }
}

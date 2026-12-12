package com.yasuda.derbis.ui.settings

import java.io.File
import org.junit.Assert.*
import org.junit.Test

class SettingsDetailTest {
    @Test fun normalSectionsStartCompactAndSearchInitiallyRevealsEverySubsection() {
        assertTrue(settingsInitiallyExpandedSections(false).isEmpty())
        assertEquals(SettingsDetailSectionKeys, settingsInitiallyExpandedSections(true))
        assertEquals(SettingsDetailSectionKeys.size, SettingsDetailSectionKeys.toSet().size)
    }
    @Test fun namedFoldsDoNotDeleteOrReplaceOriginalPreferenceCallbacks() {
        val app = read("ui/DerbisApp.kt")
        SettingsDetailSectionKeys.forEach { assertTrue(it, app.contains("section(\"$it\"")) }
        listOf("onInterfaceSettings(", "onDownloadSettings(", "onAutomationSettings(", "onBackupSettings(",
            "onLyricsProviderOrdering(", "onNetworkSettings", "onOpenAudioSettings()", "onOpenYoutubeMusic()",
            "onSaveSubsonic", "onClearLastFm", "onSaveListenBrainz", "onSaveAudD").forEach { assertTrue(it, app.contains(it)) }
        assertTrue(app.contains("if (expanded) content()"))
        assertFalse(app.contains("val expanded = revealAll ||")) // Search expansion remains user-collapsible.
    }
    @Test fun choicesDisplayOnlyCurrentValueButKeepAllOptionsAndCallback() {
        val app = read("ui/DerbisApp.kt")
        val row = app.substring(app.indexOf("private fun SettingsChoiceRow("), app.indexOf("private fun PlayerColorModeSetting("))
        assertTrue(row.contains("options.firstOrNull { it.first == selected }?.second ?: selected"))
        assertTrue(row.contains("SettingsChoiceDialog(title, subtitle, options, selected, onSelect"))
        assertFalse(row.contains("FlowRow("))
        val component = read("ui/settings/SettingsDisclosure.kt")
        assertTrue(component.contains("options.forEach"))
        assertTrue(component.contains("onSelect(value); onDismiss()"))
        assertTrue(component.contains("Role.RadioButton"))
        assertTrue(component.contains("selectableGroup()"))
    }
    @Test fun helpIsFullReadableOptionalTextWithAccessibleTargets() {
        val component = read("ui/settings/SettingsDisclosure.kt")
        assertTrue(component.contains("if (!subtitleAsHelp && subtitle.isNotBlank())"))
        assertTrue(component.contains("if (helpOpen) AlertDialog("))
        assertTrue(component.contains("Text(explanation, modifier"))
        assertTrue(component.contains("verticalScroll(rememberScrollState())"))
        assertTrue(component.contains("Modifier.size(48.dp)"))
        assertTrue(component.contains("stateDescription = if (expanded) strings.showLess else strings.showMore"))
        assertFalse(component.contains("TextOverflow.Ellipsis"))
    }
    @Test fun networkDraftsAndValidationAreNotHiddenOrResetByDisclosure() {
        val network = read("ui/settings/NetworkSettingsPanel.kt")
        assertTrue(network.indexOf("var proxyPassword by remember") < network.indexOf("SettingsDisclosure("))
        assertTrue(network.contains("ValidationErrorsCard(errors = errors, strings = strings)"))
        assertTrue(network.contains("testOutcome?.let"))
        assertTrue(network.contains("onApply(edited, passwordArgument)"))
        assertTrue(network.contains("proxyExpanded || errors.any"))
        assertTrue(network.contains("dnsExpanded || errors.any"))
    }
    @Test fun audioToolsStillExistBehindNamedSectionsAndUnavailableWarningsStayVisible() {
        val audio = read("ui/AudioSettingsPanel.kt")
        assertEquals(8, Regex("settingsDisclosure\\(").findAll(audio).count())
        listOf("EqualizerModeSelector(", "CrossfadeCurveLab(", "PlaybackBufferModeCard(",
            "onTempo(", "onPitch(", "onAaudioOutput", "onSelect = onSelect").forEach { assertTrue(it, audio.contains(it)) }
        assertTrue(audio.contains("subtitleAsHelp = enabled"))
    }
    @Test fun monochromeIsScopedToSettingsAndSeparateDialogWindows() {
        val style = read("ui/settings/SettingsMonochrome.kt")
        assertTrue(style.contains("drawWithCache"))
        assertTrue(style.contains("setToSaturation(0f)"))
        assertTrue(style.contains("canvas.saveLayer"))
        assertTrue(style.contains("finally {"))
        assertTrue(style.contains("canvas.restore()"))
        assertFalse(style.contains("DerbisThemeController"))
        val app = read("ui/DerbisApp.kt")
        val overlay = app.substring(app.indexOf("internal fun SettingsOverlay("), app.indexOf("private val LocalSettingsAccent"))
        assertTrue(overlay.contains(".settingsMonochrome()"))
        assertTrue(app.contains("Modifier.settingsMonochrome().derbisDialogChrome()"))
        assertEquals(3, Regex("\\.settingsMonochrome\\(\\)").findAll(read("ui/AudioSettingsPanel.kt")).count())
        assertEquals(2, Regex("Modifier\\.settingsMonochrome\\(\\)").findAll(read("ui/settings/SettingsDisclosure.kt")).count())
    }
    private fun read(path: String): String = generateSequence(File(System.getProperty("user.dir"))) { it.parentFile }
        .map { File(it, "app/src/main/java/com/yasuda/derbis/$path") }.first(File::isFile).readText()
}

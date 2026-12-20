package io.github.thepytales.llmhub.ui

import androidx.compose.ui.geometry.Size
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SkikoComposeUiTest
import androidx.compose.ui.test.isFocused
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.test.runSkikoComposeUiTest
import androidx.compose.ui.test.withKeyDown
import androidx.compose.ui.unit.Density
import io.github.thepytales.llmhub.AppContainer
import io.github.thepytales.llmhub.data.AppSettings
import java.io.File
import java.nio.file.Files
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertTrue

/**
 * APD-18: the document editor with the keyboard alone. Tab walks the header (title, menus), the Formatleiste and then
 * the text, in the order they stand on the screen; in the text Tab indents (like Word), so F6 or Alt+F10 leaves it for
 * the Formatleiste and Esc there goes back to the cursor – the text is no keyboard trap (WCAG 2.1.2).
 */
@OptIn(ExperimentalTestApi::class)
class EditorFocusTest {
    private val base = Files.createTempDirectory("adeu-apd18-focus").toFile().also {
        if (System.getProperty("adeu.data").isNullOrBlank()) System.setProperty("adeu.data", File(it, "daten").absolutePath)
    }
    private val c by lazy { AppContainer(android.content.Context(File(base, "files").apply { mkdirs() }, File(base, "cache").apply { mkdirs() })) }
    private val owner = object : androidx.lifecycle.LifecycleOwner {
        val registry = androidx.lifecycle.LifecycleRegistry.createUnsafe(this).apply { currentState = androidx.lifecycle.Lifecycle.State.RESUMED }
        override val lifecycle: androidx.lifecycle.Lifecycle get() = registry
    }

    @AfterTest
    fun cleanUp() { base.deleteRecursively() }

    private fun SkikoComposeUiTest.settle(rounds: Int = 8) {
        repeat(rounds) { Thread.sleep(60); mainClock.advanceTimeBy(200) }
        waitForIdle()
    }

    private fun SkikoComposeUiTest.open() {
        mainClock.autoAdvance = false
        val doc = DocsHandoff.open(c, "Antrag", "# Antrag\n\nErster Absatz.\n")
        setContent {
            androidx.compose.runtime.CompositionLocalProvider(androidx.lifecycle.compose.LocalLifecycleOwner provides owner) {
                LlmHubTheme(AppSettings()) { androidx.compose.material3.Surface { DocPane(c, doc.id, onClose = {}) } }
            }
        }
        settle(12)
    }

    /** What has the focus: its label or text and where it stands. */
    private fun SkikoComposeUiTest.focused(): Pair<String, androidx.compose.ui.geometry.Rect>? {
        val n = onAllNodes(isFocused(), useUnmergedTree = true).fetchSemanticsNodes().firstOrNull() ?: return null
        val cfg = n.config
        val label = listOfNotNull(cfg.getOrNull(SemanticsProperties.ContentDescription)?.joinToString(), cfg.getOrNull(SemanticsProperties.Text)?.joinToString()).joinToString("|")
        return label to n.boundsInRoot
    }

    private fun SkikoComposeUiTest.tab() { onRoot().performKeyInput { pressKey(Key.Tab) }; settle(2) }

    @Test
    fun tabWalksHeaderBarAndTextInScreenOrder() = runSkikoComposeUiTest(Size(1300f, 900f), Density(1f)) {
        open()
        val seen = mutableListOf<Pair<String, androidx.compose.ui.geometry.Rect>>()
        repeat(60) { tab(); focused()?.let { seen += it }; if (seen.lastOrNull()?.first?.contains("Dokumenttext") == true) return@repeat }
        val labels = seen.map { it.first }
        val file = labels.indexOfFirst { "Datei" in it }
        val bold = seen.indexOfFirst { it.second.top > 50f && it.second.top < 100f }
        val text = labels.indexOfFirst { "Dokumenttext" in it }
        assertTrue(file in 0 until 4, "Datei gleich nach Zurück und Titel: $labels")
        assertTrue(bold > file, "Formatleiste nach den Menüs: $labels")
        assertTrue(text > bold, "der Text nach der Formatleiste: $labels")
        // Nothing jumps back up: every stop stands below or right of the header, then the bar, then the page.
        val rows = seen.take(text + 1).map { it.second.top }
        assertTrue(rows.zipWithNext().count { (a, b) -> b < a - 40f } <= 2, "Reihenfolge wie auf dem Bildschirm: $seen")
    }

    @Test
    fun textIsNoKeyboardTrap() = runSkikoComposeUiTest(Size(1300f, 900f), Density(1f)) {
        open()
        val field = onAllNodesWithContentDescription("Dokumenttext").onFirst()
        field.performClick()
        settle(2)
        assertTrue(focused()?.first?.contains("Dokumenttext") == true, "Cursor im Text")
        field.performKeyInput { pressKey(Key.F6) }
        settle(2)
        val inBar = focused()
        assertTrue(inBar != null && "Dokumenttext" !in inBar.first && inBar.second.top < 120f, "F6 springt in die Formatleiste: $inBar")
        onRoot().performKeyInput { pressKey(Key.Escape) }
        settle(2)
        assertTrue(focused()?.first?.contains("Dokumenttext") == true, "Esc zurück in den Text: ${focused()}")
        field.performKeyInput { withKeyDown(Key.AltLeft) { pressKey(Key.F10) } }
        settle(2)
        assertTrue(focused()?.first?.contains("Dokumenttext") == false, "Alt+F10 auch: ${focused()}")
    }
}

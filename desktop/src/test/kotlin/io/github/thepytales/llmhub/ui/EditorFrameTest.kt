package io.github.thepytales.llmhub.ui

import androidx.compose.material3.Surface
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SkikoComposeUiTest
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.runSkikoComposeUiTest
import androidx.compose.ui.unit.Density
import io.github.thepytales.llmhub.data.AppSettings
import io.github.thepytales.llmhub.data.DesignTemplates
import io.github.thepytales.llmhub.docs.DocKind
import io.github.thepytales.llmhub.docs.LiveDoc
import io.github.thepytales.llmhub.AppContainer
import java.io.File
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/**
 * APD-16: Folien, Gestalten and Whiteboard in the same frame as a document – the same head (title with status,
 * „?“, *Exportieren* as the one main button), one bar of tools that does not wrap at 1366 × 768 (150 %), and the
 * Folienleiste closed or open as the user left it.
 */
@OptIn(ExperimentalTestApi::class)
class EditorFrameTest {
    private val base = java.nio.file.Files.createTempDirectory("adeu-apd16-frame").toFile().also {
        if (System.getProperty("adeu.data").isNullOrBlank()) System.setProperty("adeu.data", File(it, "daten").absolutePath)
    }
    private val c by lazy { AppContainer(android.content.Context(File(base, "files").apply { mkdirs() }, File(base, "cache").apply { mkdirs() })) }
    private val owner = object : androidx.lifecycle.LifecycleOwner {
        val registry = androidx.lifecycle.LifecycleRegistry.createUnsafe(this).apply { currentState = androidx.lifecycle.Lifecycle.State.RESUMED }
        override val lifecycle: androidx.lifecycle.Lifecycle get() = registry
    }

    @AfterTest
    fun cleanUp() { EditorPanels.reset(); base.deleteRecursively() }

    private fun SkikoComposeUiTest.settle(rounds: Int = 10) {
        repeat(rounds) { Thread.sleep(80); mainClock.advanceTimeBy(200) }
        waitForIdle()
    }

    private fun SkikoComposeUiTest.show(screen: @androidx.compose.runtime.Composable () -> Unit) {
        mainClock.autoAdvance = false
        setContent {
            androidx.compose.runtime.CompositionLocalProvider(androidx.lifecycle.compose.LocalLifecycleOwner provides owner) {
                LlmHubTheme(AppSettings()) { Surface { screen() } }
            }
        }
        settle()
    }

    private fun SkikoComposeUiTest.has(desc: String) = onAllNodesWithContentDescription(desc).fetchSemanticsNodes().isNotEmpty()
    private fun SkikoComposeUiTest.top(desc: String) = onAllNodesWithContentDescription(desc).fetchSemanticsNodes().first().boundsInRoot.top
    private fun SkikoComposeUiTest.exportIsOneLine() {
        val n = onAllNodesWithText("Exportieren").fetchSemanticsNodes()
        assertTrue(n.isNotEmpty(), "Exportieren als Hauptknopf im Kopf")
        // The button with one line of label: 40 dp (60 px at 150 %); two lines would make it taller than 48 dp.
        assertTrue(n.first().boundsInRoot.height <= 72f, "Exportieren in einer Zeile: ${n.first().boundsInRoot}")
    }

    /** Laptop: 1366 × 768 at 150 %. */
    private val laptop = Size(911 * 1.5f, 512 * 1.5f)

    @Test
    fun slidesHaveTheHeadOfADocumentAndTheStripStaysAsLeft() = runSkikoComposeUiTest(laptop, Density(1.5f)) {
        val panels = EditorPanels.of(c)
        panels.setSlideStrip(true)
        val doc = LiveDoc.create("Vortrag", "# Vortrag\n\n---\n\n## Eins\n\n- a\n\n---\n\n## Zwei\n", "Alex", kind = DocKind.SLIDES)
        c.docs.save(doc)
        show { DocScreen(c, doc.id, onBack = {}, onOpenChat = {}) }
        exportIsOneLine()
        assertTrue(has("Hilfe zu dieser Ansicht (F1)"), "„?“ im Kopf")
        // Rückgängig in the bar of the slides, not in the head: at the height of „Neue Folie“.
        assertEquals(top("Folie duplizieren (Strg+D)"), top("Rückgängig (Strg+Z)"), "Rückgängig in der Folienleiste oben")
        assertTrue(has("Folie hinzufügen (Strg+M)"), "Folienleiste offen")
        onAllNodesWithContentDescription("Folienleiste ausblenden").onFirst().performClick()
        settle()
        assertFalse(panels.slideStrip, "geschlossen gemerkt")
        assertFalse(has("Folie hinzufügen (Strg+M)"), "Folienleiste zu")
        onAllNodesWithContentDescription("Folienleiste anzeigen").onFirst().performClick()
        settle()
        assertTrue(panels.slideStrip, "offen gemerkt")
        assertTrue(has("Folie hinzufügen (Strg+M)"), "Folienleiste wieder offen")
    }

    @Test
    fun designHasOneBarOfToolsAndTheSameHead() = runSkikoComposeUiTest(laptop, Density(1.5f)) {
        val poster = c.designs.save(DesignTemplates.POSTER.create("Poster"))
        show { DesignEditor(c, poster.id, onClose = {}) }
        exportIsOneLine()
        assertTrue(has("Hilfe zu dieser Ansicht (F1)"), "„?“ im Kopf")
        // All tools in one row above the canvas (the old rail at the left wrapped „Bild erzeugen“).
        val row = top("Rückgängig (Strg+Z)")
        listOf("Bild erzeugen", "Symbol", "Tabelle").forEach { assertEquals(row, top(it), "$it in derselben Leiste") }
        assertTrue(has("Neue Seite"), "Seitenleiste mit Symbolen")
    }

    @Test
    fun whiteboardHasOneBarAndTheCanvasNearlyTheWholeHeight() = runSkikoComposeUiTest(laptop, Density(1.5f)) {
        Whiteboards.init(c.appContext.filesDir)
        val b = Whiteboards.save(Board(title = "Ablauf", diagram = starterDiagram("flow")))
        show { WhiteboardScreen(c, b.id, onBack = {}) }
        exportIsOneLine()
        assertTrue(has("Hilfe zu dieser Ansicht (F1)"), "„?“ im Kopf")
        val row = top("Rückgängig (Strg+Z)")
        listOf("Notizzettel", "Verkleinern", "Kana zeichnen lassen").forEach { assertEquals(row, top(it), "$it in derselben Leiste") }
        // A board with content opens without the Kana field: it opens from ✨ when wanted.
        assertTrue(onAllNodesWithText("Kana zeichnet:", substring = true).fetchSemanticsNodes().isEmpty(), "Kana-Feld zu")
        assertTrue(row < 512 * 1.5f * 0.25f, "Leiste oben, die Fläche darunter: $row")
    }
}

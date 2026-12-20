package io.github.thepytales.llmhub.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.toAwtImage
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SkikoComposeUiTest
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.runSkikoComposeUiTest
import androidx.compose.ui.unit.Density
import io.github.thepytales.llmhub.AppContainer
import io.github.thepytales.llmhub.data.DesignTemplates
import io.github.thepytales.llmhub.data.AppSettings
import io.github.thepytales.llmhub.docs.DocKind
import io.github.thepytales.llmhub.docs.LiveDoc
import java.io.File
import javax.imageio.ImageIO
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertTrue

/**
 * APD-16 (Design-Arbeitsplan): pictures of Folien, Gestalten and Whiteboard on a small laptop (1366 × 768 at 150 %) and
 * Full HD at 125 %, light and dark – for the comparison „vorher/nachher“. Pictures in build/apd16. The same file runs on
 * the old code for the pictures „vorher“ (`./gradlew -p desktop vergleich -Ptests=FrameLookTest`).
 */
@OptIn(ExperimentalTestApi::class)
class FrameLookTest {
    private val out = File("build/apd16").apply { mkdirs() }
    private val base = java.nio.file.Files.createTempDirectory("adeu-apd16").toFile().also {
        if (System.getProperty("adeu.data").isNullOrBlank()) System.setProperty("adeu.data", File(it, "daten").absolutePath)
    }
    private val c by lazy { AppContainer(android.content.Context(File(base, "files").apply { mkdirs() }, File(base, "cache").apply { mkdirs() })) }

    private val owner = object : androidx.lifecycle.LifecycleOwner {
        val registry = androidx.lifecycle.LifecycleRegistry.createUnsafe(this).apply { currentState = androidx.lifecycle.Lifecycle.State.RESUMED }
        override val lifecycle: androidx.lifecycle.Lifecycle get() = registry
    }

    @AfterTest
    fun cleanUp() { EditorPanels.reset(); base.deleteRecursively() }

    private fun SkikoComposeUiTest.settle(rounds: Int = 14) {
        repeat(rounds) {
            Thread.sleep(80)
            mainClock.advanceTimeBy(160)
        }
        waitForIdle()
    }

    private val deck = """
        # Feedback im Unterricht
        Workshop für Lehrende

        ---

        ## Warum Feedback?

        - Lernen wird sichtbar
        - Studierende wissen, wo sie stehen
        - Lehre lässt sich gezielt anpassen

        ---

        ## Methoden

        - Ampelkarten
        - One-Minute-Paper
        - Peer-Feedback

        ---

        ## Zusammenfassung

        Kurz, regelmäßig, mit Folgen.
    """.trimIndent()

    private fun shoot(name: String, widthDp: Int, heightDp: Int, density: Float, mode: String = "LIGHT", act: SkikoComposeUiTest.() -> Unit = {}, screen: @Composable () -> Unit) {
        c.settings.update {
            AppSettings().copy(
                themeMode = mode, startAnimation = false, loraIntroDone = true, modelsIntroDone = true,
                pseudonymModelAsk = false, commandModelAsk = false, loraTours = false, memoryIntroDone = true, autoModelAsk = false,
                aiUseHint = false, userName = "Alex",
            )
        }
        runSkikoComposeUiTest(Size(widthDp * density, heightDp * density), Density(density)) {
            mainClock.autoAdvance = false
            setContent {
                androidx.compose.runtime.CompositionLocalProvider(androidx.lifecycle.compose.LocalLifecycleOwner provides owner) {
                    val s by c.settings.settings.collectAsState()
                    LlmHubTheme(s) {
                        Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) { screen() }
                    }
                }
            }
            settle()
            act()
            settle(4)
            ImageIO.write(captureToImage().toAwtImage(), "png", File(out, "$name.png"))
        }
        assertTrue(File(out, "$name.png").isFile)
    }

    private fun slides(name: String, w: Int, h: Int, d: Float, mode: String = "LIGHT", act: SkikoComposeUiTest.() -> Unit = {}) {
        val doc = LiveDoc.create("Feedback im Unterricht", deck, "Alex", kind = DocKind.SLIDES)
        c.docs.save(doc)
        shoot(name, w, h, d, mode, act) { DocScreen(c, doc.id, onBack = {}, onOpenChat = {}) }
    }

    private fun design(name: String, w: Int, h: Int, d: Float, mode: String = "LIGHT") {
        val poster = c.designs.save(DesignTemplates.POSTER.create("Poster Feedback"))
        shoot(name, w, h, d, mode) { DesignEditor(c, poster.id, onClose = {}) }
    }

    private fun whiteboard(name: String, w: Int, h: Int, d: Float, mode: String = "LIGHT") {
        Whiteboards.init(c.appContext.filesDir)
        val b = Whiteboards.save(Board(title = "Ablauf Prüfungsanmeldung", diagram = starterDiagram("flow")))
        shoot(name, w, h, d, mode) { WhiteboardScreen(c, b.id, onBack = {}) }
    }

    @Test fun slidesLaptop() = slides("folien-laptop", 911, 512, 1.5f)
    @Test fun slidesFullHd() = slides("folien-fullhd", 1536, 864, 1.25f)
    // Folienleiste ausgeblendet (APD-16; the old code has no such button and shows the strip).
    @Test fun slidesWithoutStrip() = slides("folien-ohne-leiste", 911, 512, 1.5f) {
        onAllNodesWithContentDescription("Folienleiste ausblenden").fetchSemanticsNodes().firstOrNull()?.let {
            onAllNodesWithContentDescription("Folienleiste ausblenden").onFirst().performClick()
        }
    }
    @Test fun designLaptop() = design("gestalten-laptop", 911, 512, 1.5f)
    @Test fun designFullHd() = design("gestalten-fullhd", 1536, 864, 1.25f)
    @Test fun designDark() = design("gestalten-laptop-dunkel", 911, 512, 1.5f, "DARK")
    @Test fun whiteboardLaptop() = whiteboard("whiteboard-laptop", 911, 512, 1.5f)
    @Test fun whiteboardFullHd() = whiteboard("whiteboard-fullhd", 1536, 864, 1.25f)
}

package io.github.thepytales.llmhub.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.toAwtImage
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEvent
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SkikoComposeUiTest
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.runSkikoComposeUiTest
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import io.github.thepytales.llmhub.AppContainer
import io.github.thepytales.llmhub.agent.LoraAgent
import io.github.thepytales.llmhub.agent.LoraStep
import io.github.thepytales.llmhub.data.AppSettings
import java.io.File
import java.nio.file.Files
import javax.imageio.ImageIO
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

/**
 * Hilfe zur aktuellen Ansicht (APD-19): every view of the app has a help page (the Prüfmaßstab: „jede Werkzeug-Ansicht
 * hat eine Hilfe“), „?“ beside the title and F1 open it, Kana points to it, and the dialog shows Handgriffe, keys and
 * the tour. Pictures of the dialog for the comparison page under build/apd19/.
 */
@OptIn(ExperimentalTestApi::class, androidx.compose.material3.ExperimentalMaterial3Api::class, androidx.compose.ui.InternalComposeUiApi::class)
class ViewHelpTest {
    private val base = Files.createTempDirectory("adeu-apd19").toFile().also {
        if (System.getProperty("adeu.data").isNullOrBlank()) System.setProperty("adeu.data", File(it, "daten").absolutePath)
    }
    private val c by lazy { AppContainer(android.content.Context(File(base, "files").apply { mkdirs() }, File(base, "cache").apply { mkdirs() })) }
    private val owner = object : androidx.lifecycle.LifecycleOwner {
        val registry = androidx.lifecycle.LifecycleRegistry.createUnsafe(this).apply { currentState = androidx.lifecycle.Lifecycle.State.RESUMED }
        override val lifecycle: androidx.lifecycle.Lifecycle get() = registry
    }
    private val out = File("build/apd19").apply { mkdirs() }

    @AfterTest
    fun cleanUp() {
        ViewHelp.open.value = null
        LoraHelper.route.value = "chat"
        base.deleteRecursively()
    }

    private fun SkikoComposeUiTest.settle(rounds: Int = 6) {
        repeat(rounds) { Thread.sleep(40); mainClock.advanceTimeBy(200) }
        waitForIdle()
    }

    /** The screens of the Windows version (AppRoot's `when`): each has its help. */
    @Test
    fun everyViewHasAHelpPage() {
        val src = File("src/main/kotlin/io/github/thepytales/llmhub/ui/AppRoot.kt").readText()
        val screens = src.substring(src.indexOf("\"chat\" -> {")).let { body ->
            Regex("""^\s*("[a-z-]+"(?:,\s*"[a-z-]+")*)\s*->""", RegexOption.MULTILINE).findAll(body)
                .flatMap { m -> Regex("\"([a-z-]+)\"").findAll(m.groupValues[1]).map { it.groupValues[1] } }.toList()
        }.filter { it !in setOf("drawer", "palette", "lora", "shortcuts", "help", "print", "back") }
        assertTrue(screens.size >= 25, "Bildschirme gefunden: $screens")
        val missing = screens.filter { ViewHelp.forRoute(it) == null }
        assertTrue(missing.isEmpty(), "ohne Hilfe: $missing")
        // The Android app's screens, too.
        val android = Regex("""composable\(\s*"([a-z-]+)""").findAll(File("../app/src/main/java/io/github/thepytales/llmhub/ui/AppRoot.kt").readText()).map { it.groupValues[1] }.toList()
        assertTrue(android.isNotEmpty())
        assertTrue(android.none { ViewHelp.forRoute(it) == null }, "Android ohne Hilfe: ${android.filter { ViewHelp.forRoute(it) == null }}")
    }

    @Test
    fun pagesAreShortAndToursExist() {
        ViewHelp.ALL.forEach { p ->
            assertTrue(p.steps.size in 3..4, "${p.id}: ${p.steps.size} Handgriffe")
            p.tour?.let { assertNotNull(LoraTours.byId(it), "${p.id}: Tour $it") }
            assertTrue(p.steps.all { it.text.length <= 120 }, "${p.id}: kurze Sätze")
        }
        assertEquals("doc", ViewHelp.forRoute("doc/123")?.id)
        assertEquals("chat", ViewHelp.forRoute("chat?id=4")?.id)
        assertEquals("help", io.github.thepytales.llmhub.AppShortcuts.late(KeyEvent(Key.F1, androidx.compose.ui.input.key.KeyEventType.KeyDown)))
    }

    @Test
    fun kanaPointsToTheHelp() {
        LoraHelper.route.value = "literature"
        val agent = LoraAgent(c)
        listOf("Hilfe", "Wie geht das hier?", "Was kann ich hier tun?").forEach { wish ->
            val r = assertNotNull(agent.localHelp(wish), wish)
            val step = r.steps.single() as LoraStep.Help
            assertEquals("literature", step.route)
        }
        assertEquals(null, agent.localHelp("Hilfe bei der Literatursuche zu Feedback"), "ein Wunsch mit Inhalt bleibt ein Wunsch")
        assertTrue(runLoraStep(LoraStep.Help("literature")) {})
        assertEquals("literature", ViewHelp.open.value?.id)
    }

    @Test
    fun questionMarkBesideTheTitleOpensTheHelp() = runSkikoComposeUiTest(Size(900f, 640f), Density(1f)) {
        mainClock.autoAdvance = false
        LoraHelper.route.value = "pdf"
        setContent {
            androidx.compose.runtime.CompositionLocalProvider(androidx.lifecycle.compose.LocalLifecycleOwner provides owner) {
                LlmHubTheme(AppSettings()) {
                    androidx.compose.material3.Surface {
                        TopAppBar(title = { ScreenHeading { Text("PDF-Werkzeugkasten") } })
                        ViewHelpHost(android = false, onTour = {}, onAskKana = {})
                    }
                }
            }
        }
        settle()
        onAllNodesWithContentDescription("Hilfe zu dieser Ansicht (F1)").onFirst().performClick()
        settle()
        assertEquals("pdf", ViewHelp.open.value?.id)
        assertTrue(onAllNodesWithText("Hilfe: PDF-Werkzeugkasten").fetchSemanticsNodes().isNotEmpty(), "Dialog offen")
        assertTrue(onAllNodesWithText("Tour starten").fetchSemanticsNodes().isNotEmpty(), "Tour angeboten")
        assertTrue(onAllNodesWithText("Wichtige Tasten").fetchSemanticsNodes().isNotEmpty(), "Tasten")
    }

    /** Pictures of the help for the comparison page (light, dark, Hoher Kontrast; with and without tour). */
    @Test
    fun picturesOfTheHelp() {
        listOf(
            Triple("pdf", AppSettings(), "pdf-hell"),
            Triple("doc", AppSettings(themeMode = "DARK"), "dokument-dunkel"),
            Triple("literature", AppSettings(appStyle = "CONTRAST"), "literatur-kontrast"),
            Triple("transcript", AppSettings(appStyle = "TUD"), "transkript-tud"),
        ).forEach { (id, settings, name) ->
            runSkikoComposeUiTest(Size(1100f, 760f), Density(1f)) {
                mainClock.autoAdvance = false
                val page = ViewHelp.ALL.first { it.id == id }
                setContent {
                    androidx.compose.runtime.CompositionLocalProvider(androidx.lifecycle.compose.LocalLifecycleOwner provides owner) {
                        LlmHubTheme(settings) {
                            androidx.compose.material3.Surface(Modifier.size(1100.dp, 760.dp)) {
                                Box(Modifier.size(1100.dp, 760.dp))
                                ViewHelpDialog(page, page.keys, LoraTours.byId(page.tour), onDismiss = {}, onTour = {}, onAskKana = {})
                            }
                        }
                    }
                }
                settle()
                // The dialog is a root of its own (the last one).
                ImageIO.write(onAllNodes(androidx.compose.ui.test.isRoot())[onAllNodes(androidx.compose.ui.test.isRoot()).fetchSemanticsNodes().size - 1].captureToImage().toAwtImage(), "png", File(out, "hilfe-$name.png"))
            }
        }
    }
}

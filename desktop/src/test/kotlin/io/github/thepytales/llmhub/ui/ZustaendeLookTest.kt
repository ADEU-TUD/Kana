package io.github.thepytales.llmhub.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.toAwtImage
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SkikoComposeUiTest
import androidx.compose.ui.test.runSkikoComposeUiTest
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import io.github.thepytales.llmhub.AppContainer
import io.github.thepytales.llmhub.data.AppSettings
import java.io.File
import javax.imageio.ImageIO
import kotlin.test.AfterTest
import kotlin.test.Test

/**
 * Pictures of real, still empty screens for the comparison page of APD-19 („?“ beside the title) and APD-24 (empty
 * states and the error card without a key): only screens and calls that exist on the old code too, so the same file
 * makes the pictures „vorher“ (`./gradlew -p desktop vergleich -Ptests=ZustaendeLookTest`).
 */
@OptIn(ExperimentalTestApi::class)
class ZustaendeLookTest {
    private val out = File("build/zustaende").apply { mkdirs() }
    private val base = java.nio.file.Files.createTempDirectory("adeu-zustaende").toFile().also {
        if (System.getProperty("adeu.data").isNullOrBlank()) System.setProperty("adeu.data", File(it, "daten").absolutePath)
    }
    private val c by lazy { AppContainer(android.content.Context(File(base, "files").apply { mkdirs() }, File(base, "cache").apply { mkdirs() })) }

    private val owner = object : androidx.lifecycle.LifecycleOwner {
        val registry = androidx.lifecycle.LifecycleRegistry.createUnsafe(this).apply { currentState = androidx.lifecycle.Lifecycle.State.RESUMED }
        override val lifecycle: androidx.lifecycle.Lifecycle get() = registry
    }

    @AfterTest
    fun cleanUp() { base.deleteRecursively() }

    private fun SkikoComposeUiTest.settle() {
        repeat(8) { Thread.sleep(80); mainClock.advanceTimeBy(150) }
        waitForIdle()
    }

    private fun shot(name: String, mode: String = "LIGHT", w: Int = 900, h: Int = 620, content: @Composable () -> Unit) =
        runSkikoComposeUiTest(Size(w * 1.5f, h * 1.5f), Density(1.5f)) {
            mainClock.autoAdvance = false
            setContent {
                androidx.compose.runtime.CompositionLocalProvider(androidx.lifecycle.compose.LocalLifecycleOwner provides owner) {
                    LlmHubTheme(AppSettings(themeMode = mode)) {
                        Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) { content() }
                    }
                }
            }
            settle()
            ImageIO.write(captureToImage().toAwtImage(), "png", File(out, name))
        }

    @Test
    fun transcripts() = shot("transkripte-leer.png") { TranscriptsScreen(c, onBack = {}, onOpen = {}, onNavigate = {}) }

    @Test
    fun documents() = shot("dokumente-leer.png", h = 760) { DocsListScreen(c, onBack = {}, onOpen = {}) }

    @Test
    fun literature() = shot("literatur-leer.png", "DARK") { LiteratureScreen(c, onBack = {}, onOpenChat = {}, onSettings = {}) }

    @Test
    fun batches() = shot("stapel-leer.png") { BatchScreen(c, onBack = {}) }

    @Test
    fun environments() = shot("umgebungen-leer.png") { EnvironmentsScreen(c, onBack = {}, onEdit = {}) }

    @Test
    fun errorWithoutKey() = shot("fehler-ohne-schluessel.png", w = 720, h = 200) {
        Box(Modifier.padding(16.dp)) {
            ErrorCard("HTTP 401: Kein API-Key hinterlegt. Bitte in den Einstellungen eintragen.", canRetry = true, onRetry = {})
        }
    }
}

package io.github.thepytales.llmhub

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.toAwtImage
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SkikoComposeUiTest
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.runSkikoComposeUiTest
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import io.github.thepytales.llmhub.data.AppSettings
import io.github.thepytales.llmhub.ui.LlmHubTheme
import io.github.thepytales.llmhub.ui.LoraHelper
import io.github.thepytales.llmhub.ui.LoraSidePanel
import io.github.thepytales.llmhub.ui.Spot
import io.github.thepytales.llmhub.ui.Spotlight
import java.awt.Color
import java.awt.Font
import java.awt.RenderingHints
import java.awt.image.BufferedImage
import java.io.File
import javax.imageio.ImageIO
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertTrue

/**
 * Filmstreifen der Übergänge (APD-20, Bewegung aus einem Guss) für die Vergleichsseite: Bild für Bild nach festen
 * Millisekunden, nebeneinander in einem PNG unter build/apd20/. Benutzt nur, was es auch vor APD-20 gab, damit
 * `./gradlew -p desktop vergleich -Ptests=MotionLookTest` dieselben Filme vom alten Stand zeigt; die reduzierte
 * Bewegung schaltet der Test über Reflexion ein (gibt es `Motion` nicht, entfällt dieser Film).
 */
@OptIn(ExperimentalTestApi::class)
class MotionLookTest {
    private val base = java.nio.file.Files.createTempDirectory("adeu-motion-look").toFile().also {
        if (System.getProperty("adeu.data").isNullOrBlank()) System.setProperty("adeu.data", File(it, "daten").absolutePath)
    }
    private val c by lazy { AppContainer(android.content.Context(File(base, "files").apply { mkdirs() }, File(base, "cache").apply { mkdirs() })) }

    private val owner = object : androidx.lifecycle.LifecycleOwner {
        val registry = androidx.lifecycle.LifecycleRegistry.createUnsafe(this).apply { currentState = androidx.lifecycle.Lifecycle.State.RESUMED }
        override val lifecycle: androidx.lifecycle.Lifecycle get() = registry
    }

    @androidx.compose.runtime.Composable
    private fun Themed(content: @androidx.compose.runtime.Composable () -> Unit) {
        androidx.compose.runtime.CompositionLocalProvider(androidx.lifecycle.compose.LocalLifecycleOwner provides owner) {
            LlmHubTheme(AppSettings()) { content() }
        }
    }

    @AfterTest
    fun reset() {
        reduced(false)
        LoraHelper.isOpen.value = false
        Spotlight.target.value = null
    }

    /** Motion.system über Reflexion (vor APD-20 gibt es Motion nicht): false, wenn es die Klasse nicht gibt. */
    private fun reduced(on: Boolean): Boolean = runCatching {
        val k = Class.forName("io.github.thepytales.llmhub.ui.Motion")
        val instance = k.getField("INSTANCE").get(null)
        k.getMethod("setSystem", Boolean::class.javaPrimitiveType).invoke(instance, on)
        true
    }.getOrDefault(false)

    private val frames = listOf(0L, 40L, 80L, 140L, 220L, 320L, 440L)

    /** Plays [start] and takes a picture at each of [frames]; writes the strip to build/apd20/[name]. */
    private fun film(name: String, width: Int, height: Int, content: @androidx.compose.runtime.Composable () -> Unit, start: () -> Unit) =
        runSkikoComposeUiTest(Size(width * 2f, height * 2f), Density(2f)) {
            mainClock.autoAdvance = false
            setContent { Themed { Box(Modifier.size(width.dp, height.dp).background(MaterialTheme.colorScheme.background).testTag("shot")) { content() } } }
            mainClock.advanceTimeBy(500)
            start()
            mainClock.advanceTimeByFrame()
            var at = 0L
            val shots = frames.map { t ->
                mainClock.advanceTimeBy(t - at)
                at = t
                shot()
            }
            strip(name, shots)
        }

    private fun SkikoComposeUiTest.shot(): BufferedImage = onNodeWithTag("shot").captureToImage().toAwtImage()

    private fun strip(name: String, shots: List<BufferedImage>) {
        val scale = 0.5
        val w = (shots[0].width * scale).toInt()
        val h = (shots[0].height * scale).toInt()
        val label = 34
        val out = BufferedImage(w * shots.size + 8 * (shots.size - 1), h + label, BufferedImage.TYPE_INT_RGB)
        val g = out.createGraphics()
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR)
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON)
        g.color = Color.WHITE
        g.fillRect(0, 0, out.width, out.height)
        g.font = Font(Font.SANS_SERIF, Font.PLAIN, 22)
        shots.forEachIndexed { i, img ->
            val x = i * (w + 8)
            g.color = Color(0x44, 0x44, 0x55)
            g.drawString("${frames[i]} ms", x + 6, 26)
            g.drawImage(img, x, label, w, h, null)
            g.color = Color(0xDD, 0xDD, 0xE6)
            g.drawRect(x, label, w - 1, h - 1)
        }
        g.dispose()
        val file = File("build/apd20/$name")
        file.parentFile.mkdirs()
        ImageIO.write(out, "png", file)
        assertTrue(out.width > 100)
    }

    @androidx.compose.runtime.Composable
    private fun PanelScene() {
        Row(Modifier.fillMaxSize()) {
            Box(Modifier.weight(1f).fillMaxSize().padding(24.dp)) { Text("App", style = MaterialTheme.typography.headlineMedium) }
            LoraSidePanel(c)
        }
    }

    private fun openPanel() {
        LoraHelper.reset()
        LoraHelper.route.value = "settings/appearance"
        LoraHelper.isOpen.value = true
    }

    @Test
    fun kanasPanelOpens() {
        LoraHelper.isOpen.value = false
        film("kana-bereich-oeffnet.png", 860, 560, { PanelScene() }) { openPanel() }
    }

    @Test
    fun kanasPanelOpensWithReducedMotion() {
        if (!reduced(true)) return
        LoraHelper.isOpen.value = false
        film("kana-bereich-oeffnet-reduziert.png", 860, 560, { PanelScene() }) { openPanel() }
    }

    @Test
    fun spotlightFrameAppears() {
        Spotlight.target.value = null
        film("leuchtrahmen.png", 360, 200, {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Spot("demo.motion") { Button(onClick = {}) { Text("Dunkles Design") } }
            }
        }) { Spotlight.target.value = "demo.motion" }
    }

    @Test
    fun spotlightFrameWithReducedMotion() {
        if (!reduced(true)) return
        Spotlight.target.value = null
        film("leuchtrahmen-reduziert.png", 360, 200, {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Spot("demo.motion") { Button(onClick = {}) { Text("Dunkles Design") } }
            }
        }) { Spotlight.target.value = "demo.motion" }
    }
}

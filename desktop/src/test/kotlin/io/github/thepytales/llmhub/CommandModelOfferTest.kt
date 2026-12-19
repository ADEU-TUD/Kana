package io.github.thepytales.llmhub

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.toAwtImage
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.runSkikoComposeUiTest
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import io.github.thepytales.llmhub.agent.LoraReply
import io.github.thepytales.llmhub.agent.LoraStep
import io.github.thepytales.llmhub.data.AppMap
import io.github.thepytales.llmhub.ui.LlmHubTheme
import io.github.thepytales.llmhub.ui.LoraHelper
import io.github.thepytales.llmhub.ui.LoraSidePanel
import io.github.thepytales.llmhub.ui.LoraTurn
import java.io.File
import javax.imageio.ImageIO
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/**
 * APD-25: „Kana versteht Befehle sofort“ (Kana Befehle laden) is a card in Kana's panel below her answer, no longer a
 * dialog in the middle of the wish (it stood in the way of 13 of 25 measured ways). Picture: build/apd25/kana-angebot.png.
 */
@OptIn(ExperimentalTestApi::class)
class CommandModelOfferTest {
    private val base = java.nio.file.Files.createTempDirectory("adeu-apd25").toFile().also {
        if (System.getProperty("adeu.data").isNullOrBlank()) System.setProperty("adeu.data", File(it, "daten").absolutePath)
    }
    private val c by lazy { AppContainer(android.content.Context(File(base, "files").apply { mkdirs() }, File(base, "cache").apply { mkdirs() })) }
    private val owner = object : androidx.lifecycle.LifecycleOwner {
        val registry = androidx.lifecycle.LifecycleRegistry.createUnsafe(this).apply { currentState = androidx.lifecycle.Lifecycle.State.RESUMED }
        override val lifecycle: androidx.lifecycle.Lifecycle get() = registry
    }

    @Test
    fun theOfferIsACardInKanasPanelNotADialog() = runSkikoComposeUiTest(Size(960 * 2f, 760 * 2f), Density(2f)) {
        mainClock.autoAdvance = false
        val found = c.settings.current
        c.settings.update { it.copy(modelsIntroDone = true, loraCalm = true) }
        try {
            LoraHelper.reset()
            val mail = AppMap.build(android = false).first { it.id == "tool.mail" }
            LoraHelper.turns += LoraTurn("Mail beantworten").apply {
                reply = LoraReply("Ich öffne „Mail & Kalender“.", listOf(LoraStep.Navigate(mail)))
                state[0] = "done"
            }
            LoraHelper.route.value = "chat"
            LoraHelper.isOpen.value = true
            c.commandModel.offer.value = true
            setContent {
                androidx.compose.runtime.CompositionLocalProvider(androidx.lifecycle.compose.LocalLifecycleOwner provides owner) {
                    LlmHubTheme(c.settings.current) {
                        Row(Modifier.size(960.dp, 760.dp).background(MaterialTheme.colorScheme.background).testTag("shot")) {
                            Box(Modifier.weight(1f).fillMaxSize().padding(24.dp)) { Text("App", style = MaterialTheme.typography.headlineMedium) }
                            LoraSidePanel(c)
                        }
                    }
                }
            }
            mainClock.advanceTimeBy(1500)
            onNodeWithText("Tipp: Kana versteht Befehle sofort").performScrollTo()
            mainClock.advanceTimeBy(500)
            assertTrue(onAllNodes(isDialog()).fetchSemanticsNodes().isEmpty(), "kein Dialog")
            onNodeWithText("Laden").assertExists()
            onNodeWithText("Nicht mehr fragen").assertExists()
            File("build/apd25").mkdirs()
            ImageIO.write(onNodeWithTag("shot").captureToImage().toAwtImage(), "png", File("build/apd25/kana-angebot.png"))
            // „Später“ puts it away until the next start.
            onNodeWithText("Später").performClick()
            mainClock.advanceTimeBy(300)
            assertFalse(c.commandModel.offer.value)
            onNodeWithText("Tipp: Kana versteht Befehle sofort").assertDoesNotExist()
        } finally {
            c.commandModel.offer.value = false
            LoraHelper.close(); LoraHelper.reset()
            c.settings.update { found }
        }
    }
}

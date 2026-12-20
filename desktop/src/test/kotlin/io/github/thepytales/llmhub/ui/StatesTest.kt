package io.github.thepytales.llmhub.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.GraphicEq
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.toAwtImage
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.isRoot
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.runSkikoComposeUiTest
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import io.github.thepytales.llmhub.data.AppSettings
import java.io.File
import javax.imageio.ImageIO
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * Leere Zustände und Fehler einheitlich (APD-24, Prüfmaßstab 6): every area shows „nothing here yet“ with the same
 * building block – a picture, a title, one sentence and the next step as a button; nothing found offers „Suche
 * zurücksetzen“; an error card leads with the step that helps (without a key: „Schlüssel eintragen“).
 */
@OptIn(ExperimentalTestApi::class)
class StatesTest {
    private val ui = File("../app/src/main/java/io/github/thepytales/llmhub/ui")

    /** The areas whose empty state the user sees as the whole page. */
    private val areas = listOf(
        "TranscriptsScreen.kt", "DocsList.kt", "BatchScreen.kt", "GamesScreen.kt", "LiteratureScreen.kt",
        "ProposalScreen.kt", "EnvironmentsScreen.kt", "FilesScreen.kt", "DriveScreen.kt",
    )

    @Test
    fun everyAreaUsesTheSameEmptyState() {
        val handMade = Regex("""Text\(\s*(?:if \([^)]*\) )?tr\("(Noch keine|Noch nichts|Nichts gefunden|Dieser Ordner ist leer)[^"]*"\)[^\n]*typography\.title""")
        areas.forEach { name ->
            val src = File(ui, name).readText()
            assertTrue("EmptyState(" in src, "$name: leerer Zustand über EmptyState")
            assertTrue(handMade.find(src) == null, "$name: kein eigener leerer Zustand mehr – ${handMade.find(src)?.value}")
        }
        // Search that finds nothing: one block with „Suche zurücksetzen“.
        listOf("TranscriptsScreen.kt", "DocsList.kt", "GamesScreen.kt", "LiteratureScreen.kt", "FilesScreen.kt", "DriveScreen.kt").forEach { name ->
            assertTrue("NoResultsState(" in File(ui, name).readText(), "$name: nichts gefunden über NoResultsState")
        }
    }

    @Test
    fun withoutAKeyTheErrorCardSaysWhatToDo() = runSkikoComposeUiTest(Size(720f, 260f), Density(1f)) {
        val went = mutableListOf<String>()
        val before = LoraHost.go
        LoraHost.go = { went += it }
        try {
            setContent {
                LlmHubTheme(AppSettings()) {
                    androidx.compose.material3.Surface(Modifier.fillMaxSize()) {
                        Column(Modifier.padding(16.dp)) {
                            ErrorCard("HTTP 401: Kein API-Key hinterlegt. Bitte in den Einstellungen eintragen.", canRetry = true, onRetry = {})
                        }
                    }
                }
            }
            waitForIdle()
            assertTrue(onAllNodesWithText("Es ist noch kein API-Schlüssel eingetragen", substring = true).fetchSemanticsNodes().isNotEmpty())
            assertTrue(onAllNodesWithText("Modelle auf diesem Gerät").fetchSemanticsNodes().isNotEmpty(), "zweiter Weg: ohne Schlüssel lokal arbeiten")
            onAllNodesWithText("Schlüssel eintragen").onFirst().performClick()
            waitForIdle()
            assertEquals(listOf("settings/api"), went)
        } finally {
            LoraHost.go = before
        }
    }

    @Test
    fun picturesForTheComparisonPage() {
        val out = File("build/apd24").apply { mkdirs() }
        listOf(AppSettings() to "hell", AppSettings(themeMode = "DARK") to "dunkel").forEach { (settings, look) ->
            runSkikoComposeUiTest(Size(720f, 900f), Density(1f)) {
                setContent {
                    LlmHubTheme(settings) {
                        androidx.compose.material3.Surface(Modifier.fillMaxSize()) {
                            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                EmptyState(
                                    tr("Noch keine Transkripte"),
                                    tr("Nimm ein Gespräch auf oder öffne eine Audio- oder Videodatei – Interviews, Sitzungen, Vorlesungen, Sprachnachrichten."),
                                    Icons.Outlined.GraphicEq, States.Step(tr("Datei öffnen")) {},
                                    secondary = States.Step(tr("Aufnehmen")) {},
                                )
                                NoResultsState("Didaktik", onClear = {})
                                ErrorCard("HTTP 401: Kein API-Key hinterlegt. Bitte in den Einstellungen eintragen.", canRetry = true, onRetry = {})
                            }
                        }
                    }
                }
                waitForIdle()
                ImageIO.write(onAllNodes(isRoot())[0].captureToImage().toAwtImage(), "png", File(out, "zustaende-$look.png"))
            }
        }
        assertTrue(File(out, "zustaende-hell.png").length() > 0)
    }
}

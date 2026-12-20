package io.github.thepytales.llmhub.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.toAwtImage
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.isRoot
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.runSkikoComposeUiTest
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import io.github.thepytales.llmhub.agent.FlowStep
import io.github.thepytales.llmhub.agent.LoraFlow
import io.github.thepytales.llmhub.data.AppSettings
import io.github.thepytales.llmhub.data.BatchItem
import io.github.thepytales.llmhub.data.BatchJob
import io.github.thepytales.llmhub.transcribe.SpeechJob
import io.github.thepytales.llmhub.transcribe.SpeechModel
import io.github.thepytales.llmhub.transcribe.SpeechState
import io.github.thepytales.llmhub.update.UpdateInfo
import io.github.thepytales.llmhub.update.Updates
import java.io.File
import javax.imageio.ImageIO
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * Eine Stelle für laufende Arbeiten (APD-23): transcriptions, batches, downloads, updates and Kana's Abläufe come
 * together with progress, Abbrechen and Öffnen; what finished becomes a hint with the way to its result.
 */
@OptIn(ExperimentalTestApi::class)
class RunningWorkTest {
    private fun job(id: String, status: String, progress: Double = 0.4, transcript: String? = null, error: String? = null) =
        SpeechJob(id, "Interview $id", status, "Transkribiert", progress, 90.0, error, null, transcript, 0)

    private val speechModel = SpeechModel("large", "Whisper large", "", 0, false, 0.25, false, false, null, emptyList())
    private val batch = BatchJob(
        id = "b1", title = "Hausarbeiten WS", instruction = "", model = "",
        items = listOf(BatchItem(name = "a.pdf", status = BatchItem.DONE), BatchItem(name = "b.pdf", status = BatchItem.RUNNING), BatchItem(name = "c.pdf")),
        state = BatchJob.RUNNING,
    )
    private val flow = LoraFlow(
        id = "f1", wish = "Aus der Aufnahme ein Handout", state = LoraFlow.RUNNING,
        steps = listOf(FlowStep("transcribe", title = "Transkribieren", status = FlowStep.DONE), FlowStep("handout", title = "Handout schreiben", status = FlowStep.RUNNING)),
    )
    private val update = Updates.State.Downloading(UpdateInfo("1.0.86", "", null, emptyMap()), 0.5f, "")

    private val calls = mutableListOf<String>()
    private val actions = object : RunningWork.Actions {
        override fun cancelTranscription(id: String) { calls += "speech:$id" }
        override fun cancelSpeechModel(id: String) { calls += "model:$id" }
        override fun pauseBatch(id: String) { calls += "batch:$id" }
        override fun cancelUpdate() { calls += "update" }
        override fun cancelCommandModel() { calls += "befehle" }
        override fun cancelPiiModel() { calls += "pii" }
        override fun cancelFlow(id: String) { calls += "flow:$id" }
    }

    private fun all(speech: SpeechState = SpeechState(jobs = listOf(job("1", "running"), job("2", "queued"), job("3", "done")), models = listOf(speechModel))) =
        RunningWork.collect(speech, listOf(batch), update, commandModel = 0.6, piiModel = null, flows = listOf(flow), actions = actions)

    @Test
    fun everythingThatRunsIsInOnePlace() {
        val work = all()
        assertEquals(
            listOf("speech:1", "speech:2", "speechmodel:large", "batch:b1", "update", "download:befehle", "flow:f1"),
            work.map { it.id },
            "fertige Transkription nicht dabei, alles Laufende schon",
        )
        assertNull(work.first { it.id == "speech:2" }.progress, "wartet: Ring ohne Zahl")
        assertEquals(1f / 3, work.first { it.id == "batch:b1" }.progress!!, 0.01f)
        assertEquals(0.5f, work.first { it.id == "flow:f1" }.progress!!, 0.01f)
        assertEquals("Handout schreiben", work.first { it.id == "flow:f1" }.detail)
        assertEquals("1 von 3 Dateien", work.first { it.id == "batch:b1" }.detail)
        assertEquals("Anhalten", work.first { it.id == "batch:b1" }.cancelLabel)
        work.forEach { it.cancel?.invoke() }
        assertEquals(listOf("speech:1", "speech:2", "model:large", "batch:b1", "update", "befehle", "flow:f1"), calls)
        assertTrue(RunningWork.collect(SpeechState(), emptyList(), Updates.State.Idle, null, null, emptyList()).isEmpty(), "nichts läuft: kein Knopf")
    }

    @Test
    fun finishedWorkLeadsToItsResult() {
        val before = all()
        val speechNow = SpeechState(jobs = listOf(job("1", "done", 1.0, transcript = "t9"), job("2", "error", error = "kaputt"), job("3", "done")))
        val now = RunningWork.collect(speechNow, listOf(batch.copy(state = BatchJob.DONE)), Updates.State.Idle, null, null, emptyList())
        val done = RunningWork.finished(before, now, speechNow, listOf(batch.copy(state = BatchJob.DONE)))
        assertEquals("transcript/t9", done.first { it.title == "Interview 1" }.route, "Öffnen führt zum Transkript")
        assertTrue(done.first { it.title == "Interview 2" }.failed, "Fehler wird als Fehler gemeldet")
        assertEquals("batches", done.first { it.title == "Hausarbeiten WS" }.route)
        assertTrue(done.none { it.title.startsWith("Version") }, "das Update fragt selbst")
        // A paused batch is not „fertig“.
        val paused = RunningWork.finished(before, now, speechNow, listOf(batch.copy(state = BatchJob.PAUSED)))
        assertTrue(paused.none { it.title == "Hausarbeiten WS" })
    }

    @Test
    fun theButtonOpensThePanel() = runSkikoComposeUiTest(Size(760f, 760f), Density(1f)) {
        val opened = mutableListOf<String>()
        setContent {
            LlmHubTheme(AppSettings()) {
                androidx.compose.material3.Surface(Modifier.fillMaxSize()) {
                    Box(Modifier.fillMaxSize()) {
                        RunningWorkButton(all(), onNavigate = { opened += it }, floating = true, modifier = Modifier.align(Alignment.BottomStart).padding(16.dp))
                    }
                }
            }
        }
        waitForIdle()
        onAllNodesWithContentDescription("7 laufende Arbeiten").onFirst().performClick()
        waitForIdle()
        assertTrue(onAllNodesWithText("Laufende Arbeiten").fetchSemanticsNodes().isNotEmpty(), "Liste offen")
        val out = File("build/apd23").apply { mkdirs() }
        val roots = onAllNodes(isRoot())
        ImageIO.write(roots[roots.fetchSemanticsNodes().size - 1].captureToImage().toAwtImage(), "png", File(out, "laufende-arbeiten.png"))
        ImageIO.write(roots[0].captureToImage().toAwtImage(), "png", File(out, "laufende-arbeiten-knopf.png"))
        onAllNodesWithContentDescription("Öffnen: Interview 1").onFirst().performClick()
        waitForIdle()
        assertEquals("transcripts", opened.single())
    }
}

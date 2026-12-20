package io.github.thepytales.llmhub

import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.toAwtImage
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SkikoComposeUiTest
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.test.runSkikoComposeUiTest
import androidx.compose.ui.unit.Density
import io.github.thepytales.llmhub.data.AppSettings
import io.github.thepytales.llmhub.ui.LlmHubTheme
import io.github.thepytales.llmhub.ui.VideoHub
import io.github.thepytales.llmhub.ui.VideoScreen
import io.github.thepytales.llmhub.ui.cameraMoment
import io.github.thepytales.llmhub.ui.laneName
import io.github.thepytales.llmhub.ui.zoomAround
import io.github.thepytales.llmhub.video.AudioClip
import io.github.thepytales.llmhub.video.CameraAngle
import io.github.thepytales.llmhub.video.LayerClip
import io.github.thepytales.llmhub.video.Media
import io.github.thepytales.llmhub.video.MultiCam
import io.github.thepytales.llmhub.video.VideoClip
import io.github.thepytales.llmhub.video.VideoEdit
import io.github.thepytales.llmhub.video.VideoProject
import java.io.File
import java.nio.file.Files
import java.util.concurrent.TimeUnit
import javax.imageio.ImageIO
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * APD-17b „Videoeditor übersichtlich“ („A mit B“): plain names of the tracks, zoom around the mouse, „Lücke schließen“,
 * the Mehrkamera-Ansicht; on the screen the rail at the left with its panels and the empty timeline. Pictures in
 * build/apd17b.
 */
@OptIn(ExperimentalTestApi::class)
class VideoFrameTest {
    private val base = Files.createTempDirectory("adeu-apd17b").toFile()
    private val out = File("build/apd17b").apply { mkdirs() }

    @AfterTest
    fun cleanUp() { base.deleteRecursively() }

    // ── Without a screen ───────────────────────────────────────────────────────────────────────────────

    @Test
    fun tracksHavePlainNames() {
        assertEquals(listOf("Text", "Video 2", "Video", "Ton", "Ton 2", "Untertitel"), listOf("T", "V2", "V1", "A1", "A2", "S").map { laneName(it) })
    }

    /** Strg+Mausrad keeps the second under the mouse where it is (before, the left edge stayed and the place ran off). */
    @Test
    fun zoomKeepsTheTimeUnderTheMouse() {
        val left = 118f
        val pps = 50f
        val scroll = 200f
        val x = 700f
        val before = (x - left + scroll) / pps
        val (z, s) = zoomAround(2f, scroll, pps, x, left, 1.5f)
        assertEquals(3f, z, 1e-4f)
        val after = (x - left + s) / (pps * z / 2f)
        assertEquals(before, after, 1e-3f)
        // Out to the whole timeline: never left of its start.
        val (z1, s1) = zoomAround(1.1f, 5f, pps, 130f, left, 0.5f)
        assertEquals(1f, z1)
        assertTrue(s1 >= 0f)
    }

    @Test
    fun rightClickClosesOneGap() {
        val p = VideoProject(
            title = "Lücken",
            clips = listOf(VideoClip(path = "/x/a.mp4", inSec = 0.0, outSec = 30.0)),
            layers = listOf(LayerClip(id = "l1", path = "/x/b.png", startSec = 2.0, outSec = 3.0, track = 2), LayerClip(id = "l2", path = "/x/c.png", startSec = 10.0, outSec = 2.0, track = 2), LayerClip(id = "l3", path = "/x/d.png", startSec = 20.0, outSec = 2.0, track = 2)),
            audio = listOf(AudioClip(id = "a1", path = "/x/m.mp3", startSec = 4.0, outSec = 3.0, track = 1)),
        )
        // Between l1 (2–5) and l2 (10–12): 5 s; l2 and l3 move left by it, l1 stays.
        assertEquals(5.0 to 10.0, VideoEdit.gapAt(p, "V2", 7.0))
        val q = VideoEdit.closeGap(p, "V2", 7.0)
        assertEquals(listOf(2.0, 5.0, 15.0), q.layers.map { it.startSec })
        // The gap before the first piece of a sound track, too; on a piece, after the last one and on V1: none.
        assertEquals(0.0 to 4.0, VideoEdit.gapAt(p, "A1", 1.0))
        assertEquals(0.0, VideoEdit.closeGap(p, "A1", 1.0).audio.single().startSec, 1e-9)
        assertNull(VideoEdit.gapAt(p, "V2", 3.0))
        assertNull(VideoEdit.gapAt(p, "V2", 25.0))
        assertNull(VideoEdit.gapAt(p, "V1", 1.0))
        // A locked track stays as it is.
        val locked = VideoEdit.setTrack(p, "V2") { it.copy(locked = true) }
        assertNull(VideoEdit.gapAt(locked, "V2", 7.0))
    }

    /** Two cameras 1.5 s apart: switching at 4 s splits the shot there; the second half shows camera 2 at the same moment. */
    @Test
    fun switchingTheCameraKeepsTheMoment() {
        val cams = listOf(CameraAngle("/x/cam1.mp4", 0.0), CameraAngle("/x/cam2.mp4", 1.5))
        val c = VideoClip(id = "c1", path = "/x/cam1.mp4", inSec = 10.0, outSec = 20.0, muted = true)
        val snd = AudioClip(id = "s1", path = "/x/cam1.mp4", startSec = 0.0, outSec = 0.0, track = 1, linkedTo = "c1")
        val p = VideoProject(title = "Interview", clips = listOf(c), audio = listOf(snd), cameras = cams)
        assertEquals(0 to 14.0, cameraMoment(p, 4.0)!!.let { it.first to it.second })
        val (q, id) = MultiCam.switchAt(p, 4.0, 1)!!
        assertEquals(2, q.clips.size)
        val second = q.clips.first { it.id == id }
        assertEquals("/x/cam2.mp4", second.path)
        // Main time 14 s is camera 2's 15.5 s.
        assertEquals(15.5, second.inSec, 1e-9)
        assertEquals(21.5, second.outSec, 1e-9)
        assertEquals(1, cameraMoment(q, 5.0)!!.first)
        assertEquals(15.0, cameraMoment(q, 5.0)!!.second, 1e-6)
        // The sound of the second piece still plays the main camera's 14 s at 4 s.
        val linked = q.audio.first { it.linkedTo == id }
        assertEquals(14.0, second.inSec + linked.linkOffset, 1e-9)
        // The same camera again, or no camera clip: nothing to do.
        assertNull(MultiCam.switchAt(q, 5.0, 1))
        assertNull(MultiCam.switchAt(VideoProject(title = "x", clips = listOf(VideoClip(path = "/x/a.mp4", inSec = 0.0, outSec = 5.0))), 1.0, 1))
    }

    // ── On the screen ──────────────────────────────────────────────────────────────────────────────────

    private val owner = object : androidx.lifecycle.LifecycleOwner {
        val registry = androidx.lifecycle.LifecycleRegistry.createUnsafe(this).apply { currentState = androidx.lifecycle.Lifecycle.State.RESUMED }
        override val lifecycle: androidx.lifecycle.Lifecycle get() = registry
    }

    private fun SkikoComposeUiTest.settle(rounds: Int = 8) {
        repeat(rounds) { Thread.sleep(80); mainClock.advanceTimeBy(300) }
        waitForIdle()
    }

    private fun SkikoComposeUiTest.editor(project: VideoProject) {
        mainClock.autoAdvance = false
        val c = AppContainer(android.content.Context(File(base, "files").apply { mkdirs() }, File(base, "cache").apply { mkdirs() }))
        c.appContext.getSharedPreferences("ui_state", 0).edit().putBoolean("videoSetupSeen", true).apply()
        VideoHub.store.save(project)
        setContent {
            androidx.compose.runtime.CompositionLocalProvider(androidx.lifecycle.compose.LocalLifecycleOwner provides owner) {
                LlmHubTheme(AppSettings()) {
                    androidx.compose.material3.Surface(color = androidx.compose.material3.MaterialTheme.colorScheme.background) { VideoScreen(c, onBack = {}) }
                }
            }
        }
        settle()
        onNodeWithText(project.title).performClick()
        settle(12)
    }

    /** Waits until the editor has saved (600 ms after a change, then on another thread) and [done] holds. */
    private fun SkikoComposeUiTest.untilSaved(done: () -> Boolean) {
        repeat(50) { if (done()) return; Thread.sleep(100); mainClock.advanceTimeBy(300) }
    }

    private fun SkikoComposeUiTest.shot(name: String) = ImageIO.write(onRoot().captureToImage().toAwtImage(), "png", File(out, "$name.png"))

    /** An empty project: the place of the video says „Video hierher ziehen“; Exportieren waits for a clip. */
    @Test
    fun emptyProjectShowsWhereTheVideoGoes() = runSkikoComposeUiTest(Size(1366f, 651f), Density(1.5f)) {
        editor(VideoProject(title = "Neues Projekt"))
        onNodeWithTag("video.timeline.empty", useUnmergedTree = true).fetchSemanticsNode()
        assertTrue(onAllNodesWithText("Video hierher ziehen").fetchSemanticsNodes().isNotEmpty())
        val export = onAllNodesWithText("Exportieren").fetchSemanticsNodes()
        assertTrue(export.isNotEmpty(), "Exportieren im Kopf")
        shot("leeres-projekt")
    }

    /**
     * The rail (Clipchamp-like): Text opens its panel, a click on *Bauchbinde* puts one at the playhead; Text again folds
     * the panel in. The heads of the tracks name them in plain words.
     */
    @Test
    fun railOpensPanelsAndAddsText() = runSkikoComposeUiTest(Size(1500f, 950f), Density(1f)) {
        val p = VideoProject(title = "Leiste links", clips = listOf(VideoClip(path = File(base, "fehlt.mp4").absolutePath, inSec = 0.0, outSec = 30.0)))
        editor(p)
        listOf("media", "text", "titles", "sound", "subs", "privacy").forEach { onNodeWithTag("video.rail.$it", useUnmergedTree = true).fetchSemanticsNode() }
        onNodeWithTag("video.rail.titles", useUnmergedTree = true).performClick()
        settle(4)
        assertTrue(onAllNodesWithText("Text und Formen").fetchSemanticsNodes().isNotEmpty(), "Panel Text offen")
        shot("leiste-text")
        onAllNodesWithText("Bauchbinde")[0].performClick()
        settle(4)
        untilSaved { VideoHub.store.get(p.id)!!.overlays.size == 1 }
        assertEquals("bauchbinde", VideoHub.store.get(p.id)!!.overlays.single().style)
        onNodeWithTag("video.rail.titles", useUnmergedTree = true).performClick()
        settle(4)
        assertTrue(onAllNodesWithText("Text und Formen").fetchSemanticsNodes().isEmpty(), "Panel eingeklappt")
        // Ton and Datenschutz open their panels.
        onNodeWithTag("video.rail.sound", useUnmergedTree = true).performClick()
        settle(4)
        assertTrue(onAllNodesWithText("Rauschen mindern").fetchSemanticsNodes().isNotEmpty(), "Panel Ton")
        onNodeWithTag("video.rail.privacy", useUnmergedTree = true).performClick()
        settle(4)
        assertTrue(onAllNodesWithText("Namen im Ton schützen …").fetchSemanticsNodes().isNotEmpty(), "Panel Datenschutz")
        // Lock, mute and hide in plain words (shown on hover, always reachable).
        assertTrue(onAllNodesWithContentDescription("Spur Video sperren").fetchSemanticsNodes().isNotEmpty())
    }

    /** APD-17b, AP-129 e: a highlight is grabbed and dragged on the preview; the drag is one step of the history. */
    @Test
    fun calloutIsDraggedInThePreview() = runSkikoComposeUiTest(Size(1500f, 950f), Density(1f)) {
        val o = io.github.thepytales.llmhub.video.Callouts.create(io.github.thepytales.llmhub.video.Callouts.CIRCLE, 0.0)
        val p = VideoProject(title = "Hervorhebung ziehen", clips = listOf(VideoClip(path = File(base, "fehlt.mp4").absolutePath, inSec = 0.0, outSec = 30.0)), overlays = listOf(o))
        editor(p)
        val node = onNodeWithTag("video.callout.${o.id}", useUnmergedTree = true)
        node.performTouchInput { down(center); moveBy(androidx.compose.ui.geometry.Offset(40f, 0f)); moveBy(androidx.compose.ui.geometry.Offset(60f, -40f)); up() }
        settle(6)
        untilSaved { VideoHub.store.get(p.id)!!.overlays.single().x > 0.55f }
        val moved = VideoHub.store.get(p.id)!!.overlays.single()
        assertTrue(moved.x > 0.55f, "nach rechts gezogen: ${moved.x}")
        assertTrue(moved.y < 0.45f, "nach oben gezogen: ${moved.y}")
        // The picture of the circle is drawn in the background.
        repeat(20) { Thread.sleep(100); mainClock.advanceTimeBy(100) }
        settle(4)
        shot("hervorhebung-ziehen")
        // One Strg+Z puts it back.
        onRoot().performKeyInput { keyDown(Key.CtrlLeft); pressKey(Key.Z); keyUp(Key.CtrlLeft) }
        settle(6)
        untilSaved { kotlin.math.abs(VideoHub.store.get(p.id)!!.overlays.single().x - 0.5f) < 0.001f }
        assertEquals(0.5f, VideoHub.store.get(p.id)!!.overlays.single().x, 0.001f)
    }

    private fun ffmpeg(): String? = Media.ffmpeg()?.takeIf { runCatching { ProcessBuilder(it, "-version").start().waitFor(10, TimeUnit.SECONDS) }.getOrNull() == true }

    private fun source(name: String, pattern: String): File {
        val f = File(base, name)
        ProcessBuilder(
            ffmpeg(), "-nostdin", "-hide_banner", "-loglevel", "error", "-y",
            "-f", "lavfi", "-i", "$pattern=size=320x180:rate=25:duration=12",
            "-c:v", "libx264", "-preset", "ultrafast", "-pix_fmt", "yuv420p", f.absolutePath,
        ).redirectErrorStream(true).start().waitFor(60, TimeUnit.SECONDS)
        return f
    }

    /** The Mehrkamera-Ansicht: both cameras under the preview; key 2 shows camera 2 from the playhead on. */
    @Test
    fun cameraViewSwitchesWithItsKey() {
        ffmpeg() ?: return
        val a = source("kamera1.mp4", "testsrc2")
        val b = source("kamera2.mp4", "smptebars")
        val p = VideoEdit.withPool(
            VideoProject(
                title = "Interview zwei Kameras",
                clips = listOf(VideoClip(path = a.absolutePath, inSec = 0.0, outSec = 10.0)),
                cameras = listOf(CameraAngle(a.absolutePath, 0.0), CameraAngle(b.absolutePath, 0.5)),
            ),
        )
        runSkikoComposeUiTest(Size(1920f, 970f), Density(1.25f)) {
            editor(p)
            onNodeWithTag("video.cameras", useUnmergedTree = true).fetchSemanticsNode()
            assertTrue(onAllNodesWithText("Kamera 2", substring = true).fetchSemanticsNodes().isNotEmpty())
            repeat(50) { onRoot().performKeyInput { pressKey(Key.DirectionRight) } }
            settle(4)
            onRoot().performKeyInput { pressKey(Key.Two) }
            settle(10)
            untilSaved { VideoHub.store.get(p.id)!!.clips.size == 2 }
            val now = VideoHub.store.get(p.id)!!
            assertEquals(listOf(a.absolutePath, b.absolutePath), now.clips.map { it.path }, "ab dem Abspielkopf Kamera 2")
            assertEquals(2.5, now.clips[1].inSec, 0.05)
            assertFalse(onAllNodesWithTag("video.cameras", useUnmergedTree = true).fetchSemanticsNodes().isEmpty())
            shot("mehrkamera")
        }
        assertNotNull(base)
    }
}

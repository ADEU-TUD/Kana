package io.github.thepytales.llmhub

import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.graphics.toAwtImage
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import io.github.thepytales.llmhub.ui.LORA_BLEND_MS
import io.github.thepytales.llmhub.ui.LoraAction
import io.github.thepytales.llmhub.ui.LoraColors
import io.github.thepytales.llmhub.ui.LoraDirector
import io.github.thepytales.llmhub.ui.LoraFrame
import io.github.thepytales.llmhub.ui.WORKING_SEQUENCE
import io.github.thepytales.llmhub.ui.HOME_SEQUENCE
import io.github.thepytales.llmhub.ui.LORA_TAP_REACTIONS
import io.github.thepytales.llmhub.ui.LORA_MOODS
import io.github.thepytales.llmhub.ui.LORA_GESTURES
import io.github.thepytales.llmhub.ui.LORA_AIR
import io.github.thepytales.llmhub.ui.LoraRest
import io.github.thepytales.llmhub.ui.POINT_HAND
import io.github.thepytales.llmhub.ui.POINT_REST
import io.github.thepytales.llmhub.ui.TRANSITIONS
import io.github.thepytales.llmhub.ui.bridge
import io.github.thepytales.llmhub.ui.loraArc
import io.github.thepytales.llmhub.ui.loraHandOnStage
import io.github.thepytales.llmhub.ui.loraShadow
import io.github.thepytales.llmhub.ui.loraWay
import io.github.thepytales.llmhub.ui.pointingSpot
import io.github.thepytales.llmhub.ui.restAfter
import io.github.thepytales.llmhub.ui.restBefore
import io.github.thepytales.llmhub.ui.LoraPose
import io.github.thepytales.llmhub.ui.SEAMLESS_ACTIONS
import io.github.thepytales.llmhub.ui.gesturePose
import io.github.thepytales.llmhub.ui.loraPose
import io.github.thepytales.llmhub.ui.track
import io.github.thepytales.llmhub.ui.springs
import io.github.thepytales.llmhub.ui.Jump
import io.github.thepytales.llmhub.ui.drawLora
import io.github.thepytales.llmhub.ui.loraHint
import java.awt.image.BufferedImage
import java.io.File
import javax.imageio.ImageIO
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** Kana, the mascot: the director plays every activity, follows hints, and every moment draws inside the canvas. */
class LoraFigureTest {
    private val light = LoraColors(
        body = Color(0xFF5B4FE9), visor = Color.White, eye = Color(0xFF1B1B1F), line = Color(0xFF5F6368),
        prop = Color(0xFF0B7FAB), spark = Color(0xFFFFB300), blush = Color(0xFFFF8FA3), shadow = Color(0x1F000000),
    )
    private val dark = LoraColors(
        body = Color(0xFF7B70FF), visor = Color(0xFF1C1B1F), eye = Color(0xFFE6E1E5), line = Color(0xFFC4C7C5),
        prop = Color(0xFF7FD0F0), spark = Color(0xFFFFB300), blush = Color(0xFFFF8FA3), shadow = Color(0x33FFFFFF),
    )

    private fun director(sequence: List<LoraAction> = WORKING_SEQUENCE, start: LoraAction = sequence.first(), dwell: Long = 1500) =
        LoraDirector(sequence, start, dwell)

    /** Runs the director frame by frame (every 16 ms) and returns the action at each step. */
    private fun LoraDirector.run(fromMs: Long, toMs: Long): List<Pair<Long, LoraFrame>> =
        (fromMs..toMs step 16).map { it to frame(it) }

    @Test
    fun cyclesThroughAllWorkingActions() {
        val d = director()
        assertEquals(LoraAction.WALK, d.frame(0).action, "beginnt mit dem Laufen")
        val total = WORKING_SEQUENCE.sumOf { it.periodMs }
        val seen = d.run(0, total + 100).map { it.second.action }
        assertEquals(WORKING_SEQUENCE.toSet(), seen.toSet(), "jede Aktion kommt vor")
        // In the order of the sequence, each once per round.
        assertEquals(WORKING_SEQUENCE, seen.distinctConsecutive().take(WORKING_SEQUENCE.size), "Reihenfolge")
        // The home sequence starts with the greeting.
        assertEquals(LoraAction.WAVE, director(HOME_SEQUENCE, LoraAction.WAVE).frame(0).action, "Startseite winkt zuerst")
    }

    @Test
    fun freshHintSwitchesAfterDwellThenComesPeriodically() {
        val d = director(dwell = 1500)
        d.frame(0)
        d.frame(500)
        d.hint(listOf(LoraAction.SEARCH, LoraAction.TELESCOPE), every = 3)
        assertEquals(LoraAction.WALK, d.frame(1400).action, "vor der Mindestdauer bleibt die Aktion")
        assertEquals(LoraAction.SEARCH, d.frame(1520).action, "danach kommt der Hinweis sofort")
        // Then every third round one of the hinted actions, the two in turn.
        val rounds = d.run(1520, 1520 + 40_000).map { it.second.action }.distinctConsecutive()
        val hinted = rounds.withIndex().filter { it.value == LoraAction.SEARCH || it.value == LoraAction.TELESCOPE }
        assertTrue(hinted.size >= 3, "Hinweis kommt wieder: $rounds")
        assertTrue(rounds.any { it == LoraAction.TELESCOPE }, "beide Hinweise abwechselnd: $rounds")
        assertTrue(rounds.any { it !in setOf(LoraAction.SEARCH, LoraAction.TELESCOPE) }, "dazwischen die übrigen Aktionen")
        hinted.zipWithNext().forEach { (a, b) -> assertTrue(b.index - a.index <= 3, "höchstens drei Runden Abstand: $rounds") }
        // A hint that matches the current action does not cut it short.
        val e = director(dwell = 100)
        e.frame(0)
        e.hint(listOf(LoraAction.WALK))
        assertEquals(LoraAction.WALK, e.frame(2000).action, "passende Aktion läuft weiter")
        assertEquals(2000L, e.frame(2000).elapsedMs, "nicht neu gestartet")
    }

    @Test
    fun playSwitchesAtOnceAndBlends() {
        val d = director(HOME_SEQUENCE, LoraAction.LOOK)
        d.frame(0)
        d.frame(1000)
        d.play(LoraAction.EUREKA)
        val first = d.frame(1000)
        assertEquals(LoraAction.EUREKA, first.action, "sofort umgeschaltet")
        assertEquals(LoraAction.LOOK, first.previous, "blendet aus der vorigen Aktion")
        assertEquals(0f, first.blend, "Überblendung beginnt")
        val mid = d.frame(1000 + LORA_BLEND_MS / 2)
        assertTrue(mid.blend in 0.4f..0.6f, "halb übergeblendet: ${mid.blend}")
        val done = d.frame(1000 + LORA_BLEND_MS)
        assertEquals(1f, done.blend, "fertig übergeblendet")
        assertNull(done.previous, "keine vorige Aktion mehr")
        // After the action, the sequence goes on.
        val after = d.frame(1000 + LoraAction.EUREKA.periodMs + 20)
        assertTrue(after.action != LoraAction.EUREKA, "danach geht der Ablauf weiter")
    }

    @Test
    fun singleHintEveryRoundRepeats() {
        val d = director(HOME_SEQUENCE, LoraAction.LOOK, dwell = 600)
        d.frame(0)
        d.hint(listOf(LoraAction.SLEEP), every = 1)
        val actions = d.run(0, 40_000).filter { it.first >= 700 }.map { it.second.action }
        // She dozes off first (APD-21), then sleeps through.
        assertEquals(listOf(LoraAction.DOZE_OFF, LoraAction.SLEEP), actions.distinctConsecutive(), "nickt ein und schläft durch")
        // Waking up: without the hint the sequence comes back, after she has woken up.
        d.hint(emptyList())
        val later = d.run(40_016, 60_000).map { it.second.action }.distinctConsecutive()
        assertEquals(LoraAction.WAKE, later.first { it != LoraAction.SLEEP }, "wacht zuerst auf")
        assertTrue(later.any { it !in setOf(LoraAction.SLEEP, LoraAction.WAKE) }, "wacht wieder auf")
    }

    @Test
    fun dozingRulesAndChains() {
        // A sleep that is played starts with dozing off; anything played while she dozes starts with waking up.
        val d = director(HOME_SEQUENCE, LoraAction.LOOK)
        d.frame(0)
        d.play(LoraAction.SLEEP)
        assertEquals(LoraAction.DOZE_OFF, d.frame(16).action, "nickt erst ein")
        assertEquals(LoraAction.SLEEP, d.frame(16 + LoraAction.DOZE_OFF.periodMs + 16).action, "dann döst sie")
        d.play(LoraAction.WAVE)
        val wake = d.frame(LoraAction.DOZE_OFF.periodMs + 100)
        assertEquals(LoraAction.WAKE, wake.action, "wacht zuerst auf")
        assertEquals(LoraAction.WAVE, d.frame(LoraAction.DOZE_OFF.periodMs + 100 + LoraAction.WAKE.periodMs + 16).action, "winkt danach")
        // A chain plays one after the other and the later ones join on without a blend.
        val e = director(HOME_SEQUENCE, LoraAction.LOOK)
        e.frame(0)
        e.play(LoraAction.EUREKA, LoraAction.POINT, LoraAction.NOD)
        var t = 16L
        assertEquals(LoraAction.EUREKA, e.frame(t).action)
        t += LoraAction.EUREKA.periodMs
        val point = e.frame(t)
        assertEquals(LoraAction.POINT, point.action, "dann zeigt sie")
        assertTrue(point.joined, "schließt an")
        t += LoraAction.POINT.periodMs
        assertEquals(LoraAction.NOD, e.frame(t).action, "dann nickt sie")
        assertTrue(e.frame(t + LoraAction.NOD.periodMs).action in HOME_SEQUENCE, "danach der Ablauf")
    }

    @Test
    fun gesturesMeetInTheRestPose() {
        // Every seamless action starts in the rest pose it is listed with and ends in its other one (APD-21): standing,
        // dozing, and since stage 2 hovering, pointing and carrying in the air.
        fun close(a: LoraPose, b: LoraPose, what: String) {
            val tol = 0.05f
            listOf(
                a.hop to b.hop, a.tilt to b.tilt, a.sway to b.sway, a.turn to b.turn, a.lookX to b.lookX, a.lookY to b.lookY,
                a.armL to b.armL, a.armR to b.armR, a.squash to b.squash, a.glow to b.glow, a.reachRW to b.reachRW, a.legs to b.legs,
            ).forEachIndexed { i, (x, y) -> assertTrue(kotlin.math.abs(x - y) <= tol * maxOf(1f, kotlin.math.abs(y)), "$what: Wert $i ist $x statt $y") }
        }
        for (a in SEAMLESS_ACTIONS) {
            val start = restBefore(a).pose
            val end = restAfter(a).pose
            close(gesturePose(a, 0f)!!, start, "$a am Anfang")
            close(gesturePose(a, a.periodMs.toFloat())!!, end, "$a am Ende")
            assertEquals(gesturePose(a, 0.25f * a.periodMs), loraPose(a, 0.25f, 3f), "$a kommt aus den Schlüsselbildern")
        }
        assertEquals(null, gesturePose(LoraAction.READ, 100f), "die übrigen Aktionen wie bisher")
    }

    @Test
    fun inTheAirEveryMoveStartsWhereTheLastEnded() {
        // The director puts the missing movements between two rest poses (APD-21, stage 2).
        assertEquals(listOf(LoraAction.TAKE_OFF, LoraAction.POINT_ON), bridge(LoraRest.STAND, LoraRest.POINT))
        assertEquals(listOf(LoraAction.POINT_OFF, LoraAction.FLY_HOME), bridge(LoraRest.POINT, LoraRest.STAND))
        assertEquals(listOf(LoraAction.BRING, LoraAction.FLY_HOME, LoraAction.DOZE_OFF), bridge(LoraRest.CARRY, LoraRest.ASLEEP))
        assertEquals(emptyList(), bridge(LoraRest.HOVER, LoraRest.HOVER))
        for (a in TRANSITIONS) assertTrue(restBefore(a) != restAfter(a), "$a führt von einer Ruhelage in eine andere")
        val d = director(HOME_SEQUENCE, LoraAction.LOOK)
        d.frame(0)
        d.play(LoraAction.POINTING)
        var t = 16L
        val seen = ArrayList<LoraAction>()
        while (t < 20_000) { seen += d.frame(t).action; t += 16 }
        val order = seen.distinctConsecutive()
        assertEquals(listOf(LoraAction.TAKE_OFF, LoraAction.POINT_ON, LoraAction.POINTING, LoraAction.POINT_OFF, LoraAction.FLY_HOME), order.take(5), "hin, zeigen, zurück")
        // Each one began in the rest pose the one before ended in.
        order.zipWithNext().forEach { (a, b) -> assertEquals(restAfter(a), restBefore(b), "$a → $b") }
        // In the air she does not nod off.
        val e = director(HOME_SEQUENCE, LoraAction.LOOK)
        e.frame(0)
        e.play(LoraAction.CARRY)
        e.frame(16)
        e.play(LoraAction.SLEEP)
        assertEquals(LoraAction.TAKE_OFF, e.frame(32).action, "bleibt wach")
        // Ways: from the start to the goal; no shadow while hovering.
        for (a in listOf(LoraAction.TAKE_OFF, LoraAction.FLIGHT, LoraAction.FLY_HOME, LoraAction.FLY_TO_POINT, LoraAction.BRING)) {
            assertEquals(0f, loraWay(a, 0f)!!, 1e-4f)
            assertEquals(1f, loraWay(a, a.periodMs.toFloat())!!, 1e-3f, "$a kommt an")
            assertEquals(0f, loraArc(a, a.periodMs.toFloat()), 1e-3f)
        }
        assertNull(loraWay(LoraAction.POINTING, 100f))
        assertEquals(0f, loraShadow(LoraAction.HOVER, 500f))
        assertEquals(1f, loraShadow(LoraAction.FLY_HOME, 1500f), 1e-4f)
    }

    @Test
    fun pointingPutsTheHandOnThePlace() {
        val unit = 2f
        val hand = loraHandOnStage(POINT_REST, POINT_HAND)
        // Room on the left: she hovers there and faces right, her hand at the middle of the left edge.
        val place = androidx.compose.ui.geometry.Rect(400f, 300f, 600f, 340f)
        val (ground, mirror) = pointingSpot(place, unit, 4f, 1200f)
        assertTrue(!mirror)
        assertEquals(396f, ground.x + hand.x * unit, 0.01f)
        assertEquals(320f, ground.y + hand.y * unit, 0.01f)
        // At the left edge of the screen: on the right of it, facing left.
        val atEdge = androidx.compose.ui.geometry.Rect(0f, 100f, 260f, 140f)
        val (g2, m2) = pointingSpot(atEdge, unit, 4f, 1200f)
        assertTrue(m2)
        assertEquals(264f, g2.x - hand.x * unit, 0.01f)
    }

    @Test
    fun keyframeTracks() {
        val k = track("0 0, 100 1 lin, 300 -1 out")
        assertEquals(0f, k(-5f))
        assertEquals(0.5f, k(50f), 1e-4f)
        assertEquals(1f, k(100f), 1e-4f)
        assertEquals(-1f, k(1000f))
        // Squash around a jump: down before taking off, up in the air, back to rest at the end.
        val sq = springs(listOf(Jump(200f, 4f, 300f)))
        assertEquals(1f, sq(0f))
        assertTrue(sq(175f) < 0.95f, "in die Knie")
        assertTrue(sq(350f) > 1f, "gestreckt in der Luft")
        assertEquals(1f, sq(2000f), 1e-4f)
    }

    @Test
    fun hintsForTools() {
        assertEquals(listOf(LoraAction.SEARCH, LoraAction.RADAR, LoraAction.TELESCOPE, LoraAction.BINOCULARS), loraHint("web_search", false))
        assertEquals(listOf(LoraAction.BOOKS, LoraAction.CARDS, LoraAction.SHELF, LoraAction.READ, LoraAction.LOOKOUT), loraHint("search_literature", false))
        assertEquals(listOf(LoraAction.HIGHLIGHT, LoraAction.READ), loraHint("read_document", false))
        assertEquals(listOf(LoraAction.READ, LoraAction.MICROSCOPE), loraHint("read_file", false))
        assertEquals(listOf(LoraAction.FLASK, LoraAction.ABACUS, LoraAction.CHART), loraHint("run_javascript", false))
        assertEquals(listOf(LoraAction.TYPE, LoraAction.NOTES, LoraAction.SLIDES), loraHint("create_document", false))
        assertEquals(listOf(LoraAction.MAIL, LoraAction.PLANE), loraHint("create_email_draft", false))
        assertEquals(listOf(LoraAction.CALENDAR), loraHint("create_calendar_event", false))
        assertEquals(listOf(LoraAction.SHEET, LoraAction.TYPE), loraHint("set_excel_cells", false))
        assertEquals(listOf(LoraAction.STAMP, LoraAction.STAPLER), loraHint("fill_pdf", false))
        assertEquals(listOf(LoraAction.LOOKOUT, LoraAction.DIG, LoraAction.NET, LoraAction.SEARCH), loraHint("search_knowledge", false))
        assertEquals(listOf(LoraAction.HEADPHONES, LoraAction.NOTES), loraHint("transcribe_local_file", false))
        assertEquals(listOf(LoraAction.CHART), loraHint("create_chart", false))
        assertEquals(listOf(LoraAction.THINK, LoraAction.PUZZLE, LoraAction.EUREKA), loraHint(null, true))
        assertEquals(emptyList(), loraHint(null, false))
        assertEquals(emptyList(), loraHint("unbekanntes_werkzeug", false))
        // Every action shows up somewhere: while working, on the start page or as a reaction to a tap.
        val used = WORKING_SEQUENCE + HOME_SEQUENCE + LORA_TAP_REACTIONS + LORA_MOODS + LORA_GESTURES + LORA_AIR + LoraAction.SLEEP
        assertEquals(LoraAction.entries.toSet(), used.toSet(), "ungenutzte Aktionen")
    }

    @Test
    fun drawsInsideTheCanvasAtEveryMoment() {
        // Card size (110 × 77 dp at density 3) and the size in the voice mode. Every frame is drawn on its own canvas,
        // so they are checked on all cores at once (AP-132: one after the other this took a minute).
        val frames = ArrayList<Triple<LoraFrame, Long, Pair<Int, Int>>>()
        val labels = ArrayList<String>()
        for ((w, h) in listOf(330 to 231, 570 to 399)) {
            for (action in LoraAction.entries) {
                var t = 0L
                while (t <= action.periodMs) {
                    frames += Triple(LoraFrame(action, t / action.periodMs.toFloat(), t, null, 1f), 7_000 + t, w to h)
                    labels += "$action bei $t ms ($w×$h)"
                    t += 90
                }
                // Moving in from every other action (half blended), early and late in the round. The director never blends
                // between the air and the ground: there the movements between the rest poses come first (APD-21, stage 2).
                for (other in LoraAction.entries) {
                    val airy = restAfter(other) !in GROUND || restBefore(action) !in GROUND
                    if (airy && restAfter(other) != restBefore(action)) continue
                    for (phase in listOf(0.05f, 0.5f)) {
                        frames += Triple(LoraFrame(action, phase, (phase * action.periodMs).toLong(), other, 0.5f), 3_300L, w to h)
                        labels += "$other → $action ($w×$h)"
                    }
                }
            }
        }
        frames.indices.toList().parallelStream().forEach { i ->
            val (frame, time, size) = frames[i]
            check(render(frame, time, size.first, size.second, light), labels[i])
        }
        sheet(light, "build/lora.png")
        sheet(dark, "build/lora-dark.png")
    }

    private val GROUND = setOf(LoraRest.STAND, LoraRest.ASLEEP)

    /** Some of Kana is painted, nothing touches the border of the canvas. */
    private fun check(img: BufferedImage, what: String) {
        var painted = 0
        for (x in 0 until img.width step 3) for (y in 0 until img.height step 3) if ((img.getRGB(x, y) ushr 24) != 0) painted++
        assertTrue(painted > 100, "Kana gezeichnet: $what")
        for (x in 0 until img.width) for (y in listOf(0, img.height - 1)) assertTrue((img.getRGB(x, y) ushr 24) == 0, "bleibt im Bild (oben/unten): $what")
        for (y in 0 until img.height) for (x in listOf(0, img.width - 1)) assertTrue((img.getRGB(x, y) ushr 24) == 0, "bleibt im Bild (links/rechts): $what")
    }

    /** A contact sheet to look at: each action a row, seven moments of its round (plus a blend at the start). */
    private fun sheet(colors: LoraColors, path: String) {
        val w = 330
        val h = 231
        val cols = 8
        val actions = LoraAction.entries
        val img = BufferedImage(w * cols, h * actions.size, BufferedImage.TYPE_INT_ARGB)
        val g = img.createGraphics()
        g.color = if (colors == dark) java.awt.Color(0x1C, 0x1B, 0x1F) else java.awt.Color.WHITE
        g.fillRect(0, 0, img.width, img.height)
        actions.forEachIndexed { row, action ->
            val prev = actions[(row + actions.size - 1) % actions.size]
            g.drawImage(render(LoraFrame(action, 0.03f, 150, prev, 0.4f), 2_150, w, h, colors), 0, row * h, null)
            listOf(0.08f, 0.22f, 0.38f, 0.52f, 0.66f, 0.8f, 0.94f).forEachIndexed { i, phase ->
                val t = (phase * action.periodMs).toLong()
                g.drawImage(render(LoraFrame(action, phase, t, null, 1f), 2_000 + t, w, h, colors), (i + 1) * w, row * h, null)
            }
            g.color = java.awt.Color.GRAY
            g.drawString(action.name, 6, row * h + 14)
        }
        g.dispose()
        File(path).parentFile?.mkdirs()
        ImageIO.write(img, "png", File(path))
    }

    private fun render(frame: LoraFrame, timeMs: Long, w: Int, h: Int, colors: LoraColors = light): BufferedImage {
        val bitmap = ImageBitmap(w, h)
        CanvasDrawScope().draw(Density(3f), LayoutDirection.Ltr, Canvas(bitmap), Size(w.toFloat(), h.toFloat())) { drawLora(frame, timeMs, colors) }
        return bitmap.toAwtImage()
    }

    private fun <T> List<T>.distinctConsecutive(): List<T> = fold(mutableListOf()) { out, x -> if (out.lastOrNull() != x) out.add(x); out }
}

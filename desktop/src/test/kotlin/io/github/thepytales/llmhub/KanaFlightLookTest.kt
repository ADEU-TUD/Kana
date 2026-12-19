package io.github.thepytales.llmhub

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.inset
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.toAwtImage
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import io.github.thepytales.llmhub.ui.CARRY_REST
import io.github.thepytales.llmhub.ui.FlightLeg
import io.github.thepytales.llmhub.ui.HOVER_REST
import io.github.thepytales.llmhub.ui.LORA_ASPECT
import io.github.thepytales.llmhub.ui.LoraAction
import io.github.thepytales.llmhub.ui.LoraColors
import io.github.thepytales.llmhub.ui.LoraFrame
import io.github.thepytales.llmhub.ui.POINTING_TAPS
import io.github.thepytales.llmhub.ui.TAP_MARKS
import io.github.thepytales.llmhub.ui.arcFor
import io.github.thepytales.llmhub.ui.at
import io.github.thepytales.llmhub.ui.carrySpot
import io.github.thepytales.llmhub.ui.drawFlightShot
import io.github.thepytales.llmhub.ui.drawLora
import io.github.thepytales.llmhub.ui.faded
import io.github.thepytales.llmhub.ui.loraWay
import io.github.thepytales.llmhub.ui.pointingSpot
import java.awt.image.BufferedImage
import java.io.File
import javax.imageio.ImageIO
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * Kana in der Luft (APD-21, Stufe 2) in einer nachgebauten Oberfläche: Seitenleiste, Inhalt, Eingabefeld und Kanas
 * Bereich rechts. Vier Szenen – Leuchtrahmen, Tour mit zwei Schritten, Frage an den Chat, reduzierte Bewegung – und
 * zum Vergleich der Flug von vorher (bis APD-21 Stufe 1). Schreibt Filmstreifen nach build/apd21/; mit der
 * Umgebungsvariable KANA_FILM=1 zusätzlich jedes Bild (30 je Sekunde) für ein Video der Vergleichsseite.
 */
class KanaFlightLookTest {
    private val light = LoraColors(
        body = Color(0xFF5B4FE9), visor = Color.White, eye = Color(0xFF1B1B1F), line = Color(0xFF5F6368),
        prop = Color(0xFF0B7FAB), spark = Color(0xFFFFB300), blush = Color(0xFFFF8FA3), shadow = Color(0x1F000000),
    )
    private val density = 1.5f
    private val wDp = 720f
    private val hDp = 427f
    private fun dp(v: Float) = v * density
    private val unit = dp(60f) / 80f

    // The mock app, in px.
    private val origin = Offset(dp(526f), dp(60f))
    private val panelGround = origin + Offset(0f, dp(18.4f))
    private val entry = Rect(dp(12f), dp(212f), dp(188f), dp(248f))
    private val toolbarButton = Rect(dp(262f), dp(84f), dp(352f), dp(116f))
    private val card = Rect(dp(236f), dp(214f), dp(452f), dp(300f))
    private val composer = Rect(dp(224f), dp(362f), dp(456f), dp(402f))

    /** One step of a scene: a leg of the flight for [ms], with the glowing place and when Kana taps on it. */
    private class Step(val leg: FlightLeg?, val ms: Float, val glow: Rect? = null, val taps: List<Float> = emptyList(), val away: Boolean = true, val landed: Float? = null)

    /** A scene built leg by leg, like ui/LoraFlight does in the app. */
    private inner class Scene {
        val steps = ArrayList<Step>()
        var here = panelGround
        var mirror = false

        fun still(ms: Float, glow: Rect? = null, away: Boolean = false) { steps += Step(null, ms, glow, away = away) }

        fun go(action: LoraAction, ms: Float = action.periodMs.toFloat(), to: Offset = here, mirror: Boolean = this.mirror, glow: Rect? = null,
               taps: List<Float> = emptyList(), fadeIn: Float = 0f, fadeOut: Float = 0f, away: Boolean = true, landed: Float? = null) {
            val arc = if (loraWay(action, 0f) != null) arcFor(here, to, dp(90f)) else 0f
            steps += Step(FlightLeg(action, ms, here, { to }, mirror, arc, fadeIn, fadeOut), ms, glow, taps, away, landed)
            here = to
            this.mirror = mirror
        }

        val length get() = steps.sumOf { it.ms.toDouble() }.toFloat()
    }

    /** Spot measures its place with the glowing frame around it (6 dp), so Kana's hand rests on the frame. */
    private fun aim(place: Rect) = pointingSpot(place.inflate(dp(6f)), unit, dp(2f), dp(wDp))

    /** Leuchtrahmen: Kana flies to the entry of the side menu, taps on it, points while it glows and flies home. */
    private fun spotlightScene() = Scene().apply {
        still(400f)
        val (spot, m) = aim(entry)
        go(LoraAction.FLY_TO_POINT, to = spot, mirror = m, glow = entry)
        go(LoraAction.TAP, glow = entry, taps = TAP_MARKS)
        go(LoraAction.POINTING, 2350f, glow = entry)
        go(LoraAction.POINT_OFF)
        go(LoraAction.FLY_HOME, to = panelGround, mirror = panelGround.x < here.x)
        still(600f)
    }

    /** Tour: two steps; at „Weiter“ she flies on from the first place to the next. */
    private fun tourScene() = Scene().apply {
        still(400f)
        val (a, ma) = aim(toolbarButton)
        go(LoraAction.TAKE_OFF, to = a, mirror = a.x < here.x, glow = toolbarButton)
        go(LoraAction.POINT_ON, mirror = ma, glow = toolbarButton)
        go(LoraAction.TAP, glow = toolbarButton, taps = TAP_MARKS)
        go(LoraAction.POINTING, 1800f, glow = toolbarButton)
        val (b, mb) = aim(card)
        go(LoraAction.POINT_OFF, glow = card)
        go(LoraAction.FLIGHT, to = b, mirror = b.x < here.x, glow = card)
        go(LoraAction.POINT_ON, mirror = mb, glow = card)
        go(LoraAction.TAP, glow = card, taps = TAP_MARKS)
        go(LoraAction.POINTING, 6200f, glow = card, taps = POINTING_TAPS)
        go(LoraAction.POINT_OFF)
        go(LoraAction.FLY_HOME, to = panelGround, mirror = panelGround.x < here.x)
        still(600f)
    }

    /** Frage an den Chat: she takes the question in both hands, carries it to the input field and lets go there. */
    private fun chatScene() = Scene().apply {
        still(400f)
        here = panelGround + Offset(0f, HOVER_REST.hop * unit)
        go(LoraAction.GRAB)
        val drop = carrySpot(composer.center, unit)
        go(LoraAction.BRING, to = drop, mirror = drop.x < here.x, landed = 620f)
        go(LoraAction.FLY_HOME, to = panelGround, mirror = panelGround.x < here.x)
        still(600f)
    }

    /** Reduzierte Bewegung: no flight; she fades in beside the place, points and fades out; her panel keeps its Kana. */
    private fun calmScene() = Scene().apply {
        still(400f)
        val (spot, m) = aim(entry)
        here = spot
        go(LoraAction.POINTING, 4100f, mirror = m, glow = entry, fadeIn = 220f, away = false)
        go(LoraAction.POINTING, 220f, glow = entry, fadeOut = 220f, away = false)
        still(600f)
    }

    // ------------------------------------------------------------------------------------------ Drawing

    private fun DrawScope.mockApp(glow: Rect?, glowMs: Float, tapMs: Float?, calm: Boolean) {
        drawRect(Color(0xFFFCFCFF))
        // Side menu.
        drawRect(Color(0xFFF1F0F8), size = Size(dp(200f), size.height))
        drawRoundRect(Color(0xFF5B4FE9).copy(alpha = 0.9f), Offset(dp(16f), dp(22f)), Size(dp(26f), dp(26f)), CornerRadius(dp(8f)))
        drawRoundRect(Color(0xFF1B1B1F).copy(alpha = 0.75f), Offset(dp(50f), dp(30f)), Size(dp(70f), dp(10f)), CornerRadius(dp(5f)))
        for (i in 0 until 7) {
            val y = dp(80f + 44f * i)
            if (i == 0) drawRoundRect(Color(0xFF5B4FE9).copy(alpha = 0.12f), Offset(dp(12f), y), Size(dp(176f), dp(36f)), CornerRadius(dp(18f)))
            drawCircle(Color(0xFF5F6368).copy(alpha = 0.55f), dp(8f), Offset(dp(36f), y + dp(18f)))
            drawRoundRect(Color(0xFF5F6368).copy(alpha = 0.45f), Offset(dp(54f), y + dp(13f)), Size(dp(60f + (i * 23 % 50)), dp(10f)), CornerRadius(dp(5f)))
        }
        // Content.
        drawRoundRect(Color(0xFF1B1B1F).copy(alpha = 0.8f), Offset(dp(236f), dp(30f)), Size(dp(150f), dp(16f)), CornerRadius(dp(8f)))
        drawRoundRect(Color(0xFF5F6368).copy(alpha = 0.4f), Offset(dp(236f), dp(56f)), Size(dp(200f), dp(9f)), CornerRadius(dp(4.5f)))
        for ((i, x) in listOf(236f, 262f, 362f).withIndex()) {
            val w = if (i == 0) 20f else 90f
            if (i > 0) drawRoundRect(Color(0xFF5B4FE9).copy(alpha = if (i == 1) 0.16f else 0.08f), Offset(dp(x), dp(84f)), Size(dp(w), dp(32f)), CornerRadius(dp(16f)))
        }
        for (k in 0..1) {
            val top = dp(130f + 84f * k)
            drawRoundRect(Color.White, Offset(dp(236f), top), Size(dp(216f), dp(86f) - dp(2f)), CornerRadius(dp(14f)))
            drawRoundRect(Color(0xFFE2E1EC), Offset(dp(236f), top), Size(dp(216f), dp(86f) - dp(2f)), CornerRadius(dp(14f)), style = Stroke(dp(1f)))
            for (l in 0..2) drawRoundRect(Color(0xFF5F6368).copy(alpha = 0.35f), Offset(dp(252f), top + dp(18f + 18f * l)), Size(dp(150f - 30f * l), dp(8f)), CornerRadius(dp(4f)))
        }
        drawRoundRect(Color.White, composer.topLeft, composer.size, CornerRadius(dp(20f)))
        drawRoundRect(Color(0xFFCAC7D9), composer.topLeft, composer.size, CornerRadius(dp(20f)), style = Stroke(dp(1.2f)))
        drawRoundRect(Color(0xFF5F6368).copy(alpha = 0.35f), composer.topLeft + Offset(dp(18f), dp(16f)), Size(dp(110f), dp(8f)), CornerRadius(dp(4f)))
        drawCircle(Color(0xFF5B4FE9), dp(13f), Offset(composer.right - dp(22f), composer.center.y))
        // Kana's panel.
        drawRoundRect(Color(0xFFF7F6FD), Offset(dp(480f), dp(16f)), Size(dp(228f), dp(396f)), CornerRadius(dp(20f)))
        drawRoundRect(Color(0xFFE2E1EC), Offset(dp(480f), dp(16f)), Size(dp(228f), dp(396f)), CornerRadius(dp(20f)), style = Stroke(dp(1f)))
        drawRoundRect(Color(0xFF5B4FE9).copy(alpha = 0.1f), Offset(dp(494f), dp(34f)), Size(dp(64f), dp(52f)), CornerRadius(dp(14f)))
        drawRoundRect(Color(0xFF1B1B1F).copy(alpha = 0.8f), Offset(dp(570f), dp(46f)), Size(dp(44f), dp(12f)), CornerRadius(dp(6f)))
        drawRoundRect(Color(0xFF5F6368).copy(alpha = 0.4f), Offset(dp(570f), dp(64f)), Size(dp(92f), dp(8f)), CornerRadius(dp(4f)))
        for ((k, right) in listOf(false, true, false).withIndex()) {
            val top = dp(110f + 70f * k)
            val x = if (right) dp(560f) else dp(494f)
            drawRoundRect(if (right) Color(0xFF5B4FE9).copy(alpha = 0.14f) else Color.White, Offset(x, top), Size(dp(134f), dp(52f)), CornerRadius(dp(14f)))
            for (l in 0..1) drawRoundRect(Color(0xFF5F6368).copy(alpha = 0.35f), Offset(x + dp(12f), top + dp(15f + 14f * l)), Size(dp(100f - 30f * l), dp(7f)), CornerRadius(dp(3.5f)))
        }
        // The glowing frame (ui/Spotlight): pulses, a ring when it appears and a smaller one at each tap.
        if (glow != null) {
            val pulse = if (calm) 1f else 0.35f + 0.65f * (0.5f - 0.5f * cos(Math.PI * glowMs / 700f).toFloat())
            val frame = Rect(glow.left - dp(6f), glow.top - dp(6f), glow.right + dp(6f), glow.bottom + dp(6f))
            drawRoundRect(Color(0xFF5B4FE9).copy(alpha = 0.06f + 0.06f * pulse), frame.topLeft, frame.size, CornerRadius(dp(14f)))
            drawRoundRect(Color(0xFF5B4FE9).copy(alpha = pulse), frame.topLeft, frame.size, CornerRadius(dp(14f)), style = Stroke(dp(3f)))
            fun ring(k: Float) {
                if (k !in 0f..1f || calm) return
                val e = 1 - (1 - k) * (1 - k) * (1 - k)
                val grow = dp(14f) * e
                drawRoundRect(Color(0xFF5B4FE9).copy(alpha = 0.9f * (1 - e)), frame.topLeft - Offset(grow, grow), Size(frame.width + 2 * grow, frame.height + 2 * grow), CornerRadius(dp(14f) + grow), style = Stroke(dp(2.5f)))
            }
            ring(glowMs / 560f)
            if (tapMs != null) ring(0.45f + 0.55f * tapMs / 380f)
        }
    }

    private fun DrawScope.panelKana(timeMs: Long) {
        val w = dp(60f)
        val h = w / LORA_ASPECT
        inset(origin.x - w / 2, origin.y - h / 2, size.width - origin.x - w / 2, size.height - origin.y - h / 2) {
            drawLora(LoraFrame(LoraAction.IDLE, (timeMs % 8400) / 8400f, timeMs % 8400, null, 1f), timeMs, light)
        }
    }

    /** The scene at [t] ms. */
    private fun DrawScope.drawScene(scene: Scene, t: Float, calm: Boolean = false) {
        var start = 0f
        var glowSince = 0f
        var lastGlow: Rect? = null
        for (step in scene.steps) {
            if (step.glow != lastGlow) { glowSince = start; lastGlow = step.glow }
            if (t < start + step.ms || step === scene.steps.last()) {
                val local = (t - start).coerceAtMost(step.ms)
                val tap = step.taps.map { local - it }.filter { it in 0f..380f }.minOrNull()
                mockApp(step.glow, t - glowSince, tap, calm)
                if (!step.away || step.leg == null) panelKana(t.toLong())
                step.leg?.let { leg ->
                    val shot = leg.at(local)
                    drawFlightShot(shot, null, 1f, t.toLong(), light, dp(60f))
                }
                step.landed?.let { l ->
                    val k = (local - l) / 520f
                    if (k in 0f..1f) drawCircle(light.body.copy(alpha = 0.45f * (1 - k)), dp(8f) + dp(30f) * k, composer.center, style = Stroke(dp(2f)))
                }
                return
            }
            start += step.ms
        }
    }

    // ------------------------------------------------------------------------------------------ Before (until stage 1)

    /** The flight until APD-21 stage 1 (ui/LoraFlight then): along a curve, shrinking and fading out at the place. */
    private fun DrawScope.oldScene(target: Offset, glow: Rect?, t: Float) {
        val flightStart = 400f
        val p = ((t - flightStart) / 950f).coerceIn(0f, 1f)
        val eased = oldEasing(p)
        val glowMs = t - flightStart
        mockApp(glow.takeIf { t >= flightStart && t < flightStart + 4750f }, glowMs, null, false)
        panelKana(t.toLong())
        if (t < flightStart || t > flightStart + 950f + 460f) return
        val from = origin
        val ctrl = Offset((from.x + target.x) / 2, min(from.y, target.y) - 0.22f * size.height)
        val pos = bez(from, ctrl, target, eased)
        for (k in 1..7) {
            val q = eased - k * 0.04f
            if (q <= 0f) continue
            val fade = (1f - k / 8f) * (1f - smooth(eased, 0.85f, 1f))
            star(bez(from, ctrl, target, q), dp(4f) * (1f - k / 10f), light.spark.copy(alpha = 0.75f * fade))
        }
        if (eased < 0.98f) {
            val ahead = bez(from, ctrl, target, (eased + 0.03f).coerceAtMost(1f))
            val angle = Math.toDegrees(atan2((ahead.y - pos.y).toDouble(), (ahead.x - pos.x).toDouble())).toFloat()
            val lean = (if (ahead.x >= pos.x) angle else angle - 180f).let { a -> ((a + 540f) % 360f) - 180f }.coerceIn(-28f, 28f)
            val scale = 1f - 0.45f * smooth(eased, 0.55f, 1f)
            val w = dp(72f) * scale
            val h = w / LORA_ASPECT
            val alpha = 1f - smooth(eased, 0.9f, 0.98f)
            inset(pos.x - w / 2, pos.y - h / 2, size.width - (pos.x + w / 2), size.height - (pos.y + h / 2)) {
                rotate(lean) {
                    val ms = t.toLong()
                    drawLora(LoraFrame(LoraAction.FLY, (ms % 900) / 900f, ms, null, 1f), ms, light.faded(alpha))
                }
            }
        }
        val land = smooth(eased, 0.86f, 1f)
        if (land > 0f) {
            val ring = dp(8f) + dp(30f) * land
            drawCircle(light.body.copy(alpha = 0.45f * (1f - land)), ring, target, style = Stroke(dp(2f)))
            for (k in 0 until 6) {
                val a = Math.toRadians((k * 60 + 15).toDouble())
                val r = ring * 0.9f
                star(Offset(target.x + (cos(a) * r).toFloat(), target.y + (sin(a) * r).toFloat()), dp(4f) * (1f - land * 0.6f), light.spark.copy(alpha = 0.9f * (1f - land)))
            }
        }
    }

    private fun oldEasing(x: Float): Float = androidx.compose.animation.core.CubicBezierEasing(0.45f, 0f, 0.25f, 1f).transform(x)
    private fun bez(a: Offset, c: Offset, b: Offset, q: Float): Offset {
        val u = 1 - q
        return Offset(u * u * a.x + 2 * u * q * c.x + q * q * b.x, u * u * a.y + 2 * u * q * c.y + q * q * b.y)
    }
    private fun smooth(x: Float, a: Float, b: Float): Float { val t = ((x - a) / (b - a)).coerceIn(0f, 1f); return t * t * (3 - 2 * t) }
    private fun DrawScope.star(c: Offset, r: Float, color: Color) {
        if (r <= 0f || color.alpha <= 0f) return
        val path = androidx.compose.ui.graphics.Path().apply {
            moveTo(c.x, c.y - r); quadraticTo(c.x, c.y, c.x + r, c.y); quadraticTo(c.x, c.y, c.x, c.y + r)
            quadraticTo(c.x, c.y, c.x - r, c.y); quadraticTo(c.x, c.y, c.x, c.y - r); close()
        }
        drawPath(path, color)
    }

    // ------------------------------------------------------------------------------------------ Output

    private fun render(draw: DrawScope.() -> Unit): BufferedImage {
        val w = dp(wDp).toInt()
        val h = dp(hDp).toInt()
        val bitmap = ImageBitmap(w, h)
        CanvasDrawScope().draw(Density(density), LayoutDirection.Ltr, Canvas(bitmap), Size(w.toFloat(), h.toFloat())) { draw() }
        return bitmap.toAwtImage()
    }

    private val film = System.getenv("KANA_FILM") == "1"

    /** A strip of [moments] and, with KANA_FILM=1, every frame at 30 a second under build/apd21/[name]/. */
    private fun write(name: String, length: Float, moments: List<Float>, draw: DrawScope.(Float) -> Unit) {
        val dir = File("build/apd21").apply { mkdirs() }
        val shots = moments.map { t -> render { draw(t) } }
        val w = shots[0].width / 2
        val h = shots[0].height / 2
        val strip = BufferedImage(w * shots.size, h, BufferedImage.TYPE_INT_RGB)
        val g = strip.createGraphics()
        g.setRenderingHint(java.awt.RenderingHints.KEY_INTERPOLATION, java.awt.RenderingHints.VALUE_INTERPOLATION_BILINEAR)
        shots.forEachIndexed { i, s -> g.drawImage(s, i * w, 0, w, h, null) }
        g.dispose()
        ImageIO.write(strip, "png", File(dir, "$name.png"))
        if (film) {
            val frames = File(dir, name).apply { deleteRecursively(); mkdirs() }
            val count = (length / (1000f / 30f)).toInt() + 1
            (0 until count).toList().parallelStream().forEach { i ->
                ImageIO.write(render { draw(i * 1000f / 30f) }, "png", File(frames, "f%04d.png".format(i)))
            }
        }
    }

    @Test
    fun spotlight() {
        val s = spotlightScene()
        assertEquals(LoraAction.FLY_TO_POINT, s.steps[1].leg!!.action, "fliegt in einem Zug ins Zeigen")
        assertTrue(s.steps[1].leg!!.mirror, "am linken Rand zeigt sie von rechts")
        write("leuchtrahmen", s.length, listOf(400f, 700f, 1000f, 1400f, 1900f, 2200f, 3500f, 5300f, 6000f, 6700f)) { drawScene(s, it) }
    }

    @Test
    fun tour() {
        val s = tourScene()
        write("tour", s.length, listOf(400f, 1100f, 2200f, 3000f, 5000f, 5600f, 6300f, 7300f, 11600f, 14500f)) { drawScene(s, it) }
    }

    @Test
    fun chat() {
        val s = chatScene()
        write("chat", s.length, listOf(400f, 650f, 900f, 1450f, 1750f, 2000f, 2400f, 3000f, 3600f, 4300f)) { drawScene(s, it) }
    }

    @Test
    fun calm() {
        val s = calmScene()
        write("ruhig", s.length, listOf(400f, 500f, 700f, 2500f, 4500f, 4650f, 5000f)) { drawScene(s, it, calm = true) }
    }

    @Test
    fun before() {
        write("vorher-leuchtrahmen", 2400f, listOf(400f, 600f, 800f, 1000f, 1200f, 1340f, 1600f, 2000f)) { oldScene(entry.center, entry, it) }
        write("vorher-chat", 2400f, listOf(400f, 600f, 800f, 1000f, 1200f, 1340f, 1600f, 2000f)) { oldScene(composer.center, null, it) }
    }

    @Test
    fun cardSitsAboveHerHead() {
        // What she carries is above her body, so it lands on the input field and not her face.
        val drop = carrySpot(composer.center, unit)
        val bodyTop = drop.y - (5f + CARRY_REST.hop + 21f) * unit
        assertTrue(composer.center.y < bodyTop + 6 * unit, "Karte über dem Kopf")
    }
}

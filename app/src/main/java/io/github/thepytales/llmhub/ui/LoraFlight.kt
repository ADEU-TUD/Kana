package io.github.thepytales.llmhub.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameMillis
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.inset
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlin.math.abs
import kotlin.math.min

/**
 * The way from a wish to the place (AP-36, since APD-21 stage 2 with the movements of the design kit): when Kana
 * leads somewhere, she leaves her panel and flies over the app. To a place of the app (an entry of the side menu, the
 * option that then glows, the place of a tour step) she flies in one go into pointing (hin-zeigen): she hovers beside
 * it, her hand on its edge, taps on it twice (the glowing frame answers each tap) and points on – with a look at you
 * now and then – as long as it glows; then she takes her arm back and flies home to her panel. A question for the
 * chat she takes in both hands and carries above her to the input field (greifen, bringen). Every movement starts in
 * the rest pose the one before ended in (ui/LoraGestures); while she is out, her panel shows no Kana (one Kana at a
 * time). With reduced motion she does not fly: she fades in beside the place and out again. All positions are in root
 * coordinates; [LoraFlightLayer] lies over the whole app.
 */
object LoraFlight {
    enum class Landing { CHAT, PLACE }

    /** Where Kana is while she is out: the point between her feet, her rest pose, facing left, and what she does. */
    data class Where(val ground: Offset, val rest: LoraRest, val mirror: Boolean, val action: LoraAction)

    /** [resume]: Kana was still out when the trip began (the next step of a tour) and goes on from there. */
    data class Trip(val id: Long, val from: Offset?, val landing: Landing, val spot: String?, val resume: Where? = null)

    val trip = MutableStateFlow<Trip?>(null)

    /** Kana has left her panel and is out in the app: the panel shows no Kana meanwhile. */
    val away = MutableStateFlow(false)

    /** Kana in the panel's header (the start of the flight). */
    @Volatile
    var origin: Offset? = null

    /** The chat's input field (where a handed-over question lands). */
    @Volatile
    var composer: Offset? = null

    /** Where Kana is at this moment of a trip, so the next trip can go on from there. */
    @Volatile
    internal var at: Where? = null

    fun start(landing: Landing, spot: String? = null) {
        val out = at.takeIf { trip.value != null }
        trip.value = Trip(System.nanoTime(), origin.takeIf { LoraHelper.isOpen.value }, landing, spot, out)
    }
}

/** Where the pointer (or the last touch) is, so Kana's eyes can follow it (AP-36). */
object LoraGaze {
    @Volatile
    var pointer: Offset? = null

    @Volatile
    var movedAt: Long = 0L

    /** The direction from [center] to the pointer, each axis -1..1, or null when the pointer has been still for a while. */
    fun direction(center: Offset, reach: Float): Offset? {
        val p = pointer ?: return null
        if (System.currentTimeMillis() - movedAt > 6_000) return null
        val d = p - center
        return Offset((d.x / reach).coerceIn(-1f, 1f), (d.y / reach).coerceIn(-1f, 1f))
    }
}

/** Notes where the pointer moves, without taking the events away from the app. */
fun Modifier.trackLoraGaze(): Modifier = pointerInput(Unit) {
    awaitPointerEventScope {
        while (true) {
            val e = awaitPointerEvent(PointerEventPass.Initial)
            e.changes.firstOrNull()?.let {
                LoraGaze.pointer = it.position
                LoraGaze.movedAt = System.currentTimeMillis()
            }
        }
    }
}

/** Kana's width out in the app: as in her panel (60 dp), so her size never jumps. */
internal val FLIGHT_WIDTH = 60.dp

/** How far below the middle of her panel the point between her feet is (her canvas there is 60 × 42 dp). */
private val PANEL_GROUND = 18.4.dp

/** Between her pointing hand and the edge of the place. */
private val POINT_GAP = 2.dp

/** The highest arc of a way. */
private val ARC_MAX = 90.dp

/** How long she points at a place that glows on its own (a tour step holds her until the next step). */
private const val POINT_HOLD_MS = 4200L

/**
 * One movement of a flight: [action] for [ms] from [from] to [to] (the point between her feet); [to] is read at every
 * frame, so she follows a place that scrolls. Loops ([LoraAction.HOVER], [LoraAction.POINTING], [LoraAction.CARRY])
 * repeat for as long as the leg lasts. [mirror]: she faces left. [arc]: the height of the arc of the way in px.
 * [fadeIn]/[fadeOut]: ms of fading at its ends.
 */
internal class FlightLeg(
    val action: LoraAction,
    val ms: Float,
    val from: Offset,
    val to: () -> Offset,
    val mirror: Boolean,
    val arc: Float = 0f,
    val fadeIn: Float = 0f,
    val fadeOut: Float = 0f,
)

/** Kana at one moment of a leg: [t] ms into her [action], the point between her feet, her facing and how visible she is. */
internal data class FlightShot(val action: LoraAction, val t: Float, val ground: Offset, val mirror: Boolean, val alpha: Float)

private val LOOPS = setOf(LoraAction.HOVER, LoraAction.POINTING, LoraAction.CARRY)

/** Kana [t] ms into this leg. */
internal fun FlightLeg.at(t: Float): FlightShot {
    val target = to()
    val inAction = if (action in LOOPS) t % action.periodMs else t.coerceIn(0f, action.periodMs.toFloat())
    val way = loraWay(action, inAction)
    val ground = if (way == null) target else Offset(
        from.x + (target.x - from.x) * way,
        from.y + (target.y - from.y) * way - arc * loraArc(action, inAction),
    )
    val shown = min(
        if (fadeIn > 0f) (t / fadeIn).coerceIn(0f, 1f) else 1f,
        if (fadeOut > 0f && ms.isFinite()) ((ms - t) / fadeOut).coerceIn(0f, 1f) else 1f,
    )
    return FlightShot(action, inAction, ground, mirror, shown)
}

/** The arc for a way from [a] to [b]: a quarter of its length, at most [max]. */
internal fun arcFor(a: Offset, b: Offset, max: Float) = min((b - a).getDistance() * 0.25f, max)

/**
 * Where Kana hovers to point at [place] with [unit] px per unit of her figure, and whether she faces left: beside it,
 * her hand [gap] from the middle of its edge – on its left when there is room on the screen ([width]), else on the side
 * with more room.
 */
internal fun pointingSpot(place: Rect, unit: Float, gap: Float, width: Float): Pair<Offset, Boolean> {
    val hand = loraHandOnStage(POINT_REST, POINT_HAND)
    val room = (hand.x + 14f) * unit
    val roomLeft = place.left - gap - room
    val roomRight = width - (place.right + gap + room)
    val left = roomLeft >= 0f || roomLeft >= roomRight
    val y = place.center.y - hand.y * unit
    return if (left) Offset(place.left - gap - hand.x * unit, y) to false else Offset(place.right + gap + hand.x * unit, y) to true
}

/** Where Kana hovers to put what she carries on [spot] with [unit] px per unit: the card above her hands lands on it. */
internal fun carrySpot(spot: Offset, unit: Float) = Offset(spot.x, spot.y + (5f + CARRY_REST.hop - LOAD_AT.y) * unit)

/** What the layer shows: the leg, since when (System.nanoTime), and what Kana did before a trip went on from her. */
private class Flying {
    var leg by mutableStateOf<FlightLeg?>(null)
    var since = 0L
    var before: LoraAction? = null
    /** The leg is the first of a trip that went on from where she was: it blends from [before]. */
    var blendIn = false
    /** When the question she brought landed in the input field (nanoTime), for the ring there. */
    var landed = 0L
}

/** Lies over the app and shows Kana while she is out. */
@Composable
fun LoraFlightLayer() {
    val trip by LoraFlight.trip.collectAsStateWithLifecycle()
    val t = trip ?: return
    val flying = remember(t.id) { Flying() }
    val density = LocalDensity.current
    val calm = LoraMotion.calm
    var area by remember { mutableStateOf(IntSize.Zero) }
    LaunchedEffect(t.id) {
        // Wait until the layer knows its size.
        while (area == IntSize.Zero) delay(16)
        try {
            Choreography(t, calm, density, area, flying).run()
        } finally {
            if (LoraFlight.trip.value?.id == t.id) {
                LoraFlight.at = null
                LoraFlight.away.value = false
                LoraFlight.trip.value = null
            }
        }
    }
    val time by produceState(0L, t.id) {
        val start = withFrameMillis { it }
        while (true) withFrameMillis { value = it - start }
    }
    val colors = loraColors()
    Canvas(Modifier.fillMaxSize().onSizeChanged { area = it }) {
        val leg = flying.leg ?: return@Canvas
        val ms = (System.nanoTime() - flying.since) / 1_000_000f
        val shot = leg.at(ms)
        LoraFlight.at = LoraFlight.Where(shot.ground, if (ms >= leg.ms || leg.action in LOOPS) restAfter(leg.action) else restBefore(leg.action), shot.mirror, leg.action)
        val unit = FLIGHT_WIDTH.toPx() / 80f
        // A few small stars where she just was while she flies a way.
        if (!calm && loraWay(leg.action, shot.t) != null) {
            for (k in 1..6) {
                val back = ms - k * 45f
                if (back <= 0f) break
                val p = leg.at(back)
                val fade = (1f - k / 7f) * shot.alpha * (1f - loraShadow(leg.action, shot.t)).coerceAtLeast(0f)
                drawSparkle(p.ground + Offset(0f, -24f * unit), unit * (3.2f - 0.3f * k), colors.spark.copy(alpha = 0.7f * fade))
            }
        }
        val previous = if (flying.blendIn) flying.before else null
        val blend = if (previous == null) 1f else (ms / LORA_BLEND_MS).coerceIn(0f, 1f)
        drawFlightShot(shot, previous.takeIf { blend < 1f }, blend, time, colors, FLIGHT_WIDTH.toPx())
        // The question lands in the input field: a soft ring there.
        if (flying.landed != 0L) {
            val k = ((System.nanoTime() - flying.landed) / 1_000_000f / 520f).coerceIn(0f, 1f)
            if (k < 1f) {
                val at = LoraFlight.composer ?: Offset(size.width / 2, size.height - 72.dp.toPx())
                drawCircle(colors.body.copy(alpha = 0.45f * (1f - k)), 8.dp.toPx() + 30.dp.toPx() * k, at, style = Stroke(2.dp.toPx()))
            }
        }
    }
}

/** Kana in [shot], her canvas [width] px wide; [previous] blends out while [blend] < 1. */
internal fun DrawScope.drawFlightShot(shot: FlightShot, previous: LoraAction?, blend: Float, timeMs: Long, colors: LoraColors, width: Float) {
    if (shot.alpha <= 0f) return
    val h = width / LORA_ASPECT
    val unit = h / 56f
    val left = shot.ground.x - width / 2
    val top = shot.ground.y - 52.5f * unit
    inset(left, top, size.width - left - width, size.height - top - h) {
        scale(if (shot.mirror) -1f else 1f, 1f, Offset(width / 2, 0f)) {
            val frame = LoraFrame(shot.action, shot.t / shot.action.periodMs, shot.t.toLong(), previous, blend, joined = previous == null)
            drawLora(frame, timeMs, colors.faded(shot.alpha))
        }
    }
}

/** The movements of one trip, one after the other (APD-21, stage 2). */
private class Choreography(
    val trip: LoraFlight.Trip,
    val calm: Boolean,
    density: Density,
    val area: IntSize,
    val flying: Flying,
) {
    val dp = density.density
    val unit = with(density) { FLIGHT_WIDTH.toPx() } / 80f
    val gap = with(density) { POINT_GAP.toPx() }
    val arcMax = with(density) { ARC_MAX.toPx() }
    val fromPanel = trip.resume == null && trip.from != null
    var here: Offset = trip.resume?.ground
        ?: trip.from?.let { it + Offset(0f, with(density) { PANEL_GROUND.toPx() }) }
        ?: Offset(area.width - with(density) { 72.dp.toPx() }, area.height - with(density) { 96.dp.toPx() })
    /** Out of her panel she stands; with no panel she appears in the air. */
    var rest = trip.resume?.rest ?: if (fromPanel) LoraRest.STAND else LoraRest.HOVER
    var facing = trip.resume?.mirror ?: false
    var first = true

    suspend fun run() {
        when (trip.landing) {
            LoraFlight.Landing.PLACE -> place()
            LoraFlight.Landing.CHAT -> chat()
        }
    }

    /** Plays [action]: [ms] long (a loop as long as [hold] says, when given), to [to], facing left when [mirror]. */
    suspend fun go(
        action: LoraAction, ms: Float = action.periodMs.toFloat(), to: () -> Offset = here.let { h -> { h } }, mirror: Boolean = facing,
        fadeIn: Float = 0f, fadeOut: Float = 0f, hold: (suspend (FlightLeg) -> Unit)? = null,
    ) {
        val target = to()
        val leg = FlightLeg(action, ms, here, to, mirror, if (loraWay(action, 0f) != null) arcFor(here, target, arcMax) else 0f, fadeIn, fadeOut)
        flying.before = trip.resume?.action
        flying.blendIn = first && trip.resume != null
        flying.since = System.nanoTime()
        flying.leg = leg
        first = false
        if (fromPanel && !calm) LoraFlight.away.value = true
        if (hold != null) hold(leg) else delay(ms.toLong())
        here = to()
        rest = restAfter(action)
        facing = mirror
    }

    /** Plays the movements from where she rests now to [to]. */
    suspend fun reach(to: LoraRest) {
        for (a in bridge(rest, to)) go(a)
    }

    fun placeRect(): Rect? = trip.spot?.let { id ->
        Spotlight.bounds[id]?.takeIf { r -> r.width > 0f && r.center.x in 0f..area.width.toFloat() && r.center.y in 0f..area.height.toFloat() }
    }

    suspend fun place() {
        // The screen opens at the same moment: give the place a moment to appear.
        var r = placeRect()
        var waited = 0
        while (r == null && waited < 900) { delay(50); waited += 50; r = placeRect() }
        if (r == null) return leave()
        val (aim, mirror) = pointingSpot(r, unit, gap, area.width.toFloat())
        var last = aim
        val live = { placeRect()?.let { pointingSpot(it, unit, gap, area.width.toFloat()).first }?.also { last = it } ?: last }
        val spot = trip.spot!!
        val shown = { Spotlight.target.value == spot }
        if (calm) {
            // No flying with reduced motion: she fades in beside the place, points and fades out.
            here = aim
            go(LoraAction.POINTING, Float.POSITIVE_INFINITY, live, mirror, fadeIn = 220f, hold = { pointWhile(shown, it, taps = false) })
            go(LoraAction.POINTING, 220f, live, mirror, fadeOut = 220f)
            return
        }
        val toRight = aim.x >= here.x
        val far = abs(aim.x - here.x) + abs(aim.y - here.y) > 4 * unit
        when {
            rest == LoraRest.STAND && toRight == !mirror -> go(LoraAction.FLY_TO_POINT, to = live, mirror = mirror)
            rest == LoraRest.STAND -> { go(LoraAction.TAKE_OFF, to = live, mirror = !toRight); go(LoraAction.POINT_ON, to = live, mirror = mirror) }
            rest == LoraRest.POINT && !far -> Unit
            else -> {
                reach(LoraRest.HOVER)
                if (far) go(LoraAction.FLIGHT, to = live, mirror = !toRight)
                go(LoraAction.POINT_ON, to = live, mirror = mirror)
            }
        }
        // Two taps on the place; the glowing frame answers each of them.
        go(LoraAction.TAP, to = live, mirror = mirror, hold = { leg ->
            var done = 0f
            for (mark in TAP_MARKS) { delay((mark - done).toLong()); done = mark; Spotlight.tap(spot) }
            delay((leg.ms - done).toLong())
        })
        go(LoraAction.POINTING, Float.POSITIVE_INFINITY, live, mirror, hold = { pointWhile(shown, it, taps = true) })
        leave()
    }

    /** Points while [shown] (a tour step: until the next step; otherwise at most [POINT_HOLD_MS]); her taps reach the place. */
    suspend fun pointWhile(shown: () -> Boolean, leg: FlightLeg, taps: Boolean) {
        val spot = trip.spot ?: return
        val began = flying.since
        val round = leg.action.periodMs
        fun tapsBy(ms: Float) = (ms / round).toInt() * POINTING_TAPS.size + POINTING_TAPS.count { it <= ms % round }
        var before = 0f
        while (true) {
            val ms = (System.nanoTime() - began) / 1_000_000f
            if (!shown() || (!Spotlight.hold && ms > POINT_HOLD_MS)) break
            if (taps && tapsBy(ms) > tapsBy(before)) Spotlight.tap(spot)
            before = ms
            delay(40)
        }
    }

    /** Carries the question to the chat's input field: takes hold of it, brings it there and lets go. */
    suspend fun chat() {
        val drop = { carrySpot(LoraFlight.composer ?: Offset(area.width / 2f, area.height - 72 * dp), unit) }
        if (calm) {
            here = drop()
            go(LoraAction.HOVER, 900f, fadeIn = 220f, fadeOut = 220f)
            return
        }
        if (rest == LoraRest.STAND) {
            // Out of her panel she rises into the air where she stood: her body stays where it was.
            here += Offset(0f, HOVER_REST.hop * unit)
            rest = LoraRest.HOVER
        }
        if (rest != LoraRest.CARRY) {
            reach(LoraRest.HOVER)
            go(LoraAction.GRAB, fadeIn = if (first && !fromPanel && trip.resume == null) 150f else 0f)
        }
        val toRight = drop().x >= here.x
        go(LoraAction.BRING, to = drop, mirror = !toRight, hold = { leg ->
            delay(BRING_MARK.toLong())
            flying.landed = System.nanoTime()
            delay((leg.ms - BRING_MARK).toLong())
        })
        leave()
    }

    /** Back to her panel when it is open, otherwise she fades out where she is. */
    suspend fun leave() {
        if (flying.leg == null && trip.resume == null) return
        val home = LoraFlight.origin?.takeIf { LoraHelper.isOpen.value }
        if (calm || home == null) {
            reach(LoraRest.HOVER)
            go(LoraAction.HOVER, 380f, fadeOut = 380f)
            return
        }
        reach(LoraRest.HOVER)
        val ground = home + Offset(0f, PANEL_GROUND.value * dp)
        go(LoraAction.FLY_HOME, to = { ground }, mirror = ground.x < here.x)
    }
}

/** A small four-pointed sparkle. */
private fun DrawScope.drawSparkle(center: Offset, r: Float, color: androidx.compose.ui.graphics.Color) {
    if (r <= 0f || color.alpha <= 0f) return
    val path = androidx.compose.ui.graphics.Path().apply {
        moveTo(center.x, center.y - r)
        quadraticTo(center.x, center.y, center.x + r, center.y)
        quadraticTo(center.x, center.y, center.x, center.y + r)
        quadraticTo(center.x, center.y, center.x - r, center.y)
        quadraticTo(center.x, center.y, center.x, center.y - r)
        close()
    }
    drawPath(path, color)
}

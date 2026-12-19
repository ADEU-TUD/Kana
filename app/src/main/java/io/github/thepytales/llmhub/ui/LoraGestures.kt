package io.github.thepytales.llmhub.ui

import androidx.compose.ui.geometry.Offset
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.pow
import kotlin.math.sin

/*
 * Kana's gestures and rest poses as keyframes (APD-21, B2 to B4): nodding, shrugging, being puzzled, an idea, pointing
 * something out, listening, looking out, explaining, standing with small interludes, dozing off, dozing and waking up;
 * since stage 2 also hovering, pointing at a place and carrying in the air, and the ways between them.
 *
 * Ported from the movements of the design kit (Design_Lehr_Lerntool, werkzeuge/kana_lottie/bewegungen.js, round 11 of
 * 10.12.2026 and round 11d of 11.12.2026), which the main user approved on 18.12.2026 after the preview
 * kana-bewegungen-vorschau.html. Each gesture starts and ends in the standing pose ([LoraPose] defaults), so one runs
 * into the next without a blend (see [SEAMLESS_ACTIONS]); after the gesture Kana stands and breathes until her action
 * ends. Dozing starts and ends in its own pose ([DOZE]); [LoraDirector] puts dozing off before sleep and waking up
 * before anything else.
 *
 * The craft behind them: a short wind-up before every bigger move, the eyes lead and the body follows, squash on
 * landing, arcs instead of straight lines, and a moment of hold after a gesture so it can be read.
 */

/** Curves into a keyframe (x 0..1 → 0..1); [BOTH] is the default. */
internal enum class Curve(val of: (Float) -> Float) {
    LIN({ it }),
    IN({ it * it * it }),
    IN2({ it * it }),
    OUT({ 1 - (1 - it).pow(3) }),
    OUT2({ 1 - (1 - it) * (1 - it) }),
    BOTH({ if (it < 0.5f) 4 * it * it * it else 1 - (-2 * it + 2).pow(3) / 2 }),
    SINE({ (0.5 - 0.5 * cos(PI * it)).toFloat() }),
    SPRING({ val c = 1.70158f; val y = it - 1; 1 + (c + 1) * y * y * y + c * y * y }),
    SOFT_SPRING({ val c = 0.9f; val y = it - 1; 1 + (c + 1) * y * y * y + c * y * y }),
    HOLD({ if (it < 1) 0f else 1f }),
}

/** A keyframe: [v] at [ms], reached along [curve]. */
internal class Key(val ms: Float, val v: Float, val curve: Curve = Curve.BOTH, val deep: Boolean = false, val after: Boolean = false)

/** A track of keyframes; gives the value at a time in ms (the first value before, the last one after). */
internal class Track(private val keys: List<Key>) {
    operator fun invoke(t: Float): Float {
        if (t <= keys[0].ms) return keys[0].v
        for (n in 1 until keys.size) {
            val b = keys[n]
            if (t <= b.ms) {
                val a = keys[n - 1]
                return a.v + (b.v - a.v) * b.curve.of((t - a.ms) / (b.ms - a.ms))
            }
        }
        return keys.last().v
    }
}

/**
 * A track written like the design kit: keyframes "ms value [curve]" separated by commas, e.g. "0 0, 70 -0.25 out,
 * 250 1". Curves: lin, in, in2, out, out2, both, sine, spring, soft, hold.
 */
internal fun track(spec: String): Track = Track(
    spec.split(',').map { part ->
        val w = part.trim().split(' ').filter { it.isNotEmpty() }
        val curve = when (w.getOrNull(2)) {
            null, "both" -> Curve.BOTH
            "lin" -> Curve.LIN
            "in" -> Curve.IN
            "in2" -> Curve.IN2
            "out" -> Curve.OUT
            "out2" -> Curve.OUT2
            "sine" -> Curve.SINE
            "spring" -> Curve.SPRING
            "soft" -> Curve.SOFT_SPRING
            "hold" -> Curve.HOLD
            else -> error("Kurve unbekannt: ${w[2]}")
        }
        Key(w[0].toFloat(), w[1].toFloat(), curve)
    },
)

/** Eyes or mouth that hold from their time on: [steps] of (ms, value). */
internal class Steps<T>(private vararg val steps: Pair<Int, T>) {
    operator fun invoke(t: Float): T {
        var v = steps[0].second
        for ((ms, value) in steps) if (t >= ms) v = value
        return v
    }
}

/** A jump: off at [at] ms, [height] units high, [airMs] in the air. */
internal class Jump(val at: Float, val height: Float, val airMs: Float)

/** The height of [jumps] at [t]: a parabola, so one reads weight in it. */
internal fun jumpHeight(jumps: List<Jump>, t: Float): Float {
    for (j in jumps) {
        val x = (t - j.at) / j.airMs
        if (x > 0 && x < 1) return 4 * j.height * x * (1 - x)
    }
    return 0f
}

/**
 * Squash and stretch for [jumps]: into the knees before taking off, long when pushing off, soft and low on landing,
 * one spring back. When the next jump follows at once, the landing runs straight into the next wind-up.
 */
internal fun springs(jumps: List<Jump>, rest: Float = 1f): Track {
    val k = ArrayList<Key>()
    k += Key(0f, rest)
    for (j in jumps) {
        val s = (j.height / 11).coerceIn(0.2f, 1f)
        val before = 110 + 90 * s
        while (k.size > 1 && k.last().after && k.last().ms > j.at - before) k.removeAt(k.size - 1)
        val last = k.last()
        if (last.ms < j.at - before - 1 && !last.deep) k += Key(j.at - before, last.v)
        k += Key(j.at - 25, 1 - (0.05f + 0.12f * s), Curve.OUT)
        k += Key(j.at + 75, 1 + 0.03f + 0.055f * s, Curve.OUT)
        k += Key(j.at + j.airMs / 2, 1 + 0.02f * s)
        k += Key(j.at + j.airMs - 15, 1 + 0.04f * s)
        k += Key(j.at + j.airMs + 70, 1 - (0.015f + 0.16f * s), Curve.OUT, deep = true)
        k += Key(j.at + j.airMs + 220, 1 + 0.04f * s, Curve.BOTH, after = true)
        k += Key(j.at + j.airMs + 400, rest, Curve.BOTH, after = true)
    }
    return Track(k)
}

private fun clamp01(x: Float) = x.coerceIn(0f, 1f)
private fun blendF(a: Float, b: Float, k: Float) = a + (b - a) * k

/** 0 at the start and the end of every [periodMs], 1 in the middle: a breath. */
private fun breath(t: Float, periodMs: Float) = (0.5 - 0.5 * cos(2 * PI * t / periodMs)).toFloat()

private fun sinMs(t: Float, periodMs: Float, shift: Float = 0f) = sin(2 * PI * (t - shift) / periodMs).toFloat()

private val O = LoraEyes.OPEN
private val SMILE = LoraMouth.SMILE

// ------------------------------------------------------------------------------------------------ Standing

/** Standing still and breathing (a breath every 1.2 s); the interludes build on it. */
internal fun standPose(t: Float): LoraPose {
    val a = breath(t, 1200f)
    return LoraPose(squash = 1 - 0.02f * a, armL = 12 + 3 * a, armR = 12 + 3 * a)
}

private val LOOK_EYES = track("0 0, 80 0, 330 -0.62 out, 1000 -0.62, 1330 0.5, 1750 0.5, 2030 0, 2400 0")
private val LOOK_HEAD = track("0 0, 200 0, 580 -1, 1080 -1, 1500 0.8, 1760 0.8, 2040 0, 2400 0")

/** Looks around: first the eyes go to the side, then the head follows (2.4 s). */
private fun lookAroundPose(t: Float): LoraPose {
    val lx = LOOK_EYES(t)
    val head = LOOK_HEAD(t)
    return standPose(t).copy(lookX = lx, lookY = -0.16f * abs(lx), turn = 11 * head, tilt = 1.2f * head, sway = 0.35f * head)
}

private val WEIGHT = track("0 0, 250 0, 720 1, 1500 1, 1900 -0.1, 2040 0, 2400 0")
private val WEIGHT_FOOT = track("0 0, 640 0, 860 1 out, 1260 1, 1460 0 in2, 2400 0")

/** Shifts her weight onto one leg, lifts the other foot a little and comes back (2.4 s). */
private fun shiftWeightPose(t: Float): LoraPose {
    val k = WEIGHT(t)
    val s = standPose(t)
    return s.copy(sway = 1.1f * k, tilt = 1.9f * k, legs = 0.15f * WEIGHT_FOOT(t), lookX = 0.28f * k, armL = s.armL + 4 * k, armR = s.armR - 2 * k)
}

/** Rocks up onto her toes twice (1.2 s). */
private fun rockPose(t: Float): LoraPose {
    fun up(a: Float, d: Float): Float { val x = (t - a) / d; return if (x > 0 && x < 1) sin(PI * x).toFloat().let { it * it } else 0f }
    val h = up(40f, 400f) + 0.7f * up(440f, 380f)
    val s = standPose(t)
    return s.copy(hop = 0.7f * h, squash = s.squash + 0.03f * h, armL = s.armL + 7 * h, armR = s.armR + 7 * h, lookY = -0.15f * h)
}

/** [LoraAction.IDLE]: standing with interludes – a breath, a look around, a breath, a shift of weight, rocking (8.4 s). */
internal fun idlePose(t: Float): LoraPose = when {
    t < 1200 -> standPose(t)
    t < 3600 -> lookAroundPose(t - 1200)
    t < 4800 -> standPose(t - 3600)
    t < 7200 -> shiftWeightPose(t - 4800)
    else -> rockPose(t - 7200)
}

/** A gesture of [lengthMs] at [t], then standing and breathing until the action ends. */
internal inline fun thenStand(t: Float, lengthMs: Float, gesture: (Float) -> LoraPose): LoraPose =
    if (t < lengthMs) gesture(t) else standPose(t - lengthMs)

// ------------------------------------------------------------------------------------------------ Gestures

private val NOD_TRACK = track("0 0, 70 -0.25 out, 250 1, 440 0.1, 620 0.85, 880 0, 1250 0")
private val NOD_EYES = Steps(0 to O, 150 to LoraEyes.HAPPY, 820 to O)
private val NOD_MOUTH = Steps(0 to SMILE, 120 to LoraMouth.GRIN, 850 to SMILE)
internal const val NOD_MS = 1250f

/** Nods twice in agreement (nicken). */
internal fun nodPose(t: Float): LoraPose {
    val n = NOD_TRACK(t)
    return LoraPose(
        lookY = 0.8f * n, tilt = 1.6f * n, squash = 1 - 0.055f * max(0f, n), armL = 12 + 5 * n, armR = 12 + 5 * n,
        eyes = NOD_EYES(t), mouth = NOD_MOUTH(t),
    )
}

private val IDEA_JUMPS = listOf(Jump(150f, 3.4f, 300f))
private val IDEA_SQUASH = springs(IDEA_JUMPS)
private val IDEA_UP = track("0 0, 130 -0.1 out, 340 1 spring, 1150 1, 1460 -0.03, 1580 0, 2000 0")
internal val IDEA_LIGHT = track("0 0, 150 0, 270 1 out, 1150 1, 1500 0, 2000 0")
private val IDEA_EYES = Steps(0 to O, 130 to LoraEyes.SPARKLE, 900 to LoraEyes.HAPPY, 1500 to O)
private val IDEA_MOUTH = Steps(0 to SMILE, 130 to LoraMouth.OPEN, 800 to LoraMouth.GRIN, 1550 to SMILE)
internal const val IDEA_MS = 2000f

/** A light goes on: a short hop, the star glows, one arm points up (idee). */
internal fun ideaPose(t: Float): LoraPose {
    val up = IDEA_UP(t)
    val light = IDEA_LIGHT(t)
    return LoraPose(
        hop = jumpHeight(IDEA_JUMPS, t), squash = IDEA_SQUASH(t),
        armR = 12 + 153 * up, armL = 12 + 16 * up, tilt = 2.5f * up, lookY = -0.4f * light, lookX = 0.1f * light, glow = 1 + 0.5f * light,
        eyes = IDEA_EYES(t), mouth = IDEA_MOUTH(t),
    )
}

private val POINT_JUMPS = listOf(Jump(130f, 1.5f, 220f))
private val POINT_OUT = track("0 0, 130 -0.12 out, 380 1 spring, 1700 1, 2000 0, 2400 0")
private val POINT_TAP = track("0 0, 800 0, 890 1 out, 1030 0, 1150 0, 1240 1 out, 1380 0, 2400 0")
private val POINT_LOOK = track("0 0, 90 1 out, 1450 1, 1620 -0.25, 1950 0, 2400 0")
private val POINT_SQUASH = track("0 1, 130 0.95 out, 330 1.03 out, 520 1, 2400 1")
private val POINT_EYES = Steps(0 to O, 1500 to LoraEyes.HAPPY, 1900 to O)
private val POINT_MOUTH = Steps(0 to SMILE, 300 to LoraMouth.OPEN, 1450 to LoraMouth.GRIN, 1950 to SMILE)
internal const val POINT_MS = 2400f

/** Points to the side at something while standing, taps twice in the air and looks back at you (hinweisen). */
internal fun pointOutPose(t: Float): LoraPose {
    val out = POINT_OUT(t)
    val tap = POINT_TAP(t)
    val look = POINT_LOOK(t)
    return LoraPose(
        hop = jumpHeight(POINT_JUMPS, t), squash = POINT_SQUASH(t),
        armR = 12 + (90 - 12) * out + 6 * tap, armL = 12 + 9 * max(0f, out), tilt = 3.2f * out + 0.8f * tap, sway = 1.3f * out,
        turn = 20 * max(0f, out) * (0.5f + 0.5f * max(0f, look)), lookX = 0.9f * look, lookY = -0.08f * clamp01(out),
        eyes = POINT_EYES(t), mouth = POINT_MOUTH(t),
    )
}

/** The arm of [pointOutPose] at [t] (0..1, a little more while tapping): for the star at her hand. */
internal fun pointOutReach(t: Float) = clamp01(POINT_OUT(t))

/** The syllables while talking, about 110 ms each. */
private val SOUNDS = listOf(
    LoraMouth.OPEN, LoraMouth.SMILE, LoraMouth.OOH, LoraMouth.OPEN, LoraMouth.FLAT, LoraMouth.OPEN,
    LoraMouth.SMILE, LoraMouth.OOH, LoraMouth.OPEN, LoraMouth.SMILE, LoraMouth.FLAT, LoraMouth.OPEN,
)

/** The mouth while talking from [from] to [until] ms, smiling in the [pauses]; null outside. */
private fun chatter(t: Float, from: Float, until: Float, vararg pauses: ClosedFloatingPointRange<Float>): LoraMouth? = when {
    t < from || t >= until -> null
    pauses.any { t in it } -> SMILE
    else -> SOUNDS[((t - from) / 110).toInt() % SOUNDS.size]
}

private val PONDER_TILT = track("0 0, 80 -1 out, 260 -1, 420 0, 900 0")
private val PONDER_MOUTH = Steps(0 to SMILE, 80 to LoraMouth.FLAT, 300 to SMILE)
internal const val EXPLAIN_MS = 1800f

/**
 * Talking in her speech bubble: first she explains in a short sentence, nodding a little (sprechen-erklaeren), then
 * thinks a moment with a narrow mouth and says what came to her mind (sprechen-ueberlegt). 0.9 s each.
 */
internal fun explainPose(t: Float): LoraPose = if (t < 900) {
    val nod = max(0f, sinMs(t, 420f, 80f)) * clamp01((t - 80) / 120) * clamp01((560 - t) / 120)
    LoraPose(tilt = 1.2f * nod, mouth = chatter(t, 60f, 620f, 330f..380f) ?: SMILE)
} else {
    val u = t - 900
    LoraPose(tilt = 2 * PONDER_TILT(u), mouth = chatter(u, 300f, 630f) ?: PONDER_MOUTH(u))
}

private val PUZZLED_JOLT = track("0 0, 110 1 out, 330 0, 2200 0")
private val PUZZLED = track("0 0, 220 0, 560 1 soft, 1400 1, 1680 -0.05, 1790 0, 2200 0")
private val PUZZLED_LOOK = track("0 0, 250 0, 450 1 out, 1360 1, 1580 0, 2200 0")
private val PUZZLED_EYES = Steps(0 to O, 60 to LoraEyes.WIDE, 340 to LoraEyes.FOCUS, 1480 to O)
private val PUZZLED_MOUTH = Steps(0 to SMILE, 60 to LoraMouth.OOH, 420 to LoraMouth.FLAT, 1540 to SMILE)
internal const val PUZZLED_MS = 2200f

/** Something does not fit: a small start, the head tilted, a scratch on the head, then a friendly look again (stutzen). */
internal fun puzzledPose(t: Float): LoraPose {
    val jolt = PUZZLED_JOLT(t)
    val k = PUZZLED(t)
    val look = PUZZLED_LOOK(t)
    val scratch = clamp01((t - 600) / 120) * clamp01((1400 - t) / 120) * sinMs(t, 270f, 600f)
    val kp = clamp01(k)
    return LoraPose(
        hop = 0.6f * jolt, squash = 1 + 0.04f * jolt - 0.02f * kp, tilt = -1.2f * jolt + 5 * k + 0.5f * scratch, sway = -0.9f * k,
        lookX = -0.45f * look, lookY = -0.15f * jolt - 0.5f * look, glow = 1 + 0.2f * jolt - 0.3f * kp,
        reachR = Offset(10.5f + 0.4f * scratch, -19.5f - 1.3f * scratch), reachRW = kp, armR = 12 + 110 * k, armL = 12 + 16 * jolt + 6 * k,
        eyes = PUZZLED_EYES(t), mouth = PUZZLED_MOUTH(t),
    )
}

/** How far the hand of [puzzledPose] is at her head (0..1): for the drop of sweat. */
internal fun puzzledHand(t: Float) = clamp01(PUZZLED(t))

private val LISTEN = track("0 0, 130 -0.12 out, 520 1 soft, 1300 1, 1620 -0.04, 1740 0, 2150 0")
private val LISTEN_LOOK = track("0 0, 50 0, 220 1 out, 430 1, 660 -0.45, 1240 -0.45, 1470 0, 2150 0")
private val LISTEN_NOD = track("0 0, 1020 0, 1120 1 out, 1260 0, 2150 0")
private val LISTEN_EYES = Steps(0 to O, 120 to LoraEyes.WIDE, 520 to O, 1120 to LoraEyes.HAPPY, 1500 to O)
private val LISTEN_MOUTH = Steps(0 to SMILE, 200 to LoraMouth.OOH, 1100 to LoraMouth.GRIN, 1560 to SMILE)
internal const val LISTEN_MS = 2150f

/** Listens: the eyes go to the side, she leans over with a hand at her ear, listens a moment and nods (lauschen). */
internal fun listenPose(t: Float): LoraPose {
    val k = LISTEN(t)
    val look = LISTEN_LOOK(t)
    val nod = LISTEN_NOD(t)
    val kp = clamp01(k)
    return LoraPose(
        sway = 1.5f * k, tilt = 8.5f * k + 1.2f * nod, turn = -9 * kp, hop = 0.5f * kp, squash = 1 + 0.02f * k - 0.03f * nod,
        lookX = 0.9f * look, lookY = -0.3f * clamp01(-look * 2.2f) + 0.3f * nod, glow = 1 + 0.2f * kp,
        reachR = Offset(12.4f, -15.6f + 0.25f * sinMs(t, 800f)), reachRW = kp, armR = 12 + 75 * k, armL = 12 - 5 * k,
        eyes = LISTEN_EYES(t), mouth = LISTEN_MOUTH(t),
    )
}

private val LOOKOUT_HAND = track("0 0, 80 0, 400 1 soft, 2050 1, 2360 -0.04, 2480 0, 2900 0")
private val LOOKOUT_LOOK = track("0 0, 60 1 out, 980 1, 1220 -1, 1900 -1, 2140 0, 2900 0")
private val LOOKOUT_SIDE = track("0 0, 130 0, 500 1, 1060 1, 1520 -1, 1960 -1, 2320 0, 2900 0")
private val LOOKOUT_EYES = Steps(0 to O, 150 to LoraEyes.FOCUS, 2100 to O)
private val LOOKOUT_MOUTH = Steps(0 to SMILE, 250 to LoraMouth.OOH, 2150 to SMILE)
internal const val LOOKOUT_MS = 2900f

/** Looks out: a hand above the eyes, up on her toes, peering to one side and then to the other (ausschau). */
internal fun lookoutPose(t: Float): LoraPose {
    val hand = LOOKOUT_HAND(t)
    val look = LOOKOUT_LOOK(t)
    val side = LOOKOUT_SIDE(t)
    val hp = clamp01(hand)
    val w = (24 * side * PI / 180).toFloat()
    return LoraPose(
        hop = 0.9f * hp, squash = 1 + 0.03f * hand, turn = 24 * side, tilt = 4.5f * side, sway = 1.5f * side,
        lookX = 0.9f * look, lookY = -0.12f * hp,
        reachR = Offset(7 * sin(w) + 6.6f * cos(w) + 0.6f, -17.4f), reachRW = hp, armR = 12 + 95 * hand, armL = 12 + 14 * hand - 8 * side,
        eyes = LOOKOUT_EYES(t), mouth = LOOKOUT_MOUTH(t),
    )
}

private val SHRUG = track("0 0, 110 -0.15 out, 380 1 spring, 620 0.84, 800 1, 1060 1, 1380 -0.05, 1500 0, 1900 0")
private val SHRUG_EYES = Steps(0 to O, 160 to LoraEyes.SOFT, 1180 to O)
private val SHRUG_MOUTH = Steps(0 to SMILE, 180 to LoraMouth.FLAT, 1100 to SMILE)
internal const val SHRUG_MS = 1900f

/** Does not know: shoulders up, both hands out, the head tilted and an apologetic smile (schulterzucken). */
internal fun shrugPose(t: Float): LoraPose {
    val k = SHRUG(t)
    val kp = clamp01(k)
    return LoraPose(
        squash = 1 + 0.045f * k, hop = 0.4f * kp, tilt = -5.5f * k, sway = 0.7f * k,
        armL = 12 + 60 * k, armR = 12 + 68 * k, lookX = -0.3f * kp, lookY = -0.35f * kp,
        eyes = SHRUG_EYES(t), mouth = SHRUG_MOUTH(t),
    )
}

/** How far the shoulders of [shrugPose] are up (0..1): for the question mark. */
internal fun shrugUp(t: Float) = clamp01(SHRUG(t))

private val STRETCH_UP = track("0 0, 120 -0.08 out, 640 1, 1240 1, 1560 -0.06, 1700 0, 2550 0")
private val STRETCH_LATE = track("0 0, 200 -0.08 out, 760 1, 1280 1, 1600 -0.06, 1740 0, 2550 0")
private val STRETCH_EYES = Steps(0 to O, 100 to LoraEyes.SOFT, 300 to LoraEyes.CLOSED, 1500 to LoraEyes.SOFT, 1700 to LoraEyes.HAPPY, 2120 to O)
private val STRETCH_MOUTH = Steps(
    0 to SMILE, 160 to LoraMouth.OOH, 320 to LoraMouth.OPEN, 1180 to LoraMouth.OOH, 1420 to SMILE, 1700 to LoraMouth.GRIN, 2140 to SMILE,
)
internal const val STRETCH_MS = 2550f

/** Stretches after waking: yawns, reaches up onto her toes, lets go and shakes herself awake (strecken). */
internal fun stretchPose(t: Float): LoraPose {
    val up = STRETCH_UP(t)
    val late = STRETCH_LATE(t)
    val pull = clamp01((t - 700) / 150) * clamp01((1250 - t) / 150)
    val awake = clamp01((t - 1680) / 80) * clamp01((2100 - t) / 120)
    val hp = clamp01(up)
    val sway = sinMs(t, 1500f, 400f)
    return LoraPose(
        hop = 0.9f * hp, squash = 1 + 0.09f * up, tilt = 3.5f * hp * sway + 3.2f * awake * sinMs(t, 210f, 1680f),
        sway = 0.7f * hp * sway, lookY = -0.6f * hp,
        armL = 12 + 160 * up + 2 * pull * sinMs(t, 90f), armR = 12 + 160 * late - 2 * pull * sinMs(t, 90f),
        eyes = STRETCH_EYES(t), mouth = STRETCH_MOUTH(t),
    )
}

// ------------------------------------------------------------------------------------------------ Dozing

/** Dozing on her feet: leaning to one side, the eyes shut, the star dimmed. */
internal val DOZE = LoraPose(squash = 0.94f, tilt = -8.5f, sway = -0.6f, lookY = 0.45f, armL = 6f, armR = 6f, glow = 0.35f)

private val YAWN = track("0 0, 150 0, 500 1, 1000 1, 1300 0, 3000 0")
// The head sinks, starts up once more at 1950 and sinks for good.
private val SAG = track("0 0, 1100 0, 1320 0.12, 1860 0.8 in2, 2000 0.12 out, 2200 0.2, 2650 1, 3000 1")
private val START = track("0 0, 1930 0, 2010 1 out, 2220 0, 3000 0")
private val DOZE_OFF_EYES = Steps(
    0 to O, 200 to LoraEyes.SOFT, 420 to LoraEyes.CLOSED, 1150 to LoraEyes.FOCUS, 1540 to LoraEyes.CLOSED, 1950 to LoraEyes.WIDE,
    2130 to LoraEyes.FOCUS, 2420 to LoraEyes.CLOSED,
)
private val DOZE_OFF_MOUTH = Steps(
    0 to SMILE, 260 to LoraMouth.OOH, 420 to LoraMouth.OPEN, 1040 to LoraMouth.OOH, 1200 to SMILE, 1560 to LoraMouth.NONE,
    1950 to LoraMouth.OOH, 2160 to LoraMouth.FLAT, 2420 to LoraMouth.NONE,
)
internal const val DOZE_OFF_MS = 3000f

/**
 * Gets tired when nothing happens for long: yawns behind her hand, the lids grow heavy, the head sinks, she starts up
 * once more and then falls asleep standing (einnicken).
 */
internal fun dozeOffPose(t: Float): LoraPose {
    val yawn = YAWN(t)
    val sag = SAG(t)
    val start = START(t)
    return LoraPose(
        squash = 1 + 0.045f * yawn + (DOZE.squash - 1) * sag + 0.03f * start, tilt = 1.5f * yawn + DOZE.tilt * sag, sway = DOZE.sway * sag,
        lookY = -0.45f * yawn + DOZE.lookY * sag - 0.15f * start, glow = 1 + (DOZE.glow - 1) * clamp01(sag * 1.15f) + 0.3f * start,
        reachR = Offset(4.6f, -9.4f), reachRW = clamp01(yawn * 1.3f),
        armR = 12 + 30 * yawn - 6 * sag + 14 * start, armL = 12 + 10 * yawn - 6 * sag + 14 * start,
        eyes = DOZE_OFF_EYES(t), mouth = DOZE_OFF_MOUTH(t),
    )
}

internal const val DOZE_MS = 3200f

/** Dozes on her feet: breathes slowly and deeply, the head hanging to one side, the star only glimmers (doesen). */
internal fun dozePose(t: Float): LoraPose {
    val a = breath(t, DOZE_MS)
    return DOZE.copy(
        squash = DOZE.squash + 0.035f * a, tilt = DOZE.tilt + 1.3f * a, lookY = DOZE.lookY - 0.12f * a, armL = 6 - 2 * a, armR = 6 - 2 * a,
        glow = DOZE.glow + 0.08f * a, eyes = LoraEyes.CLOSED, mouth = if (t > 1750 && t < 2750) LoraMouth.OOH else LoraMouth.NONE,
    )
}

private val WAKE_JUMPS = listOf(Jump(110f, 1.8f, 240f))
private val WAKE_SQUASH = springs(WAKE_JUMPS)
private val AWAKE = track("0 0, 60 0, 200 1 out, 1500 1")
private val STARTLED = track("0 0, 70 0, 230 1 spring, 520 1, 820 0, 1500 0")
private val WAKE_LOOK = track("0 0, 300 0, 420 -0.8 out, 600 -0.8, 760 0.7, 920 0.7, 1120 0, 1500 0")
private val WAKE_EYES = Steps(0 to LoraEyes.CLOSED, 70 to LoraEyes.WIDE, 960 to LoraEyes.HAPPY, 1300 to O)
private val WAKE_MOUTH = Steps(0 to LoraMouth.NONE, 70 to LoraMouth.OOH, 940 to LoraMouth.GRIN, 1320 to SMILE)
internal const val WAKE_MS = 1500f

/** Starts up out of her doze: eyes wide, a little jump, a look around and a caught-out smile (aufwachen). */
internal fun wakePose(t: Float): LoraPose {
    val awake = AWAKE(t)
    val startled = STARTLED(t)
    val look = WAKE_LOOK(t)
    return LoraPose(
        hop = jumpHeight(WAKE_JUMPS, t), squash = blendF(DOZE.squash, 1f, awake) + WAKE_SQUASH(t) - 1,
        tilt = DOZE.tilt * (1 - awake), sway = DOZE.sway * (1 - awake),
        lookX = look, lookY = DOZE.lookY * (1 - awake) - 0.2f * startled, turn = 9 * look,
        glow = blendF(DOZE.glow, 1f, awake) + 0.6f * clamp01(startled),
        armL = blendF(6f, 12f, awake) + 52 * startled, armR = blendF(6f, 12f, awake) + 58 * startled,
        eyes = WAKE_EYES(t), mouth = WAKE_MOUTH(t),
    )
}

/** How strongly the little z's rise above dozing Kana during [action] at phase [p] (0..1). */
internal fun dozeZs(action: LoraAction, p: Float): Float = when (action) {
    LoraAction.SLEEP -> 1f
    LoraAction.DOZE_OFF -> clamp01((p - 0.82f) / 0.18f)
    LoraAction.WAKE -> 1 - clamp01(p / 0.06f)
    else -> 0f
}

// ------------------------------------------------------------------------------------------------ In the air (stage 2)

/*
 * The rest poses in the air (APD-21, stage 2; round 11 of the design kit): Kana hovers, hovers and points at a place,
 * or hovers and carries something above her. Every movement begins in one rest pose and ends in one ([restBefore],
 * [restAfter]); [LoraDirector] puts the missing step in between ([bridge]), so two halves of a figure never meet.
 * Movements with a way ([loraWay], [loraArc]) contain only the pose: the place on screen comes from the app (ui/LoraFlight).
 */

/** Hovering: up in the air, arms a little open, the star brighter. */
internal val HOVER_REST = LoraPose(hop = 9f, armL = 34f, armR = 34f, squash = 1.02f, glow = 1.25f, lookY = -0.05f)

/** The hand while pointing: to the right and down, at the height of her feet (units from the bottom of her body). */
internal val POINT_HAND = Offset(19.6f, -1.4f)

/** Hovering and pointing at a place to her right, her eyes on it. */
internal val POINT_REST = LoraPose(
    hop = 9f, squash = 1.02f, glow = 1.25f, tilt = 8f, sway = 1.2f, turn = 22f, lookX = 0.9f, lookY = 0.5f,
    reachR = POINT_HAND, reachRW = 1f, armL = 24f, armR = 80f, mouth = LoraMouth.OPEN,
)

/** The hands while carrying: beside and above her shoulders. */
internal val CARRY_LEFT = Offset(-14.4f, -15.2f)
internal val CARRY_RIGHT = Offset(14.4f, -15.2f)

/** Hovering with something held above her in both hands, looking up at it. */
internal val CARRY_REST = LoraPose(
    hop = 9f, squash = 0.985f, glow = 1.3f, lookY = -0.3f, reachL = CARRY_LEFT, reachLW = 1f, reachR = CARRY_RIGHT, reachRW = 1f,
    armL = 150f, armR = 150f,
)

/** The hand stretched ahead in flight. */
private val AHEAD = Offset(19.4f, -10.5f)

private fun mixO(a: Offset, b: Offset, k: Float) = Offset(blendF(a.x, b.x, k), blendF(a.y, b.y, k))

/** Hovering on the spot: rises and sinks gently, the legs dangle after (schweben). */
internal fun hoverPose(t: Float): LoraPose {
    val a = breath(t, 1600f)
    return HOVER_REST.copy(hop = 9 + 0.9f * a, squash = 1.02f + 0.012f * sinMs(t, 1600f), legs = 0.2f * sinMs(t, 1600f), armL = 34 - 5 * a, armR = 34 - 5 * a)
}

/** Pointing while hovering; the hand stays on the place while she rises and sinks (zeigen). */
private fun pointStillPose(t: Float): LoraPose {
    val a = breath(t, 1600f)
    return POINT_REST.copy(hop = 9 + 0.7f * a, reachR = Offset(POINT_HAND.x, POINT_HAND.y + 0.7f * a), legs = 0.16f * sinMs(t, 1600f), armL = 24 - 4 * a)
}

/** The pointing pose with a [tap] of the hand and a [nod] of the head. */
private fun pointedPose(tap: Float = 0f, nod: Float = 0f) = POINT_REST.copy(
    tilt = 8 + 1.2f * tap, lookY = 0.5f + 0.18f * nod, reachR = Offset(POINT_HAND.x + 1.3f * tap, POINT_HAND.y + 0.9f * tap),
)

private val TAPPING = track("0 0, 120 -0.2 out, 210 1 out, 360 0, 460 -0.15 out, 550 1 out, 720 0, 900 0")
internal const val TAP_MS = 900f

/** The moments of [tapPose] at which her finger touches the place (the place answers then). */
internal val TAP_MARKS = listOf(210f, 550f)

/** Taps twice on the place she points at and nods with it (tippen). */
internal fun tapPose(t: Float): LoraPose { val k = TAPPING(t); return pointedPose(k, k) }

private val TO_YOU = track("0 0, 150 0, 420 1, 900 1, 1130 0, 1500 0")
private val TO_YOU_EYES = Steps(0 to O, 380 to LoraEyes.HAPPY, 950 to O)
private val TO_YOU_MOUTH = Steps(0 to LoraMouth.OPEN, 380 to LoraMouth.GRIN, 1000 to LoraMouth.OPEN)
private const val LOOK_BACK_MS = 1500f

/** Points on and looks at you a moment: "Do you see?" (zeigen-blick). */
private fun lookBackPose(t: Float): LoraPose {
    val k = TO_YOU(t)
    return pointedPose().copy(lookX = 0.9f - 0.75f * k, lookY = 0.5f - 0.45f * k, turn = 22 - 12 * k, tilt = 8 - 2 * k, eyes = TO_YOU_EYES(t), mouth = TO_YOU_MOUTH(t))
}

/** Where the taps of [pointingPose] fall within its round (ms). */
internal val POINTING_TAPS = TAP_MARKS.map { 3200 + it }

/**
 * [LoraAction.POINTING]: points at a place while hovering, now and then taps on it or looks at you – two breaths,
 * a tap, a breath, a look, a breath (8.8 s).
 */
internal fun pointingPose(t: Float): LoraPose = when {
    t < 3200 -> pointStillPose(t)
    t < 4100 -> tapPose(t - 3200)
    t < 5700 -> pointStillPose(t - 4100)
    t < 7200 -> lookBackPose(t - 5700)
    else -> pointStillPose(t - 7200)
}

/** Carrying while hovering: the legs hang free, she looks up at the load (tragen). */
internal fun carryPose(t: Float): LoraPose {
    val a = breath(t, 1600f)
    return CARRY_REST.copy(hop = 9 + 0.6f * a, legs = 0.22f * sinMs(t, 1600f))
}

private val POINT_ON = track("0 0, 110 -0.1 out, 420 1 spring, 800 1")
private val POINT_ON_LOOK = track("0 0, 130 1 out, 800 1")
private val POINT_ON_HOP = track("0 0, 130 -0.5 out, 290 0.5 out, 420 0, 800 0")
private val POINT_ON_REACH = track("0 0, 130 0, 400 1 spring, 800 1")
private val POINT_ON_ARM = track("0 34, 130 52 out, 540 80, 800 80")
private val POINT_ON_MOUTH = Steps(0 to SMILE, 150 to LoraMouth.OPEN)
internal const val POINT_ON_MS = 800f

/** Looks at the place, turns and stretches her arm out to it (zeigen-an). */
internal fun pointOnPose(t: Float): LoraPose {
    val k = POINT_ON(t)
    val look = POINT_ON_LOOK(t)
    return LoraPose(
        hop = 9 + POINT_ON_HOP(t), squash = 1.02f, glow = 1.25f, tilt = 8 * k, sway = 1.2f * k, turn = 22 * k, lookX = 0.9f * look, lookY = -0.05f + 0.55f * look,
        reachR = POINT_HAND, reachRW = clamp01(POINT_ON_REACH(t)), armR = POINT_ON_ARM(t), armL = 34 - 10 * k, mouth = POINT_ON_MOUTH(t),
    )
}

private val POINT_OFF = track("0 1, 340 0, 750 0")
private val POINT_OFF_REACH = track("0 1, 260 0, 750 0")
private val POINT_OFF_ARM = track("0 80, 300 28, 460 34, 750 34")
private val POINT_OFF_MOUTH = Steps(0 to LoraMouth.OPEN, 40 to SMILE)
internal const val POINT_OFF_MS = 750f

/** Takes her arm back and hovers freely again (zeigen-ab). */
internal fun pointOffPose(t: Float): LoraPose {
    val k = POINT_OFF(t)
    return LoraPose(
        hop = 9f, squash = 1.02f, glow = 1.25f, tilt = 8 * k, sway = 1.2f * k, turn = 22 * k, lookX = 0.9f * k, lookY = -0.05f + 0.55f * k,
        reachR = POINT_HAND, reachRW = POINT_OFF_REACH(t), armR = POINT_OFF_ARM(t), armL = 34 - 10 * k, mouth = POINT_OFF_MOUTH(t),
    )
}

// Taking off and flying to a place to point at share their first half (losfliegen, hin-zeigen).
private val LIFT_HOP = track("0 0, 205 0, 420 10.4 out, 800 9.4, 1020 9, 1400 9")
private val LIFT_SQUASH = track("0 1, 200 0.83 out, 300 1.12 out, 520 1.05, 800 1.03, 900 0.98, 1100 1.02, 1400 1.02")
private val LIFT_TILT = track("0 0, 190 -5.5 out, 330 13 out, 520 17, 760 13, 920 -6, 1040 0 soft, 1400 0")
private val LIFT_TURN = track("0 0, 90 12 out, 330 26 out, 780 24, 1000 0, 1400 0")
private val LIFT_SWAY = track("0 0, 190 -1.1 out, 340 0.8, 900 0.5, 1040 0, 1400 0")
private val LIFT_LOOK_X = track("0 0, 80 0.85 out, 800 0.85, 1050 0, 1400 0")
private val LIFT_LOOK_Y = track("0 0, 200 0.3, 330 -0.2, 1100 -0.05, 1400 -0.05")
private val LIFT_ARM_L = track("0 12, 190 -16 out, 330 100 out, 520 62, 780 58, 930 78 out, 1100 34, 1400 34")
private val LIFT_ARM_R = track("0 12, 190 -16 out, 330 120 out, 780 100, 930 78 out, 1100 34, 1400 34")
private val LIFT_REACH = track("0 0, 330 0, 440 1 out, 760 1, 900 0, 1400 0")
private val LIFT_LEGS = track("0 0, 330 0, 450 0.4, 800 0.25, 1100 0, 1400 0")
private val LIFT_GLOW = track("0 1, 200 1.1, 330 1.4, 800 1.4, 1100 1.25, 1400 1.25")
private val LIFT_EYES = Steps(0 to O, 280 to LoraEyes.HAPPY, 860 to O)
private val LIFT_MOUTH = Steps(0 to SMILE, 120 to LoraMouth.OOH, 280 to LoraMouth.GRIN, 880 to SMILE)
internal const val TAKE_OFF_MS = 1400f

/** From the ground into the air: into the knees, a look at the goal, a push, flying with her arm ahead, braking, hovering (losfliegen). */
internal fun takeOffPose(t: Float) = LoraPose(
    hop = LIFT_HOP(t), squash = LIFT_SQUASH(t), tilt = LIFT_TILT(t), turn = LIFT_TURN(t), sway = LIFT_SWAY(t), lookX = LIFT_LOOK_X(t), lookY = LIFT_LOOK_Y(t),
    armL = LIFT_ARM_L(t), armR = LIFT_ARM_R(t), reachR = AHEAD, reachRW = LIFT_REACH(t), legs = LIFT_LEGS(t), glow = LIFT_GLOW(t),
    eyes = LIFT_EYES(t), mouth = LIFT_MOUTH(t),
)

private val TO_POINT_HOP = track("0 0, 205 0, 420 10.4 out, 800 9.4, 1100 9, 1500 9")
private val TO_POINT_SQUASH = track("0 1, 200 0.83 out, 300 1.12 out, 520 1.05, 800 1.03, 900 0.99, 1100 1.02, 1500 1.02")
private val TO_POINT_TILT = track("0 0, 190 -5.5 out, 330 13 out, 520 17, 760 13, 930 1, 1150 8 soft, 1500 8")
private val TO_POINT_TURN = track("0 0, 90 12 out, 330 26 out, 780 24, 1050 22, 1500 22")
private val TO_POINT_SWAY = track("0 0, 190 -1.1 out, 340 0.8, 900 0.6, 1100 1.2, 1500 1.2")
private val TO_POINT_LOOK_X = track("0 0, 80 0.85 out, 800 0.85, 1000 0.9, 1500 0.9")
private val TO_POINT_LOOK_Y = track("0 0, 200 0.3, 330 -0.2, 760 -0.05, 1000 0.5, 1500 0.5")
private val TO_POINT_ARM_L = track("0 12, 190 -16 out, 330 100 out, 520 62, 780 58, 930 70 out, 1150 24, 1500 24")
private val TO_POINT_ARM_R = track("0 12, 190 -16 out, 330 120 out, 780 100, 1100 80, 1500 80")
private val TO_POINT_HAND = track("0 0, 800 0, 1080 1 spring, 1500 1")
private val TO_POINT_REACH = track("0 0, 330 0, 440 1 out, 1500 1")
private val TO_POINT_LEGS = track("0 0, 330 0, 450 0.4, 800 0.25, 1100 0, 1500 0")
private val TO_POINT_GLOW = track("0 1, 200 1.1, 330 1.4, 800 1.4, 1100 1.25, 1500 1.25")
private val TO_POINT_MOUTH = Steps(0 to SMILE, 120 to LoraMouth.OOH, 280 to LoraMouth.GRIN, 900 to LoraMouth.OPEN)
internal const val FLY_TO_POINT_MS = 1500f

/** In one go: pushes off the ground, flies there and from braking goes straight into pointing (hin-zeigen). */
internal fun flyToPointPose(t: Float) = LoraPose(
    hop = TO_POINT_HOP(t), squash = TO_POINT_SQUASH(t), tilt = TO_POINT_TILT(t), turn = TO_POINT_TURN(t), sway = TO_POINT_SWAY(t),
    lookX = TO_POINT_LOOK_X(t), lookY = TO_POINT_LOOK_Y(t), armL = TO_POINT_ARM_L(t), armR = TO_POINT_ARM_R(t),
    reachR = mixO(AHEAD, POINT_HAND, TO_POINT_HAND(t)), reachRW = TO_POINT_REACH(t), legs = TO_POINT_LEGS(t), glow = TO_POINT_GLOW(t),
    eyes = LIFT_EYES(t), mouth = TO_POINT_MOUTH(t),
)

private val FLIGHT_HOP = track("0 9, 150 8.4 out, 320 9.6 out, 640 9.3, 770 9.4, 880 9, 1250 9")
private val FLIGHT_SQUASH = track("0 1.02, 150 0.96 out, 280 1.08 out, 620 1.04, 780 0.97 out, 950 1.02, 1250 1.02")
private val FLIGHT_TILT = track("0 0, 150 -7 out, 290 16 out, 600 14, 770 -7, 880 0 soft, 1250 0")
private val FLIGHT_TURN = track("0 0, 100 12 out, 290 26 out, 640 24, 860 0, 1250 0")
private val FLIGHT_SWAY = track("0 0, 150 -1.2 out, 300 0.8, 760 0.4, 880 0, 1250 0")
private val FLIGHT_LOOK_X = track("0 0, 70 0.85 out, 640 0.85, 860 0, 1250 0")
private val FLIGHT_ARM_L = track("0 34, 150 22 out, 290 66 out, 620 58, 790 80 out, 960 34, 1250 34")
private val FLIGHT_ARM_R = track("0 34, 150 22 out, 290 100 out, 620 96, 790 80 out, 960 34, 1250 34")
private val FLIGHT_REACH = track("0 0, 170 0, 290 1 out, 600 1, 760 0, 1250 0")
private val FLIGHT_LEGS = track("0 0, 290 0.35, 640 0.2, 950 0, 1250 0")
private val FLIGHT_GLOW = track("0 1.25, 290 1.4, 700 1.4, 950 1.25, 1250 1.25")
private val FLIGHT_EYES = Steps(0 to O, 240 to LoraEyes.HAPPY, 600 to O)
private val FLIGHT_MOUTH = Steps(0 to SMILE, 230 to LoraMouth.GRIN, 620 to SMILE)
internal const val FLIGHT_MS = 1250f

/** From place to place in the air: leans back, shoots off with her arm ahead, brakes with open arms (flug). */
internal fun flightPose(t: Float) = LoraPose(
    hop = FLIGHT_HOP(t), squash = FLIGHT_SQUASH(t), tilt = FLIGHT_TILT(t), turn = FLIGHT_TURN(t), sway = FLIGHT_SWAY(t), lookX = FLIGHT_LOOK_X(t), lookY = -0.05f,
    armL = FLIGHT_ARM_L(t), armR = FLIGHT_ARM_R(t), reachR = AHEAD, reachRW = FLIGHT_REACH(t), legs = FLIGHT_LEGS(t), glow = FLIGHT_GLOW(t),
    eyes = FLIGHT_EYES(t), mouth = FLIGHT_MOUTH(t),
)

private val HOME_HOP = track("0 9, 150 8.5 out, 320 9.5 out, 620 8.6, 780 5.2 in2, 900 0 in2, 1500 0")
private val HOME_SQUASH = track("0 1.02, 150 0.96 out, 280 1.07 out, 860 1.06, 900 1.04, 985 0.8 out, 1070 0.92 out, 1150 1.05, 1330 1, 1500 1")
private val HOME_TILT = track("0 0, 150 -7 out, 290 15 out, 560 13, 800 -8, 900 -6, 1000 5 out, 1120 0, 1500 0")
private val HOME_TURN = track("0 0, 100 12 out, 290 26 out, 600 24, 880 0, 1500 0")
private val HOME_SWAY = track("0 0, 150 -1.2 out, 300 0.8, 900 0.4, 1010 1.7 out, 1130 0, 1500 0")
private val HOME_LOOK_X = track("0 0, 70 0.85 out, 640 0.7, 900 0.15, 1250 0, 1500 0")
private val HOME_LOOK_Y = track("0 -0.05, 620 0.1, 860 0.6, 1000 0.45, 1200 0, 1500 0")
private val HOME_ARM_L = track("0 34, 150 22 out, 290 66 out, 560 58, 760 104 out, 900 118, 1010 30 out, 1150 6, 1310 12, 1500 12")
private val HOME_ARM_R = track("0 34, 150 22 out, 290 100 out, 560 96, 760 108 out, 900 122, 1030 40 out, 1170 7, 1330 12, 1500 12")
private val HOME_REACH = track("0 0, 170 0, 290 1 out, 560 1, 700 0, 1500 0")
private val HOME_LEGS = track("0 0, 290 0.35, 600 0.2, 800 0, 1500 0")
private val HOME_GLOW = track("0 1.25, 290 1.4, 800 1.3, 1100 1, 1500 1")
private val HOME_EYES = Steps(0 to O, 260 to LoraEyes.HAPPY, 720 to LoraEyes.WIDE, 920 to LoraEyes.CLOSED, 1000 to LoraEyes.HAPPY, 1100 to O)
private val HOME_MOUTH = Steps(0 to SMILE, 250 to LoraMouth.GRIN, 720 to LoraMouth.OOH, 1000 to LoraMouth.GRIN, 1110 to SMILE)
internal const val FLY_HOME_MS = 1500f

/** From the air back to her place: flies off, brings her feet forward, lands, gives in the knees and straightens (heimfliegen). */
internal fun flyHomePose(t: Float) = LoraPose(
    hop = HOME_HOP(t), squash = HOME_SQUASH(t), tilt = HOME_TILT(t), turn = HOME_TURN(t), sway = HOME_SWAY(t), lookX = HOME_LOOK_X(t), lookY = HOME_LOOK_Y(t),
    armL = HOME_ARM_L(t), armR = HOME_ARM_R(t), reachR = AHEAD, reachRW = HOME_REACH(t), legs = HOME_LEGS(t), glow = HOME_GLOW(t),
    eyes = HOME_EYES(t), mouth = HOME_MOUTH(t),
)

private val GRAB_HANDS = track("0 0, 60 0, 250 1 out, 900 1")
private val GRAB_HOP = track("0 9, 100 8.7 out, 250 9.7 out, 370 8.5 out, 520 9, 900 9")
private val GRAB_SQUASH = track("0 1.02, 100 0.99, 250 1.05 out, 370 0.95 out, 530 1, 680 0.985, 900 0.985")
private val GRAB_LOOK_Y = track("0 -0.05, 90 -0.45 out, 450 -0.45, 700 -0.3, 900 -0.3")
private val GRAB_ARM = track("0 34, 250 150 out, 900 150")
private val GRAB_LEGS = track("0 0, 250 0, 390 0.3 out, 680 0, 900 0")
private val GRAB_GLOW = track("0 1.25, 650 1.3, 900 1.3")
private val GRAB_EYES = Steps(0 to O, 110 to LoraEyes.FOCUS, 280 to O)
internal const val GRAB_MS = 900f

/** When her hands close around the load in [grabPose]. */
internal const val GRAB_MARK = 250f

/** Looks up, stretches both arms and takes hold; the weight pulls her down a little, then she holds it (greifen). */
internal fun grabPose(t: Float): LoraPose {
    val w = clamp01(GRAB_HANDS(t))
    return LoraPose(
        hop = GRAB_HOP(t), squash = GRAB_SQUASH(t), lookY = GRAB_LOOK_Y(t), reachL = CARRY_LEFT, reachLW = w, reachR = CARRY_RIGHT, reachRW = w,
        armL = GRAB_ARM(t), armR = GRAB_ARM(t), legs = GRAB_LEGS(t), glow = GRAB_GLOW(t), eyes = GRAB_EYES(t),
    )
}

private val BRING_HANDS = track("0 1, 620 1, 770 0 out, 1200 0")
private val BRING_HOP = track("0 9, 150 8.3 out, 320 9.5 out, 500 9.2, 620 9.8 out, 740 8.85, 840 9, 1200 9")
private val BRING_SQUASH = track("0 0.985, 150 0.94 out, 300 1.04 out, 500 1, 620 1.05 out, 780 1, 960 1.02, 1200 1.02")
private val BRING_TILT = track("0 0, 150 -5 out, 300 10 out, 450 9, 610 -3, 760 0, 1200 0")
private val BRING_TURN = track("0 0, 100 8 out, 300 14, 450 12, 620 0, 1200 0")
private val BRING_LOOK_X = track("0 0, 70 0.8 out, 450 0.6, 620 0, 1200 0")
private val BRING_LOOK_Y = track("0 -0.3, 100 -0.1, 500 -0.5, 680 -0.5, 900 -0.05, 1200 -0.05")
private val BRING_ARM = track("0 150, 620 150, 830 24 out, 1000 34, 1200 34")
private val BRING_LEGS = track("0 0, 300 0.4 out, 480 0.25, 620 0, 1200 0")
private val BRING_GLOW = track("0 1.3, 1000 1.25, 1200 1.25")
private val BRING_EYES = Steps(0 to O, 200 to LoraEyes.HAPPY, 600 to O)
internal const val BRING_MS = 1200f

/** When [bringPose] lets go of the load at its place. */
internal const val BRING_MARK = 620f

/**
 * In one go: flies off with the load above her (leaning into the flight), brakes, presses it into its place, lets go and
 * lowers her arms (bringen).
 */
internal fun bringPose(t: Float): LoraPose {
    val w = BRING_HANDS(t)
    return LoraPose(
        hop = BRING_HOP(t), squash = BRING_SQUASH(t), tilt = BRING_TILT(t), turn = BRING_TURN(t), lookX = BRING_LOOK_X(t), lookY = BRING_LOOK_Y(t),
        reachL = CARRY_LEFT, reachLW = w, reachR = CARRY_RIGHT, reachRW = w, armL = BRING_ARM(t), armR = BRING_ARM(t), legs = BRING_LEGS(t),
        glow = BRING_GLOW(t), eyes = BRING_EYES(t),
    )
}

/** How far along her way Kana is during [action] at [t] ms (0..1), or null for movements without a way. */
internal fun loraWay(action: LoraAction, t: Float): Float? = when (action) {
    LoraAction.TAKE_OFF, LoraAction.FLY_TO_POINT -> if (t < 215) 0f else 1 - (1 - minOf(1f, (t - 215) / 720)).pow(2.4f)
    LoraAction.FLIGHT -> if (t < 150) 0f else Curve.BOTH.of(minOf(1f, (t - 150) / 640).pow(0.82f))
    LoraAction.FLY_HOME -> when {
        t < 150 -> 0f
        t < 900 -> 0.97f * Curve.BOTH.of(((t - 150) / 750).pow(0.85f))
        else -> 0.97f + 0.03f * Curve.OUT.of(minOf(1f, (t - 900) / 200))
    }
    LoraAction.BRING -> if (t < 150) 0f else Curve.BOTH.of(minOf(1f, (t - 150) / 450).pow(0.85f))
    else -> null
}

/** How high above the straight way the arc of [action] is at [t] ms (0..1; the app picks the height by the distance). */
internal fun loraArc(action: LoraAction, t: Float): Float = when (action) {
    LoraAction.TAKE_OFF, LoraAction.FLY_TO_POINT -> sin(PI * clamp01((t - 215) / 720)).toFloat()
    LoraAction.FLIGHT -> sin(PI * clamp01((t - 150) / 640)).toFloat()
    LoraAction.FLY_HOME -> sin(PI * clamp01((t - 150) / 750)).toFloat()
    LoraAction.BRING -> sin(PI * clamp01((t - 150) / 450)).toFloat()
    else -> 0f
}

/** How much of Kana's shadow shows during [action] at [t] ms: none in the air, fading as she takes off and back on landing. */
internal fun loraShadow(action: LoraAction, t: Float): Float = when (action) {
    LoraAction.TAKE_OFF, LoraAction.FLY_TO_POINT -> 1 - Curve.SINE.of(clamp01((t - 200) / 230))
    LoraAction.FLY_HOME -> Curve.SINE.of(clamp01((t - 620) / 280))
    in AIRBORNE -> 0f
    else -> 1f
}

/** Where the load is above her hands while she holds it (units from the bottom of her body). */
internal val LOAD_AT = Offset(0f, -20.7f)

/** How much the load shows in her hands during [action] at [t] ms (0 none, 1 held); after letting go it stays and fades. */
internal fun loraLoad(action: LoraAction, t: Float): Float = when (action) {
    LoraAction.GRAB -> clamp01(t / GRAB_MARK)
    LoraAction.CARRY -> 1f
    LoraAction.BRING -> 1 - clamp01((t - BRING_MARK - 60) / 260)
    else -> 0f
}

/** Kana's rest poses ([restBefore], [restAfter]): standing, hovering, pointing, carrying, dozing. */
enum class LoraRest {
    STAND, HOVER, POINT, CARRY, ASLEEP;

    // A getter, not a constructor argument: the enum must not wait for this file's poses while they wait for it.
    internal val pose: LoraPose
        get() = when (this) {
            STAND -> LoraPose()
            HOVER -> HOVER_REST
            POINT -> POINT_REST
            CARRY -> CARRY_REST
            ASLEEP -> DOZE
        }
}

/** The actions that hover the whole time. */
internal val AIRBORNE = setOf(
    LoraAction.HOVER, LoraAction.POINTING, LoraAction.TAP, LoraAction.POINT_ON, LoraAction.POINT_OFF, LoraAction.FLIGHT,
    LoraAction.GRAB, LoraAction.CARRY, LoraAction.BRING,
)

/** The rest pose [action] starts in. */
internal fun restBefore(action: LoraAction): LoraRest = when (action) {
    LoraAction.HOVER, LoraAction.FLIGHT, LoraAction.FLY_HOME, LoraAction.POINT_ON, LoraAction.GRAB -> LoraRest.HOVER
    LoraAction.POINTING, LoraAction.TAP, LoraAction.POINT_OFF -> LoraRest.POINT
    LoraAction.CARRY, LoraAction.BRING -> LoraRest.CARRY
    LoraAction.SLEEP, LoraAction.WAKE -> LoraRest.ASLEEP
    else -> LoraRest.STAND
}

/** The rest pose [action] ends in. */
internal fun restAfter(action: LoraAction): LoraRest = when (action) {
    LoraAction.HOVER, LoraAction.FLIGHT, LoraAction.TAKE_OFF, LoraAction.POINT_OFF, LoraAction.BRING -> LoraRest.HOVER
    LoraAction.POINTING, LoraAction.TAP, LoraAction.POINT_ON, LoraAction.FLY_TO_POINT -> LoraRest.POINT
    LoraAction.CARRY, LoraAction.GRAB -> LoraRest.CARRY
    LoraAction.SLEEP, LoraAction.DOZE_OFF -> LoraRest.ASLEEP
    else -> LoraRest.STAND
}

/** The movements from one rest pose to another; [bridge] chains them. */
private val BRIDGES = mapOf(
    (LoraRest.STAND to LoraRest.HOVER) to LoraAction.TAKE_OFF, (LoraRest.HOVER to LoraRest.STAND) to LoraAction.FLY_HOME,
    (LoraRest.HOVER to LoraRest.POINT) to LoraAction.POINT_ON, (LoraRest.POINT to LoraRest.HOVER) to LoraAction.POINT_OFF,
    (LoraRest.HOVER to LoraRest.CARRY) to LoraAction.GRAB, (LoraRest.CARRY to LoraRest.HOVER) to LoraAction.BRING,
    (LoraRest.STAND to LoraRest.ASLEEP) to LoraAction.DOZE_OFF, (LoraRest.ASLEEP to LoraRest.STAND) to LoraAction.WAKE,
)

/** The movements that lead from one rest pose to another; [LoraDirector] plays them as they are, without a bridge. */
internal val TRANSITIONS = BRIDGES.values.toSet() + LoraAction.FLY_TO_POINT

/** The shortest chain of movements from rest pose [from] to [to] (empty when they are the same). */
internal fun bridge(from: LoraRest, to: LoraRest): List<LoraAction> {
    if (from == to) return emptyList()
    val way = HashMap<LoraRest, List<LoraAction>>()
    way[from] = emptyList()
    val open = ArrayDeque(listOf(from))
    while (open.isNotEmpty()) {
        val r = open.removeFirst()
        for ((pair, move) in BRIDGES) {
            if (pair.first != r || pair.second in way) continue
            way[pair.second] = way.getValue(r) + move
            if (pair.second == to) return way.getValue(to)
            open.addLast(pair.second)
        }
    }
    return emptyList()
}

/**
 * Where a hand of [pose] is on the stage, in units from the point between her feet on the ground (x to the right, up is
 * negative), for a hand that reaches for [reach]. Used to put the pointing hand on a place and the load above her
 * hands.
 */
internal fun loraHandOnStage(pose: LoraPose, reach: Offset): Offset {
    val r = Math.toRadians(pose.tilt.toDouble())
    val x = (reach.x * cos(r) - reach.y * sin(r)).toFloat()
    val y = (reach.x * sin(r) + reach.y * cos(r)).toFloat()
    return Offset(pose.dx + pose.sway + x, -(5 + pose.hop) + y)
}

/**
 * The actions that start and end in a rest pose ([restBefore], [restAfter]): after one of them has run to its end, the
 * next one begins without a blend or a hop.
 */
internal val SEAMLESS_ACTIONS = setOf(
    LoraAction.IDLE, LoraAction.NOD, LoraAction.SHRUG, LoraAction.SCRATCH, LoraAction.POINT, LoraAction.EUREKA,
    LoraAction.STRETCH, LoraAction.LISTEN, LoraAction.LOOKOUT, LoraAction.EXPLAIN,
    LoraAction.DOZE_OFF, LoraAction.SLEEP, LoraAction.WAKE,
    LoraAction.HOVER, LoraAction.TAKE_OFF, LoraAction.FLIGHT, LoraAction.FLY_HOME, LoraAction.FLY_TO_POINT, LoraAction.POINT_ON,
    LoraAction.POINTING, LoraAction.TAP, LoraAction.POINT_OFF, LoraAction.GRAB, LoraAction.CARRY, LoraAction.BRING,
)

/** The keyframed pose of [a] at [t] ms, or null for the actions drawn the old way. */
internal fun gesturePose(a: LoraAction, t: Float): LoraPose? = when (a) {
    LoraAction.IDLE -> idlePose(t)
    LoraAction.NOD -> thenStand(t, NOD_MS, ::nodPose)
    LoraAction.EUREKA -> thenStand(t, IDEA_MS, ::ideaPose)
    LoraAction.POINT -> thenStand(t, POINT_MS, ::pointOutPose)
    LoraAction.EXPLAIN -> thenStand(t, EXPLAIN_MS, ::explainPose)
    LoraAction.SCRATCH -> thenStand(t, PUZZLED_MS, ::puzzledPose)
    LoraAction.LISTEN -> thenStand(t, LISTEN_MS, ::listenPose)
    LoraAction.LOOKOUT -> thenStand(t, LOOKOUT_MS, ::lookoutPose)
    LoraAction.SHRUG -> thenStand(t, SHRUG_MS, ::shrugPose)
    LoraAction.STRETCH -> thenStand(t, STRETCH_MS, ::stretchPose)
    LoraAction.DOZE_OFF -> if (t < DOZE_OFF_MS) dozeOffPose(t) else dozePose(t - DOZE_OFF_MS)
    LoraAction.SLEEP -> dozePose(t)
    LoraAction.WAKE -> thenStand(t, WAKE_MS, ::wakePose)
    LoraAction.HOVER -> hoverPose(t)
    LoraAction.POINTING -> pointingPose(t)
    LoraAction.CARRY -> carryPose(t)
    LoraAction.TAKE_OFF -> takeOffPose(t)
    LoraAction.FLIGHT -> flightPose(t)
    LoraAction.FLY_HOME -> flyHomePose(t)
    LoraAction.FLY_TO_POINT -> flyToPointPose(t)
    LoraAction.POINT_ON -> pointOnPose(t)
    LoraAction.POINT_OFF -> pointOffPose(t)
    LoraAction.TAP -> tapPose(t)
    LoraAction.GRAB -> grabPose(t)
    LoraAction.BRING -> bringPose(t)
    else -> null
}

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
 * something out, listening, looking out, explaining, standing with small interludes, dozing off, dozing and waking up.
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

/**
 * The actions that start and end in the pose of the next one (standing, or dozing for sleep): after one of them has run
 * to its end, the next one begins without a blend or a hop.
 */
internal val SEAMLESS_ACTIONS = setOf(
    LoraAction.IDLE, LoraAction.NOD, LoraAction.SHRUG, LoraAction.SCRATCH, LoraAction.POINT, LoraAction.EUREKA,
    LoraAction.STRETCH, LoraAction.LISTEN, LoraAction.LOOKOUT, LoraAction.EXPLAIN,
    LoraAction.DOZE_OFF, LoraAction.SLEEP, LoraAction.WAKE,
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
    else -> null
}

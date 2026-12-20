package io.github.thepytales.llmhub.ui

import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Easing
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch

/**
 * Bewegung der Oberfläche aus einem Guss (APD-20): feste Dauern, eine Kurve, dieselben Übergänge in jedem Bereich.
 *
 * Herkunft: die Übergänge aus dem Design-Prototyp `ADEU-TUD/Design_Lehr_Lerntool`, `werkzeuge/runde11_bewegung.css`
 * (`dk11-seite`, `-menue`, `-karte`, `-staffel`, `-blase`, `-leiste`, `-puls`), dort 0,34 s mit
 * `cubic-bezier(.2,.8,.2,1)`. Für die Uni-App ohne die federnden Kurven (kein Überschwingen): seriös und ruhig.
 *
 * **Reduzierte Bewegung** ([reduced]): Ist *Einstellungen › Kana › Ruhigere Bewegungen* an oder hat das System
 * Animationen ausgeschaltet (Windows: *Animationen anzeigen*, Android: *Animationen entfernen*, macOS: *Bewegung
 * reduzieren*), gleitet und wächst nichts mehr; Inhalte blenden nur noch kurz über (WCAG 2.3.3).
 */
object Motion {
    /** Hover, Drücken, Ausblenden. */
    const val FAST = 140

    /** Menüs, Sprechblasen, kleine Karten. */
    const val SHORT = 220

    /** Seitenwechsel, Karten, Listen. */
    const val MEDIUM = 340

    /** Seitenleisten und Blätter. */
    const val LONG = 420

    /** Abstand zwischen zwei Einträgen einer Liste, die nacheinander erscheinen; ab [STAGGER_MAX] alle zugleich. */
    const val STAGGER = 30
    const val STAGGER_MAX = 8

    /** Hinein: schnell los, weich an (dk11: `cubic-bezier(.2,.8,.2,1)`). */
    val Enter: Easing = CubicBezierEasing(0.2f, 0.8f, 0.2f, 1f)

    /** Hinaus: beschleunigt weg (dk11-geist: `cubic-bezier(.4,0,1,1)`). */
    val Exit: Easing = CubicBezierEasing(0.4f, 0f, 1f, 1f)

    /** Die Systemeinstellung (von [rememberSystemReducedMotion], also je Plattform). */
    var system by mutableStateOf(false)

    /** Die Einstellung der App (*Ruhigere Bewegungen*). */
    var calm by mutableStateOf(false)

    /** Weniger Bewegung: wenn die App oder das System es verlangt. */
    val reduced: Boolean get() = calm || system

    /** Hineingleiten (Dauer [ms]); reduziert: kurzes Überblenden. */
    fun <T> enter(ms: Int = MEDIUM, delayMs: Int = 0): FiniteAnimationSpec<T> =
        if (reduced) tween(minOf(ms, FAST), easing = LinearOutSlowInEasing) else tween(ms, delayMs, Enter)

    /** Hinaus (Dauer [ms]); reduziert: kurzes Überblenden. */
    fun <T> exit(ms: Int = FAST): FiniteAnimationSpec<T> = tween(minOf(ms, FAST), easing = Exit)

    /** Für Bewegung, die bei reduzierter Bewegung ganz entfällt (Lage, Größe): dann springt sie sofort. */
    fun <T> move(ms: Int = MEDIUM, delayMs: Int = 0): FiniteAnimationSpec<T> = if (reduced) snap() else tween(ms, delayMs, Enter)

    /** Seite erscheint: von etwas unten (dk11-seite, 16 dp). */
    fun pageIn(): EnterTransition =
        if (reduced) fadeIn(enter(FAST)) else fadeIn(enter()) + slideInVertically(move()) { (it / 40).coerceIn(8, 24) }

    fun pageOut(): ExitTransition = fadeOut(exit())

    /** Menü und Aufklapper: von etwas oben, leicht gewachsen (dk11-menue). */
    fun menuIn(): EnterTransition =
        if (reduced) fadeIn(enter(FAST)) else fadeIn(enter(SHORT)) + slideInVertically(move(SHORT)) { -(it / 12).coerceIn(4, 8) } +
            scaleIn(move(SHORT), initialScale = 0.97f, transformOrigin = TransformOrigin(0.5f, 0f))

    fun menuOut(): ExitTransition = fadeOut(exit())

    /** Karte (Ergebnis, Hinweis): wächst aus 94 % (dk11-karte). */
    fun cardIn(): EnterTransition =
        if (reduced) fadeIn(enter(FAST)) else fadeIn(enter()) + scaleIn(move(), initialScale = 0.94f)

    /** Hinweis, der den Platz darunter aufschiebt (Zeile über dem Eingabefeld, Vorschläge). */
    fun revealIn(): EnterTransition = if (reduced) fadeIn(enter(FAST)) else expandVertically(move(SHORT)) + fadeIn(enter(SHORT))

    fun revealOut(): ExitTransition = if (reduced) fadeOut(exit()) else shrinkVertically(move(SHORT)) + fadeOut(exit())

    /** Seitenleiste neben dem Inhalt (Kana, Browser, Menü): die App wird schmaler. */
    fun sidePanelIn(): EnterTransition = if (reduced) fadeIn(enter(FAST)) else expandHorizontally(move(LONG)) + fadeIn(enter(LONG))

    fun sidePanelOut(): ExitTransition = if (reduced) fadeOut(exit()) else shrinkHorizontally(move(SHORT)) + fadeOut(exit())

    /** Blatt von unten (Handy, Touren): gleitet hoch (dk11-leiste). */
    fun sheetIn(fraction: Int = 1): EnterTransition =
        if (reduced) fadeIn(enter(FAST)) else slideInVertically(move(LONG)) { it / fraction } + fadeIn(enter(SHORT))

    fun sheetOut(fraction: Int = 1): ExitTransition =
        if (reduced) fadeOut(exit()) else slideOutVertically(move(SHORT)) { it / fraction } + fadeOut(exit())

    /** Schritt vor oder zurück (Einrichtung, Touren): von der Seite, aus der man kommt (dk11-aufgabe, -zurueck). */
    fun stepIn(forward: Boolean): EnterTransition =
        if (reduced) fadeIn(enter(FAST)) else fadeIn(enter()) + slideInHorizontally(move()) { w -> (w / 20).coerceIn(16, 40) * if (forward) 1 else -1 }

    fun stepOut(forward: Boolean): ExitTransition =
        if (reduced) fadeOut(exit()) else fadeOut(exit()) + slideOutHorizontally(move(FAST)) { w -> (w / 20).coerceIn(16, 28) * if (forward) -1 else 1 }

    /** Wiederholte Bewegung (Puls, Leuchten) läuft nur ohne reduzierte Bewegung. */
    val loops: Boolean get() = !reduced

    /** Farbe, Linie oder Rahmen beim Überfahren: kurz, auch bei reduzierter Bewegung (es bewegt sich nichts). */
    fun <T> hover(): FiniteAnimationSpec<T> = tween(FAST, easing = Enter)

    /** Ein Knopf gibt beim Drücken etwas nach (schnell hinein, [FAST] zurück); reduziert: gar nicht. */
    fun <T> press(down: Boolean): FiniteAnimationSpec<T> = if (reduced) snap() else tween(if (down) PRESS else FAST, easing = Enter)

    /** Nur die Deckkraft ändert sich (Dauer [ms], auch lang: ein Leuchten klingt ab); reduziert: höchstens [FAST]. */
    fun <T> fade(ms: Int = SHORT): FiniteAnimationSpec<T> = if (reduced) tween(minOf(ms, FAST), easing = LinearOutSlowInEasing) else tween(ms, easing = Enter)

    /** Ein Ring läuft von einem Rahmen nach außen (dk11-puls); entfällt bei reduzierter Bewegung (die Aufrufer prüfen das). */
    fun <T> ring(ms: Int = LONG): FiniteAnimationSpec<T> = tween(ms, easing = Enter)

    /** Drücken: so lange gibt ein Knopf nach. */
    const val PRESS = 70

    /** Ein Puls (Denken, Leuchtrahmen, Schreibmarke) dauert so lange hin und zurück. */
    const val PULSE = 800
}

/**
 * Ein Wert, der zwischen [from] und [to] pulsiert (Denken, Leuchtrahmen, Schreibmarke), [ms] je Richtung. Bei
 * reduzierter Bewegung pulsiert nichts: dann bleibt er bei [to] (voll sichtbar).
 */
@androidx.compose.runtime.Composable
fun rememberPulse(from: Float, to: Float = 1f, ms: Int = Motion.PULSE, label: String = "pulse"): Float {
    if (!Motion.loops) return to
    val t = androidx.compose.animation.core.rememberInfiniteTransition(label = label)
    return t.animateFloat(
        from, to,
        androidx.compose.animation.core.infiniteRepeatable(tween(ms), androidx.compose.animation.core.RepeatMode.Reverse),
        label = label,
    ).value
}

/**
 * Ein Wert, der gleichmäßig von 0 bis [until] läuft und wieder bei 0 beginnt (drei Punkte, die nacheinander steigen).
 * Bei reduzierter Bewegung steht er still bei [rest].
 */
@androidx.compose.runtime.Composable
fun rememberCycle(until: Float, ms: Int, rest: Float = 0f, label: String = "cycle"): Float {
    if (!Motion.loops) return rest
    val t = androidx.compose.animation.core.rememberInfiniteTransition(label = label)
    return t.animateFloat(0f, until, androidx.compose.animation.core.infiniteRepeatable(tween(ms)), label = label).value
}

/**
 * Ein Inhalt erscheint, sobald sich [key] ändert: blendet ein und gleitet 16 dp hoch (dk11-seite). Für Bildschirme,
 * die ohne Übergang wechseln (der Bereich rechts der Seitenleiste am PC); nur das Neue bewegt sich, das Alte ist sofort
 * weg, damit nie zwei schwere Bildschirme zugleich gezeichnet werden.
 */
fun Modifier.appearOn(key: Any?): Modifier = composed {
    val shift = with(LocalDensity.current) { 16.dp.toPx() }
    val p = remember { Animatable(1f) }
    val first = remember { mutableStateOf(true) }
    LaunchedEffect(key) {
        if (first.value) { first.value = false; return@LaunchedEffect }
        p.snapTo(0f)
        p.animateTo(1f, Motion.enter())
    }
    graphicsLayer {
        alpha = 0.25f + 0.75f * p.value
        translationY = if (Motion.reduced) 0f else shift * (1f - p.value)
    }
}

/**
 * Eintrag [index] einer Liste erscheint kurz nach dem vorigen (dk11-staffel: 12 dp, 98,5 %). Nur beim ersten Zeigen;
 * ab dem [Motion.STAGGER_MAX]-ten Eintrag alle zugleich.
 */
fun Modifier.staggerIn(index: Int): Modifier = composed {
    val shift = with(LocalDensity.current) { 12.dp.toPx() }
    val p = remember { Animatable(if (Motion.reduced) 1f else 0f) }
    LaunchedEffect(Unit) {
        if (p.value < 1f) {
            launch { p.animateTo(1f, Motion.enter(delayMs = index.coerceAtMost(Motion.STAGGER_MAX) * Motion.STAGGER)) }
        }
    }
    graphicsLayer {
        alpha = p.value
        translationY = shift * (1f - p.value)
        val s = 0.985f + 0.015f * p.value
        scaleX = s
        scaleY = s
    }
}

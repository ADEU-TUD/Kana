package io.github.thepytales.llmhub.ui

import androidx.compose.animation.core.SnapSpec
import androidx.compose.animation.core.TweenSpec
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertTrue

/** Bewegung aus einem Guss (APD-20): feste Dauern, und reduzierte Bewegung nimmt Gleiten und Wachsen heraus. */
class MotionTest {
    @AfterTest
    fun reset() {
        Motion.calm = false
        Motion.system = false
    }

    @Test
    fun appSettingOrSystemReducesMotion() {
        assertFalse(Motion.reduced)
        Motion.calm = true
        assertTrue(Motion.reduced)
        Motion.calm = false
        Motion.system = true
        assertTrue(Motion.reduced, "Animationen im System aus wirkt wie „Ruhigere Bewegungen“")
        assertFalse(Motion.loops, "nichts pulsiert oder leuchtet in Schleife")
    }

    @Test
    fun durationsComeFromTheScale() {
        assertEquals(Motion.MEDIUM, assertIs<TweenSpec<Float>>(Motion.enter<Float>()).durationMillis)
        assertEquals(Motion.FAST, assertIs<TweenSpec<Float>>(Motion.exit<Float>(Motion.LONG)).durationMillis, "Hinaus ist nie langsamer als FAST")
        assertEquals(60, assertIs<TweenSpec<Float>>(Motion.enter<Float>(delayMs = 60)).delay)
    }

    @Test
    fun reducedMotionOnlyFadesBriefly() {
        Motion.system = true
        assertIs<SnapSpec<Float>>(Motion.move<Float>(), "Lage und Größe springen sofort")
        assertTrue(assertIs<TweenSpec<Float>>(Motion.enter<Float>(Motion.LONG)).durationMillis <= Motion.FAST, "Überblenden bleibt kurz")
    }

    /**
     * Alle Übergänge der Oberfläche laufen über [Motion] (APD-20, „Fertig, wenn“): kein eigenes `tween` oder
     * `infiniteRepeatable` in einem Bildschirm. Ausgenommen sind Bewegungen, die keine Übergänge der Oberfläche sind:
     * Kanas Figur (eigene Schlüsselbilder), die Startanimation (eigener Ablauf, aus bei reduzierter Bewegung), die
     * Übergänge zwischen Folien einer Präsentation (Inhalt der Nutzer:innen) und der Pegel im Sprachmodus (folgt dem Ton).
     */
    @Test
    fun everyTransitionGoesThroughMotion() {
        val allowed = setOf("Motion.kt", "LoraFigure.kt", "LoraGestures.kt", "Logo.kt", "SlidesEditor.kt", "VoiceMode.kt")
        val raw = Regex("\\b(tween|infiniteRepeatable|rememberInfiniteTransition)\\(")
        val roots = listOf("../app/src/main/java", "src/main/kotlin").map { java.io.File(it) }.filter { it.isDirectory }
        assertTrue(roots.size == 2, "Quelltext nicht gefunden (Arbeitsverzeichnis ${java.io.File(".").absolutePath})")
        val found = roots.flatMap { root ->
            root.walk().filter { it.isFile && it.extension == "kt" && it.name !in allowed }.flatMap { f ->
                f.readLines().mapIndexedNotNull { i, line ->
                    val t = line.trimStart()
                    if (!t.startsWith("import ") && !t.startsWith("*") && !t.startsWith("//") && raw.containsMatchIn(line)) "${f.name}:${i + 1}: ${t}" else null
                }
            }.toList()
        }
        assertTrue(found.isEmpty(), "Übergänge ohne Motion:\n" + found.joinToString("\n"))
    }

    @Test
    fun pulsesStandStillWithReducedMotion() {
        Motion.system = true
        assertFalse(Motion.loops)
        assertIs<SnapSpec<Float>>(Motion.press<Float>(true), "Knöpfe geben nicht nach")
        assertTrue(assertIs<TweenSpec<Float>>(Motion.fade<Float>(1800)).durationMillis <= Motion.FAST, "ein Leuchten klingt kurz ab")
        Motion.system = false
        assertEquals(Motion.PRESS, assertIs<TweenSpec<Float>>(Motion.press<Float>(true)).durationMillis)
        assertEquals(1800, assertIs<TweenSpec<Float>>(Motion.fade<Float>(1800)).durationMillis)
    }

    @Test
    fun readingTheSystemSettingNeverFails() {
        // In the test container there is no Windows, macOS or GNOME: the answer is simply "no".
        SystemMotion.animationsOff()
    }
}

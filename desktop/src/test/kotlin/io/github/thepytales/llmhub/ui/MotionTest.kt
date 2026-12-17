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

    @Test
    fun readingTheSystemSettingNeverFails() {
        // In the test container there is no Windows, macOS or GNOME: the answer is simply "no".
        SystemMotion.animationsOff()
    }
}

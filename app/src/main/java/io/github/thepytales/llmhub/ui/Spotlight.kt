package io.github.thepytales.llmhub.ui

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow

/**
 * The glowing frame Kana puts around an option after leading there (AP-07): [show] marks an option id (see
 * data/AppMap, e.g. "appearance.theme"); the screen that has a [Spot] with that id scrolls it into view and lets the
 * frame pulse for a few seconds.
 */
object Spotlight {
    val target = MutableStateFlow<String?>(null)

    fun show(id: String?) {
        target.value = id
    }

    /** How long the frame stays. */
    const val DURATION_MS = 4500L

    /** While a tour (AP-41) shows a step, its frame stays until the next step. */
    @Volatile
    var hold: Boolean = false

    /** Kana tapped on a spot while pointing at it (APD-21, stage 2): its id and when (System.nanoTime). */
    val tapped = MutableStateFlow<Pair<String, Long>?>(null)

    fun tap(id: String) {
        tapped.value = id to System.nanoTime()
    }

    /** Where each spot is on screen (root coordinates), so Kana can fly there (ui/LoraFlight). */
    val bounds: MutableMap<String, androidx.compose.ui.geometry.Rect> = java.util.concurrent.ConcurrentHashMap()
}

/** Wraps an option that Kana can highlight ([id] as in data/AppMap). */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun Spot(id: String, modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    val target by Spotlight.target.collectAsStateWithLifecycle()
    val active = target == id
    val requester = remember { BringIntoViewRequester() }
    androidx.compose.runtime.DisposableEffect(id) { onDispose { Spotlight.bounds.remove(id) } }
    LaunchedEffect(active) {
        if (active) {
            delay(250)
            runCatching { requester.bringIntoView() }
            // Once more when the page has settled (APD-26): sections loading later moved the option out of view again
            // (Einstellungen › Kana ended at the bottom of the page). Nothing moves when it is still in view.
            delay(450)
            runCatching { requester.bringIntoView() }
            delay((Spotlight.DURATION_MS - 450).coerceAtLeast(0))
            while (Spotlight.hold && Spotlight.target.value == id) delay(300)
            if (Spotlight.target.value == id) Spotlight.target.value = null
        }
    }
    val shape = RoundedCornerShape(14.dp)
    // The frame pulses only without reduced motion (APD-20); otherwise it stays fully visible.
    val glow = if (!active) 0f else if (Motion.loops) {
        val pulse = rememberInfiniteTransition(label = "spot")
        pulse.animateFloat(0.35f, 1f, infiniteRepeatable(tween(700), RepeatMode.Reverse), label = "spotAlpha").value
    } else 1f
    val color = MaterialTheme.colorScheme.primary
    // When the frame appears: one ring runs outward from it (dk11-puls in the design prototype), never with reduced motion.
    val ring = remember { androidx.compose.animation.core.Animatable(1f) }
    LaunchedEffect(active) {
        if (active && !Motion.reduced) {
            ring.snapTo(0f)
            ring.animateTo(1f, tween(560, easing = androidx.compose.animation.core.CubicBezierEasing(0.2f, 0.7f, 0.3f, 1f)))
        } else ring.snapTo(1f)
    }
    // Kana taps on the frame (APD-21, stage 2): it answers with a smaller ring.
    val tap by Spotlight.tapped.collectAsStateWithLifecycle()
    LaunchedEffect(tap) {
        val (who, _) = tap ?: return@LaunchedEffect
        if (who == id && active && !Motion.reduced) {
            ring.snapTo(0.45f)
            ring.animateTo(1f, tween(380, easing = androidx.compose.animation.core.CubicBezierEasing(0.2f, 0.7f, 0.3f, 1f)))
        }
    }
    val ringWidth = with(androidx.compose.ui.platform.LocalDensity.current) { 2.5.dp.toPx() }
    val ringReach = with(androidx.compose.ui.platform.LocalDensity.current) { 14.dp.toPx() }
    val ringCorner = with(androidx.compose.ui.platform.LocalDensity.current) { 14.dp.toPx() }
    Box(
        modifier
            .bringIntoViewRequester(requester)
            .onGloballyPositioned { Spotlight.bounds[id] = it.boundsInRoot() }
            .then(
                if (active && ring.value < 1f) Modifier.drawWithContent {
                    drawContent()
                    val grow = ringReach * ring.value
                    drawRoundRect(
                        color = color.copy(alpha = 0.9f * (1f - ring.value)),
                        topLeft = androidx.compose.ui.geometry.Offset(-grow, -grow),
                        size = androidx.compose.ui.geometry.Size(size.width + 2 * grow, size.height + 2 * grow),
                        cornerRadius = androidx.compose.ui.geometry.CornerRadius(ringCorner + grow),
                        style = androidx.compose.ui.graphics.drawscope.Stroke(ringWidth),
                    )
                } else Modifier,
            )
            .then(
                if (active) Modifier
                    .border(3.dp, color.copy(alpha = glow), shape)
                    .background(color.copy(alpha = 0.06f + 0.06f * glow), shape)
                    .padding(6.dp)
                else Modifier,
            ),
    ) { content() }
}

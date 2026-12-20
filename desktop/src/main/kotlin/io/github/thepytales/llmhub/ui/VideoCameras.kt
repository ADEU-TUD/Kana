package io.github.thepytales.llmhub.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.thepytales.llmhub.video.Media
import io.github.thepytales.llmhub.video.MultiCam
import io.github.thepytales.llmhub.video.VideoProject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

/**
 * Where the conversation is at [pos] in camera time (Mehrkamera-Ansicht, APD-17b): the camera of the piece under the
 * playhead and the main camera's time there; null when no piece of a camera is under it.
 */
internal fun cameraMoment(p: VideoProject, pos: Double): Pair<Int, Double>? {
    if (p.cameras.size < 2) return null
    val starts = p.starts()
    val i = p.clips.indices.lastOrNull { k -> pos >= starts[k] - 1e-6 && pos <= starts[k] + p.clips[k].length } ?: return null
    val c = p.clips[i]
    val cam = MultiCam.cameraOf(p, c).takeIf { it >= 0 } ?: return null
    return cam to c.sourceAt(pos - starts[i]) - p.cameras[cam].offset
}

/**
 * Die Mehrkamera-Ansicht (APD-17b, from APD-17a): all cameras of an interview side by side under the preview, the one
 * in the video framed; a click (or its number key 1 … 9) shows that camera from the playhead on – while playing, too.
 */
@Composable
internal fun CameraStrip(p: VideoProject, pos: Double, playing: Boolean, onSwitch: (Int) -> Unit, modifier: Modifier = Modifier) {
    val now = cameraMoment(p, pos)
    Row(
        modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp).testTag("video.cameras"),
        horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically,
    ) {
        p.cameras.forEachIndexed { k, cam ->
            val active = now?.first == k
            // A picture of the camera at this moment: every half second while paused, every two while playing.
            val at = now?.second?.plus(cam.offset)
            val step = if (playing) 2.0 else 0.5
            val key = at?.let { (it / step).toInt() }
            val frame by produceState<androidx.compose.ui.graphics.ImageBitmap?>(null, cam.path, key) {
                if (at != null) value = withContext(Dispatchers.IO) { runCatching { Media.frame(File(cam.path), at, 120) }.getOrNull() }
            }
            val label = tr("Kamera {0}", k + 1) + (if (cam.wide) " · " + tr("Totale") else "")
            Surface(
                onClick = { onSwitch(k) }, enabled = now != null && !active,
                shape = RoundedCornerShape(8.dp),
                border = BorderStroke(if (active) 2.dp else 1.dp, if (active) LocalChatLook.current.brand else MaterialTheme.colorScheme.outlineVariant),
                color = MaterialTheme.colorScheme.surface,
                modifier = Modifier.weight(1f, fill = false).width(120.dp)
                    .semantics { role = Role.Button; stateDescription = tr(if (active) "im Video" else "nicht im Video") },
            ) {
                Column {
                    Box(Modifier.fillMaxWidth().aspectRatio(16f / 9f).background(Color.Black), contentAlignment = Alignment.Center) {
                        frame?.let { Image(it, contentDescription = null, contentScale = ContentScale.Fit, modifier = Modifier.fillMaxSize()) }
                    }
                    Row(Modifier.padding(horizontal = 6.dp, vertical = 3.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text("${k + 1}", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = if (active) LocalChatLook.current.brand else MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(
                            "  " + label, style = MaterialTheme.typography.labelSmall, maxLines = 1, overflow = TextOverflow.Ellipsis,
                            color = if (active) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
    }
}

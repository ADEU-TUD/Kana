package io.github.thepytales.llmhub.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.SearchOff
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp

/**
 * Leere Zustände und Fehler einheitlich (APD-24, Prüfmaßstab 6): in jedem Bereich dasselbe Muster – ein Bild, ein
 * kurzer Titel, **ein Satz**, was los ist, und **der nächste Schritt als Knopf**. Vorher sah jeder Bereich anders aus
 * (mal nur grauer Text, mal Kana, mal ein Symbol, Knöpfe mal da, mal nicht).
 *
 * Kana erscheint nur, wo sie hilft ([kana]: wo sie die Arbeit selbst übernimmt, z. B. ein Lernspiel baut); sonst ein
 * ruhiges Bildzeichen in der Akzentfarbe.
 */
object States {
    /** The next step of a state: a label and what it does. */
    data class Step(val label: String, val onClick: () -> Unit)
}

/**
 * Nothing here yet: [icon] (or Kana with [kana]), [title], one sentence [text] and the next step [action], optionally a
 * second one ([secondary]).
 */
@Composable
fun EmptyState(
    title: String,
    text: String,
    icon: ImageVector,
    action: States.Step? = null,
    modifier: Modifier = Modifier,
    secondary: States.Step? = null,
    kana: (@Composable () -> Unit)? = null,
) {
    StateLayout(
        modifier,
        picture = { kana?.invoke() ?: StateIcon(icon, MaterialTheme.colorScheme.primary) },
        title = title, text = text, action = action, secondary = secondary,
    )
}

/** Nothing found for [query]: the same look, „Suche zurücksetzen“ as the step. */
@Composable
fun NoResultsState(query: String, onClear: () -> Unit, modifier: Modifier = Modifier, hint: String? = null) {
    StateLayout(
        modifier,
        picture = { StateIcon(Icons.Outlined.SearchOff, MaterialTheme.colorScheme.onSurfaceVariant) },
        title = if (query.isBlank()) tr("Nichts gefunden") else tr("Nichts gefunden für „{0}“", query),
        text = hint ?: tr("Versuch es mit einem anderen Wort oder setz die Suche zurück."),
        action = null, secondary = States.Step(tr("Suche zurücksetzen"), onClear),
    )
}

/**
 * Something went wrong while loading a whole area: the error in plain words ([ErrorHelp]), the step that helps as the
 * main button, „Erneut versuchen“ beside it. Announced by screen readers (live region).
 */
@Composable
fun ErrorState(error: String, onRetry: (() -> Unit)?, modifier: Modifier = Modifier) {
    val plain = ErrorHelp.explain(error)
    val fix = plain.fix?.takeIf { it != ErrorHelp.Fix.RETRY && it.route != null }
    StateLayout(
        modifier.semantics { liveRegion = LiveRegionMode.Polite },
        picture = { StateIcon(Icons.Outlined.ErrorOutline, MaterialTheme.colorScheme.error) },
        title = tr("Das hat nicht geklappt"), text = plain.text,
        action = fix?.let { f -> States.Step(tr(f.label)) { LoraHost.go(f.route!!) } } ?: onRetry?.let { States.Step(tr("Erneut versuchen"), it) },
        secondary = if (fix != null) onRetry?.let { States.Step(tr("Erneut versuchen"), it) } else null,
    )
}

@Composable
private fun StateLayout(
    modifier: Modifier,
    picture: @Composable () -> Unit,
    title: String,
    text: String,
    action: States.Step?,
    secondary: States.Step?,
) {
    Box(modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 32.dp), contentAlignment = Alignment.TopCenter) {
        Column(Modifier.widthIn(max = 440.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
            picture()
            Text(title, style = MaterialTheme.typography.titleMedium, textAlign = TextAlign.Center, modifier = Modifier.padding(top = 4.dp).semantics { heading() })
            Text(text, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
            if (action != null || secondary != null) {
                Row(Modifier.padding(top = 6.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    action?.let { a -> Button(onClick = a.onClick) { Text(a.label) } }
                    secondary?.let { s -> if (action == null) OutlinedButton(onClick = s.onClick) { Text(s.label) } else TextButton(onClick = s.onClick) { Text(s.label) } }
                }
            }
        }
    }
}

/** The picture of a state: the symbol in a soft square of its colour. */
@Composable
private fun StateIcon(icon: ImageVector, tint: androidx.compose.ui.graphics.Color) {
    Surface(shape = RoundedCornerShape(20.dp), color = tint.copy(alpha = 0.10f), modifier = Modifier.size(64.dp)) {
        Box(contentAlignment = Alignment.Center) { Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(30.dp)) }
    }
}

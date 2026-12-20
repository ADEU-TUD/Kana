package io.github.thepytales.llmhub.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Article
import androidx.compose.material.icons.outlined.HighlightAlt
import androidx.compose.material.icons.outlined.MusicNote
import androidx.compose.material.icons.outlined.PrivacyTip
import androidx.compose.material.icons.outlined.RecordVoiceOver
import androidx.compose.material.icons.outlined.Subtitles
import androidx.compose.material.icons.outlined.Title
import androidx.compose.material.icons.outlined.UploadFile
import androidx.compose.material.icons.outlined.VideoLibrary
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.thepytales.llmhub.AppContainer
import io.github.thepytales.llmhub.video.Callouts
import io.github.thepytales.llmhub.video.TextOverlay

/** Width of the rail at the left of the video editor (APD-17b). */
internal val VIDEO_RAIL_WIDTH = 80.dp

/** One entry of the rail: [key] is the left tab of [VideoLayout]; [spot] the place Kana and the tour point at. */
private data class RailEntry(val key: String, val icon: ImageVector, val label: String, val spot: String? = null)

private val RAIL = listOf(
    RailEntry("media", Icons.Outlined.VideoLibrary, "Medien"),
    RailEntry("text", Icons.Outlined.Article, "Transkript", spot = "video.transcript"),
    RailEntry("titles", Icons.Outlined.Title, "Text", spot = "video.titles"),
    RailEntry("sound", Icons.Outlined.MusicNote, "Ton"),
    RailEntry("subs", Icons.Outlined.Subtitles, "Untertitel", spot = "video.subtitles"),
    RailEntry("privacy", Icons.Outlined.PrivacyTip, "Datenschutz"),
)

/** The title of the panel the rail opens for [key]. */
internal fun railTitle(key: String): String = when (key) {
    "text" -> tr("Transkript")
    "titles" -> tr("Text und Formen")
    "sound" -> tr("Ton und Musik")
    "subs" -> tr("Untertitel")
    "privacy" -> tr("Datenschutz")
    else -> tr("Medienpool")
}

/**
 * The rail at the left of the video editor (APD-17b, „A mit B“: like Clipchamp and CapCut): Medien · Transkript ·
 * Text · Ton · Untertitel · Datenschutz, each with symbol and word. A click opens its panel; a click on the open one
 * folds the panel in, so the preview gets the width.
 */
@Composable
internal fun VideoRail(tab: String, open: Boolean, onPick: (String) -> Unit) {
    Row(Modifier.fillMaxHeight()) {
        Column(
            Modifier.width(VIDEO_RAIL_WIDTH).fillMaxHeight().testTag("video.rail").padding(vertical = 6.dp, horizontal = 2.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            RAIL.forEach { e ->
                val chosen = open && tab == e.key
                val item: @Composable () -> Unit = {
                    Column(
                        Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp))
                            .background(if (chosen) MaterialTheme.colorScheme.secondaryContainer else androidx.compose.ui.graphics.Color.Transparent)
                            .clickable(role = Role.Tab, onClickLabel = tr(if (chosen) "Einklappen" else "Öffnen")) { onPick(e.key) }
                            .semantics { selected = chosen }
                            .testTag("video.rail.${e.key}")
                            .padding(vertical = 7.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Icon(
                            e.icon, contentDescription = null, modifier = Modifier.size(22.dp),
                            tint = if (chosen) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            tr(e.label), style = MaterialTheme.typography.labelSmall, maxLines = 1, softWrap = false,
                            color = if (chosen) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                            fontWeight = if (chosen) FontWeight.SemiBold else FontWeight.Normal,
                        )
                    }
                }
                if (e.spot != null) Spot(e.spot) { item() } else item()
            }
        }
        VerticalDivider()
    }
}

/** A large entry of a rail panel: symbol, word and a short line; a click adds it at the playhead. */
@Composable
private fun AddCard(icon: ImageVector, title: String, text: String, onClick: () -> Unit) {
    Surface(
        onClick = onClick, shape = RoundedCornerShape(10.dp), color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(Modifier.padding(horizontal = 10.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(20.dp), tint = LocalChatLook.current.brand)
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(text, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2, overflow = TextOverflow.Ellipsis)
            }
            Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(18.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun PanelLabel(text: String) =
    Text(text, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 4.dp).semantics { heading() })

/** Text: titles, lower thirds, credits and the highlights of AP-129 (e) – each added at the playhead. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun TitlesPanel(a: VideoActions, modifier: Modifier = Modifier) {
    Column(modifier.verticalScroll(rememberScrollState()).padding(horizontal = 12.dp, vertical = 6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        HintText(tr("Ein Klick setzt den Text am Abspielkopf ein; Inhalt und Dauer stehen dann rechts."))
        TextOverlay.STYLES.forEach { (style, label) ->
            AddCard(
                Icons.Outlined.Title, tr(label),
                when (style) {
                    "titel" -> tr("Großer Titel in der Bildmitte")
                    "bauchbinde" -> tr("Name und Funktion unten links")
                    "einblendung" -> tr("Kurzer Hinweis im Bild")
                    "abspann" -> tr("Mitwirkende am Ende")
                    else -> ""
                },
            ) { a.addTitle(style) }
        }
        PanelLabel(tr("Hervorheben"))
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Callouts.STYLES.forEach { (style, label) ->
                OutlinedButton(onClick = { a.addCallout(style) }) {
                    Icon(Icons.Outlined.HighlightAlt, null, Modifier.size(16.dp)); Spacer(Modifier.width(4.dp)); Text(tr(label), maxLines = 1, softWrap = false)
                }
            }
        }
    }
}

/** Ton: music or a recording on a sound track, noise, even loudness and voices. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun SoundPanel(a: VideoActions, modifier: Modifier = Modifier) {
    val h = a.h
    val p = h.project
    Column(modifier.verticalScroll(rememberScrollState()).padding(horizontal = 12.dp, vertical = 6.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        AddCard(Icons.Outlined.MusicNote, tr("Musik oder Ton …"), tr("Eine Datei auf eine Tonspur am Abspielkopf legen")) { a.addAudio() }
        PanelLabel(tr("Rauschen mindern"))
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            listOf("aus" to "Aus", "leicht" to "Leicht", "stark" to "Stark").forEach { (k, l) ->
                FilterChip(selected = p.sound.denoise == k, onClick = { h.edit { it.copy(sound = it.sound.copy(denoise = k)) } }, label = { Text(tr(l), maxLines = 1) })
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(tr("Gleichmäßig laut"))
                HintText(tr("Üblich für Vorlesungen und YouTube (-16 LUFS)."))
            }
            Switch(p.sound.normalize, { v -> h.edit { it.copy(sound = it.sound.copy(normalize = v)) } })
        }
        LevelVoicesSwitch(h)
    }
}

/** Untertitel: from the transcription or a file, their look; all of them away. */
@Composable
internal fun SubtitlesPanel(a: VideoActions, modifier: Modifier = Modifier) {
    val h = a.h
    val p = h.project
    Column(modifier.verticalScroll(rememberScrollState()).padding(horizontal = 12.dp, vertical = 6.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        AddCard(Icons.Outlined.RecordVoiceOver, tr("Aus der Transkription …"), tr("Untertitel aus dem, was gesprochen wird")) { a.pickTranscript = "subs" }
        AddCard(Icons.Outlined.UploadFile, tr("SRT/VTT importieren …"), tr("Fertige Untertitel aus einer Datei")) { a.importSubs() }
        if (p.subtitles.isNotEmpty()) {
            Text(tr("{0} Untertitel im Video", p.subtitles.size), style = MaterialTheme.typography.bodySmall)
            SubtitleStyleChips(h)
            TextButton(onClick = { h.edit { it.copy(subtitles = emptyList()) } }) { Text(tr("Alle Untertitel entfernen"), maxLines = 1) }
        }
    }
}

/** Datenschutz: the check before the export (faces, names in the sound and the subtitles) on request, names in the sound. */
@Composable
internal fun PrivacyPanel(c: AppContainer, a: VideoActions, onShow: (Double) -> Unit, modifier: Modifier = Modifier) {
    val h = a.h
    var check by remember(h.project.id) { mutableStateOf(false) }
    Column(modifier.verticalScroll(rememberScrollState()).padding(horizontal = 12.dp, vertical = 6.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        HintText(tr("Gesichter und Namen schützen, bevor das Video die Uni verlässt. Alles läuft auf diesem Computer."))
        AddCard(Icons.Outlined.RecordVoiceOver, tr("Namen im Ton schützen …"), tr("Stellen mit Namen überpiepen")) { a.names = true }
        if (!check) OutlinedButton(onClick = { check = true }) { Text(tr("Jetzt prüfen"), maxLines = 1) }
        else PrivacyCheck(c, h.project, onEdit = { f -> h.edit(f = f) }, onShow = onShow, onNames = { a.names = true }, onOpen = {})
    }
}

/**
 * Strg+K finds what the panels of the rail offer (AP-135 a, APD-17b): before, the menus *Titel* and *Untertitel* of the
 * bar held these; the panels are only there while open, so their entries are recorded here.
 */
@Composable
internal fun RailCommands(a: VideoActions, onOpen: (String) -> Unit) {
    RAIL.forEach { e -> ToolCommand(tr(e.label), tr("Leiste"), { onOpen(e.key) }) }
    TextOverlay.STYLES.forEach { (style, label) -> ToolCommand(tr(label), tr("Text"), { a.addTitle(style) }) }
    Callouts.STYLES.forEach { (style, label) -> ToolCommand(tr(label), tr("Hervorheben"), { a.addCallout(style) }) }
    ToolCommand(tr("Musik oder Ton …"), tr("Ton"), { a.addAudio() })
    ToolCommand(tr("Aus der Transkription …"), tr("Untertitel"), { a.pickTranscript = "subs" })
    ToolCommand(tr("SRT/VTT importieren …"), tr("Untertitel"), { a.importSubs() })
    ToolCommand(tr("Namen im Ton schützen …"), tr("Datenschutz"), { a.names = true })
}

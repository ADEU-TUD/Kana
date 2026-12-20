package io.github.thepytales.llmhub.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.FileDownload
import androidx.compose.material.icons.outlined.Toc
import androidx.compose.material.icons.outlined.MoreHoriz
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import io.github.thepytales.llmhub.AppContainer

/*
 * Rahmen der Editoren (APD-15, wiederverwendet in APD-16 und APD-17b): Werkzeug-Knöpfe, eine Leiste, die nie
 * abschneidet („⋯“ statt Waagerecht-Scrollen), Trennstriche zwischen Gruppen und die Seitenleisten, die sich die App
 * merkt (Gliederung). Vorher verteilt auf DocsAssistant.kt und FlowEditor.kt.
 */

/** Small round tool button for the formatting bars. */
@Composable
fun ToolIcon(icon: androidx.compose.ui.graphics.vector.ImageVector, label: String, active: Boolean = false, enabled: Boolean = true, onClick: () -> Unit) {
    // Strg+K finds the buttons of the bars too (AP-135 a).
    ToolCommand(label.substringBefore(" (").let { if (active) "✓ $it" else it }, tr("Leiste"), onClick, enabled, keys = label.substringAfter(" (", "").removeSuffix(")"))
    IconButton(onClick = onClick, enabled = enabled, modifier = Modifier.size(LocalToolIconSize.current).then(if (active) Modifier.background(MaterialTheme.colorScheme.primaryContainer, RoundedCornerShape(10.dp)) else Modifier)) {
        Icon(icon, contentDescription = label, modifier = Modifier.size(20.dp))
    }
}

/**
 * A tool with symbol and short word (APD-16), for the main tools of a bar (Text, Formen, Bild …); ToolIcon for the
 * rest. Strg+K finds it like the other buttons of the bars.
 */
@Composable
fun ToolButton(icon: androidx.compose.ui.graphics.vector.ImageVector, label: String, active: Boolean = false, enabled: Boolean = true, onClick: () -> Unit) {
    ToolCommand(label.removeSuffix(" ▾"), tr("Leiste"), onClick, enabled)
    Row(
        Modifier.padding(horizontal = 1.dp).clip(RoundedCornerShape(10.dp))
            .then(if (active) Modifier.background(MaterialTheme.colorScheme.primaryContainer) else Modifier)
            .clickable(enabled = enabled, role = androidx.compose.ui.semantics.Role.Button, onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, contentDescription = null, tint = if (enabled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(20.dp))
        Spacer(Modifier.width(6.dp))
        Text(label, style = MaterialTheme.typography.labelLarge, maxLines = 1, softWrap = false)
    }
}

/** Size of a [ToolIcon]: 40 dp, smaller in the compact Formatleiste of the document (APD-15). */
val LocalToolIconSize = androidx.compose.runtime.staticCompositionLocalOf { 40.dp }

/** Clickable text label in toolbars (e.g. "Absatz ▾"). */
@Composable
fun ToolLabel(text: String, onClick: () -> Unit) {
    // A label with „▾“ opens a menu whose entries Strg+K lists itself.
    if (!text.endsWith("▾")) ToolCommand(text, tr("Leiste"), onClick)
    Text(
        text, style = MaterialTheme.typography.labelLarge,
        modifier = Modifier.clickable(onClick = onClick).padding(horizontal = 10.dp, vertical = 10.dp),
    )
}

/**
 * A row of tool groups that never cuts anything off (APD-15): the groups that fit stand in the row, the rest open from
 * „⋯“ at its end – like the Formatleiste of Google Docs in a narrow window. Separators stand between the groups.
 */
@OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
internal fun OverflowBar(groups: List<@Composable () -> Unit>, modifier: Modifier = Modifier) {
    var moreOpen by remember { mutableStateOf(false) }
    // How many groups stand in the row (set while measuring; the menu of „⋯“ shows the others).
    var shownForMenu by remember { mutableIntStateOf(groups.size) }
    androidx.compose.ui.layout.SubcomposeLayout(modifier) { constraints ->
        val loose = androidx.compose.ui.unit.Constraints(maxHeight = constraints.maxHeight)
        val parts = groups.mapIndexed { i, g ->
            subcompose("g$i") { Row(verticalAlignment = Alignment.CenterVertically) { if (i > 0) Sep(); g() } }.map { it.measure(loose) }
        }
        val widths = parts.map { ps -> ps.sumOf { it.width } }
        val total = widths.sum()
        val max = if (constraints.hasBoundedWidth) constraints.maxWidth else Int.MAX_VALUE
        var shown = groups.size
        val more = if (total <= max) null else {
            val moreParts = subcompose("more") {
                Box {
                    ToolIcon(Icons.Outlined.MoreHoriz, tr("Weitere Werkzeuge"), active = moreOpen) { moreOpen = true }
                    DropdownMenu(moreOpen, { moreOpen = false }) {
                        FlowRow(Modifier.widthIn(max = 340.dp).padding(horizontal = 6.dp), verticalArrangement = Arrangement.Center) {
                            groups.drop(shownForMenu).forEach { g -> Row(verticalAlignment = Alignment.CenterVertically) { g() } }
                        }
                    }
                }
            }.map { it.measure(loose) }
            val moreW = moreParts.sumOf { it.width }
            var used = 0
            shown = 0
            while (shown < groups.size && used + widths[shown] + moreW <= max) { used += widths[shown]; shown++ }
            moreParts
        }
        if (shownForMenu != shown) shownForMenu = shown
        val placed = parts.take(shown).flatten() + more.orEmpty()
        val height = (placed.maxOfOrNull { it.height } ?: 0).coerceIn(constraints.minHeight, constraints.maxHeight)
        val width = if (constraints.hasBoundedWidth) constraints.maxWidth else placed.sumOf { it.width }
        layout(width, height) {
            var x = 0
            placed.forEach { pl -> pl.placeRelative(x, (height - pl.height) / 2); x += pl.width }
        }
    }
}


/** Thin line between two groups of a tool bar. */
@Composable
internal fun Sep() = Box(Modifier.padding(horizontal = 4.dp).width(1.dp).height(22.dp).background(MaterialTheme.colorScheme.outlineVariant))

/**
 * Side panels of the editors that stay as the user left them (APD-15): the Gliederung of a document is open or closed
 * in every document until it is toggled again – across restarts (like Google Docs). Stored with the panel widths.
 */
class EditorPanels private constructor(private val prefs: android.content.SharedPreferences) {
    /** Gliederung at the left of a document (on wide screens; a narrow window never shows it). */
    private var outlineOpen by mutableStateOf(prefs.getBoolean(OUTLINE, true))

    val outline: Boolean get() = outlineOpen

    fun setOutline(open: Boolean) {
        outlineOpen = open
        prefs.edit().putBoolean(OUTLINE, open).apply()
    }

    /** Folienleiste at the left of a presentation (APD-16): closed, the slide gets the whole width. */
    private var stripOpen by mutableStateOf(prefs.getBoolean(STRIP, true))

    val slideStrip: Boolean get() = stripOpen

    fun setSlideStrip(open: Boolean) {
        stripOpen = open
        prefs.edit().putBoolean(STRIP, open).apply()
    }

    companion object {
        private const val OUTLINE = "docOutline"
        private const val STRIP = "slideStrip"

        @Volatile
        private var instance: EditorPanels? = null

        fun of(c: AppContainer): EditorPanels = instance ?: synchronized(this) {
            instance ?: EditorPanels(c.appContext.getSharedPreferences("ui_state", 0)).also { instance = it }
        }

        /** For tests: forget the stored instance (another data folder). */
        internal fun reset() { instance = null }
    }
}

/**
 * The small symbol at the top left of the page that opens the closed Gliederung again (APD-15, like the „Gliederung
 * anzeigen“ of Google Docs).
 */
@Composable
internal fun OutlineToggle(onOpen: () -> Unit, modifier: Modifier = Modifier) {
    Tip(tr("Gliederung anzeigen")) {
        IconButton(onClick = onOpen, modifier = modifier.padding(6.dp).size(34.dp)) {
            Icon(Icons.Outlined.Toc, contentDescription = tr("Gliederung anzeigen"), tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(20.dp))
        }
    }
}

/**
 * The head of every editor (APD-15, APD-16; like Google Docs): back, the symbol of the kind, the title (click: rename)
 * with its status, [below] right under the title (the menus of a document), at the right „?“ (help of [help]), the
 * editor's own [actions] and *Exportieren* as the one main button ([onExport]; in a narrow window only its symbol).
 * Rückgängig does not stand here but in the tool bar of the editor.
 */
@Composable
internal fun EditorHeader(
    title: String,
    onBack: () -> Unit,
    onRename: (() -> Unit)?,
    status: String?,
    narrow: Boolean,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    iconTint: androidx.compose.ui.graphics.Color = LocalChatLook.current.brand,
    busy: Boolean = false,
    closes: Boolean = false,
    help: String? = null,
    afterStatus: (@Composable () -> Unit)? = null,
    below: (@Composable () -> Unit)? = null,
    onExport: (() -> Unit)? = null,
    exportLabel: String = tr("Exportieren"),
    exportMenu: (@Composable androidx.compose.foundation.layout.ColumnScope.(close: () -> Unit) -> Unit)? = null,
    exportEnabled: Boolean = true,
    exportSpot: String? = null,
    actions: @Composable RowScope.() -> Unit = {},
) {
    Row(modifier.fillMaxWidth().padding(start = 4.dp, end = 8.dp, top = 4.dp, bottom = 2.dp), verticalAlignment = Alignment.CenterVertically) {
        IconButton(onClick = onBack) { Icon(if (closes) Icons.Outlined.Close else Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = if (closes) tr("Schließen") else tr("Zurück")) }
        if (!narrow && icon != null) Icon(icon, contentDescription = null, tint = iconTint, modifier = Modifier.padding(end = 4.dp).size(30.dp))
        Column(Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    title, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false).clip(RoundedCornerShape(6.dp))
                        .then(if (onRename != null) Modifier.clickable(onClickLabel = tr("Umbenennen"), onClick = onRename) else Modifier)
                        .padding(horizontal = 6.dp, vertical = 1.dp),
                )
                if (!status.isNullOrBlank()) Text(
                    status, style = MaterialTheme.typography.labelSmall, maxLines = 1, overflow = TextOverflow.Ellipsis,
                    color = if (busy) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f, fill = false).padding(start = 6.dp).semantics { liveRegion = LiveRegionMode.Polite },
                )
                afterStatus?.invoke()
            }
            below?.invoke()
        }
        if (help != null) ViewHelpButton(view = help)
        actions()
        if (onExport != null || exportMenu != null) {
            // The place Kana and the tours point at (the video editor's „video.export“).
            val export: @Composable () -> Unit = {
                Box {
                    var menu by remember { mutableStateOf(false) }
                    val click: () -> Unit = { if (exportMenu != null) menu = true else onExport?.invoke() }
                    if (narrow) IconButton(onClick = click, enabled = exportEnabled) { Icon(Icons.Outlined.FileDownload, contentDescription = exportLabel) }
                    else Row {
                        Spacer(Modifier.width(4.dp))
                        Button(onClick = click, enabled = exportEnabled, contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp)) {
                            Icon(Icons.Outlined.FileDownload, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(exportLabel, maxLines = 1, softWrap = false)
                        }
                    }
                    if (exportMenu != null) DropdownMenu(menu, { menu = false }, commands = exportLabel) { exportMenu { menu = false } }
                }
            }
            if (exportSpot != null) Spot(exportSpot) { export() } else export()
        }
    }
}
